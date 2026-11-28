package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode
import java.util.Calendar

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val LocalNightModeActive = staticCompositionLocalOf { false }
val LocalThemeMode = staticCompositionLocalOf { ThemeMode.SYSTEM }

/**
 * Checks whether current local time falls into night-time driving hours (19:30 to 06:30).
 * During these hours, night-time parking contrast and street rules are prioritized.
 */
fun isNightTimeHours(calendar: Calendar = Calendar.getInstance()): Boolean {
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val totalMinutes = hour * 60 + minute
    // 19:30 is 1170 min, 06:30 is 390 min
    return totalMinutes >= 1170 || totalMinutes < 390
}

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = Color.White,
    primaryContainer = TerracottaDark,
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = RomanGold,
    onSecondary = Color.Black,
    secondaryContainer = RomanGoldDark,
    onSecondaryContainer = Color(0xFFFFECC4),
    tertiary = AvailGreenLight,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = TextMutedDark,
    outlineVariant = DarkOutlineVariant,
    error = AvailRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = TerracottaDark,
    secondary = RomanGoldLightSafe,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFECC4),
    onSecondaryContainer = Color(0xFF281800),
    tertiary = AvailGreenLightSafe,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurfaceLowest,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = TextMutedLight,
    outlineVariant = LightOutlineVariant,
    error = AvailRed,
    onError = Color.White
)

/**
 * Custom styling specifications for Google Maps to provide maximum contrast
 * and eliminate glare during night-time parking searches.
 */
object NightParkingMapTheme {
    const val NIGHT_MAP_STYLE_JSON: String = """
    [
      {
        "elementType": "geometry",
        "stylers": [{ "color": "#182030" }]
      },
      {
        "elementType": "labels.text.stroke",
        "stylers": [{ "color": "#182030" }]
      },
      {
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#8c9fb8" }]
      },
      {
        "featureType": "administrative.locality",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#d4af37" }]
      },
      {
        "featureType": "poi",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#758fa8" }]
      },
      {
        "featureType": "poi.park",
        "elementType": "geometry",
        "stylers": [{ "color": "#132724" }]
      },
      {
        "featureType": "poi.park",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#48a379" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry",
        "stylers": [{ "color": "#24334a" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#1a2536" }]
      },
      {
        "featureType": "road",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#9caec4" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry",
        "stylers": [{ "color": "#c04a26" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#1f2835" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#ffd6cc" }]
      },
      {
        "featureType": "transit",
        "elementType": "geometry",
        "stylers": [{ "color": "#2f3948" }]
      },
      {
        "featureType": "transit.station",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#00e5ff" }]
      },
      {
        "featureType": "water",
        "elementType": "geometry",
        "stylers": [{ "color": "#0a1324" }]
      },
      {
        "featureType": "water",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#3d5675" }]
      },
      {
        "featureType": "water",
        "elementType": "labels.text.stroke",
        "stylers": [{ "color": "#0a1324" }]
      }
    ]
    """

    const val DAY_MAP_STYLE_JSON: String = """
    [
      {
        "featureType": "poi.business",
        "stylers": [{ "visibility": "off" }]
      },
      {
        "featureType": "poi.park",
        "elementType": "geometry",
        "stylers": [{ "color": "#dcf2e3" }]
      },
      {
        "featureType": "landscape",
        "elementType": "geometry",
        "stylers": [{ "color": "#eef2f6" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry.fill",
        "stylers": [{ "color": "#ffffff" }]
      },
      {
        "featureType": "road",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#cfd8e3" }]
      },
      {
        "featureType": "road.arterial",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#334155" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry.fill",
        "stylers": [{ "color": "#fde68a" }]
      },
      {
        "featureType": "road.highway",
        "elementType": "geometry.stroke",
        "stylers": [{ "color": "#d97706" }]
      },
      {
        "featureType": "transit.station",
        "elementType": "labels.text.fill",
        "stylers": [{ "color": "#0369a1" }]
      },
      {
        "featureType": "water",
        "elementType": "geometry",
        "stylers": [{ "color": "#bfdbfe" }]
      }
    ]
    """

