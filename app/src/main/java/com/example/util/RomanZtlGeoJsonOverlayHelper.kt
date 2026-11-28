package com.example.util

import androidx.compose.ui.graphics.Color
import com.example.data.model.ZtlGate
import com.example.data.model.ZtlZone
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.google.maps.android.SphericalUtil
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/**
 * Helper for RFC 7946 ZTL (Zona a Traffico Limitato) / LEZ GeoJSON representation,
 * overlay rendering, and real-time geospatial boundary evaluation using Maps Utils (PolyUtil / SphericalUtil).
 */
data class ZtlGeoJsonFeature(
    val id: String,
    val name: String,
    val description: String,
    val polygonPoints: List<LatLng>,
    val fillColor: Color = Color(0x35D32F2F),     // Semi-transparent Red (#35D32F2F)
    val strokeColor: Color = Color(0xFFE53935),   // Vivid Red Stroke (#FFE53935)
    val strokeWidth: Float = 4.5f,
    val warningMessage: String,
    val scheduleSummary: String,
    val fineRangeText: String = "83€ – 332€ + spese notifica",
    val canonicalZoneId: String = id
) {
    fun centroid(): LatLng {
        if (polygonPoints.isEmpty()) return LatLng(0.0, 0.0)
        // Exclude duplicated closing vertex in average if polygon ring is closed
        val pts = if (polygonPoints.size > 1 && polygonPoints.first() == polygonPoints.last()) {
            polygonPoints.dropLast(1)
        } else {
            polygonPoints
        }
        val avgLat = pts.map { it.latitude }.average()
        val avgLng = pts.map { it.longitude }.average()
        return LatLng(avgLat, avgLng)
    }
}

data class GeoJsonZtlEvaluation(
    val matchedFeature: ZtlGeoJsonFeature,
    val matchedZone: ZtlZone,
    val isInsidePolygon: Boolean,
    val isActiveNow: Boolean,
    val distanceToBoundaryMeters: Int,
    val nearestGate: ZtlGate? = null
)

object RomanZtlGeoJsonOverlayHelper {

    const val DEFAULT_APPROACH_BUFFER_METERS = 180

