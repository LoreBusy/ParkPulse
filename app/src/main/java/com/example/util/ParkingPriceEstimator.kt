package com.example.util

import com.example.data.model.CostBreakdownItem
import com.example.data.model.HistoricalTariffRecord
import com.example.data.model.MicroArea
import com.example.data.model.PriceEstimateResult
import com.example.data.model.VehiclePermitType
import java.util.Calendar
import java.util.TimeZone

data class EvChargingEstimate(
    val kwhAdded: Double,
    val chargingCostEur: Double,
    val estimatedRangeAddedKm: Int,
    val estimatedMinutesToTarget: Int
)

/**
 * High-precision urban & EV parking price estimation engine supporting custom regional tariffs,
 * user-inputted duration, day of the week, daytime vs nighttime windows,
 * capped tickets, zero-emission EV exemptions, and historical Firestore records.
 */
object ParkingPriceEstimator {

    val ROMAN_TIMEZONE: TimeZone = TimeZone.getTimeZone("Europe/Rome")

    fun estimateEvChargingCost(
        kwhNeeded: Double = 25.0,
        chargerPowerKw: Double = 22.0,
        pricePerKwhEur: Double = 0.59
    ): EvChargingEstimate {
        val safeKwh = kwhNeeded.coerceIn(1.0, 100.0)
        val safeKw = chargerPowerKw.coerceIn(3.7, 350.0)
        val cost = Math.round((safeKwh * pricePerKwhEur) * 100.0) / 100.0
        val rangeKm = (safeKwh * 6.2).toInt().coerceAtLeast(5)
        val mins = ((safeKwh / safeKw) * 60.0).toInt().coerceAtLeast(5)
        return EvChargingEstimate(
            kwhAdded = safeKwh,
            chargingCostEur = cost,
            estimatedRangeAddedKm = rangeKm,
            estimatedMinutesToTarget = mins
        )
    }

    fun parseHourlyRateFromLabel(tariffLabel: String): Double? {
        if (tariffLabel.contains("Grat", ignoreCase = true) || tariffLabel.contains("Free", ignoreCase = true)) {
            return 0.0
        }
        val match = Regex("""(\d+(?:[.,]\d+)?)""").find(tariffLabel) ?: return null
        return match.groupValues[1].replace(",", ".").toDoubleOrNull()
    }

