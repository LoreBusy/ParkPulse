package com.example.util

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.model.DepartureSignal
import com.example.data.model.FavoriteLowSpotsAlert
import com.example.data.model.MicroArea
import com.example.widget.FavoriteParkingWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real-time Android Service that continuously monitors the user's saved Room favorite parking areas
 * and fires a push notification + live banner whenever any favorite area drops below 5 available spots
 * (`remainingSpots < thresholdSpots`, default threshold = 5).
 */
class FavoriteLowSpotsMonitorService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var monitorJob: Job? = null
    private var periodicJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_MONITORING) {
            _isMonitoringFlow.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        val ctx = applicationContext
        ParkingNotificationService.createAllNotificationChannels(ctx)
        promoteForegroundIfAllowed(ctx)
        _isMonitoringFlow.value = true

        startObservingFavorites(ctx)
        return START_STICKY
    }

    private fun promoteForegroundIfAllowed(context: Context) {
        try {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("EXTRA_NAV_VIEW", "FAVORITES")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_SERVICE,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(
                context,
                ParkingNotificationService.CHANNEL_FAVORITE_LOW_SPOTS
            )
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Monitoraggio Preferiti Attivo")
                .setContentText("Avviso automatico se un preferito scende sotto 5 posti")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID_SERVICE,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID_SERVICE, notification)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Foreground promotion skipped cleanly: ${e.message}")
        }
    }

    private fun startObservingFavorites(context: Context) {
        if (monitorJob?.isActive == true) return
        val db = ParkingDatabase.getInstance(context)

        monitorJob = serviceScope.launch {
            db.favoriteParkingAreaDao().getFavoritesForQuickAccess().collect { favorites ->
                if (favorites.isNotEmpty() && UserPreferencesManager.areLowSpotsAlertsEnabled(context)) {
                    evaluateLowSpotsRemaining(
                        context = context,
                        forceCheck = false
                    )
                }
            }
        }

        periodicJob?.cancel()
        periodicJob = serviceScope.launch {
            while (isActive) {
                if (UserPreferencesManager.areLowSpotsAlertsEnabled(context)) {
                    try {
                        evaluateLowSpotsRemaining(context = context, forceCheck = false)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Log.w(TAG, "Periodic low-spots evaluation error: ${e.message}")
                    }
                }
                delay(REALTIME_POLL_INTERVAL_MS)
            }
        }
    }

    override fun onDestroy() {
        _isMonitoringFlow.value = false
        monitorJob?.cancel()
        periodicJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    data class LowSpotsEvaluationSummary(
        val evaluatedFavorites: Int,
        val alertedCount: Int,
        val alerts: List<FavoriteLowSpotsAlert>
    )

    companion object {
        private const val TAG = "FavoriteLowSpotsSvc"
        const val DEFAULT_LOW_SPOTS_THRESHOLD = 5
        private const val REALTIME_POLL_INTERVAL_MS = 60_000L
        private const val LOW_SPOTS_COOLDOWN_MS = 15 * 60_000L
        private const val NOTIFICATION_ID_SERVICE = 41911

        const val ACTION_START_MONITORING = "com.example.action.START_LOW_SPOTS_MONITORING"
        const val ACTION_STOP_MONITORING = "com.example.action.STOP_LOW_SPOTS_MONITORING"

        private val _isMonitoringFlow = MutableStateFlow(false)
        val isMonitoringFlow: StateFlow<Boolean> = _isMonitoringFlow.asStateFlow()

        private val _activeLowSpotsAlertsFlow = MutableStateFlow<List<FavoriteLowSpotsAlert>>(emptyList())
        val activeLowSpotsAlertsFlow: StateFlow<List<FavoriteLowSpotsAlert>> = _activeLowSpotsAlertsFlow.asStateFlow()

        private val _latestLowSpotsAlertFlow = MutableStateFlow<FavoriteLowSpotsAlert?>(null)
        val latestLowSpotsAlertFlow: StateFlow<FavoriteLowSpotsAlert?> = _latestLowSpotsAlertFlow.asStateFlow()

        fun clearLatestLowSpotsAlert() {
            _latestLowSpotsAlertFlow.value = null
            _activeLowSpotsAlertsFlow.value = emptyList()
        }

        fun publishInAppLowSpotsAlert(alert: FavoriteLowSpotsAlert) {
            _latestLowSpotsAlertFlow.value = alert
            _activeLowSpotsAlertsFlow.value = (listOf(alert) + _activeLowSpotsAlertsFlow.value)
                .distinctBy { it.areaId }
        }

        fun startMonitoring(context: Context) {
            try {
                if (!UserPreferencesManager.areLowSpotsAlertsEnabled(context)) return
                val intent = Intent(context, FavoriteLowSpotsMonitorService::class.java).apply {
                    action = ACTION_START_MONITORING
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        context.startForegroundService(intent)
                    } catch (_: Exception) {
                        context.startService(intent)
                    }
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.d(TAG, "Unable to start FavoriteLowSpotsMonitorService (e.g. Robolectric/bg): ${e.message}")
            }
        }

        fun stopMonitoring(context: Context) {
            try {
                val intent = Intent(context, FavoriteLowSpotsMonitorService::class.java).apply {
                    action = ACTION_STOP_MONITORING
                }
                context.stopService(intent)
                _isMonitoringFlow.value = false
            } catch (e: Exception) {
                Log.d(TAG, "Unable to stop FavoriteLowSpotsMonitorService: ${e.message}")
            }
        }

        /**
         * Evaluates all saved Room favorite parking areas against [thresholdSpots] (default < 5 remaining spots).
         * Respects per-area toggles, hysteresis (re-arms once spots rise >= thresholdSpots), and cooldown.
         */
        suspend fun evaluateLowSpotsRemaining(
            context: Context,
            liveAreas: List<MicroArea>? = null,
            activeSignals: List<DepartureSignal>? = null,
            thresholdSpots: Int = UserPreferencesManager.getLowSpotsThreshold(context),
            forceCheck: Boolean = false
        ): LowSpotsEvaluationSummary {
            val globalEnabled = UserPreferencesManager.areLowSpotsAlertsEnabled(context)
            if (!globalEnabled && !forceCheck) {
                return LowSpotsEvaluationSummary(evaluatedFavorites = 0, alertedCount = 0, alerts = emptyList())
            }

            val clampedThreshold = thresholdSpots.coerceIn(2, 10)
            val now = System.currentTimeMillis()
            ParkingNotificationService.createAllNotificationChannels(context)

            val db = ParkingDatabase.getInstance(context)
            val favoriteEntities = try {
                db.favoriteParkingAreaDao().getFavoritesForQuickAccessSnapshot()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                db.favoriteParkingAreaDao().getAllFavorites().first()
            }

            if (favoriteEntities.isEmpty()) {
                return LowSpotsEvaluationSummary(evaluatedFavorites = 0, alertedCount = 0, alerts = emptyList())
            }

            val cachedAreasById = try {
                db.microAreaDao().getAllCachedAreasSnapshot().associateBy { it.id }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyMap()
            }
            val liveAreasById = liveAreas?.associateBy { it.id }.orEmpty()

            val signals = activeSignals ?: try {
                db.departureSignalDao().getActiveCachedSignalsSnapshot(now).map { it.toModel() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }

            val mutedIds = UserPreferencesManager.getMutedLowSpotsAreaIds(context)
            val alerts = mutableListOf<FavoriteLowSpotsAlert>()

            for (fav in favoriteEntities) {
                val liveArea = liveAreasById[fav.areaId] ?: cachedAreasById[fav.areaId]?.toModel()
                val effectiveModel = (liveArea ?: fav.toMicroArea()).let { base ->
                    if (liveArea != null) base else base.copy(baselineAvailability = fav.baselineAvailability)
                }

                val estimatedRemainingSpots = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
                    area = effectiveModel,
                    activeSignals = signals,
                    nowMs = now
                )

                // Sync computed live spot count back into Room favorite entity
                try {
                    db.favoriteParkingAreaDao().updateLiveSpotCount(
                        areaId = fav.areaId,
                        availableSpots = estimatedRemainingSpots,
                        baselineAvailability = effectiveModel.baselineAvailability
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {}

                val areaThreshold = fav.lowSpotsThreshold.coerceIn(2, 10).let {
                    if (thresholdSpots != DEFAULT_LOW_SPOTS_THRESHOLD) clampedThreshold else it
                }
                val isAreaEnabled = fav.lowSpotsAlertEnabled && !mutedIds.contains(fav.areaId)
                if (!isAreaEnabled && !forceCheck) continue

                val wasBelow = UserPreferencesManager.getWasBelowLowSpotsThreshold(context, fav.areaId)
                val lastNotifiedMs = UserPreferencesManager.getLastLowSpotsNotifiedEpochMs(context, fav.areaId)
                val cooldownElapsed = (now - lastNotifiedMs) >= LOW_SPOTS_COOLDOWN_MS

                if (estimatedRemainingSpots < areaThreshold || forceCheck) {
                    val displayedSpots = if (forceCheck && estimatedRemainingSpots >= areaThreshold) {
                        (areaThreshold - 1).coerceAtLeast(1)
                    } else {
                        estimatedRemainingSpots
                    }

                    val shouldFire = forceCheck || !wasBelow || cooldownElapsed
                    if (shouldFire) {
                        val alert = FavoriteLowSpotsAlert(
                            areaId = fav.areaId,
                            areaName = fav.name,
                            streetName = fav.streetName,
                            remainingSpots = displayedSpots,
                            threshold = areaThreshold,
                            availabilityPercent = effectiveModel.baselineAvailability,
                            isZtlActive = fav.isZtlBoundary || effectiveModel.isInsideZtl,
                            latitude = fav.latitude,
                            longitude = fav.longitude,
                            timestampEpochMs = now
                        )
                        alerts.add(alert)
                        ParkingNotificationService.sendFavoriteLowSpotsAlert(
                            context = context,
                            alert = alert,
                            forceNotification = forceCheck
                        )
                        UserPreferencesManager.setLastLowSpotsNotifiedEpochMs(context, fav.areaId, now)
                    }
                    UserPreferencesManager.setWasBelowLowSpotsThreshold(context, fav.areaId, true)
                } else if (wasBelow && estimatedRemainingSpots >= areaThreshold) {
                    // Reset hysteresis once availability recovers above threshold
                    UserPreferencesManager.setWasBelowLowSpotsThreshold(context, fav.areaId, false)
                }
            }

            if (alerts.isNotEmpty()) {
                val combined = (alerts + _activeLowSpotsAlertsFlow.value).distinctBy { it.areaId }
                _activeLowSpotsAlertsFlow.value = combined
                _latestLowSpotsAlertFlow.value = alerts.minByOrNull { it.remainingSpots }
            }

            return LowSpotsEvaluationSummary(
                evaluatedFavorites = favoriteEntities.size,
                alertedCount = alerts.size,
                alerts = alerts
            )
        }
    }
}
