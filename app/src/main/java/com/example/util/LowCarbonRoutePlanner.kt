package com.example.util

import com.example.data.model.EcoMobilityChoice
import com.example.data.model.MicroArea
import com.example.data.model.VehicleFuelType
import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class LowCarbonStrategy(val labelIt: String, val labelEn: String) {
    AUTO_LOWEST_CO2("Minore CO₂", "Lowest CO₂"),
    PARK_AND_BIKE("Bici / Park & Bike", "Cycling / Park & Bike"),
    PARK_AND_TRANSIT("Auto + Mezzi Pubblici", "Park & Transit"),
    CAR_ECO_DIRECT("Solo Auto Eco", "Eco Car Direct")
}

enum class SegmentTransportMode(
    val labelIt: String,
    val labelEn: String,
    val co2GramsPerKm: Double,
    val avgSpeedKmh: Double
) {
    DRIVE("Auto (Corridore Eco)", "Car (Eco Corridor)", 135.0, 28.0),
    CYCLING("Bicicletta / Bike Share", "Cycling / Bike Share", 0.0, 15.0),
    PUBLIC_TRANSIT("Trasporto Pubblico", "Public Transit", 28.0, 25.0),
    WALKING("Ultimo Tratto a Piedi", "Final Walk", 0.0, 4.8)
}

data class LowCarbonRouteSegment(
    val mode: SegmentTransportMode,
    val label: String,
    val instruction: String,
    val streetHint: String,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val co2Grams: Int,
    val polylinePoints: List<LatLng>,
    val transitLineBadge: String? = null
)

data class LowCarbonRoutePlan(
    val id: String,
    val strategy: LowCarbonStrategy,
    val title: String,
    val subtitle: String,
    val segments: List<LowCarbonRouteSegment>,
    val transferHub: MicroArea? = null,
    val transferHubCoordinate: LatLng? = null,
    val transferHubName: String? = null,
    val origin: LatLng,
    val destination: LatLng,
    val destinationName: String,
    val totalDistanceMeters: Int,
    val totalDurationMinutes: Int,
    val totalCo2Grams: Int,
    val baselineCarCo2Grams: Int,
    val co2SavedGrams: Int,
    val co2ReductionPercent: Int,
    val ecoPointsBonus: Int,
    val ecoMobilityChoice: EcoMobilityChoice?,
    val avoidsActiveZtl: Boolean,
    val routePolyline: List<LatLng>
)

data class LowCarbonPlanningResult(
    val recommendedPlan: LowCarbonRoutePlan,
    val allPlans: List<LowCarbonRoutePlan>,
    val origin: LatLng,
    val destination: LatLng,
    val destinationName: String
)

/**
 * Multi-Modal Low-Carbon Route Planning Engine.
 *
 * Calculates optimal paths from an origin to a destination that actively minimize CO₂ emissions
 * by combining eco-driving corridors outside active ZTL zones with Bicycle or Public Transit legs
 * (or pure zero-emission cycling when distance <= 5.5 km). Completely location-independent.
 */
object LowCarbonRoutePlanner {

    private const val DIRECT_CYCLING_THRESHOLD_METERS = 5500
    private const val ROAD_CIRCUITY_FACTOR = 1.24

