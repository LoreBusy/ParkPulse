package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.local.UserPreferencesManager
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlWarningAlert
import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Collections

/**
 * Service that continuously evaluates device GPS coordinates against active ZTL (Zona a Traffico Limitato)
 * / LEZ GeoJSON boundary overlays and gate definitions, detecting perimeter approach and zone entry transitions
 * to trigger high-priority warning notifications if the vehicle lacks valid authorization.
 */
object ZtlLiveMonitorService {
    private const val TAG = "ZtlLiveMonitorService"

    // Throttle alert intervals per zone (instant bypass on newly entered GeoJSON zone transition)
    private var lastAlertEpochMs: Long = 0
    private var lastAlertZoneId: String? = null
    private const val ALERT_THROTTLE_MS = 45_000L

    const val GATE_APPROACH_RADIUS_METERS = 350

    // Track GeoJSON feature IDs and fallback zone IDs where the user is currently inside so entry transition fires immediately
    private val currentlyInsideGeoJsonFeatureIds: MutableSet<String> =
        Collections.synchronizedSet(mutableSetOf())
    private val currentlyInsideFallbackZoneIds: MutableSet<String> =
        Collections.synchronizedSet(mutableSetOf())
    private val lastGateAlertEpochByKey: MutableMap<String, Long> =
        Collections.synchronizedMap(mutableMapOf())

    private val _liveZtlEntryAlertFlow = MutableStateFlow<ZtlWarningAlert?>(null)
    val liveZtlEntryAlertFlow: StateFlow<ZtlWarningAlert?> = _liveZtlEntryAlertFlow.asStateFlow()

    fun dismissLiveEntryAlert() {
        _liveZtlEntryAlertFlow.value = null
    }

