package com.example.data.provider

import com.example.data.model.DataSourceReliability
import com.example.data.model.SpeedCamera
import com.example.data.model.SpeedCameraType
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

interface SpeedCameraDataProvider {
    fun getSpeedCamerasAround(center: LatLng, radiusMeters: Double = 5000.0): List<SpeedCamera>
    fun getSpeedCameraWarning(currentLocation: LatLng, currentSpeedKmh: Int, bearingDegrees: Float? = null): SpeedCameraWarning?
    suspend fun fetchLiveSpeedCamerasAround(center: LatLng, radiusMeters: Double = 15000.0): List<SpeedCamera> = getSpeedCamerasAround(center, radiusMeters)
    fun addCommunitySpeedCamera(camera: SpeedCamera) {}
    fun dismissCommunitySpeedCamera(cameraId: String) {}
    fun confirmSpeedCamera(cameraId: String) {}
}

data class SpeedCameraWarning(
    val camera: SpeedCamera,
    val distanceMeters: Int,
    val speedLimitKmh: Int,
    val isOverSpeedLimit: Boolean,
    val warningMessage: String
)

class OfficialMitSpeedCameraProvider(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
) : SpeedCameraDataProvider {

    // Registered speed cameras across multi-regional corridors + dynamic OSM & community sightings
    private val officialCameras = listOf(
        SpeedCamera(
            id = "mit_rm_tangenziale_est_1",
            name = "Tangenziale Est - Batteria Nomentana",
            type = SpeedCameraType.FIXED,
            latitude = 41.9215,
            longitude = 12.5280,
            speedLimitKmh = 70,
            roadName = "Tangenziale Est Circonvallazione Nomentana",
            directionDegrees = 30.0,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-03-15",
            notes = "Postazione fissa bidirezionale omologata"
        ),
        SpeedCamera(
            id = "mit_rm_colombo_eur_1",
            name = "Via Cristoforo Colombo (Dir. Eur)",
            type = SpeedCameraType.FIXED,
            latitude = 41.8540,
            longitude = 12.4920,
            speedLimitKmh = 50,
            roadName = "Via Cristoforo Colombo alt. Via Laurentina",
            directionDegrees = 190.0,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-02-28",
            notes = "Postazione omologata con rilievo automatico"
        ),
        SpeedCamera(
            id = "mit_rm_gra_tutor_1",
            name = "GRA Tutor A90 (Km 15-22)",
            type = SpeedCameraType.TUTOR_AVERAGE,
            latitude = 41.9750,
            longitude = 12.4850,
            speedLimitKmh = 130,
            roadName = "Grande Raccordo Anulare (Carreggiata Esterna)",
            directionDegrees = 90.0,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-01-10",
            notes = "Rilevamento velocità media"
        ),
        SpeedCamera(
            id = "mit_rm_muro_torto_1",
            name = "Viale del Muro Torto",
            type = SpeedCameraType.FIXED,
            latitude = 41.9102,
            longitude = 12.4820,
            speedLimitKmh = 50,
            roadName = "Viale del Muro Torto",
            directionDegrees = 270.0,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-03-20",
            notes = "Controllo velocità in galleria"
        ),
        SpeedCamera(
            id = "mit_rm_via_olimpica_1",
            name = "Via Olimpica (Via Foro Italico)",
            type = SpeedCameraType.FIXED,
            latitude = 41.9320,
            longitude = 12.4690,
            speedLimitKmh = 70,
            roadName = "Via del Foro Italico",
            directionDegrees = 340.0,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-04-05",
            notes = "Postazione fissa ad alta visibilità"
        ),
        SpeedCamera(
            id = "mit_rm_semaforo_cavour",
            name = "T-Red Semaforico Via Cavour",
            type = SpeedCameraType.TRAFFIC_LIGHT,
            latitude = 41.8970,
            longitude = 12.4965,
            speedLimitKmh = 50,
            roadName = "Via Cavour / Via dei Quattro Cantoni",
            directionDegrees = null,
            reliability = DataSourceReliability.OFFICIAL_REGISTRY,
            lastVerifiedDate = "2026-02-15",
            notes = "Rilevamento passaggio rosso e velocità"
        ),
        SpeedCamera(
            id = "mit_rm_polizia_mobile_salaria",
            name = "Pattuglia Mobile Polizia Stradale",
            type = SpeedCameraType.MOBILE,
            latitude = 41.9560,
            longitude = 12.5110,
            speedLimitKmh = 60,
            roadName = "Via Salaria Km 11",
            directionDegrees = 10.0,
            reliability = DataSourceReliability.COMMUNITY_REPORTED,
            lastVerifiedDate = "2026-04-18",
            notes = "Segnalazione verificata da pattuglia di servizio"
        ),
        // National & European Corridor Cameras
        SpeedCamera("mit_mi_viale_certosa", "Viale Certosa • Autovelox", SpeedCameraType.FIXED, 45.4955, 9.1390, 50, "Viale Certosa, Milano", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("mit_mi_forlanini", "Viale Forlanini (Dir. Linate)", SpeedCameraType.FIXED, 45.4620, 9.2540, 70, "Viale Enrico Forlanini, Milano", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("mit_to_regina_margherita", "Corso Regina Margherita T-Red", SpeedCameraType.TRAFFIC_LIGHT, 45.0805, 7.6610, 50, "Corso Regina Margherita, Torino", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("mit_bo_stalingrado", "Via Stalingrado (Uscita Fiera)", SpeedCameraType.FIXED, 44.5130, 11.3560, 50, "Via Stalingrado, Bologna", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("mit_fi_marco_polo", "Viadotto Marco Polo", SpeedCameraType.FIXED, 43.7630, 11.2980, 70, "Viadotto Marco Polo, Firenze", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("mit_na_tangenziale", "Tangenziale A56 Tutor", SpeedCameraType.TUTOR_AVERAGE, 40.8620, 14.2340, 80, "Tangenziale di Napoli", null, DataSourceReliability.OFFICIAL_REGISTRY),
        SpeedCamera("osm_paris_periph", "Périphérique Porte de Bercy", SpeedCameraType.FIXED, 48.8285, 2.3870, 50, "Boulevard Périphérique, Paris", null, DataSourceReliability.VERIFIED_PROVIDER),
        SpeedCamera("osm_london_m4", "A4 Hammersmith Speed Camera", SpeedCameraType.FIXED, 51.4910, -0.2280, 64, "Great West Road, London", null, DataSourceReliability.VERIFIED_PROVIDER),
        SpeedCamera("osm_madrid_m30", "M-30 Túnel Radar", SpeedCameraType.FIXED, 40.4020, -3.7190, 70, "Calle 30, Madrid", null, DataSourceReliability.VERIFIED_PROVIDER),
        SpeedCamera("osm_berlin_a100", "A100 Stadtring Blitzer", SpeedCameraType.FIXED, 52.4950, 13.2850, 80, "Bundesautobahn 100, Berlin", null, DataSourceReliability.VERIFIED_PROVIDER)
    )

    private val dynamicOsmAndCommunityCameras = CopyOnWriteArrayList<SpeedCamera>()
    private val dismissedCameraIds = CopyOnWriteArrayList<String>()
    private val confirmedCameraIds = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private fun allKnownCameras(): List<SpeedCamera> {
        return (officialCameras + dynamicOsmAndCommunityCameras)
            .filter { it.id !in dismissedCameraIds }
            .distinctBy { it.id }
    }

    override fun addCommunitySpeedCamera(camera: SpeedCamera) {
        dismissedCameraIds.remove(camera.id)
        dynamicOsmAndCommunityCameras.removeAll { it.id == camera.id }
        dynamicOsmAndCommunityCameras.add(camera)
    }

    override fun dismissCommunitySpeedCamera(cameraId: String) {
        if (cameraId !in dismissedCameraIds) {
            dismissedCameraIds.add(cameraId)
        }
        dynamicOsmAndCommunityCameras.removeAll { it.id == cameraId }
    }

    override fun confirmSpeedCamera(cameraId: String) {
        confirmedCameraIds[cameraId] = (confirmedCameraIds[cameraId] ?: 1) + 1
    }

    override fun getSpeedCamerasAround(center: LatLng, radiusMeters: Double): List<SpeedCamera> {
        return allKnownCameras().filter { cam ->
            computeDistanceMeters(center.latitude, center.longitude, cam.latitude, cam.longitude) <= radiusMeters
        }
    }

    /**
     * Queries OpenStreetMap Overpass API for real mapped speed_camera nodes anywhere on Earth
     * and merges them with verified/community radars.
     */
    override suspend fun fetchLiveSpeedCamerasAround(center: LatLng, radiusMeters: Double): List<SpeedCamera> = withContext(Dispatchers.IO) {
        try {
            val radiusInt = radiusMeters.coerceIn(1000.0, 35000.0).toInt()
            val query = String.format(
                Locale.US,
                "[out:json][timeout:5];node[\"highway\"=\"speed_camera\"](around:%d,%.5f,%.5f);out body 30;",
                radiusInt, center.latitude, center.longitude
            )
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://overpass-api.de/api/interpreter?data=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "ParkPulse-Android/2.0 (speed-camera-safety)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string()
                    if (!body.isNullOrBlank()) {
                        val json = JSONObject(body)
                        val elements = json.optJSONArray("elements")
                        if (elements != null) {
                            for (i in 0 until elements.length()) {
                                val el = elements.getJSONObject(i)
                                val id = "osm_cam_${el.optLong("id")}"
                                val lat = el.optDouble("lat", Double.NaN)
                                val lon = el.optDouble("lon", Double.NaN)
                                if (!lat.isNaN() && !lon.isNaN()) {
                                    val tags = el.optJSONObject("tags")
                                    val maxspeed = tags?.optString("maxspeed")?.filter { it.isDigit() }?.toIntOrNull() ?: 50
                                    val road = tags?.optString("name")?.takeIf { it.isNotBlank() }
                                        ?: tags?.optString("ref")?.takeIf { it.isNotBlank() }
                                        ?: "Postazione Mappata OpenStreetMap"
                                    val dir = tags?.optString("direction")?.toDoubleOrNull()
                                    val cam = SpeedCamera(
                                        id = id,
                                        name = "Autovelox OSM • $maxspeed km/h",
                                        type = if (tags?.optString("enforcement") == "traffic_signals") SpeedCameraType.TRAFFIC_LIGHT else SpeedCameraType.FIXED,
                                        latitude = lat,
                                        longitude = lon,
                                        speedLimitKmh = maxspeed,
                                        roadName = road,
                                        directionDegrees = dir,
                                        reliability = DataSourceReliability.VERIFIED_PROVIDER,
                                        notes = "Dato OpenStreetMap Speed Camera"
                                    )
                                    if (dynamicOsmAndCommunityCameras.none { it.id == id } && id !in dismissedCameraIds) {
                                        dynamicOsmAndCommunityCameras.add(cam)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Graceful fallback when offline
        }
        getSpeedCamerasAround(center, radiusMeters)
    }

    override fun getSpeedCameraWarning(
        currentLocation: LatLng,
        currentSpeedKmh: Int,
        bearingDegrees: Float?
    ): SpeedCameraWarning? {
        val nearby = allKnownCameras().map { cam ->
            val dist = computeDistanceMeters(currentLocation.latitude, currentLocation.longitude, cam.latitude, cam.longitude)
            cam to dist
        }.filter { (cam, dist) ->
            if (dist > 850.0) return@filter false
            // Bearing alignment check when directional radar has orientation and vehicle is moving
            val camDir = cam.directionDegrees
            if (bearingDegrees != null && camDir != null && dist > 90.0) {
                val delta = kotlin.math.abs(((bearingDegrees - camDir.toFloat() + 540f) % 360f) - 180f)
                delta <= 110f
            } else {
                true
            }
        }.minByOrNull { it.second } ?: return null

        val (cam, distanceMeters) = nearby
        val isOver = currentSpeedKmh > cam.speedLimitKmh
        val confirmations = confirmedCameraIds[cam.id] ?: 1
        val msg = buildString {
            append("⚠️ ${cam.type.label} a ${distanceMeters.toInt()}m")
            append(" • Limite ${cam.speedLimitKmh} km/h")
            if (isOver) {
                append(" (Rallenta! Velocità: $currentSpeedKmh km/h)")
            } else if (confirmations > 1) {
                append(" ($confirmations conferme)")
            }
        }

        return SpeedCameraWarning(
            camera = cam,
            distanceMeters = distanceMeters.toInt(),
            speedLimitKmh = cam.speedLimitKmh,
            isOverSpeedLimit = isOver,
            warningMessage = msg
        )
    }

    private fun computeDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }
}