    fun planOptimalRoutes(
        origin: LatLng,
        destination: LatLng,
        destinationName: String = "Destinazione",
        candidateParkingAreas: List<MicroArea> = emptyList(),
        ztlZones: List<ZtlZone> = emptyList(),
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
        preferredStrategy: LowCarbonStrategy = LowCarbonStrategy.AUTO_LOWEST_CO2,
        isItalian: Boolean = true,
        calendar: Calendar = Calendar.getInstance()
    ): LowCarbonPlanningResult {
        val directAirMeters = ZtlLiveMonitorService.calculateDistanceMeters(
            origin.latitude, origin.longitude,
            destination.latitude, destination.longitude
        ).coerceAtLeast(350)

        val directRouteMeters = (directAirMeters * ROAD_CIRCUITY_FACTOR).roundToInt().coerceAtLeast(450)
        val activeZtlZones = ztlZones.filter { it.isCurrentlyActive(calendar) }

        val (carDirectPolyline, carCrossesActiveZtl) = FuelOptimizationEngine.computeEcoOptimizedPath(
            origin = origin,
            destination = destination,
            ztlZones = ztlZones,
            calendar = calendar,
            forceAvoidZtl = true
        )

        val carCo2PerKm = estimateCarCo2GramsPerKm(fuelType)
        val congestionPenaltyFactor = if (carCrossesActiveZtl) 1.25 else 1.0
        val baselineCarCo2Grams = ((directRouteMeters / 1000.0) * carCo2PerKm * congestionPenaltyFactor)
            .roundToInt()
            .coerceAtLeast(45)

        val bikePlan = buildCyclingOrParkAndBikePlan(
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            directAirMeters = directAirMeters,
            directRouteMeters = directRouteMeters,
            candidateParkingAreas = candidateParkingAreas,
            ztlZones = ztlZones,
            activeZtlZones = activeZtlZones,
            carCo2PerKm = carCo2PerKm,
            baselineCarCo2Grams = baselineCarCo2Grams,
            isItalian = isItalian,
            calendar = calendar
        )

        val transitPlan = buildParkAndTransitPlan(
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            directAirMeters = directAirMeters,
            directRouteMeters = directRouteMeters,
            candidateParkingAreas = candidateParkingAreas,
            ztlZones = ztlZones,
            activeZtlZones = activeZtlZones,
            carCo2PerKm = carCo2PerKm,
            baselineCarCo2Grams = baselineCarCo2Grams,
            isItalian = isItalian,
            calendar = calendar
        )

        val carEcoPlan = buildCarEcoDirectPlan(
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            routeMeters = directRouteMeters,
            polyline = carDirectPolyline,
            crossesActiveZtl = carCrossesActiveZtl,
            fuelType = fuelType,
            baselineCarCo2Grams = baselineCarCo2Grams,
            isItalian = isItalian
        )

        val allPlans = listOf(bikePlan, transitPlan, carEcoPlan)

        val recommended = when (preferredStrategy) {
            LowCarbonStrategy.PARK_AND_BIKE -> bikePlan
            LowCarbonStrategy.PARK_AND_TRANSIT -> transitPlan
            LowCarbonStrategy.CAR_ECO_DIRECT -> carEcoPlan
            LowCarbonStrategy.AUTO_LOWEST_CO2 -> {
                listOf(bikePlan, transitPlan, carEcoPlan)
                    .minWithOrNull(compareBy<LowCarbonRoutePlan> { it.totalCo2Grams }.thenBy { it.totalDurationMinutes })
                    ?: bikePlan
            }
        }

        return LowCarbonPlanningResult(
            recommendedPlan = recommended,
            allPlans = allPlans,
            origin = origin,
            destination = destination,
            destinationName = destinationName
        )
    }

