package com.example.util

import com.example.data.model.ActiveNavigationSession
import com.example.data.model.DepartureSignal
import com.example.data.model.ManeuverType
import com.example.data.model.MultiModalRouteSummary
import com.example.data.model.NavigationStep
import com.example.data.model.NavigationTravelMode
import com.example.data.model.RoadRouteInfo
import com.example.data.model.TrafficCondition
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlGate
import com.google.android.gms.maps.model.LatLng
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

import com.example.data.model.ZtlRouteBreachWarning
import com.example.data.model.ZtlZone

object SmartNavigatorEngine {

    // Rome Termini Central Reference
    val TERMINI_CENTER = LatLng(41.8992, 12.5028)

    // Known Roman ZTL Gates
    private val ZTL_GATES = listOf(
        ZtlGate("Varco Via Cavour", "Via Cavour alt. Via Farini", 41.8978, 12.4984, "06:30 - 18:00 (Lun-Ven)", true),
        ZtlGate("Varco Via Giolitti", "Via Giolitti alt. Via di Santa Bibiana", 41.8960, 12.5090, "Vigile / Telecamera notturna", true),
        ZtlGate("Varco San Lorenzo (Tiburtina)", "Via Tiburtina alt. Piazzale Verano", 41.9008, 12.5180, "21:00 - 03:00 (Ven-Sab)", true)
    )

    fun checkRouteZtlBreach(
        origin: LatLng?,
        destinationName: String,
        destinationLocation: LatLng,
        avoidZtl: Boolean,
        permitType: VehiclePermitType,
        licensePlate: String,
        vehicleModel: String = "Veicolo",
        isPermitActive: Boolean = true,
        calendar: java.util.Calendar = java.util.Calendar.getInstance(),
        emissionClass: com.example.data.model.VehicleEmissionClass = com.example.data.model.VehicleEmissionClass.EURO_6_EV,
        fuelType: com.example.data.model.VehicleFuelType = com.example.data.model.VehicleFuelType.HYBRID,
        ztlZones: List<ZtlZone>? = null
    ): ZtlRouteBreachWarning? {
        val start = origin ?: destinationLocation
        val candidateZones = ztlZones ?: (
            ZtlZone.getZtlZonesNear(start, 20.0) + ZtlZone.getZtlZonesNear(destinationLocation, 20.0)
        ).distinctBy { it.id }

        if (candidateZones.isEmpty()) return null

        val waypoints = generateCorridorWaypoints(start, destinationLocation, avoidZtl)

        for (zone in candidateZones) {
            val isRestricted = if (!isPermitActive) {
                zone.isCurrentlyActive(calendar) || !zone.isVehicleEmissionAllowed(emissionClass, fuelType)
            } else {
                zone.isAccessRestrictedFor(permitType, calendar, emissionClass, fuelType)
            }
            if (!isRestricted) continue

            val breachPt = waypoints.firstOrNull { pt ->
                zone.isPointInside(pt) || zone.gates.any { gate ->
                    calculateDistanceMeters(pt, LatLng(gate.latitude, gate.longitude)) < 110
                }
            } ?: if (zone.isPointInside(destinationLocation)) destinationLocation else null

            if (breachPt != null) {
                val nearestGate = zone.gates.minByOrNull { gate ->
                    calculateDistanceMeters(breachPt, LatLng(gate.latitude, gate.longitude))
                }
                val gateName = nearestGate?.name ?: "Varco ZTL ${zone.name}"
                return ZtlRouteBreachWarning(
                    zoneId = zone.id,
                    zoneName = zone.name,
                    gateName = gateName,
                    licensePlate = licensePlate,
                    vehicleModel = vehicleModel,
                    permitUsed = permitType,
                    isPermitActive = isPermitActive,
                    activeSchedule = zone.dayActiveSchedule,
                    fineInfo = zone.fineInfo,
                    destinationName = destinationName,
                    breachLocation = breachPt,
                    isRerouteAvailable = true
                )
            }
        }
        return null
    }

