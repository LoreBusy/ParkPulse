package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages persistent user preferences across app sessions using Android SharedPreferences.
 * Controls persistent UI states such as showing/hiding the 'parking near me' overlay.
 */
object UserPreferencesManager {
    private const val PREFS_NAME = "parkpulse_user_preferences"
    private const val KEY_SHOW_PARKING_NEAR_ME_OVERLAY = "key_show_parking_near_me_overlay"
    private const val KEY_THEME_MODE = "key_theme_mode"
    private const val KEY_ZEN_CLEAN_MAP_MODE = "key_zen_clean_map_mode"
    private const val KEY_FAVORITE_ALERTS_ENABLED = "key_favorite_availability_alerts_enabled"
    private const val KEY_FAVORITE_ALERT_THRESHOLD = "key_favorite_availability_threshold"
    private const val KEY_LAST_FAVORITE_NOTIFY_PREFIX = "key_last_fav_notify_"
    private const val KEY_MONITORED_SPOT_ALERTS_ENABLED = "key_monitored_spot_alerts_enabled"
    private const val KEY_MUTED_MONITORED_AREAS = "key_muted_monitored_area_ids"
    private const val KEY_LAST_KNOWN_FREE_SPOTS_PREFIX = "key_last_free_spots_"
    private const val KEY_LAST_NOTIFIED_RELEASE_SIG_PREFIX = "key_last_release_sig_"
    private const val KEY_WIDGET_PRIMARY_FAV_ID = "key_widget_primary_fav_id"
    private const val KEY_WIDGET_HAS_FAV = "key_widget_has_fav"
    private const val KEY_WIDGET_FAV_ID = "key_widget_fav_id"
    private const val KEY_WIDGET_FAV_NAME = "key_widget_fav_name"
    private const val KEY_WIDGET_STREET_NAME = "key_widget_street_name"
    private const val KEY_WIDGET_NEARBY_SPOTS = "key_widget_nearby_spots"
    private const val KEY_WIDGET_DIRECT_SPOTS = "key_widget_direct_spots"
    private const val KEY_WIDGET_NEARBY_AREAS = "key_widget_nearby_areas"
    private const val KEY_WIDGET_AVAIL_PCT = "key_widget_avail_pct"
    private const val KEY_WIDGET_ZTL_ACTIVE = "key_widget_ztl_active"
    private const val KEY_WIDGET_ZTL_LABEL = "key_widget_ztl_label"
    private const val KEY_WIDGET_MONITORED_COUNT = "key_widget_monitored_count"
    private const val KEY_WIDGET_LAT = "key_widget_lat"
    private const val KEY_WIDGET_LNG = "key_widget_lng"
    private const val KEY_WIDGET_UPDATED_MS = "key_widget_updated_ms"
    private const val KEY_WIDGET_AI_NEXT_HOUR_PCT = "key_widget_ai_next_hour_pct"
    private const val KEY_WIDGET_AI_NEXT_HOUR_DELTA = "key_widget_ai_next_hour_delta"
    private const val KEY_WIDGET_AI_NEXT_HOUR_LABEL = "key_widget_ai_next_hour_label"
    private const val KEY_WIDGET_AI_NEXT_HOUR_SUMMARY = "key_widget_ai_next_hour_summary"
    private const val KEY_WIDGET_AI_FIRESTORE_BACKED = "key_widget_ai_firestore_backed"
    private const val KEY_ZTL_GEOJSON_MONITOR_ENABLED = "key_ztl_geojson_monitor_enabled"
    private const val KEY_ADAPTIVE_GPS_BATTERY_SAVER_ENABLED = "key_adaptive_gps_battery_saver_enabled"
    private const val KEY_SURROUNDING_DECONGESTION_ALERTS_ENABLED = "key_surrounding_decongestion_alerts_enabled"
    private const val KEY_LAST_SURROUNDING_CONGESTION_PREFIX = "key_last_surrounding_cong_"
    private const val KEY_LAST_SURROUNDING_NOTIFY_PREFIX = "key_last_surrounding_notify_"
    private const val KEY_LOW_SPOTS_ALERTS_ENABLED = "key_low_spots_alerts_enabled"
    private const val KEY_LOW_SPOTS_THRESHOLD = "key_low_spots_threshold"
    private const val KEY_WAS_BELOW_LOW_SPOTS_PREFIX = "key_was_below_low_spots_"
    private const val KEY_LAST_LOW_SPOTS_NOTIFY_PREFIX = "key_last_low_spots_notify_"
    private const val KEY_MUTED_LOW_SPOTS_AREAS = "key_muted_low_spots_area_ids"
    private const val KEY_DEFAULT_TRAVEL_MODE = "key_default_travel_mode"
    private const val KEY_LAST_USER_LAT = "key_last_user_gps_lat"
    private const val KEY_LAST_USER_LNG = "key_last_user_gps_lng"
    private const val KEY_NEARBY_REAVAILABLE_ENABLED = "key_nearby_fav_reavailable_enabled"
    private const val KEY_NEARBY_FAV_RADIUS_METERS = "key_nearby_fav_radius_meters"
    private const val KEY_WAS_FAV_UNAVAILABLE_PREFIX = "key_was_fav_unavailable_"
    private const val KEY_LAST_NEARBY_REAVAIL_NOTIFY_PREFIX = "key_last_nearby_reavail_notify_"
    private const val KEY_FCM_DEVICE_TOKEN = "key_fcm_device_token"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Returns whether the 'parking near me' overlay is enabled.
     * Defaults to true if not yet explicitly modified by the user.
     */
    fun isParkingNearMeOverlayVisible(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SHOW_PARKING_NEAR_ME_OVERLAY, true)
    }

    /**
     * Persists the user preference for showing/hiding the 'parking near me' overlay.
     */
    fun setParkingNearMeOverlayVisible(context: Context, isVisible: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SHOW_PARKING_NEAR_ME_OVERLAY, isVisible).apply()
    }

    fun isZenCleanMapMode(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ZEN_CLEAN_MAP_MODE, false)
    }

    fun setZenCleanMapMode(context: Context, isZen: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_ZEN_CLEAN_MAP_MODE, isZen).apply()
    }

    fun getThemeMode(context: Context): com.example.data.model.ThemeMode? {
        val raw = getPrefs(context).getString(KEY_THEME_MODE, null) ?: return null
        return try {
            com.example.data.model.ThemeMode.valueOf(raw)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun setThemeMode(context: Context, themeMode: com.example.data.model.ThemeMode) {
        getPrefs(context).edit().putString(KEY_THEME_MODE, themeMode.name).apply()
    }

    fun areFavoriteAvailabilityAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_FAVORITE_ALERTS_ENABLED, true)
    }

    fun setFavoriteAvailabilityAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_FAVORITE_ALERTS_ENABLED, enabled).apply()
    }

    fun getFavoriteAvailabilityThreshold(context: Context): Int {
        return getPrefs(context).getInt(KEY_FAVORITE_ALERT_THRESHOLD, 50).coerceIn(20, 90)
    }

    fun setFavoriteAvailabilityThreshold(context: Context, threshold: Int) {
        getPrefs(context).edit().putInt(KEY_FAVORITE_ALERT_THRESHOLD, threshold.coerceIn(20, 90)).apply()
    }

    fun getLastFavoriteNotifiedEpochMs(context: Context, areaId: String): Long {
        return getPrefs(context).getLong("$KEY_LAST_FAVORITE_NOTIFY_PREFIX$areaId", 0L)
    }

    fun setLastFavoriteNotifiedEpochMs(context: Context, areaId: String, timestampMs: Long) {
        getPrefs(context).edit().putLong("$KEY_LAST_FAVORITE_NOTIFY_PREFIX$areaId", timestampMs).apply()
    }

    fun areMonitoredSpotAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_MONITORED_SPOT_ALERTS_ENABLED, true)
    }

    fun setMonitoredSpotAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_MONITORED_SPOT_ALERTS_ENABLED, enabled).apply()
    }

    fun getMutedMonitoredAreaIds(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_MUTED_MONITORED_AREAS, emptySet())?.toSet() ?: emptySet()
    }

    fun setAreaMonitoredForSpotRelease(context: Context, areaId: String, monitored: Boolean): Set<String> {
        val current = getMutedMonitoredAreaIds(context).toMutableSet()
        if (monitored) {
            current.remove(areaId)
        } else {
            current.add(areaId)
        }
        getPrefs(context).edit().putStringSet(KEY_MUTED_MONITORED_AREAS, current).apply()
        return current
    }

    fun isAreaMonitoredForSpotRelease(context: Context, areaId: String): Boolean {
        if (!areMonitoredSpotAlertsEnabled(context)) return false
        return !getMutedMonitoredAreaIds(context).contains(areaId)
    }

    fun getLastKnownFreeSpots(context: Context, areaId: String): Int {
        return getPrefs(context).getInt("$KEY_LAST_KNOWN_FREE_SPOTS_PREFIX$areaId", -1)
    }

    fun setLastKnownFreeSpots(context: Context, areaId: String, freeSpotsCount: Int) {
        getPrefs(context).edit().putInt("$KEY_LAST_KNOWN_FREE_SPOTS_PREFIX$areaId", freeSpotsCount).apply()
    }

    fun getLastNotifiedReleaseSignalId(context: Context, areaId: String): String? {
        return getPrefs(context).getString("$KEY_LAST_NOTIFIED_RELEASE_SIG_PREFIX$areaId", null)
    }

    fun setLastNotifiedReleaseSignalId(context: Context, areaId: String, signalId: String) {
        getPrefs(context).edit().putString("$KEY_LAST_NOTIFIED_RELEASE_SIG_PREFIX$areaId", signalId).apply()
    }

    fun getPrimaryWidgetFavoriteId(context: Context): String? {
        val raw = getPrefs(context).getString(KEY_WIDGET_PRIMARY_FAV_ID, null)
        return raw?.takeIf { it.isNotBlank() }
    }

    fun setPrimaryWidgetFavoriteId(context: Context, areaId: String?) {
        getPrefs(context).edit().putString(KEY_WIDGET_PRIMARY_FAV_ID, areaId).apply()
    }

    fun saveWidgetSnapshot(
        context: Context,
        snapshot: com.example.data.model.FavoriteParkingWidgetSnapshot
    ) {
        getPrefs(context).edit()
            .putBoolean(KEY_WIDGET_HAS_FAV, snapshot.hasFavorite)
            .putString(KEY_WIDGET_FAV_ID, snapshot.favoriteAreaId)
            .putString(KEY_WIDGET_FAV_NAME, snapshot.favoriteName)
            .putString(KEY_WIDGET_STREET_NAME, snapshot.streetName)
            .putInt(KEY_WIDGET_NEARBY_SPOTS, snapshot.nearbySpotsCount)
            .putInt(KEY_WIDGET_DIRECT_SPOTS, snapshot.favoriteDirectSpotsCount)
            .putInt(KEY_WIDGET_NEARBY_AREAS, snapshot.nearbyAreasCount)
            .putInt(KEY_WIDGET_AVAIL_PCT, snapshot.availabilityPercent)
            .putBoolean(KEY_WIDGET_ZTL_ACTIVE, snapshot.isZtlActive)
            .putString(KEY_WIDGET_ZTL_LABEL, snapshot.ztlLabel)
            .putInt(KEY_WIDGET_MONITORED_COUNT, snapshot.monitoredFavoritesCount)
            .putLong(KEY_WIDGET_LAT, java.lang.Double.doubleToRawLongBits(snapshot.latitude))
            .putLong(KEY_WIDGET_LNG, java.lang.Double.doubleToRawLongBits(snapshot.longitude))
            .putLong(KEY_WIDGET_UPDATED_MS, snapshot.lastUpdatedEpochMs)
            .putInt(KEY_WIDGET_AI_NEXT_HOUR_PCT, snapshot.aiNextHourAvailabilityPercent ?: -1)
            .putInt(KEY_WIDGET_AI_NEXT_HOUR_DELTA, snapshot.aiNextHourDeltaPercent)
            .putString(KEY_WIDGET_AI_NEXT_HOUR_LABEL, snapshot.aiNextHourLabel)
            .putString(KEY_WIDGET_AI_NEXT_HOUR_SUMMARY, snapshot.aiNextHourSummary)
            .putBoolean(KEY_WIDGET_AI_FIRESTORE_BACKED, snapshot.isAiFirestoreBacked)
            .apply()
    }

    fun loadWidgetSnapshot(context: Context): com.example.data.model.FavoriteParkingWidgetSnapshot {
        val p = getPrefs(context)
        val rawAiPct = p.getInt(KEY_WIDGET_AI_NEXT_HOUR_PCT, -1)
        return com.example.data.model.FavoriteParkingWidgetSnapshot(
            hasFavorite = p.getBoolean(KEY_WIDGET_HAS_FAV, false),
            favoriteAreaId = p.getString(KEY_WIDGET_FAV_ID, "") ?: "",
            favoriteName = p.getString(KEY_WIDGET_FAV_NAME, "Nessun preferito salvato") ?: "Nessun preferito salvato",
            streetName = p.getString(KEY_WIDGET_STREET_NAME, "Salva un parcheggio nell'app") ?: "Salva un parcheggio nell'app",
            nearbySpotsCount = p.getInt(KEY_WIDGET_NEARBY_SPOTS, 0),
            favoriteDirectSpotsCount = p.getInt(KEY_WIDGET_DIRECT_SPOTS, 0),
            nearbyAreasCount = p.getInt(KEY_WIDGET_NEARBY_AREAS, 0),
            availabilityPercent = p.getInt(KEY_WIDGET_AVAIL_PCT, 0),
            isZtlActive = p.getBoolean(KEY_WIDGET_ZTL_ACTIVE, false),
            ztlLabel = p.getString(KEY_WIDGET_ZTL_LABEL, "Fuori ZTL") ?: "Fuori ZTL",
            monitoredFavoritesCount = p.getInt(KEY_WIDGET_MONITORED_COUNT, 0),
            latitude = java.lang.Double.longBitsToDouble(p.getLong(KEY_WIDGET_LAT, 0L)),
            longitude = java.lang.Double.longBitsToDouble(p.getLong(KEY_WIDGET_LNG, 0L)),
            lastUpdatedEpochMs = p.getLong(KEY_WIDGET_UPDATED_MS, System.currentTimeMillis()),
            aiNextHourAvailabilityPercent = rawAiPct.takeIf { it >= 0 },
            aiNextHourDeltaPercent = p.getInt(KEY_WIDGET_AI_NEXT_HOUR_DELTA, 0),
            aiNextHourLabel = p.getString(KEY_WIDGET_AI_NEXT_HOUR_LABEL, "") ?: "",
            aiNextHourSummary = p.getString(KEY_WIDGET_AI_NEXT_HOUR_SUMMARY, "") ?: "",
            isAiFirestoreBacked = p.getBoolean(KEY_WIDGET_AI_FIRESTORE_BACKED, false)
        )
    }

    fun isZtlGeoJsonMonitorEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ZTL_GEOJSON_MONITOR_ENABLED, true)
    }

    fun setZtlGeoJsonMonitorEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_ZTL_GEOJSON_MONITOR_ENABLED, enabled).apply()
    }

    fun isAdaptiveGpsBatterySaverEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ADAPTIVE_GPS_BATTERY_SAVER_ENABLED, true)
    }

    fun setAdaptiveGpsBatterySaverEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_ADAPTIVE_GPS_BATTERY_SAVER_ENABLED, enabled).apply()
    }

    fun areSurroundingDecongestionAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SURROUNDING_DECONGESTION_ALERTS_ENABLED, true)
    }

    fun setSurroundingDecongestionAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SURROUNDING_DECONGESTION_ALERTS_ENABLED, enabled).apply()
    }

    fun getLastSurroundingCongestion(context: Context, areaId: String): Int {
        return getPrefs(context).getInt("$KEY_LAST_SURROUNDING_CONGESTION_PREFIX$areaId", -1)
    }

    fun setLastSurroundingCongestion(context: Context, areaId: String, congestionPercent: Int) {
        getPrefs(context).edit().putInt("$KEY_LAST_SURROUNDING_CONGESTION_PREFIX$areaId", congestionPercent.coerceIn(0, 100)).apply()
    }

    fun getLastSurroundingNotifiedEpochMs(context: Context, areaId: String): Long {
        return getPrefs(context).getLong("$KEY_LAST_SURROUNDING_NOTIFY_PREFIX$areaId", 0L)
    }

    fun setLastSurroundingNotifiedEpochMs(context: Context, areaId: String, timestampMs: Long) {
        getPrefs(context).edit().putLong("$KEY_LAST_SURROUNDING_NOTIFY_PREFIX$areaId", timestampMs).apply()
    }

    fun areLowSpotsAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_LOW_SPOTS_ALERTS_ENABLED, true)
    }

    fun setLowSpotsAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_LOW_SPOTS_ALERTS_ENABLED, enabled).apply()
    }

    fun getLowSpotsThreshold(context: Context): Int {
        return getPrefs(context).getInt(KEY_LOW_SPOTS_THRESHOLD, 5).coerceIn(1, 15)
    }

    fun setLowSpotsThreshold(context: Context, threshold: Int) {
        getPrefs(context).edit().putInt(KEY_LOW_SPOTS_THRESHOLD, threshold.coerceIn(1, 15)).apply()
    }

    fun getMutedLowSpotsAreaIds(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_MUTED_LOW_SPOTS_AREAS, emptySet())?.toSet() ?: emptySet()
    }

    fun setAreaLowSpotsMonitored(context: Context, areaId: String, monitored: Boolean): Set<String> {
        val current = getMutedLowSpotsAreaIds(context).toMutableSet()
        if (monitored) current.remove(areaId) else current.add(areaId)
        getPrefs(context).edit().putStringSet(KEY_MUTED_LOW_SPOTS_AREAS, current).apply()
        return current
    }

    fun getWasBelowLowSpotsThreshold(context: Context, areaId: String): Boolean {
        return getPrefs(context).getBoolean("$KEY_WAS_BELOW_LOW_SPOTS_PREFIX$areaId", false)
    }

    fun setWasBelowLowSpotsThreshold(context: Context, areaId: String, wasBelow: Boolean) {
        getPrefs(context).edit().putBoolean("$KEY_WAS_BELOW_LOW_SPOTS_PREFIX$areaId", wasBelow).apply()
    }

    fun getLastLowSpotsNotifiedEpochMs(context: Context, areaId: String): Long {
        return getPrefs(context).getLong("$KEY_LAST_LOW_SPOTS_NOTIFY_PREFIX$areaId", 0L)
    }

    fun setLastLowSpotsNotifiedEpochMs(context: Context, areaId: String, timestampMs: Long) {
        getPrefs(context).edit().putLong("$KEY_LAST_LOW_SPOTS_NOTIFY_PREFIX$areaId", timestampMs).apply()
    }

    fun getPreferredTravelMode(context: Context): com.example.data.model.NavigationTravelMode {
        val raw = getPrefs(context).getString(KEY_DEFAULT_TRAVEL_MODE, null)
            ?: return com.example.data.model.NavigationTravelMode.DRIVE
        return try {
            com.example.data.model.NavigationTravelMode.valueOf(raw)
        } catch (_: IllegalArgumentException) {
            com.example.data.model.NavigationTravelMode.DRIVE
        }
    }

    fun setPreferredTravelMode(context: Context, mode: com.example.data.model.NavigationTravelMode) {
        getPrefs(context).edit().putString(KEY_DEFAULT_TRAVEL_MODE, mode.name).apply()
    }

    fun setLastKnownUserLocation(context: Context, latitude: Double, longitude: Double) {
        getPrefs(context).edit()
            .putString(KEY_LAST_USER_LAT, latitude.toString())
            .putString(KEY_LAST_USER_LNG, longitude.toString())
            .apply()
    }

    fun getLastKnownUserLocation(context: Context): Pair<Double, Double>? {
        val latStr = getPrefs(context).getString(KEY_LAST_USER_LAT, null) ?: return null
        val lngStr = getPrefs(context).getString(KEY_LAST_USER_LNG, null) ?: return null
        val lat = latStr.toDoubleOrNull() ?: return null
        val lng = lngStr.toDoubleOrNull() ?: return null
        return Pair(lat, lng)
    }

    fun areNearbyFavoriteReavailableAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_NEARBY_REAVAILABLE_ENABLED, true)
    }

    fun setNearbyFavoriteReavailableAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_NEARBY_REAVAILABLE_ENABLED, enabled).apply()
    }

    fun getNearbyFavoriteRadiusMeters(context: Context): Int {
        return getPrefs(context).getInt(KEY_NEARBY_FAV_RADIUS_METERS, 1500).coerceIn(300, 5000)
    }

    fun setNearbyFavoriteRadiusMeters(context: Context, meters: Int) {
        getPrefs(context).edit().putInt(KEY_NEARBY_FAV_RADIUS_METERS, meters.coerceIn(300, 5000)).apply()
    }

    fun getWasFavoriteUnavailable(context: Context, areaId: String): Boolean {
        return getPrefs(context).getBoolean("$KEY_WAS_FAV_UNAVAILABLE_PREFIX$areaId", false)
    }

    fun setWasFavoriteUnavailable(context: Context, areaId: String, wasUnavailable: Boolean) {
        getPrefs(context).edit().putBoolean("$KEY_WAS_FAV_UNAVAILABLE_PREFIX$areaId", wasUnavailable).apply()
    }

    fun getLastNearbyReavailableNotifiedMs(context: Context, areaId: String): Long {
        return getPrefs(context).getLong("$KEY_LAST_NEARBY_REAVAIL_NOTIFY_PREFIX$areaId", 0L)
    }

    fun setLastNearbyReavailableNotifiedMs(context: Context, areaId: String, timestampMs: Long) {
        getPrefs(context).edit().putLong("$KEY_LAST_NEARBY_REAVAIL_NOTIFY_PREFIX$areaId", timestampMs).apply()
    }

    fun getFcmDeviceToken(context: Context): String? {
        return getPrefs(context).getString(KEY_FCM_DEVICE_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    fun saveFcmDeviceToken(context: Context, token: String) {
        if (token.isNotBlank()) {
            getPrefs(context).edit().putString(KEY_FCM_DEVICE_TOKEN, token.trim()).apply()
        }
    }
}
