package com.example.util

import android.annotation.SuppressLint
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
import com.example.data.model.DepartureSignal
import com.example.data.model.ParkingSearchFilter
import com.example.data.model.RadarSubBlockDensity
import com.example.data.model.ZtlZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object ParkingNotificationService {
    private const val TAG = "ParkingNotifService"

    const val CHANNEL_ZTL = "ztl_proximity_channel"
    const val CHANNEL_CONGESTION = "congestion_proximity_channel"
    const val CHANNEL_SPOT_AVAILABLE = "nearby_spot_channel"
    const val CHANNEL_FAVORITE_AVAILABILITY = "favorite_availability_channel"
    const val CHANNEL_MONITORED_SPOT_FREED = "monitored_spot_freed_channel"
    const val CHANNEL_METER_REMINDER = "parking_meter_reminder_channel"
    const val CHANNEL_WEATHER_ALERT = "weather_outdoor_parking_channel"
    const val CHANNEL_SURROUNDING_DECONGESTION = "surrounding_zone_decongestion_channel"
    const val CHANNEL_FAVORITE_LOW_SPOTS = "favorite_low_spots_channel"
    const val CHANNEL_NEARBY_FAVORITE_REAVAILABLE = "nearby_favorite_reavailable_channel"

    const val NOTIFICATION_ID_ZTL = 41890
    const val NOTIFICATION_ID_CONGESTION = 41891
    const val NOTIFICATION_ID_SPOT = 41892
    const val NOTIFICATION_ID_FAVORITE = 41895
    const val NOTIFICATION_ID_METER = 41898
    const val NOTIFICATION_ID_MONITORED_FREED = 41899
    const val NOTIFICATION_ID_WEATHER = 41905
    const val NOTIFICATION_ID_SURROUNDING_DECONGESTION = 41908
    const val NOTIFICATION_ID_FAVORITE_LOW_SPOTS = 41912
    const val NOTIFICATION_ID_NEARBY_REAVAILABLE = 41918

    private var lastCongestionAlertEpochMs: Long = 0
    private var lastSpotAlertEpochMs: Long = 0
    private var lastWeatherAlertEpochMs: Long = 0
    private val lastFavoriteAlertPerAreaEpochMs = mutableMapOf<String, Long>()
    private val lastMonitoredFreedPerAreaEpochMs = mutableMapOf<String, Long>()
    private val lastSurroundingDecongestionPerAreaEpochMs = mutableMapOf<String, Long>()
    private val lastLowSpotsPerAreaEpochMs = mutableMapOf<String, Long>()
    private val lastNearbyReavailPerAreaEpochMs = mutableMapOf<String, Long>()

    fun createAllNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // 1. ZTL Channel
            val ztlChannel = NotificationChannel(
                CHANNEL_ZTL,
                "Avvisi ZTL & Varchi",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso quando ti avvicini a varchi ZTL o zone ambientali durante gli orari attivi"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
            notificationManager.createNotificationChannel(ztlChannel)

            // 2. High Congestion Alert Channel
            val congestionChannel = NotificationChannel(
                CHANNEL_CONGESTION,
                "Allerta Alta Congestione",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifica in tempo reale quando ti avvicini a un'area con parcheggio critico o saturo"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 200, 150, 200)
            }
            notificationManager.createNotificationChannel(congestionChannel)

            // 3. Spot Available Channel
            val spotChannel = NotificationChannel(
                CHANNEL_SPOT_AVAILABLE,
                "Posti Liberi & Preferiti",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso immediato quando un posto si libera nelle tue vie salvate o vicine"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 100, 100, 100, 200)
            }
            notificationManager.createNotificationChannel(spotChannel)

            // 4. Emergency Traffic & Closure Channel (WorkManager)
            val emergencyChannel = NotificationChannel(
                TerminiTrafficAlertWorker.CHANNEL_EMERGENCY_TRAFFIC,
                "Allerte Traffico & Chiusure Live",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avvisi real-time WorkManager su chiusure stradali di emergenza e traffico critico nella tua zona"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
            }
            notificationManager.createNotificationChannel(emergencyChannel)

            // 5. Favorite Areas Availability Increase Channel
            val favoriteChannel = NotificationChannel(
                CHANNEL_FAVORITE_AVAILABILITY,
                "Disponibilità Aree Preferite",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso push quando la disponibilità nei tuoi parcheggi preferiti supera la soglia"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 150, 100, 150, 100, 200)
            }
            notificationManager.createNotificationChannel(favoriteChannel)

            // 6. Parking Meter Expiry Reminder Channel
            val meterChannel = NotificationChannel(
                CHANNEL_METER_REMINDER,
                "Promemoria Scadenza Sosta",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso prima della scadenza del parchimetro o ticket di sosta"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            }
            notificationManager.createNotificationChannel(meterChannel)

            // 7. Monitored Saved Parking Spot Released Channel
            val monitoredSpotChannel = NotificationChannel(
                CHANNEL_MONITORED_SPOT_FREED,
                "Posto Liberato nei Monitorati",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso push istantaneo quando un posto auto si libera in un parcheggio salvato e monitorato"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 200, 120, 200, 120, 300)
            }
            notificationManager.createNotificationChannel(monitoredSpotChannel)

            // 8. Live Weather Impact on Outdoor Parking Channel
            val weatherChannel = NotificationChannel(
                CHANNEL_WEATHER_ALERT,
                "Allerte Meteo & Sosta All'Aperto",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avvisi su pioggia intensa, neve o temporali che riducono i parcheggi all'aperto"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 220, 140, 220)
            }
            notificationManager.createNotificationChannel(weatherChannel)

            // 9. Surrounding Zone Decongestion Channel
            val decongestionChannel = NotificationChannel(
                CHANNEL_SURROUNDING_DECONGESTION,
                "Decongestione Zone Limitrofe",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso push quando il traffico e l'occupazione sosta attorno a un preferito diminuiscono"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 160, 100, 180)
            }
            notificationManager.createNotificationChannel(decongestionChannel)

            // 10. Favorite Low Spots (< 5 spots) Channel
            val lowSpotsChannel = NotificationChannel(
                CHANNEL_FAVORITE_LOW_SPOTS,
                "Allerta Pochi Posti nei Preferiti (< 5)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avvisa in tempo reale quando un parcheggio preferito scende sotto i 5 posti disponibili"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 260, 120, 260)
            }
            notificationManager.createNotificationChannel(lowSpotsChannel)

            // 11. Nearby GPS Favorite Became Available Again Channel
            val nearbyReavailableChannel = NotificationChannel(
                CHANNEL_NEARBY_FAVORITE_REAVAILABLE,
                "Preferiti Tornati Disponibili (GPS Locale)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avviso locale in tempo reale quando un parcheggio preferito vicino alla tua posizione GPS torna disponibile"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 180, 90, 240)
            }
            notificationManager.createNotificationChannel(nearbyReavailableChannel)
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
     * Send Real-Time Alert when approaching a high congestion sub-block in Termini-Esquilino
     */
    @SuppressLint("MissingPermission")
    fun sendHighCongestionAlert(
        context: Context,
        subBlock: RadarSubBlockDensity,
        distanceMeters: Int,
        alternativeRecommendation: String
    ) {
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission not granted for congestion alert")
            return
        }
        createAllNotificationChannels(context)

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "RADAR")
            putExtra("EXTRA_SUBBLOCK_ID", subBlock.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_CONGESTION,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "⚠️ Zona Saturo: ${subBlock.name}"
        val contentText = "Congestione al ${subBlock.congestionPercent}% (~${subBlock.estimatedSearchTimeMinutes} min attesa). Distanza: ${distanceMeters}m"
        val bigText = "Ti stai avvicinando a una zona ad elevatissima congestione (${subBlock.name}).\n" +
                "• Livello traffico/sosta: ${subBlock.congestionPercent}%\n" +
                "• Tempo medio di ricerca posto: ~${subBlock.estimatedSearchTimeMinutes} min\n" +
                "💡 Alternativa consigliata: $alternativeRecommendation"

        val builder = NotificationCompat.Builder(context, CHANNEL_CONGESTION)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 200, 150, 200))

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CONGESTION, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send congestion notification: ${e.message}")
        }
    }

    /**
     * Send Real-Time Alert when a nearby spot matching saved preferences becomes available
     */
    @SuppressLint("MissingPermission")
    fun sendNearbySpotAvailableAlert(
        context: Context,
        signal: DepartureSignal,
        matchReason: String
    ) {
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Notification permission not granted for spot alert")
            return
        }
        createAllNotificationChannels(context)

        // Main Tap: Open App to MAP focused on this spot
        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICROAREA_ID", signal.microAreaId)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_SPOT,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action Button: Start Built-In In-App Navigator directly in ParkPulse
        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", signal.microAreaId)
            putExtra("EXTRA_NAV_LAT", signal.latitude)
            putExtra("EXTRA_NAV_LNG", signal.longitude)
            putExtra("EXTRA_NAV_NAME", signal.microAreaName)
            putExtra("EXTRA_NAV_STREET", signal.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_SPOT + 1,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingSecs = signal.remainingSeconds(System.currentTimeMillis())
        val remainingMins = (remainingSecs / 60).coerceAtLeast(1)

        val title = "🎉 Posto Libero: ${signal.streetName}"
        val contentText = "$matchReason • Rimangono ~$remainingMins min prima che si occupi!"
        val bigText = "Un guidatore sta liberando un posto auto in ${signal.streetName} (${signal.microAreaName}).\n" +
                "• Criterio preferenza: $matchReason\n" +
                "• Affidabilità segnalatore: ${signal.userReliabilityPercent}%\n" +
                "• Finestra stimata di disponibilità: ~$remainingMins minuti.\n" +
                "Tocca 'Avvia Navigatore' per guidare sul posto direttamente in ParkPulse."

        val builder = NotificationCompat.Builder(context, CHANNEL_SPOT_AVAILABLE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(appPendingIntent)
            .addAction(
                R.mipmap.ic_launcher,
                "Avvia Navigatore",
                navPendingIntent
            )
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 100, 100, 100, 200))

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SPOT, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send spot notification: ${e.message}")
        }
    }

    /**
     * Proximity calculator between two coordinate points in meters (Haversine formula)
     */
    fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadius * c).toInt()
    }

    /**
     * Evaluates current user location against high-congestion sub-blocks in Termini-Esquilino
     */
    fun checkCongestionProximity(
        userLat: Double,
        userLng: Double,
        subBlocks: List<RadarSubBlockDensity>,
        context: Context,
        throttleMs: Long = 60_000L
    ): RadarSubBlockDensity? {
        val now = System.currentTimeMillis()
        if (now - lastCongestionAlertEpochMs < throttleMs) return null

        // Find high congestion subblocks (> 65%) within 350 meters
        val approachingBlock = subBlocks
            .filter { it.congestionPercent >= 65 }
            .map { block ->
                val dist = calculateDistanceMeters(userLat, userLng, block.latitude, block.longitude)
                block to dist
            }
            .filter { it.second <= 350 }
            .minByOrNull { it.second }

        approachingBlock?.let { (block, dist) ->
            lastCongestionAlertEpochMs = now
            sendHighCongestionAlert(
                context = context,
                subBlock = block,
                distanceMeters = dist,
                alternativeRecommendation = block.recommendation
            )
            return block
        }
        return null
    }

    /**
     * Evaluates a new departure signal against user saved favorite streets and preferences
     */
    fun checkSpotAvailableForPreferences(
        signal: DepartureSignal,
        favoriteAreaIds: Set<String>,
        userLat: Double?,
        userLng: Double?,
        context: Context,
        throttleMs: Long = 30_000L
    ): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastSpotAlertEpochMs < throttleMs) return false

        val isFavoriteArea = favoriteAreaIds.contains(signal.microAreaId)
        val distance = if (userLat != null && userLng != null) {
            calculateDistanceMeters(userLat, userLng, signal.latitude, signal.longitude)
        } else null

        val isNearby = distance != null && distance <= 500

        if (isFavoriteArea || isNearby) {
            lastSpotAlertEpochMs = now
            val reason = if (isFavoriteArea && isNearby) {
                "Nella tua via salvata (${signal.streetName}) a soli ${distance}m da te"
            } else if (isFavoriteArea) {
                "Nella tua via salvata tra i preferiti (${signal.microAreaName})"
            } else {
                "A soli ${distance}m dalla tua posizione attuale"
            }
            sendNearbySpotAvailableAlert(context, signal, reason)
            return true
        }
        return false
    }

    /**
     * Sends a rich push notification alerting the user that parking availability
     * in one of their favorite micro-areas of Termini-Esquilino has increased above their configured threshold.
     */
    @SuppressLint("MissingPermission")
    fun notifyFavoriteAreaAvailabilityIncrease(
        context: Context,
        area: com.example.data.model.MicroArea,
        previousAvailability: Int,
        currentAvailability: Int,
        threshold: Int,
        availableSpots: Int = (currentAvailability / 10).coerceAtLeast(1),
        isZtlActive: Boolean = false,
        ztlZoneName: String? = null,
        forceNotification: Boolean = false,
        throttleMs: Long = 180_000L // 3 minutes per area to prevent redundant notification spam
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for favorite availability alert")
            return false
        }

        val now = System.currentTimeMillis()
        val lastSent = lastFavoriteAlertPerAreaEpochMs[area.id] ?: 0L
        if (!forceNotification && (now - lastSent < throttleMs)) {
            Log.d(TAG, "Throttling favorite availability alert for ${area.id}")
            return false
        }
        lastFavoriteAlertPerAreaEpochMs[area.id] = now

        val title = "📈 Posti in Aumento: ${area.name} (${currentAvailability}%)"
        val ztlNote = if (isZtlActive) " (🔴 ZTL Attiva: ${ztlZoneName ?: "Varco attivo"})" else " (🟢 Accesso Libero)"
        val contentText = "Disponibilità salita al $currentAvailability% (soglia: $threshold%). ~${availableSpots} posti liberi ora!"
        val bigText = "Ottima disponibilità nella tua zona preferita!\n" +
                "• Area preferita: ${area.name} (${area.streetName})\n" +
                "• Disponibilità attuale: $currentAvailability% (era $previousAvailability%)\n" +
                "• Stalli liberi stimati: ~$availableSpots auto\n" +
                "• Tariffa sosta: ${area.blueLineTariff}\n" +
                "• Stato ZTL: $ztlNote\n" +
                "Tocca 'Avvia Navigatore' per guidare sul posto direttamente in ParkPulse."

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICRO_AREA_ID", area.id)
            putExtra("EXTRA_MICRO_AREA_NAME", area.name)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            area.id.hashCode() + 101,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", area.id)
            putExtra("EXTRA_NAV_LAT", area.latitude)
            putExtra("EXTRA_NAV_LNG", area.longitude)
            putExtra("EXTRA_NAV_NAME", area.name)
            putExtra("EXTRA_NAV_STREET", area.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            area.id.hashCode() + 202,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationId = NOTIFICATION_ID_FAVORITE + ((area.id.hashCode() % 500).let { if (it < 0) -it else it })

        val builder = NotificationCompat.Builder(context, CHANNEL_FAVORITE_AVAILABILITY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(appPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Avvia Navigatore", navPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 150, 100, 150, 100, 200))

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send favorite availability notification: ${e.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun sendParkingMeterReminderAlert(
        context: Context,
        areaName: String,
        streetName: String,
        minutesRemaining: Int
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) return false

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_OPEN_SAVED_CAR", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_METER,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "⏱️ Parchimetro in Scadenza (-$minutesRemaining min)"
        val text = "Il ticket per $areaName ($streetName) scade tra ~$minutesRemaining minuti."

        val builder = NotificationCompat.Builder(context, CHANNEL_METER_REMINDER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$text\nApri ParkPulse per estendere la sosta o raggiungere il veicolo."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 250, 150, 250))

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_METER, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post meter reminder notification: ${e.message}")
            false
        }
    }

    /**
     * Sends an instant push notification when a parking spot becomes free
     * inside a previously saved & monitored parking area.
     */
    @SuppressLint("MissingPermission")
    fun sendMonitoredSpotFreedAlert(
        context: Context,
        alert: com.example.data.model.MonitoredSpotFreedAlert,
        forceNotification: Boolean = false,
        throttleMs: Long = 60_000L
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for monitored spot freed alert")
            return false
        }

        val now = System.currentTimeMillis()
        val lastSent = lastMonitoredFreedPerAreaEpochMs[alert.areaId] ?: 0L
        if (!forceNotification && (now - lastSent < throttleMs)) {
            Log.d(TAG, "Throttling monitored spot freed notification for ${alert.areaId}")
            return false
        }
        lastMonitoredFreedPerAreaEpochMs[alert.areaId] = now

        val spotsNoun = if (alert.freedSpotsCount <= 1) "posto auto liberato" else "${alert.freedSpotsCount} posti auto liberati"
        val title = "🚗 Posto Liberato: ${alert.areaName}"
        val contentText = "+${alert.freedSpotsCount} $spotsNoun in ${alert.streetName} • ${alert.nearbyAvailableSpots} vicini"
        val ztlInfo = if (alert.isZtlActive) "🔴 ZTL Attiva (${alert.ztlZoneName ?: "Varco"})" else "🟢 Accesso Libero (Fuori ZTL)"
        val bigText = "Un parcheggio monitorato tra i tuoi salvati ha appena liberato dei posti:\n" +
            "• Parcheggio: ${alert.areaName} (${alert.streetName})\n" +
            "• Segnale: ${alert.reason}\n" +
            "• Posti stimati nella via: ${alert.totalAvailableSpots} (nelle vicinanze: ${alert.nearbyAvailableSpots})\n" +
            "• Stato ZTL: $ztlInfo\n" +
            "Tocca per aprire la mappa o avviare il navigatore in ParkPulse."

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_MICRO_AREA_NAME", alert.areaName)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 303,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_NAV_LAT", alert.latitude)
            putExtra("EXTRA_NAV_LNG", alert.longitude)
            putExtra("EXTRA_NAV_NAME", alert.areaName)
            putExtra("EXTRA_NAV_STREET", alert.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 404,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifOffset = (alert.areaId.hashCode() % 400).let { if (it < 0) -it else it }
        val notificationId = NOTIFICATION_ID_MONITORED_FREED + notifOffset

        val builder = NotificationCompat.Builder(context, CHANNEL_MONITORED_SPOT_FREED)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(appPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Avvia Navigatore", navPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 200, 120, 200, 120, 300))

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post monitored spot freed notification: ${e.message}")
            false
        }
    }

    /**
     * Sends a weather impact push alert when severe rain, snow, or thunderstorms
     * reduce outdoor street parking availability.
     */
    @SuppressLint("MissingPermission")
    fun sendWeatherOutdoorParkingAlert(
        context: Context,
        alert: com.example.data.model.OutdoorParkingWeatherAlert,
        forceNotification: Boolean = false,
        throttleMs: Long = 45 * 60_000L
    ): Boolean {
        if (!alert.isSevereAlert && !forceNotification) return false
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for weather parking alert")
            return false
        }

        val now = System.currentTimeMillis()
        if (!forceNotification && (now - lastWeatherAlertEpochMs < throttleMs)) {
            Log.d(TAG, "Throttling weather alert notification")
            return false
        }
        lastWeatherAlertEpochMs = now

        val mapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_FILTER_CATEGORY", "PRIVATE")
        }
        val garagePendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_WEATHER + 1,
            mapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_WEATHER_ALERT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🌧️ ${alert.titleIt}")
            .setContentText("Stalli all'aperto ${alert.outdoorAvailabilityDeltaPercent}% • Consigliati garage coperti")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${alert.messageIt}\n• ${alert.coveredGarageBonusRecommendationIt}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(garagePendingIntent)
            .addAction(R.mipmap.ic_launcher, "Garage Coperti", garagePendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 220, 140, 220))

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WEATHER, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post weather outdoor parking notification: ${e.message}")
            false
        }
    }

    /**
     * Sends a real-time push notification when congestion in the surrounding radius (~850m)
     * of a user's favorite parking area drops noticeably, making parking much easier.
     */
    @SuppressLint("MissingPermission")
    fun sendSurroundingZoneDecongestionAlert(
        context: Context,
        alert: com.example.data.model.SurroundingZoneDecongestionAlert,
        forceNotification: Boolean = false,
        throttleMs: Long = 120_000L
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for surrounding zone decongestion alert")
            return false
        }

        val now = System.currentTimeMillis()
        val lastSent = lastSurroundingDecongestionPerAreaEpochMs[alert.favoriteAreaId] ?: 0L
        if (!forceNotification && (now - lastSent < throttleMs)) {
            Log.d(TAG, "Throttling surrounding decongestion alert for ${alert.favoriteAreaId}")
            return false
        }
        lastSurroundingDecongestionPerAreaEpochMs[alert.favoriteAreaId] = now

        val dropDelta = (alert.previousCongestionPercent - alert.surroundingCongestionPercent).coerceAtLeast(0)
        val title = "🟢 Zona Scorrevole vicino a ${alert.favoriteAreaName}"
        val contentText = "Congestione scesa al ${alert.surroundingCongestionPercent}% (-${dropDelta}%) • ~${alert.surroundingFreeSpots} posti vicini"
        val ztlInfo = if (alert.isZtlActive) "Attenzione ZTL nelle vicinanze" else "Accesso libero attorno all'area"
        val bigText = "${alert.summary}\n" +
            "• Preferito di riferimento: ${alert.favoriteAreaName} (${alert.streetName})\n" +
            "• Congestione circondario: ${alert.surroundingCongestionPercent}% (era ${alert.previousCongestionPercent}%)\n" +
            "• Stalli liberi stimati entro 850m: ~${alert.surroundingFreeSpots} (su ${alert.nearbyAreasEvaluated} zone)\n" +
            "• Stato viabilità: $ztlInfo"

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICROAREA_ID", alert.favoriteAreaId)
            putExtra("EXTRA_MICRO_AREA_NAME", alert.favoriteAreaName)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            alert.favoriteAreaId.hashCode() + 505,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", alert.favoriteAreaId)
            putExtra("EXTRA_NAV_LAT", alert.latitude)
            putExtra("EXTRA_NAV_LNG", alert.longitude)
            putExtra("EXTRA_NAV_NAME", alert.favoriteAreaName)
            putExtra("EXTRA_NAV_STREET", alert.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            alert.favoriteAreaId.hashCode() + 606,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val offset = (alert.favoriteAreaId.hashCode() % 300).let { if (it < 0) -it else it }
        val notificationId = NOTIFICATION_ID_SURROUNDING_DECONGESTION + offset

        val builder = NotificationCompat.Builder(context, CHANNEL_SURROUNDING_DECONGESTION)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(appPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Avvia Navigatore", navPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 160, 100, 180))

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post surrounding decongestion notification: ${e.message}")
            false
        }
    }

    /**
     * Sends a high-priority push notification when a user's favorite parking area drops
     * below the critical threshold (< 5 available spots remaining).
     */
    @SuppressLint("MissingPermission")
    fun sendFavoriteLowSpotsAlert(
        context: Context,
        alert: com.example.data.model.FavoriteLowSpotsAlert,
        forceNotification: Boolean = false,
        throttleMs: Long = 10 * 60_000L
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for favorite low spots alert")
            return false
        }

        val now = System.currentTimeMillis()
        val lastSent = lastLowSpotsPerAreaEpochMs[alert.areaId] ?: 0L
        if (!forceNotification && (now - lastSent < throttleMs)) {
            Log.d(TAG, "Throttling low spots alert for ${alert.areaId}")
            return false
        }
        lastLowSpotsPerAreaEpochMs[alert.areaId] = now

        val spotsWord = if (alert.remainingSpots == 1) "solo 1 posto rimasto" else "solo ${alert.remainingSpots} posti rimasti"
        val title = "⚠️ Pochi posti in ${alert.areaName}"
        val contentText = "Attenzione: $spotsWord (< ${alert.threshold}) in ${alert.streetName}"
        val ztlInfo = if (alert.isZtlActive) {
            "Area ZTL: ${alert.ztlZoneName ?: "verifica varco attivo"}"
        } else {
            "Fuori ZTL • Tariffa: ${alert.blueLineTariff}"
        }
        val bigText = "${alert.areaName} (${alert.streetName}) sta per esaurirsi!\n" +
            "• Posti disponibili stimati ora: ${alert.remainingSpots} (soglia allerta: < ${alert.threshold})\n" +
            "• Stato: $ztlInfo\n" +
            "• Consiglio: avvia subito la navigazione o valuta treno/bus/bici nei dintorni."

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_MICRO_AREA_NAME", alert.areaName)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 707,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_NAV_LAT", alert.latitude)
            putExtra("EXTRA_NAV_LNG", alert.longitude)
            putExtra("EXTRA_NAV_NAME", alert.areaName)
            putExtra("EXTRA_NAV_STREET", alert.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 808,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val offset = (alert.areaId.hashCode() % 300).let { if (it < 0) -it else it }
        val notificationId = NOTIFICATION_ID_FAVORITE_LOW_SPOTS + offset

        val builder = NotificationCompat.Builder(context, CHANNEL_FAVORITE_LOW_SPOTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(appPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Avvia Navigatore", navPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 260, 120, 260))

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post favorite low spots notification: ${e.message}")
            false
        }
    }

    /**
     * Sends a real-time local push notification when a saved favorite parking area within proximity
     * of the user's current geolocation transitions back to available after being full/scarce.
     */
    @SuppressLint("MissingPermission")
    fun sendNearbyFavoriteReavailableAlert(
        context: Context,
        alert: com.example.data.model.NearbyFavoriteReavailableAlert,
        forceNotification: Boolean = false,
        throttleMs: Long = 5 * 60_000L
    ): Boolean {
        createAllNotificationChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission missing for nearby favorite re-available alert")
            return false
        }

        val now = System.currentTimeMillis()
        val lastSent = lastNearbyReavailPerAreaEpochMs[alert.areaId] ?: 0L
        if (!forceNotification && (now - lastSent < throttleMs)) {
            Log.d(TAG, "Throttling nearby favorite re-available alert for ${alert.areaId}")
            return false
        }
        lastNearbyReavailPerAreaEpochMs[alert.areaId] = now

        val title = "🟢 Preferito Libero a ${alert.distanceFromUserMeters}m: ${alert.areaName}"
        val contentText = "Tornato disponibile vicino al tuo GPS (~${alert.availableSpots} posti • ${alert.currentAvailability}%)."
        val ztlInfo = if (alert.isZtlActive) {
            "ZTL Attiva: ${alert.ztlZoneName ?: "verifica varco"}"
        } else {
            "Fuori ZTL • Tariffa: ${alert.blueLineTariff}"
        }
        val bigText = "${alert.areaName} (${alert.streetName}) è tornato disponibile nella tua area GPS!\n" +
            "• Distanza dalla posizione attuale: ${alert.distanceFromUserMeters} m\n" +
            "• Disponibilità: ${alert.currentAvailability}% (prima era ${alert.previousAvailability}%)\n" +
            "• Stalli stimati ora: ~${alert.availableSpots} posti\n" +
            "• Dettagli: $ztlInfo"

        val appIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_MICRO_AREA_NAME", alert.areaName)
        }
        val appPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 909,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val navIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_VIEW", "MAP")
            putExtra("EXTRA_START_IN_APP_NAV", true)
            putExtra("EXTRA_MICROAREA_ID", alert.areaId)
            putExtra("EXTRA_NAV_LAT", alert.latitude)
            putExtra("EXTRA_NAV_LNG", alert.longitude)
            putExtra("EXTRA_NAV_NAME", alert.areaName)
            putExtra("EXTRA_NAV_STREET", alert.streetName)
        }
        val navPendingIntent = PendingIntent.getActivity(
            context,
            alert.areaId.hashCode() + 910,
            navIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val offset = (alert.areaId.hashCode() % 300).let { if (it < 0) -it else it }
        val notificationId = NOTIFICATION_ID_NEARBY_REAVAILABLE + offset

        val builder = NotificationCompat.Builder(context, CHANNEL_NEARBY_FAVORITE_REAVAILABLE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(appPendingIntent)
            .addAction(R.mipmap.ic_launcher, "Avvia Navigatore", navPendingIntent)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 180, 90, 240))

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post nearby favorite re-available notification: ${e.message}")
            false
        }
    }
}
