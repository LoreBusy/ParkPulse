package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.UserPreferencesManager
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.HourlyVacancyRecord
import com.example.data.model.MicroArea
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlZone
import com.example.ui.components.FutureTimeSlotPredictionCard
import com.example.ui.components.TwoHourOccupancyForecastOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.ForecastTrendDirection
import com.example.util.TwoHourOccupancyForecastEngine
import com.example.util.ZtlLiveMonitorService
import com.example.util.ZtlNotificationHelper
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class TwoHourOccupancyForecastLayerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    private val terminiArea = MicroArea(
        id = "termini_cav_test",
        name = "Via Cavour / Termini",
        streetName = "Via Cavour 112",
        latitude = 41.8986,
        longitude = 12.4981,
        distanceMeters = 180,
        radiusMeters = 55,
        baselineAvailability = 68, // 32% currently occupied -> rising later
        blueLineTariff = "1,00 €/h",
        whiteLineSpots = 6,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.5f,
        normY = 0.5f
    )

    private val montiArea = MicroArea(
        id = "monti_panisperna_test",
        name = "Rione Monti",
        streetName = "Via Panisperna 45",
        latitude = 41.8952,
        longitude = 12.4922,
        distanceMeters = 420,
        radiusMeters = 45,
        baselineAvailability = 20, // 80% occupied -> clears later
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 0,
        ztlZoneName = "Centro Storico",
        isZtlBoundary = true,
        cleaningSchedule = "",
        normX = 0.4f,
        normY = 0.6f
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("com.aistudio.parcheggiroma.epwqyt")
                .setProjectId("parcheggiroma-epwqyt")
                .setApiKey("AIzaSyFakeKeyForRobolectricTesting123456")
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        try {
            WorkManager.initialize(context, Configuration.Builder().build())
        } catch (_: Exception) {
        }
        val appShadow = Shadows.shadowOf(context as Application)
        appShadow.grantPermissions(
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        UserPreferencesManager.setZtlGeoJsonMonitorEnabled(context, true)
        ZtlNotificationHelper.createNotificationChannel(context)
        ZtlLiveMonitorService.resetCooldown()
        ZtlLiveMonitorService.dismissLiveEntryAlert()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
    }

    private fun buildRisingOccupancyHistorical(area: MicroArea, startHour: Int): AreaHistoricalAvailability {
        val nextHour = (startHour + 1) % 24
        val twoHoursLater = (startHour + 2) % 24
        val records = (0..23).map { h: Int ->
            val vacancy = when (h) {
                startHour -> 75 // 25% occupied at start
                nextHour -> 45  // 55% occupied in +1h
                twoHoursLater -> 14 // 86% occupied in +2h
                else -> 50
            }
            HourlyVacancyRecord(
                hourOfDay = h,
                hourLabel = String.format(Locale.ITALY, "%02d:00", h),
                vacancyRatePercent = vacancy,
                turnoverRate = "Alta (~18 min)",
                congestionLevel = if (vacancy < 30) "Critica" else "Moderata",
                isPeakDifficulty = vacancy < 30,
                isOptimalWindow = vacancy >= 65
            )
        }
        return AreaHistoricalAvailability(
            areaId = area.id,
            areaName = area.name,
            streetName = area.streetName,
            currentHour = startHour,
            currentVacancyRate = 75,
            currentCongestionLevel = "Ottimale",
            peakDifficultyWindow = String.format(Locale.ITALY, "%02d:00", twoHoursLater),
            optimalParkingWindow = String.format(Locale.ITALY, "%02d:00", startHour),
            hourlyRecords = records,
            sampleWeeksAnalyzed = 10,
            dataSource = "Firestore Historical Trends"
        )
    }

    private fun buildClearingOccupancyHistorical(area: MicroArea, startHour: Int): AreaHistoricalAvailability {
        val nextHour = (startHour + 1) % 24
        val twoHoursLater = (startHour + 2) % 24
        val records = (0..23).map { h: Int ->
            val vacancy = when (h) {
                startHour -> 18 // 82% occupied at start
                nextHour -> 55  // 45% occupied at +1h
                twoHoursLater -> 82 // 18% occupied at +2h
                else -> 50
            }
            HourlyVacancyRecord(
                hourOfDay = h,
                hourLabel = String.format(Locale.ITALY, "%02d:00", h),
                vacancyRatePercent = vacancy,
                turnoverRate = "Media (~24 min)",
                congestionLevel = if (vacancy < 30) "Critica" else "Ottimale",
                isPeakDifficulty = vacancy < 30,
                isOptimalWindow = vacancy >= 65
            )
        }
        return AreaHistoricalAvailability(
            areaId = area.id,
            areaName = area.name,
            streetName = area.streetName,
            currentHour = startHour,
            currentVacancyRate = 18,
            currentCongestionLevel = "Critica",
            peakDifficultyWindow = String.format(Locale.ITALY, "%02d:00", startHour),
            optimalParkingWindow = String.format(Locale.ITALY, "%02d:00", twoHoursLater),
            hourlyRecords = records,
            sampleWeeksAnalyzed = 12,
            dataSource = "Firestore Historical Trends"
        )
    }

    @Test
    fun `two hour forecast engine computes 15 minute resolution trends and weighted map heatmap`() {
        val tz = TimeZone.getTimeZone("Europe/Rome")
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val risingHist = buildRisingOccupancyHistorical(terminiArea, 10)
        val clearingHist = buildClearingOccupancyHistorical(montiArea, 10)

        val risingForecast = TwoHourOccupancyForecastEngine.computeAreaForecast(
            area = terminiArea,
            historical = risingHist,
            nowMillis = cal.timeInMillis,
            timeZone = tz
        )
        val clearingForecast = TwoHourOccupancyForecastEngine.computeAreaForecast(
            area = montiArea,
            historical = clearingHist,
            nowMillis = cal.timeInMillis,
            timeZone = tz
        )

        assertEquals(9, risingForecast.points.size)
        assertEquals(listOf(0, 15, 30, 45, 60, 75, 90, 105, 120), risingForecast.points.map { it.offsetMinutes })
        risingForecast.points.forEach { pt ->
            assertEquals(100, pt.predictedOccupancyPercent + pt.predictedVacancyPercent)
            assertTrue(pt.predictedOccupancyPercent in 6..98)
        }
        assertEquals(ForecastTrendDirection.FILLING_UP, risingForecast.trendDirection)
        assertEquals(15, risingForecast.bestArrivalPoint.offsetMinutes)
        assertEquals(120, risingForecast.peakOccupancyPoint.offsetMinutes)

        assertEquals(ForecastTrendDirection.CLEARING_OUT, clearingForecast.trendDirection)
        assertEquals(120, clearingForecast.bestArrivalPoint.offsetMinutes)
        assertEquals(10, risingForecast.sampleWeeksAnalyzed)
        assertEquals("Firestore Historical Trends", risingForecast.historicalSource)

        val weightedPoints = TwoHourOccupancyForecastEngine.buildPredictedHeatmapPoints(
            forecasts = listOf(risingForecast, clearingForecast),
            horizonMinutes = 90
        )
        assertEquals(10, weightedPoints.size) // 2 zones * (center + 4 halo points)
        val tileProvider = TwoHourOccupancyForecastEngine.createPredictedOccupancyTileProvider(
            forecasts = listOf(risingForecast, clearingForecast),
            horizonMinutes = 90
        )
        assertNotNull(tileProvider)
    }

    @Test
    fun `viewModel toggles 2h forecast layer updates horizon and awards eco points when planning fluid arrival`() {
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)

        val initialEco = viewModel.currentUiState.userProfile.ecoPoints
        viewModel.togglePredictedOccupancyLayer(true)
        assertTrue(viewModel.currentUiState.isPredictedOccupancyLayerVisible)
        assertTrue(viewModel.currentUiState.twoHourOccupancyForecasts.isNotEmpty())

        viewModel.setPredictedHorizonMinutes(90)
        assertEquals(90, viewModel.currentUiState.predictedHorizonMinutes)

        val sampleForecast = viewModel.currentUiState.twoHourOccupancyForecasts.first()
        val lowOccArea = sampleForecast.area.copy(baselineAvailability = 80)
        viewModel.openTwoHourForecastLayerForArea(lowOccArea)
        assertTrue(viewModel.currentUiState.isPredictedOccupancyLayerVisible)
        assertEquals(lowOccArea.id, viewModel.currentUiState.mlTargetArea?.id)

        val bestOffset = sampleForecast.bestArrivalPoint.offsetMinutes
        viewModel.planArrivalFromTwoHourForecast(sampleForecast.area, bestOffset)

        assertFalse(viewModel.currentUiState.isPredictedOccupancyLayerVisible)
        assertNotNull(viewModel.currentUiState.activeNavigation)
        assertEquals(sampleForecast.area.id, viewModel.currentUiState.activeNavigation?.destinationId)
        if (sampleForecast.pointAtOffset(bestOffset).predictedOccupancyPercent <= 55) {
            assertTrue(viewModel.currentUiState.userProfile.ecoPoints >= initialEco + 15)
        }
    }

    @Test
    fun `two hour occupancy forecast overlay renders spline chart switches horizon updates occupancy and triggers plan`() {
        val tz = TimeZone.getTimeZone("Europe/Rome")
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
        }
        val forecast1 = TwoHourOccupancyForecastEngine.computeAreaForecast(
            area = terminiArea,
            historical = buildRisingOccupancyHistorical(terminiArea, 10),
            nowMillis = cal.timeInMillis,
            timeZone = tz
        )
        val forecast2 = TwoHourOccupancyForecastEngine.computeAreaForecast(
            area = montiArea,
            historical = buildClearingOccupancyHistorical(montiArea, 10),
            nowMillis = cal.timeInMillis,
            timeZone = tz
        )

        var currentHorizon = 0
        var selectedFocusId = terminiArea.id
        var plannedArea: MicroArea? = null
        var plannedHorizon = -1
        var dismissed = false

        composeTestRule.setContent {
            val stateHorizon = androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
            val stateAreaId = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(terminiArea.id) }
            MyApplicationTheme {
                TwoHourOccupancyForecastOverlay(
                    forecasts = listOf(forecast1, forecast2),
                    focusedAreaId = stateAreaId.value,
                    horizonMinutes = stateHorizon.intValue,
                    onHorizonChange = { min ->
                        stateHorizon.intValue = min
                        currentHorizon = min
                    },
                    onSelectFocusedArea = { area ->
                        stateAreaId.value = area.id
                        selectedFocusId = area.id
                    },
                    onPlanArrivalAndNavigate = { area, offset ->
                        plannedArea = area
                        plannedHorizon = offset
                    },
                    onDismiss = { dismissed = true },
                    isItalian = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("two_hour_forecast_layer_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("two_hour_forecast_canvas_chart").assertIsDisplayed()

        val nowOcc = forecast1.pointAtOffset(0).predictedOccupancyPercent
        composeTestRule.onNodeWithTag("two_hour_selected_occupancy_value")
            .assertTextContains("$nowOcc%", substring = true)

        composeTestRule.onNodeWithTag("horizon_chip_120").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(120, currentHorizon)
        val twoHourOcc = forecast1.pointAtOffset(120).predictedOccupancyPercent
        composeTestRule.onNodeWithTag("two_hour_selected_occupancy_value")
            .assertTextContains("$twoHourOcc%", substring = true)

        composeTestRule.onNodeWithTag("forecast_zone_chip_${montiArea.id}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(montiArea.id, selectedFocusId)

        composeTestRule.onNodeWithTag("btn_jump_best_arrival_slot").performClick()
        composeTestRule.waitForIdle()
        assertEquals(forecast2.bestArrivalPoint.offsetMinutes, currentHorizon)

        composeTestRule.onNodeWithTag("btn_plan_arrival_2h").performClick()
        composeTestRule.waitForIdle()
        assertEquals(montiArea.id, plannedArea?.id)
        assertEquals(forecast2.bestArrivalPoint.offsetMinutes, plannedHorizon)

        composeTestRule.onNodeWithTag("btn_close_2h_forecast_layer").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun `future time slot prediction card displays 2h preview strip and launches map forecast layer`() {
        var opened2hMapLayer = false
        val hist = buildRisingOccupancyHistorical(terminiArea, 10)

        composeTestRule.setContent {
            MyApplicationTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FutureTimeSlotPredictionCard(
                        area = terminiArea,
                        historicalData = hist,
                        onOpenTwoHourMapLayer = { opened2hMapLayer = true }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("two_hour_inline_preview_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_open_2h_map_layer").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(opened2hMapLayer)
    }

    @Test
    fun `fallback ZtlZone entry transition bypasses cooldown and posts ZTL entry system notification`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.DAY_OF_WEEK, Calendar.WEDNESDAY)
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 0)
        }
        val customZtlCenter = LatLng(41.9400, 12.5600)
        val approachingLocation = LatLng(41.9436, 12.5600) // ~155m north of gate, outside polygon
        val customPolygon = listOf(
            LatLng(41.9418, 12.5580),
            LatLng(41.9418, 12.5620),
            LatLng(41.9382, 12.5620),
            LatLng(41.9382, 12.5580)
        )
        val customZone = ZtlZone(
            id = "custom_restricted_ztl_test",
            name = "ZTL Test Quartiere",
            description = "Area a traffico limitato test per verifica ingresso GPS",
            polygonPoints = customPolygon,
            dayActiveSchedule = "06:30 - 18:00 (Lun-Sab)",
            nightActiveSchedule = "Sempre attiva 24h",
            gates = listOf(
                ZtlGate(
                    name = "Varco Nord Test",
                    street = "Via Test 1",
                    latitude = 41.9422,
                    longitude = 12.5600,
                    activeHours = "06:30 - 18:00",
                    isCameraActive = true
                )
            )
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. Approach gate (~155m from gate, outside core zone): approach alert dispatched
        val approachAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = approachingLocation,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = cal,
            ztlZones = listOf(customZone)
        )
        assertNotNull(approachAlert)
        assertFalse(approachAlert!!.isInside)
        val shadowNm = Shadows.shadowOf(nm)
        assertEquals(1, shadowNm.allNotifications.size)

        // 2. Immediately cross inside restricted ZTL zone (<1s later, well inside 45s throttle):
        // entry transition must bypass cooldown and replace/update with clear entry system notification
        val entryAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = customZtlCenter,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = cal,
            ztlZones = listOf(customZone)
        )
        assertNotNull(entryAlert)
        assertTrue(entryAlert!!.isInside)
        val entryNotif = nm.activeNotifications.firstOrNull {
            val title = it.notification.extras.getString("android.title").orEmpty()
            title.contains("INGRESSO IN ZTL ATTIVA") && title.contains(customZone.name)
        }
        assertNotNull(
            "Expected ZTL entry notification, found: ${nm.activeNotifications.map { it.notification.extras.getString("android.title") }}",
            entryNotif
        )
    }

    @Test
    fun `viewModel real time GPS update inside GeoJSON ZTL triggers system notification and handles notification tap intent`() {
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)

        val centroFeature = com.example.util.RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES.first {
            it.id == "ztl_roma_centro_storico"
        }
        val insideCentro = centroFeature.centroid()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        viewModel.updateRealTimeNavigationGps(
            latLng = insideCentro,
            speedKmh = 28,
            bearingDegrees = 90f,
            accuracyMeters = 6f,
            context = context
        )

        // Verify in-app warning and notification system channel active during active ZTL hours
        val activeNotifs = nm.activeNotifications
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome"))
        if (com.example.util.RomanZtlGeoJsonOverlayHelper.isFeatureCurrentlyActive(centroFeature, cal)) {
            assertNotNull(viewModel.currentUiState.activeZtlWarning)
            assertTrue(viewModel.currentUiState.activeZtlWarning!!.isInside)
            assertTrue(activeNotifs.isNotEmpty())
        }

        // Verify tapping the ZTL entry notification opens map with anti-ZTL filter active
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_ZTL_ALERT", centroFeature.canonicalZoneId)
            putExtra("EXTRA_ZTL_AVOID_NAV", true)
        }
        viewModel.handleLaunchIntent(tapIntent)
        assertTrue(viewModel.currentUiState.isZtlMapFilterActive)
        assertEquals(centroFeature.canonicalZoneId, viewModel.currentUiState.selectedZtlZone?.id)
    }
}
