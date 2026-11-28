package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OutdoorParkingWeatherAlert
import com.example.data.model.WeatherAlertSeverity
import com.example.data.model.WeatherConditionCategory
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.RomanGold
import java.util.Locale

/**
 * Material 3 real-time Weather API alert banner highlighting rain, snow, storm, or high-wind
 * conditions impacting outdoor street parking availability, with quick filter for covered garages.
 */
@Composable
fun WeatherAlertBanner(
    alert: OutdoorParkingWeatherAlert,
    languagePreference: String = "it",
    onFilterCoveredGarages: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isItalian = languagePreference != "en"
    val isSevere = alert.severity == WeatherAlertSeverity.SEVERE
    val isSnow = alert.category == WeatherConditionCategory.SNOW_OR_ICE

    val containerColor = when {
        isSnow -> Color(0xFF12364A)
        isSevere -> Color(0xFF282040)
        alert.severity == WeatherAlertSeverity.WARNING -> Color(0xFF152C3D)
        else -> Color(0xFF1B2430)
    }
    val accentColor = when {
        isSnow -> Color(0xFF80DEEA)
        isSevere -> Color(0xFFFFB74D)
        alert.severity == WeatherAlertSeverity.WARNING -> BrandNeonCyan
        else -> RomanGold
    }
    val iconVector = when (alert.category) {
        WeatherConditionCategory.SNOW_OR_ICE -> Icons.Default.AcUnit
        WeatherConditionCategory.THUNDERSTORM -> Icons.Default.Thunderstorm
        WeatherConditionCategory.HEAVY_RAIN,
        WeatherConditionCategory.MODERATE_RAIN -> Icons.Default.WaterDrop
        WeatherConditionCategory.STRONG_WIND_OR_FOG -> Icons.Default.Air
        WeatherConditionCategory.CLEAR_OR_MILD -> Icons.Default.WbSunny
    }

    val title = if (isItalian) alert.titleIt else alert.titleEn
    val message = if (isItalian) alert.messageIt else alert.messageEn
    val metricPill = buildString {
        append("${alert.temperatureCelsius.toInt()}°C")
        if (alert.snowfallCmPerHour > 0.0) {
            append(" • ${String.format(Locale.US, "%.1f", alert.snowfallCmPerHour)} cm/h")
        } else if (alert.precipitationMmPerHour > 0.0) {
            append(" • ${String.format(Locale.US, "%.1f", alert.precipitationMmPerHour)} mm/h")
        } else if (alert.windSpeedKmh >= 40.0) {
            append(" • ${alert.windSpeedKmh.toInt()} km/h")
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weather_outdoor_alert_banner")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.2f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = title,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.testTag("weather_alert_title")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = metricPill,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            if (alert.outdoorAvailabilityDeltaPercent < 0) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0x33FF5252)
                                ) {
                                    Text(
                                        text = if (isItalian) {
                                            "All'aperto ${alert.outdoorAvailabilityDeltaPercent}%"
                                        } else {
                                            "Outdoor ${alert.outdoorAvailabilityDeltaPercent}%"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF8A80),
                                        modifier = Modifier
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                            .testTag("weather_outdoor_delta_badge")
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dismiss_weather_banner_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = if (isItalian) "Chiudi avviso meteo" else "Dismiss weather alert",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.94f),
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Open-Meteo Live",
                    fontSize = 10.sp,
                    color = Color.LightGray.copy(alpha = 0.75f)
                )

                Button(
                    onClick = onFilterCoveredGarages,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_weather_filter_garages")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isItalian) "Garage Coperti" else "Covered Garages",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
