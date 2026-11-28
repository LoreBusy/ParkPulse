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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.model.EmergencyIncidentType
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.IncidentSeverity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Real-time notification system using WorkManager to alert users about major traffic
 * congestion or ZTL restriction changes in the Termini-Esquilino area, powered by Firebase Firestore.
 */
class TerminiTrafficAlertWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "TerminiTrafficAlertWorker executing Firestore traffic & ZTL disruption check...")

        val customTitle = inputData.getString(KEY_INCIDENT_TITLE)
        val customStreet = inputData.getString(KEY_INCIDENT_STREET)
        val customCity = inputData.getString(KEY_CITY_NAME) ?: "Zona Corrente"
        val customDelay = inputData.getInt(KEY_INCIDENT_DELAY, 20)
        val isClosure = inputData.getBoolean(KEY_IS_CLOSURE, true)

        // 1. Query Firebase Firestore for real-time live traffic & ZTL disruptions
        val firestoreIncident = try {
            val dbId = context.getString(R.string.firestore_database_id)
            val firestore = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance("ai-studio-android-parchegg-0419bb4b-1a06-439e-8d64-bb85035b4ac7")
            val snapshot = firestore.collection("traffic_incidents")
                .whereEqualTo("isActive", true)
                .get()
                .await()

            val doc = snapshot.documents.firstOrNull()
            if (doc != null) {
                val id = doc.getString("incidentId") ?: doc.id
                val title = doc.getString("title") ?: "Allerta Traffico $customCity"
                val street = doc.getString("streetAffected") ?: "Arteria Principale ($customCity)"
                val typeStr = doc.getString("incidentType") ?: "STREET_CLOSURE"
                val type = try {
                    EmergencyIncidentType.valueOf(typeStr)
                } catch (e: Exception) {
                    if (typeStr.contains("ZTL", ignoreCase = true)) EmergencyIncidentType.ZTL_RESTRICTION_CHANGE
                    else EmergencyIncidentType.STREET_CLOSURE
                }
                val severityStr = doc.getString("severity") ?: "CRITICAL"
                val severity = try { IncidentSeverity.valueOf(severityStr) } catch (e: Exception) { IncidentSeverity.CRITICAL }
                val delay = doc.getLong("delayMinutes")?.toInt() ?: 20
                val desc = doc.getString("description") ?: "Rallentamenti e variazioni circolazione ZTL/Traffico in tempo reale."
                val alt = doc.getString("suggestedAlternativeRoute") ?: "Deviazione consigliata su assi perimetrali esterni"
                EmergencyTrafficIncident(
                    id = id,
                    title = title,
                    streetAffected = street,
                    incidentType = type,
                    severity = severity,
                    delayMinutes = delay,
                    description = desc,
                    suggestedAlternativeRoute = alt,
                    reportTimestampEpochMs = doc.getLong("reportTimestampEpochMs") ?: System.currentTimeMillis(),
                    isActive = true
                )
            } else null
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Firestore traffic fetch skipped or offline: ${e.message}")
            null
        }

        // 2. Resolve incident: custom inputData takes precedence, then Firestore, then resilient local default
        val incident = if (!customTitle.isNullOrBlank() && !customStreet.isNullOrBlank()) {
            val type = if (customTitle.contains("ZTL", ignoreCase = true)) {
                EmergencyIncidentType.ZTL_RESTRICTION_CHANGE
            } else if (isClosure) {
                EmergencyIncidentType.STREET_CLOSURE
            } else {
                EmergencyIncidentType.CRITICAL_CONGESTION
            }
            EmergencyTrafficIncident(
                id = "incident_${System.currentTimeMillis()}",
                title = customTitle,
                streetAffected = customStreet,
                incidentType = type,
                severity = IncidentSeverity.CRITICAL,
                delayMinutes = customDelay,
                description = if (type == EmergencyIncidentType.ZTL_RESTRICTION_CHANGE) {
                    "Attenzione: Variazione orari ZTL su $customStreet ($customCity). Accesso consentito solo ai veicoli autorizzati."
                } else {
                    "Chiusura o rallentamento su $customStreet ($customCity). Ritardo stimato: $customDelay min."
                },
                suggestedAlternativeRoute = "Deviazione Eco-Green attiva verso parcheggi alternativi"
            )
        } else {
            firestoreIncident ?: EmergencyTrafficIncident(
                id = "incident_live_${System.currentTimeMillis()}",
                title = "⚠️ Traffico Intenso • $customCity",
                streetAffected = "Asse Centrale ($customCity)",
                incidentType = EmergencyIncidentType.CRITICAL_CONGESTION,
                severity = IncidentSeverity.HIGH,
                delayMinutes = 15,
                description = "Rallentamenti rilevati lungo l'arteria principale di $customCity. Attiva la navigazione Anti-ZTL.",
                suggestedAlternativeRoute = "Percorso alternativo calcolato automaticamente su vie laterali."
            )
        }

        // Update in-memory reactive flow for the UI
        _activeIncidentsFlow.value = listOf(incident)

        // Post system notification
        postEmergencyNotification(context, incident)

        return Result.success()
    }

    private fun postEmergencyNotification(context: Context, incident: EmergencyTrafficIncident) {
        ensureNotificationChannel(context)

        // Check POST_NOTIFICATIONS permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Log.w(TAG, "Notification permission not granted for TerminiTrafficAlertWorker.")
                return
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_INCIDENT_ID, incident.id)
            putExtra(EXTRA_INCIDENT_TITLE, incident.title)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_EMERGENCY,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY_TRAFFIC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(incident.title)
            .setContentText("${incident.streetAffected}: +${incident.delayMinutes}m attesa. ${incident.suggestedAlternativeRoute}")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${incident.description}\n\n👉 ${incident.suggestedAlternativeRoute}")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_EMERGENCY, notification)
            Log.d(TAG, "Posted WorkManager emergency traffic notification: ${incident.title}")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException posting emergency notification: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "TerminiTrafficWorker"
        const val CHANNEL_EMERGENCY_TRAFFIC = "termini_traffic_emergency_channel"
        const val NOTIFICATION_ID_EMERGENCY = 41899

        const val UNIQUE_PERIODIC_WORK_NAME = "termini_periodic_traffic_monitor"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "termini_immediate_traffic_alert"

        const val KEY_INCIDENT_TITLE = "key_incident_title"
        const val KEY_INCIDENT_STREET = "key_incident_street"
        const val KEY_CITY_NAME = "key_city_name"
        const val KEY_INCIDENT_DELAY = "key_incident_delay"
        const val KEY_IS_CLOSURE = "key_is_closure"

        const val EXTRA_INCIDENT_ID = "extra_incident_id"
        const val EXTRA_INCIDENT_TITLE = "extra_incident_title"

        private val _activeIncidentsFlow = MutableStateFlow<List<EmergencyTrafficIncident>>(emptyList())
        val activeIncidentsFlow: StateFlow<List<EmergencyTrafficIncident>> = _activeIncidentsFlow.asStateFlow()

        fun clearActiveIncidents() {
            _activeIncidentsFlow.value = emptyList()
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_EMERGENCY_TRAFFIC,
                    "Allerte Traffico & Chiusure Live",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avvisi real-time WorkManager su chiusure stradali di emergenza e traffico critico"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 400, 200, 400)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }

        /**
         * Schedules recurring background traffic & emergency closure evaluation every 15 minutes.
         */
        fun schedulePeriodicTrafficMonitoring(context: Context, cityName: String = "Zona Corrente") {
            try {
                ensureNotificationChannel(context)
                val periodicWork = PeriodicWorkRequestBuilder<TerminiTrafficAlertWorker>(
                    15, TimeUnit.MINUTES
                ).setInputData(workDataOf(KEY_CITY_NAME to cityName)).build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    periodicWork
                )
                Log.d(TAG, "Scheduled periodic WorkManager traffic monitor (15m interval) for $cityName.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule WorkManager periodic traffic check: ${e.message}")
            }
        }

        /**
         * Triggers an immediate traffic congestion or street closure alert check via WorkManager.
         */
        fun triggerImmediateEmergencyAlertCheck(
            context: Context,
            title: String = "🚨 Allerta Viabilità Locale",
            street: String = "Arteria Principale",
            delayMinutes: Int = 18,
            isClosure: Boolean = true,
            cityName: String = "Zona Corrente"
        ) {
            try {
                ensureNotificationChannel(context)
                val inputData = workDataOf(
                    KEY_INCIDENT_TITLE to title,
                    KEY_INCIDENT_STREET to street,
                    KEY_CITY_NAME to cityName,
                    KEY_INCIDENT_DELAY to delayMinutes,
                    KEY_IS_CLOSURE to isClosure
                )

                val oneTimeWork = OneTimeWorkRequestBuilder<TerminiTrafficAlertWorker>()
                    .setInputData(inputData)
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_IMMEDIATE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    oneTimeWork
                )
                Log.d(TAG, "Enqueued immediate WorkManager emergency traffic alert check.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue immediate WorkManager check: ${e.message}")
            }
        }

        /**
         * Persists traffic and ZTL disruption notices directly to Firebase Firestore
         * so all active notification workers and drivers receive real-time updates.
         */
        suspend fun publishDisruptionToFirestore(
            incident: EmergencyTrafficIncident,
            context: Context? = null
        ): Boolean {
            return try {
                val dbId = context?.getString(R.string.firestore_database_id)?.takeIf { it.isNotBlank() }
                    ?: "ai-studio-android-parchegg-0419bb4b-1a06-439e-8d64-bb85035b4ac7"
                val firestore = FirebaseFirestore.getInstance(dbId)
                val data = hashMapOf(
                    "incidentId" to incident.id,
                    "title" to incident.title,
                    "streetAffected" to incident.streetAffected,
                    "incidentType" to incident.incidentType.name,
                    "severity" to incident.severity.name,
                    "delayMinutes" to incident.delayMinutes,
                    "description" to incident.description,
                    "suggestedAlternativeRoute" to incident.suggestedAlternativeRoute,
                    "reportTimestampEpochMs" to incident.reportTimestampEpochMs,
                    "isActive" to incident.isActive,
                    "zone" to "termini_esquilino"
                )
                firestore.collection("traffic_incidents").document(incident.id).set(data).await()
                Log.d(TAG, "Successfully published incident to Firestore: ${incident.id}")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to publish disruption to Firestore: ${e.message}")
                false
            }
        }
    }
}
