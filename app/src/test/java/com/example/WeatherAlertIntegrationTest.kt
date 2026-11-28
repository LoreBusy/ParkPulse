package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.model.MicroArea
import com.example.data.model.OutdoorParkingWeatherAlert
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.ViewMode
import com.example.data.model.WeatherAlertSeverity
import com.example.data.model.WeatherConditionCategory
import com.example.data.repository.ParkingRepository
import com.example.ui.components.WeatherAlertBanner
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.ParkingNotificationService
import com.example.util.WeatherAlertService
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherAlertIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            val options = com.google.firebase.FirebaseOptions.Builder()
                .setApplicationId("com.aistudio.parcheggiroma.epwqyt")
                .setProjectId("parcheggiroma-epwqyt")
                .setApiKey("AIzaSyFakeKeyForRobolectricTesting123456")
                .build()
            com.google.firebase.FirebaseApp.initializeApp(context, options)
        }
        try {
            WorkManager.initialize(context, Configuration.Builder().build())
        } catch (_: Exception) {
        }
        val app = context.applicationContext as Application
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
    }

    private fun buildMockWeatherService(
        code: Int = 200,
        jsonBody: String,
        onRequestUrl: ((String) -> Unit)? = null
    ): WeatherAlertService {
        val mockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                onRequestUrl?.invoke(url)
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (code == 200) "OK" else "Error")
                    .body(jsonBody.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()
        return WeatherAlertService(httpClient = mockClient)
    }

    @Test
    fun `open meteo heavy rain forecast produces warning alert and verifies request coordinates`() = runBlocking {
        var capturedUrl = ""
        val heavyRainJson = """
            {
              "latitude": 41.9028,
              "longitude": 12.4964,
              "current": {
                "temperature_2m": 13.4,
                "precipitation": 9.2,
                "rain": 9.2,
                "showers": 0.0,
                "snowfall": 0.0,
                "weather_code": 65,
                "wind_speed_10m": 22.0
              },
              "hourly": {
                "precipitation_probability": [90, 85, 70],
                "precipitation": [9.2, 6.4, 3.1],
                "snowfall": [0.0, 0.0, 0.0],
                "weather_code": [65, 63, 61]
              }
            }
        """.trimIndent()

        val service = buildMockWeatherService(200, heavyRainJson) { url ->
            capturedUrl = url
        }

        val result = service.fetchLiveWeatherAlert(
            location = LatLng(41.9028, 12.4964),
            locationLabel = "Roma Centro",
            forceRefresh = true
        )

        assertTrue(result.isSuccess)
        val alert = result.getOrThrow()
        assertTrue(capturedUrl.contains("latitude=41.9028"))
        assertTrue(capturedUrl.contains("longitude=12.4964"))
        assertEquals(WeatherConditionCategory.HEAVY_RAIN, alert.category)
        assertEquals(WeatherAlertSeverity.WARNING, alert.severity)
        assertTrue(alert.hasActiveWarning)
        assertTrue(alert.isSevereAlert)
        assertEquals(-28, alert.outdoorAvailabilityDeltaPercent)
        assertTrue(alert.titleIt.contains("Pioggia Intensa"))
    }

    @Test
    fun `open meteo heavy snow forecast classifies severe snow alert`() = runBlocking {
        val snowJson = """
            {
              "latitude": 45.4642,
              "longitude": 9.1900,
              "current": {
                "temperature_2m": -1.5,
                "precipitation": 2.4,
                "rain": 0.0,
                "showers": 0.0,
                "snowfall": 2.1,
                "weather_code": 75,
                "wind_speed_10m": 18.0
              }
            }
        """.trimIndent()

        val service = buildMockWeatherService(200, snowJson)
        val alert = service.fetchLiveWeatherAlert(
            location = LatLng(45.4642, 9.1900),
            locationLabel = "Milano",
            forceRefresh = true
        ).getOrThrow()

        assertEquals(WeatherConditionCategory.SNOW_OR_ICE, alert.category)
        assertEquals(WeatherAlertSeverity.SEVERE, alert.severity)
        assertEquals(-35, alert.outdoorAvailabilityDeltaPercent)
        assertTrue(alert.titleIt.contains("Neve Intensa"))
    }

    @Test
    fun `open meteo clear sky forecast yields NONE severity and no impact`() = runBlocking {
        val clearJson = """
            {
              "latitude": 40.8518,
              "longitude": 14.2681,
              "current": {
                "temperature_2m": 22.0,
                "precipitation": 0.0,
                "rain": 0.0,
                "showers": 0.0,
                "snowfall": 0.0,
                "weather_code": 0,
                "wind_speed_10m": 8.0
              }
            }
        """.trimIndent()

        val service = buildMockWeatherService(200, clearJson)
        val alert = service.fetchLiveWeatherAlert(LatLng(40.8518, 14.2681), "Napoli").getOrThrow()

        assertEquals(WeatherConditionCategory.CLEAR_OR_MILD, alert.category)
        assertEquals(WeatherAlertSeverity.NONE, alert.severity)
        assertFalse(alert.hasActiveWarning)
        assertEquals(0, alert.outdoorAvailabilityDeltaPercent)
    }

    @Test
    fun `weather api http failure returns failure without fabricating storm data`() = runBlocking {
        val service = buildMockWeatherService(500, """{"error":true,"reason":"Server error"}""")
        val result = service.fetchLiveWeatherAlert(LatLng(48.8566, 2.3522), "Paris")

        assertTrue(result.isFailure)
    }

    @Test
    fun `location cache reuses response within 5km and refreshes after clearCache`() = runBlocking {
        var networkCalls = 0
        val rainJson = """
            {
              "current": {
                "temperature_2m": 11.0,
                "precipitation": 6.5,
                "snowfall": 0.0,
                "weather_code": 63,
                "wind_speed_10m": 15.0
              }
            }
        """.trimIndent()

        val service = buildMockWeatherService(200, rainJson) { networkCalls++ }

        service.fetchLiveWeatherAlert(LatLng(41.9028, 12.4964), "Roma")
        service.fetchLiveWeatherAlert(LatLng(41.9050, 12.4980), "Roma")
        assertEquals("Expected cache reuse within 5km/5min", 1, networkCalls)

        service.clearCache()
        service.fetchLiveWeatherAlert(LatLng(41.9050, 12.4980), "Roma")
        assertEquals("Expected network call after cache cleared", 2, networkCalls)
    }

    @Test
    fun `weather impact adjustment reduces outdoor street spots much more than covered garages`() {
        val outdoorStreet = MicroArea(
            id = "street_1",
            name = "Via Outdoor Test",
            streetName = "Via Outdoor Test",
            latitude = 41.90,
            longitude = 12.49,
            distanceMeters = 120,
            radiusMeters = 50,
            baselineAvailability = 70,
            blueLineTariff = "€1.20/ora",
            whiteLineSpots = 10,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lun 06:00-08:00",
            normX = 0.5f,
            normY = 0.5f,
            availabilityNextHour = 65,
            isPrivateGarage = false
        )
        val coveredGarage = MicroArea(
            id = "garage_1",
            name = "Garage Coperto Test",
            streetName = "Via Garage Test",
            latitude = 41.90,
            longitude = 12.49,
            distanceMeters = 140,
            radiusMeters = 45,
            baselineAvailability = 70,
            blueLineTariff = "€3.00/ora",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Nessuna",
            normX = 0.52f,
            normY = 0.52f,
            availabilityNextHour = 65,
            isPrivateGarage = true
        )

        val stormAlert = OutdoorParkingWeatherAlert(
            category = WeatherConditionCategory.THUNDERSTORM,
            severity = WeatherAlertSeverity.SEVERE,
            titleIt = "Allerta Temporale",
            titleEn = "Thunderstorm Alert",
            messageIt = "Temporale intenso",
            messageEn = "Strong thunderstorm",
            temperatureCelsius = 14.0,
            precipitationMmPerHour = 11.0,
            snowfallCmPerHour = 0.0,
            windSpeedKmh = 45.0,
            wmoWeatherCode = 95,
            outdoorAvailabilityDeltaPercent = -30,
            coveredGarageBonusRecommendationIt = "Garage coperti",
            coveredGarageBonusRecommendationEn = "Covered garages"
        )

        val adjusted = OutdoorParkingWeatherAlert.applyWeatherImpactToMicroAreas(
            areas = listOf(outdoorStreet, coveredGarage),
            weatherAlert = stormAlert
        )

        assertEquals(40, adjusted[0].baselineAvailability)
        assertEquals(35, adjusted[0].availabilityNextHour)
        assertEquals(60, adjusted[1].baselineAvailability)
        assertTrue(adjusted[1].baselineAvailability > adjusted[0].baselineAvailability)
    }

    @Test
    fun `viewModel weather refresh sets state posts system notification and filters covered garages`() = runBlocking {
        val snowJson = """
            {
              "current": {
                "temperature_2m": -0.8,
                "precipitation": 3.0,
                "snowfall": 1.8,
                "weather_code": 75,
                "wind_speed_10m": 25.0
              }
            }
        """.trimIndent()
        val mockWeatherService = buildMockWeatherService(200, snowJson)
        val viewModel = ParkingViewModel(
            repository = ParkingRepository(),
            weatherAlertService = mockWeatherService
        )

        viewModel.refreshWeatherForLocation(
            location = LatLng(45.0703, 7.6869),
            locationLabel = "Torino",
            context = context,
            forceRefresh = true
        )

        var attempts = 0
        while (viewModel.currentUiState.activeWeatherAlert == null && attempts < 40) {
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            delay(50)
            attempts++
        }

        val activeAlert = viewModel.currentUiState.activeWeatherAlert
        assertNotNull("Expected activeWeatherAlert to populate", activeAlert)
        assertEquals(WeatherConditionCategory.SNOW_OR_ICE, activeAlert?.category)
        assertFalse(viewModel.currentUiState.isWeatherBannerDismissed)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val postedWeatherNotif = Shadows.shadowOf(nm).allNotifications.any {
            Shadows.shadowOf(nm).getNotification(ParkingNotificationService.NOTIFICATION_ID_WEATHER) != null
        }
        assertTrue("Expected weather notification with ID_WEATHER posted", postedWeatherNotif)

        val collectedState = viewModel.uiState.first()
        val outdoorSample = collectedState.filteredMicroAreas.firstOrNull { !it.isPrivateGarage }
        if (outdoorSample != null) {
            val rawSample = collectedState.microAreas.first { it.id == outdoorSample.id }
            assertTrue(outdoorSample.baselineAvailability <= rawSample.baselineAvailability)
        }

        viewModel.filterGaragesForSevereWeather()
        assertEquals(ViewMode.MAP, viewModel.currentUiState.viewMode)
        assertEquals(ParkingTypeCategory.PRIVATE, viewModel.currentUiState.selectedCategory)

        viewModel.dismissWeatherAlertBanner()
        assertTrue(viewModel.currentUiState.isWeatherBannerDismissed)
    }

    @Test
    fun `handleLaunchIntent with EXTRA_FILTER_CATEGORY PRIVATE activates covered garage filter`() {
        val viewModel = ParkingViewModel(repository = ParkingRepository())
        val intent = Intent().apply {
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_FILTER_CATEGORY", "PRIVATE")
        }
        viewModel.handleLaunchIntent(intent)

        assertEquals(ViewMode.MAP, viewModel.currentUiState.viewMode)
        assertEquals(ParkingTypeCategory.PRIVATE, viewModel.currentUiState.selectedCategory)
    }

    @Test
    fun `weather alert banner renders metrics delta and invokes garage filter and dismiss actions`() {
        var filterClicked = false
        var dismissClicked = false
        val alert = OutdoorParkingWeatherAlert(
            category = WeatherConditionCategory.HEAVY_RAIN,
            severity = WeatherAlertSeverity.WARNING,
            titleIt = "Pioggia Intensa in Corso (Roma)",
            titleEn = "Heavy Rain Warning (Rome)",
            messageIt = "Precipitazioni intense (8.5 mm/h): stalli all'aperto ridotti (-28%).",
            messageEn = "Heavy rainfall (8.5 mm/h): outdoor spots tighter (-28%).",
            temperatureCelsius = 14.0,
            precipitationMmPerHour = 8.5,
            snowfallCmPerHour = 0.0,
            windSpeedKmh = 20.0,
            wmoWeatherCode = 65,
            outdoorAvailabilityDeltaPercent = -28,
            coveredGarageBonusRecommendationIt = "Garage coperti",
            coveredGarageBonusRecommendationEn = "Covered garages"
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                WeatherAlertBanner(
                    alert = alert,
                    languagePreference = "it",
                    onFilterCoveredGarages = { filterClicked = true },
                    onDismiss = { dismissClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("weather_outdoor_alert_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("weather_alert_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("All'aperto -28%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_weather_filter_garages").performClick()
        assertTrue(filterClicked)

        composeTestRule.onNodeWithTag("dismiss_weather_banner_btn").performClick()
        assertTrue(dismissClicked)
    }
}
