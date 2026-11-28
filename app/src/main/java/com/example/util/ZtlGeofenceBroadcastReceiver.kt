package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.UserPreferencesManager
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.maps.model.LatLng

/**
 * BroadcastReceiver for Google Play Services GeofencingClient transitions and direct location
 * checks against active GeoJSON ZTL boundaries.
 */
class ZtlGeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!UserPreferencesManager.isZtlGeoJsonMonitorEnabled(context)) return

        if (intent.action == ACTION_CHECK_GEOJSON_ZTL_AT_LOCATION) {
            val lat = intent.getDoubleExtra(EXTRA_LAT, Double.NaN)
            val lng = intent.getDoubleExtra(EXTRA_LNG, Double.NaN)
            if (!lat.isNaN() && !lng.isNaN()) {
                ZtlLiveMonitorService.evaluateZtlBreach(
                    userLocation = LatLng(lat, lng),
                    vehiclePermit = ZtlGpsLocationMonitorService.currentVehiclePermit,
                    isPermitActive = ZtlGpsLocationMonitorService.currentPermitActive,
                    context = context.applicationContext,
                    emissionClass = ZtlGpsLocationMonitorService.currentEmissionClass,
                    fuelType = ZtlGpsLocationMonitorService.currentFuelType
                )
            }
            return
        }

        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) {
            Log.w(TAG, "Geofencing error code=${geofencingEvent.errorCode}")
            return
        }

        val transition = geofencingEvent.geofenceTransition
        if (transition == Geofence.GEOFENCE_TRANSITION_ENTER ||
            transition == Geofence.GEOFENCE_TRANSITION_DWELL
        ) {
            val trigLoc = geofencingEvent.triggeringLocation
            val candidatePoints = mutableListOf<LatLng>()
            if (trigLoc != null) {
                candidatePoints.add(LatLng(trigLoc.latitude, trigLoc.longitude))
            } else {
                // Fall back to GeoJSON feature centroids matching triggering geofence requestIds
                val reqIds = geofencingEvent.triggeringGeofences?.map { it.requestId }.orEmpty()
                val allFeatures = RomanZtlGeoJsonOverlayHelper.getAllOverlayFeatures()
                reqIds.forEach { reqId ->
                    val rawFeatureId = reqId.removePrefix(GEOFENCE_ID_PREFIX)
                    allFeatures.firstOrNull { it.id == rawFeatureId || it.canonicalZoneId == rawFeatureId }?.let { feat ->
                        candidatePoints.add(feat.centroid())
                    }
                }
            }

            candidatePoints.firstOrNull()?.let { point ->
                Log.i(TAG, "GeoJSON ZTL Geofence transition=$transition at ${point.latitude}, ${point.longitude}")
                ZtlLiveMonitorService.evaluateZtlBreach(
                    userLocation = point,
                    vehiclePermit = ZtlGpsLocationMonitorService.currentVehiclePermit,
                    isPermitActive = ZtlGpsLocationMonitorService.currentPermitActive,
                    context = context.applicationContext,
                    emissionClass = ZtlGpsLocationMonitorService.currentEmissionClass,
                    fuelType = ZtlGpsLocationMonitorService.currentFuelType
                )
            }
        }
    }

    companion object {
        private const val TAG = "ZtlGeofenceReceiver"
        const val ACTION_GEOFENCE_EVENT = "com.example.action.ZTL_GEOJSON_GEOFENCE_EVENT"
        const val ACTION_CHECK_GEOJSON_ZTL_AT_LOCATION = "com.example.action.CHECK_GEOJSON_ZTL_AT_LOCATION"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
        const val GEOFENCE_ID_PREFIX = "ztl_geojson_"
    }
}
