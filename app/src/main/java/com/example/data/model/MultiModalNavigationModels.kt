package com.example.data.model

import com.google.android.gms.maps.model.LatLng

enum class NavigationTravelMode(
    val labelIt: String,
    val labelEn: String,
    val shortLabel: String,
    val googleMapsTravelMode: String,
    val googleNavModeFlag: String?,
    val osrmProfile: String,
    val defaultSpeedKmh: Int,
    val co2GramsPerKm: Int
) {
    DRIVE(
        labelIt = "Auto",
        labelEn = "Drive",
        shortLabel = "Auto",
        googleMapsTravelMode = "driving",
        googleNavModeFlag = "d",
        osrmProfile = "driving",
        defaultSpeedKmh = 36,
        co2GramsPerKm = 132
    ),
    TRAIN(
        labelIt = "Treno / Metro",
        labelEn = "Train / Rail",
        shortLabel = "Treno",
        googleMapsTravelMode = "transit",
        googleNavModeFlag = null,
        osrmProfile = "driving",
        defaultSpeedKmh = 56,
        co2GramsPerKm = 18
    ),
    BUS(
        labelIt = "Bus / Tram",
        labelEn = "Bus / Tram",
        shortLabel = "Bus",
        googleMapsTravelMode = "transit",
        googleNavModeFlag = null,
        osrmProfile = "driving",
        defaultSpeedKmh = 22,
        co2GramsPerKm = 64
    ),
    BIKE(
        labelIt = "Bici",
        labelEn = "Bike Ride",
        shortLabel = "Bici",
        googleMapsTravelMode = "bicycling",
        googleNavModeFlag = "b",
        osrmProfile = "bike",
        defaultSpeedKmh = 18,
        co2GramsPerKm = 0
    ),
    WALK(
        labelIt = "A piedi",
        labelEn = "Walk",
        shortLabel = "Piedi",
        googleMapsTravelMode = "walking",
        googleNavModeFlag = "w",
        osrmProfile = "foot",
        defaultSpeedKmh = 5,
        co2GramsPerKm = 0
    )
}

data class TransitLineInfo(
    val vehicleCategory: String, // "TRAIN", "SUBWAY", "TRAM", "BUS"
    val lineCode: String,        // e.g. "FL1", "Metro B", "Bus 64", "Tram 5"
    val lineColorHex: Long = 0xFF1E88E5,
    val agencyName: String,
    val headsign: String,
    val departureStop: String,
    val arrivalStop: String,
    val departurePlatform: String = "",
    val departureTimeText: String = "",
    val arrivalTimeText: String = "",
    val nextDepartures: List<String> = emptyList(),
    val headwayMinutes: Int = 8,
    val stopsCount: Int = 4,
    val intermediateStops: List<String> = emptyList(),
    val liveDelayMinutes: Int = 0,
    val fareEstimate: String = "€ 1,50 (BIT 100m)",
    val boardingLocation: LatLng? = null,
    val alightingLocation: LatLng? = null
)

data class RoadRouteInfo(
    val primaryRoadName: String,
    val roadClass: String,
    val speedLimitKmh: Int = 50,
    val surfaceType: String = "Asfalto urbano",
    val tollRequired: Boolean = false,
    val ztlCamerasCount: Int = 0,
    val trafficCondition: TrafficCondition = TrafficCondition.MODERATE,
    val trafficDelayMinutes: Int = 0,
    val activeTrafficNotice: String = "Scorrevolezza regolare"
)

data class CyclingWalkMetrics(
    val elevationGainMeters: Int = 18,
    val maxSlopePercent: Double = 2.8,
    val bikeLaneCoveragePercent: Int = 72,
    val caloriesBurned: Int = 65,
    val estimatedSteps: Int = 0,
    val pathSafetyNote: String = "Percorso protetto / attraversamenti sicuri"
)

data class MultiModalRouteSummary(
    val mode: NavigationTravelMode,
    val durationMinutes: Int,
    val distanceMeters: Int,
    val distanceFormatted: String,
    val etaClockText: String,
    val polylinePoints: List<LatLng>,
    val steps: List<NavigationStep>,
    val transitLegs: List<TransitLineInfo> = emptyList(),
    val roadInfo: RoadRouteInfo? = null,
    val ecoMetrics: CyclingWalkMetrics? = null,
    val co2Grams: Int = 0,
    val fareOrFuelSummary: String = "",
    val bypassesZtlSafely: Boolean = true,
    val isLiveApi: Boolean = false,
    val dataSourceLabel: String = "Google Directions / OSRM Multi-Mode"
)