    /**
     * Standard RFC 7946 GeoJSON FeatureCollection defining Rome's primary ZTL restricted polygons.
     * Note: In standard GeoJSON, coordinate order is [longitude, latitude].
     */
    val ROMA_ZTL_GEOJSON_STRING: String = """
    {
      "type": "FeatureCollection",
      "name": "Roma_ZTL_Boundaries_Official",
      "crs": {
        "type": "name",
        "properties": {
          "name": "urn:ogc:def:crs:OGC:1.3:CRS84"
        }
      },
      "features": [
        {
          "type": "Feature",
          "properties": {
            "id": "ztl_roma_centro_storico",
            "canonicalZoneId": "centro_storico",
            "name": "ZTL Centro Storico Roma",
            "description": "Cuore storico di Roma: Quirinale, Fontana di Trevi, Pantheon, Piazza Navona, Campo de' Fiori e Fori Imperiali.",
            "fillColor": "#35D32F2F",
            "strokeColor": "#E53935",
            "warning": "ZTL Attiva: Accesso vietato ai veicoli non autorizzati senza permesso Roma Servizi per la Mobilità.",
            "schedule": "Diurna: Lun-Ven 06:30-18:00, Sab 14:00-18:00 | Notturna: Ven-Sab 23:00-03:00",
            "fine": "83€ – 332€ (Art. 7 CdS)"
          },
          "geometry": {
            "type": "Polygon",
            "coordinates": [
              [
                [12.4760, 41.9100],
                [12.4840, 41.9080],
                [12.4890, 41.9050],
                [12.4930, 41.9020],
                [12.4980, 41.8970],
                [12.4940, 41.8900],
                [12.4890, 41.8880],
                [12.4800, 41.8890],
                [12.4720, 41.8920],
                [12.4680, 41.8980],
                [12.4700, 41.9050],
                [12.4760, 41.9100]
              ]
            ]
          }
        },
        {
          "type": "Feature",
          "properties": {
            "id": "ztl_roma_trastevere",
            "canonicalZoneId": "trastevere",
            "name": "ZTL Trastevere",
            "description": "Rione Trastevere: Piazza Santa Maria in Trastevere, Piazza Trilussa, Isola Tiberina fino a Porta Portese.",
            "fillColor": "#35D32F2F",
            "strokeColor": "#E53935",
            "warning": "Varchi elettronici attivi con lettura targhe automatica a tutti gli ingressi da Lungotevere.",
            "schedule": "Diurna: Tutti i giorni 06:30-10:00 | Notturna: Ven-Sab 21:30-03:00 (anche Gio da Maggio a Ottobre)",
            "fine": "83€ – 332€ (Art. 7 CdS)"
          },
          "geometry": {
            "type": "Polygon",
            "coordinates": [
              [
                [12.4690, 41.8915],
                [12.4750, 41.8900],
                [12.4765, 41.8850],
                [12.4730, 41.8810],
                [12.4660, 41.8830],
                [12.4650, 41.8880],
                [12.4690, 41.8915]
              ]
            ]
          }
        },
        {
          "type": "Feature",
          "properties": {
            "id": "ztl_roma_san_lorenzo",
            "canonicalZoneId": "san_lorenzo",
            "name": "ZTL San Lorenzo",
            "description": "Quartiere San Lorenzo adiacente a Stazione Termini / Scalo San Lorenzo e Università La Sapienza.",
            "fillColor": "#35D32F2F",
            "strokeColor": "#E53935",
            "warning": "Controllo elettronico telecamere VeriVarchi su Via Tiburtina e Via dei Volsci.",
            "schedule": "Notturna: Ven-Sab 21:30-03:00 (Maggio-Ottobre anche Mer-Gio)",
            "fine": "83€ – 332€ (Art. 7 CdS)"
          },
          "geometry": {
            "type": "Polygon",
            "coordinates": [
              [
                [12.5120, 41.8995],
                [12.5195, 41.9020],
                [12.5230, 41.8980],
                [12.5180, 41.8940],
                [12.5130, 41.8960],
                [12.5120, 41.8995]
              ]
            ]
          }
        },
        {
          "type": "Feature",
          "properties": {
            "id": "ztl_roma_testaccio",
            "canonicalZoneId": "testaccio",
            "name": "ZTL Testaccio",
            "description": "Rione Testaccio: compreso tra Via Marmorata, Lungotevere Testaccio e Monte dei Cocci.",
            "fillColor": "#35D32F2F",
            "strokeColor": "#E53935",
            "warning": "Varco attivo a presidio della movida notturna del quartiere Testaccio.",
            "schedule": "Notturna: Ven-Sab 23:00-03:00",
            "fine": "83€ – 332€ (Art. 7 CdS)"
          },
          "geometry": {
            "type": "Polygon",
            "coordinates": [
              [
                [12.4760, 41.8810],
                [12.4820, 41.8790],
                [12.4810, 41.8740],
                [12.4730, 41.8750],
                [12.4720, 41.8790],
                [12.4760, 41.8810]
              ]
            ]
          }
        },
        {
          "type": "Feature",
          "properties": {
            "id": "ztl_roma_monti_esquilino_boundary",
            "canonicalZoneId": "ztl_roma_monti_esquilino_boundary",
            "name": "Confine ZTL Rione Monti / Termini",
            "description": "Fascia di confine ZTL lungo Via Cavour, Via Panisperna e Via dei Serpenti a ridosso della Stazione Termini.",
            "fillColor": "#35D32F2F",
            "strokeColor": "#E53935",
            "warning": "Varco Via Cavour alt. Via Farini a 350m da Termini: altissimo rischio di svolta accidentale!",
            "schedule": "Lun-Ven 06:30-18:00, Sab 14:00-18:00",
            "fine": "83€ – 332€ (Art. 7 CdS)"
          },
          "geometry": {
            "type": "Polygon",
            "coordinates": [
              [
                [12.4925, 41.8995],
                [12.4975, 41.8980],
                [12.4960, 41.8935],
                [12.4905, 41.8950],
                [12.4925, 41.8995]
              ]
            ]
          }
        }
      ]
    }
    """.trimIndent()