    private fun buildCyclingOrParkAndBikePlan(
        origin: LatLng,
        destination: LatLng,
        destinationName: String,
        directAirMeters: Int,
        directRouteMeters: Int,
        candidateParkingAreas: List<MicroArea>,
        ztlZones: List<ZtlZone>,
        activeZtlZones: List<ZtlZone>,
        carCo2PerKm: Double,
        baselineCarCo2Grams: Int,
        isItalian: Boolean,
        calendar: Calendar
    ): LowCarbonRoutePlan {
        if (directAirMeters <= DIRECT_CYCLING_THRESHOLD_METERS) {
            val bikeDistMeters = (directAirMeters * 1.15).roundToInt().coerceAtLeast(350)
            val bikeDurationMin = ((bikeDistMeters / 1000.0) / SegmentTransportMode.CYCLING.avgSpeedKmh * 60.0)
                .roundToInt()
                .coerceAtLeast(3)
            val bikePolyline = buildCurvedSegmentPolyline(
                start = origin,
                end = destination,
                curveSign = -1.0,
                steps = 6
            )

            val segment = LowCarbonRouteSegment(
                mode = SegmentTransportMode.CYCLING,
                label = if (isItalian) "Percorso Ciclabile Diretto" else "Direct Cycling Corridor",
                instruction = if (isItalian) {
                    "Pedala verso $destinationName lungo la pista ciclabile (${formatMeters(bikeDistMeters)})"
                } else {
                    "Cycle to $destinationName via bike lane (${formatMeters(bikeDistMeters)})"
                },
                streetHint = if (isItalian) "Corsia ciclabile protetta • Zero ZTL" else "Protected bike lane • ZTL-free",
                distanceMeters = bikeDistMeters,
                durationMinutes = bikeDurationMin,
                co2Grams = 0,
                polylinePoints = bikePolyline,
                transitLineBadge = "BIKE"
            )

            return LowCarbonRoutePlan(
                id = "plan_direct_bike",
                strategy = LowCarbonStrategy.PARK_AND_BIKE,
                title = if (isItalian) "100% Bicicletta (Zero Emissioni)" else "100% Cycling (Zero Emission)",
                subtitle = if (isItalian) "Percorso diretto in bici con 0 g CO₂ e bypass ZTL" else "Direct bike trip with 0 g CO₂ & ZTL bypass",
                segments = listOf(segment),
                transferHub = null,
                transferHubCoordinate = null,
                transferHubName = null,
                origin = origin,
                destination = destination,
                destinationName = destinationName,
                totalDistanceMeters = bikeDistMeters,
                totalDurationMinutes = bikeDurationMin,
                totalCo2Grams = 0,
                baselineCarCo2Grams = baselineCarCo2Grams,
                co2SavedGrams = baselineCarCo2Grams,
                co2ReductionPercent = 100,
                ecoPointsBonus = EcoMobilityChoice.BICYCLE.ecoPointsReward,
                ecoMobilityChoice = EcoMobilityChoice.BICYCLE,
                avoidsActiveZtl = true,
                routePolyline = bikePolyline
            )
        }

        // Longer distance (> 5.5 km): Drive to outer-ring interchange hub outside active ZTL + Cycle last mile
        val selectedHub = selectBestInterchangeHub(
            origin = origin,
            destination = destination,
            candidateParkingAreas = candidateParkingAreas,
            activeZtlZones = activeZtlZones,
            preferTransitHub = false
        )
        val hubCoord = selectedHub?.let { LatLng(it.latitude, it.longitude) }
            ?: computeSyntheticInterchangePoint(origin, destination, fraction = 0.62, activeZtlZones = activeZtlZones)
        val hubName = selectedHub?.name ?: if (isItalian) "Hub Park & Bike Esterno" else "Outer Park & Bike Hub"

        val (drivePolyline, driveCrossesZtl) = FuelOptimizationEngine.computeEcoOptimizedPath(
            origin = origin,
            destination = hubCoord,
            ztlZones = ztlZones,
            calendar = calendar,
            forceAvoidZtl = true
        )
        val driveMeters = (ZtlLiveMonitorService.calculateDistanceMeters(
            origin.latitude, origin.longitude,
            hubCoord.latitude, hubCoord.longitude
        ) * 1.18).roundToInt().coerceAtLeast(400)
        val driveMinutes = ((driveMeters / 1000.0) / SegmentTransportMode.DRIVE.avgSpeedKmh * 60.0)
            .roundToInt()
            .coerceAtLeast(3)
        val driveCo2 = ((driveMeters / 1000.0) * carCo2PerKm * 0.90).roundToInt().coerceAtLeast(15)

        val bikeMeters = (ZtlLiveMonitorService.calculateDistanceMeters(
            hubCoord.latitude, hubCoord.longitude,
            destination.latitude, destination.longitude
        ) * 1.12).roundToInt().coerceAtLeast(450)
        val bikeMinutes = ((bikeMeters / 1000.0) / SegmentTransportMode.CYCLING.avgSpeedKmh * 60.0)
            .roundToInt()
            .coerceAtLeast(4)
        val bikePolyline = buildCurvedSegmentPolyline(hubCoord, destination, curveSign = -1.0, steps = 5)

        val driveSegment = LowCarbonRouteSegment(
            mode = SegmentTransportMode.DRIVE,
            label = if (isItalian) "Tratto in Auto (Fuori ZTL)" else "Drive to Interchange (ZTL-Safe)",
            instruction = if (isItalian) {
                "Guida fino a $hubName e parcheggia fuori dal centro congestionato"
            } else {
                "Drive to $hubName and park outside congested core"
            },
            streetHint = selectedHub?.streetName ?: if (isItalian) "Parcheggio scambiatore bici" else "Bike interchange lot",
            distanceMeters = driveMeters,
            durationMinutes = driveMinutes,
            co2Grams = driveCo2,
            polylinePoints = drivePolyline
        )

        val bikeSegment = LowCarbonRouteSegment(
            mode = SegmentTransportMode.CYCLING,
            label = if (isItalian) "Ultimo Miglio in Bici" else "Last-Mile Cycling",
            instruction = if (isItalian) {
                "Prosegui in bicicletta / bike-sharing fino a $destinationName (${formatMeters(bikeMeters)})"
            } else {
                "Ride bike / bike-share to $destinationName (${formatMeters(bikeMeters)})"
            },
            streetHint = if (isItalian) "Pista ciclabile • 0 g CO₂" else "Bike corridor • 0 g CO₂",
            distanceMeters = bikeMeters,
            durationMinutes = bikeMinutes,
            co2Grams = 0,
            polylinePoints = bikePolyline,
            transitLineBadge = "BIKE"
        )

        val totalDist = driveMeters + bikeMeters
        val totalDuration = driveMinutes + bikeMinutes + 2 // +2 min interchange lockup
        val co2Saved = (baselineCarCo2Grams - driveCo2).coerceAtLeast(25)
        val pctSaved = ((co2Saved.toDouble() / max(1, baselineCarCo2Grams)) * 100.0).roundToInt().coerceIn(15, 96)

        return LowCarbonRoutePlan(
            id = "plan_park_and_bike",
            strategy = LowCarbonStrategy.PARK_AND_BIKE,
            title = if (isItalian) "Park & Bike (Auto + Bici)" else "Park & Bike (Drive + Cycle)",
            subtitle = if (isItalian) "Sosta a $hubName + bici fino a destinazione" else "Park at $hubName + cycle last mile",
            segments = listOf(driveSegment, bikeSegment),
            transferHub = selectedHub,
            transferHubCoordinate = hubCoord,
            transferHubName = hubName,
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            totalDistanceMeters = totalDist,
            totalDurationMinutes = totalDuration,
            totalCo2Grams = driveCo2,
            baselineCarCo2Grams = baselineCarCo2Grams,
            co2SavedGrams = co2Saved,
            co2ReductionPercent = pctSaved,
            ecoPointsBonus = EcoMobilityChoice.BICYCLE.ecoPointsReward,
            ecoMobilityChoice = EcoMobilityChoice.BICYCLE,
            avoidsActiveZtl = !driveCrossesZtl,
            routePolyline = (drivePolyline + bikePolyline.drop(1))
        )
    }

