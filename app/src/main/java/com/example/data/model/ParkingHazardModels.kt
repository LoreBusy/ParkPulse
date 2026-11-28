package com.example.data.model

import java.util.UUID

/**
 * Categorization of parking hazards reported by drivers.
 */
enum class ParkingHazardType(
    val titleIt: String,
    val titleEn: String,
    val description: String,
    val iconEmoji: String,
    val badgeColorHex: Long
) {
    BLOCKED_ACCESS(
        titleIt = "Accesso Bloccato",
        titleEn = "Blocked Access",
        description = "Accesso o passo carrabile ostruito, transito impedito",
        iconEmoji = "🚫",
        badgeColorHex = 0xFFD32F2F
    ),
    TEMPORARY_CONSTRUCTION(
        titleIt = "Cantiere Temporaneo",
        titleEn = "Temporary Construction",
        description = "Lavori stradali, scavi o impalcature che sopprimono la sosta",
        iconEmoji = "🚧",
        badgeColorHex = 0xFFF57C00
    ),
    STREET_CLEANING(
        titleIt = "Lavaggio Strade",
        titleEn = "Street Cleaning",
        description = "Pulizia notturna con rimozione forzata AMA attiva",
        iconEmoji = "🧹",
        badgeColorHex = 0xFFE65100
    ),
    ILLEGAL_PARKING_BLOCK(
        titleIt = "Sosta Selvaggia / Ostruzione",
        titleEn = "Illegal Parking Obstruction",
        description = "Veicolo in seconda fila o su stallo riservato (disabili/merci)",
        iconEmoji = "⚠️",
        badgeColorHex = 0xFFC2185B
    ),
    ZTL_ANOMALY(
        titleIt = "Anomalia Varco ZTL",
        titleEn = "ZTL Gate Anomaly",
        description = "Pannello luminoso spento, telecamera guasta o deviazione",
        iconEmoji = "📷",
        badgeColorHex = 0xFF7B1FA2
    )
}

/**
 * Data structure representing a parking hazard report submitted by a driver
 * and stored in Cloud Firestore.
 */
data class ParkingHazardReport(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val userEmail: String,
    val userName: String = "Driver",
    val hazardType: ParkingHazardType,
    val title: String,
    val description: String,
    val streetAddress: String,
    val latitude: Double,
    val longitude: Double,
    val microAreaId: String = "",
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE",
    val confirmationsCount: Int = 1
) {
    fun toFirestoreMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "userId" to userId,
            "userEmail" to userEmail,
            "userName" to userName,
            "hazardType" to hazardType.name,
            "title" to title,
            "description" to description,
            "streetAddress" to streetAddress,
            "latitude" to latitude,
            "longitude" to longitude,
            "microAreaId" to microAreaId,
            "timestampEpochMs" to timestampEpochMs,
            "status" to status,
            "confirmationsCount" to confirmationsCount
        )
    }

    companion object {
        fun fromFirestoreMap(data: Map<String, Any>): ParkingHazardReport? {
            return try {
                val id = data["id"] as? String ?: return null
                val userId = data["userId"] as? String ?: ""
                val userEmail = data["userEmail"] as? String ?: ""
                val userName = data["userName"] as? String ?: "Driver"
                val hazardTypeStr = data["hazardType"] as? String ?: "BLOCKED_ACCESS"
                val hazardType = try {
                    ParkingHazardType.valueOf(hazardTypeStr)
                } catch (e: Exception) {
                    ParkingHazardType.BLOCKED_ACCESS
                }
                val title = data["title"] as? String ?: hazardType.titleIt
                val description = data["description"] as? String ?: ""
                val streetAddress = data["streetAddress"] as? String ?: ""
                val latitude = (data["latitude"] as? Number)?.toDouble() ?: 0.0
                val longitude = (data["longitude"] as? Number)?.toDouble() ?: 0.0
                val microAreaId = data["microAreaId"] as? String ?: ""
                val timestampEpochMs = (data["timestampEpochMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                val status = data["status"] as? String ?: "ACTIVE"
                val confirmationsCount = (data["confirmationsCount"] as? Number)?.toInt() ?: 1

                ParkingHazardReport(
                    id = id,
                    userId = userId,
                    userEmail = userEmail,
                    userName = userName,
                    hazardType = hazardType,
                    title = title,
                    description = description,
                    streetAddress = streetAddress,
                    latitude = latitude,
                    longitude = longitude,
                    microAreaId = microAreaId,
                    timestampEpochMs = timestampEpochMs,
                    status = status,
                    confirmationsCount = confirmationsCount
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