    fun createRoute(
        origin: LatLng?,
        destinationId: String,
        destinationName: String,
        destinationAddress: String,
        destinationLocation: LatLng,
        parkingProbability: Int = 85,
        avoidZtl: Boolean = true,
        permitType: VehiclePermitType = VehiclePermitType.NONE,
        licensePlate: String = "",
        vehicleModel: String = "Veicolo",
        isPermitActive: Boolean = true,
        activeSignals: List<DepartureSignal> = emptyList(),
        fuelType: com.example.data.model.VehicleFuelType = com.example.data.model.VehicleFuelType.HYBRID,
        emissionClass: com.example.data.model.VehicleEmissionClass = com.example.data.model.VehicleEmissionClass.EURO_6_EV,
        realRoutePolyline: List<LatLng>? = null,
        realRouteSteps: List<OsrmStep>? = null,
        ztlZones: List<ZtlZone>? = null,
        travelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
        precomputedSummary: MultiModalRouteSummary? = null
    ): ActiveNavigationSession {
        val start = origin ?: TERMINI_CENTER
        val nearbyZones = ztlZones ?: (
            ZtlZone.getZtlZonesNear(start, 20.0) + ZtlZone.getZtlZonesNear(destinationLocation, 20.0)
        ).distinctBy { it.id }

        val effectiveSummary = precomputedSummary ?: if (travelMode != NavigationTravelMode.DRIVE) {
            MultiModalRoutingService().synthesizeFallbackRoute(
                origin = start,
                destination = destinationLocation,
                destinationName = destinationName,
                mode = travelMode,
                ztlZones = nearbyZones,
                avoidZtlForDrive = avoidZtl
            )
        } else null

        val waypoints = when {
            effectiveSummary != null && effectiveSummary.polylinePoints.size >= 2 -> effectiveSummary.polylinePoints
            !realRoutePolyline.isNullOrEmpty() && realRoutePolyline.size >= 2 -> realRoutePolyline
            else -> generateCorridorWaypoints(start, destinationLocation, avoidZtl)
        }

        val steps = when {
            effectiveSummary != null && effectiveSummary.steps.isNotEmpty() -> effectiveSummary.steps
            !realRouteSteps.isNullOrEmpty() -> convertOsrmStepsToNavigationSteps(realRouteSteps, destinationName, destinationAddress, avoidZtl, nearbyZones)
            else -> generateNavigationSteps(waypoints, destinationName, destinationAddress, avoidZtl, nearbyZones)
        }

        val totalDist = (effectiveSummary?.distanceMeters ?: steps.sumOf { it.distanceMeters }).coerceAtLeast(
            calculateDistanceMeters(start, destinationLocation)
        )
        val totalSec = ((effectiveSummary?.durationMinutes?.times(60)) ?: steps.sumOf { it.durationSeconds }).coerceAtLeast(60)

        val isDriveMode = travelMode == NavigationTravelMode.DRIVE
        val nearbyGates = nearbyZones.flatMap { it.gates } +
            if (nearbyZones.any { it.id == "centro_storico" }) ZTL_GATES else emptyList()

        val upcomingGate = if (isDriveMode && avoidZtl) {
            nearbyGates.firstOrNull { gate ->
                calculateDistanceMeters(start, LatLng(gate.latitude, gate.longitude)) < 500
            }
        } else null

        val breachWarning = if (isDriveMode) {
            checkRouteZtlBreach(
                origin = start,
                destinationName = destinationName,
                destinationLocation = destinationLocation,
                avoidZtl = avoidZtl,
                permitType = permitType,
                licensePlate = licensePlate,
                vehicleModel = vehicleModel,
                isPermitActive = isPermitActive,
                emissionClass = emissionClass,
                fuelType = fuelType,
                ztlZones = nearbyZones
            )
        } else null

        val nearbyFreeSpot = if (isDriveMode) {
            activeSignals.firstOrNull { sig ->
                waypoints.any { pt ->
                    calculateDistanceMeters(pt, LatLng(sig.latitude, sig.longitude)) < 280
                }
            }
        } else null

        val activeZtlName = breachWarning?.zoneName
            ?: if (isDriveMode && avoidZtl) nearbyZones.firstOrNull { it.isCurrentlyActive() }?.name else null

        val fuelReport = if (isDriveMode) {
            FuelOptimizationEngine.calculateFuelReport(
                distanceMeters = totalDist,
                isCrossingActiveZtl = breachWarning != null,
                avoidedZtlName = activeZtlName,
                mode = if (avoidZtl) RouteOptimizationMode.ECO_FRIENDLY else RouteOptimizationMode.FASTEST,
                fuelType = fuelType
            )
        } else null

        val resolvedRoadInfo = effectiveSummary?.roadInfo ?: if (isDriveMode) {
            RoadRouteInfo(
                primaryRoadName = destinationAddress.ifBlank { "Rete Urbana" },
                roadClass = if (totalDist > 4500) "Arteria Principale" else "Strada Urbana",
                speedLimitKmh = steps.firstOrNull()?.roadSpeedLimitKmh ?: 50,
                surfaceType = "Asfalto urbano",
                tollRequired = false,
                ztlCamerasCount = if (breachWarning != null) 1 else 0,
                trafficCondition = TrafficCondition.MODERATE,
                trafficDelayMinutes = if (avoidZtl) 1 else 0,
                activeTrafficNotice = if (avoidZtl) "Corridoio protetto anti-ZTL" else "Verifica varchi sul percorso"
            )
        } else null

        return ActiveNavigationSession(
            destinationId = destinationId,
            destinationName = destinationName,
            destinationAddress = destinationAddress,
            destinationLocation = destinationLocation,
            totalDistanceMeters = totalDist,
            initialDurationSeconds = totalSec,
            routePolyline = waypoints,
            steps = steps,
            currentStepIndex = 0,
            remainingDistanceMeters = totalDist,
            remainingDurationSeconds = totalSec,
            currentSpeedKmh = travelMode.defaultSpeedKmh,
            currentVehicleLocation = start,
            isVoiceEnabled = true,
            avoidZtlEnabled = if (isDriveMode) avoidZtl else false,
            permitType = permitType,
            licensePlate = licensePlate,
            isUnauthorizedZtlRouteBreach = breachWarning != null,
            unauthorizedZtlBreachZoneName = breachWarning?.zoneName,
            upcomingZtlGateWarning = upcomingGate,
            ztlCameraCountdownMeters = if (upcomingGate != null) 240 else null,
            destinationParkingProbability = parkingProbability,
            liveFreeSpotNearbyAlert = nearbyFreeSpot,
            isArrived = false,
            fuelReport = fuelReport,
            travelMode = travelMode,
            transitLegs = effectiveSummary?.transitLegs.orEmpty(),
            roadInfo = resolvedRoadInfo,
            ecoMetrics = effectiveSummary?.ecoMetrics,
            dataSourceLabel = effectiveSummary?.dataSourceLabel ?: "ParkPulse Smart Navigator"
        )
    }