    private fun resolveCanonicalZoneId(rawId: String): String {
        return when (rawId) {
            "ztl_roma_centro_storico" -> "centro_storico"
            "ztl_roma_trastevere" -> "trastevere"
            "ztl_roma_san_lorenzo" -> "san_lorenzo"
            "ztl_roma_testaccio" -> "testaccio"
            else -> rawId
        }
    }

    /**
     * Parses standard RFC 7946 GeoJSON FeatureCollection into strongly-typed ZtlGeoJsonFeature items.
     */
    fun parseGeoJsonFeatures(geoJson: String = ROMA_ZTL_GEOJSON_STRING): List<ZtlGeoJsonFeature> {
        val features = mutableListOf<ZtlGeoJsonFeature>()
        try {
            val root = JSONObject(geoJson)
            val jsonFeatures = root.optJSONArray("features") ?: return emptyList()

            for (i in 0 until jsonFeatures.length()) {
                val featureObj = jsonFeatures.getJSONObject(i)
                val props = featureObj.optJSONObject("properties") ?: JSONObject()
                val geom = featureObj.optJSONObject("geometry") ?: continue

                val type = geom.optString("type")
                if (type.equals("Polygon", ignoreCase = true)) {
                    val coordsArray = geom.optJSONArray("coordinates")
                    if (coordsArray != null && coordsArray.length() > 0) {
                        val ring = coordsArray.getJSONArray(0)
                        val points = mutableListOf<LatLng>()
                        for (j in 0 until ring.length()) {
                            val coord = ring.getJSONArray(j)
                            val lon = coord.getDouble(0)
                            val lat = coord.getDouble(1)
                            points.add(LatLng(lat, lon))
                        }

                        if (points.isNotEmpty()) {
                            val id = props.optString("id", "ztl_$i")
                            val canonicalId = props.optString("canonicalZoneId", "").ifBlank {
                                resolveCanonicalZoneId(id)
                            }
                            val name = props.optString("name", "ZTL Zone")
                            val desc = props.optString("description", "")
                            val warn = props.optString("warning", "Zona a Traffico Limitato")
                            val sched = props.optString("schedule", "Verifica orari varchi ZTL locali")
                            val fine = props.optString("fine", "83€ – 332€ + spese notifica")

                            features.add(
                                ZtlGeoJsonFeature(
                                    id = id,
                                    name = name,
                                    description = desc,
                                    polygonPoints = points,
                                    fillColor = Color(0x35D32F2F),    // Semi-transparent red
                                    strokeColor = Color(0xFFE53935),  // Vibrant red stroke
                                    warningMessage = warn,
                                    scheduleSummary = sched,
                                    fineRangeText = fine,
                                    canonicalZoneId = canonicalId
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return features
    }

    /**
     * Converts any ZtlZone list into a standard RFC 7946 GeoJSON FeatureCollection string.
     */
    fun buildGeoJsonFeatureCollection(zones: List<ZtlZone>): String {
        val root = JSONObject().apply {
            put("type", "FeatureCollection")
            put("name", "ParkPulse_Universal_ZTL_Boundaries")
        }
        val featureArray = JSONArray()
        for (zone in zones) {
            if (zone.polygonPoints.size < 3) continue
            val closedRing = if (zone.polygonPoints.first() == zone.polygonPoints.last()) {
                zone.polygonPoints
            } else {
                zone.polygonPoints + zone.polygonPoints.first()
            }
            val ringArray = JSONArray()
            for (pt in closedRing) {
                ringArray.put(JSONArray().apply {
                    put(pt.longitude)
                    put(pt.latitude)
                })
            }
            val props = JSONObject().apply {
                put("id", zone.id)
                put("canonicalZoneId", zone.id)
                put("name", zone.name)
                put("description", zone.description)
                put("warning", zone.description)
                put("schedule", "${zone.dayActiveSchedule} | ${zone.nightActiveSchedule}")
                put("fine", zone.fineInfo)
            }
            val geom = JSONObject().apply {
                put("type", "Polygon")
                put("coordinates", JSONArray().apply { put(ringArray) })
            }
            featureArray.put(JSONObject().apply {
                put("type", "Feature")
                put("properties", props)
                put("geometry", geom)
            })
        }
        root.put("features", featureArray)
        return root.toString()
    }

    /**
     * Cached list of parsed Roman GeoJSON features for immediate UI rendering.
     */
    val ROMA_ZTL_FEATURES: List<ZtlGeoJsonFeature> by lazy {
        parseGeoJsonFeatures(ROMA_ZTL_GEOJSON_STRING)
    }

    /**
     * Cached GeoJSON features for all non-Rome worldwide zones (Milan, Florence, Turin, Bologna, Naples, Paris, London, etc.).
     */
    private val EXTRA_WORLD_GEOJSON_FEATURES: List<ZtlGeoJsonFeature> by lazy {
        val nonRomeZones = ZtlZone.ALL_KNOWN_ZTL_ZONES.filter { zone ->
            ROMA_ZTL_FEATURES.none { it.canonicalZoneId == zone.id }
        }
        parseGeoJsonFeatures(buildGeoJsonFeatureCollection(nonRomeZones))
    }

    /**
     * Returns unified GeoJSON overlay features combining Rome's official GeoJSON overlay
     * and dynamic RFC 7946 GeoJSON features for any provided or known ZtlZones.
     */
    fun getAllOverlayFeatures(extraZones: List<ZtlZone> = ZtlZone.ALL_KNOWN_ZTL_ZONES): List<ZtlGeoJsonFeature> {
        val byCanonicalId = linkedMapOf<String, ZtlGeoJsonFeature>()
        for (f in ROMA_ZTL_FEATURES) {
            byCanonicalId[f.canonicalZoneId] = f
        }
        for (f in EXTRA_WORLD_GEOJSON_FEATURES) {
            byCanonicalId.putIfAbsent(f.canonicalZoneId, f)
        }
        val missingZones = extraZones.filter { zone -> !byCanonicalId.containsKey(zone.id) }
        if (missingZones.isNotEmpty()) {
            val dynamicFeatures = parseGeoJsonFeatures(buildGeoJsonFeatureCollection(missingZones))
            for (f in dynamicFeatures) {
                byCanonicalId.putIfAbsent(f.canonicalZoneId, f)
            }
        }
        return byCanonicalId.values.toList()
    }

    /**
     * Filters GeoJSON ZTL overlay polygons near a reference coordinate (for map rendering & local monitoring).
     */
    fun getFeaturesNear(
        referenceLoc: LatLng,
        maxDistanceMeters: Double = 40_000.0,
        extraZones: List<ZtlZone> = ZtlZone.ALL_KNOWN_ZTL_ZONES
    ): List<ZtlGeoJsonFeature> {
        return getAllOverlayFeatures(extraZones).filter { feature ->
            if (isPointInPolygon(referenceLoc, feature.polygonPoints)) return@filter true
            val centerDist = SphericalUtil.computeDistanceBetween(referenceLoc, feature.centroid())
            centerDist <= maxDistanceMeters ||
                feature.polygonPoints.any { SphericalUtil.computeDistanceBetween(referenceLoc, it) <= maxDistanceMeters }
        }
    }

    /**
     * Evaluates whether a GeoJSON ZTL feature is currently active for the given calendar.
     */
    fun isFeatureCurrentlyActive(
        feature: ZtlGeoJsonFeature,
        calendar: Calendar = Calendar.getInstance(),
        extraZones: List<ZtlZone> = ZtlZone.ALL_KNOWN_ZTL_ZONES
    ): Boolean {
        val canonical = feature.canonicalZoneId

        // Italian public holiday exemption for Rome daytime ZTL boundaries
        val isRomeFeature = feature.id.startsWith("ztl_roma_") ||
            canonical in setOf("centro_storico", "trastevere", "san_lorenzo", "testaccio", "ztl_roma_monti_esquilino_boundary")
        if (isRomeFeature) {
            val romeCal = (calendar.clone() as Calendar).apply {
                timeZone = TimeZone.getTimeZone("Europe/Rome")
            }
            val (isHoliday, _) = ZtlStatusHelper.checkItalianHoliday(romeCal)
            val hour = romeCal.get(Calendar.HOUR_OF_DAY)
            val minute = romeCal.get(Calendar.MINUTE)
            val mins = hour * 60 + minute
            val dow = romeCal.get(Calendar.DAY_OF_WEEK)
            // Holiday exempts daytime ZTL (night carryover still follows ZtlZone rules)
            if (isHoliday && mins in 360..1200) {
                return false
            }
            if (canonical == "ztl_roma_monti_esquilino_boundary") {
                val isWeekdayDay = (dow in Calendar.MONDAY..Calendar.FRIDAY) && (mins in 390..1080)
                val isSatDay = (dow == Calendar.SATURDAY) && (mins in 840..1080)
                return isWeekdayDay || isSatDay
            }
            val linkedRomeZone = (extraZones + ZtlZone.ALL_KNOWN_ZTL_ZONES).firstOrNull {
                it.id == canonical || it.id == feature.id
            }
            if (linkedRomeZone != null) {
                return linkedRomeZone.isCurrentlyActive(romeCal)
            }
        }

        val linkedZone = (extraZones + ZtlZone.ALL_KNOWN_ZTL_ZONES).firstOrNull {
            it.id == canonical || it.id == feature.id
        }
        if (linkedZone != null) {
            return linkedZone.isCurrentlyActive(calendar)
        }

        // Fallback schedule parsing for custom GeoJSON overlays
        val sched = feature.scheduleSummary.lowercase()
        if (sched.contains("24h") || sched.contains("24/7")) return true
        val dow = calendar.get(Calendar.DAY_OF_WEEK)
        val mins = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return (dow in Calendar.MONDAY..Calendar.FRIDAY && mins in 420..1140) ||
            (dow == Calendar.SATURDAY && mins in 840..1080)
    }

    /**
     * Converts a GeoJSON ZtlGeoJsonFeature into a ZtlZone model for alerts & routing integration.
     */
    fun toZtlZone(
        feature: ZtlGeoJsonFeature,
        extraZones: List<ZtlZone> = ZtlZone.ALL_KNOWN_ZTL_ZONES
    ): ZtlZone {
        val existing = (extraZones + ZtlZone.ALL_KNOWN_ZTL_ZONES).firstOrNull {
            it.id == feature.canonicalZoneId || it.id == feature.id
        }
        if (existing != null) return existing

        val defaultGates = if (feature.polygonPoints.isNotEmpty()) {
            listOf(
                ZtlGate(
                    name = "Varco ${feature.name}",
                    street = feature.description.take(48).ifBlank { feature.name },
                    latitude = feature.polygonPoints.first().latitude,
                    longitude = feature.polygonPoints.first().longitude,
                    activeHours = feature.scheduleSummary,
                    isCameraActive = true
                )
            )
        } else {
            emptyList()
        }

        return ZtlZone(
            id = feature.canonicalZoneId,
            name = feature.name,
            description = feature.description.ifBlank { feature.warningMessage },
            polygonPoints = feature.polygonPoints,
            dayActiveSchedule = feature.scheduleSummary,
            nightActiveSchedule = feature.scheduleSummary,
            fineInfo = feature.fineRangeText,
            gates = defaultGates
        )
    }

    /**
     * Checks if a point lies within any of the GeoJSON ZTL polygons.
     */
    fun isPointInsideAnyZtl(
        point: LatLng,
        features: List<ZtlGeoJsonFeature> = ROMA_ZTL_FEATURES
    ): ZtlGeoJsonFeature? {
        return features.firstOrNull { feature ->
            isPointInPolygon(point, feature.polygonPoints)
        }
    }

    fun isPointInPolygon(point: LatLng, polygon: List<LatLng>): Boolean {
        if (polygon.size < 3) return false
        return try {
            PolyUtil.containsLocation(point, polygon, true)
        } catch (_: Exception) {
            rayCastPointInPolygon(point, polygon)
        }
    }

    /**
     * Calculates exact distance in meters from [point] to the GeoJSON polygon boundary (0 if inside).
     */
    fun distanceToFeatureBoundaryMeters(point: LatLng, feature: ZtlGeoJsonFeature): Int {
        val poly = feature.polygonPoints
        if (poly.size < 3) return Int.MAX_VALUE
        if (isPointInPolygon(point, poly)) return 0

        var minMeters = Double.MAX_VALUE
        for (i in 0 until poly.size) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            val edgeDist = try {
                PolyUtil.distanceToLine(point, a, b)
            } catch (_: Exception) {
                SphericalUtil.computeDistanceBetween(point, a)
            }
            if (edgeDist < minMeters) {
                minMeters = edgeDist
            }
        }
        return minMeters.toInt().coerceAtLeast(1)
    }

    /**
     * Evaluates device coordinates against active GeoJSON ZTL polygon overlays, detecting both
     * direct entry (inside polygon) and imminent perimeter approach (within [approachRadiusMeters]).
     */
    fun evaluateGeoJsonLocation(
        location: LatLng,
        features: List<ZtlGeoJsonFeature> = getAllOverlayFeatures(),
        calendar: Calendar = Calendar.getInstance(),
        approachRadiusMeters: Int = DEFAULT_APPROACH_BUFFER_METERS,
        extraZones: List<ZtlZone> = ZtlZone.ALL_KNOWN_ZTL_ZONES,
        alreadyInsideFeatureIds: Set<String> = emptySet()
    ): GeoJsonZtlEvaluation? {
        val evaluations = features.mapNotNull { feature ->
            val isActive = isFeatureCurrentlyActive(feature, calendar, extraZones)
            if (!isActive) return@mapNotNull null

            val zone = toZtlZone(feature, extraZones)
            val isInside = isPointInPolygon(location, feature.polygonPoints)
            val boundaryDist = if (isInside) 0 else distanceToFeatureBoundaryMeters(location, feature)

            var nearestGate: ZtlGate? = null
            var minGateDist = Int.MAX_VALUE
            for (gate in zone.gates) {
                val gateDist = SphericalUtil.computeDistanceBetween(
                    location,
                    LatLng(gate.latitude, gate.longitude)
                ).toInt()
                if (gateDist < minGateDist) {
                    minGateDist = gateDist
                    nearestGate = gate
                }
            }

            val effectiveDist = minOf(boundaryDist, minGateDist)
            if (isInside || effectiveDist <= approachRadiusMeters) {
                GeoJsonZtlEvaluation(
                    matchedFeature = feature,
                    matchedZone = zone,
                    isInsidePolygon = isInside,
                    isActiveNow = true,
                    distanceToBoundaryMeters = if (isInside) 0 else effectiveDist,
                    nearestGate = nearestGate
                )
            } else {
                null
            }
        }

        // Prioritize currently inside polygon first, preferring newly entered polygons on overlaps,
        // then closest active ZTL boundary.
        return evaluations.minWithOrNull(
            compareByDescending<GeoJsonZtlEvaluation> { it.isInsidePolygon }
                .thenByDescending { it.isInsidePolygon && !alreadyInsideFeatureIds.contains(it.matchedFeature.id) }
                .thenBy { it.distanceToBoundaryMeters }
        )
    }

    private fun rayCastPointInPolygon(point: LatLng, polygon: List<LatLng>): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val xi = polygon[i].latitude
            val yi = polygon[i].longitude
            val xj = polygon[j].latitude
            val yj = polygon[j].longitude

            val intersect = ((yi > point.longitude) != (yj > point.longitude)) &&
                (point.latitude < (xj - xi) * (point.longitude - yi) / (yj - yi) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}