    /**
     * Evaluates whether the user's current GPS position is approaching any active ZTL gate ([ZtlGate])
     * within [approachRadiusMeters] during its restriction schedule, and dispatches a dedicated
     * push notification naming the specific gate and active hours.
     */
    fun evaluateApproachingActiveZtlGates(
        userLocation: LatLng,
        vehiclePermit: VehiclePermitType = VehiclePermitType.NONE,
        isPermitActive: Boolean = false,
        context: Context?,
        forceAlert: Boolean = false,
        calendar: Calendar = Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")),
        ztlZones: List<ZtlZone> = ZtlZone.getZtlZonesNear(userLocation, 35.0),
        emissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
        approachRadiusMeters: Int = GATE_APPROACH_RADIUS_METERS,
        emitToLiveFlow: Boolean = true,
        dispatchSideEffects: Boolean = true
    ): ZtlWarningAlert? {
        val now = System.currentTimeMillis()
        val monitorEnabled = context?.let { UserPreferencesManager.isZtlGeoJsonMonitorEnabled(it) } ?: true

        data class MatchedGateCandidate(
            val gate: ZtlGate,
            val zone: ZtlZone,
            val distanceMeters: Int,
            val schedule: String
        )

        var nearestCandidate: MatchedGateCandidate? = null

        for (zone in ztlZones) {
            if (!zone.isCurrentlyActive(calendar)) continue
            val isExempt = if (isPermitActive) {
                !zone.isAccessRestrictedFor(vehiclePermit, calendar, emissionClass, fuelType)
            } else {
                false
            }
            if (isExempt) continue

            val defaultSchedule = if (calendar.get(Calendar.HOUR_OF_DAY) in 6..19) {
                zone.dayActiveSchedule
            } else {
                zone.nightActiveSchedule
            }

            for (gate in zone.gates) {
                if (!gate.isCameraActive) continue
                val dist = calculateDistanceMeters(
                    userLocation.latitude,
                    userLocation.longitude,
                    gate.latitude,
                    gate.longitude
                )
                if (dist <= approachRadiusMeters || forceAlert) {
                    if (nearestCandidate == null || dist < nearestCandidate.distanceMeters) {
                        val schedule = gate.activeHours.ifBlank { defaultSchedule }
                        nearestCandidate = MatchedGateCandidate(gate, zone, dist, schedule)
                    }
                }
            }
        }

        val candidate = nearestCandidate ?: return null
        val isInside = candidate.zone.isPointInside(userLocation)
        val gateKey = "${candidate.zone.id}:${candidate.gate.name}"

        val alert = ZtlWarningAlert(
            zone = candidate.zone,
            distanceMeters = candidate.distanceMeters,
            isInside = isInside,
            activeHours = candidate.schedule,
            permitUsed = vehiclePermit,
            isPermitAuthorized = false,
            timestampMs = now,
            approachingGateName = candidate.gate.name,
            isGateApproach = true
        )

        val lastGateAlertMs = lastGateAlertEpochByKey[gateKey] ?: 0L
        val shouldNotify = forceAlert || (now - lastGateAlertMs > ALERT_THROTTLE_MS)

        if (dispatchSideEffects && shouldNotify && (forceAlert || monitorEnabled)) {
            lastGateAlertEpochByKey[gateKey] = now
            if (emitToLiveFlow) {
                _liveZtlEntryAlertFlow.value = alert
            }
            if (context != null) {
                try {
                    ZtlNotificationHelper.sendZtlGateApproachingAlert(
                        context = context,
                        gateName = candidate.gate.name,
                        zoneName = candidate.zone.name,
                        distanceMeters = candidate.distanceMeters,
                        activeHours = candidate.schedule
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to send ZTL gate approaching alert: ${e.message}")
                }
            }
        }

        return alert
    }

    /**
     * Evaluates current user GPS coordinates against active GeoJSON ZTL overlays and ZtlZone boundaries/gates.
     * Returns a high-priority ZtlWarningAlert if entering or approaching an unauthorized active zone, or null if safe.
     */
    fun evaluateZtlBreach(
        userLocation: LatLng,
        vehiclePermit: VehiclePermitType,
        isPermitActive: Boolean,
        context: Context?,
        forceAlert: Boolean = false,
        calendar: Calendar = Calendar.getInstance(),
        ztlZones: List<ZtlZone> = ZtlZone.getZtlZonesNear(userLocation),
        emissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
        emitToLiveFlow: Boolean = true
    ): ZtlWarningAlert? {
        val now = System.currentTimeMillis()
        val monitorEnabled = context?.let { UserPreferencesManager.isZtlGeoJsonMonitorEnabled(it) } ?: true

        // Inspect active ZTL electronic gate approach (within 350m) without double-posting notifications
        val gateApproachAlert = evaluateApproachingActiveZtlGates(
            userLocation = userLocation,
            vehiclePermit = vehiclePermit,
            isPermitActive = isPermitActive,
            context = context,
            forceAlert = forceAlert,
            calendar = calendar,
            ztlZones = ztlZones,
            emissionClass = emissionClass,
            fuelType = fuelType,
            approachRadiusMeters = GATE_APPROACH_RADIUS_METERS,
            emitToLiveFlow = false,
            dispatchSideEffects = false
        )

        // Step 1: Leverage existing & universal GeoJSON overlay polygons
        val nearbyGeoJsonFeatures = RomanZtlGeoJsonOverlayHelper.getFeaturesNear(
            referenceLoc = userLocation,
            maxDistanceMeters = 35_000.0,
            extraZones = ztlZones
        )

        // Prune any GeoJSON features the user has physically exited
        synchronized(currentlyInsideGeoJsonFeatureIds) {
            currentlyInsideGeoJsonFeatureIds.removeAll { featureId ->
                val feat = nearbyGeoJsonFeatures.firstOrNull { it.id == featureId }
                feat == null || !RomanZtlGeoJsonOverlayHelper.isPointInPolygon(userLocation, feat.polygonPoints)
            }
        }

        val insideSnapshot = synchronized(currentlyInsideGeoJsonFeatureIds) {
            currentlyInsideGeoJsonFeatureIds.toSet()
        }

        val geoJsonEval = RomanZtlGeoJsonOverlayHelper.evaluateGeoJsonLocation(
            location = userLocation,
            features = nearbyGeoJsonFeatures,
            calendar = calendar,
            approachRadiusMeters = RomanZtlGeoJsonOverlayHelper.DEFAULT_APPROACH_BUFFER_METERS,
            extraZones = ztlZones,
            alreadyInsideFeatureIds = insideSnapshot
        )

        if (geoJsonEval != null) {
            val matchedFeature = geoJsonEval.matchedFeature
            val matchedZone = geoJsonEval.matchedZone
            val isRestricted = matchedZone.isAccessRestrictedFor(vehiclePermit, calendar, emissionClass, fuelType) ||
                (!isPermitActive && geoJsonEval.isActiveNow)

            if (isRestricted) {
                val isInside = geoJsonEval.isInsidePolygon
                val wasAlreadyInside = currentlyInsideGeoJsonFeatureIds.contains(matchedFeature.id)
                val isNewlyEntered = isInside && !wasAlreadyInside
                if (isInside) {
                    currentlyInsideGeoJsonFeatureIds.add(matchedFeature.id)
                }

                val activeSchedule = matchedFeature.scheduleSummary.ifBlank {
                    val hour = calendar.get(Calendar.HOUR_OF_DAY)
                    if (hour in 6..19) matchedZone.dayActiveSchedule else matchedZone.nightActiveSchedule
                }

                val warningAlert = ZtlWarningAlert(
                    zone = matchedZone,
                    distanceMeters = geoJsonEval.distanceToBoundaryMeters,
                    isInside = isInside,
                    activeHours = activeSchedule,
                    permitUsed = vehiclePermit,
                    isPermitAuthorized = false,
                    timestampMs = now,
                    approachingGateName = gateApproachAlert?.approachingGateName,
                    isGateApproach = gateApproachAlert != null && !isInside
                )

                val shouldNotify = forceAlert ||
                    isNewlyEntered ||
                    (now - lastAlertEpochMs > ALERT_THROTTLE_MS) ||
                    (lastAlertZoneId != matchedZone.id)

                if (shouldNotify && (forceAlert || monitorEnabled)) {
                    lastAlertEpochMs = now
                    lastAlertZoneId = matchedZone.id
                    if (emitToLiveFlow) {
                        _liveZtlEntryAlertFlow.value = warningAlert
                    }
                    if (context != null) {
                        try {
                            if (!isInside && gateApproachAlert?.approachingGateName != null) {
                                val gateKey = "${gateApproachAlert.zone.id}:${gateApproachAlert.approachingGateName}"
                                lastGateAlertEpochByKey[gateKey] = now
                                ZtlNotificationHelper.sendZtlGateApproachingAlert(
                                    context = context,
                                    gateName = gateApproachAlert.approachingGateName,
                                    zoneName = gateApproachAlert.zone.name,
                                    distanceMeters = gateApproachAlert.distanceMeters,
                                    activeHours = gateApproachAlert.activeHours
                                )
                            } else {
                                ZtlNotificationHelper.sendGeoJsonZtlEntryWarning(
                                    context = context,
                                    feature = matchedFeature,
                                    zone = matchedZone,
                                    distanceMeters = geoJsonEval.distanceToBoundaryMeters,
                                    isInsidePolygon = isInside,
                                    isNewlyEntered = isNewlyEntered,
                                    activeHours = activeSchedule,
                                    permitUsed = vehiclePermit
                                )
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to send GeoJSON ZTL warning notification: ${e.message}")
                        }
                    }
                }
                return warningAlert
            }
        }

        // Step 2: Check gates & standard ZtlZone definitions (e.g. if a gate lies >180m outside polygon or forceAlert is used)
        if (gateApproachAlert != null) {
            return evaluateApproachingActiveZtlGates(
                userLocation = userLocation,
                vehiclePermit = vehiclePermit,
                isPermitActive = isPermitActive,
                context = context,
                forceAlert = forceAlert,
                calendar = calendar,
                ztlZones = ztlZones,
                emissionClass = emissionClass,
                fuelType = fuelType,
                approachRadiusMeters = GATE_APPROACH_RADIUS_METERS,
                emitToLiveFlow = emitToLiveFlow,
                dispatchSideEffects = true
            )
        }

        synchronized(currentlyInsideFallbackZoneIds) {
            currentlyInsideFallbackZoneIds.removeAll { zoneId ->
                val matched = ztlZones.firstOrNull { it.id == zoneId }
                matched == null || !matched.isPointInside(userLocation)
            }
        }

        for (zone in ztlZones) {
            val isRestricted = zone.isAccessRestrictedFor(vehiclePermit, calendar, emissionClass, fuelType) ||
                (!isPermitActive && zone.isCurrentlyActive(calendar))

            if (!isRestricted) continue

            val isInside = zone.isPointInside(userLocation)
            val wasAlreadyInside = currentlyInsideFallbackZoneIds.contains(zone.id)
            val isNewlyEntered = isInside && !wasAlreadyInside
            if (isInside) {
                currentlyInsideFallbackZoneIds.add(zone.id)
            }

            var nearestGate: ZtlGate? = null
            var minGateDistance = Int.MAX_VALUE

            zone.gates.forEach { gate ->
                val dist = calculateDistanceMeters(
                    userLocation.latitude,
                    userLocation.longitude,
                    gate.latitude,
                    gate.longitude
                )
                if (dist < minGateDistance) {
                    minGateDistance = dist
                    nearestGate = gate
                }
            }

            val isEntering = isInside || minGateDistance <= GATE_APPROACH_RADIUS_METERS

            if (isEntering || forceAlert) {
                val distanceMeters = if (isInside) 0 else if (minGateDistance == Int.MAX_VALUE) 220 else minGateDistance
                val activeSchedule = if (zone.isCurrentlyActive(calendar)) {
                    val hour = calendar.get(Calendar.HOUR_OF_DAY)
                    if (hour in 6..19) zone.dayActiveSchedule else zone.nightActiveSchedule
                } else {
                    zone.dayActiveSchedule
                }

                val warningAlert = ZtlWarningAlert(
                    zone = zone,
                    distanceMeters = distanceMeters,
                    isInside = isInside,
                    activeHours = activeSchedule,
                    permitUsed = vehiclePermit,
                    isPermitAuthorized = false,
                    timestampMs = now,
                    approachingGateName = nearestGate?.name,
                    isGateApproach = !isInside && nearestGate != null
                )

                val shouldNotify = forceAlert ||
                    isNewlyEntered ||
                    (now - lastAlertEpochMs > ALERT_THROTTLE_MS) ||
                    (lastAlertZoneId != zone.id)
                if (shouldNotify && (forceAlert || monitorEnabled)) {
                    lastAlertEpochMs = now
                    lastAlertZoneId = zone.id
                    if (emitToLiveFlow) {
                        _liveZtlEntryAlertFlow.value = warningAlert
                    }
                    if (context != null) {
                        try {
                            val gate = nearestGate
                            if (gate != null && !isInside) {
                                ZtlNotificationHelper.sendZtlGateApproachingAlert(
                                    context = context,
                                    gateName = gate.name,
                                    zoneName = zone.name,
                                    distanceMeters = distanceMeters,
                                    activeHours = activeSchedule
                                )
                            } else {
                                ZtlNotificationHelper.sendZtlProximityNotification(
                                    context = context,
                                    zone = zone,
                                    distanceMeters = distanceMeters,
                                    activeHours = activeSchedule
                                )
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to send notification: ${e.message}")
                        }
                    }
                }

                return warningAlert
            }
        }

        return null
    }

    /**
     * Resets alert throttle and entry transition state.
     */
    fun resetCooldown() {
        lastAlertEpochMs = 0
        lastAlertZoneId = null
        currentlyInsideGeoJsonFeatureIds.clear()
        currentlyInsideFallbackZoneIds.clear()
        lastGateAlertEpochByKey.clear()
    }

    /**
     * Distance in meters between coordinates.
     */
    fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return (r * c).toInt()
    }
}
