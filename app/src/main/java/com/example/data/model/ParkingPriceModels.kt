package com.example.data.model

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Historical municipal parking tariff record stored in Firestore (/parking_tariff_history/{tariffId}).
 * Provides accurate historical hourly rates, 4-hour discounted tickets, nighttime windows,
 * and peak multipliers for price projections in Rome (Termini-Esquilino and surrounding zones).
 */
@IgnoreExtraProperties
data class HistoricalTariffRecord(
    val id: String = "",
    val zoneId: String = "",
    val zoneName: String = "",
    val streetPattern: String = "",
    val hourlyRateEur: Double = 1.50,
    val discount4HoursRateEur: Double = 4.00,
    val dailyMaxEur: Double = 12.00,
    val freeStartTime: String = "20:00",
    val freeEndTime: String = "08:00",
    val freeSundaysAndHolidays: Boolean = true,
    val evDiscountPercent: Int = 100,
    val historicalAverageHourEur: Double = 1.45,
    val peakHourMultiplier: Double = 1.15,
    val recordedYear: Int = 2026,
    val fineRiskPerOverstayHourEur: Double = 42.00,
    val notes: String = ""
)

/**
 * Itemized breakdown element explaining daytime paid hours, nighttime/Sunday exemptions,
 * and multi-hour discounts.
 */
data class CostBreakdownItem(
    val label: String,
    val detail: String,
    val amountEur: Double,
    val isDiscountOrFree: Boolean = false
)

/**
 * Result of the parking price projection calculation based on user-inputted duration
 * and historical Firestore data.
 */
data class PriceEstimateResult(
    val areaId: String,
    val areaName: String,
    val streetName: String,
    val totalDurationMinutes: Int,
    val projectedCostEur: Double,
    val effectivePaidHours: Double,
    val freeNightHours: Double,
    val isSundayOrHolidayFree: Boolean,
    val isEvExempt: Boolean,
    val appliedHourlyRateEur: Double,
    val historicalAverageCostEur: Double,
    val differenceVsHistoricalEur: Double,
    val isCheaperThanHistorical: Boolean,
    val suggestedTicketType: String,
    val savingsEur: Double,
    val potentialFineRiskEur: Double,
    val costBreakdown: List<CostBreakdownItem>,
    val calculatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val formattedCost: String
        get() = String.format(java.util.Locale.ITALY, "€ %.2f", projectedCostEur)

    val formattedSavings: String
        get() = String.format(java.util.Locale.ITALY, "€ %.2f", savingsEur)

    val formattedHistoricalDiff: String
        get() {
            val prefix = if (differenceVsHistoricalEur <= 0) "-" else "+"
            return String.format(java.util.Locale.ITALY, "%s€ %.2f", prefix, kotlin.math.abs(differenceVsHistoricalEur))
        }
}
