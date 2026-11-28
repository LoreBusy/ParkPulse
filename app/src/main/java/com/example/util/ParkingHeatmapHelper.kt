package com.example.util

import android.graphics.Color
import com.example.data.model.DepartureSignal
import com.example.data.model.EmergencyIncidentType
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.IncidentSeverity
import com.example.data.model.MicroArea
import com.example.data.model.RadarSubBlockDensity
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.heatmaps.Gradient
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng

enum class HeatmapMetric {
    TRAFFIC_DENSITY,      // Real-time traffic congestion & circling demand around high-demand parking zones
    AVAILABILITY_DENSITY, // Real-time availability: Low (<35% Red), Medium (35-70% Amber), High (>70% Green/Cyan)
    SATURATION_DENSITY,   // High density = saturated parking / high congestion (Red/Orange)
    VACANCY_AVAILABILITY  // High density = available spots / easy parking (Green/Cyan)
}

data class HighDemandTrafficZone(
    val area: MicroArea,
    val trafficIntensityPercent: Int,
    val demandLevelIt: String,
    val demandLevelEn: String,
    val estimatedSearchMinutes: Int
)

object ParkingHeatmapHelper {

    // High-contrast Google Maps Traffic Congestion Gradient around High-Demand Parking Zones
    val TRAFFIC_DENSITY_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.argb(0, 0, 200, 83),     // Transparent clear edge
            Color.rgb(0, 230, 118),        // Flowing traffic
            Color.rgb(255, 193, 7),        // Moderate search traffic (Amber)
            Color.rgb(255, 109, 0),        // High demand congestion (Deep Orange)
            Color.rgb(229, 57, 53),        // Heavy congestion (Crimson)
            Color.rgb(183, 28, 28)         // Severe gridlock around hotspot
        )
        val startPoints = floatArrayOf(0.0f, 0.18f, 0.42f, 0.65f, 0.85f, 1.0f)
        Gradient(colors, startPoints)
    }

    // 3-tier Real-time Availability Density Gradient: Low (<35% Red), Medium (35-70% Amber), High (>70% Green/Cyan)
    val AVAILABILITY_DENSITY_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.rgb(229, 57, 53),     // Low availability (<35%): Red / Crimson
            Color.rgb(244, 67, 54),     // Bright Crimson Red
            Color.rgb(255, 179, 0),     // Medium availability (35-70%): Amber / Yellow
            Color.rgb(255, 214, 0),     // Vivid Gold
            Color.rgb(76, 175, 80),     // High availability (>70%): Green
            Color.rgb(0, 230, 118)      // Bright Neon Mint Green
        )
        val startPoints = floatArrayOf(0.0f, 0.32f, 0.45f, 0.68f, 0.82f, 1.0f)
        Gradient(colors, startPoints)
    }

    // Classic thermal gradient for Parking Saturation / Congestion
    val SATURATION_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.argb(0, 76, 175, 80),      // Transparent Green (low congestion)
            Color.rgb(139, 195, 74),          // Light Green
            Color.rgb(255, 235, 59),          // Amber / Yellow (medium saturation)
            Color.rgb(255, 152, 0),           // Deep Orange (high saturation)
            Color.rgb(229, 57, 53),           // Red (critical saturation)
            Color.rgb(183, 28, 28)            // Dark Crimson (100% full / no spots)
        )
        val startPoints = floatArrayOf(0.0f, 0.20f, 0.45f, 0.68f, 0.88f, 1.0f)
        Gradient(colors, startPoints)
    }

    // Modern cool-to-warm gradient for Available Spots / Vacancies
    val VACANCY_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.argb(0, 33, 150, 243),     // Transparent Blue
            Color.rgb(38, 198, 218),          // Cyan
            Color.rgb(76, 175, 80),           // Green
            Color.rgb(255, 214, 0)            // Vivid Gold
        )
        val startPoints = floatArrayOf(0.0f, 0.35f, 0.70f, 1.0f)
        Gradient(colors, startPoints)
    }

    /**
     * Identifies high-demand parking zones from current micro-areas, nearby congestion sub-blocks,
     * and emergency traffic incidents in the active area (city-agnostic).
     */
    fun identifyHighDemandParkingZones(
        microAreas: List<MicroArea>,
        radarSubBlocks: List<RadarSubBlockDensity> = emptyList(),
        activeIncidents: List<EmergencyTrafficIncident> = emptyList()
    ): List<HighDemandTrafficZone> {
        if (microAreas.isEmpty()) return emptyList()

        return microAreas.mapNotNull { area ->
            val areaPos = LatLng(area.latitude, area.longitude)
            val demandPressure = (100 - area.baselineAvailability).coerceIn(0, 100)

            val nearbyBlockMaxCongestion = radarSubBlocks
                .filter { block ->
                    SmartNavigatorEngine.calculateDistanceMeters(
                        areaPos,
                        LatLng(block.latitude, block.longitude)
                    ) <= 950.0
                }
                .maxOfOrNull { it.congestionPercent }

            val nearbyIncidentBoost = activeIncidents
                .filter { inc ->
                    inc.isActive && (
                        inc.streetAffected.contains(area.streetName, ignoreCase = true) ||
                            area.streetName.contains(inc.streetAffected, ignoreCase = true) ||
                            inc.streetAffected.contains(area.name, ignoreCase = true)
                        )
                }
                .maxOfOrNull { inc ->
                    if (inc.incidentType == EmergencyIncidentType.STREET_CLOSURE ||
                        inc.severity == IncidentSeverity.CRITICAL
                    ) {
                        26
                    } else {
                        16
                    }
                } ?: 0

            val departureQueueBoost = (area.upcomingDeparturesCount * 3).coerceAtMost(12)
            val rawTrafficIntensity = if (nearbyBlockMaxCongestion != null) {
                (demandPressure * 0.58 + nearbyBlockMaxCongestion * 0.42).toInt()
            } else {
                demandPressure
            }
            val totalIntensity = (rawTrafficIntensity + nearbyIncidentBoost + departureQueueBoost).coerceIn(5, 100)

            if (totalIntensity >= 52 || area.baselineAvailability <= 48) {
                val isCritical = totalIntensity >= 75 || area.baselineAvailability <= 28
                HighDemandTrafficZone(
                    area = area,
                    trafficIntensityPercent = totalIntensity,
                    demandLevelIt = if (isCritical) "Critica" else "Alta",
                    demandLevelEn = if (isCritical) "Critical" else "High",
                    estimatedSearchMinutes = (totalIntensity / 8).coerceIn(4, 24)
                )
            } else {
                null
            }
        }.sortedByDescending { it.trafficIntensityPercent }
    }

    /**
     * Builds a collection of WeightedLatLng points representing real-time parking or traffic density
     * around the active micro-areas, nearby congestion sub-blocks, and road incidents.
     */
    fun buildRealtimeDensityPoints(
        microAreas: List<MicroArea>,
        activeSignals: List<DepartureSignal> = emptyList(),
        metric: HeatmapMetric = HeatmapMetric.AVAILABILITY_DENSITY,
        radarSubBlocks: List<RadarSubBlockDensity> = emptyList(),
        trafficIncidents: List<EmergencyTrafficIncident> = emptyList()
    ): List<WeightedLatLng> {
        if (microAreas.isEmpty()) return emptyList()

        val points = mutableListOf<WeightedLatLng>()
        val areaCentroid = LatLng(
            microAreas.map { it.latitude }.average(),
            microAreas.map { it.longitude }.average()
        )
        val highDemandMap = if (metric == HeatmapMetric.TRAFFIC_DENSITY) {
            identifyHighDemandParkingZones(microAreas, radarSubBlocks, trafficIncidents)
                .associateBy { it.area.id }
        } else {
            emptyMap()
        }

        microAreas.forEach { area ->
            val center = LatLng(area.latitude, area.longitude)
            val baseAvailability = area.baselineAvailability.coerceIn(0, 100)
            val hasActiveSignal = activeSignals.any { it.microAreaId == area.id }

            val intensity = when (metric) {
                HeatmapMetric.TRAFFIC_DENSITY -> {
                    val hotspot = highDemandMap[area.id]
                    if (hotspot != null) {
                        (hotspot.trafficIntensityPercent / 100.0).coerceIn(0.45, 1.0)
                    } else {
                        // Calm / abundant areas get subtle traffic intensity so critical hubs dominate
                        val demand = (100 - baseAvailability) / 100.0
                        (demand * 0.45).coerceIn(0.10, 0.36)
                    }
                }
                HeatmapMetric.AVAILABILITY_DENSITY -> {
                    var avail = baseAvailability.toDouble()
                    if (hasActiveSignal) avail += 25.0
                    if (area.activeSignalsCount > 0) avail += (area.activeSignalsCount * 12.0)
                    (avail / 100.0).coerceIn(0.08, 1.0)
                }
                HeatmapMetric.SATURATION_DENSITY -> {
                    var sat = (100 - baseAvailability).toDouble()
                    if (hasActiveSignal) sat -= 25.0
                    if (area.activeSignalsCount > 0) sat -= (area.activeSignalsCount * 12.0)
                    (sat / 100.0).coerceIn(0.08, 1.0)
                }
                HeatmapMetric.VACANCY_AVAILABILITY -> {
                    var vac = baseAvailability.toDouble()
                    if (hasActiveSignal) vac += 30.0
                    (vac / 100.0).coerceIn(0.08, 1.0)
                }
            }

            // Primary micro-area centroid weight
            points.add(WeightedLatLng(center, intensity))

            // Feeder street segments / circling traffic rings around each zone
            val offsets = if (metric == HeatmapMetric.TRAFFIC_DENSITY && highDemandMap.containsKey(area.id)) {
                listOf(
                    Pair(0.00042, 0.0),
                    Pair(-0.00042, 0.0),
                    Pair(0.0, 0.00048),
                    Pair(0.0, -0.00048),
                    Pair(0.00028, 0.00032),
                    Pair(-0.00028, -0.00032)
                )
            } else {
                listOf(
                    Pair(0.00030, 0.00025),
                    Pair(-0.00030, -0.00025),
                    Pair(0.00015, -0.00020),
                    Pair(-0.00015, 0.00020)
                )
            }
            val subWeightFactor = if (metric == HeatmapMetric.TRAFFIC_DENSITY) 0.82 else 0.75
            offsets.forEach { (dLat, dLng) ->
                val subPos = LatLng(area.latitude + dLat, area.longitude + dLng)
                points.add(WeightedLatLng(subPos, (intensity * subWeightFactor).coerceIn(0.06, 1.0)))
            }
        }

        // Incorporate nearby radar congestion sub-blocks and road incidents strictly within 25km of active city centroid
        if (metric == HeatmapMetric.TRAFFIC_DENSITY) {
            radarSubBlocks.filter { block ->
                SmartNavigatorEngine.calculateDistanceMeters(
                    areaCentroid,
                    LatLng(block.latitude, block.longitude)
                ) <= 25_000.0
            }.forEach { block ->
                val blockWeight = (block.congestionPercent / 100.0).coerceIn(0.18, 1.0)
                points.add(WeightedLatLng(LatLng(block.latitude, block.longitude), blockWeight))
            }

            microAreas.filter { area ->
                trafficIncidents.any { inc ->
                    inc.isActive && (
                        inc.streetAffected.contains(area.streetName, ignoreCase = true) ||
                            area.streetName.contains(inc.streetAffected, ignoreCase = true) ||
                            inc.streetAffected.contains(area.name, ignoreCase = true)
                        )
                }
            }.forEach { impactedArea ->
                points.add(WeightedLatLng(LatLng(impactedArea.latitude, impactedArea.longitude), 0.96))
            }
        }

        // Add Rome reference saturation anchors ONLY when viewing Rome (within 15 km of 41.8992, 12.5028)
        val isNearRome = microAreas.any { area ->
            SmartNavigatorEngine.calculateDistanceMeters(
                LatLng(area.latitude, area.longitude),
                LatLng(41.8992, 12.5028)
            ) <= 15_000.0
        }
        if (isNearRome && metric == HeatmapMetric.SATURATION_DENSITY) {
            val terminiPoints = listOf(
                WeightedLatLng(LatLng(41.9015, 12.5015), 0.90),
                WeightedLatLng(LatLng(41.9000, 12.5020), 0.85),
                WeightedLatLng(LatLng(41.8975, 12.5045), 0.70)
            )
            points.addAll(terminiPoints)
        } else if (metric == HeatmapMetric.SATURATION_DENSITY && microAreas.isNotEmpty()) {
            microAreas.sortedBy { it.baselineAvailability }.take(2).forEach { hotspot ->
                points.add(
                    WeightedLatLng(
                        LatLng(hotspot.latitude, hotspot.longitude),
                        ((100 - hotspot.baselineAvailability) / 100.0).coerceIn(0.45, 0.95)
                    )
                )
            }
        }

        return points
    }

    /**
     * Builds and configures a Google Maps HeatmapTileProvider with the desired parameters.
     */
    fun createHeatmapProvider(
        points: List<WeightedLatLng>,
        metric: HeatmapMetric = HeatmapMetric.AVAILABILITY_DENSITY,
        radius: Int = 42,
        opacity: Double = 0.78
    ): HeatmapTileProvider? {
        if (points.isEmpty()) return null

        val gradient = when (metric) {
            HeatmapMetric.TRAFFIC_DENSITY -> TRAFFIC_DENSITY_GRADIENT
            HeatmapMetric.AVAILABILITY_DENSITY -> AVAILABILITY_DENSITY_GRADIENT
            HeatmapMetric.SATURATION_DENSITY -> SATURATION_GRADIENT
            HeatmapMetric.VACANCY_AVAILABILITY -> VACANCY_GRADIENT
        }

        return HeatmapTileProvider.Builder()
            .weightedData(points)
            .radius(radius.coerceIn(10, 50))
            .opacity(opacity.coerceIn(0.0, 1.0))
            .gradient(gradient)
            .build()
    }
}
