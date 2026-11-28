package com.example.data.model

import com.google.android.gms.maps.model.LatLng
import java.util.UUID

enum class PublicPoiCategory(
    val labelIt: String,
    val labelEn: String,
    val emoji: String
) {
    PARKING("Parcheggi", "Parking", "🅿️"),
    ALL_PUBLIC("Luoghi Pubblici", "All Places", "🌍"),
    RESTAURANTS("Ristoranti & Bar", "Dining", "🍽️"),
    FUEL_STATIONS("Carburanti & EV", "Fuel & EV", "⛽"),
    TRANSIT_HUBS("Treni, Metro & Bus", "Transit", "🚆"),
    HEALTH_SERVICES("Ospedali & Farmacie", "Health", "🏥"),
    SPEED_RADAR("Autovelox & Radar", "Speed Radar", "📸")
}

data class PublicPoiItem(
    val id: String,
    val name: String,
    val category: PublicPoiCategory,
    val subCategoryLabel: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int = 0,
    val openingHours: String = "",
    val brand: String = "",
    val extraDetails: String = "",
    val isLiveFetched: Boolean = false,
    val sourceLabel: String = "OpenStreetMap / Places"
) {
    val location: LatLng get() = LatLng(latitude, longitude)
}

enum class WazeRoadAlertType(
    val labelIt: String,
    val labelEn: String,
    val emoji: String,
    val pointsReward: Int,
    val badgeColorHex: Long
) {
    SPEED_CAMERA_FIXED(
        labelIt = "Autovelox Fisso",
        labelEn = "Fixed Speed Camera",
        emoji = "📸",
        pointsReward = 35,
        badgeColorHex = 0xFF0284C7
    ),
    SPEED_CAMERA_MOBILE(
        labelIt = "Autovelox Mobile / Radarbot",
        labelEn = "Mobile Speed Trap",
        emoji = "🚓",
        pointsReward = 40,
        badgeColorHex = 0xFF7C3AED
    ),
    POLICE_CONTROL(
        labelIt = "Posto di Blocco Polizia",
        labelEn = "Police Checkpoint",
        emoji = "👮",
        pointsReward = 35,
        badgeColorHex = 0xFF2563EB
    ),
    TRAFFIC_JAM(
        labelIt = "Coda / Traffico Waze",
        labelEn = "Heavy Traffic Jam",
        emoji = "🚗",
        pointsReward = 30,
        badgeColorHex = 0xFFF59E0B
    ),
    ACCIDENT(
        labelIt = "Incidente / Rallentamento",
        labelEn = "Road Accident",
        emoji = "💥",
        pointsReward = 45,
        badgeColorHex = 0xFFDC2626
    ),
    ROAD_HAZARD(
        labelIt = "Ostacolo / Buca / Cantiere",
        labelEn = "Road Hazard / Work",
        emoji = "🚧",
        pointsReward = 30,
        badgeColorHex = 0xFFEA580C
    )
}

data class WazeCommunityRoadAlert(
    val id: String = UUID.randomUUID().toString(),
    val type: WazeRoadAlertType,
    val title: String,
    val streetName: String,
    val latitude: Double,
    val longitude: Double,
    val speedLimitKmh: Int? = null,
    val confirmationsCount: Int = 1,
    val notThereVotesCount: Int = 0,
    val reportedBy: String = "Community",
    val reportedAtEpochMs: Long = System.currentTimeMillis(),
    val sourceLabel: String = "Waze / Radarbot Community"
) {
    val isActive: Boolean get() = notThereVotesCount < 3
}
