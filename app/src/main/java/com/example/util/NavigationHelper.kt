package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri

import com.example.data.model.NavigationTravelMode
import com.google.android.gms.maps.model.LatLng

object NavigationHelper {

    /**
     * Creates an Intent explicitly targeting Google Maps with navigation mode or coordinate query.
     */
    fun createGoogleMapsIntent(
        latitude: Double,
        longitude: Double,
        destinationName: String = ""
    ): Intent {
        val navUri = "google.navigation:q=$latitude,$longitude".toUri()
        return Intent(Intent.ACTION_VIEW, navUri).apply {
            setPackage("com.google.android.apps.maps")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Creates an Intent tailored to the requested travel mode (Auto, Treno, Bus, Bici, Piedi).
     */
    fun createGoogleMapsWithModeIntent(
        latitude: Double,
        longitude: Double,
        destinationName: String = "",
        travelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
        origin: LatLng? = null
    ): Intent {
        return when (travelMode) {
            NavigationTravelMode.DRIVE,
            NavigationTravelMode.BIKE,
            NavigationTravelMode.WALK -> {
                val modeChar = travelMode.googleNavModeFlag ?: "d"
                val uri = "google.navigation:q=$latitude,$longitude&mode=$modeChar".toUri()
                Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.google.android.apps.maps")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            NavigationTravelMode.TRAIN,
            NavigationTravelMode.BUS -> {
                val originParam = origin?.let { "&origin=${it.latitude},${it.longitude}" } ?: ""
                val url = "https://www.google.com/maps/dir/?api=1$originParam&destination=$latitude,$longitude&travelmode=transit"
                Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
        }
    }

    /**
     * Launches Google Maps navigation configured for [travelMode], falling back gracefully to web or external maps.
     */
    fun launchGoogleMapsWithMode(
        context: Context,
        latitude: Double,
        longitude: Double,
        destinationName: String = "",
        travelMode: NavigationTravelMode = NavigationTravelMode.DRIVE,
        origin: LatLng? = null
    ) {
        try {
            val intent = createGoogleMapsWithModeIntent(latitude, longitude, destinationName, travelMode, origin)
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val originParam = origin?.let { "&origin=${it.latitude},${it.longitude}" } ?: ""
                val webMode = travelMode.googleMapsTravelMode
                val webUrl = "https://www.google.com/maps/dir/?api=1$originParam&destination=$latitude,$longitude&travelmode=$webMode"
                val webIntent = Intent(Intent.ACTION_VIEW, webUrl.toUri()).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            } catch (_: Exception) {
                openInExternalMaps(context, latitude, longitude, destinationName)
            }
        }
    }

    /**
     * Launches Google Maps app with the coordinates of the parking area, with automatic fallback.
     */
    fun launchGoogleMaps(
        context: Context,
        latitude: Double,
        longitude: Double,
        destinationName: String = ""
    ) {
        try {
            val intent = createGoogleMapsIntent(latitude, longitude, destinationName)
            context.startActivity(intent)
        } catch (e: Exception) {
            // If Google Maps package is not installed or fails, fallback to general maps intent
            openInExternalMaps(context, latitude, longitude, destinationName)
        }
    }

    /**
     * Creates an Intent to open external navigation apps (Google Maps, Waze, etc.)
     */
    fun createExternalMapsIntent(
        latitude: Double,
        longitude: Double,
        destinationName: String
    ): Intent {
        val encodedLabel = Uri.encode(destinationName)
        val geoUri = "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)".toUri()
        return Intent(Intent.ACTION_VIEW, geoUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Opens external navigation apps (Google Maps, Waze, etc.) to guide the driver to the specified coordinates.
     */
    fun openInExternalMaps(
        context: Context,
        latitude: Double,
        longitude: Double,
        destinationName: String
    ) {
        try {
            val intent = createExternalMapsIntent(latitude, longitude, destinationName)
            val chooser = Intent.createChooser(intent, "Scegli navigatore per $destinationName")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            // Fallback to web Google Maps
            try {
                val webUrl = "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"
                val webIntent = Intent(Intent.ACTION_VIEW, webUrl.toUri())
                webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(webIntent)
            } catch (err: Exception) {
                Toast.makeText(context, "Nessuna applicazione di mappe trovata", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Opens specifically in Waze if installed, otherwise opens standard map or web Waze.
     */
    fun openInWaze(
        context: Context,
        latitude: Double,
        longitude: Double,
        destinationName: String = "Destinazione"
    ) {
        try {
            val wazeUri = "https://waze.com/ul?ll=$latitude,$longitude&navigate=yes".toUri()
            val intent = Intent(Intent.ACTION_VIEW, wazeUri)
            intent.setPackage("com.waze")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val webWaze = "https://waze.com/ul?ll=$latitude,$longitude&navigate=yes".toUri()
                val webIntent = Intent(Intent.ACTION_VIEW, webWaze).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            } catch (_: Exception) {
                openInExternalMaps(context, latitude, longitude, destinationName)
            }
        }
    }

    /**
     * Launches Radarbot app if installed for companion radar detection, or falls back gracefully.
     */
    fun openInRadarbot(context: Context): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.vialsoft.radarbot_free")
                ?: context.packageManager.getLaunchIntentForPackage("com.vialsoft.radarbot")
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
