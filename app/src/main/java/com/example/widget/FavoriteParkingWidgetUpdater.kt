package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.R
import com.example.data.ai.GeminiParkingMlPredictor
import com.example.data.firestore.FirestoreSyncManager
import com.example.data.local.ParkingDatabase
import com.example.data.local.UserPreferencesManager
import com.example.data.model.DepartureSignal
import com.example.data.model.FavoriteParkingWidgetSnapshot
import com.example.data.model.MicroArea
import com.example.data.model.NextHourAiWidgetForecast
import com.example.util.ParkingNotificationService
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Computes real-time parking availability around the user's primary favorite parking area
 * and updates all ParkPulse Home Screen Widget instances + in-app live preview state.
 */
object FavoriteParkingWidgetUpdater {
    private const val TAG = "FavWidgetUpdater"
    const val NEARBY_RADIUS_METERS = 600

    private val _snapshotFlow = MutableStateFlow<FavoriteParkingWidgetSnapshot?>(null)
    val snapshotFlow: StateFlow<FavoriteParkingWidgetSnapshot?> = _snapshotFlow.asStateFlow()

    fun getOrLoadSnapshot(context: Context): FavoriteParkingWidgetSnapshot {
        val current = _snapshotFlow.value
        if (current != null) return current
        val loaded = UserPreferencesManager.loadWidgetSnapshot(context)
        _snapshotFlow.value = loaded
        return loaded
    }

    fun estimateDirectFreeSpots(
        area: MicroArea,
        activeSignals: List<DepartureSignal>,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val availPct = area.baselineAvailability.coerceIn(0, 100)
        val baseEstimate = when {
            availPct <= 0 -> 0
            availPct < 15 -> 1
            else -> (availPct / 10)
        }
        val whiteBonus = if (area.whiteLineSpots > 0) {
            ((area.whiteLineSpots.coerceAtMost(10) * availPct) / 100).coerceAtLeast(if (availPct >= 25) 1 else 0)
        } else {
            0
        }
        val liveSignalBoost = activeSignals.count { it.microAreaId == area.id && it.expiryEpochMs > nowMs }
        return (baseEstimate + whiteBonus + liveSignalBoost).coerceAtLeast(if (liveSignalBoost > 0) liveSignalBoost else 0)
    }

