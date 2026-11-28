package com.example.util

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.PlacePrediction
import com.example.data.provider.GlobalCityProvider
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Collections
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Universal Places & Address Autocomplete and Geocoding Service.
 * Combines:
 * 1. Partial-query auto-suggestion & Italian/global street abbreviation normalization (e.g. "p.zza", "v.le", "c.so").
 * 2. Ambiguous multi-zone disambiguation (retaining homonymous streets across distinct districts/cities with zone context & distance).
 * 3. Android System Geocoder (android.location.Geocoder) for device-native address lookup.
 * 4. OpenStreetMap Nominatim Geocoding API (global, unrestricted, addressdetails + suburb/quarter extraction).
 * 5. Google Places API (when MAPS_API_KEY is configured).
 * 6. Rich offline catalog of Italian cities, towns, districts, and homonymous streets across zones.
 */
class PlacesAutocompleteService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
) {
    data class PartialQuerySuggestion(
        val id: String,
        val displayLabel: String,
        val queryToInsert: String,
        val zoneHint: String = "",
        val isRecent: Boolean = false,
        val prediction: PlacePrediction? = null
    )

    companion object {
        private const val TAG = "PlacesAutocomplete"
        private const val CACHE_MAX_ENTRIES = 64

        private val STREET_ABBREVIATIONS = mapOf(
            "v" to "via",
            "v." to "via",
            "vle" to "viale",
            "v.le" to "viale",
            "pza" to "piazza",
            "p.za" to "piazza",
            "pzza" to "piazza",
            "p.zza" to "piazza",
            "ple" to "piazzale",
            "p.le" to "piazzale",
            "cso" to "corso",
            "c.so" to "corso",
            "lgo" to "largo",
            "l.go" to "largo",
            "staz" to "stazione",
            "staz." to "stazione",
            "s" to "san",
            "s." to "san",
            "sta" to "santa",
            "s.ta" to "santa",
            "circ" to "circonvallazione",
            "lung" to "lungotevere"
        )

        private val QUICK_QUERY_PREFIXES = listOf(
            PartialQuerySuggestion("tpl_via", "Via ...", "Via ", "Strade urbane"),
            PartialQuerySuggestion("tpl_piazza", "Piazza ...", "Piazza ", "Piazze & ZTL"),
            PartialQuerySuggestion("tpl_viale", "Viale ...", "Viale ", "Grandi arterie"),
            PartialQuerySuggestion("tpl_corso", "Corso ...", "Corso ", "Centri cittadini"),
            PartialQuerySuggestion("tpl_stazione", "Stazione ...", "Stazione ", "Snodi ferroviari")
        )

        // Comprehensive offline catalog of Italian cities, towns, urban districts, and homonymous streets across zones
        private val LOCAL_ITALIAN_PLACES_CATALOG = listOf(
            // Rome Iconic Streets, Districts & Piazzas
            PlacePrediction("geo_termini", "Stazione Termini", "Piazza dei Cinquecento, Esquilino, Roma, Italia", 41.8992, 12.5028, zoneLabel = "Esquilino • Roma"),
            PlacePrediction("geo_vittorio", "Piazza Vittorio Emanuele II", "Rione Esquilino, Roma, Italia", 41.8958, 12.5042, zoneLabel = "Esquilino • Roma"),
            PlacePrediction("geo_giolitti", "Via Giovanni Giolitti", "Esquilino / Termini, Roma, Italia", 41.8965, 12.5055, zoneLabel = "Esquilino • Roma"),
            PlacePrediction("geo_marsala", "Via Marsala", "Castro Pretorio / Termini, Roma, Italia", 41.9020, 12.5010, zoneLabel = "Castro Pretorio • Roma"),
            PlacePrediction("geo_cavour", "Via Cavour", "Rione Monti, Roma, Italia", 41.8978, 12.4984, zoneLabel = "Rione Monti • Roma"),
            PlacePrediction("geo_merulana", "Via Merulana", "Esquilino / San Giovanni, Roma, Italia", 41.8900, 12.5030, zoneLabel = "Esquilino / San Giovanni • Roma"),
            PlacePrediction("geo_nazionale", "Via Nazionale", "Rione Monti / Castro Pretorio, Roma, Italia", 41.8990, 12.4910, zoneLabel = "Monti / Repubblica • Roma"),
            PlacePrediction("geo_del_corso", "Via del Corso", "Centro Storico / Campo Marzio, Roma, Italia", 41.9030, 12.4795, zoneLabel = "Centro Storico • Roma"),
            PlacePrediction("geo_veneto", "Via Vittorio Veneto", "Rione Ludovisi, Roma, Italia", 41.9070, 12.4900, zoneLabel = "Ludovisi • Roma"),
            PlacePrediction("geo_trastevere_viale", "Viale di Trastevere", "Rione Trastevere, Roma, Italia", 41.8860, 12.4720, zoneLabel = "Trastevere • Roma"),
            PlacePrediction("geo_appia_nuova", "Via Appia Nuova", "San Giovanni / Tuscolano, Roma, Italia", 41.8820, 12.5150, zoneLabel = "San Giovanni • Roma"),
            PlacePrediction("geo_tuscolana", "Via Tuscolana", "Tuscolano / Cinecittà, Roma, Italia", 41.8750, 12.5300, zoneLabel = "Tuscolano • Roma"),
            PlacePrediction("geo_tiburtina", "Via Tiburtina", "San Lorenzo / Tiburtino, Roma, Italia", 41.9030, 12.5200, zoneLabel = "San Lorenzo • Roma"),
            PlacePrediction("geo_colosseo", "Colosseo", "Piazza del Colosseo, Celio, Roma, Italia", 41.8902, 12.4922, zoneLabel = "Celio / Centro • Roma"),
            PlacePrediction("geo_piazza_navona", "Piazza Navona", "Rione Parione, Roma, Italia", 41.8992, 12.4731, zoneLabel = "Parione • Roma"),
            PlacePrediction("geo_piazza_spagna", "Piazza di Spagna", "Rione Campo Marzio, Roma, Italia", 41.9060, 12.4828, zoneLabel = "Campo Marzio • Roma"),
            PlacePrediction("geo_piazza_venezia", "Piazza Venezia", "Centro Storico, Roma, Italia", 41.8955, 12.4823, zoneLabel = "Centro Storico • Roma"),
            PlacePrediction("geo_pantheon", "Pantheon", "Piazza della Rotonda, Pigna, Roma, Italia", 41.8986, 12.4769, zoneLabel = "Pigna • Roma"),
            PlacePrediction("geo_san_pietro", "Piazza San Pietro", "Borgo / Prati, Città del Vaticano, Roma", 41.9022, 12.4568, zoneLabel = "Borgo / Prati • Roma"),
            PlacePrediction("geo_tridente", "Via dei Condotti", "Centro Storico / Spagna, Roma, Italia", 41.9052, 12.4800, zoneLabel = "Campo Marzio • Roma"),
            PlacePrediction("geo_cola_di_rienzo", "Via Cola di Rienzo", "Rione Prati, Roma, Italia", 41.9087, 12.4648, zoneLabel = "Prati • Roma"),
            PlacePrediction("geo_marconi_roma", "Viale Guglielmo Marconi", "Marconi / Ostiense, Roma, Italia", 41.8632, 12.4682, zoneLabel = "Marconi • Roma"),
            PlacePrediction("geo_cristoforo_colombo", "Via Cristoforo Colombo", "EUR / Garbatella, Roma, Italia", 41.8355, 12.4702, zoneLabel = "EUR • Roma"),
            PlacePrediction("geo_ostiense", "Via Ostiense", "Testaccio / San Paolo, Roma, Italia", 41.8705, 12.4795, zoneLabel = "Ostiense • Roma"),
            PlacePrediction("geo_flaminia", "Via Flaminia", "Flaminio / Parioli, Roma, Italia", 41.9225, 12.4728, zoneLabel = "Flaminio • Roma"),
            PlacePrediction("geo_nomentana", "Via Nomentana", "Trieste / Nomentano, Roma, Italia", 41.9182, 12.5174, zoneLabel = "Nomentano • Roma"),

            // Homonymous / Ambiguous Addresses Across Zones & Cities (Critical for disambiguation!)
            PlacePrediction("amb_via_roma_torino", "Via Roma", "Centro Storico / Piazza Castello, Torino, Italia", 45.0677, 7.6828, zoneLabel = "Centro • Torino"),
            PlacePrediction("amb_via_roma_firenze", "Via Roma", "Duomo / Piazza della Repubblica, Firenze, Italia", 43.7717, 11.2542, zoneLabel = "Duomo • Firenze"),
            PlacePrediction("amb_via_roma_napoli", "Via Roma (Via Toledo)", "Quartieri Spagnoli / Centro, Napoli, Italia", 40.8419, 14.2489, zoneLabel = "Centro • Napoli"),
            PlacePrediction("amb_via_roma_palermo", "Via Roma", "Kalsa / Stazione Centrale, Palermo, Italia", 38.1170, 13.3642, zoneLabel = "Centro • Palermo"),
            PlacePrediction("amb_via_roma_frascati", "Via Roma", "Centro / Castelli Romani, Frascati, Lazio", 41.8074, 12.6812, zoneLabel = "Centro • Frascati"),
            PlacePrediction("amb_via_cavour_firenze", "Via Cavour", "San Marco / Centro, Firenze, Italia", 43.7779, 11.2575, zoneLabel = "San Marco • Firenze"),
            PlacePrediction("amb_via_cavour_torino", "Via Cavour", "Centro / Maria Vittoria, Torino, Italia", 45.0642, 7.6852, zoneLabel = "Centro • Torino"),
            PlacePrediction("amb_via_garibaldi_roma", "Via Garibaldi", "Trastevere / Gianicolo, Roma, Italia", 41.8884, 12.4659, zoneLabel = "Trastevere • Roma"),
            PlacePrediction("amb_via_garibaldi_milano", "Corso Garibaldi", "Brera / Moscova, Milano, Italia", 45.4754, 9.1846, zoneLabel = "Brera • Milano"),
            PlacePrediction("amb_via_garibaldi_torino", "Via Garibaldi", "Quadrilatero Romano, Torino, Italia", 45.0728, 7.6805, zoneLabel = "Quadrilatero • Torino"),
            PlacePrediction("amb_corso_italia_milano", "Corso Italia", "Missori / Centro, Milano, Italia", 45.4573, 9.1892, zoneLabel = "Centro • Milano"),
            PlacePrediction("amb_corso_italia_roma", "Corso d'Italia", "Pinciano / Porta Pia, Roma, Italia", 41.9098, 12.4955, zoneLabel = "Pinciano • Roma"),
            PlacePrediction("amb_piazza_vittorio_torino", "Piazza Vittorio Veneto", "Po / Gran Madre, Torino, Italia", 45.0650, 7.6948, zoneLabel = "Centro Po • Torino"),
            PlacePrediction("amb_via_mazzini_verona", "Via Mazzini", "Arena / Centro, Verona, Italia", 45.4414, 10.9963, zoneLabel = "Centro Arena • Verona"),
            PlacePrediction("amb_via_mazzini_bologna", "Via Giuseppe Mazzini", "Santo Stefano / Mazzini, Bologna, Italia", 44.4878, 11.3638, zoneLabel = "Mazzini • Bologna"),
            PlacePrediction("amb_stazione_milano", "Stazione Milano Centrale", "Piazza Duca d'Aosta, Milano, Italia", 45.4859, 9.2043, zoneLabel = "Centrale • Milano"),
            PlacePrediction("amb_stazione_firenze", "Stazione Santa Maria Novella", "Piazza della Stazione, Firenze, Italia", 43.7764, 11.2478, zoneLabel = "S.M. Novella • Firenze"),

            // Metropolitan Towns / Castelli Romani / Lazio ("Paesi" & Comuni)
            PlacePrediction("town_frascati", "Frascati", "Castelli Romani, Città Metropolitana di Roma, Lazio", 41.8080, 12.6800, isCity = true, zoneLabel = "Castelli Romani • Lazio"),
            PlacePrediction("town_ciampino", "Ciampino", "Città Metropolitana di Roma, Lazio", 41.7990, 12.6000, isCity = true, zoneLabel = "Area Metropolitana • Roma"),
            PlacePrediction("town_fiumicino", "Fiumicino", "Aeroporto & Litorale, Roma, Lazio", 41.7700, 12.2300, isCity = true, zoneLabel = "Litorale / Aeroporto • Lazio"),
            PlacePrediction("town_ostia", "Ostia Lido", "Municipio Roma X, Litorale Romano, Lazio", 41.7300, 12.2800, isCity = true, zoneLabel = "Municipio X • Roma"),
            PlacePrediction("town_tivoli", "Tivoli", "Villa d'Este / Villa Adriana, Roma, Lazio", 41.9600, 12.8000, isCity = true, zoneLabel = "Valle dell'Aniene • Lazio"),
            PlacePrediction("town_pomezia", "Pomezia", "Città Metropolitana di Roma, Lazio", 41.6700, 12.5000, isCity = true, zoneLabel = "Area Sud • Lazio"),
            PlacePrediction("town_guidonia", "Guidonia Montecelio", "Città Metropolitana di Roma, Lazio", 41.9950, 12.7240, isCity = true, zoneLabel = "Area Nord-Est • Lazio"),
            PlacePrediction("town_velletri", "Velletri", "Castelli Romani, Roma, Lazio", 41.6870, 12.7780, isCity = true, zoneLabel = "Castelli Romani • Lazio"),
            PlacePrediction("town_albano", "Albano Laziale", "Castelli Romani, Roma, Italia", 41.7300, 12.6600, isCity = true, zoneLabel = "Castelli Romani • Lazio"),
            PlacePrediction("town_marino", "Marino", "Castelli Romani, Roma, Lazio", 41.7700, 12.6600, isCity = true, zoneLabel = "Castelli Romani • Lazio"),
            PlacePrediction("town_grottaferrata", "Grottaferrata", "Castelli Romani, Roma, Lazio", 41.7900, 12.6700, isCity = true, zoneLabel = "Castelli Romani • Lazio"),
            PlacePrediction("town_bracciano", "Bracciano", "Lago di Bracciano, Roma, Lazio", 41.1000, 12.1800, isCity = true, zoneLabel = "Lago Bracciano • Lazio"),
            PlacePrediction("town_civitavecchia", "Civitavecchia", "Porto di Roma, Lazio", 42.0930, 11.7960, isCity = true, zoneLabel = "Porto • Lazio"),
            PlacePrediction("town_anzio", "Anzio", "Litorale Sud, Roma, Lazio", 41.4500, 12.6300, isCity = true, zoneLabel = "Litorale Sud • Lazio"),
            PlacePrediction("town_nettuno", "Nettuno", "Litorale Sud, Roma, Lazio", 41.4600, 12.6600, isCity = true, zoneLabel = "Litorale Sud • Lazio"),
            PlacePrediction("town_latina", "Latina", "Agro Pontino, Lazio, Italia", 41.4670, 12.9030, isCity = true, zoneLabel = "Agro Pontino • Lazio"),
            PlacePrediction("town_viterbo", "Viterbo", "Tuscia, Lazio, Italia", 42.4200, 12.1100, isCity = true, zoneLabel = "Tuscia • Lazio"),
            PlacePrediction("town_rieti", "Rieti", "Sabina, Lazio, Italia", 42.4040, 12.8630, isCity = true, zoneLabel = "Sabina • Lazio"),
            PlacePrediction("town_frosinone", "Frosinone", "Ciociaria, Lazio, Italia", 41.6400, 13.3500, isCity = true, zoneLabel = "Ciociaria • Lazio"),

            // Major Italian Cities
            PlacePrediction("city_roma", "Roma", "Lazio, Italia • Capitale", 41.8992, 12.5028, isCity = true, zoneLabel = "Lazio • Italia"),
            PlacePrediction("city_milano", "Milano", "Lombardia, Italia • Città", 45.4642, 9.1900, isCity = true, zoneLabel = "Lombardia • Italia"),
            PlacePrediction("city_napoli", "Napoli", "Campania, Italia • Città", 40.8518, 14.2681, isCity = true, zoneLabel = "Campania • Italia"),
            PlacePrediction("city_torino", "Torino", "Piemonte, Italia • Città", 45.0703, 7.6869, isCity = true, zoneLabel = "Piemonte • Italia"),
            PlacePrediction("city_firenze", "Firenze", "Toscana, Italia • Città", 43.7696, 11.2558, isCity = true, zoneLabel = "Toscana • Italia"),
            PlacePrediction("city_bologna", "Bologna", "Emilia-Romagna, Italia • Città", 44.4949, 11.3426, isCity = true, zoneLabel = "Emilia-Romagna • Italia"),
            PlacePrediction("city_genova", "Genova", "Liguria, Italia • Città", 44.4056, 8.9463, isCity = true, zoneLabel = "Liguria • Italia"),
            PlacePrediction("city_palermo", "Palermo", "Sicilia, Italia • Città", 38.1157, 13.3615, isCity = true, zoneLabel = "Sicilia • Italia"),
            PlacePrediction("city_bari", "Bari", "Puglia, Italia • Città", 41.1171, 16.8719, isCity = true, zoneLabel = "Puglia • Italia"),
            PlacePrediction("city_catania", "Catania", "Sicilia, Italia • Città", 37.5079, 15.0873, isCity = true, zoneLabel = "Sicilia • Italia"),
            PlacePrediction("city_verona", "Verona", "Veneto, Italia • Città", 45.4384, 10.9916, isCity = true, zoneLabel = "Veneto • Italia"),
            PlacePrediction("city_venezia", "Venezia", "Veneto, Italia • Città", 45.4408, 12.3155, isCity = true, zoneLabel = "Veneto • Italia"),
            PlacePrediction("city_bergamo", "Bergamo", "Lombardia, Italia • Città", 45.6983, 9.6773, isCity = true, zoneLabel = "Lombardia • Italia"),
            PlacePrediction("city_brescia", "Brescia", "Lombardia, Italia • Città", 45.5416, 10.2118, isCity = true, zoneLabel = "Lombardia • Italia"),
            PlacePrediction("city_padova", "Padova", "Veneto, Italia • Città", 45.4064, 11.8768, isCity = true, zoneLabel = "Veneto • Italia"),
            PlacePrediction("city_trieste", "Trieste", "Friuli-Venezia Giulia, Italia", 45.6495, 13.7768, isCity = true, zoneLabel = "Friuli-V.G. • Italia"),
            PlacePrediction("city_salerno", "Salerno", "Costiera Amalfitana, Campania, Italia", 40.6824, 14.7681, isCity = true, zoneLabel = "Campania • Italia"),
            PlacePrediction("city_perugia", "Perugia", "Umbria, Italia • Città", 43.1107, 12.3908, isCity = true, zoneLabel = "Umbria • Italia"),
            PlacePrediction("city_cagliari", "Cagliari", "Sardegna, Italia • Città", 39.2238, 9.1217, isCity = true, zoneLabel = "Sardegna • Italia")
        )

        fun normalizeForMatching(input: String): String {
            val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
            val stripped = decomposed.replace(Regex("\\p{M}+"), "")
            return stripped
                .lowercase(Locale.ROOT)
                .replace(Regex("[,'\"/()•·-]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun expandQueryTokens(rawQuery: String): List<String> {
            val normalized = normalizeForMatching(rawQuery)
            if (normalized.isEmpty()) return emptyList()
            return normalized
                .split(" ")
                .filter { it.isNotBlank() }
                .map { token ->
                    val clean = token.trimEnd('.')
                    STREET_ABBREVIATIONS[token] ?: STREET_ABBREVIATIONS[clean] ?: clean
                }
        }

        fun buildNormalizedNetworkQuery(rawQuery: String): String {
            val tokens = expandQueryTokens(rawQuery)
            return if (tokens.isEmpty()) rawQuery.trim() else tokens.joinToString(" ")
        }

        fun haversineKm(a: LatLng, b: LatLng): Double {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(b.latitude - a.latitude)
            val dLon = Math.toRadians(b.longitude - a.longitude)
            val sinLat = sin(dLat / 2.0)
            val sinLon = sin(dLon / 2.0)
            val calc = sinLat * sinLat +
                cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) *
                sinLon * sinLon
            val c = 2.0 * atan2(sqrt(calc), sqrt(1.0 - calc))
            return earthRadiusKm * c
        }

        fun levenshteinDistance(a: String, b: String): Int {
            if (a == b) return 0
            if (a.isEmpty()) return b.length
            if (b.isEmpty()) return a.length
            var prev = IntArray(b.length + 1) { it }
            var curr = IntArray(b.length + 1)
            for (i in 1..a.length) {
                curr[0] = i
                for (j in 1..b.length) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    curr[j] = min(
                        min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                    )
                }
                val tmp = prev
                prev = curr
                curr = tmp
            }
            return prev[b.length]
        }

        /**
         * Scores how strongly [candidate] matches [query], accounting for normalized street prefixes,
         * multi-token partial matching across street + zone/city, typo tolerance, and proximity bias.
         */
        fun scorePrediction(
            candidate: PlacePrediction,
            query: String,
            userLocation: LatLng?
        ): PlacePrediction {
            val normQuery = buildNormalizedNetworkQuery(query)
            val tokens = expandQueryTokens(query)
            val normPrimary = normalizeForMatching(candidate.primaryText)
            val normSecondary = normalizeForMatching(candidate.secondaryText)
            val normZone = normalizeForMatching(candidate.resolvedZoneLabel)
            val haystack = "$normPrimary $normSecondary $normZone".trim()
            val hayWords = haystack.split(" ").filter { it.isNotBlank() }

            var score = 0
            val matchedTokens = mutableListOf<String>()

            if (normPrimary == normQuery) score += 140
            else if (normPrimary.startsWith(normQuery)) score += 105
            else if (normPrimary.contains(normQuery)) score += 75

            if (tokens.isNotEmpty()) {
                var allMatched = true
                for (tok in tokens) {
                    val exactOrPrefixWord = hayWords.any { w -> w.startsWith(tok) }
                    val containsSub = haystack.contains(tok)
                    val fuzzyWord = if (!exactOrPrefixWord && !containsSub && tok.length >= 4) {
                        val maxEdits = if (tok.length >= 7) 2 else 1
                        hayWords.any { w ->
                            abs(w.length - tok.length) <= maxEdits &&
                                levenshteinDistance(w, tok) <= maxEdits
                        }
                    } else false

                    when {
                        exactOrPrefixWord -> {
                            score += if (normPrimary.split(" ").any { it.startsWith(tok) }) 34 else 22
                            matchedTokens.add(tok)
                        }
                        containsSub -> {
                            score += 18
                            matchedTokens.add(tok)
                        }
                        fuzzyWord -> {
                            score += 12
                            matchedTokens.add(tok)
                        }
                        else -> allMatched = false
                    }
                }
                if (allMatched && tokens.size >= 2) {
                    score += 48
                }
            }

            val distKm = userLocation?.let {
                haversineKm(it, LatLng(candidate.latitude, candidate.longitude))
            }
            if (distKm != null) {
                score += when {
                    distKm <= 3.0 -> 45
                    distKm <= 15.0 -> 30
                    distKm <= 50.0 -> 15
                    distKm <= 150.0 -> 5
                    else -> 0
                }
            }

            return candidate.copy(
                zoneLabel = candidate.resolvedZoneLabel,
                distanceKm = distKm,
                matchScore = score,
                matchedTokens = matchedTokens.distinct()
            )
        }

        /**
         * Preserves homonymous streets across distinct zones/cities while eliminating duplicate
         * coordinates (~150m), marks [PlacePrediction.isAmbiguousDuplicate] when multiple zones share
         * the same primary street/place name, and ranks by composite relevance + proximity score.
         */
        fun disambiguateAndRankPredictions(
            candidates: List<PlacePrediction>,
            query: String,
            userLocation: LatLng?,
            limit: Int = 12
        ): List<PlacePrediction> {
            if (candidates.isEmpty()) return emptyList()

            val scored = candidates.map { scorePrediction(it, query, userLocation) }

            // Deduplicate only if normalized primaryText AND zone OR coordinates (~150m) overlap
            val deduped = mutableListOf<PlacePrediction>()
            for (cand in scored.sortedByDescending { it.matchScore }) {
                val normP = normalizeForMatching(cand.primaryText)
                val alreadyExists = deduped.any { existing ->
                    val existingP = normalizeForMatching(existing.primaryText)
                    val sameCoords = abs(existing.latitude - cand.latitude) < 0.0015 &&
                        abs(existing.longitude - cand.longitude) < 0.0015
                    existingP == normP && sameCoords
                }
                if (!alreadyExists) {
                    deduped.add(cand)
                }
            }

            // Detect homonymous/ambiguous addresses across distinct zones (e.g. Via Roma in Roma vs Torino vs Firenze)
            val nameCounts = deduped.groupingBy { normalizeForMatching(it.primaryText) }.eachCount()
            return deduped
                .map { item ->
                    val count = nameCounts[normalizeForMatching(item.primaryText)] ?: 1
                    val richZone = item.resolvedZoneLabel.ifBlank {
                        item.secondaryText.split(",").take(2).joinToString(" • ").trim()
                    }
                    item.copy(
                        zoneLabel = richZone,
                        isAmbiguousDuplicate = count > 1
                    )
                }
                .sortedWith(
                    compareByDescending<PlacePrediction> { it.matchScore }
                        .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                )
                .take(limit)
        }
    }

    private val queryCache = Collections.synchronizedMap(
        object : LinkedHashMap<String, List<PlacePrediction>>(CACHE_MAX_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<PlacePrediction>>?): Boolean {
                return size > CACHE_MAX_ENTRIES
            }
        }
    )

    /**
     * Generates instant partial-query auto-suggestions for incremental typing (1+ chars),
     * combining recent user picks, prefix-matched local/POI completions, and smart phrase templates.
     */
    fun suggestPartialQueries(
        partialQuery: String,
        userLocation: LatLng? = null,
        recentQueries: List<String> = emptyList(),
        maxSuggestions: Int = 8
    ): List<PartialQuerySuggestion> {
        val raw = partialQuery.trim()
        if (raw.isEmpty()) {
            val recents = recentQueries.distinct().take(3).mapIndexed { idx, q ->
                PartialQuerySuggestion(
                    id = "recent_$idx",
                    displayLabel = "🕒 $q",
                    queryToInsert = q,
                    zoneHint = "Recente",
                    isRecent = true
                )
            }
            return (recents + QUICK_QUERY_PREFIXES).take(maxSuggestions)
        }

        val normQuery = buildNormalizedNetworkQuery(raw)
        val tokens = expandQueryTokens(raw)
        val suggestions = mutableListOf<PartialQuerySuggestion>()

        // 1. Matching recent queries
        recentQueries.distinct()
            .filter { normalizeForMatching(it).contains(normQuery) }
            .take(2)
            .forEachIndexed { idx, rq ->
                suggestions.add(
                    PartialQuerySuggestion(
                        id = "recent_match_$idx",
                        displayLabel = "🕒 $rq",
                        queryToInsert = rq,
                        zoneHint = "Cronologia",
                        isRecent = true
                    )
                )
            }

        // 2. Partial-prefix & multi-token candidates from catalog + POIs + cities
        val catalogCandidates = buildLocalAndPoiCandidates(raw, tokens, userLocation)
        val ranked = disambiguateAndRankPredictions(catalogCandidates, raw, userLocation, limit = 6)

        for (pred in ranked) {
            val zoneText = pred.resolvedZoneLabel
            val insertText = if (pred.isAmbiguousDuplicate && zoneText.isNotBlank()) {
                val cityToken = zoneText.split("•").lastOrNull()?.trim().orEmpty()
                if (cityToken.isNotBlank() && !pred.primaryText.contains(cityToken, ignoreCase = true)) {
                    "${pred.primaryText}, $cityToken"
                } else {
                    pred.primaryText
                }
            } else {
                pred.primaryText
            }
            val label = if (zoneText.isNotBlank()) "${pred.primaryText} ($zoneText)" else pred.primaryText
            suggestions.add(
                PartialQuerySuggestion(
                    id = "sug_${pred.placeId}",
                    displayLabel = label,
                    queryToInsert = insertText,
                    zoneHint = zoneText,
                    isRecent = false,
                    prediction = pred
                )
            )
        }

        // 3. Street-type auto-completion helper if user typed single short word (e.g. "cav" -> "Via Cavour", "Piazza ...")
        if (tokens.size == 1 && tokens.first().length in 2..8 && ranked.isEmpty()) {
            val tokenTitle = tokens.first().replaceFirstChar { it.titlecase(Locale.getDefault()) }
            suggestions.add(
                PartialQuerySuggestion(
                    id = "auto_via_$tokenTitle",
                    displayLabel = "Via $tokenTitle ...",
                    queryToInsert = "Via $tokenTitle",
                    zoneHint = "Completamento via"
                )
            )
            suggestions.add(
                PartialQuerySuggestion(
                    id = "auto_piazza_$tokenTitle",
                    displayLabel = "Piazza $tokenTitle ...",
                    queryToInsert = "Piazza $tokenTitle",
                    zoneHint = "Completamento piazza"
                )
            )
        }

        return suggestions
            .distinctBy { it.displayLabel.lowercase(Locale.ROOT) }
            .take(maxSuggestions)
    }

    private fun buildLocalAndPoiCandidates(
        rawQuery: String,
        tokens: List<String>,
        userLocation: LatLng?
    ): List<PlacePrediction> {
        val normQuery = buildNormalizedNetworkQuery(rawQuery)
        val results = mutableListOf<PlacePrediction>()

        fun matchesQuery(vararg fields: String): Boolean {
            val combined = normalizeForMatching(fields.joinToString(" "))
            if (combined.contains(normQuery)) return true
            if (tokens.isEmpty()) return false
            val words = combined.split(" ").filter { it.isNotBlank() }
            return tokens.all { tok ->
                combined.contains(tok) ||
                    words.any { it.startsWith(tok) } ||
                    (tok.length >= 4 && words.any { w ->
                        val maxEdits = if (tok.length >= 7) 2 else 1
                        abs(w.length - tok.length) <= maxEdits && levenshteinDistance(w, tok) <= maxEdits
                    })
            }
        }

        for (place in LOCAL_ITALIAN_PLACES_CATALOG) {
            if (matchesQuery(place.primaryText, place.secondaryText, place.zoneLabel)) {
                results.add(place)
            }
        }

        for (poi in PublicPoiService.OFFLINE_PUBLIC_POIS) {
            if (matchesQuery(
                    poi.name,
                    poi.subCategoryLabel,
                    poi.brand,
                    poi.address,
                    poi.extraDetails,
                    poi.category.labelIt
                )
            ) {
                results.add(
                    PlacePrediction(
                        placeId = poi.id,
                        primaryText = "${poi.category.emoji} ${poi.name}",
                        secondaryText = "${poi.subCategoryLabel} • ${poi.address}",
                        latitude = poi.latitude,
                        longitude = poi.longitude,
                        isCity = false,
                        zoneLabel = poi.address.split(",").lastOrNull()?.trim().orEmpty()
                    )
                )
            }
        }

        val matchingCities = GlobalCityProvider.searchCities(normQuery)
            .ifEmpty { GlobalCityProvider.searchCities(rawQuery.trim()) }
        for (city in matchingCities) {
            results.add(
                PlacePrediction(
                    placeId = "city_${city.id}",
                    primaryText = city.name,
                    secondaryText = "${city.country} • Metropoli",
                    latitude = city.center.latitude,
                    longitude = city.center.longitude,
                    isCity = true,
                    zoneLabel = city.country
                )
            )
        }

        return results
    }

    suspend fun searchPlaces(
        query: String,
        context: Context? = null,
        userLocation: LatLng? = null
    ): List<PlacePrediction> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val tokens = expandQueryTokens(trimmed)
        val normalizedQuery = buildNormalizedNetworkQuery(trimmed)

        // Single-character instant partial prefix matching without hitting external APIs
        if (trimmed.length == 1) {
            val prefixCandidates = LOCAL_ITALIAN_PLACES_CATALOG.filter {
                normalizeForMatching(it.primaryText).startsWith(normalizedQuery)
            }
            return@withContext disambiguateAndRankPredictions(prefixCandidates, trimmed, userLocation, limit = 8)
        }

        val locBucket = userLocation?.let {
            String.format(Locale.US, "%.2f_%.2f", it.latitude, it.longitude)
        } ?: "global"
        val cacheKey = "${normalizedQuery}|$locBucket"
        queryCache[cacheKey]?.let { cached ->
            if (cached.isNotEmpty()) return@withContext cached
        }

        val results = mutableListOf<PlacePrediction>()

        // 1. Instant multi-token + abbreviation + fuzzy match across Local Catalog, POIs, Cities
        results.addAll(buildLocalAndPoiCandidates(trimmed, tokens, userLocation))

        // 2. Android System Geocoder (Native on-device Geocoding for any ambiguous street/zone globally)
        if (context != null && Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses: List<Address>? = geocoder.getFromLocationName(normalizedQuery, 8)
                if (!addresses.isNullOrEmpty()) {
                    for ((idx, addr) in addresses.withIndex()) {
                        val mainName = listOfNotNull(addr.thoroughfare, addr.subThoroughfare)
                            .joinToString(" ")
                            .ifBlank { addr.featureName ?: addr.locality ?: trimmed }
                        val district = addr.subLocality ?: addr.subAdminArea ?: ""
                        val city = addr.locality ?: ""
                        val admin = listOfNotNull(
                            district.takeIf { it.isNotBlank() },
                            city.takeIf { it.isNotBlank() },
                            addr.adminArea,
                            addr.countryName
                        ).distinct().joinToString(", ")
                        val zoneTag = listOfNotNull(
                            district.takeIf { it.isNotBlank() },
                            city.takeIf { it.isNotBlank() } ?: addr.adminArea
                        ).distinct().joinToString(" • ")
                        val isTownOrCity = addr.thoroughfare == null && (addr.locality != null || addr.adminArea != null)

                        results.add(
                            PlacePrediction(
                                placeId = "geocoder_${idx}_${addr.latitude}_${addr.longitude}",
                                primaryText = mainName,
                                secondaryText = admin.ifBlank { addr.countryName ?: "" },
                                latitude = addr.latitude,
                                longitude = addr.longitude,
                                isCity = isTownOrCity,
                                zoneLabel = zoneTag
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Android Geocoder lookup skipped: ${e.message}")
            }
        }

        // 3. OpenStreetMap Nominatim Geocoding API (Global unrestricted lookup with addressdetails & dedupe=0 for disambiguation)
        try {
            val encoded = URLEncoder.encode(normalizedQuery, "UTF-8")
            val viewBoxParam = if (userLocation != null) {
                val lonMin = userLocation.longitude - 0.6
                val lonMax = userLocation.longitude + 0.6
                val latMax = userLocation.latitude + 0.6
                val latMin = userLocation.latitude - 0.6
                "&viewbox=$lonMin,$latMax,$lonMax,$latMin&bounded=0"
            } else ""
            val nominatimUrl = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&addressdetails=1&dedupe=0&limit=10$viewBoxParam"
            val request = Request.Builder()
                .url(nominatimUrl)
                .header("User-Agent", "ParkPulse-Android/2.1 (global-mobility)")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string()
                    if (!bodyStr.isNullOrBlank()) {
                        val jsonArray = JSONArray(bodyStr)
                        for (i in 0 until jsonArray.length().coerceAtMost(10)) {
                            val item = jsonArray.getJSONObject(i)
                            val lat = item.optDouble("lat", Double.NaN)
                            val lon = item.optDouble("lon", Double.NaN)
                            if (!lat.isNaN() && !lon.isNaN()) {
                                val displayName = item.optString("display_name", trimmed)
                                val name = item.optString("name", trimmed)
                                val type = item.optString("type", "")
                                val addressObj = item.optJSONObject("address")
                                val road = addressObj?.optString("road").orEmpty()
                                val houseNumber = addressObj?.optString("house_number").orEmpty()
                                val district = addressObj?.optString("suburb")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("quarter")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("city_district")?.takeIf { it.isNotBlank() }
                                    ?: ""
                                val city = addressObj?.optString("city")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("town")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("village")?.takeIf { it.isNotBlank() }
                                    ?: addressObj?.optString("municipality")?.takeIf { it.isNotBlank() }
                                    ?: ""
                                val state = addressObj?.optString("state", "") ?: ""
                                val country = addressObj?.optString("country", "") ?: ""

                                val primary = when {
                                    road.isNotBlank() && houseNumber.isNotBlank() -> "$road, $houseNumber"
                                    road.isNotBlank() -> road
                                    name.isNotBlank() -> name
                                    else -> displayName.split(",").firstOrNull()?.trim() ?: trimmed
                                }
                                val secondaryParts = listOf(district, city, state, country).filter { it.isNotBlank() }.distinct()
                                val secondary = when {
                                    secondaryParts.isNotEmpty() -> secondaryParts.joinToString(", ")
                                    displayName.isNotBlank() -> displayName.split(",").drop(1).take(3).joinToString(", ").trim()
                                    else -> ""
                                }
                                val zoneTag = listOf(district, city.ifBlank { state }).filter { it.isNotBlank() }.distinct().joinToString(" • ")
                                val isCityType = type in listOf("city", "town", "administrative", "village", "municipality", "hamlet")

                                results.add(
                                    PlacePrediction(
                                        placeId = "osm_${item.optLong("place_id", i.toLong())}",
                                        primaryText = primary,
                                        secondaryText = secondary,
                                        latitude = lat,
                                        longitude = lon,
                                        isCity = isCityType,
                                        zoneLabel = zoneTag
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Nominatim geocoding skipped: ${e.message}")
        }

        // 4. Google Places Autocomplete API + Place Details coordinates (if MAPS_API_KEY configured)
        try {
            val key = BuildConfig.MAPS_API_KEY
            if (key.isNotBlank() && !key.contains("Placeholder", ignoreCase = true)) {
                val encoded = URLEncoder.encode(normalizedQuery, "UTF-8")
                val biasParam = if (userLocation != null) "&location=${userLocation.latitude},${userLocation.longitude}&radius=50000" else ""
                val url = "https://maps.googleapis.com/maps/api/place/autocomplete/json?input=$encoded$biasParam&key=$key"
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val bodyString = response.body?.string()
                        if (!bodyString.isNullOrBlank()) {
                            val json = JSONObject(bodyString)
                            if (json.optString("status") == "OK") {
                                val predictions = json.optJSONArray("predictions")
                                if (predictions != null) {
                                    for (i in 0 until predictions.length().coerceAtMost(5)) {
                                        val item = predictions.getJSONObject(i)
                                        val pId = item.optString("place_id")
                                        val desc = item.optString("description")
                                        val structured = item.optJSONObject("structured_formatting")
                                        val mainText = structured?.optString("main_text") ?: desc
                                        val secondary = structured?.optString("secondary_text") ?: ""
                                        val coords = fetchGooglePlaceDetailsLatLng(pId, key)
                                        if (coords != null) {
                                            val typesArr = item.optJSONArray("types")
                                            val isLocality = (0 until (typesArr?.length() ?: 0)).any { idx ->
                                                val t = typesArr?.optString(idx)
                                                t == "locality" || t == "administrative_area_level_3" || t == "postal_town"
                                            }
                                            val zoneTag = secondary.split(",").take(2).joinToString(" • ").trim()
                                            results.add(
                                                PlacePrediction(
                                                    placeId = pId,
                                                    primaryText = mainText,
                                                    secondaryText = secondary.ifBlank { desc },
                                                    latitude = coords.latitude,
                                                    longitude = coords.longitude,
                                                    isCity = isLocality,
                                                    zoneLabel = zoneTag
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Google Places API call skipped: ${e.message}")
        }

        val disambiguated = disambiguateAndRankPredictions(
            candidates = results,
            query = trimmed,
            userLocation = userLocation,
            limit = 12
        )
        if (disambiguated.isNotEmpty()) {
            queryCache[cacheKey] = disambiguated
        }
        return@withContext disambiguated
    }

    private fun fetchGooglePlaceDetailsLatLng(placeId: String, apiKey: String): LatLng? {
        return try {
            val detailsUrl = "https://maps.googleapis.com/maps/api/place/details/json?place_id=$placeId&fields=geometry&key=$apiKey"
            val req = Request.Builder().url(detailsUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                if (json.optString("status") != "OK") return null
                val loc = json.optJSONObject("result")?.optJSONObject("geometry")?.optJSONObject("location") ?: return null
                LatLng(loc.getDouble("lat"), loc.getDouble("lng"))
            }
        } catch (_: Exception) {
            null
        }
    }

    data class ReverseGeocodeInfo(
        val streetAddress: String,
        val locality: String,
        val country: String,
        val countryCode: String,
        val fullDisplayName: String
    )

    /**
     * Resolves any world coordinate to a human-readable street, district/town/city, and country
     * using device Geocoder first and OpenStreetMap Nominatim /reverse as global fallback.
     */
    suspend fun reverseGeocode(
        location: LatLng,
        context: Context? = null
    ): ReverseGeocodeInfo? = withContext(Dispatchers.IO) {
        if (context != null && Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                val addr = list?.firstOrNull()
                if (addr != null) {
                    val street = listOfNotNull(addr.thoroughfare, addr.subThoroughfare)
                        .joinToString(" ")
                        .ifBlank { addr.featureName ?: "" }
                    val district = addr.subLocality ?: ""
                    val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: ""
                    val locality = listOf(district, city).filter { it.isNotBlank() }.distinct().joinToString(", ")
                    val country = addr.countryName ?: ""
                    val cc = addr.countryCode ?: ""
                    val full = listOf(street, locality, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                    if (locality.isNotBlank() || street.isNotBlank()) {
                        return@withContext ReverseGeocodeInfo(
                            streetAddress = street.ifBlank { locality },
                            locality = locality.ifBlank { street },
                            country = country,
                            countryCode = cc,
                            fullDisplayName = full.ifBlank { locality }
                        )
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "System reverseGeocode skipped: ${e.message}")
            }
        }

        // Fallback: OpenStreetMap Nominatim /reverse
        try {
            val url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f&addressdetails=1",
                location.latitude,
                location.longitude
            )
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ParkPulse-Android/2.1 (global-mobility)")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        val json = JSONObject(body)
                        val addr = json.optJSONObject("address")
                        val road = addr?.optString("road").orEmpty()
                        val houseNum = addr?.optString("house_number").orEmpty()
                        val street = listOf(road, houseNum).filter { it.isNotBlank() }.joinToString(" ")
                        val district = addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("quarter")?.takeIf { it.isNotBlank() }
                            ?: ""
                        val city = addr?.optString("city")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("village")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("municipality")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("county")?.takeIf { it.isNotBlank() }
                            ?: ""
                        val locality = listOf(district, city).filter { it.isNotBlank() }.distinct().joinToString(", ")
                        val country = addr?.optString("country").orEmpty()
                        val cc = addr?.optString("country_code").orEmpty().uppercase()
                        val display = json.optString("display_name").orEmpty()
                        val resolvedStreet = street.ifBlank { locality.ifBlank { display.split(",").firstOrNull()?.trim().orEmpty() } }
                        val resolvedLocality = locality.ifBlank { resolvedStreet }
                        val full = listOf(resolvedStreet, resolvedLocality, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                        if (resolvedLocality.isNotBlank() || resolvedStreet.isNotBlank()) {
                            return@withContext ReverseGeocodeInfo(
                                streetAddress = resolvedStreet,
                                locality = resolvedLocality,
                                country = country,
                                countryCode = cc,
                                fullDisplayName = full
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Nominatim reverseGeocode skipped: ${e.message}")
        }
        null
    }

    /**
     * Resolves an exact address query to the single best coordinate location.
     */
    suspend fun resolveLocation(
        query: String,
        context: Context? = null,
        userLocation: LatLng? = null
    ): PlacePrediction? = withContext(Dispatchers.IO) {
        val matches = searchPlaces(query, context, userLocation)
        matches.firstOrNull()
    }
}