    /**
     * Standard reference dataset of historical municipal tariffs for Rome (Roma Mobilità).
     * Used when client is offline or prior to Firestore synchronization.
     */
    val DEFAULT_HISTORICAL_TARIFFS: List<HistoricalTariffRecord> = listOf(
        HistoricalTariffRecord(
            id = "termini_blue_zone_std",
            zoneId = "termini_esquilino",
            zoneName = "Termini - Rione Esquilino (Zona 1 Alta Rotazione)",
            streetPattern = "giolitti,marsala,turati,cinquecento,cavour",
            hourlyRateEur = 1.50,
            discount4HoursRateEur = 4.00,
            dailyMaxEur = 12.00,
            freeStartTime = "20:00",
            freeEndTime = "08:00",
            freeSundaysAndHolidays = true,
            evDiscountPercent = 100,
            historicalAverageHourEur = 1.50,
            peakHourMultiplier = 1.15,
            recordedYear = 2026,
            fineRiskPerOverstayHourEur = 42.00,
            notes = "Delibera Giunta Capitolina - Strisce Blu Zona a tariffazione ordinaria 08:00-20:00"
        ),
        HistoricalTariffRecord(
            id = "esquilino_internal_zone_std",
            zoneId = "esquilino_interno",
            zoneName = "Esquilino Interno - Piazza Vittorio & Merulana (Zona 2)",
            streetPattern = "vittorio,amedeo,conte_verde,manzoni,merulana,machiavelli",
            hourlyRateEur = 1.00,
            discount4HoursRateEur = 3.50,
            dailyMaxEur = 8.00,
            freeStartTime = "20:00",
            freeEndTime = "08:00",
            freeSundaysAndHolidays = true,
            evDiscountPercent = 100,
            historicalAverageHourEur = 1.00,
            peakHourMultiplier = 1.00,
            recordedYear = 2026,
            fineRiskPerOverstayHourEur = 42.00,
            notes = "Tariffa ridotta residenziale mista Roma Capitale"
        ),
        HistoricalTariffRecord(
            id = "termini_multipiano_structure",
            zoneId = "termini_garage",
            zoneName = "Parcheggio Multipiano / Struttura Stazione Termini",
            streetPattern = "binari,piastra,garage,park,coperto",
            hourlyRateEur = 2.50,
            discount4HoursRateEur = 9.00,
            dailyMaxEur = 22.00,
            freeStartTime = "none",
            freeEndTime = "none",
            freeSundaysAndHolidays = false,
            evDiscountPercent = 20,
            historicalAverageHourEur = 2.45,
            peakHourMultiplier = 1.25,
            recordedYear = 2026,
            fineRiskPerOverstayHourEur = 0.0,
            notes = "Struttura privata custodita H24 con videosorveglianza attiva"
        ),
        HistoricalTariffRecord(
            id = "strisce_bianche_free",
            zoneId = "free_white",
            zoneName = "Strisce Bianche Gratuite (Zona Esquilino)",
            streetPattern = "bianche,gratis,free",
            hourlyRateEur = 0.00,
            discount4HoursRateEur = 0.00,
            dailyMaxEur = 0.00,
            freeStartTime = "00:00",
            freeEndTime = "24:00",
            freeSundaysAndHolidays = true,
            evDiscountPercent = 100,
            historicalAverageHourEur = 0.00,
            peakHourMultiplier = 1.00,
            recordedYear = 2026,
            fineRiskPerOverstayHourEur = 0.0,
            notes = "Stalli non tariffati a rotazione libera"
        )
    )

    /**
     * Resolves the matching historical tariff record for a given MicroArea using Firestore records
     * or fallback reference data.
     */
    fun findTariffForArea(
        area: MicroArea,
        historicalTariffs: List<HistoricalTariffRecord> = emptyList()
    ): HistoricalTariffRecord {
        val candidates = if (historicalTariffs.isNotEmpty()) historicalTariffs else DEFAULT_HISTORICAL_TARIFFS
        val parsedRate = parseHourlyRateFromLabel(area.blueLineTariff)

        // Check if area is explicitly a white line free area
        if (parsedRate == 0.0 ||
            area.blueLineTariff.contains("Gratis", ignoreCase = true) ||
            area.blueLineTariff.contains("0,00") ||
            area.whiteLineSpots > 15
        ) {
            candidates.find { it.id == "strisce_bianche_free" }?.let { return it }
        }

        // Respect explicit multi-currency local tariff rates (€, $, £, ¥, CHF) when specified
        if (parsedRate != null && parsedRate > 0.0 && kotlin.math.abs(parsedRate - 1.50) > 0.05 && kotlin.math.abs(parsedRate - 2.50) > 0.05) {
            return HistoricalTariffRecord(
                id = "dynamic_${area.id}",
                zoneId = area.id,
                zoneName = area.name,
                streetPattern = area.streetName,
                hourlyRateEur = parsedRate,
                discount4HoursRateEur = 0.0,
                dailyMaxEur = parsedRate * 8.0,
                freeStartTime = "20:00",
                freeEndTime = "08:00",
                freeSundaysAndHolidays = true,
                evDiscountPercent = 100,
                historicalAverageHourEur = parsedRate,
                peakHourMultiplier = 1.1,
                recordedYear = 2026,
                fineRiskPerOverstayHourEur = 35.0,
                notes = "Tariffa locale rilevata (${area.blueLineTariff})"
            )
        }

        // Check if area is private garage
        if (area.isPrivateGarage || area.name.contains("Garage", ignoreCase = true) || area.name.contains("Park", ignoreCase = true)) {
            candidates.find { it.id == "termini_multipiano_structure" }?.let { return it }
        }

        // Match by street pattern or area id
        val normalized = "${area.id} ${area.name} ${area.streetName}".lowercase()
        val matched = candidates.firstOrNull { record ->
            record.streetPattern.split(",").any { pattern ->
                pattern.isNotBlank() && normalized.contains(pattern.trim().lowercase())
            }
        }
        if (matched != null) return matched

        if (parsedRate == 1.0) {
            return candidates.find { it.id == "esquilino_internal_zone_std" } ?: DEFAULT_HISTORICAL_TARIFFS[1]
        }

        return candidates.find { it.id == "termini_blue_zone_std" } ?: DEFAULT_HISTORICAL_TARIFFS[0]
    }