    /**
     * Brighter high-contrast geometry and label styling used when user activates Night/Dark mode
     * so roads, water, transit stops, and parking markers pop clearly without glare.
     */
    data class MapVisualPalette(
        val isNight: Boolean,
        val routeHaloColor: Color,
        val drivingRouteColor: Color,
        val cyclingRouteColor: Color,
        val transitRouteColor: Color,
        val walkingRouteColor: Color,
        val selectedAreaStrokeColor: Color,
        val ztlActiveFillColor: Color,
        val ztlActiveStrokeColor: Color,
        val ztlInactiveFillColor: Color,
        val ztlInactiveStrokeColor: Color,
        val radarRingColor: Color,
        val floatingSurfaceColor: Color,
        val floatingBorderColor: Color,
        val floatingContentColor: Color,
        val availHighStroke: Color,
        val availHighFill: Color,
        val availMediumStroke: Color,
        val availMediumFill: Color,
        val availLowStroke: Color,
        val availLowFill: Color,
        val availOuterRingHalo: Color
    )

    fun palette(isNight: Boolean): MapVisualPalette {
        return if (isNight) {
            MapVisualPalette(
                isNight = true,
                routeHaloColor = Color(0xFF0A101B),
                drivingRouteColor = Color(0xFFFF8A65),
                cyclingRouteColor = Color(0xFF00E676),
                transitRouteColor = Color(0xFF38BDF8),
                walkingRouteColor = Color(0xFFFACC15),
                selectedAreaStrokeColor = Color.White,
                ztlActiveFillColor = Color(0x45FF5252),
                ztlActiveStrokeColor = Color(0xFFFF6E6E),
                ztlInactiveFillColor = Color(0x2600E676),
                ztlInactiveStrokeColor = Color(0xFF00E676),
                radarRingColor = RomanGold.copy(alpha = 0.60f),
                floatingSurfaceColor = DarkSurfaceVariant.copy(alpha = 0.94f),
                floatingBorderColor = Color(0xFF333D4B),
                floatingContentColor = Color.White,
                availHighStroke = Color(0xFF00E676),
                availHighFill = Color(0x4000E676),
                availMediumStroke = Color(0xFFFFB300),
                availMediumFill = Color(0x40FFB300),
                availLowStroke = Color(0xFFFF5252),
                availLowFill = Color(0x42FF5252),
                availOuterRingHalo = Color(0xFF0A101B)
            )
        } else {
            MapVisualPalette(
                isNight = false,
                routeHaloColor = Color(0xFF0F172A),
                drivingRouteColor = Color(0xFF0284C7),
                cyclingRouteColor = Color(0xFF047857),
                transitRouteColor = Color(0xFF1D4ED8),
                walkingRouteColor = Color(0xFFB45309),
                selectedAreaStrokeColor = Color(0xFF0F172A),
                ztlActiveFillColor = Color(0x36DC2626),
                ztlActiveStrokeColor = Color(0xFFB91C1C),
                ztlInactiveFillColor = Color(0x24059669),
                ztlInactiveStrokeColor = Color(0xFF047857),
                radarRingColor = RomanGoldDark.copy(alpha = 0.52f),
                floatingSurfaceColor = LightSurface.copy(alpha = 0.97f),
                floatingBorderColor = Color(0xFF94A3B8),
                floatingContentColor = TextPrimaryLight,
                availHighStroke = Color(0xFF047857),
                availHighFill = Color(0x4210B981),
                availMediumStroke = Color(0xFFB45309),
                availMediumFill = Color(0x44F59E0B),
                availLowStroke = Color(0xFFB91C1C),
                availLowFill = Color(0x46EF4444),
                availOuterRingHalo = Color.White
            )
        }
    }
}

fun resolveIsDarkTheme(
    themeMode: ThemeMode,
    isSystemInDarkTheme: Boolean,
    isNightHours: Boolean = isNightTimeHours()
): Boolean {
    return when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme || isNightHours
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalNightModeActive provides darkTheme,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
