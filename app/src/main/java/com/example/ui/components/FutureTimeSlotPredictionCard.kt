package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.AreaHistoricalAvailability
import com.example.data.model.FutureSlotPredictionEstimator
import com.example.data.model.MicroArea
import com.example.data.model.OutdoorParkingWeatherAlert
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.RomanGold
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive predictive view backed by Cloud Firestore historical parking trends
 * (/parking_historical_trends), letting users inspect parking spot probability
 * in any chosen future time window and choose low-congestion eco options.
 */
@Composable
fun FutureTimeSlotPredictionCard(
    area: MicroArea,
    historicalData: AreaHistoricalAvailability,
    weatherAlert: OutdoorParkingWeatherAlert? = null,
    onSelectLowCongestionEco: ((MicroArea) -> Unit)? = null,
    onOpenTwoHourMapLayer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentHour = historicalData.currentHour.coerceIn(0, 23)
    var selectedHour by remember(area.id) {
        mutableIntStateOf((currentHour + 1) % 24)
    }
    var isWeekendMode by remember(area.id) { mutableStateOf(false) }

    val prediction = remember(area, historicalData, selectedHour, isWeekendMode, weatherAlert) {
        FutureSlotPredictionEstimator.estimate(
            area = area,
            historical = historicalData,
            targetHour = selectedHour,
            isWeekend = isWeekendMode,
            weatherAlert = weatherAlert
        )
    }

    val statusColor = when {
        prediction.probabilityPercent >= 65 -> AvailGreen
        prediction.probabilityPercent >= 45 -> AvailAmber
        else -> AvailRed
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF121A26)),
        border = BorderStroke(1.2.dp, BrandNeonCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("future_time_slot_prediction_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        color = BrandNeonCyan.copy(alpha = 0.18f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Previsione Fascia Oraria Futura",
                                tint = BrandNeonCyan,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "PREVISIONE FASCIA ORARIA FUTURA",
                            color = BrandNeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = area.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1A283A),
                    border = BorderStroke(0.8.dp, BrandNeonCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Firestore Storico",
                            tint = BrandNeonCyan,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${prediction.sampleWeeksAnalyzed} sett. Firestore",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick future time-slot presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickPresets = listOf(
                    Triple("Tra 1h (${String.format(Locale.ITALY, "%02d:00", (currentHour + 1) % 24)})", (currentHour + 1) % 24, false) to "future_chip_plus1h",
                    Triple("+2h (${String.format(Locale.ITALY, "%02d:00", (currentHour + 2) % 24)})", (currentHour + 2) % 24, false) to "future_chip_plus2h",
                    Triple("Mattina 09:00", 9, false) to "future_chip_morning",
                    Triple("Sera 20:00", 20, false) to "future_chip_evening",
                    Triple("Weekend 11:00", 11, true) to "future_chip_weekend"
                )
                quickPresets.forEach { (preset, tag) ->
                    val (label, hour, weekend) = preset
                    val selected = selectedHour == hour && isWeekendMode == weekend
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedHour = hour
                            isWeekendMode = weekend
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandNeonCyan.copy(alpha = 0.24f),
                            selectedLabelColor = BrandNeonCyan
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag(tag)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Slider + Day Type Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fascia selezionata: ${prediction.timeWindowLabel}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("future_selected_window_label")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = !isWeekendMode,
                        onClick = { isWeekendMode = false },
                        label = { Text("Feriale", fontSize = 10.sp) },
                        modifier = Modifier.testTag("future_day_weekday")
                    )
                    FilterChip(
                        selected = isWeekendMode,
                        onClick = { isWeekendMode = true },
                        label = { Text("Weekend", fontSize = 10.sp) },
                        modifier = Modifier.testTag("future_day_weekend")
                    )
                }
            }

            Slider(
                value = selectedHour.toFloat(),
                onValueChange = { selectedHour = it.roundToInt().coerceIn(0, 23) },
                valueRange = 0f..23f,
                steps = 22,
                colors = SliderDefaults.colors(
                    thumbColor = BrandNeonCyan,
                    activeTrackColor = BrandNeonCyan,
                    inactiveTrackColor = Color(0xFF283548)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("future_hour_slider")
            )

            // Result Gauge Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF192334),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${prediction.probabilityPercent}%",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = statusColor,
                                modifier = Modifier.testTag("future_slot_probability_value")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "prob. posto",
                                fontSize = 11.sp,
                                color = Color.LightGray,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = prediction.congestionLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            val deltaPrefix = if (prediction.deltaVsCurrentPercent >= 0) "+" else ""
                            Text(
                                text = "${deltaPrefix}${prediction.deltaVsCurrentPercent}% vs ora attuale • ~${prediction.estimatedSearchMinutes} min",
                                fontSize = 10.sp,
                                color = Color.LightGray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { prediction.probabilityPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = statusColor,
                        trackColor = Color(0xFF273346)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = prediction.recommendationText,
                        fontSize = 11.sp,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 15.sp
                    )

                    val twoHourForecast = remember(area, historicalData, weatherAlert) {
                        com.example.util.TwoHourOccupancyForecastEngine.computeAreaForecast(
                            area = area,
                            historical = historicalData,
                            weatherAlert = weatherAlert
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF101927),
                        border = BorderStroke(0.8.dp, BrandNeonCyan.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("two_hour_inline_preview_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(30, 60, 120).forEach { offsetMin ->
                                val pt = twoHourForecast.pointAtOffset(offsetMin)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${pt.relativeLabel} (${pt.targetTimeLabel})",
                                        fontSize = 9.sp,
                                        color = Color.LightGray
                                    )
                                    Text(
                                        text = "${pt.predictedOccupancyPercent}% occ.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(pt.tier.accentArgb)
                                    )
                                }
                            }
                            if (onOpenTwoHourMapLayer != null) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = onOpenTwoHourMapLayer,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BrandNeonCyan),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("btn_open_2h_map_layer")
                                ) {
                                    Text(
                                        text = "Mappa +2h",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandNeonCyan
                                    )
                                }
                            }
                        }
                    }

                    if (onSelectLowCongestionEco != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onSelectLowCongestionEco(area) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (prediction.isLowCongestionEcoEligible) Color(0xFF134436) else Color(0xFF1F2D42)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (prediction.isLowCongestionEcoEligible) AvailGreen else RomanGold.copy(alpha = 0.6f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_future_slot_eco_navigate")
                        ) {
                            Icon(
                                imageVector = if (prediction.isLowCongestionEcoEligible) Icons.Default.Eco else Icons.Default.Navigation,
                                contentDescription = null,
                                tint = if (prediction.isLowCongestionEcoEligible) AvailGreen else RomanGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (prediction.isLowCongestionEcoEligible) {
                                    "Scegli Fascia Fluida & Naviga (+25 Punti Eco)"
                                } else {
                                    "Avvia Navigazione verso ${area.name}"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
