package com.example.data.model

enum class WeatherConditionCategory {
    CLEAR_OR_MILD,
    MODERATE_RAIN,
    HEAVY_RAIN,
    SNOW_OR_ICE,
    THUNDERSTORM,
    STRONG_WIND_OR_FOG
}

enum class WeatherAlertSeverity {
    NONE,
    ADVISORY,
    WARNING,
    SEVERE
}

/**
 * Real-time weather condition and its computed impact on outdoor street parking availability.
 */
data class OutdoorParkingWeatherAlert(
    val category: WeatherConditionCategory,
    val severity: WeatherAlertSeverity,
    val titleIt: String,
    val titleEn: String,
    val messageIt: String,
    val messageEn: String,
    val temperatureCelsius: Double,
    val precipitationMmPerHour: Double,
    val snowfallCmPerHour: Double,
    val windSpeedKmh: Double,
    val wmoWeatherCode: Int,
    val outdoorAvailabilityDeltaPercent: Int,
    val coveredGarageBonusRecommendationIt: String,
    val coveredGarageBonusRecommendationEn: String,
    val locationLabel: String = "",
    val fetchedEpochMs: Long = System.currentTimeMillis(),
    val isFromLiveApi: Boolean = true
) {
    val hasActiveWarning: Boolean
        get() = severity != WeatherAlertSeverity.NONE

    val isSevereAlert: Boolean
        get() = severity == WeatherAlertSeverity.WARNING || severity == WeatherAlertSeverity.SEVERE

    /**
     * Adjusts an individual parking area's availability percentage for live weather.
     * Outdoor street areas experience higher occupancy competition or snow/puddle loss;
     * private indoor garages experience milder demand spillover.
     */
    fun adjustAreaAvailability(area: MicroArea): MicroArea {
        if (outdoorAvailabilityDeltaPercent >= 0) return area
        val delta = if (area.isPrivateGarage) {
            (outdoorAvailabilityDeltaPercent / 3).coerceAtMost(-2)
        } else {
            outdoorAvailabilityDeltaPercent
        }
        val adjustedCurrent = (area.baselineAvailability + delta).coerceIn(5, 100)
        val adjustedNextHour = (area.availabilityNextHour + delta).coerceIn(5, 100)
        return area.copy(
            baselineAvailability = adjustedCurrent,
            availabilityNextHour = adjustedNextHour
        )
    }

    companion object {
        fun applyWeatherImpactToMicroAreas(
            areas: List<MicroArea>,
            weatherAlert: OutdoorParkingWeatherAlert?
        ): List<MicroArea> {
            if (weatherAlert == null || weatherAlert.outdoorAvailabilityDeltaPercent >= 0) {
                return areas
            }
            return areas.map { weatherAlert.adjustAreaAvailability(it) }
        }
    }
}
