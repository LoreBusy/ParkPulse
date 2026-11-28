package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActiveNavigationSession
import com.example.data.model.DataSourceReliability
import com.example.data.model.ManeuverType
import com.example.data.model.NavigationStep
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.PublicPoiCategory
import com.example.data.model.SpeedCamera
import com.example.data.model.SpeedCameraType
import com.example.data.model.UserProfile
import com.example.data.model.WazeRoadAlertType
import com.example.data.provider.SpeedCameraWarning
import com.example.ui.components.GoogleMapsStylePatchPanel
import com.example.ui.components.SmartNavigatorHud
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.PlacesAutocompleteService
import com.example.util.PublicPoiService
import com.example.util.SmartNavigatorEngine
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class NavigationGpsRadarPoiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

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
    }

    @Test
    fun `public poi service parses Overpass restaurants fuel EV and health nodes accurately`() {
        val center = LatLng(41.8992, 12.5028)
        val overpassJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 41.8984,
                  "lon": 12.5046,
                  "tags": {
                    "amenity": "restaurant",
                    "name": "Osteria Esquilino",
                    "cuisine": "italian;pizza",
                    "addr:street": "Via Giolitti",
                    "addr:housenumber": "42",
                    "opening_hours": "12:00-23:30"
                  }
                },
                {
                  "type": "node",
                  "id": 1002,
                  "lat": 41.9039,
                  "lon": 12.5056,
                  "tags": {
                    "amenity": "fuel",
                    "brand": "Eni",
                    "fuel:diesel": "yes",
                    "fuel:octane_95": "yes",
                    "fuel:lpg": "yes"
                  }
                },
                {
                  "type": "node",
                  "id": 1003,
                  "lat": 41.9001,
                  "lon": 12.5004,
                  "tags": {
                    "amenity": "pharmacy",
                    "name": "Farmacia Centrale"
                  }
                }
              ]
            }
        """.trimIndent()

        val pois = PublicPoiService.parseOverpassPoiJson(overpassJson, center)
        assertEquals(3, pois.size)

        val restaurant = pois.first { it.id == "osm_poi_1001" }
        assertEquals("Osteria Esquilino", restaurant.name)
        assertEquals(PublicPoiCategory.RESTAURANTS, restaurant.category)
        assertTrue(restaurant.extraDetails.contains("italian"))
        assertEquals("Via Giolitti 42", restaurant.address)

        val fuel = pois.first { it.id == "osm_poi_1002" }
        assertEquals("Stazione Servizio Eni", fuel.name)
        assertEquals(PublicPoiCategory.FUEL_STATIONS, fuel.category)
        assertTrue(fuel.extraDetails.contains("Diesel"))
        assertTrue(fuel.extraDetails.contains("Benzina"))
        assertTrue(fuel.extraDetails.contains("GPL"))

        val pharmacy = pois.first { it.id == "osm_poi_1003" }
        assertEquals(PublicPoiCategory.HEALTH_SERVICES, pharmacy.category)
    }

    @Test
    fun `places autocomplete finds offline restaurants fuel stations and hospitals`() = runBlocking {
        val service = PlacesAutocompleteService()

        val fuelMatches = service.searchPlaces("Eni")
        assertTrue("Expected Eni fuel station match", fuelMatches.any { it.primaryText.contains("Eni", ignoreCase = true) })

        val diningMatches = service.searchPlaces("Mercato Centrale")
        assertTrue("Expected restaurant hall match", diningMatches.any { it.primaryText.contains("Mercato Centrale", ignoreCase = true) })

        val healthMatches = service.searchPlaces("Policlinico")
        assertTrue("Expected hospital match", healthMatches.any { it.primaryText.contains("Policlinico", ignoreCase = true) })
    }

    @Test
    fun `smart navigator live gps auto-advances steps detects off-route and completes arrival`() {
        val start = LatLng(41.8990, 12.5020)
        val step1Wp = LatLng(41.8975, 12.5025)
        val step2Wp = LatLng(41.8962, 12.5038)
        val dest = LatLng(41.8958, 12.5042)

        val session = SmartNavigatorEngine.createRoute(
            origin = start,
            destinationId = "dest_1",
            destinationName = "Piazza Vittorio",
            destinationAddress = "Via Carlo Alberto",
            destinationLocation = dest,
            avoidZtl = true,
            realRoutePolyline = listOf(start, step1Wp, step2Wp, dest)
        ).copy(
            steps = listOf(
                NavigationStep(0, ManeuverType.DEPART, "Parti", "Via Giolitti", 180, 25, start, "Parti"),
                NavigationStep(1, ManeuverType.TURN_RIGHT, "Svolta", "Via Cavour", 140, 20, step1Wp, "Svolta"),
                NavigationStep(2, ManeuverType.ARRIVE_DESTINATION, "Arrivo", "Piazza Vittorio", 60, 10, dest, "Arrivato")
            ),
            currentStepIndex = 0
        )

        // Move close (< 45m) to step 1 waypoint: should advance step to 1 & update bearing
        val nearStep1 = LatLng(41.89755, 12.50252)
        val updated1 = SmartNavigatorEngine.updateNavigationWithLiveGps(
            session = session,
            liveLocation = nearStep1,
            liveSpeedKmh = 42,
            liveBearingDegrees = 165f,
            accuracyMeters = 4.5f,
            activeSignals = emptyList()
        )
        assertEquals(1, updated1.currentStepIndex)
        assertEquals(42, updated1.currentSpeedKmh)
        assertEquals(165f, updated1.currentBearingDegrees)
        assertFalse(updated1.isOffRoute)
        assertFalse(updated1.isArrived)

        // Move > 150m away from route corridor: should flag off-route
        val farOffRoute = LatLng(41.9050, 12.4900)
        val offRouteSession = SmartNavigatorEngine.updateNavigationWithLiveGps(
            session = updated1,
            liveLocation = farOffRoute,
            liveSpeedKmh = 35,
            liveBearingDegrees = 280f,
            accuracyMeters = 6f,
            activeSignals = emptyList()
        )
        assertTrue(offRouteSession.isOffRoute)

        // Move < 35m from destination: should mark arrived
        val atDest = LatLng(41.89585, 12.50422)
        val arrived = SmartNavigatorEngine.updateNavigationWithLiveGps(
            session = updated1,
            liveLocation = atDest,
            liveSpeedKmh = 8,
            liveBearingDegrees = 170f,
            accuracyMeters = 3f,
            activeSignals = emptyList()
        )
        assertTrue(arrived.isArrived)
        assertEquals(0, arrived.remainingDistanceMeters)
    }

    @Test
    fun `view model handles live gps navigation radarbot voting and waze alert rewards`() {
        val viewModel = ParkingViewModel()
        val initialPoints = viewModel.currentUiState.userProfile.points

        // Start navigation
        val dest = LatLng(41.8958, 12.5042)
        viewModel.startNavigation(
            destinationId = "test_dest",
            destinationName = "Piazza Vittorio",
            destinationAddress = "Via Napoleone III",
            destinationLocation = dest,
            bypassZtlWarning = true
        )
        assertNotNull(viewModel.currentUiState.activeNavigation)

        // Approach known Via Cavour camera (41.8970, 12.4965, limit 50 km/h) at 68 km/h
        viewModel.updateRealTimeNavigationGps(
            latLng = LatLng(41.8972, 12.4966),
            speedKmh = 68,
            bearingDegrees = 140f,
            accuracyMeters = 4f
        )

        val navState = viewModel.currentUiState.activeNavigation!!
        assertEquals(68, navState.currentSpeedKmh)
        assertEquals(140f, navState.currentBearingDegrees)
        assertNotNull(navState.liveRadarWarning)
        assertTrue(navState.liveRadarWarning!!.isOverSpeedLimit)

        // Report Waze / Radarbot alert & earn Community points
        viewModel.reportWazeOrRadarAlert(WazeRoadAlertType.POLICE_CONTROL)
        assertTrue(viewModel.currentUiState.userProfile.points > initialPoints)
        assertTrue(viewModel.currentUiState.wazeRoadAlerts.any { it.type == WazeRoadAlertType.POLICE_CONTROL })

        // Pause and re-enable follow-me camera
        viewModel.setNavFollowCamera(false)
        assertFalse(viewModel.currentUiState.isNavFollowCameraEnabled)
        assertFalse(viewModel.currentUiState.activeNavigation!!.isFollowCameraEnabled)

        viewModel.setNavFollowCamera(true)
        assertTrue(viewModel.currentUiState.activeNavigation!!.isFollowCameraEnabled)

        // Dismiss active Radarbot camera
        val camId = navState.liveRadarWarning!!.camera.id
        viewModel.dismissActiveRadarCamera(camId)
        assertNull(viewModel.currentUiState.activeNavigation!!.liveRadarWarning)
    }

    @Test
    fun `patch panel exposes all public poi category filter chips cleanly`() {
        var selectedPoiCat = PublicPoiCategory.PARKING

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                GoogleMapsStylePatchPanel(
                    searchQuery = "",
                    onSearchQueryChange = {},
                    predictions = emptyList(),
                    isSearching = false,
                    selectedCategory = ParkingTypeCategory.ALL,
                    onSelectCategory = {},
                    onSelectPrediction = {},
                    onUseCurrentLocation = {},
                    userProfile = UserProfile(),
                    onOpenProfile = {},
                    onOpenAiCameraSheet = {},
                    onOpenGeminiChat = {},
                    aiCameraScanResult = null,
                    isAiCameraScanning = false,
                    selectedPoiCategory = selectedPoiCat,
                    onSelectPoiCategory = { selectedPoiCat = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("poi_chip_restaurants").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(PublicPoiCategory.RESTAURANTS, selectedPoiCat)

        composeTestRule.onNodeWithTag("poi_chip_fuel").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(PublicPoiCategory.FUEL_STATIONS, selectedPoiCat)

        composeTestRule.onNodeWithTag("poi_chip_radar").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(PublicPoiCategory.SPEED_RADAR, selectedPoiCat)
    }

    @Test
    fun `smart navigator hud displays live radarbot speed alert recenter button and waze report strip`() {
        var recentered = false
        var confirmedCamId: String? = null
        var reportedWazeType: WazeRoadAlertType? = null

        val cam = SpeedCamera(
            id = "cam_hud_01",
            name = "Autovelox Tangenziale",
            type = SpeedCameraType.FIXED,
            latitude = 41.9215,
            longitude = 12.5280,
            speedLimitKmh = 70,
            roadName = "Tangenziale Est",
            reliability = DataSourceReliability.OFFICIAL_REGISTRY
        )
        val session = ActiveNavigationSession(
            destinationId = "dest_hud",
            destinationName = "Stazione Termini",
            destinationAddress = "Piazza dei Cinquecento",
            destinationLocation = LatLng(41.8992, 12.5028),
            totalDistanceMeters = 1200,
            initialDurationSeconds = 180,
            routePolyline = listOf(LatLng(41.901, 12.501), LatLng(41.8992, 12.5028)),
            steps = listOf(
                NavigationStep(0, ManeuverType.CONTINUE_STRAIGHT, "Prosegui dritto", "Via Marsala", 400, 45, LatLng(41.901, 12.501), "Prosegui")
            ),
            remainingDistanceMeters = 900,
            remainingDurationSeconds = 120,
            currentSpeedKmh = 84,
            currentVehicleLocation = LatLng(41.9200, 12.5270),
            isFollowCameraEnabled = false,
            liveRadarWarning = SpeedCameraWarning(
                camera = cam,
                distanceMeters = 190,
                speedLimitKmh = 70,
                isOverSpeedLimit = true,
                warningMessage = "⚠️ Autovelox a 190m"
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                SmartNavigatorHud(
                    session = session,
                    onAdvanceStep = {},
                    onToggleVoice = {},
                    onToggleAvoidZtl = {},
                    onDivertToSpot = {},
                    onDismissSpotAlert = {},
                    onStopNavigation = {},
                    onRegisterParkedStay = {},
                    onRecenterFollowCamera = { recentered = true },
                    onReportWazeOrRadarAlert = { reportedWazeType = it },
                    onConfirmRadar = { confirmedCamId = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("nav_radar_warning_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("RALLENTA! Velocità 84 / 70 km/h").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_radar_confirm_btn").performClick()
        assertEquals("cam_hud_01", confirmedCamId)

        composeTestRule.onNodeWithTag("nav_recenter_gps_btn").assertIsDisplayed().performClick()
        assertTrue(recentered)

        composeTestRule.onNodeWithTag("nav_bottom_waze_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_quick_report_speed_camera_fixed").performClick()
        assertEquals(WazeRoadAlertType.SPEED_CAMERA_FIXED, reportedWazeType)
    }
}
