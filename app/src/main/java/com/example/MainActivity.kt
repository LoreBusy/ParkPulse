package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.ui.theme.DarkSurfaceVariant
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.setValue
import com.example.data.model.MapRendererType
import com.example.data.model.NavigationTravelMode
import com.example.data.model.ViewMode
import com.example.ui.components.CitySelectorBottomSheet
import com.example.ui.components.AccountPrivacyDialog
import com.example.ui.screens.LoginScreen
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Public
import com.example.ui.components.AdvancedFilterSheet
import com.example.ui.components.CircularRadarDensityView
import com.example.ui.components.DepartureSignalBottomSheet
import com.example.ui.components.FeedbackDialog
import com.example.ui.components.FilterChipsRow
import com.example.ui.components.GeminiParkingMlTrendsSheet
import com.example.ui.components.GeminiZtlCopilotSheet
import com.example.ui.components.GoogleMapsParkingView
import com.example.ui.components.MicroAreaMapCanvas
import com.example.ui.components.MyActivityDashboard
import com.example.ui.components.NeighborhoodRadarView
import com.example.ui.components.RechartsDensityRadarView
import com.example.ui.components.RegisterParkedStayBottomSheet
import com.example.ui.components.StreetAvailabilityListView
import com.example.ui.components.VehiclePermitDialog
import com.example.ui.components.ZtlUnauthorizedRouteWarningDialog
import com.example.ui.components.ZtlVisibilityBottomSheet
import com.example.ui.components.SettingsDialog
import com.example.ui.components.CommunityLeaderboardSheet
import com.example.ui.components.PlacesAutocompleteSearchBar
import com.example.ui.components.GoogleMapsStylePatchPanel
import com.example.ui.components.AiCameraVisionDetailSheet
import com.example.ui.components.CommunityContributorBadgeDialog
import com.example.ui.components.D3TimeSeriesAvailabilityGraph
import com.example.ui.components.PriceEstimatorSheet
import com.example.ui.components.SavedCarBottomSheet
import com.example.ui.components.ZtlHazardReportDialog
import com.example.ui.components.ParkingHazardSubmissionDialog
import com.example.ui.components.WeatherAlertBanner
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.SavedFavoritesScreen
import com.example.ui.screens.UserProfileReportScreen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.ui.res.painterResource
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.BrandCoralAccent
import com.example.data.model.ThemeMode
import com.example.data.model.ParkingTypeCategory
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Leaderboard
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.isNightTimeHours
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.theme.calculateResponsiveStyle
import com.example.ui.theme.LocalResponsiveStyle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.ParkingTypeFilter
import com.example.ui.viewmodel.ParkingViewModel
import com.example.ui.viewmodel.SelectedDestinationInfo
import com.example.util.ParkingNotificationService
import com.example.util.ZtlGpsLocationMonitorService
import com.example.util.ZtlStatusHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val latestIncomingIntentState = mutableStateOf<android.content.Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        latestIncomingIntentState.value = intent
        com.example.util.configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: ParkingViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isNightTime = isNightTimeHours()
            val isDark = resolveIsDarkTheme(
                themeMode = state.userSettings.themeMode,
                isSystemInDarkTheme = isSystemInDarkTheme(),
                isNightHours = isNightTime
            )
            MyApplicationTheme(
                darkTheme = isDark,
                themeMode = state.userSettings.themeMode,
                dynamicColor = false
            ) {
                ParkingAppScreen(
                    viewModel = viewModel,
                    incomingIntent = latestIncomingIntentState.value
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIncomingIntentState.value = intent
    }
}

