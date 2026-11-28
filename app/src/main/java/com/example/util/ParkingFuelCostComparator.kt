package com.example.util

import com.example.data.model.HistoricalTariffRecord
import com.example.data.model.MicroArea
import com.example.data.model.NearbyGarageRate
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.google.android.gms.maps.model.LatLng
import java.util.Locale
import kotlin.math.roundToInt

data class FuelTripCostEstimate(
    val fuelType: VehicleFuelType,
    val travelDistanceKm: Double,
    val unitsConsumed: Double,
    val unitLabel: String,
    val unitPriceEur: Double,
    val estimatedFuelCostEur: Double,
    val isRoundTrip: Boolean
)

data class ParkingCostEffectivenessComparison(
    val area: MicroArea,
    val fuelTripCost: FuelTripCostEstimate,
    val estimatedParkingFeeEur: Double,
    val totalCombinedCostEur: Double,
    val fuelSharePercent: Int,
    val parkingSharePercent: Int,
    val savingsVsCostliestEur: Double,
    val costEffectivenessRank: Int,
    val isBestValue: Boolean,
    val isCheapestTotal: Boolean,
    val efficiencyVerdictIt: String
) {
    val formattedTotalCost: String
        get() = String.format(Locale.ITALIAN, "€ %.2f", totalCombinedCostEur)

    val formattedFuelCost: String
        get() = String.format(Locale.ITALIAN, "€ %.2f", fuelTripCost.estimatedFuelCostEur)

    val formattedParkingFee: String
        get() = if (estimatedParkingFeeEur <= 0.009) {
            "Gratis"
        } else {
            String.format(Locale.ITALIAN, "€ %.2f", estimatedParkingFeeEur)
        }
}

data class GarageTotalCostBreakdown(
    val garageId: String,
    val travelDistanceKm: Double,
    val estimatedFuelCostEur: Double,
    val estimatedParkingFeeEur: Double,
    val totalCombinedCostEur: Double,
    val fuelUnitLabel: String
) {
    val formattedTotal: String
        get() = String.format(Locale.ITALIAN, "€%.2f", totalCombinedCostEur)

    val formattedFuelCost: String
        get() = String.format(Locale.ITALIAN, "€%.2f", estimatedFuelCostEur)
}

/**
 * Combines route travel distance, vehicle fuel/electricity consumption, and municipal/garage
 * parking tariffs to help drivers compare the net cost-effectiveness of parking options.
 */
object ParkingFuelCostComparator {

    private const val URBAN_ROAD_TORTUOSITY_FACTOR = 1.24

    fun defaultUnitPriceEur(fuelType: VehicleFuelType): Double = when (fuelType) {
        VehicleFuelType.PETROL -> 1.82
        VehicleFuelType.DIESEL -> 1.74
        VehicleFuelType.HYBRID -> 1.82
        VehicleFuelType.LPG_CNG -> 0.73
        VehicleFuelType.ELECTRIC -> 0.59
    }

    fun unitLabel(fuelType: VehicleFuelType): String = when (fuelType) {
        VehicleFuelType.ELECTRIC -> "kWh"
        else -> "L"
    }

