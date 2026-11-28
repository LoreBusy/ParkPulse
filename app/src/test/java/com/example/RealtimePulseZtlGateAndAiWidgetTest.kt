package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.ai.GeminiParkingMlPredictor
import com.example.data.local.UserPreferencesManager
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.DepartureSignal
import com.example.data.model.HourlyVacancyRecord
import com.example.data.model.MicroArea
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlZone
import com.example.ui.components.MicroAreaMapCanvas
import com.example.ui.components.NextHourAiForecastWidgetCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.SpotAvailabilityAnimationHelper
import com.example.util.ZtlLiveMonitorService
import com.example.util.ZtlNotificationHelper
import com.example.widget.FavoriteParkingAppWidgetProvider
import com.example.widget.FavoriteParkingWidgetUpdater
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RealtimePulseZtlGateAndAiWidgetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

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

        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancelAll()

        UserPreferencesManager.setZtlGeoJsonMonitorEnabled(context, true)
        ZtlNotificationHelper.createNotificationChannel(context)
        ZtlLiveMonitorService.resetCooldown()
        ZtlLiveMonitorService.dismissLiveEntryAlert()
    }

    @After
    fun tearDown() {
        ZtlLiveMonitorService.resetCooldown()
        ZtlLiveMonitorService.dismissLiveEntryAlert()
        notificationManager.cancelAll()
    }

    private fun sampleArea(
        id: String = "area_pulse_1",
        name: String = "Via Cavour Test",
        avail: Int = 40
    ): MicroArea = MicroArea(
        id = id,
        name = name,
        streetName = "Via Cavour 100",
        latitude = 41.8972,
        longitude = 12.4968,
        distanceMeters = 120,
        radiusMeters = 55,
        baselineAvailability = avail,
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 4,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.5f,
        normY = 0.5f
    )

    @Test
    fun `real-time spot change tracker detects delta, interpolates visual fill, and shows pulse badge on map canvas`() {
        val prevSnapshots = mutableMapOf<String, Pair<Int, Int>>()
        val initialArea = sampleArea(avail = 30)

        // First sample establishes baseline without false trigger
        val firstEvents = SpotAvailabilityAnimationHelper.detectSpotChanges(
            areas = listOf(initialArea),
            activeSignals = emptyList(),
            crowdSourcedReports = emptyMap(),
            previousSnapshots = prevSnapshots,
            nowMs = 1_000L
        )
        assertTrue(firstEvents.isEmpty())

        // Live increase via departure signal + higher availability -> emits increase pulse event
        val updatedArea = initialArea.copy(baselineAvailability = 75)
        val signal = DepartureSignal(
            id = "sig_pulse_1",
            microAreaId = initialArea.id,
            microAreaName = initialArea.name,
            streetName = initialArea.streetName,
            latitude = initialArea.latitude,
            longitude = initialArea.longitude,
            createdEpochMs = 2_000L,
            expiryEpochMs = 300_000L,
            userReliabilityPercent = 95
        )

        val riseEvents = SpotAvailabilityAnimationHelper.detectSpotChanges(
            areas = listOf(updatedArea),
            activeSignals = listOf(signal),
            crowdSourcedReports = emptyMap(),
            previousSnapshots = prevSnapshots,
            nowMs = 2_500L
        )
        assertEquals(1, riseEvents.size)
        val rise = riseEvents.first()
        assertTrue(rise.isIncrease)
        assertTrue(rise.deltaSpots > 0)

        val fillAtStart = SpotAvailabilityAnimationHelper.computeAnimatedFillFraction(
            currentPercent = rise.newAvailabilityPercent,
            activeEvent = rise,
            nowMs = 2_500L
        )
        val fillMidway = SpotAvailabilityAnimationHelper.computeAnimatedFillFraction(
            currentPercent = rise.newAvailabilityPercent,
            activeEvent = rise,
            nowMs = 2_950L
        )
        val fillAtEnd = SpotAvailabilityAnimationHelper.computeAnimatedFillFraction(
            currentPercent = rise.newAvailabilityPercent,
            activeEvent = rise,
            nowMs = 3_600L
        )
        assertTrue("Visual fill fraction must smoothly rise from start ($fillAtStart) -> mid ($fillMidway) -> end ($fillAtEnd)",
            fillAtStart < fillMidway && fillMidway < fillAtEnd)

        // Crowd-sourced FULL report drops fill immediately -> emits decrease event
        val dropEvents = SpotAvailabilityAnimationHelper.detectSpotChanges(
            areas = listOf(updatedArea),
            activeSignals = emptyList(),
            crowdSourcedReports = mapOf(
                updatedArea.id to CrowdSourcedVacancyReport(
                    areaId = updatedArea.id,
                    areaName = updatedArea.name,
                    status = ParkingOccupancyStatus.FULL,
                    reportedAvailabilityPercent = 0,
                    reportCount = 1,
                    fullReportCount = 1
                )
            ),
            previousSnapshots = prevSnapshots,
            nowMs = 5_000L
        )
        assertEquals(1, dropEvents.size)
        assertFalse(dropEvents.first().isIncrease)
        assertEquals(0, dropEvents.first().newSpots)

        // Compose UI test: MicroAreaMapCanvas renders live pulse badge on availability update
        val areasState = mutableStateOf(listOf(sampleArea(avail = 30)))
        composeTestRule.setContent {
            MyApplicationTheme {
                MicroAreaMapCanvas(
                    microAreas = areasState.value,
                    activeSignals = emptyList(),
                    selectedArea = null,
                    onSelectArea = {},
                    onSignalClick = {},
                    cityName = "Roma"
                )
            }
        }
        composeTestRule.waitForIdle()
        areasState.value = listOf(sampleArea(avail = 82))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("canvas_realtime_spot_change_badge").assertIsDisplayed()
    }

    @Test
    fun `GPS approaching active ZTL gate during restriction hours dispatches push notification and respects inactive hours and EV exemption`() {
        // Varco Tiburtina in ZTL San Lorenzo is at (41.9008, 12.5180), active Fri-Sat 21:00 - 03:00
        // Test coordinate ~120m west of the gate (clearly outside San Lorenzo polygon edge)
        val approachingTiburtinaGate = LatLng(41.9008, 12.5166)

        val fridayNightActiveCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 20) // Friday
            set(Calendar.HOUR_OF_DAY, 22)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
        }

        val alert = ZtlLiveMonitorService.evaluateApproachingActiveZtlGates(
            userLocation = approachingTiburtinaGate,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = fridayNightActiveCal,
            ztlZones = ZtlZone.ROMA_ZTL_ZONES
        )

        assertNotNull("Expected active gate approaching alert for Varco Tiburtina", alert)
        assertTrue(alert?.isGateApproach == true)
        assertEquals("Varco Tiburtina", alert?.approachingGateName)
        assertTrue((alert?.distanceMeters ?: 999) <= ZtlLiveMonitorService.GATE_APPROACH_RADIUS_METERS)
        assertNotNull(ZtlLiveMonitorService.liveZtlEntryAlertFlow.value)

        val notifications = Shadows.shadowOf(notificationManager).allNotifications
        assertTrue(
            "Expected high-priority push notification naming approaching active gate",
            notifications.any { n ->
                val title = n.extras.getString("android.title").orEmpty()
                title.contains("Varco ZTL Attivo", ignoreCase = true) &&
                    title.contains("Varco Tiburtina", ignoreCase = true)
            }
        )

        // 2. Inactive restriction hours (Tuesday 14:00 for night-only ZTL San Lorenzo) -> must stay silent
        notificationManager.cancelAll()
        ZtlLiveMonitorService.resetCooldown()
        val tuesdayAfternoonCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 17) // Tuesday
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val inactiveAlert = ZtlLiveMonitorService.evaluateApproachingActiveZtlGates(
            userLocation = approachingTiburtinaGate,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = tuesdayAfternoonCal,
            ztlZones = ZtlZone.ROMA_ZTL_ZONES
        )
        assertNull("Inactive ZTL gate must not alert outside restriction schedule", inactiveAlert)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())

        // 3. EV exempt permit during active hours -> must stay silent
        val evAlert = ZtlLiveMonitorService.evaluateApproachingActiveZtlGates(
            userLocation = approachingTiburtinaGate,
            vehiclePermit = VehiclePermitType.ELECTRIC_VEHICLE,
            isPermitActive = true,
            context = context,
            calendar = fridayNightActiveCal,
            ztlZones = ZtlZone.ROMA_ZTL_ZONES,
            emissionClass = VehicleEmissionClass.EURO_6_EV,
            fuelType = VehicleFuelType.ELECTRIC
        )
        assertNull("Exempt EV vehicle must not receive unauthorized ZTL gate push", evAlert)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())

        // 4. ParkingViewModel.checkZtlProximity triggers gate alert state and notification when Approaching Varco Via Cavour during weekday 11:00
        notificationManager.cancelAll()
        ZtlLiveMonitorService.resetCooldown()
        val wednesdayMorningCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 18) // Wednesday
            set(Calendar.HOUR_OF_DAY, 11)
            set(Calendar.MINUTE, 0)
        }
        val vm = ParkingViewModel()
        vm.initDatabase(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        vm.checkZtlProximity(
            position = LatLng(41.8978, 12.5002), // ~150m east of Varco Via Cavour
            context = context,
            isDeviceGps = true,
            calendar = wednesdayMorningCal
        )
        val vmAlert = vm.currentUiState.activeZtlWarning
        assertNotNull(vmAlert)
        assertTrue(vmAlert?.approachingGateName?.contains("Cavour", ignoreCase = true) == true)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty())
    }

    @Test
    fun `AI next-hour prediction widget analyzes Firestore historical trends for main screen and Home Screen AppWidget`() = runBlocking {
        val areaA = sampleArea(id = "fs_area_1", name = "Piazza Vittorio Nord", avail = 42)
        val areaB = sampleArea(id = "fs_area_2", name = "Via Giolitti Stazione", avail = 24)

        val cal15h = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 18)
            set(Calendar.HOUR_OF_DAY, 15)
            set(Calendar.MINUTE, 0)
        }

        // Firestore historical dataset showing recovery at 16:00 for Piazza Vittorio
        val customRecordsA = (0..23).map { h ->
            HourlyVacancyRecord(
                hourOfDay = h,
                hourLabel = "%02d:00".format(h),
                vacancyRatePercent = if (h == 16) 74 else if (h == 15) 45 else 50,
                turnoverRate = "Media",
                congestionLevel = if (h == 16) "Ottimale" else "Moderata",
                isPeakDifficulty = false,
                isOptimalWindow = h == 16
            )
        }
        val historicalMap = mapOf(
            areaA.id to AreaHistoricalAvailability(
                areaId = areaA.id,
                areaName = areaA.name,
                streetName = areaA.streetName,
                currentHour = 15,
                currentVacancyRate = 45,
                currentCongestionLevel = "Moderata",
                peakDifficultyWindow = "09:30 - 12:00",
                optimalParkingWindow = "16:00 - 18:00",
                hourlyRecords = customRecordsA,
                sampleWeeksAnalyzed = 16,
                dataSource = "Cloud Firestore (/parking_historical_trends)"
            ),
            areaB.id to AreaHistoricalAvailability.generateBaseline(areaB)
        )

        val forecast = GeminiParkingMlPredictor().predictNextHourAiFromFirestore(
            areas = listOf(areaA, areaB),
            historicalByArea = historicalMap,
            calendar = cal15h,
            historicalRecordsCount = 48,
            forceLocal = true
        )

        assertEquals("16:00", forecast.targetHourLabel)
        assertEquals(2, forecast.areasAnalyzedCount)
        assertEquals(areaA.id, forecast.bestAreaId)
        assertTrue(forecast.bestAreaNextHourPercent >= 60)
        assertTrue(forecast.estimatedTotalFreeSpotsNextHour > 0)
        assertTrue(forecast.aiSummaryIt.contains("Firestore", ignoreCase = true))

        // Verify Home Screen AppWidget Snapshot & RemoteViews embed AI +1h forecast
        val widgetSnapshot = FavoriteParkingWidgetUpdater.computeSnapshot(
            context = context,
            favorites = listOf(areaA),
            candidateAreas = listOf(areaA, areaB),
            activeSignals = emptyList(),
            preferredFavoriteId = areaA.id,
            aiNextHourForecast = forecast
        )
        assertNotNull(widgetSnapshot.aiNextHourAvailabilityPercent)
        assertEquals("16:00", widgetSnapshot.aiNextHourLabel)
        assertTrue(widgetSnapshot.isAiFirestoreBacked)

        val remoteViews = FavoriteParkingAppWidgetProvider.buildRemoteViews(context, widgetSnapshot)
        assertNotNull(remoteViews)

        // Verify Main Screen Compose AI Widget card interactions
        var selectedBestId: String? = null
        var opened2hLayer = false
        var refreshed = false

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true, dynamicColor = false) {
                NextHourAiForecastWidgetCard(
                    forecast = forecast,
                    isItalian = true,
                    onRefresh = { refreshed = true },
                    onSelectBestArea = { selectedBestId = it },
                    onOpenTwoHourLayer = { opened2hLayer = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("main_screen_ai_next_hour_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_widget_predicted_percent").assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_refresh_ai_next_hour_widget").performClick()
        assertTrue(refreshed)

        composeTestRule.onNodeWithTag("btn_ai_widget_select_best").performClick()
        assertEquals(areaA.id, selectedBestId)

        composeTestRule.onNodeWithTag("btn_expand_ai_next_hour_widget").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_ai_widget_open_2h_layer").assertIsDisplayed().performClick()
        assertTrue(opened2hLayer)
    }
}
