package com.example.data.firestore

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MicroArea
import com.example.data.model.ParkingHazardReport
import com.example.data.model.UserProfile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

@Keep
@IgnoreExtraProperties
data class FirestoreFavoriteSpot(
    val areaId: String = "",
    val name: String = "",
    val streetName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val tariff: String = "1,50 €/h",
    val baselineAvailability: Int = 65,
    val alertThresholdPercent: Int = 50,
    val alertsEnabled: Boolean = true,
    val hasEvCharging: Boolean = false,
    @get:PropertyName("isZtlBoundary")
    @PropertyName("isZtlBoundary")
    val isZtlBoundary: Boolean = false,
    @get:PropertyName("isPinnedQuickAccess")
    @PropertyName("isPinnedQuickAccess")
    val isPinnedQuickAccess: Boolean = false,
    val savedAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    fun toMicroArea(): MicroArea {
        val cleanName = name.trim().ifBlank { "Parcheggio Salvato" }
        val cleanStreet = streetName.trim().ifBlank { cleanName }
        val isFree = tariff.contains("Grat", ignoreCase = true) || tariff.contains("Bianch", ignoreCase = true)
        return MicroArea(
            id = areaId,
            name = cleanName,
            streetName = cleanStreet,
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0),
            distanceMeters = 320,
            radiusMeters = 50,
            baselineAvailability = baselineAvailability.coerceIn(0, 100),
            blueLineTariff = tariff.ifBlank { "1,50 €/h" },
            whiteLineSpots = if (isFree) 12 else 0,
            ztlZoneName = if (isZtlBoundary) "Zona ZTL" else "Fuori ZTL",
            isZtlBoundary = isZtlBoundary,
            cleaningSchedule = "Verifica segnaletica locale",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = hasEvCharging
        )
    }
}

