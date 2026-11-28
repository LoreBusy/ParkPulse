package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.model.AvailabilityLevel
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.MicroArea
import com.example.data.model.NearbyGarageRate
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.provider.GlobalCityProvider
import com.example.data.repository.ParkingRepository
import com.example.ui.components.PriceEstimatorSheet
import com.example.ui.components.StreetAvailabilityListView
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ParkingViewModel
import com.example.util.ParkingFuelCostComparator
import com.example.util.ParkingPriceEstimator
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ReportFullAndFuelCostComparisonTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    private val centralPaidArea = MicroArea(
        id = "central_paid_lot",
        name = "Piazza Vittorio (Blu)",
        streetName = "Piazza Vittorio Emanuele II",
        latitude = 41.8948,
        longitude = 12.5045,
        distanceMeters = 550,
        radiusMeters = 50,
        baselineAvailability = 76,
        blueLineTariff = "1,50 €/h",
        whiteLineSpots = 0,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.5f,
        normY = 0.5f
    )

    private val suburbanFreeArea = MicroArea(
        id = "suburban_free_lot",
        name = "Parcheggio Scambiatore Gratis",
        streetName = "Via Tiburtina 120",
        latitude = 41.9085,
        longitude = 12.5280,
        distanceMeters = 2600,
        radiusMeters = 60,
        baselineAvailability = 85,
        blueLineTariff = "0,00 €/h (Strisce Bianche)",
        whiteLineSpots = 18,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.7f,
        normY = 0.3f
    )

    private val saturatedCheapArea = MicroArea(
        id = "saturated_lot",
        name = "Vicolo Stretto",
        streetName = "Via Mamiani 14",
        latitude = 41.8965,
        longitude = 12.5030,
        distanceMeters = 450,
        radiusMeters = 35,
        baselineAvailability = 15,
        blueLineTariff = "1,00 €/h",
        whiteLineSpots = 0,
        ztlZoneName = "Fuori ZTL",
        isZtlBoundary = false,
        cleaningSchedule = "",
        normX = 0.4f,
        normY = 0.5f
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
        try {
            WorkManager.initialize(context, Configuration.Builder().build())
        } catch (_: Exception) {
        }
    }

    private fun weekdayMiddayEpochMs(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome"))
        cal.set(Calendar.YEAR, 2026)
        cal.set(Calendar.MONTH, Calendar.NOVEMBER)
        cal.set(Calendar.DAY_OF_MONTH, 18) // Wednesday
        cal.set(Calendar.HOUR_OF_DAY, 11)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Test
    fun repositoryReportLotFull_updatesOccupancyMapAndCrowdConsensusAndAwardsPoints() {
        val repository = ParkingRepository()
        repository.selectCity(GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" })
        val target = repository.microAreas.value.first()
        val initialPoints = repository.userProfile.value.points

        val result = repository.reportLotFull(target.id, context)

        assertEquals(ParkingOccupancyStatus.FULL, result.status)
        assertTrue(result.virtualPointsAwarded >= 35)
        assertTrue(repository.userProfile.value.points > initialPoints)

        val updatedArea = repository.microAreas.value.find { it.id == target.id }
        assertNotNull(updatedArea)
        assertEquals(AvailabilityLevel.LOW, updatedArea!!.availabilityLevel)
        assertEquals(ParkingOccupancyStatus.FULL.availabilityPercent, updatedArea.baselineAvailability)

        val report = repository.crowdSourcedVacancyReports.value[target.id]
        assertNotNull(report)
        assertEquals(ParkingOccupancyStatus.FULL, report!!.status)
        assertEquals(1, report.reportCount)
        assertEquals(1, report.fullReportCount)
    }

    @Test
    fun repositoryApplyRemoteOccupancyReports_integratesCrowdReportsIntoMainMap() {
        val repository = ParkingRepository()
        repository.selectCity(GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" })
        val target = repository.microAreas.value.last()

        val incoming = CrowdSourcedVacancyReport(
            areaId = target.id,
            areaName = target.name,
            status = ParkingOccupancyStatus.FULL,
            reportedAvailabilityPercent = 12,
            reportCount = 4,
            fullReportCount = 3,
            reporterName = "Marco R.",
            timestampEpochMs = System.currentTimeMillis() + 5_000L,
            isCloudSynced = true
        )

        repository.applyRemoteOccupancyReports(listOf(incoming))

        val syncedArea = repository.microAreas.value.find { it.id == target.id }
        assertNotNull(syncedArea)
        assertEquals(12, syncedArea!!.baselineAvailability)
        assertEquals(AvailabilityLevel.LOW, syncedArea.availabilityLevel)
        assertEquals(4, repository.crowdSourcedVacancyReports.value[target.id]?.reportCount)
    }

    @Test
    fun viewModelReportParkingLotFull_updatesUiStateAndToast() {
        val repository = ParkingRepository()
        repository.selectCity(GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "rome" })
        val viewModel = ParkingViewModel(repository = repository)
        val area = repository.microAreas.value.first()

        viewModel.selectMicroArea(area)
        viewModel.reportParkingLotFull(area, context)

        val state = viewModel.currentUiState
        val crowdReport = state.crowdSourcedVacancyReports[area.id]
        assertNotNull(crowdReport)
        assertEquals(ParkingOccupancyStatus.FULL, crowdReport!!.status)
        assertTrue(state.toastMessage?.contains("PIENO") == true)
    }

    @Test
    fun fuelCostComparator_calculatesDistanceScaledCostsAcrossFuelTypes() {
        val petrolRoundTrip = ParkingFuelCostComparator.estimateTravelFuelCost(
            distanceMeters = 5000,
            fuelType = VehicleFuelType.PETROL,
            roundTrip = true
        )
        val petrolOneWay = ParkingFuelCostComparator.estimateTravelFuelCost(
            distanceMeters = 5000,
            fuelType = VehicleFuelType.PETROL,
            roundTrip = false
        )
        val electricRoundTrip = ParkingFuelCostComparator.estimateTravelFuelCost(
            distanceMeters = 5000,
            fuelType = VehicleFuelType.ELECTRIC,
            roundTrip = true
        )

        assertTrue(petrolRoundTrip.estimatedFuelCostEur > petrolOneWay.estimatedFuelCostEur)
        assertEquals("L", petrolRoundTrip.unitLabel)
        assertEquals("kWh", electricRoundTrip.unitLabel)
        assertTrue(petrolRoundTrip.travelDistanceKm > 10.0)
    }

    @Test
    fun fuelCostComparator_ranksFreeSpotAboveMoreExpensiveOptionsForLongStay() {
        val origin = LatLng(41.8980, 12.5020)
        val comparisons = ParkingFuelCostComparator.compareLocationsCostEffectiveness(
            origin = origin,
            areas = listOf(centralPaidArea, suburbanFreeArea, saturatedCheapArea),
            durationMinutes = 360, // 6 hours
            fuelType = VehicleFuelType.HYBRID,
            vehiclePermit = VehiclePermitType.NONE,
            roundTrip = true,
            startEpochMs = weekdayMiddayEpochMs()
        )

        assertEquals(3, comparisons.size)
        val best = comparisons.first()
        assertEquals(suburbanFreeArea.id, best.area.id)
        assertTrue(best.isBestValue)
        assertEquals(0.0, best.estimatedParkingFeeEur, 0.01)
        assertTrue(best.savingsVsCostliestEur > 5.0)
        assertTrue(comparisons.last().area.id == saturatedCheapArea.id)
    }

    @Test
    fun fuelCostComparator_calculatesGarageFuelPlusParkingBreakdownWithDailyCap() {
        val origin = LatLng(41.9009, 12.5020)
        val garage = NearbyGarageRate(
            id = "garage_test_1",
            name = "Garage Giolitti Test",
            address = "Via Giolitti 20",
            latitude = 41.8990,
            longitude = 12.5040,
            distanceMeters = 350,
            hourlyRateEur = 4.0,
            dailyMaxEur = 20.0,
            availableSpotsEstimate = 14
        )

        val twoHours = ParkingFuelCostComparator.compareGarageWithFuelCost(
            origin = origin,
            garage = garage,
            durationHours = 2.0,
            fuelType = VehicleFuelType.PETROL,
            roundTrip = true
        )
        val cappedTenHours = ParkingFuelCostComparator.compareGarageWithFuelCost(
            origin = origin,
            garage = garage,
            durationHours = 10.0,
            fuelType = VehicleFuelType.PETROL,
            roundTrip = true
        )

        assertEquals(8.0, twoHours.estimatedParkingFeeEur, 0.01)
        assertEquals(20.0, cappedTenHours.estimatedParkingFeeEur, 0.01)
        assertEquals(
            twoHours.estimatedFuelCostEur + twoHours.estimatedParkingFeeEur,
            twoHours.totalCombinedCostEur,
            0.02
        )
    }

    @Test
    fun streetAvailabilityListView_rendersReportFullAndFuelBadgeAndInvokesCallback() {
        var reportedFullAreaId: String? = null
        val crowdReports = mapOf(
            centralPaidArea.id to CrowdSourcedVacancyReport(
                areaId = centralPaidArea.id,
                areaName = centralPaidArea.name,
                status = ParkingOccupancyStatus.FULL,
                reportedAvailabilityPercent = 15,
                reportCount = 3,
                fullReportCount = 3,
                reporterName = "Driver",
                timestampEpochMs = System.currentTimeMillis(),
                isCloudSynced = false
            )
        )
        val comparisons = ParkingFuelCostComparator.compareLocationsCostEffectiveness(
            origin = LatLng(41.9009, 12.5020),
            areas = listOf(centralPaidArea, suburbanFreeArea),
            durationMinutes = 120,
            fuelType = VehicleFuelType.HYBRID,
            startEpochMs = weekdayMiddayEpochMs()
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                StreetAvailabilityListView(
                    microAreas = listOf(centralPaidArea, suburbanFreeArea),
                    favoriteIds = emptySet(),
                    onSelectArea = {},
                    onToggleFavorite = {},
                    onReportDeparture = {},
                    onRegisterParkedStay = {},
                    crowdSourcedReports = crowdReports,
                    onReportLotFull = { area -> reportedFullAreaId = area.id },
                    locationCostComparisons = comparisons
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("street_availability_list")
            .performScrollToNode(hasTestTag("area_card_${centralPaidArea.id}"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("list_crowd_report_badge_${centralPaidArea.id}", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Segnalato PIENO", substring = true, useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("list_fuel_cost_badge_${centralPaidArea.id}", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("street_availability_list")
            .performScrollToNode(hasTestTag("btn_list_report_full_${centralPaidArea.id}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_list_report_full_${centralPaidArea.id}")
            .performClick()

        composeTestRule.waitForIdle()
        assertEquals(centralPaidArea.id, reportedFullAreaId)
    }

    @Test
    fun priceEstimatorSheet_displaysFuelComparisonAndHandlesToggleAndSelection() {
        var selectedAreaId = centralPaidArea.id
        var roundTripToggleClicks = 0
        val areas = listOf(centralPaidArea, suburbanFreeArea)
        val comparisons = ParkingFuelCostComparator.compareLocationsCostEffectiveness(
            origin = LatLng(41.9009, 12.5020),
            areas = areas,
            durationMinutes = 240,
            fuelType = VehicleFuelType.PETROL,
            roundTrip = true,
            startEpochMs = weekdayMiddayEpochMs()
        )
        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 240,
            startEpochMs = weekdayMiddayEpochMs(),
            area = centralPaidArea,
            vehiclePermit = VehiclePermitType.NONE
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PriceEstimatorSheet(
                    estimate = estimate,
                    currentDurationMinutes = 240,
                    selectedArea = centralPaidArea,
                    availableAreas = areas,
                    historicalTariffs = emptyList(),
                    vehiclePermit = VehiclePermitType.NONE,
                    onDurationChange = {},
                    onAreaChange = { selectedAreaId = it.id },
                    onApplyToMeter = {},
                    onSaveEstimate = {},
                    onStartNavigation = {},
                    onDismiss = {},
                    locationCostComparisons = comparisons,
                    vehicleFuelType = VehicleFuelType.PETROL,
                    isRoundTripFuel = true,
                    onToggleRoundTripFuel = { roundTripToggleClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("fuel_parking_cost_comparison_section")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("combined_fuel_plus_parking_total")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_round_trip_fuel")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("btn_select_cost_effective_${suburbanFreeArea.id}")
            .performScrollTo()
            .performClick()

        composeTestRule.waitForIdle()
        assertEquals(1, roundTripToggleClicks)
        assertEquals(suburbanFreeArea.id, selectedAreaId)
    }
}
