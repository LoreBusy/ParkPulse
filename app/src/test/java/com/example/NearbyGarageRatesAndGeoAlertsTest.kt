package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.local.entity.FavoriteParkingAreaEntity
import com.example.data.model.GarageRateSortOption
import com.example.data.model.MicroArea
import com.example.data.model.NearbyGarageRate
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.provider.GlobalCityProvider
import com.example.data.repository.ParkingRepository
import com.example.ui.components.NearbyGarageComparisonOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.NearbyGarageRatesService
import com.example.util.ParkingNotificationService
import com.example.util.TerminiTrafficCongestionOverlayHelper
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class NearbyGarageRatesAndGeoAlertsTest {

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
        try {
            WorkManager.initialize(context, Configuration.Builder().build())
        } catch (_: Exception) {
        }
        val appShadow = Shadows.shadowOf(context as android.app.Application)
        appShadow.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        appShadow.grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        FavoriteAvailabilityWorker.clearLatestNearbyFavoriteReavailableAlert()
    }

    @Test
    fun `nearby garage rates service parses Overpass OSM JSON computes comparison savings and sorts correctly`() {
        val service = NearbyGarageRatesService()
        val center = LatLng(41.9002, 12.5020)

        val osmJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 41.9008,
                  "lon": 12.5025,
                  "tags": {
                    "name": "Garage Esquilino Central",
                    "amenity": "parking",
                    "parking": "underground",
                    "addr:street": "Via Gioberti",
                    "addr:housenumber": "14",
                    "charge": "2.20 EUR/hour",
                    "capacity": "60",
                    "opening_hours": "24/7",
                    "motor_vehicle:charging": "yes"
                  }
                },
                {
                  "type": "way",
                  "id": 1002,
                  "center": { "lat": 41.8980, "lon": 12.5050 },
                  "tags": {
                    "name": "Termini Multipiano Express",
                    "amenity": "parking",
                    "parking": "multi-storey",
                    "addr:street": "Via Giolitti",
                    "fee:hourly": "€3.50/h",
                    "capacity": "120"
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = service.parseOverpassGarageJson(osmJson, center, "€")
        assertEquals(2, parsed.size)
        assertEquals("Garage Esquilino Central", parsed.first().name)
        assertEquals(2.20, parsed.first().hourlyRateEur, 0.01)
        assertTrue(parsed.first().isCovered)
        assertTrue(parsed.first().evChargingAvailable)
        assertTrue(parsed.first().isLiveFetched)

        val summary = NearbyGarageRatesService.computeComparisonSummary(parsed)
        assertEquals("Garage Esquilino Central", summary.cheapestGarage?.name)
        assertEquals("Termini Multipiano Express", summary.priciestGarage?.name)
        assertEquals(1.30, summary.maxHourlySavings, 0.01)

        val byClosest = NearbyGarageRatesService.sortGarages(parsed, GarageRateSortOption.CLOSEST)
        assertEquals("Garage Esquilino Central", byClosest.first().name)

        val byMostSpots = NearbyGarageRatesService.sortGarages(parsed, GarageRateSortOption.MOST_AVAILABLE)
        assertEquals("Termini Multipiano Express", byMostSpots.first().name)
    }

    @Test
    fun `map UI displays NearbyGarageComparisonOverlay with cheapest highlight sort chips and side-by-side matrix`() {
        var selectedSort = GarageRateSortOption.CHEAPEST
        var navigatedId: String? = null
        val garages = listOf(
            NearbyGarageRate(
                id = "g1",
                name = "Park Manzoni Eco",
                address = "Viale Manzoni 48",
                latitude = 41.892,
                longitude = 12.506,
                hourlyRateEur = 1.50,
                dailyMaxEur = 12.0,
                distanceMeters = 480,
                availableSpotsEstimate = 32,
                evChargingAvailable = true
            ),
            NearbyGarageRate(
                id = "g2",
                name = "Termini Silos Park",
                address = "Via Marsala 53",
                latitude = 41.902,
                longitude = 12.503,
                hourlyRateEur = 3.00,
                dailyMaxEur = 24.0,
                distanceMeters = 140,
                availableSpotsEstimate = 18
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                NearbyGarageComparisonOverlay(
                    garages = garages,
                    sortOption = selectedSort,
                    selectedCompareIds = setOf("g1", "g2"),
                    isLoading = false,
                    onChangeSort = { selectedSort = it },
                    onToggleCompare = {},
                    onRefresh = {},
                    onNavigateToGarage = { navigatedId = it.id },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nearby_garage_comparison_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("garage_side_by_side_matrix").assertIsDisplayed()
        composeTestRule.onNodeWithText("PIÙ ECONOMICO", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Confronto Diretto: Park Manzoni Eco", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("chip_garage_sort_closest").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(GarageRateSortOption.CLOSEST, selectedSort)

        composeTestRule.onNodeWithTag("btn_navigate_garage_g1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("g1", navigatedId)
    }

    @Test
    fun `real-time GPS local notification triggers only when nearby favorite transitions from unavailable to available again`(): Unit = runBlocking {
        val repository = ParkingRepository()
        val rome = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        repository.selectCity(rome)

        val userGps = LatLng(41.9002, 12.5020)
        UserPreferencesManager.setLastKnownUserLocation(context, userGps.latitude, userGps.longitude)
        UserPreferencesManager.setNearbyFavoriteReavailableAlertsEnabled(context, true)
        UserPreferencesManager.setNearbyFavoriteRadiusMeters(context, 1500)

        // Nearby favorite area (120m from GPS) starts FULL / unavailable
        val nearbyArea = MicroArea(
            id = "near_fav_test",
            name = "Garage Giolitti Vicino",
            streetName = "Via Giolitti 20",
            latitude = 41.9009,
            longitude = 12.5028,
            distanceMeters = 110,
            radiusMeters = 50,
            baselineAvailability = 10,
            blueLineTariff = "1,50 €/h",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lun 00-06",
            normX = 0.5f,
            normY = 0.5f
        )
        // Far favorite (> 6 km away) should NOT trigger nearby GPS alert even if it recovers
        val farArea = nearbyArea.copy(
            id = "far_fav_test",
            name = "Parcheggio Lontano EUR",
            streetName = "Viale Europa",
            latitude = 41.8320,
            longitude = 12.4670,
            baselineAvailability = 10
        )

        val db = ParkingDatabase.getInstance(context)
        db.favoriteParkingAreaDao().clearAll()
        db.favoriteParkingAreaDao().insertFavorite(FavoriteParkingAreaEntity.fromMicroArea(nearbyArea, availableSpotsCount = 0))
        db.favoriteParkingAreaDao().insertFavorite(FavoriteParkingAreaEntity.fromMicroArea(farArea, availableSpotsCount = 0))

        repository.toggleFavorite(nearbyArea.id)
        repository.toggleFavorite(farArea.id)
        UserPreferencesManager.setWasFavoriteUnavailable(context, nearbyArea.id, false)
        UserPreferencesManager.setWasFavoriteUnavailable(context, farArea.id, false)

        // Inject custom areas into repository flow via updateParkingOccupancyStatus = FULL
        val areasField = ParkingRepository::class.java.getDeclaredField("_microAreas")
        areasField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val mutableAreas = areasField.get(repository) as kotlinx.coroutines.flow.MutableStateFlow<List<MicroArea>>
        mutableAreas.value = listOf(nearbyArea, farArea)

        // Step 1: Mark both FULL -> records unavailable state, no re-available alert yet
        repository.updateParkingOccupancyStatus(nearbyArea.id, ParkingOccupancyStatus.FULL, context)
        repository.updateParkingOccupancyStatus(farArea.id, ParkingOccupancyStatus.FULL, context)
        val firstEval = repository.evaluateNearbyFavoriteReavailableNow(userGps, context, radiusMeters = 1500)
        assertTrue(firstEval.isEmpty())

        // Step 2: Update both to FREE -> ONLY nearbyArea triggers real-time GPS local notification!
        repository.updateParkingOccupancyStatus(farArea.id, ParkingOccupancyStatus.FREE, context)
        repository.updateParkingOccupancyStatus(nearbyArea.id, ParkingOccupancyStatus.FREE, context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifications = Shadows.shadowOf(nm).allNotifications
        assertTrue(
            "Expected local notification on CHANNEL_NEARBY_FAVORITE_REAVAILABLE",
            notifications.any { n ->
                n.channelId == ParkingNotificationService.CHANNEL_NEARBY_FAVORITE_REAVAILABLE &&
                    n.extras.getString("android.title").orEmpty().contains("Garage Giolitti Vicino")
            }
        )
        assertFalse(
            "Distant favorite outside GPS radius must not fire nearby alert",
            notifications.any { n ->
                n.channelId == ParkingNotificationService.CHANNEL_NEARBY_FAVORITE_REAVAILABLE &&
                    n.extras.getString("android.title").orEmpty().contains("Parcheggio Lontano EUR")
            }
        )
        db.favoriteParkingAreaDao().clearAll()
    }

    @Test
    fun `traffic congestion overlay dynamically adapts to real-time geolocation position and updates during navigation`() {
        val viewModel = ParkingViewModel()
        val milanoGps = LatLng(45.4642, 9.1900) // Outside Rome Termini

        viewModel.updateLocationPermission(true, milanoGps, context)
        val gpsOverlay = viewModel.currentUiState.terminiTrafficOverlay
        assertTrue(gpsOverlay.isRealTimeGpsAnchored)
        assertEquals(milanoGps.latitude, gpsOverlay.centerLocation.latitude, 0.01)
        assertFalse(gpsOverlay.corridors.any { it.id == "corr_giolitti" })
        assertTrue(gpsOverlay.corridors.isNotEmpty())
        assertTrue(gpsOverlay.zonePolygonPoints.size == 6)

        val seqBeforeNav = gpsOverlay.updateSequence
        viewModel.startNavigation(
            destinationId = "milano_duomo_park",
            destinationName = "Autosilo Diaz",
            destinationAddress = "Piazza Armando Diaz",
            destinationLocation = LatLng(45.4622, 9.1885),
            bypassZtlWarning = true
        )

        val navOverlay = viewModel.currentUiState.terminiTrafficOverlay
        assertTrue(navOverlay.isNavigationTrackingActive)
        assertTrue(navOverlay.updateSequence > seqBeforeNav)
        assertTrue(navOverlay.weightedHeatmapPoints.isNotEmpty())
        assertNotNull(TerminiTrafficCongestionOverlayHelper.createTerminiHeatmapProvider(navOverlay))

        val seqStep1 = navOverlay.updateSequence
        viewModel.advanceNavigationStep()
        assertTrue(viewModel.currentUiState.terminiTrafficOverlay.updateSequence > seqStep1)
    }
}
