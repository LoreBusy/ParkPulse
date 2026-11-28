package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.ContributorLevel
import com.example.data.model.EmergencyIncidentType
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.FeedbackType
import com.example.data.model.IncidentSeverity
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRankBadgeInfo
import com.example.data.model.UserSettings
import com.example.data.provider.GlobalCityProvider
import com.example.data.repository.ParkingRepository
import com.example.ui.components.TerminiLiveCongestionOverlayPill
import com.example.ui.screens.UserProfileReportScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.TerminiTrafficCongestionOverlayHelper
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CommunityGamificationAndTerminiOverlayTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `updating parking occupancy status rewards points and advances Community Contributor badge`() {
        val repository = ParkingRepository()
        val romaCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        repository.selectCity(romaCity)

        val targetArea = repository.microAreas.value.first()
        val initialPoints = repository.userProfile.value.points
        assertEquals(ContributorLevel.NEWBIE, repository.userProfile.value.contributorStatus.level)

        val resFree = repository.updateParkingOccupancyStatus(targetArea.id, ParkingOccupancyStatus.FREE)
        assertEquals(85, resFree.newAvailabilityPercent)
        assertTrue(resFree.virtualPointsAwarded >= 40)
        assertTrue(resFree.ecoBonusPoints > 0)
        assertEquals(ContributorLevel.BRONZE, repository.userProfile.value.contributorStatus.level)
        assertEquals(1, repository.userProfile.value.occupancyUpdatesCount)
        assertEquals(initialPoints + resFree.virtualPointsAwarded, repository.userProfile.value.points)
        assertTrue(repository.userProfile.value.badges.first { it.id == "contributor_bronze" }.isUnlocked)

        // Repeated accurate occupancy updates advance to SILVER (5 total reports)
        repeat(4) { idx ->
            val status = if (idx % 2 == 0) ParkingOccupancyStatus.FULL else ParkingOccupancyStatus.MODERATE
            repository.updateParkingOccupancyStatus(targetArea.id, status)
        }
        assertEquals(5, repository.userProfile.value.occupancyUpdatesCount)
        assertEquals(ContributorLevel.SILVER, repository.userProfile.value.contributorStatus.level)
        assertTrue(repository.userProfile.value.badges.first { it.id == "contributor_silver" }.isUnlocked)
    }

    @Test
    fun `gamification module awards virtual points for spot accuracy feedback and driver help and upgrades User Rank`() {
        val viewModel = ParkingViewModel()
        val romaCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        viewModel.repository.selectCity(romaCity)
        val area = viewModel.repository.microAreas.value.first()

        // Create a signal and verify it accurately
        val signal = viewModel.repository.submitDepartureSignal(area.id, durationMinutes = 5)
        val pointsAfterSignal = viewModel.repository.userProfile.value.points
        viewModel.repository.submitFeedback(signal.id, FeedbackType.FOUND)
        assertTrue(viewModel.repository.userProfile.value.points > pointsAfterSignal)
        assertEquals(1, viewModel.repository.userProfile.value.helpfulActionsCount)

        // Help another driver locate a spot multiple times to advance User Rank from Liv. 1 -> Liv. 2+
        repeat(3) {
            viewModel.rewardAccurateSpotHelp(area.id, "Conferma stallo libero preciso")
        }
        val profile = viewModel.repository.userProfile.value
        assertTrue(profile.points >= 150)
        assertTrue(profile.userRankInfo.levelNumber >= 2)
        assertTrue(profile.helpfulActionsCount >= 4)

        val rank4 = UserRankBadgeInfo.fromPoints(520)
        assertEquals(4, rank4.levelNumber)
        assertEquals("Pilota Élite", rank4.titleIt)
    }

    @Test
    fun `termini esquilino traffic overlay computes corridors and updates live during active navigation`() = runBlocking {
        val viewModel = ParkingViewModel()
        val romaCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        viewModel.repository.selectCity(romaCity)

        val initialOverlay = viewModel.currentUiState.terminiTrafficOverlay
        assertTrue(initialOverlay.corridors.isNotEmpty())
        assertTrue(initialOverlay.zonePolygonPoints.size >= 5)
        assertTrue(initialOverlay.weightedHeatmapPoints.isNotEmpty())
        assertNotNull(TerminiTrafficCongestionOverlayHelper.createTerminiHeatmapProvider(initialOverlay))

        val initialSeq = initialOverlay.updateSequence

        // Start navigation in Termini-Esquilino and advance step
        viewModel.updateLocationPermission(true, LatLng(41.9005, 12.5015), null)
        viewModel.startNavigation(
            destinationId = "esquilino_dest",
            destinationName = "Stazione Termini Giolitti",
            destinationAddress = "Via Giovanni Giolitti",
            destinationLocation = LatLng(41.8966, 12.5072),
            bypassZtlWarning = true
        )

        val navOverlay = viewModel.currentUiState.terminiTrafficOverlay
        assertTrue(navOverlay.isNavigationTrackingActive)
        assertTrue(navOverlay.updateSequence > initialSeq)
        assertTrue(navOverlay.corridors.any { it.isUserNearCorridor })

        val seqBeforeStep = navOverlay.updateSequence
        viewModel.advanceNavigationStep()
        val postStepOverlay = viewModel.currentUiState.terminiTrafficOverlay
        assertTrue(postStepOverlay.updateSequence > seqBeforeStep)

        // Verify road closure incident elevates congestion
        val baselineCompute = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(
            microAreas = viewModel.repository.microAreas.value,
            updateSequence = 2
        )
        val incidentCompute = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(
            microAreas = viewModel.repository.microAreas.value,
            activeIncidents = listOf(
                EmergencyTrafficIncident(
                    id = "inc_giolitti",
                    title = "Blocco Via Giolitti",
                    streetAffected = "Via Giovanni Giolitti",
                    incidentType = EmergencyIncidentType.STREET_CLOSURE,
                    severity = IncidentSeverity.CRITICAL,
                    delayMinutes = 20,
                    description = "Lavori urgenti",
                    suggestedAlternativeRoute = "Via Marsala"
                )
            ),
            updateSequence = 2
        )
        val giolittiBase = baselineCompute.corridors.first { it.id == "corr_giolitti" }.congestionPercent
        val giolittiIncident = incidentCompute.corridors.first { it.id == "corr_giolitti" }.congestionPercent
        assertTrue(giolittiIncident > giolittiBase)
    }

    @Test
    fun `user profile displays User Rank badge, Community Contributor card, and interactive gamification buttons`() {
        var helpClicked = false
        var occupancyClicked = false
        val profile = UserProfile(
            username = "Marco Roma",
            points = 340,
            karmaScore = 94,
            signalsSharedCount = 6,
            occupancyUpdatesCount = 3,
            signalsVerifiedCount = 8,
            helpfulActionsCount = 4,
            levelRank = "Guida Esperta (Liv. 3)"
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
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
                    onOpenLeaderboard = {},
                    onLoginClick = {},
                    onLogoutClick = {},
                    onUpdateLanguage = {},
                    onUpdateThemeMode = {},
                    onToggleZtlAlerts = {},
                    onToggleStreetCleaningAlerts = {},
                    onToggleSmartDepartureReminder = {},
                    onNavigateToSpot = {},
                    onNavigateToReport = {},
                    onUpdateQuickOccupancy = { occupancyClicked = true },
                    onHelpLocateSpot = { helpClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("user_rank_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("USER RANK", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("community_contributor_hero_card"))
        composeTestRule.onNodeWithTag("community_contributor_hero_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("user_profile_report_screen")
            .performScrollToNode(hasTestTag("gamification_virtual_points_card"))
        composeTestRule.onNodeWithTag("gamification_virtual_points_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_gamification_occupancy_update").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_gamification_help_driver").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(occupancyClicked)
        assertTrue(helpClicked)
    }

    @Test
    fun `termini live congestion overlay pill shows real-time navigation corridor and triggers refresh`() {
        var refreshed = false
        val overlayState = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(
            userLocation = LatLng(41.8998, 12.5018),
            updateSequence = 7
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                TerminiLiveCongestionOverlayPill(
                    overlayState = overlayState,
                    isNavigating = true,
                    onRefreshNow = { refreshed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("termini_live_congestion_overlay_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("LIVE #7", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_refresh_termini_congestion").performClick()
        composeTestRule.waitForIdle()
        assertTrue(refreshed)
    }
}
