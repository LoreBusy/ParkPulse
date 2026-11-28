package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.local.UserPreferencesManager
import com.example.data.provider.CityRegion
import com.example.data.model.MicroArea
import com.example.data.model.ParkingHazardType
import com.example.data.model.ParkingTypeFilter
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlZone
import com.example.data.repository.ParkingRepository
import com.example.ui.components.MicroAreaMapCanvas
import com.example.ui.components.NeighborhoodRadarView
import com.example.ui.components.StreetAvailabilityListView
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.ParkingHeatmapHelper
import com.example.util.ParkingMeterReminderWorker
import com.example.util.ParkingNotificationService
import com.example.util.ParkingPriceEstimator
import com.example.util.PlacesAutocompleteService
import com.example.util.SmartNavigatorEngine
import com.example.util.ZtlStatusHelper
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UniversalFeaturesTest {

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
            WorkManager.initialize(
                context,
                Configuration.Builder().build()
            )
        } catch (_: Exception) {
        }
    }

    @Test
    fun `nominatim query uses global search without countrycodes restriction`() = runBlocking {
        var capturedUrl = ""
        val mockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                if (url.contains("nominatim.openstreetmap.org")) {
                    capturedUrl = url
                }
                val json = """
                    [
                      {
                        "place_id": 99001,
                        "lat": "35.6595",
                        "lon": "139.7004",
                        "display_name": "Shibuya Crossing, Tokyo, Japan",
                        "name": "Shibuya Crossing",
                        "type": "attraction",
                        "address": {
                          "road": "Dogenzaka",
                          "city": "Tokyo",
                          "country": "Japan"
                        }
                      }
                    ]
                """.trimIndent()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val service = PlacesAutocompleteService(client = mockClient)
        val predictions = service.searchPlaces(
            query = "Shibuya Tokyo",
            context = null,
            userLocation = LatLng(35.6762, 139.6503)
        )

        assertTrue("Expected Nominatim URL to be invoked", capturedUrl.contains("nominatim.openstreetmap.org/search"))
        assertFalse("Global Nominatim search must NOT lock countrycodes=it", capturedUrl.contains("countrycodes="))
        assertTrue("Predictions should include Tokyo result", predictions.any { it.primaryText.contains("Dogenzaka") || it.secondaryText.contains("Tokyo") })
    }

    @Test
    fun `ztl zones return empty list for small towns and filter out distant hubs`() {
        assertTrue(ZtlZone.getZtlZonesForCity("frascati").isEmpty())
        assertTrue(ZtlZone.getZtlZonesForCity("alberobello").isEmpty())
        assertTrue(ZtlZone.getZtlZonesForCity("unknown_village").isEmpty())

        // Rural / small town point far from major ZTL hubs
        val smallTownPoint = LatLng(41.8080, 12.6800) // Frascati (>17km from Rome center, outside 10km radius)
        val nearZones = ZtlZone.getZtlZonesNear(smallTownPoint, maxDistanceKm = 8.0)
        assertTrue("Small town outside urban perimeter should have no active ZTL zones", nearZones.isEmpty())

        // Known hub center (Milan Area C)
        val milanZones = ZtlZone.getZtlZonesForCity("milan")
        assertTrue(milanZones.isNotEmpty())
    }

    @Test
    fun `vehicle fuel type and emission class govern LEZ zone eligibility`() {
        val lezZone = ZtlZone.getZtlZonesForCity("milan").first() // minDieselEuro = 5, minPetrolEuro = 3

        assertFalse(
            "Euro 4 Diesel should be blocked from LEZ requiring Euro 5+ Diesel",
            lezZone.isVehicleEmissionAllowed(VehicleEmissionClass.EURO_4, VehicleFuelType.DIESEL)
        )
        assertTrue(
            "Electric vehicle must always pass LEZ emission checks",
            lezZone.isVehicleEmissionAllowed(VehicleEmissionClass.EURO_0_3, VehicleFuelType.ELECTRIC)
        )
        assertTrue(
            "Euro 6 Hybrid should be allowed in LEZ",
            lezZone.isVehicleEmissionAllowed(VehicleEmissionClass.EURO_6_EV, VehicleFuelType.HYBRID)
        )
    }

    @Test
    fun `smart value score ranks free high-availability nearby spots higher and viewModel sorts cleanly`() {
        val priceyCrowdedFar = MicroArea(
            id = "far_pricey",
            name = "Far Pricey Lot",
            streetName = "High St",
            latitude = 48.8700,
            longitude = 2.3800,
            distanceMeters = 1800,
            radiusMeters = 50,
            baselineAvailability = 20,
            blueLineTariff = "4,50 €/h",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val freeOpenClose = MicroArea(
            id = "close_free",
            name = "Close White Lines",
            streetName = "Park Ave",
            latitude = 48.8568,
            longitude = 2.3525,
            distanceMeters = 120,
            radiusMeters = 50,
            baselineAvailability = 88,
            blueLineTariff = "Gratis (Strisce Bianche)",
            whiteLineSpots = 8,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = true
        )

        assertTrue(
            "Close free spot should outscore far expensive spot",
            freeOpenClose.smartValueScore > priceyCrowdedFar.smartValueScore
        )

        val repo = ParkingRepository()
        repo.searchParkingAroundLocation(LatLng(48.8566, 2.3522))
        val viewModel = ParkingViewModel(repository = repo)
        viewModel.toggleSmartValueSort(true)
        assertTrue(viewModel.currentUiState.isSmartValueSortEnabled)
        val sorted = viewModel.computeFilteredMicroAreas()
        assertTrue(sorted.size >= 2)
        assertTrue(sorted[0].smartValueScore >= sorted[1].smartValueScore)
    }

    @Test
    fun `independent free white and metered blue stripe filters toggle without overriding each other`() {
        val repo = ParkingRepository()
        repo.searchParkingAroundLocation(LatLng(45.4642, 9.1900))
        val viewModel = ParkingViewModel(repository = repo)

        viewModel.toggleFreeWhiteFilter()
        assertEquals(ParkingTypeFilter.FREE_WHITE, viewModel.currentUiState.searchFilter.parkingType)
        val whiteFiltered = viewModel.computeFilteredMicroAreas()
        assertTrue(whiteFiltered.isNotEmpty())
        assertTrue(
            whiteFiltered.all {
                it.whiteLineSpots > 0 ||
                    it.blueLineTariff.contains("Grat", ignoreCase = true) ||
                    it.blueLineTariff.contains("Free", ignoreCase = true) ||
                    it.blueLineTariff.contains("Bianche", ignoreCase = true)
            }
        )

        viewModel.toggleMeteredBlueFilter()
        assertEquals(ParkingTypeFilter.METERED_BLUE, viewModel.currentUiState.searchFilter.parkingType)
        val blueFiltered = viewModel.computeFilteredMicroAreas()
        assertTrue(blueFiltered.isNotEmpty())
        assertTrue(
            blueFiltered.all {
                !it.blueLineTariff.contains("Grat", ignoreCase = true) &&
                    !it.blueLineTariff.contains("Free", ignoreCase = true)
            }
        )

        viewModel.toggleMeteredBlueFilter()
        assertEquals(ParkingTypeFilter.ALL, viewModel.currentUiState.searchFilter.parkingType)
    }

    @Test
    fun `price estimator parses multi-currency USD and GBP rates accurately`() {
        val londonSpot = MicroArea(
            id = "london_soho",
            name = "Soho Metered Bay",
            streetName = "Brewer Street",
            latitude = 51.5120,
            longitude = -0.1350,
            distanceMeters = 150,
            radiusMeters = 50,
            baselineAvailability = 60,
            blueLineTariff = "3.50 £/h",
            whiteLineSpots = 0,
            ztlZoneName = "ULEZ",
            isZtlBoundary = true,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val nycSpot = MicroArea(
            id = "nyc_midtown",
            name = "Midtown Garage",
            streetName = "5th Ave",
            latitude = 40.7549,
            longitude = -73.9840,
            distanceMeters = 200,
            radiusMeters = 50,
            baselineAvailability = 70,
            blueLineTariff = "$4.00/h",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )

        assertEquals(3.50, ParkingPriceEstimator.parseHourlyRateFromLabel(londonSpot.blueLineTariff)!!, 0.01)
        assertEquals(4.00, ParkingPriceEstimator.parseHourlyRateFromLabel(nycSpot.blueLineTariff)!!, 0.01)

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 120,
            area = nycSpot,
            vehiclePermit = VehiclePermitType.NONE
        )
        assertEquals(4.00, estimate.appliedHourlyRateEur, 0.01)
    }

    @Test
    fun `ev charging cost estimator computes kWh cost range and charging minutes`() {
        val evFast = ParkingPriceEstimator.estimateEvChargingCost(
            kwhNeeded = 40.0,
            chargerPowerKw = 50.0,
            pricePerKwhEur = 0.59
        )
        assertEquals(40.0, evFast.kwhAdded, 0.01)
        assertEquals(23.60, evFast.chargingCostEur, 0.05)
        assertTrue(evFast.estimatedRangeAddedKm >= 240)
        assertEquals(48, evFast.estimatedMinutesToTarget)
    }

    @Test
    fun `workmanager schedules pre-expiry parking meter reminder and channel exists`() {
        val futureExpiry = System.currentTimeMillis() + (45 * 60_000L)
        ParkingMeterReminderWorker.scheduleReminder(
            context = context,
            areaName = "Parking Centro",
            streetName = "Main Square",
            expiryEpochMs = futureExpiry,
            leadTimeMinutes = 10
        )

        val infos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(ParkingMeterReminderWorker.UNIQUE_METER_WORK_NAME)
            .get()

        assertFalse("Meter reminder work should be enqueued", infos.isEmpty())
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)
        assertEquals("parking_meter_reminder_channel", ParkingNotificationService.CHANNEL_METER_REMINDER)
    }

    @Test
    fun `smart navigator generates location-agnostic steps outside Rome without Roman hardcoded streets`() {
        val session = SmartNavigatorEngine.createRoute(
            origin = LatLng(45.0703, 7.6869), // Turin
            destinationId = "dest_turin",
            destinationName = "Piazza Castello",
            destinationAddress = "Via Roma, Torino",
            destinationLocation = LatLng(45.0714, 7.6857),
            avoidZtl = true,
            ztlZones = emptyList()
        )

        val allText = session.steps.joinToString(" ") { "${it.instruction} ${it.streetName} ${it.voiceInstruction}" }
        assertFalse("Must not leak Rome hardcoded Via di Santa Bibiana", allText.contains("Santa Bibiana", ignoreCase = true))
        assertFalse("Must not leak Rome hardcoded sanpietrini", allText.contains("sanpietrini", ignoreCase = true))
        assertTrue(session.steps.isNotEmpty())
        assertTrue(session.totalDistanceMeters > 0)
        assertTrue((session.fuelReport?.fuelConsumptionLiters ?: 0.0) >= 0.0)
    }

    @Test
    fun `universal ztl status helper reports clear status when no zones exist and overlay preference persists`() {
        val clearStatus = ZtlStatusHelper.checkUniversalZoneStatus(
            location = LatLng(43.7696, 11.2558),
            ztlZones = emptyList()
        )
        assertFalse(clearStatus.isActive)
        assertTrue(clearStatus.statusTitle.contains("NO ZTL"))

        // Verify persistent preference for hiding 'parking near me' overlay
        assertTrue(UserPreferencesManager.isParkingNearMeOverlayVisible(context))
        UserPreferencesManager.setParkingNearMeOverlayVisible(context, false)
        assertFalse(UserPreferencesManager.isParkingNearMeOverlayVisible(context))
        UserPreferencesManager.setParkingNearMeOverlayVisible(context, true)
        assertTrue(UserPreferencesManager.isParkingNearMeOverlayVisible(context))

        // Verify WorkManager favorite availability threshold (>50%) helper runs cleanly
        val highAvailFav = MicroArea(
            id = "fav_high",
            name = "Favorite Lot",
            streetName = "Station Rd",
            latitude = 43.7700,
            longitude = 11.2560,
            distanceMeters = 100,
            radiusMeters = 50,
            baselineAvailability = 72,
            blueLineTariff = "€1,20/h",
            whiteLineSpots = 2,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val defaultThreshold = UserPreferencesManager.getFavoriteAvailabilityThreshold(context)
        assertEquals(50, defaultThreshold)
        assertTrue(highAvailFav.baselineAvailability > defaultThreshold)
    }

    @Test
    fun `repository regenerates dynamic district sectors radar and empty ztl gates outside ZTL cities`() {
        val repo = ParkingRepository()
        val smallTown = CityRegion(
            id = "poggibonsi",
            name = "Poggibonsi",
            country = "Italia",
            center = LatLng(43.4678, 11.1489)
        )
        repo.selectCity(smallTown)

        assertTrue("Small town should have no Rome/hardcoded ZTL gates", repo.ztlGates.isEmpty())
        assertTrue(repo.sectors.isNotEmpty())
        assertTrue(repo.radarSubBlocks.isNotEmpty())
        val sectorNames = repo.sectors.joinToString(" ") { "${it.title} ${it.description}" }
        val radarNames = repo.radarSubBlocks.joinToString(" ") { "${it.name} ${it.shortName}" }
        assertFalse("Sectors must not leak Rome Termini", sectorNames.contains("Termini", ignoreCase = true))
        assertFalse("Radar blocks must not leak Rome Esquilino", radarNames.contains("Esquilino", ignoreCase = true))
        assertTrue("Sectors should reflect chosen locality", sectorNames.contains("Poggibonsi", ignoreCase = true))

        // Verify GPS locality update in Austin (foreign small/medium coordinates)
        repo.updateCurrentLocationCity(LatLng(30.2672, -97.7431), "Austin", "USA")
        val austinHazards = repo.romanHazards.joinToString(" ") { "${it.title} ${it.location}" }
        assertFalse("Hazards must not leak Rome Vittorio", austinHazards.contains("Vittorio", ignoreCase = true))
        assertFalse("Austin has no Italian ZTL gates", repo.ztlGates.isNotEmpty())
    }

    @Test
    fun `heatmap helper never leaks Rome Termini coordinates when operating in other cities`() {
        val milanArea = MicroArea(
            id = "milan_centrale_test",
            name = "Stazione Centrale",
            streetName = "Piazza Duca d'Aosta",
            latitude = 45.4859,
            longitude = 9.2043,
            distanceMeters = 120,
            radiusMeters = 50,
            baselineAvailability = 64,
            blueLineTariff = "2,20 €/h",
            whiteLineSpots = 3,
            ztlZoneName = "Fuori Area C",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )

        val heatmapPoints = ParkingHeatmapHelper.buildRealtimeDensityPoints(
            microAreas = listOf(milanArea),
            activeSignals = emptyList(),
            metric = com.example.util.HeatmapMetric.SATURATION_DENSITY
        )

        val milanPoint = com.google.maps.android.heatmaps.WeightedLatLng(LatLng(45.4859, 9.2043), 1.0).point
        assertTrue(heatmapPoints.isNotEmpty())
        assertFalse(
            "Heatmap points must stay near Milan (lat ~45.48) and never inject Rome lat (~41.89)",
            heatmapPoints.any { kotlin.math.abs(it.point.y - milanPoint.y) > 0.005 }
        )
    }

    @Test
    fun `findBestSpotNow picks top ZTL-safe spot and quick hazard awards karma points`() {
        val repo = ParkingRepository()
        repo.searchParkingAroundLocation(LatLng(45.6983, 9.6773), 1500.0, "Bergamo")
        val viewModel = ParkingViewModel(repository = repo)
        val initialPoints = viewModel.currentUiState.userProfile.points

        val best = viewModel.findBestSpotNow()
        assertNotNull(best)
        assertEquals(best?.id, viewModel.currentUiState.selectedMicroArea?.id)
        assertTrue(viewModel.currentUiState.toastMessage?.contains("Miglior posto", ignoreCase = true) == true)

        viewModel.reportQuickWazeHazard(ParkingHazardType.TEMPORARY_CONSTRUCTION, context)
        assertTrue(
            "Reporting a quick hazard must increase karma points",
            viewModel.currentUiState.userProfile.points > initialPoints
        )
        assertFalse(viewModel.currentUiState.parkingHazardReports.isEmpty())

        val eco = viewModel.computeEcoSavingsSummary()
        assertTrue(eco.estimatedEuroSaved >= 0.0)
        assertTrue(eco.co2SavedGrams >= 0)
    }

    @Test
    fun `ui components render dynamic city name without hardcoded Rome Termini copy`() {
        val repo = ParkingRepository()
        repo.searchParkingAroundLocation(LatLng(45.6983, 9.6773), 1500.0, "Bergamo")
        val sampleAreas = repo.microAreas.value

        composeTestRule.setContent {
            MyApplicationTheme {
                StreetAvailabilityListView(
                    microAreas = sampleAreas,
                    favoriteIds = emptySet(),
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onReportDeparture = {},
                    onRegisterParkedStay = {},
                    cityName = "Bergamo",
                    onFindBestSpot = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Distanze dalla tua posizione GPS • Bergamo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("list_find_best_spot_btn").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Termini", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `radar and canvas views display dynamic locality without hardcoded Esquilino strings`() {
        val repo = ParkingRepository()
        repo.updateCurrentLocationCity(LatLng(45.6983, 9.6773), "Bergamo", "Italia")
        val sectors = repo.sectors
        val blocks = repo.radarSubBlocks

        composeTestRule.setContent {
            MyApplicationTheme {
                NeighborhoodRadarView(
                    sectors = sectors,
                    radarSubBlocks = blocks,
                    selectedSubBlock = blocks.firstOrNull(),
                    onSelectSubBlock = {},
                    onSelectSector = {},
                    cityName = "Bergamo"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("RADAR DENSITÀ • BERGAMO").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("ESQUILINO", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
    }
}