    private fun buildParkAndTransitPlan(
        origin: LatLng,
        destination: LatLng,
        destinationName: String,
        directAirMeters: Int,
        directRouteMeters: Int,
        candidateParkingAreas: List<MicroArea>,
        ztlZones: List<ZtlZone>,
        activeZtlZones: List<ZtlZone>,
        carCo2PerKm: Double,
        baselineCarCo2Grams: Int,
        isItalian: Boolean,
        calendar: Calendar
    ): LowCarbonRoutePlan {
        val selectedHub = selectBestInterchangeHub(
            origin = origin,
            destination = destination,
            candidateParkingAreas = candidateParkingAreas,
            activeZtlZones = activeZtlZones,
            preferTransitHub = true
        )

        val hubCoord = selectedHub?.let { LatLng(it.latitude, it.longitude) }
            ?: computeSyntheticInterchangePoint(origin, destination, fraction = 0.45, activeZtlZones = activeZtlZones)
        val hubName = selectedHub?.name ?: if (isItalian) "Parcheggio Scambiatore TPL" else "Transit Park & Ride"

        val (drivePolyline, driveCrossesZtl) = FuelOptimizationEngine.computeEcoOptimizedPath(
            origin = origin,
            destination = hubCoord,
            ztlZones = ztlZones,
            calendar = calendar,
            forceAvoidZtl = true
        )

        val rawDriveDist = ZtlLiveMonitorService.calculateDistanceMeters(
            origin.latitude, origin.longitude,
            hubCoord.latitude, hubCoord.longitude
        )
        // If user is already right next to the interchange hub, start directly with public transit + walk
        val includeDriveLeg = rawDriveDist >= 450

        val segments = mutableListOf<LowCarbonRouteSegment>()
        var cumulativePolyline = mutableListOf<LatLng>()
        var totalMeters = 0
        var totalMinutes = 0
        var totalCo2 = 0

        if (includeDriveLeg) {
            val driveMeters = (rawDriveDist * 1.15).roundToInt().coerceAtLeast(450)
            val driveMinutes = ((driveMeters / 1000.0) / SegmentTransportMode.DRIVE.avgSpeedKmh * 60.0)
                .roundToInt()
                .coerceAtLeast(3)
            val driveCo2 = ((driveMeters / 1000.0) * carCo2PerKm * 0.88).roundToInt().coerceAtLeast(15)
            totalMeters += driveMeters
            totalMinutes += driveMinutes
            totalCo2 += driveCo2
            cumulativePolyline.addAll(drivePolyline)

            segments.add(
                LowCarbonRouteSegment(
                    mode = SegmentTransportMode.DRIVE,
                    label = if (isItalian) "Auto fino a Scambiatore" else "Drive to Park & Ride",
                    instruction = if (isItalian) {
                        "Parcheggia a $hubName (${selectedHub?.baselineAvailability ?: 75}% stalli liberi)"
                    } else {
                        "Park at $hubName (${selectedHub?.baselineAvailability ?: 75}% spots free)"
                    },
                    streetHint = selectedHub?.streetName ?: if (isItalian) "Hub Scambiatore" else "Interchange Hub",
                    distanceMeters = driveMeters,
                    durationMinutes = driveMinutes,
                    co2Grams = driveCo2,
                    polylinePoints = drivePolyline
                )
            )
        }

        val transitStart = if (includeDriveLeg) hubCoord else origin
        val transitAirDist = ZtlLiveMonitorService.calculateDistanceMeters(
            transitStart.latitude, transitStart.longitude,
            destination.latitude, destination.longitude
        ).coerceAtLeast(350)

        val transitLineBadge = when {
            transitAirDist >= 4500 -> "METRO / RAIL"
            transitAirDist >= 1800 -> "TRAM / METRO"
            else -> "BUS ECO"
        }

        val hasWalkLeg = transitAirDist >= 1200
        val walkFraction = if (hasWalkLeg) 0.12 else 0.0
        val transitEnd = if (hasWalkLeg) {
            LatLng(
                transitStart.latitude + (destination.latitude - transitStart.latitude) * (1.0 - walkFraction),
                transitStart.longitude + (destination.longitude - transitStart.longitude) * (1.0 - walkFraction)
            )
        } else {
            destination
        }

        val transitMeters = (ZtlLiveMonitorService.calculateDistanceMeters(
            transitStart.latitude, transitStart.longitude,
            transitEnd.latitude, transitEnd.longitude
        ) * 1.18).roundToInt().coerceAtLeast(400)
        val transitMinutes = ((transitMeters / 1000.0) / SegmentTransportMode.PUBLIC_TRANSIT.avgSpeedKmh * 60.0)
            .roundToInt()
            .coerceAtLeast(4) + 3 // +3 min average boarding wait
        val transitCo2 = ((transitMeters / 1000.0) * SegmentTransportMode.PUBLIC_TRANSIT.co2GramsPerKm)
            .roundToInt()
            .coerceAtLeast(8)
        val transitPolyline = buildCurvedSegmentPolyline(transitStart, transitEnd, curveSign = 1.0, steps = 5)

        totalMeters += transitMeters
        totalMinutes += transitMinutes
        totalCo2 += transitCo2
        if (cumulativePolyline.isEmpty()) {
            cumulativePolyline.addAll(transitPolyline)
        } else {
            cumulativePolyline.addAll(transitPolyline.drop(1))
        }

        segments.add(
            LowCarbonRouteSegment(
                mode = SegmentTransportMode.PUBLIC_TRANSIT,
                label = if (isItalian) "Trasporto Pubblico ($transitLineBadge)" else "Public Transit ($transitLineBadge)",
                instruction = if (isItalian) {
                    "Prendi $transitLineBadge verso il centro vicino a $destinationName"
                } else {
                    "Board $transitLineBadge toward $destinationName"
                },
                streetHint = if (isItalian) "Corsia preferenziale TPL • ~28 g CO₂/km" else "Dedicated transit line • ~28 g CO₂/km",
                distanceMeters = transitMeters,
                durationMinutes = transitMinutes,
                co2Grams = transitCo2,
                polylinePoints = transitPolyline,
                transitLineBadge = transitLineBadge
            )
        )

        if (hasWalkLeg) {
            val walkMeters = ZtlLiveMonitorService.calculateDistanceMeters(
                transitEnd.latitude, transitEnd.longitude,
                destination.latitude, destination.longitude
            ).coerceAtLeast(120)
            val walkMinutes = ((walkMeters / 1000.0) / SegmentTransportMode.WALKING.avgSpeedKmh * 60.0)
                .roundToInt()
                .coerceAtLeast(2)
            val walkPolyline = listOf(transitEnd, destination)
            totalMeters += walkMeters
            totalMinutes += walkMinutes
            cumulativePolyline.add(destination)

            segments.add(
                LowCarbonRouteSegment(
                    mode = SegmentTransportMode.WALKING,
                    label = if (isItalian) "Ultimo Tratto a Piedi" else "Short Walk to Destination",
                    instruction = if (isItalian) {
                        "Cammina ${formatMeters(walkMeters)} fino a $destinationName"
                    } else {
                        "Walk ${formatMeters(walkMeters)} to $destinationName"
                    },
                    streetHint = if (isItalian) "Area pedonale • 0 g CO₂" else "Pedestrian access • 0 g CO₂",
                    distanceMeters = walkMeters,
                    durationMinutes = walkMinutes,
                    co2Grams = 0,
                    polylinePoints = walkPolyline
                )
            )
        }

        val co2Saved = (baselineCarCo2Grams - totalCo2).coerceAtLeast(20)
        val pctSaved = ((co2Saved.toDouble() / max(1, baselineCarCo2Grams)) * 100.0).roundToInt().coerceIn(15, 92)

        return LowCarbonRoutePlan(
            id = "plan_park_and_transit",
            strategy = LowCarbonStrategy.PARK_AND_TRANSIT,
            title = if (includeDriveLeg) {
                if (isItalian) "Park & Ride + Trasporto Pubblico" else "Park & Ride + Public Transit"
            } else {
                if (isItalian) "Solo Trasporto Pubblico + Piedi" else "Public Transit + Walk"
            },
            subtitle = if (includeDriveLeg) {
                if (isItalian) "Sosta a $hubName + $transitLineBadge senza traffico ZTL" else "Park at $hubName + $transitLineBadge avoiding ZTL"
            } else {
                if (isItalian) "Linea $transitLineBadge diretta senza usare l'auto" else "Direct $transitLineBadge without driving"
            },
            segments = segments,
            transferHub = if (includeDriveLeg) selectedHub else null,
            transferHubCoordinate = if (includeDriveLeg) hubCoord else null,
            transferHubName = if (includeDriveLeg) hubName else null,
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            totalDistanceMeters = totalMeters,
            totalDurationMinutes = totalMinutes,
            totalCo2Grams = totalCo2,
            baselineCarCo2Grams = baselineCarCo2Grams,
            co2SavedGrams = co2Saved,
            co2ReductionPercent = pctSaved,
            ecoPointsBonus = EcoMobilityChoice.PUBLIC_TRANSIT.ecoPointsReward,
            ecoMobilityChoice = EcoMobilityChoice.PUBLIC_TRANSIT,
            avoidsActiveZtl = if (includeDriveLeg) !driveCrossesZtl else true,
            routePolyline = cumulativePolyline
        )
    }

