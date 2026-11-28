package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.CopilotAnalysisResult
import com.example.data.ai.CopilotModelChoice
import com.example.data.ai.GeminiCopilotService
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.messaging.FcmThresholdNotificationHandler
import com.google.firebase.messaging.FirebaseMessaging
import com.example.data.model.RadarSubBlockDensity
import com.example.data.model.DepartureSignal
import com.example.data.model.DepartureSliderMode
import com.example.data.model.DistrictSector
import com.example.data.model.FeedbackType
import com.example.data.model.HazardAlert
import com.example.data.model.MapRendererType
import com.example.data.model.MicroArea
import com.example.data.model.ParkedStay
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.NextHourAiWidgetForecast
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.ParkingSearchFilter
import com.example.data.model.ParkingTypeFilter
import com.example.util.ParkingCostEffectivenessComparison
import com.example.util.ParkingFuelCostComparator
import com.example.util.ParkingSpotShareHelper
import com.example.util.SharedParkingSpotPayload
import com.example.util.TerminiEsquilinoTrafficOverlayState
import com.example.util.TerminiTrafficCongestionOverlayHelper
import com.example.data.model.StayDuration
import com.example.data.model.UserProfile
import com.example.data.model.ViewMode
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlWarningAlert
import com.example.data.model.ZtlZone
import com.example.data.model.UserActivityRecord
import com.example.data.model.UserActivityType
import com.example.data.model.ActiveNavigationSession
import com.example.data.repository.ParkingRepository
import com.example.util.NavigationHelper
import com.example.util.ParkingNotificationService
import com.example.util.SmartNavigatorEngine
import com.example.util.ZtlNotificationHelper
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.example.data.ai.GeminiParkingMlPredictor
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.MlParkingPrediction
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlRouteBreachWarning
import com.example.util.TerminiTrafficAlertWorker
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.ZtlLiveMonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.example.data.auth.FirebaseAuthService
import com.example.data.firestore.FirestoreSyncManager
import com.example.data.model.TrafficEtaResult
import com.example.data.provider.CityRegion
import com.example.data.provider.GlobalCityProvider
import com.example.data.model.UserSettings
import com.example.data.model.PlacePrediction
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ThemeMode
import com.google.firebase.auth.FirebaseUser
import com.example.data.model.SavedCarLocation
import com.example.data.model.SpeedCamera
import com.example.data.model.MultiModalParkingOption
import com.example.data.provider.SpeedCameraWarning
import com.example.data.provider.ZtlLiveStatusFeed
import com.example.data.provider.ZtlZoneLiveStatus
import com.example.data.provider.GateOperationalStatus
import com.example.data.model.UserSubmittedReport
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.RoadClosureEvent
import com.example.data.model.TerminiEsquilinoRoadClosureFeed
import com.example.data.ai.GeminiMultiTurnChatService
import com.example.data.model.GeminiChatMessage
import com.example.data.model.GeminiChatModelType
import com.example.data.model.GeminiChatSender
import com.example.data.model.GroundingToolChoice
import com.example.data.model.ParkingHazardReport
import com.example.data.model.ParkingHazardType
import java.util.UUID
import com.example.util.PublicTrafficCameraAiVisionService
import com.example.util.AiCameraVisionScanResult
import com.example.util.HapticFeedbackHelper
import com.example.util.PublicTrafficCamera
import com.example.util.DestinationRouteHelper
import com.example.util.RouteStep
import com.example.data.model.DepartureCountdownSession
import com.example.data.model.HistoricalTariffRecord
import com.example.data.model.PriceEstimateResult
import com.example.util.ParkingPriceEstimator
import com.example.data.model.FavoriteAvailabilityAlert
import com.example.data.model.FavoriteLowSpotsAlert
import com.example.data.model.FavoriteParkingWidgetSnapshot
import com.example.data.model.FavoriteQuickAccessItem
import com.example.data.model.MonitoredSpotFreedAlert
import com.example.data.model.MultiModalRouteSummary
import com.example.data.model.NavigationTravelMode
import com.example.data.model.SurroundingZoneDecongestionAlert
import com.example.data.model.EcoMobilityChoice
import com.example.data.model.DataSourceReliability
import com.example.data.model.SpeedCameraType
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.GarageRateSortOption
import com.example.data.model.NearbyFavoriteReavailableAlert
import com.example.data.model.NearbyGarageRate
import com.example.util.FavoriteLowSpotsMonitorService
import com.example.util.MultiModalRoutingService
import com.example.util.NearbyGarageRatesService
import com.example.util.ParkingMeterReminderWorker
import com.example.util.PlacesAutocompleteService
import com.example.util.TrafficEtaService
import com.example.data.model.OutdoorParkingWeatherAlert
import com.example.util.LowCarbonPlanningResult
import com.example.util.LowCarbonRoutePlan
import com.example.util.LowCarbonRoutePlanner
import com.example.util.LowCarbonStrategy
import com.example.util.WeatherAlertService
import com.example.data.model.PublicPoiCategory
import com.example.data.model.PublicPoiItem
import com.example.data.model.WazeCommunityRoadAlert
import com.example.data.model.WazeRoadAlertType
import com.example.util.PublicPoiService
import com.example.widget.FavoriteParkingWidgetUpdater

data class SelectedDestinationInfo(
    val title: String,
    val address: String,
    val location: LatLng,
    val isZtlActive: Boolean = false,
    val ztlZoneName: String? = null,
    val availableSpotsCount: Int = 8,
    val etaMinutes: Int = 12,
    val routePolyline: List<LatLng> = emptyList(),
    val turnByTurnSteps: List<RouteStep> = emptyList(),
    val intersectingZtlZones: List<ZtlZone> = emptyList(),
    val isRouteCrossingActiveZtl: Boolean = false,
    val totalDistanceMeters: Int = 1800,
    val fuelReport: com.example.util.FuelEfficiencyReport? = null,
    val multiModalRoutes: Map<NavigationTravelMode, MultiModalRouteSummary> = emptyMap(),
    val selectedTravelMode: NavigationTravelMode = NavigationTravelMode.DRIVE
)

data class InspectedMapPoint(
    val latitude: Double,
    val longitude: Double,
    val addressLabel: String,
    val localityName: String,
    val isInsideActiveZtl: Boolean,
    val ztlZoneName: String? = null,
    val isEmissionBlocked: Boolean = false,
    val emissionWarningText: String? = null,
    val nearbyParkingCount: Int = 0,
    val isResolvingAddress: Boolean = false
)

data class ParkingUiState(
    val viewMode: ViewMode = ViewMode.MAP,
    val mapRendererType: MapRendererType = MapRendererType.GOOGLE_MAPS,
    val routeOptimizationMode: com.example.util.RouteOptimizationMode = com.example.util.RouteOptimizationMode.ECO_FRIENDLY,
    val userLocation: LatLng? = null,
    val selectedDestination: SelectedDestinationInfo? = null,
    val inspectedMapPoint: InspectedMapPoint? = null,
    val isSmartValueSortEnabled: Boolean = false,
    val currentSpeedKmh: Int = 0,
    val isZtlMapFilterActive: Boolean = false,
    val activeDepartureCountdown: DepartureCountdownSession? = null,
    val hasLocationPermission: Boolean = false,
    val microAreas: List<MicroArea> = emptyList(),
    val filteredMicroAreas: List<MicroArea> = emptyList(),
    val savedMicroAreas: List<MicroArea> = emptyList(),
    val allFavorites: List<MicroArea> = emptyList(),
    val activeTrafficIncidents: List<EmergencyTrafficIncident> = emptyList(),
    val activeSignals: List<DepartureSignal> = emptyList(),
    val activeParkedStays: List<ParkedStay> = emptyList(),
    val userProfile: UserProfile = UserProfile(),
    val selectedMicroArea: MicroArea? = null,
    val selectedAreaHistoricalAvailability: com.example.data.model.AreaHistoricalAvailability? = null,
    val searchQuery: String = "",
    val searchFilter: ParkingSearchFilter = ParkingSearchFilter(),
    val showFilterSheet: Boolean = false,
    val showDepartureModal: Boolean = false,
    val departureAreaId: String = "",
    val departureSliderDuration: Int = 5,
    val departureSliderMode: DepartureSliderMode = DepartureSliderMode.FREE_SPOT_WINDOW,
    val showRegisterStayModal: Boolean = false,
    val areaForStayRegistration: MicroArea? = null,
    val signalForFeedback: DepartureSignal? = null,
    val showZtlSheet: Boolean = false,
    val showPrivacyDialog: Boolean = false,
    val showVehiclePermitDialog: Boolean = false,
    val showMlTrendsSheet: Boolean = false,
    val mlPrediction: MlParkingPrediction? = null,
    val mlPredictionIsLoading: Boolean = false,
    val mlTargetArea: MicroArea? = null,
    val pendingZtlRouteBreach: ZtlRouteBreachWarning? = null,
    val copilotQuery: String = "",
    val copilotTargetStreet: String = "Zona Corrente",
    val copilotModel: CopilotModelChoice = CopilotModelChoice.MAPS_GROUNDED_FLASH,
    val copilotIsLoading: Boolean = false,
    val copilotResult: CopilotAnalysisResult? = null,
    val isZtlLayerVisible: Boolean = true,
    val isZtlGeoJsonMonitorEnabled: Boolean = true,
    val ztlMonitorServiceStatus: com.example.util.ZtlMonitorServiceStatus = com.example.util.ZtlMonitorServiceStatus(),
    val showZtlVisibilitySheet: Boolean = false,
    val visibleZtlZoneIds: Set<String> = emptySet(),
    val ztlZones: List<ZtlZone> = emptyList(),
    val selectedZtlZone: ZtlZone? = null,
    val activeZtlWarning: ZtlWarningAlert? = null,
    val activeCongestionAlertSubBlock: RadarSubBlockDensity? = null,
    val activeSpotAvailableAlertSignal: DepartureSignal? = null,
    val activeFavoriteAvailabilityAlert: FavoriteAvailabilityAlert? = null,
    val activeMonitoredSpotFreedAlert: MonitoredSpotFreedAlert? = null,
    val activeSurroundingDecongestionAlert: SurroundingZoneDecongestionAlert? = null,
    val widgetSnapshot: FavoriteParkingWidgetSnapshot = FavoriteParkingWidgetSnapshot(),
    val ztlGates: List<ZtlGate> = emptyList(),
    val hazards: List<HazardAlert> = emptyList(),
    val sectors: List<DistrictSector> = emptyList(),
    val radarSubBlocks: List<RadarSubBlockDensity> = emptyList(),
    val selectedSubBlock: RadarSubBlockDensity? = null,
    val userActivities: List<UserActivityRecord> = emptyList(),
    val filterActivityType: UserActivityType? = null,
    val isOfflineMode: Boolean = false,
    val lastCacheSyncEpochMs: Long = System.currentTimeMillis(),
    val activeNavigation: ActiveNavigationSession? = null,
    val toastMessage: String? = null,
    val selectedCity: CityRegion = GlobalCityProvider.GLOBAL_GPS_DEFAULT_CITY,
    val selectedAreaTrafficEta: TrafficEtaResult? = null,
    val languagePreference: String = "it",
    val currentUser: FirebaseUser? = null,
    val isGuestMode: Boolean = false,
    val showLoginScreen: Boolean = false,
    val showCityPickerSheet: Boolean = false,
    val userSettings: UserSettings = UserSettings(),
    val searchPredictions: List<PlacePrediction> = emptyList(),
    val partialQuerySuggestions: List<com.example.util.PlacesAutocompleteService.PartialQuerySuggestion> = emptyList(),
    val isSearchingPlaces: Boolean = false,
    val selectedCategory: ParkingTypeCategory = ParkingTypeCategory.ALL,
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val showSettingsDialog: Boolean = false,
    val showLeaderboardSheet: Boolean = false,
    val savedCarLocation: SavedCarLocation? = null,
    val showSavedCarSheet: Boolean = false,
    val isSpeedCameraLayerVisible: Boolean = true,
    val speedCameras: List<SpeedCamera> = emptyList(),
    val activeSpeedCameraWarning: SpeedCameraWarning? = null,
    val multiModalParkingOption: MultiModalParkingOption? = null,
    val isMultiModalCalculating: Boolean = false,
    val ztlLiveFeed: ZtlLiveStatusFeed? = null,
    val isRefreshingZtlPublicData: Boolean = false,
    val userReports: List<UserSubmittedReport> = emptyList(),
    val roadClosureFeed: TerminiEsquilinoRoadClosureFeed? = null,
    val isRefreshingRoadClosures: Boolean = false,
    val selectedReportFilter: ReportCategory? = null,
    val showZtlHazardDialog: Boolean = false,
    val chatMessages: List<GeminiChatMessage> = emptyList(),
    val isChatLoading: Boolean = false,
    val selectedChatModel: GeminiChatModelType = GeminiChatModelType.GEMINI_3_8_FLASH,
    val selectedGroundingChoice: GroundingToolChoice = GroundingToolChoice.BOTH,
    val showChatSheet: Boolean = false,
    val aiCameraScanResult: AiCameraVisionScanResult? = null,
    val isAiCameraScanning: Boolean = false,
    val showAiCameraDetailSheet: Boolean = false,
    val showContributorBadgeDialog: Boolean = false,
    val showHazardSubmissionDialog: Boolean = false,
    val parkingHazardReports: List<ParkingHazardReport> = emptyList(),
    val showPriceEstimatorSheet: Boolean = false,
    val priceEstimatorDurationMinutes: Int = 120,
    val priceEstimatorArea: MicroArea? = null,
    val priceEstimateResult: PriceEstimateResult? = null,
    val historicalTariffs: List<HistoricalTariffRecord> = emptyList(),
    val isZenCleanMapMode: Boolean = false,
    val showDepartureSpotAlerts: Boolean = false,
    val isDepartureBannerDismissed: Boolean = true,
    val showParkingNearMeOverlay: Boolean = true,
    val activeWeatherAlert: OutdoorParkingWeatherAlert? = null,
    val isWeatherBannerDismissed: Boolean = false,
    val isLoadingWeather: Boolean = false,
    val weatherErrorMessage: String? = null,
    val lowCarbonPlans: List<LowCarbonRoutePlan> = emptyList(),
    val activeLowCarbonPlan: LowCarbonRoutePlan? = null,
    val showLowCarbonPlanner: Boolean = false,
    val quickAccessFavorites: List<FavoriteQuickAccessItem> = emptyList(),
    val activeFavoriteLowSpotsAlert: FavoriteLowSpotsAlert? = null,
    val selectedTravelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
    val selectedAreaMultiModalRoutes: Map<NavigationTravelMode, MultiModalRouteSummary> = emptyMap(),
    val selectedAreaTravelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
    val isLoadingMultiModalRoutes: Boolean = false,
    val isTerminiTrafficOverlayEnabled: Boolean = true,
    val terminiTrafficOverlay: TerminiEsquilinoTrafficOverlayState = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(),
    val nearbyGarages: List<NearbyGarageRate> = emptyList(),
    val isLoadingNearbyGarages: Boolean = false,
    val showGarageComparisonOverlay: Boolean = false,
    val garageRateSortOption: GarageRateSortOption = GarageRateSortOption.CHEAPEST,
    val selectedCompareGarageIds: Set<String> = emptySet(),
    val activeNearbyFavoriteReavailableAlert: NearbyFavoriteReavailableAlert? = null,
    val lastSharedSpotPayload: SharedParkingSpotPayload? = null,
    val incomingSharedSpotAlert: SharedParkingSpotPayload? = null,
    val publicPois: List<PublicPoiItem> = emptyList(),
    val selectedPoiCategory: PublicPoiCategory = PublicPoiCategory.PARKING,
    val isLoadingPois: Boolean = false,
    val selectedPublicPoi: PublicPoiItem? = null,
    val wazeRoadAlerts: List<WazeCommunityRoadAlert> = emptyList(),
    val activeWazeAlertWarning: WazeCommunityRoadAlert? = null,
    val isNavFollowCameraEnabled: Boolean = true,
    val isPredictedOccupancyLayerVisible: Boolean = false,
    val predictedHorizonMinutes: Int = 30,
    val firestoreHistoricalTrendsByArea: Map<String, com.example.data.model.AreaHistoricalAvailability> = emptyMap(),
    val twoHourOccupancyForecasts: List<com.example.util.AreaTwoHourOccupancyForecast> = emptyList(),
    val crowdSourcedVacancyReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
    val isRoundTripFuelCost: Boolean = true,
    val customFuelUnitPriceEur: Double? = null,
    val locationCostComparisons: List<ParkingCostEffectivenessComparison> = emptyList(),
    val nextHourAiWidgetForecast: NextHourAiWidgetForecast? = null
)

data class EcoSavingsSummary(
    val estimatedEuroSaved: Double,
    val co2SavedGrams: Int,
    val ztlFinesAvoidedCount: Int,
    val minutesSaved: Int
)

