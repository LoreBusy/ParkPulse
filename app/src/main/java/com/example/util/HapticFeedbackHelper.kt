package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.data.model.MicroArea
import com.example.data.model.RadarSubBlockDensity
import com.google.android.gms.maps.model.LatLng
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * HapticFeedbackHelper
 *
 * Provides subtle, tactile vibration alerts to elevate driver awareness:
 * 1. Monitored parking zone proximity: subtle double-tap pulse alert.
 * 2. High-density / congested area detected by AI: cautionary rhythmic alert.
 * 3. Community Contributor badge tier unlock: celebratory haptic burst.
 */
object HapticFeedbackHelper {

    private const val TAG = "HapticFeedbackHelper"

    // Cooldown trackers to prevent haptic fatigue while driving
    private val alertedZonesTimestamps = ConcurrentHashMap<String, Long>()
    private val alertedHighDensityTimestamps = ConcurrentHashMap<String, Long>()
    private const val COOLDOWN_MS = 45_000L // 45 seconds per zone

    /**
     * Vibrate subtle double-pulse when approaching a monitored parking zone.
     * Subtle pulse: 35ms on, 50ms off, 35ms on with light amplitude.
     */
    fun vibrateMonitoredZoneApproaching(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 35, 50, 35)
                val amplitudes = intArrayOf(0, 80, 0, 95) // Subtle amplitudes
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 35, 50, 35), -1)
            }
            Log.d(TAG, "Triggered subtle monitored parking zone haptic alert")
        } catch (e: Exception) {
            Log.w(TAG, "Haptic vibration skipped: ${e.message}")
        }
    }

    /**
     * Vibrate distinct cautionary pulse pattern when approaching an AI-detected high-density / congested zone.
     * Cautionary pulse: 50ms on, 60ms off, 75ms on with medium amplitude.
     */
    fun vibrateHighDensityAiAreaApproaching(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 50, 60, 75)
                val amplitudes = intArrayOf(0, 110, 0, 140) // Noticeable cautionary pulse
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 50, 60, 75), -1)
            }
            Log.d(TAG, "Triggered AI high-density cautionary haptic alert")
        } catch (e: Exception) {
            Log.w(TAG, "Haptic vibration skipped: ${e.message}")
        }
    }

    /**
     * Celebratory vibration burst for Community Contributor badge promotion.
     */
    fun vibrateBadgePromotion(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 40, 50, 60, 50, 90)
                val amplitudes = intArrayOf(0, 120, 0, 160, 0, 200)
                val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 40, 50, 60, 50, 90), -1)
            }
            Log.d(TAG, "Triggered Community Contributor badge promotion haptic")
        } catch (e: Exception) {
            Log.w(TAG, "Haptic vibration skipped: ${e.message}")
        }
    }

    /**
     * Evaluates user proximity to monitored parking micro-areas and triggers subtle haptics if entering range.
     * Threshold: ~250 meters.
     */
    fun checkAndVibrateMonitoredZoneProximity(
        context: Context,
        userLocation: LatLng,
        microAreas: List<MicroArea>,
        enabled: Boolean = true
    ): MicroArea? {
        if (!enabled) return null
        val now = System.currentTimeMillis()

        for (area in microAreas) {
            val dist = calculateDistanceMeters(
                userLocation.latitude,
                userLocation.longitude,
                area.latitude,
                area.longitude
            )
            if (dist <= 250) {
                val lastAlert = alertedZonesTimestamps[area.id] ?: 0L
                if (now - lastAlert > COOLDOWN_MS) {
                    alertedZonesTimestamps[area.id] = now
                    vibrateMonitoredZoneApproaching(context)
                    return area
                }
            }
        }
        return null
    }

    /**
     * Evaluates user proximity to AI-detected high-density congestion blocks or cameras.
     * Threshold: ~280 meters. Congestion >= 65%.
     */
    fun checkAndVibrateHighDensityProximity(
        context: Context,
        userLocation: LatLng,
        radarSubBlocks: List<RadarSubBlockDensity>,
        enabled: Boolean = true
    ): RadarSubBlockDensity? {
        if (!enabled) return null
        val now = System.currentTimeMillis()

        for (block in radarSubBlocks) {
            if (block.congestionPercent >= 65) {
                val dist = calculateDistanceMeters(
                    userLocation.latitude,
                    userLocation.longitude,
                    block.latitude,
                    block.longitude
                )
                if (dist <= 280) {
                    val lastAlert = alertedHighDensityTimestamps[block.id] ?: 0L
                    if (now - lastAlert > COOLDOWN_MS) {
                        alertedHighDensityTimestamps[block.id] = now
                        vibrateHighDensityAiAreaApproaching(context)
                        return block
                    }
                }
            }
        }
        return null
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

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

    fun resetCooldowns() {
        alertedZonesTimestamps.clear()
        alertedHighDensityTimestamps.clear()
    }
}
