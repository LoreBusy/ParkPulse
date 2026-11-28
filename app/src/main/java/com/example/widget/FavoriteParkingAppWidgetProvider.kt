package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesManager
import com.example.data.model.FavoriteParkingWidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Android Home Screen AppWidgetProvider showing real-time available parking spots
 * near the user's favorite parking area, ZTL status, and one-tap refresh / launch.
 */
class FavoriteParkingAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = UserPreferencesManager.loadWidgetSnapshot(context)
        for (appWidgetId in appWidgetIds) {
            val views = buildRemoteViews(context, snapshot)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        // Also trigger an asynchronous refresh from Room + Firestore when widgets update
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                FavoriteParkingWidgetUpdater.refreshFromDatabaseAndFirestore(context)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                FavoriteParkingWidgetUpdater.refreshFromDatabaseAndFirestore(context)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    FavoriteParkingWidgetUpdater.refreshFromDatabaseAndFirestore(context)
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_FAVORITE_WIDGET"

        fun updateAllWidgets(context: Context, snapshot: FavoriteParkingWidgetSnapshot) {
            try {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val componentName = ComponentName(context, FavoriteParkingAppWidgetProvider::class.java)
                val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
                if (widgetIds.isNotEmpty()) {
                    val views = buildRemoteViews(context, snapshot)
                    for (widgetId in widgetIds) {
                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                }
            } catch (_: Exception) {
                // AppWidgetManager may not be active in certain headless contexts
            }
        }

        fun buildRemoteViews(
            context: Context,
            snapshot: FavoriteParkingWidgetSnapshot
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_favorite_parking)

            if (snapshot.hasFavorite) {
                views.setTextViewText(R.id.widget_label, "POSTI VICINI AL PREFERITO")
                views.setTextViewText(R.id.widget_favorite_name, snapshot.favoriteName)
                views.setTextViewText(R.id.widget_nearby_spots_count, snapshot.nearbySpotsCount.toString())
                views.setTextViewText(
                    R.id.widget_spots_subtitle,
                    if (snapshot.nearbySpotsCount == 1) "posto disponibile nelle vicinanze"
                    else "posti disponibili nelle vicinanze"
                )
                views.setTextViewText(
                    R.id.widget_direct_spots_detail,
                    "${snapshot.favoriteDirectSpotsCount} nel preferito • ${snapshot.nearbyAreasCount} aree entro 600m"
                )
                views.setTextViewText(R.id.widget_favorite_street, snapshot.streetName)
                views.setTextViewText(R.id.widget_availability_badge, "${snapshot.availabilityPercent}%")

                val countColor = when {
                    snapshot.nearbySpotsCount >= 8 -> Color.parseColor("#4CAF50")
                    snapshot.nearbySpotsCount >= 3 -> Color.parseColor("#FFB300")
                    else -> Color.parseColor("#FF5252")
                }
                views.setTextColor(R.id.widget_nearby_spots_count, countColor)

                val badgeBg = when {
                    snapshot.availabilityPercent >= 50 -> R.drawable.widget_pill_green
                    snapshot.availabilityPercent >= 25 -> R.drawable.widget_pill_cyan
                    else -> R.drawable.widget_pill_red
                }
                views.setInt(R.id.widget_availability_badge, "setBackgroundResource", badgeBg)

                views.setTextViewText(R.id.widget_ztl_badge, snapshot.ztlLabel)
                views.setInt(
                    R.id.widget_ztl_badge,
                    "setBackgroundResource",
                    if (snapshot.isZtlActive) R.drawable.widget_pill_red else R.drawable.widget_pill_green
                )
                views.setTextColor(
                    R.id.widget_ztl_badge,
                    Color.parseColor(if (snapshot.isZtlActive) "#FF8A80" else "#81C784")
                )
            } else {
                views.setTextViewText(R.id.widget_label, "PARKPULSE WIDGET LIVE")
                views.setTextViewText(R.id.widget_favorite_name, "Nessun preferito salvato")
                views.setTextViewText(R.id.widget_nearby_spots_count, "--")
                views.setTextColor(R.id.widget_nearby_spots_count, Color.parseColor("#00E5FF"))
                views.setTextViewText(R.id.widget_spots_subtitle, "Salva un parcheggio preferito")
                views.setTextViewText(
                    R.id.widget_direct_spots_detail,
                    "Tocca per aprire Salvati e aggiungere un'area"
                )
                views.setTextViewText(R.id.widget_favorite_street, "Monitoraggio posti in tempo reale")
                views.setTextViewText(R.id.widget_availability_badge, "LIVE")
                views.setTextViewText(R.id.widget_ztl_badge, "Pronto")
            }

            val aiPct = snapshot.aiNextHourAvailabilityPercent
            if (aiPct != null) {
                val deltaText = when {
                    snapshot.aiNextHourDeltaPercent > 0 -> "+${snapshot.aiNextHourDeltaPercent}%"
                    snapshot.aiNextHourDeltaPercent < 0 -> "${snapshot.aiNextHourDeltaPercent}%"
                    else -> "stabile"
                }
                val timeTag = snapshot.aiNextHourLabel.ifBlank { "+1h" }
                views.setTextViewText(R.id.widget_ai_next_hour_badge, "🤖 AI $timeTag: $aiPct% ($deltaText)")
                val aiColor = when {
                    aiPct >= 55 -> Color.parseColor("#81C784")
                    aiPct >= 30 -> Color.parseColor("#00E5FF")
                    else -> Color.parseColor("#FF8A80")
                }
                views.setTextColor(R.id.widget_ai_next_hour_badge, aiColor)
                val summaryText = snapshot.aiNextHourSummary.ifBlank {
                    "Previsione da serie storiche Firestore"
                }
                views.setTextViewText(R.id.widget_ai_next_hour_summary, summaryText)
            } else {
                views.setTextViewText(R.id.widget_ai_next_hour_badge, "🤖 AI +1h")
                views.setTextColor(R.id.widget_ai_next_hour_badge, Color.parseColor("#00E5FF"))
                views.setTextViewText(
                    R.id.widget_ai_next_hour_summary,
                    "Analisi storica Firestore prossima ora"
                )
            }

            views.setTextViewText(
                R.id.widget_last_updated,
                "Agg. ${FavoriteParkingWidgetUpdater.formatUpdatedTime(snapshot.lastUpdatedEpochMs)}"
            )

            // Tap anywhere on widget card -> open MainActivity focused on Favorite or Saved tab
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (snapshot.hasFavorite && snapshot.favoriteAreaId.isNotBlank()) {
                    putExtra("EXTRA_NAV_VIEW", "MAP")
                    putExtra("EXTRA_MICROAREA_ID", snapshot.favoriteAreaId)
                } else {
                    putExtra("EXTRA_NAV_VIEW", "SAVED")
                }
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                42001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)

            // Tap Refresh Button -> broadcast ACTION_REFRESH_WIDGET
            val refreshIntent = Intent(context, FavoriteParkingAppWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                42002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

            return views
        }
    }
}
