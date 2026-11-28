package com.example.util

import com.example.data.model.ManeuverType
import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import java.util.TimeZone

data class RouteStep(
    val stepIndex: Int,
    val maneuver: ManeuverType,
    val instruction: String,
    val streetName: String,
    val distanceMeters: Int,
    val isInsideZtl: Boolean = false,
    val ztlZoneName: String? = null
)

data class RouteCalculationResult(
    val polylinePoints: List<LatLng>,
    val steps: List<RouteStep>,
    val intersectingZtlZones: List<ZtlZone>,
    val isCrossingActiveZtl: Boolean,
    val totalDistanceMeters: Int,
    val etaMinutes: Int,
    val fuelReport: FuelEfficiencyReport? = null
)

/**
 * Calculates realistic turn-by-turn navigation paths and polyline overlays
 * between the user's location and selected destination, evaluating ZTL zone intersections,
 * optimizing fuel and energy consumption, and flagging specific restricted segments.
 */
object DestinationRouteHelper {

    suspend fun calculateRouteAsync(
        origin: LatLng,
        destination: LatLng,
        destTitle: String,
        ztlZones: List<ZtlZone>,
        trafficEtaService: TrafficEtaService = TrafficEtaService(),
        calendar: Calendar = Calendar.getInstance(),
        optimizationMode: RouteOptimizationMode = RouteOptimizationMode.ECO_FRIENDLY,
        avoidZtl: Boolean = true,
        fuelType: com.example.data.model.VehicleFuelType = com.example.data.model.VehicleFuelType.HYBRID
    ): RouteCalculationResult {
        val baseCalc = calculateRoute(
            origin = origin,
            destination = destination,
            destTitle = destTitle,
            ztlZones = ztlZones,
            calendar = calendar,
            optimizationMode = optimizationMode,
            avoidZtl = avoidZtl,
            fuelType = fuelType
        )
        // Only query OSRM when we aren't actively detouring around an intersecting ZTL or validate OSRM vs ZTL
        val osrm = trafficEtaService.fetchOsrmDrivingRoute(origin, destination) ?: return baseCalc
        val osrmCrossesActiveZtl = osrm.polylinePoints.any { pt ->
            ztlZones.any { zone -> zone.isCurrentlyActive(calendar) && zone.isPointInside(pt) }
        }
        // If anti-ZTL is active and the raw OSRM line cuts straight through an active ZTL while our bypass avoided it, keep the safe bypass
        if (avoidZtl && osrmCrossesActiveZtl && !baseCalc.isCrossingActiveZtl) {
            return baseCalc
        }

        val intersectingZones = ztlZones.filter { zone ->
            osrm.polylinePoints.any { pt -> zone.isPointInside(pt) }
        }
        val activeZtlName = ztlZones.firstOrNull { it.isCurrentlyActive(calendar) }?.name
        val fuelReport = FuelOptimizationEngine.calculateFuelReport(
            distanceMeters = osrm.totalDistanceMeters,
            isCrossingActiveZtl = osrmCrossesActiveZtl,
            avoidedZtlName = activeZtlName,
            mode = optimizationMode,
            fuelType = fuelType
        )
        val steps = if (osrm.steps.isNotEmpty()) {
            osrm.steps.take(12).mapIndexed { idx, s ->
                val activeZoneInStep = ztlZones.firstOrNull { zone ->
                    zone.isCurrentlyActive(calendar) && zone.isPointInside(s.location)
                }
                val m = when {
                    activeZoneInStep != null -> ManeuverType.AVOID_ZTL_DETOUR
                    s.maneuverType == "depart" -> ManeuverType.DEPART
                    s.maneuverType == "arrive" -> ManeuverType.ARRIVE_DESTINATION
                    s.maneuverModifier.contains("right") -> ManeuverType.TURN_RIGHT
                    s.maneuverModifier.contains("left") -> ManeuverType.TURN_LEFT
                    else -> ManeuverType.CONTINUE_STRAIGHT
                }
                RouteStep(
                    stepIndex = idx,
                    maneuver = m,
                    instruction = s.instruction,
                    streetName = s.streetName,
                    distanceMeters = s.distanceMeters,
                    isInsideZtl = activeZoneInStep != null,
                    ztlZoneName = activeZoneInStep?.name
                )
            }
        } else baseCalc.steps

        return RouteCalculationResult(
            polylinePoints = osrm.polylinePoints,
            steps = steps,
            intersectingZtlZones = intersectingZones,
            isCrossingActiveZtl = osrmCrossesActiveZtl,
            totalDistanceMeters = osrm.totalDistanceMeters,
            etaMinutes = (osrm.totalDurationSeconds / 60).coerceAtLeast(1),
            fuelReport = fuelReport
        )
    }