    private fun buildCarEcoDirectPlan(
        origin: LatLng,
        destination: LatLng,
        destinationName: String,
        routeMeters: Int,
        polyline: List<LatLng>,
        crossesActiveZtl: Boolean,
        fuelType: VehicleFuelType,
        baselineCarCo2Grams: Int,
        isItalian: Boolean
    ): LowCarbonRoutePlan {
        val ecoReport = FuelOptimizationEngine.calculateFuelReport(
            distanceMeters = routeMeters,
            isCrossingActiveZtl = crossesActiveZtl,
            avoidedZtlName = null,
            mode = RouteOptimizationMode.ECO_FRIENDLY,
            fuelType = fuelType
        )
        val ecoCarCo2 = if (crossesActiveZtl) {
            baselineCarCo2Grams
        } else {
            (baselineCarCo2Grams * 0.85).roundToInt().coerceAtLeast(25)
        }
        val co2Saved = (baselineCarCo2Grams - ecoCarCo2).coerceAtLeast(0)
        val pctSaved = ((co2Saved.toDouble() / max(1, baselineCarCo2Grams)) * 100.0).roundToInt().coerceIn(0, 40)
        val durationMin = ((routeMeters / 1000.0) / 24.0 * 60.0).roundToInt().coerceAtLeast(4)

        val segment = LowCarbonRouteSegment(
            mode = SegmentTransportMode.DRIVE,
            label = if (isItalian) "Auto Diretta (Eco-Routing)" else "Direct Eco Car Route",
            instruction = if (isItalian) {
                "Raggiungi $destinationName in auto (${formatMeters(routeMeters)}) • Eco Score ${ecoReport.ecoScore}/100"
            } else {
                "Drive directly to $destinationName (${formatMeters(routeMeters)}) • Eco Score ${ecoReport.ecoScore}/100"
            },
            streetHint = if (crossesActiveZtl) {
                if (isItalian) "⚠️ Rischio ingresso ZTL attiva" else "⚠️ Traverses active ZTL"
            } else {
                if (isItalian) "Percorso anti-ZTL • Consumo ~${ecoReport.fuelConsumptionLiters}L" else "ZTL bypass • ~${ecoReport.fuelConsumptionLiters}L"
            },
            distanceMeters = routeMeters,
            durationMinutes = durationMin,
            co2Grams = ecoCarCo2,
            polylinePoints = polyline
        )

        return LowCarbonRoutePlan(
            id = "plan_car_eco_direct",
            strategy = LowCarbonStrategy.CAR_ECO_DIRECT,
            title = if (isItalian) "Solo Auto (Riferimento CO₂)" else "Car Only (CO₂ Baseline)",
            subtitle = if (isItalian) "Emissioni complete del tragitto in auto" else "Full car emissions for comparison",
            segments = listOf(segment),
            transferHub = null,
            transferHubCoordinate = null,
            transferHubName = null,
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            totalDistanceMeters = routeMeters,
            totalDurationMinutes = durationMin,
            totalCo2Grams = ecoCarCo2,
            baselineCarCo2Grams = baselineCarCo2Grams,
            co2SavedGrams = co2Saved,
            co2ReductionPercent = pctSaved,
            ecoPointsBonus = if (!crossesActiveZtl) EcoMobilityChoice.LOW_CONGESTION_PARKING.ecoPointsReward else 0,
            ecoMobilityChoice = if (!crossesActiveZtl) EcoMobilityChoice.LOW_CONGESTION_PARKING else null,
            avoidsActiveZtl = !crossesActiveZtl,
            routePolyline = polyline
        )
    }

