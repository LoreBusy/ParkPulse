package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.VehiclePermitType
import com.example.data.model.ZtlZone

object ZtlNotificationHelper {
    private const val TAG = "ZtlNotificationHelper"
    const val CHANNEL_ID = "ztl_proximity_channel"
    const val NOTIFICATION_ID = 41890
    const val NOTIFICATION_ID_GEOJSON_ENTRY = 41893

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Avvisi ZTL Roma"
            val descriptionText = "Notifiche ad alta priorità quando entri o ti avvicini a una ZTL attiva (perimetri GeoJSON)"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Dispatches a high-priority heads-up push warning when the device location enters
     * or approaches an active GeoJSON ZTL boundary.
     */
    fun sendGeoJsonZtlEntryWarning(
        context: Context,
        feature: ZtlGeoJsonFeature,
        zone: ZtlZone,
        distanceMeters: Int,
        isInsidePolygon: Boolean,
        isNewlyEntered: Boolean,
        activeHours: String,
        permitUsed: VehiclePermitType = VehiclePermitType.NONE
    ): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission POST_NOTIFICATIONS not granted")
            return false
        }

        val mapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_ZTL_ALERT", zone.id)
            putExtra("EXTRA_ZTL_AVOID_NAV", true)
        }
        val mapPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_GEOJSON_ENTRY,
            mapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val permitIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_OPEN_PERMIT_DIALOG", true)
            putExtra("EXTRA_ZTL_ALERT", zone.id)
        }
        val permitPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_GEOJSON_ENTRY + 1,
            permitIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            isInsidePolygon && isNewlyEntered -> "🚨 INGRESSO IN ZTL ATTIVA: ${feature.name}"
            isInsidePolygon -> "🔴 SEI DENTRO ZTL ATTIVA: ${feature.name}"
            else -> "⚠️ ZTL ATTIVA A ${distanceMeters}m: ${feature.name}"
        }

        val contentText = if (isInsidePolygon) {
            "Perimetro GeoJSON superato ($activeHours). ${feature.fineRangeText}"
        } else {
            "Ti stai avvicinando al confine attivo (${distanceMeters}m). Evita il varco!"
        }

        val bigText = buildString {
            append(
                if (isInsidePolygon) {
                    "La tua posizione GPS attuale risulta ALL'INTERNO del perimetro GeoJSON della zona: ${feature.name}.\n"
                } else {
                    "La tua posizione GPS si trova a ~${distanceMeters}m dal perimetro GeoJSON attivo di: ${feature.name}.\n"
                }
            )
            append("• Orari attivi: $activeHours\n")
            append("• Sanzione prevista: ${feature.fineRangeText}\n")
            append("• Permesso impostato: ${permitUsed.label}\n")
            if (feature.warningMessage.isNotBlank()) {
                append("• Avviso varco: ${feature.warningMessage}")
            }
        }

        val notifOffset = (feature.id.hashCode() % 100).let { if (it < 0) -it else it }
        val notifId = NOTIFICATION_ID_GEOJSON_ENTRY + notifOffset

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(mapPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Mappa Anti-ZTL", mapPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Verifica Permesso", permitPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 350, 150, 350))

        return try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while sending GeoJSON ZTL warning: ${e.message}")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send GeoJSON ZTL warning: ${e.message}")
            false
        }
    }

    fun sendZtlProximityNotification(
        context: Context,
        zone: ZtlZone,
        distanceMeters: Int,
        activeHours: String
    ) {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission POST_NOTIFICATIONS not granted")
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_ZTL_ALERT", zone.id)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isInside = distanceMeters <= 50
        val title = if (isInside) {
            "🚨 INGRESSO IN ZTL ATTIVA: ${zone.name}"
        } else {
            "⚠️ Attenzione: ZTL attiva nelle vicinanze (${zone.name})"
        }
        val distanceText = if (isInside) {
            "SEI DENTRO L'AREA ZTL ATTIVA!"
        } else {
            "Ti trovi a ~$distanceMeters metri dal perimetro ZTL attivo!"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(distanceText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$distanceText\nOrari di divieto: $activeHours\nMulta automatica per accesso non autorizzato da 83€ a 332€.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 300, 200, 300))

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while sending notification: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send notification: ${e.message}")
        }
    }

    fun sendZtlGateApproachingAlert(
        context: Context,
        gateName: String,
        zoneName: String,
        distanceMeters: Int,
        activeHours: String
    ) {
        createNotificationChannel(context)

        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission POST_NOTIFICATIONS not granted")
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_GATE_ALERT", gateName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⚠️ Varco ZTL Attivo a ${distanceMeters}m: $gateName")
            .setContentText("$zoneName • Restrizione attiva ($activeHours). Non superare il varco!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Ti stai avvicinando (~${distanceMeters}m) al varco elettronico attivo: $gateName ($zoneName).\n• Orario restrizione: $activeHours\n• Telecamere attive con sanzione automatica senza permesso valido.")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 250, 150, 250))

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID + 1, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send gate alert: ${e.message}")
        }
    }

    fun cancelZtlNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID + 1)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel notification: ${e.message}")
        }
    }
}
