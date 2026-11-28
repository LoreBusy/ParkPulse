package com.example.util

import android.util.Log
import com.example.data.model.OutdoorParkingWeatherAlert
import com.example.data.model.WeatherAlertSeverity
import com.example.data.model.WeatherConditionCategory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.Locale
import java.util.concurrent.TimeUnit

data class OpenMeteoCurrentDto(
    val temperature_2m: Double? = null,
    val precipitation: Double? = null,
    val rain: Double? = null,
    val showers: Double? = null,
    val snowfall: Double? = null,
    val weather_code: Int? = null,
    val wind_speed_10m: Double? = null
)

data class OpenMeteoHourlyDto(
    val precipitation_probability: List<Int>? = null,
    val precipitation: List<Double>? = null,
    val snowfall: List<Double>? = null,
    val weather_code: List<Int>? = null
)

data class OpenMeteoForecastResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val current: OpenMeteoCurrentDto? = null,
    val hourly: OpenMeteoHourlyDto? = null
)

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,precipitation,rain,showers,snowfall,weather_code,wind_speed_10m",
        @Query("hourly") hourly: String = "precipitation_probability,precipitation,snowfall,weather_code",
        @Query("forecast_days") forecastDays: Int = 1,
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoForecastResponse
}

/**
 * Live weather service powered by Open-Meteo REST API (no API key required, global coverage)
 * using Retrofit + OkHttp + Moshi. Evaluates rain, snow, storms, wind, and fog to warn drivers
 * about reduced outdoor street parking availability.
 */