    /**
     * Estimates travel fuel or charging energy cost for reaching a destination [distanceMeters] away.
     */
    fun estimateTravelFuelCost(
        distanceMeters: Int,
        fuelType: VehicleFuelType,
        roundTrip: Boolean = true,
        customUnitPriceEur: Double? = null,
        crossesActiveZtl: Boolean = false
    ): FuelTripCostEstimate {
        val baseKm = (distanceMeters.coerceAtLeast(50) / 1000.0) * URBAN_ROAD_TORTUOSITY_FACTOR
        val tripKm = baseKm * if (roundTrip) 2.0 else 1.0
        val effectiveMeters = (tripKm * 1000.0).roundToInt().coerceAtLeast(100)

        val fuelReport = FuelOptimizationEngine.calculateFuelReport(
            distanceMeters = effectiveMeters,
            isCrossingActiveZtl = crossesActiveZtl,
            avoidedZtlName = null,
            mode = RouteOptimizationMode.ECO_FRIENDLY,
            fuelType = fuelType
        )

        val consumed = if (fuelType == VehicleFuelType.ELECTRIC) {
            fuelReport.energyKwh.coerceAtLeast(0.05)
        } else {
            fuelReport.fuelConsumptionLiters.coerceAtLeast(0.02)
        }
        val pricePerUnit = (customUnitPriceEur ?: defaultUnitPriceEur(fuelType)).coerceIn(0.10, 5.0)
        val costEur = Math.round((consumed * pricePerUnit) * 100.0) / 100.0

        return FuelTripCostEstimate(
            fuelType = fuelType,
            travelDistanceKm = Math.round(tripKm * 100.0) / 100.0,
            unitsConsumed = Math.round(consumed * 100.0) / 100.0,
            unitLabel = unitLabel(fuelType),
            unitPriceEur = pricePerUnit,
            estimatedFuelCostEur = costEur,
            isRoundTrip = roundTrip
        )
    }