    fun computeSnapshot(
        context: Context,
        favorites: List<MicroArea>,
        candidateAreas: List<MicroArea>,
        activeSignals: List<DepartureSignal>,
        preferredFavoriteId: String? = null,
        nearbyRadiusMeters: Int = NEARBY_RADIUS_METERS,
        nowMs: Long = System.currentTimeMillis(),
        aiNextHourForecast: NextHourAiWidgetForecast? = null
    ): FavoriteParkingWidgetSnapshot {
        val selectedId = preferredFavoriteId ?: UserPreferencesManager.getPrimaryWidgetFavoriteId(context)
        val targetFav = favorites.firstOrNull { it.id == selectedId }
            ?: favorites.firstOrNull()

        val aiTargetAreaForecast = if (targetFav != null) {
            aiNextHourForecast?.areaForecasts?.firstOrNull { it.areaId == targetFav.id }
        } else null
        val aiPct = aiTargetAreaForecast?.predictedNextHourPercent ?: aiNextHourForecast?.predictedAvailabilityPercent
        val aiDelta = aiTargetAreaForecast?.deltaPercent ?: aiNextHourForecast?.deltaPercent ?: 0
        val aiLabel = aiNextHourForecast?.targetHourLabel ?: ""
        val aiSummary = aiNextHourForecast?.aiSummaryIt ?: ""

        if (targetFav == null) {
            return FavoriteParkingWidgetSnapshot(
                hasFavorite = false,
                favoriteAreaId = "",
                favoriteName = "Nessun preferito salvato",
                streetName = "Salva un parcheggio nell'app",
                nearbySpotsCount = 0,
                favoriteDirectSpotsCount = 0,
                nearbyAreasCount = 0,
                availabilityPercent = 0,
                isZtlActive = false,
                ztlLabel = "Seleziona preferito",
                monitoredFavoritesCount = 0,
                lastUpdatedEpochMs = nowMs,
                aiNextHourAvailabilityPercent = aiPct,
                aiNextHourDeltaPercent = aiDelta,
                aiNextHourLabel = aiLabel,
                aiNextHourSummary = aiSummary,
                isAiFirestoreBacked = aiNextHourForecast != null
            )
        }

        // Deduplicate candidate pool including targetFav itself so direct spots are never missed
        val poolById = linkedMapOf<String, MicroArea>()
        poolById[targetFav.id] = targetFav
        for (area in candidateAreas) {
            poolById.putIfAbsent(area.id, area)
        }
        for (fav in favorites) {
            poolById.putIfAbsent(fav.id, fav)
        }

        val nearbyAreas = poolById.values.filter { area ->
            area.id == targetFav.id ||
                ParkingNotificationService.calculateDistanceMeters(
                    targetFav.latitude,
                    targetFav.longitude,
                    area.latitude,
                    area.longitude
                ) <= nearbyRadiusMeters
        }

        val liveSignals = activeSignals.filter { it.expiryEpochMs > nowMs }
        val directSpots = estimateDirectFreeSpots(targetFav, liveSignals, nowMs)

        val nearbyAreaIds = nearbyAreas.map { it.id }.toSet()
        val areaSpotsSum = nearbyAreas.sumOf { estimateDirectFreeSpots(it, liveSignals, nowMs) }
        val orphanNearbySignals = liveSignals.count { sig ->
            !nearbyAreaIds.contains(sig.microAreaId) &&
                ParkingNotificationService.calculateDistanceMeters(
                    targetFav.latitude,
                    targetFav.longitude,
                    sig.latitude,
                    sig.longitude
                ) <= nearbyRadiusMeters
        }

        val totalNearbySpots = (areaSpotsSum + orphanNearbySignals).coerceAtLeast(directSpots)
        val monitoredCount = favorites.count {
            UserPreferencesManager.isAreaMonitoredForSpotRelease(context, it.id)
        }
        val isZtl = targetFav.isZtlBoundary || targetFav.isInsideZtl

        return FavoriteParkingWidgetSnapshot(
            hasFavorite = true,
            favoriteAreaId = targetFav.id,
            favoriteName = targetFav.name,
            streetName = targetFav.streetName,
            nearbySpotsCount = totalNearbySpots,
            favoriteDirectSpotsCount = directSpots,
            nearbyAreasCount = nearbyAreas.size,
            availabilityPercent = targetFav.baselineAvailability.coerceIn(0, 100),
            isZtlActive = isZtl,
            ztlLabel = if (isZtl) "ZTL Attiva" else "Fuori ZTL",
            monitoredFavoritesCount = monitoredCount,
            latitude = targetFav.latitude,
            longitude = targetFav.longitude,
            lastUpdatedEpochMs = nowMs,
            aiNextHourAvailabilityPercent = aiPct,
            aiNextHourDeltaPercent = aiDelta,
            aiNextHourLabel = aiLabel,
            aiNextHourSummary = aiSummary,
            isAiFirestoreBacked = aiNextHourForecast != null
        )
    }

    fun updateWidgetsWithState(
        context: Context,
        favorites: List<MicroArea>,
        candidateAreas: List<MicroArea>,
        activeSignals: List<DepartureSignal>,
        preferredFavoriteId: String? = null,
        aiNextHourForecast: NextHourAiWidgetForecast? = null
    ): FavoriteParkingWidgetSnapshot {
        val snapshot = computeSnapshot(
            context = context,
            favorites = favorites,
            candidateAreas = candidateAreas,
            activeSignals = activeSignals,
            preferredFavoriteId = preferredFavoriteId,
            aiNextHourForecast = aiNextHourForecast
        )
        UserPreferencesManager.saveWidgetSnapshot(context, snapshot)
        _snapshotFlow.value = snapshot
        FavoriteParkingAppWidgetProvider.updateAllWidgets(context, snapshot)
        return snapshot
    }

