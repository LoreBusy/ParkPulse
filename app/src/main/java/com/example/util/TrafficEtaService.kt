package com.example.util

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.TrafficCondition
import com.example.data.model.TrafficEtaResult
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class OsrmStep(
    val instruction: String,
    val streetName: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val maneuverType: String,
    val maneuverModifier: String,
    val location: LatLng
)

data class OsrmRouteResult(
    val polylinePoints: List<LatLng>,
    val steps: List<OsrmStep>,
    val totalDistanceMeters: Int,
    val totalDurationSeconds: Int,
    val summary: String
)

class TrafficEtaService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val TAG = "TrafficEtaService"
    }

    /**
     * Fetches real-road worldwide driving polyline & turn-by-turn steps via OpenStreetMap OSRM
     * (zero API key required, works in any city/village worldwide).
     */
    suspend fun fetchOsrmDrivingRoute(
        origin: LatLng,
        destination: LatLng
    ): OsrmRouteResult? = withContext(Dispatchers.IO) {
        try {
            val url = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=polyline&steps=true",
                origin.longitude,
                origin.latitude,
                destination.longitude,
                destination.latitude
            )
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ParkPulseAndroid/2.0")
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string()
                if (!response.isSuccessful || body.isNullOrBlank()) return@withContext null

                val json = JSONObject(body)
                if (json.optString("code") != "Ok") return@withContext null
                val routes = json.optJSONArray("routes") ?: return@withContext null
                if (routes.length() == 0) return@withContext null

                val route = routes.getJSONObject(0)
                val geometry = route.optString("geometry", "")
                val polyPoints = if (geometry.isNotBlank()) decodePolyline(geometry) else listOf(origin, destination)
                val distanceMeters = route.optDouble("distance", 0.0).toInt().coerceAtLeast(1)
                val durationSeconds = route.optDouble("duration", 0.0).toInt().coerceAtLeast(30)

                val parsedSteps = mutableListOf<OsrmStep>()
                val legs = route.optJSONArray("legs")
                var legSummary = ""
                if (legs != null && legs.length() > 0) {
                    val leg = legs.getJSONObject(0)
                    legSummary = leg.optString("summary", "")
                    val stepsArr = leg.optJSONArray("steps")
                    if (stepsArr != null) {
                        for (i in 0 until stepsArr.length()) {
                            val s = stepsArr.getJSONObject(i)
                            val street = s.optString("name", "").ifBlank { "Strada locale" }
                            val dist = s.optDouble("distance", 0.0).toInt()
                            val dur = s.optDouble("duration", 10.0).toInt().coerceAtLeast(5)
                            val maneuver = s.optJSONObject("maneuver")
                            val mType = maneuver?.optString("type", "continue") ?: "continue"
                            val mMod = maneuver?.optString("modifier", "straight") ?: "straight"
                            val locArr = maneuver?.optJSONArray("location")
                            val pt = if (locArr != null && locArr.length() >= 2) {
                                LatLng(locArr.getDouble(1), locArr.getDouble(0))
                            } else {
                                origin
                            }
                            parsedSteps.add(
                                OsrmStep(
                                    instruction = formatOsrmInstruction(mType, mMod, street, dist),
                                    streetName = street,
                                    distanceMeters = dist,
                                    durationSeconds = dur,
                                    maneuverType = mType,
                                    maneuverModifier = mMod,
                                    location = pt
                                )
                            )
                        }
                    }
                }

                OsrmRouteResult(
                    polylinePoints = if (polyPoints.size >= 2) polyPoints else listOf(origin, destination),
                    steps = parsedSteps,
                    totalDistanceMeters = distanceMeters,
                    totalDurationSeconds = durationSeconds,
                    summary = legSummary.ifBlank { "Percorso stradale reale" }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "OSRM routing fallback: ${e.message}")
            null
        }
    }

    private fun formatOsrmInstruction(type: String, modifier: String, street: String, distMeters: Int): String {
        val dir = when {
            modifier.contains("slight right") -> "tieni la destra"
            modifier.contains("right") -> "svolta a destra"
            modifier.contains("slight left") -> "tieni la sinistra"
            modifier.contains("left") -> "svolta a sinistra"
            modifier.contains("uturn") -> "effettua inversione"
            else -> "prosegui dritto"
        }
        return when (type.lowercase()) {
            "depart" -> "Parti su $street per ${distMeters}m"
            "arrive" -> "Sei arrivato a destinazione in $street"
            "roundabout", "rotary" -> "Alla rotonda imbocca $street"
            else -> "${dir.replaceFirstChar { it.uppercase() }} su $street (${distMeters}m)"
        }
    }

    /**
     * Calculates real-time arrival time (ETA) based on current live traffic conditions
     * retrieved via Google Maps Directions API, OSRM real road routing, or fallback calculation.
     */
    suspend fun fetchRealtimeTrafficEta(
        origin: LatLng,
        destination: LatLng,
        destinationId: String,
        destinationName: String,
        mapsApiKey: String = ""
    ): TrafficEtaResult = withContext(Dispatchers.IO) {
        val apiKey = mapsApiKey.ifBlank {
            try {
                BuildConfig.MAPS_API_KEY
            } catch (e: Exception) {
                ""
            }
        }

        if (apiKey.isNotBlank() && !apiKey.contains("Placeholder")) {
            try {
                val url = String.format(
                    Locale.US,
                    "https://maps.googleapis.com/maps/api/directions/json?origin=%.6f,%.6f&destination=%.6f,%.6f&departure_time=now&traffic_model=best_guess&key=%s",
                    origin.latitude, origin.longitude,
                    destination.latitude, destination.longitude,
                    apiKey
                )

                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string()
                    if (response.isSuccessful && !body.isNullOrBlank()) {
                        val json = JSONObject(body)
                        if (json.optString("status") == "OK") {
                            val routes = json.getJSONArray("routes")
                            if (routes.length() > 0) {
                                val route = routes.getJSONObject(0)
                                val leg = route.getJSONArray("legs").getJSONObject(0)
                                val distanceMeters = leg.getJSONObject("distance").getInt("value")
                                val distanceText = leg.getJSONObject("distance").getString("text")
                                val normalSec = leg.getJSONObject("duration").getInt("value")
                                val trafficSec = if (leg.has("duration_in_traffic")) {
                                    leg.getJSONObject("duration_in_traffic").getInt("value")
                                } else normalSec

                                val normalMin = (normalSec / 60).coerceAtLeast(1)
                                val trafficMin = (trafficSec / 60).coerceAtLeast(1)
                                val delayMin = (trafficMin - normalMin).coerceAtLeast(0)
                                val condition = when {
                                    delayMin >= 6 -> TrafficCondition.HEAVY
                                    delayMin >= 2 -> TrafficCondition.MODERATE
                                    else -> TrafficCondition.SMOOTH
                                }

                                val arrivalEpoch = System.currentTimeMillis() + (trafficSec * 1000L)
                                val arrivalFormatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(arrivalEpoch))
                                val summary = route.optString("summary", "Percorso principale")

                                val polyPoints = mutableListOf<LatLng>()
                                val pointsStr = route.optJSONObject("overview_polyline")?.optString("points", "") ?: ""
                                if (pointsStr.isNotBlank()) {
                                    try {
                                        polyPoints.addAll(decodePolyline(pointsStr))
                                    } catch (_: Exception) {
                                        polyPoints.add(origin)
                                        polyPoints.add(destination)
                                    }
                                } else {
                                    polyPoints.add(origin)
                                    polyPoints.add(destination)
                                }

                                return@withContext TrafficEtaResult(
                                    destinationId = destinationId,
                                    destinationName = destinationName,
                                    origin = origin,
                                    destination = destination,
                                    distanceMeters = distanceMeters,
                                    distanceFormatted = distanceText,
                                    normalDurationMinutes = normalMin,
                                    trafficDurationMinutes = trafficMin,
                                    trafficDelayMinutes = delayMin,
                                    condition = condition,
                                    estimatedArrivalEpochMs = arrivalEpoch,
                                    estimatedArrivalTimeFormatted = arrivalFormatted,
                                    routeSummary = if (summary.isNotBlank()) "$summary (+${delayMin} min)" else "Via principale (+${delayMin} min)",
                                    isLiveDirectionsApi = true,
                                    overviewPolylinePoints = polyPoints
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Google Maps Directions API call: ${e.message}. Trying OSRM.")
            }
        }

        // Second tier: Real-road OSRM Routing worldwide
        val osrmRoute = fetchOsrmDrivingRoute(origin, destination)
        if (osrmRoute != null) {
            val mins = (osrmRoute.totalDurationSeconds / 60).coerceAtLeast(1)
            val arrivalEpoch = System.currentTimeMillis() + (osrmRoute.totalDurationSeconds * 1000L)
            val arrivalFormatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(arrivalEpoch))
            val distFormatted = if (osrmRoute.totalDistanceMeters >= 1000) {
                String.format(Locale.getDefault(), "%.1f km", osrmRoute.totalDistanceMeters / 1000.0)
            } else {
                "${osrmRoute.totalDistanceMeters} m"
            }
            return@withContext TrafficEtaResult(
                destinationId = destinationId,
                destinationName = destinationName,
                origin = origin,
                destination = destination,
                distanceMeters = osrmRoute.totalDistanceMeters,
                distanceFormatted = distFormatted,
                normalDurationMinutes = mins,
                trafficDurationMinutes = mins,
                trafficDelayMinutes = 0,
                condition = TrafficCondition.SMOOTH,
                estimatedArrivalEpochMs = arrivalEpoch,
                estimatedArrivalTimeFormatted = arrivalFormatted,
                routeSummary = osrmRoute.summary,
                isLiveDirectionsApi = true,
                overviewPolylinePoints = osrmRoute.polylinePoints
            )
        }

        // Fallback: mathematical urban traffic calculation
        TrafficEtaResult.calculate(
            origin = origin,
            destination = destination,
            destinationId = destinationId,
            destinationName = destinationName
        )
    }

    /**
     * Decodes a Google/OSRM encoded polyline string into a list of LatLng coordinates.
     */
    fun decodePolyline(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20 && index < len)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            if (index >= len) break

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20 && index < len)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            poly.add(LatLng(lat.toDouble() / 1E5, lng.toDouble() / 1E5))
        }
        return poly
    }
}
