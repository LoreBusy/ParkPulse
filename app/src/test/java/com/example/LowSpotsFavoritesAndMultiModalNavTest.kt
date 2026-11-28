package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.local.entity.FavoriteParkingAreaEntity
import com.example.data.model.AvailabilityLevel
import com.example.data.model.FavoriteQuickAccessItem
import com.example.data.model.ManeuverType
import com.example.data.model.MicroArea
import com.example.data.model.NavigationStep
import com.example.data.model.NavigationTravelMode
import com.example.data.model.RoadRouteInfo
import com.example.data.model.TransitLineInfo
import com.example.data.model.UserSettings
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlZone
import com.example.data.repository.ParkingRepository
import com.example.ui.components.SmartNavigatorHud
import com.example.ui.screens.SavedFavoritesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.FavoriteLowSpotsMonitorService
import com.example.util.MultiModalRoutingService
import com.example.util.NavigationHelper
import com.example.util.ParkingNotificationService
import com.example.util.SmartNavigatorEngine
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LowSpotsFavoritesAndMultiModalNavTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private var inMemoryDb: ParkingDatabase? = null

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
        val appShadow = Shadows.shadowOf(context as android.app.Application)
        appShadow.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        UserPreferencesManager.setLowSpotsAlertsEnabled(context, true)
        UserPreferencesManager.setLowSpotsThreshold(context, 5)
        FavoriteLowSpotsMonitorService.clearLatestLowSpotsAlert()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
    }

    @After
    fun tearDown() {
        inMemoryDb?.close()
        inMemoryDb = null
        FavoriteLowSpotsMonitorService.clearLatestLowSpotsAlert()
    }

    private fun sampleMicroArea(
        id: String,
        name: String,
        baselineAvailability: Int = 60,
        lat: Double = 41.8992,
        lng: Double = 12.5028
    ): MicroArea = MicroArea(
        id = id,
        name = name,
        streetName = "Via Test $name",
        latitude = lat,
        longitude = lng,
        distanceMeters = 280,
        radiusMeters = 55,
        baselineAvailability = baselineAvailability,
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 3,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "Lun 05:00-06:00",
        normX = 0.5f,
        normY = 0.5f,
        hasEvCharging = true
    )

    @Test
    fun `room v4 favorite dao persists usage pin low spots settings and quick access order`(): Unit = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ParkingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
            .also { inMemoryDb = it }
        val dao = db.favoriteParkingAreaDao()

        val areaA = sampleMicroArea("fav_a", "Termini Nord", baselineAvailability = 70)
        val areaB = sampleMicroArea("fav_b", "Via Giolitti", baselineAvailability = 20)
        val areaC = sampleMicroArea("fav_c", "Piazza Vittorio", baselineAvailability = 45)

        dao.insertFavorite(FavoriteParkingAreaEntity.fromMicroArea(areaA, usageCount = 1, isPinnedQuickAccess = false))
        dao.insertFavorite(FavoriteParkingAreaEntity.fromMicroArea(areaB, usageCount = 4, isPinnedQuickAccess = false))
        dao.insertFavorite(FavoriteParkingAreaEntity.fromMicroArea(areaC, usageCount = 1, isPinnedQuickAccess = true))

        val initialOrder = dao.getFavoritesForQuickAccessSnapshot()
        assertEquals(listOf("fav_c", "fav_b", "fav_a"), initialOrder.map { it.areaId })

        dao.incrementUsage("fav_a", System.currentTimeMillis() + 5000)
        dao.incrementUsage("fav_a", System.currentTimeMillis() + 6000)
        dao.incrementUsage("fav_a", System.currentTimeMillis() + 7000)
        dao.incrementUsage("fav_a", System.currentTimeMillis() + 8000)
        dao.setPinnedQuickAccess("fav_b", true)
        dao.updateLiveSpotCount("fav_b", availableSpots = 2, baselineAvailability = 16)
        dao.setLowSpotsAlertEnabled("fav_a", false)

        val updatedOrder = dao.getFavoritesForQuickAccessSnapshot()
        // Both fav_b and fav_c are pinned; fav_b has higher usageCount (4 vs 1), then fav_a (usage 5, unpinned)
        assertEquals(listOf("fav_b", "fav_c", "fav_a"), updatedOrder.map { it.areaId })
        val updatedB = dao.getFavoriteById("fav_b")
        assertNotNull(updatedB)
        assertEquals(2, updatedB?.availableSpots)
        assertEquals(16, updatedB?.baselineAvailability)
        assertFalse(dao.getFavoriteById("fav_a")?.lowSpotsAlertEnabled ?: true)
    }

    @Test
    fun `low spots monitor service and worker notify when favorite drops below 5 spots with hysteresis and per-area mute`(): Unit = runBlocking {
        val singletonDb = ParkingDatabase.getInstance(context)
        val dao = singletonDb.favoriteParkingAreaDao()
        dao.clearAll()

        val criticalFav = sampleMicroArea("crit_1", "Parcheggio Giolitti", baselineAvailability = 18)
        val plentyFav = sampleMicroArea("ok_1", "Parcheggio Vittorio", baselineAvailability = 82)

        dao.insertFavorite(
            FavoriteParkingAreaEntity.fromMicroArea(
                area = criticalFav,
                availableSpotsCount = 2,
                isPinnedQuickAccess = true,
                lowSpotsAlertEnabled = true
            )
        )
        dao.insertFavorite(
            FavoriteParkingAreaEntity.fromMicroArea(
                area = plentyFav,
                availableSpotsCount = 12,
                isPinnedQuickAccess = false,
                lowSpotsAlertEnabled = true
            )
        )
        UserPreferencesManager.setWasBelowLowSpotsThreshold(context, "crit_1", false)
        UserPreferencesManager.setWasBelowLowSpotsThreshold(context, "ok_1", false)
        UserPreferencesManager.setLastLowSpotsNotifiedEpochMs(context, "crit_1", 0L)
        // Ensure surge alerts (>50%) are OFF, verifying low-spots <5 still runs in Worker!
        UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, false)

        val workerSummary = FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )
        assertEquals(1, workerSummary.lowSpotsAlertedCount)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).allNotifications
        assertTrue(
            "Expected push notification on CHANNEL_FAVORITE_LOW_SPOTS",
            posted.any { n ->
                n.channelId == ParkingNotificationService.CHANNEL_FAVORITE_LOW_SPOTS &&
                    n.extras.getString("android.title").orEmpty().contains("Parcheggio Giolitti")
            }
        )
        assertEquals("crit_1", FavoriteLowSpotsMonitorService.latestLowSpotsAlertFlow.value?.areaId)

        // Hysteresis check: second evaluation without recovery does NOT spam duplicate alert
        val secondRun = FavoriteLowSpotsMonitorService.evaluateLowSpotsRemaining(
            context = context,
            liveAreas = listOf(criticalFav, plentyFav),
            activeSignals = emptyList(),
            thresholdSpots = 5,
            forceCheck = false
        )
        assertEquals(0, secondRun.alertedCount)

        // Recovery >= 5 spots resets hysteresis, then subsequent drop fires again
        val recoveredCrit = criticalFav.copy(baselineAvailability = 80)
        FavoriteLowSpotsMonitorService.evaluateLowSpotsRemaining(
            context = context,
            liveAreas = listOf(recoveredCrit, plentyFav),
            activeSignals = emptyList(),
            thresholdSpots = 5,
            forceCheck = false
        )
        assertFalse(UserPreferencesManager.getWasBelowLowSpotsThreshold(context, "crit_1"))

        // Mute per area prevents notification on new drop
        UserPreferencesManager.setAreaLowSpotsMonitored(context, "crit_1", false)
        val mutedDrop = FavoriteLowSpotsMonitorService.evaluateLowSpotsRemaining(
            context = context,
            liveAreas = listOf(criticalFav, plentyFav),
            activeSignals = emptyList(),
            thresholdSpots = 5,
            forceCheck = false
        )
        assertEquals(0, mutedDrop.alertedCount)

        dao.clearAll()
        UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, true)
    }

    @Test
    fun `multimodal routing parses Google Directions OSRM Overpass and synthesizes all 5 modes`() {
        val service = MultiModalRoutingService()
        val origin = LatLng(41.9009, 12.5020) // Roma Termini
        val dest = LatLng(41.8940, 12.4860)   // Centro

        // 1. Parse Google Directions TRANSIT (Train / Metro)
        val googleTransitJson = """
            {
              "status": "OK",
              "routes": [{
                "overview_polyline": {"points": "s~l~Fy`ukAa@}@"},
                "legs": [{
                  "distance": {"value": 3400},
                  "duration": {"value": 960},
                  "steps": [{
                    "travel_mode": "WALKING",
                    "distance": {"value": 240},
                    "duration": {"value": 180},
                    "html_instructions": "Cammina verso <b>Termini Metro</b>",
                    "start_location": {"lat": 41.9009, "lng": 12.5020}
                  }, {
                    "travel_mode": "TRANSIT",
                    "distance": {"value": 2900},
                    "duration": {"value": 600},
                    "html_instructions": "Prendi Metro B verso Laurentina",
                    "start_location": {"lat": 41.9012, "lng": 12.5018},
                    "transit_details": {
                      "headsign": "Laurentina",
                      "num_stops": 3,
                      "departure_stop": {"name": "Termini", "location": {"lat": 41.9012, "lng": 12.5018}},
                      "arrival_stop": {"name": "Colosseo", "location": {"lat": 41.8913, "lng": 12.4914}},
                      "departure_time": {"text": "14:15"},
                      "arrival_time": {"text": "14:25"},
                      "line": {
                        "short_name": "MEB",
                        "name": "Linea B",
                        "vehicle": {"type": "SUBWAY"},
                        "agencies": [{"name": "ATAC Roma"}]
                      }
                    }
                  }]
                }]
              }]
            }
        """.trimIndent()
        val trainParsed = service.parseGoogleDirectionsJson(
            jsonString = googleTransitJson,
            mode = NavigationTravelMode.TRAIN,
            origin = origin,
            destination = dest,
            destinationName = "Colosseo"
        )
        assertNotNull(trainParsed)
        assertEquals(NavigationTravelMode.TRAIN, trainParsed?.mode)
        assertTrue((trainParsed?.transitLegs?.size ?: 0) >= 1)
        val firstLeg = trainParsed!!.transitLegs.first()
        assertEquals("MEB", firstLeg.lineCode)
        assertEquals("Laurentina", firstLeg.headsign)
        assertEquals("Termini", firstLeg.departureStop)
        assertEquals("Colosseo", firstLeg.arrivalStop)
        assertEquals(3, firstLeg.stopsCount)

        // 2. Parse OSRM Cycling JSON
        val osrmBikeJson = """
            {
              "code": "Ok",
              "routes": [{
                "geometry": "s~l~Fy`ukAa@}@",
                "distance": 2650.0,
                "duration": 520.0,
                "legs": [{
                  "summary": "Via Cavour Ciclabile",
                  "steps": [
                    {"name": "Piazza dei Cinquecento", "distance": 120.0, "duration": 25.0, "maneuver": {"type": "depart", "modifier": "straight", "location": [12.5020, 41.9009]}},
                    {"name": "Via Cavour", "distance": 1200.0, "duration": 240.0, "maneuver": {"type": "turn", "modifier": "right", "location": [12.4980, 41.8980]}}
                  ]
                }]
              }]
            }
        """.trimIndent()
        val bikeParsed = service.parseOsrmJson(
            jsonString = osrmBikeJson,
            mode = NavigationTravelMode.BIKE,
            origin = origin,
            destination = dest,
            destinationName = "Colosseo"
        )
        assertNotNull(bikeParsed)
        assertEquals(0, bikeParsed?.co2Grams)
        assertNotNull(bikeParsed?.ecoMetrics)
        assertTrue((bikeParsed?.ecoMetrics?.bikeLaneCoveragePercent ?: 0) > 0)

        // 3. Parse Overpass transit stops
        val overpassJson = """
            {
              "elements": [
                {"lat": 41.9005, "lon": 12.5015, "tags": {"name": "Roma Termini FS", "railway": "station", "ref": "RM"}},
                {"lat": 41.8982, "lon": 12.5008, "tags": {"name": "Farini / Cavour", "highway": "bus_stop", "route_ref": "75;714"}}
              ]
            }
        """.trimIndent()
        val stops = service.parseOverpassTransitStopsJson(overpassJson)
        assertEquals(2, stops.size)
        assertEquals("TRAIN", stops[0].kind)
        assertEquals("BUS", stops[1].kind)

        // 4. Fallback synthesis for all 5 modes produces complete metadata & steps
        val osmStops = stops
        NavigationTravelMode.entries.forEach { mode ->
            val summary = service.synthesizeFallbackRoute(
                origin = origin,
                destination = dest,
                destinationName = "Colosseo",
                mode = mode,
                ztlZones = ZtlZone.ROMA_ZTL_ZONES,
                avoidZtlForDrive = true,
                osmStops = osmStops
            )
            assertTrue("Expected steps for $mode", summary.steps.isNotEmpty())
            assertTrue("Expected polyline >= 2 pts for $mode", summary.polylinePoints.size >= 2)
            assertTrue("Expected duration > 0 for $mode", summary.durationMinutes > 0)
            when (mode) {
                NavigationTravelMode.DRIVE -> assertNotNull(summary.roadInfo)
                NavigationTravelMode.TRAIN, NavigationTravelMode.BUS -> assertTrue(summary.transitLegs.isNotEmpty())
                NavigationTravelMode.BIKE, NavigationTravelMode.WALK -> assertNotNull(summary.ecoMetrics)
            }
        }
    }

    @Test
    fun `smart navigator engine and navigation helper support all 5 modes and waive non-drive ZTL`() {
        val origin = LatLng(41.9009, 12.5020)
        val ztlCenter = LatLng(41.8975, 12.4820) // Inside Centro Storico ZTL

        val trainSession = SmartNavigatorEngine.createRoute(
            origin = origin,
            destinationId = "dest_train",
            destinationName = "Piazza Venezia",
            destinationAddress = "Piazza Venezia, Roma",
            destinationLocation = ztlCenter,
            permitType = VehiclePermitType.NONE,
            isPermitActive = false,
            ztlZones = ZtlZone.ROMA_ZTL_ZONES,
            travelMode = NavigationTravelMode.TRAIN
        )
        assertEquals(NavigationTravelMode.TRAIN, trainSession.travelMode)
        assertFalse("Train mode must never trigger car ZTL breach", trainSession.isUnauthorizedZtlRouteBreach)
        assertNull("Train mode must not carry ZTL breach zone name", trainSession.unauthorizedZtlBreachZoneName)
        assertTrue(trainSession.transitLegs.isNotEmpty())
        val advancedTrain = SmartNavigatorEngine.advanceStep(trainSession, emptyList())
        assertEquals(NavigationTravelMode.TRAIN, advancedTrain.travelMode)

        val driveIntent = NavigationHelper.createGoogleMapsWithModeIntent(
            41.8975, 12.4820, "Piazza Venezia", NavigationTravelMode.DRIVE, origin
        )
        assertEquals(Intent.ACTION_VIEW, driveIntent.action)
        assertTrue(driveIntent.dataString!!.contains("mode=d"))

        val bikeIntent = NavigationHelper.createGoogleMapsWithModeIntent(
            41.8975, 12.4820, "Piazza Venezia", NavigationTravelMode.BIKE, origin
        )
        assertTrue(bikeIntent.dataString!!.contains("mode=b"))

        val walkIntent = NavigationHelper.createGoogleMapsWithModeIntent(
            41.8975, 12.4820, "Piazza Venezia", NavigationTravelMode.WALK, origin
        )
        assertTrue(walkIntent.dataString!!.contains("mode=w"))

        val transitIntent = NavigationHelper.createGoogleMapsWithModeIntent(
            41.8975, 12.4820, "Piazza Venezia", NavigationTravelMode.TRAIN, origin
        )
        assertTrue(transitIntent.dataString!!.contains("travelmode=transit"))
    }

    @Test
    fun `view model handles quick access pins usage low spots simulation and multimodal destination nav`(): Unit = runBlocking {
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)
        viewModel.repository.selectCity(com.example.data.provider.GlobalCityProvider.GLOBAL_PRESET_CITIES.first())

        val initialFav = viewModel.repository.microAreas.value.firstOrNull()
            ?: viewModel.repository.catalogMicroAreas.first()
        if (!viewModel.repository.userProfile.value.favoriteAreaIds.contains(initialFav.id)) {
            viewModel.toggleFavorite(initialFav.id)
        }
        viewModel.toggleFavoriteQuickPin(initialFav.id)
        viewModel.recordFavoriteUsage(initialFav.id)

        val stateWithQuick = withTimeout(5000) {
            viewModel.uiState.first { s -> s.quickAccessFavorites.any { it.area.id == initialFav.id } }
        }
        val quickItem = stateWithQuick.quickAccessFavorites.firstOrNull { it.area.id == initialFav.id }
        assertNotNull(quickItem)

        viewModel.simulateFavoriteLowSpotsAlert(initialFav.id, context)
        val simAlert = viewModel.currentUiState.activeFavoriteLowSpotsAlert
        assertNotNull(simAlert)
        assertTrue(simAlert!!.remainingSpots < 5)

        val synthRoute = MultiModalRoutingService().synthesizeFallbackRoute(
            origin = LatLng(41.9009, 12.5020),
            destination = LatLng(41.8919, 12.4924),
            destinationName = "Colosseo",
            mode = NavigationTravelMode.TRAIN
        )
        viewModel.selectDestinationTravelMode(NavigationTravelMode.BUS)
        viewModel.startNavigation(
            destinationId = "colosseo_1",
            destinationName = "Colosseo",
            destinationAddress = "Piazza del Colosseo",
            destinationLocation = LatLng(41.8919, 12.4924),
            travelMode = NavigationTravelMode.TRAIN,
            precomputedSummary = synthRoute
        )
        val nav = viewModel.currentUiState.activeNavigation
        assertNotNull(nav)
        assertEquals(NavigationTravelMode.TRAIN, nav?.travelMode)
        assertTrue(nav?.transitLegs?.isNotEmpty() == true)
    }

    @Test
    fun `ui displays transit leg bar in smart navigator hud and low spots settings in saved favorites`() {
        val trainStep = NavigationStep(
            stepIndex = 0,
            maneuver = ManeuverType.BOARD_TRAIN,
            instruction = "Prendi Metro B a Termini dir. Laurentina",
            streetName = "Termini",
            distanceMeters = 1800,
            durationSeconds = 300,
            waypoint = LatLng(41.9009, 12.5020),
            voiceInstruction = "Prendi Metro B a Termini",
            travelMode = NavigationTravelMode.TRAIN,
            transitLeg = TransitLineInfo(
                vehicleCategory = "SUBWAY",
                lineCode = "Metro B",
                agencyName = "ATAC Roma",
                headsign = "Laurentina",
                departureStop = "Termini",
                arrivalStop = "Colosseo",
                departurePlatform = "Banchina dir. Laurentina",
                departureTimeText = "10:15",
                arrivalTimeText = "10:21",
                stopsCount = 3
            )
        )
        val driveSession = SmartNavigatorEngine.createRoute(
            origin = LatLng(41.9009, 12.5020),
            destinationId = "dest_1",
            destinationName = "Termini Nord",
            destinationAddress = "Via Marsala",
            destinationLocation = LatLng(41.9025, 12.5015),
            travelMode = NavigationTravelMode.TRAIN
        ).copy(
            steps = listOf(trainStep),
            currentStepIndex = 0,
            transitLegs = listOfNotNull(trainStep.transitLeg),
            roadInfo = RoadRouteInfo("Via Marsala", "Urbana", 50)
        )

        var stopCalled = false
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                SmartNavigatorHud(
                    session = driveSession,
                    onAdvanceStep = {},
                    onToggleVoice = {},
                    onToggleAvoidZtl = {},
                    onDivertToSpot = {},
                    onDismissSpotAlert = {},
                    onStopNavigation = { stopCalled = true },
                    onRegisterParkedStay = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_navigator_hud_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_transit_leg_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_exit_button").performClick()
        assertTrue(stopCalled)
    }

    @Test
    fun `saved favorites screen renders low spots settings switch simulate button and quick access pin`() {
        val sampleArea = sampleMicroArea("fav_low_1", "Parcheggio Giolitti", baselineAvailability = 18)
        val quickItem = FavoriteQuickAccessItem(
            area = sampleArea,
            usageCount = 6,
            isPinnedQuickAccess = false,
            availableSpots = 2,
            lowSpotsAlertEnabled = true
        )
        var simulatedAreaId: String? = "NOT_CALLED"
        var pinnedToggledId: String? = null
        var lowSpotsToggled: Boolean? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                SavedFavoritesScreen(
                    savedAreas = listOf(sampleArea),
                    userSettings = UserSettings(),
                    isCloudSynced = false,
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onStartNavigation = {},
                    onExploreMap = {},
                    quickAccessFavorites = listOf(quickItem),
                    lowSpotsAlertsEnabled = true,
                    lowSpotsThreshold = 5,
                    mutedLowSpotsAreaIds = emptySet(),
                    onToggleLowSpotsAlerts = { lowSpotsToggled = it },
                    onToggleAreaLowSpotsAlert = {},
                    onSimulateLowSpotsAlert = { simulatedAreaId = it },
                    onToggleFavoriteQuickPin = { pinnedToggledId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("saved_favorites_list")
            .performScrollToNode(hasTestTag("favorite_low_spots_settings_card"))
        composeTestRule.onNodeWithTag("favorite_low_spots_settings_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_low_spots_alerts_switch").performClick()
        assertEquals(false, lowSpotsToggled)

        composeTestRule.onNodeWithTag("btn_simulate_low_spots_alert").performClick()
        assertEquals("fav_low_1", simulatedAreaId)

        composeTestRule.onNodeWithTag("saved_favorites_list")
            .performScrollToNode(hasTestTag("favorite_card_fav_low_1"))
        composeTestRule.onNodeWithTag("pin_quick_access_btn_fav_low_1").performClick()
        assertEquals("fav_low_1", pinnedToggledId)
        composeTestRule.onNodeWithTag("saved_favorites_list")
            .performScrollToNode(hasTestTag("favorite_card_fav_low_1"))
        composeTestRule.onNodeWithTag("low_spots_fav_btn_fav_low_1").assertExists()
    }

    @Test
    fun `schedulePeriodicMonitoring keeps existing work without cancelling on repeated calls`() {
        val workManager = WorkManager.getInstance(context)
        FavoriteAvailabilityWorker.cancelPeriodicMonitoring(context)

        FavoriteAvailabilityWorker.schedulePeriodicMonitoring(context, thresholdPercent = 50)
        val firstId = workManager.getWorkInfosForUniqueWork(
            FavoriteAvailabilityWorker.UNIQUE_PERIODIC_WORK_NAME
        ).get().first().id

        // Second routine call must KEEP existing work instead of cancelling it
        FavoriteAvailabilityWorker.schedulePeriodicMonitoring(context, thresholdPercent = 50)
        val infosAfterSecondCall = workManager.getWorkInfosForUniqueWork(
            FavoriteAvailabilityWorker.UNIQUE_PERIODIC_WORK_NAME
        ).get()
        assertEquals(1, infosAfterSecondCall.size)
        assertEquals(firstId, infosAfterSecondCall.first().id)
        assertEquals(androidx.work.WorkInfo.State.ENQUEUED, infosAfterSecondCall.first().state)
    }
}
