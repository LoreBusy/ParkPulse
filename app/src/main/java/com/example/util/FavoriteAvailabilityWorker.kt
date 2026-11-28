package com.example.util

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.model.FavoriteAvailabilityAlert
import com.example.data.model.MicroArea
import com.example.data.model.MonitoredSpotFreedAlert
import com.example.data.model.NearbyFavoriteReavailableAlert
import com.example.data.model.SurroundingZoneDecongestionAlert
import com.example.widget.FavoriteParkingWidgetUpdater
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that periodically checks the user's favorite parking areas
 * (from Room DB and Cloud Firestore when available) and triggers a push notification + in-app alert
 * whenever a favorite parking area has more than 50% availability (or custom configured threshold > 50).
 */
class FavoriteAvailabilityWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val forceCheck = inputData.getBoolean(KEY_FORCE_CHECK, false)
        val thresholdPercent = inputData.getInt(
            KEY_THRESHOLD_PERCENT,
            UserPreferencesManager.getFavoriteAvailabilityThreshold(appContext)
        ).coerceIn(20, 90)

        return try {
            val evaluation = evaluateFavoritesAndNotify(
                context = appContext,
                thresholdPercent = thresholdPercent,
                forceCheck = forceCheck
            )
            Result.success(
                workDataOf(
                    KEY_EVALUATED_COUNT to evaluation.evaluatedCount,
                    KEY_ALERTED_COUNT to evaluation.alertedCount,
                    KEY_ALERTED_AREA_IDS to evaluation.alerts.map { it.areaId }.toTypedArray(),
                    KEY_ALERTED_AREA_NAMES to evaluation.alerts.map { it.areaName }.toTypedArray()
                )
            )
        } catch (ce: CancellationException) {
            Log.d(TAG, "FavoriteAvailabilityWorker cancelled cleanly by WorkManager.")
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "FavoriteAvailabilityWorker encountered an error: ${e.message}")
            Result.retry()
        }
    }

    data class FavoriteAvailabilityEvaluationResult(
        val evaluatedCount: Int,
        val alertedCount: Int,
        val alerts: List<FavoriteAvailabilityAlert>,
        val lowSpotsAlertedCount: Int = 0
    )

    companion object {
        private const val TAG = "FavoriteAvailWorker"
        const val DEFAULT_AVAILABILITY_THRESHOLD = 50
        const val NOTIFICATION_COOLDOWN_MS = 30 * 60 * 1000L // 30 minutes per favorite area

        const val UNIQUE_PERIODIC_WORK_NAME = "favorite_parking_availability_periodic_monitor"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "favorite_parking_availability_immediate_check"
        const val WORK_TAG = "favorite_parking_availability_tag"

        const val KEY_THRESHOLD_PERCENT = "key_threshold_percent"
        const val KEY_FORCE_CHECK = "key_force_check"
        const val KEY_EVALUATED_COUNT = "key_evaluated_count"
        const val KEY_ALERTED_COUNT = "key_alerted_count"
        const val KEY_ALERTED_AREA_IDS = "key_alerted_area_ids"
        const val KEY_ALERTED_AREA_NAMES = "key_alerted_area_names"

        private val _activeFavoriteAlertsFlow = MutableStateFlow<List<FavoriteAvailabilityAlert>>(emptyList())
        val activeFavoriteAlertsFlow: StateFlow<List<FavoriteAvailabilityAlert>> = _activeFavoriteAlertsFlow.asStateFlow()

        private val _latestFavoriteAlertFlow = MutableStateFlow<FavoriteAvailabilityAlert?>(null)
        val latestFavoriteAlertFlow: StateFlow<FavoriteAvailabilityAlert?> = _latestFavoriteAlertFlow.asStateFlow()

        private val _latestMonitoredSpotFreedFlow = MutableStateFlow<MonitoredSpotFreedAlert?>(null)
        val latestMonitoredSpotFreedFlow: StateFlow<MonitoredSpotFreedAlert?> = _latestMonitoredSpotFreedFlow.asStateFlow()

        private val _latestSurroundingDecongestionFlow = MutableStateFlow<SurroundingZoneDecongestionAlert?>(null)
        val latestSurroundingDecongestionFlow: StateFlow<SurroundingZoneDecongestionAlert?> = _latestSurroundingDecongestionFlow.asStateFlow()

        private val _latestNearbyFavoriteReavailableFlow = MutableStateFlow<NearbyFavoriteReavailableAlert?>(null)
        val latestNearbyFavoriteReavailableFlow: StateFlow<NearbyFavoriteReavailableAlert?> = _latestNearbyFavoriteReavailableFlow.asStateFlow()

        fun clearLatestAlert() {
            _latestFavoriteAlertFlow.value = null
            _activeFavoriteAlertsFlow.value = emptyList()
        }

        fun clearLatestMonitoredSpotFreedAlert() {
            _latestMonitoredSpotFreedFlow.value = null
        }

        fun clearLatestSurroundingDecongestionAlert() {
            _latestSurroundingDecongestionFlow.value = null
        }

        fun clearLatestNearbyFavoriteReavailableAlert() {
            _latestNearbyFavoriteReavailableFlow.value = null
        }

        fun emitLiveFcmFavoriteAlert(alert: FavoriteAvailabilityAlert) {
            _latestFavoriteAlertFlow.value = alert
            _activeFavoriteAlertsFlow.value = (listOf(alert) + _activeFavoriteAlertsFlow.value)
                .distinctBy { it.areaId }
                .take(5)
        }

        private suspend fun fetchLiveFirestoreAvailability(context: Context): Map<String, Int> {
            return try {
                val databaseId = try {
                    context.getString(R.string.firestore_database_id)
                } catch (_: Exception) {
                    ""
                }
                if (databaseId.isBlank() || databaseId == "(default)") {
                    return emptyMap()
                }
                val db = FirebaseFirestore.getInstance(databaseId)
                val snapshot = db
                    .collection("micro_areas")
                    .get()
                    .await()

                val result = mutableMapOf<String, Int>()
                for (doc in snapshot.documents) {
                    val id = doc.getString("id") ?: doc.id
                    val avail = doc.getLong("baselineAvailability")?.toInt()
                        ?: doc.getLong("currentAvailability")?.toInt()
                    if (avail != null) {
                        result[id] = avail.coerceIn(0, 100)
                    }
                }
                result
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.d(TAG, "Firestore live favorite fetch skipped (offline/uninitialized): ${e.message}")
                emptyMap()
            }
        }

        /**
         * Evaluates all saved favorite parking areas from Room/Firestore and dispatches a push
         * notification + in-app alert whenever availability strictly exceeds [thresholdPercent]
         * (default: > 50%).
         */
        suspend fun evaluateFavoritesAndNotify(
            context: Context,
            thresholdPercent: Int = UserPreferencesManager.getFavoriteAvailabilityThreshold(context),
            forceCheck: Boolean = false
        ): FavoriteAvailabilityEvaluationResult {
            // Always evaluate real-time < 5 remaining spots alerts if enabled (independent of >50% surge toggle)
            val lowSpotsSummary = try {
                FavoriteLowSpotsMonitorService.evaluateLowSpotsRemaining(
                    context = context,
                    forceCheck = forceCheck
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Low spots pre-evaluation skipped: ${e.message}")
                FavoriteLowSpotsMonitorService.LowSpotsEvaluationSummary(0, 0, emptyList())
            }

            val alertsEnabled = UserPreferencesManager.areFavoriteAvailabilityAlertsEnabled(context)
            if (!alertsEnabled && !forceCheck) {
                Log.d(TAG, "Favorite availability (>threshold) alerts disabled by user preference; low spots checked=${lowSpotsSummary.evaluatedFavorites}.")
                return FavoriteAvailabilityEvaluationResult(
                    evaluatedCount = 0,
                    alertedCount = 0,
                    alerts = emptyList(),
                    lowSpotsAlertedCount = lowSpotsSummary.alertedCount
                )
            }

            val clampedThreshold = thresholdPercent.coerceIn(20, 90)
            ParkingNotificationService.createAllNotificationChannels(context)

            val db = ParkingDatabase.getInstance(context)
            val favorites = db.favoriteParkingAreaDao().getAllFavorites().first()

            if (favorites.isEmpty()) {
                Log.d(TAG, "No favorite parking areas saved; nothing to alert.")
                try {
                    FavoriteParkingWidgetUpdater.updateWidgetsWithState(
                        context = context,
                        favorites = emptyList(),
                        candidateAreas = emptyList(),
                        activeSignals = emptyList()
                    )
                } catch (_: Exception) {}
                return FavoriteAvailabilityEvaluationResult(
                    evaluatedCount = 0,
                    alertedCount = 0,
                    alerts = emptyList()
                )
            }

            val cachedAreasById = try {
                db.microAreaDao().getAllCachedAreasSnapshot().associateBy { it.id }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emptyMap()
            }

            val now = System.currentTimeMillis()
            val activeSignalEntities = try {
                db.departureSignalDao().getActiveCachedSignalsSnapshot(now)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                emptyList()
            }
            val activeSignalsModels = activeSignalEntities.map { it.toModel() }
            val activeSignalsByArea = activeSignalsModels.groupBy { it.microAreaId }

            val firestoreAvailabilityById = fetchLiveFirestoreAvailability(context)
            val triggeredAlerts = mutableListOf<FavoriteAvailabilityAlert>()
            val monitoredReleaseAlerts = mutableListOf<MonitoredSpotFreedAlert>()
            val surroundingDecongestionAlerts = mutableListOf<SurroundingZoneDecongestionAlert>()

            val allCandidateModels = cachedAreasById.values.map { cached ->
                val cloudAvail = firestoreAvailabilityById[cached.id]
                if (cloudAvail != null) cached.toModel().copy(baselineAvailability = cloudAvail)
                else cached.toModel()
            }
            val favoriteModelsForWidget = mutableListOf<MicroArea>()

            for (fav in favorites) {
                val cachedArea = cachedAreasById[fav.areaId]
                val baseAvail = firestoreAvailabilityById[fav.areaId]
                    ?: cachedArea?.baselineAvailability
                    ?: fav.baselineAvailability

                val areaSignals = activeSignalsByArea[fav.areaId].orEmpty()
                val activeSignalBoost = areaSignals.size * 5
                val currentAvailability = (baseAvail + activeSignalBoost).coerceIn(0, 99)

                val areaModel = (cachedArea?.toModel() ?: MicroArea(
                    id = fav.areaId,
                    name = fav.name,
                    streetName = fav.streetName,
                    latitude = fav.latitude,
                    longitude = fav.longitude,
                    distanceMeters = 350,
                    radiusMeters = 50,
                    baselineAvailability = currentAvailability,
                    blueLineTariff = fav.blueLineTariff,
                    whiteLineSpots = if (fav.blueLineTariff.contains("Gratis", ignoreCase = true)) 12 else 0,
                    ztlZoneName = if (fav.isZtlBoundary) "ZTL Centro Storico" else "Fuori ZTL",
                    isZtlBoundary = fav.isZtlBoundary,
                    cleaningSchedule = "Lunedì 00:00 - 06:00",
                    normX = 0.5f,
                    normY = 0.5f,
                    hasEvCharging = fav.hasEvCharging
                )).copy(baselineAvailability = currentAvailability)

                favoriteModelsForWidget.add(areaModel)

                // 1) Check monitored spot release (new departure signal OR spot count increase)
                if (UserPreferencesManager.isAreaMonitoredForSpotRelease(context, fav.areaId)) {
                    val estimatedSpotsNow = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
                        area = areaModel,
                        activeSignals = activeSignalsModels,
                        nowMs = now
                    )
                    val prevFreeSpots = UserPreferencesManager.getLastKnownFreeSpots(context, fav.areaId)
                    val latestSignal = areaSignals.maxByOrNull { it.createdEpochMs }
                    val prevSignalId = UserPreferencesManager.getLastNotifiedReleaseSignalId(context, fav.areaId)

                    val hasNewSignal = latestSignal != null && latestSignal.id != prevSignalId
                    val hasSpotIncrease = prevFreeSpots >= 0 && estimatedSpotsNow > prevFreeSpots

                    if (hasNewSignal || hasSpotIncrease || (forceCheck && estimatedSpotsNow > 0)) {
                        val freedDelta = when {
                            hasSpotIncrease -> (estimatedSpotsNow - prevFreeSpots).coerceAtLeast(1)
                            hasNewSignal -> areaSignals.size.coerceAtLeast(1)
                            else -> 1
                        }
                        val nearbyTotal = FavoriteParkingWidgetUpdater.computeSnapshot(
                            context = context,
                            favorites = listOf(areaModel),
                            candidateAreas = allCandidateModels + listOf(areaModel),
                            activeSignals = activeSignalsModels,
                            preferredFavoriteId = areaModel.id
                        ).nearbySpotsCount

                        val reason = when {
                            hasNewSignal -> "Un utente ha segnalato un posto appena liberato in ${areaModel.streetName}"
                            hasSpotIncrease -> "Disponibilità aumentata (+$freedDelta posti liberi)"
                            else -> "Monitoraggio attivo su ${areaModel.name}"
                        }

                        val releaseAlert = MonitoredSpotFreedAlert(
                            areaId = areaModel.id,
                            areaName = areaModel.name,
                            streetName = areaModel.streetName,
                            freedSpotsCount = freedDelta,
                            totalAvailableSpots = estimatedSpotsNow,
                            nearbyAvailableSpots = nearbyTotal,
                            isZtlActive = fav.isZtlBoundary || areaModel.isInsideZtl,
                            ztlZoneName = if (fav.isZtlBoundary || areaModel.isInsideZtl) areaModel.ztlZoneName else null,
                            latitude = areaModel.latitude,
                            longitude = areaModel.longitude,
                            reason = reason,
                            signalId = latestSignal?.id,
                            timestampEpochMs = now
                        )
                        monitoredReleaseAlerts.add(releaseAlert)
                        ParkingNotificationService.sendMonitoredSpotFreedAlert(
                            context = context,
                            alert = releaseAlert,
                            forceNotification = forceCheck || hasNewSignal
                        )
                        latestSignal?.id?.let { sigId ->
                            UserPreferencesManager.setLastNotifiedReleaseSignalId(context, fav.areaId, sigId)
                        }
                    }
                    UserPreferencesManager.setLastKnownFreeSpots(context, fav.areaId, estimatedSpotsNow)
                }

                // 2) Trigger threshold alert strictly when availability is greater than threshold (default > 50%)
                if (currentAvailability > clampedThreshold) {
                    val lastNotifiedMs = UserPreferencesManager.getLastFavoriteNotifiedEpochMs(context, fav.areaId)
                    val cooldownElapsed = (now - lastNotifiedMs) >= NOTIFICATION_COOLDOWN_MS

                    if (forceCheck || cooldownElapsed) {
                        val previousAvailability = (currentAvailability - 15).coerceAtLeast(10)
                        val availableSpots = (currentAvailability / 10).coerceAtLeast(2)

                        val alert = FavoriteAvailabilityAlert(
                            areaId = fav.areaId,
                            areaName = fav.name,
                            streetName = fav.streetName,
                            currentAvailability = currentAvailability,
                            previousAvailability = previousAvailability,
                            threshold = clampedThreshold,
                            availableSpots = availableSpots,
                            isZtlActive = fav.isZtlBoundary || areaModel.isInsideZtl,
                            ztlZoneName = if (fav.isZtlBoundary || areaModel.isInsideZtl) areaModel.ztlZoneName else null,
                            latitude = fav.latitude,
                            longitude = fav.longitude,
                            timestampEpochMs = now
                        )
                        triggeredAlerts.add(alert)

                        ParkingNotificationService.notifyFavoriteAreaAvailabilityIncrease(
                            context = context,
                            area = areaModel,
                            previousAvailability = previousAvailability,
                            currentAvailability = currentAvailability,
                            threshold = clampedThreshold,
                            availableSpots = availableSpots,
                            isZtlActive = alert.isZtlActive,
                            ztlZoneName = alert.ztlZoneName,
                            forceNotification = forceCheck
                        )

                        UserPreferencesManager.setLastFavoriteNotifiedEpochMs(context, fav.areaId, now)
                    }
                }

                // 3) Check surrounding zone decongestion (~850m radius around favorite area)
                if (UserPreferencesManager.areSurroundingDecongestionAlertsEnabled(context)) {
                    val surroundingAreas = allCandidateModels.filter { cand ->
                        cand.id != areaModel.id &&
                            ParkingNotificationService.calculateDistanceMeters(
                                areaModel.latitude, areaModel.longitude, cand.latitude, cand.longitude
                            ) <= 850
                    }
                    if (surroundingAreas.isNotEmpty()) {
                        val avgSurroundingAvail = surroundingAreas.map { it.baselineAvailability }.average().toInt().coerceIn(0, 100)
                        val nowCongestion = (100 - avgSurroundingAvail).coerceIn(0, 100)
                        val prevCongestion = UserPreferencesManager.getLastSurroundingCongestion(context, fav.areaId)
                        val lastSurroundNotifyMs = UserPreferencesManager.getLastSurroundingNotifiedEpochMs(context, fav.areaId)
                        val surroundCooldownElapsed = (now - lastSurroundNotifyMs) >= NOTIFICATION_COOLDOWN_MS

                        val significantDrop = prevCongestion >= 0 && (prevCongestion - nowCongestion >= 12)
                        val crossedToFluid = prevCongestion >= 55 && nowCongestion <= 45
                        val forcedDecongested = forceCheck && nowCongestion <= 55

                        if ((significantDrop || crossedToFluid || forcedDecongested) && (forceCheck || surroundCooldownElapsed)) {
                            val nearbyFreeSpots = surroundingAreas.sumOf { area ->
                                FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
                                    area = area,
                                    activeSignals = activeSignalsModels,
                                    nowMs = now
                                )
                            }.coerceAtLeast(surroundingAreas.size)
                            val baselinePrev = if (prevCongestion >= 0) prevCongestion else (nowCongestion + 22).coerceAtMost(95)
                            val surroundAlert = SurroundingZoneDecongestionAlert(
                                favoriteAreaId = areaModel.id,
                                favoriteAreaName = areaModel.name,
                                streetName = areaModel.streetName,
                                surroundingCongestionPercent = nowCongestion,
                                previousCongestionPercent = baselinePrev,
                                surroundingFreeSpots = nearbyFreeSpots,
                                nearbyAreasEvaluated = surroundingAreas.size,
                                isZtlActive = fav.isZtlBoundary || areaModel.isInsideZtl,
                                latitude = areaModel.latitude,
                                longitude = areaModel.longitude,
                                summary = "La zona attorno a ${areaModel.name} è diventata molto più scorrevole ($nowCongestion% congestione su ${surroundingAreas.size} vie vicine).",
                                timestampEpochMs = now
                            )
                            surroundingDecongestionAlerts.add(surroundAlert)
                            ParkingNotificationService.sendSurroundingZoneDecongestionAlert(
                                context = context,
                                alert = surroundAlert,
                                forceNotification = forceCheck
                            )
                            UserPreferencesManager.setLastSurroundingNotifiedEpochMs(context, fav.areaId, now)
                        }
                        UserPreferencesManager.setLastSurroundingCongestion(context, fav.areaId, nowCongestion)
                    }
                }

                // 4) Check real-time GPS nearby favorite transition: Full/Unavailable -> Available Again
                val lastUserLoc = UserPreferencesManager.getLastKnownUserLocation(context)
                if (lastUserLoc != null && UserPreferencesManager.areNearbyFavoriteReavailableAlertsEnabled(context)) {
                    val nearbyRadiusMeters = UserPreferencesManager.getNearbyFavoriteRadiusMeters(context)
                    val distMeters = ParkingNotificationService.calculateDistanceMeters(
                        lastUserLoc.first,
                        lastUserLoc.second,
                        areaModel.latitude,
                        areaModel.longitude
                    )
                    if (distMeters <= nearbyRadiusMeters) {
                        val estimatedNow = FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
                            area = areaModel,
                            activeSignals = activeSignalsModels,
                            nowMs = now
                        )
                        val wasUnavailable = UserPreferencesManager.getWasFavoriteUnavailable(context, fav.areaId)
                        val isUnavailableNow = currentAvailability <= 25 || estimatedNow <= 1
                        val isAvailableNow = currentAvailability >= 30 && estimatedNow >= 2

                        if (isUnavailableNow) {
                            UserPreferencesManager.setWasFavoriteUnavailable(context, fav.areaId, true)
                        } else if ((wasUnavailable || forceCheck) && isAvailableNow) {
                            val lastReavailMs = UserPreferencesManager.getLastNearbyReavailableNotifiedMs(context, fav.areaId)
                            if (forceCheck || (now - lastReavailMs >= NOTIFICATION_COOLDOWN_MS)) {
                                val reavailAlert = NearbyFavoriteReavailableAlert(
                                    areaId = areaModel.id,
                                    areaName = areaModel.name,
                                    streetName = areaModel.streetName,
                                    distanceFromUserMeters = distMeters,
                                    previousAvailability = if (wasUnavailable) 15 else (currentAvailability - 25).coerceAtLeast(10),
                                    currentAvailability = currentAvailability,
                                    availableSpots = estimatedNow,
                                    blueLineTariff = areaModel.blueLineTariff,
                                    isZtlActive = fav.isZtlBoundary || areaModel.isInsideZtl,
                                    ztlZoneName = if (fav.isZtlBoundary || areaModel.isInsideZtl) areaModel.ztlZoneName else null,
                                    latitude = areaModel.latitude,
                                    longitude = areaModel.longitude,
                                    timestampEpochMs = now
                                )
                                _latestNearbyFavoriteReavailableFlow.value = reavailAlert
                                ParkingNotificationService.sendNearbyFavoriteReavailableAlert(
                                    context = context,
                                    alert = reavailAlert,
                                    forceNotification = forceCheck
                                )
                                UserPreferencesManager.setLastNearbyReavailableNotifiedMs(context, fav.areaId, now)
                                UserPreferencesManager.setWasFavoriteUnavailable(context, fav.areaId, false)
                            }
                        }
                    }
                }
            }

            if (monitoredReleaseAlerts.isNotEmpty()) {
                _latestMonitoredSpotFreedFlow.value = monitoredReleaseAlerts.first()
            }

            if (surroundingDecongestionAlerts.isNotEmpty()) {
                _latestSurroundingDecongestionFlow.value = surroundingDecongestionAlerts.maxByOrNull {
                    it.previousCongestionPercent - it.surroundingCongestionPercent
                }
            }

            if (triggeredAlerts.isNotEmpty()) {
                _activeFavoriteAlertsFlow.value = triggeredAlerts
                _latestFavoriteAlertFlow.value = triggeredAlerts.maxByOrNull { it.currentAvailability }
            }

            // Refresh Home Screen Widget in real time with newly fetched availability & signals
            try {
                FavoriteParkingWidgetUpdater.updateWidgetsWithState(
                    context = context,
                    favorites = favoriteModelsForWidget,
                    candidateAreas = allCandidateModels + favoriteModelsForWidget,
                    activeSignals = activeSignalsModels
                )
            } catch (_: Exception) {}

            Log.d(
                TAG,
                "FavoriteAvailabilityWorker completed: evaluated=${favorites.size}, alerted=${triggeredAlerts.size}, spotReleased=${monitoredReleaseAlerts.size} (threshold > $clampedThreshold%)"
            )

            return FavoriteAvailabilityEvaluationResult(
                evaluatedCount = favorites.size,
                alertedCount = triggeredAlerts.size,
                alerts = triggeredAlerts,
                lowSpotsAlertedCount = lowSpotsSummary.alertedCount
            )
        }

        /**
         * Schedules periodic WorkManager checks (every 15 minutes) to monitor favorite parking areas
         * and notify the user when availability exceeds thresholdPercent (default > 50%).
         */
        fun schedulePeriodicMonitoring(
            context: Context,
            thresholdPercent: Int = UserPreferencesManager.getFavoriteAvailabilityThreshold(context),
            updateExisting: Boolean = false
        ) {
            try {
                ParkingNotificationService.createAllNotificationChannels(context)
                val clampedThreshold = thresholdPercent.coerceIn(20, 90)
                val periodicRequest = PeriodicWorkRequestBuilder<FavoriteAvailabilityWorker>(
                    15, TimeUnit.MINUTES
                )
                    .setInputData(
                        workDataOf(
                            KEY_THRESHOLD_PERCENT to clampedThreshold,
                            KEY_FORCE_CHECK to false
                        )
                    )
                    .addTag(WORK_TAG)
                    .build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_WORK_NAME,
                    if (updateExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                    periodicRequest
                )
                Log.d(TAG, "Scheduled periodic FavoriteAvailabilityWorker (15m interval, threshold > $clampedThreshold%, updateExisting=$updateExisting).")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule periodic FavoriteAvailabilityWorker: ${e.message}")
            }
        }

        /**
         * Cancels the periodic WorkManager favorite availability monitor.
         */
        fun cancelPeriodicMonitoring(context: Context) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
                Log.d(TAG, "Cancelled periodic FavoriteAvailabilityWorker.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel FavoriteAvailabilityWorker: ${e.message}")
            }
        }

        /**
         * Triggers an immediate one-time WorkManager evaluation of all saved favorite parking areas.
         */
        fun triggerImmediateCheck(
            context: Context,
            thresholdPercent: Int = UserPreferencesManager.getFavoriteAvailabilityThreshold(context),
            forceNotify: Boolean = true
        ) {
            try {
                ParkingNotificationService.createAllNotificationChannels(context)
                val clampedThreshold = thresholdPercent.coerceIn(20, 90)
                val oneTimeRequest = OneTimeWorkRequestBuilder<FavoriteAvailabilityWorker>()
                    .setInputData(
                        workDataOf(
                            KEY_THRESHOLD_PERCENT to clampedThreshold,
                            KEY_FORCE_CHECK to forceNotify
                        )
                    )
                    .addTag(WORK_TAG)
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_IMMEDIATE_WORK_NAME,
                    if (forceNotify) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                    oneTimeRequest
                )
                Log.d(TAG, "Enqueued immediate FavoriteAvailabilityWorker check (threshold > $clampedThreshold%).")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue immediate FavoriteAvailabilityWorker: ${e.message}")
            }
        }
    }
}
