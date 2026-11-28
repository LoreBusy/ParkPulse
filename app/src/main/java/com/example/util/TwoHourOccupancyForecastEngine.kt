package com.example.util

import android.graphics.Color
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.DepartureSignal
import com.example.data.model.MicroArea
import com.example.data.model.OutdoorParkingWeatherAlert
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.heatmaps.Gradient
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

enum class OccupancyForecastTier(
    val labelIt: String,
    val labelEn: String,
    val accentArgb: Long,
    val fillArgb: Long
) {
    FLUID(
        labelIt = "Fluida",
        labelEn = "Low",
        accentArgb = 0xFF00E676,
        fillArgb = 0x3300E676
    ),
    MODERATE(
        labelIt = "Moderata",
        labelEn = "Moderate",
        accentArgb = 0xFFFFB300,
        fillArgb = 0x33FFB300
    ),
    HIGH(
        labelIt = "Alta",
        labelEn = "High",
        accentArgb = 0xFFFF6D00,
        fillArgb = 0x3DFF6D00
    ),
    CRITICAL(
        labelIt = "Critica",
        labelEn = "Critical",
        accentArgb = 0xFFFF3D00,
        fillArgb = 0x47FF3D00
    )
}

enum class ForecastTrendDirection(val labelIt: String, val labelEn: String) {
    FILLING_UP("In aumento", "Filling up"),
    CLEARING_OUT("In calo", "Clearing out"),
    STABLE("Stabile", "Stable")
}

data class OccupancyForecastPoint(
    val offsetMinutes: Int,
    val targetTimeLabel: String,
    val relativeLabel: String,
    val predictedOccupancyPercent: Int,
    val predictedVacancyPercent: Int,
    val estimatedFreeSpots: Int,
    val tier: OccupancyForecastTier,
    val confidencePercent: Int
)

data class AreaTwoHourOccupancyForecast(
    val area: MicroArea,
    val historicalSource: String,
    val sampleWeeksAnalyzed: Int,
    val points: List<OccupancyForecastPoint>,
    val bestArrivalPoint: OccupancyForecastPoint,
    val peakOccupancyPoint: OccupancyForecastPoint,
    val trendDirection: ForecastTrendDirection,
    val arrivalAdviceIt: String,
    val arrivalAdviceEn: String
) {
    fun pointAtOffset(offsetMinutes: Int): OccupancyForecastPoint {
        val clamped = offsetMinutes.coerceIn(0, 120)
        return points.minByOrNull { kotlin.math.abs(it.offsetMinutes - clamped) }
            ?: points.first()
    }
}

object TwoHourOccupancyForecastEngine {

    val HORIZON_STEPS_MINUTES = listOf(0, 15, 30, 45, 60, 75, 90, 105, 120)

