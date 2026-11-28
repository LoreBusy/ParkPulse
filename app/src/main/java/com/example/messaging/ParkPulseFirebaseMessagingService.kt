package com.example.messaging

import android.content.Context
import android.util.Log
import com.example.data.firestore.FirestoreSyncManager
import com.example.data.local.UserPreferencesManager
import com.example.data.model.FavoriteAvailabilityAlert
import com.example.data.model.MicroArea
import com.example.util.FavoriteAvailabilityWorker
import com.example.util.ParkingNotificationService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class FcmAlertDispatchResult(
    val dispatched: Boolean,
    val reason: String,
    val areaId: String = "",
    val availabilityPercent: Int = 0,
    val thresholdPercent: Int = 50,
    val alert: FavoriteAvailabilityAlert? = null
)

/**
 * Pure threshold-gating handler for incoming Firebase Cloud Messaging push messages.
 * Extracted into a testable object so Robolectric unit tests can verify strict '>' threshold rules,
 * preference toggles, and notification/in-app banner dispatch deterministically.
 */
object FcmThresholdNotificationHandler {
    private const val TAG = "FcmThresholdHandler"

    fun buildTopicNameForFavorite(areaId: String): String {
        val sanitized = areaId.lowercase()
            .replace(Regex("[^a-z0-9._~%-]"), "_")
            .take(80)
            .ifBlank { "default" }
        return "parking_fav_$sanitized"
    }

    fun evaluateAndDispatch(
        context: Context,
        data: Map<String, String>,
        notificationTitle: String? = null,
        notificationBody: String? = null
    ): FcmAlertDispatchResult {
        val alertsEnabled = UserPreferencesManager.areFavoriteAvailabilityAlertsEnabled(context)
        if (!alertsEnabled) {
            return FcmAlertDispatchResult(
                dispatched = false,
                reason = "disabled_by_user"
            )
        }

        val areaId = data["areaId"]?.trim().orEmpty()
        if (areaId.isBlank()) {
            return FcmAlertDispatchResult(
                dispatched = false,
                reason = "missing_area_id"
            )
        }

        val configuredThreshold = UserPreferencesManager.getFavoriteAvailabilityThreshold(context)
        val payloadThreshold = data["thresholdPercent"]?.toIntOrNull()?.coerceIn(20, 95)
        val effectiveThreshold = payloadThreshold ?: configuredThreshold

        val availabilityPercent = (
            data["availabilityPercent"]?.toIntOrNull()
                ?: data["currentAvailability"]?.toIntOrNull()
                ?: 0
            ).coerceIn(0, 100)

        // Strict threshold comparison: notify ONLY when availability strictly exceeds threshold (> threshold)
        if (availabilityPercent <= effectiveThreshold) {
            return FcmAlertDispatchResult(
                dispatched = false,
                reason = "below_or_equal_threshold",
                areaId = areaId,
                availabilityPercent = availabilityPercent,
                thresholdPercent = effectiveThreshold
            )
        }

        val areaName = data["areaName"]?.takeIf { it.isNotBlank() }
            ?: notificationTitle?.removePrefix("📈 ")?.takeIf { it.isNotBlank() }
            ?: "Parcheggio Preferito"
        val streetName = data["streetName"]?.takeIf { it.isNotBlank() }
            ?: notificationBody?.takeIf { it.isNotBlank() }
            ?: areaName
        val latitude = data["latitude"]?.toDoubleOrNull() ?: 41.8992
        val longitude = data["longitude"]?.toDoubleOrNull() ?: 12.5028
        val previousAvailability = data["previousAvailability"]?.toIntOrNull()
            ?: (availabilityPercent - 18).coerceAtLeast(10)
        val availableSpots = data["availableSpots"]?.toIntOrNull()
            ?: (availabilityPercent / 10).coerceAtLeast(2)
        val blueLineTariff = data["tariff"]?.takeIf { it.isNotBlank() } ?: "1,50 €/h"
        val isZtlActive = data["isZtlActive"]?.toBooleanStrictOrNull() ?: false
        val ztlZoneName = data["ztlZoneName"]?.takeIf { it.isNotBlank() }

        val area = MicroArea(
            id = areaId,
            name = areaName,
            streetName = streetName,
            latitude = latitude,
            longitude = longitude,
            distanceMeters = 350,
            radiusMeters = 50,
            baselineAvailability = availabilityPercent,
            blueLineTariff = blueLineTariff,
            whiteLineSpots = if (blueLineTariff.contains("Grat", ignoreCase = true)) 12 else 0,
            ztlZoneName = ztlZoneName ?: if (isZtlActive) "Zona ZTL" else "Fuori ZTL",
            isZtlBoundary = isZtlActive,
            cleaningSchedule = "Verifica segnaletica locale",
            normX = 0.5f,
            normY = 0.5f
        )

        val alert = FavoriteAvailabilityAlert(
            areaId = areaId,
            areaName = areaName,
            streetName = streetName,
            currentAvailability = availabilityPercent,
            previousAvailability = previousAvailability,
            threshold = effectiveThreshold,
            availableSpots = availableSpots,
            isZtlActive = isZtlActive,
            ztlZoneName = ztlZoneName,
            latitude = latitude,
            longitude = longitude
        )

        FavoriteAvailabilityWorker.emitLiveFcmFavoriteAlert(alert)
        UserPreferencesManager.setLastFavoriteNotifiedEpochMs(context, areaId, System.currentTimeMillis())

        val sent = try {
            ParkingNotificationService.notifyFavoriteAreaAvailabilityIncrease(
                context = context,
                area = area,
                previousAvailability = previousAvailability,
                currentAvailability = availabilityPercent,
                threshold = effectiveThreshold,
                availableSpots = availableSpots,
                isZtlActive = isZtlActive,
                ztlZoneName = ztlZoneName,
                forceNotification = true
            )
        } catch (e: Exception) {
            Log.w(TAG, "System notification dispatch failed: ${e.message}")
            false
        }

        return FcmAlertDispatchResult(
            dispatched = true,
            reason = if (sent) "dispatched_fcm_push_and_banner" else "dispatched_in_app_banner",
            areaId = areaId,
            availabilityPercent = availabilityPercent,
            thresholdPercent = effectiveThreshold,
            alert = alert
        )
    }
}

class ParkPulseFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        try {
            val result = FcmThresholdNotificationHandler.evaluateAndDispatch(
                context = applicationContext,
                data = remoteMessage.data,
                notificationTitle = remoteMessage.notification?.title,
                notificationBody = remoteMessage.notification?.body
            )
            Log.d(
                TAG,
                "FCM message processed: dispatched=${result.dispatched}, reason=${result.reason}, area=${result.areaId}, avail=${result.availabilityPercent}%"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Error processing incoming FCM message: ${e.message}")
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        UserPreferencesManager.saveFcmDeviceToken(applicationContext, token)

        try {
            FirebaseMessaging.getInstance().subscribeToTopic("parking_alerts")
        } catch (_: Exception) {
        }

        val currentUid = try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: return

        serviceScope.launch {
            try {
                val manager = FirestoreSyncManager.create(applicationContext)
                val threshold = UserPreferencesManager.getFavoriteAvailabilityThreshold(applicationContext)
                val enabled = UserPreferencesManager.areFavoriteAvailabilityAlertsEnabled(applicationContext)
                manager.registerFcmToken(
                    userId = currentUid,
                    token = token,
                    thresholdPercent = threshold,
                    alertsEnabled = enabled
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed syncing refreshed FCM token to Firestore: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "ParkPulseFcmService"
    }
}