    private fun convertOsrmStepsToNavigationSteps(
        osrmSteps: List<OsrmStep>,
        destName: String,
        destAddress: String,
        avoidZtl: Boolean,
        nearbyZones: List<ZtlZone>
    ): List<NavigationStep> {
        return osrmSteps.take(14).mapIndexed { index, step ->
            val maneuver = when {
                step.maneuverType.equals("depart", true) -> ManeuverType.DEPART
                step.maneuverType.equals("arrive", true) -> ManeuverType.ARRIVE_DESTINATION
                step.maneuverModifier.contains("right", true) -> ManeuverType.TURN_RIGHT
                step.maneuverModifier.contains("left", true) -> ManeuverType.TURN_LEFT
                else -> ManeuverType.CONTINUE_STRAIGHT
            }
            val nearbyGate = nearbyZones.flatMap { it.gates }.firstOrNull { gate ->
                calculateDistanceMeters(step.location, LatLng(gate.latitude, gate.longitude)) < 250
            }
            val hazard = when {
                avoidZtl && nearbyGate != null -> "🛡️ Varco ${nearbyGate.name} monitorato lungo l'asse"
                maneuver == ManeuverType.ARRIVE_DESTINATION -> "Destinazione raggiunta: verifica la disponibilità stalli"
                else -> "Percorso ottimizzato in tempo reale"
            }
            NavigationStep(
                stepIndex = index,
                maneuver = if (avoidZtl && nearbyGate != null && maneuver != ManeuverType.DEPART && maneuver != ManeuverType.ARRIVE_DESTINATION) {
                    ManeuverType.AVOID_ZTL_DETOUR
                } else maneuver,
                instruction = if (maneuver == ManeuverType.ARRIVE_DESTINATION) {
                    "Sei arrivato a destinazione: $destName"
                } else step.instruction,
                streetName = step.streetName.ifBlank { destAddress },
                distanceMeters = step.distanceMeters.coerceAtLeast(30),
                durationSeconds = step.durationSeconds.coerceAtLeast(8),
                waypoint = step.location,
                voiceInstruction = if (maneuver == ManeuverType.ARRIVE_DESTINATION) {
                    "Sei arrivato a destinazione in $destName."
                } else step.instruction,
                isAntiZtlSafeManeuver = avoidZtl && nearbyGate != null,
                nearbyZtlGateWarning = nearbyGate,
                roadSpeedLimitKmh = 50,
                roadHazardNote = hazard
            )
        }
    }