    val PREDICTED_OCCUPANCY_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.argb(0, 0, 230, 118),     // Transparent clear outer ring
            Color.rgb(0, 230, 118),          // Fluid (<50% occupied)
            Color.rgb(255, 193, 7),          // Moderate (50-70% occupied)
            Color.rgb(255, 109, 0),          // High demand (70-85% occupied)
            Color.rgb(229, 57, 53),          // Heavy occupancy (85-95%)
            Color.rgb(183, 28, 28)           // Saturated (95-100%)
        )
        val startPoints = floatArrayOf(0.0f, 0.20f, 0.48f, 0.68f, 0.85f, 1.0f)
        Gradient(colors, startPoints)
    }

    /**
     * Computes a smooth 2-hour occupancy forecast (0..120 minutes at 15-min resolution)
     * by interpolating hourly trends stored in Firestore (/parking_historical_trends) and blending
     * current live telemetry, departure signals, and weather effects.
     */
    fun computeAreaForecast(
        area: MicroArea,
        historical: AreaHistoricalAvailability,
        nowMillis: Long = System.currentTimeMillis(),
        activeSignals: List<DepartureSignal> = emptyList(),
        weatherAlert: OutdoorParkingWeatherAlert? = null,
        timeZone: TimeZone = TimeZone.getTimeZone("Europe/Rome")
    ): AreaTwoHourOccupancyForecast {
        val baseCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }
        val currentHour = baseCal.get(Calendar.HOUR_OF_DAY)
        val currentMinute = baseCal.get(Calendar.MINUTE)
        val recordMap = historical.hourlyRecords.associateBy { it.hourOfDay }

        val areaSignalsCount = activeSignals.count { it.microAreaId == area.id } + area.activeSignalsCount
        val currentLiveOccupancy = (100 - area.baselineAvailability).coerceIn(5, 98)
        val histCurrentVacancy = recordMap[currentHour]?.vacancyRatePercent ?: historical.currentVacancyRate
        val histCurrentOccupancy = (100 - histCurrentVacancy).coerceIn(5, 98)
        val liveCalibrationDelta = currentLiveOccupancy - histCurrentOccupancy

        val weatherOccupancyDelta = if (weatherAlert?.isSevereAlert == true && !area.isPrivateGarage) {
            (-weatherAlert.outdoorAvailabilityDeltaPercent).coerceIn(0, 16)
        } else {
            0
        }

        val estimatedCapacity = when {
            area.isPrivateGarage -> 120
            area.whiteLineSpots > 0 -> (area.whiteLineSpots * 2).coerceAtLeast(36)
            else -> 42
        }

        val points = HORIZON_STEPS_MINUTES.map { offsetMin ->
            val pointCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, offsetMin)
            }
            val pHour = pointCal.get(Calendar.HOUR_OF_DAY)
            val pMin = pointCal.get(Calendar.MINUTE)
            val nextHour = (pHour + 1) % 24

            val occH0 = (100 - (recordMap[pHour]?.vacancyRatePercent ?: histCurrentVacancy)).toDouble()
            val occH1 = (100 - (recordMap[nextHour]?.vacancyRatePercent ?: histCurrentVacancy)).toDouble()
            val fraction = pMin / 60.0
            val interpolatedHistOcc = occH0 + (occH1 - occH0) * fraction

            // Live telemetry bias decays smoothly across the 2-hour horizon toward Firestore historical curve
            val liveWeight = (1.0 - (offsetMin / 150.0)).coerceIn(0.20, 1.0)
            val signalRelief = if (offsetMin <= 20) (areaSignalsCount * 4.0) else (areaSignalsCount * 1.2)
            val predictedOcc = (interpolatedHistOcc + liveCalibrationDelta * liveWeight + weatherOccupancyDelta - signalRelief)
                .roundToInt()
                .coerceIn(6, 98)

            val predictedVac = (100 - predictedOcc).coerceIn(2, 94)
            val freeSpots = ((estimatedCapacity * predictedVac) / 100.0).roundToInt().coerceAtLeast(if (predictedVac >= 15) 1 else 0)

            val tier = classifyTier(predictedOcc)
            val timeStr = String.format(Locale.ITALY, "%02d:%02d", pHour, pMin)
            val relLabel = when (offsetMin) {
                0 -> "Ora"
                60 -> "+1h"
                120 -> "+2h"
                else -> "+${offsetMin}m"
            }
            val confidence = ((86 + (historical.sampleWeeksAnalyzed.coerceAtMost(14) * 0.6)) - (offsetMin / 22.0))
                .roundToInt()
                .coerceIn(68, 96)

            OccupancyForecastPoint(
                offsetMinutes = offsetMin,
                targetTimeLabel = timeStr,
                relativeLabel = relLabel,
                predictedOccupancyPercent = predictedOcc,
                predictedVacancyPercent = predictedVac,
                estimatedFreeSpots = freeSpots,
                tier = tier,
                confidencePercent = confidence
            )
        }

        val futureCandidates = points.drop(1) // +15m .. +120m
        val bestPoint = futureCandidates.minByOrNull { it.predictedOccupancyPercent } ?: points.first()
        val peakPoint = points.maxByOrNull { it.predictedOccupancyPercent } ?: points.first()

        val startOcc = points.first().predictedOccupancyPercent
        val endOcc = points.last().predictedOccupancyPercent
        val trend = when {
            endOcc - startOcc >= 6 -> ForecastTrendDirection.FILLING_UP
            startOcc - endOcc >= 6 -> ForecastTrendDirection.CLEARING_OUT
            else -> ForecastTrendDirection.STABLE
        }

        val adviceIt = when {
            bestPoint.predictedOccupancyPercent <= 55 ->
                "Arrivo ideale alle ${bestPoint.targetTimeLabel} (${bestPoint.relativeLabel}): occupazione ${bestPoint.predictedOccupancyPercent}% (~${bestPoint.estimatedFreeSpots} stalli liberi)."
            trend == ForecastTrendDirection.FILLING_UP ->
                "Domanda in crescita (+${(endOcc - startOcc).coerceAtLeast(1)}% in 2h): anticipa l'arrivo verso le ${bestPoint.targetTimeLabel}."
            trend == ForecastTrendDirection.CLEARING_OUT ->
                "Decongestione prevista verso le ${bestPoint.targetTimeLabel} (${bestPoint.predictedOccupancyPercent}% occupato)."
            else ->
                "Occupazione stabile (${startOcc}% → ${endOcc}%): finestra migliore alle ${bestPoint.targetTimeLabel}."
        }

        val adviceEn = when {
            bestPoint.predictedOccupancyPercent <= 55 ->
                "Best arrival at ${bestPoint.targetTimeLabel} (${bestPoint.relativeLabel}): ${bestPoint.predictedOccupancyPercent}% full (~${bestPoint.estimatedFreeSpots} free spots)."
            trend == ForecastTrendDirection.FILLING_UP ->
                "Demand rising (+${(endOcc - startOcc).coerceAtLeast(1)}% in 2h): arrive closer to ${bestPoint.targetTimeLabel}."
            trend == ForecastTrendDirection.CLEARING_OUT ->
                "Area easing around ${bestPoint.targetTimeLabel} (${bestPoint.predictedOccupancyPercent}% full)."
            else ->
                "Steady occupancy (${startOcc}% → ${endOcc}%): best window at ${bestPoint.targetTimeLabel}."
        }

        return AreaTwoHourOccupancyForecast(
            area = area,
            historicalSource = historical.dataSource,
            sampleWeeksAnalyzed = historical.sampleWeeksAnalyzed,
            points = points,
            bestArrivalPoint = bestPoint,
            peakOccupancyPoint = peakPoint,
            trendDirection = trend,
            arrivalAdviceIt = adviceIt,
            arrivalAdviceEn = adviceEn
        )
    }

    fun computeForecastsForAreas(
        areas: List<MicroArea>,
        historicalTrendsByArea: Map<String, AreaHistoricalAvailability>,
        nowMillis: Long = System.currentTimeMillis(),
        activeSignals: List<DepartureSignal> = emptyList(),
        weatherAlert: OutdoorParkingWeatherAlert? = null
    ): List<AreaTwoHourOccupancyForecast> {
        if (areas.isEmpty()) return emptyList()
        return areas.map { area ->
            val hist = historicalTrendsByArea[area.id]
                ?: AreaHistoricalAvailability.generateBaseline(area)
            computeAreaForecast(
                area = area,
                historical = hist,
                nowMillis = nowMillis,
                activeSignals = activeSignals,
                weatherAlert = weatherAlert
            )
        }
    }

    /**
     * Generates Google Maps WeightedLatLng points reflecting predicted parking occupancy
     * across all parking zones for the chosen arrival horizon (0..120 minutes).
     */
    fun buildPredictedHeatmapPoints(
        forecasts: List<AreaTwoHourOccupancyForecast>,
        horizonMinutes: Int
    ): List<WeightedLatLng> {
        if (forecasts.isEmpty()) return emptyList()
        val points = mutableListOf<WeightedLatLng>()
        forecasts.forEach { forecast ->
            val pt = forecast.pointAtOffset(horizonMinutes)
            val weight = (pt.predictedOccupancyPercent / 100.0).coerceIn(0.10, 1.0)
            val area = forecast.area
            points.add(WeightedLatLng(LatLng(area.latitude, area.longitude), weight))

            val spreadOffsets = listOf(
                0.00038 to 0.00018,
                -0.00038 to -0.00018,
                0.00016 to -0.00038,
                -0.00016 to 0.00038
            )
            spreadOffsets.forEach { (dLat, dLng) ->
                points.add(
                    WeightedLatLng(
                        LatLng(area.latitude + dLat, area.longitude + dLng),
                        (weight * 0.78).coerceIn(0.08, 0.96)
                    )
                )
            }
        }
        return points
    }

    fun createPredictedOccupancyTileProvider(
        forecasts: List<AreaTwoHourOccupancyForecast>,
        horizonMinutes: Int,
        radius: Int = 46,
        opacity: Double = 0.80
    ): HeatmapTileProvider? {
        val weighted = buildPredictedHeatmapPoints(forecasts, horizonMinutes)
        if (weighted.isEmpty()) return null
        return HeatmapTileProvider.Builder()
            .weightedData(weighted)
            .radius(radius.coerceIn(10, 50))
            .opacity(opacity.coerceIn(0.0, 1.0))
            .gradient(PREDICTED_OCCUPANCY_GRADIENT)
            .build()
    }

    fun classifyTier(occupancyPercent: Int): OccupancyForecastTier = when {
        occupancyPercent >= 88 -> OccupancyForecastTier.CRITICAL
        occupancyPercent >= 74 -> OccupancyForecastTier.HIGH
        occupancyPercent >= 54 -> OccupancyForecastTier.MODERATE
        else -> OccupancyForecastTier.FLUID
    }
}
