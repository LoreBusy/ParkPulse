package com.example.util

import android.graphics.Color
import com.example.data.model.ActiveNavigationSession
import com.example.data.model.EmergencyTrafficIncident
import com.example.data.model.IncidentSeverity
import com.example.data.model.MicroArea
import com.example.data.model.RadarSubBlockDensity
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.heatmaps.Gradient
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class TerminiCongestionTier(
    val labelIt: String,
    val labelEn: String,
    val strokeArgb: Int,
    val fillArgb: Int
) {
    SMOOTH(
        labelIt = "Scorrevole",
        labelEn = "Smooth",
        strokeArgb = 0xFF00E676.toInt(),
        fillArgb = 0x2200E676
    ),
    MODERATE(
        labelIt = "Moderato",
        labelEn = "Moderate",
        strokeArgb = 0xFFFFB300.toInt(),
        fillArgb = 0x26FFB300
    ),
    HEAVY(
        labelIt = "Intenso",
        labelEn = "Heavy",
        strokeArgb = 0xFFFF6D00.toInt(),
        fillArgb = 0x2EFF6D00
    ),
    CRITICAL(
        labelIt = "Congestionato",
        labelEn = "Congested",
        strokeArgb = 0xFFFF1744.toInt(),
        fillArgb = 0x36FF1744
    );

    companion object {
        fun fromPercent(percent: Int): TerminiCongestionTier = when {
            percent >= 78 -> CRITICAL
            percent >= 58 -> HEAVY
            percent >= 38 -> MODERATE
            else -> SMOOTH
        }
    }
}

data class TerminiTrafficCorridor(
    val id: String,
    val corridorName: String,
    val points: List<LatLng>,
    val congestionPercent: Int,
    val tier: TerminiCongestionTier,
    val averageSpeedKmh: Int,
    val estimatedDelayMinutes: Int,
    val isUserNearCorridor: Boolean = false
)

data class TerminiEsquilinoTrafficOverlayState(
    val zonePolygonPoints: List<LatLng> = TerminiTrafficCongestionOverlayHelper.TERMINI_ESQUILINO_BOUNDARY,
    val corridors: List<TerminiTrafficCorridor> = emptyList(),
    val overallCongestionPercent: Int = 62,
    val overallTier: TerminiCongestionTier = TerminiCongestionTier.HEAVY,
    val hotspotLabel: String = "Piazza dei Cinquecento / Via Giolitti",
    val activeNavigationCorridorName: String? = null,
    val weightedHeatmapPoints: List<WeightedLatLng> = emptyList(),
    val updateSequence: Int = 1,
    val lastUpdatedEpochMs: Long = System.currentTimeMillis(),
    val isNavigationTrackingActive: Boolean = false,
    val areaTitle: String = "Termini–Esquilino",
    val centerLocation: LatLng = TerminiTrafficCongestionOverlayHelper.TERMINI_CENTER,
    val isRealTimeGpsAnchored: Boolean = false
)

/**
 * Real-time geolocation & navigation traffic congestion overlay engine for Google Maps.
 * Renders the detailed Termini–Esquilino district network when near Rome Termini, and
 * dynamically anchors an interactive polygonal perimeter, local arterial corridors, active
 * navigation route segments, and weighted heatmap around the user's real-time GPS location
 * anywhere on Earth as they move and navigate.
 */
object TerminiTrafficCongestionOverlayHelper {

    val TERMINI_CENTER = LatLng(41.9002, 12.5020)

    /**
     * Polygon perimeter framing the Termini–Esquilino district in Rome.
     */
    val TERMINI_ESQUILINO_BOUNDARY: List<LatLng> = listOf(
        LatLng(41.9045, 12.4982),
        LatLng(41.9038, 12.5090),
        LatLng(41.8942, 12.5112),
        LatLng(41.8918, 12.5030),
        LatLng(41.8958, 12.4958),
        LatLng(41.9016, 12.4962)
    )

