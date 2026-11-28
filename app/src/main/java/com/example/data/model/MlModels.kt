package com.example.data.model

import com.google.android.gms.maps.model.LatLng

data class ZtlRouteBreachWarning(
    val zoneId: String,
    val zoneName: String,
    val gateName: String,
    val licensePlate: String,
    val vehicleModel: String,
    val permitUsed: VehiclePermitType,
    val isPermitActive: Boolean,
    val activeSchedule: String,
    val fineInfo: String = "Sanzione CdS Art. 7: da 83€ a 332€ + spese notifica",
    val destinationName: String,
    val breachLocation: LatLng,
    val isRerouteAvailable: Boolean = true
)

data class HourlyTrendPoint(
    val hourOfDay: Int,          // 0 to 23
    val hourLabel: String,        // e.g. "08:00", "09:00"
    val availabilityPercent: Int, // 0 to 100%
    val turnoverRate: String,     // e.g. "Alta (25 min)", "Bassa (3+ ore)"
    val congestionLevel: String,  // e.g. "Critica", "Moderata", "Ottimale"
    val confidencePercent: Int,   // e.g. 92%
    val isPeakDifficulty: Boolean = false,
    val isOptimalWindow: Boolean = false,
    val occupancyPercent: Int = (100 - availabilityPercent).coerceIn(0, 100),
    val hoursAgo: Int = 0
)

data class MlParkingPrediction(
    val targetAreaId: String,
    val targetAreaName: String,
    val currentHour: Int,
    val dayOfWeek: String,
    val hourlyForecast: List<HourlyTrendPoint>,
    val peakDifficultyWindow: String,
    val optimalParkingWindow: String,
    val confidenceScore: Int,
    val analysisSummary: String,
    val recommendedAlternativeStreets: List<String>,
    val actionableDriverAdvice: String,
    val modelUsed: String,
    val isFromRemoteGemini: Boolean,
    val past24HoursOccupancy: List<HourlyTrendPoint> = emptyList(),
    val generatedTimestampMs: Long = System.currentTimeMillis()
)

enum class TerminiEsquilinoTimeSlot(
    val slotId: String,
    val title: String,
    val timeRange: String,
    val startHour: Int,
    val endHour: Int,
    val description: String
) {
    MORNING("morning", "Mattina Pendolari", "07:00 - 11:00", 7, 11, "Flusso pendolari FS Termini, rotazione rapida"),
    MIDDAY("midday", "Pranzo & Negozi", "11:00 - 14:30", 11, 14, "Carico merci e acquisti Esquilino, stalli saturi"),
    AFTERNOON("afternoon", "Pomeriggio Uffici", "14:30 - 18:00", 14, 18, "Sosta uffici e ministeri, posti rari"),
    EVENING("evening", "Sera Ristorazione", "18:00 - 22:00", 18, 22, "Sblocco strisce blu, rientro residenti Piazza Vittorio"),
    NIGHT("night", "Notte Accesso Libero", "22:00 - 07:00", 22, 7, "Transito ZTL libero, ampia disponibilità stalli")
}

data class TimeSlotParkingPrediction(
    val slot: TerminiEsquilinoTimeSlot,
    val likelihoodPercent: Int, // e.g. 78% (Likelihood to find parking)
    val likelihoodCategory: String, // "Alta", "Media", "Bassa", "Critica"
    val colorHex: Long,
    val historicalSampleCount: Int,
    val averageSearchMinutes: Int,
    val recommendedStreets: List<String>,
    val turnoverRate: String,
    val firestoreCollectionSource: String = "parking_reports & historical_telemetry"
)