    private fun generateCorridorWaypoints(
        start: LatLng,
        dest: LatLng,
        avoidZtl: Boolean
    ): List<LatLng> {
        val points = mutableListOf<LatLng>()
        points.add(start)

        val dLat = dest.latitude - start.latitude
        val dLng = dest.longitude - start.longitude

        if (avoidZtl) {
            val corridorPt1 = LatLng(start.latitude + (dLat * 0.25), start.longitude + (dLng * 0.15))
            val safeDetourPt = LatLng(start.latitude + (dLat * 0.55), start.longitude + (dLng * 0.45) + 0.0008)
            val corridorPt2 = LatLng(start.latitude + (dLat * 0.85), start.longitude + (dLng * 0.80))
            points.add(corridorPt1)
            points.add(safeDetourPt)
            points.add(corridorPt2)
        } else {
            val mid1 = LatLng(start.latitude + (dLat * 0.33), start.longitude + (dLng * 0.25))
            val mid2 = LatLng(start.latitude + (dLat * 0.66), start.longitude + (dLng * 0.75))
            points.add(mid1)
            points.add(mid2)
        }

        points.add(dest)
        return points
    }

    private fun findNearestStreetName(location: LatLng): String {
        val knownStreets = listOf(
            Triple(LatLng(41.8992, 12.5028), 180, "Piazza dei Cinquecento"),
            Triple(LatLng(41.8965, 12.5050), 220, "Via Giovanni Giolitti"),
            Triple(LatLng(41.9020, 12.5010), 220, "Via Marsala"),
            Triple(LatLng(41.8978, 12.4984), 220, "Via Cavour"),
            Triple(LatLng(41.8955, 12.5040), 220, "Via Principe Amedeo"),
            Triple(LatLng(41.8948, 12.5060), 250, "Piazza Vittorio Emanuele II"),
            Triple(LatLng(41.8990, 12.4910), 250, "Via Nazionale"),
            Triple(LatLng(41.8920, 12.4700), 300, "Viale Trastevere")
        )
        val match = knownStreets.minByOrNull { calculateDistanceMeters(location, it.first) }
        return if (match != null && calculateDistanceMeters(location, match.first) < 350) {
            match.third
        } else {
            "La tua posizione GPS"
        }
    }

