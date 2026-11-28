package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MicroArea
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.AreaTwoHourOccupancyForecast
import com.example.util.OccupancyForecastTier
import kotlin.math.roundToInt

/**
 * Interactive Google Maps Overlay for the Next 2 Hours Predicted Parking Occupancy Layer,
 * backed by Cloud Firestore (/parking_historical_trends) + live telemetry calibration.
 */
@Composable
fun TwoHourOccupancyForecastOverlay(
    forecasts: List<AreaTwoHourOccupancyForecast>,
    focusedAreaId: String?,
    horizonMinutes: Int,
    onHorizonChange: (Int) -> Unit,
    onSelectFocusedArea: (MicroArea) -> Unit,
    onPlanArrivalAndNavigate: (MicroArea, Int) -> Unit,
    onDismiss: () -> Unit,
    isItalian: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (forecasts.isEmpty()) return

    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) Color(0xFF0E1624).copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    val panelInnerBg = if (isNight) Color(0xFF152033) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val titleColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isNight) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant

    val activeForecast = remember(forecasts, focusedAreaId) {
        forecasts.find { it.area.id == focusedAreaId }
            ?: forecasts.minByOrNull { it.bestArrivalPoint.predictedOccupancyPercent }
            ?: forecasts.first()
    }
    val selectedPoint = remember(activeForecast, horizonMinutes) {
        activeForecast.pointAtOffset(horizonMinutes)
    }
    val tierColor = Color(selectedPoint.tier.accentArgb)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.3.dp, BrandNeonCyan.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("two_hour_forecast_layer_overlay")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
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
                        color = BrandNeonCyan.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = if (isItalian) "Previsione occupazione 2 ore" else "2-hour occupancy forecast",
                                tint = BrandNeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isItalian) "OCCUPAZIONE PREVISTA (+2H)" else "PREDICTED OCCUPANCY (+2H)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp,
                            color = BrandNeonCyan
                        )
                        Text(
                            text = activeForecast.area.name,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandNeonCyan.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, BrandNeonCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Firestore Historical Trends",
                                tint = BrandNeonCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Firestore ${activeForecast.sampleWeeksAnalyzed}w",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandNeonCyan
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_2h_forecast_layer")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isItalian) "Chiudi layer previsione 2h" else "Close 2h forecast layer",
                            tint = subColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Selectable zone switcher pills when multiple zones exist
            if (forecasts.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    forecasts.take(6).forEach { forecast ->
                        val isSelectedZone = forecast.area.id == activeForecast.area.id
                        val zonePoint = forecast.pointAtOffset(horizonMinutes)
                        val zoneTierColor = Color(zonePoint.tier.accentArgb)
                        FilterChip(
                            selected = isSelectedZone,
                            onClick = { onSelectFocusedArea(forecast.area) },
                            label = {
                                Text(
                                    text = "${forecast.area.name} • ${zonePoint.predictedOccupancyPercent}%",
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelectedZone) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = zoneTierColor.copy(alpha = 0.22f),
                                selectedLabelColor = titleColor
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelectedZone) zoneTierColor else subColor.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("forecast_zone_chip_${forecast.area.id}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Interactive 2-hour Canvas Trend Chart
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = panelInnerBg,
                border = BorderStroke(1.dp, tierColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isItalian) {
                                    "Arrivo ${selectedPoint.targetTimeLabel} (${selectedPoint.relativeLabel})"
                                } else {
                                    "Arrival ${selectedPoint.targetTimeLabel} (${selectedPoint.relativeLabel})"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                                modifier = Modifier.testTag("two_hour_selected_arrival_label")
                            )
                            Text(
                                text = if (isItalian) {
                                    "~${selectedPoint.estimatedFreeSpots} stalli liberi • Confidenza ${selectedPoint.confidencePercent}%"
                                } else {
                                    "~${selectedPoint.estimatedFreeSpots} free spots • ${selectedPoint.confidencePercent}% confidence"
                                },
                                fontSize = 10.5.sp,
                                color = subColor
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tierColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, tierColor.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "${selectedPoint.predictedOccupancyPercent}% occ.",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = tierColor,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("two_hour_selected_occupancy_value")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TwoHourOccupancyCanvasChart(
                        forecast = activeForecast,
                        selectedHorizonMinutes = horizonMinutes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .testTag("two_hour_forecast_canvas_chart")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(0, 30, 60, 90, 120).forEach { mark ->
                            val pt = activeForecast.pointAtOffset(mark)
                            val isActiveMark = kotlin.math.abs(horizonMinutes - mark) < 10
                            Text(
                                text = pt.relativeLabel,
                                fontSize = 9.5.sp,
                                fontWeight = if (isActiveMark) FontWeight.Black else FontWeight.Medium,
                                color = if (isActiveMark) BrandNeonCyan else subColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Horizon Pills + Slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to (if (isItalian) "Ora" else "Now"),
                    30 to "+30m",
                    60 to "+1h",
                    90 to "+1h30",
                    120 to "+2h"
                ).forEach { (minutes, label) ->
                    val isSelected = kotlin.math.abs(horizonMinutes - minutes) < 8
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) BrandNeonCyan.copy(alpha = 0.22f) else panelInnerBg,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) BrandNeonCyan else subColor.copy(alpha = 0.28f)
                        ),
                        onClick = { onHorizonChange(minutes) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("horizon_chip_$minutes")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) BrandNeonCyan else titleColor
                            )
                        }
                    }
                }
            }

            Slider(
                value = horizonMinutes.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(0, 120)
                    onHorizonChange(snapped)
                },
                valueRange = 0f..120f,
                steps = 7,
                colors = SliderDefaults.colors(
                    thumbColor = BrandNeonCyan,
                    activeTrackColor = BrandNeonCyan,
                    inactiveTrackColor = subColor.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("two_hour_horizon_slider")
            )

            // Arrival Planner Guidance & Actions
            Text(
                text = if (isItalian) activeForecast.arrivalAdviceIt else activeForecast.arrivalAdviceEn,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = titleColor.copy(alpha = 0.9f),
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onHorizonChange(activeForecast.bestArrivalPoint.offsetMinutes) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AvailGreen),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_jump_best_arrival_slot")
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = AvailGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isItalian) {
                            "Migliore: ${activeForecast.bestArrivalPoint.targetTimeLabel}"
                        } else {
                            "Best: ${activeForecast.bestArrivalPoint.targetTimeLabel}"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AvailGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onPlanArrivalAndNavigate(activeForecast.area, horizonMinutes) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("btn_plan_arrival_2h")
                ) {
                    Icon(
                        imageVector = Icons.Default.NearMe,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isItalian) {
                            "Pianifica ${selectedPoint.targetTimeLabel}"
                        } else {
                            "Plan ${selectedPoint.targetTimeLabel}"
                        },
                        fontSize = 11.5.sp,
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

/**
 * Compact 2-hour Compose Canvas occupancy sparkline card embedded inside selected area details
 * with 1-tap launch to open the full Google Maps 2-Hour Prediction Layer.
 */
@Composable
fun TwoHourOccupancyCanvasChart(
    forecast: AreaTwoHourOccupancyForecast,
    selectedHorizonMinutes: Int,
    modifier: Modifier = Modifier
) {
    val points = forecast.points
    if (points.size < 2) return

    val activePt = forecast.pointAtOffset(selectedHorizonMinutes)
    val curveColor = Color(activePt.tier.accentArgb)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padH = 10f
        val padTop = 10f
        val padBottom = 10f
        val chartW = (w - padH * 2f).coerceAtLeast(10f)
        val chartH = (h - padTop - padBottom).coerceAtLeast(10f)

        // 75% congestion threshold reference line
        val thresholdY = padTop + chartH * (1f - 0.75f)
        drawLine(
            color = Color(0xFFFF5252).copy(alpha = 0.42f),
            start = Offset(padH, thresholdY),
            end = Offset(w - padH, thresholdY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )

        val coords = points.mapIndexed { idx, pt ->
            val x = padH + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartW
            val y = padTop + chartH * (1f - (pt.predictedOccupancyPercent.coerceIn(0, 100) / 100f))
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.size - 1) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, padTop + chartH)
            lineTo(coords.first().x, padTop + chartH)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    curveColor.copy(alpha = 0.36f),
                    curveColor.copy(alpha = 0.02f)
                ),
                startY = padTop,
                endY = padTop + chartH
            )
        )

        drawPath(
            path = linePath,
            color = curveColor,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Highlight Best Arrival point in green
        val bestIdx = points.indexOfFirst { it.offsetMinutes == forecast.bestArrivalPoint.offsetMinutes }
        if (bestIdx in coords.indices) {
            val bestCoord = coords[bestIdx]
            drawCircle(
                color = AvailGreen.copy(alpha = 0.28f),
                radius = 12f,
                center = bestCoord
            )
            drawCircle(
                color = AvailGreen,
                radius = 5.5f,
                center = bestCoord
            )
        }

        // Highlight active cursor along timeline
        val cursorIdx = (selectedHorizonMinutes.coerceIn(0, 120) / 15f).roundToInt()
            .coerceIn(0, coords.lastIndex)
        val cursorCoord = coords[cursorIdx]
        drawLine(
            color = BrandNeonCyan.copy(alpha = 0.75f),
            start = Offset(cursorCoord.x, padTop),
            end = Offset(cursorCoord.x, padTop + chartH),
            strokeWidth = 2.5f
        )
        drawCircle(
            color = Color(0xFF0E1624),
            radius = 9f,
            center = cursorCoord
        )
        drawCircle(
            color = BrandNeonCyan,
            radius = 6f,
            center = cursorCoord
        )
    }
}
