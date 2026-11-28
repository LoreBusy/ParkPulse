package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_parking_areas")
data class FavoriteParkingAreaEntity(
    @PrimaryKey
    val areaId: String,
    val name: String,
    val streetName: String,
    val latitude: Double,
    val longitude: Double,
    val baselineAvailability: Int,
    val blueLineTariff: String,
    val hasEvCharging: Boolean = false,
    val isZtlBoundary: Boolean = false,
    val savedAtEpochMs: Long = System.currentTimeMillis(),
    val usageCount: Int = 1,
    val lastUsedEpochMs: Long = System.currentTimeMillis(),
    val isPinnedQuickAccess: Boolean = false,
    val quickCategory: String = "Frequente",
    val estimatedTotalSpots: Int = 25,
    val availableSpots: Int = (baselineAvailability.coerceIn(0, 100) / 10).coerceAtLeast(if (baselineAvailability > 0) 1 else 0),
    val lowSpotsAlertEnabled: Boolean = true,
    val lowSpotsThreshold: Int = 5
) {
    fun toMicroArea(): com.example.data.model.MicroArea {
        val isFreeWhite = blueLineTariff.contains("Grat", ignoreCase = true) ||
            blueLineTariff.contains("Bianch", ignoreCase = true)
        return com.example.data.model.MicroArea(
            id = areaId,
            name = name,
            streetName = streetName,
            latitude = latitude,
            longitude = longitude,
            distanceMeters = 320,
            radiusMeters = 50,
            baselineAvailability = baselineAvailability.coerceIn(0, 100),
            blueLineTariff = blueLineTariff,
            whiteLineSpots = if (isFreeWhite) 10 else 0,
            ztlZoneName = if (isZtlBoundary) "Zona ZTL" else "Fuori ZTL",
            isZtlBoundary = isZtlBoundary,
            cleaningSchedule = "Verifica segnaletica locale",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = hasEvCharging
        )
    }

    companion object {
        fun fromMicroArea(
            area: com.example.data.model.MicroArea,
            availableSpotsCount: Int = (area.baselineAvailability / 10).coerceAtLeast(if (area.baselineAvailability > 0) 1 else 0),
            isPinnedQuickAccess: Boolean = false,
            quickCategory: String = "Frequente",
            usageCount: Int = 1,
            lowSpotsAlertEnabled: Boolean = true,
            lowSpotsThreshold: Int = 5
        ): FavoriteParkingAreaEntity {
            val now = System.currentTimeMillis()
            return FavoriteParkingAreaEntity(
                areaId = area.id,
                name = area.name,
                streetName = area.streetName,
                latitude = area.latitude,
                longitude = area.longitude,
                baselineAvailability = area.baselineAvailability,
                blueLineTariff = area.blueLineTariff,
                hasEvCharging = area.hasEvCharging,
                isZtlBoundary = area.isZtlBoundary,
                savedAtEpochMs = now,
                usageCount = usageCount,
                lastUsedEpochMs = now,
                isPinnedQuickAccess = isPinnedQuickAccess,
                quickCategory = quickCategory,
                estimatedTotalSpots = 25,
                availableSpots = availableSpotsCount.coerceAtLeast(0),
                lowSpotsAlertEnabled = lowSpotsAlertEnabled,
                lowSpotsThreshold = lowSpotsThreshold.coerceIn(1, 20)
            )
        }
    }
}