    private data class CorridorDefinition(
        val id: String,
        val name: String,
        val streetKeywords: List<String>,
        val baseCongestion: Int,
        val points: List<LatLng>
    )

    private val corridorDefinitions = listOf(
        CorridorDefinition(
            id = "corr_cinquecento",
            name = "Piazza dei Cinquecento",
            streetKeywords = listOf("Cinquecento", "Termini", "Repubblica"),
            baseCongestion = 76,
            points = listOf(
                LatLng(41.9018, 12.4988),
                LatLng(41.9009, 12.5008),
                LatLng(41.9003, 12.5024)
            )
        ),
        CorridorDefinition(
            id = "corr_giolitti",
            name = "Via Giovanni Giolitti",
            streetKeywords = listOf("Giolitti", "Ala Binari"),
            baseCongestion = 72,
            points = listOf(
                LatLng(41.9002, 12.5015),
                LatLng(41.8986, 12.5042),
                LatLng(41.8966, 12.5072)
            )
        ),
        CorridorDefinition(
            id = "corr_marsala",
            name = "Via Marsala",
            streetKeywords = listOf("Marsala", "Termini Nord"),
            baseCongestion = 66,
            points = listOf(
                LatLng(41.9022, 12.5002),
                LatLng(41.9028, 12.5032),
                LatLng(41.9024, 12.5065)
            )
        ),
        CorridorDefinition(
            id = "corr_cavour",
            name = "Via Cavour • Esquilino",
            streetKeywords = listOf("Cavour", "Santa Maria"),
            baseCongestion = 60,
            points = listOf(
                LatLng(41.9006, 12.4995),
                LatLng(41.8983, 12.4981),
                LatLng(41.8958, 12.4962)
            )
        ),
        CorridorDefinition(
            id = "corr_principe_amedeo",
            name = "Via Principe Amedeo",
            streetKeywords = listOf("Principe Amedeo", "Turati"),
            baseCongestion = 54,
            points = listOf(
                LatLng(41.8994, 12.4992),
                LatLng(41.8982, 12.5018),
                LatLng(41.8964, 12.5045)
            )
        ),
        CorridorDefinition(
            id = "corr_vittorio_merulana",
            name = "Piazza Vittorio • Via Merulana",
            streetKeywords = listOf("Vittorio", "Merulana", "Esquilino"),
            baseCongestion = 50,
            points = listOf(
                LatLng(41.8965, 12.5028),
                LatLng(41.8948, 12.5046),
                LatLng(41.8927, 12.5052)
            )
        )
    )

    val TERMINI_OVERLAY_GRADIENT: Gradient by lazy {
        val colors = intArrayOf(
            Color.argb(0, 0, 230, 118),
            Color.rgb(0, 230, 118),     // Smooth
            Color.rgb(255, 179, 0),     // Moderate
            Color.rgb(255, 109, 0),     // Heavy
            Color.rgb(255, 23, 68)      // Critical
        )
        val startPoints = floatArrayOf(0.0f, 0.22f, 0.48f, 0.72f, 1.0f)
        Gradient(colors, startPoints)
    }

