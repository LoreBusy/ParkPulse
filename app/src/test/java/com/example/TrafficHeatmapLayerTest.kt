package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.MicroArea
import com.example.data.model.RadarSubBlockDensity
import com.example.ui.components.TrafficHeatmapLegendPill
import com.example.ui.theme.MyApplicationTheme
import com.example.util.HeatmapMetric
import com.example.util.ParkingHeatmapHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrafficHeatmapLayerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleArea(
        id: String,
        name: String,
        lat: Double,
        lon: Double,
        availability: Int,
        upcomingDepartures: Int = 0
    ) = MicroArea(
        id = id,
        name = name,
        streetName = name,
        latitude = lat,
        longitude = lon,
        distanceMeters = 200,
        radiusMeters = 55,
        baselineAvailability = availability,
        blueLineTariff = "€1.50/h",
        whiteLineSpots = 4,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "Lun 06:00-07:30",
        normX = 0.5f,
        normY = 0.5f,
        upcomingDeparturesCount = upcomingDepartures
    )

    @Test
    fun `identifyHighDemandParkingZones ranks congested hubs and excludes calm areas`() {
        val criticalArea = sampleArea("hub_1", "Centro Affari", 45.4642, 9.1900, availability = 18, upcomingDepartures = 3)
        val moderateHighArea = sampleArea("hub_2", "Corso Garibaldi", 45.4720, 9.1840, availability = 44)
        val calmArea = sampleArea("hub_3", "Parco Nord", 45.5150, 9.1920, availability = 85)

        val nearbyBlock = RadarSubBlockDensity(
            id = "blk_1",
            name = "Nodo Centro",
            shortName = "Centro",
            description = "Nodo congestionato centro",
            latitude = 45.4645,
            longitude = 9.1905,
            congestionPercent = 92,
            estimatedSearchTimeMinutes = 14,
            availableSpotsEstimate = 2,
            ztlStatusNote = "Fuori ZTL",
            recommendation = "Garage Sotterraneo",
            normX = 0.5f,
            normY = 0.5f
        )

        val incident = EmergencyTrafficIncident(
            id = "inc_1",
            title = "Chiusura Cantiere",
            streetAffected = "Centro Affari",
            incidentType = com.example.data.model.EmergencyIncidentType.STREET_CLOSURE,
            severity = com.example.data.model.IncidentSeverity.CRITICAL,
            delayMinutes = 18,
            description = "Lavori stradali",
            suggestedAlternativeRoute = "Usa tangenziale"
        )

        val highDemand = ParkingHeatmapHelper.identifyHighDemandParkingZones(
            microAreas = listOf(calmArea, moderateHighArea, criticalArea),
            radarSubBlocks = listOf(nearbyBlock),
            activeIncidents = listOf(incident)
        )

        assertEquals(2, highDemand.size)
        assertEquals("hub_1", highDemand[0].area.id)
        assertEquals("Critica", highDemand[0].demandLevelIt)
        assertTrue(highDemand[0].trafficIntensityPercent >= 85)
        assertTrue(highDemand[0].estimatedSearchMinutes >= 10)
        assertFalse(highDemand.any { it.area.id == "hub_3" })
    }

    @Test
    fun `traffic density heatmap points concentrate around active city hotspots without remote leakage`() {
        val milanHotspot = sampleArea("mi_1", "Duomo Hub", 45.4642, 9.1900, availability = 15)
        val milanCalm = sampleArea("mi_2", "Lambrate", 45.4850, 9.2360, availability = 82)

        val remoteRomeBlock = RadarSubBlockDensity(
            id = "rm_remote",
            name = "Roma Remote",
            shortName = "Roma",
            description = "Remote congestion hub",
            latitude = 41.9009,
            longitude = 12.5020,
            congestionPercent = 95,
            estimatedSearchTimeMinutes = 16,
            availableSpotsEstimate = 1,
            ztlStatusNote = "ZTL",
            recommendation = "Evita",
            normX = 0.5f,
            normY = 0.5f
        )

        val localMilanBlock = RadarSubBlockDensity(
            id = "mi_local",
            name = "Brera Node",
            shortName = "Brera",
            description = "Local Milan congestion hub",
            latitude = 45.4722,
            longitude = 9.1878,
            congestionPercent = 88,
            estimatedSearchTimeMinutes = 12,
            availableSpotsEstimate = 3,
            ztlStatusNote = "Area C",
            recommendation = "Parcheggio Garibaldi",
            normX = 0.5f,
            normY = 0.5f
        )

        val points = ParkingHeatmapHelper.buildRealtimeDensityPoints(
            microAreas = listOf(milanHotspot, milanCalm),
            metric = HeatmapMetric.TRAFFIC_DENSITY,
            radarSubBlocks = listOf(remoteRomeBlock, localMilanBlock)
        )

        assertTrue(points.size >= 12)
        val milanRefPoint = com.google.maps.android.heatmaps.WeightedLatLng(
            com.google.android.gms.maps.model.LatLng(45.4642, 9.1900),
            1.0
        ).point
        assertFalse(
            "Traffic heatmap must exclude remote Rome block (>25km away)",
            points.any { kotlin.math.abs(it.point.y - milanRefPoint.y) > 0.005 }
        )
        assertTrue(points.all { it.intensity > 0.0 })

        val tileProvider = ParkingHeatmapHelper.createHeatmapProvider(
            points = points,
            metric = HeatmapMetric.TRAFFIC_DENSITY,
            radius = 48,
            opacity = 0.82
        )
        assertNotNull(tileProvider)
        assertNotNull(ParkingHeatmapHelper.TRAFFIC_DENSITY_GRADIENT)
    }

    @Test
    fun `traffic heatmap legend pill displays zone count and cycles metric on click`() {
        var currentMetric = HeatmapMetric.TRAFFIC_DENSITY

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                TrafficHeatmapLegendPill(
                    metric = currentMetric,
                    highDemandZonesCount = 4,
                    isItalian = true,
                    onCycleMetric = {
                        currentMetric = HeatmapMetric.SATURATION_DENSITY
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("traffic_heatmap_legend_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Traffico Zone Critiche • 4 zone").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_cycle_heatmap_metric").performClick()
        assertEquals(HeatmapMetric.SATURATION_DENSITY, currentMetric)
    }
}
