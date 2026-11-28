package com.example.util

import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.DepartureSignal
import com.example.data.model.MicroArea
import com.example.data.model.ParkingOccupancyStatus
import com.example.widget.FavoriteParkingWidgetUpdater

/**
 * Tracks real-time changes in available parking spots per micro-area so map overlays
 * can trigger expanding pulse halos and smooth visual fill-level animations.
 */
data class SpotAvailabilityChangeEvent(
    val areaId: String,
    val areaName: String,
    val previousSpots: Int,
    val newSpots: Int,
    val previousAvailabilityPercent: Int,
    val newAvailabilityPercent: Int,
    val triggeredAtMs: Long
) {
    val deltaSpots: Int get() = newSpots - previousSpots
    val deltaPercent: Int get() = newAvailabilityPercent - previousAvailabilityPercent
    val isIncrease: Boolean get() = deltaSpots > 0 || (deltaSpots == 0 && deltaPercent >= 0)

    val previousFillFraction: Float
        get() = (previousAvailabilityPercent.coerceIn(0, 100) / 100f).coerceIn(0.06f, 1.0f)

    val targetFillFraction: Float
        get() = (newAvailabilityPercent.coerceIn(0, 100) / 100f).coerceIn(0.06f, 1.0f)

    fun formatBadgeText(isItalian: Boolean = true): String {
        val spotPart = when {
            deltaSpots > 0 -> "↑ +$deltaSpots posti"
            deltaSpots < 0 -> "↓ $deltaSpots posti"
            deltaPercent > 0 -> "↑ +$deltaPercent%"
            deltaPercent < 0 -> "↓ $deltaPercent%"
            else -> "Live"
        }
        return if (isItalian) {
            "$areaName: $spotPart ($newSpots liberi • $newAvailabilityPercent%)"
        } else {
            "$areaName: $spotPart ($newSpots free • $newAvailabilityPercent%)"
        }
    }
}

object SpotAvailabilityAnimationHelper {
    const val PULSE_ANIMATION_DURATION_MS = 4_200L

    fun computeEffectiveAvailabilityPercent(
        area: MicroArea,
        activeSignals: List<DepartureSignal>,
        crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val report = crowdSourcedReports[area.id]
        if (report?.status == ParkingOccupancyStatus.FULL) {
            return 0
        }
        val signalBonus = activeSignals.count { it.microAreaId == area.id && it.expiryEpochMs > nowMs } * 4
        val reportAdj = when (report?.status) {
            ParkingOccupancyStatus.FREE -> maxOf(area.baselineAvailability, report.reportedAvailabilityPercent)
            ParkingOccupancyStatus.MODERATE -> minOf(area.baselineAvailability, report.reportedAvailabilityPercent)
            ParkingOccupancyStatus.FULL -> 0
            null -> area.baselineAvailability
        }
        return (reportAdj + signalBonus).coerceIn(0, 100)
    }

    fun computeEffectiveFreeSpots(
        area: MicroArea,
        activeSignals: List<DepartureSignal>,
        crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val report = crowdSourcedReports[area.id]
        if (report?.status == ParkingOccupancyStatus.FULL) {
            return 0
        }
        return FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(
            area = area.copy(
                baselineAvailability = computeEffectiveAvailabilityPercent(
                    area = area,
                    activeSignals = activeSignals,
                    crowdSourcedReports = crowdSourcedReports,
                    nowMs = nowMs
                )
            ),
            activeSignals = activeSignals,
            nowMs = nowMs
        )
    }

    /**
     * Compares current live counts against [previousSnapshots] (areaId -> (freeSpots, availPercent)),
     * mutates [previousSnapshots] in-place, and returns any newly triggered real-time change events.
     */
    fun detectSpotChanges(
        areas: List<MicroArea>,
        activeSignals: List<DepartureSignal>,
        crowdSourcedReports: Map<String, CrowdSourcedVacancyReport>,
        previousSnapshots: MutableMap<String, Pair<Int, Int>>,
        nowMs: Long = System.currentTimeMillis()
    ): List<SpotAvailabilityChangeEvent> {
        val events = mutableListOf<SpotAvailabilityChangeEvent>()
        for (area in areas) {
            val currentAvail = computeEffectiveAvailabilityPercent(area, activeSignals, crowdSourcedReports, nowMs)
            val currentSpots = computeEffectiveFreeSpots(area, activeSignals, crowdSourcedReports, nowMs)
            val prev = previousSnapshots[area.id]
            previousSnapshots[area.id] = currentSpots to currentAvail
            if (prev != null && (prev.first != currentSpots || prev.second != currentAvail)) {
                events.add(
                    SpotAvailabilityChangeEvent(
                        areaId = area.id,
                        areaName = area.name,
                        previousSpots = prev.first,
                        newSpots = currentSpots,
                        previousAvailabilityPercent = prev.second,
                        newAvailabilityPercent = currentAvail,
                        triggeredAtMs = nowMs
                    )
                )
            }
        }
        return events
    }

    fun computeAnimatedFillFraction(
        currentPercent: Int,
        activeEvent: SpotAvailabilityChangeEvent?,
        nowMs: Long = System.currentTimeMillis()
    ): Float {
        val target = (currentPercent.coerceIn(0, 100) / 100f).coerceIn(0.06f, 1.0f)
        if (activeEvent == null) return target
        val elapsed = (nowMs - activeEvent.triggeredAtMs).coerceAtLeast(0L)
        if (elapsed >= 950L) return target
        val t = (elapsed / 950f).coerceIn(0f, 1f)
        // Smooth easeOutCubic interpolation from previous fill level to new fill level
        val eased = 1f - (1f - t) * (1f - t) * (1f - t)
        val start = activeEvent.previousFillFraction
        return (start + (target - start) * eased).coerceIn(0.06f, 1.0f)
    }
}