    /**
     * Dynamically calculates real-time traffic congestion levels around the user's real-time
     * geolocation position or active navigation vehicle location (defaulting to Termini–Esquilino
     * when nearby or prior to initial GPS fix).
     */
    fun computeTerminiEsquilinoCongestion(
        microAreas: List<MicroArea> = emptyList(),
        radarSubBlocks: List<RadarSubBlockDensity> = emptyList(),
        activeIncidents: List<EmergencyTrafficIncident> = emptyList(),
        activeNavigation: ActiveNavigationSession? = null,
        userLocation: LatLng? = null,
        updateSequence: Int = 1,
        nowEpochMs: Long = System.currentTimeMillis(),
        cityLabel: String? = null
    ): TerminiEsquilinoTrafficOverlayState {
        val trackerPosition = activeNavigation?.currentVehicleLocation ?: userLocation
        val navStep = activeNavigation?.currentStepIndex ?: 0
        val zonePolygon: List<LatLng>
        val activeDefinitions: List<CorridorDefinition>
        val effectiveCenter: LatLng
        val resolvedAreaTitle: String

        if (trackerPosition == null || isLocationNearTerminiEsquilino(trackerPosition)) {
            effectiveCenter = trackerPosition ?: TERMINI_CENTER
            zonePolygon = TERMINI_ESQUILINO_BOUNDARY
            activeDefinitions = corridorDefinitions
            resolvedAreaTitle = if (trackerPosition != null) {
                "Area GPS • Termini–Esquilino"
            } else {
                "Termini–Esquilino"
            }
        } else {
            effectiveCenter = trackerPosition
            zonePolygon = buildDynamicZonePolygon(effectiveCenter, radiusMeters = 680.0)
            activeDefinitions = buildDynamicGeoCorridors(
                center = effectiveCenter,
                microAreas = microAreas,
                activeNavigation = activeNavigation
            )
            val stepStreet = activeNavigation?.steps?.getOrNull(navStep)?.streetName?.takeIf { it.isNotBlank() }
            resolvedAreaTitle = when {
                stepStreet != null -> "Traffico Live • $stepStreet"
                !cityLabel.isNullOrBlank() -> "Area GPS • $cityLabel"
                else -> "Traffico GPS Vicino a Te"
            }
        }

        val computedCorridors = activeDefinitions.mapIndexed { idx, def ->
            val midPoint = def.points[def.points.size / 2]

            val nearbyAreas = microAreas.filter { area ->
                def.streetKeywords.any { kw ->
                    kw.isNotBlank() && (area.streetName.contains(kw, ignoreCase = true) ||
                        area.name.contains(kw, ignoreCase = true))
                } || SmartNavigatorEngine.calculateDistanceMeters(
                    LatLng(area.latitude, area.longitude),
                    midPoint
                ) <= 380.0
            }
            val areaDemandPercent = if (nearbyAreas.isNotEmpty()) {
                nearbyAreas.map { (100 - it.baselineAvailability).coerceIn(10, 95) }.average().toInt()
            } else {
                def.baseCongestion
            }

            val nearbyBlockPercent = radarSubBlocks.firstOrNull { block ->
                SmartNavigatorEngine.calculateDistanceMeters(
                    LatLng(block.latitude, block.longitude),
                    midPoint
                ) <= 450.0
            }?.congestionPercent

            val incidentBoost = activeIncidents.filter { inc ->
                inc.isActive && def.streetKeywords.any { kw ->
                    kw.isNotBlank() && inc.streetAffected.contains(kw, ignoreCase = true)
                }
            }.maxOfOrNull { inc ->
                if (inc.severity == IncidentSeverity.CRITICAL) 22 else 12
            } ?: 0

            val isNearUser = trackerPosition != null && def.points.any { pt ->
                SmartNavigatorEngine.calculateDistanceMeters(trackerPosition, pt) <= 420.0
            }
            val navPhaseWave = if (activeNavigation != null) {
                val wave = sin((updateSequence + navStep * 2 + idx) * 0.9) * 8.0
                wave.toInt() + if (isNearUser && activeNavigation.currentSpeedKmh < 20) 6 else 0
            } else {
                val wave = sin((updateSequence + idx) * 0.75) * 4.0
                wave.toInt()
            }

            val blendedBase = if (nearbyBlockPercent != null) {
                (def.baseCongestion * 0.40 + areaDemandPercent * 0.35 + nearbyBlockPercent * 0.25).toInt()
            } else {
                (def.baseCongestion * 0.55 + areaDemandPercent * 0.45).toInt()
            }

            val finalPercent = (blendedBase + incidentBoost + navPhaseWave).coerceIn(18, 98)
            val tier = TerminiCongestionTier.fromPercent(finalPercent)
            val avgSpeed = when (tier) {
                TerminiCongestionTier.SMOOTH -> 36
                TerminiCongestionTier.MODERATE -> 24
                TerminiCongestionTier.HEAVY -> 15
                TerminiCongestionTier.CRITICAL -> 8
            }
            val delayMin = (finalPercent / 14).coerceIn(1, 14)

            TerminiTrafficCorridor(
                id = def.id,
                corridorName = def.name,
                points = def.points,
                congestionPercent = finalPercent,
                tier = tier,
                averageSpeedKmh = avgSpeed,
                estimatedDelayMinutes = delayMin,
                isUserNearCorridor = isNearUser
            )
        }

        val overallPercent = if (computedCorridors.isNotEmpty()) {
            computedCorridors.map { it.congestionPercent }.average().toInt().coerceIn(15, 98)
        } else {
            58
        }
        val peakCorridor = computedCorridors.maxByOrNull { it.congestionPercent }
        val activeCorridor = computedCorridors.firstOrNull { it.isUserNearCorridor } ?: peakCorridor

        val weightedPoints = mutableListOf<WeightedLatLng>()
        computedCorridors.forEach { corridor ->
            val intensity = (corridor.congestionPercent / 100.0).coerceIn(0.18, 1.0)
            corridor.points.forEach { pt ->
                weightedPoints.add(WeightedLatLng(pt, intensity))
            }
            if (corridor.points.size >= 2) {
                for (i in 0 until corridor.points.lastIndex) {
                    val a = corridor.points[i]
                    val b = corridor.points[i + 1]
                    weightedPoints.add(
                        WeightedLatLng(
                            LatLng((a.latitude + b.latitude) / 2.0, (a.longitude + b.longitude) / 2.0),
                            (intensity * 0.92).coerceIn(0.15, 1.0)
                        )
                    )
                }
            }
        }

        return TerminiEsquilinoTrafficOverlayState(
            zonePolygonPoints = zonePolygon,
            corridors = computedCorridors,
            overallCongestionPercent = overallPercent,
            overallTier = TerminiCongestionTier.fromPercent(overallPercent),
            hotspotLabel = peakCorridor?.corridorName ?: resolvedAreaTitle,
            activeNavigationCorridorName = activeCorridor?.corridorName,
            weightedHeatmapPoints = weightedPoints,
            updateSequence = updateSequence,
            lastUpdatedEpochMs = nowEpochMs,
            isNavigationTrackingActive = activeNavigation != null,
            areaTitle = resolvedAreaTitle,
            centerLocation = effectiveCenter,
            isRealTimeGpsAnchored = trackerPosition != null
        )
    }

