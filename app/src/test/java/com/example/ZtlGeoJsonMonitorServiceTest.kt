package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.UserPreferencesManager
import com.example.data.model.UserSettings
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlZone
import com.example.ui.components.SettingsDialog
import com.example.ui.components.ZtlVisibilityBottomSheet
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.GpsPollingMode
import com.example.util.RomanZtlGeoJsonOverlayHelper
import com.example.util.ZtlGeofenceBroadcastReceiver
import com.example.util.ZtlGpsLocationMonitorService
import com.example.util.ZtlLiveMonitorService
import com.example.util.ZtlMonitorServiceStatus
import com.example.util.ZtlNotificationHelper
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZtlGeoJsonMonitorServiceTest {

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
        UserPreferencesManager.setAdaptiveGpsBatterySaverEnabled(context, true)
        ZtlNotificationHelper.createNotificationChannel(context)
        ZtlLiveMonitorService.resetCooldown()
        ZtlLiveMonitorService.dismissLiveEntryAlert()
        ZtlGpsLocationMonitorService.currentBatterySaverEnabled = true
        ZtlGpsLocationMonitorService.currentVehiclePermit = VehiclePermitType.NONE
        ZtlGpsLocationMonitorService.currentPermitActive = false
        ZtlGpsLocationMonitorService.currentEmissionClass = VehicleEmissionClass.EURO_6_EV
        ZtlGpsLocationMonitorService.currentFuelType = VehicleFuelType.HYBRID
    }

    @After
    fun tearDown() {
        ZtlLiveMonitorService.resetCooldown()
        ZtlLiveMonitorService.dismissLiveEntryAlert()
        UserPreferencesManager.setZtlGeoJsonMonitorEnabled(context, true)
        UserPreferencesManager.setAdaptiveGpsBatterySaverEnabled(context, true)
        ZtlGpsLocationMonitorService.currentBatterySaverEnabled = true
    }

    private fun activeMondayMorningRomeCalendar(): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 16) // Monday, non-holiday
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
        }
    }

    @Test
    fun `entering active GeoJSON ZTL polygon fires immediate push notification and updates live entry flow`() {
        val activeCal = activeMondayMorningRomeCalendar()
        val insideCentroStorico = LatLng(41.8990, 12.4820)

        val firstAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideCentroStorico,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )

        assertNotNull("Expected GeoJSON ZTL warning when entering Centro Storico", firstAlert)
        assertEquals("centro_storico", firstAlert?.zone?.id)
        assertTrue(firstAlert?.isInside == true)
        assertEquals(0, firstAlert?.distanceMeters)
        assertNotNull(ZtlLiveMonitorService.liveZtlEntryAlertFlow.value)

        val notificationsAfterEntry = Shadows.shadowOf(notificationManager).allNotifications
        assertTrue(
            "Expected high-priority GeoJSON ZTL push notification",
            notificationsAfterEntry.any { n ->
                val title = n.extras.getString("android.title").orEmpty()
                title.contains("ZTL")
            }
        )

        // Crossing into another active GeoJSON polygon (Monti/Esquilino boundary) fires immediately without waiting for cooldown
        notificationManager.cancelAll()
        val insideMontiBoundary = LatLng(41.8965, 12.4945)
        val montiAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideMontiBoundary,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )
        assertNotNull(montiAlert)
        assertTrue(montiAlert?.isInside == true)
        assertTrue(
            "Expected immediate push alert when transitioning into Monti GeoJSON boundary",
            Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty()
        )

        // Exiting far away resets transition state cleanly and produces null
        val safeOutsidePoint = LatLng(41.8450, 12.5650)
        val safeEval = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = safeOutsidePoint,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )
        assertNull(safeEval)

        // Re-entering immediately triggers entry alert again
        notificationManager.cancelAll()
        val reEntryAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideMontiBoundary,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )
        assertNotNull(reEntryAlert)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty())
    }

    @Test
    fun `approaching GeoJSON boundary within 180m triggers warning while faraway coordinates stay silent`() {
        val activeCal = activeMondayMorningRomeCalendar()
        val montiFeature = RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES.first {
            it.id == "ztl_roma_monti_esquilino_boundary"
        }

        // Just ~75m east of both Centro Storico and Monti GeoJSON eastern borders (genuinely outside every polygon)
        val approachPoint = LatLng(41.8972, 12.4989)
        assertFalse(RomanZtlGeoJsonOverlayHelper.isPointInPolygon(approachPoint, montiFeature.polygonPoints))
        val boundaryDist = RomanZtlGeoJsonOverlayHelper.distanceToFeatureBoundaryMeters(approachPoint, montiFeature)
        assertTrue("Expected distance within 1..180m buffer, was $boundaryDist", boundaryDist in 1..180)

        val approachAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = approachPoint,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )
        assertNotNull("Approaching within 180m of GeoJSON boundary should alert", approachAlert)
        assertFalse(approachAlert?.isInside ?: true)
        assertTrue((approachAlert?.distanceMeters ?: 999) <= 180)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty())

        // Faraway point outside all ZTL polygons & gates should produce no notification
        notificationManager.cancelAll()
        val farPoint = LatLng(41.8550, 12.5600)
        val farResult = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = farPoint,
            vehiclePermit = VehiclePermitType.NONE,
            isPermitActive = false,
            context = context,
            calendar = activeCal
        )
        assertNull(farResult)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `authorized electric or disabled permits suppress ZTL entry push notification`() {
        val activeCal = activeMondayMorningRomeCalendar()
        val insideCentroStorico = LatLng(41.8990, 12.4820)

        val evAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideCentroStorico,
            vehiclePermit = VehiclePermitType.ELECTRIC_VEHICLE,
            isPermitActive = true,
            context = context,
            calendar = activeCal,
            emissionClass = VehicleEmissionClass.EURO_6_EV,
            fuelType = VehicleFuelType.ELECTRIC
        )
        assertNull(evAlert)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())

        val disabledAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideCentroStorico,
            vehiclePermit = VehiclePermitType.DISABLED_BADGE,
            isPermitActive = true,
            context = context,
            calendar = activeCal
        )
        assertNull(disabledAlert)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `ZtlGeofenceBroadcastReceiver evaluates GeoJSON overlay on location intent and respects toggle preference`() {
        val receiver = ZtlGeofenceBroadcastReceiver()
        // Inside Paris Centre ZTL (24/7 active worldwide GeoJSON overlay)
        val parisIntent = Intent(ZtlGeofenceBroadcastReceiver.ACTION_CHECK_GEOJSON_ZTL_AT_LOCATION).apply {
            putExtra(ZtlGeofenceBroadcastReceiver.EXTRA_LAT, 48.8600)
            putExtra(ZtlGeofenceBroadcastReceiver.EXTRA_LNG, 2.3470)
        }

        // Disabled in preferences -> receiver ignores event without posting notifications
        UserPreferencesManager.setZtlGeoJsonMonitorEnabled(context, false)
        receiver.onReceive(context, parisIntent)
        assertTrue(
            "Disabled monitor preference must prevent receiver notifications",
            Shadows.shadowOf(notificationManager).allNotifications.isEmpty()
        )

        // Re-enabled -> receiver detects GeoJSON entry and pushes warning notification
        UserPreferencesManager.setZtlGeoJsonMonitorEnabled(context, true)
        receiver.onReceive(context, parisIntent)
        val notifications = Shadows.shadowOf(notificationManager).allNotifications
        assertTrue(
            "Expected ZTL entry push notification from ZtlGeofenceBroadcastReceiver",
            notifications.any { n ->
                val title = n.extras.getString("android.title").orEmpty()
                val text = n.extras.getString("android.text").orEmpty()
                title.contains("ZTL", ignoreCase = true) || text.contains("Paris", ignoreCase = true)
            }
        )
    }

    @Test
    fun `ZtlGpsLocationMonitorService foreground lifecycle evaluates GeoJSON coordinates cleanly`() {
        val serviceController = Robolectric.buildService(
            ZtlGpsLocationMonitorService::class.java,
            Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                action = ZtlGpsLocationMonitorService.ACTION_START_MONITORING
            }
        ).create().startCommand(0, 1)

        val service = serviceController.get()
        assertTrue(
            "Service should report isRunning = true when location permissions granted",
            ZtlGpsLocationMonitorService.serviceStatusFlow.value.isRunning
        )
        assertTrue(
            "Expected monitored GeoJSON feature count > 0",
            ZtlGpsLocationMonitorService.serviceStatusFlow.value.monitoredGeoJsonZonesCount >=
                RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES.size
        )

        // Direct live coordinate evaluation using 24/7 active Paris GeoJSON polygon
        val alert = service.evaluateCurrentLocation(LatLng(48.8600, 2.3470))
        assertNotNull(alert)
        assertEquals("paris_centre_ztl", alert?.zone?.id)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty())
        assertEquals(
            alert?.zone?.name,
            ZtlGpsLocationMonitorService.serviceStatusFlow.value.activeZoneWarningName
        )

        // Stop command stops foreground service tracking cleanly
        service.onStartCommand(
            Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                action = ZtlGpsLocationMonitorService.ACTION_STOP_MONITORING
            },
            0,
            2
        )
        assertFalse(ZtlGpsLocationMonitorService.serviceStatusFlow.value.isRunning)
    }

    @Test
    fun `ParkingViewModel toggles GeoJSON sentinel and simulates entry notification cleanly`() {
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(viewModel.currentUiState.isZtlGeoJsonMonitorEnabled)

        viewModel.simulateGeoJsonZtlEntry(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(viewModel.currentUiState.activeZtlWarning)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isNotEmpty())

        viewModel.dismissZtlWarning(context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertNull(viewModel.currentUiState.activeZtlWarning)

        viewModel.toggleZtlGeoJsonMonitor(false, context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(viewModel.currentUiState.isZtlGeoJsonMonitorEnabled)
        assertFalse(UserPreferencesManager.isZtlGeoJsonMonitorEnabled(context))

        viewModel.toggleZtlGeoJsonMonitor(true, context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(viewModel.currentUiState.isZtlGeoJsonMonitorEnabled)
        assertTrue(UserPreferencesManager.isZtlGeoJsonMonitorEnabled(context))
    }

    @Test
    fun `ZtlVisibilityBottomSheet displays GeoJSON Sentinel toggle and simulation controls`() {
        var toggledState: Boolean? = null
        var simulatedClicked = false

        composeTestRule.setContent {
            MyApplicationTheme {
                ZtlVisibilityBottomSheet(
                    isZtlLayerVisible = true,
                    visibleZtlZoneIds = setOf("centro_storico"),
                    ztlZones = ZtlZone.ROMA_ZTL_ZONES.take(2),
                    onToggleMasterZtlLayer = {},
                    onToggleZoneVisibility = {},
                    onSetAllZonesVisible = {},
                    onSetOnlyActiveZonesVisible = {},
                    onDismiss = {},
                    isZtlGeoJsonMonitorEnabled = true,
                    ztlMonitorServiceStatus = ZtlMonitorServiceStatus(
                        isRunning = true,
                        monitoredGeoJsonZonesCount = 14,
                        registeredGeofencesCount = 5
                    ),
                    onToggleZtlGeoJsonMonitor = { toggledState = it },
                    onSimulateGeoJsonZtlEntry = { simulatedClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("ztl_geojson_sentinel_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ztl_geojson_monitor_switch").assertIsDisplayed().performClick()
        assertEquals(false, toggledState)

        composeTestRule.onNodeWithTag("btn_simulate_geojson_ztl_entry").assertIsDisplayed().performClick()
        assertTrue(simulatedClicked)
    }

    @Test
    fun `adaptive GPS polling mode reduces background frequency when stationary or outside active ZTL`() {
        assertEquals(
            GpsPollingMode.ECO_STATIONARY,
            ZtlGpsLocationMonitorService.computeAdaptivePollingMode(
                batterySaverEnabled = true,
                isStationary = true,
                isInOrNearActiveZtl = false
            )
        )
        assertEquals(
            GpsPollingMode.ECO_STATIONARY_NEAR_ZTL,
            ZtlGpsLocationMonitorService.computeAdaptivePollingMode(
                batterySaverEnabled = true,
                isStationary = true,
                isInOrNearActiveZtl = true
            )
        )
        assertEquals(
            GpsPollingMode.BALANCED_OUTSIDE_ZTL,
            ZtlGpsLocationMonitorService.computeAdaptivePollingMode(
                batterySaverEnabled = true,
                isStationary = false,
                isInOrNearActiveZtl = false
            )
        )
        assertEquals(
            GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE,
            ZtlGpsLocationMonitorService.computeAdaptivePollingMode(
                batterySaverEnabled = true,
                isStationary = false,
                isInOrNearActiveZtl = true
            )
        )
        // Disabling battery saver always enforces high-accuracy 4s cadence
        assertEquals(
            GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE,
            ZtlGpsLocationMonitorService.computeAdaptivePollingMode(
                batterySaverEnabled = false,
                isStationary = true,
                isInOrNearActiveZtl = false
            )
        )

        val serviceController = Robolectric.buildService(
            ZtlGpsLocationMonitorService::class.java,
            Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                action = ZtlGpsLocationMonitorService.ACTION_START_MONITORING
            }
        ).create().startCommand(0, 1)
        val service = serviceController.get()

        val outsideZtlPoint = LatLng(41.8000, 12.6000)
        // Moving outside any active ZTL -> Balanced 20s
        service.evaluateCurrentLocation(
            latLng = outsideZtlPoint,
            speedMetersPerSec = 5.0f,
            nowMs = 100_000L,
            calendar = activeMondayMorningRomeCalendar()
        )
        assertEquals(GpsPollingMode.BALANCED_OUTSIDE_ZTL, ZtlGpsLocationMonitorService.serviceStatusFlow.value.pollingMode)
        assertEquals(20_000L, ZtlGpsLocationMonitorService.serviceStatusFlow.value.currentIntervalMs)
        assertFalse(ZtlGpsLocationMonitorService.serviceStatusFlow.value.isUserStationary)

        // Remains stationary at same outside location for >45s -> Eco Stationary 60s
        service.evaluateCurrentLocation(
            latLng = outsideZtlPoint,
            speedMetersPerSec = 0.0f,
            nowMs = 160_000L,
            calendar = activeMondayMorningRomeCalendar()
        )
        assertTrue(ZtlGpsLocationMonitorService.serviceStatusFlow.value.isUserStationary)
        assertEquals(GpsPollingMode.ECO_STATIONARY, ZtlGpsLocationMonitorService.serviceStatusFlow.value.pollingMode)
        assertEquals(60_000L, ZtlGpsLocationMonitorService.serviceStatusFlow.value.currentIntervalMs)

        // Enters active ZTL zone moving -> scales back up to High Accuracy 4s
        service.evaluateCurrentLocation(
            latLng = LatLng(48.8600, 2.3470),
            speedMetersPerSec = 4.0f,
            nowMs = 170_000L
        )
        assertEquals(GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE, ZtlGpsLocationMonitorService.serviceStatusFlow.value.pollingMode)
        assertEquals(4_000L, ZtlGpsLocationMonitorService.serviceStatusFlow.value.currentIntervalMs)

        // Disable via ViewModel -> persists preference and locks 4s high precision even when stationary outside ZTL
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)
        viewModel.updateUserSettings(viewModel.currentUiState.userSettings.copy(adaptiveGpsBatterySaverEnabled = false), context)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(context))
        assertFalse(viewModel.currentUiState.userSettings.adaptiveGpsBatterySaverEnabled)

        service.evaluateCurrentLocation(
            latLng = outsideZtlPoint,
            speedMetersPerSec = 5.0f,
            nowMs = 180_000L
        )
        service.evaluateCurrentLocation(
            latLng = outsideZtlPoint,
            speedMetersPerSec = 0.0f,
            nowMs = 240_000L
        )
        assertEquals(GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE, ZtlGpsLocationMonitorService.serviceStatusFlow.value.pollingMode)
        assertEquals(4_000L, ZtlGpsLocationMonitorService.serviceStatusFlow.value.currentIntervalMs)
    }

    @Test
    fun `SettingsDialog renders Background GPS Battery Saver option and toggles setting`() {
        var latestSettings: UserSettings? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                SettingsDialog(
                    userSettings = UserSettings(adaptiveGpsBatterySaverEnabled = true),
                    onUpdateSettings = { latestSettings = it },
                    onReplayOnboarding = {},
                    onDismiss = {},
                    ztlMonitorServiceStatus = ZtlMonitorServiceStatus(
                        isRunning = true,
                        pollingMode = GpsPollingMode.ECO_STATIONARY,
                        currentIntervalMs = GpsPollingMode.ECO_STATIONARY.intervalMs
                    )
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_battery_gps_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_battery_gps_status_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_adaptive_gps_battery_saver").performScrollTo().performClick()
        assertEquals(false, latestSettings?.adaptiveGpsBatterySaverEnabled)
    }
}