class WeatherAlertService(
    httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build(),
    baseUrl: String = OPEN_METEO_BASE_URL
) {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val api: OpenMeteoWeatherApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoWeatherApi::class.java)

    private var cachedAlert: OutdoorParkingWeatherAlert? = null
    private var cachedLocation: LatLng? = null
    private var cachedEpochMs: Long = 0L

    /**
     * Fetches real-time weather at [location] via Open-Meteo and maps severe phenomena
     * to outdoor parking availability alerts. Uses a 5-minute / 5 km location cache unless [forceRefresh].
     */
    suspend fun fetchLiveWeatherAlert(
        location: LatLng,
        locationLabel: String = "",
        forceRefresh: Boolean = false
    ): Result<OutdoorParkingWeatherAlert> = withContext(Dispatchers.IO) {
        if (location.latitude == 0.0 && location.longitude == 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Invalid zero coordinates for weather lookup"))
        }

        val now = System.currentTimeMillis()
        val prevLoc = cachedLocation
        val prevAlert = cachedAlert
        if (!forceRefresh && prevLoc != null && prevAlert != null) {
            val movedMeters = SphericalUtil.computeDistanceBetween(prevLoc, location)
            if (movedMeters < CACHE_DISTANCE_METERS && (now - cachedEpochMs) < CACHE_TTL_MS) {
                return@withContext Result.success(prevAlert)
            }
        }

        try {
            val response = api.getForecast(
                latitude = location.latitude,
                longitude = location.longitude
            )
            val alert = parseForecastToAlert(response, locationLabel)
                ?: return@withContext Result.failure(IllegalStateException("Missing current weather payload"))

            cachedAlert = alert
            cachedLocation = location
            cachedEpochMs = now
            Result.success(alert)
        } catch (e: Exception) {
            Log.w(TAG, "Open-Meteo weather fetch failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun clearCache() {
        cachedAlert = null
        cachedLocation = null
        cachedEpochMs = 0L
    }

    companion object {
        private const val TAG = "WeatherAlertService"
        const val OPEN_METEO_BASE_URL = "https://api.open-meteo.com/"
        private const val CACHE_TTL_MS = 5 * 60_000L
        private const val CACHE_DISTANCE_METERS = 5_000.0

        private val SNOW_WMO_CODES = setOf(56, 57, 66, 67, 71, 73, 75, 77, 85, 86)
        private val THUNDERSTORM_WMO_CODES = setOf(95, 96, 99)
        private val HEAVY_RAIN_WMO_CODES = setOf(63, 65, 81, 82)
        private val MODERATE_RAIN_OR_FOG_WMO_CODES = setOf(45, 48, 51, 53, 55, 61, 80)

        fun parseForecastToAlert(
            response: OpenMeteoForecastResponse,
            locationLabel: String = ""
        ): OutdoorParkingWeatherAlert? {
            val current = response.current ?: return null
            val upcomingPrecip = response.hourly?.precipitation?.take(3)?.maxOrNull() ?: 0.0
            val upcomingSnow = response.hourly?.snowfall?.take(3)?.maxOrNull() ?: 0.0
            val upcomingWmo = response.hourly?.weather_code?.take(3).orEmpty()
            return classifyWeather(
                current = current,
                upcomingHourlyMaxPrecipMm = upcomingPrecip,
                upcomingHourlyMaxSnowCm = upcomingSnow,
                upcomingHourlyWmoCodes = upcomingWmo,
                locationLabel = locationLabel,
                isFromLiveApi = true
            )
        }

        /**
         * Classifies Open-Meteo WMO weather codes, precipitation/snowfall rates, and wind gusts
         * into actionable outdoor street parking impact alerts.
         */
        fun classifyWeather(
            current: OpenMeteoCurrentDto,
            upcomingHourlyMaxPrecipMm: Double = 0.0,
            upcomingHourlyMaxSnowCm: Double = 0.0,
            upcomingHourlyWmoCodes: List<Int> = emptyList(),
            locationLabel: String = "",
            isFromLiveApi: Boolean = true
        ): OutdoorParkingWeatherAlert {
            val temp = current.temperature_2m ?: 15.0
            val precip = maxOf(
                current.precipitation ?: 0.0,
                (current.rain ?: 0.0) + (current.showers ?: 0.0)
            )
            val snowfall = current.snowfall ?: 0.0
            val wmo = current.weather_code ?: 0
            val wind = current.wind_speed_10m ?: 0.0
            val effectiveSnow = maxOf(snowfall, upcomingHourlyMaxSnowCm)
            val areaSuffix = if (locationLabel.isNotBlank()) " ($locationLabel)" else ""

            return when {
                wmo in SNOW_WMO_CODES || snowfall >= 0.3 ||
                    (upcomingHourlyMaxSnowCm >= 0.5 && upcomingHourlyWmoCodes.any { it in SNOW_WMO_CODES }) -> {
                    val heavySnow = snowfall >= 1.5 || wmo in listOf(75, 86) || effectiveSnow >= 2.0
                    val delta = if (heavySnow) -35 else -25
                    val snowFormatted = String.format(Locale.US, "%.1f", maxOf(snowfall, effectiveSnow))
                    OutdoorParkingWeatherAlert(
                        category = WeatherConditionCategory.SNOW_OR_ICE,
                        severity = WeatherAlertSeverity.SEVERE,
                        titleIt = if (heavySnow) "Neve Intensa / Ghiaccio$areaSuffix" else "Neve o Pioggia Ghiacciata$areaSuffix",
                        titleEn = if (heavySnow) "Heavy Snow / Ice Alert$areaSuffix" else "Snow or Freezing Rain$areaSuffix",
                        messageIt = "Accumuli fino a ${snowFormatted} cm/h e fondo scivoloso: gli stalli all'aperto su strada si riducono (~$delta%). Preferisci parcheggi coperti.",
                        messageEn = "Snowfall (${snowFormatted} cm/h) and icy curbs cut outdoor street parking (~$delta%). Covered garages recommended.",
                        temperatureCelsius = temp,
                        precipitationMmPerHour = precip,
                        snowfallCmPerHour = snowfall,
                        windSpeedKmh = wind,
                        wmoWeatherCode = wmo,
                        outdoorAvailabilityDeltaPercent = delta,
                        coveredGarageBonusRecommendationIt = "Alta priorità a garage coperti ed evitare vie in pendenza",
                        coveredGarageBonusRecommendationEn = "Prioritize covered garages and avoid steep outdoor streets",
                        locationLabel = locationLabel,
                        isFromLiveApi = isFromLiveApi
                    )
                }

                wmo in THUNDERSTORM_WMO_CODES || upcomingHourlyWmoCodes.any { it in THUNDERSTORM_WMO_CODES } -> {
                    val delta = -30
                    val precipText = String.format(Locale.US, "%.1f", maxOf(precip, upcomingHourlyMaxPrecipMm))
                    OutdoorParkingWeatherAlert(
                        category = WeatherConditionCategory.THUNDERSTORM,
                        severity = WeatherAlertSeverity.SEVERE,
                        titleIt = "Allerta Temporale / Grandine$areaSuffix",
                        titleEn = "Thunderstorm / Hail Alert$areaSuffix",
                        messageIt = "Temporale forte (${precipText} mm/h) in atto o imminente: forte calo di stalli all'aperto disponibili ($delta%) e rischio allagamenti sotto alberi.",
                        messageEn = "Strong thunderstorm (${precipText} mm/h) lowers outdoor spot turnover ($delta%) with hail/flooding risk.",
                        temperatureCelsius = temp,
                        precipitationMmPerHour = precip,
                        snowfallCmPerHour = snowfall,
                        windSpeedKmh = wind,
                        wmoWeatherCode = wmo,
                        outdoorAvailabilityDeltaPercent = delta,
                        coveredGarageBonusRecommendationIt = "Consigliato parcheggio al coperto per protezione grandine",
                        coveredGarageBonusRecommendationEn = "Covered parking strongly advised for hail protection",
                        locationLabel = locationLabel,
                        isFromLiveApi = isFromLiveApi
                    )
                }

                wmo in HEAVY_RAIN_WMO_CODES || precip >= 4.0 || upcomingHourlyMaxPrecipMm >= 5.0 -> {
                    val extremeRain = precip >= 8.0 || wmo in listOf(65, 82)
                    val delta = if (extremeRain) -28 else -20
                    val rainText = String.format(Locale.US, "%.1f", maxOf(precip, upcomingHourlyMaxPrecipMm))
                    OutdoorParkingWeatherAlert(
                        category = WeatherConditionCategory.HEAVY_RAIN,
                        severity = WeatherAlertSeverity.WARNING,
                        titleIt = "Pioggia Intensa in Corso$areaSuffix",
                        titleEn = "Heavy Rain Warning$areaSuffix",
                        messageIt = "Precipitazioni intense (${rainText} mm/h): gli stalli all'aperto si saturano più rapidamente ($delta% disponibilità).",
                        messageEn = "Heavy rainfall (${rainText} mm/h) increases competition for outdoor curb spots ($delta% availability).",
                        temperatureCelsius = temp,
                        precipitationMmPerHour = precip,
                        snowfallCmPerHour = snowfall,
                        windSpeedKmh = wind,
                        wmoWeatherCode = wmo,
                        outdoorAvailabilityDeltaPercent = delta,
                        coveredGarageBonusRecommendationIt = "Suggeriti garage coperti o strisce blu vicine",
                        coveredGarageBonusRecommendationEn = "Try covered garages or closest blue-line bays",
                        locationLabel = locationLabel,
                        isFromLiveApi = isFromLiveApi
                    )
                }

                wmo in MODERATE_RAIN_OR_FOG_WMO_CODES || precip >= 0.8 || wind >= 55.0 -> {
                    val isWindy = wind >= 55.0 && precip < 0.8
                    val delta = -10
                    OutdoorParkingWeatherAlert(
                        category = if (isWindy) WeatherConditionCategory.STRONG_WIND_OR_FOG else WeatherConditionCategory.MODERATE_RAIN,
                        severity = WeatherAlertSeverity.ADVISORY,
                        titleIt = if (isWindy) "Vento Forte nella Zona$areaSuffix" else "Pioggia / Nebbia Attiva$areaSuffix",
                        titleEn = if (isWindy) "High Wind Advisory$areaSuffix" else "Rain / Low Visibility$areaSuffix",
                        messageIt = if (isWindy) {
                            "Raffiche a ${wind.toInt()} km/h: evita parcheggi scoperti sotto alberature instabili ($delta% stalli all'aperto)."
                        } else {
                            "Pioggia moderata (${String.format(Locale.US, "%.1f", precip)} mm/h): leggera riduzione della disponibilità su strada ($delta%)."
                        },
                        messageEn = if (isWindy) {
                            "Wind gusts at ${wind.toInt()} km/h: avoid uncovered spots near trees ($delta% outdoor availability)."
                        } else {
                            "Moderate rain (${String.format(Locale.US, "%.1f", precip)} mm/h): slightly tighter outdoor parking ($delta%)."
                        },
                        temperatureCelsius = temp,
                        precipitationMmPerHour = precip,
                        snowfallCmPerHour = snowfall,
                        windSpeedKmh = wind,
                        wmoWeatherCode = wmo,
                        outdoorAvailabilityDeltaPercent = delta,
                        coveredGarageBonusRecommendationIt = "Verifica opzioni coperte nelle vicinanze",
                        coveredGarageBonusRecommendationEn = "Check covered garages nearby",
                        locationLabel = locationLabel,
                        isFromLiveApi = isFromLiveApi
                    )
                }

                else -> {
                    OutdoorParkingWeatherAlert(
                        category = WeatherConditionCategory.CLEAR_OR_MILD,
                        severity = WeatherAlertSeverity.NONE,
                        titleIt = "Meteo Favorevole$areaSuffix",
                        titleEn = "Clear Parking Weather$areaSuffix",
                        messageIt = "Condizioni regolari (${temp.toInt()}°C): nessun impatto meteo sui parcheggi all'aperto.",
                        messageEn = "Good weather (${temp.toInt()}°C): normal outdoor parking availability.",
                        temperatureCelsius = temp,
                        precipitationMmPerHour = precip,
                        snowfallCmPerHour = snowfall,
                        windSpeedKmh = wind,
                        wmoWeatherCode = wmo,
                        outdoorAvailabilityDeltaPercent = 0,
                        coveredGarageBonusRecommendationIt = "Tutti gli stalli all'aperto operativi",
                        coveredGarageBonusRecommendationEn = "All outdoor spots operating normally",
                        locationLabel = locationLabel,
                        isFromLiveApi = isFromLiveApi
                    )
                }
            }
        }
    }
}