    private fun buildDynamicZonePolygon(center: LatLng, radiusMeters: Double): List<LatLng> {
        val latOffset = radiusMeters / 111_320.0
        val cosLat = cos(Math.toRadians(center.latitude)).coerceAtLeast(0.25)
        val lngOffset = radiusMeters / (111_320.0 * cosLat)
        return (0 until 6).map { i ->
            val angle = Math.toRadians((i * 60 + 15).toDouble())
            LatLng(
                center.latitude + sin(angle) * latOffset,
                center.longitude + cos(angle) * lngOffset
            )
        }
    }

    private fun buildDynamicGeoCorridors(
        center: LatLng,
        microAreas: List<MicroArea>,
        activeNavigation: ActiveNavigationSession?
    ): List<CorridorDefinition> {
        val corridors = mutableListOf<CorridorDefinition>()
        val cosLat = cos(Math.toRadians(center.latitude)).coerceAtLeast(0.25)
        val stepLat = 0.0032
        val stepLng = 0.0032 / cosLat

        // 1. If actively navigating, highlight immediate ahead route corridor in real time
        if (activeNavigation != null && activeNavigation.routePolyline.size >= 2) {
            val routeSlice = activeNavigation.routePolyline.take(6)
            val streetLabel = activeNavigation.steps.getOrNull(activeNavigation.currentStepIndex)?.streetName
                ?.takeIf { it.isNotBlank() } ?: "Tratta Attuale"
            corridors.add(
                CorridorDefinition(
                    id = "geo_corr_nav_active",
                    name = streetLabel,
                    streetKeywords = listOf(streetLabel),
                    baseCongestion = 68,
                    points = routeSlice
                )
            )
        }

        // 2. Add arterial corridors linked to nearest live micro-areas around GPS
        val nearAreas = microAreas
            .sortedBy {
                SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(it.latitude, it.longitude))
            }
            .take(3)

