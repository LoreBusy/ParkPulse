package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.model.EcoMobilityChoice
import com.example.data.model.MicroArea
import com.example.data.model.ThemeMode
import com.example.data.model.UserActivityType
import com.example.data.model.UserSettings
import com.example.data.model.VehicleFuelType
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlZone
import com.example.ui.components.LowCarbonRoutePlannerCard
import com.example.ui.components.MicroAreaMapCanvas
import com.example.ui.components.SettingsDialog
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NightParkingMapTheme
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.LowCarbonRoutePlanner
import com.example.util.LowCarbonStrategy
import com.example.util.SegmentTransportMode
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ThemeAndLowCarbonRouteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("com.aistudio.parcheggiroma.epwqyt")
                .setProjectId("parcheggiroma-epwqyt")
                .setApiKey("AIzaSyFakeKeyForRobolectricTesting123456")
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        ParkingDatabase.getInstance(context)
    }

    @Test
    fun `theme mode preference persists across restarts and viewmodel toggles update storage`() {
        UserPreferencesManager.setThemeMode(context, ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, UserPreferencesManager.getThemeMode(context))

        val vm1 = ParkingViewModel()
        vm1.initDatabase(context)
        assertEquals(ThemeMode.LIGHT, vm1.currentUiState.userSettings.themeMode)

        // Toggle dark -> updates ViewModel AND persists to SharedPreferences
        vm1.toggleThemeMode(currentlyDark = false, context = context)
        assertEquals(ThemeMode.DARK, vm1.currentUiState.userSettings.themeMode)
        assertEquals(ThemeMode.DARK, UserPreferencesManager.getThemeMode(context))

        // Fresh ViewModel simulates app restart -> restores DARK
        val vm2 = ParkingViewModel()
        vm2.initDatabase(context)
        assertEquals(ThemeMode.DARK, vm2.currentUiState.userSettings.themeMode)

        // Toggle back to LIGHT -> persists cleanly
        vm2.setThemeMode(ThemeMode.LIGHT, context)
        assertEquals(ThemeMode.LIGHT, vm2.currentUiState.userSettings.themeMode)
        assertEquals(ThemeMode.LIGHT, UserPreferencesManager.getThemeMode(context))
    }

    @Test
    fun `night parking map palette adapts dynamically between light and dark modes`() {
        assertFalse(resolveIsDarkTheme(ThemeMode.LIGHT, isSystemInDarkTheme = true, isNightHours = true))
        assertTrue(resolveIsDarkTheme(ThemeMode.DARK, isSystemInDarkTheme = false, isNightHours = false))
        assertTrue(resolveIsDarkTheme(ThemeMode.SYSTEM, isSystemInDarkTheme = false, isNightHours = true))
        assertFalse(resolveIsDarkTheme(ThemeMode.SYSTEM, isSystemInDarkTheme = false, isNightHours = false))

        val dayPalette = NightParkingMapTheme.palette(isNight = false)
        val nightPalette = NightParkingMapTheme.palette(isNight = true)

        assertFalse(dayPalette.isNight)
        assertTrue(nightPalette.isNight)
        assertNotEquals(dayPalette.routeHaloColor, nightPalette.routeHaloColor)
        assertNotEquals(dayPalette.selectedAreaStrokeColor, nightPalette.selectedAreaStrokeColor)
        assertNotEquals(dayPalette.floatingSurfaceColor, nightPalette.floatingSurfaceColor)
        assertNotEquals(dayPalette.cyclingRouteColor, nightPalette.cyclingRouteColor)
        assertNotEquals(dayPalette.transitRouteColor, nightPalette.transitRouteColor)

        assertTrue(NightParkingMapTheme.NIGHT_MAP_STYLE_JSON.contains("#182030"))
        assertTrue(NightParkingMapTheme.NIGHT_MAP_STYLE_JSON.contains("transit.station"))
    }

    @Test
    fun `settings dialog and map canvas adapt when theme toggles between light and dark in compose`() {
        var settingsState by mutableStateOf(UserSettings(themeMode = ThemeMode.LIGHT))
        var observedNightActive: Boolean? = null

        val sampleArea = MicroArea(
            id = "a1",
            name = "Piazza Vittorio",
            streetName = "Via Carlo Alberto",
            latitude = 41.8962,
            longitude = 12.5048,
            distanceMeters = 320,
            radiusMeters = 55,
            baselineAvailability = 82,
            blueLineTariff = "1,00 €/h",
            whiteLineSpots = 12,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lun 06:00-08:00",
            normX = 0.5f,
            normY = 0.5f
        )

        composeTestRule.setContent {
            val isDark = resolveIsDarkTheme(
                themeMode = settingsState.themeMode,
                isSystemInDarkTheme = false,
                isNightHours = false
            )
            MyApplicationTheme(
                darkTheme = isDark,
                themeMode = settingsState.themeMode
            ) {
                observedNightActive = LocalNightModeActive.current
                MicroAreaMapCanvas(
                    microAreas = listOf(sampleArea),
                    activeSignals = emptyList(),
                    selectedArea = null,
                    onSelectArea = {},
                    onSignalClick = {},
                    onReportDeparture = {},
                    onRegisterParkedStay = {}
                )
                SettingsDialog(
                    userSettings = settingsState,
                    onUpdateSettings = { settingsState = it },
                    onReplayOnboarding = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(false, observedNightActive)
        composeTestRule.onNodeWithTag("app_settings_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("map_canvas_container").assertExists()

        // Tap Dark mode button inside SettingsDialog
        composeTestRule.onNodeWithTag("theme_btn_DARK").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, settingsState.themeMode)
        assertEquals(true, observedNightActive)

        // Tap Light mode button inside SettingsDialog
        composeTestRule.onNodeWithTag("theme_btn_LIGHT").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.LIGHT, settingsState.themeMode)
        assertEquals(false, observedNightActive)
    }

    @Test
    fun `low carbon route planner picks zero emission direct cycling for short urban trips`() {
        val origin = LatLng(41.9012, 12.5015) // Termini area
        val destination = LatLng(41.8948, 12.4892) // ~1.4 km away

        val result = LowCarbonRoutePlanner.planOptimalRoutes(
            origin = origin,
            destination = destination,
            destinationName = "Via Nazionale",
            fuelType = VehicleFuelType.PETROL,
            isItalian = true
        )

        val recommended = result.recommendedPlan
        assertEquals(LowCarbonStrategy.PARK_AND_BIKE, recommended.strategy)
        assertEquals(0, recommended.totalCo2Grams)
        assertEquals(100, recommended.co2ReductionPercent)
        assertEquals(1, recommended.segments.size)
        assertEquals(SegmentTransportMode.CYCLING, recommended.segments.first().mode)
        assertTrue(recommended.segments.first().polylinePoints.size >= 2)
        assertEquals(EcoMobilityChoice.BICYCLE, recommended.ecoMobilityChoice)
    }

    @Test
    fun `low carbon route planner builds multimodal drive plus bike and transit legs bypassing active ZTL`() {
        val origin = LatLng(41.8420, 12.4810) // EUR / South outer ring (~7.8 km)
        val destination = LatLng(41.8992, 12.4820) // Centro Storico ZTL

        val activeCentroZtl = ZtlZone(
            id = "ztl_centro_test",
            name = "ZTL Centro Storico",
            description = "Area a traffico limitato attiva",
            polygonPoints = listOf(
                LatLng(41.8950, 12.4750),
                LatLng(41.9060, 12.4750),
                LatLng(41.9060, 12.4920),
                LatLng(41.8950, 12.4920)
            ),
            dayActiveSchedule = "00:00 - 23:59",
            nightActiveSchedule = "00:00 - 23:59",
            gates = listOf(
                ZtlGate(
                    name = "Varco Nazionale",
                    street = "Via Nazionale",
                    latitude = 41.8990,
                    longitude = 12.4910,
                    activeHours = "00:00 - 23:59",
                    isCameraActive = true
                )
            )
        )

        val outsideHub = MicroArea(
            id = "hub_ost",
            name = "Hub Scambiatore Ostiense Metro",
            streetName = "Piazzale dei Partigiani",
            latitude = 41.8725,
            longitude = 12.4815,
            distanceMeters = 3200,
            radiusMeters = 60,
            baselineAvailability = 84,
            blueLineTariff = "1,00 €/h",
            whiteLineSpots = 24,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Dom 05:00-07:00",
            normX = 0.25f,
            normY = 0.75f,
            allowsLongStay = true
        )

        val insideZtlArea = MicroArea(
            id = "area_inside_ztl",
            name = "Corso ZTL Garage",
            streetName = "Via del Corso",
            latitude = 41.9005,
            longitude = 12.4810,
            distanceMeters = 6100,
            radiusMeters = 40,
            baselineAvailability = 20,
            blueLineTariff = "2,50 €/h",
            whiteLineSpots = 0,
            ztlZoneName = "ZTL Centro Storico",
            isZtlBoundary = true,
            cleaningSchedule = "Mar 05:00-07:00",
            normX = 0.8f,
            normY = 0.2f
        )

        val result = LowCarbonRoutePlanner.planOptimalRoutes(
            origin = origin,
            destination = destination,
            destinationName = "Piazza Venezia",
            candidateParkingAreas = listOf(insideZtlArea, outsideHub),
            ztlZones = listOf(activeCentroZtl),
            fuelType = VehicleFuelType.PETROL,
            isItalian = true
        )

        assertEquals(3, result.allPlans.size)

        val bikePlan = result.allPlans.first { it.strategy == LowCarbonStrategy.PARK_AND_BIKE }
        val transitPlan = result.allPlans.first { it.strategy == LowCarbonStrategy.PARK_AND_TRANSIT }
        val carPlan = result.allPlans.first { it.strategy == LowCarbonStrategy.CAR_ECO_DIRECT }

        // Park & Bike uses outside hub + Drive + Cycling legs
        assertEquals(2, bikePlan.segments.size)
        assertEquals(SegmentTransportMode.DRIVE, bikePlan.segments[0].mode)
        assertEquals(SegmentTransportMode.CYCLING, bikePlan.segments[1].mode)
        assertEquals("hub_ost", bikePlan.transferHub?.id)
        assertTrue(bikePlan.totalCo2Grams < carPlan.totalCo2Grams)
        assertTrue(bikePlan.co2SavedGrams > 0)

        // Park & Transit includes Drive + Public Transit (+ Walk) and strictly lowers CO2 vs direct car
        assertTrue(transitPlan.segments.any { it.mode == SegmentTransportMode.PUBLIC_TRANSIT })
        assertEquals("hub_ost", transitPlan.transferHub?.id)
        assertTrue(transitPlan.totalCo2Grams < carPlan.totalCo2Grams)
        assertTrue(transitPlan.segments.all { it.polylinePoints.size >= 2 })

        // Auto recommendation chooses the lowest CO2 plan (transit or bike)
        assertTrue(result.recommendedPlan.totalCo2Grams <= transitPlan.totalCo2Grams)
        assertTrue(result.recommendedPlan.totalCo2Grams <= bikePlan.totalCo2Grams)
    }

    @Test
    fun `viewmodel low carbon route flow and planner card award eco points cleanly`() {
        val vm = ParkingViewModel()
        vm.initDatabase(context)
        val initialEcoPoints = vm.currentUiState.userProfile.ecoPoints

        vm.planLowCarbonRouteTo(
            destination = LatLng(41.9080, 12.4540),
            destinationName = "San Pietro"
        )

        val stateAfterPlan = vm.currentUiState
        assertTrue(stateAfterPlan.showLowCarbonPlanner)
        assertEquals(3, stateAfterPlan.lowCarbonPlans.size)
        assertNotNull(stateAfterPlan.activeLowCarbonPlan)

        composeTestRule.setContent {
            val activeState by vm.uiState.collectAsState()
            val plansToShow = activeState.lowCarbonPlans.ifEmpty { stateAfterPlan.lowCarbonPlans }
            val activePlanToShow = activeState.activeLowCarbonPlan ?: stateAfterPlan.activeLowCarbonPlan
            MyApplicationTheme(darkTheme = true, themeMode = ThemeMode.DARK) {
                LowCarbonRoutePlannerCard(
                    plans = plansToShow,
                    activePlan = activePlanToShow,
                    isItalian = true,
                    onSelectPlan = { vm.selectLowCarbonPlan(it) },
                    onActivateAndEarnEco = { vm.activateLowCarbonPlanAndEarnEco(it) },
                    onNavigateToLegTarget = { vm.navigateToLowCarbonTarget(it) },
                    onDismiss = { vm.dismissLowCarbonRoutePlan() }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("low_carbon_route_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("low_carbon_co2_saved_badge").assertIsDisplayed()

        // Switch strategy to Public Transit via Compose chip
        composeTestRule.onNodeWithTag("chip_low_carbon_transit").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LowCarbonStrategy.PARK_AND_TRANSIT, vm.currentUiState.activeLowCarbonPlan?.strategy)

        // Activate Eco plan & claim Eco Points
        composeTestRule.onNodeWithTag("btn_activate_low_carbon_plan").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            initialEcoPoints + EcoMobilityChoice.PUBLIC_TRANSIT.ecoPointsReward,
            vm.currentUiState.userProfile.ecoPoints
        )
        assertTrue(
            vm.currentUiState.userActivities.any {
                it.type == UserActivityType.ECO_PUBLIC_TRANSIT &&
                    it.rewardPoints == EcoMobilityChoice.PUBLIC_TRANSIT.ecoPointsReward
            }
        )
    }
}