    private fun generateNavigationSteps(
        waypoints: List<LatLng>,
        destName: String,
        destAddress: String,
        avoidZtl: Boolean,
        nearbyZones: List<ZtlZone> = emptyList()
    ): List<NavigationStep> {
        val steps = mutableListOf<NavigationStep>()
        val startLocation = waypoints.first()
        val originStreet = findNearestStreetName(startLocation)
        val startInstruction = if (originStreet == "La tua posizione GPS") {
            "Parti dalla tua posizione GPS verso $destName"
        } else {
            "Parti da $originStreet verso $destName"
        }

        val dist01 = if (waypoints.size > 1) calculateDistanceMeters(waypoints[0], waypoints[1]).coerceAtLeast(90) else 120
        val dist12 = if (waypoints.size > 2) calculateDistanceMeters(waypoints[1], waypoints[2]).coerceAtLeast(150) else 250
        val dist23 = if (waypoints.size > 3) calculateDistanceMeters(waypoints[2], waypoints[3]).coerceAtLeast(120) else 200

        steps.add(
            NavigationStep(
                stepIndex = 0,
                maneuver = ManeuverType.DEPART,
                instruction = startInstruction,
                streetName = originStreet,
                distanceMeters = dist01,
                durationSeconds = (dist01 / 8).coerceAtLeast(15),
                waypoint = startLocation,
                voiceInstruction = "$startInstruction. Procedi sul percorso evidenziato.",
                roadSpeedLimitKmh = 50,
                roadHazardNote = "Attenzione al traffico urbano e attraversamenti pedonali"
            )
        )

        val intermediateStreet = "Asse Principale verso $destAddress"
        steps.add(
            NavigationStep(
                stepIndex = 1,
                maneuver = ManeuverType.TURN_RIGHT,
                instruction = "Tra ${dist01}m svolta a destra lungo il percorso",
                streetName = intermediateStreet,
                distanceMeters = dist12,
                durationSeconds = (dist12 / 8).coerceAtLeast(20),
                waypoint = waypoints.getOrElse(1) { startLocation },
                voiceInstruction = "Tra ${dist01} metri svolta a destra verso $destAddress.",
                roadSpeedLimitKmh = 50,
                roadHazardNote = "Flusso stradale scorrevole"
            )
        )

        val nearbyGate = nearbyZones.flatMap { it.gates }.firstOrNull()
        if (avoidZtl && nearbyZones.isNotEmpty()) {
            steps.add(
                NavigationStep(
                    stepIndex = 2,
                    maneuver = ManeuverType.AVOID_ZTL_DETOUR,
                    instruction = "Mantieni il corridoio esterno anti-ZTL",
                    streetName = "Corridoio Esterno Sicuro",
                    distanceMeters = dist23,
                    durationSeconds = (dist23 / 7).coerceAtLeast(25),
                    waypoint = waypoints.getOrElse(2) { waypoints.last() },
                    voiceInstruction = "Percorso protetto anti-varco attivo. Nessuna zona a traffico limitato attraversata.",
                    isAntiZtlSafeManeuver = true,
                    nearbyZtlGateWarning = nearbyGate,
                    roadSpeedLimitKmh = 30,
                    roadHazardNote = "🛡️ Varchi ZTL evitati: transito sicuro"
                )
            )
        } else {
            steps.add(
                NavigationStep(
                    stepIndex = 2,
                    maneuver = ManeuverType.CONTINUE_STRAIGHT,
                    instruction = "Prosegui dritto verso $destAddress",
                    streetName = destAddress,
                    distanceMeters = dist23,
                    durationSeconds = (dist23 / 8).coerceAtLeast(25),
                    waypoint = waypoints.getOrElse(2) { waypoints.last() },
                    voiceInstruction = "Prosegui dritto sul percorso principale verso $destName.",
                    roadSpeedLimitKmh = 50,
                    roadHazardNote = "Strada ad alta percorrenza"
                )
            )
        }

        val finalApproachDist = if (waypoints.size >= 2) {
            calculateDistanceMeters(waypoints[waypoints.size - 2], waypoints.last()).coerceAtLeast(80)
        } else 140
        steps.add(
            NavigationStep(
                stepIndex = steps.size,
                maneuver = ManeuverType.TURN_LEFT,
                instruction = "In avvicinamento a $destAddress",
                streetName = destAddress,
                distanceMeters = finalApproachDist,
                durationSeconds = (finalApproachDist / 6).coerceAtLeast(15),
                waypoint = waypoints.getOrElse(waypoints.size - 2) { waypoints.last() },
                voiceInstruction = "In avvicinamento alla sosta in $destAddress. Rallenta e cerca uno stallo.",
                roadSpeedLimitKmh = 30,
                roadHazardNote = "Verifica strisce blu, bianche o posti riservati"
            )
        )

        steps.add(
            NavigationStep(
                stepIndex = steps.size,
                maneuver = ManeuverType.ARRIVE_DESTINATION,
                instruction = "Sei arrivato a destinazione: $destName",
                streetName = destAddress,
                distanceMeters = 60,
                durationSeconds = 15,
                waypoint = waypoints.last(),
                voiceInstruction = "Sei arrivato a destinazione in $destName.",
                roadSpeedLimitKmh = 30,
                roadHazardNote = "Ricorda di salvare il punto di sosta in ParkPulse"
            )
        )

        return steps
    }