    fun calculateRoute(
        origin: LatLng,
        destination: LatLng,
        destTitle: String,
        ztlZones: List<ZtlZone>,
        calendar: Calendar = Calendar.getInstance(),
        optimizationMode: RouteOptimizationMode = RouteOptimizationMode.ECO_FRIENDLY,
        avoidZtl: Boolean = true,
        fuelType: com.example.data.model.VehicleFuelType = com.example.data.model.VehicleFuelType.HYBRID
    ): RouteCalculationResult {
        val (polyline, isCrossingActiveFromEngine) = FuelOptimizationEngine.computeEcoOptimizedPath(
            origin = origin,
            destination = destination,
            ztlZones = ztlZones,
            calendar = calendar,
            forceAvoidZtl = avoidZtl
        )

        var totalDistance = 0
        for (i in 0 until (polyline.size - 1)) {
            totalDistance += ZtlLiveMonitorService.calculateDistanceMeters(
                polyline[i].latitude, polyline[i].longitude,
                polyline[i + 1].latitude, polyline[i + 1].longitude
            )
        }

        val intersectingZones = mutableSetOf<ZtlZone>()
        var isCrossingActive = isCrossingActiveFromEngine

        for (pt in polyline) {
            for (zone in ztlZones) {
                if (zone.isPointInside(pt)) {
                    intersectingZones.add(zone)
                    if (zone.isCurrentlyActive(calendar)) {
                        isCrossingActive = true
                    }
                }
            }
        }

        val avoidedZtlZone = ztlZones.firstOrNull { it.isCurrentlyActive(calendar) }?.name

        val fuelReport = FuelOptimizationEngine.calculateFuelReport(
            distanceMeters = totalDistance,
            isCrossingActiveZtl = isCrossingActive,
            avoidedZtlName = avoidedZtlZone,
            mode = optimizationMode,
            fuelType = fuelType
        )

        val steps = mutableListOf<RouteStep>()
        val streetNames = listOf(
            "Arteria Principale",
            "Asse di Scorrimento",
            "Corridoio Anti-ZTL",
            "Viale di Avvicinamento",
            destTitle
        )
        val maneuvers = listOf(
            ManeuverType.DEPART,
            ManeuverType.CONTINUE_STRAIGHT,
            ManeuverType.TURN_RIGHT,
            ManeuverType.TURN_LEFT,
            ManeuverType.SLIGHT_RIGHT,
            ManeuverType.ARRIVE_DESTINATION
        )

        for (i in 0 until (polyline.size - 1)) {
            val startPt = polyline[i]
            val endPt = polyline[i + 1]
            val stepDist = ZtlLiveMonitorService.calculateDistanceMeters(
                startPt.latitude, startPt.longitude,
                endPt.latitude, endPt.longitude
            )

            val street = streetNames[i % streetNames.size]
            val maneuver = maneuvers[i.coerceAtMost(maneuvers.size - 1)]

            val activeZoneInStep = ztlZones.firstOrNull { zone ->
                (zone.isPointInside(startPt) || zone.isPointInside(endPt)) && zone.isCurrentlyActive(calendar)
            }

            val instruction = when {
                i == 0 -> "Parti dalla tua posizione GPS verso $destTitle ($stepDist m)"
                i == polyline.size - 2 -> "Arrivo a $destTitle: verifica stalli disponibili"
                activeZoneInStep != null -> "⚠️ ATTENZIONE: Questo tratto entra in ${activeZoneInStep.name}! Varco attivo."
                maneuver == ManeuverType.TURN_RIGHT -> "Tra $stepDist m svolta a destra ($street)"
                maneuver == ManeuverType.TURN_LEFT -> "Tra $stepDist m svolta a sinistra ($street)"
                else -> "Prosegui dritto su $street per $stepDist m"
            }

            steps.add(
                RouteStep(
                    stepIndex = i,
                    maneuver = if (activeZoneInStep != null) ManeuverType.AVOID_ZTL_DETOUR else maneuver,
                    instruction = instruction,
                    streetName = street,
                    distanceMeters = stepDist,
                    isInsideZtl = activeZoneInStep != null,
                    ztlZoneName = activeZoneInStep?.name
                )
            )
        }

        val estimatedMinutes = if (totalDistance > 10000) {
            (totalDistance / 900).coerceAtLeast(10)
        } else {
            (totalDistance / 420).coerceIn(2, 60)
        }

        return RouteCalculationResult(
            polylinePoints = polyline,
            steps = steps,
            intersectingZtlZones = intersectingZones.toList(),
            isCrossingActiveZtl = isCrossingActive,
            totalDistanceMeters = totalDistance,
            etaMinutes = estimatedMinutes,
            fuelReport = fuelReport
        )
    }
}