        nearAreas.forEachIndexed { index, area ->
            val p = LatLng(area.latitude, area.longitude)
            val dLat = if (index % 2 == 0) 0.0018 else -0.0014
            val dLng = (if (index % 2 == 0) -0.0018 else 0.0020) / cosLat
            corridors.add(
                CorridorDefinition(
                    id = "geo_corr_area_${area.id}",
                    name = area.streetName.ifBlank { area.name },
                    streetKeywords = listOf(area.streetName, area.name),
                    baseCongestion = (100 - area.baselineAvailability).coerceIn(28, 92),
                    points = listOf(
                        LatLng(p.latitude - dLat, p.longitude - dLng),
                        p,
                        LatLng(p.latitude + dLat, p.longitude + dLng)
                    )
                )
            )
        }

        // 3. Ensure balanced cardinal arteries around the user's real-time GPS coordinate
        if (corridors.size < 4) {
            corridors.add(
                CorridorDefinition(
                    id = "geo_corr_ns",
                    name = "Asse Nord–Sud Locale",
                    streetKeywords = listOf("Nord", "Sud"),
                    baseCongestion = 64,
                    points = listOf(
                        LatLng(center.latitude - stepLat, center.longitude - stepLng * 0.2),
                        center,
                        LatLng(center.latitude + stepLat, center.longitude + stepLng * 0.2)
                    )
                )
            )
            corridors.add(
                CorridorDefinition(
                    id = "geo_corr_ew",
                    name = "Asse Est–Ovest Locale",
                    streetKeywords = listOf("Est", "Ovest"),
                    baseCongestion = 54,
                    points = listOf(
                        LatLng(center.latitude - stepLat * 0.15, center.longitude - stepLng),
                        center,
                        LatLng(center.latitude + stepLat * 0.15, center.longitude + stepLng)
                    )
                )
            )
            corridors.add(
                CorridorDefinition(
                    id = "geo_corr_ring",
                    name = "Anello Circolare Zona",
                    streetKeywords = listOf("Anello", "Ring"),
                    baseCongestion = 48,
                    points = listOf(
                        LatLng(center.latitude + stepLat * 0.7, center.longitude - stepLng * 0.7),
                        LatLng(center.latitude + stepLat * 0.8, center.longitude + stepLng * 0.6),
                        LatLng(center.latitude - stepLat * 0.6, center.longitude + stepLng * 0.8)
                    )
                )
            )
        }

        return corridors
    }

    fun createTerminiHeatmapProvider(
        overlayState: TerminiEsquilinoTrafficOverlayState,
        radius: Int = 46,
        opacity: Double = 0.72
    ): HeatmapTileProvider? {
        if (overlayState.weightedHeatmapPoints.isEmpty()) return null
        return HeatmapTileProvider.Builder()
            .weightedData(overlayState.weightedHeatmapPoints)
            .radius(radius.coerceIn(10, 50))
            .opacity(opacity.coerceIn(0.0, 1.0))
            .gradient(TERMINI_OVERLAY_GRADIENT)
            .build()
    }

    fun isLocationNearTerminiEsquilino(location: LatLng?): Boolean {
        if (location == null) return false
        return abs(location.latitude - TERMINI_CENTER.latitude) < 0.08 &&
            abs(location.longitude - TERMINI_CENTER.longitude) < 0.08
    }
}