    fun advanceStep(
        session: ActiveNavigationSession,
        activeSignals: List<DepartureSignal>
    ): ActiveNavigationSession {
        val nextIndex = session.currentStepIndex + 1
        if (nextIndex >= session.steps.size) {
            return session.copy(
                currentStepIndex = session.steps.lastIndex,
                remainingDistanceMeters = 0,
                remainingDurationSeconds = 0,
                currentSpeedKmh = 0,
                isArrived = true,
                currentVehicleLocation = session.destinationLocation
            )
        }

        val remainingSteps = session.steps.drop(nextIndex)
        val remDist = remainingSteps.sumOf { it.distanceMeters }
        val remSec = remainingSteps.sumOf { it.durationSeconds }
        val nextStep = session.steps[nextIndex]

        val nearbySpot = activeSignals.firstOrNull { sig ->
            calculateDistanceMeters(nextStep.waypoint, LatLng(sig.latitude, sig.longitude)) < 260
        }

        val modeSpeed = when (session.travelMode) {
            NavigationTravelMode.DRIVE -> if (nextStep.maneuver == ManeuverType.ARRIVE_DESTINATION) 12 else (30..48).random()
            NavigationTravelMode.TRAIN -> if (nextStep.maneuver == ManeuverType.WALK_CROSSWALK) 5 else 62
            NavigationTravelMode.BUS -> if (nextStep.maneuver == ManeuverType.WALK_CROSSWALK) 5 else 24
            NavigationTravelMode.BIKE -> 19
            NavigationTravelMode.WALK -> 5
        }

        return session.copy(
            currentStepIndex = nextIndex,
            remainingDistanceMeters = remDist,
            remainingDurationSeconds = remSec,
            currentVehicleLocation = nextStep.waypoint,
            currentSpeedKmh = modeSpeed,
            liveFreeSpotNearbyAlert = if (session.travelMode == NavigationTravelMode.DRIVE) nearbySpot else null,
            isArrived = false
        )
    }

    fun rerouteAvoidZtl(
        session: ActiveNavigationSession,
        avoidZtl: Boolean,
        activeSignals: List<DepartureSignal>
    ): ActiveNavigationSession {
        return createRoute(
            origin = session.currentVehicleLocation,
            destinationId = session.destinationId,
            destinationName = session.destinationName,
            destinationAddress = session.destinationAddress,
            destinationLocation = session.destinationLocation,
            parkingProbability = session.destinationParkingProbability,
            avoidZtl = avoidZtl,
            permitType = session.permitType,
            licensePlate = session.licensePlate,
            activeSignals = activeSignals,
            travelMode = session.travelMode
        )
    }

    fun rerouteToFreeSpot(
        session: ActiveNavigationSession,
        spotSignal: DepartureSignal
    ): ActiveNavigationSession {
        return createRoute(
            origin = session.currentVehicleLocation,
            destinationId = spotSignal.id,
            destinationName = spotSignal.microAreaName,
            destinationAddress = spotSignal.streetName,
            destinationLocation = LatLng(spotSignal.latitude, spotSignal.longitude),
            parkingProbability = 96,
            avoidZtl = session.avoidZtlEnabled,
            permitType = session.permitType,
            licensePlate = session.licensePlate,
            activeSignals = emptyList(),
            travelMode = session.travelMode
        )
    }

