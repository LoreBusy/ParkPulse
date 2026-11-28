package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.local.entity.FavoriteParkingAreaEntity
import com.example.data.local.entity.MicroAreaEntity
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.AvailabilityLevel
import com.example.data.model.EcoMobilityChoice
import com.example.data.model.FutureSlotPredictionEstimator
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MicroArea
import com.example.data.model.ReportCategory
import com.example.data.model.UserActivityType
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.repository.ParkingRepository
import com.example.ui.components.DashboardGlobalLeaderboardCard
import com.example.ui.components.EcoPointsGamificationCard
import com.example.ui.components.FutureTimeSlotPredictionCard
import com.example.ui.screens.UserProfileReportScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.EcoSavingsSummary
import com.example.util.FavoriteAvailabilityWorker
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
class EcoGamificationPredictiveNotifTest {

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
        UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, true)
        UserPreferencesManager.setMonitoredSpotAlertsEnabled(context, true)
        UserPreferencesManager.setSurroundingDecongestionAlertsEnabled(context, true)
        FavoriteAvailabilityWorker.clearLatestSurroundingDecongestionAlert()
        FavoriteAvailabilityWorker.clearLatestMonitoredSpotFreedAlert()
    }

    @Test
    fun `surrounding zone decongestion worker detects congestion drop within 850m and sends push notification`() = runBlocking {
        val db = ParkingDatabase.getInstance(context)
        val favId = "fav_duomo_test"
        db.favoriteParkingAreaDao().insertFavorite(
            FavoriteParkingAreaEntity(
                areaId = favId,
                name = "Parcheggio Centro",
                streetName = "Piazza del Duomo 1",
                latitude = 45.4642,
                longitude = 9.1900,
                baselineAvailability = 45,
                blueLineTariff = "2,00 €/h",
                isZtlBoundary = false,
                hasEvCharging = true,
                savedAtEpochMs = System.currentTimeMillis()
            )
        )
        // Nearby block ~220m away now has high availability (75% free -> 25% congestion)
        db.microAreaDao().insertAll(
            listOf(
                MicroAreaEntity(
                    id = "near_duomo_north",
                    name = "Via Brera Laterale",
                    streetName = "Via Brera 14",
                    latitude = 45.4660,
                    longitude = 9.1905,
                    distanceMeters = 200,
                    radiusMeters = 80,
                    baselineAvailability = 76,
                    blueLineTariff = "1,50 €/h",
                    whiteLineSpots = 10,
                    ztlZoneName = "Fuori ZTL",
                    isZtlBoundary = false,
                    cleaningSchedule = "",
                    normX = 0.5f,
                    normY = 0.5f,
                    hasEvCharging = false,
                    allowsLongStay = true,
                    isEveningFree = false,
                    availabilityNextHour = 74,
                    availabilityAfter6Pm = 82,
                    cachedAtEpochMs = System.currentTimeMillis()
                )
            )
        )
        // Simulate previous high surrounding congestion (78%)
        UserPreferencesManager.setLastSurroundingCongestion(context, favId, 78)
        UserPreferencesManager.setLastSurroundingNotifiedEpochMs(context, favId, 0L)

        FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )

        val alert = FavoriteAvailabilityWorker.latestSurroundingDecongestionFlow.value
        assertNotNull("Expected surrounding decongestion alert emitted when congestion drops from 78% to 24%", alert)
        assertEquals(favId, alert?.favoriteAreaId)
        assertEquals(24, alert?.surroundingCongestionPercent)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).allNotifications
        assertTrue(
            "Expected Android push notification on surrounding zone decongestion channel",
            posted.any { n ->
                val title = n.extras.getString("android.title").orEmpty()
                title.contains("Parcheggio Centro") || title.contains("meno congestionata")
            }
        )
    }

    @Test
    fun `repository simulation triggers surrounding decongestion alert and respects disabled preference`() {
        val repo = ParkingRepository()
        val saved = repo.saveFavoriteAddress(
            name = "Stazione Torino Porta Nuova",
            streetName = "Corso Vittorio Emanuele II",
            latitude = 45.0623,
            longitude = 7.6789,
            baselineAvailability = 42
        )

        val alert = repo.simulateSurroundingZoneDecongestion(saved.id, context)
        assertNotNull(alert)
        assertEquals(saved.id, alert?.favoriteAreaId)
        assertNotNull(repo.latestSurroundingDecongestionAlert.value)

        // When user disables surrounding decongestion alerts, background evaluator skips alerts
        repo.toggleSurroundingDecongestionAlerts(false, context)
        assertFalse(repo.userProfile.value.surroundingDecongestionAlertsEnabled)
    }

    @Test
    fun `eco mobility choices award Punti Eco, track counters, and rank user in global leaderboard`() {
        val repo = ParkingRepository()
        val startEco = repo.userProfile.value.ecoPoints
        val startPoints = repo.userProfile.value.points

        val areaFluid = MicroArea(
            id = "eco_zone_fluid",
            name = "Parcheggio Parco Verde",
            streetName = "Viale dei Pini 8",
            latitude = 44.4949,
            longitude = 11.3426,
            distanceMeters = 180,
            radiusMeters = 70,
            baselineAvailability = 78,
            blueLineTariff = "Gratis",
            whiteLineSpots = 22,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.4f,
            normY = 0.6f
        )

        val reward1 = repo.recordEcoMobilityChoice(EcoMobilityChoice.LOW_CONGESTION_PARKING, areaFluid)
        assertEquals(25, reward1)
        val p1 = repo.userProfile.value
        assertEquals(startEco + 25, p1.ecoPoints)
        assertEquals(startPoints + 25, p1.points)
        assertEquals(1, p1.lowCongestionChoicesCount)

        val reward2 = repo.recordEcoMobilityChoice(EcoMobilityChoice.BICYCLE)
        assertEquals(40, reward2)
        val p2 = repo.userProfile.value
        assertEquals(startEco + 25 + 40, p2.ecoPoints)
        assertEquals(1, p2.bikeUsageCount)

        val reward3 = repo.recordEcoMobilityChoice(EcoMobilityChoice.PUBLIC_TRANSIT)
        assertEquals(35, reward3)
        val p3 = repo.userProfile.value
        assertEquals(startEco + 25 + 40 + 35, p3.ecoPoints)
        assertEquals(1, p3.publicTransitCount)

        // Leaderboard should contain current user with updated ecoPoints
        val currentUserRow = repo.leaderboard.value.firstOrNull { it.isCurrentUser }
        assertNotNull("Expected current user entry in global leaderboard", currentUserRow)
        assertEquals(p3.ecoPoints, currentUserRow?.ecoPoints)
        assertTrue(
            "Expected Eco activity logged in activities stream",
            repo.userActivities.value.any { it.type == UserActivityType.ECO_BIKE_MOBILITY }
        )
    }

    @Test
    fun `future slot prediction estimator reflects Firestore historical patterns across peak morning vs fluid night hours`() {
        val area = MicroArea(
            id = "bologna_marconi",
            name = "Via Marconi Scambiatore",
            streetName = "Via Guglielmo Marconi 40",
            latitude = 44.4992,
            longitude = 11.3396,
            distanceMeters = 120,
            radiusMeters = 80,
            baselineAvailability = 52,
            blueLineTariff = "1,80 €/h",
            whiteLineSpots = 18,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val historical = AreaHistoricalAvailability.generateBaseline(area)

        val morningPeak = FutureSlotPredictionEstimator.estimate(
            area = area,
            historical = historical,
            targetHour = 9,
            isWeekend = false
        )
        val nightFluid = FutureSlotPredictionEstimator.estimate(
            area = area,
            historical = historical,
            targetHour = 21,
            isWeekend = false
        )

        assertTrue(
            "Night fluid window (${nightFluid.probabilityPercent}%) should predict much higher parking probability than 09:00 peak (${morningPeak.probabilityPercent}%)",
            nightFluid.probabilityPercent > morningPeak.probabilityPercent
        )
        assertTrue(
            "Night fluid window with high probability should be eligible for Eco low-congestion bonus",
            nightFluid.isLowCongestionEcoEligible
        )
        assertFalse(morningPeak.isLowCongestionEcoEligible)
        assertEquals(historical.sampleWeeksAnalyzed, morningPeak.sampleWeeksAnalyzed)
    }

    @Test
    fun `dashboard renders EcoPointsGamificationCard and DashboardGlobalLeaderboardCard and triggers Eco actions`() {
        var recordedChoice: EcoMobilityChoice? = null
        var openedLeaderboard = false
        val profile = UserProfile(
            username = "MarcoEco",
            points = 420,
            ecoPoints = 195,
            lowCongestionChoicesCount = 3,
            bikeUsageCount = 2,
            publicTransitCount = 1,
            karmaScore = 96
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                UserProfileReportScreen(
                    userProfile = profile,
                    currentUser = null,
                    isGuestMode = false,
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
                    onOpenLeaderboard = { openedLeaderboard = true },
                    onLoginClick = {},
                    onLogoutClick = {},
                    onUpdateLanguage = {},
                    onUpdateThemeMode = {},
                    onToggleZtlAlerts = {},
                    onToggleStreetCleaningAlerts = {},
                    onToggleSmartDepartureReminder = {},
                    onNavigateToSpot = {},
                    onNavigateToReport = {},
                    cityName = "Bologna",
                    ecoSavingsSummary = EcoSavingsSummary(12.5, 4, 2400, 195),
                    leaderboardEntries = LeaderboardEntry.DEFAULT_COMMUNITY_LEADERBOARD,
                    onRecordEcoChoice = { recordedChoice = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("eco_points_gamification_card"))
        composeTestRule.onNodeWithTag("eco_points_gamification_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("btn_eco_bike"))
        composeTestRule.onNodeWithTag("btn_eco_bike").performClick()
        assertEquals(EcoMobilityChoice.BICYCLE, recordedChoice)

        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("dashboard_global_leaderboard_card"))
        composeTestRule.onNodeWithTag("dashboard_global_leaderboard_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("leaderboard_mode_total").performClick()
        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("profile_section_tabs"))
        composeTestRule.onNodeWithTag("btn_dashboard_full_leaderboard").performClick()
        assertTrue(openedLeaderboard)
    }

    @Test
    fun `future time slot prediction card switches slot probability interactively`() {
        val area = MicroArea(
            id = "torino_vanchiglia",
            name = "Piazza Vittorio Nord",
            streetName = "Corso San Maurizio 12",
            latitude = 45.0660,
            longitude = 7.6940,
            distanceMeters = 100,
            radiusMeters = 80,
            baselineAvailability = 55,
            blueLineTariff = "1,50 €/h",
            whiteLineSpots = 12,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val hist = AreaHistoricalAvailability.generateBaseline(area)
        var ecoSelectedArea: MicroArea? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                FutureTimeSlotPredictionCard(
                    area = area,
                    historicalData = hist,
                    onSelectLowCongestionEco = { ecoSelectedArea = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("future_time_slot_prediction_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("future_chip_evening").performClick()
        composeTestRule.onNodeWithTag("future_selected_window_label").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_future_slot_eco_navigate").performClick()
        assertEquals(area.id, ecoSelectedArea?.id)
    }
}