    private fun selectBestInterchangeHub(
        origin: LatLng,
        destination: LatLng,
        candidateParkingAreas: List<MicroArea>,
        activeZtlZones: List<ZtlZone>,
        preferTransitHub: Boolean
    ): MicroArea? {
        if (candidateParkingAreas.isEmpty()) return null
        val directDist = ZtlLiveMonitorService.calculateDistanceMeters(
            origin.latitude, origin.longitude,
            destination.latitude, destination.longitude
        ).coerceAtLeast(300)

        return candidateParkingAreas.maxByOrNull { area ->
            val areaLoc = LatLng(area.latitude, area.longitude)
            val insideZtl = area.isInsideZtl || activeZtlZones.any { it.isPointInside(areaLoc) }
            val dOrigin = ZtlLiveMonitorService.calculateDistanceMeters(
                origin.latitude, origin.longitude, area.latitude, area.longitude
            )
            val dDest = ZtlLiveMonitorService.calculateDistanceMeters(
                area.latitude, area.longitude, destination.latitude, destination.longitude
            )
            val detourRatio = (dOrigin + dDest).toDouble() / directDist.toDouble()
            var score = area.baselineAvailability.toDouble()
            if (!insideZtl) score += 65.0 else score -= 80.0
            if (detourRatio <= 1.45) score += 30.0 else score -= (detourRatio - 1.45) * 40.0
            if (dDest in 500..4000) score += 20.0
            if (preferTransitHub && (
                    area.name.contains("Stazione", ignoreCase = true) ||
                        area.name.contains("Metro", ignoreCase = true) ||
                        area.name.contains("Piazza", ignoreCase = true) ||
                        area.allowsLongStay
                    )
            ) {
                score += 18.0
            }
            if (!preferTransitHub && area.whiteLineSpots > 0) {
                score += 15.0
            }
            score
        }
    }