    /**
     * Updates the active navigation session continuously from real GPS fixes (Maps/Waze follow-me behavior):
     * - Moves the vehicle marker & camera bearing smoothly along the real GPS fix
     * - Dynamically recalculates remaining distance and ETA
     * - Auto-advances maneuvers when approaching a step waypoint (< 45m)
     * - Auto-completes arrival when within 35m of destination
     * - Flags off-route when > 110m away from the active polyline so ViewModel can reroute
     */
    fun updateNavigationWithLiveGps(
        session: ActiveNavigationSession,
        liveLocation: LatLng,
        liveSpeedKmh: Int,
        liveBearingDegrees: Float?,
        accuracyMeters: Float?,
        activeSignals: List<DepartureSignal>
    ): ActiveNavigationSession {
        if (session.isArrived) {
            return session.copy(
                currentVehicleLocation = liveLocation,
                currentSpeedKmh = liveSpeedKmh.coerceAtLeast(0),
                gpsAccuracyMeters = accuracyMeters
            )
        }

        val resolvedBearing = when {
            liveBearingDegrees != null && liveBearingDegrees > 0f -> liveBearingDegrees
            calculateDistanceMeters(session.currentVehicleLocation, liveLocation) >= 3 ->
                computeBearingDegrees(session.currentVehicleLocation, liveLocation)
            else -> session.currentBearingDegrees
        }

        val distToDest = calculateDistanceMeters(liveLocation, session.destinationLocation)
        if (distToDest <= 35) {
            val arriveIdx = session.steps.indexOfLast { it.maneuver == ManeuverType.ARRIVE_DESTINATION }
                .takeIf { it >= 0 } ?: session.steps.lastIndex
            return session.copy(
                currentStepIndex = arriveIdx.coerceAtLeast(0),
                remainingDistanceMeters = 0,
                remainingDurationSeconds = 0,
                currentSpeedKmh = 0,
                currentVehicleLocation = liveLocation,
                currentBearingDegrees = resolvedBearing,
                gpsAccuracyMeters = accuracyMeters,
                isOffRoute = false,
                isArrived = true
            )
        }

        // Advance step if vehicle reached or passed current maneuver waypoint
        var updatedIndex = session.currentStepIndex
        while (updatedIndex < session.steps.lastIndex) {
            val nextTargetStep = session.steps[updatedIndex + 1]
            val distToNext = calculateDistanceMeters(liveLocation, nextTargetStep.waypoint)
            if (distToNext <= 45) {
                updatedIndex++
            } else {
                break
            }
        }

        val effectiveSpeedKmh = if (liveSpeedKmh >= 4) liveSpeedKmh else session.travelMode.defaultSpeedKmh
        val speedMetersPerSec = (effectiveSpeedKmh * 1000.0 / 3600.0).coerceAtLeast(1.4)
        val remainingSeconds = (distToDest / speedMetersPerSec).toInt().coerceAtLeast(10)

        val polylineDist = computeMinDistanceToPolylineMeters(liveLocation, session.routePolyline)
        val isOffRoute = session.routePolyline.size >= 2 && polylineDist > 110

        val nearbyFreeSpot = if (session.travelMode == NavigationTravelMode.DRIVE) {
            activeSignals.firstOrNull { sig ->
                calculateDistanceMeters(liveLocation, LatLng(sig.latitude, sig.longitude)) < 260
            } ?: session.liveFreeSpotNearbyAlert
        } else null

        val nearbyGate = if (session.travelMode == NavigationTravelMode.DRIVE && session.avoidZtlEnabled) {
            ZTL_GATES.minByOrNull { gate ->
                calculateDistanceMeters(liveLocation, LatLng(gate.latitude, gate.longitude))
            }?.takeIf { gate ->
                calculateDistanceMeters(liveLocation, LatLng(gate.latitude, gate.longitude)) <= 450
            }
        } else session.upcomingZtlGateWarning

        val gateCountdown = nearbyGate?.let {
            calculateDistanceMeters(liveLocation, LatLng(it.latitude, it.longitude))
        }

        return session.copy(
            currentStepIndex = updatedIndex,
            remainingDistanceMeters = distToDest,
            remainingDurationSeconds = remainingSeconds,
            currentSpeedKmh = liveSpeedKmh.coerceAtLeast(0),
            currentVehicleLocation = liveLocation,
            currentBearingDegrees = resolvedBearing,
            gpsAccuracyMeters = accuracyMeters,
            isOffRoute = isOffRoute,
            upcomingZtlGateWarning = nearbyGate,
            ztlCameraCountdownMeters = gateCountdown,
            liveFreeSpotNearbyAlert = nearbyFreeSpot
        )
    }

    fun computeMinDistanceToPolylineMeters(point: LatLng, polyline: List<LatLng>): Int {
        if (polyline.isEmpty()) return 0
        return polyline.minOf { calculateDistanceMeters(point, it) }
    }

    fun computeBearingDegrees(from: LatLng, to: LatLng): Float {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val raw = Math.toDegrees(atan2(y, x)).toFloat()
        return (raw + 360f) % 360f
    }

    fun calculateDistanceMeters(pos1: LatLng, pos2: LatLng): Int {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(pos2.latitude - pos1.latitude)
        val dLng = Math.toRadians(pos2.longitude - pos1.longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(pos1.latitude)) * cos(Math.toRadians(pos2.latitude)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).toInt()
    }
}