@SuppressLint("MissingPermission")
private fun fetchDeviceLocation(context: Context, onLocationResult: (LatLng) -> Unit) {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    if (fineGranted || coarseGranted) {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        // 1. Precise immediate GPS acquisition with PRIORITY_HIGH_ACCURACY
        try {
            fusedClient.getCurrentLocation(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { curLoc ->
                if (curLoc != null) {
                    onLocationResult(LatLng(curLoc.latitude, curLoc.longitude))
                }
            }
        } catch (e: Exception) {}

        // 2. Immediate cached position check for instant response
        fusedClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                onLocationResult(LatLng(location.latitude, location.longitude))
            }
        }

        // 3. Direct hardware GPS provider fallback
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            val gpsLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            val netLoc = locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
            val best = gpsLoc ?: netLoc
            if (best != null) {
                onLocationResult(LatLng(best.latitude, best.longitude))
            }
        } catch (e: Exception) {}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkingAppScreen(
    viewModel: ParkingViewModel = viewModel(),
    incomingIntent: android.content.Intent? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showReportOptionsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(incomingIntent) {
        if (incomingIntent != null) {
            viewModel.handleLaunchIntent(incomingIntent)
        }
    }

    // Intercept hardware Back button when in Active Navigation or on sub-views
    BackHandler(enabled = state.activeNavigation != null || state.viewMode != ViewMode.MAP) {
        if (state.activeNavigation != null) {
            viewModel.stopNavigation()
        } else if (state.viewMode != ViewMode.MAP) {
            viewModel.setViewMode(ViewMode.MAP)
        }
    }

    // Android Notification Permission Launcher (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* User handled notification permission */ }

    // Android Location Permission Launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        val granted = fineGranted || coarseGranted
        viewModel.updateLocationPermission(granted)
        if (granted) {
            ZtlGpsLocationMonitorService.startMonitoring(context)
            fetchDeviceLocation(context) { latLng ->
                viewModel.updateLocationPermission(true, latLng, context)
            }
        } else {
            ZtlGpsLocationMonitorService.stopMonitoring(context)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Initial checks on launch
    LaunchedEffect(Unit) {
        viewModel.initDatabase(context)
        ParkingNotificationService.createAllNotificationChannels(context)
        com.example.util.ZtlNotificationHelper.createNotificationChannel(context)
        viewModel.handleLaunchIntent((context as? ComponentActivity)?.intent)

        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            ZtlGpsLocationMonitorService.startMonitoring(context)
            fetchDeviceLocation(context) { latLng ->
                viewModel.updateLocationPermission(true, latLng, context)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.refreshWeatherForCurrentLocation(context, forceRefresh = false)
            // Prompt for location first; notification permission follows in launcher callback
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Sync vehicle permit, emission class, and fuel state with ZTL GPS Background Monitor
    LaunchedEffect(state.userProfile) {
        ZtlGpsLocationMonitorService.currentVehiclePermit = state.userProfile.vehiclePermit
        ZtlGpsLocationMonitorService.currentPermitActive = state.userProfile.isPermitActive
        ZtlGpsLocationMonitorService.currentEmissionClass = state.userProfile.vehicleEmissionClass
        ZtlGpsLocationMonitorService.currentFuelType = state.userProfile.vehicleFuelType
    }

    // Register active GPS location callback with FusedLocationProviderClient and ZtlGpsLocationMonitorService
    DisposableEffect(context, state.hasLocationPermission) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        var liveLocationCallback: com.google.android.gms.location.LocationCallback? = null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
        var gpsLocationListener: android.location.LocationListener? = null

        if (fineGranted || coarseGranted) {
            // Immediate high-accuracy GPS fix acquisition
            fetchDeviceLocation(context) { latLng ->
                viewModel.setUserLocation(latLng, context)
            }

            try {
                val locReq = com.google.android.gms.location.LocationRequest.Builder(
                    com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                    1000L
                ).setMinUpdateDistanceMeters(1f).build()

                val cb = object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                        val loc = result.lastLocation ?: return
                        val latLng = LatLng(loc.latitude, loc.longitude)
                        val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).toInt() else viewModel.currentUiState.currentSpeedKmh
                        val bearing = if (loc.hasBearing()) loc.bearing else null
                        val acc = if (loc.hasAccuracy()) loc.accuracy else null
                        viewModel.updateRealTimeNavigationGps(
                            latLng = latLng,
                            speedKmh = speedKmh,
                            bearingDegrees = bearing,
                            accuracyMeters = acc,
                            context = context
                        )
                    }
                }
                liveLocationCallback = cb
                fusedClient.requestLocationUpdates(locReq, cb, android.os.Looper.getMainLooper())
            } catch (e: SecurityException) {}

            try {
                val listener = android.location.LocationListener { loc ->
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    val speedKmh = if (loc.hasSpeed()) (loc.speed * 3.6f).toInt() else viewModel.currentUiState.currentSpeedKmh
                    val bearing = if (loc.hasBearing()) loc.bearing else null
                    val acc = if (loc.hasAccuracy()) loc.accuracy else null
                    viewModel.updateRealTimeNavigationGps(
                        latLng = latLng,
                        speedKmh = speedKmh,
                        bearingDegrees = bearing,
                        accuracyMeters = acc,
                        context = context
                    )
                }
                gpsLocationListener = listener
                locationManager?.requestLocationUpdates(
                    android.location.LocationManager.GPS_PROVIDER,
                    1200L,
                    1f,
                    listener,
                    android.os.Looper.getMainLooper()
                )
            } catch (e: SecurityException) {} catch (e: Exception) {}
        }

        ZtlGpsLocationMonitorService.locationUpdateListener = { loc, _ ->
            viewModel.updateLocationPermission(true, loc, context)
        }
        onDispose {
            liveLocationCallback?.let { fusedClient.removeLocationUpdates(it) }
            gpsLocationListener?.let { locationManager?.removeUpdates(it) }
            ZtlGpsLocationMonitorService.locationUpdateListener = null
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Initialize Firestore sync manager
    LaunchedEffect(state.currentUser) {
        try {
            val syncManager = com.example.data.firestore.FirestoreSyncManager(context)
            viewModel.initFirestoreSync(syncManager)
        } catch (e: Exception) {}
    }

    // Auth Gate: Mandatory Authentication Gate (No Guest mode allowed for anti-abuse & audit tracking)
    if (state.currentUser == null || state.showLoginScreen) {
        LoginScreen(
            authService = viewModel.authService,
            currentLanguage = state.languagePreference,
            onLanguageChange = { viewModel.setLanguagePreference(it) },
            onLoginSuccess = { viewModel.onUserSignedIn(it) }
        )
        return
    }

    // Onboarding Gate: guide new users through core features
    if (!state.userSettings.hasCompletedOnboarding) {
        OnboardingWizardScreen(
            onFinish = { viewModel.completeOnboarding() }
        )
        return
    }

    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val responsiveStyle = remember(maxWidth, maxHeight, density, fontScale) {
            calculateResponsiveStyle(maxWidth, maxHeight, density, fontScale)
        }
        val isTabletOrFoldable = responsiveStyle.isTabletOrFoldable
        val isCompactPhone = responsiveStyle.isCompactMobile

        CompositionLocalProvider(LocalResponsiveStyle provides responsiveStyle) {
            Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (state.activeNavigation == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    // Top Unified Header Bar displayed across all screens
                    Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isTopBarDark = LocalNightModeActive.current
                    val liveAccent = if (isTopBarDark) BrandNeonCyan else Color(0xFF0369A1)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, liveAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_app_logo),
                                contentDescription = "ParkPulse Brand Logo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ParkPulse",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = liveAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, liveAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "LIVE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = liveAccent,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isTopBarDark) Color(0xFF1E2633) else MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { viewModel.toggleCityPicker(true) },
                                modifier = Modifier.testTag("top_bar_city_selector_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "${state.selectedCity.name} (${state.selectedCity.country})",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isTopBarDark) RomanGold else MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Cambia Città",
                                        tint = if (isTopBarDark) RomanGold else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        var isTopMenuOpen by remember { mutableStateOf(false) }

                        if (isTabletOrFoldable) {
                            // Gamification Points Badge (Tablets & Foldables)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RomanGold.copy(alpha = 0.18f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, RomanGold.copy(alpha = 0.6f)),
                                onClick = { viewModel.setViewMode(ViewMode.ACTIVITY) },
                                modifier = Modifier.testTag("gamification_score_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Punti",
                                        tint = RomanGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${state.userProfile.points} pt",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RomanGold
                                    )
                                }
                            }

                            // Community Leaderboard (Tablets & Foldables)
                            IconButton(
                                onClick = { viewModel.toggleLeaderboardSheet(true) },
                                modifier = Modifier.size(48.dp).testTag("open_leaderboard_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Leaderboard,
                                    contentDescription = "Classifica Community",
                                    tint = RomanGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        val isBarDark = LocalNightModeActive.current
                        val menuTextColor = if (isBarDark) Color.White else MaterialTheme.colorScheme.onSurface
                        val menuContainerColor = if (isBarDark) Color(0xFF1E242E) else MaterialTheme.colorScheme.surface
                        val menuMutedIconColor = if (isBarDark) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

                        // Quick 1-Tap System-Wide Light/Dark Theme Toggle (Always Visible)
                        IconButton(
                            onClick = { viewModel.toggleThemeMode(isBarDark, context) },
                            modifier = Modifier.size(48.dp).testTag("top_bar_theme_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isBarDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isBarDark) "Passa a modalità chiara" else "Passa a modalità scura",
                                tint = if (isBarDark) RomanGold else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // "Dove ho parcheggiato?" Quick Access Button (Clean & accessible across all devices)
                        IconButton(
                            onClick = { viewModel.toggleSavedCarSheet(true) },
                            modifier = Modifier.size(48.dp).testTag("top_open_saved_car_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = "Dov'è la mia auto?",
                                tint = if (state.savedCarLocation != null) {
                                    if (isBarDark) BrandNeonCyan else Color(0xFF0284C7)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isTabletOrFoldable) {
                            // Gemini Copilot Chat (Tablets & Foldables)
                            IconButton(
                                onClick = { viewModel.toggleChatSheet(true) },
                                modifier = Modifier.size(48.dp).testTag("open_gemini_chat_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Gemini Copilot Chat",
                                    tint = if (isBarDark) RomanGold else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Settings Action Button (Tablets & Foldables)
                            IconButton(
                                onClick = { viewModel.toggleSettingsDialog(true) },
                                modifier = Modifier.size(48.dp).testTag("open_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Impostazioni",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Quick 1-Tap Favorites Recall Menu (Cloud Firestore + Live % + In-App Navigation)
                        var isFavoritesQuickMenuOpen by remember { mutableStateOf(false) }
                        val quickRecallFavorites = remember(state.savedMicroAreas, state.quickAccessFavorites) {
                            val orderedIds = state.quickAccessFavorites.map { it.area.id }
                            val sorted = state.savedMicroAreas.sortedBy { area ->
                                val idx = orderedIds.indexOf(area.id)
                                if (idx >= 0) idx else Int.MAX_VALUE
                            }
                            sorted.take(5)
                        }
                        Box {
                            val favAccent = if (state.savedMicroAreas.isNotEmpty()) {
                                if (isBarDark) RomanGold else MaterialTheme.colorScheme.secondary
                            } else {
                                menuMutedIconColor
                            }
                            IconButton(
                                onClick = { isFavoritesQuickMenuOpen = true },
                                modifier = Modifier.size(48.dp).testTag("btn_main_menu_favorites_recall")
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (state.savedMicroAreas.isNotEmpty()) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Richiama parcheggi preferiti",
                                        tint = favAccent,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (state.savedMicroAreas.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = TerracottaPrimary,
                                            modifier = Modifier.size(14.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = state.savedMicroAreas.size.coerceAtMost(9).toString(),
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = isFavoritesQuickMenuOpen,
                                onDismissRequest = { isFavoritesQuickMenuOpen = false },
                                containerColor = menuContainerColor,
                                modifier = Modifier.testTag("favorites_quick_recall_menu")
                            ) {
                                val accentGold = if (isBarDark) RomanGold else MaterialTheme.colorScheme.secondary
                                val accentCyan = if (isBarDark) BrandNeonCyan else Color(0xFF0284C7)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (state.currentUser != null) "Preferiti Cloud" else "Preferiti",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accentGold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accentCyan.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (state.userProfile.favoriteAvailabilityAlertsEnabled) {
                                                "FCM >${state.userProfile.favoriteAvailabilityAlertThreshold}%"
                                            } else {
                                                "FCM off"
                                            },
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                                if (quickRecallFavorites.isEmpty()) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = "Nessun parcheggio salvato",
                                                    color = menuTextColor,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Tocca ☆ su un parcheggio per salvarlo",
                                                    color = menuMutedIconColor,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.StarBorder,
                                                contentDescription = null,
                                                tint = menuMutedIconColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            isFavoritesQuickMenuOpen = false
                                            viewModel.setViewMode(ViewMode.SAVED)
                                        },
                                        modifier = Modifier.testTag("quick_recall_empty_btn")
                                    )
                                } else {
                                    quickRecallFavorites.forEach { fav ->
                                        val availColor = when {
                                            fav.baselineAvailability >= 50 -> if (isBarDark) AvailGreen else Color(0xFF15803D)
                                            fav.baselineAvailability >= 25 -> Color(0xFFF59E0B)
                                            else -> Color(0xFFEF4444)
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    Text(
                                                        text = fav.name,
                                                        color = menuTextColor,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${fav.streetName} • ${fav.baselineAvailability}% liberi • FCM >${state.userProfile.favoriteAvailabilityAlertThreshold}%",
                                                        color = availColor,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = availColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = {
                                                        isFavoritesQuickMenuOpen = false
                                                        viewModel.recallFavoriteAndNavigate(fav)
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("quick_recall_nav_${fav.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Navigation,
                                                        contentDescription = "Naviga a ${fav.name}",
                                                        tint = accentCyan,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                isFavoritesQuickMenuOpen = false
                                                viewModel.recallFavoriteOnMap(fav)
                                            },
                                            modifier = Modifier.testTag("quick_recall_item_${fav.id}")
                                        )
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Gestisci tutti (${state.savedMicroAreas.size})",
                                                color = accentCyan,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = null,
                                                tint = TerracottaPrimary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        },
                                        onClick = {
                                            isFavoritesQuickMenuOpen = false
                                            viewModel.setViewMode(ViewMode.SAVED)
                                        },
                                        modifier = Modifier.testTag("quick_recall_manage_all_btn")
                                    )
                                }
                            }
                        }

                        // Overflow Options Dropdown Menu (Accessible on all screens)
                        Box {
                            IconButton(
                                onClick = { isTopMenuOpen = true },
                                modifier = Modifier.size(48.dp).testTag("open_app_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Menu opzioni",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = isTopMenuOpen,
                                onDismissRequest = { isTopMenuOpen = false },
                                containerColor = menuContainerColor
                            ) {
                                val accentGold = if (isBarDark) RomanGold else MaterialTheme.colorScheme.secondary
                                val accentCyan = if (isBarDark) BrandNeonCyan else Color(0xFF0284C7)

                                Column(modifier = Modifier.testTag("menu_favorites_quick_recall_section")) {
                                    Text(
                                        text = if (state.currentUser != null) {
                                            "Preferiti Rapidi • Cloud Firestore"
                                        } else {
                                            "Preferiti Rapidi"
                                        },
                                        color = accentGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                    quickRecallFavorites.take(3).forEach { fav ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${fav.name} (${fav.baselineAvailability}%)",
                                                    color = menuTextColor,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = accentGold,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            },
                                            onClick = {
                                                isTopMenuOpen = false
                                                viewModel.recallFavoriteOnMap(fav)
                                            },
                                            modifier = Modifier.testTag("menu_recall_fav_${fav.id}")
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Apri Preferiti & FCM (${state.savedMicroAreas.size})",
                                                color = accentCyan,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Favorite,
                                                contentDescription = null,
                                                tint = TerracottaPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            isTopMenuOpen = false
                                            viewModel.setViewMode(ViewMode.SAVED)
                                        },
                                        modifier = Modifier.testTag("menu_open_saved_favorites_btn")
                                    )
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                DropdownMenuItem(
                                    text = { Text("ZTL Copilot & Varchi", color = menuTextColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null, tint = menuTextColor, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleZtlSheet(true)
                                    },
                                    modifier = Modifier.testTag("open_copilot_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Assistente AI Parcheggi", color = accentGold, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accentGold, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleChatSheet(true)
                                    },
                                    modifier = Modifier.testTag("menu_gemini_chat_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Veicolo & Permesso ZTL", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = menuTextColor, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleVehiclePermitDialog(true)
                                    },
                                    modifier = Modifier.testTag("open_vehicle_permit_btn")
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                DropdownMenuItem(
                                    text = { Text("Calcolatore Tariffe & Sosta", color = accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.Calculate, contentDescription = null, tint = accentCyan, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.openPriceEstimator(state.selectedMicroArea)
                                    },
                                    modifier = Modifier.testTag("open_price_estimator_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Previsioni ML & Trend", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Timeline, contentDescription = null, tint = accentGold, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleMlTrendsSheet(true)
                                    },
                                    modifier = Modifier.testTag("open_ml_trends_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Radar Densità & Grafici", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Radar, contentDescription = null, tint = TerracottaPrimary, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.setViewMode(ViewMode.RADAR)
                                    },
                                    modifier = Modifier.testTag("menu_d3_timeseries_btn")
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                DropdownMenuItem(
                                    text = { Text("Città (${state.selectedCity.name})", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, tint = TerracottaPrimary, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleCityPicker(true)
                                    },
                                    modifier = Modifier.testTag("menu_select_city_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Classifica (${state.userProfile.points} pt)", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Leaderboard, contentDescription = null, tint = accentGold, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleLeaderboardSheet(true)
                                    },
                                    modifier = Modifier.testTag("menu_leaderboard_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text(if (state.currentUser != null) "Account (${state.currentUser?.displayName ?: "Google"})" else "Accedi con Google", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = accentGold, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.openLoginScreen()
                                    },
                                    modifier = Modifier.testTag("menu_login_btn")
                                )
                                DropdownMenuItem(
                                    text = { Text("Impostazioni & Privacy", color = menuTextColor, fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = menuMutedIconColor, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        isTopMenuOpen = false
                                        viewModel.toggleSettingsDialog(true)
                                    },
                                    modifier = Modifier.testTag("menu_settings_btn")
                                )
                            }
                        }
                    }
                }

                // Elevated Google Maps & Waze Style Patch Panel with Search, Filters, Profile, and Camera Vision
                if (state.viewMode == ViewMode.MAP || state.viewMode == ViewMode.LIST || state.viewMode == ViewMode.SAVED) {
                    GoogleMapsStylePatchPanel(
                        searchQuery = state.searchQuery,
                        onSearchQueryChange = {
                            viewModel.setSearchQuery(it)
                            viewModel.searchPlaces(it, context)
                        },
                        onSubmitSearch = { query ->
                            viewModel.searchAndSelectFirstPlace(query, context)
                        },
                        predictions = state.searchPredictions,
                        isSearching = state.isSearchingPlaces,
                        selectedCategory = state.selectedCategory,
                        onSelectCategory = { cat ->
                            viewModel.setParkingCategory(cat)
                        },
                        onSelectPrediction = { pred ->
                            viewModel.selectPlacePrediction(pred)
                        },
                        onUseCurrentLocation = {
                            viewModel.refreshUserGps(context) { loc ->
                                viewModel.searchParkingNearLocation(loc)
                            }
                        },
                        userProfile = state.userProfile,
                        selectedCityName = state.selectedCity.name,
                        onOpenCityPicker = { viewModel.toggleCityPicker(true) },
                        onOpenProfile = { viewModel.setViewMode(ViewMode.ACTIVITY) },
                        onOpenAiCameraSheet = { viewModel.toggleAiCameraDetailSheet(true) },
                        onOpenGeminiChat = { viewModel.toggleChatSheet(true) },
                        aiCameraScanResult = state.aiCameraScanResult,
                        isAiCameraScanning = state.isAiCameraScanning,
                        onOpenContributorBadges = { viewModel.toggleContributorBadgeDialog(true) },
                        isZtlMapFilterActive = state.isZtlMapFilterActive,
                        onToggleZtlMapFilter = { viewModel.toggleZtlMapFilter() },
                        ztlStatusResult = ZtlStatusHelper.checkUniversalZoneStatus(state.userLocation, state.ztlZones),
                        isFreeWhiteSelected = state.searchFilter.parkingType == ParkingTypeFilter.FREE_WHITE,
                        isMeteredBlueSelected = state.searchFilter.parkingType == ParkingTypeFilter.METERED_BLUE,
                        isSmartValueSortEnabled = state.isSmartValueSortEnabled,
                        onToggleFreeWhite = { viewModel.toggleFreeWhiteFilter() },
                        onToggleMeteredBlue = { viewModel.toggleMeteredBlueFilter() },
                        onToggleSmartValueSort = { viewModel.toggleSmartValueSort() },
                        selectedPoiCategory = state.selectedPoiCategory,
                        onSelectPoiCategory = { category -> viewModel.selectPoiCategoryAndLoad(category) },
                        partialSuggestions = state.partialQuerySuggestions,
                        onApplyPartialSuggestion = { suggestion ->
                            viewModel.applyPartialQuerySuggestion(suggestion, context)
                        },
                        favoriteAreas = state.savedMicroAreas,
                        onSelectFavoriteArea = { area ->
                            viewModel.recallFavoriteAndNavigate(area)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            }
        }
        },
        bottomBar = {
            if (state.activeNavigation == null && !isTabletOrFoldable) {
                val isDarkNav = LocalNightModeActive.current
                NavigationBar(
                    containerColor = if (isDarkNav) Color(0xFF0B111E) else MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_bottom_nav_bar")
                ) {
                    val navItems = listOf(
                        Triple(ViewMode.MAP, "Mappa", Icons.Default.Map),
                        Triple(ViewMode.LIST, "Elenco", Icons.AutoMirrored.Filled.FormatListBulleted),
                        Triple(ViewMode.SAVED, "Auto & Preferiti", Icons.Default.DirectionsCar),
                        Triple(ViewMode.ACTIVITY, "Profilo", Icons.Default.AccountCircle)
                    )

                    navItems.forEach { (mode, label, icon) ->
                        val isSelected = state.viewMode == mode
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { viewModel.setViewMode(mode) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = if (isDarkNav) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                                selectedTextColor = if (isDarkNav) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                                unselectedIconColor = if (isDarkNav) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = if (isDarkNav) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = if (isDarkNav) BrandNeonCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_item_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (state.activeNavigation == null && state.viewMode == ViewMode.LIST && state.selectedMicroArea == null) {
                ExtendedFloatingActionButton(
                    onClick = { showReportOptionsDialog = true },
                    containerColor = TerracottaPrimary,
                    contentColor = Color.White,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Segnala alla Community",
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "Segnala",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier.testTag("fab_report_community_btn")
                )
            }

            if (showReportOptionsDialog) {
                    val isDialogDark = com.example.ui.theme.LocalNightModeActive.current
                    val dialogBg = if (isDialogDark) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
                    val dialogTitleColor = if (isDialogDark) Color.White else MaterialTheme.colorScheme.onSurface
                    val dialogSubColor = if (isDialogDark) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                    val dialogAccentCyan = if (isDialogDark) BrandNeonCyan else Color(0xFF0284C7)
                    val dialogGreen = if (isDialogDark) com.example.ui.theme.AvailGreen else Color(0xFF047857)
                    AlertDialog(
                        onDismissRequest = { showReportOptionsDialog = false },
                        containerColor = dialogBg,
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = if (isDialogDark) RomanGold else MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Segnala alla Community",
                                    color = dialogTitleColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TerracottaPrimary.copy(alpha = if (isDialogDark) 0.2f else 0.12f),
                                    border = BorderStroke(1.dp, TerracottaPrimary),
                                    onClick = {
                                        showReportOptionsDialog = false
                                        viewModel.openDepartureModal()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("fab_report_departure")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocalParking,
                                            contentDescription = null,
                                            tint = TerracottaPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Sto liberando un posto",
                                                fontWeight = FontWeight.Bold,
                                                color = dialogTitleColor,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Aiuta altri automobilisti (+50 pt)",
                                                color = if (isDialogDark) RomanGold else Color(0xFFB45309),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = com.example.ui.theme.AvailGreen.copy(alpha = if (isDialogDark) 0.2f else 0.12f),
                                    border = BorderStroke(1.dp, com.example.ui.theme.AvailGreen),
                                    onClick = {
                                        showReportOptionsDialog = false
                                        viewModel.startFiveMinuteDepartureCountdown()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("fab_report_5min_departure_timer")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsCar,
                                            contentDescription = null,
                                            tint = dialogGreen,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Timer partenza 5 min",
                                                fontWeight = FontWeight.Bold,
                                                color = dialogTitleColor,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Avvisa chi cerca posto nelle vicinanze (+50 pt)",
                                                color = dialogGreen,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFD32F2F).copy(alpha = if (isDialogDark) 0.2f else 0.10f),
                                    border = BorderStroke(1.dp, Color(0xFFD32F2F)),
                                    onClick = {
                                        showReportOptionsDialog = false
                                        viewModel.toggleHazardSubmissionDialog(true)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("fab_report_parking_hazard")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = Color(0xFFD32F2F),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Segnala ostacolo o cantiere",
                                                fontWeight = FontWeight.Bold,
                                                color = dialogTitleColor,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Accesso bloccato, lavori in corso (+40 pt)",
                                                color = dialogSubColor,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0284C7).copy(alpha = if (isDialogDark) 0.22f else 0.10f),
                                    border = BorderStroke(1.dp, dialogAccentCyan),
                                    onClick = {
                                        showReportOptionsDialog = false
                                        viewModel.reportWazeOrRadarAlert(com.example.data.model.WazeRoadAlertType.SPEED_CAMERA_MOBILE)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("fab_report_radarbot_camera")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = null,
                                            tint = dialogAccentCyan,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "📸 Segnala Autovelox / Radarbot",
                                                fontWeight = FontWeight.Bold,
                                                color = dialogTitleColor,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Postazione fissa/mobile sulla mappa (+40 pt)",
                                                color = dialogAccentCyan,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showReportOptionsDialog = false }) {
                                Text("Chiudi", color = dialogSubColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.activeNavigation == null && isTabletOrFoldable) {
                val isDarkRail = LocalNightModeActive.current
                NavigationRail(
                    containerColor = if (isDarkRail) Color(0xFF0B111E) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("main_nav_rail")
                ) {
                    val railItems = listOf(
                        Triple(ViewMode.MAP, "Mappa", Icons.Default.Map),
                        Triple(ViewMode.LIST, "Elenco", Icons.AutoMirrored.Filled.FormatListBulleted),
                        Triple(ViewMode.SAVED, "Auto & Preferiti", Icons.Default.DirectionsCar),
                        Triple(ViewMode.ACTIVITY, "Profilo", Icons.Default.AccountCircle)
                    )
                    railItems.forEach { (mode, label, icon) ->
                        val isSelected = state.viewMode == mode
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { viewModel.setViewMode(mode) },
                            icon = {
                                Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(24.dp))
                            },
                            label = {
                                Text(text = label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = if (isDarkRail) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                                selectedTextColor = if (isDarkRail) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                                unselectedIconColor = if (isDarkRail) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = if (isDarkRail) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = if (isDarkRail) BrandNeonCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_item_${mode.name.lowercase()}")
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
            when (state.viewMode) {
                ViewMode.MAP -> {
                    // Render Google Maps SDK view or fallback to Tactical Vector Canvas based on user preference
                    if (state.mapRendererType == MapRendererType.GOOGLE_MAPS) {
                        GoogleMapsParkingView(
                            microAreas = state.filteredMicroAreas,
                            activeSignals = state.activeSignals,
                            parkedStays = state.activeParkedStays,
                            selectedArea = state.selectedMicroArea,
                            selectedAreaTrafficEta = state.selectedAreaTrafficEta,
                            historicalAvailability = state.selectedAreaHistoricalAvailability,
                            selectedDestination = state.selectedDestination,
                            userLocation = state.userLocation,
                            hasLocationPermission = state.hasLocationPermission,
                            isZtlLayerVisible = state.isZtlLayerVisible,
                            ztlZones = state.ztlZones,
                            ztlLiveFeed = state.ztlLiveFeed,
                            onRefreshZtlPublicData = { viewModel.refreshZtlPublicData() },
                            selectedZtlZone = state.selectedZtlZone,
                            activeZtlWarning = state.activeZtlWarning,
                            activeNavigation = state.activeNavigation,
                            savedCarLocation = state.savedCarLocation,
                            isSpeedCameraLayerVisible = state.isSpeedCameraLayerVisible,
                            speedCameras = state.speedCameras,
                            activeSpeedCameraWarning = state.activeSpeedCameraWarning,
                            onDismissSpeedCameraWarning = { viewModel.dismissSpeedCameraAlert() },
                            onQuickFindParking = { viewModel.searchParkingForCurrentOrMapCenter() },
                            onOpenSavedCar = { viewModel.toggleSavedCarSheet(true) },
                            onSelectArea = { viewModel.selectMicroArea(it) },
                            onReportDeparture = { viewModel.openDepartureModal(it.id) },
                            onRegisterParkedStay = { viewModel.openRegisterStayModal(it) },
                            onSignalClick = { viewModel.openFeedbackDialog(it) },
                            onStartNavigation = { area ->
                                viewModel.startNavigation(
                                    destinationId = area.id,
                                    destinationName = area.name,
                                    destinationAddress = area.streetName,
                                    destinationLocation = LatLng(area.latitude, area.longitude),
                                    parkingProbability = area.baselineAvailability
                                )
                            },
                            onAdvanceNavStep = { viewModel.advanceNavigationStep() },
                            onToggleNavVoice = { viewModel.toggleNavigationVoice() },
                            onToggleNavAvoidZtl = { viewModel.toggleNavigationAvoidZtl() },
                            onDivertToSpot = { viewModel.divertNavigationToFreeSpot(it) },
                            onDismissNavSpotAlert = { viewModel.dismissNavigationSpotAlert() },
                            onStopNavigation = { viewModel.stopNavigation() },
                            onToggleZtlLayer = { viewModel.toggleZtlLayer() },
                            onOpenZtlVisibilitySheet = { viewModel.toggleZtlVisibilitySheet(true) },
                            currentParkingTypeFilter = state.searchFilter.parkingType,
                            onSelectParkingTypeFilter = { viewModel.setParkingTypeFilter(it) },
                            onSelectZtlZone = { viewModel.selectZtlZone(it) },
                            onDismissZtlWarning = { viewModel.dismissZtlWarning(context) },
                            onTriggerTestWarning = { viewModel.triggerTestZtlWarning(context) },
                            onCameraMoved = { loc ->
                                viewModel.checkZtlProximity(loc, context = null, isDeviceGps = false)
                                viewModel.checkCongestionProximity(loc, context)
                            },
                            onOpenMlTrends = { area ->
                                viewModel.toggleMlTrendsSheet(true, area)
                            },
                            onOpenPriceEstimator = { area ->
                                viewModel.openPriceEstimator(area)
                            },
                            isParkingNearMeOverlayVisible = state.showParkingNearMeOverlay,
                            onToggleParkingNearMeOverlay = { viewModel.toggleParkingNearMeOverlay(context) },
                            onOpenCommunityReport = { showReportOptionsDialog = true },
                            onOpenAiCameraScan = { viewModel.toggleAiCameraDetailSheet(true) },
                            aiCameraScanResult = state.aiCameraScanResult,
                            onRequestLocationPermission = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            onToggleMapEngine = { viewModel.toggleMapRenderer() },
                            selectedCityName = state.selectedCity.name,
                            selectedCityCenter = state.selectedCity.center,
                            languagePreference = state.languagePreference,
                            inspectedMapPoint = state.inspectedMapPoint,
                            onMapTapInspect = { latLng -> viewModel.inspectMapCoordinate(latLng, context) },
                            onDismissMapInspector = { viewModel.dismissMapInspector() },
                            onNavigateToCoordinate = { latLng, label ->
                                viewModel.dismissMapInspector()
                                viewModel.startNavigation(
                                    destinationId = "map_pin_${latLng.latitude.toInt()}_${latLng.longitude.toInt()}",
                                    destinationName = label,
                                    destinationAddress = label,
                                    destinationLocation = latLng
                                )
                            },
                            onSaveInspectedFavorite = { point ->
                                viewModel.saveFavoriteAddress(
                                    name = point.localityName.ifBlank { "Pin salvato" },
                                    streetName = point.addressLabel,
                                    latitude = point.latitude,
                                    longitude = point.longitude
                                )
                                viewModel.dismissMapInspector()
                            },
                            onReportLiveSpeedCamera = { latLng, roadName ->
                                viewModel.reportLiveSpeedCameraAt(latLng = latLng, roadName = roadName)
                                viewModel.dismissMapInspector()
                            },
                            onFindBestSpot = { viewModel.findBestSpotNow() },
                            onQuickReportHazard = { type -> viewModel.reportQuickWazeHazard(type, context) },
                            radarSubBlocks = state.radarSubBlocks,
                            activeTrafficIncidents = state.activeTrafficIncidents,
                            weatherAlert = state.activeWeatherAlert,
                            onSelectEcoParking = { ecoArea -> viewModel.selectEcoParkingAndNavigate(ecoArea) },
                            lowCarbonPlans = state.lowCarbonPlans,
                            activeLowCarbonPlan = state.activeLowCarbonPlan,
                            showLowCarbonPlannerCard = state.showLowCarbonPlanner,
                            onSelectLowCarbonPlan = { plan -> viewModel.selectLowCarbonPlan(plan) },
                            onActivateLowCarbonPlan = { plan -> viewModel.activateLowCarbonPlanAndEarnEco(plan) },
                            onNavigateLowCarbonTarget = { plan -> viewModel.navigateToLowCarbonTarget(plan) },
                            onPlanLowCarbonRouteForArea = { area ->
                                viewModel.planLowCarbonRouteTo(LatLng(area.latitude, area.longitude), area.name)
                            },
                            onDismissLowCarbonPlan = { viewModel.dismissLowCarbonRoutePlan() },
                            onToggleGlobalTheme = { night ->
                                viewModel.setThemeMode(if (night) ThemeMode.DARK else ThemeMode.LIGHT, context)
                            },
                            quickAccessFavorites = state.quickAccessFavorites,
                            onQuickAccessFavoriteClick = { fav ->
                                viewModel.recordFavoriteUsage(fav.area.id)
                                viewModel.selectMicroArea(fav.area)
                            },
                            selectedAreaMultiModalRoutes = state.selectedAreaMultiModalRoutes,
                            selectedAreaTravelMode = state.selectedAreaTravelMode,
                            onSelectAreaTravelMode = { mode ->
                                viewModel.selectAreaTravelMode(mode)
                            },
                            onStartAreaNavigationWithMode = { area, mode ->
                                viewModel.recordFavoriteUsage(area.id)
                                viewModel.startNavigationToArea(area, mode)
                            },
                            onUpdateOccupancyStatus = { area, status ->
                                viewModel.updateParkingOccupancyStatus(area.id, status, context)
                            },
                            isTerminiTrafficOverlayEnabled = state.isTerminiTrafficOverlayEnabled,
                            onToggleTerminiTrafficOverlay = { enabled ->
                                viewModel.toggleTerminiTrafficOverlay(enabled)
                            },
                            terminiTrafficOverlay = state.terminiTrafficOverlay,
                            onRefreshTerminiTrafficOverlay = {
                                viewModel.refreshTerminiTrafficOverlay(incrementSequence = true)
                            },
                            nearbyGarages = state.nearbyGarages,
                            isLoadingNearbyGarages = state.isLoadingNearbyGarages,
                            showGarageComparisonOverlay = state.showGarageComparisonOverlay,
                            garageRateSortOption = state.garageRateSortOption,
                            selectedCompareGarageIds = state.selectedCompareGarageIds,
                            onToggleGarageComparisonOverlay = { viewModel.toggleGarageComparisonOverlay() },
                            onRefreshGarageRates = { viewModel.fetchNearbyGarageRates(forceRefresh = true) },
                            onChangeGarageSort = { opt -> viewModel.setGarageRateSortOption(opt) },
                            onToggleGarageCompare = { gid -> viewModel.toggleGarageCompareSelection(gid) },
                            onNavigateToGarage = { garage ->
                                viewModel.startNavigation(
                                    destinationId = garage.id,
                                    destinationName = garage.name,
                                    destinationAddress = garage.address,
                                    destinationLocation = LatLng(garage.latitude, garage.longitude),
                                    parkingProbability = 88
                                )
                            },
                            onShareArea = { area ->
                                viewModel.shareParkingSpot(area, context)
                            },
                            publicPois = state.publicPois,
                            selectedPoiCategory = state.selectedPoiCategory,
                            selectedPublicPoi = state.selectedPublicPoi,
                            onSelectPublicPoi = { poi -> viewModel.selectPublicPoi(poi) },
                            onNavigateToPublicPoi = { poi -> viewModel.navigateToPublicPoi(poi) },
                            onFindParkingNearPoi = { poi -> viewModel.findParkingNearPublicPoi(poi) },
                            wazeRoadAlerts = state.wazeRoadAlerts,
                            activeWazeAlertWarning = state.activeWazeAlertWarning,
                            onConfirmWazeAlert = { id -> viewModel.confirmWazeAlert(id) },
                            onDismissWazeAlert = { id -> viewModel.dismissWazeAlertNotPresent(id) },
                            onReportWazeOrRadarAlert = { alertType -> viewModel.reportWazeOrRadarAlert(alertType) },
                            onConfirmRadar = { camId -> viewModel.confirmActiveRadarCamera(camId) },
                            onDismissRadar = { camId -> viewModel.dismissActiveRadarCamera(camId) },
                            onSetNavFollowCamera = { enabled -> viewModel.setNavFollowCamera(enabled) },
                            isPredictedOccupancyLayerVisible = state.isPredictedOccupancyLayerVisible,
                            predictedHorizonMinutes = state.predictedHorizonMinutes,
                            twoHourOccupancyForecasts = state.twoHourOccupancyForecasts,
                            onTogglePredictedOccupancyLayer = { enabled ->
                                viewModel.togglePredictedOccupancyLayer(enabled)
                            },
                            onOpenTwoHourForecastLayerForArea = { area ->
                                viewModel.openTwoHourForecastLayerForArea(area)
                            },
                            onChangePredictedHorizonMinutes = { mins ->
                                viewModel.setPredictedHorizonMinutes(mins)
                            },
                            onPlanArrivalFromTwoHourForecast = { area, offset ->
                                viewModel.planArrivalFromTwoHourForecast(area, offset)
                            },
                            crowdSourcedReports = state.crowdSourcedVacancyReports,
                            onReportLotFull = { area ->
                                viewModel.reportParkingLotFull(area, context)
                            },
                            locationCostComparisons = state.locationCostComparisons,
                            vehicleFuelType = state.userProfile.vehicleFuelType,
                            isRoundTripFuel = state.isRoundTripFuelCost,
                            nextHourAiWidgetForecast = state.nextHourAiWidgetForecast,
                            onRefreshNextHourAiWidget = { viewModel.refreshNextHourAiWidgetForecast() },
                            onSelectAreaById = { areaId -> viewModel.selectAreaById(areaId) }
                        )
                    } else {
                        MicroAreaMapCanvas(
                            microAreas = state.filteredMicroAreas,
                            activeSignals = state.activeSignals,
                            selectedArea = state.selectedMicroArea,
                            onSelectArea = { viewModel.selectMicroArea(it) },
                            onSignalClick = { viewModel.openFeedbackDialog(it) },
                            onReportDeparture = { viewModel.openDepartureModal(it.id) },
                            onRegisterParkedStay = { viewModel.openRegisterStayModal(it) },
                            onToggleMapEngine = { viewModel.toggleMapRenderer() },
                            cityName = state.selectedCity.name,
                            hasNearbyZtl = state.ztlZones.isNotEmpty(),
                            onShareArea = { area ->
                                viewModel.shareParkingSpot(area, context)
                            },
                            crowdSourcedReports = state.crowdSourcedVacancyReports,
                            onStartNavigation = { area ->
                                viewModel.startNavigation(
                                    destinationId = area.id,
                                    destinationName = area.name,
                                    destinationAddress = area.streetName,
                                    destinationLocation = LatLng(area.latitude, area.longitude),
                                    parkingProbability = area.baselineAvailability
                                )
                            }
                        )
                    }
                }

                ViewMode.LIST -> {
                    StreetAvailabilityListView(
                        microAreas = state.filteredMicroAreas,
                        favoriteIds = state.userProfile.favoriteAreaIds,
                        onSelectArea = { viewModel.selectMicroArea(it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onReportDeparture = { viewModel.openDepartureModal(it.id) },
                        onRegisterParkedStay = { viewModel.openRegisterStayModal(it) },
                        onStartNavigation = { area ->
                            viewModel.startNavigation(
                                destinationId = area.id,
                                destinationName = area.name,
                                destinationAddress = area.streetName,
                                destinationLocation = LatLng(area.latitude, area.longitude),
                                parkingProbability = area.baselineAvailability
                            )
                        },
                        onOpenMlTrends = { area ->
                            viewModel.toggleMlTrendsSheet(true, area)
                        },
                        cityName = state.selectedCity.name,
                        isSmartValueSortEnabled = state.isSmartValueSortEnabled,
                        onToggleSmartValueSort = { viewModel.toggleSmartValueSort() },
                        onFindBestSpot = { viewModel.findBestSpotNow() },
                        onShareArea = { area ->
                            viewModel.shareParkingSpot(area, context)
                        },
                        crowdSourcedReports = state.crowdSourcedVacancyReports,
                        onReportLotFull = { area ->
                            viewModel.reportParkingLotFull(area, context)
                        },
                        locationCostComparisons = state.locationCostComparisons
                    )
                }

                ViewMode.RADAR -> {
                    var radarDisplayMode by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                    val isRadarBarDark = com.example.ui.theme.LocalNightModeActive.current
                    val radarStripBg = if (isRadarBarDark) DarkSurface else MaterialTheme.colorScheme.surface
                    val radarInactiveChipBg = if (isRadarBarDark) Color(0xFF1E242E) else MaterialTheme.colorScheme.surfaceVariant
                    val radarInactiveText = if (isRadarBarDark) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(radarStripBg)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (radarDisplayMode == 0) TerracottaPrimary else radarInactiveChipBg,
                                onClick = { radarDisplayMode = 0 },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("radar_tab_recharts")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Radar,
                                        contentDescription = null,
                                        tint = if (radarDisplayMode == 0) Color.White else radarInactiveText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Densità Live",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (radarDisplayMode == 0) Color.White else radarInactiveText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (radarDisplayMode == 1) TerracottaPrimary else radarInactiveChipBg,
                                onClick = { radarDisplayMode = 1 },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("radar_tab_circular")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = if (radarDisplayMode == 1) Color.White else radarInactiveText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Radar Circolare",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (radarDisplayMode == 1) Color.White else radarInactiveText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (radarDisplayMode == 2) TerracottaPrimary else radarInactiveChipBg,
                                onClick = { radarDisplayMode = 2 },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("radar_tab_sectors")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = null,
                                        tint = if (radarDisplayMode == 2) Color.White else radarInactiveText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mappa Settori",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (radarDisplayMode == 2) Color.White else radarInactiveText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (radarDisplayMode == 3) TerracottaPrimary else radarInactiveChipBg,
                                onClick = { radarDisplayMode = 3 },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("radar_tab_d3_timeseries")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timeline,
                                        contentDescription = null,
                                        tint = if (radarDisplayMode == 3) Color.White else radarInactiveText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Trend +2h",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (radarDisplayMode == 3) Color.White else radarInactiveText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        when (radarDisplayMode) {
                            0 -> {
                                RechartsDensityRadarView(
                                    microAreas = state.filteredMicroAreas,
                                    activeSignals = state.activeSignals,
                                    onSelectArea = { viewModel.selectMicroArea(it) },
                                    onStartNavigation = { area ->
                                        viewModel.startNavigation(
                                            destinationId = area.id,
                                            destinationName = area.name,
                                            destinationAddress = area.streetName,
                                            destinationLocation = LatLng(area.latitude, area.longitude),
                                            parkingProbability = area.baselineAvailability
                                        )
                                    },
                                    onOpenMlTrends = { area ->
                                        viewModel.toggleMlTrendsSheet(true, area)
                                    },
                                    onOpenD3TimeSeries = { _ ->
                                        radarDisplayMode = 3
                                    },
                                    cityName = state.selectedCity.name,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            1 -> {
                                CircularRadarDensityView(
                                    userLocation = state.userLocation,
                                    microAreas = state.filteredMicroAreas,
                                    activeSignals = state.activeSignals,
                                    onSelectArea = { viewModel.selectMicroArea(it) },
                                    onStartNavigation = { area ->
                                        viewModel.startNavigation(
                                            destinationId = area.id,
                                            destinationName = area.name,
                                            destinationAddress = area.streetName,
                                            destinationLocation = LatLng(area.latitude, area.longitude),
                                            parkingProbability = area.baselineAvailability
                                        )
                                    },
                                    onOpenMlTrends = { area ->
                                        viewModel.toggleMlTrendsSheet(true, area)
                                    },
                                    cityName = state.selectedCity.name,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            2 -> {
                                NeighborhoodRadarView(
                                    sectors = state.sectors,
                                    radarSubBlocks = state.radarSubBlocks,
                                    selectedSubBlock = state.selectedSubBlock,
                                    onSelectSubBlock = { viewModel.selectSubBlock(it) },
                                    onSelectSector = { sector -> viewModel.selectSector(sector) },
                                    cityName = state.selectedCity.name,
                                    isOfflineMode = state.isOfflineMode,
                                    lastCacheSyncEpochMs = state.lastCacheSyncEpochMs,
                                    onToggleOfflineMode = { viewModel.toggleOfflineMode() },
                                    onStartNavigationToBlock = { block ->
                                        viewModel.startNavigation(
                                            destinationId = block.id,
                                            destinationName = block.name,
                                            destinationAddress = block.shortName,
                                            destinationLocation = LatLng(block.latitude, block.longitude),
                                            parkingProbability = (100 - block.congestionPercent).coerceIn(10, 95)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            3 -> {
                                D3TimeSeriesAvailabilityGraph(
                                    availableAreas = state.filteredMicroAreas,
                                    initialSelectedArea = state.selectedMicroArea,
                                    onStartNavigation = { area ->
                                        viewModel.startNavigation(
                                            destinationId = area.id,
                                            destinationName = area.name,
                                            destinationAddress = area.streetName,
                                            destinationLocation = LatLng(area.latitude, area.longitude),
                                            parkingProbability = area.baselineAvailability
                                        )
                                    },
                                    onOpenPriceEstimator = { area ->
                                        viewModel.openPriceEstimator(area)
                                    },
                                    cityName = state.selectedCity.name,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            else -> {
                                NeighborhoodRadarView(
                                    sectors = state.sectors,
                                    radarSubBlocks = state.radarSubBlocks,
                                    selectedSubBlock = state.selectedSubBlock,
                                    onSelectSubBlock = { viewModel.selectSubBlock(it) },
                                    onSelectSector = { sector -> viewModel.selectSector(sector) },
                                    cityName = state.selectedCity.name,
                                    isOfflineMode = state.isOfflineMode,
                                    lastCacheSyncEpochMs = state.lastCacheSyncEpochMs,
                                    onToggleOfflineMode = { viewModel.toggleOfflineMode() },
                                    onStartNavigationToBlock = { block ->
                                        viewModel.startNavigation(
                                            destinationId = block.id,
                                            destinationName = block.name,
                                            destinationAddress = block.shortName,
                                            destinationLocation = LatLng(block.latitude, block.longitude),
                                            parkingProbability = (100 - block.congestionPercent).coerceIn(10, 95)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                ViewMode.SAVED -> {
                    SavedFavoritesScreen(
                        savedAreas = state.savedMicroAreas,
                        userSettings = state.userSettings,
                        isCloudSynced = state.currentUser != null,
                        onSelectArea = { viewModel.selectMicroArea(it) },
                        onToggleFavorite = { areaId -> viewModel.toggleFavorite(areaId) },
                        onStartNavigation = { area ->
                            viewModel.startNavigation(
                                destinationId = area.id,
                                destinationName = area.name,
                                destinationAddress = area.streetName,
                                destinationLocation = LatLng(area.latitude, area.longitude),
                                parkingProbability = area.baselineAvailability
                            )
                        },
                        onExploreMap = { viewModel.setViewMode(ViewMode.MAP) },
                        onSaveCustomAddress = { name, street, lat, lng ->
                            viewModel.saveFavoriteAddress(name, street, lat, lng)
                        },
                        savedCarLocation = state.savedCarLocation,
                        onOpenSavedCar = { viewModel.toggleSavedCarSheet(true) },
                        favoriteAlertThreshold = state.userProfile.favoriteAvailabilityAlertThreshold,
                        favoriteAlertsEnabled = state.userProfile.favoriteAvailabilityAlertsEnabled,
                        onSetFavoriteAlertThreshold = { viewModel.setFavoriteAvailabilityThreshold(it) },
                        onToggleFavoriteAlerts = { viewModel.toggleFavoriteAvailabilityAlerts(it) },
                        onTestFavoriteAlert = { viewModel.testFavoriteAvailabilityAlert(context) },
                        monitoredSpotAlertsEnabled = state.userProfile.monitoredSpotReleaseAlertsEnabled,
                        mutedMonitoredAreaIds = state.userProfile.mutedMonitoredAreaIds,
                        onToggleMonitoredSpotAlerts = { viewModel.toggleMonitoredSpotReleaseAlerts(it) },
                        onToggleAreaSpotMonitoring = { areaId -> viewModel.toggleAreaSpotReleaseMonitoring(areaId) },
                        onSimulateMonitoredSpotFreed = { areaId -> viewModel.simulateMonitoredSpotFreed(areaId, context) },
                        surroundingDecongestionAlertsEnabled = state.userProfile.surroundingDecongestionAlertsEnabled,
                        onToggleSurroundingDecongestionAlerts = { viewModel.toggleSurroundingDecongestionAlerts(it) },
                        onSimulateSurroundingZoneDecongestion = { areaId -> viewModel.simulateSurroundingZoneDecongestion(areaId, context) },
                        widgetSnapshot = state.widgetSnapshot,
                        primaryWidgetFavoriteId = state.userProfile.primaryWidgetFavoriteAreaId,
                        onPinHomeWidget = { viewModel.pinHomeWidget(context) },
                        onRefreshHomeWidget = { viewModel.refreshHomeWidgetNow(context) },
                        onSetPrimaryWidgetFavorite = { areaId -> viewModel.setPrimaryWidgetFavorite(areaId) },
                        onOpenPriceEstimator = { area -> viewModel.openPriceEstimator(area) },
                        currentLocation = state.userLocation ?: state.selectedCity.center,
                        currentCityName = state.selectedCity.name,
                        quickAccessFavorites = state.quickAccessFavorites,
                        lowSpotsAlertsEnabled = state.userProfile.lowSpotsAlertsEnabled,
                        lowSpotsThreshold = state.userProfile.lowSpotsAlertThreshold,
                        mutedLowSpotsAreaIds = state.userProfile.mutedLowSpotsAreaIds,
                        onToggleLowSpotsAlerts = { enabled -> viewModel.toggleLowSpotsAlerts(enabled) },
                        onToggleAreaLowSpotsAlert = { areaId -> viewModel.toggleAreaLowSpotsAlert(areaId) },
                        onSimulateLowSpotsAlert = { areaId -> viewModel.simulateFavoriteLowSpotsAlert(areaId, context) },
                        onToggleFavoriteQuickPin = { areaId -> viewModel.toggleFavoriteQuickPin(areaId) },
                        onRecordFavoriteUsage = { areaId -> viewModel.recordFavoriteUsage(areaId) },
                        onStartNavigationWithMode = { area, mode ->
                            viewModel.recordFavoriteUsage(area.id)
                            viewModel.startNavigationToArea(area, mode)
                        },
                        onShareArea = { area ->
                            viewModel.shareParkingSpot(area, context)
                        }
                    )
                }

                ViewMode.ACTIVITY -> {
                    UserProfileReportScreen(
                        userProfile = state.userProfile,
                        currentUser = state.currentUser,
                        isGuestMode = state.isGuestMode,
                        savedCarLocation = state.savedCarLocation,
                        activities = state.userActivities,
                        userReports = state.userReports,
                        roadClosureFeed = state.roadClosureFeed,
                        isRefreshingRoadClosures = state.isRefreshingRoadClosures,
                        userSettings = state.userSettings,
                        selectedFilter = state.filterActivityType,
                        selectedReportCategory = state.selectedReportFilter,
                        onSelectFilter = { viewModel.setFilterActivityType(it) },
                        onSelectReportCategory = { viewModel.selectReportFilter(it) },
                        onRefreshUserReports = { viewModel.refreshUserReports() },
                        onCancelUserReport = { viewModel.cancelUserReport(it) },
                        onDeleteUserReport = { viewModel.deleteUserReport(it) },
                        onRefreshRoadClosures = { viewModel.refreshRoadClosuresAndEvents() },
                        onOpenZtlHazardDialog = { viewModel.toggleZtlHazardDialog(true) },
                        onOpenDepartureModal = { viewModel.openDepartureModal() },
                        onOpenRegisterStay = { viewModel.openRegisterStayModal(state.selectedMicroArea ?: state.microAreas.firstOrNull()) },
                        onOpenSavedCar = { viewModel.toggleSavedCarSheet(true) },
                        onOpenVehiclePermitDialog = { viewModel.toggleVehiclePermitDialog(true) },
                        onOpenSettings = { viewModel.toggleSettingsDialog(true) },
                        onOpenLeaderboard = { viewModel.toggleLeaderboardSheet(true) },
                        onLoginClick = { viewModel.openLoginScreen() },
                        onLogoutClick = { viewModel.signOut(context) },
                        onUpdateLanguage = { lang -> viewModel.setLanguagePreference(lang) },
                        onUpdateThemeMode = { mode -> viewModel.setThemeMode(mode, context) },
                        onToggleZtlAlerts = { enabled -> viewModel.updateUserSettings(state.userSettings.copy(notifyZtlBreach = enabled)) },
                        onToggleStreetCleaningAlerts = { enabled -> viewModel.updateUserSettings(state.userSettings.copy(notifyStreetCleaning = enabled)) },
                        onToggleSmartDepartureReminder = { enabled -> viewModel.updateUserSettings(state.userSettings.copy(notifyDepartureAlerts = enabled)) },
                        onNavigateToSpot = { act ->
                            viewModel.startNavigation(
                                destinationId = act.id,
                                destinationName = act.microAreaName,
                                destinationAddress = act.streetAddress,
                                destinationLocation = LatLng(act.latitude, act.longitude),
                                parkingProbability = 88
                            )
                        },
                        onNavigateToReport = { report ->
                            viewModel.startNavigation(
                                destinationId = report.reportId,
                                destinationName = report.title,
                                destinationAddress = report.streetAddress,
                                destinationLocation = LatLng(report.latitude, report.longitude),
                                parkingProbability = 90
                            )
                        },
                        onResetProfile = { viewModel.resetProfileToNew() },
                        onOpenContributorDialog = { viewModel.toggleContributorBadgeDialog(true) },
                        onToggleHaptic = { viewModel.toggleHapticFeedback(it) },
                        onTestHaptic = { viewModel.testMonitoredZoneHaptic(context) },
                        onToggleAdaptiveGpsBatterySaver = { enabled ->
                            viewModel.updateUserSettings(
                                state.userSettings.copy(adaptiveGpsBatterySaverEnabled = enabled),
                                context
                            )
                        },
                        cityName = state.selectedCity.name,
                        ecoSavingsSummary = viewModel.computeEcoSavingsSummary(),
                        leaderboardEntries = state.leaderboard,
                        onRecordEcoChoice = { choice -> viewModel.recordEcoMobilityChoice(choice) },
                        onUpdateQuickOccupancy = {
                            val targetId = state.selectedMicroArea?.id
                                ?: state.microAreas.firstOrNull()?.id
                                ?: "termini_giolitti"
                            viewModel.updateParkingOccupancyStatus(
                                targetId,
                                com.example.data.model.ParkingOccupancyStatus.FREE,
                                context
                            )
                        },
                        onHelpLocateSpot = {
                            val targetId = state.selectedMicroArea?.id
                                ?: state.microAreas.firstOrNull()?.id
                            viewModel.rewardAccurateSpotHelp(targetId)
                        }
                    )
                }
            }

            if (state.activeNavigation == null) {
                // In-App Alert Banners (ZTL Warning, Emergency Traffic WorkManager, Congestion, Nearby Spot Found, Favorite Availability)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                // Real-Time WorkManager Emergency Traffic Congestion & Street Closure Alerts (show top most urgent cleanly)
                state.activeTrafficIncidents.take(1).forEach { incident ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFC62828)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFF5252)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workmanager_traffic_alert_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Emergenza Traffico WorkManager",
                                        tint = Color.Yellow,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = incident.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${incident.streetAffected} • Rallentamenti: +${incident.delayMinutes}m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Yellow
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.dismissTrafficIncident(incident.id) },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_traffic_incident_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Chiudi avviso",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = incident.description,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.95f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "👉 ${incident.suggestedAlternativeRoute}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RomanGold
                            )
                        }
                    }
                }

                // High-Priority In-App ZTL Warning Alert Banner (Mandatory Safety Banner)
                state.activeZtlWarning?.let { warning ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFB71C1C)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFF5252)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ztl_high_priority_banner_alert")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Allerta ZTL",
                                        tint = Color.Yellow,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        val headline = if (warning.isGateApproach && !warning.approachingGateName.isNullOrBlank()) {
                                            "⚠️ VARCO ZTL ATTIVO: ${warning.approachingGateName}"
                                        } else {
                                            "⚠️ ALLERTA ZTL: ${warning.zone.name}"
                                        }
                                        val subline = when {
                                            warning.isInside -> "SEI ALL'INTERNO DELL'AREA ZTL ATTIVA!"
                                            warning.isGateApproach && !warning.approachingGateName.isNullOrBlank() ->
                                                "${warning.zone.name} • A soli ${warning.distanceMeters}m dal varco attivo!"
                                            else -> "Ti trovi a soli ${warning.distanceMeters}m dal varco!"
                                        }
                                        Text(
                                            text = headline,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = subline,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Yellow
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.dismissZtlWarning(context) },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_ztl_banner_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Chiudi",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Orario attivo: ${warning.activeHours}. Sanzione da 83€ a 332€ per transito non autorizzato.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.95f)
                            )

                            val plateText = if (state.userProfile.licensePlate.isNotBlank()) {
                                "Veicolo: ${state.userProfile.licensePlate} (${state.userProfile.vehiclePermit.label})"
                            } else {
                                "Nessun veicolo registrato"
                            }
                            Text(
                                text = plateText,
                                fontSize = 10.sp,
                                color = RomanGold
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.dismissZtlWarning(context)
                                        viewModel.toggleVehiclePermitDialog(true)
                                    },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Verifica Permesso", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = { viewModel.dismissZtlWarning(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Ho Permesso / Chiudi", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // In-App Real-Time Congestion Proximity Banner
                state.activeCongestionAlertSubBlock?.let { block ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = TerracottaPrimary.copy(alpha = 0.95f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("in_app_congestion_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Allerta Congestione: ${block.shortName} (${block.congestionPercent}%)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Tempo attesa ~${block.estimatedSearchTimeMinutes} min. ${block.recommendation}",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = { viewModel.setViewMode(ViewMode.RADAR) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Radar", fontSize = 11.sp, color = RomanGold, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { viewModel.dismissCongestionAlert() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Chiudi",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // In-App Real-Time Spot Available Preference Banner
                state.activeSpotAvailableAlertSignal?.let { sig ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.AvailGreen.copy(alpha = 0.95f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("in_app_spot_available_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Posto Libero: ${sig.streetName}!",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Un automobilista sta liberando il posto (~${sig.remainingSeconds(System.currentTimeMillis()) / 60} min rimasti)",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.startNavigation(
                                            destinationId = sig.microAreaId,
                                            destinationName = sig.microAreaName,
                                            destinationAddress = sig.streetName,
                                            destinationLocation = LatLng(sig.latitude, sig.longitude),
                                            parkingProbability = 90
                                        )
                                        viewModel.dismissSpotAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Naviga", fontSize = 11.sp, color = com.example.ui.theme.AvailGreen, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { viewModel.dismissSpotAlert() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Chiudi",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // In-App Favorite Area Availability Surge Alert Banner
                state.activeFavoriteAvailabilityAlert?.let { alert ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D47A1)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, BrandNeonCyan),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorite_availability_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalParking,
                                    contentDescription = null,
                                    tint = BrandNeonCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Posti in Aumento: ${alert.areaName}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = com.example.ui.theme.AvailGreen.copy(alpha = 0.25f)
                                        ) {
                                            Text(
                                                text = "+${alert.currentAvailability}%",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = com.example.ui.theme.AvailGreen,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${alert.streetName} • ~${alert.availableSpots} posti liberi ora (${if (alert.isZtlActive) "Attenzione ZTL" else "Fuori ZTL"})",
                                        fontSize = 10.sp,
                                        color = Color.LightGray
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.startNavigation(
                                            destinationId = alert.areaId,
                                            destinationName = alert.areaName,
                                            destinationAddress = alert.streetName,
                                            destinationLocation = LatLng(alert.latitude, alert.longitude),
                                            parkingProbability = alert.currentAvailability
                                        )
                                        viewModel.dismissFavoriteAvailabilityAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNeonCyan),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("navigate_favorite_alert_btn")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissFavoriteAvailabilityAlert() },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_favorite_alert_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Real-Time Push Banner: Favorite Area Low Spots Remaining (< 5 spots)
                state.activeFavoriteLowSpotsAlert?.let { lowAlert ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3E1216)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFFF5252)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorite_low_spots_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Posti in esaurimento",
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Solo ${lowAlert.remainingSpots} posti rimasti: ${lowAlert.areaName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${lowAlert.streetName} • Soglia < ${lowAlert.threshold} posti (${if (lowAlert.isZtlActive) "ZTL Attiva" else "Accesso Libero"})",
                                        fontSize = 10.sp,
                                        color = Color(0xFFFFCDD2)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.recordFavoriteUsage(lowAlert.areaId)
                                        viewModel.startNavigation(
                                            destinationId = lowAlert.areaId,
                                            destinationName = lowAlert.areaName,
                                            destinationAddress = lowAlert.streetName,
                                            destinationLocation = LatLng(lowAlert.latitude, lowAlert.longitude),
                                            parkingProbability = 35
                                        )
                                        viewModel.dismissFavoriteLowSpotsAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp).testTag("navigate_low_spots_alert_btn")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissFavoriteLowSpotsAlert() },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_low_spots_alert_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi avviso posti in esaurimento",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Incoming Shared Parking Spot Deep Link Banner
                state.incomingSharedSpotAlert?.let { sharedSpot ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E233A)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, BrandNeonCyan),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shared_spot_deep_link_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Parcheggio condiviso via deep link",
                                    tint = BrandNeonCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Posto Condiviso: ${sharedSpot.name}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sharedSpot.streetName} • ${sharedSpot.availabilityPercent}% (~${sharedSpot.estimatedFreeSpots} posti) • ${sharedSpot.blueLineTariff}",
                                        fontSize = 10.sp,
                                        color = BrandNeonCyan,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.startNavigation(
                                            destinationId = sharedSpot.areaId,
                                            destinationName = sharedSpot.name,
                                            destinationAddress = sharedSpot.streetName,
                                            destinationLocation = LatLng(sharedSpot.latitude, sharedSpot.longitude),
                                            parkingProbability = sharedSpot.availabilityPercent
                                        )
                                        viewModel.dismissIncomingSharedSpotAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNeonCyan),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_navigate_shared_spot")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissIncomingSharedSpotAlert() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_dismiss_shared_spot")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi banner posto condiviso",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Real-Time GPS Alert Banner: Nearby Favorite Parking Area Became Available Again
                state.activeNearbyFavoriteReavailableAlert?.let { reavailAlert ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A2E25)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, com.example.ui.theme.AvailGreen),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nearby_favorite_reavailable_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Preferito vicino tornato disponibile",
                                    tint = com.example.ui.theme.AvailGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Preferito Libero a ${reavailAlert.distanceFromUserMeters}m: ${reavailAlert.areaName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${reavailAlert.streetName} • ${reavailAlert.currentAvailability}% (~${reavailAlert.availableSpots} posti ora)",
                                        fontSize = 10.sp,
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.recordFavoriteUsage(reavailAlert.areaId)
                                        viewModel.startNavigation(
                                            destinationId = reavailAlert.areaId,
                                            destinationName = reavailAlert.areaName,
                                            destinationAddress = reavailAlert.streetName,
                                            destinationLocation = LatLng(reavailAlert.latitude, reavailAlert.longitude),
                                            parkingProbability = reavailAlert.currentAvailability
                                        )
                                        viewModel.dismissNearbyFavoriteReavailableAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AvailGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp).testTag("navigate_nearby_reavailable_btn")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissNearbyFavoriteReavailableAlert() },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_nearby_reavailable_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi avviso preferito vicino disponibile",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // In-App Alert Banner when a Spot Auto Frees Up in a Monitored Saved Area
                state.activeMonitoredSpotFreedAlert?.let { spotAlert ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E2E22)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, com.example.ui.theme.AvailGreen),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monitored_spot_freed_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = "Posto Liberato",
                                    tint = com.example.ui.theme.AvailGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Posto Liberato: ${spotAlert.areaName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${spotAlert.streetName} • ${spotAlert.nearbyAvailableSpots} posti vicini (${if (spotAlert.isZtlActive) "ZTL Attiva" else "Accesso Libero"})",
                                        fontSize = 10.sp,
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.startNavigation(
                                            destinationId = spotAlert.areaId,
                                            destinationName = spotAlert.areaName,
                                            destinationAddress = spotAlert.streetName,
                                            destinationLocation = LatLng(spotAlert.latitude, spotAlert.longitude),
                                            parkingProbability = 85
                                        )
                                        viewModel.dismissMonitoredSpotFreedAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AvailGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp).testTag("navigate_monitored_spot_freed_btn")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissMonitoredSpotFreedAlert() },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_monitored_spot_freed_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi avviso posto liberato",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Real-Time Push Banner: Surrounding Zone Decongestion around a Saved Favorite (~850m)
                state.activeSurroundingDecongestionAlert?.let { decongAlert ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A2E3A)),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, BrandNeonCyan),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("surrounding_decongestion_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalParking,
                                    contentDescription = "Zona circostante meno congestionata",
                                    tint = BrandNeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Zona meno congestionata vicino a ${decongAlert.favoriteAreaName}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${decongAlert.surroundingFreeSpots} posti vicini • Congestione calata al ${decongAlert.surroundingCongestionPercent}% (da ${decongAlert.previousCongestionPercent}%)",
                                        fontSize = 10.sp,
                                        color = Color(0xFFA5F3FC)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        viewModel.startNavigation(
                                            destinationId = decongAlert.favoriteAreaId,
                                            destinationName = decongAlert.favoriteAreaName,
                                            destinationAddress = decongAlert.streetName,
                                            destinationLocation = LatLng(decongAlert.latitude, decongAlert.longitude),
                                            parkingProbability = (100 - decongAlert.surroundingCongestionPercent).coerceIn(25, 98)
                                        )
                                        viewModel.dismissSurroundingDecongestionAlert()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNeonCyan),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp).testTag("navigate_surrounding_decongestion_btn")
                                ) {
                                    Text(
                                        text = "Naviga",
                                        fontSize = 11.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissSurroundingDecongestionAlert() },
                                    modifier = Modifier.size(48.dp).testTag("dismiss_surrounding_decongestion_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi avviso zona scorrevole",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Real-Time Weather Alert Banner impacting Outdoor Street Parking (Open-Meteo REST API)
                if (!state.isWeatherBannerDismissed) {
                    state.activeWeatherAlert?.takeIf { it.hasActiveWarning }?.let { weatherAlert ->
                        WeatherAlertBanner(
                            alert = weatherAlert,
                            languagePreference = state.languagePreference,
                            onFilterCoveredGarages = { viewModel.filterGaragesForSevereWeather() },
                            onDismiss = { viewModel.dismissWeatherAlertBanner() }
                        )
                    }
                }

                // Top Persistent Active Parked Stay Banner (if user has marked where they parked)
                state.userProfile.activeStay?.let { stay ->
                    val remainingMins = stay.remainingMinutes(System.currentTimeMillis())
                    val sdf = SimpleDateFormat("HH:mm", Locale.ITALY)
                    val expectedStr = sdf.format(Date(stay.expectedDepartureEpochMs))

                    val isBannerDark = com.example.ui.theme.LocalNightModeActive.current
                    val stayCardBg = if (isBannerDark) DarkSurface.copy(alpha = 0.95f) else MaterialTheme.colorScheme.surface
                    val stayTitleColor = if (isBannerDark) Color.White else MaterialTheme.colorScheme.onSurface
                    val staySubColor = if (isBannerDark) RomanGold else Color(0xFFB45309)

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = stayCardBg),
                        border = androidx.compose.foundation.BorderStroke(1.dp, staySubColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_user_stay_banner")
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = staySubColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Auto parcheggiata in ${stay.microAreaName}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = stayTitleColor
                                )
                                Text(
                                    text = "Partenza stimata ore $expectedStr (~$remainingMins min rimasti)",
                                    fontSize = 11.sp,
                                    color = staySubColor
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = { viewModel.startFiveMinuteDepartureCountdown(stay.microAreaId, stay.streetName) },
                                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AvailGreen),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("start_stay_departure_countdown_btn")
                            ) {
                                Text(
                                    text = "Timer 5 min",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }

                            Button(
                                onClick = { viewModel.convertMyStayToDeparture() },
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("leave_early_button")
                            ) {
                                Text(
                                    text = "Sto partendo!",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            IconButton(
                                onClick = { viewModel.cancelMyParkedStay() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = "Rimuovi sosta",
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5-Minute Departure Countdown Active Card (Broadcasts intent to leave to nearby drivers)
            state.activeDepartureCountdown?.let { countdown ->
                val isCountdownDark = com.example.ui.theme.LocalNightModeActive.current
                val countdownBg = if (isCountdownDark) Color(0xFF101C2E) else MaterialTheme.colorScheme.surface
                val countdownTitle = if (isCountdownDark) Color.White else MaterialTheme.colorScheme.onSurface
                val countdownSub = if (isCountdownDark) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                val countdownTrack = if (isCountdownDark) Color(0xFF1E2D42) else MaterialTheme.colorScheme.surfaceVariant
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = countdownBg),
                    border = BorderStroke(1.5.dp, com.example.ui.theme.AvailGreen),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("departure_countdown_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (isCountdownDark) com.example.ui.theme.AvailGreen else Color(0xFF047857),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Posto in fase di rilascio",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = countdownTitle
                                    )
                                    Text(
                                        text = countdown.streetAddress,
                                        fontSize = 11.sp,
                                        color = countdownSub,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Glowing countdown badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = com.example.ui.theme.AvailGreen.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, com.example.ui.theme.AvailGreen)
                            ) {
                                Text(
                                    text = countdown.formattedCountdown,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isCountdownDark) com.example.ui.theme.AvailGreen else Color(0xFF047857),
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("departure_countdown_timer_text")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Linear progress indicator for the 5-minute countdown
                        LinearProgressIndicator(
                            progress = { countdown.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = com.example.ui.theme.AvailGreen,
                            trackColor = countdownTrack,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.extendDepartureCountdown(2) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("extend_countdown_btn")
                            ) {
                                Text("+2 min", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.confirmDepartureTimerLiberated() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.AvailGreen),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("confirm_liberated_btn")
                            ) {
                                Text(
                                    text = "Ho Liberato! (+50 pt)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.Black
                                )
                            }

                            IconButton(
                                onClick = { viewModel.cancelDepartureCountdown() },
                                modifier = Modifier.size(48.dp).testTag("cancel_countdown_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Annulla timer", tint = countdownSub)
                            }
                        }
                    }
                }
            }
            }
        }

            // Destination Selected Floating Card (Turn-by-turn Navigation, ZTL check & Parking on arrival)
            val currentSelectedDest = state.selectedDestination
            if (currentSelectedDest != null && state.activeNavigation == null && state.viewMode == ViewMode.MAP) {
                val isDestDark = com.example.ui.theme.LocalNightModeActive.current
                val destCardBg = if (isDestDark) Color(0xFF141B26) else MaterialTheme.colorScheme.surface
                val destTitleColor = if (isDestDark) Color.White else MaterialTheme.colorScheme.onSurface
                val destSubColor = if (isDestDark) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
                val destInnerBg = if (isDestDark) Color(0xFF0F1926) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                val destCyan = if (isDestDark) BrandNeonCyan else Color(0xFF0284C7)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = if (isTabletOrFoldable) Alignment.BottomStart else Alignment.BottomCenter
                ) {
                    val dest = currentSelectedDest
                    var showDestDetails by remember(dest.title, dest.location) { mutableStateOf(false) }
                    Card(
                        shape = responsiveStyle.container.shape,
                        colors = CardDefaults.cardColors(containerColor = destCardBg),
                        border = BorderStroke(1.5.dp, if (dest.isZtlActive) Color(0xFFD32F2F) else destCyan),
                        elevation = CardDefaults.cardElevation(defaultElevation = responsiveStyle.container.elevation),
                        modifier = Modifier
                            .then(if (isTabletOrFoldable) Modifier.width(responsiveStyle.container.maxWidth) else Modifier.fillMaxWidth())
                            .testTag("destination_navigation_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = if (showDestDetails) 440.dp else 290.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Clean Compact Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (dest.isZtlActive) Color(0xFFD32F2F).copy(alpha = 0.2f) else destCyan.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, if (dest.isZtlActive) Color(0xFFD32F2F) else destCyan),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Place,
                                                contentDescription = null,
                                                tint = if (dest.isZtlActive) Color(0xFFD32F2F) else destCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = dest.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = destTitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = dest.address,
                                            fontSize = 11.sp,
                                            color = destSubColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.dismissSelectedDestination() },
                                    modifier = Modifier.size(48.dp).testTag("close_destination_card_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Chiudi",
                                        tint = destSubColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 2. Compact 5-Mode Transport Selector (Auto, Treno, Bus, Bici, Piedi)
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("destination_multimodal_selector"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(NavigationTravelMode.entries.toList(), key = { it.name }) { mode ->
                                    val isModeSelected = dest.selectedTravelMode == mode
                                    val modeSummary = dest.multiModalRoutes[mode]
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isModeSelected) destCyan.copy(alpha = if (isDestDark) 0.22f else 0.14f) else destInnerBg,
                                        border = BorderStroke(1.dp, if (isModeSelected) destCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        onClick = { viewModel.selectDestinationTravelMode(mode) },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("mode_chip_${mode.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                                tint = if (isModeSelected) destCyan else destSubColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = mode.shortLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isModeSelected) destCyan else destTitleColor
                                                )
                                                if (modeSummary != null) {
                                                    Text(
                                                        text = "${modeSummary.durationMinutes}m",
                                                        fontSize = 9.sp,
                                                        color = if (isDestDark) RomanGold else Color(0xFFB45309)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Concise One-Row Summary Pill (ETA, Spots, ZTL status)
                            val activeSummary = dest.multiModalRoutes[dest.selectedTravelMode]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = destInnerBg,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (activeSummary != null) {
                                            "${activeSummary.durationMinutes} min • ${activeSummary.distanceFormatted} • ~${dest.availableSpotsCount} posti"
                                        } else {
                                            "~${dest.etaMinutes} min • ${dest.totalDistanceMeters}m • ~${dest.availableSpotsCount} posti"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = destTitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (dest.isZtlActive || dest.isRouteCrossingActiveZtl) {
                                            Color(0xFFD32F2F).copy(alpha = 0.16f)
                                        } else {
                                            AvailGreen.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = if (dest.isZtlActive) "ZTL Attiva" else if (dest.isRouteCrossingActiveZtl) "ZTL Tracciato" else "No ZTL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (dest.isZtlActive || dest.isRouteCrossingActiveZtl) {
                                                if (isDestDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
                                            } else {
                                                if (isDestDark) AvailGreen else Color(0xFF047857)
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // 4. Primary Full-Width In-App Navigation CTA (Never pushes user to another app)
                            Button(
                                onClick = {
                                    viewModel.startNavigationToDestination(dest, dest.selectedTravelMode)
                                },
                                shape = responsiveStyle.button.shape,
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("destination_start_navigator_btn")
                            ) {
                                Icon(
                                    imageVector = when (dest.selectedTravelMode) {
                                        NavigationTravelMode.DRIVE -> Icons.Default.Navigation
                                        NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                        NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                        NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                        NavigationTravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(responsiveStyle.button.iconSize)
                                )
                                Spacer(modifier = Modifier.width(responsiveStyle.button.iconSpacing))
                                Text(
                                    text = if (dest.selectedTravelMode == NavigationTravelMode.DRIVE) {
                                        "Avvia Navigatore In-App"
                                    } else {
                                        "Naviga ${dest.selectedTravelMode.shortLabel} In-App"
                                    },
                                    fontSize = responsiveStyle.button.fontSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }

                            // 5. Compact Secondary Row: Eco Low-CO2 + Expand Details Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.planLowCarbonRouteTo(
                                            destination = dest.location,
                                            destinationName = dest.title
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = AvailGreen.copy(alpha = if (isDestDark) 0.12f else 0.08f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("destination_low_carbon_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Eco,
                                        contentDescription = "Percorso Low-CO2",
                                        tint = if (isDestDark) AvailGreen else Color(0xFF047857),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.languagePreference != "en") "Low-CO₂" else "Low-CO₂",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDestDark) AvailGreen else Color(0xFF047857),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showDestDetails = !showDestDetails },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, destCyan.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_toggle_dest_details")
                                ) {
                                    Icon(
                                        imageVector = if (showDestDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (showDestDetails) "Comprimi dettagli" else "Mostra dettagli",
                                        tint = destCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (showDestDetails) "Meno" else "Dettagli & Eco",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = destCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // 6. Expandable Details (Multimodal specifics, ZTL alerts, Fuel Eco, Turn-by-Turn steps)
                            if (showDestDetails) {
                                dest.multiModalRoutes[dest.selectedTravelMode]?.let { summary ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = destInnerBg,
                                        border = BorderStroke(1.dp, destCyan.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("multimodal_route_details_panel")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = summary.fareOrFuelSummary.ifBlank { "${summary.mode.labelIt} • ${summary.durationMinutes} min (${summary.distanceFormatted})" },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = destCyan,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${summary.co2Grams}g CO₂",
                                                    fontSize = 9.sp,
                                                    color = if (summary.co2Grams == 0) (if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857)) else destSubColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            when (dest.selectedTravelMode) {
                                                NavigationTravelMode.TRAIN, NavigationTravelMode.BUS -> {
                                                    if (summary.transitLegs.isNotEmpty()) {
                                                        summary.transitLegs.forEach { leg ->
                                                            Text(
                                                                text = "${leg.lineCode} (${leg.agencyName}) → ${leg.headsign}",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = destTitleColor
                                                            )
                                                            Text(
                                                                text = "${leg.departureStop} (${leg.departureTimeText}) → ${leg.arrivalStop} (${leg.arrivalTimeText}) • ${leg.stopsCount} fermate" +
                                                                    (if (leg.departurePlatform.isNotBlank()) " • ${leg.departurePlatform}" else "") +
                                                                    (if (leg.fareEstimate.isNotBlank()) " • ${leg.fareEstimate}" else ""),
                                                                fontSize = 10.sp,
                                                                color = destCyan
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "${summary.durationMinutes} min • ${summary.distanceFormatted}",
                                                            fontSize = 10.sp,
                                                            color = destSubColor
                                                        )
                                                    }
                                                }
                                                NavigationTravelMode.DRIVE -> {
                                                    summary.roadInfo?.let { road ->
                                                        Text(
                                                            text = "${road.primaryRoadName} (${road.roadClass}) • Limite ${road.speedLimitKmh} km/h • ${road.activeTrafficNotice}",
                                                            fontSize = 10.sp,
                                                            color = destTitleColor,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "${if (road.tollRequired) "Pedaggio previsto" else "Senza pedaggi"} • ${road.ztlCamerasCount} varchi ZTL sul tracciato",
                                                            fontSize = 10.sp,
                                                            color = destSubColor
                                                        )
                                                    }
                                                }
                                                NavigationTravelMode.BIKE -> {
                                                    summary.ecoMetrics?.let { eco ->
                                                        Text(
                                                            text = "Corsia ciclabile: ${eco.bikeLaneCoveragePercent}% • Dislivello +${eco.elevationGainMeters}m",
                                                            fontSize = 10.sp,
                                                            color = if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "Consumo ~${eco.caloriesBurned} kcal • Zero ZTL & Zero CO₂",
                                                            fontSize = 10.sp,
                                                            color = destSubColor
                                                        )
                                                    }
                                                }
                                                NavigationTravelMode.WALK -> {
                                                    summary.ecoMetrics?.let { eco ->
                                                        Text(
                                                            text = "~${eco.estimatedSteps} passi • ${eco.pathSafetyNote}",
                                                            fontSize = 10.sp,
                                                            color = if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857),
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "Dislivello +${eco.elevationGainMeters}m • ~${eco.caloriesBurned} kcal",
                                                            fontSize = 10.sp,
                                                            color = destSubColor
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (dest.isZtlActive) Color(0xFFB71C1C).copy(alpha = if (isDestDark) 0.25f else 0.12f) else Color(0xFF1B5E20).copy(alpha = if (isDestDark) 0.25f else 0.10f),
                                    border = BorderStroke(1.dp, if (dest.isZtlActive) Color(0xFFD32F2F) else com.example.ui.theme.AvailGreen),
                                    modifier = Modifier.fillMaxWidth().testTag("destination_ztl_status_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (dest.isZtlActive) "ZTL ATTIVA (${dest.ztlZoneName ?: "Centro"})" else "ZTL NON ATTIVA",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (dest.isZtlActive) (if (isDestDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)) else (if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (dest.isZtlActive) "Accesso con permesso" else "Accesso libero",
                                            fontSize = 10.sp,
                                            color = destSubColor
                                        )
                                    }
                                }

                                dest.fuelReport?.let { report ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDestDark) Color(0xFF0F291E) else Color(0xFFECFDF5),
                                        border = BorderStroke(1.dp, com.example.ui.theme.AvailGreen.copy(alpha = 0.8f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("route_fuel_optimization_card")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Eco-Routing: -${report.fuelSavingsPercent}% carburante",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857)
                                                )
                                                Text(
                                                    text = "Score ${report.ecoScore}/100",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isDestDark) com.example.ui.theme.AvailGreen else Color(0xFF047857)
                                                )
                                            }
                                            Text(
                                                text = "Consumo: ${report.fuelConsumptionLiters} L • ${report.energyKwh} kWh • -${report.co2SavedGrams}g CO₂",
                                                fontSize = 10.sp,
                                                color = destTitleColor.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                }

                                if (dest.isRouteCrossingActiveZtl) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFD32F2F).copy(alpha = if (isDestDark) 0.2f else 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFFD32F2F)),
                                        modifier = Modifier.fillMaxWidth().testTag("route_ztl_crossing_warning")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = Color(0xFFD32F2F),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Il percorso attraversa ZTL attiva (${dest.intersectingZtlZones.map { it.name }.distinct().joinToString().ifBlank { "Centro" }})",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDestDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
                                            )
                                        }
                                    }
                                }

                                if (dest.turnByTurnSteps.isNotEmpty()) {
                                    var showAllRouteSteps by remember { mutableStateOf(false) }
                                    val displayedSteps = if (showAllRouteSteps) dest.turnByTurnSteps else dest.turnByTurnSteps.take(3)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(destInnerBg, RoundedCornerShape(10.dp))
                                            .padding(8.dp)
                                            .testTag("route_turn_by_turn_preview")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Svolte previste (${dest.turnByTurnSteps.size})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = destTitleColor
                                            )
                                            if (dest.turnByTurnSteps.size > 3) {
                                                Text(
                                                    text = if (showAllRouteSteps) "Comprimi" else "Vedi tutte",
                                                    fontSize = 10.sp,
                                                    color = destCyan,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clickable { showAllRouteSteps = !showAllRouteSteps }
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        displayedSteps.forEach { step ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = when (step.maneuver) {
                                                        com.example.data.model.ManeuverType.TURN_LEFT -> Icons.Default.TurnLeft
                                                        com.example.data.model.ManeuverType.TURN_RIGHT -> Icons.Default.TurnRight
                                                        com.example.data.model.ManeuverType.SLIGHT_LEFT -> Icons.AutoMirrored.Filled.ArrowBack
                                                        com.example.data.model.ManeuverType.SLIGHT_RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
                                                        com.example.data.model.ManeuverType.ROUNDABOUT -> Icons.AutoMirrored.Filled.AltRoute
                                                        com.example.data.model.ManeuverType.ARRIVE_DESTINATION -> Icons.Default.CheckCircle
                                                        com.example.data.model.ManeuverType.BIKE_LANE -> Icons.AutoMirrored.Filled.DirectionsBike
                                                        com.example.data.model.ManeuverType.WALK_CROSSWALK,
                                                        com.example.data.model.ManeuverType.ALIGHT_TRANSIT -> Icons.AutoMirrored.Filled.DirectionsWalk
                                                        com.example.data.model.ManeuverType.BOARD_TRAIN -> Icons.Default.DirectionsTransit
                                                        com.example.data.model.ManeuverType.BOARD_BUS -> Icons.Default.DirectionsBus
                                                        com.example.data.model.ManeuverType.TRANSFER_TRANSIT -> Icons.Default.Schedule
                                                        else -> Icons.Default.Straight
                                                    },
                                                    contentDescription = null,
                                                    tint = if (step.isInsideZtl) Color(0xFFD32F2F) else destCyan,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = step.instruction,
                                                    fontSize = 10.sp,
                                                    color = destTitleColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${step.distanceMeters}m",
                                                    fontSize = 9.sp,
                                                    color = destSubColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        }
    }

    // Modal: Sto liberando un posto (with Duration Slider: 5, 10, 15 min or Occupy)
    if (state.showDepartureModal) {
        DepartureSignalBottomSheet(
            microAreas = state.microAreas,
            selectedAreaId = state.departureAreaId,
            onSelectAreaId = { viewModel.setDepartureAreaId(it) },
            initialDurationMinutes = state.departureSliderDuration,
            initialMode = state.departureSliderMode,
            onConfirmDeparture = { duration, mode ->
                viewModel.submitDepartureSignal(duration, mode, context)
            },
            onDismiss = { viewModel.closeDepartureModal() }
        )
    }

    // Modal: Ho parcheggiato qui (imposta durata sosta: 5m, 10m, 15m, 30m, 1h, 2h, 3h, 4h+)
    if (state.showRegisterStayModal) {
        state.areaForStayRegistration?.let { area ->
            RegisterParkedStayBottomSheet(
                area = area,
                onConfirmStay = { viewModel.confirmParkedStay(it) },
                onDismiss = { viewModel.closeRegisterStayModal() }
            )
        }
    }

    // Modal: Community Feedback (Trovato, Non trovato, Segnala dato errato)
    state.signalForFeedback?.let { signal ->
        FeedbackDialog(
            signal = signal,
            onFeedback = { viewModel.submitSignalFeedback(it) },
            onDismiss = { viewModel.closeFeedbackDialog() }
        )
    }

    // Sheet: Gemini ZTL & Hazard Copilot
    if (state.showZtlSheet) {
        GeminiZtlCopilotSheet(
            targetStreet = state.copilotTargetStreet,
            modelChoice = state.copilotModel,
            isLoading = state.copilotIsLoading,
            result = state.copilotResult,
            ztlGates = state.ztlGates,
            cityName = state.selectedCity.name,
            onSelectStreet = { viewModel.runCopilotAssessment(it) },
            onSelectModel = { viewModel.setCopilotModel(it) },
            onDismiss = { viewModel.toggleZtlSheet(false) }
        )
    }

    // Sheet: Gemini Multi-Turn Copilot Chat with Maps & Search Grounding
    if (state.showChatSheet) {
        com.example.ui.components.GeminiMultiTurnChatSheet(
            messages = state.chatMessages,
            isLoading = state.isChatLoading,
            selectedModel = state.selectedChatModel,
            selectedGrounding = state.selectedGroundingChoice,
            cityName = state.selectedCity.name,
            onSendMessage = { viewModel.sendChatMessage(it) },
            onSelectModel = { viewModel.setChatModel(it) },
            onSelectGrounding = { viewModel.setGroundingChoice(it) },
            onClearChat = { viewModel.clearChatHistory() },
            onDismiss = { viewModel.toggleChatSheet(false) }
        )
    }

    // Sheet: Public Municipal Traffic Cameras & AI Vision Spot Detection
    if (state.showAiCameraDetailSheet) {
        AiCameraVisionDetailSheet(
            scanResult = state.aiCameraScanResult,
            isScanning = state.isAiCameraScanning,
            onRefreshScan = {
                val destLoc = state.selectedMicroArea?.let { LatLng(it.latitude, it.longitude) }
                    ?: state.userLocation
                    ?: state.selectedCity.center
                val destName = state.selectedMicroArea?.name ?: state.searchQuery.ifBlank { state.selectedCity.name }
                val etaMin = state.selectedAreaTrafficEta?.trafficDurationMinutes ?: 10
                viewModel.scanPublicCamerasForDestination(destName, destLoc, etaMin)
            },
            onNavigateToBestSpot = {
                viewModel.toggleAiCameraDetailSheet(false)
                state.selectedMicroArea?.let { area ->
                    viewModel.startNavigationToArea(area)
                } ?: run {
                    viewModel.searchParkingForCurrentOrMapCenter()
                }
            },
            onDismiss = { viewModel.toggleAiCameraDetailSheet(false) }
        )
    }

    // Dialog: Community Contributor Badges & Haptic Awareness
    if (state.showContributorBadgeDialog) {
        CommunityContributorBadgeDialog(
            userProfile = state.userProfile,
            onDismiss = { viewModel.toggleContributorBadgeDialog(false) },
            onToggleHaptic = { viewModel.toggleHapticFeedback(it) },
            onTestMonitoredZoneHaptic = { viewModel.testMonitoredZoneHaptic(context) },
            onTestHighDensityHaptic = { viewModel.testHighDensityHaptic(context) },
            onTestPromotionHaptic = { viewModel.testBadgePromotionHaptic(context) }
        )
    }

    // Dialog: Parking Hazard Submission (Blocked Access, Temporary Construction, etc.)
    if (state.showHazardSubmissionDialog) {
        val fallbackLoc = state.userLocation ?: state.selectedCity.center
        val defaultStreet = state.selectedMicroArea?.streetName ?: "${state.selectedCity.name} (Zona Locale)"
        val defaultLat = state.selectedMicroArea?.latitude ?: fallbackLoc.latitude
        val defaultLon = state.selectedMicroArea?.longitude ?: fallbackLoc.longitude
        ParkingHazardSubmissionDialog(
            initialStreet = defaultStreet,
            initialLat = defaultLat,
            initialLon = defaultLon,
            microAreaId = state.selectedMicroArea?.id ?: "",
            onSubmitHazard = { type, title, description, street, lat, lon ->
                viewModel.submitParkingHazardReport(type, title, description, street, lat, lon, context)
            },
            onDismiss = { viewModel.toggleHazardSubmissionDialog(false) }
        )
    }

    // Dialog: Profile & Gamification & Privacy
    if (state.showPrivacyDialog) {
        AccountPrivacyDialog(
            userProfile = state.userProfile,
            currentLanguage = state.languagePreference,
            onLanguageChange = { viewModel.setLanguagePreference(it) },
            currentUserEmail = state.currentUser?.email,
            currentUserName = state.currentUser?.displayName,
            onSignOut = { viewModel.signOut(context) },
            onOpenLogin = {
                viewModel.togglePrivacyDialog(false)
                viewModel.openLoginScreen()
            },
            onToggleNotifications = { viewModel.toggleNotifications(it) },
            onDeleteAccount = { viewModel.deleteAccountAndData() },
            onOpenVehicleDialog = {
                viewModel.togglePrivacyDialog(false)
                viewModel.toggleVehiclePermitDialog(true)
            },
            onDismiss = { viewModel.togglePrivacyDialog(false) }
        )
    }

    // Sheet: Global City & Region Selector
    if (state.showCityPickerSheet) {
        CitySelectorBottomSheet(
            selectedCity = state.selectedCity,
            currentLanguage = state.languagePreference,
            userLocation = state.userLocation,
            onCitySelected = { viewModel.selectCity(it) },
            onUseCurrentLocation = {
                state.userLocation?.let { loc ->
                    viewModel.searchParkingNearLocation(loc)
                } ?: run {
                    fetchDeviceLocation(context) { loc ->
                        viewModel.updateLocationPermission(true, loc, context)
                        viewModel.searchParkingNearLocation(loc)
                    }
                }
            },
            onDismiss = { viewModel.toggleCityPicker(false) }
        )
    }

    // Sheet: Advanced Search Filters (Time of day, Duration, Parking type)
    if (state.showFilterSheet) {
        AdvancedFilterSheet(
            currentFilter = state.searchFilter,
            matchingCount = state.filteredMicroAreas.size,
            onFilterChange = { viewModel.updateSearchFilter(it) },
            onResetFilter = { viewModel.resetSearchFilter() },
            onDismiss = { viewModel.toggleFilterSheet(false) }
        )
    }

    // Safety Dialog: Unauthorized ZTL Route Breach Warning
    state.pendingZtlRouteBreach?.let { breach ->
        ZtlUnauthorizedRouteWarningDialog(
            warning = breach,
            onRerouteAvoidZtl = { viewModel.reroutePlannedRouteAvoidingZtl() },
            onEditVehicleData = {
                viewModel.dismissZtlRouteBreachWarning()
                viewModel.toggleVehiclePermitDialog(true)
            },
            onProceedAnyway = { viewModel.proceedAnywayWithZtlBreach() },
            onDismiss = { viewModel.dismissZtlRouteBreachWarning() }
        )
    }

    // Dialog: Vehicle Plate & ZTL Permit Configuration
    if (state.showVehiclePermitDialog) {
        VehiclePermitDialog(
            userProfile = state.userProfile,
            onSave = { plate, model, permit, num, exp, active ->
                viewModel.updateVehicleData(plate, model, permit, num, exp, active)
            },
            onSaveExtended = { plate, model, permit, num, exp, active, fuel, emission ->
                viewModel.updateVehicleData(plate, model, permit, num, exp, active, fuel, emission)
            },
            onDismiss = { viewModel.toggleVehiclePermitDialog(false) }
        )
    }

    // Sheet: Gemini Machine Learning Availability Trends
    if (state.showMlTrendsSheet) {
        GeminiParkingMlTrendsSheet(
            targetArea = state.mlTargetArea,
            prediction = state.mlPrediction,
            isLoading = state.mlPredictionIsLoading,
            onRefreshPrediction = { forceLocal ->
                state.mlTargetArea?.let { viewModel.requestMlAvailabilityTrend(it, forceLocal) }
            },
            onDismiss = { viewModel.toggleMlTrendsSheet(false) },
            cityName = state.selectedCity.name,
            historicalAvailability = state.selectedAreaHistoricalAvailability,
            weatherAlert = state.activeWeatherAlert,
            onSelectEcoParking = { ecoArea ->
                viewModel.toggleMlTrendsSheet(false)
                viewModel.selectEcoParkingAndNavigate(ecoArea)
            }
        )
    }

    // Bottom Sheet: ZTL Visibility Layer & GeoJSON Sentinel Management
    if (state.showZtlVisibilitySheet) {
        ZtlVisibilityBottomSheet(
            isZtlLayerVisible = state.isZtlLayerVisible,
            visibleZtlZoneIds = state.visibleZtlZoneIds,
            ztlZones = state.ztlZones,
            onToggleMasterZtlLayer = { viewModel.toggleZtlLayer() },
            onToggleZoneVisibility = { viewModel.toggleZtlZoneVisibility(it) },
            onSetAllZonesVisible = { viewModel.setAllZtlZonesVisible(it) },
            onSetOnlyActiveZonesVisible = { viewModel.setOnlyActiveZtlZonesVisible() },
            onDismiss = { viewModel.toggleZtlVisibilitySheet(false) },
            isZtlGeoJsonMonitorEnabled = state.isZtlGeoJsonMonitorEnabled,
            ztlMonitorServiceStatus = state.ztlMonitorServiceStatus,
            onToggleZtlGeoJsonMonitor = { enabled ->
                viewModel.toggleZtlGeoJsonMonitor(enabled, context)
            },
            onSimulateGeoJsonZtlEntry = {
                viewModel.simulateGeoJsonZtlEntry(context)
            }
        )
    }

    // Dialog: User Settings (Language, Dynamic M3 Light/Dark Theme, Units, Currency, GPS Battery Saver, Onboarding replay)
    if (state.showSettingsDialog) {
        SettingsDialog(
            userSettings = state.userSettings,
            onUpdateSettings = { viewModel.updateUserSettings(it, context) },
            onReplayOnboarding = {
                viewModel.toggleSettingsDialog(false)
                viewModel.updateUserSettings(state.userSettings.copy(hasCompletedOnboarding = false), context)
            },
            onDismiss = { viewModel.toggleSettingsDialog(false) },
            ztlMonitorServiceStatus = state.ztlMonitorServiceStatus
        )
    }

    // Sheet: Community Leaderboard & Gamification Contributions
    if (state.showLeaderboardSheet) {
        CommunityLeaderboardSheet(
            userProfile = state.userProfile,
            leaderboardEntries = state.leaderboard,
            currentLanguage = state.languagePreference,
            onDismiss = { viewModel.toggleLeaderboardSheet(false) }
        )
    }

    // Bottom Sheet: "Dove ho parcheggiato?" (Phase 9)
    if (state.showSavedCarSheet) {
        SavedCarBottomSheet(
            savedCar = state.savedCarLocation,
            currentGps = state.userLocation,
            onSaveCarLocation = { addr, notes, meter, floor ->
                viewModel.saveCarParkedLocation(
                    currentGps = state.userLocation,
                    address = addr,
                    notes = notes,
                    meterMinutes = meter,
                    floor = floor
                )
            },
            onClearSavedCar = { viewModel.clearSavedCarLocation() },
            onAddMeterTime = { mins -> viewModel.updateMeterTimer(mins) },
            onStartWalkingToCar = { carLoc ->
                viewModel.startNavigation(
                    destinationId = "saved_car",
                    destinationName = "La Mia Auto",
                    destinationAddress = state.savedCarLocation?.address ?: "Posizione veicolo",
                    destinationLocation = carLoc,
                    bypassZtlWarning = true
                )
            },
            onDismiss = { viewModel.toggleSavedCarSheet(false) }
        )
    }

    // Dialog: ZTL / Hazard Community Report Submission
    if (state.showZtlHazardDialog) {
        val centerGps = state.userLocation ?: state.selectedCity.center
        val defaultStreet = state.selectedMicroArea?.name ?: "Zona ${state.selectedCity.name}"
        ZtlHazardReportDialog(
            ztlZones = state.ztlZones,
            defaultStreet = defaultStreet,
            defaultLat = centerGps.latitude,
            defaultLon = centerGps.longitude,
            onSubmitReport = { zoneId, title, desc, street, lat, lon, category ->
                viewModel.submitZtlHazardReport(
                    zoneId = zoneId,
                    title = title,
                    description = desc,
                    streetName = street,
                    lat = lat,
                    lon = lon,
                    category = category
                )
            },
            onDismiss = { viewModel.toggleZtlHazardDialog(false) }
        )
    }

    // Bottom Sheet: Calcolatore Tariffe & Stima Costo Sosta (Firestore + Regolamento Roma)
    if (state.showPriceEstimatorSheet) {
        val candidateAreas = if (state.microAreas.isNotEmpty()) state.microAreas else state.filteredMicroAreas
        val currentArea = state.priceEstimatorArea ?: state.selectedMicroArea ?: candidateAreas.firstOrNull()
        PriceEstimatorSheet(
            estimate = state.priceEstimateResult,
            currentDurationMinutes = state.priceEstimatorDurationMinutes,
            selectedArea = currentArea,
            availableAreas = candidateAreas,
            historicalTariffs = state.historicalTariffs,
            vehiclePermit = state.userProfile.vehiclePermit,
            onDurationChange = { viewModel.updatePriceEstimatorDuration(it) },
            onAreaChange = { viewModel.updatePriceEstimatorArea(it) },
            onApplyToMeter = { viewModel.applyPriceEstimateToParkingMeter() },
            onSaveEstimate = { viewModel.saveCurrentPriceEstimate() },
            onStartNavigation = { area ->
                viewModel.closePriceEstimator()
                viewModel.startNavigation(
                    destinationId = area.id,
                    destinationName = area.name,
                    destinationAddress = area.streetName,
                    destinationLocation = LatLng(area.latitude, area.longitude),
                    parkingProbability = area.baselineAvailability
                )
            },
            onDismiss = { viewModel.closePriceEstimator() },
            locationCostComparisons = state.locationCostComparisons,
            vehicleFuelType = state.userProfile.vehicleFuelType,
            isRoundTripFuel = state.isRoundTripFuelCost,
            onToggleRoundTripFuel = { viewModel.toggleFuelCostRoundTrip() }
        )
    }
    }
}