    /**
     * Computes a ranked comparison of [areas] from [origin] combining estimated travel fuel cost
     * and estimated parking tariff for [durationMinutes].
     */
    fun compareLocationsCostEffectiveness(
        origin: LatLng,
        areas: List<MicroArea>,
        durationMinutes: Int,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
        vehiclePermit: VehiclePermitType = VehiclePermitType.NONE,
        historicalTariffs: List<HistoricalTariffRecord> = emptyList(),
        roundTrip: Boolean = true,
        customFuelPriceEur: Double? = null,
        startEpochMs: Long = System.currentTimeMillis()
    ): List<ParkingCostEffectivenessComparison> {
        if (areas.isEmpty()) return emptyList()

        data class RawEntry(
            val area: MicroArea,
            val fuelTrip: FuelTripCostEstimate,
            val parkingFeeEur: Double,
            val totalEur: Double,
            val valueScore: Double
        )

        val rawEntries = areas.map { area ->
            val straightDistMeters = SmartNavigatorEngine.calculateDistanceMeters(
                origin,
                LatLng(area.latitude, area.longitude)
            ).coerceAtLeast(area.distanceMeters.coerceAtLeast(60))

            val crossesZtl = area.isZtlBoundary && vehiclePermit == VehiclePermitType.NONE
            val fuelTrip = estimateTravelFuelCost(
                distanceMeters = straightDistMeters,
                fuelType = fuelType,
                roundTrip = roundTrip,
                customUnitPriceEur = customFuelPriceEur,
                crossesActiveZtl = crossesZtl
            )

            val priceEstimate = ParkingPriceEstimator.calculatePriceEstimate(
                durationMinutes = durationMinutes,
                startEpochMs = startEpochMs,
                area = area,
                vehiclePermit = vehiclePermit,
                historicalTariffs = historicalTariffs
            )
            val parkingFee = priceEstimate.projectedCostEur
            val totalCost = Math.round((fuelTrip.estimatedFuelCostEur + parkingFee) * 100.0) / 100.0

            // Value score balances net money + penalty for nearly-full lots so full spots don't top value rank
            val saturationPenalty = when {
                area.baselineAvailability <= 20 -> 2.80
                area.baselineAvailability <= 35 -> 0.90
                else -> 0.0
            }
            val availabilityReward = (area.baselineAvailability / 100.0) * 0.45
            val valueScore = totalCost + saturationPenalty - availabilityReward

            RawEntry(
                area = area,
                fuelTrip = fuelTrip,
                parkingFeeEur = parkingFee,
                totalEur = totalCost,
                valueScore = valueScore
            )
        }

        val maxTotal = rawEntries.maxOf { it.totalEur }
        val minTotalId = rawEntries.minByOrNull { it.totalEur }?.area?.id
        val sorted = rawEntries.sortedWith(
            compareBy<RawEntry> { it.valueScore }.thenBy { it.totalEur }
        )
        val bestValueId = sorted.firstOrNull()?.area?.id

        return sorted.mapIndexed { index, entry ->
            val savings = (maxTotal - entry.totalEur).coerceAtLeast(0.0).let {
                Math.round(it * 100.0) / 100.0
            }
            val denom = entry.totalEur.coerceAtLeast(0.01)
            val fuelShare = ((entry.fuelTrip.estimatedFuelCostEur / denom) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
            val parkingShare = (100 - fuelShare).coerceIn(0, 100)

            val isBestValue = entry.area.id == bestValueId
            val isCheapestTotal = entry.area.id == minTotalId

            val verdict = when {
                isBestValue && entry.area.baselineAvailability >= 60 ->
                    if (savings >= 0.30) {
                        "Scelta migliore: risparmi €${String.format(Locale.ITALIAN, "%.2f", savings)} e hai ${entry.area.baselineAvailability}% posti liberi"
                    } else {
                        "Miglior equilibrio tra costo totale (€${String.format(Locale.ITALIAN, "%.2f", entry.totalEur)}) e posti liberi"
                    }
                isCheapestTotal && entry.area.baselineAvailability <= 25 ->
                    "Più economico (€${String.format(Locale.ITALIAN, "%.2f", entry.totalEur)}) ma quasi pieno (${entry.area.baselineAvailability}%)"
                isCheapestTotal ->
                    "Costo totale minimo (Carb. + Sosta): -€${String.format(Locale.ITALIAN, "%.2f", savings)} rispetto al max"
                entry.parkingFeeEur == 0.0 ->
                    "Sosta gratuita: paghi solo €${String.format(Locale.ITALIAN, "%.2f", entry.fuelTrip.estimatedFuelCostEur)} di percorso"
                else ->
                    "Carburante €${String.format(Locale.ITALIAN, "%.2f", entry.fuelTrip.estimatedFuelCostEur)} + Sosta €${String.format(Locale.ITALIAN, "%.2f", entry.parkingFeeEur)}"
            }

            ParkingCostEffectivenessComparison(
                area = entry.area,
                fuelTripCost = entry.fuelTrip,
                estimatedParkingFeeEur = entry.parkingFeeEur,
                totalCombinedCostEur = entry.totalEur,
                fuelSharePercent = fuelShare,
                parkingSharePercent = parkingShare,
                savingsVsCostliestEur = savings,
                costEffectivenessRank = index + 1,
                isBestValue = isBestValue,
                isCheapestTotal = isCheapestTotal,
                efficiencyVerdictIt = verdict
            )
        }
    }

    fun compareGarageWithFuelCost(
        origin: LatLng,
        garage: NearbyGarageRate,
        durationHours: Double = 2.0,
        fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
        roundTrip: Boolean = true,
        customFuelPriceEur: Double? = null
    ): GarageTotalCostBreakdown {
        val straightDistMeters = SmartNavigatorEngine.calculateDistanceMeters(
            origin,
            LatLng(garage.latitude, garage.longitude)
        ).coerceAtLeast(garage.distanceMeters.coerceAtLeast(80))

        val fuelTrip = estimateTravelFuelCost(
            distanceMeters = straightDistMeters,
            fuelType = fuelType,
            roundTrip = roundTrip,
            customUnitPriceEur = customFuelPriceEur
        )

        val fee = (garage.hourlyRateEur * durationHours.coerceAtLeast(0.5))
            .coerceAtMost(if (garage.dailyMaxEur > 0) garage.dailyMaxEur else Double.MAX_VALUE)
            .let { Math.round(it * 100.0) / 100.0 }
        val total = Math.round((fuelTrip.estimatedFuelCostEur + fee) * 100.0) / 100.0

        return GarageTotalCostBreakdown(
            garageId = garage.id,
            travelDistanceKm = fuelTrip.travelDistanceKm,
            estimatedFuelCostEur = fuelTrip.estimatedFuelCostEur,
            estimatedParkingFeeEur = fee,
            totalCombinedCostEur = total,
            fuelUnitLabel = fuelTrip.unitLabel
        )
    }
}
