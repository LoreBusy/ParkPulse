package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.UserPreferencesManager
import com.example.data.model.MicroArea
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.model.ViewMode
import com.example.messaging.FcmThresholdNotificationHandler
import com.example.ui.components.GoogleMapsStylePatchPanel
import com.example.ui.screens.SavedFavoritesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.ParkingNotificationService
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.After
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
@Config(sdk = [36])
class FirestoreFavoritesAndFcmNotificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("com.aistudio.parcheggiroma.epwqyt")
                .setProjectId("gen-lang-client-0138210193")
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
        UserPreferencesManager.setFavoriteAvailabilityThreshold(context, 60)
        FavoriteAvailabilityWorker.clearLatestAlert()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
    }

    @After
    fun tearDown() {
        FavoriteAvailabilityWorker.clearLatestAlert()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
    }

    private fun sampleArea(
        id: String = "fav_giolitti",
        name: String = "Via Giolitti Preferito",
        availability: Int = 78
    ): MicroArea = MicroArea(
        id = id,
        name = name,
        streetName = "Via Giovanni Giolitti, Termini",
        latitude = 41.8978,
        longitude = 12.5042,
        distanceMeters = 240,
        radiusMeters = 55,
        baselineAvailability = availability,
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 4,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "Lun 05:00-06:00",
        normX = 0.5f,
        normY = 0.5f,
        hasEvCharging = true
    )

    @Test
    fun `fcm handler enforces strict greater-than threshold and dispatches internal navigator notification`() {
        UserPreferencesManager.setFavoriteAvailabilityThreshold(context, 60)

        // Boundary check: equal to threshold (60 <= 60) MUST NOT dispatch
        val equalResult = FcmThresholdNotificationHandler.evaluateAndDispatch(
            context = context,
            data = mapOf(
                "areaId" to "fav_equal",
                "areaName" to "Piazza Cinquecento",
                "availabilityPercent" to "60"
            )
        )
        assertFalse("Availability == threshold must not notify", equalResult.dispatched)
        assertEquals("below_or_equal_threshold", equalResult.reason)

        // Strictly above threshold (74 > 60) MUST dispatch banner + system notification with internal navigator action
        val surgeResult = FcmThresholdNotificationHandler.evaluateAndDispatch(
            context = context,
            data = mapOf(
                "areaId" to "fav_surge_74",
                "areaName" to "Via Cavour Preferito",
                "streetName" to "Via Cavour 112",
                "availabilityPercent" to "74",
                "previousAvailability" to "32",
                "availableSpots" to "9",
                "latitude" to "41.8967",
                "longitude" to "12.4988",
                "isZtlActive" to "false"
            )
        )
        assertTrue("Expected FCM push dispatch when 74 > 60", surgeResult.dispatched)
        assertNotNull(surgeResult.alert)
        assertEquals("fav_surge_74", FavoriteAvailabilityWorker.latestFavoriteAlertFlow.value?.areaId)
        assertEquals(74, FavoriteAvailabilityWorker.latestFavoriteAlertFlow.value?.currentAvailability)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifications = Shadows.shadowOf(nm).allNotifications
        val matchingNotification = notifications.find { n ->
            n.extras.getString("android.title").orEmpty().contains("Via Cavour Preferito")
        }
        assertNotNull("Expected system notification posted for FCM alert", matchingNotification)

        val navAction = matchingNotification!!.actions?.find {
            it.title?.toString()?.contains("Avvia Navigatore") == true
        }
        assertNotNull("Expected internal 'Avvia Navigatore' notification action", navAction)

        val launchedIntent = Shadows.shadowOf(navAction!!.actionIntent).savedIntent
        assertEquals(MainActivity::class.java.name, launchedIntent.component?.className)
        assertTrue(launchedIntent.getBooleanExtra("EXTRA_START_IN_APP_NAV", false))
        assertEquals("fav_surge_74", launchedIntent.getStringExtra("EXTRA_MICROAREA_ID"))
    }

    @Test
    fun `fcm handler suppresses notifications when disabled by user`() {
        UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, false)

        val result = FcmThresholdNotificationHandler.evaluateAndDispatch(
            context = context,
            data = mapOf(
                "areaId" to "fav_disabled",
                "areaName" to "Via Marsala",
                "availabilityPercent" to "95"
            )
        )
        assertFalse(result.dispatched)
        assertEquals("disabled_by_user", result.reason)
    }

    @Test
    fun `fcm token storage and topic naming sanitize cleanly`() {
        val token = "fcm_token_sample_abc123_xyz"
        UserPreferencesManager.saveFcmDeviceToken(context, token)
        assertEquals(token, UserPreferencesManager.getFcmDeviceToken(context))

        val topic = FcmThresholdNotificationHandler.buildTopicNameForFavorite("Roma Termini #1 / Nord")
        assertTrue(topic.startsWith("parking_fav_"))
        assertFalse(topic.contains(" "))
        assertFalse(topic.contains("/"))
    }

    @Test
    fun `viewmodel recall favorite, threshold update, and in-app navigation intent handling`() {
        val viewModel = ParkingViewModel()
        viewModel.initDatabase(context)

        val fav = sampleArea(id = "fav_recall_1", name = "Garage Esquilino", availability = 82)

        viewModel.setFavoriteAvailabilityThreshold(15) // Should clamp to 20
        assertEquals(20, viewModel.currentUiState.userProfile.favoriteAvailabilityAlertThreshold)

        viewModel.setFavoriteAvailabilityThreshold(75)
        assertEquals(75, viewModel.currentUiState.userProfile.favoriteAvailabilityAlertThreshold)

        viewModel.recallFavoriteOnMap(fav)
        assertEquals(ViewMode.MAP, viewModel.currentUiState.viewMode)
        assertEquals("fav_recall_1", viewModel.currentUiState.selectedMicroArea?.id)

        viewModel.recallFavoriteAndNavigate(fav)
        assertNotNull("Expected in-app navigation started on recallFavoriteAndNavigate", viewModel.currentUiState.activeNavigation)
        assertEquals("Garage Esquilino", viewModel.currentUiState.activeNavigation?.destinationName)

        viewModel.stopNavigation()

        // Simulate tapping 'Avvia Navigatore' from a system push notification
        val notifIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", "fav_push_dest")
            putExtra("EXTRA_NAV_NAME", "Piazza Vittorio Push")
            putExtra("EXTRA_NAV_STREET", "Piazza Vittorio Emanuele II")
            putExtra("EXTRA_NAV_LAT", 41.8948)
            putExtra("EXTRA_NAV_LNG", 12.5046)
        }
        viewModel.handleLaunchIntent(notifIntent)
        assertNotNull("Expected internal navigator active after notification launch intent", viewModel.currentUiState.activeNavigation)
        assertEquals("Piazza Vittorio Push", viewModel.currentUiState.activeNavigation?.destinationName)
    }

    @Test
    fun `search bar quick-recall chips and saved favorites FCM badge render in light and dark mode`() {
        val fav = sampleArea(id = "fav_chip_ui", name = "Termini Smart", availability = 84)
        var recalledArea: MicroArea? = null
        var updatedThreshold = 60

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true, themeMode = ThemeMode.DARK, dynamicColor = false) {
                SavedFavoritesScreen(
                    savedAreas = listOf(fav),
                    userSettings = UserSettings(language = "it", themeMode = ThemeMode.DARK),
                    isCloudSynced = true,
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onStartNavigation = {},
                    onExploreMap = {},
                    favoriteAlertThreshold = 60,
                    favoriteAlertsEnabled = true,
                    onSetFavoriteAlertThreshold = { updatedThreshold = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_favorites_list")
            .performScrollToNode(hasTestTag("favorite_availability_push_settings_card"))
        composeTestRule.onNodeWithTag("fcm_push_status_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("FCM Push Attivo (Firestore)", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("threshold_chip_75").performClick()
        assertEquals(75, updatedThreshold)

        // Verify focused search bar quick-recall strip in Light Mode
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false, themeMode = ThemeMode.LIGHT, dynamicColor = false) {
                GoogleMapsStylePatchPanel(
                    searchQuery = "",
                    onSearchQueryChange = {},
                    predictions = emptyList(),
                    isSearching = false,
                    selectedCategory = ParkingTypeCategory.ALL,
                    onSelectCategory = {},
                    onSelectPrediction = {},
                    onUseCurrentLocation = {},
                    userProfile = UserProfile(username = "Marco", points = 120),
                    onOpenProfile = {},
                    onOpenAiCameraSheet = {},
                    onOpenGeminiChat = {},
                    aiCameraScanResult = null,
                    isAiCameraScanning = false,
                    favoriteAreas = listOf(fav),
                    onSelectFavoriteArea = { recalledArea = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("places_search_input").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_favorites_quick_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_favorite_chip_fav_chip_ui").performClick()
        assertEquals("fav_chip_ui", recalledArea?.id)
    }
}
