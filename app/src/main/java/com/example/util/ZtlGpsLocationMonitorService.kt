package com.example.util

import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesManager
import com.example.data.model.VehicleEmissionClass
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlWarningAlert
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

enum class GpsPollingMode(
    val labelIt: String,
    val labelEn: String,
    val intervalMs: Long,
    val minIntervalMs: Long,
    val minDistanceMeters: Float,
    val priority: Int
) {
    HIGH_ACCURACY_ZTL_ACTIVE(
        labelIt = "Alta Precisione ZTL (4s)",
        labelEn = "High Accuracy ZTL (4s)",
        intervalMs = 4_000L,
        minIntervalMs = 2_000L,
        minDistanceMeters = 5f,
        priority = Priority.PRIORITY_HIGH_ACCURACY
    ),
    BALANCED_OUTSIDE_ZTL(
        labelIt = "Bilanciato Fuori ZTL (20s)",
        labelEn = "Balanced Outside ZTL (20s)",
        intervalMs = 20_000L,
        minIntervalMs = 10_000L,
        minDistanceMeters = 35f,
        priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY
    ),
    ECO_STATIONARY_NEAR_ZTL(
        labelIt = "Eco Fermo Vicino ZTL (30s)",
        labelEn = "Eco Stationary Near ZTL (30s)",
        intervalMs = 30_000L,
        minIntervalMs = 15_000L,
        minDistanceMeters = 20f,
        priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY
    ),
    ECO_STATIONARY(
        labelIt = "Eco Fermo Fuori ZTL (60s)",
        labelEn = "Eco Stationary Outside ZTL (60s)",
        intervalMs = 60_000L,
        minIntervalMs = 30_000L,
        minDistanceMeters = 50f,
        priority = Priority.PRIORITY_LOW_POWER
    )
}

data class ZtlMonitorServiceStatus(
    val isRunning: Boolean = false,
    val monitoredGeoJsonZonesCount: Int = 0,
    val registeredGeofencesCount: Int = 0,
    val lastEvaluatedLocation: LatLng? = null,
    val activeZoneWarningName: String? = null,
    val isBatterySaverEnabled: Boolean = true,
    val pollingMode: GpsPollingMode = GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE,
    val currentIntervalMs: Long = GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE.intervalMs,
    val isUserStationary: Boolean = false,
    val isInOrNearActiveZtl: Boolean = false
)

/**
 * Android 14+ compliant Foreground Location Service that continuously listens to device GPS/Network
 * location (via FusedLocationProviderClient, LocationManager backup, and Play Services GeofencingClient)
 * and evaluates every coordinate update against the RFC 7946 GeoJSON ZTL overlay boundaries.
 * Supports adaptive battery-saving GPS polling frequency when the user is stationary or outside
 * active ZTL zones.
 */
class ZtlGpsLocationMonitorService : Service() {

    private val binder = LocalBinder()
    private var fusedLocationClient: FusedLocationProviderClient? = null
    private var geofencingClient: GeofencingClient? = null
    private var locationManager: LocationManager? = null
    private var locationCallback: LocationCallback? = null
    private var platformLocationListener: LocationListener? = null
    private var lastGeofenceAnchorLocation: LatLng? = null
    private var isMonitoring = false

    // Adaptive battery-saving state
    private var activePollingMode: GpsPollingMode = GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE
    private var anchorMovementLocation: LatLng? = null
    private var lastMovementEpochMs: Long = System.currentTimeMillis()
    private var isUserStationary: Boolean = false
    private var isInOrNearActiveZtl: Boolean = false
    private var lastKnownLatLng: LatLng? = null

