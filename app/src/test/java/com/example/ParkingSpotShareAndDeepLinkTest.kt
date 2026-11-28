package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FavoriteQuickAccessItem
import com.example.data.model.MicroArea
import com.example.data.model.UserSettings
import com.example.data.model.ViewMode
import com.example.data.provider.GlobalCityProvider
import com.example.ui.components.MicroAreaMapCanvas
import com.example.ui.components.StreetAvailabilityListView
import com.example.ui.screens.SavedFavoritesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.ParkingSpotShareHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ParkingSpotShareAndDeepLinkTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    private val sampleArea = MicroArea(
        id = "spot_esquilino_01",
        name = "Piazza Vittorio / Esquilino",
        streetName = "Via Carlo Alberto 24",
        latitude = 41.895812,
        longitude = 12.504231,
        distanceMeters = 180,
        radiusMeters = 55,
        baselineAvailability = 78,
        blueLineTariff = "1,20 €/h",
        whiteLineSpots = 6,
        ztlZoneName = "ZTL Centro Storico",
        isZtlBoundary = true,
        cleaningSchedule = "Mer 05:00-07:00",
        normX = 0.45f,
        normY = 0.55f,
        hasEvCharging = true
    )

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
        val appShadow = Shadows.shadowOf(context as Application)
        while (appShadow.nextStartedActivity != null) {
            // Drain any leftover started activities
        }
    }

    @Test
    fun `deep link helper encodes and decodes custom scheme and https parking availability links`() {
        val deepLink = ParkingSpotShareHelper.generateDeepLink(
            area = sampleArea,
            estimatedFreeSpots = 14,
            cityName = "Roma",
            sharedAtEpochMs = 1763600000000L
        )

        assertEquals("parkpulse", deepLink.scheme)
        assertEquals("spot", deepLink.host)

        val parsed = ParkingSpotShareHelper.parseDeepLink(deepLink)
        assertNotNull(parsed)
        parsed!!
        assertEquals("spot_esquilino_01", parsed.areaId)
        assertEquals("Piazza Vittorio / Esquilino", parsed.name)
        assertEquals("Via Carlo Alberto 24", parsed.streetName)
        assertEquals(41.895812, parsed.latitude, 0.0001)
        assertEquals(12.504231, parsed.longitude, 0.0001)
        assertEquals(78, parsed.availabilityPercent)
        assertEquals(14, parsed.estimatedFreeSpots)
        assertEquals("1,20 €/h", parsed.blueLineTariff)
        assertEquals(6, parsed.whiteLineSpots)
        assertTrue(parsed.hasEvCharging)
        assertTrue(parsed.isZtlBoundary)
        assertEquals("ZTL Centro Storico", parsed.ztlZoneName)
        assertEquals("Roma", parsed.cityName)
        assertEquals(1763600000000L, parsed.sharedAtEpochMs)

        val httpsUri = Uri.parse(
            "https://parkpulse.app/spot?id=web_spot_99&name=Stazione+Termini+Nord&street=Via+Marsala+12&lat=41.9012&lng=12.5034&avail=64&spots=9&tariff=2%2C00+%E2%82%AC%2Fh&white=3&ev=false&ztl=false&city=Roma"
        )
        val parsedWeb = ParkingSpotShareHelper.parseDeepLink(httpsUri)
        assertNotNull(parsedWeb)
        parsedWeb!!
        assertEquals("web_spot_99", parsedWeb.areaId)
        assertEquals("Stazione Termini Nord", parsedWeb.name)
        assertEquals(64, parsedWeb.availabilityPercent)
        assertEquals(9, parsedWeb.estimatedFreeSpots)
        assertFalse(parsedWeb.hasEvCharging)
        assertFalse(parsedWeb.isZtlBoundary)

        assertNull(ParkingSpotShareHelper.parseDeepLink(Uri.parse("https://example.com/spot?id=1&lat=41.9&lng=12.5")))
        assertNull(ParkingSpotShareHelper.parseDeepLink(Uri.parse("parkpulse://unknown?id=1&lat=41.9&lng=12.5")))
        assertNull(ParkingSpotShareHelper.parseDeepLink(Uri.parse("parkpulse://spot?lat=120.0&lng=12.5")))
        assertNull(ParkingSpotShareHelper.parseDeepLink(Uri.parse("parkpulse://spot")))
    }

    @Test
    fun `shareParkingSpot in ViewModel launches native Android ACTION_CHOOSER share intent with availability details`() {
        val viewModel = ParkingViewModel()
        val romaCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        viewModel.repository.selectCity(romaCity)

        val payload = viewModel.shareParkingSpot(sampleArea, context)

        assertEquals(sampleArea.id, payload.areaId)
        assertTrue(payload.deepLinkUri.startsWith("parkpulse://spot?"))
        assertEquals(payload, viewModel.currentUiState.lastSharedSpotPayload)

        val startedIntent = Shadows.shadowOf(context as Application).nextStartedActivity
        assertNotNull("Expected native chooser intent to be started", startedIntent)
        assertEquals(Intent.ACTION_CHOOSER, startedIntent.action)

        @Suppress("DEPRECATION")
        val targetSendIntent = startedIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("Expected wrapped ACTION_SEND intent inside chooser", targetSendIntent)
        assertEquals(Intent.ACTION_SEND, targetSendIntent!!.action)
        assertEquals("text/plain", targetSendIntent.type)

        val sharedText = targetSendIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(sharedText.contains(sampleArea.name))
        assertTrue(sharedText.contains(sampleArea.streetName))
        assertTrue(sharedText.contains("${sampleArea.baselineAvailability}%"))
        assertTrue(sharedText.contains(sampleArea.blueLineTariff))
        assertTrue(sharedText.contains("parkpulse://spot?"))
        assertEquals(sampleArea.id, targetSendIntent.getStringExtra(ParkingSpotShareHelper.EXTRA_PARKING_AREA_ID))
        assertEquals(payload.deepLinkUri, targetSendIntent.getStringExtra(ParkingSpotShareHelper.EXTRA_DEEP_LINK_URI))
    }

    @Test
    fun `handleLaunchIntent parses inbound deep link updates repository selects spot on map and triggers banner`() {
        val viewModel = ParkingViewModel()
        val romaCity = GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" }
        viewModel.repository.selectCity(romaCity)
        viewModel.setViewMode(ViewMode.LIST)

        val externalSpot = sampleArea.copy(
            id = "shared_external_colosseo",
            name = "Parcheggio Colosseo Condiviso",
            streetName = "Via Celio Vibenna 8",
            latitude = 41.8892,
            longitude = 12.4922,
            baselineAvailability = 88
        )
        val deepLink = ParkingSpotShareHelper.generateDeepLink(
            area = externalSpot,
            estimatedFreeSpots = 16,
            cityName = "Roma"
        )

        val launchIntent = Intent(Intent.ACTION_VIEW, deepLink)
        viewModel.handleLaunchIntent(launchIntent)

        val state = viewModel.currentUiState
        assertEquals(ViewMode.MAP, state.viewMode)
        assertNotNull(state.selectedMicroArea)
        assertEquals("shared_external_colosseo", state.selectedMicroArea!!.id)
        assertEquals(88, state.selectedMicroArea!!.baselineAvailability)
        assertNotNull(state.incomingSharedSpotAlert)
        assertEquals(16, state.incomingSharedSpotAlert!!.estimatedFreeSpots)
        assertTrue(viewModel.repository.microAreas.value.any { it.id == "shared_external_colosseo" })

        viewModel.dismissIncomingSharedSpotAlert()
        assertNull(viewModel.currentUiState.incomingSharedSpotAlert)
    }

    @Test
    fun `Share button in StreetAvailabilityListView invokes onShareArea`() {
        var listSharedArea: MicroArea? = null
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                StreetAvailabilityListView(
                    microAreas = listOf(sampleArea),
                    favoriteIds = setOf(sampleArea.id),
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onReportDeparture = {},
                    onRegisterParkedStay = {},
                    cityName = "Roma",
                    onShareArea = { listSharedArea = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("street_availability_list")
            .performScrollToNode(hasTestTag("list_share_btn_${sampleArea.id}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("list_share_btn_${sampleArea.id}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(sampleArea.id, listSharedArea?.id)
    }

    @Test
    fun `Share button in MicroAreaMapCanvas invokes onShareArea`() {
        var canvasSharedArea: MicroArea? = null
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MicroAreaMapCanvas(
                    microAreas = listOf(sampleArea),
                    activeSignals = emptyList(),
                    selectedArea = sampleArea,
                    onSelectArea = {},
                    onSignalClick = {},
                    cityName = "Roma",
                    onShareArea = { canvasSharedArea = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("canvas_share_spot_btn")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(sampleArea.id, canvasSharedArea?.id)
    }

    @Test
    fun `Share button in SavedFavoritesScreen invokes onShareArea`() {
        var favSharedArea: MicroArea? = null
        val quickAccessItem = FavoriteQuickAccessItem(
            area = sampleArea,
            usageCount = 3,
            isPinnedQuickAccess = true,
            availableSpots = 12
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                SavedFavoritesScreen(
                    savedAreas = listOf(sampleArea),
                    userSettings = UserSettings(),
                    isCloudSynced = false,
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onStartNavigation = {},
                    onExploreMap = {},
                    quickAccessFavorites = listOf(quickAccessItem),
                    currentCityName = "Roma",
                    onShareArea = { favSharedArea = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_favorites_list")
            .performScrollToNode(hasTestTag("fav_share_btn_${sampleArea.id}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fav_share_btn_${sampleArea.id}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(sampleArea.id, favSharedArea?.id)
    }
}
