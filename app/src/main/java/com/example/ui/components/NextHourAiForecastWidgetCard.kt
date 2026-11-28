package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NextHourAiWidgetForecast
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BlueLineZoneLightSafe
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.RomanGoldLightSafe
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Compact, interactive Main Screen AI Widget displaying the next-hour (+1h)
 * parking availability prediction derived by Gemini AI from Cloud Firestore historical trends.
 */
@Composable
fun NextHourAiForecastWidgetCard(
    forecast: NextHourAiWidgetForecast,
    isItalian: Boolean = true,
    onRefresh: () -> Unit = {},
    onSelectBestArea: (String) -> Unit = {},
    onOpenTwoHourLayer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    var isExpanded by remember { mutableStateOf(false) }

    val cardBg = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.97f)
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val availColor = when {
        forecast.predictedAvailabilityPercent >= 55 -> AvailGreen
        forecast.predictedAvailabilityPercent >= 30 -> AvailAmber
        else -> AvailRed
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (forecast.predictedAvailabilityPercent / 100f).coerceIn(0.04f, 1.0f),
        animationSpec = tween(durationMillis = 700),
        label = "aiNextHourFill"
    )

    val deltaText = when {
        forecast.deltaPercent > 0 -> "+${forecast.deltaPercent}%"
        forecast.deltaPercent < 0 -> "${forecast.deltaPercent}%"
        else -> "0%"
    }
    val deltaColor = when {
        forecast.deltaPercent >= 3 -> AvailGreen
        forecast.deltaPercent <= -3 -> AvailRed
        else -> if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(
            width = 1.2.dp,
            color = availColor.copy(alpha = 0.55f)
        ),
        shadowElevation = 8.dp,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("main_screen_ai_next_hour_widget")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            // Top Row: Sparkle Badge + Title + Refresh + Expand
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .background(availColor.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Previsione AI",
                            tint = if (isNight) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isItalian) {
                                "PREVISIONE AI • ${forecast.targetHourLabel} (+1h)"
                            } else {
                                "AI FORECAST • ${forecast.targetHourLabel} (+1h)"
                            },
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = if (isNight) BrandNeonCyan else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isItalian) {
                                "Firestore • ${forecast.areasAnalyzedCount} aree • Conf. ${forecast.confidencePercent}%"
                            } else {
                                "Firestore • ${forecast.areasAnalyzedCount} zones • ${forecast.confidencePercent}% conf."
                            },
                            fontSize = 10.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_refresh_ai_next_hour_widget")
                    ) {
                        if (forecast.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = if (isNight) BrandNeonCyan else MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (isItalian) "Aggiorna previsione AI" else "Refresh AI forecast",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_expand_ai_next_hour_widget")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Comprimi dettagli AI" else "Espandi dettagli AI",
                            tint = textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Key Metric Row: Predicted % + Delta Pill + Best Area 1-Tap Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${forecast.predictedAvailabilityPercent}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = availColor,
                        modifier = Modifier.testTag("ai_widget_predicted_percent")
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = deltaColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "$deltaText • ${forecast.trendLabel}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isItalian) {
                                "~${forecast.estimatedTotalFreeSpotsNextHour} posti liberi stimati"
                            } else {
                                "~${forecast.estimatedTotalFreeSpotsNextHour} est. free spots"
                            },
                            fontSize = 10.sp,
                            color = textSecondary
                        )
                    }
                }

                if (!forecast.bestAreaId.isNullOrBlank() && forecast.bestAreaName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AvailGreen.copy(alpha = if (isNight) 0.18f else 0.12f),
                        border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.65f)),
                        onClick = { onSelectBestArea(forecast.bestAreaId) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_ai_widget_select_best")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = "Migliore zona prevista",
                                tint = AvailGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = forecast.bestAreaName,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(96.dp)
                                )
                                Text(
                                    text = "+1h: ${forecast.bestAreaNextHourPercent}% (~${forecast.bestAreaFreeSpotsNextHour})",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AvailGreen
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = availColor,
                trackColor = textSecondary.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isItalian) forecast.aiSummaryIt else forecast.aiSummaryEn,
                fontSize = 10.5.sp,
                lineHeight = 13.5.sp,
                color = textSecondary,
                maxLines = if (isExpanded) 4 else 1,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    forecast.areaForecasts.take(4).forEach { areaPt ->
                        val ptColor = when {
                            areaPt.predictedNextHourPercent >= 55 -> AvailGreen
                            areaPt.predictedNextHourPercent >= 30 -> AvailAmber
                            else -> AvailRed
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = { onSelectBestArea(areaPt.areaId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = areaPt.areaName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${areaPt.streetName} • ~${areaPt.estimatedFreeSpotsNextHour} stalli alle ${areaPt.targetTimeLabel}",
                                        fontSize = 9.5.sp,
                                        color = textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${areaPt.predictedNextHourPercent}% (${if (areaPt.deltaPercent >= 0) "+${areaPt.deltaPercent}%" else "${areaPt.deltaPercent}%"})",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ptColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${forecast.modelUsed} • ${forecast.historicalRecordsCount} rec.",
                            fontSize = 9.5.sp,
                            color = if (isNight) RomanGold else RomanGoldLightSafe,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onOpenTwoHourLayer,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, (if (isNight) BrandNeonCyan else BlueLineZoneLightSafe).copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isNight) BrandNeonCyan else BlueLineZoneLightSafe
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_ai_widget_open_2h_layer")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isItalian) "Grafico 2h Firestore" else "2h Firestore Chart",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