class ParkingViewModel(
    val repository: ParkingRepository = ParkingRepository(),
    val authService: FirebaseAuthService = FirebaseAuthService(),
    private val copilotService: GeminiCopilotService = GeminiCopilotService(),
    private val mlPredictor: GeminiParkingMlPredictor = GeminiParkingMlPredictor(),
    private val multiTurnChatService: GeminiMultiTurnChatService = GeminiMultiTurnChatService(),
    private val cameraVisionService: PublicTrafficCameraAiVisionService = PublicTrafficCameraAiVisionService(),
    private val weatherAlertService: WeatherAlertService = WeatherAlertService(),
    private val multiModalRoutingService: MultiModalRoutingService = MultiModalRoutingService(),
    private val nearbyGarageRatesService: NearbyGarageRatesService = NearbyGarageRatesService(),
    private val publicPoiService: PublicPoiService = PublicPoiService()
) : ViewModel() {

    private var lastHeavyGpsRefreshLocation: LatLng? = null
    private var lastOffRouteRerouteEpochMs: Long = 0L

    private fun isMapsKeyConfigured(): Boolean {
        return try {
            val key = com.example.BuildConfig.MAPS_API_KEY
            key.isNotBlank() && !key.contains("Placeholder", ignoreCase = true)
        } catch (e: Exception) {
            false
        }
    }

    @Volatile
    private var appContext: Context? = null

    private val _uiState = MutableStateFlow(
        ParkingUiState(
            mapRendererType = MapRendererType.GOOGLE_MAPS,
            ztlGates = repository.ztlGates,
            ztlZones = repository.ztlZones,
            hazards = repository.romanHazards,
            sectors = repository.sectors,
            radarSubBlocks = repository.radarSubBlocks,
            leaderboard = repository.leaderboard.value,
            currentUser = authService.currentUser
        )
    )

    val uiState: StateFlow<ParkingUiState> = combine(
        _uiState,
        repository.microAreas,
        repository.activeSignals,
        repository.activeParkedStays,
        repository.userProfile,
        repository.isOfflineMode,
        repository.lastCacheSyncEpochMs,
        repository.userActivities
    ) { args: Array<Any> ->
        val state = args[0] as ParkingUiState
        @Suppress("UNCHECKED_CAST")
        val areas = args[1] as List<MicroArea>
        @Suppress("UNCHECKED_CAST")
        val signals = args[2] as List<DepartureSignal>
        @Suppress("UNCHECKED_CAST")
        val stays = args[3] as List<ParkedStay>
        val profile = args[4] as UserProfile
        val offline = args[5] as Boolean
        val lastSync = args[6] as Long
        @Suppress("UNCHECKED_CAST")
        val activities = args[7] as List<UserActivityRecord>

        val filteredRaw = computeFilteredMicroAreas(areas, state)
        val filtered = OutdoorParkingWeatherAlert.applyWeatherImpactToMicroAreas(
            areas = filteredRaw,
            weatherAlert = state.activeWeatherAlert
        )

        val allFavs = areas.filter { profile.favoriteAreaIds.contains(it.id) }
        val saved = OutdoorParkingWeatherAlert.applyWeatherImpactToMicroAreas(
            areas = allFavs.filter { it.matchesFilter(state.searchFilter) && it.matchesCategory(state.selectedCategory) },
            weatherAlert = state.activeWeatherAlert
        )

        val currentSelected = state.selectedMicroArea?.let { sel ->
            areas.find { it.id == sel.id }?.let { area ->
                state.activeWeatherAlert?.adjustAreaAvailability(area) ?: area
            }
        }

        val favoriteEntitiesById = repository.favoriteEntities.value.associateBy { it.areaId }
        val quickAccessItems = allFavs.map { favArea ->
            val entity = favoriteEntitiesById[favArea.id]
            val freeSpots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(favArea, signals)
            FavoriteQuickAccessItem(
                area = favArea,
                availableSpots = freeSpots,
                usageCount = entity?.usageCount ?: 0,
                isPinnedQuickAccess = entity?.isPinnedQuickAccess ?: false,
                quickCategory = entity?.quickCategory ?: "Preferito",
                lowSpotsAlertEnabled = (entity?.lowSpotsAlertEnabled ?: true) && !profile.mutedLowSpotsAreaIds.contains(favArea.id),
                lastUsedEpochMs = entity?.lastUsedEpochMs ?: 0L
            )
        }.sortedWith(
            compareByDescending<FavoriteQuickAccessItem> { it.isPinnedQuickAccess }
                .thenByDescending { it.usageCount }
                .thenByDescending { it.lastUsedEpochMs }
        )

        state.copy(
            microAreas = areas,
            filteredMicroAreas = filtered,
            savedMicroAreas = saved,
            allFavorites = allFavs,
            quickAccessFavorites = quickAccessItems,
            activeSignals = signals,
            activeParkedStays = stays,
            userProfile = profile,
            selectedMicroArea = currentSelected,
            isOfflineMode = offline,
            lastCacheSyncEpochMs = lastSync,
            radarSubBlocks = repository.radarSubBlocks,
            userActivities = activities
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        _uiState.value
    )

    fun computeFilteredMicroAreas(
        areas: List<MicroArea> = repository.microAreas.value,
        state: ParkingUiState = _uiState.value
    ): List<MicroArea> {
        return areas.filter { area ->
            val matchesText = state.searchQuery.isBlank() ||
                area.name.contains(state.searchQuery, ignoreCase = true) ||
                area.streetName.contains(state.searchQuery, ignoreCase = true)

            val matchesZtlSafe = !state.isZtlMapFilterActive || !area.isInsideZtl

            matchesText && matchesZtlSafe && area.matchesFilter(state.searchFilter) && area.matchesCategory(state.selectedCategory)
        }.let { list ->
            if (state.isSmartValueSortEnabled) list.sortedByDescending { it.smartValueScore } else list
        }
    }

    val currentUiState: ParkingUiState
        get() = _uiState.value

    init {
        viewModelScope.launch {
            repository.savedCarLocation.collect { car ->
                _uiState.update { it.copy(savedCarLocation = car) }
            }
        }
        val center = repository.selectedCity.value.center
        val initialCameras = repository.getSpeedCamerasAround(center, 50000.0)
        val initialPois = publicPoiService.getOfflineFallbackPois(center, PublicPoiCategory.ALL_PUBLIC, 15000)
        val initialWazeAlerts = PublicPoiService.getInitialWazeRoadAlerts()
        val initialForecasts = com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
            areas = repository.microAreas.value,
            historicalTrendsByArea = emptyMap()
        )
        _uiState.update {
            it.copy(
                speedCameras = initialCameras,
                publicPois = initialPois,
                wazeRoadAlerts = initialWazeAlerts,
                twoHourOccupancyForecasts = initialForecasts
            )
        }
        viewModelScope.launch {
            repository.microAreas.collect { areas ->
                syncHistoricalTrendsForForecastLayer(areas)
                if (areas.isNotEmpty()) {
                    val stateSnap = _uiState.value
                    val origin = stateSnap.userLocation ?: stateSnap.selectedCity.center
                    val comparisons = ParkingFuelCostComparator.compareLocationsCostEffectiveness(
                        origin = origin,
                        areas = areas,
                        durationMinutes = stateSnap.priceEstimatorDurationMinutes,
                        fuelType = repository.userProfile.value.vehicleFuelType,
                        vehiclePermit = repository.userProfile.value.vehiclePermit,
                        historicalTariffs = stateSnap.historicalTariffs,
                        roundTrip = stateSnap.isRoundTripFuelCost,
                        customFuelPriceEur = stateSnap.customFuelUnitPriceEur
                    )
                    _uiState.update { it.copy(locationCostComparisons = comparisons) }
                }
            }
        }
        viewModelScope.launch {
            repository.crowdSourcedVacancyReports.collect { reportsMap ->
                _uiState.update { it.copy(crowdSourcedVacancyReports = reportsMap) }
                if (reportsMap.isNotEmpty()) {
                    refreshTerminiTrafficOverlay(incrementSequence = true)
                }
            }
        }

        viewModelScope.launch {
            TerminiTrafficAlertWorker.activeIncidentsFlow.collect { incidents ->
                _uiState.update { it.copy(activeTrafficIncidents = incidents) }
            }
        }
        viewModelScope.launch {
            FavoriteAvailabilityWorker.latestFavoriteAlertFlow.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeFavoriteAvailabilityAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            FavoriteAvailabilityWorker.latestMonitoredSpotFreedFlow.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeMonitoredSpotFreedAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            repository.latestMonitoredSpotFreedAlert.collect { alert ->
                if (alert != null) {
                    appContext?.let { ctx ->
                        ParkingNotificationService.sendMonitoredSpotFreedAlert(ctx, alert)
                    }
                    _uiState.update { it.copy(activeMonitoredSpotFreedAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            FavoriteAvailabilityWorker.latestSurroundingDecongestionFlow.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeSurroundingDecongestionAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            repository.latestSurroundingDecongestionAlert.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeSurroundingDecongestionAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            FavoriteParkingWidgetUpdater.snapshotFlow.collect { snapshot ->
                if (snapshot != null) {
                    _uiState.update { it.copy(widgetSnapshot = snapshot) }
                }
            }
        }
        viewModelScope.launch {
            com.example.util.ZtlLiveMonitorService.liveZtlEntryAlertFlow.collect { entryAlert ->
                if (entryAlert != null) {
                    _uiState.update { it.copy(activeZtlWarning = entryAlert) }
                }
            }
        }
        viewModelScope.launch {
            com.example.util.ZtlGpsLocationMonitorService.serviceStatusFlow.collect { status ->
                _uiState.update { it.copy(ztlMonitorServiceStatus = status) }
            }
        }
        viewModelScope.launch {
            combine(
                repository.microAreas,
                repository.activeSignals,
                repository.userProfile
            ) { areas, signals, profile ->
                Triple(areas, signals, profile)
            }.collect { (areas, signals, profile) ->
                val ctx = appContext ?: return@collect
                val favs = areas.filter { profile.favoriteAreaIds.contains(it.id) }
                FavoriteParkingWidgetUpdater.updateWidgetsWithState(
                    context = ctx,
                    favorites = favs,
                    candidateAreas = areas,
                    activeSignals = signals,
                    preferredFavoriteId = profile.primaryWidgetFavoriteAreaId,
                    aiNextHourForecast = _uiState.value.nextHourAiWidgetForecast
                )
                repository.evaluateLowSpotsAlertsNow(ctx, forceNotification = false)
            }
        }
        viewModelScope.launch {
            FavoriteLowSpotsMonitorService.latestLowSpotsAlertFlow.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeFavoriteLowSpotsAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            repository.latestLowSpotsAlert.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeFavoriteLowSpotsAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            repository.latestNearbyFavoriteReavailableAlert.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeNearbyFavoriteReavailableAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            FavoriteAvailabilityWorker.latestNearbyFavoriteReavailableFlow.collect { alert ->
                if (alert != null) {
                    _uiState.update { it.copy(activeNearbyFavoriteReavailableAlert = alert) }
                }
            }
        }
        viewModelScope.launch {
            repository.favoriteEntities.collect { entities ->
                val areas = repository.microAreas.value.ifEmpty { repository.catalogMicroAreas }
                val signals = repository.activeSignals.value
                val mutedIds = repository.userProfile.value.mutedLowSpotsAreaIds
                val byId = entities.associateBy { it.areaId }
                val favAreas = areas.filter { byId.containsKey(it.id) }
                val quickList = favAreas.map { area ->
                    val entity = byId[area.id]
                    FavoriteQuickAccessItem(
                        area = area,
                        availableSpots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, signals),
                        usageCount = entity?.usageCount ?: 0,
                        isPinnedQuickAccess = entity?.isPinnedQuickAccess ?: false,
                        quickCategory = entity?.quickCategory ?: "Preferito",
                        lowSpotsAlertEnabled = (entity?.lowSpotsAlertEnabled ?: true) && !mutedIds.contains(area.id),
                        lastUsedEpochMs = entity?.lastUsedEpochMs ?: 0L
                    )
                }.sortedWith(
                    compareByDescending<FavoriteQuickAccessItem> { it.isPinnedQuickAccess }
                        .thenByDescending { it.usageCount }
                        .thenByDescending { it.lastUsedEpochMs }
                )
                if (quickList.isNotEmpty()) {
                    _uiState.update { it.copy(quickAccessFavorites = quickList) }
                }
            }
        }
        viewModelScope.launch {
            repository.selectedCity.collect { city ->
                _uiState.update { it.copy(selectedCity = city) }
            }
        }
        viewModelScope.launch {
            repository.selectedAreaTrafficEta.collect { eta ->
                _uiState.update { it.copy(selectedAreaTrafficEta = eta) }
            }
        }
        viewModelScope.launch {
            repository.languagePreference.collect { lang ->
                _uiState.update { it.copy(languagePreference = lang) }
            }
        }
        viewModelScope.launch {
            repository.userSettings.collect { settings ->
                _uiState.update { it.copy(userSettings = settings) }
            }
        }
        viewModelScope.launch {
            repository.placePredictions.collect { predictions ->
                _uiState.update { it.copy(searchPredictions = predictions) }
            }
        }
        viewModelScope.launch {
            repository.partialQuerySuggestions.collect { partialSuggestions ->
                _uiState.update { it.copy(partialQuerySuggestions = partialSuggestions) }
            }
        }
        viewModelScope.launch {
            repository.isSearchingPlaces.collect { isSearching ->
                _uiState.update { it.copy(isSearchingPlaces = isSearching) }
            }
        }
        viewModelScope.launch {
            repository.leaderboard.collect { board ->
                _uiState.update { it.copy(leaderboard = board) }
            }
        }
        viewModelScope.launch {
            authService.authStateFlow.collect { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }
        viewModelScope.launch {
            repository.ztlPublicStatusFeed.collect { feed ->
                _uiState.update { it.copy(ztlLiveFeed = feed) }
            }
        }
        viewModelScope.launch {
            repository.ztlZonesFlow.collect { zones ->
                _uiState.update { it.copy(ztlZones = zones) }
            }
        }
        viewModelScope.launch {
            repository.userSubmittedReports.collect { reports ->
                _uiState.update { it.copy(userReports = reports) }
            }
        }
        viewModelScope.launch {
            repository.roadClosureFeed.collect { feed ->
                _uiState.update { it.copy(roadClosureFeed = feed) }
            }
        }
        viewModelScope.launch {
            repository.historicalTariffs.collect { tariffs ->
                _uiState.update { it.copy(historicalTariffs = tariffs) }
                if (_uiState.value.showPriceEstimatorSheet) {
                    recomputePriceEstimate()
                }
            }
        }
        viewModelScope.launch {
            repository.sectorsFlow.collect { secs ->
                _uiState.update { it.copy(sectors = secs) }
            }
        }
        viewModelScope.launch {
            repository.radarSubBlocksFlow.collect { blocks ->
                _uiState.update { it.copy(radarSubBlocks = blocks) }
            }
        }
        viewModelScope.launch {
            repository.ztlGatesFlow.collect { gates ->
                _uiState.update { it.copy(ztlGates = gates) }
            }
        }
        viewModelScope.launch {
            repository.hazardsFlow.collect { haz ->
                _uiState.update { it.copy(hazards = haz) }
            }
        }
    }

    fun selectReportFilter(category: ReportCategory?) {
        _uiState.update { it.copy(selectedReportFilter = category) }
    }

    fun toggleZtlHazardDialog(show: Boolean) {
        _uiState.update { it.copy(showZtlHazardDialog = show) }
    }

    fun submitZtlHazardReport(
        zoneId: String,
        title: String,
        description: String,
        streetName: String,
        lat: Double,
        lon: Double,
        category: ReportCategory = ReportCategory.ZTL_HAZARD
    ) {
        val user = _uiState.value.currentUser
        if (user == null) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Accesso richiesto: effettua il login per inviare segnalazioni verificate."
                )
            }
            return
        }

        val report = repository.submitZtlHazardReport(
            zoneId = zoneId,
            title = title,
            description = description,
            streetName = streetName,
            lat = lat,
            lon = lon,
            category = category
        )

        _uiState.update {
            it.copy(
                showZtlHazardDialog = false,
                toastMessage = "Segnalazione inviata con successo (+60 pt karma). Visibile in 'Le Mie Segnalazioni'."
            )
        }
    }

    fun cancelUserReport(reportId: String) {
        val cancelled = repository.cancelUserReport(reportId)
        if (cancelled) {
            _uiState.update {
                it.copy(toastMessage = "Segnalazione conclusa e aggiornata.")
            }
        }
    }

    fun deleteUserReport(reportId: String) {
        val deleted = repository.deleteUserReport(reportId)
        if (deleted) {
            _uiState.update {
                it.copy(toastMessage = "Segnalazione rimossa dallo storico.")
            }
        }
    }

    fun refreshUserReports() {
        val refreshed = repository.refreshUserReports()
        _uiState.update {
            it.copy(
                userReports = refreshed,
                toastMessage = "Stato segnalazioni aggiornato in tempo reale."
            )
        }
    }

    fun refreshRoadClosuresAndEvents(customApiKey: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRoadClosures = true) }
            repository.refreshRoadClosuresAndEvents(customApiKey)
            _uiState.update {
                it.copy(
                    isRefreshingRoadClosures = false,
                    toastMessage = "Chiusure stradali ed eventi aggiornati con Google Search Live Grounding."
                )
            }
        }
    }

    fun refreshZtlPublicData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingZtlPublicData = true) }
            val feed = repository.refreshZtlPublicData()
            _uiState.update {
                it.copy(
                    ztlLiveFeed = feed,
                    isRefreshingZtlPublicData = false,
                    toastMessage = "ZTL ${it.selectedCity.name} aggiornata: ${feed.totalActiveZones} zone attive (${feed.totalActiveGates} varchi) • Open Data"
                )
            }
        }
    }

    fun triggerWorkManagerTrafficAlert(context: Context) {
        val cityName = _uiState.value.selectedCity.name
        TerminiTrafficAlertWorker.triggerImmediateEmergencyAlertCheck(
            context = context,
            title = "⚠️ Allerta Viabilità Locale • $cityName",
            street = "Asse Principale ($cityName)",
            delayMinutes = 20,
            isClosure = true,
            cityName = cityName
        )
        _uiState.update {
            it.copy(toastMessage = "Allerta WorkManager inviata per $cityName! Notifica in arrivo...")
        }
    }

    fun dismissTrafficIncident(incidentId: String) {
        _uiState.update { current ->
            current.copy(activeTrafficIncidents = current.activeTrafficIncidents.filterNot { it.id == incidentId })
        }
        TerminiTrafficAlertWorker.clearActiveIncidents()
    }

    fun setViewMode(mode: ViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun toggleMapRenderer() {
        _uiState.update {
            val next = if (it.mapRendererType == MapRendererType.GOOGLE_MAPS) {
                MapRendererType.TACTICAL_VECTOR
            } else {
                MapRendererType.GOOGLE_MAPS
            }
            it.copy(mapRendererType = next)
        }
    }

    fun updateLocationPermission(granted: Boolean, loc: LatLng? = null, context: Context? = null) {
        _uiState.update {
            it.copy(
                hasLocationPermission = granted,
                userLocation = loc ?: it.userLocation
            )
        }
        if (loc != null) {
            val ctx = context ?: appContext
            ctx?.let {
                UserPreferencesManager.setLastKnownUserLocation(it, loc.latitude, loc.longitude)
            }
            setUserLocation(loc, context)
            checkCongestionProximity(loc, context)
            checkHapticProximity(loc, context)
            repository.evaluateNearbyFavoriteReavailableNow(
                userLocation = loc,
                context = ctx,
                forceNotification = false
            )
            refreshTerminiTrafficOverlay(incrementSequence = true)
            if (_uiState.value.nearbyGarages.isEmpty() || _uiState.value.showGarageComparisonOverlay) {
                fetchNearbyGarageRates(center = loc)
            }
        }
    }

    fun searchParkingNearLocation(latLng: LatLng, autoSelectFirst: Boolean = false) {
        val locality = _uiState.value.selectedCity.name
        val found = repository.searchParkingAroundLocation(latLng, 1500.0, locality)
        val cams = repository.getSpeedCamerasAround(latLng, 20000.0)
        _uiState.update { current ->
            current.copy(
                selectedMicroArea = if (autoSelectFirst) found.firstOrNull() else null,
                speedCameras = cams,
                toastMessage = "Trovati ${found.size} parcheggi nella zona"
            )
        }
        viewModelScope.launch {
            val liveCams = repository.refreshLiveSpeedCamerasAround(latLng, 15000.0)
            if (liveCams.isNotEmpty()) {
                _uiState.update { it.copy(speedCameras = liveCams) }
            }
        }
    }

    fun searchParkingForCurrentOrMapCenter(fallbackCenter: LatLng = _uiState.value.selectedCity.center) {
        val center = _uiState.value.userLocation ?: fallbackCenter
        searchParkingNearLocation(center, autoSelectFirst = false)
    }

    /**
     * Picks the highest-value ZTL-safe parking spot nearby (free white spots & high availability priority)
     * and highlights it on the map + loads real-time traffic ETA.
     */
    fun findBestSpotNow(): MicroArea? {
        val candidates = _uiState.value.filteredMicroAreas
            .ifEmpty { _uiState.value.microAreas }
            .ifEmpty { repository.microAreas.value }
            .ifEmpty {
                val center = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
                repository.searchParkingAroundLocation(center, 1500.0, _uiState.value.selectedCity.name)
            }
        if (candidates.isEmpty()) return null

        val best = candidates
            .filter { !it.isInsideZtl || _uiState.value.userProfile.isPermitActive }
            .maxByOrNull { it.smartValueScore + (if (it.whiteLineSpots > 0) 20 else 0) }
            ?: candidates.maxByOrNull { it.smartValueScore }
            ?: candidates.first()
        selectMicroArea(best)
        _uiState.update {
            it.copy(
                microAreas = if (it.microAreas.isEmpty()) candidates else it.microAreas,
                filteredMicroAreas = if (it.filteredMicroAreas.isEmpty()) candidates else it.filteredMicroAreas,
                viewMode = ViewMode.MAP,
                toastMessage = "🏆 Miglior posto ora: ${best.name} (${best.baselineAvailability}% liberi • ${best.blueLineTariff})"
            )
        }
        return best
    }

    /**
     * One-tap Waze-style instant road hazard / speed camera report at the driver's live GPS location.
     */
    fun reportQuickWazeHazard(type: ParkingHazardType, context: Context) {
        val loc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val city = _uiState.value.selectedCity.name
        submitParkingHazardReport(
            type = type,
            title = "${type.titleIt} ($city)",
            description = "Segnalazione rapida live dalla community presso $city",
            street = "Posizione GPS • $city",
            lat = loc.latitude,
            lon = loc.longitude,
            context = context
        )
    }

    fun clearSelectedMicroArea() {
        _uiState.update { it.copy(selectedMicroArea = null) }
    }

    fun toggleSmartValueSort(enable: Boolean? = null) {
        _uiState.update { current ->
            val next = enable ?: !current.isSmartValueSortEnabled
            current.copy(
                isSmartValueSortEnabled = next,
                toastMessage = if (next) "Classifica Qualità/Prezzo attivata 🏆" else "Ordine standard ripristinato"
            )
        }
    }

    fun toggleFreeWhiteFilter() {
        _uiState.update { current ->
            val nextType = if (current.searchFilter.parkingType == ParkingTypeFilter.FREE_WHITE) {
                ParkingTypeFilter.ALL
            } else {
                ParkingTypeFilter.FREE_WHITE
            }
            val nextCat = if (nextType == ParkingTypeFilter.FREE_WHITE) ParkingTypeCategory.PUBLIC else ParkingTypeCategory.ALL
            current.copy(
                selectedCategory = nextCat,
                searchFilter = current.searchFilter.copy(parkingType = nextType),
                toastMessage = if (nextType == ParkingTypeFilter.FREE_WHITE) "Filtro: Strisce Bianche (Gratis)" else "Mostra tutte le strisce"
            )
        }
    }

    fun toggleMeteredBlueFilter() {
        _uiState.update { current ->
            val nextType = if (current.searchFilter.parkingType == ParkingTypeFilter.METERED_BLUE) {
                ParkingTypeFilter.ALL
            } else {
                ParkingTypeFilter.METERED_BLUE
            }
            val nextCat = if (nextType == ParkingTypeFilter.METERED_BLUE) ParkingTypeCategory.PUBLIC else ParkingTypeCategory.ALL
            current.copy(
                selectedCategory = nextCat,
                searchFilter = current.searchFilter.copy(parkingType = nextType),
                toastMessage = if (nextType == ParkingTypeFilter.METERED_BLUE) "Filtro: Strisce Blu (A pagamento)" else "Mostra tutte le strisce"
            )
        }
    }

    fun inspectMapCoordinate(latLng: LatLng, context: Context? = null) {
        val nearZones = ZtlZone.getZtlZonesNear(latLng, 5.0)
        val profile = _uiState.value.userProfile
        val activeZone = nearZones.firstOrNull { it.isPointInside(latLng) && it.isCurrentlyActive() }
        val emissionBlockedZone = nearZones.firstOrNull {
            it.isPointInside(latLng) && !it.isVehicleEmissionAllowed(profile.vehicleEmissionClass, profile.vehicleFuelType)
        }
        val nearbyAreas = _uiState.value.filteredMicroAreas.count { area ->
            ZtlLiveMonitorService.calculateDistanceMeters(latLng.latitude, latLng.longitude, area.latitude, area.longitude) <= 600
        }
        val initialPoint = InspectedMapPoint(
            latitude = latLng.latitude,
            longitude = latLng.longitude,
            addressLabel = String.format(java.util.Locale.US, "%.5f, %.5f", latLng.latitude, latLng.longitude),
            localityName = _uiState.value.selectedCity.name,
            isInsideActiveZtl = activeZone != null,
            ztlZoneName = activeZone?.name ?: emissionBlockedZone?.name,
            isEmissionBlocked = emissionBlockedZone != null,
            emissionWarningText = emissionBlockedZone?.let {
                "${profile.vehicleEmissionClass.label} (${profile.vehicleFuelType.label}) soggetta a blocco in ${it.name}"
            },
            nearbyParkingCount = nearbyAreas,
            isResolvingAddress = true
        )
        _uiState.update { it.copy(inspectedMapPoint = initialPoint, selectedMicroArea = null) }

        viewModelScope.launch {
            val info = PlacesAutocompleteService().reverseGeocode(latLng, context)
            _uiState.update { state ->
                val cur = state.inspectedMapPoint ?: return@update state
                if (kotlin.math.abs(cur.latitude - latLng.latitude) > 0.0001 || kotlin.math.abs(cur.longitude - latLng.longitude) > 0.0001) {
                    return@update state
                }
                state.copy(
                    inspectedMapPoint = cur.copy(
                        addressLabel = info?.fullDisplayName ?: cur.addressLabel,
                        localityName = info?.locality ?: cur.localityName,
                        isResolvingAddress = false
                    )
                )
            }
        }
    }

    fun dismissMapInspector() {
        _uiState.update { it.copy(inspectedMapPoint = null) }
    }

    fun reportLiveSpeedCameraAt(latLng: LatLng, speedLimitKmh: Int = 50, roadName: String = "Segnalazione Community") {
        val cam = SpeedCamera(
            id = "community_cam_${System.currentTimeMillis()}",
            name = "Autovelox Community (${speedLimitKmh} km/h)",
            type = SpeedCameraType.MOBILE,
            latitude = latLng.latitude,
            longitude = latLng.longitude,
            speedLimitKmh = speedLimitKmh,
            roadName = roadName,
            reliability = DataSourceReliability.COMMUNITY_REPORTED
        )
        repository.addCommunitySpeedCamera(cam)
        repository.recordParkingHazardReward(points = 25)
        val refreshed = repository.getSpeedCamerasAround(latLng, 25000.0)
        _uiState.update {
            it.copy(
                speedCameras = refreshed,
                isSpeedCameraLayerVisible = true,
                toastMessage = "📸 Autovelox segnalato (${speedLimitKmh} km/h)! +25 pt Karma"
            )
        }
    }

    fun updateLiveSpeedTelemetry(speedKmh: Int, location: LatLng) {
        val safeSpeed = speedKmh.coerceIn(0, 260)
        val alert = repository.checkSpeedCameraWarning(location, safeSpeed)
        _uiState.update {
            it.copy(
                currentSpeedKmh = safeSpeed,
                activeSpeedCameraWarning = alert ?: it.activeSpeedCameraWarning
            )
        }
    }

    fun toggleZenCleanMapMode(enable: Boolean? = null) {
        _uiState.update { current ->
            current.copy(isZenCleanMapMode = enable ?: !current.isZenCleanMapMode)
        }
    }

    fun toggleDepartureSpotAlerts(enable: Boolean? = null) {
        _uiState.update { current ->
            current.copy(showDepartureSpotAlerts = enable ?: !current.showDepartureSpotAlerts)
        }
    }

    fun dismissDepartureSignalBanner() {
        _uiState.update { it.copy(isDepartureBannerDismissed = true) }
    }

    fun showDepartureSignalBanner() {
        _uiState.update { it.copy(isDepartureBannerDismissed = false) }
    }

    fun saveCarParkedLocation(
        currentGps: LatLng? = null,
        address: String = "Posizione attuale veicolo",
        notes: String = "",
        meterMinutes: Int? = null,
        floor: String = ""
    ) {
        val targetLoc = currentGps ?: _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val now = System.currentTimeMillis()
        val expiry = if (meterMinutes != null && meterMinutes > 0) {
            now + (meterMinutes * 60 * 1000L)
        } else null

        val saved = SavedCarLocation(
            latitude = targetLoc.latitude,
            longitude = targetLoc.longitude,
            address = address,
            parkedAtEpochMs = now,
            notes = notes,
            meterDurationMinutes = meterMinutes,
            meterExpiryEpochMs = expiry,
            floorOrZone = floor
        )
        repository.saveCarLocation(saved)
        if (expiry != null && meterMinutes != null && meterMinutes > 10) {
            appContext?.let { ctx ->
                ParkingMeterReminderWorker.scheduleReminder(
                    context = ctx,
                    areaName = address,
                    streetName = floor.ifBlank { "Posizione salvata" },
                    expiryEpochMs = expiry,
                    leadTimeMinutes = 10
                )
            }
        }
        _uiState.update {
            it.copy(
                showSavedCarSheet = true,
                toastMessage = "Posizione auto salvata con successo!"
            )
        }
    }

    fun clearSavedCarLocation() {
        repository.clearSavedCarLocation()
        appContext?.let { ParkingMeterReminderWorker.cancelReminder(it) }
        _uiState.update {
            it.copy(
                showSavedCarSheet = false,
                toastMessage = "Posizione auto rimossa."
            )
        }
    }

    fun updateMeterTimer(additionalMinutes: Int) {
        repository.updateMeterTimer(additionalMinutes)
        val updated = repository.savedCarLocation.value
        val expiry = updated?.meterExpiryEpochMs
        if (expiry != null) {
            appContext?.let { ctx ->
                ParkingMeterReminderWorker.scheduleReminder(
                    context = ctx,
                    areaName = updated.address,
                    streetName = updated.floorOrZone.ifBlank { "Sosta estesa" },
                    expiryEpochMs = expiry,
                    leadTimeMinutes = 10
                )
            }
        }
    }

    fun toggleSavedCarSheet(show: Boolean) {
        _uiState.update { it.copy(showSavedCarSheet = show) }
    }

    fun toggleSpeedCameraLayer() {
        _uiState.update { it.copy(isSpeedCameraLayerVisible = !it.isSpeedCameraLayerVisible) }
    }

    fun checkSpeedCameraAlert(currentLocation: LatLng, speedKmh: Int) {
        val alert = repository.checkSpeedCameraWarning(currentLocation, speedKmh)
        _uiState.update { it.copy(activeSpeedCameraWarning = alert) }
    }

    fun dismissSpeedCameraAlert() {
        _uiState.update { it.copy(activeSpeedCameraWarning = null) }
    }

    fun calculateMultiModalForArea(area: MicroArea, origin: LatLng, destination: LatLng) {
        val opt = repository.calculateMultiModalTrip(area, origin, destination)
        _uiState.update { it.copy(multiModalParkingOption = opt) }
    }

    fun clearSearchResults() {
        _uiState.update { it.copy(selectedMicroArea = null, searchQuery = "") }
        repository.clearPlacePredictions(_uiState.value.userLocation)
    }


    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        repository.updatePartialQuerySuggestions(query, _uiState.value.userLocation)
    }

    fun updateSearchFilter(filter: ParkingSearchFilter) {
        _uiState.update { it.copy(searchFilter = filter) }
    }

    fun resetSearchFilter() {
        _uiState.update { it.copy(searchFilter = ParkingSearchFilter()) }
    }

    fun toggleFilterSheet(show: Boolean) {
        _uiState.update { it.copy(showFilterSheet = show) }
    }

    fun selectMicroArea(area: MicroArea?) {
        _uiState.update { it.copy(selectedMicroArea = area) }
        if (area != null) {
            if (_uiState.value.userProfile.favoriteAreaIds.contains(area.id)) {
                repository.recordFavoriteUsage(area.id)
            }
            val origin = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
            val destLocation = LatLng(area.latitude, area.longitude)
            val combinedZtl = (_uiState.value.ztlZones + ZtlZone.getZtlZonesNear(destLocation, 25.0)).distinctBy { it.id }
            val fallbackAllModes = NavigationTravelMode.values().associateWith { mode ->
                multiModalRoutingService.synthesizeFallbackRoute(
                    origin = origin,
                    destination = destLocation,
                    destinationName = area.name,
                    mode = mode,
                    ztlZones = combinedZtl,
                    avoidZtlForDrive = true
                )
            }
            _uiState.update {
                it.copy(
                    selectedAreaMultiModalRoutes = fallbackAllModes,
                    isLoadingMultiModalRoutes = true
                )
            }
            viewModelScope.launch {
                val liveAllModes = try {
                    multiModalRoutingService.calculateAllModes(
                        origin = origin,
                        destination = destLocation,
                        destinationName = area.name,
                        ztlZones = combinedZtl,
                        avoidZtlForDrive = true
                    )
                } catch (_: Exception) {
                    fallbackAllModes
                }
                _uiState.update { cur ->
                    if (cur.selectedMicroArea?.id != area.id) return@update cur
                    cur.copy(
                        selectedAreaMultiModalRoutes = liveAllModes,
                        isLoadingMultiModalRoutes = false
                    )
                }
            }
            repository.calculateTrafficEta(origin, area)
            scanPublicCamerasForDestination(area.name, destLocation, 10)
            loadHistoricalAvailability(area)
        } else {
            repository.clearTrafficEta()
            _uiState.update {
                it.copy(
                    selectedAreaHistoricalAvailability = null,
                    selectedAreaMultiModalRoutes = emptyMap(),
                    isLoadingMultiModalRoutes = false
                )
            }
        }
    }

    fun selectCity(city: CityRegion) {
        repository.selectCity(city)
        val refreshedCameras = repository.getSpeedCamerasAround(city.center, 50000.0)
        val poiCategory = _uiState.value.selectedPoiCategory
        val refreshedPois = publicPoiService.getOfflineFallbackPois(
            center = city.center,
            category = if (poiCategory == PublicPoiCategory.PARKING) PublicPoiCategory.ALL_PUBLIC else poiCategory,
            radiusMeters = 15000
        )
        _uiState.update {
            it.copy(
                selectedCity = city,
                selectedMicroArea = null,
                selectedDestination = null,
                selectedPublicPoi = null,
                inspectedMapPoint = null,
                speedCameras = refreshedCameras,
                publicPois = refreshedPois,
                showCityPickerSheet = false,
                toastMessage = if (it.languagePreference == "it") "Città impostata: ${city.name} (${city.country})" else "City updated: ${city.name} (${city.country})"
            )
        }
        refreshTerminiTrafficOverlay(incrementSequence = true)
        refreshNextHourAiWidgetForecast()
        viewModelScope.launch {
            val liveCams = repository.refreshLiveSpeedCamerasAround(city.center, 20000.0)
            if (liveCams.isNotEmpty() && _uiState.value.selectedCity.id == city.id) {
                _uiState.update { cur -> cur.copy(speedCameras = liveCams) }
            }
        }
        refreshWeatherForLocation(
            location = city.center,
            locationLabel = city.name,
            context = appContext,
            forceRefresh = false
        )
    }

    fun setNearestCityFromLocation(location: LatLng) {
        val nearest = GlobalCityProvider.findNearestCity(location)
        selectCity(nearest)
    }

    fun toggleCityPicker(show: Boolean) {
        _uiState.update { it.copy(showCityPickerSheet = show) }
    }

    fun setLanguagePreference(lang: String) {
        repository.setLanguagePreference(lang)
        _uiState.update { it.copy(languagePreference = lang) }
    }

    fun onUserSignedIn(user: FirebaseUser) {
        _uiState.update {
            it.copy(
                currentUser = user,
                isGuestMode = false,
                showLoginScreen = false,
                userProfile = it.userProfile.copy(
                    email = user.email ?: it.userProfile.email,
                    username = user.displayName ?: it.userProfile.username
                ),
                toastMessage = "Accesso effettuato con successo: ${user.displayName ?: user.email ?: "Utente"}"
            )
        }
    }

    fun continueAsGuest() {
        _uiState.update {
            it.copy(
                isGuestMode = false,
                showLoginScreen = true,
                toastMessage = "Accesso ospite non consentito: per garantire l'affidabilità delle segnalazioni è richiesto il login verificato."
            )
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            repository.detachFirestoreSync()
            authService.signOut(context)
            _uiState.update {
                it.copy(
                    currentUser = null,
                    isGuestMode = false,
                    showLoginScreen = true,
                    toastMessage = "Disconnessione completata. Accedi nuovamente per continuare."
                )
            }
        }
    }

    fun openLoginScreen() {
        _uiState.update { it.copy(showLoginScreen = true) }
    }

    fun closeLoginScreen() {
        _uiState.update { it.copy(showLoginScreen = false) }
    }

    fun openDepartureModal(defaultAreaId: String? = null) {
        val targetId = defaultAreaId
            ?: _uiState.value.selectedMicroArea?.id
            ?: _uiState.value.microAreas.firstOrNull()?.id
            ?: "local_area"
        _uiState.update {
            it.copy(
                showDepartureModal = true,
                departureAreaId = targetId
            )
        }
    }

    fun closeDepartureModal() {
        _uiState.update { it.copy(showDepartureModal = false) }
    }

    fun setDepartureAreaId(id: String) {
        _uiState.update { it.copy(departureAreaId = id) }
    }

    fun toggleZtlLayer() {
        _uiState.update { current ->
            val next = !current.isZtlLayerVisible
            current.copy(
                isZtlLayerVisible = next,
                activeZtlWarning = if (!next) null else current.activeZtlWarning
            )
        }
    }

    fun toggleZtlMapFilter() {
        _uiState.update { current ->
            val next = !current.isZtlMapFilterActive
            current.copy(
                isZtlMapFilterActive = next,
                toastMessage = if (next) "Filtro mappa: Mostra solo stalli fuori ZTL" else "Filtro mappa ZTL disattivato"
            )
        }
    }


    fun toggleZtlVisibilitySheet(show: Boolean) {
        _uiState.update { it.copy(showZtlVisibilitySheet = show) }
    }

    fun toggleZtlZoneVisibility(zoneId: String) {
        _uiState.update { current ->
            val allIds = current.ztlZones.map { it.id }.toSet()
            val currentSet = if (current.visibleZtlZoneIds.isEmpty()) allIds else current.visibleZtlZoneIds
            val nextSet = if (currentSet.contains(zoneId)) {
                currentSet - zoneId
            } else {
                currentSet + zoneId
            }
            current.copy(
                visibleZtlZoneIds = nextSet,
                isZtlLayerVisible = nextSet.isNotEmpty()
            )
        }
    }

    fun setAllZtlZonesVisible(visible: Boolean) {
        _uiState.update { current ->
            current.copy(
                isZtlLayerVisible = visible,
                visibleZtlZoneIds = if (visible) current.ztlZones.map { it.id }.toSet() else emptySet()
            )
        }
    }

    fun setOnlyActiveZtlZonesVisible() {
        _uiState.update { current ->
            val activeIds = current.ztlZones.filter { it.isCurrentlyActive() }.map { it.id }.toSet()
            current.copy(
                isZtlLayerVisible = activeIds.isNotEmpty(),
                visibleZtlZoneIds = activeIds
            )
        }
    }

    fun setParkingTypeFilter(type: ParkingTypeFilter) {
        _uiState.update { it.copy(searchFilter = it.searchFilter.copy(parkingType = type)) }
    }

    fun selectZtlZone(zone: ZtlZone?) {
        _uiState.update { it.copy(selectedZtlZone = zone) }
    }

    fun dismissZtlWarning(context: Context? = null) {
        com.example.util.ZtlLiveMonitorService.dismissLiveEntryAlert()
        _uiState.update { it.copy(activeZtlWarning = null) }
        context?.let { ZtlNotificationHelper.cancelZtlNotification(it) }
    }

    fun setDepartureSliderDuration(minutes: Int) {
        _uiState.update { it.copy(departureSliderDuration = minutes) }
    }

    fun setDepartureSliderMode(mode: DepartureSliderMode) {
        _uiState.update { it.copy(departureSliderMode = mode) }
    }

    fun submitDepartureSignal(
        durationMinutes: Int = _uiState.value.departureSliderDuration,
        mode: DepartureSliderMode = _uiState.value.departureSliderMode,
        context: Context? = null
    ) {
        val user = _uiState.value.currentUser
        if (user == null) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Accesso richiesto: devi effettuare il login con email verificata per segnalare un posto."
                )
            }
            return
        }
        if (!user.isEmailVerified) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Verifica email richiesta: controlla la tua casella di posta prima di pubblicare segnalazioni."
                )
            }
            return
        }

        val areaId = _uiState.value.departureAreaId
        val areaName = _uiState.value.microAreas.find { it.id == areaId }?.name ?: areaId
        val userLoc = _uiState.value.userLocation

        // Secure Audit Record to Firestore
        viewModelScope.launch {
            repository.firestoreSyncManager?.recordParkingReport(
                userId = user.uid,
                userEmail = user.email ?: "user@parkpulse.verified",
                areaId = areaId,
                areaName = areaName,
                actionType = if (mode == DepartureSliderMode.FREE_SPOT_WINDOW) "DEPARTURE_SIGNAL" else "UPCOMING_DEPARTURE",
                departureMinutes = durationMinutes,
                latitude = userLoc?.latitude ?: 0.0,
                longitude = userLoc?.longitude ?: 0.0,
                userName = user.displayName ?: "Driver"
            )
        }

        val oldTierRank = _uiState.value.userProfile.contributorStatus.level.rankNumber

        if (mode == DepartureSliderMode.FREE_SPOT_WINDOW) {
            val newSignal = repository.submitDepartureSignal(areaId, durationMinutes)
            val ctx = context ?: appContext
            repository.checkMonitoredSpotReleasedBySignal(newSignal, context = ctx)
            refreshHomeWidgetNow()
            _uiState.update {
                it.copy(
                    showDepartureModal = false,
                    toastMessage = "+50 Punti Sosta! Segnale verificato pubblicato e registrato nei log di sicurezza."
                )
            }
        } else {
            repository.registerUpcomingDeparture(areaId, durationMinutes)
            refreshHomeWidgetNow()
            _uiState.update {
                it.copy(
                    showDepartureModal = false,
                    toastMessage = "+50 Punti Sosta! Partenza programmata verificata e archiviata con successo."
                )
            }
        }

        // Check if user unlocked a higher Community Contributor badge tier
        val newProfile = repository.userProfile.value
        val newTier = newProfile.contributorStatus.level
        if (newTier.rankNumber > oldTierRank) {
            context?.let { ctx ->
                if (newProfile.hapticFeedbackEnabled) {
                    HapticFeedbackHelper.vibrateBadgePromotion(ctx)
                }
            }
            _uiState.update {
                it.copy(toastMessage = "Congratulazioni! Hai sbloccato il grado ${newTier.titleIt} ${newTier.badgeIconEmoji}!")
            }
        }
    }

    fun checkZtlProximity(
        position: LatLng,
        context: Context? = null,
        isDeviceGps: Boolean = true,
        calendar: java.util.Calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
    ) {
        val userProfile = _uiState.value.userProfile
        val nearbyZones = ZtlZone.getZtlZonesNear(position, 25.0)
        val notifyContext = if (isDeviceGps) context else null
        val breachAlert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = position,
            vehiclePermit = userProfile.vehiclePermit,
            isPermitActive = userProfile.isPermitActive,
            context = notifyContext,
            calendar = calendar,
            ztlZones = nearbyZones,
            emissionClass = userProfile.vehicleEmissionClass,
            fuelType = userProfile.vehicleFuelType
        ) ?: ZtlLiveMonitorService.evaluateApproachingActiveZtlGates(
            userLocation = position,
            vehiclePermit = userProfile.vehiclePermit,
            isPermitActive = userProfile.isPermitActive,
            context = notifyContext,
            calendar = calendar,
            ztlZones = nearbyZones,
            emissionClass = userProfile.vehicleEmissionClass,
            fuelType = userProfile.vehicleFuelType
        )
        if (breachAlert != null) {
            _uiState.update { it.copy(activeZtlWarning = breachAlert) }
        }
    }

    fun toggleZtlGeoJsonMonitor(enabled: Boolean, context: Context? = null) {
        val ctx = context ?: appContext
        ctx?.let {
            UserPreferencesManager.setZtlGeoJsonMonitorEnabled(it, enabled)
            if (enabled && _uiState.value.hasLocationPermission) {
                com.example.util.ZtlGpsLocationMonitorService.startMonitoring(it)
            } else if (!enabled) {
                com.example.util.ZtlGpsLocationMonitorService.stopMonitoring(it)
            }
        }
        _uiState.update {
            it.copy(
                isZtlGeoJsonMonitorEnabled = enabled,
                toastMessage = if (enabled) {
                    "Sentinel ZTL GPS (GeoJSON) attivo: avviso immediato all'ingresso in ZTL"
                } else {
                    "Monitoraggio automatico ingresso ZTL messo in pausa"
                }
            )
        }
    }

    fun simulateGeoJsonZtlEntry(context: Context? = null) {
        val userProfile = _uiState.value.userProfile
        val referenceLoc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val candidateFeatures = com.example.util.RomanZtlGeoJsonOverlayHelper.getFeaturesNear(
            referenceLoc = referenceLoc,
            maxDistanceMeters = 80_000.0,
            extraZones = _uiState.value.ztlZones.ifEmpty { ZtlZone.ALL_KNOWN_ZTL_ZONES }
        ).ifEmpty { com.example.util.RomanZtlGeoJsonOverlayHelper.ROMA_ZTL_FEATURES }

        val targetFeature = candidateFeatures.first()
        val entryPoint = targetFeature.centroid()
        val activeWeekdayCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome")).apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.WEDNESDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 11)
            set(java.util.Calendar.MINUTE, 0)
        }
        val activeCal = if (com.example.util.RomanZtlGeoJsonOverlayHelper.isFeatureCurrentlyActive(targetFeature)) {
            java.util.Calendar.getInstance()
        } else {
            activeWeekdayCal
        }

        com.example.util.ZtlLiveMonitorService.resetCooldown()
        val alert = com.example.util.ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = entryPoint,
            vehiclePermit = com.example.data.model.VehiclePermitType.NONE,
            isPermitActive = false,
            context = context ?: appContext,
            forceAlert = true,
            calendar = activeCal,
            ztlZones = listOf(com.example.util.RomanZtlGeoJsonOverlayHelper.toZtlZone(targetFeature)) + ZtlZone.ALL_KNOWN_ZTL_ZONES,
            emissionClass = userProfile.vehicleEmissionClass,
            fuelType = userProfile.vehicleFuelType
        )
        _uiState.update {
            it.copy(
                activeZtlWarning = alert ?: it.activeZtlWarning,
                toastMessage = "Simulato ingresso GeoJSON in ${targetFeature.name}: notifica push inviata!"
            )
        }
    }

    fun triggerTestZtlWarning(context: Context? = null) {
        simulateGeoJsonZtlEntry(context)
    }

    // NEW: Open stay registration modal
    fun openRegisterStayModal(area: MicroArea? = null) {
        val target = area ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull()
        _uiState.update {
            it.copy(
                showRegisterStayModal = true,
                areaForStayRegistration = target
            )
        }
    }

    fun closeRegisterStayModal() {
        _uiState.update { it.copy(showRegisterStayModal = false) }
    }

    fun confirmParkedStay(duration: StayDuration) {
        val area = _uiState.value.areaForStayRegistration ?: return
        val user = _uiState.value.currentUser
        if (user == null) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Accesso richiesto: accedi per registrare la sosta del tuo veicolo."
                )
            }
            return
        }
        viewModelScope.launch {
            repository.firestoreSyncManager?.recordParkingReport(
                userId = user.uid,
                userEmail = user.email ?: "user@parkpulse.verified",
                areaId = area.id,
                areaName = area.name,
                actionType = "REGISTER_PARKED_STAY",
                departureMinutes = duration.minutes,
                latitude = area.latitude,
                longitude = area.longitude,
                userName = user.displayName ?: "Driver"
            )
        }
        repository.registerParkedStay(area.id, duration)
        _uiState.update {
            it.copy(
                showRegisterStayModal = false,
                toastMessage = "+25 Punti Sosta! Sosta verificata registrata fino a ${duration.label}."
            )
        }
    }

    fun convertMyStayToDeparture() {
        val stay = _uiState.value.userProfile.activeStay ?: return
        val user = _uiState.value.currentUser
        if (user != null) {
            val stayArea = _uiState.value.microAreas.find { it.id == stay.microAreaId }
            viewModelScope.launch {
                repository.firestoreSyncManager?.recordParkingReport(
                    userId = user.uid,
                    userEmail = user.email ?: "user@parkpulse.verified",
                    areaId = stay.microAreaId,
                    areaName = stayArea?.name ?: stay.microAreaName,
                    actionType = "DEPARTURE_FROM_STAY",
                    departureMinutes = 5,
                    latitude = stayArea?.latitude ?: stay.latitude,
                    longitude = stayArea?.longitude ?: stay.longitude,
                    userName = user.displayName ?: "Driver"
                )
            }
        }
        repository.convertStayToDepartureSignal(stay)
        _uiState.update {
            it.copy(
                toastMessage = "Posto liberato! Pubblicato segnale di 5 minuti per la community (+50 pt)."
            )
        }
    }

    fun cancelMyParkedStay() {
        repository.clearActiveStay()
        _uiState.update {
            it.copy(toastMessage = "Sosta archiviata.")
        }
    }

    fun openFeedbackDialog(signal: DepartureSignal) {
        _uiState.update { it.copy(signalForFeedback = signal) }
    }

    fun closeFeedbackDialog() {
        _uiState.update { it.copy(signalForFeedback = null) }
    }

    fun submitSignalFeedback(feedbackType: FeedbackType) {
        val signal = _uiState.value.signalForFeedback ?: return
        val user = _uiState.value.currentUser
        if (user == null) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Accesso richiesto per confermare o smentire una segnalazione."
                )
            }
            return
        }
        if (!user.isEmailVerified) {
            _uiState.update {
                it.copy(
                    showLoginScreen = true,
                    toastMessage = "Verifica la tua email per poter inviare feedback sulle segnalazioni."
                )
            }
            return
        }

        // Record anti-abuse audit log to Firestore
        viewModelScope.launch {
            repository.firestoreSyncManager?.recordFeedbackAudit(
                userId = user.uid,
                userEmail = user.email ?: "user@parkpulse.verified",
                signalId = signal.id,
                feedbackType = feedbackType.name
            )
        }

        repository.submitFeedback(signal.id, feedbackType)
        val msg = when (feedbackType) {
            FeedbackType.FOUND -> "Fantastico! +30 Punti Sosta per aver confermato il posto (feedback autenticato)."
            FeedbackType.NOT_FOUND -> "Grazie del feedback. Segnalazione inesatta registrata nel log di sicurezza anti-abuso (-20 pt)."
            FeedbackType.WRONG_DATA -> "Segnalazione errata registrata nel log per revisione della community."
        }
        _uiState.update {
            it.copy(
                signalForFeedback = null,
                toastMessage = msg
            )
        }
    }

    fun setParkingCategory(category: ParkingTypeCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun searchPlaces(query: String, context: Context? = null) {
        repository.searchPlaces(query, context, _uiState.value.userLocation)
    }

    fun applyPartialQuerySuggestion(
        suggestion: com.example.util.PlacesAutocompleteService.PartialQuerySuggestion,
        context: Context? = null
    ) {
        val pred = suggestion.prediction
        if (pred != null) {
            repository.recordRecentSearchQuery(pred.primaryText)
            selectPlacePrediction(pred)
        } else {
            val nextQuery = suggestion.queryToInsert
            _uiState.update { it.copy(searchQuery = nextQuery) }
            repository.searchPlaces(nextQuery, context, _uiState.value.userLocation)
        }
    }

    fun clearPlacePredictions() {
        repository.clearPlacePredictions(_uiState.value.userLocation)
    }

    fun searchAndSelectFirstPlace(query: String, context: Context? = null) {
        if (query.isBlank()) return
        repository.recordRecentSearchQuery(query)
        val currentPredictions = _uiState.value.searchPredictions
        val bestPrediction = currentPredictions.firstOrNull()
        if (bestPrediction != null) {
            selectPlacePrediction(bestPrediction)
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(isSearchingPlaces = true) }
                val resolved = repository.resolveLocation(query, context, _uiState.value.userLocation)
                _uiState.update { it.copy(isSearchingPlaces = false) }
                if (resolved != null) {
                    selectPlacePrediction(resolved)
                } else {
                    _uiState.update { it.copy(toastMessage = "Nessun luogo o via trovato per: $query") }
                }
            }
        }
    }

    fun selectPlacePrediction(prediction: PlacePrediction) {
        val destLocation = LatLng(prediction.latitude, prediction.longitude)
        repository.recordRecentSearchQuery(prediction.primaryText)
        repository.clearPlacePredictions(_uiState.value.userLocation)

        val destZtlZones = ZtlZone.getZtlZonesNear(destLocation, 25.0)
        val matchingZtl = destZtlZones.firstOrNull { zone ->
            zone.isPointInside(destLocation) && zone.isCurrentlyActive()
        }

        val nearbySpots = _uiState.value.filteredMicroAreas.filter { area ->
            com.example.util.ZtlLiveMonitorService.calculateDistanceMeters(
                destLocation.latitude, destLocation.longitude,
                area.latitude, area.longitude
            ) <= 750
        }.sumOf { it.baselineAvailability / 10 }.coerceAtLeast(3)

        val originLoc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val combinedZones = (destZtlZones + ZtlZone.getZtlZonesNear(originLoc, 25.0)).distinctBy { it.id }
        val fuelType = _uiState.value.userProfile.vehicleFuelType
        val routeResult = DestinationRouteHelper.calculateRoute(
            origin = originLoc,
            destination = destLocation,
            destTitle = prediction.primaryText,
            ztlZones = combinedZones,
            optimizationMode = _uiState.value.routeOptimizationMode,
            avoidZtl = true,
            fuelType = fuelType
        )

        val instantMultiModal = NavigationTravelMode.values().associateWith { mode ->
            multiModalRoutingService.synthesizeFallbackRoute(
                origin = originLoc,
                destination = destLocation,
                destinationName = prediction.primaryText,
                mode = mode,
                ztlZones = combinedZones,
                avoidZtlForDrive = true
            )
        }
        val activeMode = _uiState.value.selectedTravelMode
        val activeSummary = instantMultiModal[activeMode]

        val destinationInfo = SelectedDestinationInfo(
            title = prediction.primaryText,
            address = prediction.secondaryText.ifBlank { prediction.primaryText },
            location = destLocation,
            isZtlActive = matchingZtl != null,
            ztlZoneName = matchingZtl?.name,
            availableSpotsCount = nearbySpots,
            etaMinutes = if (activeMode == NavigationTravelMode.DRIVE) routeResult.etaMinutes else (activeSummary?.durationMinutes ?: routeResult.etaMinutes),
            routePolyline = if (activeMode == NavigationTravelMode.DRIVE) routeResult.polylinePoints else (activeSummary?.polylinePoints ?: routeResult.polylinePoints),
            turnByTurnSteps = routeResult.steps,
            intersectingZtlZones = routeResult.intersectingZtlZones,
            isRouteCrossingActiveZtl = routeResult.isCrossingActiveZtl || (matchingZtl != null),
            totalDistanceMeters = if (activeMode == NavigationTravelMode.DRIVE) routeResult.totalDistanceMeters else (activeSummary?.distanceMeters ?: routeResult.totalDistanceMeters),
            fuelReport = routeResult.fuelReport,
            multiModalRoutes = instantMultiModal,
            selectedTravelMode = activeMode
        )

        val candidateAreas = _uiState.value.microAreas.ifEmpty { repository.catalogMicroAreas }
        val lowCarbonResult = LowCarbonRoutePlanner.planOptimalRoutes(
            origin = originLoc,
            destination = destLocation,
            destinationName = prediction.primaryText,
            candidateParkingAreas = candidateAreas,
            ztlZones = combinedZones,
            fuelType = fuelType,
            isItalian = _uiState.value.languagePreference != "en"
        )

        _uiState.update {
            it.copy(
                searchQuery = prediction.primaryText,
                selectedDestination = destinationInfo,
                inspectedMapPoint = null,
                lowCarbonPlans = lowCarbonResult.allPlans,
                activeLowCarbonPlan = lowCarbonResult.recommendedPlan,
                showLowCarbonPlanner = false,
                isLoadingMultiModalRoutes = true
            )
        }
        val countryLabel = prediction.secondaryText.substringAfterLast(",").trim().ifBlank { "Locale" }
        repository.updateCurrentLocationCity(destLocation, prediction.primaryText, countryLabel)
        repository.searchParkingAroundLocation(destLocation, 1500.0, prediction.primaryText)

        // Upgrade asynchronously with Google Directions / OSRM / Overpass multi-modal routes & live speed cameras
        viewModelScope.launch {
            val realRoute = DestinationRouteHelper.calculateRouteAsync(
                origin = originLoc,
                destination = destLocation,
                destTitle = prediction.primaryText,
                ztlZones = combinedZones,
                optimizationMode = _uiState.value.routeOptimizationMode,
                avoidZtl = true,
                fuelType = fuelType
            )
            val allModeRoutes = try {
                multiModalRoutingService.calculateAllModes(
                    origin = originLoc,
                    destination = destLocation,
                    destinationName = prediction.primaryText,
                    ztlZones = combinedZones,
                    avoidZtlForDrive = true
                )
            } catch (_: Exception) {
                instantMultiModal
            }
            val liveCams = repository.refreshLiveSpeedCamerasAround(destLocation, 15000.0)
            _uiState.update { current ->
                val curDest = current.selectedDestination ?: return@update current
                if (curDest.title != prediction.primaryText) return@update current
                val curMode = curDest.selectedTravelMode
                val curSummary = allModeRoutes[curMode]
                current.copy(
                    selectedDestination = curDest.copy(
                        etaMinutes = if (curMode == NavigationTravelMode.DRIVE) realRoute.etaMinutes else (curSummary?.durationMinutes ?: realRoute.etaMinutes),
                        routePolyline = if (curMode == NavigationTravelMode.DRIVE) realRoute.polylinePoints else (curSummary?.polylinePoints ?: realRoute.polylinePoints),
                        turnByTurnSteps = realRoute.steps,
                        intersectingZtlZones = realRoute.intersectingZtlZones,
                        isRouteCrossingActiveZtl = realRoute.isCrossingActiveZtl || (matchingZtl != null),
                        totalDistanceMeters = if (curMode == NavigationTravelMode.DRIVE) realRoute.totalDistanceMeters else (curSummary?.distanceMeters ?: realRoute.totalDistanceMeters),
                        fuelReport = realRoute.fuelReport,
                        multiModalRoutes = allModeRoutes
                    ),
                    speedCameras = if (liveCams.isNotEmpty()) liveCams else current.speedCameras,
                    isLoadingMultiModalRoutes = false
                )
            }
        }
        scanPublicCamerasForDestination(prediction.primaryText, destLocation, destinationInfo.etaMinutes)
        refreshWeatherForLocation(
            location = destLocation,
            locationLabel = prediction.primaryText,
            context = appContext,
            forceRefresh = false
        )
    }

    private var historicalAvailabilityJob: kotlinx.coroutines.Job? = null

    fun loadHistoricalAvailability(area: MicroArea) {
        historicalAvailabilityJob?.cancel()
        val manager = repository.firestoreSyncManager
        if (manager != null) {
            historicalAvailabilityJob = viewModelScope.launch {
                manager.observeHistoricalAvailability(area).collect { availability ->
                    _uiState.update { it.copy(selectedAreaHistoricalAvailability = availability) }
                }
            }
        } else {
            val baseline = com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
            _uiState.update { it.copy(selectedAreaHistoricalAvailability = baseline) }
        }
    }

    fun setUserLocation(latLng: LatLng, context: Context? = null) {
        updateRealTimeNavigationGps(
            latLng = latLng,
            speedKmh = _uiState.value.currentSpeedKmh,
            bearingDegrees = _uiState.value.activeNavigation?.currentBearingDegrees,
            accuracyMeters = null,
            context = context
        )
    }

    /**
     * High-frequency real-time GPS handler (Maps + Waze + Radarbot follow-me engine).
     * Updates active turn-by-turn navigation continuously, detects off-route & Radarbot/Waze
     * proximity every tick, and throttles heavy geocoding/Overpass network calls to >= 250m moves.
     */
    fun updateRealTimeNavigationGps(
        latLng: LatLng,
        speedKmh: Int = _uiState.value.currentSpeedKmh,
        bearingDegrees: Float? = null,
        accuracyMeters: Float? = null,
        context: Context? = null
    ) {
        val safeSpeed = speedKmh.coerceIn(0, 260)
        val currentState = _uiState.value
        val activeRadarWarning = repository.checkSpeedCameraWarning(latLng, safeSpeed, bearingDegrees)
        val nearbyWazeAlert = currentState.wazeRoadAlerts
            .filter { it.isActive }
            .map { it to SmartNavigatorEngine.calculateDistanceMeters(latLng, LatLng(it.latitude, it.longitude)) }
            .filter { it.second <= 750 }
            .minByOrNull { it.second }
            ?.first

        val updatedNav = currentState.activeNavigation?.let { nav ->
            val progressed = SmartNavigatorEngine.updateNavigationWithLiveGps(
                session = nav,
                liveLocation = latLng,
                liveSpeedKmh = safeSpeed,
                liveBearingDegrees = bearingDegrees,
                accuracyMeters = accuracyMeters,
                activeSignals = currentState.activeSignals
            )
            progressed.copy(
                isFollowCameraEnabled = currentState.isNavFollowCameraEnabled,
                liveRadarWarning = activeRadarWarning,
                nearbyWazeAlertsCount = currentState.wazeRoadAlerts.count { w ->
                    w.isActive && SmartNavigatorEngine.calculateDistanceMeters(latLng, LatLng(w.latitude, w.longitude)) <= 1200
                }
            )
        }

        _uiState.update {
            it.copy(
                userLocation = latLng,
                hasLocationPermission = true,
                currentSpeedKmh = safeSpeed,
                activeSpeedCameraWarning = activeRadarWarning,
                activeWazeAlertWarning = nearbyWazeAlert,
                activeNavigation = updatedNav
            )
        }

        checkZtlProximity(latLng, context)

        // Automatic off-route recalculation (throttled to every 12 seconds)
        if (updatedNav != null && updatedNav.isOffRoute && !updatedNav.isArrived) {
            val now = System.currentTimeMillis()
            if (now - lastOffRouteRerouteEpochMs > 12_000L) {
                lastOffRouteRerouteEpochMs = now
                val recalculated = SmartNavigatorEngine.rerouteAvoidZtl(
                    session = updatedNav,
                    avoidZtl = updatedNav.avoidZtlEnabled,
                    activeSignals = _uiState.value.activeSignals
                ).copy(
                    currentSpeedKmh = safeSpeed,
                    gpsAccuracyMeters = updatedNav.gpsAccuracyMeters,
                    isFollowCameraEnabled = _uiState.value.isNavFollowCameraEnabled,
                    liveRadarWarning = activeRadarWarning,
                    currentBearingDegrees = updatedNav.currentBearingDegrees,
                    nearbyWazeAlertsCount = updatedNav.nearbyWazeAlertsCount
                )
                _uiState.update {
                    it.copy(
                        activeNavigation = recalculated,
                        toastMessage = "🔄 Ricalcolo percorso automatico in corso..."
                    )
                }
            }
        }

        // Throttle heavy reverse-geocode / Overpass API calls unless moved >= 250m
        val prevHeavy = lastHeavyGpsRefreshLocation
        val movedMeters = if (prevHeavy != null) {
            SmartNavigatorEngine.calculateDistanceMeters(prevHeavy, latLng)
        } else Int.MAX_VALUE

        if (movedMeters >= 250) {
            lastHeavyGpsRefreshLocation = latLng
            viewModelScope.launch {
                val info = PlacesAutocompleteService().reverseGeocode(latLng, context)
                val locality = info?.locality ?: "La tua Zona"
                val country = info?.country ?: "Locale"
                repository.updateCurrentLocationCity(latLng, locality, country)
                val currentAreas = _uiState.value.microAreas
                val farFromLoadedAreas = currentAreas.firstOrNull()?.let { first ->
                    ZtlZone.haversineDistanceMeters(
                        latLng.latitude,
                        latLng.longitude,
                        first.latitude,
                        first.longitude
                    ) > 3000.0
                } ?: true
                if (currentAreas.isEmpty() || farFromLoadedAreas) {
                    repository.searchParkingAroundLocation(latLng, 1500.0, locality)
                }
                val liveCams = repository.refreshLiveSpeedCamerasAround(latLng, 15000.0)
                val category = _uiState.value.selectedPoiCategory
                val refreshedPois = if (category != PublicPoiCategory.PARKING) {
                    publicPoiService.fetchPublicPoisAround(latLng, category)
                } else {
                    publicPoiService.getOfflineFallbackPois(latLng, PublicPoiCategory.ALL_PUBLIC, 12000)
                }
                _uiState.update { current ->
                    current.copy(
                        selectedCity = repository.selectedCity.value,
                        speedCameras = if (liveCams.isNotEmpty()) liveCams else current.speedCameras,
                        publicPois = if (refreshedPois.isNotEmpty()) refreshedPois else current.publicPois
                    )
                }
            }
            refreshWeatherForLocation(
                location = latLng,
                locationLabel = _uiState.value.selectedCity.name,
                context = context ?: appContext,
                forceRefresh = false
            )
        }
    }

    fun refreshUserGps(context: Context, onComplete: ((LatLng) -> Unit)? = null) {
        try {
            val fusedClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
            fusedClient.getCurrentLocation(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { loc ->
                if (loc != null) {
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    setUserLocation(latLng, context)
                    _uiState.update {
                        it.copy(toastMessage = "📍 GPS preciso agganciato (±${loc.accuracy.toInt()}m)")
                    }
                    onComplete?.invoke(latLng)
                } else {
                    fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            val latLng = LatLng(lastLoc.latitude, lastLoc.longitude)
                            setUserLocation(latLng, context)
                            _uiState.update {
                                it.copy(toastMessage = "📍 GPS: Posizione rilevata nella tua zona")
                            }
                            onComplete?.invoke(latLng)
                        } else {
                            val fallback = _uiState.value.userLocation
                            if (fallback != null) {
                                setUserLocation(fallback, context)
                                onComplete?.invoke(fallback)
                            } else {
                                _uiState.update {
                                    it.copy(toastMessage = "📡 Attiva il GPS o tocca un punto sulla mappa")
                                }
                            }
                        }
                    }
                }
            }.addOnFailureListener {
                val fallback = _uiState.value.userLocation
                if (fallback != null) {
                    setUserLocation(fallback, context)
                    onComplete?.invoke(fallback)
                } else {
                    _uiState.update {
                        it.copy(toastMessage = "📡 GPS non disponibile: cerca una località o tocca la mappa")
                    }
                }
            }
        } catch (e: SecurityException) {
            _uiState.update { it.copy(toastMessage = "Permesso di localizzazione richiesto per il GPS") }
        }
    }

    private var departureCountdownJob: kotlinx.coroutines.Job? = null

    fun startFiveMinuteDepartureCountdown(
        areaId: String? = null,
        streetName: String? = null
    ) {
        departureCountdownJob?.cancel()

        val activeStay = _uiState.value.userProfile.activeStay
        val savedCar = _uiState.value.savedCarLocation
        val defaultArea = _uiState.value.microAreas.firstOrNull { it.id == (areaId ?: activeStay?.microAreaId) }
            ?: _uiState.value.microAreas.firstOrNull()

        val targetAreaId = areaId ?: activeStay?.microAreaId ?: defaultArea?.id ?: "local_area"
        val targetAreaName = defaultArea?.name ?: activeStay?.microAreaName ?: _uiState.value.selectedCity.name
        val targetStreet = streetName ?: defaultArea?.streetName ?: savedCar?.address ?: "Posizione Corrente"
        val targetLat = defaultArea?.latitude ?: savedCar?.latitude ?: _uiState.value.userLocation?.latitude ?: _uiState.value.selectedCity.center.latitude
        val targetLng = defaultArea?.longitude ?: savedCar?.longitude ?: _uiState.value.userLocation?.longitude ?: _uiState.value.selectedCity.center.longitude

        val initialSession = DepartureCountdownSession(
            spotId = UUID.randomUUID().toString(),
            microAreaId = targetAreaId,
            microAreaName = targetAreaName,
            streetAddress = targetStreet,
            latitude = targetLat,
            longitude = targetLng,
            startEpochMs = System.currentTimeMillis(),
            totalSeconds = 300,
            remainingSeconds = 300,
            isActive = true
        )

        // Broadcast to community as departure signal (5 minutes)
        repository.submitDepartureSignal(targetAreaId, 5)

        _uiState.update {
            it.copy(
                activeDepartureCountdown = initialSession,
                toastMessage = "Timer 5 min avviato: segnale di partenza inviato alla community!"
            )
        }

        departureCountdownJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value.activeDepartureCountdown ?: break
                if (current.remainingSeconds <= 1) {
                    confirmDepartureTimerLiberated(isAutomatic = true)
                    break
                } else {
                    _uiState.update { state ->
                        state.copy(
                            activeDepartureCountdown = current.copy(
                                remainingSeconds = current.remainingSeconds - 1
                            )
                        )
                    }
                }
            }
        }
    }

    fun extendDepartureCountdown(additionalMinutes: Int = 2) {
        val current = _uiState.value.activeDepartureCountdown ?: return
        val addedSec = additionalMinutes * 60
        _uiState.update {
            it.copy(
                activeDepartureCountdown = current.copy(
                    totalSeconds = current.totalSeconds + addedSec,
                    remainingSeconds = current.remainingSeconds + addedSec
                ),
                toastMessage = "Timer partenza esteso di +$additionalMinutes minuti"
            )
        }
    }

    fun confirmDepartureTimerLiberated(isAutomatic: Boolean = false) {
        departureCountdownJob?.cancel()
        departureCountdownJob = null

        // Clean up stay if registered
        if (_uiState.value.userProfile.activeStay != null) {
            repository.clearActiveStay()
        }

        _uiState.update {
            it.copy(
                activeDepartureCountdown = null,
                toastMessage = if (isAutomatic) {
                    "Tempo scaduto: posto liberato! Grazie per l'aiuto alla community 🎉"
                } else {
                    "Hai liberato il posto! +50 punti Karma assegnati 🎉"
                }
            )
        }
    }

    fun cancelDepartureCountdown() {
        departureCountdownJob?.cancel()
        departureCountdownJob = null
        _uiState.update {
            it.copy(
                activeDepartureCountdown = null,
                toastMessage = "Timer di partenza annullato"
            )
        }
    }

    fun setRouteOptimizationMode(mode: com.example.util.RouteOptimizationMode) {
        _uiState.update { it.copy(routeOptimizationMode = mode) }
        val currentDest = _uiState.value.selectedDestination ?: return
        val originLoc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val fuelType = _uiState.value.userProfile.vehicleFuelType
        val routeResult = DestinationRouteHelper.calculateRoute(
            origin = originLoc,
            destination = currentDest.location,
            destTitle = currentDest.title,
            ztlZones = _uiState.value.ztlZones,
            optimizationMode = mode,
            avoidZtl = true,
            fuelType = fuelType
        )
        _uiState.update {
            it.copy(
                selectedDestination = currentDest.copy(
                    etaMinutes = routeResult.etaMinutes,
                    routePolyline = routeResult.polylinePoints,
                    turnByTurnSteps = routeResult.steps,
                    intersectingZtlZones = routeResult.intersectingZtlZones,
                    isRouteCrossingActiveZtl = routeResult.isCrossingActiveZtl,
                    totalDistanceMeters = routeResult.totalDistanceMeters,
                    fuelReport = routeResult.fuelReport
                )
            )
        }
    }

    fun dismissSelectedDestination() {
        _uiState.update { it.copy(selectedDestination = null) }
    }

    fun startNavigationToDestination(
        dest: SelectedDestinationInfo,
        travelMode: NavigationTravelMode = dest.selectedTravelMode
    ) {
        startNavigation(
            destinationId = "dest_${System.currentTimeMillis()}",
            destinationName = dest.title,
            destinationAddress = dest.address,
            destinationLocation = dest.location,
            parkingProbability = 85,
            travelMode = travelMode,
            precomputedSummary = dest.multiModalRoutes[travelMode]
        )
        dismissSelectedDestination()
    }

    fun scanPublicCamerasForDestination(name: String, location: LatLng, etaMinutes: Int = 10) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAiCameraScanning = true) }
            val recentSignals = _uiState.value.activeSignals.size.coerceAtLeast(3)
            val result = cameraVisionService.scanPublicCamerasAtDestination(
                destinationName = name,
                destinationLocation = location,
                etaMinutes = etaMinutes,
                recentCommunitySignalsCount = recentSignals
            )
            _uiState.update {
                it.copy(
                    aiCameraScanResult = result,
                    isAiCameraScanning = false
                )
            }
        }
    }

    fun toggleAiCameraDetailSheet(show: Boolean) {
        _uiState.update { it.copy(showAiCameraDetailSheet = show) }
    }

    fun updateUserSettings(settings: UserSettings, context: Context? = null) {
        val ctx = context ?: appContext
        val previousBatterySaver = _uiState.value.userSettings.adaptiveGpsBatterySaverEnabled
        repository.updateUserSettings(settings)
        _uiState.update { it.copy(userSettings = settings) }
        if (ctx != null) {
            UserPreferencesManager.setThemeMode(ctx, settings.themeMode)
        }
        if (ctx != null && settings.adaptiveGpsBatterySaverEnabled != previousBatterySaver) {
            com.example.util.ZtlGpsLocationMonitorService.updateBatterySaverSetting(
                ctx,
                settings.adaptiveGpsBatterySaverEnabled
            )
        } else if (ctx != null) {
            UserPreferencesManager.setAdaptiveGpsBatterySaverEnabled(ctx, settings.adaptiveGpsBatterySaverEnabled)
        }
    }

    fun setThemeMode(mode: ThemeMode, context: Context? = null) {
        updateUserSettings(_uiState.value.userSettings.copy(themeMode = mode), context ?: appContext)
    }

    fun toggleThemeMode(currentlyDark: Boolean, context: Context? = null) {
        val targetMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(targetMode, context)
    }

    fun completeOnboarding() {
        repository.completeOnboarding()
        _uiState.update { it.copy(userSettings = it.userSettings.copy(hasCompletedOnboarding = true)) }
    }

    fun toggleSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun toggleLeaderboardSheet(show: Boolean) {
        _uiState.update { it.copy(showLeaderboardSheet = show) }
    }

    private fun syncFcmTopicsAndToken(
        uid: String?,
        favoriteIds: Set<String> = _uiState.value.userProfile.favoriteAreaIds,
        threshold: Int = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
        alertsEnabled: Boolean = _uiState.value.userProfile.favoriteAvailabilityAlertsEnabled
    ) {
        val ctx = appContext
        try {
            val fcm = FirebaseMessaging.getInstance()
            if (alertsEnabled) {
                fcm.subscribeToTopic("parking_alerts")
                favoriteIds.take(40).forEach { favId ->
                    fcm.subscribeToTopic(FcmThresholdNotificationHandler.buildTopicNameForFavorite(favId))
                }
            }
            if (uid != null) {
                val cachedToken = ctx?.let { UserPreferencesManager.getFcmDeviceToken(it) }
                if (!cachedToken.isNullOrBlank()) {
                    repository.syncFcmConfigurationToFirestore(uid, threshold, alertsEnabled, cachedToken)
                }
                fcm.token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        ctx?.let { UserPreferencesManager.saveFcmDeviceToken(it, token) }
                        repository.syncFcmConfigurationToFirestore(uid, threshold, alertsEnabled, token)
                    }
                }
            }
        } catch (_: Exception) {
            if (uid != null) {
                val cachedToken = ctx?.let { UserPreferencesManager.getFcmDeviceToken(it) }
                repository.syncFcmConfigurationToFirestore(uid, threshold, alertsEnabled, cachedToken)
            }
        }
    }

    fun initFirestoreSync(manager: FirestoreSyncManager) {
        val uid = _uiState.value.currentUser?.uid
        repository.attachFirestoreSync(manager, uid)
        if (uid != null) {
            syncFcmTopicsAndToken(uid = uid)
            viewModelScope.launch {
                manager.observeChatHistory(uid).collect { savedMessages ->
                    if (savedMessages.isNotEmpty() && _uiState.value.chatMessages.isEmpty()) {
                        _uiState.update { it.copy(chatMessages = savedMessages) }
                    }
                }
            }
        }
    }

    fun toggleChatSheet(show: Boolean) {
        _uiState.update { it.copy(showChatSheet = show) }
        if (show && _uiState.value.chatMessages.isEmpty()) {
            val welcomeMsg = GeminiChatMessage(
                sender = GeminiChatSender.MODEL,
                text = "Ciao! Sono **ParkPulse Copilot**, il tuo assistente di navigazione urbana, sosta intelligente e varchi ZTL per **${_uiState.value.selectedCity.name}**.\n\n" +
                        "Come posso aiutarti oggi?\n" +
                        "• Verificare orari telecamere e zone ambientali/ZTL locali\n" +
                        "• Trovare stalli strisce bianche (gratuite) o colonnine EV\n" +
                        "• Allerte cantieri, deviazioni e pulizia strade programmata\n" +
                        "• Tariffe sosta locali e percorsi eco-anti-ZTL in tempo reale",
                modelUsed = _uiState.value.selectedChatModel.displayName,
                isMapsGrounded = true,
                isSearchGrounded = true,
                groundingSources = listOf("Google Maps Live Data", "Mobilità Locale • ${_uiState.value.selectedCity.name}")
            )
            _uiState.update { it.copy(chatMessages = listOf(welcomeMsg)) }
        }
    }

    fun setChatModel(model: GeminiChatModelType) {
        _uiState.update { it.copy(selectedChatModel = model) }
    }

    fun setGroundingChoice(choice: GroundingToolChoice) {
        _uiState.update { it.copy(selectedGroundingChoice = choice) }
    }

    fun sendChatMessage(userText: String, customApiKey: String? = null) {
        if (userText.isBlank()) return
        val currentCity = _uiState.value.selectedCity.name
        val currentModel = _uiState.value.selectedChatModel
        val groundingChoice = _uiState.value.selectedGroundingChoice

        val userMessage = GeminiChatMessage(
            sender = GeminiChatSender.USER,
            text = userText.trim(),
            modelUsed = currentModel.displayName
        )

        val updatedHistory = _uiState.value.chatMessages + userMessage
        _uiState.update {
            it.copy(
                chatMessages = updatedHistory,
                isChatLoading = true
            )
        }

        // Persist user message to Firestore if authenticated
        val currentUid = _uiState.value.currentUser?.uid
        val syncManager = repository.firestoreSyncManager
        if (currentUid != null && syncManager != null) {
            viewModelScope.launch {
                syncManager.saveChatMessage(currentUid, userMessage)
            }
        }

        viewModelScope.launch {
            try {
                val responseMessage = multiTurnChatService.sendMultiTurnMessage(
                    history = updatedHistory,
                    userMessage = userText.trim(),
                    modelType = currentModel,
                    groundingChoice = groundingChoice,
                    userCityName = currentCity,
                    customApiKey = customApiKey
                )

                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages + responseMessage,
                        isChatLoading = false
                    )
                }

                // Persist model response to Firestore
                if (currentUid != null && syncManager != null) {
                    syncManager.saveChatMessage(currentUid, responseMessage)
                }
            } catch (e: Exception) {
                android.util.Log.w("ParkingViewModel", "Failed to send chat message: ${e.message}")
                val errorMsg = GeminiChatMessage(
                    sender = GeminiChatSender.MODEL,
                    text = "Non è stato possibile contattare il servizio Gemini. Verifica la connessione di rete.",
                    modelUsed = currentModel.displayName
                )
                _uiState.update {
                    it.copy(
                        chatMessages = it.chatMessages + errorMsg,
                        isChatLoading = false
                    )
                }
            }
        }
    }

    fun clearChatHistory() {
        _uiState.update { it.copy(chatMessages = emptyList()) }
        val currentUid = _uiState.value.currentUser?.uid
        val syncManager = repository.firestoreSyncManager
        if (currentUid != null && syncManager != null) {
            viewModelScope.launch {
                syncManager.clearChatHistory(currentUid)
            }
        }
    }

    fun toggleFavorite(areaId: String) {
        val uid = _uiState.value.currentUser?.uid
        val willBeFavorite = !_uiState.value.userProfile.favoriteAreaIds.contains(areaId)
        repository.toggleFavorite(areaId, uid)
        try {
            val fcm = FirebaseMessaging.getInstance()
            val topic = FcmThresholdNotificationHandler.buildTopicNameForFavorite(areaId)
            if (willBeFavorite) fcm.subscribeToTopic(topic) else fcm.unsubscribeFromTopic(topic)
        } catch (_: Exception) {
        }
        syncFcmTopicsAndToken(
            uid = uid,
            favoriteIds = repository.userProfile.value.favoriteAreaIds
        )
        refreshHomeWidgetNow()
        if (willBeFavorite && _uiState.value.userProfile.favoriteAvailabilityAlertsEnabled) {
            appContext?.let { ctx ->
                FavoriteAvailabilityWorker.triggerImmediateCheck(
                    context = ctx,
                    thresholdPercent = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
                    forceNotify = false
                )
            }
        }
    }

    fun saveFavoriteAddress(
        name: String,
        streetName: String,
        latitude: Double,
        longitude: Double,
        baselineAvailability: Int = 75,
        blueLineTariff: String = "1,50 €/h",
        hasEvCharging: Boolean = false,
        isZtlBoundary: Boolean = false
    ) {
        val uid = _uiState.value.currentUser?.uid
        val saved = repository.saveFavoriteAddress(
            name = name,
            streetName = streetName,
            latitude = latitude,
            longitude = longitude,
            baselineAvailability = baselineAvailability,
            blueLineTariff = blueLineTariff,
            hasEvCharging = hasEvCharging,
            isZtlBoundary = isZtlBoundary,
            userId = uid
        )
        syncFcmTopicsAndToken(
            uid = uid,
            favoriteIds = repository.userProfile.value.favoriteAreaIds
        )
        refreshHomeWidgetNow()
        _uiState.update {
            it.copy(
                selectedMicroArea = saved,
                toastMessage = "Indirizzo '${saved.name}' salvato su Firestore e monitorato con FCM!"
            )
        }
        if (_uiState.value.userProfile.favoriteAvailabilityAlertsEnabled) {
            appContext?.let { ctx ->
                FavoriteAvailabilityWorker.triggerImmediateCheck(
                    context = ctx,
                    thresholdPercent = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
                    forceNotify = false
                )
            }
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        repository.toggleNotifications(enabled)
        _uiState.update {
            it.copy(
                toastMessage = if (enabled) "Notifiche e avvisi ZTL/sosta attivati" else "Notifiche disattivate"
            )
        }
    }

    fun toggleZtlSheet(show: Boolean) {
        _uiState.update { it.copy(showZtlSheet = show) }
    }

    fun togglePrivacyDialog(show: Boolean) {
        _uiState.update { it.copy(showPrivacyDialog = show) }
    }

    fun deleteAccountAndData() {
        repository.deleteAccountData()
        _uiState.update {
            it.copy(
                showPrivacyDialog = false,
                toastMessage = "Account e tutti i dati personali eliminati con successo."
            )
        }
    }

    /**
     * Resets all user profile data, stats, points, vehicles, and history to a brand new profile.
     */
    fun resetProfileToNew() {
        repository.resetProfileToNew()
        _uiState.update {
            it.copy(
                toastMessage = "Profilo azzerato con successo: ora sei un Nuovo Pilota!"
            )
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun initDatabase(context: Context) {
        appContext = context.applicationContext
        val db = ParkingDatabase.getInstance(context)
        repository.attachDatabase(db)
        val isOverlayVisible = UserPreferencesManager.isParkingNearMeOverlayVisible(context)
        val alertsEnabled = UserPreferencesManager.areFavoriteAvailabilityAlertsEnabled(context)
        val alertThreshold = UserPreferencesManager.getFavoriteAvailabilityThreshold(context)
        val monitoredSpotsEnabled = UserPreferencesManager.areMonitoredSpotAlertsEnabled(context)
        val surroundingDecongestionEnabled = UserPreferencesManager.areSurroundingDecongestionAlertsEnabled(context)
        val mutedMonitoredIds = UserPreferencesManager.getMutedMonitoredAreaIds(context)
        val primaryWidgetFavId = UserPreferencesManager.getPrimaryWidgetFavoriteId(context)
        val ztlMonitorEnabled = UserPreferencesManager.isZtlGeoJsonMonitorEnabled(context)
        val batterySaverEnabled = UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(context)
        val savedThemeMode = UserPreferencesManager.getThemeMode(context)
        val lowSpotsEnabled = UserPreferencesManager.areLowSpotsAlertsEnabled(context)
        val lowSpotsThreshold = UserPreferencesManager.getLowSpotsThreshold(context)
        val mutedLowSpotsIds = UserPreferencesManager.getMutedLowSpotsAreaIds(context)
        val preferredTravelMode = UserPreferencesManager.getPreferredTravelMode(context)

        com.example.util.ZtlGpsLocationMonitorService.currentBatterySaverEnabled = batterySaverEnabled
        repository.toggleFavoriteAvailabilityAlerts(alertsEnabled)
        repository.toggleSurroundingDecongestionAlerts(surroundingDecongestionEnabled, context)
        repository.setFavoriteAvailabilityThreshold(alertThreshold)
        repository.syncMonitoringPreferencesToProfile(
            monitoredAlertsEnabled = monitoredSpotsEnabled,
            mutedAreaIds = mutedMonitoredIds,
            primaryWidgetAreaId = primaryWidgetFavId
        )
        repository.syncLowSpotsPreferencesToProfile(
            alertsEnabled = lowSpotsEnabled,
            threshold = lowSpotsThreshold,
            mutedIds = mutedLowSpotsIds
        )
        val syncedSettings = _uiState.value.userSettings.copy(
            showParkingNearMeOverlay = isOverlayVisible,
            adaptiveGpsBatterySaverEnabled = batterySaverEnabled,
            themeMode = savedThemeMode ?: _uiState.value.userSettings.themeMode
        )
        repository.updateUserSettings(syncedSettings)
        _uiState.update {
            it.copy(
                isZtlGeoJsonMonitorEnabled = ztlMonitorEnabled,
                showParkingNearMeOverlay = isOverlayVisible,
                selectedTravelMode = preferredTravelMode,
                selectedAreaTravelMode = preferredTravelMode,
                userSettings = syncedSettings,
                userProfile = it.userProfile.copy(
                    favoriteAvailabilityAlertsEnabled = alertsEnabled,
                    favoriteAvailabilityAlertThreshold = alertThreshold,
                    monitoredSpotReleaseAlertsEnabled = monitoredSpotsEnabled,
                    surroundingDecongestionAlertsEnabled = surroundingDecongestionEnabled,
                    mutedMonitoredAreaIds = mutedMonitoredIds,
                    primaryWidgetFavoriteAreaId = primaryWidgetFavId,
                    lowSpotsAlertsEnabled = lowSpotsEnabled,
                    lowSpotsAlertThreshold = lowSpotsThreshold,
                    mutedLowSpotsAreaIds = mutedLowSpotsIds
                )
            )
        }
        refreshHomeWidgetNow(context)
        if (alertsEnabled || monitoredSpotsEnabled || surroundingDecongestionEnabled || lowSpotsEnabled) {
            FavoriteAvailabilityWorker.schedulePeriodicMonitoring(context, alertThreshold)
        } else {
            FavoriteAvailabilityWorker.cancelPeriodicMonitoring(context)
        }
        if (lowSpotsEnabled) {
            FavoriteLowSpotsMonitorService.startMonitoring(context)
        }
    }

    fun toggleParkingNearMeOverlay(context: Context? = null, isVisible: Boolean? = null) {
        val newVisible = isVisible ?: !_uiState.value.showParkingNearMeOverlay
        context?.let {
            UserPreferencesManager.setParkingNearMeOverlayVisible(it, newVisible)
        }
        _uiState.update {
            it.copy(
                showParkingNearMeOverlay = newVisible,
                userSettings = it.userSettings.copy(showParkingNearMeOverlay = newVisible)
            )
        }
        repository.updateUserSettings(_uiState.value.userSettings.copy(showParkingNearMeOverlay = newVisible))
    }

    fun toggleOfflineMode() {
        repository.toggleOfflineMode()
        val willBeOffline = !repository.isOfflineMode.value
        _uiState.update {
            it.copy(
                toastMessage = if (willBeOffline) "Modalità Offline simulata: dati caricati dalla cache locale Room" else "Tornato Online: sincronizzazione attiva"
            )
        }
    }

    fun selectSubBlock(block: RadarSubBlockDensity?) {
        _uiState.update { it.copy(selectedSubBlock = block) }
    }

    fun selectSector(sector: DistrictSector) {
        val currentBlocks = _uiState.value.radarSubBlocks
        val keyToken = sector.key.lowercase()
        val titleTokens = sector.title.lowercase().split(" ", "-", "/").filter { it.length >= 3 }
        val matchedBlock = currentBlocks.firstOrNull { block ->
            val haystack = "${block.id} ${block.name} ${block.shortName} ${block.description}".lowercase()
            haystack.contains(keyToken) || titleTokens.any { token -> haystack.contains(token) }
        } ?: currentBlocks.minByOrNull { kotlin.math.abs(it.availabilityPercent - sector.availabilityPercent) }

        _uiState.update {
            it.copy(
                selectedSubBlock = matchedBlock,
                toastMessage = "${sector.title}: ${sector.availabilityPercent}% disponibilità (~${sector.availableSpotsEstimate} stalli)"
            )
        }
    }

    fun setCopilotModel(model: CopilotModelChoice) {
        _uiState.update { it.copy(copilotModel = model) }
        runCopilotAssessment(_uiState.value.copilotTargetStreet, model)
    }

    fun runCopilotAssessment(
        street: String,
        model: CopilotModelChoice = _uiState.value.copilotModel
    ) {
        _uiState.update {
            it.copy(
                copilotTargetStreet = street,
                copilotModel = model,
                copilotIsLoading = true
            )
        }
        viewModelScope.launch {
            val result = copilotService.analyzeRomanParkingQuery(
                query = "Verifica ZTL, orari lavaggio strade, tariffe strisce e alternative per $street (${_uiState.value.selectedCity.name})",
                targetStreet = street,
                modelChoice = model,
                cityName = _uiState.value.selectedCity.name
            )
            _uiState.update {
                it.copy(
                    copilotIsLoading = false,
                    copilotResult = result
                )
            }
        }
    }

    fun setFilterActivityType(type: UserActivityType?) {
        _uiState.update { it.copy(filterActivityType = type) }
    }

    fun dismissCongestionAlert() {
        _uiState.update { it.copy(activeCongestionAlertSubBlock = null) }
    }

    fun dismissSpotAlert() {
        _uiState.update { it.copy(activeSpotAvailableAlertSignal = null) }
    }

    fun checkCongestionProximity(position: LatLng, context: Context? = null) {
        val userProf = _uiState.value.userProfile
        if (!userProf.notificationsEnabled || !userProf.congestionAlertsEnabled) return
        context?.let { ctx ->
            val alertedBlock = ParkingNotificationService.checkCongestionProximity(
                userLat = position.latitude,
                userLng = position.longitude,
                subBlocks = _uiState.value.radarSubBlocks,
                context = ctx
            )
            if (alertedBlock != null) {
                _uiState.update { it.copy(activeCongestionAlertSubBlock = alertedBlock) }
            }
        }
    }

    fun checkHapticProximity(position: LatLng, context: Context? = null) {
        val userProf = _uiState.value.userProfile
        if (!userProf.hapticFeedbackEnabled || context == null) return
        HapticFeedbackHelper.checkAndVibrateMonitoredZoneProximity(
            context = context,
            userLocation = position,
            microAreas = _uiState.value.microAreas,
            enabled = userProf.hapticFeedbackEnabled
        )
        HapticFeedbackHelper.checkAndVibrateHighDensityProximity(
            context = context,
            userLocation = position,
            radarSubBlocks = _uiState.value.radarSubBlocks,
            enabled = userProf.hapticFeedbackEnabled
        )
    }

    fun toggleHapticFeedback(enabled: Boolean) {
        repository.toggleHapticFeedback(enabled)
        _uiState.update {
            it.copy(
                toastMessage = if (enabled) "Feedback tattile attivato (zone monitorate & alta densità AI)"
                else "Feedback tattile disattivato"
            )
        }
    }

    fun toggleContributorBadgeDialog(show: Boolean) {
        _uiState.update { it.copy(showContributorBadgeDialog = show) }
    }

    fun toggleHazardSubmissionDialog(show: Boolean) {
        _uiState.update { it.copy(showHazardSubmissionDialog = show) }
    }

    fun submitParkingHazardReport(
        type: ParkingHazardType,
        title: String,
        description: String,
        street: String,
        lat: Double,
        lon: Double,
        context: Context
    ) {
        val currentUser = _uiState.value.currentUser
        val userId = currentUser?.uid ?: "driver_local_${UUID.randomUUID().toString().take(8)}"
        val userEmail = currentUser?.email ?: "driver@parkpulse.app"
        val userName = currentUser?.displayName ?: _uiState.value.userProfile.username.ifBlank { "Community Driver" }

        val hazardReport = ParkingHazardReport(
            id = UUID.randomUUID().toString(),
            userId = userId,
            userEmail = userEmail,
            userName = userName,
            hazardType = type,
            title = title,
            description = description,
            streetAddress = street,
            latitude = lat,
            longitude = lon,
            microAreaId = _uiState.value.selectedMicroArea?.id ?: "",
            timestampEpochMs = System.currentTimeMillis(),
            status = "ACTIVE",
            confirmationsCount = 1
        )

        repository.recordParkingHazardReward(points = 40)
        HapticFeedbackHelper.vibrateMonitoredZoneApproaching(context)

        viewModelScope.launch {
            try {
                repository.firestoreSyncManager?.recordParkingHazardReport(hazardReport)
            } catch (e: Exception) {
                android.util.Log.w("ParkingViewModel", "Firestore recordParkingHazardReport: ${e.message}")
            }
        }

        _uiState.update { state ->
            state.copy(
                showHazardSubmissionDialog = false,
                userProfile = repository.userProfile.value,
                userActivities = repository.userActivities.value,
                parkingHazardReports = listOf(hazardReport) + state.parkingHazardReports,
                toastMessage = "Segnalazione '${type.titleIt}' inviata con successo! +40 punti Karma"
            )
        }
    }

    fun testMonitoredZoneHaptic(context: Context) {
        HapticFeedbackHelper.vibrateMonitoredZoneApproaching(context)
        _uiState.update { it.copy(toastMessage = "Vibrazione tattile: Zona di parcheggio monitorata nelle vicinanze") }
    }

    fun testHighDensityHaptic(context: Context) {
        HapticFeedbackHelper.vibrateHighDensityAiAreaApproaching(context)
        _uiState.update { it.copy(toastMessage = "Vibrazione tattile: Area ad alta densità / congestione AI nelle vicinanze") }
    }

    fun testBadgePromotionHaptic(context: Context) {
        HapticFeedbackHelper.vibrateBadgePromotion(context)
        _uiState.update { it.copy(toastMessage = "Vibrazione tattile celebrativa: Avanzamento Grado Community Contributor!") }
    }

    fun triggerTestCongestionAlert(context: Context) {
        val block = _uiState.value.radarSubBlocks.firstOrNull() ?: return
        _uiState.update { it.copy(activeCongestionAlertSubBlock = block) }
        ParkingNotificationService.sendHighCongestionAlert(
            context = context,
            subBlock = block,
            distanceMeters = 180,
            alternativeRecommendation = block.recommendation
        )
    }

    fun triggerTestSpotAvailableAlert(context: Context) {
        val currentArea = _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull()
        val signal = _uiState.value.activeSignals.firstOrNull() ?: DepartureSignal(
            id = "test-alert-sig",
            microAreaId = currentArea?.id ?: "local_area",
            microAreaName = currentArea?.name ?: _uiState.value.selectedCity.name,
            streetName = currentArea?.streetName ?: "Centro Locale",
            latitude = currentArea?.latitude ?: _uiState.value.selectedCity.center.latitude,
            longitude = currentArea?.longitude ?: _uiState.value.selectedCity.center.longitude,
            createdEpochMs = System.currentTimeMillis(),
            expiryEpochMs = System.currentTimeMillis() + 300_000L,
            userReliabilityPercent = 96,
            feedbackFoundCount = 3,
            feedbackNotFoundCount = 0,
            isUserSubmitted = false
        )
        _uiState.update { it.copy(activeSpotAvailableAlertSignal = signal) }
        ParkingNotificationService.sendNearbySpotAvailableAlert(
            context = context,
            signal = signal,
            matchReason = "Via salvata nei tuoi preferiti (${signal.streetName})"
        )
    }

    fun updateVehicleData(
        licensePlate: String,
        vehicleModel: String,
        vehiclePermit: VehiclePermitType,
        permitNumber: String,
        permitExpiryDate: String,
        isPermitActive: Boolean,
        vehicleFuelType: VehicleFuelType = _uiState.value.userProfile.vehicleFuelType,
        vehicleEmissionClass: VehicleEmissionClass = _uiState.value.userProfile.vehicleEmissionClass
    ) {
        repository.updateVehicleData(
            licensePlate = licensePlate,
            vehicleModel = vehicleModel,
            vehiclePermit = vehiclePermit,
            permitNumber = permitNumber,
            permitExpiryDate = permitExpiryDate,
            isPermitActive = isPermitActive,
            vehicleFuelType = vehicleFuelType,
            vehicleEmissionClass = vehicleEmissionClass
        )
        _uiState.update { it.copy(showVehiclePermitDialog = false) }
    }

    fun toggleVehiclePermitDialog(show: Boolean) {
        _uiState.update { it.copy(showVehiclePermitDialog = show) }
    }

    fun dismissZtlRouteBreachWarning() {
        _uiState.update { it.copy(pendingZtlRouteBreach = null) }
    }

    fun proceedAnywayWithZtlBreach() {
        val breach = _uiState.value.pendingZtlRouteBreach ?: return
        val origin = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val profile = _uiState.value.userProfile
        val session = SmartNavigatorEngine.createRoute(
            origin = origin,
            destinationId = "breach_dest",
            destinationName = breach.destinationName,
            destinationAddress = breach.destinationName,
            destinationLocation = breach.breachLocation,
            parkingProbability = 80,
            avoidZtl = false,
            permitType = profile.vehiclePermit,
            licensePlate = profile.licensePlate,
            vehicleModel = profile.vehicleModel,
            isPermitActive = profile.isPermitActive,
            activeSignals = _uiState.value.activeSignals,
            fuelType = profile.vehicleFuelType,
            emissionClass = profile.vehicleEmissionClass
        )
        _uiState.update {
            it.copy(
                activeNavigation = session,
                pendingZtlRouteBreach = null,
                viewMode = ViewMode.MAP
            )
        }
    }

    fun reroutePlannedRouteAvoidingZtl() {
        val breach = _uiState.value.pendingZtlRouteBreach ?: return
        val origin = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val profile = _uiState.value.userProfile
        val session = SmartNavigatorEngine.createRoute(
            origin = origin,
            destinationId = "breach_dest_rerouted",
            destinationName = breach.destinationName,
            destinationAddress = "${breach.destinationName} (Percorso Anti-ZTL)",
            destinationLocation = breach.breachLocation,
            parkingProbability = 85,
            avoidZtl = true,
            permitType = profile.vehiclePermit,
            licensePlate = profile.licensePlate,
            vehicleModel = profile.vehicleModel,
            isPermitActive = profile.isPermitActive,
            activeSignals = _uiState.value.activeSignals,
            fuelType = profile.vehicleFuelType,
            emissionClass = profile.vehicleEmissionClass
        )
        _uiState.update {
            it.copy(
                activeNavigation = session,
                pendingZtlRouteBreach = null,
                viewMode = ViewMode.MAP
            )
        }
    }

    fun startNavigation(
        destinationId: String,
        destinationName: String,
        destinationAddress: String,
        destinationLocation: LatLng,
        parkingProbability: Int = 85,
        bypassZtlWarning: Boolean = false,
        travelMode: NavigationTravelMode = _uiState.value.selectedTravelMode,
        precomputedSummary: MultiModalRouteSummary? = null
    ) {
        if (_uiState.value.userProfile.favoriteAreaIds.contains(destinationId)) {
            repository.recordFavoriteUsage(destinationId)
        }

        val origin = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val profile = _uiState.value.userProfile
        val nearbyZones = ZtlZone.getZtlZonesNear(destinationLocation, 25.0)

        if (!bypassZtlWarning && travelMode == NavigationTravelMode.DRIVE) {
            val breach = SmartNavigatorEngine.checkRouteZtlBreach(
                origin = origin,
                destinationName = destinationName,
                destinationLocation = destinationLocation,
                avoidZtl = false,
                permitType = profile.vehiclePermit,
                licensePlate = profile.licensePlate,
                vehicleModel = profile.vehicleModel,
                isPermitActive = profile.isPermitActive,
                emissionClass = profile.vehicleEmissionClass,
                fuelType = profile.vehicleFuelType,
                ztlZones = nearbyZones
            )
            if (breach != null) {
                _uiState.update { it.copy(pendingZtlRouteBreach = breach) }
                return
            }
        }

        val session = SmartNavigatorEngine.createRoute(
            origin = origin,
            destinationId = destinationId,
            destinationName = destinationName,
            destinationAddress = destinationAddress,
            destinationLocation = destinationLocation,
            parkingProbability = parkingProbability,
            avoidZtl = true,
            permitType = profile.vehiclePermit,
            licensePlate = profile.licensePlate,
            vehicleModel = profile.vehicleModel,
            isPermitActive = profile.isPermitActive,
            activeSignals = _uiState.value.activeSignals,
            fuelType = profile.vehicleFuelType,
            emissionClass = profile.vehicleEmissionClass,
            ztlZones = nearbyZones,
            travelMode = travelMode,
            precomputedSummary = precomputedSummary
        )
        _uiState.update {
            it.copy(
                activeNavigation = session,
                selectedTravelMode = travelMode,
                pendingZtlRouteBreach = null,
                inspectedMapPoint = null,
                viewMode = ViewMode.MAP
            )
        }
        refreshTerminiTrafficOverlay(incrementSequence = true)

        // Upgrade turn-by-turn steps & polyline asynchronously using Google Directions / OSRM / Overpass
        viewModelScope.launch {
            if (travelMode == NavigationTravelMode.DRIVE && precomputedSummary == null) {
                val osrm = TrafficEtaService().fetchOsrmDrivingRoute(origin, destinationLocation) ?: return@launch
                val osrmCrossesActiveZtl = osrm.polylinePoints.any { pt ->
                    nearbyZones.any { z ->
                        z.isPointInside(pt) &&
                            ((z.isCurrentlyActive() && !z.isVehicleEmissionAllowed(profile.vehicleEmissionClass, profile.vehicleFuelType)) ||
                                z.isAccessRestrictedFor(profile.vehiclePermit))
                    }
                }
                if (!session.avoidZtlEnabled || !osrmCrossesActiveZtl) {
                    val upgraded = SmartNavigatorEngine.createRoute(
                        origin = origin,
                        destinationId = destinationId,
                        destinationName = destinationName,
                        destinationAddress = destinationAddress,
                        destinationLocation = destinationLocation,
                        parkingProbability = parkingProbability,
                        avoidZtl = session.avoidZtlEnabled,
                        permitType = profile.vehiclePermit,
                        licensePlate = profile.licensePlate,
                        vehicleModel = profile.vehicleModel,
                        isPermitActive = profile.isPermitActive,
                        activeSignals = _uiState.value.activeSignals,
                        fuelType = profile.vehicleFuelType,
                        emissionClass = profile.vehicleEmissionClass,
                        realRoutePolyline = osrm.polylinePoints,
                        realRouteSteps = osrm.steps,
                        ztlZones = nearbyZones,
                        travelMode = travelMode
                    )
                    _uiState.update { cur ->
                        val active = cur.activeNavigation ?: return@update cur
                        if (active.destinationId != destinationId) return@update cur
                        cur.copy(activeNavigation = upgraded)
                    }
                }
            } else if (precomputedSummary == null || !precomputedSummary.isLiveApi) {
                val liveSummary = try {
                    multiModalRoutingService.calculateModeRoute(
                        origin = origin,
                        destination = destinationLocation,
                        destinationName = destinationName,
                        mode = travelMode,
                        ztlZones = nearbyZones,
                        avoidZtlForDrive = true
                    )
                } catch (_: Exception) {
                    null
                } ?: return@launch

                val upgraded = SmartNavigatorEngine.createRoute(
                    origin = origin,
                    destinationId = destinationId,
                    destinationName = destinationName,
                    destinationAddress = destinationAddress,
                    destinationLocation = destinationLocation,
                    parkingProbability = parkingProbability,
                    avoidZtl = session.avoidZtlEnabled,
                    permitType = profile.vehiclePermit,
                    licensePlate = profile.licensePlate,
                    vehicleModel = profile.vehicleModel,
                    isPermitActive = profile.isPermitActive,
                    activeSignals = _uiState.value.activeSignals,
                    fuelType = profile.vehicleFuelType,
                    emissionClass = profile.vehicleEmissionClass,
                    ztlZones = nearbyZones,
                    travelMode = travelMode,
                    precomputedSummary = liveSummary
                )
                _uiState.update { cur ->
                    val active = cur.activeNavigation ?: return@update cur
                    if (active.destinationId != destinationId) return@update cur
                    cur.copy(activeNavigation = upgraded)
                }
            }
        }
    }

    fun startNavigationToArea(
        area: MicroArea,
        travelMode: NavigationTravelMode = _uiState.value.selectedAreaTravelMode
    ) {
        val summary = _uiState.value.selectedAreaMultiModalRoutes[travelMode]
        startNavigation(
            destinationId = area.id,
            destinationName = area.name,
            destinationAddress = area.streetName,
            destinationLocation = LatLng(area.latitude, area.longitude),
            parkingProbability = area.baselineAvailability,
            travelMode = travelMode,
            precomputedSummary = summary
        )
    }

    fun stopNavigation() {
        _uiState.update { it.copy(activeNavigation = null) }
        refreshTerminiTrafficOverlay(incrementSequence = true)
    }

    fun advanceNavigationStep() {
        val current = _uiState.value.activeNavigation ?: return
        val updated = SmartNavigatorEngine.advanceStep(current, _uiState.value.activeSignals)
        _uiState.update { it.copy(activeNavigation = updated) }
        refreshTerminiTrafficOverlay(incrementSequence = true)
    }

    fun toggleNavigationVoice() {
        _uiState.update { state ->
            val nav = state.activeNavigation ?: return@update state
            state.copy(activeNavigation = nav.copy(isVoiceEnabled = !nav.isVoiceEnabled))
        }
    }

    fun toggleNavigationAvoidZtl() {
        _uiState.update { state ->
            val nav = state.activeNavigation ?: return@update state
            val updated = SmartNavigatorEngine.rerouteAvoidZtl(nav, !nav.avoidZtlEnabled, state.activeSignals)
            state.copy(activeNavigation = updated)
        }
    }

    fun divertNavigationToFreeSpot(signal: DepartureSignal) {
        _uiState.update { state ->
            val nav = state.activeNavigation ?: return@update state
            val updated = SmartNavigatorEngine.rerouteToFreeSpot(nav, signal)
            state.copy(activeNavigation = updated)
        }
    }

    fun dismissNavigationSpotAlert() {
        _uiState.update { state ->
            val nav = state.activeNavigation ?: return@update state
            state.copy(activeNavigation = nav.copy(liveFreeSpotNearbyAlert = null))
        }
    }

    fun toggleMlTrendsSheet(show: Boolean, microArea: MicroArea? = null) {
        val area = microArea ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull()
        _uiState.update {
            it.copy(
                showMlTrendsSheet = show,
                mlTargetArea = area
            )
        }
        if (show && area != null) {
            loadHistoricalAvailability(area)
            requestMlAvailabilityTrend(area)
        }
    }

    fun requestMlAvailabilityTrend(microArea: MicroArea, forceLocal: Boolean = false) {
        _uiState.update { it.copy(mlPredictionIsLoading = true, mlTargetArea = microArea) }
        viewModelScope.launch {
            val prediction = mlPredictor.predictAvailabilityTrends(microArea, forceLocal = forceLocal)
            _uiState.update {
                it.copy(
                    mlPrediction = prediction,
                    mlPredictionIsLoading = false
                )
            }
        }
    }

    fun setFavoriteAvailabilityThreshold(threshold: Int) {
        val clamped = threshold.coerceIn(20, 95)
        repository.setFavoriteAvailabilityThreshold(clamped)
        _uiState.update { it.copy(userProfile = it.userProfile.copy(favoriteAvailabilityAlertThreshold = clamped)) }
        appContext?.let { ctx ->
            UserPreferencesManager.setFavoriteAvailabilityThreshold(ctx, clamped)
            if (_uiState.value.userProfile.favoriteAvailabilityAlertsEnabled) {
                FavoriteAvailabilityWorker.schedulePeriodicMonitoring(ctx, clamped, updateExisting = true)
            }
        }
        syncFcmTopicsAndToken(
            uid = _uiState.value.currentUser?.uid,
            threshold = clamped,
            alertsEnabled = _uiState.value.userProfile.favoriteAvailabilityAlertsEnabled
        )
    }

    fun toggleFavoriteAvailabilityAlerts(enabled: Boolean) {
        repository.toggleFavoriteAvailabilityAlerts(enabled)
        _uiState.update { it.copy(userProfile = it.userProfile.copy(favoriteAvailabilityAlertsEnabled = enabled)) }
        appContext?.let { ctx ->
            UserPreferencesManager.setFavoriteAvailabilityAlertsEnabled(ctx, enabled)
            if (enabled) {
                FavoriteAvailabilityWorker.schedulePeriodicMonitoring(
                    ctx,
                    _uiState.value.userProfile.favoriteAvailabilityAlertThreshold
                )
            } else {
                FavoriteAvailabilityWorker.cancelPeriodicMonitoring(ctx)
            }
        }
        syncFcmTopicsAndToken(
            uid = _uiState.value.currentUser?.uid,
            threshold = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
            alertsEnabled = enabled
        )
    }

    fun checkFavoriteAvailabilityAlerts(context: Context? = null) {
        val alerts = repository.evaluateFavoriteAvailabilityAlerts(context)
        if (alerts.isNotEmpty()) {
            _uiState.update { it.copy(activeFavoriteAvailabilityAlert = alerts.first()) }
        }
        val targetCtx = context ?: appContext
        if (targetCtx != null && _uiState.value.userProfile.favoriteAvailabilityAlertsEnabled) {
            FavoriteAvailabilityWorker.triggerImmediateCheck(
                context = targetCtx,
                thresholdPercent = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
                forceNotify = false
            )
        }
    }

    fun testFavoriteAvailabilityAlert(context: Context) {
        val alert = repository.testFavoriteAvailabilityAlert(context)
        FavoriteAvailabilityWorker.triggerImmediateCheck(
            context = context,
            thresholdPercent = _uiState.value.userProfile.favoriteAvailabilityAlertThreshold,
            forceNotify = true
        )
        _uiState.update {
            it.copy(
                activeFavoriteAvailabilityAlert = alert,
                toastMessage = "Notifica push inviata per ${alert.areaName} (Disponibilità: ${alert.currentAvailability}%)"
            )
        }
    }

    fun dismissFavoriteAvailabilityAlert() {
        FavoriteAvailabilityWorker.clearLatestAlert()
        _uiState.update { it.copy(activeFavoriteAvailabilityAlert = null) }
    }

    fun toggleMonitoredSpotReleaseAlerts(enabled: Boolean) {
        repository.toggleMonitoredSpotAlerts(enabled, appContext)
        _uiState.update {
            it.copy(
                userProfile = it.userProfile.copy(monitoredSpotReleaseAlertsEnabled = enabled),
                toastMessage = if (enabled) {
                    "Notifiche push attivate per posti liberati nei parcheggi salvati"
                } else {
                    "Avvisi posti liberati disattivati"
                }
            )
        }
        appContext?.let { ctx ->
            if (enabled || _uiState.value.userProfile.favoriteAvailabilityAlertsEnabled) {
                FavoriteAvailabilityWorker.schedulePeriodicMonitoring(
                    ctx,
                    _uiState.value.userProfile.favoriteAvailabilityAlertThreshold
                )
            }
        }
        refreshHomeWidgetNow()
    }

    fun toggleAreaSpotReleaseMonitoring(areaId: String) {
        val nowMonitored = repository.toggleAreaSpotMonitoring(areaId, appContext)
        val areaName = repository.microAreas.value.find { it.id == areaId }?.name ?: "Parcheggio"
        _uiState.update {
            it.copy(
                userProfile = repository.userProfile.value,
                toastMessage = if (nowMonitored) {
                    "Monitoraggio push attivo per $areaName: ti avviseremo appena si libera un posto!"
                } else {
                    "Monitoraggio disattivato per $areaName"
                }
            )
        }
        refreshHomeWidgetNow()
    }

    fun simulateMonitoredSpotFreed(areaId: String? = null, context: Context) {
        val alert = repository.simulateMonitoredSpotFreed(areaId, context)
        _uiState.update {
            it.copy(
                activeMonitoredSpotFreedAlert = alert,
                userProfile = repository.userProfile.value,
                toastMessage = "Notifica push inviata: posto liberato a ${alert.areaName}!"
            )
        }
        refreshHomeWidgetNow(context)
    }

    fun dismissMonitoredSpotFreedAlert() {
        FavoriteAvailabilityWorker.clearLatestMonitoredSpotFreedAlert()
        repository.clearMonitoredSpotFreedAlert()
        _uiState.update { it.copy(activeMonitoredSpotFreedAlert = null) }
    }

    fun setPrimaryWidgetFavorite(areaId: String) {
        appContext?.let { UserPreferencesManager.setPrimaryWidgetFavoriteId(it, areaId) }
        repository.syncMonitoringPreferencesToProfile(
            monitoredAlertsEnabled = _uiState.value.userProfile.monitoredSpotReleaseAlertsEnabled,
            mutedAreaIds = _uiState.value.userProfile.mutedMonitoredAreaIds,
            primaryWidgetAreaId = areaId
        )
        _uiState.update {
            it.copy(
                userProfile = it.userProfile.copy(primaryWidgetFavoriteAreaId = areaId),
                toastMessage = "Widget Home collegato a questo parcheggio preferito!"
            )
        }
        refreshHomeWidgetNow()
    }

    fun refreshHomeWidgetNow(context: Context? = null) {
        val ctx = context ?: appContext ?: return
        val profile = repository.userProfile.value
        val areas = repository.microAreas.value
        val favs = areas.filter { profile.favoriteAreaIds.contains(it.id) }
        val signals = repository.activeSignals.value
        val snapshot = FavoriteParkingWidgetUpdater.updateWidgetsWithState(
            context = ctx,
            favorites = favs,
            candidateAreas = areas,
            activeSignals = signals,
            preferredFavoriteId = profile.primaryWidgetFavoriteAreaId,
            aiNextHourForecast = _uiState.value.nextHourAiWidgetForecast
        )
        _uiState.update { it.copy(widgetSnapshot = snapshot) }
    }

    fun pinHomeWidget(context: Context) {
        refreshHomeWidgetNow(context)
        val pinned = FavoriteParkingWidgetUpdater.requestPinHomeWidget(context)
        _uiState.update {
            it.copy(
                toastMessage = if (pinned) {
                    "Conferma l'aggiunta del widget ParkPulse dalla schermata di sistema!"
                } else {
                    "Tieni premuto sullo sfondo della Home -> Widget -> scegli ParkPulse (Posti Vicino al Preferito)."
                }
            )
        }
    }

    fun handleLaunchIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val navView = intent.getStringExtra("EXTRA_NAV_VIEW")
        val targetAreaId = intent.getStringExtra("EXTRA_MICROAREA_ID")
            ?: intent.getStringExtra("EXTRA_MICRO_AREA_ID")
        val openSavedCar = intent.getBooleanExtra("EXTRA_OPEN_SAVED_CAR", false)
        val openPermitDialog = intent.getBooleanExtra("EXTRA_OPEN_PERMIT_DIALOG", false)
        val ztlAlertZoneId = intent.getStringExtra("EXTRA_ZTL_ALERT")
        val ztlAvoidNav = intent.getBooleanExtra("EXTRA_ZTL_AVOID_NAV", false)

        if (openSavedCar) {
            toggleSavedCarSheet(true)
            return
        }

        if (openPermitDialog) {
            toggleVehiclePermitDialog(true)
        }

        if (!ztlAlertZoneId.isNullOrBlank()) {
            val matchedZone = ZtlZone.ALL_KNOWN_ZTL_ZONES.find { it.id == ztlAlertZoneId }
                ?: _uiState.value.ztlZones.find { it.id == ztlAlertZoneId }
            if (matchedZone != null) {
                _uiState.update {
                    it.copy(
                        viewMode = ViewMode.MAP,
                        selectedZtlZone = matchedZone,
                        isZtlMapFilterActive = if (ztlAvoidNav) true else it.isZtlMapFilterActive
                    )
                }
            } else if (ztlAvoidNav) {
                _uiState.update { it.copy(viewMode = ViewMode.MAP, isZtlMapFilterActive = true) }
            }
        }

        if (!navView.isNullOrBlank()) {
            when (navView.uppercase()) {
                "SAVED" -> setViewMode(ViewMode.SAVED)
                "LIST" -> setViewMode(ViewMode.LIST)
                "RADAR" -> setViewMode(ViewMode.RADAR)
                "ACTIVITY" -> setViewMode(ViewMode.ACTIVITY)
                "MAP" -> setViewMode(ViewMode.MAP)
            }
        }

        val filterCategory = intent.getStringExtra("EXTRA_FILTER_CATEGORY")
        if (!filterCategory.isNullOrBlank()) {
            val mappedCategory = when (filterCategory.uppercase()) {
                "PRIVATE" -> ParkingTypeCategory.PRIVATE
                "EV_CHARGING" -> ParkingTypeCategory.EV_CHARGING
                "ACCESSIBLE" -> ParkingTypeCategory.ACCESSIBLE
                else -> ParkingTypeCategory.ALL
            }
            setParkingCategory(mappedCategory)
        }

        val startInAppNav = intent.getBooleanExtra("EXTRA_START_IN_APP_NAV", false)
        val navLat = if (intent.hasExtra("EXTRA_NAV_LAT")) intent.getDoubleExtra("EXTRA_NAV_LAT", 0.0) else null
        val navLng = if (intent.hasExtra("EXTRA_NAV_LNG")) intent.getDoubleExtra("EXTRA_NAV_LNG", 0.0) else null
        val navName = intent.getStringExtra("EXTRA_NAV_NAME")
        val navStreet = intent.getStringExtra("EXTRA_NAV_STREET")

        var matchedTargetArea: MicroArea? = null
        if (!targetAreaId.isNullOrBlank()) {
            val match = repository.microAreas.value.find { it.id == targetAreaId }
                ?: repository.catalogMicroAreas.find { it.id == targetAreaId }
            if (match != null) {
                matchedTargetArea = match
                selectMicroArea(match)
            }
        }

        if (startInAppNav) {
            val area = matchedTargetArea
            if (area != null) {
                startNavigation(
                    destinationId = area.id,
                    destinationName = area.name,
                    destinationAddress = area.streetName,
                    destinationLocation = LatLng(area.latitude, area.longitude),
                    parkingProbability = area.baselineAvailability
                )
            } else if (navLat != null && navLng != null && (navLat != 0.0 || navLng != 0.0)) {
                startNavigation(
                    destinationId = targetAreaId ?: "notif_target_${navLat.toInt()}_${navLng.toInt()}",
                    destinationName = navName?.takeIf { it.isNotBlank() } ?: "Parcheggio Preferito",
                    destinationAddress = navStreet?.takeIf { it.isNotBlank() } ?: (navName ?: "Destinazione"),
                    destinationLocation = LatLng(navLat, navLng),
                    parkingProbability = 75
                )
            }
        }

        if (intent.data != null) {
            handleIncomingDeepLink(intent.data)
        }
    }

    /**
     * Opens the municipal price estimation sheet, projecting parking costs based on duration
     * and historical data stored in Firestore.
     */
    fun openPriceEstimator(area: MicroArea? = null, initialDurationMinutes: Int = 120) {
        val targetArea = area ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull() ?: repository.catalogMicroAreas.first()
        val estimate = repository.estimateParkingPrice(
            durationMinutes = initialDurationMinutes,
            area = targetArea,
            vehiclePermit = _uiState.value.userProfile.vehiclePermit
        )
        _uiState.update {
            it.copy(
                showPriceEstimatorSheet = true,
                priceEstimatorArea = targetArea,
                priceEstimatorDurationMinutes = initialDurationMinutes,
                priceEstimateResult = estimate
            )
        }
        refreshLocationCostComparisons(targetDurationMinutes = initialDurationMinutes)
    }

    fun closePriceEstimator() {
        _uiState.update { it.copy(showPriceEstimatorSheet = false) }
    }

    fun updatePriceEstimatorDuration(durationMinutes: Int) {
        val clamped = durationMinutes.coerceIn(10, 1440)
        val area = _uiState.value.priceEstimatorArea ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull() ?: repository.catalogMicroAreas.first()
        val estimate = repository.estimateParkingPrice(
            durationMinutes = clamped,
            area = area,
            vehiclePermit = _uiState.value.userProfile.vehiclePermit
        )
        _uiState.update {
            it.copy(
                priceEstimatorDurationMinutes = clamped,
                priceEstimateResult = estimate
            )
        }
        refreshLocationCostComparisons(targetDurationMinutes = clamped)
    }

    fun updatePriceEstimatorArea(area: MicroArea) {
        val duration = _uiState.value.priceEstimatorDurationMinutes
        val estimate = repository.estimateParkingPrice(
            durationMinutes = duration,
            area = area,
            vehiclePermit = _uiState.value.userProfile.vehiclePermit
        )
        _uiState.update {
            it.copy(
                priceEstimatorArea = area,
                priceEstimateResult = estimate
            )
        }
        refreshLocationCostComparisons(targetDurationMinutes = duration)
    }

    fun recomputePriceEstimate() {
        val duration = _uiState.value.priceEstimatorDurationMinutes
        val area = _uiState.value.priceEstimatorArea ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull() ?: return
        val estimate = repository.estimateParkingPrice(
            durationMinutes = duration,
            area = area,
            vehiclePermit = _uiState.value.userProfile.vehiclePermit
        )
        _uiState.update { it.copy(priceEstimateResult = estimate) }
        refreshLocationCostComparisons(targetDurationMinutes = duration)
    }

    fun toggleFuelCostRoundTrip() {
        val next = !_uiState.value.isRoundTripFuelCost
        _uiState.update { it.copy(isRoundTripFuelCost = next) }
        refreshLocationCostComparisons()
    }

    fun setCustomFuelUnitPrice(priceEur: Double?) {
        _uiState.update { it.copy(customFuelUnitPriceEur = priceEur) }
        refreshLocationCostComparisons()
    }

    fun refreshLocationCostComparisons(
        targetDurationMinutes: Int = _uiState.value.priceEstimatorDurationMinutes
    ) {
        val state = _uiState.value
        val areas = repository.microAreas.value
            .ifEmpty { state.microAreas }
            .ifEmpty { repository.catalogMicroAreas }
        if (areas.isEmpty()) return
        val origin = state.userLocation ?: state.selectedCity.center
        val comparisons = ParkingFuelCostComparator.compareLocationsCostEffectiveness(
            origin = origin,
            areas = areas,
            durationMinutes = targetDurationMinutes,
            fuelType = state.userProfile.vehicleFuelType,
            vehiclePermit = state.userProfile.vehiclePermit,
            historicalTariffs = state.historicalTariffs,
            roundTrip = state.isRoundTripFuelCost,
            customFuelPriceEur = state.customFuelUnitPriceEur
        )
        _uiState.update { it.copy(locationCostComparisons = comparisons) }
    }

    fun saveCurrentPriceEstimate() {
        val current = _uiState.value.priceEstimateResult ?: return
        repository.savePriceEstimate(current)
        _uiState.update {
            it.copy(toastMessage = "Stima sosta (${current.formattedCost}) salvata nel tuo profilo Cloud!")
        }
    }

    /**
     * Directly transfers the estimated duration to the user's parked car meter timer.
     */
    fun applyPriceEstimateToParkingMeter() {
        val current = _uiState.value.priceEstimateResult ?: return
        val area = _uiState.value.priceEstimatorArea ?: _uiState.value.selectedMicroArea ?: _uiState.value.microAreas.firstOrNull() ?: repository.catalogMicroAreas.first()

        saveCarParkedLocation(
            currentGps = com.google.android.gms.maps.model.LatLng(area.latitude, area.longitude),
            address = "${area.streetName} (${area.name})",
            notes = "Stima tariffa applicata: ${current.formattedCost} per ${current.totalDurationMinutes} min",
            meterMinutes = current.totalDurationMinutes
        )

        closePriceEstimator()
        _uiState.update {
            it.copy(toastMessage = "Timer parcometro impostato a ${current.totalDurationMinutes} minuti!")
        }
    }

    /**
     * Computes cumulative Eco & Cost savings from Eco-Routing trips, white-stripe parking stays,
     * and prevented ZTL breaches.
     */
    fun computeEcoSavingsSummary(): EcoSavingsSummary {
        val state = _uiState.value
        val activitiesCount = state.userActivities.size
        val freeWhiteSpotsSaved = state.userProfile.signalsSharedCount
        val ecoBonusEuro = (state.userProfile.bikeUsageCount * 3.2) +
            (state.userProfile.publicTransitCount * 2.8) +
            (state.userProfile.lowCongestionChoicesCount * 1.5)
        val estimatedEuroSaved = ((freeWhiteSpotsSaved * 2.5) + (activitiesCount * 1.2) + ecoBonusEuro).coerceAtLeast(0.0)
        val ecoCo2Grams = (state.userProfile.bikeUsageCount * 780) +
            (state.userProfile.publicTransitCount * 620) +
            (state.userProfile.lowCongestionChoicesCount * 320)
        val co2SavedGrams = (state.selectedDestination?.fuelReport?.co2SavedGrams ?: 0) +
            (state.activeNavigation?.fuelReport?.co2SavedGrams ?: 0) +
            (activitiesCount * 140) +
            ecoCo2Grams
        val ztlFinesAvoided = (state.activeNavigation?.avoidZtlEnabled?.let { if (it) 1 else 0 } ?: 0) +
            if (state.pendingZtlRouteBreach != null) 1 else 0
        val minutesSaved = (activitiesCount * 6) + (freeWhiteSpotsSaved * 4) + (state.userProfile.lowCongestionChoicesCount * 5)
        return EcoSavingsSummary(
            estimatedEuroSaved = kotlin.math.round(estimatedEuroSaved * 100.0) / 100.0,
            co2SavedGrams = co2SavedGrams,
            ztlFinesAvoidedCount = ztlFinesAvoided,
            minutesSaved = minutesSaved
        )
    }

    fun recordEcoMobilityChoice(choice: EcoMobilityChoice, area: MicroArea? = null) {
        val earned = repository.recordEcoMobilityChoice(choice, area)
        _uiState.update {
            it.copy(
                userProfile = repository.userProfile.value,
                userActivities = repository.userActivities.value,
                leaderboard = repository.leaderboard.value,
                toastMessage = "+$earned Punti Eco guadagnati (${choice.titleIt})!"
            )
        }
    }

    fun selectEcoParkingAndNavigate(area: MicroArea) {
        if (area.baselineAvailability >= 60) {
            recordEcoMobilityChoice(EcoMobilityChoice.LOW_CONGESTION_PARKING, area)
        }
        startNavigationToArea(area)
    }

    fun toggleSurroundingDecongestionAlerts(enabled: Boolean) {
        repository.toggleSurroundingDecongestionAlerts(enabled, appContext)
        _uiState.update {
            it.copy(
                userProfile = repository.userProfile.value,
                toastMessage = if (enabled) {
                    "Notifiche push attivate per decongestione delle zone circostanti ai preferiti"
                } else {
                    "Avvisi decongestione zone limitrofe disattivati"
                }
            )
        }
    }

    fun simulateSurroundingZoneDecongestion(areaId: String? = null, context: Context) {
        val alert = repository.simulateSurroundingZoneDecongestion(areaId, context)
        _uiState.update {
            it.copy(
                activeSurroundingDecongestionAlert = alert,
                userProfile = repository.userProfile.value,
                toastMessage = "Zona scorrevole rilevata vicino a ${alert.favoriteAreaName} (${alert.surroundingCongestionPercent}% congestione)!"
            )
        }
        refreshHomeWidgetNow(context)
    }

    fun dismissSurroundingDecongestionAlert() {
        FavoriteAvailabilityWorker.clearLatestSurroundingDecongestionAlert()
        repository.clearSurroundingDecongestionAlert()
        _uiState.update { it.copy(activeSurroundingDecongestionAlert = null) }
    }

    /**
     * Fetches real-time weather conditions from Open-Meteo REST API and flags severe rain, snow,
     * thunderstorm, or wind alerts that impact outdoor street parking availability.
     */
    fun refreshWeatherForLocation(
        location: LatLng,
        locationLabel: String = _uiState.value.selectedCity.name,
        context: Context? = appContext,
        forceRefresh: Boolean = false
    ) {
        if (location.latitude == 0.0 && location.longitude == 0.0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherErrorMessage = null) }
            val result = weatherAlertService.fetchLiveWeatherAlert(
                location = location,
                locationLabel = locationLabel,
                forceRefresh = forceRefresh
            )
            result.onSuccess { alert ->
                val prev = _uiState.value.activeWeatherAlert
                val shouldShowBanner = forceRefresh ||
                    prev == null ||
                    prev.category != alert.category ||
                    alert.severity.ordinal > prev.severity.ordinal
                _uiState.update { current ->
                    current.copy(
                        activeWeatherAlert = alert,
                        isWeatherBannerDismissed = if (shouldShowBanner) false else current.isWeatherBannerDismissed,
                        isLoadingWeather = false,
                        weatherErrorMessage = null
                    )
                }
                val resolvedContext = context ?: appContext
                if (alert.isSevereAlert && resolvedContext != null) {
                    ParkingNotificationService.sendWeatherOutdoorParkingAlert(
                        context = resolvedContext,
                        alert = alert,
                        forceNotification = forceRefresh
                    )
                }
            }.onFailure { err ->
                _uiState.update { current ->
                    current.copy(
                        isLoadingWeather = false,
                        weatherErrorMessage = err.message
                    )
                }
            }
        }
    }

    fun refreshWeatherForCurrentLocation(
        context: Context? = appContext,
        forceRefresh: Boolean = true
    ) {
        val state = _uiState.value
        val target = state.userLocation
            ?: state.selectedDestination?.location
            ?: state.selectedCity.center
        val label = state.selectedDestination?.title ?: state.selectedCity.name
        refreshWeatherForLocation(
            location = target,
            locationLabel = label,
            context = context,
            forceRefresh = forceRefresh
        )
    }

    fun dismissWeatherAlertBanner() {
        _uiState.update { it.copy(isWeatherBannerDismissed = true) }
    }

    fun filterGaragesForSevereWeather() {
        _uiState.update { current ->
            val isIt = current.languagePreference != "en"
            current.copy(
                viewMode = ViewMode.MAP,
                selectedCategory = ParkingTypeCategory.PRIVATE,
                toastMessage = if (isIt) {
                    "Filtro attivo: Garage Coperti consigliati per maltempo"
                } else {
                    "Filter applied: Covered Garages recommended for severe weather"
                }
            )
        }
    }

    /**
     * Plans multi-modal low-carbon routes (Direct Bike <= 5.5km, Park & Bike, Park & Transit, vs Car Baseline)
     * minimizing CO2 emissions and displaying segmented paths on the map.
     */
    fun planLowCarbonRouteTo(
        destination: LatLng,
        destinationName: String,
        preferredStrategy: LowCarbonStrategy = LowCarbonStrategy.AUTO_LOWEST_CO2
    ) {
        val state = _uiState.value
        val origin = state.userLocation ?: state.selectedCity.center
        val candidateAreas = state.microAreas.ifEmpty { repository.catalogMicroAreas }
        val combinedZtl = (state.ztlZones + ZtlZone.getZtlZonesNear(destination, 25.0) +
            ZtlZone.getZtlZonesNear(origin, 25.0)).distinctBy { it.id }

        val result: LowCarbonPlanningResult = LowCarbonRoutePlanner.planOptimalRoutes(
            origin = origin,
            destination = destination,
            destinationName = destinationName,
            candidateParkingAreas = candidateAreas,
            ztlZones = combinedZtl,
            fuelType = state.userProfile.vehicleFuelType,
            preferredStrategy = preferredStrategy,
            isItalian = state.languagePreference != "en"
        )

        _uiState.update { current ->
            current.copy(
                viewMode = ViewMode.MAP,
                selectedMicroArea = null,
                selectedDestination = null,
                inspectedMapPoint = null,
                lowCarbonPlans = result.allPlans,
                activeLowCarbonPlan = result.recommendedPlan,
                showLowCarbonPlanner = true,
                toastMessage = if (current.languagePreference != "en") {
                    "Percorso Low-CO₂ calcolato: -${result.recommendedPlan.co2SavedGrams}g CO₂ rispetto all'auto"
                } else {
                    "Low-Carbon route ready: -${result.recommendedPlan.co2SavedGrams}g CO₂ vs driving"
                }
            )
        }
    }

    fun selectLowCarbonPlan(plan: LowCarbonRoutePlan) {
        _uiState.update { it.copy(activeLowCarbonPlan = plan) }
    }

    fun activateLowCarbonPlanAndEarnEco(plan: LowCarbonRoutePlan) {
        val choice = plan.ecoMobilityChoice
        val isIt = _uiState.value.languagePreference != "en"
        val earned = if (choice != null) {
            repository.recordEcoMobilityChoice(choice, plan.transferHub)
        } else {
            0
        }
        _uiState.update { current ->
            current.copy(
                activeLowCarbonPlan = plan,
                showLowCarbonPlanner = true,
                userProfile = repository.userProfile.value,
                userActivities = repository.userActivities.value,
                leaderboard = repository.leaderboard.value,
                toastMessage = if (earned > 0) {
                    if (isIt) {
                        "Percorso Eco attivato! -${plan.co2SavedGrams}g CO₂ salvati • +$earned Punti Eco!"
                    } else {
                        "Eco route active! -${plan.co2SavedGrams}g CO₂ saved • +$earned Eco Points!"
                    }
                } else {
                    if (isIt) {
                        "Percorso attivo su mappa (${plan.totalCo2Grams}g CO₂)"
                    } else {
                        "Route active on map (${plan.totalCo2Grams}g CO₂)"
                    }
                }
            )
        }
    }

    fun navigateToLowCarbonTarget(plan: LowCarbonRoutePlan) {
        val targetCoord = plan.transferHubCoordinate ?: plan.destination
        val targetName = plan.transferHubName ?: plan.destinationName
        val targetAddress = plan.transferHub?.streetName ?: plan.subtitle
        val targetProb = plan.transferHub?.baselineAvailability ?: 85
        startNavigation(
            destinationId = plan.transferHub?.id ?: "low_co2_${plan.id}",
            destinationName = targetName,
            destinationAddress = targetAddress,
            destinationLocation = targetCoord,
            parkingProbability = targetProb
        )
    }

    fun dismissLowCarbonRoutePlan() {
        _uiState.update {
            it.copy(
                showLowCarbonPlanner = false,
                activeLowCarbonPlan = null,
                lowCarbonPlans = emptyList()
            )
        }
    }

    fun selectDestinationTravelMode(mode: NavigationTravelMode) {
        appContext?.let { UserPreferencesManager.setPreferredTravelMode(it, mode) }
        _uiState.update { cur ->
            val dest = cur.selectedDestination
            val updatedDest = if (dest != null) {
                val summary = dest.multiModalRoutes[mode]
                dest.copy(
                    selectedTravelMode = mode,
                    etaMinutes = summary?.durationMinutes ?: dest.etaMinutes,
                    totalDistanceMeters = summary?.distanceMeters ?: dest.totalDistanceMeters,
                    routePolyline = summary?.polylinePoints?.takeIf { it.size >= 2 } ?: dest.routePolyline
                )
            } else null
            cur.copy(
                selectedTravelMode = mode,
                selectedAreaTravelMode = mode,
                selectedDestination = updatedDest
            )
        }
    }

    fun selectAreaTravelMode(mode: NavigationTravelMode) {
        appContext?.let { UserPreferencesManager.setPreferredTravelMode(it, mode) }
        _uiState.update {
            it.copy(
                selectedAreaTravelMode = mode,
                selectedTravelMode = mode
            )
        }
    }

    fun recordFavoriteUsage(areaId: String) {
        repository.recordFavoriteUsage(areaId)
    }

    fun toggleFavoriteQuickPin(areaId: String) {
        val pinned = repository.toggleFavoriteQuickPin(areaId)
        _uiState.update {
            it.copy(
                toastMessage = if (pinned) {
                    "Fissato nell'Accesso Rapido sulla mappa"
                } else {
                    "Rimosso dai fissati in alto"
                }
            )
        }
    }

    /**
     * Recalls a saved favorite parking spot directly from the main menu onto the map.
     */
    fun recallFavoriteOnMap(area: MicroArea) {
        repository.recordFavoriteUsage(area.id)
        repository.upsertSharedMicroArea(area)
        _uiState.update { it.copy(viewMode = ViewMode.MAP) }
        selectMicroArea(area)
    }

    /**
     * Recalls a saved favorite parking spot from the main menu and immediately starts ParkPulse's
     * built-in in-app turn-by-turn navigation without leaving the app.
     */
    fun recallFavoriteAndNavigate(area: MicroArea) {
        repository.recordFavoriteUsage(area.id)
        repository.upsertSharedMicroArea(area)
        startNavigation(
            destinationId = area.id,
            destinationName = area.name,
            destinationAddress = area.streetName,
            destinationLocation = LatLng(area.latitude, area.longitude),
            parkingProbability = area.baselineAvailability
        )
    }

    fun toggleLowSpotsAlerts(enabled: Boolean) {
        repository.toggleLowSpotsAlerts(enabled, appContext)
        _uiState.update {
            it.copy(
                userProfile = repository.userProfile.value,
                toastMessage = if (enabled) {
                    "Allerta in tempo reale attiva se un preferito ha < 5 posti liberi"
                } else {
                    "Allerta posti in esaurimento (< 5) disattivata"
                }
            )
        }
    }

    fun toggleAreaLowSpotsAlert(areaId: String) {
        val enabled = repository.toggleAreaLowSpotsAlert(areaId, appContext)
        _uiState.update {
            it.copy(
                userProfile = repository.userProfile.value,
                toastMessage = if (enabled) {
                    "Monitoraggio < 5 posti attivato per questa area"
                } else {
                    "Monitoraggio < 5 posti silenziato per questa area"
                }
            )
        }
    }

    fun simulateFavoriteLowSpotsAlert(areaId: String? = null, context: Context) {
        val alert = repository.simulateFavoriteLowSpotsAlert(areaId, context)
        _uiState.update {
            it.copy(
                activeFavoriteLowSpotsAlert = alert,
                userProfile = repository.userProfile.value,
                toastMessage = "⚠️ Solo ${alert.remainingSpots} posti rimasti in ${alert.areaName}!"
            )
        }
        refreshHomeWidgetNow(context)
    }

    fun dismissFavoriteLowSpotsAlert() {
        repository.clearLowSpotsAlert()
        _uiState.update { it.copy(activeFavoriteLowSpotsAlert = null) }
    }

    fun updateParkingOccupancyStatus(
        areaId: String,
        status: ParkingOccupancyStatus,
        context: Context? = appContext
    ) {
        val result = repository.updateParkingOccupancyStatus(areaId, status, context)
        val refreshedAreas = repository.microAreas.value
        val updatedSelected = refreshedAreas.find { it.id == areaId }
        _uiState.update { state ->
            state.copy(
                userProfile = repository.userProfile.value,
                selectedMicroArea = if (state.selectedMicroArea?.id == areaId) updatedSelected else state.selectedMicroArea,
                leaderboard = repository.leaderboard.value,
                crowdSourcedVacancyReports = repository.crowdSourcedVacancyReports.value,
                toastMessage = "✅ Stato '${status.shortLabelIt}' aggiornato! +${result.virtualPointsAwarded} Punti Virtuali • ${result.userRankInfo.titleIt}"
            )
        }
        refreshLocationCostComparisons()
        refreshTerminiTrafficOverlay(incrementSequence = true)
    }

    /**
     * Crowd-sourced 'Report Full' (Segnala Pieno) button handler:
     * marks the parking lot full, updates main occupancy map + forecasts, and rewards contributor points.
     */
    fun reportParkingLotFull(
        area: MicroArea,
        context: Context? = appContext
    ) {
        val result = repository.reportLotFull(area.id, context)
        val refreshedAreas = repository.microAreas.value
        val updatedSelected = refreshedAreas.find { it.id == area.id }
        val updatedForecasts = com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
            areas = refreshedAreas.ifEmpty { _uiState.value.filteredMicroAreas },
            historicalTrendsByArea = _uiState.value.firestoreHistoricalTrendsByArea,
            activeSignals = repository.activeSignals.value,
            weatherAlert = _uiState.value.activeWeatherAlert
        )
        _uiState.update { state ->
            state.copy(
                userProfile = repository.userProfile.value,
                selectedMicroArea = if (state.selectedMicroArea?.id == area.id) updatedSelected else state.selectedMicroArea,
                leaderboard = repository.leaderboard.value,
                crowdSourcedVacancyReports = repository.crowdSourcedVacancyReports.value,
                twoHourOccupancyForecasts = updatedForecasts,
                toastMessage = "🚫 Segnalato PIENO per ${area.name} (+${result.virtualPointsAwarded} pt) • Mappa aggiornata"
            )
        }
        refreshLocationCostComparisons()
        refreshTerminiTrafficOverlay(incrementSequence = true)
    }

    fun rewardAccurateSpotHelp(
        areaId: String? = null,
        helperNote: String = "Aiuto community localizzazione stallo accurato"
    ) {
        val pointsEarned = repository.awardSpotHelpReward(areaId, helperNote)
        _uiState.update { state ->
            state.copy(
                userProfile = repository.userProfile.value,
                leaderboard = repository.leaderboard.value,
                toastMessage = "🏆 +$pointsEarned Punti Virtuali per aiuto accurato alla community!"
            )
        }
    }

    fun toggleTerminiTrafficOverlay(enabled: Boolean) {
        _uiState.update { it.copy(isTerminiTrafficOverlayEnabled = enabled) }
        if (enabled) {
            refreshTerminiTrafficOverlay(incrementSequence = true)
        }
    }

    fun refreshTerminiTrafficOverlay(incrementSequence: Boolean = true) {
        _uiState.update { state ->
            val nextSeq = if (incrementSequence) {
                state.terminiTrafficOverlay.updateSequence + 1
            } else {
                state.terminiTrafficOverlay.updateSequence
            }
            val updatedOverlay = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(
                microAreas = repository.microAreas.value.ifEmpty { state.microAreas },
                radarSubBlocks = state.radarSubBlocks,
                activeIncidents = state.activeTrafficIncidents,
                activeNavigation = state.activeNavigation,
                userLocation = state.userLocation,
                updateSequence = nextSeq,
                cityLabel = state.selectedCity.name
            )
            state.copy(terminiTrafficOverlay = updatedOverlay)
        }
    }

    fun fetchNearbyGarageRates(
        center: LatLng? = null,
        forceRefresh: Boolean = false
    ) {
        val state = _uiState.value
        val targetCenter = center ?: state.userLocation ?: state.selectedCity.center
        val currency = state.selectedCity.currencySymbol.ifBlank { "€" }
        val areas = repository.microAreas.value.ifEmpty { state.microAreas }

        // Immediate responsive local garage rates before network Overpass enrichment completes
        val immediate = NearbyGarageRatesService.sortGarages(
            nearbyGarageRatesService.computeImmediateLocalGarageRates(
                center = targetCenter,
                microAreas = areas,
                currencySymbol = currency
            ),
            state.garageRateSortOption
        )
        _uiState.update { cur ->
            cur.copy(
                nearbyGarages = if (cur.nearbyGarages.isEmpty() || forceRefresh) immediate else cur.nearbyGarages,
                isLoadingNearbyGarages = true
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val fetched = nearbyGarageRatesService.fetchNearbyGarageRates(
                center = targetCenter,
                microAreas = areas,
                currencySymbol = currency
            )
            val sorted = NearbyGarageRatesService.sortGarages(
                fetched.ifEmpty { immediate },
                _uiState.value.garageRateSortOption
            )
            _uiState.update { cur ->
                cur.copy(
                    nearbyGarages = sorted,
                    isLoadingNearbyGarages = false
                )
            }
        }
    }

    fun toggleGarageComparisonOverlay(show: Boolean? = null) {
        val nextShow = show ?: !_uiState.value.showGarageComparisonOverlay
        _uiState.update { it.copy(showGarageComparisonOverlay = nextShow) }
        if (nextShow) {
            fetchNearbyGarageRates(forceRefresh = true)
        }
    }

    fun setGarageRateSortOption(option: GarageRateSortOption) {
        _uiState.update { cur ->
            cur.copy(
                garageRateSortOption = option,
                nearbyGarages = NearbyGarageRatesService.sortGarages(cur.nearbyGarages, option)
            )
        }
    }

    fun toggleGarageCompareSelection(garageId: String) {
        _uiState.update { cur ->
            val currentSet = cur.selectedCompareGarageIds.toMutableSet()
            if (currentSet.contains(garageId)) {
                currentSet.remove(garageId)
            } else {
                if (currentSet.size >= 2) {
                    val oldest = currentSet.firstOrNull()
                    if (oldest != null) currentSet.remove(oldest)
                }
                currentSet.add(garageId)
            }
            cur.copy(selectedCompareGarageIds = currentSet)
        }
    }

    fun simulateNearbyFavoriteReavailableAlert(context: Context? = appContext) {
        val alert = repository.simulateNearbyFavoriteReavailableAlert(
            userLocation = _uiState.value.userLocation,
            context = context
        )
        _uiState.update {
            it.copy(
                activeNearbyFavoriteReavailableAlert = alert,
                userProfile = repository.userProfile.value,
                toastMessage = "🟢 Preferito tornato disponibile a ${alert.distanceFromUserMeters}m!"
            )
        }
    }

    fun dismissNearbyFavoriteReavailableAlert() {
        repository.clearNearbyFavoriteReavailableAlert()
        _uiState.update { it.copy(activeNearbyFavoriteReavailableAlert = null) }
    }

    fun shareParkingSpot(
        area: MicroArea,
        context: Context? = appContext
    ): SharedParkingSpotPayload {
        val state = _uiState.value
        val estimatedSpots = ParkingSpotShareHelper.estimateFreeSpotsForShare(
            area = area,
            activeSignals = state.activeSignals
        )
        val cityLabel = state.selectedCity.name
        val isItalian = state.languagePreference != "en"
        val payload = if (context != null) {
            ParkingSpotShareHelper.shareParkingSpot(
                context = context,
                area = area,
                estimatedFreeSpots = estimatedSpots,
                cityName = cityLabel,
                isItalian = isItalian
            )
        } else {
            ParkingSpotShareHelper.buildPayload(
                area = area,
                estimatedFreeSpots = estimatedSpots,
                cityName = cityLabel
            )
        }
        _uiState.update {
            it.copy(
                lastSharedSpotPayload = payload,
                toastMessage = if (isItalian) {
                    "📤 Condivisione pronta per ${area.name} (${area.baselineAvailability}% libero)"
                } else {
                    "📤 Ready to share ${area.name} (${area.baselineAvailability}% available)"
                }
            )
        }
        return payload
    }

    fun handleIncomingDeepLink(uri: Uri?): SharedParkingSpotPayload? {
        val payload = ParkingSpotShareHelper.parseDeepLink(uri) ?: return null
        val state = _uiState.value
        val existingMatch = repository.microAreas.value.find { it.id == payload.areaId }
            ?: repository.catalogMicroAreas.find { it.id == payload.areaId }
        val resolvedArea = existingMatch?.copy(
            baselineAvailability = payload.availabilityPercent
        ) ?: payload.toMicroArea(state.userLocation)

        repository.upsertSharedMicroArea(resolvedArea)
        selectMicroArea(resolvedArea)

        val isItalian = state.languagePreference != "en"
        _uiState.update {
            it.copy(
                viewMode = ViewMode.MAP,
                selectedMicroArea = resolvedArea,
                selectedZtlZone = null,
                incomingSharedSpotAlert = payload,
                toastMessage = if (isItalian) {
                    "🔗 Posto condiviso aperto: ${payload.name} (${payload.availabilityPercent}% • ~${payload.estimatedFreeSpots} posti)"
                } else {
                    "🔗 Opened shared spot: ${payload.name} (${payload.availabilityPercent}% • ~${payload.estimatedFreeSpots} spots)"
                }
            )
        }
        return payload
    }

    fun dismissIncomingSharedSpotAlert() {
        _uiState.update { it.copy(incomingSharedSpotAlert = null) }
    }

    fun setNavFollowCamera(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isNavFollowCameraEnabled = enabled,
                activeNavigation = state.activeNavigation?.copy(isFollowCameraEnabled = enabled)
            )
        }
    }

    fun selectPoiCategoryAndLoad(category: PublicPoiCategory) {
        val center = _uiState.value.userLocation
            ?: _uiState.value.activeNavigation?.currentVehicleLocation
            ?: _uiState.value.selectedCity.center
        val instantFallback = if (category == PublicPoiCategory.PARKING) {
            publicPoiService.getOfflineFallbackPois(center, PublicPoiCategory.ALL_PUBLIC, 12000)
        } else {
            publicPoiService.getOfflineFallbackPois(center, category, 12000)
        }
        _uiState.update {
            it.copy(
                selectedPoiCategory = category,
                isSpeedCameraLayerVisible = if (category == PublicPoiCategory.SPEED_RADAR) true else it.isSpeedCameraLayerVisible,
                publicPois = instantFallback,
                isLoadingPois = category != PublicPoiCategory.PARKING && category != PublicPoiCategory.SPEED_RADAR
            )
        }
        if (category == PublicPoiCategory.SPEED_RADAR) {
            viewModelScope.launch {
                val cams = repository.refreshLiveSpeedCamerasAround(center, 15000.0)
                _uiState.update { cur ->
                    cur.copy(
                        speedCameras = if (cams.isNotEmpty()) cams else cur.speedCameras,
                        isLoadingPois = false
                    )
                }
            }
        } else if (category != PublicPoiCategory.PARKING) {
            viewModelScope.launch {
                val fetched = publicPoiService.fetchPublicPoisAround(center, category)
                _uiState.update { cur ->
                    cur.copy(
                        publicPois = if (fetched.isNotEmpty()) fetched else cur.publicPois,
                        isLoadingPois = false
                    )
                }
            }
        }
    }

    fun selectPublicPoi(poi: PublicPoiItem?) {
        _uiState.update {
            it.copy(
                selectedPublicPoi = poi,
                selectedMicroArea = if (poi != null) null else it.selectedMicroArea,
                inspectedMapPoint = if (poi != null) null else it.inspectedMapPoint
            )
        }
    }

    fun navigateToPublicPoi(
        poi: PublicPoiItem,
        travelMode: NavigationTravelMode = _uiState.value.selectedTravelMode
    ) {
        selectPublicPoi(null)
        startNavigation(
            destinationId = poi.id,
            destinationName = poi.name,
            destinationAddress = poi.address,
            destinationLocation = poi.location,
            parkingProbability = 80,
            travelMode = travelMode
        )
    }

    fun findParkingNearPublicPoi(poi: PublicPoiItem) {
        val nearCenter = poi.location
        val closestArea = _uiState.value.microAreas.minByOrNull { area ->
            SmartNavigatorEngine.calculateDistanceMeters(nearCenter, LatLng(area.latitude, area.longitude))
        }
        _uiState.update {
            it.copy(
                selectedPublicPoi = null,
                selectedMicroArea = closestArea,
                toastMessage = if (closestArea != null) {
                    "🅿️ Parcheggio più vicino a ${poi.name}: ${closestArea.name}"
                } else {
                    "🔍 Ricerca parcheggi intorno a ${poi.name}..."
                }
            )
        }
        viewModelScope.launch {
            repository.searchParkingAroundLocation(nearCenter, 1200.0, poi.name)
        }
    }

    fun reportWazeOrRadarAlert(
        type: WazeRoadAlertType,
        speedLimitKmh: Int? = 50,
        customStreet: String? = null
    ) {
        val state = _uiState.value
        val loc = state.activeNavigation?.currentVehicleLocation
            ?: state.userLocation
            ?: state.selectedCity.center
        val streetLabel = customStreet?.takeIf { it.isNotBlank() }
            ?: state.activeNavigation?.currentStep?.streetName
            ?: state.selectedCity.name

        val alert = WazeCommunityRoadAlert(
            type = type,
            title = type.labelIt,
            streetName = streetLabel,
            latitude = loc.latitude,
            longitude = loc.longitude,
            speedLimitKmh = speedLimitKmh,
            reportedBy = state.userProfile.username.ifBlank { "Driver Community" }
        )

        if (type == WazeRoadAlertType.SPEED_CAMERA_FIXED || type == WazeRoadAlertType.SPEED_CAMERA_MOBILE) {
            val cam = SpeedCamera(
                id = alert.id,
                name = "${type.labelIt} (${speedLimitKmh ?: 50} km/h)",
                type = if (type == WazeRoadAlertType.SPEED_CAMERA_FIXED) SpeedCameraType.FIXED else SpeedCameraType.MOBILE,
                latitude = loc.latitude,
                longitude = loc.longitude,
                speedLimitKmh = speedLimitKmh ?: 50,
                roadName = streetLabel,
                reliability = DataSourceReliability.COMMUNITY_REPORTED
            )
            repository.addCommunitySpeedCamera(cam)
        }

        repository.recordParkingHazardReward(points = type.pointsReward)
        val refreshedCams = repository.getSpeedCamerasAround(loc, 25000.0)

        _uiState.update { cur ->
            cur.copy(
                wazeRoadAlerts = (listOf(alert) + cur.wazeRoadAlerts).take(60),
                speedCameras = refreshedCams,
                isSpeedCameraLayerVisible = true,
                userProfile = repository.userProfile.value,
                toastMessage = "${type.emoji} Segnalazione ${type.labelIt} inviata! +${type.pointsReward} pt Karma"
            )
        }
    }

    fun confirmWazeAlert(alertId: String) {
        repository.recordParkingHazardReward(points = 10)
        _uiState.update { cur ->
            val updatedList = cur.wazeRoadAlerts.map { item ->
                if (item.id == alertId) item.copy(confirmationsCount = item.confirmationsCount + 1) else item
            }
            cur.copy(
                wazeRoadAlerts = updatedList,
                activeWazeAlertWarning = updatedList.find { it.id == cur.activeWazeAlertWarning?.id },
                userProfile = repository.userProfile.value,
                toastMessage = "✅ Segnalazione confermata! +10 pt Community"
            )
        }
    }

    fun dismissWazeAlertNotPresent(alertId: String) {
        _uiState.update { cur ->
            val updatedList = cur.wazeRoadAlerts.map { item ->
                if (item.id == alertId) item.copy(notThereVotesCount = item.notThereVotesCount + 1) else item
            }.filter { it.isActive }
            cur.copy(
                wazeRoadAlerts = updatedList,
                activeWazeAlertWarning = if (cur.activeWazeAlertWarning?.id == alertId) null else cur.activeWazeAlertWarning,
                toastMessage = "Segnalazione rimossa dalla tua visuale"
            )
        }
    }

    fun confirmActiveRadarCamera(cameraId: String) {
        repository.confirmSpeedCamera(cameraId)
        repository.recordParkingHazardReward(points = 10)
        val loc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val warning = repository.checkSpeedCameraWarning(loc, _uiState.value.currentSpeedKmh, _uiState.value.activeNavigation?.currentBearingDegrees)
        _uiState.update {
            it.copy(
                activeSpeedCameraWarning = warning,
                userProfile = repository.userProfile.value,
                toastMessage = "✅ Autovelox confermato per la community! +10 pt"
            )
        }
    }

    fun dismissActiveRadarCamera(cameraId: String) {
        repository.dismissCommunitySpeedCamera(cameraId)
        val loc = _uiState.value.userLocation ?: _uiState.value.selectedCity.center
        val cams = repository.getSpeedCamerasAround(loc, 25000.0)
        _uiState.update { cur ->
            cur.copy(
                speedCameras = cams,
                activeSpeedCameraWarning = null,
                activeNavigation = cur.activeNavigation?.copy(liveRadarWarning = null),
                toastMessage = "👍 Autovelox segnalato come non più presente"
            )
        }
    }

    private var batchHistoricalTrendsJob: kotlinx.coroutines.Job? = null
    private var nextHourAiForecastJob: kotlinx.coroutines.Job? = null

    fun selectAreaById(areaId: String) {
        val pool = repository.microAreas.value.ifEmpty { repository.catalogMicroAreas }
        val area = pool.firstOrNull { it.id == areaId } ?: return
        selectMicroArea(area)
    }

    fun refreshNextHourAiWidgetForecast(forceLocal: Boolean = false) {
        val areas = _uiState.value.filteredMicroAreas
            .ifEmpty { repository.microAreas.value }
            .ifEmpty { repository.catalogMicroAreas }
        if (areas.isEmpty()) return

        _uiState.update { cur ->
            cur.copy(
                nextHourAiWidgetForecast = cur.nextHourAiWidgetForecast?.copy(isLoading = true)
                    ?: NextHourAiWidgetForecast(isLoading = true)
            )
        }

        nextHourAiForecastJob?.cancel()
        nextHourAiForecastJob = viewModelScope.launch {
            val manager = repository.firestoreSyncManager
            val (historicalMap, recordsCount) = if (manager != null) {
                manager.fetchHistoricalTrendsForNextHour(areas)
            } else {
                val base = _uiState.value.firestoreHistoricalTrendsByArea.ifEmpty {
                    areas.associate { a ->
                        a.id to com.example.data.model.AreaHistoricalAvailability.generateBaseline(a)
                    }
                }
                base to base.values.sumOf { it.hourlyRecords.size }
            }

            val aiForecast = mlPredictor.predictNextHourAiFromFirestore(
                areas = areas,
                historicalByArea = historicalMap,
                activeSignals = repository.activeSignals.value,
                historicalRecordsCount = recordsCount,
                forceLocal = forceLocal
            )

            _uiState.update {
                it.copy(
                    firestoreHistoricalTrendsByArea = historicalMap,
                    nextHourAiWidgetForecast = aiForecast
                )
            }

            appContext?.let { ctx ->
                val profile = repository.userProfile.value
                val favs = areas.filter { profile.favoriteAreaIds.contains(it.id) }
                FavoriteParkingWidgetUpdater.updateWidgetsWithState(
                    context = ctx,
                    favorites = favs,
                    candidateAreas = areas,
                    activeSignals = repository.activeSignals.value,
                    preferredFavoriteId = profile.primaryWidgetFavoriteAreaId,
                    aiNextHourForecast = aiForecast
                )
            }
        }
    }

    private fun syncHistoricalTrendsForForecastLayer(areas: List<MicroArea>) {
        if (areas.isEmpty()) return
        val currentTrends = _uiState.value.firestoreHistoricalTrendsByArea
        val updatedBaselines = areas.associate { area ->
            area.id to (currentTrends[area.id] ?: com.example.data.model.AreaHistoricalAvailability.generateBaseline(area))
        }
        val immediateForecasts = com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
            areas = areas,
            historicalTrendsByArea = updatedBaselines,
            activeSignals = repository.activeSignals.value,
            weatherAlert = _uiState.value.activeWeatherAlert
        )
        _uiState.update {
            it.copy(
                firestoreHistoricalTrendsByArea = updatedBaselines,
                twoHourOccupancyForecasts = immediateForecasts
            )
        }
        viewModelScope.launch {
            val initialAi = mlPredictor.predictNextHourAiFromFirestore(
                areas = areas,
                historicalByArea = updatedBaselines,
                activeSignals = repository.activeSignals.value,
                historicalRecordsCount = updatedBaselines.values.sumOf { it.hourlyRecords.size },
                forceLocal = true
            )
            _uiState.update { it.copy(nextHourAiWidgetForecast = initialAi) }
        }

        val manager = repository.firestoreSyncManager ?: return
        batchHistoricalTrendsJob?.cancel()
        batchHistoricalTrendsJob = viewModelScope.launch {
            manager.observeAllHistoricalTrends(areas).collect { trendsMap ->
                val computed = com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
                    areas = areas,
                    historicalTrendsByArea = trendsMap,
                    activeSignals = repository.activeSignals.value,
                    weatherAlert = _uiState.value.activeWeatherAlert
                )
                val aiForecast = mlPredictor.predictNextHourAiFromFirestore(
                    areas = areas,
                    historicalByArea = trendsMap,
                    activeSignals = repository.activeSignals.value,
                    historicalRecordsCount = trendsMap.values.sumOf { it.hourlyRecords.size },
                    forceLocal = false
                )
                _uiState.update {
                    it.copy(
                        firestoreHistoricalTrendsByArea = trendsMap,
                        twoHourOccupancyForecasts = computed,
                        nextHourAiWidgetForecast = aiForecast
                    )
                }
                appContext?.let { ctx ->
                    val profile = repository.userProfile.value
                    val favs = areas.filter { profile.favoriteAreaIds.contains(it.id) }
                    FavoriteParkingWidgetUpdater.updateWidgetsWithState(
                        context = ctx,
                        favorites = favs,
                        candidateAreas = areas,
                        activeSignals = repository.activeSignals.value,
                        preferredFavoriteId = profile.primaryWidgetFavoriteAreaId,
                        aiNextHourForecast = aiForecast
                    )
                }
            }
        }
    }

    fun togglePredictedOccupancyLayer(enabled: Boolean? = null) {
        val next = enabled ?: !_uiState.value.isPredictedOccupancyLayerVisible
        val areas = _uiState.value.filteredMicroAreas
            .ifEmpty { repository.microAreas.value }
            .ifEmpty { repository.catalogMicroAreas }
        val forecasts = if (next && areas.isNotEmpty()) {
            com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
                areas = areas,
                historicalTrendsByArea = _uiState.value.firestoreHistoricalTrendsByArea,
                activeSignals = repository.activeSignals.value,
                weatherAlert = _uiState.value.activeWeatherAlert
            )
        } else {
            _uiState.value.twoHourOccupancyForecasts
        }
        _uiState.update {
            it.copy(
                isPredictedOccupancyLayerVisible = next,
                twoHourOccupancyForecasts = forecasts,
                selectedMicroArea = if (next) null else it.selectedMicroArea,
                selectedPublicPoi = if (next) null else it.selectedPublicPoi
            )
        }
        if (next && areas.isNotEmpty() && repository.firestoreSyncManager != null) {
            syncHistoricalTrendsForForecastLayer(areas)
        }
    }

    fun openTwoHourForecastLayerForArea(area: MicroArea) {
        val baseAreas = _uiState.value.filteredMicroAreas
            .ifEmpty { repository.microAreas.value }
            .ifEmpty { repository.catalogMicroAreas }
        val areas = (listOf(area) + baseAreas).distinctBy { it.id }
        val forecasts = com.example.util.TwoHourOccupancyForecastEngine.computeForecastsForAreas(
            areas = areas,
            historicalTrendsByArea = _uiState.value.firestoreHistoricalTrendsByArea,
            activeSignals = repository.activeSignals.value,
            weatherAlert = _uiState.value.activeWeatherAlert
        )
        _uiState.update {
            it.copy(
                isPredictedOccupancyLayerVisible = true,
                selectedMicroArea = null,
                mlTargetArea = area,
                twoHourOccupancyForecasts = forecasts
            )
        }
    }

    fun setPredictedHorizonMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 120)
        _uiState.update { it.copy(predictedHorizonMinutes = clamped) }
    }

    fun planArrivalFromTwoHourForecast(area: MicroArea, offsetMinutes: Int) {
        val forecasts = _uiState.value.twoHourOccupancyForecasts
        val forecast = forecasts.find { it.area.id == area.id }
        val point = forecast?.pointAtOffset(offsetMinutes)
        if (point != null && point.predictedOccupancyPercent <= 55) {
            repository.recordEcoMobilityChoice(EcoMobilityChoice.LOW_CONGESTION_PARKING, area)
        }
        val probability = point?.predictedVacancyPercent ?: area.baselineAvailability
        val toastText = if (point != null) {
            "🕒 Arrivo pianificato alle ${point.targetTimeLabel} (${point.predictedOccupancyPercent}% occ.) verso ${area.name}"
        } else {
            "🕒 Arrivo pianificato verso ${area.name}"
        }
        _uiState.update {
            it.copy(
                isPredictedOccupancyLayerVisible = false,
                userProfile = repository.userProfile.value,
                userActivities = repository.userActivities.value,
                leaderboard = repository.leaderboard.value,
                toastMessage = toastText
            )
        }
        startNavigation(
            destinationId = area.id,
            destinationName = area.name,
            destinationAddress = area.streetName,
            destinationLocation = LatLng(area.latitude, area.longitude),
            parkingProbability = probability
        )
    }
}