    private fun computeSyntheticInterchangePoint(
        origin: LatLng,
        destination: LatLng,
        fraction: Double,
        activeZtlZones: List<ZtlZone>
    ): LatLng {
        val baseLat = origin.latitude + (destination.latitude - origin.latitude) * fraction
        val baseLng = origin.longitude + (destination.longitude - origin.longitude) * fraction
        val candidate = LatLng(baseLat, baseLng)
        if (activeZtlZones.none { it.isPointInside(candidate) }) {
            return candidate
        }
        // Shift slightly outward perpendicular to corridor to sit outside ZTL perimeter
        val dLat = destination.latitude - origin.latitude
        val dLng = destination.longitude - origin.longitude
        val norm = sqrt(dLat * dLat + dLng * dLng).coerceAtLeast(0.0005)
        val offset = 0.0045
        return LatLng(
            baseLat + (-dLng / norm) * offset,
            baseLng + (dLat / norm) * offset
        )
    }

    private fun buildCurvedSegmentPolyline(
        start: LatLng,
        end: LatLng,
        curveSign: Double,
        steps: Int = 5
    ): List<LatLng> {
        val points = mutableListOf(start)
        val dLat = end.latitude - start.latitude
        val dLng = end.longitude - start.longitude
        val norm = sqrt(dLat * dLat + dLng * dLng).coerceAtLeast(0.0002)
        val arcOffset = (norm * 0.08).coerceIn(0.0002, 0.0018) * curveSign

        for (i in 1 until steps) {
            val f = i.toDouble() / steps.toDouble()
            val bend = sin(f * PI) * arcOffset
            points.add(
                LatLng(
                    start.latitude + dLat * f + (-dLng / norm) * bend,
                    start.longitude + dLng * f + (dLat / norm) * bend
                )
            )
        }
        points.add(end)
        return points
    }

    fun estimateCarCo2GramsPerKm(fuelType: VehicleFuelType): Double {
        return when (fuelType) {
            VehicleFuelType.PETROL -> 168.0
            VehicleFuelType.DIESEL -> 152.0
            VehicleFuelType.LPG_CNG -> 142.0
            VehicleFuelType.HYBRID -> 108.0
            VehicleFuelType.ELECTRIC -> 38.0
        }
    }

    private fun formatMeters(meters: Int): String {
        return if (meters < 1000) "$meters m" else String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)
    }
}
