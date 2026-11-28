package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.model.ActiveNavigationSession
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.DistrictSector
import com.example.data.model.GarageRateSortOption
import com.example.data.model.ManeuverType
import com.example.data.model.MicroArea
import com.example.data.model.NavigationStep
import com.example.data.model.NearbyGarageRate
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.PlacePrediction
import com.example.data.model.PublicPoiCategory
import com.example.data.model.PublicPoiItem
import com.example.data.model.RadarSubBlockDensity
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.provider.GlobalCityProvider
import com.example.ui.components.CircularRadarDensityView
import com.example.ui.components.GoogleMapsStylePatchPanel
import com.example.ui.components.M3LiveAvailabilityDashboardCard
import com.example.ui.components.NearbyGarageComparisonOverlay
import com.example.ui.components.NeighborhoodRadarView
import com.example.ui.components.SmartNavigatorHud
import com.example.ui.components.StreetAvailabilityListView
import com.example.ui.screens.UserProfileReportScreen
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NightParkingMapTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.GlobalZtlStatusIndicator
import com.example.util.PlacesAutocompleteService
import com.example.util.SpotAvailabilityAnimationHelper
import com.example.util.TerminiTrafficCongestionOverlayHelper
import com.example.util.ZtlStatusHelper
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
class BugFixAndUiPolishVerificationTest {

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
    }

    private fun sampleArea(
        id: String = "area_fix_1",
        name: String = "Via Cavour Fix",
        baselineAvailability: Int = 55
    ) = MicroArea(
        id = id,
        name = name,
        streetName = "Via Cavour 88",
        latitude = 41.8975,
        longitude = 12.4980,
        distanceMeters = 180,
        radiusMeters = 60,
        baselineAvailability = baselineAvailability,
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 5,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.5f,
        normY = 0.5f
    )

    @Test
    fun `computeEffectiveFreeSpots respects FREE MODERATE and FULL crowdSourcedReports`() {
        val area = sampleArea(baselineAvailability = 50)
        val baselineSpots = SpotAvailabilityAnimationHelper.computeEffectiveFreeSpots(
            area = area,
            activeSignals = emptyList(),
            crowdSourcedReports = emptyMap()
        )
        assertTrue(baselineSpots > 0)

        val freeSpots = SpotAvailabilityAnimationHelper.computeEffectiveFreeSpots(
            area = area,
            activeSignals = emptyList(),
            crowdSourcedReports = mapOf(
                area.id to CrowdSourcedVacancyReport(
                    areaId = area.id,
                    areaName = area.name,
                    status = ParkingOccupancyStatus.FREE,
                    reportedAvailabilityPercent = 95,
                    reportCount = 3,
                    fullReportCount = 0
                )
            )
        )
        assertTrue("FREE crowd report should raise spots ($freeSpots vs $baselineSpots)", freeSpots >= baselineSpots)

        val moderateSpots = SpotAvailabilityAnimationHelper.computeEffectiveFreeSpots(
            area = area,
            activeSignals = emptyList(),
            crowdSourcedReports = mapOf(
                area.id to CrowdSourcedVacancyReport(
                    areaId = area.id,
                    areaName = area.name,
                    status = ParkingOccupancyStatus.MODERATE,
                    reportedAvailabilityPercent = 20,
                    reportCount = 2,
                    fullReportCount = 0
                )
            )
        )
        assertTrue("MODERATE crowd report should lower spots ($moderateSpots vs $baselineSpots)", moderateSpots <= baselineSpots)

        val fullSpots = SpotAvailabilityAnimationHelper.computeEffectiveFreeSpots(
            area = area,
            activeSignals = emptyList(),
            crowdSourcedReports = mapOf(
                area.id to CrowdSourcedVacancyReport(
                    areaId = area.id,
                    areaName = area.name,
                    status = ParkingOccupancyStatus.FULL,
                    reportedAvailabilityPercent = 0,
                    reportCount = 1,
                    fullReportCount = 1
                )
            )
        )
        assertEquals(0, fullSpots)
    }

    @Test
    fun `selectCity clears stale selections and refreshes cameras POIs and traffic overlay`() {
        val viewModel = ParkingViewModel()
        val romePoi = PublicPoiItem(
            id = "poi_rome_1",
            name = "Stazione Termini Test",
            category = PublicPoiCategory.TRANSIT_HUBS,
            subCategoryLabel = "Stazione",
            address = "Piazza dei Cinquecento",
            latitude = 41.9009,
            longitude = 12.5020
        )
        viewModel.selectPublicPoi(romePoi)
        viewModel.inspectMapCoordinate(LatLng(41.9009, 12.5020), context)
        assertNotNull(viewModel.currentUiState.selectedPublicPoi)
        assertNotNull(viewModel.currentUiState.inspectedMapPoint)

        val milanCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "milan" }
        val prevSeq = viewModel.currentUiState.terminiTrafficOverlay.updateSequence

        viewModel.selectCity(milanCity)

        val state = viewModel.currentUiState
        assertEquals("milan", state.selectedCity.id)
        assertNull(state.selectedDestination)
        assertNull(state.selectedPublicPoi)
        assertNull(state.inspectedMapPoint)
        assertNull(state.selectedMicroArea)
        assertTrue(state.publicPois.isNotEmpty())
        assertTrue(state.speedCameras.isNotEmpty())
        assertTrue(state.terminiTrafficOverlay.updateSequence > prevSeq)
    }

    @Test
    fun `selectSector updates selectedSubBlock and sets non-empty toastMessage`() {
        val viewModel = ParkingViewModel()
        val sector = DistrictSector(
            key = "esquilino",
            title = "Esquilino Centrale",
            description = "Area intorno a Piazza Vittorio",
            availabilityPercent = 64,
            availableSpotsEstimate = 22,
            microAreaCount = 4,
            ztlRiskLevel = "Moderata"
        )

        viewModel.selectSector(sector)

        val state = viewModel.currentUiState
        assertNotNull(state.selectedSubBlock)
        assertNotNull(state.toastMessage)
        assertTrue(state.toastMessage!!.contains("Esquilino Centrale"))
    }

    @Test
    fun `refreshHomeWidgetNow preserves nextHourAiWidgetForecast on widgetSnapshot`() {
        val viewModel = ParkingViewModel()
        viewModel.refreshNextHourAiWidgetForecast()
        val forecast = viewModel.currentUiState.nextHourAiWidgetForecast
        assertNotNull(forecast)

        viewModel.refreshHomeWidgetNow(context)

        val snapshot = viewModel.currentUiState.widgetSnapshot
        assertNotNull(snapshot.aiNextHourAvailabilityPercent)
        assertEquals(forecast!!.predictedAvailabilityPercent, snapshot.aiNextHourAvailabilityPercent)
        assertTrue(snapshot.aiNextHourSummary.isNotBlank())
    }

    @Test
    fun `computeTerminiEsquilinoCongestion safely handles null userLocation and active navigation`() {
        val overlay = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(
            userLocation = null,
            activeNavigation = null,
            updateSequence = 7,
            cityLabel = "Roma"
        )
        assertEquals("Termini–Esquilino", overlay.areaTitle)
        assertEquals(TerminiTrafficCongestionOverlayHelper.TERMINI_CENTER, overlay.centerLocation)
        assertTrue(overlay.corridors.isNotEmpty())
        assertEquals(7, overlay.updateSequence)
    }

    @Test
    fun `light mode StreetAvailabilityListView renders cleanly`() {
        val area = sampleArea()
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    StreetAvailabilityListView(
                        microAreas = listOf(area),
                        favoriteIds = emptySet(),
                        onSelectArea = {},
                        onToggleFavorite = {},
                        onReportDeparture = {},
                        onRegisterParkedStay = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("street_availability_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("area_card_${area.id}").assertIsDisplayed()
    }

    @Test
    fun `light mode NeighborhoodRadarView renders cleanly`() {
        val sector = DistrictSector(
            key = "termini",
            title = "Termini Sud",
            description = "Settore stazione",
            availabilityPercent = 58,
            availableSpotsEstimate = 18,
            microAreaCount = 3,
            ztlRiskLevel = "Bassa"
        )
        val subBlock = RadarSubBlockDensity(
            id = "sb_termini_1",
            name = "Via Giolitti Nord",
            shortName = "Giolitti N",
            description = "Sosta blu lungo binario",
            congestionPercent = 42,
            estimatedSearchTimeMinutes = 4,
            availableSpotsEstimate = 14,
            normX = 0.45f,
            normY = 0.40f,
            latitude = 41.8995,
            longitude = 12.5015,
            ztlStatusNote = "Fuori ZTL",
            recommendation = "Consigliata ora"
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    NeighborhoodRadarView(
                        sectors = listOf(sector),
                        radarSubBlocks = listOf(subBlock),
                        selectedSubBlock = subBlock,
                        onSelectSubBlock = {},
                        onSelectSector = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("radar_density_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("radar_density_header_card").assertIsDisplayed()
    }

    @Test
    fun `light mode NearbyGarageComparisonOverlay renders cleanly`() {
        val garage = NearbyGarageRate(
            id = "garage_light_1",
            name = "Garage Esquilino Test",
            address = "Via Turati 30",
            latitude = 41.8980,
            longitude = 12.5020,
            hourlyRateEur = 2.50,
            dailyMaxEur = 18.00,
            availableSpotsEstimate = 19,
            distanceMeters = 140
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    NearbyGarageComparisonOverlay(
                        garages = listOf(garage),
                        sortOption = GarageRateSortOption.CHEAPEST,
                        selectedCompareIds = emptySet(),
                        isLoading = false,
                        onChangeSort = {},
                        onToggleCompare = {},
                        onRefresh = {},
                        onNavigateToGarage = {},
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nearby_garage_comparison_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("garage_rate_card_${garage.id}").assertIsDisplayed()
    }

    @Test
    fun `light mode CircularRadarDensityView renders cleanly`() {
        val area = sampleArea()
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    CircularRadarDensityView(
                        userLocation = LatLng(41.8975, 12.4980),
                        microAreas = listOf(area),
                        activeSignals = emptyList(),
                        onSelectArea = {},
                        onStartNavigation = {},
                        onOpenMlTrends = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("circular_radar_density_view").assertIsDisplayed()
    }

    @Test
    fun `light mode UserProfileReportScreen renders cleanly across tabs`() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    UserProfileReportScreen(
                        userProfile = UserProfile(username = "Test Pilota", points = 120),
                        currentUser = null,
                        isGuestMode = true,
                        savedCarLocation = null,
                        activities = emptyList(),
                        userReports = emptyList(),
                        roadClosureFeed = null,
                        isRefreshingRoadClosures = false,
                        userSettings = UserSettings(),
                        selectedFilter = null,
                        selectedReportCategory = null,
                        onSelectFilter = {},
                        onSelectReportCategory = {},
                        onRefreshUserReports = {},
                        onCancelUserReport = {},
                        onDeleteUserReport = {},
                        onRefreshRoadClosures = {},
                        onOpenZtlHazardDialog = {},
                        onOpenDepartureModal = {},
                        onOpenRegisterStay = {},
                        onOpenSavedCar = {},
                        onOpenVehiclePermitDialog = {},
                        onOpenSettings = {},
                        onOpenLeaderboard = {},
                        onLoginClick = {},
                        onLogoutClick = {},
                        onUpdateLanguage = {},
                        onUpdateThemeMode = {},
                        onToggleZtlAlerts = {},
                        onToggleStreetCleaningAlerts = {},
                        onToggleSmartDepartureReminder = {},
                        onNavigateToSpot = {},
                        onNavigateToReport = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("user_profile_report_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("tab_user_preferences"))
        composeTestRule.onNodeWithTag("tab_user_preferences").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("btn_manage_vehicle_permits"))
        composeTestRule.onNodeWithTag("btn_manage_vehicle_permits").assertIsDisplayed()
    }

    @Test
    fun `placesAutocompleteService expands street abbreviations and suggests partial queries`() {
        val service = PlacesAutocompleteService()

        val tokens = PlacesAutocompleteService.expandQueryTokens("p.zza vit")
        assertTrue(tokens.contains("piazza"))
        assertTrue(tokens.contains("vit"))

        val partialMatches = service.suggestPartialQueries(
            partialQuery = "p.zza vit",
            userLocation = LatLng(41.8992, 12.5028)
        )
        assertTrue(partialMatches.isNotEmpty())
        assertTrue(partialMatches.any { it.displayLabel.contains("Piazza Vittorio", ignoreCase = true) })

        val typoMatches = service.suggestPartialQueries(
            partialQuery = "cavur",
            userLocation = LatLng(41.8992, 12.5028)
        )
        assertTrue(typoMatches.any { it.displayLabel.contains("Cavour", ignoreCase = true) })

        val recentTemplates = service.suggestPartialQueries(
            partialQuery = "",
            userLocation = LatLng(41.8992, 12.5028),
            recentQueries = listOf("Via Nazionale")
        )
        assertEquals("Via Nazionale", recentTemplates.first().queryToInsert)
        assertTrue(recentTemplates.first().displayLabel.contains("Via Nazionale"))
        assertTrue(recentTemplates.first().isRecent)
    }

    @Test
    fun `disambiguateAndRankPredictions distinguishes homonymous streets across zones by proximity`() {
        val raw = listOf(
            PlacePrediction("roma_torino", "Via Roma", "Centro Storico, Torino", 45.0677, 7.6828, zoneLabel = "Centro • Torino"),
            PlacePrediction("roma_firenze", "Via Roma", "Duomo, Firenze", 43.7717, 11.2542, zoneLabel = "Duomo • Firenze"),
            PlacePrediction("roma_frascati", "Via Roma", "Centro, Frascati, Lazio", 41.8074, 12.6812, zoneLabel = "Centro • Frascati")
        )

        val romeCenter = LatLng(41.8992, 12.5028)
        val ranked = PlacesAutocompleteService.disambiguateAndRankPredictions(
            candidates = raw,
            query = "Via Roma",
            userLocation = romeCenter
        )

        assertEquals(3, ranked.size)
        assertTrue(ranked.all { it.isAmbiguousDuplicate })
        assertTrue(ranked.all { it.resolvedZoneLabel.isNotBlank() })
        assertTrue(ranked.all { it.distanceKm != null })
        assertEquals("roma_frascati", ranked.first().placeId)
    }

    @Test
    fun `viewModel updates partialQuerySuggestions synchronously and applies suggestion`() {
        val viewModel = ParkingViewModel()
        viewModel.setSearchQuery("v.le trast")

        val suggestions = viewModel.currentUiState.partialQuerySuggestions
        assertTrue(suggestions.isNotEmpty())
        val firstMatch = suggestions.first()
        viewModel.applyPartialQuerySuggestion(firstMatch, context)

        assertNotNull(viewModel.currentUiState.selectedDestination)
        assertTrue(viewModel.currentUiState.searchQuery.isNotBlank())
    }

    @Test
    fun `material 3 dashboard card and search panel partial chips render cleanly in light mode`() {
        val areaHigh = sampleArea(id = "m3_high", name = "Piazza Vittorio", baselineAvailability = 82)
        val areaLow = sampleArea(id = "m3_low", name = "Via Marsala", baselineAvailability = 18)
        val partialSuggestion = PlacesAutocompleteService.PartialQuerySuggestion(
            id = "sug_cavour",
            displayLabel = "Via Cavour",
            queryToInsert = "Via Cavour",
            zoneHint = "Rione Monti • Roma"
        )
        val ambiguousPrediction = PlacePrediction(
            placeId = "amb_1",
            primaryText = "Via Roma",
            secondaryText = "Centro, Frascati, Lazio",
            latitude = 41.8074,
            longitude = 12.6812,
            zoneLabel = "Centro • Frascati",
            isAmbiguousDuplicate = true,
            distanceKm = 18.4
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    androidx.compose.foundation.layout.Column(
                        modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                    ) {
                        GoogleMapsStylePatchPanel(
                            searchQuery = "via",
                            onSearchQueryChange = {},
                            predictions = listOf(ambiguousPrediction),
                            isSearching = false,
                            selectedCategory = ParkingTypeCategory.ALL,
                            onSelectCategory = {},
                            onSelectPrediction = {},
                            onUseCurrentLocation = {},
                            userProfile = UserProfile(username = "Driver M3"),
                            onOpenProfile = {},
                            onOpenAiCameraSheet = {},
                            onOpenGeminiChat = {},
                            aiCameraScanResult = null,
                            isAiCameraScanning = false,
                            partialSuggestions = listOf(partialSuggestion),
                            onApplyPartialSuggestion = {}
                        )
                        M3LiveAvailabilityDashboardCard(
                            microAreas = listOf(areaHigh, areaLow),
                            activeSignals = emptyList()
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partial_query_suggestions_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partial_suggestion_chip_sug_cavour").assertIsDisplayed()
        composeTestRule.onNodeWithTag("places_predictions_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ambiguous_zone_badge_amb_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("m3_live_availability_dashboard").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("m3_dashboard_free_spots_label", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("m3_dashboard_zones_summary", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `material 3 dashboard card ztl indicator and day map contrast palette work in dark and light modes`() {
        val dayPalette = NightParkingMapTheme.palette(isNight = false)
        val nightPalette = NightParkingMapTheme.palette(isNight = true)
        assertTrue(NightParkingMapTheme.DAY_MAP_STYLE_JSON.contains("road.arterial"))
        assertNotEquals(dayPalette.availHighStroke, nightPalette.availHighStroke)
        assertNotEquals(dayPalette.drivingRouteColor, nightPalette.drivingRouteColor)
        assertNotEquals(dayPalette.availOuterRingHalo, nightPalette.availOuterRingHalo)

        val area = sampleArea(id = "m3_dark", name = "Termini Nord", baselineAvailability = 74)
        val ztlStatus = ZtlStatusHelper.checkUniversalZoneStatus(null, emptyList())

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                CompositionLocalProvider(LocalNightModeActive provides true) {
                    androidx.compose.foundation.layout.Column {
                        GlobalZtlStatusIndicator(
                            status = ztlStatus,
                            hasNearbyZtl = false,
                            onClick = {}
                        )
                        M3LiveAvailabilityDashboardCard(
                            microAreas = listOf(area),
                            activeSignals = emptyList()
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ztl_realtime_status_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("m3_live_availability_dashboard").assertIsDisplayed()
    }

    @Test
    fun `smartNavigatorHud shows route progress bar and clean 3 button bottom bar without external maps button`() {
        var advanceClicks = 0
        var stopClicks = 0
        val session = ActiveNavigationSession(
            destinationId = "dest_clean",
            destinationName = "Piazza Cavour",
            destinationAddress = "Via Crescenzio",
            destinationLocation = LatLng(41.9045, 12.4697),
            totalDistanceMeters = 1000,
            initialDurationSeconds = 180,
            routePolyline = listOf(LatLng(41.9000, 12.4700), LatLng(41.9045, 12.4697)),
            steps = listOf(
                NavigationStep(0, ManeuverType.CONTINUE_STRAIGHT, "Prosegui dritto", "Via Crescenzio", 500, 90, LatLng(41.9020, 12.4700), "Prosegui")
            ),
            remainingDistanceMeters = 600,
            remainingDurationSeconds = 110,
            currentSpeedKmh = 42,
            currentVehicleLocation = LatLng(41.9015, 12.4700)
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    SmartNavigatorHud(
                        session = session,
                        onAdvanceStep = { advanceClicks++ },
                        onToggleVoice = {},
                        onToggleAvoidZtl = {},
                        onDivertToSpot = {},
                        onDismissSpotAlert = {},
                        onStopNavigation = { stopClicks++ },
                        onRegisterParkedStay = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_route_progress_bar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_bottom_advance_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("nav_bottom_stop_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("nav_bottom_waze_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_bottom_external_maps_btn").assertDoesNotExist()
        assertEquals(1, advanceClicks)
        assertEquals(1, stopClicks)
    }

    @Test
    fun `streetAvailabilityListView uses in app navigation callback directly in light mode`() {
        val area = sampleArea(id = "inapp_list_1", name = "Via Nazionale", baselineAvailability = 71)
        val navigatedAreas = mutableListOf<String>()

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNightModeActive provides false) {
                    StreetAvailabilityListView(
                        microAreas = listOf(area),
                        favoriteIds = emptySet(),
                        onSelectArea = {},
                        onToggleFavorite = {},
                        onReportDeparture = {},
                        onRegisterParkedStay = {},
                        onStartNavigation = { navigatedAreas.add(it.id) }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("list_nav_btn_inapp_list_1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("nav_to_area_inapp_list_1").assertIsDisplayed().performClick()
        assertEquals(listOf("inapp_list_1", "inapp_list_1"), navigatedAreas)
    }
}

