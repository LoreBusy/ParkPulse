package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.local.entity.DepartureSignalEntity
import com.example.data.local.entity.FavoriteParkingAreaEntity
import com.example.data.local.entity.MicroAreaEntity
import com.example.data.model.DepartureSignal
import com.example.data.model.MicroArea
import com.example.data.model.UserSettings
import com.example.data.repository.ParkingRepository
import com.example.ui.screens.SavedFavoritesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.ParkingNotificationService
import com.example.widget.FavoriteParkingAppWidgetProvider
import com.example.widget.FavoriteParkingWidgetUpdater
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetAndNotificationTest {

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
        UserPreferencesManager.setMonitoredSpotAlertsEnabled(context, true)
    }

    @Test
    fun `monitored saved area triggers push notification when spot frees up and respects per-area mute toggle`() {
        val repo = ParkingRepository()
        val favArea = repo.saveFavoriteAddress(
            name = "Garage Test Centrale",
            streetName = "Via Centrale 10",
            latitude = 45.4642,
            longitude = 9.1900,
            baselineAvailability = 35
        )
        assertTrue(repo.isAreaMonitoredForSpotRelease(favArea.id))

        val incomingSignal = DepartureSignal(
            id = "sig_free_101",
            microAreaId = favArea.id,
            microAreaName = favArea.name,
            streetName = favArea.streetName,
            latitude = favArea.latitude,
            longitude = favArea.longitude,
            createdEpochMs = System.currentTimeMillis(),
            expiryEpochMs = System.currentTimeMillis() + 600_000L,
            userReliabilityPercent = 96
        )

        val alert = repo.checkMonitoredSpotReleasedBySignal(
            signal = incomingSignal,
            context = context,
            forceNotification = true
        )
        assertNotNull("Expected monitored alert for incoming departure signal", alert)
        assertEquals(favArea.id, alert?.areaId)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val postedNotifications = Shadows.shadowOf(nm).allNotifications
        assertTrue(
            "Expected system push notification for freed spot",
            postedNotifications.any { n ->
                val title = n.extras.getString("android.title").orEmpty()
                title.contains(favArea.name)
            }
        )

        // Mute monitoring for this specific saved area
        val nowMonitored = repo.toggleAreaSpotMonitoring(favArea.id, context)
        assertFalse(nowMonitored)
        assertFalse(repo.isAreaMonitoredForSpotRelease(favArea.id))

        val secondSignal = incomingSignal.copy(id = "sig_free_102")
        val mutedAlert = repo.checkMonitoredSpotReleasedBySignal(
            signal = secondSignal,
            context = context,
            forceNotification = true
        )
        assertNull("Muted favorite area should not trigger monitored spot-release alert", mutedAlert)
    }

    @Test
    fun `widget snapshot sums spots around primary favorite within 600m and ignores faraway zones`() {
        val fav = MicroArea(
            id = "fav_home",
            name = "Casa Milano",
            streetName = "Corso Buenos Aires 20",
            latitude = 45.4780,
            longitude = 9.2080,
            distanceMeters = 50,
            radiusMeters = 50,
            baselineAvailability = 50, // 5 direct spots
            blueLineTariff = "1,20 €/h",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )
        val nearby = fav.copy(
            id = "near_street",
            name = "Via Scarlatti",
            streetName = "Via Scarlatti",
            latitude = 45.4795, // ~180m away
            longitude = 9.2090,
            baselineAvailability = 40 // 4 spots
        )
        val farAway = fav.copy(
            id = "far_street",
            name = "Zona Navigli Lontana",
            streetName = "Alzaia Naviglio",
            latitude = 45.4510, // > 3.5 km away
            longitude = 9.1750,
            baselineAvailability = 90 // 9 spots (must NOT be counted)
        )
        val activeSignal = DepartureSignal(
            id = "sig_nearby_live",
            microAreaId = fav.id,
            microAreaName = fav.name,
            streetName = fav.streetName,
            latitude = fav.latitude,
            longitude = fav.longitude,
            createdEpochMs = System.currentTimeMillis(),
            expiryEpochMs = System.currentTimeMillis() + 300_000L,
            userReliabilityPercent = 92
        )

        val snapshot = FavoriteParkingWidgetUpdater.computeSnapshot(
            context = context,
            favorites = listOf(fav),
            candidateAreas = listOf(fav, nearby, farAway),
            activeSignals = listOf(activeSignal),
            preferredFavoriteId = fav.id
        )

        assertTrue(snapshot.hasFavorite)
        assertEquals("Casa Milano", snapshot.favoriteName)
        assertEquals(2, snapshot.nearbyAreasCount)
        // fav direct = 50/10 + 1 activeSignal = 6 spots; nearby = 40/10 = 4 spots => total 10 spots
        assertEquals(6, snapshot.favoriteDirectSpotsCount)
        assertEquals(10, snapshot.nearbySpotsCount)

        // Build RemoteViews and verify widget renders cleanly
        val remoteViews = FavoriteParkingAppWidgetProvider.buildRemoteViews(context, snapshot)
        assertNotNull(remoteViews)
    }

    @Test
    fun `background FavoriteAvailabilityWorker detects new departure signal in Room favorite and updates widget`() = runBlocking {
        val db = ParkingDatabase.getInstance(context)
        db.favoriteParkingAreaDao().clearAll()
        db.microAreaDao().clearAll()
        db.departureSignalDao().clearAll()

        val areaId = "room_fav_monitor_1"
        val now = System.currentTimeMillis()
        UserPreferencesManager.setLastKnownFreeSpots(context, areaId, 1)

        db.favoriteParkingAreaDao().insertFavorite(
            FavoriteParkingAreaEntity(
                areaId = areaId,
                name = "Parcheggio Garibaldi",
                streetName = "Corso Garibaldi 45",
                latitude = 45.4750,
                longitude = 9.1840,
                baselineAvailability = 60,
                blueLineTariff = "2,00 €/h",
                isZtlBoundary = false
            )
        )
        val modelArea = MicroArea(
            id = areaId,
            name = "Parcheggio Garibaldi",
            streetName = "Corso Garibaldi 45",
            latitude = 45.4750,
            longitude = 9.1840,
            distanceMeters = 100,
            radiusMeters = 50,
            baselineAvailability = 60,
            blueLineTariff = "2,00 €/h",
            whiteLineSpots = 0,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = false
        )
        db.microAreaDao().insertAll(listOf(MicroAreaEntity.fromModel(modelArea, now)))
        db.departureSignalDao().insertSignal(
            DepartureSignalEntity.fromModel(
                DepartureSignal(
                    id = "room_sig_freed_1",
                    microAreaId = areaId,
                    microAreaName = "Parcheggio Garibaldi",
                    streetName = "Corso Garibaldi 45",
                    latitude = 45.4750,
                    longitude = 9.1840,
                    createdEpochMs = now,
                    expiryEpochMs = now + 600_000L,
                    userReliabilityPercent = 94,
                    feedbackFoundCount = 1,
                    feedbackNotFoundCount = 0,
                    isUserSubmitted = true
                )
            )
        )

        val result = FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )

        assertEquals(1, result.evaluatedCount)
        val releaseAlert = FavoriteAvailabilityWorker.latestMonitoredSpotFreedFlow.value
        assertNotNull("Expected monitored spot freed alert flow to emit", releaseAlert)
        assertEquals(areaId, releaseAlert?.areaId)

        val cachedWidgetSnap = UserPreferencesManager.loadWidgetSnapshot(context)
        assertTrue(cachedWidgetSnap.hasFavorite)
        assertEquals(areaId, cachedWidgetSnap.favoriteAreaId)
        assertTrue(cachedWidgetSnap.nearbySpotsCount >= 7)
    }

    @Test
    fun `saved favorites screen displays home widget preview and per-area monitoring controls`() {
        val fav = MicroArea(
            id = "ui_fav_1",
            name = "Piazza Unità",
            streetName = "Via Mazzini 4",
            latitude = 44.4949,
            longitude = 11.3426,
            distanceMeters = 120,
            radiusMeters = 50,
            baselineAvailability = 72,
            blueLineTariff = "1,80 €/h",
            whiteLineSpots = 4,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "",
            normX = 0.5f,
            normY = 0.5f
        )

        val vm = ParkingViewModel()
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true, dynamicColor = false) {
                SavedFavoritesScreen(
                    savedAreas = listOf(fav),
                    userSettings = UserSettings(),
                    isCloudSynced = false,
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onStartNavigation = {},
                    onExploreMap = {},
                    widgetSnapshot = FavoriteParkingWidgetUpdater.computeSnapshot(
                        context = context,
                        favorites = listOf(fav),
                        candidateAreas = listOf(fav),
                        activeSignals = emptyList()
                    ),
                    primaryWidgetFavoriteId = fav.id
                )
            }
        }

        val favList = composeTestRule.onNodeWithTag("saved_favorites_list")

        favList.performScrollToNode(hasTestTag("favorite_availability_push_settings_card"))
        composeTestRule.onNodeWithTag("btn_simulate_monitored_spot_freed").performScrollTo().assertIsDisplayed()

        favList.performScrollToNode(hasTestTag("home_widget_preview_card"))
        composeTestRule.onNodeWithTag("home_widget_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_pin_home_widget").performScrollTo().assertIsDisplayed()

        favList.performScrollToNode(hasTestTag("favorite_card_${fav.id}"))
        composeTestRule.onNodeWithTag("monitor_fav_btn_${fav.id}").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_widget_fav_btn_${fav.id}").performScrollTo().assertIsDisplayed()
        assertNotNull(vm)
    }
}