    inner class LocalBinder : Binder() {
        fun getService(): ZtlGpsLocationMonitorService = this@ZtlGpsLocationMonitorService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createForegroundNotificationChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        geofencingClient = LocationServices.getGeofencingClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        currentBatterySaverEnabled = UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_MONITORING -> {
                stopGpsTracking()
                stopSelf()
            }
            ACTION_PAUSE_MONITORING -> {
                UserPreferencesManager.setZtlGeoJsonMonitorEnabled(this, false)
                stopGpsTracking()
                stopSelf()
            }
            ACTION_REFRESH_POLLING_POLICY -> {
                currentBatterySaverEnabled = UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(this)
                if (isMonitoring) {
                    recomputeAndApplyPollingPolicy(
                        latLng = lastKnownLatLng,
                        speedMetersPerSec = null,
                        forceReapply = true
                    )
                }
            }
            ACTION_START_MONITORING, null -> {
                startForegroundTracking()
            }
        }
        return START_NOT_STICKY
    }

    private fun createForegroundNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FOREGROUND_CHANNEL_ID,
                "Monitoraggio GPS ZTL Attivo",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitoraggio continuo GeoJSON dei perimetri e varchi ZTL in tempo reale"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(
        monitoredCount: Int = 0,
        pollingMode: GpsPollingMode = activePollingMode
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            FOREGROUND_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, ZtlGpsLocationMonitorService::class.java).apply {
            action = ACTION_PAUSE_MONITORING
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            FOREGROUND_NOTIFICATION_ID + 1,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val zoneSummary = if (monitoredCount > 0) "$monitoredCount zone GeoJSON" else "GeoJSON ZTL"
        val contentText = "$zoneSummary • ${pollingMode.labelIt}"

        return NotificationCompat.Builder(this, FOREGROUND_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sentinel ZTL ParkPulse Attivo")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Metti in pausa", pausePendingIntent)
            .build()
    }

    private fun promoteToForeground(
        monitoredCount: Int = 0,
        pollingMode: GpsPollingMode = activePollingMode
    ): Boolean {
        return try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                buildForegroundNotification(monitoredCount, pollingMode),
                fgsType
            )
            true
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "ForegroundServiceStartNotAllowedException: ${e.message}")
            } else {
                Log.w(TAG, "Could not promote to foreground: ${e.message}")
            }
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun startForegroundTracking() {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            Log.w(TAG, "Location permission not granted for ZtlGpsLocationMonitorService")
            stopSelf()
            return
        }

        currentBatterySaverEnabled = UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(this)
        val allGeoJsonCount = RomanZtlGeoJsonOverlayHelper.getAllOverlayFeatures().size
        promoteToForeground(allGeoJsonCount, activePollingMode)

        if (isMonitoring) {
            recomputeAndApplyPollingPolicy(lastKnownLatLng, forceReapply = true)
            return
        }

        // 1. Immediate position evaluation from last known location
        try {
            fusedLocationClient?.lastLocation?.addOnSuccessListener { loc ->
                if (loc != null) {
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    registerGeoJsonGeofencesAround(latLng)
                    evaluateCurrentLocation(
                        latLng = latLng,
                        speedMetersPerSec = if (loc.hasSpeed()) loc.speed else null
                    )
                }
            }
        } catch (_: SecurityException) {}

        // 2. Register location listeners with initial polling profile
        val initialMode = computeAdaptivePollingMode(
            batterySaverEnabled = currentBatterySaverEnabled,
            isStationary = isUserStationary,
            isInOrNearActiveZtl = isInOrNearActiveZtl
        )
        activePollingMode = initialMode
        registerLocationListenersForMode(initialMode)

        isMonitoring = true
        _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
            isRunning = true,
            monitoredGeoJsonZonesCount = allGeoJsonCount,
            isBatterySaverEnabled = currentBatterySaverEnabled,
            pollingMode = activePollingMode,
            currentIntervalMs = activePollingMode.intervalMs,
            isUserStationary = isUserStationary,
            isInOrNearActiveZtl = isInOrNearActiveZtl
        )
        Log.i(
            TAG,
            "ZTL GeoJSON GPS Live Monitoring started ($allGeoJsonCount polygons, mode=${activePollingMode.name}, interval=${activePollingMode.intervalMs}ms)"
        )
    }

    @SuppressLint("MissingPermission")
    private fun registerLocationListenersForMode(mode: GpsPollingMode) {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        // Remove previous listeners before re-registering with updated cadence
        locationCallback?.let { prevCb ->
            try {
                fusedLocationClient?.removeLocationUpdates(prevCb)
            } catch (_: Exception) {}
        }
        platformLocationListener?.let { prevListener ->
            try {
                locationManager?.removeUpdates(prevListener)
            } catch (_: SecurityException) {}
        }

        val request = LocationRequest.Builder(mode.priority, mode.intervalMs)
            .setMinUpdateIntervalMillis(mode.minIntervalMs)
            .setMinUpdateDistanceMeters(mode.minDistanceMeters)
            .build()

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val currentLatLng = LatLng(loc.latitude, loc.longitude)
                maybeRefreshGeofences(currentLatLng)
                evaluateCurrentLocation(
                    latLng = currentLatLng,
                    speedMetersPerSec = if (loc.hasSpeed()) loc.speed else null
                )
            }
        }
        locationCallback = cb

        try {
            fusedLocationClient?.requestLocationUpdates(request, cb, Looper.getMainLooper())
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while requesting fused location updates: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Fused location updates unavailable: ${e.message}")
        }

        try {
            val lm = locationManager
            if (lm != null) {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        val latLng = LatLng(location.latitude, location.longitude)
                        maybeRefreshGeofences(latLng)
                        evaluateCurrentLocation(
                            latLng = latLng,
                            speedMetersPerSec = if (location.hasSpeed()) location.speed else null
                        )
                    }
                }
                platformLocationListener = listener
                val provider = when {
                    hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) &&
                        mode == GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE -> LocationManager.GPS_PROVIDER
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (provider != null) {
                    lm.requestLocationUpdates(
                        provider,
                        mode.intervalMs,
                        mode.minDistanceMeters,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {}
    }

    /**
     * Re-evaluates movement state and active ZTL proximity, dynamically scaling down or scaling up
     * background GPS polling frequency to preserve battery when stationary or outside active ZTL zones.
     */
    fun recomputeAndApplyPollingPolicy(
        latLng: LatLng?,
        speedMetersPerSec: Float? = null,
        nowMs: Long = System.currentTimeMillis(),
        calendar: Calendar = Calendar.getInstance(),
        forceReapply: Boolean = false
    ): GpsPollingMode {
        if (latLng != null) {
            lastKnownLatLng = latLng
            val speedIndicatesMoving = speedMetersPerSec != null && speedMetersPerSec >= MOVING_SPEED_THRESHOLD_MPS
            val anchor = anchorMovementLocation
            val displacement = if (anchor != null) SphericalUtil.computeDistanceBetween(anchor, latLng) else Double.MAX_VALUE

            if (speedIndicatesMoving || displacement >= MOVEMENT_DISPLACEMENT_THRESHOLD_METERS) {
                anchorMovementLocation = latLng
                lastMovementEpochMs = nowMs
                isUserStationary = false
            } else if (nowMs - lastMovementEpochMs >= STATIONARY_THRESHOLD_MS) {
                isUserStationary = true
            }

            isInOrNearActiveZtl = isLocationInOrNearActiveZtl(latLng, calendar)
        }

        val targetMode = computeAdaptivePollingMode(
            batterySaverEnabled = currentBatterySaverEnabled,
            isStationary = isUserStationary,
            isInOrNearActiveZtl = isInOrNearActiveZtl
        )

        val changed = targetMode != activePollingMode
        activePollingMode = targetMode

        if (isMonitoring && (changed || forceReapply)) {
            registerLocationListenersForMode(targetMode)
            val allGeoJsonCount = RomanZtlGeoJsonOverlayHelper.getAllOverlayFeatures().size
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            try {
                nm?.notify(FOREGROUND_NOTIFICATION_ID, buildForegroundNotification(allGeoJsonCount, targetMode))
            } catch (_: Exception) {}
            Log.i(TAG, "Switched GPS polling profile -> ${targetMode.name} (${targetMode.intervalMs}ms)")
        }

        _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
            isBatterySaverEnabled = currentBatterySaverEnabled,
            pollingMode = targetMode,
            currentIntervalMs = targetMode.intervalMs,
            isUserStationary = isUserStationary,
            isInOrNearActiveZtl = isInOrNearActiveZtl
        )
        return targetMode
    }

    private fun maybeRefreshGeofences(currentLoc: LatLng) {
        val anchor = lastGeofenceAnchorLocation
        if (anchor == null || SphericalUtil.computeDistanceBetween(anchor, currentLoc) >= 5_000.0) {
            registerGeoJsonGeofencesAround(currentLoc)
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerGeoJsonGeofencesAround(center: LatLng) {
        lastGeofenceAnchorLocation = center
        val client = geofencingClient ?: return
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) return

        val nearbyFeatures = RomanZtlGeoJsonOverlayHelper.getFeaturesNear(center, 30_000.0)
        if (nearbyFeatures.isEmpty()) {
            _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
                monitoredGeoJsonZonesCount = RomanZtlGeoJsonOverlayHelper.getAllOverlayFeatures().size,
                registeredGeofencesCount = 0
            )
            return
        }

        val geofences = nearbyFeatures.take(30).map { feature ->
            val centroid = feature.centroid()
            val maxRadiusMeters = feature.polygonPoints.maxOfOrNull { pt ->
                SphericalUtil.computeDistanceBetween(centroid, pt).toFloat()
            }?.coerceIn(250f, 3500f) ?: 600f

            Geofence.Builder()
                .setRequestId("${ZtlGeofenceBroadcastReceiver.GEOFENCE_ID_PREFIX}${feature.id}")
                .setCircularRegion(centroid.latitude, centroid.longitude, maxRadiusMeters)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_DWELL)
                .setLoiteringDelay(5000)
                .build()
        }

        val geofenceRequest = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER or GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofences)
            .build()

        val pendingIntent = createGeofencePendingIntent(this)
        try {
            client.removeGeofences(pendingIntent).addOnCompleteListener {
                try {
                    client.addGeofences(geofenceRequest, pendingIntent)
                        .addOnSuccessListener {
                            _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
                                registeredGeofencesCount = geofences.size
                            )
                            Log.d(TAG, "Registered ${geofences.size} GeoJSON ZTL geofences around ${center.latitude}, ${center.longitude}")
                        }
                        .addOnFailureListener { err ->
                            Log.d(TAG, "Geofence registration skipped on device/emulator: ${err.message}")
                        }
                } catch (_: SecurityException) {}
            }
        } catch (_: Exception) {}
    }

    private fun stopGpsTracking() {
        locationCallback?.let { callback ->
            fusedLocationClient?.removeLocationUpdates(callback)
        }
        platformLocationListener?.let { listener ->
            try {
                locationManager?.removeUpdates(listener)
            } catch (_: SecurityException) {}
        }
        try {
            geofencingClient?.removeGeofences(createGeofencePendingIntent(this))
        } catch (_: Exception) {}
        locationCallback = null
        platformLocationListener = null
        isMonitoring = false
        _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
            isRunning = false,
            registeredGeofencesCount = 0
        )
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        Log.i(TAG, "ZTL GPS Live Monitoring stopped")
    }

    /**
     * Evaluates the GPS location against RFC 7946 GeoJSON ZTL boundaries and gates,
     * and dynamically adjusts background GPS polling cadence.
     */
    fun evaluateCurrentLocation(
        latLng: LatLng,
        vehiclePermit: VehiclePermitType = currentVehiclePermit,
        isPermitActive: Boolean = currentPermitActive,
        speedMetersPerSec: Float? = null,
        nowMs: Long = System.currentTimeMillis(),
        calendar: Calendar = Calendar.getInstance()
    ): ZtlWarningAlert? {
        recomputeAndApplyPollingPolicy(
            latLng = latLng,
            speedMetersPerSec = speedMetersPerSec,
            nowMs = nowMs,
            calendar = calendar
        )

        val alert = ZtlLiveMonitorService.evaluateZtlBreach(
            userLocation = latLng,
            vehiclePermit = vehiclePermit,
            isPermitActive = isPermitActive,
            context = applicationContext,
            calendar = calendar,
            emissionClass = currentEmissionClass,
            fuelType = currentFuelType
        ) ?: ZtlLiveMonitorService.evaluateApproachingActiveZtlGates(
            userLocation = latLng,
            vehiclePermit = vehiclePermit,
            isPermitActive = isPermitActive,
            context = applicationContext,
            calendar = calendar,
            emissionClass = currentEmissionClass,
            fuelType = currentFuelType
        )

        val zoneWarning = if (alert?.isGateApproach == true && !alert.approachingGateName.isNullOrBlank()) {
            "${alert.approachingGateName} (${alert.zone.name})"
        } else {
            alert?.zone?.name
        }

        _serviceStatusFlow.value = _serviceStatusFlow.value.copy(
            lastEvaluatedLocation = latLng,
            activeZoneWarningName = zoneWarning
        )

        locationUpdateListener?.invoke(latLng, alert)
        return alert
    }

    override fun onDestroy() {
        stopGpsTracking()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ZtlGpsLocationMonitor"
        const val ACTION_START_MONITORING = "com.example.action.START_ZTL_MONITOR"
        const val ACTION_STOP_MONITORING = "com.example.action.STOP_ZTL_MONITOR"
        const val ACTION_PAUSE_MONITORING = "com.example.action.PAUSE_ZTL_MONITOR"
        const val ACTION_REFRESH_POLLING_POLICY = "com.example.action.REFRESH_POLLING_POLICY"

        private const val FOREGROUND_CHANNEL_ID = "ztl_monitor_service_channel"
        private const val FOREGROUND_NOTIFICATION_ID = 41891

        const val STATIONARY_THRESHOLD_MS = 45_000L
        const val MOVEMENT_DISPLACEMENT_THRESHOLD_METERS = 15.0
        const val MOVING_SPEED_THRESHOLD_MPS = 0.8f
        const val ACTIVE_ZTL_PROXIMITY_METERS = 1_500

        private val _serviceStatusFlow = MutableStateFlow(ZtlMonitorServiceStatus())
        val serviceStatusFlow: StateFlow<ZtlMonitorServiceStatus> = _serviceStatusFlow.asStateFlow()

        // Cached vehicle & battery preferences for background evaluation
        var currentVehiclePermit: VehiclePermitType = VehiclePermitType.NONE
        var currentPermitActive: Boolean = false
        var currentEmissionClass: VehicleEmissionClass = VehicleEmissionClass.EURO_6_EV
        var currentFuelType: VehicleFuelType = VehicleFuelType.HYBRID
        var currentBatterySaverEnabled: Boolean = true

        // Callback for in-app UI updates
        var locationUpdateListener: ((LatLng, ZtlWarningAlert?) -> Unit)? = null

        /**
         * Determines the optimal background GPS polling profile based on the user's battery-saver
         * preference, physical motion state, and proximity to an active ZTL GeoJSON zone.
         */
        fun computeAdaptivePollingMode(
            batterySaverEnabled: Boolean,
            isStationary: Boolean,
            isInOrNearActiveZtl: Boolean
        ): GpsPollingMode {
            if (!batterySaverEnabled) return GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE
            return when {
                isStationary && !isInOrNearActiveZtl -> GpsPollingMode.ECO_STATIONARY
                isStationary && isInOrNearActiveZtl -> GpsPollingMode.ECO_STATIONARY_NEAR_ZTL
                !isInOrNearActiveZtl -> GpsPollingMode.BALANCED_OUTSIDE_ZTL
                else -> GpsPollingMode.HIGH_ACCURACY_ZTL_ACTIVE
            }
        }

        /**
         * Returns true if [latLng] lies inside or within [ACTIVE_ZTL_PROXIMITY_METERS] (1.5 km) of any
         * GeoJSON ZTL polygon that is currently active at [calendar].
         */
        fun isLocationInOrNearActiveZtl(
            latLng: LatLng,
            calendar: Calendar = Calendar.getInstance()
        ): Boolean {
            val nearby = RomanZtlGeoJsonOverlayHelper.getFeaturesNear(latLng, 5_000.0)
            return nearby.any { feature ->
                if (!RomanZtlGeoJsonOverlayHelper.isFeatureCurrentlyActive(feature, calendar)) {
                    false
                } else {
                    RomanZtlGeoJsonOverlayHelper.isPointInPolygon(latLng, feature.polygonPoints) ||
                        RomanZtlGeoJsonOverlayHelper.distanceToFeatureBoundaryMeters(latLng, feature) <= ACTIVE_ZTL_PROXIMITY_METERS
                }
            }
        }

        /**
         * Updates the battery-saver preference and signals the running foreground location service
         * (if active) to adjust GPS update intervals immediately.
         */
        fun updateBatterySaverSetting(context: Context, enabled: Boolean) {
            UserPreferencesManager.setAdaptiveGpsBatterySaverEnabled(context, enabled)
            currentBatterySaverEnabled = enabled
            val current = _serviceStatusFlow.value
            val updatedMode = computeAdaptivePollingMode(
                batterySaverEnabled = enabled,
                isStationary = current.isUserStationary,
                isInOrNearActiveZtl = current.isInOrNearActiveZtl
            )
            _serviceStatusFlow.value = current.copy(
                isBatterySaverEnabled = enabled,
                pollingMode = updatedMode,
                currentIntervalMs = updatedMode.intervalMs
            )
            if (current.isRunning) {
                val intent = Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                    action = ACTION_REFRESH_POLLING_POLICY
                }
                try {
                    ContextCompat.startForegroundService(context, intent)
                } catch (_: Exception) {}
            }
        }

        private fun createGeofencePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, ZtlGeofenceBroadcastReceiver::class.java).apply {
                action = ZtlGeofenceBroadcastReceiver.ACTION_GEOFENCE_EVENT
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            return PendingIntent.getBroadcast(context, 41894, intent, flags)
        }

        fun startMonitoring(context: Context) {
            if (!UserPreferencesManager.isZtlGeoJsonMonitorEnabled(context)) {
                Log.d(TAG, "GeoJSON ZTL monitor disabled in user preferences")
                return
            }
            currentBatterySaverEnabled = UserPreferencesManager.isAdaptiveGpsBatterySaverEnabled(context)
            val intent = Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                action = ACTION_START_MONITORING
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start ZtlGpsLocationMonitorService: ${e.message}")
            }
        }

        fun stopMonitoring(context: Context) {
            val intent = Intent(context, ZtlGpsLocationMonitorService::class.java).apply {
                action = ACTION_STOP_MONITORING
            }
            try {
                context.stopService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop ZtlGpsLocationMonitorService: ${e.message}")
            }
        }

        fun checkGpsLocation(
            context: Context,
            location: LatLng,
            permit: VehiclePermitType = currentVehiclePermit,
            isPermitActive: Boolean = currentPermitActive,
            forceAlert: Boolean = false
        ): ZtlWarningAlert? {
            return ZtlLiveMonitorService.evaluateZtlBreach(
                userLocation = location,
                vehiclePermit = permit,
                isPermitActive = isPermitActive,
                context = context,
                forceAlert = forceAlert,
                emissionClass = currentEmissionClass,
                fuelType = currentFuelType
            )
        }
    }
}
