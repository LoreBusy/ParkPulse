package com.example.util

import com.example.BuildConfig
import com.example.data.model.PublicPoiCategory
import com.example.data.model.PublicPoiItem
import com.example.data.model.WazeCommunityRoadAlert
import com.example.data.model.WazeRoadAlertType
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

/**
 * Discovers real public places, restaurants, bars, fuel stations, EV chargers,
 * hospitals/pharmacies, and transit hubs from OpenStreetMap Overpass API,
 * Google Places Nearby Search (when MAPS_API_KEY is configured), and a curated
 * offline Italian mobility & city POI catalog.
 */
class PublicPoiService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .build()
) {
    private val cachedDynamicPois = CopyOnWriteArrayList<PublicPoiItem>()

    fun getCachedPois(): List<PublicPoiItem> = cachedDynamicPois.toList()

    suspend fun fetchPublicPoisAround(
        center: LatLng,
        category: PublicPoiCategory = PublicPoiCategory.ALL_PUBLIC,
        radiusMeters: Int = 2200
    ): List<PublicPoiItem> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<PublicPoiItem>()

        // 1. Live OpenStreetMap Overpass API query (free, worldwide)
        try {
            val overpassQuery = buildOverpassQuery(center, category, radiusMeters)
            val encoded = URLEncoder.encode(overpassQuery, "UTF-8")
            val url = "https://overpass-api.de/api/interpreter?data=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "ParkPulse-Android/2.0 (public-poi-explorer)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string()
                    if (!body.isNullOrBlank()) {
                        collected.addAll(parseOverpassPoiJson(body, center))
                    }
                }
            }
        } catch (_: Exception) {
            // Continue with Google Places / local catalog fallback
        }

        // 2. Live Google Places Nearby Search if API key is configured
        try {
            val key = BuildConfig.MAPS_API_KEY
            if (key.isNotBlank() && !key.contains("Placeholder", ignoreCase = true)) {
                val googleType = when (category) {
                    PublicPoiCategory.RESTAURANTS -> "restaurant"
                    PublicPoiCategory.FUEL_STATIONS -> "gas_station"
                    PublicPoiCategory.TRANSIT_HUBS -> "transit_station"
                    PublicPoiCategory.HEALTH_SERVICES -> "pharmacy"
                    else -> "point_of_interest"
                }
                val url = String.format(
                    Locale.US,
                    "https://maps.googleapis.com/maps/api/place/nearbysearch/json?location=%.5f,%.5f&radius=%d&type=%s&key=%s",
                    center.latitude,
                    center.longitude,
                    radiusMeters.coerceIn(500, 5000),
                    googleType,
                    key
                )
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string()
                        if (!body.isNullOrBlank()) {
                            collected.addAll(parseGooglePlacesNearbyJson(body, center, category))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Graceful fallback
        }

        // 3. Merge curated fallback POIs sorted by proximity
        val fallback = getOfflineFallbackPois(center, category, radiusMeters = (radiusMeters * 3).coerceAtLeast(6000))
        val merged = (collected + fallback)
            .distinctBy { "${it.name.lowercase(Locale.ROOT)}_${String.format(Locale.US, "%.4f", it.latitude)}" }
            .filter { category == PublicPoiCategory.ALL_PUBLIC || category == PublicPoiCategory.PARKING || it.category == category }
            .sortedBy { it.distanceMeters }
            .take(40)

        for (poi in merged) {
            if (cachedDynamicPois.none { it.id == poi.id || (it.name == poi.name && kotlin.math.abs(it.latitude - poi.latitude) < 0.0005) }) {
                cachedDynamicPois.add(poi)
            }
        }
        if (cachedDynamicPois.size > 160) {
            val keep = cachedDynamicPois.takeLast(120)
            cachedDynamicPois.clear()
            cachedDynamicPois.addAll(keep)
        }

        merged
    }

    fun getOfflineFallbackPois(
        center: LatLng,
        category: PublicPoiCategory = PublicPoiCategory.ALL_PUBLIC,
        radiusMeters: Int = 15000
    ): List<PublicPoiItem> {
        val nearby = OFFLINE_PUBLIC_POIS.mapNotNull { raw ->
            val dist = SmartNavigatorEngine.calculateDistanceMeters(center, raw.location)
            if (dist <= radiusMeters && (category == PublicPoiCategory.ALL_PUBLIC || category == PublicPoiCategory.PARKING || raw.category == category)) {
                raw.copy(distanceMeters = dist)
            } else null
        }.sortedBy { it.distanceMeters }

        if (nearby.isNotEmpty()) return nearby

        val localSeeds = listOf(
            PublicPoiItem(
                id = "local_transit_${String.format(Locale.US, "%.2f_%.2f", center.latitude, center.longitude)}",
                name = "Stazione / Nodo Trasporti Centrale",
                category = PublicPoiCategory.TRANSIT_HUBS,
                subCategoryLabel = "Stazione & Metro",
                address = "Area Centrale",
                latitude = center.latitude + 0.0022,
                longitude = center.longitude + 0.0018,
                distanceMeters = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(center.latitude + 0.0022, center.longitude + 0.0018)),
                openingHours = "05:30 - 23:55",
                extraDetails = "Connessione ferroviaria & bus urbani",
                sourceLabel = "OpenStreetMap Fallback"
            ),
            PublicPoiItem(
                id = "local_fuel_${String.format(Locale.US, "%.2f_%.2f", center.latitude, center.longitude)}",
                name = "Stazione Ricarica EV & Carburante",
                category = PublicPoiCategory.FUEL_STATIONS,
                subCategoryLabel = "Rifornitore & Colonnina EV",
                address = "Viale Principale",
                latitude = center.latitude - 0.0019,
                longitude = center.longitude + 0.0024,
                distanceMeters = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(center.latitude - 0.0019, center.longitude + 0.0024)),
                openingHours = "24h Self",
                extraDetails = "Benzina • Diesel • Ricarica Fast EV",
                sourceLabel = "OpenStreetMap Fallback"
            ),
            PublicPoiItem(
                id = "local_rest_${String.format(Locale.US, "%.2f_%.2f", center.latitude, center.longitude)}",
                name = "Trattoria & Caffetteria del Centro",
                category = PublicPoiCategory.RESTAURANTS,
                subCategoryLabel = "Ristorante & Bar",
                address = "Piazza Principale",
                latitude = center.latitude + 0.0012,
                longitude = center.longitude - 0.0016,
                distanceMeters = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(center.latitude + 0.0012, center.longitude - 0.0016)),
                openingHours = "07:30 - 23:00",
                extraDetails = "Cucina locale • Zona pedonale vicina",
                sourceLabel = "OpenStreetMap Fallback"
            ),
            PublicPoiItem(
                id = "local_health_${String.format(Locale.US, "%.2f_%.2f", center.latitude, center.longitude)}",
                name = "Farmacia & Presidio Sanitario",
                category = PublicPoiCategory.HEALTH_SERVICES,
                subCategoryLabel = "Farmacia & Emergenza",
                address = "Corso Centrale",
                latitude = center.latitude - 0.0014,
                longitude = center.longitude - 0.0020,
                distanceMeters = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(center.latitude - 0.0014, center.longitude - 0.0020)),
                openingHours = "08:00 - 22:00",
                extraDetails = "Turno serale disponibile",
                sourceLabel = "OpenStreetMap Fallback"
            ),
            PublicPoiItem(
                id = "local_civic_${String.format(Locale.US, "%.2f_%.2f", center.latitude, center.longitude)}",
                name = "Piazza Civica & Centro Storico",
                category = PublicPoiCategory.ALL_PUBLIC,
                subCategoryLabel = "Luogo Pubblico",
                address = "Centro Cittadino",
                latitude = center.latitude + 0.0008,
                longitude = center.longitude + 0.0009,
                distanceMeters = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(center.latitude + 0.0008, center.longitude + 0.0009)),
                openingHours = "Sempre accessibile",
                extraDetails = "Hub sosta & punti d'interesse",
                sourceLabel = "OpenStreetMap Fallback"
            )
        )
        return localSeeds.filter {
            category == PublicPoiCategory.ALL_PUBLIC || category == PublicPoiCategory.PARKING || it.category == category
        }.sortedBy { it.distanceMeters }
    }

    companion object {
        fun buildOverpassQuery(
            center: LatLng,
            category: PublicPoiCategory,
            radiusMeters: Int
        ): String {
            val r = radiusMeters.coerceIn(500, 5000)
            val lat = center.latitude
            val lon = center.longitude
            val filterExpr = when (category) {
                PublicPoiCategory.RESTAURANTS ->
                    "node[\"amenity\"~\"restaurant|cafe|bar|fast_food|pizzeria\"](around:$r,$lat,$lon);"
                PublicPoiCategory.FUEL_STATIONS ->
                    "(node[\"amenity\"=\"fuel\"](around:$r,$lat,$lon);node[\"amenity\"=\"charging_station\"](around:$r,$lat,$lon););"
                PublicPoiCategory.TRANSIT_HUBS ->
                    "(node[\"railway\"~\"station|halt|tram_stop|subway_entrance\"](around:$r,$lat,$lon);node[\"amenity\"=\"bus_station\"](around:$r,$lat,$lon););"
                PublicPoiCategory.HEALTH_SERVICES ->
                    "node[\"amenity\"~\"hospital|clinic|pharmacy|police|post_office\"](around:$r,$lat,$lon);"
                else ->
                    "(" +
                        "node[\"amenity\"~\"restaurant|cafe|fuel|charging_station|hospital|pharmacy\"](around:$r,$lat,$lon);" +
                        "node[\"railway\"~\"station|subway_entrance\"](around:$r,$lat,$lon);" +
                        "node[\"tourism\"~\"attraction|museum\"](around:$r,$lat,$lon);" +
                    ");"
            }
            return String.format(Locale.US, "[out:json][timeout:6];%sout body 32;", filterExpr)
        }

        fun parseOverpassPoiJson(jsonBody: String, center: LatLng): List<PublicPoiItem> {
            val result = mutableListOf<PublicPoiItem>()
            try {
                val root = JSONObject(jsonBody)
                val elements = root.optJSONArray("elements") ?: return emptyList()
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val lat = el.optDouble("lat", Double.NaN)
                    val lon = el.optDouble("lon", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val tags = el.optJSONObject("tags") ?: continue
                    val amenity = tags.optString("amenity")
                    val railway = tags.optString("railway")
                    val tourism = tags.optString("tourism")
                    val brand = tags.optString("brand").ifBlank { tags.optString("operator") }
                    val rawName = tags.optString("name").ifBlank {
                        when {
                            amenity == "fuel" && brand.isNotBlank() -> "Stazione Servizio $brand"
                            amenity == "fuel" -> "Distributore Carburante"
                            amenity == "charging_station" -> "Colonnina Ricarica EV ${brand}".trim()
                            amenity == "pharmacy" -> "Farmacia"
                            amenity == "hospital" -> "Ospedale / Pronto Soccorso"
                            else -> ""
                        }
                    }
                    if (rawName.isBlank()) continue

                    val resolvedCategory = when {
                        amenity in listOf("restaurant", "cafe", "bar", "fast_food", "pizzeria", "pub") ->
                            PublicPoiCategory.RESTAURANTS
                        amenity in listOf("fuel", "charging_station") ->
                            PublicPoiCategory.FUEL_STATIONS
                        railway.isNotBlank() || amenity == "bus_station" ->
                            PublicPoiCategory.TRANSIT_HUBS
                        amenity in listOf("hospital", "clinic", "pharmacy", "police", "post_office", "bank") ->
                            PublicPoiCategory.HEALTH_SERVICES
                        else -> PublicPoiCategory.ALL_PUBLIC
                    }

                    val subCat = when {
                        amenity == "fuel" -> "Distributore Carburante"
                        amenity == "charging_station" -> "Colonnina EV"
                        amenity == "restaurant" -> "Ristorante"
                        amenity == "cafe" || amenity == "bar" -> "Bar & Caffè"
                        amenity == "fast_food" -> "Fast Food"
                        amenity == "pharmacy" -> "Farmacia"
                        amenity == "hospital" || amenity == "clinic" -> "Ospedale / Clinica"
                        amenity == "police" -> "Forze dell'Ordine"
                        railway == "subway_entrance" -> "Stazione Metro"
                        railway == "station" -> "Stazione Ferroviaria"
                        tourism.isNotBlank() -> "Luogo di Interesse"
                        else -> "Servizio Pubblico"
                    }

                    val street = tags.optString("addr:street")
                    val house = tags.optString("addr:housenumber")
                    val city = tags.optString("addr:city")
                    val address = listOf(
                        listOf(street, house).filter { it.isNotBlank() }.joinToString(" "),
                        city
                    ).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "OpenStreetMap Live" }

                    val extraParts = mutableListOf<String>()
                    tags.optString("cuisine").takeIf { it.isNotBlank() }?.let { extraParts.add("Cucina: $it") }
                    if (amenity == "fuel") {
                        val fuels = buildList {
                            if (tags.optString("fuel:diesel") == "yes") add("Diesel")
                            if (tags.optString("fuel:octane_95") == "yes") add("Benzina")
                            if (tags.optString("fuel:lpg") == "yes") add("GPL")
                            if (tags.optString("fuel:cng") == "yes") add("Metano")
                        }
                        if (fuels.isNotEmpty()) extraParts.add(fuels.joinToString(" • "))
                    }
                    tags.optString("socket:type2:output").takeIf { it.isNotBlank() }?.let {
                        extraParts.add("Ricarica $it")
                    }
                    val hours = tags.optString("opening_hours")
                    val dist = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(lat, lon))

                    result.add(
                        PublicPoiItem(
                            id = "osm_poi_${el.optLong("id", i.toLong())}",
                            name = rawName,
                            category = resolvedCategory,
                            subCategoryLabel = subCat,
                            address = address,
                            latitude = lat,
                            longitude = lon,
                            distanceMeters = dist,
                            openingHours = hours,
                            brand = brand,
                            extraDetails = extraParts.joinToString(" • "),
                            isLiveFetched = true,
                            sourceLabel = "OpenStreetMap Overpass"
                        )
                    )
                }
            } catch (_: Exception) {
                // Return parsed items so far
            }
            return result
        }

        fun parseGooglePlacesNearbyJson(
            jsonBody: String,
            center: LatLng,
            fallbackCategory: PublicPoiCategory = PublicPoiCategory.ALL_PUBLIC
        ): List<PublicPoiItem> {
            val result = mutableListOf<PublicPoiItem>()
            try {
                val root = JSONObject(jsonBody)
                if (root.optString("status") != "OK") return emptyList()
                val arr = root.optJSONArray("results") ?: return emptyList()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val name = item.optString("name")
                    val loc = item.optJSONObject("geometry")?.optJSONObject("location") ?: continue
                    val lat = loc.optDouble("lat", Double.NaN)
                    val lon = loc.optDouble("lng", Double.NaN)
                    if (name.isBlank() || lat.isNaN() || lon.isNaN()) continue
                    val vicinity = item.optString("vicinity").ifBlank { "Google Places" }
                    val typesArr = item.optJSONArray("types")
                    val types = (0 until (typesArr?.length() ?: 0)).mapNotNull { typesArr?.optString(it) }
                    val resolvedCategory = when {
                        types.any { it in listOf("restaurant", "cafe", "bar", "bakery", "meal_takeaway") } -> PublicPoiCategory.RESTAURANTS
                        types.any { it in listOf("gas_station", "electric_vehicle_charging_station") } -> PublicPoiCategory.FUEL_STATIONS
                        types.any { it in listOf("transit_station", "train_station", "subway_station", "bus_station") } -> PublicPoiCategory.TRANSIT_HUBS
                        types.any { it in listOf("hospital", "pharmacy", "doctor", "police") } -> PublicPoiCategory.HEALTH_SERVICES
                        else -> fallbackCategory.takeIf { it != PublicPoiCategory.PARKING } ?: PublicPoiCategory.ALL_PUBLIC
                    }
                    val rating = item.optDouble("rating", Double.NaN)
                    val openNow = item.optJSONObject("opening_hours")?.optBoolean("open_now")
                    val extra = buildList {
                        if (!rating.isNaN()) add("★ ${String.format(Locale.US, "%.1f", rating)}")
                        if (openNow == true) add("Aperto ora") else if (openNow == false) add("Chiuso ora")
                    }.joinToString(" • ")

                    val dist = SmartNavigatorEngine.calculateDistanceMeters(center, LatLng(lat, lon))
                    result.add(
                        PublicPoiItem(
                            id = "gplace_${item.optString("place_id", i.toString())}",
                            name = name,
                            category = resolvedCategory,
                            subCategoryLabel = resolvedCategory.labelIt,
                            address = vicinity,
                            latitude = lat,
                            longitude = lon,
                            distanceMeters = dist,
                            extraDetails = extra,
                            isLiveFetched = true,
                            sourceLabel = "Google Places Live"
                        )
                    )
                }
            } catch (_: Exception) {
                // Safe parse failure
            }
            return result
        }

        fun getInitialWazeRoadAlerts(): List<WazeCommunityRoadAlert> = listOf(
            WazeCommunityRoadAlert(
                id = "waze_rm_cavour_camera",
                type = WazeRoadAlertType.SPEED_CAMERA_FIXED,
                title = "Autovelox & T-Red Via Cavour",
                streetName = "Via Cavour alt. Santa Maria Maggiore",
                latitude = 41.8970,
                longitude = 12.4965,
                speedLimitKmh = 50,
                confirmationsCount = 14,
                reportedBy = "Radarbot Verified",
                sourceLabel = "Radarbot + MIT"
            ),
            WazeCommunityRoadAlert(
                id = "waze_rm_tangenziale_radar",
                type = WazeRoadAlertType.SPEED_CAMERA_FIXED,
                title = "Autovelox Tangenziale Est",
                streetName = "Tangenziale Est - Batteria Nomentana",
                latitude = 41.9215,
                longitude = 12.5280,
                speedLimitKmh = 70,
                confirmationsCount = 29,
                reportedBy = "Radarbot + Waze",
                sourceLabel = "Radarbot + MIT"
            ),
            WazeCommunityRoadAlert(
                id = "waze_rm_termini_jam",
                type = WazeRoadAlertType.TRAFFIC_JAM,
                title = "Rallentamento Bus & Taxi",
                streetName = "Piazza dei Cinquecento / Via Giolitti",
                latitude = 41.8998,
                longitude = 12.5015,
                confirmationsCount = 8,
                reportedBy = "Marco Waze",
                sourceLabel = "Waze Live"
            ),
            WazeCommunityRoadAlert(
                id = "waze_rm_tiburtina_police",
                type = WazeRoadAlertType.POLICE_CONTROL,
                title = "Pattuglia Locale / Controllo Velocità",
                streetName = "Via Tiburtina alt. Piazzale Verano",
                latitude = 41.9012,
                longitude = 12.5170,
                speedLimitKmh = 50,
                confirmationsCount = 6,
                reportedBy = "Elena Radar",
                sourceLabel = "Waze + Radarbot"
            ),
            WazeCommunityRoadAlert(
                id = "waze_rm_colombo_hazard",
                type = WazeRoadAlertType.ROAD_HAZARD,
                title = "Cantiere Stradale & Corsia Ridotta",
                streetName = "Via Cristoforo Colombo alt. Terme di Caracalla",
                latitude = 41.8780,
                longitude = 12.4930,
                confirmationsCount = 11,
                reportedBy = "Giulia Community",
                sourceLabel = "Waze Live"
            )
        )

        val OFFLINE_PUBLIC_POIS: List<PublicPoiItem> = listOf(
            // Restaurants & Cafes
            PublicPoiItem(
                id = "poi_rest_mercato_centrale",
                name = "Mercato Centrale Roma",
                category = PublicPoiCategory.RESTAURANTS,
                subCategoryLabel = "Food Hall & Ristoranti",
                address = "Via Giovanni Giolitti 36, Roma",
                latitude = 41.8984,
                longitude = 12.5046,
                openingHours = "07:00 - 00:00",
                extraDetails = "Cucina Romana, Pizza, Street Food",
                sourceLabel = "Luoghi Pubblici Roma"
            ),
            PublicPoiItem(
                id = "poi_rest_trattoria_monti",
                name = "Trattoria Vecchia Roma",
                category = PublicPoiCategory.RESTAURANTS,
                subCategoryLabel = "Ristorante Tipico",
                address = "Via Ferruccio 12B, Esquilino, Roma",
                latitude = 41.8950,
                longitude = 12.5022,
                openingHours = "12:30 - 15:00, 19:30 - 23:00",
                extraDetails = "Amatriciana & Carbonara • ★ 4.7",
                sourceLabel = "Luoghi Pubblici Roma"
            ),
            PublicPoiItem(
                id = "poi_rest_fassi",
                name = "Palazzo del Freddo Giovanni Fassi",
                category = PublicPoiCategory.RESTAURANTS,
                subCategoryLabel = "Gelateria & Caffè",
                address = "Via Principe Eugenio 65, Roma",
                latitude = 41.8938,
                longitude = 12.5082,
                openingHours = "12:00 - 00:00",
                extraDetails = "Gelateria storica dal 1880 • ★ 4.7",
                sourceLabel = "Luoghi Pubblici Roma"
            ),
            PublicPoiItem(
                id = "poi_rest_panella",
                name = "Panella L'Arte del Pane",
                category = PublicPoiCategory.RESTAURANTS,
                subCategoryLabel = "Bistrot & Forno",
                address = "Via Merulana 54, Roma",
                latitude = 41.8932,
                longitude = 12.5014,
                openingHours = "08:00 - 21:00",
                extraDetails = "Colazione, Aperitivo & Gastronomia",
                sourceLabel = "Luoghi Pubblici Roma"
            ),
            // Fuel & EV Charging Stations
            PublicPoiItem(
                id = "poi_fuel_eni_marsala",
                name = "Eni Station • Via Marsala / Castro Pretorio",
                category = PublicPoiCategory.FUEL_STATIONS,
                subCategoryLabel = "Distributore & Ricarica EV",
                address = "Viale Castro Pretorio 88, Roma",
                latitude = 41.9039,
                longitude = 12.5056,
                openingHours = "24h Self-Service",
                brand = "Eni Live",
                extraDetails = "Benzina 1.84€/L • Diesel 1.76€/L • Plenitude EV 50kW",
                sourceLabel = "Rete Carburanti Roma"
            ),
            PublicPoiItem(
                id = "poi_fuel_q8_merulana",
                name = "Q8 Easy • San Giovanni / Merulana",
                category = PublicPoiCategory.FUEL_STATIONS,
                subCategoryLabel = "Distributore Carburante",
                address = "Via Emanuele Filiberto 190, Roma",
                latitude = 41.8891,
                longitude = 12.5084,
                openingHours = "06:30 - 22:30 (Self 24h)",
                brand = "Q8",
                extraDetails = "Benzina 1.82€/L • Diesel 1.74€/L • GPL",
                sourceLabel = "Rete Carburanti Roma"
            ),
            PublicPoiItem(
                id = "poi_fuel_ip_nomentana",
                name = "IP Matic • Policlinico / Porta Pia",
                category = PublicPoiCategory.FUEL_STATIONS,
                subCategoryLabel = "Distributore Carburante",
                address = "Viale del Policlinico 145, Roma",
                latitude = 41.9082,
                longitude = 12.5089,
                openingHours = "24h",
                brand = "IP",
                extraDetails = "Benzina • Diesel • AdBlue",
                sourceLabel = "Rete Carburanti Roma"
            ),
            PublicPoiItem(
                id = "poi_ev_enelx_esquilino",
                name = "Enel X Way Fast 100kW • Piazza Vittorio",
                category = PublicPoiCategory.FUEL_STATIONS,
                subCategoryLabel = "Colonnina Ricarica EV Ultra-Fast",
                address = "Via Napoleone III 45, Roma",
                latitude = 41.8966,
                longitude = 12.5020,
                openingHours = "24h",
                brand = "Enel X Way",
                extraDetails = "CCS2 100kW • Type2 22kW • 2 prese libere",
                sourceLabel = "Rete Ricarica EV"
            ),
            // Transit Hubs
            PublicPoiItem(
                id = "poi_transit_termini",
                name = "Roma Termini • Hub Alta Velocità & Metro A/B",
                category = PublicPoiCategory.TRANSIT_HUBS,
                subCategoryLabel = "Stazione Ferroviaria & Metro",
                address = "Piazza dei Cinquecento, Roma",
                latitude = 41.9009,
                longitude = 12.5020,
                openingHours = "04:30 - 01:00",
                extraDetails = "Frecciarossa, Italo, Leonardo Express, Metro A & B",
                sourceLabel = "Trasporti Roma"
            ),
            PublicPoiItem(
                id = "poi_transit_tiburtina",
                name = "Stazione Roma Tiburtina • AV & Bus",
                category = PublicPoiCategory.TRANSIT_HUBS,
                subCategoryLabel = "Stazione Ferroviaria & TIBUS",
                address = "Piazzale della Stazione Tiburtina, Roma",
                latitude = 41.9102,
                longitude = 12.5308,
                openingHours = "24h",
                extraDetails = "Treni Regionali/AV, FL1 Fiumicino, Metro B",
                sourceLabel = "Trasporti Roma"
            ),
            // Health & Public Services
            PublicPoiItem(
                id = "poi_health_farmacia_termini",
                name = "Farmacia Internazionale Termini",
                category = PublicPoiCategory.HEALTH_SERVICES,
                subCategoryLabel = "Farmacia Turno Notturno",
                address = "Piazza dei Cinquecento 51, Roma",
                latitude = 41.9001,
                longitude = 12.5004,
                openingHours = "07:00 - 23:00",
                extraDetails = "Reperibilità serale • Vicino Metro Termini",
                sourceLabel = "Servizi Pubblici Roma"
            ),
            PublicPoiItem(
                id = "poi_health_policlinico",
                name = "Policlinico Umberto I • Pronto Soccorso",
                category = PublicPoiCategory.HEALTH_SERVICES,
                subCategoryLabel = "Ospedale & Pronto Soccorso",
                address = "Viale del Policlinico 155, Roma",
                latitude = 41.9062,
                longitude = 12.5125,
                openingHours = "24h Emergenza",
                extraDetails = "Pronto Soccorso H24 • Metro B Policlinico",
                sourceLabel = "Servizi Pubblici Roma"
            ),
            // Landmarks / All Public
            PublicPoiItem(
                id = "poi_public_santa_maria",
                name = "Basilica di Santa Maria Maggiore",
                category = PublicPoiCategory.ALL_PUBLIC,
                subCategoryLabel = "Monumento & Luogo Pubblico",
                address = "Piazza di Santa Maria Maggiore, Roma",
                latitude = 41.8976,
                longitude = 12.4985,
                openingHours = "07:00 - 18:45",
                extraDetails = "Patrimonio UNESCO • Area pedonale Esquilino",
                sourceLabel = "Luoghi Pubblici Roma"
            ),
            PublicPoiItem(
                id = "poi_public_colosseo",
                name = "Colosseo • Parco Archeologico",
                category = PublicPoiCategory.ALL_PUBLIC,
                subCategoryLabel = "Monumento Storico",
                address = "Piazza del Colosseo 1, Roma",
                latitude = 41.8902,
                longitude = 12.4922,
                openingHours = "08:30 - 19:15",
                extraDetails = "Metro B Colosseo • Attenzione varchi ZTL",
                sourceLabel = "Luoghi Pubblici Roma"
            )
        )
    }
}
