package com.example.data.model

/**
 * Category of a community report submitted by an authenticated user.
 */
enum class ReportCategory(val label: String, val iconBadgeHex: Long) {
    PARKING_DEPARTURE("Posto in Liberazione", 0xFFFF5722),
    PARKING_OCCUPIED("Posto Occupato", 0xFF1976D2),
    ZTL_HAZARD("Varco ZTL / Chiusura", 0xFFD32F2F),
    ROAD_WORK_HAZARD("Cantiere Stradale / Evento", 0xFFF57C00),
    TRAFFIC_CONGESTION("Traffico Intenso / Blocco", 0xFFC2185B)
}

/**
 * Operational life-cycle status of a user's submitted report.
 */
enum class ReportStatus(val label: String, val badgeColorHex: Long) {
    PENDING("In verifica", 0xFFFFA000),             // Awaiting community confirmation
    VERIFIED("Confermata dalla community", 0xFF2E7D32), // Confirmed by driver nearby
    ACTIVE("Attiva sulla Mappa", 0xFF0288D1),        // Live signal on map
    RESOLVED("Risolta / Posto Assegnato", 0xFF7B1FA2), // Completed
    EXPIRED("Scaduta", 0xFF757575)                  // Timed out
}

/**
 * Full telemetry of a report submitted by an authenticated driver.
 */
data class UserSubmittedReport(
    val reportId: String,
    val userId: String,
    val category: ReportCategory,
    val title: String,
    val streetAddress: String,
    val cityName: String = "Roma",
    val microAreaId: String = "",
    val latitude: Double,
    val longitude: Double,
    val timestampEpochMs: Long,
    val status: ReportStatus,
    val confirmationsCount: Int = 1,
    val karmaAwarded: Int = 50,
    val estimatedMinutesValid: Int = 15,
    val statusNote: String = "Segnalazione registrata con successo e sincronizzata nel cloud.",
    val isSyncedToCloud: Boolean = true
) {
    val isExpired: Boolean
        get() = (System.currentTimeMillis() - timestampEpochMs) > (estimatedMinutesValid * 60_000L)
}

/**
 * Road closure, construction work, or public event fetched via Gemini Google Search Grounding.
 */
data class RoadClosureEvent(
    val id: String,
    val title: String,
    val streetAffected: String,
    val category: String, // "Cantiere Giubileo", "Chiusura Stradale", "Evento Pubblico", "Deviazione TPL"
    val impactLevel: String, // "ALTO", "MEDIO", "MODERATO"
    val description: String,
    val parkingImpact: String,
    val schedule: String,
    val sourceCitation: String = "Google Search Live • Roma Mobilità / Roma Capitale",
    val verifiedDate: String
)

/**
 * Feed summary containing all live road closures and events impacting parking around Termini-Esquilino.
 */
data class TerminiEsquilinoRoadClosureFeed(
    val events: List<RoadClosureEvent>,
    val queryUsed: String,
    val lastUpdated: String,
    val searchGrounded: Boolean = true,
    val summary: String
)
