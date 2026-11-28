package com.example.util

import android.content.Context
import android.util.Log
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import java.util.TimeZone

data class ZtlGateApproachingEvent(
    val gate: ZtlGate,
    val zone: ZtlZone,
    val distanceMeters: Int,
    val isZoneActive: Boolean,
    val activeSchedule: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Location-based Geofence service that monitors user GPS proximity to electronic ZTL entry points (varchi).
 * When the user approaches within the 250m geofence radius of an active ZTL camera gate,
 * it triggers a clean, non-intrusive alert notification informing them of its active status.
 */
object ZtlGeofenceService {
    private const val TAG = "ZtlGeofenceService"
    const val GEOFENCE_RADIUS_METERS = 250
    private const val ALERT_THROTTLE_PER_GATE_MS = 60_000L // Alert max once per minute per gate

    private val lastAlertTimestampPerGate = mutableMapOf<String, Long>()

    /**
     * Evaluates current user GPS coordinates against all known Roman ZTL entry gates.
     * If within the geofence perimeter of an active restricted gate, triggers the notification
     * and returns the approaching event.
     */
    fun evaluateApproachingGates(
        userLocation: LatLng,
        context: Context? = null,
        forceAlert: Boolean = false,
        calendar: Calendar = Calendar.getInstance(TimeZone.getTimeZone("Europe/Rome")),
        candidateZones: List<ZtlZone> = ZtlZone.getZtlZonesNear(userLocation, 30.0)
    ): ZtlGateApproachingEvent? {
        val now = System.currentTimeMillis()

        for (zone in candidateZones) {
            val isActive = zone.isCurrentlyActive(calendar)
            val schedule = if (zone.isCurrentlyActive(calendar)) {
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                if (hour in 6..19) zone.dayActiveSchedule else zone.nightActiveSchedule
            } else {
                zone.dayActiveSchedule
            }

            for (gate in zone.gates) {
                val distance = ZtlLiveMonitorService.calculateDistanceMeters(
                    userLocation.latitude,
                    userLocation.longitude,
                    gate.latitude,
                    gate.longitude
                )

                if (distance <= GEOFENCE_RADIUS_METERS || forceAlert) {
                    val event = ZtlGateApproachingEvent(
                        gate = gate,
                        zone = zone,
                        distanceMeters = distance,
                        isZoneActive = isActive,
                        activeSchedule = schedule,
                        timestampMs = now
                    )

                    val lastAlertTime = lastAlertTimestampPerGate[gate.name] ?: 0L
                    val shouldNotify = forceAlert || (now - lastAlertTime > ALERT_THROTTLE_PER_GATE_MS)

                    if (shouldNotify && isActive && context != null) {
                        lastAlertTimestampPerGate[gate.name] = now
                        try {
                            ZtlNotificationHelper.sendZtlGateApproachingAlert(
                                context = context,
                                gateName = gate.name,
                                zoneName = zone.name,
                                distanceMeters = distance,
                                activeHours = schedule
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Error triggering geofence alert: ${e.message}")
                        }
                    }

                    return event
                }
            }
        }

        return null
    }

    /**
     * Resets throttled alert timestamps (useful for unit tests or fresh drives).
     */
    fun resetThrottle() {
        lastAlertTimestampPerGate.clear()
    }
}