class FirestoreSyncManager(
    private val firestore: FirebaseFirestore
) {
    constructor(context: Context) : this(create(context).firestore)
    companion object {
        private const val TAG = "FirestoreSyncManager"

        fun create(context: Context): FirestoreSyncManager {
            val databaseId = try {
                context.getString(R.string.firestore_database_id)
            } catch (_: Exception) {
                ""
            }
            if (databaseId.isBlank() || databaseId == "(default)") {
                throw IllegalStateException("Named Firestore database ID (R.string.firestore_database_id) is missing.")
            }
            return FirestoreSyncManager(FirebaseFirestore.getInstance(databaseId))
        }
    }

    private fun handleFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        Log.e(
            TAG,
            "Firestore Error [${operationType.name}] at '$path': ${error.message}"
        )
    }

    /**
     * Persists user profile, points, vehicle data, favorite areas and FCM threshold in Cloud Firestore.
     */
    suspend fun saveUserProfile(profile: UserProfile, uid: String): Result<Unit> {
        val docPath = "users/$uid"
        return try {
            val data = hashMapOf<String, Any>(
                "userId" to uid,
                "email" to profile.email,
                "displayName" to profile.username,
                "points" to profile.points,
                "karmaScore" to profile.karmaScore,
                "levelRank" to profile.levelRank,
                "licensePlate" to profile.licensePlate,
                "vehicleModel" to profile.vehicleModel,
                "vehiclePermit" to profile.vehiclePermit.name,
                "favoriteAreaIds" to profile.favoriteAreaIds.toList(),
                "favoriteAvailabilityAlertsEnabled" to profile.favoriteAvailabilityAlertsEnabled,
                "favoriteAvailabilityAlertThreshold" to profile.favoriteAvailabilityAlertThreshold.coerceIn(20, 95),
                "ecoPoints" to profile.ecoPoints,
                "lowCongestionChoicesCount" to profile.lowCongestionChoicesCount,
                "bikeUsageCount" to profile.bikeUsageCount,
                "publicTransitCount" to profile.publicTransitCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            firestore.collection("users").document(uid)
                .set(data, SetOptions.merge())
                .await()

            // Also update public leaderboard entry
            syncLeaderboardEntry(
                userId = uid,
                displayName = profile.username,
                points = profile.points,
                karmaScore = profile.karmaScore,
                badgeTitle = profile.badges.firstOrNull { it.isUnlocked }?.title ?: "Driver Globale",
                ecoPoints = profile.ecoPoints,
                lowCongestionChoicesCount = profile.lowCongestionChoicesCount,
                bikeUsageCount = profile.bikeUsageCount,
                publicTransitCount = profile.publicTransitCount
            )

            Log.d(TAG, "Saved profile to Cloud Firestore for user: $uid")
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Syncs a specific favorite spot to /users/{userId}/favorites/{areaId}, matching firestore.rules validation.
     */
    suspend fun syncFavorite(
        userId: String,
        area: MicroArea,
        isFavorite: Boolean,
        alertThresholdPercent: Int = 50,
        alertsEnabled: Boolean = true,
        isPinnedQuickAccess: Boolean = false
    ): Result<Unit> {
        val docPath = "users/$userId/favorites/${area.id}"
        return try {
            val favRef = firestore.collection("users").document(userId)
                .collection("favorites").document(area.id)

            if (isFavorite) {
                val safeName = area.name.trim().ifBlank { "Parcheggio Salvato" }.take(120)
                val safeStreet = area.streetName.trim().take(200)
                val safeTariff = area.blueLineTariff.trim().ifBlank { "1,50 €/h" }.take(80)
                val data = hashMapOf<String, Any>(
                    "areaId" to area.id,
                    "name" to safeName,
                    "streetName" to safeStreet,
                    "latitude" to area.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to area.longitude.coerceIn(-180.0, 180.0),
                    "tariff" to safeTariff,
                    "baselineAvailability" to area.baselineAvailability.coerceIn(0, 100),
                    "alertThresholdPercent" to alertThresholdPercent.coerceIn(20, 95),
                    "alertsEnabled" to alertsEnabled,
                    "hasEvCharging" to area.hasEvCharging,
                    "isZtlBoundary" to (area.isZtlBoundary || area.isInsideZtl),
                    "isPinnedQuickAccess" to isPinnedQuickAccess,
                    "savedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                favRef.set(data, SetOptions.merge()).await()
            } else {
                favRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, if (isFavorite) OperationType.WRITE else OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Observes the user's saved favorite parking spots with full metadata in real time from Cloud Firestore.
     */
    fun observeFavoriteSpots(userId: String): Flow<List<FirestoreFavoriteSpot>> = callbackFlow {
        val colPath = "users/$userId/favorites"
        val colRef = firestore.collection("users").document(userId).collection("favorites")
        val registration = colRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, colPath)
                return@addSnapshotListener
            }
            val spots = snapshot?.documents?.mapNotNull { doc ->
                try {
                    val areaId = doc.getString("areaId")?.takeIf { it.isNotBlank() } ?: doc.id
                    val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val streetName = doc.getString("streetName") ?: ""
                    val lat = doc.getDouble("latitude") ?: return@mapNotNull null
                    val lng = doc.getDouble("longitude") ?: return@mapNotNull null
                    val tariff = doc.getString("tariff") ?: "1,50 €/h"
                    val baseline = (doc.getLong("baselineAvailability")?.toInt() ?: 65).coerceIn(0, 100)
                    val threshold = (doc.getLong("alertThresholdPercent")?.toInt() ?: 50).coerceIn(20, 95)
                    val alertsEnabled = doc.getBoolean("alertsEnabled") ?: true
                    val hasEv = doc.getBoolean("hasEvCharging") ?: false
                    val isZtl = doc.getBoolean("isZtlBoundary") ?: false
                    val isPinned = doc.getBoolean("isPinnedQuickAccess") ?: false
                    val savedMs = doc.getTimestamp("savedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toDate()?.time ?: System.currentTimeMillis()
                    val updatedMs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toDate()?.time ?: savedMs
                    FirestoreFavoriteSpot(
                        areaId = areaId,
                        name = name,
                        streetName = streetName,
                        latitude = lat,
                        longitude = lng,
                        tariff = tariff,
                        baselineAvailability = baseline,
                        alertThresholdPercent = threshold,
                        alertsEnabled = alertsEnabled,
                        hasEvCharging = hasEv,
                        isZtlBoundary = isZtl,
                        isPinnedQuickAccess = isPinned,
                        savedAtEpochMs = savedMs,
                        updatedAtEpochMs = updatedMs
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
            trySend(spots)
        }
        awaitClose { registration.remove() }
    }

    /**
     * Observes the user's saved favorite IDs in real time from Firestore.
     */
    fun observeFavorites(userId: String): Flow<Set<String>> = callbackFlow {
        val colRef = firestore.collection("users").document(userId).collection("favorites")
        val registration = colRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "users/$userId/favorites")
                return@addSnapshotListener
            }
            val ids = snapshot?.documents?.mapNotNull { it.id }?.toSet() ?: emptySet()
            trySend(ids)
        }
        awaitClose { registration.remove() }
    }

    /**
     * Updates the favorite availability alert threshold and toggle on /users/{userId} and all /favorites docs.
     */
    suspend fun syncFavoriteAlertThreshold(
        userId: String,
        favoriteIds: Collection<String>,
        thresholdPercent: Int,
        alertsEnabled: Boolean
    ): Result<Unit> {
        val clamped = thresholdPercent.coerceIn(20, 95)
        val userPath = "users/$userId"
        return try {
            val batch = firestore.batch()
            val userRef = firestore.collection("users").document(userId)
            batch.set(
                userRef,
                mapOf(
                    "userId" to userId,
                    "favoriteAvailabilityAlertThreshold" to clamped,
                    "favoriteAvailabilityAlertsEnabled" to alertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            favoriteIds.take(400).forEach { favId ->
                if (favId.isNotBlank() && !favId.contains("/")) {
                    val favRef = userRef.collection("favorites").document(favId)
                    batch.update(
                        favRef,
                        mapOf(
                            "alertThresholdPercent" to clamped,
                            "alertsEnabled" to alertsEnabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            // If any favorite doc did not yet exist on server, fall back to updating user profile alone
            try {
                firestore.collection("users").document(userId).set(
                    mapOf(
                        "userId" to userId,
                        "favoriteAvailabilityAlertThreshold" to clamped,
                        "favoriteAvailabilityAlertsEnabled" to alertsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
                Result.success(Unit)
            } catch (inner: Exception) {
                handleFirestoreError(inner, OperationType.UPDATE, userPath)
                Result.failure(inner)
            }
        }
    }

    /**
     * Registers or updates the Android device FCM token and user notification threshold at
     * /users/{userId}/fcm_tokens/{tokenId} for server-side Cloud Messaging delivery.
     */
    suspend fun registerFcmToken(
        userId: String,
        token: String,
        thresholdPercent: Int,
        alertsEnabled: Boolean,
        favoriteAreaIds: Set<String> = emptySet(),
        tokenId: String = "android_primary"
    ): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length < 10) {
            return Result.failure(IllegalArgumentException("Invalid FCM token length"))
        }
        val docPath = "users/$userId/fcm_tokens/$tokenId"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to userId,
                "token" to cleanToken.take(4096),
                "platform" to "android",
                "alertThresholdPercent" to thresholdPercent.coerceIn(20, 95),
                "alertsEnabled" to alertsEnabled,
                "favoriteAreaIds" to favoriteAreaIds.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(userId)
                .collection("fcm_tokens").document(tokenId)
                .set(payload, SetOptions.merge())
                .await()
            Log.d(TAG, "Registered FCM token in Cloud Firestore at $docPath")
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Observes live availability snapshots published under /micro_areas in Cloud Firestore.
     */
    fun observeMicroAreasLiveAvailability(): Flow<Map<String, Int>> = callbackFlow {
        val colPath = "micro_areas"
        val registration = firestore.collection("micro_areas")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, colPath)
                    return@addSnapshotListener
                }
                val availMap = mutableMapOf<String, Int>()
                snapshot?.documents?.forEach { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val pct = doc.getLong("baselineAvailability")?.toInt()
                        ?: doc.getLong("currentAvailability")?.toInt()
                    if (pct != null) {
                        availMap[id] = pct.coerceIn(0, 100)
                    }
                }
                if (availMap.isNotEmpty()) {
                    trySend(availMap)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun syncLeaderboardEntry(entry: LeaderboardEntry): Result<Unit> {
        return syncLeaderboardEntry(
            userId = entry.userId,
            displayName = entry.username,
            points = entry.points,
            karmaScore = entry.karmaScore,
            badgeTitle = entry.badgeTitle,
            ecoPoints = entry.ecoPoints,
            lowCongestionChoicesCount = entry.lowCongestionChoicesCount,
            bikeUsageCount = entry.bikeUsageCount,
            publicTransitCount = entry.publicTransitCount
        )
    }

    /**
     * Updates or creates the user's public entry on the global leaderboard.
     */
    suspend fun syncLeaderboardEntry(
        userId: String,
        displayName: String,
        points: Int,
        karmaScore: Int,
        badgeTitle: String,
        ecoPoints: Int = 0,
        lowCongestionChoicesCount: Int = 0,
        bikeUsageCount: Int = 0,
        publicTransitCount: Int = 0
    ): Result<Unit> {
        return try {
            val entry = hashMapOf(
                "userId" to userId,
                "displayName" to displayName,
                "points" to points,
                "karmaScore" to karmaScore,
                "badgeTitle" to badgeTitle,
                "ecoPoints" to ecoPoints,
                "lowCongestionChoicesCount" to lowCongestionChoicesCount,
                "bikeUsageCount" to bikeUsageCount,
                "publicTransitCount" to publicTransitCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("leaderboard").document(userId)
                .set(entry, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync leaderboard: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Observes real-time Community Leaderboard.
     */
    fun observeLeaderboard(currentUserId: String?): Flow<List<LeaderboardEntry>> = callbackFlow {
        val query = firestore.collection("leaderboard")
            .orderBy("points", Query.Direction.DESCENDING)
            .limit(20)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Leaderboard query error: ${error.message}")
                return@addSnapshotListener
            }
            val entries = mutableListOf<LeaderboardEntry>()
            var rank = 1
            snapshot?.documents?.forEach { doc ->
                val uid = doc.getString("userId") ?: doc.id
                val name = doc.getString("displayName") ?: "Driver #${rank}"
                val pts = (doc.getLong("points") ?: 0L).toInt()
                val karma = (doc.getLong("karmaScore") ?: 80L).toInt()
                val badge = doc.getString("badgeTitle") ?: "Global Scout"
                val ecoPts = (doc.getLong("ecoPoints") ?: 0L).toInt()
                val lowCong = (doc.getLong("lowCongestionChoicesCount") ?: 0L).toInt()
                val bikeCnt = (doc.getLong("bikeUsageCount") ?: 0L).toInt()
                val transitCnt = (doc.getLong("publicTransitCount") ?: 0L).toInt()
                entries.add(
                    LeaderboardEntry(
                        userId = uid,
                        username = name,
                        points = pts,
                        karmaScore = karma,
                        rank = rank++,
                        badgeTitle = badge,
                        isCurrentUser = currentUserId != null && currentUserId == uid,
                        ecoPoints = ecoPts,
                        lowCongestionChoicesCount = lowCong,
                        bikeUsageCount = bikeCnt,
                        publicTransitCount = transitCnt
                    )
                )
            }
            trySend(entries)
        }
        awaitClose { registration.remove() }
    }

    /**
     * Listens in real time to the user's Cloud Firestore profile document.
     */
    fun observeUserProfile(uid: String): Flow<Map<String, Any>?> = callbackFlow {
        val docRef = firestore.collection("users").document(uid)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen failed for user profile: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                trySend(snapshot.data)
            } else {
                trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Records a crowd-sourced parking report in Firestore with user provenance
     * (including 'Report Full' / occupancy status updates).
     */
    suspend fun recordParkingReport(
        userId: String,
        userEmail: String,
        areaId: String,
        areaName: String,
        actionType: String = "DEPARTURE_SIGNAL",
        departureMinutes: Int = 0,
        latitude: Double = 0.0,
        longitude: Double = 0.0,
        userName: String = "Driver",
        reportId: String = java.util.UUID.randomUUID().toString(),
        reportedAvailabilityPercent: Int? = null
    ): Result<Unit> {
        return try {
            val report = hashMapOf<String, Any>(
                "reportId" to reportId,
                "userId" to userId,
                "userEmail" to userEmail,
                "userName" to userName,
                "areaId" to areaId,
                "areaName" to areaName,
                "latitude" to latitude,
                "longitude" to longitude,
                "departureMinutes" to departureMinutes,
                "actionType" to actionType,
                "createdAt" to FieldValue.serverTimestamp(),
                "status" to "ACTIVE"
            )
            if (reportedAvailabilityPercent != null) {
                report["reportedAvailabilityPercent"] = reportedAvailabilityPercent.coerceIn(0, 100)
            }
            firestore.collection("parking_reports").document(reportId)
                .set(report, SetOptions.merge())
                .await()

            // Write tamper-proof audit log entry
            val auditLog = hashMapOf(
                "logId" to reportId,
                "userId" to userId,
                "userEmail" to userEmail,
                "action" to "SUBMIT_PARKING_REPORT",
                "targetAreaId" to areaId,
                "timestamp" to FieldValue.serverTimestamp()
            )
            firestore.collection("security_audit_logs").document(reportId)
                .set(auditLog)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record parking report in Firestore: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Observes recent crowd-sourced occupancy status updates ('OCCUPANCY_FULL', 'OCCUPANCY_MODERATE',
     * 'OCCUPANCY_FREE') published to /parking_reports in Cloud Firestore for live map updates.
     */
    fun observeRecentOccupancyReports(): Flow<List<com.example.data.model.CrowdSourcedVacancyReport>> = callbackFlow {
        val query = firestore.collection("parking_reports")
            .limit(60)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen to crowd-sourced occupancy reports failed: ${error.message}")
                return@addSnapshotListener
            }
            val now = System.currentTimeMillis()
            val cutoffMs = now - (60L * 60_000L) // Active 60-minute real-time window
            val rawReports = snapshot?.documents?.mapNotNull { doc ->
                try {
                    val actionType = doc.getString("actionType") ?: return@mapNotNull null
                    val status = when (actionType) {
                        "OCCUPANCY_FULL" -> com.example.data.model.ParkingOccupancyStatus.FULL
                        "OCCUPANCY_MODERATE" -> com.example.data.model.ParkingOccupancyStatus.MODERATE
                        "OCCUPANCY_FREE" -> com.example.data.model.ParkingOccupancyStatus.FREE
                        else -> return@mapNotNull null
                    }
                    val areaId = doc.getString("areaId") ?: return@mapNotNull null
                    val areaName = doc.getString("areaName") ?: "Parcheggio"
                    val createdTs = doc.getTimestamp("createdAt")?.toDate()?.time ?: now
                    if (createdTs < cutoffMs) return@mapNotNull null
                    val pct = (doc.getLong("reportedAvailabilityPercent")?.toInt())
                        ?: status.availabilityPercent
                    val reporter = doc.getString("userName") ?: "Community"
                    com.example.data.model.CrowdSourcedVacancyReport(
                        areaId = areaId,
                        areaName = areaName,
                        status = status,
                        reportedAvailabilityPercent = pct.coerceIn(0, 100),
                        reportCount = 1,
                        fullReportCount = if (status == com.example.data.model.ParkingOccupancyStatus.FULL) 1 else 0,
                        reporterName = reporter,
                        timestampEpochMs = createdTs,
                        isCloudSynced = true
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()

            val aggregated = rawReports
                .groupBy { it.areaId }
                .values
                .map { group ->
                    val latest = group.maxByOrNull { it.timestampEpochMs } ?: group.first()
                    latest.copy(
                        reportCount = group.size,
                        fullReportCount = group.count { it.status == com.example.data.model.ParkingOccupancyStatus.FULL }
                    )
                }
            trySend(aggregated)
        }
        awaitClose { registration.remove() }
    }

    /**
     * Observes real-time departure signals published to /parking_reports in Cloud Firestore
     * so users monitoring a saved parking area receive instant push alerts when a spot frees up.
     */
    fun observeRecentDepartureSignals(): Flow<List<com.example.data.model.DepartureSignal>> = callbackFlow {
        val query = firestore.collection("parking_reports")
            .whereEqualTo("actionType", "DEPARTURE_SIGNAL")
            .limit(40)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen to parking_reports failed: ${error.message}")
                return@addSnapshotListener
            }
            val now = System.currentTimeMillis()
            val signals = snapshot?.documents?.mapNotNull { doc ->
                try {
                    val areaId = doc.getString("areaId") ?: return@mapNotNull null
                    val areaName = doc.getString("areaName") ?: "Parcheggio Salvato"
                    val lat = doc.getDouble("latitude") ?: 0.0
                    val lng = doc.getDouble("longitude") ?: 0.0
                    val mins = (doc.getLong("departureMinutes") ?: 5L).toInt().coerceIn(1, 60)
                    val createdTs = doc.getTimestamp("createdAt")?.toDate()?.time ?: now
                    val expiryTs = createdTs + mins * 60_000L
                    if (expiryTs <= now) return@mapNotNull null
                    com.example.data.model.DepartureSignal(
                        id = doc.getString("reportId") ?: doc.id,
                        microAreaId = areaId,
                        microAreaName = areaName,
                        streetName = areaName,
                        latitude = lat,
                        longitude = lng,
                        createdEpochMs = createdTs,
                        expiryEpochMs = expiryTs,
                        userReliabilityPercent = 90,
                        feedbackFoundCount = 1,
                        feedbackNotFoundCount = 0,
                        isUserSubmitted = false
                    )
                } catch (_: Exception) {
                    null
                }
            } ?: emptyList()
            trySend(signals)
        }
        awaitClose { registration.remove() }
    }

    /**
     * Stores a parking hazard report (blocked access, temporary construction, cleaning, etc.) in Firestore.
     */
    suspend fun recordParkingHazardReport(hazard: ParkingHazardReport): Result<Unit> {
        return try {
            firestore.collection("parking_hazard_reports")
                .document(hazard.id)
                .set(hazard.toFirestoreMap(), SetOptions.merge())
                .await()

            // Also register in tamper-proof audit log
            val auditLog = hashMapOf(
                "logId" to hazard.id,
                "userId" to hazard.userId,
                "userEmail" to hazard.userEmail,
                "action" to "REPORT_HAZARD_${hazard.hazardType.name}",
                "targetAreaId" to hazard.microAreaId,
                "timestamp" to FieldValue.serverTimestamp()
            )
            firestore.collection("security_audit_logs").document(hazard.id)
                .set(auditLog)
                .await()

            Log.d(TAG, "Successfully recorded hazard report in Firestore: ${hazard.id} (${hazard.hazardType})")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record hazard report in Firestore: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Observes real-time parking hazard reports from Cloud Firestore.
     */
    fun observeParkingHazards(): Flow<List<ParkingHazardReport>> = callbackFlow {
        val collection = firestore.collection("parking_hazard_reports")
        val registration = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen failed for parking hazards: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { ParkingHazardReport.fromFirestoreMap(it) }
                }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Records immutable audit log for community spot verifications / feedback.
     */
    suspend fun recordFeedbackAudit(
        userId: String,
        userEmail: String,
        signalId: String,
        feedbackType: String,
        feedbackId: String = java.util.UUID.randomUUID().toString()
    ): Result<Unit> {
        return try {
            val auditLog = hashMapOf(
                "logId" to feedbackId,
                "userId" to userId,
                "userEmail" to userEmail,
                "action" to "VERIFY_SIGNAL_$feedbackType",
                "targetSignalId" to signalId,
                "timestamp" to FieldValue.serverTimestamp()
            )
            firestore.collection("security_audit_logs").document(feedbackId)
                .set(auditLog)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to record feedback audit in Firestore: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Persists a multi-turn chat message to Firestore under /users/{userId}/chat_history/{messageId}.
     */
    suspend fun saveChatMessage(userId: String, message: com.example.data.model.GeminiChatMessage): Result<Unit> {
        return try {
            val docData = hashMapOf(
                "id" to message.id,
                "sender" to message.sender.name.lowercase(),
                "text" to message.text,
                "timestamp" to message.timestamp,
                "modelUsed" to message.modelUsed,
                "isMapsGrounded" to message.isMapsGrounded,
                "isSearchGrounded" to message.isSearchGrounded,
                "groundingSources" to message.groundingSources,
                "createdAt" to FieldValue.serverTimestamp()
            )

            firestore.collection("users").document(userId)
                .collection("chat_history").document(message.id)
                .set(docData, SetOptions.merge())
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save chat message to Firestore: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Observes real-time multi-turn conversation history for the authenticated user from Firestore.
     */
    fun observeChatHistory(userId: String): Flow<List<com.example.data.model.GeminiChatMessage>> = callbackFlow {
        val query = firestore.collection("users").document(userId)
            .collection("chat_history")
            .orderBy("timestamp", Query.Direction.ASCENDING)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen to chat_history failed: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val messages = snapshot.documents.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: doc.id
                        val senderStr = doc.getString("sender") ?: "user"
                        val sender = if (senderStr.equals("model", ignoreCase = true)) {
                            com.example.data.model.GeminiChatSender.MODEL
                        } else {
                            com.example.data.model.GeminiChatSender.USER
                        }
                        val text = doc.getString("text") ?: ""
                        val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                        val modelUsed = doc.getString("modelUsed") ?: "gemini-3.8-flash"
                        val isMapsGrounded = doc.getBoolean("isMapsGrounded") ?: false
                        val isSearchGrounded = doc.getBoolean("isSearchGrounded") ?: false
                        @Suppress("UNCHECKED_CAST")
                        val sources = (doc.get("groundingSources") as? List<String>) ?: emptyList()

                        com.example.data.model.GeminiChatMessage(
                            id = id,
                            sender = sender,
                            text = text,
                            timestamp = timestamp,
                            modelUsed = modelUsed,
                            isMapsGrounded = isMapsGrounded,
                            isSearchGrounded = isSearchGrounded,
                            groundingSources = sources
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                trySend(messages)
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Deletes all stored chat history for the authenticated user.
     */
    suspend fun clearChatHistory(userId: String): Result<Unit> {
        return try {
            val docs = firestore.collection("users").document(userId)
                .collection("chat_history")
                .get()
                .await()

            val batch = firestore.batch()
            for (doc in docs) {
                batch.delete(doc.reference)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear chat history: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Observes historical municipal parking tariffs in real-time from Cloud Firestore (/parking_tariff_history).
     * Falls back seamlessly to bundled Roman standards if network is offline or collection is empty.
     */
    fun observeHistoricalTariffs(): Flow<List<com.example.data.model.HistoricalTariffRecord>> = callbackFlow {
        val query = firestore.collection("parking_tariff_history")
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen to parking_tariff_history failed: ${error.message}")
                trySend(com.example.util.ParkingPriceEstimator.DEFAULT_HISTORICAL_TARIFFS)
                return@addSnapshotListener
            }
            if (snapshot != null && !snapshot.isEmpty) {
                val records = snapshot.documents.mapNotNull { doc ->
                    try {
                        com.example.data.model.HistoricalTariffRecord(
                            id = doc.getString("id") ?: doc.id,
                            zoneId = doc.getString("zoneId") ?: "",
                            zoneName = doc.getString("zoneName") ?: "",
                            streetPattern = doc.getString("streetPattern") ?: "",
                            hourlyRateEur = doc.getDouble("hourlyRateEur") ?: 1.50,
                            discount4HoursRateEur = doc.getDouble("discount4HoursRateEur") ?: 4.00,
                            dailyMaxEur = doc.getDouble("dailyMaxEur") ?: 12.00,
                            freeStartTime = doc.getString("freeStartTime") ?: "20:00",
                            freeEndTime = doc.getString("freeEndTime") ?: "08:00",
                            freeSundaysAndHolidays = doc.getBoolean("freeSundaysAndHolidays") ?: true,
                            evDiscountPercent = doc.getLong("evDiscountPercent")?.toInt() ?: 100,
                            historicalAverageHourEur = doc.getDouble("historicalAverageHourEur") ?: 1.45,
                            peakHourMultiplier = doc.getDouble("peakHourMultiplier") ?: 1.15,
                            recordedYear = doc.getLong("recordedYear")?.toInt() ?: 2026,
                            fineRiskPerOverstayHourEur = doc.getDouble("fineRiskPerOverstayHourEur") ?: 42.00,
                            notes = doc.getString("notes") ?: ""
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                trySend(if (records.isNotEmpty()) records else com.example.util.ParkingPriceEstimator.DEFAULT_HISTORICAL_TARIFFS)
            } else {
                trySend(com.example.util.ParkingPriceEstimator.DEFAULT_HISTORICAL_TARIFFS)
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Persists a calculated parking price estimate to the authenticated user's private collection in Firestore.
     */
    suspend fun savePriceEstimate(userId: String, estimate: com.example.data.model.PriceEstimateResult): Result<Unit> {
        return try {
            val docId = "est_${System.currentTimeMillis()}_${estimate.areaId.take(12)}"
            val data = hashMapOf(
                "id" to docId,
                "areaId" to estimate.areaId,
                "areaName" to estimate.areaName,
                "streetName" to estimate.streetName,
                "totalDurationMinutes" to estimate.totalDurationMinutes,
                "projectedCostEur" to estimate.projectedCostEur,
                "effectivePaidHours" to estimate.effectivePaidHours,
                "appliedHourlyRateEur" to estimate.appliedHourlyRateEur,
                "historicalAverageCostEur" to estimate.historicalAverageCostEur,
                "savingsEur" to estimate.savingsEur,
                "suggestedTicketType" to estimate.suggestedTicketType,
                "timestampEpochMs" to estimate.calculatedAtEpochMs,
                "createdAt" to FieldValue.serverTimestamp()
            )

            firestore.collection("users").document(userId)
                .collection("price_estimates").document(docId)
                .set(data, SetOptions.merge())
                .await()

            Log.d(TAG, "Saved price estimate to Firestore for user $userId: $docId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save price estimate: ${e.message}")
            Result.failure(e)
        }
    }

    private fun parseHistoricalDocument(
        doc: com.google.firebase.firestore.DocumentSnapshot,
        area: com.example.data.model.MicroArea,
        baseline: com.example.data.model.AreaHistoricalAvailability
    ): com.example.data.model.AreaHistoricalAvailability {
        @Suppress("UNCHECKED_CAST")
        val rawRecords = doc.get("hourlyRecords") as? List<Map<String, Any>>
        val parsedRecords = rawRecords?.mapNotNull { map ->
            try {
                val h = (map["hourOfDay"] as? Number)?.toInt() ?: 0
                val vac = (map["vacancyRatePercent"] as? Number)?.toInt() ?: 50
                val turnover = map["turnoverRate"] as? String ?: "Regolare"
                val congestion = map["congestionLevel"] as? String ?: "Moderata"
                val isPeak = map["isPeakDifficulty"] as? Boolean ?: (vac <= 22)
                val isOpt = map["isOptimalWindow"] as? Boolean ?: (vac >= 60)
                com.example.data.model.HourlyVacancyRecord(
                    hourOfDay = h,
                    hourLabel = String.format(java.util.Locale.ITALY, "%02d:00", h),
                    vacancyRatePercent = vac,
                    turnoverRate = turnover,
                    congestionLevel = congestion,
                    isPeakDifficulty = isPeak,
                    isOptimalWindow = isOpt
                )
            } catch (_: Exception) {
                null
            }
        } ?: baseline.hourlyRecords

        val currentH = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Rome"))
            .get(java.util.Calendar.HOUR_OF_DAY)
        val currentVac = parsedRecords.find { it.hourOfDay == currentH }?.vacancyRatePercent
            ?: ((doc.getLong("currentVacancyRate")?.toInt()) ?: baseline.currentVacancyRate)

        return com.example.data.model.AreaHistoricalAvailability(
            areaId = area.id,
            areaName = doc.getString("areaName") ?: area.name,
            streetName = doc.getString("streetName") ?: area.streetName,
            currentHour = currentH,
            currentVacancyRate = currentVac,
            currentCongestionLevel = doc.getString("currentCongestionLevel") ?: baseline.currentCongestionLevel,
            peakDifficultyWindow = doc.getString("peakDifficultyWindow") ?: baseline.peakDifficultyWindow,
            optimalParkingWindow = doc.getString("optimalParkingWindow") ?: baseline.optimalParkingWindow,
            hourlyRecords = parsedRecords,
            sampleWeeksAnalyzed = doc.getLong("sampleWeeksAnalyzed")?.toInt() ?: 14,
            dataSource = "Cloud Firestore (/parking_historical_trends)",
            lastUpdatedEpochMs = doc.getLong("lastUpdatedEpochMs") ?: System.currentTimeMillis()
        )
    }

    /**
     * Observes all /parking_historical_trends documents in Cloud Firestore for the 2-hour predictive occupancy layer.
     */
    fun observeAllHistoricalTrends(
        areas: List<com.example.data.model.MicroArea>
    ): Flow<Map<String, com.example.data.model.AreaHistoricalAvailability>> = callbackFlow {
        val baselines = areas.associate { area ->
            area.id to com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
        }
        trySend(baselines)

        val registration = firestore.collection("parking_historical_trends")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen to /parking_historical_trends failed: ${error.message}")
                    trySend(baselines)
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    trySend(baselines)
                    return@addSnapshotListener
                }
                val docsById = snapshot.documents.associateBy { it.id }
                val merged = areas.associate { area ->
                    val baseline = baselines[area.id]
                        ?: com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
                    val doc = docsById[area.id]
                    val parsed = if (doc != null && doc.exists()) {
                        try {
                            parseHistoricalDocument(doc, area, baseline)
                        } catch (_: Exception) {
                            baseline
                        }
                    } else {
                        baseline
                    }
                    area.id to parsed
                }
                trySend(merged)
            }

        awaitClose { registration.remove() }
    }

    /**
     * Observes real-time historical availability and typical vacancy trends from Cloud Firestore
     * (/parking_historical_trends/{areaId}).
     * Falls back to calibrated empirical baseline if offline or document not yet created.
     */
    fun observeHistoricalAvailability(area: com.example.data.model.MicroArea): Flow<com.example.data.model.AreaHistoricalAvailability> = callbackFlow {
        val docRef = firestore.collection("parking_historical_trends").document(area.id)
        val baseline = com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)

        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Listen to parking_historical_trends/${area.id} failed: ${error.message}")
                trySend(baseline)
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                try {
                    trySend(parseHistoricalDocument(snapshot, area, baseline))
                } catch (e: Exception) {
                    Log.w(TAG, "Error parsing Firestore historical availability for ${area.id}: ${e.message}")
                    trySend(baseline)
                }
            } else {
                // Emit baseline and attempt to seed Firestore document asynchronously
                trySend(baseline)
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    try {
                        seedHistoricalAvailabilityIfMissing(area, baseline)
                    } catch (e: Exception) {
                        Log.d(TAG, "Seed historical availability skipped: ${e.message}")
                    }
                }
            }
        }

        awaitClose { registration.remove() }
    }

    /**
     * Seeds initial historical availability document in Cloud Firestore if missing.
     */
    suspend fun seedHistoricalAvailabilityIfMissing(
        area: com.example.data.model.MicroArea,
        baseline: com.example.data.model.AreaHistoricalAvailability = com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
    ) {
        try {
            val docRef = firestore.collection("parking_historical_trends").document(area.id)
            val doc = docRef.get().await()
            if (!doc.exists()) {
                val recordsList = baseline.hourlyRecords.map { r ->
                    mapOf(
                        "hourOfDay" to r.hourOfDay,
                        "hourLabel" to r.hourLabel,
                        "vacancyRatePercent" to r.vacancyRatePercent,
                        "turnoverRate" to r.turnoverRate,
                        "congestionLevel" to r.congestionLevel,
                        "isPeakDifficulty" to r.isPeakDifficulty,
                        "isOptimalWindow" to r.isOptimalWindow
                    )
                }
                val payload = hashMapOf(
                    "areaId" to baseline.areaId,
                    "areaName" to baseline.areaName,
                    "streetName" to baseline.streetName,
                    "currentHour" to baseline.currentHour,
                    "currentVacancyRate" to baseline.currentVacancyRate,
                    "currentCongestionLevel" to baseline.currentCongestionLevel,
                    "peakDifficultyWindow" to baseline.peakDifficultyWindow,
                    "optimalParkingWindow" to baseline.optimalParkingWindow,
                    "sampleWeeksAnalyzed" to baseline.sampleWeeksAnalyzed,
                    "hourlyRecords" to recordsList,
                    "lastUpdatedEpochMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload, SetOptions.merge()).await()
                Log.d(TAG, "Seeded Firestore historical availability for ${area.id}")
            }
        } catch (e: Exception) {
            Log.d(TAG, "seedHistoricalAvailabilityIfMissing error: ${e.message}")
        }
    }

    /**
     * Fetches historical parking trends from Cloud Firestore (/parking_historical_trends) for the given areas
     * to power the main-screen AI next-hour prediction widget and home screen AppWidget.
     * Returns a Pair of (trendsMapByAreaId, totalHistoricalRecordsAnalyzed).
     */
    suspend fun fetchHistoricalTrendsForNextHour(
        areas: List<com.example.data.model.MicroArea>
    ): Pair<Map<String, com.example.data.model.AreaHistoricalAvailability>, Int> {
        if (areas.isEmpty()) return emptyMap<String, com.example.data.model.AreaHistoricalAvailability>() to 0
        val baselines = areas.associate { area ->
            area.id to com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
        }
        return try {
            val snapshot = firestore.collection("parking_historical_trends")
                .get()
                .await()
            val docsById = snapshot.documents.associateBy { it.id }
            var firestoreDocHits = 0
            val merged = areas.associate { area ->
                val baseline = baselines[area.id]
                    ?: com.example.data.model.AreaHistoricalAvailability.generateBaseline(area)
                val doc = docsById[area.id]
                val parsed = if (doc != null && doc.exists()) {
                    firestoreDocHits++
                    try {
                        parseHistoricalDocument(doc, area, baseline)
                    } catch (_: Exception) {
                        baseline
                    }
                } else {
                    baseline
                }
                area.id to parsed
            }
            val totalHourlySamples = merged.values.sumOf { it.hourlyRecords.size } + firestoreDocHits
            merged to totalHourlySamples
        } catch (e: Exception) {
            Log.w(TAG, "fetchHistoricalTrendsForNextHour offline fallback: ${e.message}")
            val fallbackTotal = baselines.values.sumOf { it.hourlyRecords.size }
            baselines to fallbackTotal
        }
    }
}



