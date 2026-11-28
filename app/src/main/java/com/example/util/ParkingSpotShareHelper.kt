package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.data.model.DepartureSignal
import com.example.data.model.MicroArea
import com.google.android.gms.maps.model.LatLng
import kotlin.math.roundToInt

/**
 * Payload parsed from or encoded into a ParkPulse parking-spot deep link.
 */
data class SharedParkingSpotPayload(
    val areaId: String,
    val name: String,
    val streetName: String,
    val latitude: Double,
    val longitude: Double,
    val availabilityPercent: Int,
    val estimatedFreeSpots: Int,
    val blueLineTariff: String,
    val whiteLineSpots: Int = 0,
    val hasEvCharging: Boolean = false,
    val isZtlBoundary: Boolean = false,
    val ztlZoneName: String = "Fuori ZTL",
    val cityName: String = "",
    val sharedAtEpochMs: Long = System.currentTimeMillis(),
    val deepLinkUri: String = ""
) {
    fun toMicroArea(userLocation: LatLng? = null): MicroArea {
        val distance = if (userLocation != null) {
            SmartNavigatorEngine.calculateDistanceMeters(
                userLocation,
                LatLng(latitude, longitude)
            ).coerceAtLeast(25)
        } else {
            250
        }
        return MicroArea(
            id = areaId,
            name = name,
            streetName = streetName,
            latitude = latitude,
            longitude = longitude,
            distanceMeters = distance,
            radiusMeters = 50,
            baselineAvailability = availabilityPercent.coerceIn(0, 100),
            blueLineTariff = blueLineTariff.ifBlank { "1,50 €/h" },
            whiteLineSpots = whiteLineSpots.coerceAtLeast(0),
            ztlZoneName = ztlZoneName.ifBlank { if (isZtlBoundary) "Zona ZTL" else "Fuori ZTL" },
            isZtlBoundary = isZtlBoundary,
            cleaningSchedule = "Verifica segnaletica locale",
            normX = 0.5f,
            normY = 0.5f,
            hasEvCharging = hasEvCharging
        )
    }
}

/**
 * Generates and parses deep links for individual parking spots, and builds
 * native Android ACTION_SEND share sheet intents containing live availability data.
 */
object ParkingSpotShareHelper {

    private const val TAG = "ParkingSpotShareHelper"

    const val DEEP_LINK_SCHEME = "parkpulse"
    const val DEEP_LINK_HOST = "spot"
    const val WEB_LINK_SCHEME = "https"
    const val WEB_LINK_HOST = "parkpulse.app"
    const val WEB_LINK_PATH_PREFIX = "/spot"

    const val EXTRA_PARKING_AREA_ID = "EXTRA_SHARED_PARKING_AREA_ID"
    const val EXTRA_DEEP_LINK_URI = "EXTRA_SHARED_DEEP_LINK_URI"

    fun estimateFreeSpotsForShare(
        area: MicroArea,
        activeSignals: List<DepartureSignal> = emptyList()
    ): Int {
        val signalCount = activeSignals.count { it.microAreaId == area.id }
        val baseFromAvail = ((area.baselineAvailability / 100.0) * 18.0).roundToInt()
        val combined = baseFromAvail + (if (area.whiteLineSpots > 0) (area.whiteLineSpots / 3).coerceAtLeast(1) else 0) + signalCount
        return if (area.baselineAvailability <= 5 && signalCount == 0) 0 else combined.coerceAtLeast(1)
    }

    fun generateDeepLink(
        area: MicroArea,
        estimatedFreeSpots: Int = estimateFreeSpotsForShare(area),
        cityName: String = "",
        sharedAtEpochMs: Long = System.currentTimeMillis()
    ): Uri {
        val latFormatted = String.format(java.util.Locale.US, "%.6f", area.latitude)
        val lngFormatted = String.format(java.util.Locale.US, "%.6f", area.longitude)
        return Uri.Builder()
            .scheme(DEEP_LINK_SCHEME)
            .authority(DEEP_LINK_HOST)
            .appendQueryParameter("id", area.id)
            .appendQueryParameter("name", area.name)
            .appendQueryParameter("street", area.streetName)
            .appendQueryParameter("lat", latFormatted)
            .appendQueryParameter("lng", lngFormatted)
            .appendQueryParameter("avail", area.baselineAvailability.coerceIn(0, 100).toString())
            .appendQueryParameter("spots", estimatedFreeSpots.coerceAtLeast(0).toString())
            .appendQueryParameter("tariff", area.blueLineTariff)
            .appendQueryParameter("white", area.whiteLineSpots.coerceAtLeast(0).toString())
            .appendQueryParameter("ev", area.hasEvCharging.toString())
            .appendQueryParameter("ztl", area.isZtlBoundary.toString())
            .appendQueryParameter("ztlName", area.ztlZoneName)
            .apply {
                if (cityName.isNotBlank()) {
                    appendQueryParameter("city", cityName)
                }
            }
            .appendQueryParameter("ts", sharedAtEpochMs.toString())
            .build()
    }