    /**
     * Calculates projected parking cost based on user-inputted duration and historical Firestore data.
     */
    fun calculatePriceEstimate(
        durationMinutes: Int,
        startEpochMs: Long = System.currentTimeMillis(),
        area: MicroArea,
        vehiclePermit: VehiclePermitType = VehiclePermitType.NONE,
        historicalTariffs: List<HistoricalTariffRecord> = emptyList()
    ): PriceEstimateResult {
        val clampedDuration = durationMinutes.coerceAtLeast(5)
        val tariffRecord = findTariffForArea(area, historicalTariffs)

        val breakdown = mutableListOf<CostBreakdownItem>()
        var savings = 0.0

        // 1. Check for 100% Free White Lines
        if (tariffRecord.hourlyRateEur == 0.0) {
            breakdown.add(
                CostBreakdownItem(
                    label = "Strisce Bianche Non Tariffate",
                    detail = "Sosta gratuita consentita per $clampedDuration minuti",
                    amountEur = 0.0,
                    isDiscountOrFree = true
                )
            )
            return PriceEstimateResult(
                areaId = area.id,
                areaName = area.name,
                streetName = area.streetName,
                totalDurationMinutes = clampedDuration,
                projectedCostEur = 0.0,
                effectivePaidHours = 0.0,
                freeNightHours = 0.0,
                isSundayOrHolidayFree = false,
                isEvExempt = false,
                appliedHourlyRateEur = 0.0,
                historicalAverageCostEur = 0.0,
                differenceVsHistoricalEur = 0.0,
                isCheaperThanHistorical = false,
                suggestedTicketType = "Gratuito (Strisce Bianche)",
                savingsEur = (clampedDuration / 60.0) * 1.50,
                potentialFineRiskEur = 0.0,
                costBreakdown = breakdown,
                calculatedAtEpochMs = startEpochMs
            )
        }

        // 2. Check for Electric Vehicle (EV) zero-emissions municipal exemption
        val isEv = vehiclePermit == VehiclePermitType.ELECTRIC_VEHICLE
        if (isEv && tariffRecord.evDiscountPercent >= 100) {
            val normalCost = (clampedDuration / 60.0) * tariffRecord.hourlyRateEur
            breakdown.add(
                CostBreakdownItem(
                    label = "Esenzione Veicolo Elettrico (100% Green)",
                    detail = "Sosta gratuita strisce blu Roma Mobilità per auto 100% elettriche",
                    amountEur = 0.0,
                    isDiscountOrFree = true
                )
            )
            return PriceEstimateResult(
                areaId = area.id,
                areaName = area.name,
                streetName = area.streetName,
                totalDurationMinutes = clampedDuration,
                projectedCostEur = 0.0,
                effectivePaidHours = 0.0,
                freeNightHours = 0.0,
                isSundayOrHolidayFree = false,
                isEvExempt = true,
                appliedHourlyRateEur = 0.0,
                historicalAverageCostEur = (clampedDuration / 60.0) * tariffRecord.historicalAverageHourEur,
                differenceVsHistoricalEur = -normalCost,
                isCheaperThanHistorical = true,
                suggestedTicketType = "Gratuito (Esenzione EV)",
                savingsEur = normalCost,
                potentialFineRiskEur = 0.0,
                costBreakdown = breakdown,
                calculatedAtEpochMs = startEpochMs
            )
        }

        // 3. Interval simulation minute-by-minute across daytime & nighttime windows
        val calendar = Calendar.getInstance(ROMAN_TIMEZONE).apply {
            timeInMillis = startEpochMs
        }

        var paidMinutes = 0
        var nightFreeMinutes = 0
        var sundayFreeMinutes = 0

        // Sample every 5 minutes for performance and precision
        val stepMinutes = 5
        for (m in 0 until clampedDuration step stepMinutes) {
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val hourOfDay = calendar.get(Calendar.HOUR_OF_DAY)

            val isSunday = dayOfWeek == Calendar.SUNDAY && tariffRecord.freeSundaysAndHolidays
            val isNight = (hourOfDay >= 20 || hourOfDay < 8) && tariffRecord.freeStartTime != "none"

            when {
                isSunday -> sundayFreeMinutes += stepMinutes
                isNight -> nightFreeMinutes += stepMinutes
                else -> paidMinutes += stepMinutes
            }

            calendar.add(Calendar.MINUTE, stepMinutes)
        }

        val effectivePaidHours = (paidMinutes / 60.0)
        val freeNightHours = (nightFreeMinutes / 60.0)
        val isSundayFreeActive = sundayFreeMinutes > 0 && paidMinutes == 0

        // 4. Calculate Base Tariff & 4-Hour Discounted Ticket
        val hourlyRate = tariffRecord.hourlyRateEur
        var rawCost = 0.0
        var suggestedTicket = "Tariffa oraria standard"

        if (paidMinutes == 0) {
            rawCost = 0.0
            suggestedTicket = if (isSundayFreeActive) "Gratuito (Domenica / Festivo)" else "Gratuito (Fascia Notturna 20:00 - 08:00)"
            breakdown.add(
                CostBreakdownItem(
                    label = suggestedTicket,
                    detail = "Nessun pagamento dovuto per l'intervallo selezionato",
                    amountEur = 0.0,
                    isDiscountOrFree = true
                )
            )
        } else {
            // Check 4-hour capped ticket eligibility (€4.00 for 4 hours instead of 4 * €1.50 = €6.00)
            if (effectivePaidHours >= 4.0 && hourlyRate == 1.50 && tariffRecord.discount4HoursRateEur > 0) {
                val fullBlocksOf4H = (effectivePaidHours / 4.0).toInt()
                val remainingPaidHours = effectivePaidHours - (fullBlocksOf4H * 4.0)

                val discountedBlocksCost = fullBlocksOf4H * tariffRecord.discount4HoursRateEur
                val remainderCost = remainingPaidHours * hourlyRate
                rawCost = discountedBlocksCost + remainderCost

                val standardCostWithoutDiscount = effectivePaidHours * hourlyRate
                val blockSavings = (standardCostWithoutDiscount - rawCost).coerceAtLeast(0.0)
                savings += blockSavings

                suggestedTicket = "Ticket agevolato 4 ore (€${String.format(java.util.Locale.ITALY, "%.2f", tariffRecord.discount4HoursRateEur)})"

                breakdown.add(
                    CostBreakdownItem(
                        label = "Ticket Agevolato 4 Ore",
                        detail = "$fullBlocksOf4H x tariffa forfettaria scontata (€${tariffRecord.discount4HoursRateEur} invece di €6,00)",
                        amountEur = discountedBlocksCost
                    )
                )

                if (remainingPaidHours > 0) {
                    breakdown.add(
                        CostBreakdownItem(
                            label = "Ore aggiuntive a tariffa oraria",
                            detail = String.format(java.util.Locale.ITALY, "%.1fh x €%.2f/h", remainingPaidHours, hourlyRate),
                            amountEur = remainderCost
                        )
                    )
                }

                if (blockSavings > 0) {
                    breakdown.add(
                        CostBreakdownItem(
                            label = "Risparmio tariffa 4 ore",
                            detail = "Sconto applicato su tariffa oraria ordinaria",
                            amountEur = -blockSavings,
                            isDiscountOrFree = true
                        )
                    )
                }
            } else {
                rawCost = effectivePaidHours * hourlyRate
                breakdown.add(
                    CostBreakdownItem(
                        label = "Tariffa Sosta Ordinaria (${tariffRecord.zoneName})",
                        detail = String.format(java.util.Locale.ITALY, "%.1fh a €%.2f/h (dalle 08:00 alle 20:00)", effectivePaidHours, hourlyRate),
                        amountEur = rawCost
                    )
                )
            }

            // Cap at daily max if applicable
            if (tariffRecord.dailyMaxEur > 0 && rawCost > tariffRecord.dailyMaxEur) {
                val dailyCapSavings = rawCost - tariffRecord.dailyMaxEur
                savings += dailyCapSavings
                rawCost = tariffRecord.dailyMaxEur
                suggestedTicket = "Massimale Giornaliero (€${tariffRecord.dailyMaxEur})"

                breakdown.add(
                    CostBreakdownItem(
                        label = "Tetto Massimale Giornaliero",
                        detail = "Applicato limite massimo giornaliero di €${tariffRecord.dailyMaxEur}",
                        amountEur = -dailyCapSavings,
                        isDiscountOrFree = true
                    )
                )
            }
        }

        // Add Nighttime / Sunday bonus savings item if hours were free
        if (freeNightHours > 0) {
            val nightSavings = freeNightHours * hourlyRate
            savings += nightSavings
            breakdown.add(
                CostBreakdownItem(
                    label = "Fascia Notturna Gratuita (20:00 - 08:00)",
                    detail = String.format(java.util.Locale.ITALY, "%.1fh di sosta notturna senza pagamento", freeNightHours),
                    amountEur = 0.0,
                    isDiscountOrFree = true
                )
            )
        }

        if (sundayFreeMinutes > 0 && paidMinutes > 0) {
            breakdown.add(
                CostBreakdownItem(
                    label = "Fascia Festiva Domenicale Gratuita",
                    detail = String.format(java.util.Locale.ITALY, "%.1fh di sosta domenicale a costo zero", sundayFreeMinutes / 60.0),
                    amountEur = 0.0,
                    isDiscountOrFree = true
                )
            )
        }

        // 5. Compare against Historical Firestore Average
        val historicalHourly = tariffRecord.historicalAverageHourEur
        val historicalAvgCost = effectivePaidHours * historicalHourly
        val diffVsHistorical = rawCost - historicalAvgCost
        val isCheaper = diffVsHistorical < -0.05

        return PriceEstimateResult(
            areaId = area.id,
            areaName = area.name,
            streetName = area.streetName,
            totalDurationMinutes = clampedDuration,
            projectedCostEur = Math.round(rawCost * 100.0) / 100.0,
            effectivePaidHours = Math.round(effectivePaidHours * 10.0) / 10.0,
            freeNightHours = Math.round(freeNightHours * 10.0) / 10.0,
            isSundayOrHolidayFree = isSundayFreeActive,
            isEvExempt = false,
            appliedHourlyRateEur = hourlyRate,
            historicalAverageCostEur = Math.round(historicalAvgCost * 100.0) / 100.0,
            differenceVsHistoricalEur = Math.round(diffVsHistorical * 100.0) / 100.0,
            isCheaperThanHistorical = isCheaper,
            suggestedTicketType = suggestedTicket,
            savingsEur = Math.round(savings * 100.0) / 100.0,
            potentialFineRiskEur = tariffRecord.fineRiskPerOverstayHourEur,
            costBreakdown = breakdown,
            calculatedAtEpochMs = startEpochMs
        )
    }
}
