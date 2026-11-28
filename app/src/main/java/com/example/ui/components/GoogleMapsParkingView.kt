package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.calculateResponsiveStyle
import com.example.ui.theme.LocalResponsiveStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.example.util.AiCameraVisionScanResult
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import com.example.data.model.TrafficEtaResult
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.VehicleFuelType
import com.example.ui.theme.BrandNeonCyan
import com.example.data.model.ParkingTypeFilter
import com.example.util.ParkingCostEffectivenessComparison
import com.example.data.provider.GateOperationalStatus
import com.example.data.provider.ZtlGateLiveIndicator
import com.example.data.provider.ZtlLiveStatusFeed
import com.example.data.provider.ZtlZoneLiveStatus
import com.example.util.HeatmapMetric
import com.example.util.ParkingHeatmapHelper
import com.example.util.RomanZtlGeoJsonOverlayHelper
import com.example.util.ZtlGeoJsonFeature
import com.example.util.ZtlStatusHelper
import com.example.util.GlobalZtlStatusIndicator
import com.example.util.TerminiEsquilinoZtlDetailedDialog
import com.example.ui.viewmodel.InspectedMapPoint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.NavigationHelper
import com.example.data.model.ActiveNavigationSession
import com.example.data.model.AvailabilityLevel
import com.example.data.model.DepartureSignal
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.MicroArea
import com.example.data.model.ParkedStay
import com.example.data.model.RadarSubBlockDensity
import com.example.data.model.ZtlWarningAlert
import com.example.data.model.ZtlZone
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailGreenLightSafe
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BlueLineZone
import com.example.ui.theme.BlueLineZoneLightSafe
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.NightParkingMapTheme
import com.example.ui.theme.RomanGold
import com.example.ui.theme.RomanGoldLightSafe
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TerracottaPrimary
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material3.MaterialTheme
import com.example.util.LowCarbonRoutePlan
import com.example.util.SegmentTransportMode
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Dot
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.TileOverlay
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberTileOverlayState
import kotlinx.coroutines.launch

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Star
import com.example.data.model.FavoriteQuickAccessItem
import com.example.data.model.GarageRateSortOption
import com.example.data.model.MultiModalRouteSummary
import com.example.data.model.NavigationTravelMode
import com.example.data.model.NearbyGarageRate
import com.example.data.model.ParkingOccupancyStatus
import com.example.data.model.SavedCarLocation
import com.example.data.model.SpeedCamera
import com.example.data.model.PublicPoiCategory
import com.example.data.model.PublicPoiItem
import com.example.data.model.WazeCommunityRoadAlert
import com.example.data.model.WazeRoadAlertType
import com.example.data.provider.SpeedCameraWarning
import com.example.ui.viewmodel.SelectedDestinationInfo
import com.example.util.TerminiCongestionTier
import com.example.util.TerminiEsquilinoTrafficOverlayState
import com.example.util.TerminiTrafficCongestionOverlayHelper
import com.google.maps.android.compose.CameraMoveStartedReason
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleMapsParkingView(
    microAreas: List<MicroArea>,
    activeSignals: List<DepartureSignal>,
    parkedStays: List<ParkedStay>,
    selectedArea: MicroArea?,
    selectedAreaTrafficEta: TrafficEtaResult? = null,
    historicalAvailability: AreaHistoricalAvailability? = null,
    selectedDestination: SelectedDestinationInfo? = null,
    userLocation: LatLng?,
    hasLocationPermission: Boolean,
    isZtlLayerVisible: Boolean = true,
    ztlZones: List<ZtlZone> = emptyList(),
    ztlLiveFeed: ZtlLiveStatusFeed? = null,
    onRefreshZtlPublicData: () -> Unit = {},
    selectedZtlZone: ZtlZone? = null,
    activeZtlWarning: ZtlWarningAlert? = null,
    activeNavigation: ActiveNavigationSession? = null,
    savedCarLocation: SavedCarLocation? = null,
    isSpeedCameraLayerVisible: Boolean = true,
    speedCameras: List<SpeedCamera> = emptyList(),
    activeSpeedCameraWarning: SpeedCameraWarning? = null,
    onDismissSpeedCameraWarning: () -> Unit = {},
    onQuickFindParking: () -> Unit = {},
    onOpenSavedCar: () -> Unit = {},
    onSelectArea: (MicroArea?) -> Unit = {},
    onReportDeparture: (MicroArea) -> Unit,
    onRegisterParkedStay: (MicroArea) -> Unit,
    onSignalClick: (DepartureSignal) -> Unit,
    onStartNavigation: (MicroArea) -> Unit = {},
    onAdvanceNavStep: () -> Unit = {},
    onToggleNavVoice: () -> Unit = {},
    onToggleNavAvoidZtl: () -> Unit = {},
    onDivertToSpot: (DepartureSignal) -> Unit = {},
    onDismissNavSpotAlert: () -> Unit = {},
    onStopNavigation: () -> Unit = {},
    onToggleZtlLayer: () -> Unit = {},
    onOpenZtlVisibilitySheet: () -> Unit = {},
    currentParkingTypeFilter: ParkingTypeFilter = ParkingTypeFilter.ALL,
    onSelectParkingTypeFilter: (ParkingTypeFilter) -> Unit = {},
    favoriteAreas: List<MicroArea> = emptyList(),
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onSelectZtlZone: (ZtlZone?) -> Unit = {},
    onDismissZtlWarning: () -> Unit = {},
    onTriggerTestWarning: () -> Unit = {},
    onCameraMoved: (LatLng) -> Unit = {},
    onOpenMlTrends: (MicroArea) -> Unit = {},
    onOpenPriceEstimator: (MicroArea) -> Unit = {},
    onDismissSelectedArea: () -> Unit = {},
    isParkingNearMeOverlayVisible: Boolean = true,
    onToggleParkingNearMeOverlay: () -> Unit = {},
    onOpenCommunityReport: () -> Unit = {},
    onOpenAiCameraScan: () -> Unit = {},
    aiCameraScanResult: AiCameraVisionScanResult? = null,
    onRequestLocationPermission: () -> Unit,
    onToggleMapEngine: () -> Unit,
    selectedCityName: String = "Zona Corrente",
    selectedCityCenter: LatLng? = null,
    languagePreference: String = "it",
    inspectedMapPoint: InspectedMapPoint? = null,
    onMapTapInspect: (LatLng) -> Unit = {},
    onDismissMapInspector: () -> Unit = {},
    onNavigateToCoordinate: (LatLng, String) -> Unit = { _, _ -> },
    onSaveInspectedFavorite: (InspectedMapPoint) -> Unit = {},
    onReportLiveSpeedCamera: (LatLng, String) -> Unit = { _, _ -> },
    onFindBestSpot: (() -> Unit)? = null,
    onQuickReportHazard: ((com.example.data.model.ParkingHazardType) -> Unit)? = null,
    radarSubBlocks: List<RadarSubBlockDensity> = emptyList(),
    activeTrafficIncidents: List<EmergencyTrafficIncident> = emptyList(),
    weatherAlert: com.example.data.model.OutdoorParkingWeatherAlert? = null,
    onSelectEcoParking: ((MicroArea) -> Unit)? = null,
    lowCarbonPlans: List<LowCarbonRoutePlan> = emptyList(),
    activeLowCarbonPlan: LowCarbonRoutePlan? = null,
    showLowCarbonPlannerCard: Boolean = false,
    onSelectLowCarbonPlan: (LowCarbonRoutePlan) -> Unit = {},
    onActivateLowCarbonPlan: (LowCarbonRoutePlan) -> Unit = {},
    onNavigateLowCarbonTarget: (LowCarbonRoutePlan) -> Unit = {},
    onPlanLowCarbonRouteForArea: ((MicroArea) -> Unit)? = null,
    onDismissLowCarbonPlan: () -> Unit = {},
    onToggleGlobalTheme: ((Boolean) -> Unit)? = null,
    quickAccessFavorites: List<FavoriteQuickAccessItem> = emptyList(),
    onQuickAccessFavoriteClick: (FavoriteQuickAccessItem) -> Unit = {},
    selectedAreaMultiModalRoutes: Map<NavigationTravelMode, MultiModalRouteSummary> = emptyMap(),
    selectedAreaTravelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
    onSelectAreaTravelMode: (NavigationTravelMode) -> Unit = {},
    onStartAreaNavigationWithMode: ((MicroArea, NavigationTravelMode) -> Unit)? = null,
    onUpdateOccupancyStatus: ((MicroArea, ParkingOccupancyStatus) -> Unit)? = null,
    isTerminiTrafficOverlayEnabled: Boolean = true,
    onToggleTerminiTrafficOverlay: ((Boolean) -> Unit)? = null,
    terminiTrafficOverlay: TerminiEsquilinoTrafficOverlayState = TerminiTrafficCongestionOverlayHelper.computeTerminiEsquilinoCongestion(),
    onRefreshTerminiTrafficOverlay: (() -> Unit)? = null,
    nearbyGarages: List<NearbyGarageRate> = emptyList(),
    isLoadingNearbyGarages: Boolean = false,
    showGarageComparisonOverlay: Boolean = false,
    garageRateSortOption: GarageRateSortOption = GarageRateSortOption.CHEAPEST,
    selectedCompareGarageIds: Set<String> = emptySet(),
    onToggleGarageComparisonOverlay: (() -> Unit)? = null,
    onRefreshGarageRates: (() -> Unit)? = null,
    onChangeGarageSort: ((GarageRateSortOption) -> Unit)? = null,
    onToggleGarageCompare: ((String) -> Unit)? = null,
    onNavigateToGarage: ((NearbyGarageRate) -> Unit)? = null,
    onShareArea: ((MicroArea) -> Unit)? = null,
    publicPois: List<PublicPoiItem> = emptyList(),
    selectedPoiCategory: PublicPoiCategory = PublicPoiCategory.PARKING,
    selectedPublicPoi: PublicPoiItem? = null,
    onSelectPublicPoi: (PublicPoiItem?) -> Unit = {},
    onNavigateToPublicPoi: (PublicPoiItem) -> Unit = {},
    onFindParkingNearPoi: (PublicPoiItem) -> Unit = {},
    wazeRoadAlerts: List<WazeCommunityRoadAlert> = emptyList(),
    activeWazeAlertWarning: WazeCommunityRoadAlert? = null,
    onConfirmWazeAlert: (String) -> Unit = {},
    onDismissWazeAlert: (String) -> Unit = {},
    onReportWazeOrRadarAlert: ((WazeRoadAlertType) -> Unit)? = null,
    onConfirmRadar: (String) -> Unit = {},
    onDismissRadar: (String) -> Unit = {},
    onSetNavFollowCamera: (Boolean) -> Unit = {},
    isPredictedOccupancyLayerVisible: Boolean = false,
    predictedHorizonMinutes: Int = 30,
    twoHourOccupancyForecasts: List<com.example.util.AreaTwoHourOccupancyForecast> = emptyList(),
    onTogglePredictedOccupancyLayer: (Boolean) -> Unit = {},
    onOpenTwoHourForecastLayerForArea: (MicroArea) -> Unit = {},
    onChangePredictedHorizonMinutes: (Int) -> Unit = {},
    onPlanArrivalFromTwoHourForecast: (MicroArea, Int) -> Unit = { _, _ -> },
    crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
    onReportLotFull: ((MicroArea) -> Unit)? = null,
    locationCostComparisons: List<ParkingCostEffectivenessComparison> = emptyList(),
    vehicleFuelType: VehicleFuelType = VehicleFuelType.HYBRID,
    isRoundTripFuel: Boolean = true,
    nextHourAiWidgetForecast: com.example.data.model.NextHourAiWidgetForecast? = null,
    onRefreshNextHourAiWidget: () -> Unit = {},
    onSelectAreaById: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Camera initialized at real user location if available, or neutral overview without fake city defaults
    val initialCenter = remember(userLocation) {
        userLocation ?: LatLng(42.50, 12.50)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, if (userLocation != null) 16f else 6f)
    }
    var hasCenteredOnUser by remember { mutableStateOf(userLocation != null) }


    val isNightThemeActive = LocalNightModeActive.current
    var userNightModeOverride by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isNightThemeActive) {
        userNightModeOverride = null
    }
    val isNightActive = userNightModeOverride ?: isNightThemeActive
    val palette = remember(isNightActive) { NightParkingMapTheme.palette(isNightActive) }
    var selectedGeoJsonZtl by remember { mutableStateOf<ZtlGeoJsonFeature?>(null) }
    var showZtlLiveDetailedDialog by remember { mutableStateOf(false) }
    val ztlRealtimeStatus = remember(userLocation, ztlZones) {
        ZtlStatusHelper.checkUniversalZoneStatus(userLocation, ztlZones)
    }

    var isSatellite by remember { mutableStateOf(false) }
    var isRadarDensityOverlayVisible by remember { mutableStateOf(false) }
    var isHeatmapVisible by remember { mutableStateOf(true) }
    var isGoogleMapsTrafficEnabled by remember { mutableStateOf(true) }
    var isZenCleanMapMode by remember { mutableStateOf(false) }
    var showMapCustomizationSheet by remember { mutableStateOf(false) }
    var isDepartureBannerDismissed by remember { mutableStateOf(true) }
    var showDepartureSpotAlerts by remember { mutableStateOf(false) }
    var isDynamicZtlLayerActive by remember { mutableStateOf(isZtlLayerVisible) }
    var currentHeatmapMetric by remember { mutableStateOf(HeatmapMetric.TRAFFIC_DENSITY) }
    val tileOverlayState = rememberTileOverlayState()

    val highDemandZones = remember(microAreas, radarSubBlocks, activeTrafficIncidents) {
        ParkingHeatmapHelper.identifyHighDemandParkingZones(
            microAreas = microAreas,
            radarSubBlocks = radarSubBlocks,
            activeIncidents = activeTrafficIncidents
        )
    }

    // Real-time dynamic heatmap weighted points for Traffic Density around High-Demand Parking Zones
    val heatmapPoints = remember(microAreas, activeSignals, currentHeatmapMetric, radarSubBlocks, activeTrafficIncidents) {
        ParkingHeatmapHelper.buildRealtimeDensityPoints(
            microAreas = microAreas,
            activeSignals = activeSignals,
            metric = currentHeatmapMetric,
            radarSubBlocks = radarSubBlocks,
            trafficIncidents = activeTrafficIncidents
        )
    }

    val heatmapTileProvider = remember(heatmapPoints, currentHeatmapMetric, crowdSourcedReports) {
        ParkingHeatmapHelper.createHeatmapProvider(
            points = heatmapPoints,
            metric = currentHeatmapMetric,
            radius = if (currentHeatmapMetric == HeatmapMetric.TRAFFIC_DENSITY) 48 else 42,
            opacity = if (currentHeatmapMetric == HeatmapMetric.TRAFFIC_DENSITY) 0.82 else 0.78
        )
    }

    val terminiTileOverlayState = rememberTileOverlayState()
    val terminiHeatmapProvider = remember(terminiTrafficOverlay, isTerminiTrafficOverlayEnabled) {
        if (isTerminiTrafficOverlayEnabled) {
            TerminiTrafficCongestionOverlayHelper.createTerminiHeatmapProvider(terminiTrafficOverlay)
        } else null
    }

    var focusedForecastAreaId by remember { mutableStateOf<String?>(selectedArea?.id) }
    val predictedTileOverlayState = rememberTileOverlayState()
    val predictedHeatmapProvider = remember(
        isPredictedOccupancyLayerVisible,
        twoHourOccupancyForecasts,
        predictedHorizonMinutes
    ) {
        if (isPredictedOccupancyLayerVisible && twoHourOccupancyForecasts.isNotEmpty()) {
            com.example.util.TwoHourOccupancyForecastEngine.createPredictedOccupancyTileProvider(
                forecasts = twoHourOccupancyForecasts,
                horizonMinutes = predictedHorizonMinutes
            )
        } else null
    }

    LaunchedEffect(
        isPredictedOccupancyLayerVisible,
        predictedHorizonMinutes,
        twoHourOccupancyForecasts
    ) {
        if (isPredictedOccupancyLayerVisible) {
            try {
                predictedTileOverlayState.clearTileCache()
            } catch (_: Exception) {}
        }
    }

    // Trigger tile cache clearance whenever real-time density points, metrics, or crowd reports update
    LaunchedEffect(heatmapPoints, currentHeatmapMetric, crowdSourcedReports, microAreas) {
        try {
            tileOverlayState.clearTileCache()
        } catch (e: Exception) {
            // Ignore if overlay not yet attached
        }
    }

    // Clear Termini-Esquilino heatmap tile cache when live traffic sequence ticks
    LaunchedEffect(terminiTrafficOverlay.updateSequence, isTerminiTrafficOverlayEnabled) {
        try {
            terminiTileOverlayState.clearTileCache()
        } catch (_: Exception) {}
    }

    // Periodic real-time refresh while navigating so Termini-Esquilino overlay continuously updates
    LaunchedEffect(
        activeNavigation != null,
        activeNavigation?.currentStepIndex,
        isTerminiTrafficOverlayEnabled
    ) {
        if (activeNavigation != null && isTerminiTrafficOverlayEnabled && onRefreshTerminiTrafficOverlay != null) {
            while (isActive) {
                delay(8_000L)
                onRefreshTerminiTrafficOverlay()
            }
        }
    }

    var radarRangeMeters by remember { mutableFloatStateOf(650f) }

    // Animated continuous scanning radar wave for maps-compose Circle
    val infiniteTransition = rememberInfiniteTransition(label = "RadarSweepAnimation")
    val radarSweepRadius by infiniteTransition.animateFloat(
        initialValue = 40f,
        targetValue = radarRangeMeters,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RadarSweepRadius"
    )
    val radarSweepAlpha by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RadarSweepAlpha"
    )
    val spotChangePulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SpotChangePulsePhase"
    )

    val previousSpotSnapshots = remember { mutableMapOf<String, Pair<Int, Int>>() }
    val activeSpotChangeEvents = remember {
        mutableStateMapOf<String, com.example.util.SpotAvailabilityChangeEvent>()
    }
    var animationClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(microAreas, activeSignals, crowdSourcedReports) {
        val now = System.currentTimeMillis()
        val changes = com.example.util.SpotAvailabilityAnimationHelper.detectSpotChanges(
            areas = microAreas,
            activeSignals = activeSignals,
            crowdSourcedReports = crowdSourcedReports,
            previousSnapshots = previousSpotSnapshots,
            nowMs = now
        )
        changes.forEach { ev ->
            activeSpotChangeEvents[ev.areaId] = ev
        }
        animationClockMs = now
    }

    LaunchedEffect(activeSpotChangeEvents.size, activeSpotChangeEvents.values.maxOfOrNull { it.triggeredAtMs }) {
        while (activeSpotChangeEvents.isNotEmpty()) {
            val now = System.currentTimeMillis()
            animationClockMs = now
            val expiredIds = activeSpotChangeEvents.entries
                .filter { now - it.value.triggeredAtMs >= com.example.util.SpotAvailabilityAnimationHelper.PULSE_ANIMATION_DURATION_MS }
                .map { it.key }
            expiredIds.forEach { activeSpotChangeEvents.remove(it) }
            if (activeSpotChangeEvents.isEmpty()) break
            delay(75L)
        }
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    val mapProperties = remember(
        isSatellite,
        hasLocationPermission,
        isNightActive,
        isHeatmapVisible,
        currentHeatmapMetric,
        isGoogleMapsTrafficEnabled,
        isTerminiTrafficOverlayEnabled
    ) {
        MapProperties(
            mapType = if (isSatellite) MapType.HYBRID else MapType.NORMAL,
            isMyLocationEnabled = hasLocationPermission,
            isTrafficEnabled = isTerminiTrafficOverlayEnabled || (isGoogleMapsTrafficEnabled &&
                (isHeatmapVisible || currentHeatmapMetric == HeatmapMetric.TRAFFIC_DENSITY)),
            mapStyleOptions = if (!isSatellite) {
                MapStyleOptions(
                    if (isNightActive) NightParkingMapTheme.NIGHT_MAP_STYLE_JSON
                    else NightParkingMapTheme.DAY_MAP_STYLE_JSON
                )
            } else null
        )
    }

    // Animate camera when user changes selected area
    LaunchedEffect(selectedArea) {
        if (activeNavigation == null) {
            selectedArea?.let {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 16.5f),
                    600
                )
            }
        }
    }

    // Animate camera when user selects a destination from search bar
    LaunchedEffect(selectedDestination) {
        if (activeNavigation == null && selectedDestination != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(selectedDestination.location, 16f),
                600
            )
        }
    }

    // Follow-Me 3D Camera during active navigation (Maps / Waze style bearing + tilt)
    LaunchedEffect(
        activeNavigation?.currentVehicleLocation,
        activeNavigation?.isFollowCameraEnabled,
        activeNavigation?.currentBearingDegrees
    ) {
        val nav = activeNavigation
        if (nav != null && nav.isFollowCameraEnabled) {
            val camPos = CameraPosition.Builder()
                .target(nav.currentVehicleLocation)
                .zoom(17.8f)
                .tilt(50f)
                .bearing(nav.currentBearingDegrees)
                .build()
            cameraPositionState.animate(
                CameraUpdateFactory.newCameraPosition(camPos),
                450
            )
        }
    }

    // Pause Follow-Me camera on manual user pan/drag during active navigation & notify camera settle
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE &&
            activeNavigation != null &&
            activeNavigation.isFollowCameraEnabled
        ) {
            onSetNavFollowCamera(false)
        }
        if (!cameraPositionState.isMoving) {
            onCameraMoved(cameraPositionState.position.target)
        }
    }

    // Proximity trigger and automatic centering when user location is acquired
    LaunchedEffect(userLocation) {
        userLocation?.let { loc ->
            onCameraMoved(loc)
            if (!hasCenteredOnUser) {
                hasCenteredOnUser = true
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(loc, 16.0f),
                    700
                )
            }
        }
    }


    // Center camera smoothly when user explicitly switches metropolis / region
    var lastHandledCityName by remember { mutableStateOf(selectedCityName) }
    LaunchedEffect(selectedCityCenter, selectedCityName) {
        if (selectedCityCenter != null && selectedCityName != lastHandledCityName) {
            lastHandledCityName = selectedCityName
            if (activeNavigation == null && selectedArea == null && selectedDestination == null) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(selectedCityCenter, 14.2f),
                    700
                )
            }
        }
    }

    val density = LocalDensity.current.density
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("google_maps_view_container")
    ) {
        val responsiveStyle = remember(maxWidth, maxHeight, density, fontScale) {
            calculateResponsiveStyle(maxWidth, maxHeight, density, fontScale)
        }
        val isTabletOrFoldable = responsiveStyle.isTabletOrFoldable
        val isCompactPhone = responsiveStyle.isCompactMobile
        val topControlsPadding = if (activeNavigation != null) 92.dp else 12.dp

        // Real Google Maps Compose instance
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            onMapClick = { latLng ->
                if (activeNavigation == null) {
                    onMapTapInspect(latLng)
                }
            },
            onMapLongClick = { latLng ->
                if (activeNavigation == null) {
                    onMapTapInspect(latLng)
                }
            }
        ) {
            // Render Rome ZTL Zones (Boundaries & Live Gate Indicators) if layer is active
            if (isZtlLayerVisible) {
                val liveZones = ztlLiveFeed?.zones
                if (liveZones != null && liveZones.isNotEmpty()) {
                    liveZones.forEach { zoneStatus ->
                        val isActive = zoneStatus.isActive
                        val polyFill = if (isActive) palette.ztlActiveFillColor else palette.ztlInactiveFillColor
                        val polyStroke = if (isActive) palette.ztlActiveStrokeColor else palette.ztlInactiveStrokeColor
                        val strokeWidth = if (isActive) 5f else 3.5f

                        Polygon(
                            points = zoneStatus.polygonPoints,
                            fillColor = polyFill,
                            strokeColor = polyStroke,
                            strokeWidth = strokeWidth,
                            clickable = true,
                            onClick = {
                                val baseZone = ztlZones.find { it.id == zoneStatus.zoneId }
                                    ?: ZtlZone(
                                        id = zoneStatus.zoneId,
                                        name = zoneStatus.name,
                                        description = zoneStatus.description,
                                        polygonPoints = zoneStatus.polygonPoints,
                                        dayActiveSchedule = zoneStatus.activeScheduleText,
                                        nightActiveSchedule = zoneStatus.activeScheduleText
                                    )
                                onSelectZtlZone(baseZone)
                            }
                        )

                        // Live Electronic Gate Markers (Varchi Elettronici)
                        zoneStatus.gates.forEach { gate ->
                            val isGateActive = gate.isGateActive
                            val markerHue = if (isGateActive) BitmapDescriptorFactory.HUE_RED else BitmapDescriptorFactory.HUE_GREEN
                            val title = "${gate.name} (${gate.statusText})"
                            val snippet = "Orari: ${gate.activeHours} • Camera: ${if (gate.isCameraActive) "Attiva" else "Disattiva"}"

                            Marker(
                                state = MarkerState(position = LatLng(gate.latitude, gate.longitude)),
                                title = title,
                                snippet = snippet,
                                icon = BitmapDescriptorFactory.defaultMarker(markerHue),
                                onClick = {
                                    val baseZone = ztlZones.find { it.id == zoneStatus.zoneId }
                                    onSelectZtlZone(baseZone)
                                    false
                                }
                            )
                        }
                    }
                } else {
                    ztlZones.forEach { zone ->
                        val isActive = zone.isCurrentlyActive()
                        val polyFill = if (isActive) palette.ztlActiveFillColor else palette.ztlInactiveFillColor
                        val polyStroke = if (isActive) palette.ztlActiveStrokeColor else palette.ztlInactiveStrokeColor

                        Polygon(
                            points = zone.polygonPoints,
                            fillColor = polyFill,
                            strokeColor = polyStroke,
                            strokeWidth = if (isActive) 5f else 3.5f,
                            clickable = true,
                            onClick = { onSelectZtlZone(zone) }
                        )

                        // Gate Markers fallback
                        zone.gates.forEach { gate ->
                            val markerHue = if (isActive) BitmapDescriptorFactory.HUE_RED else BitmapDescriptorFactory.HUE_GREEN
                            Marker(
                                state = MarkerState(position = LatLng(gate.latitude, gate.longitude)),
                                title = "${gate.name} (${if (isActive) "🔴 VARCO ATTIVO" else "🟢 LIBERO ACCESSO"})",
                                snippet = "Orari: ${gate.activeHours} • Varco ZTL",
                                icon = BitmapDescriptorFactory.defaultMarker(markerHue),
                                onClick = {
                                    onSelectZtlZone(zone)
                                    false
                                }
                            )
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // GEOJSON ZTL OVERLAY (Rendered dynamically near user/camera anywhere in the world)
            // -------------------------------------------------------------
            if (isZtlLayerVisible) {
                val referenceLoc = userLocation ?: cameraPositionState.position.target
                val geoJsonFeatures = RomanZtlGeoJsonOverlayHelper.getFeaturesNear(
                    referenceLoc = referenceLoc,
                    maxDistanceMeters = 40_000.0,
                    extraZones = ztlZones
                )
                geoJsonFeatures.forEach { feature ->
                    Polygon(
                        points = feature.polygonPoints,
                        fillColor = feature.fillColor,
                        strokeColor = feature.strokeColor,
                        strokeWidth = feature.strokeWidth,
                        clickable = true,
                        onClick = {
                            selectedGeoJsonZtl = feature
                        }
                    )
                }
            }

            // Render Speed Cameras / Autovelox (MIT Official Registry / Verified)
            if (isSpeedCameraLayerVisible || selectedPoiCategory == PublicPoiCategory.SPEED_RADAR) {
                speedCameras.forEach { cam ->
                    Marker(
                        state = MarkerState(position = LatLng(cam.latitude, cam.longitude)),
                        title = "${cam.name} (${cam.speedLimitKmh} km/h)",
                        snippet = "${cam.type.label} • Fonte: ${cam.reliability.sourceTag}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                    )
                }
            }

            // Waze Community & Radarbot Live Road Hazard Markers
            wazeRoadAlerts.filter { it.isActive }.forEach { alert ->
                val wazeHue = when (alert.type) {
                    WazeRoadAlertType.SPEED_CAMERA_FIXED,
                    WazeRoadAlertType.SPEED_CAMERA_MOBILE -> BitmapDescriptorFactory.HUE_AZURE
                    WazeRoadAlertType.POLICE_CONTROL -> BitmapDescriptorFactory.HUE_BLUE
                    WazeRoadAlertType.TRAFFIC_JAM -> BitmapDescriptorFactory.HUE_ORANGE
                    WazeRoadAlertType.ACCIDENT -> BitmapDescriptorFactory.HUE_RED
                    WazeRoadAlertType.ROAD_HAZARD -> BitmapDescriptorFactory.HUE_YELLOW
                }
                Marker(
                    state = MarkerState(position = LatLng(alert.latitude, alert.longitude)),
                    title = "${alert.type.emoji} ${alert.title}",
                    snippet = "${alert.streetName} • ${alert.confirmationsCount} conferme (${alert.sourceLabel})",
                    icon = BitmapDescriptorFactory.defaultMarker(wazeHue)
                )
            }

            // Public Places, Restaurants, Fuel/EV Stations, Health & Transit Markers
            if (selectedPoiCategory != PublicPoiCategory.PARKING || selectedPublicPoi != null) {
                publicPois.forEach { poi ->
                    val poiHue = when (poi.category) {
                        PublicPoiCategory.RESTAURANTS -> BitmapDescriptorFactory.HUE_ROSE
                        PublicPoiCategory.FUEL_STATIONS -> BitmapDescriptorFactory.HUE_YELLOW
                        PublicPoiCategory.TRANSIT_HUBS -> BitmapDescriptorFactory.HUE_VIOLET
                        PublicPoiCategory.HEALTH_SERVICES -> BitmapDescriptorFactory.HUE_RED
                        PublicPoiCategory.SPEED_RADAR -> BitmapDescriptorFactory.HUE_AZURE
                        else -> BitmapDescriptorFactory.HUE_GREEN
                    }
                    Marker(
                        state = MarkerState(position = poi.location),
                        title = "${poi.category.emoji} ${poi.name}",
                        snippet = "${poi.subCategoryLabel} • ${poi.address}",
                        icon = BitmapDescriptorFactory.defaultMarker(poiHue),
                        onClick = {
                            onSelectPublicPoi(poi)
                            true
                        }
                    )
                }
            }

            // Render Saved Car Position ("Dove ho parcheggiato?")
            savedCarLocation?.let { car ->
                Marker(
                    state = MarkerState(position = LatLng(car.latitude, car.longitude)),
                    title = "🚗 La tua auto parcheggiata",
                    snippet = "${car.address}${if (car.floorOrZone.isNotBlank()) " • ${car.floorOrZone}" else ""}",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE)
                )
            }


            // -------------------------------------------------------------
            // DYNAMIC REAL-TIME HEATMAP OVERLAY (Google Maps Compose TileOverlay + Traffic Hotspots)
            // -------------------------------------------------------------
            if (isPredictedOccupancyLayerVisible && twoHourOccupancyForecasts.isNotEmpty()) {
                if (predictedHeatmapProvider != null) {
                    TileOverlay(
                        tileProvider = predictedHeatmapProvider,
                        state = predictedTileOverlayState,
                        fadeIn = true,
                        transparency = 0.14f
                    )
                }

                twoHourOccupancyForecasts.forEach { forecast ->
                    val area = forecast.area
                    val pt = forecast.pointAtOffset(predictedHorizonMinutes)
                    val isFocused = focusedForecastAreaId == area.id
                    val accent = Color(pt.tier.accentArgb)
                    val fill = Color(pt.tier.fillArgb)
                    val hue = when (pt.tier) {
                        com.example.util.OccupancyForecastTier.FLUID -> BitmapDescriptorFactory.HUE_GREEN
                        com.example.util.OccupancyForecastTier.MODERATE -> BitmapDescriptorFactory.HUE_YELLOW
                        com.example.util.OccupancyForecastTier.HIGH -> BitmapDescriptorFactory.HUE_ORANGE
                        com.example.util.OccupancyForecastTier.CRITICAL -> BitmapDescriptorFactory.HUE_RED
                    }

                    Circle(
                        center = LatLng(area.latitude, area.longitude),
                        radius = (area.radiusMeters * 1.65).coerceIn(70.0, 150.0),
                        strokeColor = if (isFocused) BrandNeonCyan else accent,
                        strokeWidth = if (isFocused) 6.5f else 3.5f,
                        fillColor = fill,
                        clickable = true,
                        onClick = {
                            focusedForecastAreaId = area.id
                        }
                    )

                    Marker(
                        state = MarkerState(position = LatLng(area.latitude, area.longitude)),
                        title = "🕒 ${pt.relativeLabel} (${pt.targetTimeLabel}) • ${pt.predictedOccupancyPercent}% occ.",
                        snippet = "${area.name} • ~${pt.estimatedFreeSpots} stalli liberi • Ottimo: ${forecast.bestArrivalPoint.targetTimeLabel}",
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            focusedForecastAreaId = area.id
                            false
                        }
                    )
                }
            } else if (isHeatmapVisible && heatmapTileProvider != null) {
                TileOverlay(
                    tileProvider = heatmapTileProvider,
                    state = tileOverlayState,
                    fadeIn = true,
                    transparency = if (currentHeatmapMetric == HeatmapMetric.TRAFFIC_DENSITY) 0.12f else 0.15f
                )

                // Crisp Google Maps perimeter rings highlighting top high-demand parking traffic hubs
                if (currentHeatmapMetric == HeatmapMetric.TRAFFIC_DENSITY) {
                    highDemandZones.take(6).forEach { hotspot ->
                        val area = hotspot.area
                        val isCritical = hotspot.trafficIntensityPercent >= 75
                        Circle(
                            center = LatLng(area.latitude, area.longitude),
                            radius = (area.radiusMeters * 1.45).coerceIn(65.0, 140.0),
                            strokeColor = if (isCritical) Color(0xFFFF3D00).copy(alpha = 0.85f) else Color(0xFFFFAB00).copy(alpha = 0.78f),
                            strokeWidth = if (isCritical) 4.5f else 3f,
                            fillColor = if (isCritical) Color(0x26FF3D00) else Color(0x1CFFAB00),
                            clickable = true,
                            onClick = { onSelectArea(area) }
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // TERMINI–ESQUILINO REAL-TIME TRAFFIC CONGESTION OVERLAY
            // -------------------------------------------------------------
            if (isTerminiTrafficOverlayEnabled) {
                if (terminiHeatmapProvider != null) {
                    TileOverlay(
                        tileProvider = terminiHeatmapProvider,
                        state = terminiTileOverlayState,
                        fadeIn = true,
                        transparency = 0.22f
                    )
                }

                // District perimeter zone polygon for Termini–Esquilino
                Polygon(
                    points = terminiTrafficOverlay.zonePolygonPoints,
                    fillColor = Color(terminiTrafficOverlay.overallTier.fillArgb),
                    strokeColor = Color(terminiTrafficOverlay.overallTier.strokeArgb).copy(alpha = 0.72f),
                    strokeWidth = if (activeNavigation != null) 4.5f else 3.2f
                )

                // Color-coded arterial congestion corridors updating in real time during navigation
                terminiTrafficOverlay.corridors.forEach { corridor ->
                    val tierColor = Color(corridor.tier.strokeArgb)
                    val isNearNav = corridor.isUserNearCorridor
                    Polyline(
                        points = corridor.points,
                        color = palette.routeHaloColor.copy(alpha = 0.75f),
                        width = if (isNearNav) 18f else 13f
                    )
                    Polyline(
                        points = corridor.points,
                        color = tierColor,
                        width = if (isNearNav) 11f else 7.5f
                    )
                }
            }

            // -------------------------------------------------------------
            // RADAR DENSITY VISUALIZATION OVERLAY (maps-compose Circle components)
            // -------------------------------------------------------------
            if (isRadarDensityOverlayVisible) {
                val radarCenter = userLocation ?: initialCenter

                // 1. Concentric Distance Range Rings (150m, 350m, 600m, 850m)
                val rings = listOf(
                    150.0 to palette.radarRingColor,
                    350.0 to palette.radarRingColor.copy(alpha = 0.42f),
                    600.0 to palette.radarRingColor.copy(alpha = 0.30f),
                    850.0 to palette.radarRingColor.copy(alpha = 0.20f)
                )
                rings.forEach { (radiusMeters, ringColor) ->
                    Circle(
                        center = radarCenter,
                        radius = radiusMeters,
                        strokeColor = ringColor,
                        strokeWidth = 2.5f,
                        fillColor = Color.Transparent
                    )
                }

                // 2. Animated continuous scanning radar pulse sweep
                Circle(
                    center = radarCenter,
                    radius = radarSweepRadius.toDouble(),
                    strokeColor = palette.radarRingColor.copy(alpha = radarSweepAlpha),
                    strokeWidth = 3f,
                    fillColor = palette.radarRingColor.copy(alpha = radarSweepAlpha * 0.12f)
                )

                // 3. Central Radar Origin Anchor Beacon
                Circle(
                    center = radarCenter,
                    radius = 14.0,
                    strokeColor = palette.selectedAreaStrokeColor,
                    strokeWidth = 3f,
                    fillColor = TerracottaPrimary
                )

                // 4. Availability Density Cluster Halos around Termini–Esquilino micro-areas
                if (isParkingNearMeOverlayVisible) {
                    microAreas.forEach { area ->
                        val areaPos = LatLng(area.latitude, area.longitude)
                        val (haloFill, haloStroke) = when (area.availabilityLevel) {
                            AvailabilityLevel.HIGH -> AvailGreen.copy(alpha = 0.26f) to AvailGreen.copy(alpha = 0.75f)
                            AvailabilityLevel.MEDIUM -> AvailAmber.copy(alpha = 0.22f) to AvailAmber.copy(alpha = 0.70f)
                            AvailabilityLevel.LOW -> AvailRed.copy(alpha = 0.20f) to AvailRed.copy(alpha = 0.65f)
                        }

                        // Cluster Density Halo (maps-compose Circle)
                        Circle(
                            center = areaPos,
                            radius = (area.radiusMeters * 1.6).coerceIn(60.0, 130.0),
                            strokeColor = haloStroke,
                            strokeWidth = 2f,
                            fillColor = haloFill
                        )

                        // Real-Time Departure Signal Vacancy Aura if signal active in cluster
                        val hasActiveDeparture = activeSignals.any { it.microAreaId == area.id }
                        if (hasActiveDeparture) {
                            Circle(
                                center = areaPos,
                                radius = (area.radiusMeters * 2.1).coerceIn(80.0, 160.0),
                                strokeColor = Color(0xFF00E5FF),
                                strokeWidth = 3f,
                                fillColor = Color(0x3500E5FF)
                            )
                        }
                    }
                }
            }

            // Render 30m - 75m anonymous circles and custom availability markers (controlled by overlay visibility)
            if (isParkingNearMeOverlayVisible || selectedArea != null) {
                val areasToRender = if (isParkingNearMeOverlayVisible) microAreas else listOfNotNull(selectedArea)
                areasToRender.forEach { area ->
                    val pos = LatLng(area.latitude, area.longitude)
                    val isSelected = selectedArea?.id == area.id
                    val crowdReport = crowdSourcedReports[area.id]
                    val isCrowdFull = crowdReport?.status == ParkingOccupancyStatus.FULL

                    val (strokeCol, fillCol) = when {
                        isCrowdFull -> palette.availLowStroke to palette.availLowFill
                        area.availabilityLevel == AvailabilityLevel.HIGH -> palette.availHighStroke to palette.availHighFill
                        area.availabilityLevel == AvailabilityLevel.MEDIUM -> palette.availMediumStroke to palette.availMediumFill
                        else -> palette.availLowStroke to palette.availLowFill
                    }

                    val markerHue = when {
                        isCrowdFull -> BitmapDescriptorFactory.HUE_RED
                        area.availabilityLevel == AvailabilityLevel.HIGH -> BitmapDescriptorFactory.HUE_GREEN
                        area.availabilityLevel == AvailabilityLevel.MEDIUM -> BitmapDescriptorFactory.HUE_ORANGE
                        else -> BitmapDescriptorFactory.HUE_RED
                    }

                    // Visual capacity ring + animated fill gauge + expanding real-time change pulse
                    val activeChange = activeSpotChangeEvents[area.id]
                    val effectiveAvail = com.example.util.SpotAvailabilityAnimationHelper.computeEffectiveAvailabilityPercent(
                        area = area,
                        activeSignals = activeSignals,
                        crowdSourcedReports = crowdSourcedReports,
                        nowMs = animationClockMs
                    )
                    val animatedFillFraction = com.example.util.SpotAvailabilityAnimationHelper.computeAnimatedFillFraction(
                        currentPercent = effectiveAvail,
                        activeEvent = activeChange,
                        nowMs = animationClockMs
                    )

                    if (activeChange != null) {
                        val pulseBaseColor = when {
                            isCrowdFull || !activeChange.isIncrease -> palette.availLowStroke
                            else -> palette.availHighStroke
                        }
                        val expandingRadius = area.radiusMeters * (1.05 + (spotChangePulsePhase * 1.35))
                        val fadingAlpha = (0.76f * (1f - spotChangePulsePhase)).coerceIn(0.06f, 0.76f)
                        Circle(
                            center = pos,
                            radius = expandingRadius,
                            strokeColor = pulseBaseColor.copy(alpha = fadingAlpha),
                            strokeWidth = 6.5f,
                            fillColor = pulseBaseColor.copy(alpha = fadingAlpha * 0.28f),
                            clickable = true,
                            onClick = { onSelectArea(area) }
                        )
                    }

                    // Crowd-sourced full lot high-visibility warning halo on main occupancy map
                    if (isCrowdFull) {
                        Circle(
                            center = pos,
                            radius = (area.radiusMeters * 1.45).coerceIn(55.0, 120.0),
                            strokeColor = palette.availLowStroke,
                            strokeWidth = 5.5f,
                            fillColor = palette.availLowFill,
                            clickable = true,
                            onClick = { onSelectArea(area) }
                        )
                    }

                    // High-contrast outer halo under the capacity ring for daylight & night legibility
                    Circle(
                        center = pos,
                        radius = area.radiusMeters.toDouble(),
                        strokeColor = palette.availOuterRingHalo.copy(alpha = 0.85f),
                        strokeWidth = if (isSelected) 10.5f else 6.5f,
                        fillColor = Color.Transparent,
                        clickable = true,
                        onClick = { onSelectArea(area) }
                    )

                    // Outer micro-area capacity ring (30-75 meters)
                    Circle(
                        center = pos,
                        radius = area.radiusMeters.toDouble(),
                        strokeColor = if (isSelected) palette.selectedAreaStrokeColor else strokeCol,
                        strokeWidth = if (isSelected) 6.5f else 4.2f,
                        fillColor = fillCol.copy(alpha = 0.16f),
                        clickable = true,
                        onClick = { onSelectArea(area) }
                    )

                    // Inner visual fill gauge proportional to live free spots %
                    Circle(
                        center = pos,
                        radius = (area.radiusMeters * animatedFillFraction).toDouble().coerceAtLeast(8.0),
                        strokeColor = strokeCol.copy(alpha = 0.90f),
                        strokeWidth = 2.4f,
                        fillColor = fillCol.copy(alpha = if (isSelected) 0.62f else 0.44f),
                        clickable = true,
                        onClick = { onSelectArea(area) }
                    )

                    val occupancyTitle = when {
                        isCrowdFull -> "🚫 PIENO (Community • ${crowdReport?.reportCount ?: 1}x) • ${area.name}"
                        area.availabilityLevel == AvailabilityLevel.HIGH -> "🟢 DISPONIBILE • ${area.name}"
                        area.availabilityLevel == AvailabilityLevel.MEDIUM -> "🟡 MEDIO • ${area.name}"
                        else -> "🔴 COMPLETO • ${area.name}"
                    }

                    val occupancySnippet = when {
                        crowdReport != null ->
                            "Segnalato ${crowdReport.status.shortLabelIt} (${crowdReport.reportCount}x) • ${area.baselineAvailability}% liberi • ${area.blueLineTariff}"
                        area.availabilityLevel == AvailabilityLevel.HIGH -> "Bassa occupazione: ${area.baselineAvailability}% liberi • ${area.blueLineTariff}"
                        area.availabilityLevel == AvailabilityLevel.MEDIUM -> "Occupazione moderata: ${area.baselineAvailability}% liberi • ${area.blueLineTariff}"
                        else -> "Saturazione elevata: ${area.baselineAvailability}% liberi • ${area.blueLineTariff}"
                    }

                    // Custom marker representing the availability cluster near Termini
                    Marker(
                        state = MarkerState(position = pos),
                        title = occupancyTitle,
                        snippet = occupancySnippet,
                        icon = BitmapDescriptorFactory.defaultMarker(markerHue),
                        onClick = {
                            onSelectArea(area)
                            false
                        }
                    )
                }
            }

            // Nearby Garage Hourly Rates comparison pins
            if (showGarageComparisonOverlay && nearbyGarages.isNotEmpty()) {
                val cheapestId = nearbyGarages.minByOrNull { it.hourlyRateEur }?.id
                nearbyGarages.forEach { garage ->
                    val hue = if (garage.id == cheapestId) {
                        BitmapDescriptorFactory.HUE_GREEN
                    } else {
                        BitmapDescriptorFactory.HUE_VIOLET
                    }
                    Marker(
                        state = MarkerState(position = LatLng(garage.latitude, garage.longitude)),
                        title = "🅿️ ${garage.name} • ${garage.formattedHourlyRate}",
                        snippet = "Max ${garage.formattedDailyMax} • ~${garage.availableSpotsEstimate} posti (${garage.distanceMeters}m)",
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            onToggleGarageCompare?.invoke(garage.id)
                            false
                        }
                    )
                }
            }

            // Real-time user departure signals (5-minute countdown spots) custom markers
            if (isParkingNearMeOverlayVisible) {
                activeSignals.forEach { sig ->
                    val remainingSec = sig.remainingSeconds(System.currentTimeMillis())
                    Marker(
                        state = MarkerState(position = LatLng(sig.latitude, sig.longitude)),
                        title = "⚡ POSTO IN LIBERAZIONE (${remainingSec / 60}m ${remainingSec % 60}s)",
                        snippet = "${sig.microAreaName} • Affidabilità ${sig.userReliabilityPercent}%",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                        onClick = {
                            onSignalClick(sig)
                            false
                        }
                    )
                }
            }

            // User location marker if permitted not granted yet
            if (userLocation != null && !hasLocationPermission) {
                Marker(
                    state = MarkerState(position = userLocation),
                    title = "La tua posizione stimata",
                    snippet = selectedCityName,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN)
                )
            }

            // Inspected arbitrary map tap coordinate marker
            inspectedMapPoint?.let { inspected ->
                Marker(
                    state = MarkerState(position = LatLng(inspected.latitude, inspected.longitude)),
                    title = inspected.addressLabel,
                    snippet = if (inspected.isInsideActiveZtl) "⚠️ ZTL Attiva (${inspected.ztlZoneName ?: "Centro"})" else "Zona ispezionata",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET)
                )
            }

            // Google Maps Directions API Real-Time Traffic Route Preview for Selected Parking Area
            if (activeNavigation == null && selectedArea != null && selectedAreaTrafficEta != null) {
                val previewPoints = if (selectedAreaTrafficEta.overviewPolylinePoints.isNotEmpty()) {
                    selectedAreaTrafficEta.overviewPolylinePoints
                } else {
                    listOf(selectedAreaTrafficEta.origin, selectedAreaTrafficEta.destination)
                }
                val trafficLineColor = when (selectedAreaTrafficEta.condition) {
                    com.example.data.model.TrafficCondition.SMOOTH -> Color(0xFF00E676)
                    com.example.data.model.TrafficCondition.MODERATE -> Color(0xFFFFB300)
                    com.example.data.model.TrafficCondition.HEAVY -> Color(0xFFFF5252)
                }
                // Route contrast outline
                Polyline(
                    points = previewPoints,
                    color = palette.routeHaloColor,
                    width = 16f
                )
                // Real-time traffic colored route path
                Polyline(
                    points = previewPoints,
                    color = trafficLineColor,
                    width = 10f
                )
            }

            // Multi-Modal Low-Carbon Route Overlay (Drive + Bike / Public Transit / Walk segments)
            if (activeNavigation == null && showLowCarbonPlannerCard && activeLowCarbonPlan != null) {
                activeLowCarbonPlan.segments.forEach { segment ->
                    if (segment.polylinePoints.size >= 2) {
                        val segmentColor = when (segment.mode) {
                            SegmentTransportMode.DRIVE -> palette.drivingRouteColor
                            SegmentTransportMode.CYCLING -> palette.cyclingRouteColor
                            SegmentTransportMode.PUBLIC_TRANSIT -> palette.transitRouteColor
                            SegmentTransportMode.WALKING -> palette.walkingRouteColor
                        }
                        val segmentPattern = when (segment.mode) {
                            SegmentTransportMode.DRIVE -> null
                            SegmentTransportMode.CYCLING -> listOf(Dash(28f), Gap(14f))
                            SegmentTransportMode.PUBLIC_TRANSIT -> listOf(Dot(), Gap(12f))
                            SegmentTransportMode.WALKING -> listOf(Dash(12f), Gap(10f))
                        }
                        Polyline(
                            points = segment.polylinePoints,
                            color = palette.routeHaloColor,
                            width = 18f,
                            pattern = segmentPattern
                        )
                        Polyline(
                            points = segment.polylinePoints,
                            color = segmentColor,
                            width = 11f,
                            pattern = segmentPattern
                        )
                    }
                }

                activeLowCarbonPlan.transferHubCoordinate?.let { hubCoord ->
                    Marker(
                        state = MarkerState(position = hubCoord),
                        title = "🅿️ Hub Scambiatore: ${activeLowCarbonPlan.transferHubName ?: "Eco Hub"}",
                        snippet = "Sosta fuori ZTL • Risparmio -${activeLowCarbonPlan.co2SavedGrams}g CO₂",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                    )
                }

                Marker(
                    state = MarkerState(position = activeLowCarbonPlan.destination),
                    title = "🌱 ${activeLowCarbonPlan.destinationName}",
                    snippet = "${activeLowCarbonPlan.title} • ${activeLowCarbonPlan.totalDurationMinutes} min • ${activeLowCarbonPlan.totalCo2Grams}g CO₂",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )
            }

            // Destination Route Overlay with Multi-Modal Styling, Transit Stops & ZTL Crossing Warning
            if (activeNavigation == null && selectedDestination != null && selectedDestination.routePolyline.isNotEmpty()) {
                val destMode = selectedDestination.selectedTravelMode
                val routeColor = when {
                    destMode == NavigationTravelMode.DRIVE && selectedDestination.isRouteCrossingActiveZtl -> palette.ztlActiveStrokeColor
                    destMode == NavigationTravelMode.DRIVE -> if (isNightActive) BrandNeonCyan else palette.drivingRouteColor
                    destMode == NavigationTravelMode.TRAIN -> Color(0xFF6D28D9)
                    destMode == NavigationTravelMode.BUS -> Color(0xFFD97706)
                    destMode == NavigationTravelMode.BIKE -> palette.cyclingRouteColor
                    else -> if (isNightActive) Color(0xFF38BDF8) else palette.transitRouteColor
                }
                val routePattern = when (destMode) {
                    NavigationTravelMode.BIKE -> listOf(Dash(28f), Gap(14f))
                    NavigationTravelMode.WALK -> listOf(Dot(), Gap(12f))
                    else -> null
                }
                // Background contrast outline
                Polyline(
                    points = selectedDestination.routePolyline,
                    color = palette.routeHaloColor,
                    width = 18f,
                    pattern = routePattern
                )
                // Colored active route path
                Polyline(
                    points = selectedDestination.routePolyline,
                    color = routeColor,
                    width = 10f,
                    pattern = routePattern
                )
                // Boarding/alighting station/stop markers for Train & Bus
                val activeDestSummary = selectedDestination.multiModalRoutes[destMode]
                activeDestSummary?.transitLegs?.forEach { leg ->
                    leg.boardingLocation?.let { depLoc ->
                        Marker(
                            state = MarkerState(position = depLoc),
                            title = "Salita ${leg.lineCode}: ${leg.departureStop}",
                            snippet = "${leg.vehicleCategory} • ${leg.departureTimeText} ${leg.departurePlatform}".trim(),
                            icon = BitmapDescriptorFactory.defaultMarker(
                                if (destMode == NavigationTravelMode.TRAIN) BitmapDescriptorFactory.HUE_VIOLET else BitmapDescriptorFactory.HUE_ORANGE
                            )
                        )
                    }
                    leg.alightingLocation?.let { arrLoc ->
                        Marker(
                            state = MarkerState(position = arrLoc),
                            title = "Discesa ${leg.lineCode}: ${leg.arrivalStop}",
                            snippet = "Arrivo ${leg.arrivalTimeText} (${leg.stopsCount} fermate)",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }
                }
                // Destination Marker with ZTL/mode status
                Marker(
                    state = MarkerState(position = selectedDestination.location),
                    title = selectedDestination.title,
                    snippet = if (destMode == NavigationTravelMode.DRIVE && selectedDestination.isRouteCrossingActiveZtl) {
                        "⚠️ Attenzione: Percorso attraversa ZTL attiva (${selectedDestination.ztlZoneName ?: "Centro"})"
                    } else {
                        "${destMode.labelIt} • ${activeDestSummary?.durationMinutes ?: selectedDestination.etaMinutes} min"
                    }
                )
            }

            // Active Turn-by-Turn Multi-Modal Navigation Route Overlay
            if (activeNavigation != null) {
                val navMode = activeNavigation.travelMode
                val navColor = when (navMode) {
                    NavigationTravelMode.DRIVE -> if (isNightActive) BrandNeonCyan else palette.drivingRouteColor
                    NavigationTravelMode.TRAIN -> Color(0xFF6D28D9)
                    NavigationTravelMode.BUS -> Color(0xFFD97706)
                    NavigationTravelMode.BIKE -> palette.cyclingRouteColor
                    NavigationTravelMode.WALK -> if (isNightActive) Color(0xFF38BDF8) else palette.transitRouteColor
                }
                val navPattern = when (navMode) {
                    NavigationTravelMode.BIKE -> listOf(Dash(28f), Gap(14f))
                    NavigationTravelMode.WALK -> listOf(Dot(), Gap(12f))
                    else -> null
                }
                Polyline(
                    points = activeNavigation.routePolyline,
                    color = palette.routeHaloColor,
                    width = 20f,
                    pattern = navPattern
                )
                Polyline(
                    points = activeNavigation.routePolyline,
                    color = navColor,
                    width = 12f,
                    pattern = navPattern
                )

                activeNavigation.transitLegs.forEach { leg ->
                    leg.boardingLocation?.let { depLoc ->
                        Marker(
                            state = MarkerState(position = depLoc),
                            title = "🚉 ${leg.lineCode}: ${leg.departureStop}",
                            snippet = "${leg.departureTimeText} • ${leg.departurePlatform.ifBlank { leg.vehicleCategory }}",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET)
                        )
                    }
                    leg.alightingLocation?.let { arrLoc ->
                        Marker(
                            state = MarkerState(position = arrLoc),
                            title = "🏁 Discesa: ${leg.arrivalStop}",
                            snippet = "Arrivo ${leg.arrivalTimeText}",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }
                }

                val travelerTitle = when (navMode) {
                    NavigationTravelMode.DRIVE -> "🚗 La tua auto in marcia"
                    NavigationTravelMode.TRAIN -> "🚆 In viaggio su Treno/Metro"
                    NavigationTravelMode.BUS -> "🚌 In viaggio su Bus/Tram"
                    NavigationTravelMode.BIKE -> "🚲 In bici sul percorso Eco"
                    NavigationTravelMode.WALK -> "🚶 A piedi verso la meta"
                }
                Marker(
                    state = MarkerState(position = activeNavigation.currentVehicleLocation),
                    title = travelerTitle,
                    snippet = "Velocità: ${activeNavigation.currentSpeedKmh} km/h • ${navMode.shortLabel}",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )

                Marker(
                    state = MarkerState(position = activeNavigation.destinationLocation),
                    title = if (navMode == NavigationTravelMode.DRIVE) "🅿️ Destinazione: ${activeNavigation.destinationName}" else "🏁 Arrivo: ${activeNavigation.destinationName}",
                    snippet = if (navMode == NavigationTravelMode.DRIVE) {
                        "${activeNavigation.destinationParkingProbability}% probabilità stallo libero"
                    } else {
                        "${activeNavigation.formattedRemainingDuration} • ${activeNavigation.formattedRemainingDistance}"
                    },
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                )
            }
        }

        // Speed Camera Proximity Warning Banner (shown outside active navigation; during nav it renders inside SmartNavigatorHud)
        if (activeSpeedCameraWarning != null && activeNavigation == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (activeSpeedCameraWarning.isOverSpeedLimit) AvailRed else Color(0xFF1E293B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .testTag("speed_camera_warning_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = "Autovelox",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = activeSpeedCameraWarning.warningMessage,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Fonte: ${activeSpeedCameraWarning.camera.reliability.label}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismissSpeedCameraWarning,
                        modifier = Modifier.size(48.dp).testTag("dismiss_speed_camera_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // If Active Navigation is in progress, display HUD overlay, otherwise normal controls
        if (activeNavigation != null) {
            SmartNavigatorHud(
                session = activeNavigation,
                onAdvanceStep = onAdvanceNavStep,
                onToggleVoice = onToggleNavVoice,
                onToggleAvoidZtl = onToggleNavAvoidZtl,
                onDivertToSpot = onDivertToSpot,
                onDismissSpotAlert = onDismissNavSpotAlert,
                onStopNavigation = onStopNavigation,
                onRegisterParkedStay = {
                    selectedArea?.let { onRegisterParkedStay(it) }
                        ?: microAreas.firstOrNull()?.let { onRegisterParkedStay(it) }
                },
                onQuickReportHazard = onQuickReportHazard,
                onRecenterFollowCamera = { onSetNavFollowCamera(true) },
                onReportWazeOrRadarAlert = onReportWazeOrRadarAlert,
                onConfirmRadar = onConfirmRadar,
                onDismissRadar = onDismissRadar,
                activeWazeAlert = activeWazeAlertWarning,
                onConfirmWazeAlert = onConfirmWazeAlert,
                onDismissWazeAlert = onDismissWazeAlert,
                languagePreference = languagePreference
            )

            // Live Termini-Esquilino Congestion Overlay Banner visible during turn-by-turn navigation without overlapping spot/arrival cards
            if (isTerminiTrafficOverlayEnabled &&
                activeNavigation.liveFreeSpotNearbyAlert == null &&
                !activeNavigation.isArrived
            ) {
                TerminiLiveCongestionOverlayPill(
                    overlayState = terminiTrafficOverlay,
                    isNavigating = true,
                    onRefreshNow = { onRefreshTerminiTrafficOverlay?.invoke() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 12.dp, end = 12.dp, bottom = 178.dp)
                )
            }
        } else {
            // Streamlined 4-Button Floating Map Controls (GPS, Layers, Parking Overlay, Clean Zen Mode)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = topControlsPadding)
            ) {
                Column(
                    modifier = Modifier.padding(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Instant High-Accuracy GPS Recenter
                    IconButton(
                        onClick = {
                            if (hasLocationPermission) {
                                userLocation?.let { loc ->
                                    coroutineScope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(loc, 16.5f),
                                            500
                                        )
                                    }
                                }
                            } else {
                                onRequestLocationPermission()
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("gps_my_location_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "La mia posizione GPS",
                            tint = if (hasLocationPermission) (if (isNightActive) BrandNeonCyan else Color(0xFF0284C7)) else Color.Gray,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // 2. Map Layers & Customization Sheet Button (Traffic, +2h Forecast, Garage Rates, ZTL, Satellite)
                    IconButton(
                        onClick = { showMapCustomizationSheet = true },
                        modifier = Modifier.size(48.dp).testTag("btn_open_map_customization_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Personalizza Mappa e Livelli",
                            tint = if (isNightActive) RomanGold else Color(0xFFB45309),
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // 3. Quick Toggle: Parking Near Me Overlay
                    IconButton(
                        onClick = onToggleParkingNearMeOverlay,
                        modifier = Modifier.size(48.dp).testTag("toggle_parking_near_me_fab")
                    ) {
                        Icon(
                            imageVector = if (isParkingNearMeOverlayVisible) Icons.Default.LocalParking else Icons.Default.VisibilityOff,
                            contentDescription = if (isParkingNearMeOverlayVisible) "Nascondi overlay parcheggi vicini" else "Mostra overlay parcheggi vicini",
                            tint = if (isParkingNearMeOverlayVisible) {
                                if (isNightActive) BrandNeonCyan else Color(0xFF0284C7)
                            } else {
                                palette.floatingContentColor.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // 4. 1-Tap Clean Map (Zen) Mode Toggle
                    IconButton(
                        onClick = { isZenCleanMapMode = !isZenCleanMapMode },
                        modifier = Modifier.size(48.dp).testTag("btn_toggle_zen_clean_mode")
                    ) {
                        Icon(
                            imageVector = if (isZenCleanMapMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (isZenCleanMapMode) "Mostra pannelli mappa" else "Vista mappa pulita",
                            tint = if (isZenCleanMapMode) {
                                if (isNightActive) BrandNeonCyan else Color(0xFF0284C7)
                            } else {
                                palette.floatingContentColor.copy(alpha = 0.72f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Top Left: Compact Adaptive ZTL Pill + 1-Tap Best Spot + Slim M3 Availability Dashboard
            if (!isZenCleanMapMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, end = 68.dp, top = topControlsPadding),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlobalZtlStatusIndicator(
                            status = ztlRealtimeStatus,
                            hasNearbyZtl = ztlZones.isNotEmpty(),
                            onClick = { showZtlLiveDetailedDialog = true }
                        )

                        if (onFindBestSpot != null && selectedArea == null && inspectedMapPoint == null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isNightActive) Color(0xFF102A1E).copy(alpha = 0.94f) else Color(0xFFECFDF5).copy(alpha = 0.97f),
                                border = BorderStroke(1.2.dp, palette.availHighStroke.copy(alpha = 0.85f)),
                                shadowElevation = 5.dp,
                                tonalElevation = 3.dp,
                                onClick = onFindBestSpot,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_best_spot_now")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isCompactPhone) "🏆 Best" else "🏆 Miglior Posto",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.availHighStroke,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (selectedArea == null && inspectedMapPoint == null && microAreas.isNotEmpty()) {
                        M3LiveAvailabilityDashboardCard(
                            microAreas = microAreas,
                            activeSignals = activeSignals,
                            crowdSourcedReports = crowdSourcedReports,
                            animationClockMs = animationClockMs,
                            isCompact = isCompactPhone,
                            onActionClick = onFindBestSpot ?: onQuickFindParking
                        )
                    }
                }
            }

            // 2-Hour Predicted Occupancy Layer Interactive Arrival Chart Overlay
            if (isPredictedOccupancyLayerVisible &&
                twoHourOccupancyForecasts.isNotEmpty() &&
                selectedArea == null &&
                selectedPublicPoi == null &&
                inspectedMapPoint == null &&
                selectedDestination == null &&
                !(showLowCarbonPlannerCard && lowCarbonPlans.isNotEmpty())
            ) {
                TwoHourOccupancyForecastOverlay(
                    forecasts = twoHourOccupancyForecasts,
                    focusedAreaId = focusedForecastAreaId,
                    horizonMinutes = predictedHorizonMinutes,
                    onHorizonChange = onChangePredictedHorizonMinutes,
                    onSelectFocusedArea = { area ->
                        focusedForecastAreaId = area.id
                        coroutineScope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(LatLng(area.latitude, area.longitude), 15.8f),
                                500
                            )
                        }
                    },
                    onPlanArrivalAndNavigate = onPlanArrivalFromTwoHourForecast,
                    onDismiss = { onTogglePredictedOccupancyLayer(false) },
                    isItalian = languagePreference != "en",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                )
            } else if (selectedArea == null && selectedPublicPoi == null && inspectedMapPoint == null && selectedDestination == null && !(showLowCarbonPlannerCard && lowCarbonPlans.isNotEmpty())) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 8.dp, end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isZenCleanMapMode && quickAccessFavorites.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .testTag("quick_access_favorites_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            items(quickAccessFavorites, key = { it.area.id }) { fav ->
                                val lowSpots = fav.availableSpots < 5
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isNightActive) Color(0xFF131D2C).copy(alpha = 0.95f) else Color(0xFFF8FAFC).copy(alpha = 0.97f),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (lowSpots) AvailRed else if (fav.isPinnedQuickAccess) RomanGold else BrandNeonCyan.copy(alpha = 0.7f)
                                    ),
                                    shadowElevation = 5.dp,
                                    onClick = { onQuickAccessFavoriteClick(fav) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("quick_fav_chip_${fav.area.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (fav.isPinnedQuickAccess) Icons.Default.Star else Icons.Default.Favorite,
                                            contentDescription = "Preferito rapido",
                                            tint = if (fav.isPinnedQuickAccess) RomanGold else TerracottaPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Column {
                                            Text(
                                                text = fav.area.name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isNightActive) Color.White else Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (lowSpots) "⚠️ ${fav.availableSpots} posti" else "${fav.availableSpots} posti",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (lowSpots) AvailRed else AvailGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isZenCleanMapMode && showGarageComparisonOverlay) {
                        NearbyGarageComparisonOverlay(
                            garages = nearbyGarages,
                            sortOption = garageRateSortOption,
                            selectedCompareIds = selectedCompareGarageIds,
                            isLoading = isLoadingNearbyGarages,
                            isItalian = languagePreference != "en",
                            onChangeSort = { opt -> onChangeGarageSort?.invoke(opt) },
                            onToggleCompare = { gid -> onToggleGarageCompare?.invoke(gid) },
                            onRefresh = { onRefreshGarageRates?.invoke() },
                            onNavigateToGarage = { garage -> onNavigateToGarage?.invoke(garage) },
                            onDismiss = { onToggleGarageComparisonOverlay?.invoke() },
                            userLocation = userLocation,
                            fuelType = vehicleFuelType,
                            isRoundTripFuel = isRoundTripFuel
                        )
                    } else {
                        val latestSpotChange = activeSpotChangeEvents.values.maxByOrNull { it.triggeredAtMs }
                        if (!isZenCleanMapMode && latestSpotChange != null && !isHeatmapVisible) {
                            val badgeColor = if (latestSpotChange.isIncrease) AvailGreen else AvailRed
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isNightActive) Color(0xFF0F1C2E).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.97f),
                                border = BorderStroke(1.2.dp, badgeColor.copy(alpha = (0.55f + 0.45f * (1f - spotChangePulsePhase)))),
                                shadowElevation = 5.dp,
                                onClick = { onSelectAreaById(latestSpotChange.areaId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("map_realtime_spot_change_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .background(badgeColor, CircleShape)
                                    )
                                    Text(
                                        text = latestSpotChange.formatBadgeText(isItalian = languagePreference != "en"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNightActive) Color.White else Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (!isZenCleanMapMode && nextHourAiWidgetForecast != null) {
                            NextHourAiForecastWidgetCard(
                                forecast = nextHourAiWidgetForecast,
                                isItalian = languagePreference != "en",
                                onRefresh = onRefreshNextHourAiWidget,
                                onSelectBestArea = { bestId -> onSelectAreaById(bestId) },
                                onOpenTwoHourLayer = { onTogglePredictedOccupancyLayer(true) }
                            )
                        }

                        if (!isZenCleanMapMode && isHeatmapVisible) {
                            TrafficHeatmapLegendPill(
                                metric = currentHeatmapMetric,
                                highDemandZonesCount = highDemandZones.size,
                                isItalian = languagePreference != "en",
                                onCycleMetric = {
                                    currentHeatmapMetric = when (currentHeatmapMetric) {
                                        HeatmapMetric.TRAFFIC_DENSITY -> HeatmapMetric.SATURATION_DENSITY
                                        HeatmapMetric.SATURATION_DENSITY -> HeatmapMetric.AVAILABILITY_DENSITY
                                        HeatmapMetric.AVAILABILITY_DENSITY,
                                        HeatmapMetric.VACANCY_AVAILABILITY -> HeatmapMetric.TRAFFIC_DENSITY
                                    }
                                }
                            )
                        } else if (!isZenCleanMapMode && isTerminiTrafficOverlayEnabled) {
                            TerminiLiveCongestionOverlayPill(
                                overlayState = terminiTrafficOverlay,
                                isNavigating = false,
                                onRefreshNow = { onRefreshTerminiTrafficOverlay?.invoke() }
                            )
                        }
                    }

                    val deckBg = if (isNightActive) Color(0xFF0F1726).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
                    val deckBorder = if (isNightActive) Color(0xFF334155) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    val deckBtnBg = if (isNightActive) Color(0xFF131A26) else MaterialTheme.colorScheme.surfaceVariant
                    val deckSecondaryBg = if (isNightActive) Color(0xFF1E2633) else MaterialTheme.colorScheme.surfaceVariant
                    val deckTextColor = if (isNightActive) Color.White else MaterialTheme.colorScheme.onSurface
                    val deckCyan = if (isNightActive) BrandNeonCyan else Color(0xFF0284C7)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = deckBg,
                        border = BorderStroke(1.2.dp, deckBorder),
                        shadowElevation = 10.dp,
                        tonalElevation = 6.dp,
                        modifier = Modifier.testTag("map_bottom_action_deck")
                    ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Cerca parcheggi qui (or Mostra parcheggi vicini)
                        Surface(
                            shape = responsiveStyle.button.shape,
                            color = deckBtnBg,
                            border = BorderStroke(1.2.dp, deckCyan.copy(alpha = 0.85f)),
                            shadowElevation = 4.dp,
                            onClick = if (isParkingNearMeOverlayVisible) onQuickFindParking else onToggleParkingNearMeOverlay,
                            modifier = Modifier
                                .defaultMinSize(minHeight = responsiveStyle.button.minHeight)
                                .testTag(if (isParkingNearMeOverlayVisible) "quick_find_parking_btn" else "enable_parking_overlay_pill_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(responsiveStyle.button.paddingValues),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isParkingNearMeOverlayVisible) Icons.Default.LocalParking else Icons.Default.Visibility,
                                    contentDescription = "Cerca Parcheggi",
                                    tint = deckCyan,
                                    modifier = Modifier.size(responsiveStyle.button.iconSize)
                                )
                                Spacer(modifier = Modifier.width(responsiveStyle.button.iconSpacing))
                                Text(
                                    text = if (responsiveStyle.isExtraSmallMobile) {
                                        if (isParkingNearMeOverlayVisible) "Cerca" else "Mostra"
                                    } else {
                                        if (isParkingNearMeOverlayVisible) "Cerca parcheggi" else "Mostra vicini"
                                    },
                                    color = deckTextColor,
                                    fontSize = responsiveStyle.button.fontSize,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 2. Segnala (Community report: posto libero, cantiere ZTL, autovelox) - Side-by-side with Search Parking!
                        Surface(
                            shape = responsiveStyle.button.shape,
                            color = TerracottaPrimary,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            shadowElevation = 4.dp,
                            onClick = onOpenCommunityReport,
                            modifier = Modifier
                                .defaultMinSize(minHeight = responsiveStyle.button.minHeight)
                                .testTag("fab_report_community_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(responsiveStyle.button.paddingValues),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Segnala alla Community",
                                    tint = Color.White,
                                    modifier = Modifier.size(responsiveStyle.button.iconSize)
                                )
                                Spacer(modifier = Modifier.width(responsiveStyle.button.iconSpacing))
                                Text(
                                    text = "Segnala",
                                    color = Color.White,
                                    fontSize = responsiveStyle.button.fontSize,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 3. Scan AI / Telecamere Pubbliche
                        Surface(
                            shape = responsiveStyle.button.shape,
                            color = deckSecondaryBg,
                            border = BorderStroke(1.dp, if (aiCameraScanResult != null) deckCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            shadowElevation = 4.dp,
                            onClick = onOpenAiCameraScan,
                            modifier = Modifier
                                .defaultMinSize(minHeight = responsiveStyle.button.minHeight)
                                .testTag("btn_bottom_ai_scan")
                        ) {
                            Row(
                                modifier = Modifier.padding(responsiveStyle.button.paddingValues),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Scan AI",
                                    tint = if (aiCameraScanResult != null) deckCyan else deckTextColor.copy(alpha = 0.78f),
                                    modifier = Modifier.size(responsiveStyle.button.iconSize)
                                )
                                Spacer(modifier = Modifier.width(responsiveStyle.button.iconSpacing))
                                Text(
                                    text = if (responsiveStyle.isExtraSmallMobile) "Scan" else "Scan AI",
                                    color = if (aiCameraScanResult != null) deckCyan else deckTextColor,
                                    fontSize = responsiveStyle.button.fontSize,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        // Bottom Selected Area Floating Details Card (Adaptive for Tablets & Phones)
        Column(
            modifier = Modifier
                .align(if (responsiveStyle.container.isSideAnchored) Alignment.BottomStart else Alignment.BottomCenter)
                .then(if (responsiveStyle.container.isSideAnchored) Modifier.width(responsiveStyle.container.maxWidth) else Modifier.fillMaxWidth())
                .padding(if (isCompactPhone) 8.dp else 12.dp)
        ) {
            // Active departures announcement banner if present and user has not dismissed it
            if (activeSignals.isNotEmpty() && !isDepartureBannerDismissed && showDepartureSpotAlerts) {
                val topSignal = activeSignals.first()
                val remainingSec = topSignal.remainingSeconds(System.currentTimeMillis())
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TerracottaPrimary),
                    onClick = { onSignalClick(topSignal) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("maps_active_signal_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "POSTO IN LIBERAZIONE (${remainingSec / 60}m ${remainingSec % 60}s)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${topSignal.microAreaName} • Affidabilità ${topSignal.userReliabilityPercent}%",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Verifica",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { isDepartureBannerDismissed = true },
                                modifier = Modifier.size(48.dp).testTag("dismiss_spot_alert_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Chiudi avviso", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Low-Carbon Multi-Modal Route Planner Overlay Card
            if (showLowCarbonPlannerCard && lowCarbonPlans.isNotEmpty() && selectedArea == null && inspectedMapPoint == null && activeNavigation == null) {
                LowCarbonRoutePlannerCard(
                    plans = lowCarbonPlans,
                    activePlan = activeLowCarbonPlan,
                    isItalian = languagePreference != "en",
                    onSelectPlan = onSelectLowCarbonPlan,
                    onActivateAndEarnEco = onActivateLowCarbonPlan,
                    onNavigateToLegTarget = onNavigateLowCarbonTarget,
                    onDismiss = onDismissLowCarbonPlan,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            // Tap-Anywhere Map Inspector Card (when user taps any coordinate worldwide)
            if (selectedArea == null && inspectedMapPoint != null && activeNavigation == null) {
                val point = inspectedMapPoint
                val inspBg = if (isNightActive) Color(0xFF151C26) else MaterialTheme.colorScheme.surface
                val inspTitle = if (isNightActive) Color.White else MaterialTheme.colorScheme.onSurface
                val inspSub = if (isNightActive) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                val inspCyan = if (isNightActive) BrandNeonCyan else Color(0xFF0284C7)
                val inspGold = if (isNightActive) RomanGold else Color(0xFFB45309)
                Card(
                    shape = responsiveStyle.container.shape,
                    colors = CardDefaults.cardColors(containerColor = inspBg),
                    border = BorderStroke(
                        1.2.dp,
                        if (point.isInsideActiveZtl || point.isEmissionBlocked) AvailRed else inspCyan
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_inspector_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (point.isResolvingAddress) "Rilevamento indirizzo in corso..." else point.addressLabel,
                                    color = inspTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${point.localityName} • ${point.nearbyParkingCount} aree sosta vicine",
                                    color = inspSub,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = onDismissMapInspector,
                                modifier = Modifier.size(48.dp).testTag("btn_close_map_inspector")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Chiudi ispezione mappa",
                                    tint = inspSub
                                )
                            }
                        }

                        if (point.isInsideActiveZtl || point.isEmissionBlocked) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AvailRed.copy(alpha = if (isNightActive) 0.16f else 0.10f),
                                border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = point.emissionWarningText ?: "⚠️ Zona ZTL / LEZ attiva (${point.ztlZoneName ?: "Centro"}): percorso Eco-Bypass consigliato.",
                                    fontSize = 11.sp,
                                    color = if (isNightActive) Color(0xFFFF8A80) else Color(0xFFB71C1C),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onNavigateToCoordinate(LatLng(point.latitude, point.longitude), point.addressLabel)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("btn_inspector_navigate")
                            ) {
                                Icon(Icons.Default.NearMe, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Naviga Eco", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSaveInspectedFavorite(point) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, inspGold),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_inspector_save_fav")
                            ) {
                                Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = inspGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Salva", fontSize = 11.sp, color = inspGold, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onReportLiveSpeedCamera(LatLng(point.latitude, point.longitude), point.addressLabel)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, inspCyan),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_inspector_report_cam")
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = inspCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Velox", fontSize = 11.sp, color = inspCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Selected Micro-Area card (Clean Progressive Disclosure + Primary Built-In Navigator)
            selectedArea?.let { area ->
                var showExpandedAreaDetails by remember(area.id) { mutableStateOf(false) }
                val areaCrowdReport = crowdSourcedReports[area.id]
                val isCrowdFull = areaCrowdReport?.status == ParkingOccupancyStatus.FULL
                val availColor = when {
                    isCrowdFull -> AvailRed
                    area.availabilityLevel == AvailabilityLevel.HIGH -> AvailGreen
                    area.availabilityLevel == AvailabilityLevel.MEDIUM -> AvailAmber
                    else -> AvailRed
                }
                val areaCardBg = MaterialTheme.colorScheme.surfaceContainerLow
                val areaTitleColor = MaterialTheme.colorScheme.onSurface
                val areaSubColor = MaterialTheme.colorScheme.onSurfaceVariant
                val areaSubPanelBg = MaterialTheme.colorScheme.surfaceContainerHigh
                val areaCyan = if (isNightActive) BrandNeonCyan else BlueLineZoneLightSafe
                val areaGold = if (isNightActive) RomanGold else RomanGoldLightSafe
                val areaGreen = if (isNightActive) AvailGreen else AvailGreenLightSafe

                Card(
                    shape = responsiveStyle.container.shape,
                    colors = CardDefaults.cardColors(containerColor = areaCardBg),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = responsiveStyle.container.elevation),
                    modifier = Modifier.fillMaxWidth().testTag("maps_selected_area_card")
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = if (showExpandedAreaDetails) 440.dp else 320.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        // Compact Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = area.name,
                                    fontFamily = SpaceGroteskFontFamily,
                                    color = areaTitleColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${area.streetName} • ${area.blueLineTariff}" +
                                        if (area.whiteLineSpots > 0) " • ${area.whiteLineSpots} bianche" else "",
                                    color = areaSubColor,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = availColor
                                ) {
                                    Text(
                                        text = if (isCrowdFull) "Pieno" else "${area.baselineAvailability}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (onShareArea != null) {
                                            onShareArea(area)
                                        } else {
                                            com.example.util.ParkingSpotShareHelper.shareParkingSpot(
                                                context = context,
                                                area = area,
                                                estimatedFreeSpots = com.example.util.ParkingSpotShareHelper.estimateFreeSpotsForShare(area, activeSignals),
                                                cityName = selectedCityName,
                                                isItalian = languagePreference != "en"
                                            )
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).testTag("btn_share_spot_maps")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Condividi parcheggio",
                                        tint = areaCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(area.id) },
                                    modifier = Modifier.size(48.dp).testTag("btn_toggle_favorite_maps")
                                ) {
                                    Icon(
                                        imageVector = if (favoriteIds.contains(area.id)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Preferiti",
                                        tint = if (favoriteIds.contains(area.id)) TerracottaPrimary else areaSubColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onSelectArea(null) },
                                    modifier = Modifier.size(48.dp).testTag("close_selected_area_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi scheda",
                                        tint = areaSubColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Compact Live ETA + Cost Effectiveness Summary Pill
                        val areaCost = locationCostComparisons.find { it.area.id == area.id }
                        if (selectedAreaTrafficEta != null || areaCost != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = areaSubPanelBg,
                                border = BorderStroke(0.8.dp, areaCyan.copy(alpha = 0.45f)),
                                onClick = {
                                    if (areaCost != null) onOpenPriceEstimator(area) else onSelectArea(area)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(if (areaCost != null) "selected_area_fuel_cost_pill" else "selected_area_traffic_eta_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val eta = selectedAreaTrafficEta
                                        val etaColor = when (eta?.condition) {
                                            com.example.data.model.TrafficCondition.SMOOTH -> AvailGreen
                                            com.example.data.model.TrafficCondition.MODERATE -> AvailAmber
                                            com.example.data.model.TrafficCondition.HEAVY -> AvailRed
                                            null -> areaCyan
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = null,
                                            tint = etaColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when {
                                                eta != null && areaCost != null ->
                                                    "ETA ${eta.trafficDurationMinutes}m (${eta.distanceFormatted}) • #${areaCost.costEffectivenessRank} ${areaCost.formattedTotalCost}"
                                                eta != null ->
                                                    "ETA ${eta.trafficDurationMinutes} min • ${eta.distanceFormatted} • ${eta.estimatedArrivalTimeFormatted}"
                                                areaCost != null ->
                                                    "#${areaCost.costEffectivenessRank} Convenienza • ${areaCost.formattedTotalCost}"
                                                else -> ""
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = areaTitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (area.hasEvCharging) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = RomanGold.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "EV",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = areaGold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Compact 5-Mode Transport Strip
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("area_multimodal_selector_row"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(NavigationTravelMode.entries.toList(), key = { it.name }) { mode ->
                                val isSelected = selectedAreaTravelMode == mode
                                val modeSummary = selectedAreaMultiModalRoutes[mode]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) areaCyan.copy(alpha = if (isNightActive) 0.22f else 0.14f) else areaSubPanelBg,
                                    border = BorderStroke(1.dp, if (isSelected) areaCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    onClick = { onSelectAreaTravelMode(mode) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("area_mode_chip_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (mode) {
                                                NavigationTravelMode.DRIVE -> Icons.Default.DirectionsCar
                                                NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                                NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                                NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                                NavigationTravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                            },
                                            contentDescription = mode.labelIt,
                                            tint = if (isSelected) areaCyan else areaSubColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (modeSummary != null) "${mode.shortLabel} ${modeSummary.durationMinutes}m" else mode.shortLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) areaCyan else areaTitleColor
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // SINGLE PRIMARY CTA: Built-In In-App Turn-by-Turn Navigator
                        Button(
                            onClick = {
                                if (onStartAreaNavigationWithMode != null) {
                                    onStartAreaNavigationWithMode(area, selectedAreaTravelMode)
                                } else {
                                    onStartNavigation(area)
                                }
                            },
                            shape = responsiveStyle.button.shape,
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("maps_start_smart_nav_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = "Avvia Navigatore Integrato",
                                tint = Color.White,
                                modifier = Modifier.size(responsiveStyle.button.iconSize)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedAreaTravelMode == NavigationTravelMode.DRIVE) {
                                    "Avvia Navigatore (Anti-ZTL)"
                                } else {
                                    "Avvia Navigatore ${selectedAreaTravelMode.shortLabel}"
                                },
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = responsiveStyle.button.fontSize
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Quick Community Row (Report Full / Parked / Leaving + Details Toggle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (onReportLotFull != null) {
                                        onReportLotFull(area)
                                    } else {
                                        onUpdateOccupancyStatus?.invoke(area, ParkingOccupancyStatus.FULL)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.75f)),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_report_full_${area.id}")
                            ) {
                                Text("Pieno", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AvailRed, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onRegisterParkedStay(area) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, areaGold.copy(alpha = 0.75f)),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("maps_register_stay_btn")
                            ) {
                                Text("Sosta", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = areaGold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { onReportDeparture(area) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, areaGreen.copy(alpha = 0.75f)),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("maps_report_departure_btn")
                            ) {
                                Text("Libero", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = areaGreen, maxLines = 1)
                            }

                            IconButton(
                                onClick = { showExpandedAreaDetails = !showExpandedAreaDetails },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_toggle_area_expanded_details")
                            ) {
                                Icon(
                                    imageVector = if (showExpandedAreaDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showExpandedAreaDetails) "Nascondi dettagli e grafici" else "Mostra dettagli e grafici",
                                    tint = areaCyan
                                )
                            }
                        }

                        // PROGRESSIVE DISCLOSURE: Charts, Occupancy States, Estimators & Eco Routes
                        AnimatedVisibility(visible = showExpandedAreaDetails) {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                val resolvedHistorical = historicalAvailability
                                    ?: com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)

                                ParkingHistoricalAvailabilityGraph(
                                    historicalData = resolvedHistorical,
                                    onOpenTrendsDetails = { onOpenMlTrends(area) },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                FutureTimeSlotPredictionCard(
                                    area = area,
                                    historicalData = resolvedHistorical,
                                    weatherAlert = weatherAlert,
                                    onSelectLowCongestionEco = onSelectEcoParking,
                                    onOpenTwoHourMapLayer = {
                                        focusedForecastAreaId = area.id
                                        onOpenTwoHourForecastLayerForArea(area)
                                    },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                if (onUpdateOccupancyStatus != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .testTag("occupancy_update_section"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val statuses = listOf(
                                            ParkingOccupancyStatus.FREE to AvailGreen,
                                            ParkingOccupancyStatus.MODERATE to AvailAmber,
                                            ParkingOccupancyStatus.FULL to AvailRed
                                        )
                                        statuses.forEach { (occStatus, accentCol) ->
                                            OutlinedButton(
                                                onClick = { onUpdateOccupancyStatus(area, occStatus) },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, accentCol),
                                                contentPadding = PaddingValues(horizontal = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("btn_occupancy_${occStatus.id}_${area.id}")
                                            ) {
                                                Text(
                                                    text = occStatus.shortLabelIt,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentCol,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenPriceEstimator(area) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, areaCyan.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("maps_open_price_estimator_btn")
                                    ) {
                                        Text("Tariffa", color = areaCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                    }

                                    if (onPlanLowCarbonRouteForArea != null) {
                                        OutlinedButton(
                                            onClick = { onPlanLowCarbonRouteForArea(area) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, areaGreen.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("btn_plan_low_carbon_route")
                                        ) {
                                            Text("Low-CO₂", color = areaGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onOpenMlTrends(area) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, areaGold.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("maps_open_ml_trends_btn")
                                    ) {
                                        Text("Trend ML", color = areaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Public POI Detail Card (Clean 2-Action In-App Navigator + Nearby Parking)
        selectedPublicPoi?.let { poi ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = palette.floatingSurfaceColor),
                border = BorderStroke(1.5.dp, BrandNeonCyan),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .fillMaxWidth()
                    .testTag("selected_public_poi_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${poi.category.emoji} ${poi.name}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.floatingContentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${poi.subCategoryLabel} • ${poi.address}",
                                fontSize = 11.5.sp,
                                color = palette.floatingContentColor.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (poi.extraDetails.isNotBlank() || poi.openingHours.isNotBlank()) {
                                Text(
                                    text = listOf(poi.extraDetails, poi.openingHours).filter { it.isNotBlank() }.joinToString(" • "),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandNeonCyan,
                                    maxLines = 2
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSelectPublicPoi(null) },
                            modifier = Modifier.size(48.dp).testTag("close_selected_poi_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Chiudi scheda luogo",
                                tint = palette.floatingContentColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateToPublicPoi(poi) },
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("poi_navigate_btn")
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Avvia Navigatore", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { onFindParkingNearPoi(poi) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AvailGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("poi_find_parking_btn")
                        ) {
                            Text("🅿️ Parcheggi", color = AvailGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

    // GeoJSON ZTL Polygon Inspection Sheet
        selectedGeoJsonZtl?.let { geoJsonZtl ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val geoBg = if (isNightActive) Color(0xFF1E2228) else MaterialTheme.colorScheme.surface
            val geoTitle = if (isNightActive) Color.White else MaterialTheme.colorScheme.onSurface
            val geoSub = if (isNightActive) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
            val geoGold = if (isNightActive) RomanGold else Color(0xFFB45309)

            ModalBottomSheet(
                onDismissRequest = { selectedGeoJsonZtl = null },
                sheetState = sheetState,
                containerColor = geoBg,
                modifier = Modifier.testTag("geojson_ztl_details_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE53935).copy(alpha = 0.2f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = Color(0xFFE53935),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = geoJsonZtl.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = geoTitle
                                )
                                Text(
                                    text = "Poligono GeoJSON Area ZTL / Ambientale",
                                    fontSize = 10.sp,
                                    color = geoGold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD32F2F)
                        ) {
                            Text(
                                text = "VARCO ATTIVO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = geoJsonZtl.description,
                        fontSize = 13.sp,
                        color = geoSub
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNightActive) Color(0xFF2A1515) else Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, Color(0xFFE53935).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "⚠️ ${geoJsonZtl.warningMessage}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isNightActive) Color(0xFFFF8A80) else Color(0xFFB91C1C)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Disciplina oraria: ${geoJsonZtl.scheduleSummary}",
                                fontSize = 11.sp,
                                color = geoTitle
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sanzione amministrativa: ${geoJsonZtl.fineRangeText}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = geoGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { selectedGeoJsonZtl = null },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_close_geojson_ztl_details")
                    ) {
                        Text("Chiudi • Mantieniti Fuori dal Varco", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // ZTL Zone Info Modal Bottom Sheet if a ZTL zone or gate was tapped
        selectedZtlZone?.let { zone ->
            val liveZone = ztlLiveFeed?.zones?.find { it.zoneId == zone.id }
            val isZoneActive = liveZone?.isActive ?: zone.isCurrentlyActive()
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val ztlSheetBg = if (isNightActive) Color(0xFF1E2228) else MaterialTheme.colorScheme.surface
            val ztlCardBg = if (isNightActive) Color(0xFF2A2E35) else MaterialTheme.colorScheme.surfaceVariant
            val ztlTitleColor = if (isNightActive) Color.White else MaterialTheme.colorScheme.onSurface
            val ztlSubColor = if (isNightActive) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
            val ztlGold = if (isNightActive) RomanGold else Color(0xFFB45309)

            ModalBottomSheet(
                onDismissRequest = { onSelectZtlZone(null) },
                sheetState = sheetState,
                containerColor = ztlSheetBg,
                modifier = Modifier.testTag("ztl_zone_details_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isZoneActive) Color(0xFFD32F2F) else Color(0xFF2E7D32),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = liveZone?.name ?: zone.name,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ztlTitleColor
                                )
                                Text(
                                    text = liveZone?.publicDataSource ?: "Dati ZTL / LEZ Locali",
                                    fontSize = 10.sp,
                                    color = ztlGold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isZoneActive) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                        ) {
                            Text(
                                text = if (isZoneActive) "ATTIVA ORA" else "LIBERO ACCESSO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = liveZone?.description ?: zone.description,
                        fontSize = 12.sp,
                        color = ztlSubColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Next Status Countdown Card
                    liveZone?.let { lz ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (lz.isActive) {
                                if (isNightActive) Color(0xFF2E1515) else Color(0xFFFEF2F2)
                            } else {
                                if (isNightActive) Color(0xFF122818) else Color(0xFFECFDF5)
                            },
                            border = BorderStroke(1.dp, if (lz.isActive) Color(0xFFE53935) else Color(0xFF43A047)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = if (lz.isActive) Color(0xFFE53935) else Color(0xFF43A047),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = lz.operationalStatus.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ztlTitleColor
                                    )
                                    Text(
                                        text = lz.nextChangeText,
                                        fontSize = 11.sp,
                                        color = if (lz.isActive) {
                                            if (isNightActive) Color(0xFFFFCDD2) else Color(0xFFB91C1C)
                                        } else {
                                            if (isNightActive) Color(0xFFC8E6C9) else Color(0xFF047857)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = ztlCardBg)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Orari Ufficiali di Attivazione:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ztlGold)
                            Text(liveZone?.activeScheduleText ?: "${zone.dayActiveSchedule} • ${zone.nightActiveSchedule}", fontSize = 12.sp, color = ztlTitleColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = liveZone?.fineNotice ?: zone.fineInfo,
                                fontSize = 11.sp,
                                color = if (isNightActive) Color(0xFFFF8A80) else Color(0xFFB91C1C),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Live electronic gates with status indicators
                    val gatesList = liveZone?.gates ?: zone.gates.map {
                        ZtlGateLiveIndicator(
                            gateId = it.name,
                            name = it.name,
                            street = it.street,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            isCameraActive = isZoneActive,
                            isGateActive = isZoneActive,
                            status = if (isZoneActive) GateOperationalStatus.ACTIVE_RESTRICTED else GateOperationalStatus.INACTIVE_FREE,
                            activeHours = it.activeHours,
                            statusText = if (isZoneActive) "Telecamera Attiva" else "Libero Accesso"
                        )
                    }

                    if (gatesList.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Varchi Elettronici (${gatesList.size}):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ztlTitleColor
                            )
                            Text(
                                text = "${gatesList.count { it.isGateActive }} Attivi",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isZoneActive) Color(0xFFD32F2F) else Color(0xFF2E7D32)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        gatesList.forEach { gate ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ztlCardBg,
                                border = BorderStroke(0.5.dp, if (gate.isGateActive) Color(0x66FF5252) else Color(0x4443A047)),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(
                                                    if (gate.isGateActive) Color(0xFFE53935) else Color(0xFF43A047),
                                                    CircleShape
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(gate.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ztlTitleColor)
                                            Text("${gate.street} • Orari: ${gate.activeHours}", fontSize = 10.sp, color = ztlSubColor)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (gate.isGateActive) Color(0x40E53935) else Color(0x3043A047)
                                    ) {
                                        Text(
                                            text = if (gate.isGateActive) "🔴 TELECAMERA ON" else "🟢 LIBERO",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (gate.isGateActive) (if (isNightActive) Color(0xFFFF8A80) else Color(0xFFB91C1C)) else (if (isNightActive) Color(0xFFA5D6A7) else Color(0xFF047857)),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { onSelectZtlZone(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Chiudi", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showZtlLiveDetailedDialog) {
        TerminiEsquilinoZtlDetailedDialog(
            status = ztlRealtimeStatus,
            onDismiss = { showZtlLiveDetailedDialog = false },
            nearbyZones = ztlZones,
            cityLabel = selectedCityName
        )
    }

    if (showMapCustomizationSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetBg = if (isNightActive) Color(0xFF161B22) else MaterialTheme.colorScheme.surface
        val sheetTitleColor = if (isNightActive) Color.White else MaterialTheme.colorScheme.onSurface
        val sheetSubColor = if (isNightActive) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
        ModalBottomSheet(
            onDismissRequest = { showMapCustomizationSheet = false },
            sheetState = sheetState,
            containerColor = sheetBg,
            modifier = Modifier.testTag("map_customization_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = RomanGold.copy(alpha = 0.2f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = RomanGold, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Personalizza Mappa", color = sheetTitleColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Visuale pulita, livelli e avvisi", color = sheetSubColor, fontSize = 11.sp)
                        }
                    }
                    IconButton(
                        onClick = { showMapCustomizationSheet = false },
                        modifier = Modifier.size(48.dp).testTag("close_map_customization_sheet_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Chiudi", tint = sheetSubColor, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Visuale Pulita (Zen Mode)
                MapToggleRow(
                    title = "Modalità Mappa Pulita (Zen)",
                    subtitle = "Nasconde badge e indicatori per una visuale pura",
                    icon = Icons.Default.Layers,
                    iconTint = BrandNeonCyan,
                    isChecked = isZenCleanMapMode,
                    onCheckedChange = { isZenCleanMapMode = it },
                    testTag = "toggle_clean_map_mode_switch"
                )

                // 2. Zone ZTL & Basse Emissioni
                MapToggleRow(
                    title = "Overlay Zone ZTL & LEZ",
                    subtitle = "Poligoni e varchi elettronici attivi/inattivi",
                    icon = Icons.Default.Shield,
                    iconTint = if (isZtlLayerVisible) Color(0xFFFF5252) else sheetSubColor,
                    isChecked = isZtlLayerVisible,
                    onCheckedChange = { onToggleZtlLayer() },
                    trailingAction = {
                        TextButton(
                            onClick = onOpenZtlVisibilitySheet,
                            modifier = Modifier.testTag("btn_open_ztl_visibility_sheet")
                        ) {
                            Text("Dettagli", color = RomanGold, fontSize = 11.sp)
                        }
                    },
                    testTag = "toggle_ztl_geojson_overlay_btn"
                )

                // 3. Mappa Satellite
                MapToggleRow(
                    title = "Mappa Satellite (Ibrida)",
                    subtitle = "Visuale aerea fotorealistica ad alta definizione",
                    icon = Icons.Default.Layers,
                    iconTint = RomanGold,
                    isChecked = isSatellite,
                    onCheckedChange = { isSatellite = it },
                    testTag = "toggle_satellite_btn"
                )

                // 4. Modalità Notturna High-Contrast
                MapToggleRow(
                    title = "Stile Notturno High-Contrast",
                    subtitle = "Tema scuro per visibilità serale ottimale",
                    icon = Icons.Default.Nightlight,
                    iconTint = Color(0xFF00E5FF),
                    isChecked = isNightActive,
                    onCheckedChange = {
                        userNightModeOverride = it
                        onToggleGlobalTheme?.invoke(it)
                    },
                    testTag = "btn_map_toggle_night_mode"
                )

                // 5. Mappa Termica Traffico & Sosta (Heatmap Google Maps)
                MapToggleRow(
                    title = "Heatmap Traffico Zone Critiche",
                    subtitle = "Densità traffico e saturazione stalli in tempo reale",
                    icon = Icons.Default.Whatshot,
                    iconTint = Color(0xFFFF5722),
                    isChecked = isHeatmapVisible,
                    onCheckedChange = { isHeatmapVisible = it },
                    testTag = "toggle_heatmap_overlay_btn"
                )

                if (isHeatmapVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val metricOptions = listOf(
                            HeatmapMetric.TRAFFIC_DENSITY to "Traffico Live",
                            HeatmapMetric.SATURATION_DENSITY to "Saturazione",
                            HeatmapMetric.AVAILABILITY_DENSITY to "Disponibilità"
                        )
                        metricOptions.forEach { (metricOption, label) ->
                            val isSelectedMetric = currentHeatmapMetric == metricOption
                            val chipTag = when (metricOption) {
                                HeatmapMetric.TRAFFIC_DENSITY -> "chip_metric_traffic"
                                HeatmapMetric.SATURATION_DENSITY -> "chip_metric_saturation"
                                HeatmapMetric.AVAILABILITY_DENSITY,
                                HeatmapMetric.VACANCY_AVAILABILITY -> "chip_metric_availability"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelectedMetric) Color(0xFFFF6D00).copy(alpha = if (isNightActive) 0.24f else 0.14f)
                                else if (isNightActive) Color(0xFF1E242D) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelectedMetric) Color(0xFFFF6D00) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                onClick = { currentHeatmapMetric = metricOption },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag(chipTag)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelectedMetric) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelectedMetric) (if (isNightActive) Color(0xFFFFB74D) else Color(0xFFC2410C)) else sheetTitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 5b. Livello Traffico Stradale Google Maps
                MapToggleRow(
                    title = "Livello Traffico Google Maps",
                    subtitle = "Flusso stradale live sulle arterie principali",
                    icon = Icons.Default.Traffic,
                    iconTint = Color(0xFFFF9800),
                    isChecked = isGoogleMapsTrafficEnabled,
                    onCheckedChange = { isGoogleMapsTrafficEnabled = it },
                    testTag = "toggle_google_traffic_layer_switch"
                )

                // 5c. Overlay Traffico Real-Time GPS & Termini–Esquilino
                MapToggleRow(
                    title = "Overlay Traffico GPS & Zona Locale",
                    subtitle = "Arterie live attorno al tuo GPS aggiornate durante la guida",
                    icon = Icons.Default.Traffic,
                    iconTint = Color(terminiTrafficOverlay.overallTier.strokeArgb),
                    isChecked = isTerminiTrafficOverlayEnabled,
                    onCheckedChange = { enabled -> onToggleTerminiTrafficOverlay?.invoke(enabled) },
                    testTag = "toggle_termini_congestion_overlay_switch"
                )

                // 5d. Layer Previsione Occupazione Prossime 2 Ore (Firestore Historical Trends)
                MapToggleRow(
                    title = "Previsione Occupazione +2h (Firestore)",
                    subtitle = "Mappa termica predittiva e curva arrivi sulle prossime 2 ore",
                    icon = Icons.Default.Timeline,
                    iconTint = BrandNeonCyan,
                    isChecked = isPredictedOccupancyLayerVisible,
                    onCheckedChange = { enabled ->
                        onTogglePredictedOccupancyLayer(enabled)
                        if (enabled) showMapCustomizationSheet = false
                    },
                    testTag = "toggle_2h_predictive_layer_switch"
                )

                // 5d. Confronto Tariffe Orarie Garage Vicini
                if (onToggleGarageComparisonOverlay != null) {
                    MapToggleRow(
                        title = "Confronto Tariffe Garage (€/h)",
                        subtitle = "Prezzi orari in tempo reale e risparmio tra autorimesse vicine",
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        iconTint = AvailGreen,
                        isChecked = showGarageComparisonOverlay,
                        onCheckedChange = { _ -> onToggleGarageComparisonOverlay() },
                        testTag = "toggle_garage_comparison_overlay_switch"
                    )
                }

                // 6. Avvisi Posti in Liberazione
                MapToggleRow(
                    title = "Avvisi Posti Vicini in Liberazione",
                    subtitle = "Segnala quando un utente sta liberando un posto nelle vicinanze",
                    icon = Icons.Default.Timer,
                    iconTint = TerracottaPrimary,
                    isChecked = showDepartureSpotAlerts,
                    onCheckedChange = {
                        showDepartureSpotAlerts = it
                        if (it) isDepartureBannerDismissed = false
                    },
                    testTag = "toggle_departure_alerts_switch"
                )

                // 7. Overlay Parcheggi Vicini (Persistent)
                MapToggleRow(
                    title = "Overlay Parcheggi Vicini",
                    subtitle = "Mostra o nasconde stalli, cerchi e disponibilità vicino a te",
                    icon = Icons.Default.LocalParking,
                    iconTint = if (isParkingNearMeOverlayVisible) BrandNeonCyan else Color.LightGray,
                    isChecked = isParkingNearMeOverlayVisible,
                    onCheckedChange = { onToggleParkingNearMeOverlay() },
                    testTag = "toggle_parking_near_me_switch"
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun MapToggleRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    testTag: String = ""
) {
    val isNight = LocalNightModeActive.current
    val rowBg = if (isNight) Color(0xFF1E242D) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val rowBorder = if (isNight) Color(0xFF2E3947) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val titleColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        border = BorderStroke(0.8.dp, rowBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = iconTint.copy(alpha = 0.16f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(title, color = titleColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = subColor, fontSize = 10.5.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingAction?.invoke()
                Switch(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandNeonCyan,
                        uncheckedThumbColor = if (isNight) Color.LightGray else Color.White,
                        uncheckedTrackColor = if (isNight) Color(0xFF333F4E) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag(testTag)
                )
            }
        }
    }
}

@Composable
fun TrafficHeatmapLegendPill(
    metric: HeatmapMetric,
    highDemandZonesCount: Int,
    isItalian: Boolean = true,
    onCycleMetric: () -> Unit
) {
    val label = when (metric) {
        HeatmapMetric.TRAFFIC_DENSITY -> if (isItalian) "Traffico Zone Critiche" else "High-Demand Traffic"
        HeatmapMetric.SATURATION_DENSITY -> if (isItalian) "Saturazione Parcheggi" else "Parking Saturation"
        HeatmapMetric.AVAILABILITY_DENSITY,
        HeatmapMetric.VACANCY_AVAILABILITY -> if (isItalian) "Disponibilità Stalli" else "Spot Availability"
    }
    val modeShort = when (metric) {
        HeatmapMetric.TRAFFIC_DENSITY -> if (isItalian) "Traffico" else "Traffic"
        HeatmapMetric.SATURATION_DENSITY -> if (isItalian) "Saturi" else "Full"
        HeatmapMetric.AVAILABILITY_DENSITY,
        HeatmapMetric.VACANCY_AVAILABILITY -> if (isItalian) "Liberi" else "Free"
    }
    val accent = when (metric) {
        HeatmapMetric.TRAFFIC_DENSITY -> Color(0xFFFF6D00)
        HeatmapMetric.SATURATION_DENSITY -> AvailRed
        HeatmapMetric.AVAILABILITY_DENSITY,
        HeatmapMetric.VACANCY_AVAILABILITY -> AvailGreen
    }

    val isNight = LocalNightModeActive.current
    val pillBg = if (isNight) Color(0xFF0E1624).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val pillTitleColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val pillSubColor = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = pillBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("traffic_heatmap_legend_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (metric == HeatmapMetric.TRAFFIC_DENSITY) Icons.Default.Traffic else Icons.Default.Whatshot,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$label • $highDemandZonesCount ${if (isItalian) "zone" else "zones"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (metric == HeatmapMetric.AVAILABILITY_DENSITY) {
                                if (isItalian) "Critico" else "Low"
                            } else {
                                if (isItalian) "Fluido" else "Low"
                            },
                            fontSize = 9.sp,
                            color = pillSubColor
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = if (metric == HeatmapMetric.AVAILABILITY_DENSITY) {
                                            listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF00E676))
                                        } else {
                                            listOf(Color(0xFF00E676), Color(0xFFFFC107), Color(0xFFFF6D00), Color(0xFFB71C1C))
                                        }
                                    ),
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                        Text(
                            text = if (metric == HeatmapMetric.AVAILABILITY_DENSITY) {
                                if (isItalian) "Libero" else "Open"
                            } else {
                                if (isItalian) "Intenso" else "Heavy"
                            },
                            fontSize = 9.sp,
                            color = pillSubColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = if (isNight) 0.2f else 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                onClick = onCycleMetric,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_cycle_heatmap_metric")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = modeShort,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillTitleColor
                    )
                }
            }
        }
    }
}

@Composable
fun TerminiLiveCongestionOverlayPill(
    overlayState: TerminiEsquilinoTrafficOverlayState,
    isNavigating: Boolean,
    onRefreshNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val pillBg = if (isNight) Color(0xFF0E1726).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
    val pillTitleColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val pillSubColor = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val pillCyan = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val tierColor = Color(overlayState.overallTier.strokeArgb)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pillBg,
        border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.8f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("termini_live_congestion_overlay_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = tierColor.copy(alpha = 0.22f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Traffic,
                            contentDescription = "Traffico Termini-Esquilino Live",
                            tint = tierColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${overlayState.areaTitle} ${overlayState.overallCongestionPercent}%",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = pillTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = tierColor.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "${overlayState.overallTier.labelIt} • LIVE #${overlayState.updateSequence}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = tierColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    val detailSub = if (isNavigating && overlayState.activeNavigationCorridorName != null) {
                        "In percorso su: ${overlayState.activeNavigationCorridorName}"
                    } else {
                        "Picco: ${overlayState.hotspotLabel}"
                    }
                    Text(
                        text = detailSub,
                        fontSize = 10.sp,
                        color = pillSubColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onRefreshNow,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_refresh_termini_congestion")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Aggiorna traffico Termini-Esquilino",
                    tint = pillCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Compact Material 3 Real-Time Parking Availability Dashboard Card for the main map.
 * Displays aggregate live free spot counts, average occupancy progress bar, and 3-tier zone
 * breakdown with high-contrast Light/Dark tokens from [NightParkingMapTheme.palette].
 */
@Composable
fun M3LiveAvailabilityDashboardCard(
    microAreas: List<MicroArea>,
    activeSignals: List<DepartureSignal>,
    crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
    animationClockMs: Long = System.currentTimeMillis(),
    isCompact: Boolean = false,
    onActionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val palette = remember(isNight) { NightParkingMapTheme.palette(isNight) }

    var highCount = 0
    var mediumCount = 0
    var lowCount = 0
    var totalEffectivePct = 0
    var totalFreeSpots = 0

    microAreas.forEach { area ->
        val crowd = crowdSourcedReports[area.id]
        val isCrowdFull = crowd?.status == ParkingOccupancyStatus.FULL
        val effectivePct = com.example.util.SpotAvailabilityAnimationHelper.computeEffectiveAvailabilityPercent(
            area = area,
            activeSignals = activeSignals,
            crowdSourcedReports = crowdSourcedReports,
            nowMs = animationClockMs
        )
        totalEffectivePct += effectivePct
        val spotsEstimate = if (isCrowdFull) {
            0
        } else {
            val baseSpots = ((effectivePct / 100.0) * 14.0).toInt().coerceAtLeast(if (effectivePct > 10) 1 else 0)
            val liveSignals = activeSignals.count { it.microAreaId == area.id }
            baseSpots + liveSignals
        }
        totalFreeSpots += spotsEstimate

        when {
            isCrowdFull || effectivePct < 30 -> lowCount++
            effectivePct < 60 -> mediumCount++
            else -> highCount++
        }
    }

    val areaCount = microAreas.size.coerceAtLeast(1)
    val avgAvailabilityPct = (totalEffectivePct / areaCount).coerceIn(0, 100)
    val progressFraction = (avgAvailabilityPct / 100f).coerceIn(0.03f, 1f)
    val statusAccent = when {
        avgAvailabilityPct >= 60 -> palette.availHighStroke
        avgAvailabilityPct >= 30 -> palette.availMediumStroke
        else -> palette.availLowStroke
    }
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val titleColor = MaterialTheme.colorScheme.onSurface
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    ElevatedCard(
        onClick = onActionClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = surfaceBg),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .widthIn(max = if (isCompact) 224.dp else 256.dp)
            .defaultMinSize(minHeight = 48.dp)
            .testTag("m3_live_availability_dashboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(statusAccent, CircleShape)
                    )
                    Text(
                        text = "$totalFreeSpots posti live",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("m3_dashboard_free_spots_label")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusAccent.copy(alpha = 0.16f),
                    border = BorderStroke(0.9.dp, statusAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "$avgAvailabilityPct% liberi",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = statusAccent,
                trackColor = trackColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m3_dashboard_zones_summary"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$highCount libere • $mediumCount medie • $lowCount sature",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