    suspend fun refreshFromDatabaseAndFirestore(context: Context): FavoriteParkingWidgetSnapshot {
        val nowMs = System.currentTimeMillis()
        val db = ParkingDatabase.getInstance(context)

        val roomFavEntities = try {
            db.favoriteParkingAreaDao().getAllFavorites().first()
        } catch (e: Exception) {
            emptyList()
        }

        val cachedAreas = try {
            db.microAreaDao().getAllCachedAreasSnapshot().map { it.toModel() }
        } catch (e: Exception) {
            emptyList()
        }

        val cachedSignals = try {
            db.departureSignalDao().getActiveCachedSignalsSnapshot(nowMs).map { it.toModel() }
        } catch (e: Exception) {
            emptyList()
        }

        val firestoreAvailById = try {
            val dbId = context.getString(R.string.firestore_database_id)
            val snap = FirebaseFirestore.getInstance(dbId)
                .collection("micro_areas")
                .get()
                .await()
            val map = mutableMapOf<String, Int>()
            for (doc in snap.documents) {
                val id = doc.getString("id") ?: doc.id
                val avail = doc.getLong("baselineAvailability")?.toInt()
                    ?: doc.getLong("currentAvailability")?.toInt()
                if (avail != null) {
                    map[id] = avail.coerceIn(0, 100)
                }
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }

        val areasWithCloud = cachedAreas.map { area ->
            val cloudAvail = firestoreAvailById[area.id]
            if (cloudAvail != null) area.copy(baselineAvailability = cloudAvail) else area
        }
        val cachedById = areasWithCloud.associateBy { it.id }

        val favoriteModels = roomFavEntities.map { fav ->
            val matchingArea = cachedById[fav.areaId]
            val avail = firestoreAvailById[fav.areaId]
                ?: matchingArea?.baselineAvailability
                ?: fav.baselineAvailability
            matchingArea?.copy(baselineAvailability = avail) ?: MicroArea(
                id = fav.areaId,
                name = fav.name,
                streetName = fav.streetName,
                latitude = fav.latitude,
                longitude = fav.longitude,
                distanceMeters = 300,
                radiusMeters = 50,
                baselineAvailability = avail,
                blueLineTariff = fav.blueLineTariff,
                whiteLineSpots = if (fav.blueLineTariff.contains("Gratis", ignoreCase = true) ||
                    fav.blueLineTariff.contains("Bianche", ignoreCase = true)
                ) 10 else 0,
                ztlZoneName = if (fav.isZtlBoundary) "Zona ZTL" else "Fuori ZTL",
                isZtlBoundary = fav.isZtlBoundary,
                cleaningSchedule = "",
                normX = 0.5f,
                normY = 0.5f,
                hasEvCharging = fav.hasEvCharging
            )
        }

        val targetPool = (favoriteModels + areasWithCloud).distinctBy { it.id }
        val aiNextHourForecast = try {
            val firestoreSync = FirestoreSyncManager.create(context)
            val (historicalMap, recordsCount) = firestoreSync.fetchHistoricalTrendsForNextHour(targetPool)
            GeminiParkingMlPredictor().predictNextHourAiFromFirestore(
                areas = targetPool,
                historicalByArea = historicalMap,
                activeSignals = cachedSignals,
                historicalRecordsCount = recordsCount
            )
        } catch (e: Exception) {
            Log.w(TAG, "Widget AI next-hour prediction fallback: ${e.message}")
            null
        }

        return updateWidgetsWithState(
            context = context,
            favorites = favoriteModels,
            candidateAreas = areasWithCloud,
            activeSignals = cachedSignals,
            aiNextHourForecast = aiNextHourForecast
        )
    }

    fun formatUpdatedTime(epochMs: Long): String {
        return try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
        } catch (e: Exception) {
            "Live"
        }
    }

    fun requestPinHomeWidget(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                if (appWidgetManager.isRequestPinAppWidgetSupported) {
                    val provider = ComponentName(context, FavoriteParkingAppWidgetProvider::class.java)
                    appWidgetManager.requestPinAppWidget(provider, null, null)
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to request pin app widget: ${e.message}")
            false
        }
    }
}