    fun parseDeepLink(uri: Uri?): SharedParkingSpotPayload? {
        if (uri == null) return null
        val isCustomScheme = uri.scheme.equals(DEEP_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals(DEEP_LINK_HOST, ignoreCase = true)
        val isHttpsLink = uri.scheme.equals(WEB_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals(WEB_LINK_HOST, ignoreCase = true) &&
            uri.path.orEmpty().startsWith(WEB_LINK_PATH_PREFIX)

        if (!isCustomScheme && !isHttpsLink) return null

        val lat = uri.getQueryParameter("lat")?.toDoubleOrNull()
        val lng = uri.getQueryParameter("lng")?.toDoubleOrNull()
        val rawId = uri.getQueryParameter("id").orEmpty().trim()
        val rawName = uri.getQueryParameter("name").orEmpty().trim()

        if ((lat == null || lng == null) && rawId.isBlank() && rawName.isBlank()) {
            return null
        }

        val safeLat = (lat ?: 41.9002).takeIf { !it.isNaN() && it in -90.0..90.0 } ?: return null
        val safeLng = (lng ?: 12.5020).takeIf { !it.isNaN() && it in -180.0..180.0 } ?: return null

        val avail = (uri.getQueryParameter("avail")?.toIntOrNull() ?: 60).coerceIn(0, 100)
        val spots = (uri.getQueryParameter("spots")?.toIntOrNull() ?: ((avail / 10).coerceAtLeast(1))).coerceAtLeast(0)
        val street = uri.getQueryParameter("street").orEmpty().ifBlank { "Zona condivisa" }
        val resolvedName = rawName.ifBlank { street }
        val resolvedId = rawId.ifBlank {
            "shared_${safeLat.toString().replace('.', '_')}_${safeLng.toString().replace('.', '_')}"
        }
        val tariff = uri.getQueryParameter("tariff").orEmpty().ifBlank { "1,50 €/h" }
        val whiteSpots = (uri.getQueryParameter("white")?.toIntOrNull() ?: 0).coerceAtLeast(0)
        val hasEv = uri.getQueryParameter("ev")?.equals("true", ignoreCase = true) ?: false
        val isZtl = uri.getQueryParameter("ztl")?.equals("true", ignoreCase = true) ?: false
        val ztlName = uri.getQueryParameter("ztlName").orEmpty().ifBlank {
            if (isZtl) "Zona ZTL" else "Fuori ZTL"
        }
        val city = uri.getQueryParameter("city").orEmpty()
        val ts = uri.getQueryParameter("ts")?.toLongOrNull() ?: System.currentTimeMillis()

        return SharedParkingSpotPayload(
            areaId = resolvedId,
            name = resolvedName,
            streetName = street,
            latitude = safeLat,
            longitude = safeLng,
            availabilityPercent = avail,
            estimatedFreeSpots = spots,
            blueLineTariff = tariff,
            whiteLineSpots = whiteSpots,
            hasEvCharging = hasEv,
            isZtlBoundary = isZtl,
            ztlZoneName = ztlName,
            cityName = city,
            sharedAtEpochMs = ts,
            deepLinkUri = uri.toString()
        )
    }

    fun buildShareMessage(
        payload: SharedParkingSpotPayload,
        isItalian: Boolean = true
    ): String {
        val statusLabel = when {
            payload.availabilityPercent >= 60 -> if (isItalian) "Disponibilità Alta" else "High Availability"
            payload.availabilityPercent >= 30 -> if (isItalian) "Disponibilità Media" else "Moderate Availability"
            else -> if (isItalian) "Disponibilità Bassa" else "Low Availability"
        }
        val whiteInfo = if (payload.whiteLineSpots > 0) {
            if (isItalian) "\n• Strisce Bianche Gratis: ${payload.whiteLineSpots} stalli"
            else "\n• Free White-Line Spots: ${payload.whiteLineSpots}"
        } else ""
        val evInfo = if (payload.hasEvCharging) {
            if (isItalian) "\n• Ricarica EV disponibile" else "\n• EV Charging available"
        } else ""
        val ztlInfo = if (payload.isZtlBoundary) {
            if (isItalian) "\n• ZTL: ${payload.ztlZoneName}" else "\n• ZTL Notice: ${payload.ztlZoneName}"
        } else {
            if (isItalian) "\n• ZTL: Fuori ZTL" else "\n• ZTL: Outside ZTL"
        }
        val citySuffix = if (payload.cityName.isNotBlank()) " (${payload.cityName})" else ""

        return if (isItalian) {
            """
            🅿️ Parcheggio condiviso su ParkPulse$citySuffix:
            ${payload.name} — ${payload.streetName}
            • Stato Live: $statusLabel (${payload.availabilityPercent}% libero, ~${payload.estimatedFreeSpots} posti)
            • Tariffa: ${payload.blueLineTariff}$whiteInfo$evInfo$ztlInfo

            Apri direttamente nell'app:
            ${payload.deepLinkUri}
            """.trimIndent()
        } else {
            """
            🅿️ Shared Parking Spot on ParkPulse$citySuffix:
            ${payload.name} — ${payload.streetName}
            • Live Status: $statusLabel (${payload.availabilityPercent}% free, ~${payload.estimatedFreeSpots} spots)
            • Rate: ${payload.blueLineTariff}$whiteInfo$evInfo$ztlInfo

            Open directly in ParkPulse:
            ${payload.deepLinkUri}
            """.trimIndent()
        }
    }

    fun buildPayload(
        area: MicroArea,
        estimatedFreeSpots: Int = estimateFreeSpotsForShare(area),
        cityName: String = "",
        sharedAtEpochMs: Long = System.currentTimeMillis()
    ): SharedParkingSpotPayload {
        val deepLink = generateDeepLink(
            area = area,
            estimatedFreeSpots = estimatedFreeSpots,
            cityName = cityName,
            sharedAtEpochMs = sharedAtEpochMs
        )
        return SharedParkingSpotPayload(
            areaId = area.id,
            name = area.name,
            streetName = area.streetName,
            latitude = area.latitude,
            longitude = area.longitude,
            availabilityPercent = area.baselineAvailability.coerceIn(0, 100),
            estimatedFreeSpots = estimatedFreeSpots.coerceAtLeast(0),
            blueLineTariff = area.blueLineTariff,
            whiteLineSpots = area.whiteLineSpots,
            hasEvCharging = area.hasEvCharging,
            isZtlBoundary = area.isZtlBoundary,
            ztlZoneName = area.ztlZoneName,
            cityName = cityName,
            sharedAtEpochMs = sharedAtEpochMs,
            deepLinkUri = deepLink.toString()
        )
    }

    fun createNativeShareIntent(
        payload: SharedParkingSpotPayload,
        isItalian: Boolean = true
    ): Intent {
        val subject = if (isItalian) {
            "Parcheggio ${payload.name}: ${payload.availabilityPercent}% libero (~${payload.estimatedFreeSpots} posti)"
        } else {
            "Parking at ${payload.name}: ${payload.availabilityPercent}% free (~${payload.estimatedFreeSpots} spots)"
        }
        val shareBody = buildShareMessage(payload, isItalian)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, shareBody)
            putExtra(EXTRA_PARKING_AREA_ID, payload.areaId)
            putExtra(EXTRA_DEEP_LINK_URI, payload.deepLinkUri)
        }
        val chooserTitle = if (isItalian) {
            "Condividi disponibilità parcheggio"
        } else {
            "Share parking availability"
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    fun shareParkingSpot(
        context: Context,
        area: MicroArea,
        estimatedFreeSpots: Int = estimateFreeSpotsForShare(area),
        cityName: String = "",
        isItalian: Boolean = true
    ): SharedParkingSpotPayload {
        val payload = buildPayload(
            area = area,
            estimatedFreeSpots = estimatedFreeSpots,
            cityName = cityName
        )
        val chooserIntent = createNativeShareIntent(payload, isItalian).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(chooserIntent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No share handler available: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch native share sheet: ${e.message}")
        }
        return payload
    }
}
