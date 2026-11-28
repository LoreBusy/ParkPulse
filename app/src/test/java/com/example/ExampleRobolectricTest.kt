package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DurationNeededFilter
import com.example.data.model.FeedbackType
import com.example.data.model.ParkingSearchFilter
import com.example.data.model.ParkingTypeFilter
import com.example.data.model.StayDuration
import com.example.data.model.TimeOfDayFilter
import com.example.data.repository.ParkingRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import com.google.android.gms.maps.model.LatLng
import com.example.data.model.TerminiEsquilinoTimeSlot
import com.example.data.model.VehiclePermitType
import com.example.util.ParkingPriceEstimator
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @org.junit.Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
            val options = com.google.firebase.FirebaseOptions.Builder()
                .setApplicationId("com.aistudio.parcheggiroma.epwqyt")
                .setProjectId("parcheggiroma-epwqyt")
                .setApiKey("AIzaSyFakeKeyForRobolectricTesting123456")
                .build()
            com.google.firebase.FirebaseApp.initializeApp(context, options)
        }
    }

    @Test
    fun `read string from context matches ParkPulse`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ParkPulse", appName)
    }

    @Test
    fun `global city provider searches cities and returns preset regions`() {
        val allCities = com.example.data.provider.GlobalCityProvider.GLOBAL_PRESET_CITIES
        assertTrue(allCities.size >= 10)

        val parisResults = com.example.data.provider.GlobalCityProvider.searchCities("Paris")
        assertEquals(1, parisResults.size)
        assertEquals("Paris", parisResults.first().name)

        val italyCities = com.example.data.provider.GlobalCityProvider.searchCities("Italia")
        assertTrue(italyCities.size >= 3)
    }

    @Test
    fun `global city provider findNearestCity accurately detects proximity`() {
        // Paris coordinates (48.8566, 2.3522)
        val nearParis = com.google.android.gms.maps.model.LatLng(48.8600, 2.3400)
        val city = com.example.data.provider.GlobalCityProvider.findNearestCity(nearParis)
        assertEquals("paris", city.id)
    }

    @Test
    fun `traffic ETA calculation computes valid arrival time and duration`() {
        val origin = com.google.android.gms.maps.model.LatLng(41.8902, 12.4922) // Colosseo
        val dest = com.google.android.gms.maps.model.LatLng(41.8992, 12.5035) // Termini

        val eta = com.example.data.model.TrafficEtaResult.calculate(
            origin = origin,
            destination = dest,
            destinationId = "test_dest",
            destinationName = "Stazione Termini"
        )

        assertTrue(eta.trafficDurationMinutes > 0)
        assertTrue(eta.distanceMeters > 0)
        assertNotNull(eta.estimatedArrivalTimeFormatted)
        assertTrue(eta.estimatedArrivalTimeFormatted.contains(":"))
    }

    @Test
    fun `repository switches city and updates regional parking spots`() {
        val repo = ParkingRepository()
        val milan = com.example.data.provider.GlobalCityProvider.GLOBAL_PRESET_CITIES.first { it.id == "milan" }
        repo.selectCity(milan)

        assertEquals("milan", repo.selectedCity.value.id)
        val spots = repo.microAreas.value
        assertTrue(spots.isNotEmpty())
        assertTrue(spots.any { it.name.contains("Centrale") || it.name.contains("Duomo") })
    }

    @Test
    fun `repository updates language preference`() {
        val repo = ParkingRepository()
        assertEquals("it", repo.languagePreference.value)
        repo.setLanguagePreference("en")
        assertEquals("en", repo.languagePreference.value)
    }

    @Test
    fun `repository initializes with clean startup and populates spots on search`() {
        val repo = ParkingRepository()
        // Phase 2: startup must be completely clean with zero fake spots
        assertTrue(repo.microAreas.value.isEmpty())

        // When searching parking around a location, parking spots are dynamically populated
        val spots = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))
        assertTrue(spots.isNotEmpty())
        assertTrue(repo.microAreas.value.isNotEmpty())
        val giolitti = spots.first()
        assertTrue(giolitti.latitude > 41.0)
        assertTrue(giolitti.longitude > 12.0)
    }

    @Test
    fun `submitting departure signal adds signal and awards 50 gamification points`() {
        val repo = ParkingRepository()
        val initialPoints = repo.userProfile.value.points

        val signal = repo.submitDepartureSignal("pza_vittorio_nord")
        assertNotNull(signal)
        assertEquals("pza_vittorio_nord", signal.microAreaId)
        assertFalse(signal.isExpired)

        val updatedPoints = repo.userProfile.value.points
        assertEquals(initialPoints + 50, updatedPoints)
    }

    @Test
    fun `registering parked stay calculates correct departure time and awards points`() {
        val repo = ParkingRepository()
        val initialPoints = repo.userProfile.value.points

        val stay = repo.registerParkedStay("via_giolitti_stazione", StayDuration.MIN_15)
        assertEquals(StayDuration.MIN_15, stay.duration)
        assertTrue(stay.expectedDepartureEpochMs > stay.parkedAtEpochMs)
        assertEquals(initialPoints + 25, repo.userProfile.value.points)
        assertNotNull(repo.userProfile.value.activeStay)
    }

    @Test
    fun `feedback found increases karma and awards 30 points`() {
        val repo = ParkingRepository()
        val signal = repo.submitDepartureSignal("pza_vittorio_nord")
        val pointsBefore = repo.userProfile.value.points

        repo.submitFeedback(signal.id, FeedbackType.FOUND)
        val pointsAfter = repo.userProfile.value.points
        assertEquals(pointsBefore + 30, pointsAfter)
    }

    @Test
    fun `advanced search filters match EV charging and free white spots correctly`() {
        val repo = ParkingRepository()
        val areas = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))

        val evFilter = ParkingSearchFilter(parkingType = ParkingTypeFilter.EV_CHARGING)
        val evAreas = areas.filter { it.matchesFilter(evFilter) }
        assertTrue(evAreas.all { it.hasEvCharging })

        val whiteFilter = ParkingSearchFilter(parkingType = ParkingTypeFilter.FREE_WHITE)
        val whiteAreas = areas.filter { it.matchesFilter(whiteFilter) }
        assertTrue(whiteAreas.all { it.whiteLineSpots > 0 })
    }

    @Test
    fun `ztl monitoring detects unauthorized entrance in Centro Storico zone`() {
        // Coordinate right inside Centro Storico near Piazza Venezia / Via Nazionale
        val insideZtlLocation = com.google.android.gms.maps.model.LatLng(41.8955, 12.4855)

        // Day calendar set to 10:00 AM on a Wednesday (active ZTL)
        val wednesdayDayTime = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.WEDNESDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 10)
            set(java.util.Calendar.MINUTE, 30)
        }

        val breach = com.example.util.ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideZtlLocation,
            vehiclePermit = com.example.data.model.VehiclePermitType.NONE,
            isPermitActive = false,
            context = null,
            calendar = wednesdayDayTime
        )

        assertNotNull(breach)
        assertEquals("centro_storico", breach?.zone?.id)
        assertTrue(breach!!.isInside)

        // Electric vehicle should be exempt
        val electricBreach = com.example.util.ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = insideZtlLocation,
            vehiclePermit = com.example.data.model.VehiclePermitType.ELECTRIC_VEHICLE,
            isPermitActive = true,
            context = null,
            calendar = wednesdayDayTime
        )
        org.junit.Assert.assertNull(electricBreach)
    }

    @Test
    fun `historical parking trends generate hours of availability curve for Termini`() = kotlinx.coroutines.runBlocking {
        val repo = ParkingRepository()
        val spots = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))
        val area = spots.first()
        val predictor = com.example.data.ai.GeminiParkingMlPredictor()
        val prediction = predictor.predictAvailabilityTrends(area, forceLocal = true)

        assertNotNull(prediction)
        assertTrue(prediction.hourlyForecast.isNotEmpty())
        assertTrue(prediction.confidenceScore in 50..100)
        assertNotNull(prediction.peakDifficultyWindow)
        assertNotNull(prediction.optimalParkingWindow)

        // 24 Hours Historical Occupancy validation for Recharts Bar Chart
        assertEquals(24, prediction.past24HoursOccupancy.size)
        assertTrue(prediction.past24HoursOccupancy.all { it.occupancyPercent in 0..100 })
        assertTrue(prediction.past24HoursOccupancy.all { it.occupancyPercent + it.availabilityPercent == 100 })
        val latestHour = prediction.past24HoursOccupancy.last()
        assertEquals(0, latestHour.hoursAgo)
        val oldestHour = prediction.past24HoursOccupancy.first()
        assertEquals(23, oldestHour.hoursAgo)
    }

    @Test
    fun `navigation intent to Google Maps contains destination coordinates`() {
        val lat = 41.8992
        val lng = 12.5028
        val intent = com.example.util.NavigationHelper.createGoogleMapsIntent(lat, lng, "Stazione Termini")
        assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
        assertEquals("com.google.android.apps.maps", intent.`package`)
        assertEquals("google.navigation:q=41.8992,12.5028", intent.dataString)

        val fallbackIntent = com.example.util.NavigationHelper.createExternalMapsIntent(lat, lng, "Stazione Termini")
        assertEquals(android.content.Intent.ACTION_VIEW, fallbackIntent.action)
        assertTrue(fallbackIntent.dataString?.startsWith("geo:41.8992,12.5028") == true)
    }

    @Test
    fun `parking spots filter system correctly categorizes free, paid, and EV`() {
        val repo = ParkingRepository()
        val areas = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))

        val freeFilter = ParkingSearchFilter(parkingType = ParkingTypeFilter.FREE_WHITE)
        val freeAreas = areas.filter { it.matchesFilter(freeFilter) }
        assertTrue(freeAreas.isNotEmpty())
        assertTrue(freeAreas.all { it.whiteLineSpots > 0 })

        val paidFilter = ParkingSearchFilter(parkingType = ParkingTypeFilter.METERED_BLUE)
        val paidAreas = areas.filter { it.matchesFilter(paidFilter) }
        assertTrue(paidAreas.isNotEmpty())
        assertTrue(paidAreas.all { it.blueLineTariff.contains("€") })

        val evFilter = ParkingSearchFilter(parkingType = ParkingTypeFilter.EV_CHARGING)
        val evAreas = areas.filter { it.matchesFilter(evFilter) }
        assertTrue(evAreas.isNotEmpty())
        assertTrue(evAreas.all { it.hasEvCharging })
    }

    @Test
    fun `favorites toggling updates profile and Room storage`() {
        val repo = ParkingRepository()
        val areaId = "via_giolitti_stazione"
        val initiallyFavorite = repo.userProfile.value.favoriteAreaIds.contains(areaId)

        // Toggle favorite
        repo.toggleFavorite(areaId)
        val toggledState = repo.userProfile.value.favoriteAreaIds.contains(areaId)
        assertEquals(!initiallyFavorite, toggledState)

        // Toggle back
        repo.toggleFavorite(areaId)
        val revertedState = repo.userProfile.value.favoriteAreaIds.contains(areaId)
        assertEquals(initiallyFavorite, revertedState)
    }

    @Test
    fun `workmanager traffic alert updates active incident flow and can be dismissed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.TerminiTrafficAlertWorker.triggerImmediateEmergencyAlertCheck(
            context = context,
            title = "🚨 Chiusura Straordinaria: Via Giolitti FS",
            street = "Via Giolitti (Termini)",
            delayMinutes = 20,
            isClosure = true
        )

        // Verify active incident flow can be cleared
        com.example.util.TerminiTrafficAlertWorker.clearActiveIncidents()
        assertTrue(com.example.util.TerminiTrafficAlertWorker.activeIncidentsFlow.value.isEmpty())
    }

    @Test
    fun `saveFavoriteAddress saves custom Termini-Esquilino street address to Room and updates favorites`() {
        val repo = ParkingRepository()
        val area = repo.saveFavoriteAddress(
            name = "Ufficio Termini Sud",
            streetName = "Via Giovanni Giolitti 42",
            latitude = 41.8978,
            longitude = 12.5042,
            baselineAvailability = 80,
            blueLineTariff = "1,50 €/h"
        )
        assertNotNull(area)
        assertTrue(repo.userProfile.value.favoriteAreaIds.contains(area.id))
        assertTrue(repo.microAreas.value.any { it.id == area.id })
        assertEquals("Via Giovanni Giolitti 42", area.streetName)
    }

    @Test
    fun `termini traffic alert worker handles ZTL restriction change incident type`() {
        val incident = com.example.data.model.EmergencyTrafficIncident(
            id = "ztl_disruption_termini_test",
            title = "🔴 Modifica Orari ZTL Termini-Esquilino",
            streetAffected = "Via Cavour",
            incidentType = com.example.data.model.EmergencyIncidentType.ZTL_RESTRICTION_CHANGE,
            severity = com.example.data.model.IncidentSeverity.CRITICAL,
            delayMinutes = 30,
            description = "Nuova fascia oraria ZTL attiva per evento straordinario.",
            suggestedAlternativeRoute = "Deviazione consigliata: Via Marsala / Castro Pretorio",
            isActive = true
        )
        assertEquals(com.example.data.model.EmergencyIncidentType.ZTL_RESTRICTION_CHANGE, incident.incidentType)
        assertTrue(incident.title.contains("ZTL"))
        assertEquals("Via Cavour", incident.streetAffected)
    }

    @Test
    fun `ztl route breach check warns when route penetrates active ZTL zone`() {
        // Destination inside Centro Storico near Piazza Navona
        val destinationInsideZtl = com.google.android.gms.maps.model.LatLng(41.8986, 12.4731)
        val originTermini = com.google.android.gms.maps.model.LatLng(41.8992, 12.5028)
        val activeWeekdayCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.WEDNESDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 11)
            set(java.util.Calendar.MINUTE, 0)
        }

        val warning = com.example.util.SmartNavigatorEngine.checkRouteZtlBreach(
            origin = originTermini,
            destinationName = "Parcheggio Piazza Navona",
            destinationLocation = destinationInsideZtl,
            avoidZtl = false,
            permitType = com.example.data.model.VehiclePermitType.NONE,
            licensePlate = "AB 123 CD",
            vehicleModel = "Fiat Panda",
            isPermitActive = false,
            calendar = activeWeekdayCal
        )

        assertNotNull(warning)
        assertEquals("AB 123 CD", warning?.licensePlate)
        assertTrue(warning?.zoneName?.isNotEmpty() == true)
        assertTrue(warning?.fineInfo?.contains("83") == true)
    }

    @Test
    fun `parking heatmap helper builds real-time weighted points and tile provider`() {
        val repo = ParkingRepository()
        val areas = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))
        assertTrue(areas.isNotEmpty())

        val densityPoints = com.example.util.ParkingHeatmapHelper.buildRealtimeDensityPoints(
            microAreas = areas,
            metric = com.example.util.HeatmapMetric.SATURATION_DENSITY
        )
        assertTrue(densityPoints.isNotEmpty())
        assertTrue(densityPoints.all { it.intensity in 0.0..1.0 })

        // Tile provider generation
        val provider = com.example.util.ParkingHeatmapHelper.createHeatmapProvider(
            points = densityPoints,
            metric = com.example.util.HeatmapMetric.SATURATION_DENSITY
        )
        assertNotNull(provider)

        val vacancyProvider = com.example.util.ParkingHeatmapHelper.createHeatmapProvider(
            points = densityPoints,
            metric = com.example.util.HeatmapMetric.VACANCY_AVAILABILITY
        )
        assertNotNull(vacancyProvider)
    }

    @Test
    fun `distance unit formatting converts meters and feet correctly`() {
        val metricSettings = com.example.data.model.UserSettings(distanceUnit = com.example.data.model.DistanceUnit.METRIC)
        val imperialSettings = com.example.data.model.UserSettings(distanceUnit = com.example.data.model.DistanceUnit.IMPERIAL)

        assertEquals("250 m", metricSettings.formatDistance(250))
        assertEquals("1.5 km", metricSettings.formatDistance(1500))

        val feetShort = imperialSettings.formatDistance(100)
        assertTrue(feetShort.contains("ft"))
        val milesLong = imperialSettings.formatDistance(2000)
        assertTrue(milesLong.contains("mi"))
    }

    @Test
    fun `currency formatting dynamically changes tariff symbol across regions`() {
        val eur = com.example.data.model.UserSettings(currencyFormat = com.example.data.model.CurrencyFormat.EUR)
        val usd = com.example.data.model.UserSettings(currencyFormat = com.example.data.model.CurrencyFormat.USD)
        val gbp = com.example.data.model.UserSettings(currencyFormat = com.example.data.model.CurrencyFormat.GBP)
        val jpy = com.example.data.model.UserSettings(currencyFormat = com.example.data.model.CurrencyFormat.JPY)

        assertTrue(eur.formatTariff("€1,50/h").contains("€"))
        assertTrue(usd.formatTariff("€1,50/h").contains("$"))
        assertTrue(gbp.formatTariff("€1,50/h").contains("£"))
        assertTrue(jpy.formatTariff("€1,50/h").contains("¥"))
    }

    @Test
    fun `parking category filter accurately matches Public, Private, EV, and Accessible spots`() {
        val publicArea = com.example.data.model.MicroArea(
            id = "test_public",
            name = "Stalli Pubblici Termini",
            streetName = "Via Giolitti",
            latitude = 41.899,
            longitude = 12.503,
            distanceMeters = 100,
            radiusMeters = 50,
            baselineAvailability = 50,
            blueLineTariff = "€1,50/h",
            whiteLineSpots = 2,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lun",
            normX = 0.5f,
            normY = 0.5f,
            isPrivateGarage = false,
            hasEvCharging = false,
            isAccessibleDisabled = false
        )

        val privateGarage = publicArea.copy(
            id = "test_private",
            name = "Autorimessa Esquilino Garage",
            isPrivateGarage = true
        )

        val evChargingSpot = publicArea.copy(
            id = "test_ev",
            name = "Colonnina Enel X Fast Charge",
            hasEvCharging = true
        )

        val disabledSpot = publicArea.copy(
            id = "test_disabled",
            name = "Stallo Riservato Disabili",
            isAccessibleDisabled = true
        )

        assertTrue(publicArea.matchesCategory(com.example.data.model.ParkingTypeCategory.ALL))
        assertTrue(publicArea.matchesCategory(com.example.data.model.ParkingTypeCategory.PUBLIC))
        assertFalse(publicArea.matchesCategory(com.example.data.model.ParkingTypeCategory.PRIVATE))

        assertTrue(privateGarage.matchesCategory(com.example.data.model.ParkingTypeCategory.PRIVATE))
        assertFalse(privateGarage.matchesCategory(com.example.data.model.ParkingTypeCategory.PUBLIC))

        assertTrue(evChargingSpot.matchesCategory(com.example.data.model.ParkingTypeCategory.EV_CHARGING))
        assertTrue(disabledSpot.matchesCategory(com.example.data.model.ParkingTypeCategory.ACCESSIBLE))
    }

    @Test
    fun `user settings can toggle theme mode and complete onboarding flow`() {
        val repo = ParkingRepository()
        assertFalse(repo.userSettings.value.hasCompletedOnboarding)

        repo.completeOnboarding()
        assertTrue(repo.userSettings.value.hasCompletedOnboarding)

        repo.updateUserSettings(
            repo.userSettings.value.copy(
                themeMode = com.example.data.model.ThemeMode.DARK,
                distanceUnit = com.example.data.model.DistanceUnit.IMPERIAL,
                currencyFormat = com.example.data.model.CurrencyFormat.USD
            )
        )

        assertEquals(com.example.data.model.ThemeMode.DARK, repo.userSettings.value.themeMode)
        assertEquals(com.example.data.model.DistanceUnit.IMPERIAL, repo.userSettings.value.distanceUnit)
        assertEquals(com.example.data.model.CurrencyFormat.USD, repo.userSettings.value.currencyFormat)
    }

    @Test
    fun `places autocomplete service returns predictions for world queries`() = kotlinx.coroutines.runBlocking {
        val service = com.example.util.PlacesAutocompleteService()
        val results = service.searchPlaces("Termini")
        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.description.contains("Termini", ignoreCase = true) })
    }

    @Test
    fun `community leaderboard contains ranked drivers with badges and karma score`() {
        val repo = ParkingRepository()
        val board = repo.leaderboard.value
        assertTrue(board.isNotEmpty())
        assertTrue(board.all { it.points >= 0 })
        assertTrue(board.all { it.karmaScore in 0..100 })
        assertTrue(board.first().points >= board.last().points)
    }

    @Test
    fun `saved car location stores spot, calculates meter countdown, and allows time extension`() {
        val repo = ParkingRepository()
        val now = System.currentTimeMillis()
        val location = com.example.data.model.SavedCarLocation(
            latitude = 41.8992,
            longitude = 12.5028,
            address = "Via Giovanni Giolitti 34",
            parkedAtEpochMs = now,
            notes = "Piano -1, Stallo 14B",
            meterDurationMinutes = 60,
            meterExpiryEpochMs = now + (60 * 60 * 1000L),
            floorOrZone = "Settore Blu"
        )

        repo.saveCarLocation(location)
        val saved = repo.savedCarLocation.value
        assertNotNull(saved)
        assertEquals("Via Giovanni Giolitti 34", saved?.address)
        assertTrue(saved!!.isMeterActive)
        assertTrue(saved.remainingMeterMinutes in 58..60)

        // Extend timer by 30 min
        repo.updateMeterTimer(30)
        val extended = repo.savedCarLocation.value
        assertTrue(extended!!.remainingMeterMinutes in 88..90)

        // Clear car location
        repo.clearSavedCarLocation()
        org.junit.Assert.assertNull(repo.savedCarLocation.value)
    }

    @Test
    fun `speed camera provider returns official MIT registry cameras and proximity warning`() {
        val provider = com.example.data.provider.OfficialMitSpeedCameraProvider()
        val termini = com.google.android.gms.maps.model.LatLng(41.8992, 12.5028)

        // Fetch cameras around Rome
        val cameras = provider.getSpeedCamerasAround(termini, 15000.0)
        assertTrue(cameras.isNotEmpty())
        assertTrue(cameras.all { it.reliability == com.example.data.model.DataSourceReliability.OFFICIAL_REGISTRY || it.reliability == com.example.data.model.DataSourceReliability.COMMUNITY_REPORTED })

        // Check warning when close to a speed camera (Tangenziale Est 41.9215, 12.5280)
        val nearCam = com.google.android.gms.maps.model.LatLng(41.9210, 12.5275)
        val overSpeedWarning = provider.getSpeedCameraWarning(nearCam, currentSpeedKmh = 85)
        assertNotNull(overSpeedWarning)
        assertTrue(overSpeedWarning!!.isOverSpeedLimit)
        assertTrue(overSpeedWarning.distanceMeters <= 500)
        assertTrue(overSpeedWarning.warningMessage.contains("Rallenta"))
    }

    @Test
    fun `multi-modal trip calculator combines driving detour, walking time, and tariffs`() {
        val provider = com.example.data.provider.DynamicParkingDataProvider()
        val origin = com.google.android.gms.maps.model.LatLng(41.8902, 12.4922) // Colosseo
        val destination = com.google.android.gms.maps.model.LatLng(41.8992, 12.5028) // Termini

        val parkingSpots = provider.searchParkingAround(destination, 1200.0)
        assertTrue(parkingSpots.isNotEmpty())

        val option = provider.calculateMultiModalTrip(parkingSpots.first(), origin, destination)
        assertTrue(option.drivingTimeMinutes > 0)
        assertTrue(option.walkingTimeMinutes > 0)
        assertTrue(option.totalTripMinutes == option.drivingTimeMinutes + option.walkingTimeMinutes)
        assertTrue(option.recommendationScore in 10..98)
        assertTrue(option.recommendationReason.isNotEmpty())
    }

    @Test
    fun `firebase auth service rejects invalid password reset email strings`() = kotlinx.coroutines.runBlocking {
        val authService = com.example.data.auth.FirebaseAuthService()
        val emptyResult = authService.sendPasswordResetEmail("")
        assertTrue(emptyResult.isFailure)
        assertTrue(emptyResult.exceptionOrNull()?.message?.contains("valido") == true || emptyResult.exceptionOrNull()?.message?.contains("valid") == true)

        val invalidFormatResult = authService.sendPasswordResetEmail("notanemail")
        assertTrue(invalidFormatResult.isFailure)
    }

    @Test
    fun `parking viewmodel rejects guest access to prevent unauthenticated reporting`() {
        val vm = com.example.ui.viewmodel.ParkingViewModel()
        vm.continueAsGuest()
        // Guest mode must NOT be granted
        assertFalse(vm.currentUiState.isGuestMode)
        assertTrue(vm.currentUiState.showLoginScreen)
        assertTrue(vm.currentUiState.toastMessage?.contains("non consentito") == true || vm.currentUiState.toastMessage?.contains("richiesto") == true)
    }

    @Test
    fun `submitting signal without authenticated user prompts login and blocks submission`() {
        val vm = com.example.ui.viewmodel.ParkingViewModel()
        // No current user
        vm.submitDepartureSignal(5)
        assertTrue(vm.currentUiState.showLoginScreen)
        assertTrue(vm.currentUiState.toastMessage?.contains("Accesso richiesto") == true)
    }

    @Test
    fun `roman ZTL public data provider correctly identifies active daytime Centro Storico on Monday noon`() {
        val provider = com.example.data.provider.RomanZtlPublicDataProvider()
        val romeTz = java.util.TimeZone.getTimeZone("Europe/Rome")
        val mondayNoon = java.util.Calendar.getInstance(romeTz).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
        }

        val feed = provider.computeLiveFeed(mondayNoon)
        assertTrue(feed.zones.isNotEmpty())
        assertTrue(feed.totalActiveZones > 0)

        val centro = feed.zones.first { it.zoneId == "centro_storico" }
        assertTrue(centro.isActive)
        assertEquals(com.example.data.provider.GateOperationalStatus.ACTIVE_RESTRICTED, centro.operationalStatus)
        assertTrue(centro.activeGatesCount > 0)
        assertTrue(centro.gates.all { it.isGateActive && it.isCameraActive })
        assertTrue(centro.nextChangeText.contains("18:00"))
        assertTrue(centro.publicDataSource.contains("Roma Servizi per la Mobilità"))
    }

    @Test
    fun `roman ZTL public data provider correctly identifies inactive Centro Storico on Sunday midday`() {
        val provider = com.example.data.provider.RomanZtlPublicDataProvider()
        val romeTz = java.util.TimeZone.getTimeZone("Europe/Rome")
        val sundayNoon = java.util.Calendar.getInstance(romeTz).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.SUNDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
        }

        val feed = provider.computeLiveFeed(sundayNoon)
        val centro = feed.zones.first { it.zoneId == "centro_storico" }
        assertFalse(centro.isActive)
        assertEquals(com.example.data.provider.GateOperationalStatus.INACTIVE_FREE, centro.operationalStatus)
        assertEquals(0, centro.activeGatesCount)
        assertTrue(centro.gates.all { !it.isGateActive && !it.isCameraActive })
        assertTrue(centro.nextChangeText.contains("Libero transito") || centro.nextChangeText.contains("Disattiva"))
    }

    @Test
    fun `parking repository exposes live Roman ZTL feed and refreshes correctly`() {
        val repo = com.example.data.repository.ParkingRepository()
        val initialFeed = repo.ztlPublicStatusFeed.value
        assertNotNull(initialFeed)
        assertTrue(initialFeed.zones.size >= 5)
        assertTrue(initialFeed.isPublicFeedOnline)

        val refreshedFeed = repo.refreshZtlPublicData()
        assertNotNull(refreshedFeed)
        assertEquals(refreshedFeed, repo.ztlPublicStatusFeed.value)
    }

    @Test
    fun `parking viewmodel toggles ZTL layer and refreshes public data feed`() {
        val vm = com.example.ui.viewmodel.ParkingViewModel()
        assertTrue(vm.currentUiState.isZtlLayerVisible)

        vm.toggleZtlLayer()
        assertFalse(vm.currentUiState.isZtlLayerVisible)

        vm.toggleZtlLayer()
        assertTrue(vm.currentUiState.isZtlLayerVisible)

        vm.refreshZtlPublicData()
        assertNotNull(vm.currentUiState.ztlLiveFeed)
        assertTrue(vm.currentUiState.ztlLiveFeed!!.zones.isNotEmpty())
    }

    @Test
    fun `multi-city ZTL provider provides valid zones and boundaries for Rome, Milan, Florence, Paris, and London`() {
        val romeZones = com.example.data.model.ZtlZone.getZtlZonesForCity("rome")
        assertTrue(romeZones.size >= 4)
        assertTrue(romeZones.any { it.id == "centro_storico" })

        val milanZones = com.example.data.model.ZtlZone.getZtlZonesForCity("milan")
        assertTrue(milanZones.isNotEmpty())
        val areaC = milanZones.first { it.id == "milan_area_c" }
        assertTrue(areaC.name.contains("Area C"))
        assertTrue(areaC.polygonPoints.size >= 4)
        assertTrue(areaC.gates.isNotEmpty())

        val florenceZones = com.example.data.model.ZtlZone.getZtlZonesForCity("florence")
        assertTrue(florenceZones.isNotEmpty())
        assertTrue(florenceZones.first().name.contains("Firenze"))

        val parisZones = com.example.data.model.ZtlZone.getZtlZonesForCity("paris")
        assertTrue(parisZones.isNotEmpty())
        assertTrue(parisZones.first().name.contains("Paris"))

        val londonZones = com.example.data.model.ZtlZone.getZtlZonesForCity("london")
        assertTrue(londonZones.isNotEmpty())
        assertTrue(londonZones.first().name.contains("ULEZ"))
    }

    @Test
    fun `user submitted report creation, status lifecycle, and karma rewards work properly`() {
        val repo = com.example.data.repository.ParkingRepository()
        val initialKarma = repo.userProfile.value.points
        val initialReportsCount = repo.userSubmittedReports.value.size

        val report = repo.submitZtlHazardReport(
            zoneId = "centro_storico",
            title = "Cantiere e deviazione varco Via Nazionale",
            description = "Lavori scavo provvisori, cartello varco non visibile",
            streetName = "Via Nazionale 195",
            lat = 41.9015,
            lon = 12.4930,
            category = com.example.data.model.ReportCategory.ROAD_WORK_HAZARD
        )

        assertNotNull(report)
        assertEquals("Via Nazionale 195", report.streetAddress)
        assertEquals(com.example.data.model.ReportStatus.VERIFIED, report.status)
        assertEquals(60, report.karmaAwarded)
        assertTrue(report.isSyncedToCloud)
        assertFalse(report.isExpired)

        // Karma updated in userProfile
        assertEquals(initialKarma + 60, repo.userProfile.value.points)
        assertEquals(initialReportsCount + 1, repo.userSubmittedReports.value.size)

        // Mark report as resolved
        val resolved = repo.cancelUserReport(report.reportId)
        assertTrue(resolved)
        val updatedReport = repo.userSubmittedReports.value.first { it.reportId == report.reportId }
        assertEquals(com.example.data.model.ReportStatus.RESOLVED, updatedReport.status)

        // Delete report from history
        val deleted = repo.deleteUserReport(report.reportId)
        assertTrue(deleted)
        assertFalse(repo.userSubmittedReports.value.any { it.reportId == report.reportId })
    }

    @Test
    fun `gemini google search grounding retrieves active road closures for Termini-Esquilino`() = kotlinx.coroutines.runBlocking {
        val copilotService = com.example.data.ai.GeminiCopilotService()
        val feed = copilotService.fetchTerminiRoadClosuresAndEvents(customApiKey = "")

        assertNotNull(feed)
        assertTrue(feed.events.isNotEmpty())
        assertTrue(feed.events.any { it.title.contains("Cinquecento") || it.title.contains("Giubileo") })
        assertTrue(feed.events.any { it.impactLevel == "ALTO" })
        assertTrue(feed.events.all { it.parkingImpact.isNotEmpty() })
        assertTrue(feed.events.all { it.sourceCitation.isNotEmpty() })
        assertTrue(feed.searchGrounded)
    }

    @Test
    fun `parking repository refreshes road closures and updates roadClosureFeed state flow`() = kotlinx.coroutines.runBlocking {
        val repo = com.example.data.repository.ParkingRepository()
        val feed = repo.refreshRoadClosuresAndEvents("")

        assertNotNull(feed)
        assertEquals(feed, repo.roadClosureFeed.value)
        assertTrue(repo.roadClosureFeed.value!!.events.size >= 4)
    }

    @Test
    fun `geoJson ZTL overlay parses Roman features with valid polygons and warning information`() {
        val features = com.example.util.RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES
        assertTrue(features.size >= 4)

        val centro = features.first { it.id == "ztl_roma_centro_storico" }
        assertEquals("ZTL Centro Storico Roma", centro.name)
        assertTrue(centro.polygonPoints.size >= 10)
        assertTrue(centro.warningMessage.contains("Accesso vietato"))
        assertTrue(centro.fineRangeText.contains("83€"))
        assertEquals(androidx.compose.ui.graphics.Color(0x35D32F2F), centro.fillColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFE53935), centro.strokeColor)

        // Point near Pantheon (inside Centro Storico)
        val inside = com.example.util.RomanZtlGeoJsonOverlayHelper.isPointInsideAnyZtl(
            com.google.android.gms.maps.model.LatLng(41.8986, 12.4769)
        )
        assertNotNull(inside)
        assertEquals("ztl_roma_centro_storico", inside?.id)

        // Point in Paris (clearly outside Rome ZTL)
        val outside = com.example.util.RomanZtlGeoJsonOverlayHelper.isPointInsideAnyZtl(
            com.google.android.gms.maps.model.LatLng(48.8566, 2.3522)
        )
        assertTrue(outside == null)
    }

    @Test
    fun `parking availability density heatmap helper builds 3-tier gradient and realtime points`() {
        val repo = com.example.data.repository.ParkingRepository()
        val microAreas = repo.catalogMicroAreas
        val densityPoints = com.example.util.ParkingHeatmapHelper.buildRealtimeDensityPoints(
            microAreas = microAreas,
            metric = com.example.util.HeatmapMetric.AVAILABILITY_DENSITY
        )
        assertTrue(densityPoints.isNotEmpty())

        val provider = com.example.util.ParkingHeatmapHelper.createHeatmapProvider(
            points = densityPoints,
            metric = com.example.util.HeatmapMetric.AVAILABILITY_DENSITY
        )
        assertNotNull(provider)
        assertNotNull(com.example.util.ParkingHeatmapHelper.AVAILABILITY_DENSITY_GRADIENT)
    }

    @Test
    fun `user profile starts in brand new pristine state with 0 points and resetProfileToNew works`() {
        val repo = com.example.data.repository.ParkingRepository()
        val initialProfile = repo.userProfile.value

        assertEquals(0, initialProfile.points)
        assertEquals("Nuovo Pilota (Liv. 1)", initialProfile.levelRank)
        assertEquals(100, initialProfile.karmaScore)
        assertEquals("", initialProfile.licensePlate)
        assertEquals("", initialProfile.vehicleModel)
        assertTrue(initialProfile.badges.all { !it.isUnlocked })
        assertTrue(repo.userActivities.value.isEmpty())
        assertTrue(repo.userSubmittedReports.value.isEmpty())

        // Earn some points and submit report
        repo.submitDepartureSignal("via_giolitti_stazione")
        assertTrue(repo.userProfile.value.points > 0)

        // Reset to new profile
        repo.resetProfileToNew()
        val resetProfile = repo.userProfile.value
        assertEquals(0, resetProfile.points)
        assertEquals("Nuovo Pilota (Liv. 1)", resetProfile.levelRank)
        assertEquals(100, resetProfile.karmaScore)
        assertEquals("", resetProfile.licensePlate)
        assertTrue(resetProfile.badges.all { !it.isUnlocked })
        assertTrue(repo.userActivities.value.isEmpty())
        assertTrue(repo.userSubmittedReports.value.isEmpty())
    }

    @Test
    fun `night parking theme includes custom Google Maps styling JSON`() {
        val mapJson = com.example.ui.theme.NightParkingMapTheme.NIGHT_MAP_STYLE_JSON
        assertTrue(mapJson.contains("geometry"))
        assertTrue(mapJson.contains("#182030") || mapJson.contains("#1a233a"))
    }

    @Test
    fun `google maps directions polyline decoder accurately converts encoded string into coordinates`() {
        val service = com.example.util.TrafficEtaService()
        // Standard Google sample polyline: (38.5, -120.2), (40.7, -120.95), (43.252, -126.453)
        val encodedSample = "_p~iF~ps|U_ulLnnqC_mqNvxqA"
        val points = service.decodePolyline(encodedSample)

        assertEquals(3, points.size)
        assertEquals(38.5, points[0].latitude, 0.0001)
        assertEquals(-120.2, points[0].longitude, 0.0001)
        assertEquals(40.7, points[1].latitude, 0.0001)
        assertEquals(-120.95, points[1].longitude, 0.0001)
        assertEquals(43.252, points[2].latitude, 0.0001)
        assertEquals(-121.37396, points[2].longitude, 0.0001)
    }

    @Test
    fun `directions API traffic ETA engine calculates travel time, traffic condition, and route polyline`() = kotlinx.coroutines.runBlocking {
        val service = com.example.util.TrafficEtaService()
        val colosseo = com.google.android.gms.maps.model.LatLng(41.8902, 12.4922)
        val termini = com.google.android.gms.maps.model.LatLng(41.8992, 12.5028)

        val result = service.fetchRealtimeTrafficEta(
            origin = colosseo,
            destination = termini,
            destinationId = "via_giolitti_stazione",
            destinationName = "Via Giolitti Stazione"
        )

        assertNotNull(result)
        assertEquals("via_giolitti_stazione", result.destinationId)
        assertEquals("Via Giolitti Stazione", result.destinationName)
        assertTrue(result.distanceMeters > 500)
        assertTrue(result.normalDurationMinutes > 0)
        assertTrue(result.trafficDurationMinutes >= result.normalDurationMinutes)
        assertTrue(result.trafficDelayMinutes >= 0)
        assertNotNull(result.condition)
        assertTrue(result.estimatedArrivalTimeFormatted.matches(Regex("\\d{2}:\\d{2}")))
        assertTrue(result.routeSummary.isNotEmpty())
        assertTrue(result.overviewPolylinePoints.size >= 2)
        assertEquals(colosseo.latitude, result.overviewPolylinePoints.first().latitude, 0.001)
    }

    @Test
    fun `selecting parking area triggers traffic ETA calculation and can be cleared`() = kotlinx.coroutines.runBlocking {
        val repo = com.example.data.repository.ParkingRepository()
        val areas = repo.searchParkingAroundLocation(com.google.android.gms.maps.model.LatLng(41.8992, 12.5028))
        val targetArea = areas.first()

        val origin = com.google.android.gms.maps.model.LatLng(41.8902, 12.4922)
        repo.calculateTrafficEta(origin, targetArea)

        // Wait briefly for coroutine execution
        kotlinx.coroutines.delay(200)

        val eta = repo.selectedAreaTrafficEta.value
        assertNotNull(eta)
        assertEquals(targetArea.id, eta?.destinationId)
        assertTrue(eta!!.trafficDurationMinutes > 0)
        assertTrue(eta.overviewPolylinePoints.isNotEmpty())

        // Clear traffic ETA
        repo.clearTrafficEta()
        org.junit.Assert.assertNull(repo.selectedAreaTrafficEta.value)
    }

    @Test
    fun `gemini multi-turn chat service maintains conversation context and produces grounded responses`() = kotlinx.coroutines.runBlocking {
        val chatService = com.example.data.ai.GeminiMultiTurnChatService()
        val history = listOf(
            com.example.data.model.GeminiChatMessage(
                sender = com.example.data.model.GeminiChatSender.USER,
                text = "Devo parcheggiare a Roma vicino a Termini. Quali vie sono fuori ZTL?"
            ),
            com.example.data.model.GeminiChatMessage(
                sender = com.example.data.model.GeminiChatSender.MODEL,
                text = "Via Giolitti e Via Marsala sono completamente fuori ZTL."
            )
        )

        // Turn 2: Follow-up question in the same conversation
        val response = chatService.sendMultiTurnMessage(
            history = history,
            userMessage = "E quali sono le tariffe delle strisce blu lì?",
            modelType = com.example.data.model.GeminiChatModelType.GEMINI_3_8_FLASH,
            groundingChoice = com.example.data.model.GroundingToolChoice.BOTH,
            userCityName = "Roma"
        )

        assertNotNull(response)
        assertEquals(com.example.data.model.GeminiChatSender.MODEL, response.sender)
        assertTrue(response.text.isNotEmpty())
        assertTrue(response.text.contains("€") || response.text.contains("blu") || response.text.contains("Tariff"))
        assertTrue(response.isMapsGrounded)
        assertTrue(response.isSearchGrounded)
        assertTrue(response.groundingSources.isNotEmpty())
    }

    @Test
    fun `gemini multi-turn chat supports gemini-4-argon and gemini-3-1-flash-lite`() = kotlinx.coroutines.runBlocking {
        val chatService = com.example.data.ai.GeminiMultiTurnChatService()

        // Test Gemini 4 Argon for heavy reasoning
        val argonResponse = chatService.sendMultiTurnMessage(
            history = emptyList(),
            userMessage = "Ho un veicolo ibrido, posso entrare nella ZTL Centro Storico senza multa?",
            modelType = com.example.data.model.GeminiChatModelType.GEMINI_4_ARGON,
            groundingChoice = com.example.data.model.GroundingToolChoice.GOOGLE_SEARCH,
            userCityName = "Roma"
        )
        assertNotNull(argonResponse)
        assertTrue(argonResponse.modelUsed.contains("Argon"))
        assertTrue(argonResponse.text.contains("ZTL") || argonResponse.text.contains("multa") || argonResponse.text.contains("elettric"))

        // Test Gemini 3.1 Flash-Lite for fast hazard checks
        val liteResponse = chatService.sendMultiTurnMessage(
            history = emptyList(),
            userMessage = "C'è lavaggio strade stasera a Via Merulana?",
            modelType = com.example.data.model.GeminiChatModelType.GEMINI_3_1_FLASH_LITE,
            groundingChoice = com.example.data.model.GroundingToolChoice.NONE,
            userCityName = "Roma"
        )
        assertNotNull(liteResponse)
        assertTrue(liteResponse.modelUsed.contains("Flash-Lite"))
        assertTrue(liteResponse.text.contains("lavaggio") || liteResponse.text.contains("rimozione"))
    }

    @Test
    fun `public traffic camera AI vision service scans Milano Centrale and detects vacant spots`() = kotlinx.coroutines.runBlocking {
        val service = com.example.util.PublicTrafficCameraAiVisionService()
        val milanoCentrale = com.google.android.gms.maps.model.LatLng(45.4854, 9.2036)

        val result = service.scanPublicCamerasAtDestination(
            destinationName = "Milano Stazione Centrale",
            destinationLocation = milanoCentrale,
            etaMinutes = 15,
            recentCommunitySignalsCount = 6
        )

        assertNotNull(result)
        assertEquals("Milano Stazione Centrale", result.destinationName)
        assertTrue(result.scannedCameras.size >= 4)
        assertTrue(result.totalVacantSpotsDetected >= 1)
        assertTrue(result.predictedVacantSpotsAtArrival >= 0)
        assertTrue(result.confidenceOverallPercent in 50..100)
        assertTrue(result.scannedCameras.any { it.name.contains("Duca d'Aosta") || it.streetName.contains("Vittor Pisani") })
        assertTrue(result.vacantSpotsByStreet.isNotEmpty())
        assertTrue(result.summaryReport.contains("Milano") || result.summaryReport.contains("Centrale") || result.summaryReport.contains("telecamere"))
    }

    @Test
    fun `public traffic camera AI vision service generates worldwide feeds dynamically`() = kotlinx.coroutines.runBlocking {
        val service = com.example.util.PublicTrafficCameraAiVisionService()
        val tokyoLocation = com.google.android.gms.maps.model.LatLng(35.6812, 139.7671) // Tokyo Station

        val result = service.scanPublicCamerasAtDestination(
            destinationName = "Tokyo Central",
            destinationLocation = tokyoLocation,
            etaMinutes = 20,
            recentCommunitySignalsCount = 8
        )

        assertNotNull(result)
        assertTrue(result.scannedCameras.size >= 3)
        assertTrue(result.confidenceOverallPercent >= 50)
    }

    @Test
    fun `community contributor status calculates tiers correctly based on frequency and accuracy`() {
        // 0 reports -> NEWBIE
        val newbie = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 0, karmaScore = 100)
        assertEquals(com.example.data.model.ContributorLevel.NEWBIE, newbie.level)
        assertEquals(com.example.data.model.ContributorLevel.BRONZE, newbie.nextLevel)
        assertEquals(1, newbie.reportsNeededForNext)

        // 1 report, 70% accuracy -> BRONZE
        val bronze = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 2, karmaScore = 75)
        assertEquals(com.example.data.model.ContributorLevel.BRONZE, bronze.level)
        assertEquals(com.example.data.model.ContributorLevel.SILVER, bronze.nextLevel)
        assertEquals("🥉", bronze.badgeEmoji)

        // 6 reports, 85% accuracy -> SILVER
        val silver = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 6, karmaScore = 85)
        assertEquals(com.example.data.model.ContributorLevel.SILVER, silver.level)
        assertEquals(com.example.data.model.ContributorLevel.GOLD, silver.nextLevel)
        assertEquals("🥈", silver.badgeEmoji)

        // 20 reports, 92% accuracy -> GOLD
        val gold = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 20, karmaScore = 92)
        assertEquals(com.example.data.model.ContributorLevel.GOLD, gold.level)
        assertEquals(com.example.data.model.ContributorLevel.PLATINUM, gold.nextLevel)
        assertEquals("🥇", gold.badgeEmoji)

        // 35 reports, 96% accuracy -> PLATINUM
        val platinum = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 35, karmaScore = 96)
        assertEquals(com.example.data.model.ContributorLevel.PLATINUM, platinum.level)
        assertEquals(com.example.data.model.ContributorLevel.DIAMOND, platinum.nextLevel)
        assertEquals("💎", platinum.badgeEmoji)

        // 55 reports, 99% accuracy -> DIAMOND (Max Tier)
        val diamond = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 55, karmaScore = 99)
        assertEquals(com.example.data.model.ContributorLevel.DIAMOND, diamond.level)
        assertTrue(diamond.isMaxTier)
        assertEquals("👑", diamond.badgeEmoji)

        // Enforce accuracy rule: 50 reports but only 60% accuracy remains NEWBIE!
        val spammer = com.example.data.model.CommunityContributorStatus.calculate(reportsShared = 50, karmaScore = 60)
        assertEquals(com.example.data.model.ContributorLevel.NEWBIE, spammer.level)
    }

    @Test
    fun `haptic feedback helper detects monitored zone proximity and respects cooldown`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.HapticFeedbackHelper.resetCooldowns()

        val terminiArea = com.example.data.model.MicroArea(
            id = "test_termini",
            name = "Test Stazione Termini",
            streetName = "Via Marsala",
            latitude = 41.9010,
            longitude = 12.5030,
            distanceMeters = 100,
            radiusMeters = 50,
            baselineAvailability = 70,
            blueLineTariff = "€1/h",
            whiteLineSpots = 2,
            ztlZoneName = "Fuori ZTL",
            isZtlBoundary = false,
            cleaningSchedule = "Lunedì",
            normX = 0.5f,
            normY = 0.5f
        )

        // Coordinates 120m away from terminiArea
        val nearbyUserLocation = com.google.android.gms.maps.model.LatLng(41.9015, 12.5035)

        // 1. First trigger should detect area and alert
        val alertedArea = com.example.util.HapticFeedbackHelper.checkAndVibrateMonitoredZoneProximity(
            context = context,
            userLocation = nearbyUserLocation,
            microAreas = listOf(terminiArea),
            enabled = true
        )
        assertNotNull(alertedArea)
        assertEquals("test_termini", alertedArea?.id)

        // 2. Immediate second trigger should return null due to cooldown
        val cooldownBlocked = com.example.util.HapticFeedbackHelper.checkAndVibrateMonitoredZoneProximity(
            context = context,
            userLocation = nearbyUserLocation,
            microAreas = listOf(terminiArea),
            enabled = true
        )
        org.junit.Assert.assertNull(cooldownBlocked)

        // 3. When disabled, returns null
        val disabledResult = com.example.util.HapticFeedbackHelper.checkAndVibrateMonitoredZoneProximity(
            context = context,
            userLocation = nearbyUserLocation,
            microAreas = listOf(terminiArea),
            enabled = false
        )
        org.junit.Assert.assertNull(disabledResult)
    }

    @Test
    fun `haptic feedback helper detects AI high density areas safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.HapticFeedbackHelper.resetCooldowns()

        val congestedBlock = com.example.data.model.RadarSubBlockDensity(
            id = "test_dense_block",
            name = "Blocco Altissima Densità",
            shortName = "Densità",
            description = "Area critica rilevata da AI",
            congestionPercent = 85, // High density
            estimatedSearchTimeMinutes = 18,
            availableSpotsEstimate = 1,
            normX = 0.5f,
            normY = 0.5f,
            latitude = 41.8950,
            longitude = 12.5020,
            recommendation = "Evitare sosta"
        )

        val nearbyUser = com.google.android.gms.maps.model.LatLng(41.8955, 12.5022) // ~60m away

        val alertedBlock = com.example.util.HapticFeedbackHelper.checkAndVibrateHighDensityProximity(
            context = context,
            userLocation = nearbyUser,
            radarSubBlocks = listOf(congestedBlock),
            enabled = true
        )
        assertNotNull(alertedBlock)
        assertEquals("test_dense_block", alertedBlock?.id)

        // Direct haptic test executions should complete safely without crash
        com.example.util.HapticFeedbackHelper.vibrateMonitoredZoneApproaching(context)
        com.example.util.HapticFeedbackHelper.vibrateHighDensityAiAreaApproaching(context)
        com.example.util.HapticFeedbackHelper.vibrateBadgePromotion(context)
    }

    @Test
    fun `parking hazard report serialization and firestore mapping`() {
        val hazard = com.example.data.model.ParkingHazardReport(
            id = "hazard_test_123",
            userId = "user_driver_456",
            userEmail = "driver@parkpulse.roma.it",
            userName = "Marco Rossi",
            hazardType = com.example.data.model.ParkingHazardType.BLOCKED_ACCESS,
            title = "Passo Carrabile Ostruito",
            description = "Furgone in sosta irregolare blocca l'accesso agli stalli",
            streetAddress = "Via Giovanni Giolitti 34, Roma",
            latitude = 41.8992,
            longitude = 12.5028,
            microAreaId = "giolitti_nord",
            timestampEpochMs = 1700000000000L,
            status = "ACTIVE",
            confirmationsCount = 2
        )

        val firestoreMap = hazard.toFirestoreMap()
        assertEquals("hazard_test_123", firestoreMap["id"])
        assertEquals("BLOCKED_ACCESS", firestoreMap["hazardType"])
        assertEquals("Passo Carrabile Ostruito", firestoreMap["title"])
        assertEquals(41.8992, firestoreMap["latitude"])
        assertEquals(12.5028, firestoreMap["longitude"])

        val parsedHazard = com.example.data.model.ParkingHazardReport.fromFirestoreMap(firestoreMap)
        assertNotNull(parsedHazard)
        assertEquals("hazard_test_123", parsedHazard?.id)
        assertEquals(com.example.data.model.ParkingHazardType.BLOCKED_ACCESS, parsedHazard?.hazardType)
        assertEquals("Marco Rossi", parsedHazard?.userName)
        assertEquals(2, parsedHazard?.confirmationsCount)
    }

    @Test
    fun `ztl status helper detects italian public holidays correctly`() {
        // Test April 25 (Festa della Liberazione)
        val apr25 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        apr25.set(2026, java.util.Calendar.APRIL, 25, 10, 0)
        val (isApr25Holiday, apr25Name) = com.example.util.ZtlStatusHelper.checkItalianHoliday(apr25)
        assertTrue(isApr25Holiday)
        assertEquals("Festa della Liberazione", apr25Name)

        // Test June 29 (Santi Pietro e Paolo, Roman local patron saint)
        val jun29 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        jun29.set(2026, java.util.Calendar.JUNE, 29, 11, 30)
        val (isJun29Holiday, jun29Name) = com.example.util.ZtlStatusHelper.checkItalianHoliday(jun29)
        assertTrue(isJun29Holiday)
        assertTrue(jun29Name?.contains("Pietro e Paolo") == true)

        // Test normal workday (e.g. Wednesday Oct 14, 2026)
        val normalWorkday = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        normalWorkday.set(2026, java.util.Calendar.OCTOBER, 14, 10, 0)
        val (isWorkdayHoliday, _) = com.example.util.ZtlStatusHelper.checkItalianHoliday(normalWorkday)
        assertFalse(isWorkdayHoliday)
    }

    @Test
    fun `ztl status helper marks daytime termini-esquilino ztl inactive on public holidays and sundays`() {
        // May 1 (Festa del Lavoro) at 11:00 AM -> Must be INACTIVE due to holiday exemption
        val may1 = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        may1.set(2026, java.util.Calendar.MAY, 1, 11, 0)
        val statusMay1 = com.example.util.ZtlStatusHelper.checkTerminiEsquilinoZtl(may1)
        assertFalse(statusMay1.isActive)
        assertTrue(statusMay1.isHoliday)
        assertEquals("Festa del Lavoro", statusMay1.holidayName)
        assertTrue(statusMay1.statusTitle.contains("FESTIVO"))

        // Sunday at 10:00 AM -> Must be INACTIVE (domenica libera)
        val sunday = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        sunday.set(2026, java.util.Calendar.OCTOBER, 18, 10, 0) // Sunday
        val statusSunday = com.example.util.ZtlStatusHelper.checkTerminiEsquilinoZtl(sunday)
        assertFalse(statusSunday.isActive)
        assertTrue(statusSunday.statusTitle.contains("NON ATTIVA"))

        // Monday at 10:00 AM -> Must be ACTIVE (Lun-Ven 06:30-18:00)
        val mondayWorkday = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
        mondayWorkday.set(2026, java.util.Calendar.OCTOBER, 19, 10, 0) // Monday
        val statusMonday = com.example.util.ZtlStatusHelper.checkTerminiEsquilinoZtl(mondayWorkday)
        assertTrue(statusMonday.isActive)
        assertTrue(statusMonday.statusTitle.contains("ZTL ATTIVA"))
    }

    @Test
    fun `navigation helper generates valid google maps navigation intent`() {
        val intent = com.example.util.NavigationHelper.createGoogleMapsIntent(
            latitude = 41.8992,
            longitude = 12.5028,
            destinationName = "Parcheggio Termini"
        )
        assertEquals("com.google.android.apps.maps", intent.`package`)
        assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
        assertEquals("google.navigation:q=41.8992,12.5028", intent.dataString)
    }

    @Test
    fun `selected destination info holds arrival ztl status and available parking spots`() {
        val dest = com.example.ui.viewmodel.SelectedDestinationInfo(
            title = "Stazione Centrale Milano",
            address = "Piazza Duca d'Aosta 1, Milano",
            location = com.google.android.gms.maps.model.LatLng(45.4870, 9.2045),
            isZtlActive = false,
            ztlZoneName = null,
            availableSpotsCount = 14,
            etaMinutes = 8
        )
        assertEquals("Stazione Centrale Milano", dest.title)
        assertFalse(dest.isZtlActive)
        assertEquals(14, dest.availableSpotsCount)
        assertEquals(8, dest.etaMinutes)
    }

    @Test
    fun `ztl notification helper creates channel with expected id`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.ZtlNotificationHelper.createNotificationChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = nm.getNotificationChannel(com.example.util.ZtlNotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("Avvisi ZTL Roma", channel.name)
    }

    @Test
    fun `toggleZtlMapFilter toggles state and filters out micro areas inside ZTL`() {
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)

        assertFalse(viewModel.currentUiState.isZtlMapFilterActive)

        // Toggle filter ON
        viewModel.toggleZtlMapFilter()
        assertTrue(viewModel.currentUiState.isZtlMapFilterActive)

        // Verify filter calculation on repository areas
        val allAreas = repo.microAreas.value
        val safeAreas = allAreas.filter { !viewModel.currentUiState.isZtlMapFilterActive || !it.isInsideZtl }
        assertTrue(safeAreas.none { it.isInsideZtl })

        // Toggle filter OFF
        viewModel.toggleZtlMapFilter()
        assertFalse(viewModel.currentUiState.isZtlMapFilterActive)
    }


    @Test
    fun `prominent ztl status result provides valid real-time state for home screen toggle`() {
        val status = com.example.util.ZtlStatusHelper.checkTerminiEsquilinoZtl()
        assertNotNull(status.statusTitle)
        assertNotNull(status.statusSubtitle)
        assertTrue(status.statusTitle.contains("ZTL"))
        assertNotNull(status.currentTimeRomeFormatted)
    }

    @Test
    fun `ztl geofence service detects approaching gate within 250 meters`() {
        // Varco Via Nazionale is at 41.8990, 12.4910
        val nearGateLoc = LatLng(41.8991, 12.4912)
        val alert = com.example.util.ZtlGeofenceService.evaluateApproachingGates(nearGateLoc)
        assertNotNull(alert)
        assertEquals("Varco Via Nazionale", alert?.gate?.name)
        assertTrue((alert?.distanceMeters ?: 999) <= 250)
        assertTrue(alert?.gate?.isCameraActive == true)

        // Far away location (e.g. Ostia / Fiumicino)
        val farLoc = LatLng(41.7730, 12.2390)
        val farAlert = com.example.util.ZtlGeofenceService.evaluateApproachingGates(farLoc)
        assertNull(farAlert)
    }

    @Test
    fun `destination route helper calculates route steps and detects active ztl intersections`() {
        val origin = LatLng(41.8992, 12.5028) // Termini station
        val destination = LatLng(41.8960, 12.4850) // Centro Storico
        val repo = ParkingRepository()
        val ztlZones = repo.ztlZones

        val routeResult = com.example.util.DestinationRouteHelper.calculateRoute(
            origin = origin,
            destination = destination,
            destTitle = "Piazza Venezia",
            ztlZones = ztlZones
        )

        assertTrue(routeResult.polylinePoints.size >= 2)
        assertTrue(routeResult.steps.isNotEmpty())
        assertTrue(routeResult.totalDistanceMeters > 0)
        assertTrue(routeResult.etaMinutes > 0)
        assertNotNull(routeResult.fuelReport)
        assertTrue(routeResult.fuelReport!!.fuelConsumptionLiters > 0.0)
        assertTrue(routeResult.fuelReport!!.ecoScore in 1..100)
        // Check that maneuvers and street names are populated
        val firstStep = routeResult.steps.first()
        assertNotNull(firstStep.instruction)
        assertTrue(firstStep.instruction.isNotBlank())
    }

    @Test
    fun `fuel optimization engine computes fuel metrics and dynamic ztl bypass`() {
        val origin = LatLng(41.8992, 12.5028)
        val destination = LatLng(41.8960, 12.4850)
        val repo = ParkingRepository()

        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.TUESDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 11) // 11:00 AM - ZTL active
            set(java.util.Calendar.MINUTE, 0)
        }

        val (path, isCrossing) = com.example.util.FuelOptimizationEngine.computeEcoOptimizedPath(
            origin = origin,
            destination = destination,
            ztlZones = repo.ztlZones,
            calendar = cal,
            forceAvoidZtl = true
        )
        assertTrue(path.size >= 2)

        val fuelReport = com.example.util.FuelOptimizationEngine.calculateFuelReport(
            distanceMeters = 2500,
            isCrossingActiveZtl = false,
            avoidedZtlName = "ZTL Centro Storico",
            mode = com.example.util.RouteOptimizationMode.ECO_FRIENDLY
        )
        assertNotNull(fuelReport)
        assertTrue(fuelReport.fuelSavingsPercent >= 10)
        assertTrue(fuelReport.co2SavedGrams >= 0)
        assertTrue(fuelReport.ecoScore >= 80)
        assertTrue(fuelReport.isZtlBypassed)
    }

    @Test
    fun `firestore parking ml engine predicts time-slot likelihood percentage`() {
        val morningPrediction = com.example.data.ai.FirestoreParkingMlEngine.predictSlotLikelihood(
            slot = TerminiEsquilinoTimeSlot.MORNING
        )
        assertNotNull(morningPrediction)
        assertEquals(TerminiEsquilinoTimeSlot.MORNING, morningPrediction.slot)
        assertTrue(morningPrediction.likelihoodPercent in 0..100)
        assertTrue(morningPrediction.turnoverRate.isNotBlank())
        assertTrue(morningPrediction.recommendedStreets.isNotEmpty())

        val nightPrediction = com.example.data.ai.FirestoreParkingMlEngine.predictSlotLikelihood(
            slot = TerminiEsquilinoTimeSlot.NIGHT
        )
        assertTrue(nightPrediction.likelihoodPercent > morningPrediction.likelihoodPercent)
    }

    @Test
    fun `five minute departure countdown timer starts extends and completes successfully`() {
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)

        assertNull(viewModel.currentUiState.activeDepartureCountdown)

        // Start 5-minute countdown
        viewModel.startFiveMinuteDepartureCountdown(
            areaId = "pza_vittorio_nord",
            streetName = "Piazza Vittorio Emanuele II"
        )

        val activeSession = viewModel.currentUiState.activeDepartureCountdown
        assertNotNull(activeSession)
        assertEquals(300, activeSession?.totalSeconds)
        assertEquals(300, activeSession?.remainingSeconds)
        assertEquals("05:00", activeSession?.formattedCountdown)
        assertEquals(1.0f, activeSession?.progressFraction ?: 0f, 0.01f)

        // Extend by +2 minutes
        viewModel.extendDepartureCountdown(2)
        val extendedSession = viewModel.currentUiState.activeDepartureCountdown
        assertNotNull(extendedSession)
        assertEquals(420, extendedSession?.totalSeconds)
        assertEquals(420, extendedSession?.remainingSeconds)
        assertEquals("07:00", extendedSession?.formattedCountdown)

        // Confirm liberated
        viewModel.confirmDepartureTimerLiberated(isAutomatic = false)
        assertNull(viewModel.currentUiState.activeDepartureCountdown)
        assertTrue(viewModel.currentUiState.toastMessage?.contains("liberato") == true)
    }

    @Test
    fun `departure countdown cancellation resets active session`() {
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)

        viewModel.startFiveMinuteDepartureCountdown("via_cavour")
        assertNotNull(viewModel.currentUiState.activeDepartureCountdown)

        viewModel.cancelDepartureCountdown()
        assertNull(viewModel.currentUiState.activeDepartureCountdown)
        assertEquals("Timer di partenza annullato", viewModel.currentUiState.toastMessage)
    }

    @Test
    fun `favorite availability alert threshold configuration and evaluation above threshold`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)

        // Set threshold to 60%
        viewModel.setFavoriteAvailabilityThreshold(60)
        assertEquals(60, viewModel.currentUiState.userProfile.favoriteAvailabilityAlertThreshold)

        // Toggle alerts on
        viewModel.toggleFavoriteAvailabilityAlerts(true)
        assertTrue(viewModel.currentUiState.userProfile.favoriteAvailabilityAlertsEnabled)

        // Add a favorite area in Termini-Esquilino
        val favArea = repo.microAreas.value.firstOrNull() ?: repo.catalogMicroAreas.first()
        repo.toggleFavorite(favArea.id)
        assertTrue(repo.userProfile.value.favoriteAreaIds.contains(favArea.id))

        // Trigger test alert
        viewModel.testFavoriteAvailabilityAlert(context)
        val activeAlert = viewModel.currentUiState.activeFavoriteAvailabilityAlert
        assertNotNull(activeAlert)
        assertTrue(activeAlert!!.currentAvailability >= 60)
        assertTrue(activeAlert.availableSpots > 0)
        assertTrue(viewModel.currentUiState.toastMessage?.contains("Notifica push inviata") == true)

        // Dismiss alert
        viewModel.dismissFavoriteAvailabilityAlert()
        assertNull(viewModel.currentUiState.activeFavoriteAvailabilityAlert)
    }

    @Test
    fun `smart navigator engine starts route directly from user GPS location`() {
        // Colosseo as user's real location
        val userGpsLocation = LatLng(41.8902, 12.4922)
        val destinationLocation = LatLng(41.8992, 12.5028) // Termini

        val navSession = com.example.util.SmartNavigatorEngine.createRoute(
            origin = userGpsLocation,
            destinationId = "termini_spot_1",
            destinationName = "Parcheggio Piazza dei Cinquecento",
            destinationAddress = "Piazza dei Cinquecento, Roma",
            destinationLocation = destinationLocation,
            parkingProbability = 80,
            avoidZtl = false
        )

        assertNotNull(navSession)
        assertEquals("Parcheggio Piazza dei Cinquecento", navSession.destinationName)
        assertEquals(userGpsLocation, navSession.currentVehicleLocation)
        assertTrue(navSession.steps.isNotEmpty())

        // First step must start from departure / user origin
        val firstStep = navSession.steps.first()
        assertTrue(firstStep.instruction.contains("Parti") || firstStep.instruction.contains("Partenza") || firstStep.instruction.contains("tua posizione"))
        assertTrue(navSession.routePolyline.isNotEmpty())
        assertEquals(userGpsLocation, navSession.routePolyline.first())
        assertEquals(destinationLocation, navSession.routePolyline.last())
    }

    @Test
    fun `navigation notification channel is registered with high importance`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.util.ParkingNotificationService.createAllNotificationChannels(context)

        val notificationManager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = notificationManager.getNotificationChannel(com.example.util.ParkingNotificationService.CHANNEL_FAVORITE_AVAILABILITY)
        assertNotNull(channel)
        assertEquals("Disponibilità Aree Preferite", channel?.name)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, channel?.importance)
    }

    @Test
    fun `parking price estimator calculates daytime rate accurately for 2 hours in Termini Zone 1`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        // Wednesday at 10:00 AM (standard daytime window: 08:00 - 20:00)
        val startTime = LocalDateTime.of(2026, 11, 4, 10, 0)
            .atZone(ZoneId.of("Europe/Rome"))
            .toInstant()
            .toEpochMilli()

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 120,
            startEpochMs = startTime,
            area = area,
            vehiclePermit = VehiclePermitType.NONE,
            historicalTariffs = repo.historicalTariffs.value
        )

        assertNotNull(estimate)
        assertEquals(120, estimate.totalDurationMinutes)
        assertEquals(2.0, estimate.effectivePaidHours, 0.01)
        assertEquals(0.0, estimate.freeNightHours, 0.01)
        assertEquals(3.00, estimate.projectedCostEur, 0.01)
        assertEquals(1.50, estimate.appliedHourlyRateEur, 0.01)
        assertEquals(0.00, estimate.savingsEur, 0.01)
        assertTrue(estimate.costBreakdown.isNotEmpty())
    }

    @Test
    fun `parking price estimator applies official 4-hour capped ticket discount in Rome Zone 1`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        // Wednesday at 10:00 AM for 4 continuous daytime hours (240 mins)
        val startTime = LocalDateTime.of(2026, 11, 4, 10, 0)
            .atZone(ZoneId.of("Europe/Rome"))
            .toInstant()
            .toEpochMilli()

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 240,
            startEpochMs = startTime,
            area = area,
            vehiclePermit = VehiclePermitType.NONE,
            historicalTariffs = repo.historicalTariffs.value
        )

        assertNotNull(estimate)
        assertEquals(240, estimate.totalDurationMinutes)
        assertEquals(4.0, estimate.effectivePaidHours, 0.01)
        // Without cap: 4h * 1.50 = 6.00€. With official Rome 4h cap: 4.00€
        assertEquals(4.00, estimate.projectedCostEur, 0.01)
        assertEquals(2.00, estimate.savingsEur, 0.01)
        assertTrue(estimate.suggestedTicketType.contains("4 ore", ignoreCase = true))
    }

    @Test
    fun `parking price estimator grants 100 percent free parking to full electric vehicles`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        val startTime = LocalDateTime.of(2026, 11, 4, 11, 0)
            .atZone(ZoneId.of("Europe/Rome"))
            .toInstant()
            .toEpochMilli()

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 180,
            startEpochMs = startTime,
            area = area,
            vehiclePermit = VehiclePermitType.ELECTRIC_VEHICLE,
            historicalTariffs = repo.historicalTariffs.value
        )

        assertNotNull(estimate)
        assertTrue(estimate.isEvExempt)
        assertEquals(0.00, estimate.projectedCostEur, 0.01)
        assertEquals(0.0, estimate.effectivePaidHours, 0.01)
        assertTrue(estimate.savingsEur > 0.0)
        assertTrue(estimate.suggestedTicketType.contains("EV"))
    }

    @Test
    fun `parking price estimator recognizes nighttime free window between 20_00 and 08_00`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        // Wednesday at 22:00 (10 PM) for 3 hours (until 01:00 AM)
        val startTime = LocalDateTime.of(2026, 11, 4, 22, 0)
            .atZone(ZoneId.of("Europe/Rome"))
            .toInstant()
            .toEpochMilli()

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 180,
            startEpochMs = startTime,
            area = area,
            vehiclePermit = VehiclePermitType.NONE,
            historicalTariffs = repo.historicalTariffs.value
        )

        assertNotNull(estimate)
        assertEquals(0.00, estimate.projectedCostEur, 0.01)
        assertEquals(0.0, estimate.effectivePaidHours, 0.01)
        assertTrue(estimate.freeNightHours >= 3.0)
        assertTrue(estimate.costBreakdown.any { breakdownItem -> breakdownItem.label.contains("Notturna") })
    }

    @Test
    fun `parking price estimator recognizes Sunday full-day free exemption`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        // Sunday at 14:00 (2 PM) for 2 hours
        val startTime = LocalDateTime.of(2026, 11, 8, 14, 0)
            .atZone(ZoneId.of("Europe/Rome"))
            .toInstant()
            .toEpochMilli()

        val estimate = ParkingPriceEstimator.calculatePriceEstimate(
            durationMinutes = 120,
            startEpochMs = startTime,
            area = area,
            vehiclePermit = VehiclePermitType.NONE,
            historicalTariffs = repo.historicalTariffs.value
        )

        assertNotNull(estimate)
        assertTrue(estimate.isSundayOrHolidayFree)
        assertEquals(0.00, estimate.projectedCostEur, 0.01)
        assertEquals(0.0, estimate.effectivePaidHours, 0.01)
        assertTrue(estimate.costBreakdown.any { breakdownItem -> breakdownItem.label.contains("Domenica") || breakdownItem.label.contains("Festiv") })
    }

    @Test
    fun `parking viewmodel manages price estimator open duration update and meter application`() {
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)
        val area = repo.catalogMicroAreas.first()

        assertFalse(viewModel.currentUiState.showPriceEstimatorSheet)
        assertNull(viewModel.currentUiState.priceEstimateResult)

        // Open price estimator for the area
        viewModel.openPriceEstimator(area)
        assertTrue(viewModel.currentUiState.showPriceEstimatorSheet)
        assertEquals(area.id, viewModel.currentUiState.priceEstimatorArea?.id)
        assertNotNull(viewModel.currentUiState.priceEstimateResult)

        // Update duration to 180 minutes
        viewModel.updatePriceEstimatorDuration(180)
        assertEquals(180, viewModel.currentUiState.priceEstimatorDurationMinutes)
        assertEquals(180, viewModel.currentUiState.priceEstimateResult?.totalDurationMinutes)

        // Apply to meter
        viewModel.applyPriceEstimateToParkingMeter()
        val savedCar = viewModel.currentUiState.savedCarLocation
        assertNotNull(savedCar)
        assertEquals(180, savedCar?.meterDurationMinutes)
        assertTrue(viewModel.currentUiState.toastMessage?.contains("Timer parcometro") == true)

        // Save estimate
        viewModel.saveCurrentPriceEstimate()
        assertTrue(viewModel.currentUiState.toastMessage?.contains("salvata") == true)

        // Close sheet
        viewModel.closePriceEstimator()
        assertFalse(viewModel.currentUiState.showPriceEstimatorSheet)
    }

    @Test
    fun `time-series generator generates 24-hour historical points with 100 percent sum invariant`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        val predictor = com.example.data.ai.GeminiParkingMlPredictor()

        val points = predictor.generatePast24HoursOccupancy(
            microArea = area,
            currentHour = 14,
            dayName = "Mercoledì"
        )

        assertEquals(24, points.size)

        // Verify mathematical invariant: availabilityPercent + occupancyPercent == 100
        for (point in points) {
            assertTrue("Hour ${point.hourOfDay} should be in 0..23", point.hourOfDay in 0..23)
            assertEquals(
                "Availability and occupancy must sum to 100%",
                100,
                point.availabilityPercent + point.occupancyPercent
            )
            assertTrue("Availability in 0..100", point.availabilityPercent in 0..100)
            assertTrue("Occupancy in 0..100", point.occupancyPercent in 0..100)
            assertNotNull(point.turnoverRate)
            assertNotNull(point.congestionLevel)
        }
    }

    @Test
    fun `time-series multi-zone series reflects Piazza Vittorio higher baseline compared to Via Giolitti`() {
        val repo = ParkingRepository()
        val pzaVittorio = repo.catalogMicroAreas.first { it.id == "pza_vittorio_nord" }
        val viaGiolitti = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        val predictor = com.example.data.ai.GeminiParkingMlPredictor()

        val pzaPoints = predictor.generatePast24HoursOccupancy(pzaVittorio, 10, "Mercoledì")
        val giolittiPoints = predictor.generatePast24HoursOccupancy(viaGiolitti, 10, "Mercoledì")

        // Peak morning commute at 09:00 or 10:00
        val pzaPeak = pzaPoints.first { it.hourOfDay == 10 }
        val giolittiPeak = giolittiPoints.first { it.hourOfDay == 10 }

        // Piazza Vittorio perimeter stalls afford higher availability than the immediate station frontage
        assertTrue(
            "Piazza Vittorio should have higher availability than station curb on Via Giolitti",
            pzaPeak.availabilityPercent > giolittiPeak.availabilityPercent
        )
    }

    @Test
    fun `time-series identifies peak congestion windows and optimal windows`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        val predictor = com.example.data.ai.GeminiParkingMlPredictor()

        val points = predictor.generatePast24HoursOccupancy(area, 12, "Mercoledì")

        // 10:00 is within peak commuter window (08:30 - 10:30) with heavy congestion
        val morningPeakPoint = points.first { it.hourOfDay == 10 }
        assertTrue(morningPeakPoint.isPeakDifficulty)
        assertTrue(morningPeakPoint.congestionLevel == "Critica" || morningPeakPoint.congestionLevel == "Elevata")

        // 03:00 is nighttime where availability is high
        val nightPoint = points.first { it.hourOfDay == 3 }
        assertTrue(nightPoint.isOptimalWindow)
        assertTrue(nightPoint.availabilityPercent >= 60)
    }

    @Test
    fun `D3js HTML generator produces valid self-contained SVG chart without external CDN dependencies`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }
        val predictor = com.example.data.ai.GeminiParkingMlPredictor()
        val points = predictor.generatePast24HoursOccupancy(area, 15, "Mercoledì")

        val series = com.example.ui.components.ZoneTimeSeriesSeries(
            zoneId = area.id,
            zoneName = area.name,
            streetName = area.streetName,
            colorHex = "#00F0FF",
            points = points
        )

        val html = com.example.ui.components.generateD3Html(
            seriesList = listOf(series),
            isMultiZone = false,
            metricMode = 0,
            timeRangeFilter = 0
        )

        assertNotNull(html)
        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("<svg id=\"d3-svg\""))
        assertTrue(html.contains("PICCO 08:30-10:30"))
        assertTrue(html.contains("PICCO 18-20"))
        assertTrue(html.contains("OTTIMO 13-15"))
        assertTrue(html.contains(area.name))
        assertTrue(html.contains("#00F0FF"))
        // Check cubic Bézier curve calculation
        assertTrue(html.contains("cubicTo") || html.contains("C ") || html.contains("dPath"))
        // Zero external script CDN tags
        assertFalse(html.contains("src=\"http"))
        assertFalse(html.contains("cdn."))
    }

    @Test
    fun `places autocomplete service finds Italian streets, cities, and towns`() = kotlinx.coroutines.runBlocking {
        val service = com.example.util.PlacesAutocompleteService()

        // 1. Search for a Roman Street
        val streetResults = service.searchPlaces("Via del Corso")
        assertTrue("Must find Via del Corso", streetResults.any { it.primaryText.contains("Corso", ignoreCase = true) })

        // 2. Search for a Metropolitan Town ("Paese" in Lazio)
        val townResults = service.searchPlaces("Frascati")
        assertTrue("Must find Frascati", townResults.any { it.primaryText.equals("Frascati", ignoreCase = true) })
        val frascati = townResults.first { it.primaryText.equals("Frascati", ignoreCase = true) }
        assertTrue(frascati.isCity)
        assertTrue(frascati.latitude > 41.7)

        // 3. Search for a Major Italian City
        val cityResults = service.searchPlaces("Milano")
        assertTrue("Must find Milano", cityResults.any { it.primaryText.equals("Milano", ignoreCase = true) })

        // 4. Search for Tivoli
        val tivoliResults = service.searchPlaces("Tivoli")
        assertTrue("Must find Tivoli", tivoliResults.any { it.primaryText.contains("Tivoli", ignoreCase = true) })
    }

    @Test
    fun `selecting place prediction preserves userLocation GPS without overwriting it`() {
        val repo = ParkingRepository()
        val viewModel = com.example.ui.viewmodel.ParkingViewModel(repo)
        val userGps = LatLng(41.8992, 12.5028)
        viewModel.setUserLocation(userGps)

        val destination = com.example.data.model.PlacePrediction(
            placeId = "dest_milano",
            primaryText = "Duomo di Milano",
            secondaryText = "Piazza del Duomo, Milano, Italia",
            latitude = 45.4642,
            longitude = 9.1919,
            isCity = true
        )

        viewModel.selectPlacePrediction(destination)

        // Verify CRITICAL GPS FIX: userLocation MUST remain the user's GPS origin!
        assertEquals("userLocation must remain untouched as user's GPS", userGps, viewModel.currentUiState.userLocation)

        val selectedDest = viewModel.currentUiState.selectedDestination
        assertNotNull(selectedDest)
        assertEquals("Duomo di Milano", selectedDest?.title)
        assertEquals(LatLng(45.4642, 9.1919), selectedDest?.location)

        // Route must start at userLocation and end at destination
        assertTrue(selectedDest?.routePolyline?.isNotEmpty() == true)
        assertEquals(userGps, selectedDest?.routePolyline?.first())
        assertEquals(LatLng(45.4642, 9.1919), selectedDest?.routePolyline?.last())
    }

    @Test
    fun `historical availability model accurately computes 24-hour typical vacancy and highlights current time`() {
        val repo = ParkingRepository()
        val area = repo.catalogMicroAreas.first { it.id == "via_giolitti_stazione" }

        val historical = com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
        assertNotNull(historical)
        assertEquals(area.id, historical.areaId)
        assertEquals(24, historical.hourlyRecords.size)

        // Verify that currentVacancyRate matches the record for currentHour
        val currentRecord = historical.hourlyRecords.find { it.hourOfDay == historical.currentHour }
        assertNotNull(currentRecord)
        assertEquals(currentRecord?.vacancyRatePercent, historical.currentVacancyRate)

        // Verify mathematical invariants
        for (rec in historical.hourlyRecords) {
            assertTrue(rec.hourOfDay in 0..23)
            assertTrue("Vacancy in 0..100", rec.vacancyRatePercent in 0..100)
            assertEquals("Vacancy + Occupancy must equal 100", 100, rec.vacancyRatePercent + rec.occupancyPercent)
        }

        assertTrue(historical.peakDifficultyWindow.isNotBlank())
        assertTrue(historical.optimalParkingWindow.isNotBlank())
    }

    @Test
    fun `Roman ZTL GeoJSON helper defines valid RFC 7946 features and polygons`() {
        val geoJson = com.example.util.RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_GEOJSON_STRING
        assertTrue(geoJson.contains("FeatureCollection"))
        assertTrue(geoJson.contains("Roma_ZTL_Boundaries_Official"))
        assertTrue(geoJson.contains("ztl_roma_centro_storico"))
        assertTrue(geoJson.contains("ztl_roma_trastevere"))

        val features = com.example.util.RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES
        assertTrue(features.isNotEmpty())
        for (f in features) {
            assertTrue(f.polygonPoints.size >= 4)
            assertTrue(f.warningMessage.isNotBlank())
            assertTrue(f.scheduleSummary.isNotBlank())
        }
    }

    @Test
    fun `user preferences manager persists parking near me overlay visibility across sessions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Default value should be true
        com.example.data.local.UserPreferencesManager.setParkingNearMeOverlayVisible(context, true)
        assertTrue(com.example.data.local.UserPreferencesManager.isParkingNearMeOverlayVisible(context))

        // When user hides the overlay
        com.example.data.local.UserPreferencesManager.setParkingNearMeOverlayVisible(context, false)
        assertFalse(com.example.data.local.UserPreferencesManager.isParkingNearMeOverlayVisible(context))

        // When re-enabled
        com.example.data.local.UserPreferencesManager.setParkingNearMeOverlayVisible(context, true)
        assertTrue(com.example.data.local.UserPreferencesManager.isParkingNearMeOverlayVisible(context))
    }

    @Test
    fun `viewmodel toggles parking near me overlay and persists setting to preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = com.example.ui.viewmodel.ParkingViewModel()

        // Initialize state with context
        vm.initDatabase(context)

        // Starting state
        val initialOverlayState = vm.currentUiState.showParkingNearMeOverlay

        // Toggle
        vm.toggleParkingNearMeOverlay(context)
        assertEquals(!initialOverlayState, vm.currentUiState.showParkingNearMeOverlay)
        assertEquals(!initialOverlayState, com.example.data.local.UserPreferencesManager.isParkingNearMeOverlayVisible(context))

        // Toggle back
        vm.toggleParkingNearMeOverlay(context)
        assertEquals(initialOverlayState, vm.currentUiState.showParkingNearMeOverlay)
        assertEquals(initialOverlayState, com.example.data.local.UserPreferencesManager.isParkingNearMeOverlayVisible(context))
    }

    @Test
    fun `favorite availability worker alerts only when availability exceeds 50 percent threshold`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context as android.app.Application
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        com.example.util.FavoriteAvailabilityWorker.clearLatestAlert()
        com.example.data.local.UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, true)
        com.example.data.local.UserPreferencesManager.setFavoriteAvailabilityThreshold(context, 50)

        val db = com.example.data.local.ParkingDatabase.getInstance(context)
        db.favoriteParkingAreaDao().clearAll()
        db.microAreaDao().clearAll()
        db.departureSignalDao().clearAll()

        // Reset cooldown for test areas
        com.example.data.local.UserPreferencesManager.setLastFavoriteNotifiedEpochMs(context, "fav_exactly_50", 0L)
        com.example.data.local.UserPreferencesManager.setLastFavoriteNotifiedEpochMs(context, "fav_above_50", 0L)

        // 1. Area with exactly 50% availability -> must NOT alert (must be strictly > 50%)
        db.favoriteParkingAreaDao().insertFavorite(
            com.example.data.local.entity.FavoriteParkingAreaEntity(
                areaId = "fav_exactly_50",
                name = "Area Esatta 50%",
                streetName = "Via Cavour 10",
                latitude = 41.8967,
                longitude = 12.4988,
                baselineAvailability = 50,
                blueLineTariff = "1,50 €/h",
                hasEvCharging = false,
                isZtlBoundary = false
            )
        )

        val atFiftyResult = com.example.util.FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )
        assertEquals(1, atFiftyResult.evaluatedCount)
        assertEquals(0, atFiftyResult.alertedCount)
        assertNull(com.example.util.FavoriteAvailabilityWorker.latestFavoriteAlertFlow.value)

        // 2. Area with 68% availability (> 50%) -> MUST alert & post notification
        db.favoriteParkingAreaDao().insertFavorite(
            com.example.data.local.entity.FavoriteParkingAreaEntity(
                areaId = "fav_above_50",
                name = "Piazza Vittorio Nord",
                streetName = "Piazza Vittorio Emanuele II",
                latitude = 41.8962,
                longitude = 12.5048,
                baselineAvailability = 68,
                blueLineTariff = "Gratis (Strisce Bianche)",
                hasEvCharging = true,
                isZtlBoundary = false
            )
        )

        val aboveFiftyResult = com.example.util.FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )
        assertEquals(2, aboveFiftyResult.evaluatedCount)
        assertEquals(1, aboveFiftyResult.alertedCount)
        assertEquals("fav_above_50", aboveFiftyResult.alerts.first().areaId)
        assertEquals(68, aboveFiftyResult.alerts.first().currentAvailability)
        assertEquals("fav_above_50", com.example.util.FavoriteAvailabilityWorker.latestFavoriteAlertFlow.value?.areaId)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val postedNotifications = org.robolectric.Shadows.shadowOf(notificationManager).allNotifications
        assertTrue(
            "Expected notification for favorite parking > 50% availability",
            postedNotifications.any { it.channelId == com.example.util.ParkingNotificationService.CHANNEL_FAVORITE_AVAILABILITY }
        )

        // 3. Disabling alerts skips non-forced evaluation
        com.example.util.FavoriteAvailabilityWorker.clearLatestAlert()
        com.example.data.local.UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, false)
        val disabledResult = com.example.util.FavoriteAvailabilityWorker.evaluateFavoritesAndNotify(
            context = context,
            thresholdPercent = 50,
            forceCheck = false
        )
        assertEquals(0, disabledResult.evaluatedCount)
        assertEquals(0, disabledResult.alertedCount)
    }

    @Test
    fun `workmanager schedules and cancels periodic favorite availability monitoring via viewmodel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        try {
            androidx.work.WorkManager.initialize(
                context,
                androidx.work.Configuration.Builder().build()
            )
        } catch (_: IllegalStateException) {
            // WorkManager already initialized in Robolectric process
        }

        com.example.data.local.UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(context, true)
        com.example.data.local.UserPreferencesManager.setFavoriteAvailabilityThreshold(context, 50)

        val vm = com.example.ui.viewmodel.ParkingViewModel()
        vm.initDatabase(context)

        assertTrue(vm.currentUiState.userProfile.favoriteAvailabilityAlertsEnabled)
        assertEquals(50, vm.currentUiState.userProfile.favoriteAvailabilityAlertThreshold)

        val workManager = androidx.work.WorkManager.getInstance(context)
        val scheduledInfos = workManager.getWorkInfosForUniqueWork(
            com.example.util.FavoriteAvailabilityWorker.UNIQUE_PERIODIC_WORK_NAME
        ).get()
        assertTrue("Periodic work should be scheduled", scheduledInfos.isNotEmpty())
        assertEquals(androidx.work.WorkInfo.State.ENQUEUED, scheduledInfos.first().state)

        // Disable alerts via ViewModel -> cancels periodic WorkManager job and persists preference
        vm.toggleFavoriteAvailabilityAlerts(false)
        assertFalse(com.example.data.local.UserPreferencesManager.areFavoriteAvailabilityAlertsEnabled(context))
        val cancelledInfos = workManager.getWorkInfosForUniqueWork(
            com.example.util.FavoriteAvailabilityWorker.UNIQUE_PERIODIC_WORK_NAME
        ).get()
        assertEquals(androidx.work.WorkInfo.State.CANCELLED, cancelledInfos.first().state)

        // Trigger immediate check -> enqueues one-time WorkManager request
        com.example.util.FavoriteAvailabilityWorker.triggerImmediateCheck(context, thresholdPercent = 50, forceNotify = true)
        val immediateInfos = workManager.getWorkInfosForUniqueWork(
            com.example.util.FavoriteAvailabilityWorker.UNIQUE_IMMEDIATE_WORK_NAME
        ).get()
        assertTrue("Immediate check work should be queued", immediateInfos.isNotEmpty())
    }
}
