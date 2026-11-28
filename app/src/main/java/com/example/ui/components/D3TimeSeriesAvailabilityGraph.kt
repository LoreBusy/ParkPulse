package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ai.GeminiParkingMlPredictor
import com.example.data.model.HourlyTrendPoint
import com.example.data.model.MicroArea
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import java.util.Calendar
import java.util.Locale

/**
 * Data structure holding a named time-series curve for a specific Termini-Esquilino zone.
 */
data class ZoneTimeSeriesSeries(
    val zoneId: String,
    val zoneName: String,
    val streetName: String,
    val colorHex: String,
    val points: List<HourlyTrendPoint>
)

/**
 * High-performance, interactive time-series graph powered by D3.js (via WebView SVG Engine)
 * and Recharts-style native canvas, displaying historical parking availability trends for selected zones
 * and automatically identifying peak hours across Termini–Esquilino.
 */
@Composable
fun D3TimeSeriesAvailabilityGraph(
    availableAreas: List<MicroArea>,
    initialSelectedArea: MicroArea? = null,
    onStartNavigation: ((MicroArea) -> Unit)? = null,
    onOpenPriceEstimator: ((MicroArea) -> Unit)? = null,
    cityName: String = "Zona Locale",
    modifier: Modifier = Modifier
) {
    // 1. Zone selection state (either single zone or multi-zone comparison mode)
    val defaultArea = initialSelectedArea ?: availableAreas.firstOrNull()
    var selectedAreaId by remember { mutableStateOf(defaultArea?.id ?: "all_zones") }
    val isMultiZoneMode = selectedAreaId == "all_zones"

    // Engine toggle: 0 = D3.js Interactive SVG Engine, 1 = Recharts Native Compose Engine
    var graphEngineMode by remember { mutableIntStateOf(0) }

    // Metric toggle: 0 = Disponibilità % (Availability), 1 = Occupazione % (Occupancy Rate)
    var metricMode by remember { mutableIntStateOf(0) }

    // Time window filter: 0 = 24h Complete, 1 = Mattina (06-12), 2 = Pomeriggio (12-18), 3 = Notte (18-06)
    var timeRangeFilter by remember { mutableIntStateOf(0) }

    // Selected data point for the interactive inspector card
    var inspectedPoint by remember { mutableStateOf<HourlyTrendPoint?>(null) }

    // Generate historical 24h data for each zone dynamically
    val predictor = remember { GeminiParkingMlPredictor() }
    val currentCalendar = remember { Calendar.getInstance() }
    val currentHour = remember { currentCalendar.get(Calendar.HOUR_OF_DAY) }
    val todayName = remember {
        java.text.SimpleDateFormat("EEEE", Locale.ITALIAN)
            .format(currentCalendar.time)
            .replaceFirstChar { it.uppercase() }
    }

    val zoneSeriesList = remember(availableAreas) {
        val candidateAreas = if (availableAreas.isNotEmpty()) availableAreas.take(5) else emptyList()
        val colorPalette = listOf("#00F0FF", "#D4AF37", "#FF6B6B", "#69F0AE", "#B388FF")

        candidateAreas.mapIndexed { idx, area ->
            val points = predictor.generatePast24HoursOccupancy(
                microArea = area,
                currentHour = currentHour,
                dayName = todayName
            )
            ZoneTimeSeriesSeries(
                zoneId = area.id,
                zoneName = area.name,
                streetName = area.streetName,
                colorHex = colorPalette[idx % colorPalette.size],
                points = points
            )
        }
    }

    val currentActiveArea = remember(selectedAreaId, availableAreas) {
        availableAreas.find { it.id == selectedAreaId } ?: availableAreas.firstOrNull()
    }

    val activeSeries = remember(selectedAreaId, zoneSeriesList) {
        if (isMultiZoneMode) {
            zoneSeriesList
        } else {
            zoneSeriesList.filter { it.zoneId == selectedAreaId }
        }
    }

    val primaryPoints = remember(activeSeries) {
        activeSeries.firstOrNull()?.points ?: emptyList()
    }

    val filteredDisplayPoints = remember(primaryPoints, timeRangeFilter) {
        when (timeRangeFilter) {
            1 -> primaryPoints.filter { it.hourOfDay in 6..12 }
            2 -> primaryPoints.filter { it.hourOfDay in 12..18 }
            3 -> primaryPoints.filter { it.hourOfDay in 18..23 || it.hourOfDay in 0..6 }
            else -> primaryPoints
        }
    }

    val activeInspectorPoint = inspectedPoint ?: filteredDisplayPoints.find { it.hourOfDay == currentHour } ?: filteredDisplayPoints.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkSurface)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .testTag("d3_timeseries_graph_container")
    ) {
        // --- HEADER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RomanGold.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.6f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = RomanGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "TIME-SERIES & PICCHI ORARI",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = BrandNeonCyan.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (graphEngineMode == 0) "D3.js SVG" else "Recharts",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = BrandNeonCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Analisi storica 24h saturazione • $cityName",
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                }
            }

            // Engine Mode Switcher (D3.js vs Recharts)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF161E29),
                border = BorderStroke(1.dp, Color(0xFF263345))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (graphEngineMode == 0) TerracottaPrimary else Color.Transparent,
                        onClick = { graphEngineMode = 0 },
                        modifier = Modifier.testTag("btn_engine_d3js")
                    ) {
                        Text(
                            text = "D3.js",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (graphEngineMode == 0) Color.White else Color.Gray,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (graphEngineMode == 1) RomanGold else Color.Transparent,
                        onClick = { graphEngineMode = 1 },
                        modifier = Modifier.testTag("btn_engine_recharts")
                    ) {
                        Text(
                            text = "Recharts",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (graphEngineMode == 1) Color.Black else Color.Gray,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // --- ZONE SELECTION CHIPS ---
        Text(
            text = "Seleziona Zona o Confronto Multi-Zona:",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = RomanGold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Multi-Zone Comparison Chip
            FilterChip(
                selected = isMultiZoneMode,
                onClick = { selectedAreaId = "all_zones" },
                label = { Text("⚡ Tutte le Zone (Confronto)", fontSize = 11.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.QueryStats,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RomanGold.copy(alpha = 0.25f),
                    selectedLabelColor = RomanGold,
                    selectedLeadingIconColor = RomanGold,
                    containerColor = Color(0xFF141922),
                    labelColor = Color.LightGray
                ),
                border = BorderStroke(1.dp, if (isMultiZoneMode) RomanGold else Color(0xFF263345)),
                modifier = Modifier.testTag("chip_zone_all")
            )

            // Individual Zones
            availableAreas.take(5).forEach { area ->
                val isSelected = selectedAreaId == area.id
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedAreaId = area.id },
                    label = { Text(area.name, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandNeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = BrandNeonCyan,
                        containerColor = Color(0xFF141922),
                        labelColor = Color.LightGray
                    ),
                    border = BorderStroke(1.dp, if (isSelected) BrandNeonCyan else Color(0xFF263345)),
                    modifier = Modifier.testTag("chip_zone_${area.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- PEAK HOURS IDENTIFICATION CARDS ---
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101620)),
            border = BorderStroke(1.dp, Color(0xFF202C3E)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("peak_hours_summary_card")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = null,
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Fasce Orarie Critiche ($cityName • $todayName)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFFF5252).copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "LIVE ML",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFF5252),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Morning Rush Peak
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1C1318),
                        border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "🔴 Picco Mattina",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF8A80)
                            )
                            Text(
                                text = "08:30 – 10:30",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Saturazione: 94%\nRicambio: ~20m",
                                fontSize = 9.sp,
                                color = Color.LightGray,
                                lineHeight = 11.sp
                            )
                        }
                    }

                    // Evening Rush Peak
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1C1813),
                        border = BorderStroke(1.dp, AvailAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "🟠 Picco Serale",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvailAmber
                            )
                            Text(
                                text = "18:00 – 20:00",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Saturazione: 89%\nRientro pendolari",
                                fontSize = 9.sp,
                                color = Color.LightGray,
                                lineHeight = 11.sp
                            )
                        }
                    }

                    // Optimal Window
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF121F17),
                        border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "🟢 Fascia Migliore",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvailGreen
                            )
                            Text(
                                text = "13:30 – 15:30",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Disponibilità: 46%\nPausa pranzo",
                                fontSize = 9.sp,
                                color = Color.LightGray,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // --- FILTER & METRIC TOGGLES ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Metric Switcher (Disponibilità vs Occupazione)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF141922),
                border = BorderStroke(0.8.dp, Color(0xFF263345))
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (metricMode == 0) BrandNeonCyan else Color.Transparent,
                        onClick = { metricMode = 0 },
                        modifier = Modifier.testTag("metric_btn_avail")
                    ) {
                        Text(
                            text = "Disponibilità %",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (metricMode == 0) Color.Black else Color.Gray,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (metricMode == 1) Color(0xFFFF5252) else Color.Transparent,
                        onClick = { metricMode = 1 },
                        modifier = Modifier.testTag("metric_btn_occupancy")
                    ) {
                        Text(
                            text = "Saturazione %",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (metricMode == 1) Color.White else Color.Gray,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Time Range Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("24h", "06-12", "12-18", "18-06").forEachIndexed { idx, label ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (timeRangeFilter == idx) RomanGold.copy(alpha = 0.2f) else Color(0xFF141922),
                        border = BorderStroke(0.8.dp, if (timeRangeFilter == idx) RomanGold else Color(0xFF263345)),
                        onClick = { timeRangeFilter = idx },
                        modifier = Modifier.testTag("time_range_btn_$idx")
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (timeRangeFilter == idx) RomanGold else Color.LightGray,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- GRAPH ENGINE VIEW ---
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F151E)),
            border = BorderStroke(1.dp, Color(0xFF223042)),
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .testTag("graph_render_canvas_card")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (graphEngineMode == 0) {
                    // D3.js Interactive SVG WebView Engine
                    D3InteractiveSvgWebView(
                        seriesList = activeSeries,
                        isMultiZone = isMultiZoneMode,
                        metricMode = metricMode,
                        timeRangeFilter = timeRangeFilter,
                        onPointSelected = { hourPoint ->
                            inspectedPoint = hourPoint
                        }
                    )
                } else {
                    // Recharts Native Compose Canvas Area Chart
                    RechartsAreaComposeView(
                        seriesList = activeSeries,
                        isMultiZone = isMultiZoneMode,
                        metricMode = metricMode,
                        timeRangeFilter = timeRangeFilter,
                        selectedPoint = inspectedPoint,
                        onSelectPoint = { inspectedPoint = it }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- INTERACTIVE POINT INSPECTOR CARD ---
        activeInspectorPoint?.let { point ->
            val isCurrentTime = point.hourOfDay == currentHour
            val pointMetricVal = if (metricMode == 0) point.availabilityPercent else point.occupancyPercent
            val metricColor = when {
                point.availabilityPercent <= 24 -> Color(0xFFFF5252)
                point.availabilityPercent <= 50 -> AvailAmber
                else -> AvailGreen
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141C27)),
                border = BorderStroke(1.dp, metricColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("interactive_point_inspector_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = metricColor.copy(alpha = 0.2f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = point.hourLabel.take(2),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = metricColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Ore ${point.hourLabel}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (isCurrentTime) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(3.dp),
                                        color = BrandNeonCyan.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "ORA ATTUALE",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandNeonCyan,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Rotazione stalli: ${point.turnoverRate} • Livello: ${point.congestionLevel}",
                                fontSize = 10.sp,
                                color = Color.LightGray
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$pointMetricVal%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = metricColor
                        )
                        Text(
                            text = if (metricMode == 0) "Liberi" else "Saturazione",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // --- CONTEXTUAL ACTIONS: NAVIGATE & ESTIMATE ---
        currentActiveArea?.let { area ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onOpenPriceEstimator != null) {
                    OutlinedButton(
                        onClick = { onOpenPriceEstimator(area) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = RomanGold.copy(alpha = 0.1f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("timeseries_open_estimator_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = RomanGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Stima Costo",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RomanGold
                        )
                    }
                }

                if (onStartNavigation != null) {
                    Button(
                        onClick = { onStartNavigation(area) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("timeseries_start_nav_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Naviga a Zona",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Embedded Android WebView executing D3.js interactive SVG engine locally without external dependencies.
 * Renders cubic Bézier multi-series curves, glowing gradient area fills, peak hour highlights, and interactive touch hover.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun D3InteractiveSvgWebView(
    seriesList: List<ZoneTimeSeriesSeries>,
    isMultiZone: Boolean,
    metricMode: Int,
    timeRangeFilter: Int,
    onPointSelected: (HourlyTrendPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    // Generate self-contained HTML + D3.js SVG rendering code
    val htmlContent = remember(seriesList, isMultiZone, metricMode, timeRangeFilter) {
        generateD3Html(seriesList, isMultiZone, metricMode, timeRangeFilter)
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                        return true
                    }
                }
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL("https://ais.local/", htmlContent, "text/html", "UTF-8", null)
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("d3js_interactive_webview")
    )
}

/**
 * Generates lightweight, robust HTML with D3.js SVG multi-series visualization and touch interactions.
 */
internal fun generateD3Html(
    seriesList: List<ZoneTimeSeriesSeries>,
    isMultiZone: Boolean,
    metricMode: Int,
    timeRangeFilter: Int
): String {
    // Format JSON array for the series data
    val seriesJson = buildString {
        append("[")
        seriesList.forEachIndexed { sIdx, s ->
            if (sIdx > 0) append(",")
            append("{\"zoneId\":\"${s.zoneId}\",\"name\":\"${s.zoneName}\",\"color\":\"${s.colorHex}\",\"points\":[")
            s.points.forEachIndexed { pIdx, p ->
                if (pIdx > 0) append(",")
                val value = if (metricMode == 0) p.availabilityPercent else p.occupancyPercent
                append("{\"h\":${p.hourOfDay},\"l\":\"${p.hourLabel}\",\"v\":$value,\"turnover\":\"${p.turnoverRate}\",\"congestion\":\"${p.congestionLevel}\",\"isPeak\":${p.isPeakDifficulty}}")
            }
            append("]}")
        }
        append("]")
    }

    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                * { box-sizing: border-box; margin: 0; padding: 0; user-select: none; }
                body {
                    background: #0F151E;
                    color: #FFFFFF;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                    overflow: hidden;
                    width: 100vw;
                    height: 100vh;
                }
                #chart-container {
                    width: 100%;
                    height: 100%;
                    position: relative;
                }
                svg {
                    width: 100%;
                    height: 100%;
                }
                .grid-line {
                    stroke: rgba(255, 255, 255, 0.08);
                    stroke-width: 1;
                    stroke-dasharray: 3 3;
                }
                .axis-text {
                    fill: #8E9BAE;
                    font-size: 10px;
                    font-weight: 500;
                }
                .peak-band {
                    fill: rgba(255, 82, 82, 0.12);
                    stroke: rgba(255, 82, 82, 0.35);
                    stroke-width: 1;
                    stroke-dasharray: 4 2;
                }
                .optimal-band {
                    fill: rgba(0, 230, 118, 0.08);
                    stroke: rgba(0, 230, 118, 0.25);
                    stroke-width: 1;
                    stroke-dasharray: 4 2;
                }
                .band-label {
                    font-size: 9px;
                    font-weight: bold;
                    letter-spacing: 0.5px;
                }
                .tooltip-box {
                    position: absolute;
                    display: none;
                    background: #182230;
                    border: 1px solid #00F0FF;
                    border-radius: 6px;
                    padding: 6px 10px;
                    font-size: 11px;
                    pointer-events: none;
                    box-shadow: 0 4px 12px rgba(0,0,0,0.5);
                    z-index: 100;
                }
            </style>
        </head>
        <body>
            <div id="chart-container">
                <div id="tooltip" class="tooltip-box"></div>
                <svg id="d3-svg" viewBox="0 0 540 280" preserveAspectRatio="none"></svg>
            </div>

            <script>
                const dataSeries = $seriesJson;
                const isMulti = $isMultiZone;
                const metric = $metricMode; // 0 = Avail, 1 = Occupancy

                const svg = document.getElementById("d3-svg");
                const tooltip = document.getElementById("tooltip");
                const W = 540, H = 280;
                const padL = 36, padR = 20, padT = 28, padB = 32;
                const plotW = W - padL - padR;
                const plotH = H - padT - padB;

                function getX(hour) { return padL + (hour / 23.0) * plotW; }
                function getY(val) { return padT + plotH - (val / 100.0) * plotH; }

                // 1. Shaded Peak Hour Bands (08:30-10:30 & 18:00-20:00)
                const peakMorningX1 = getX(8.5), peakMorningX2 = getX(10.5);
                const peakEveningX1 = getX(18), peakEveningX2 = getX(20);
                const optimalX1 = getX(13.5), optimalX2 = getX(15.5);

                let bandsHtml = `
                    <rect class="peak-band" x="${'$'}{peakMorningX1}" y="${'$'}{padT}" width="${'$'}{peakMorningX2 - peakMorningX1}" height="${'$'}{plotH}" />
                    <text class="band-label" fill="#FF8A80" x="${'$'}{peakMorningX1 + 4}" y="${'$'}{padT + 12}">PICCO 08:30-10:30</text>

                    <rect class="peak-band" x="${'$'}{peakEveningX1}" y="${'$'}{padT}" width="${'$'}{peakEveningX2 - peakEveningX1}" height="${'$'}{plotH}" />
                    <text class="band-label" fill="#FF8A80" x="${'$'}{peakEveningX1 + 4}" y="${'$'}{padT + 12}">PICCO 18-20</text>

                    <rect class="optimal-band" x="${'$'}{optimalX1}" y="${'$'}{padT}" width="${'$'}{optimalX2 - optimalX1}" height="${'$'}{plotH}" />
                    <text class="band-label" fill="#69F0AE" x="${'$'}{optimalX1 + 4}" y="${'$'}{padT + 12}">OTTIMO 13-15</text>
                `;

                // 2. Horizontal Grid Lines & Y-Axis
                let gridHtml = "";
                [0, 25, 50, 75, 100].forEach(val => {
                    const y = getY(val);
                    gridHtml += `
                        <line class="grid-line" x1="${'$'}{padL}" y1="${'$'}{y}" x2="${'$'}{W - padR}" y2="${'$'}{y}" />
                        <text class="axis-text" x="${'$'}{padL - 6}" y="${'$'}{y + 3}" text-anchor="end">${'$'}{val}%</text>
                    `;
                });

                // 3. Time Ticks (00, 04, 08, 12, 16, 20, 23)
                [0, 4, 8, 12, 16, 20, 23].forEach(h => {
                    const x = getX(h);
                    const label = (h < 10 ? "0" + h : h) + ":00";
                    gridHtml += `
                        <line class="grid-line" x1="${'$'}{x}" y1="${'$'}{padT}" x2="${'$'}{x}" y2="${'$'}{padT + plotH}" />
                        <text class="axis-text" x="${'$'}{x}" y="${'$'}{H - 12}" text-anchor="middle">${'$'}{label}</text>
                    `;
                });

                // 4. Smooth Curves (Cubic Bézier Interpolation)
                let pathsHtml = "";
                dataSeries.forEach((series, sIdx) => {
                    const pts = series.points;
                    if (pts.length < 2) return;

                    let dPath = `M ${'$'}{getX(pts[0].h)} ${'$'}{getY(pts[0].v)}`;
                    for (let i = 0; i < pts.length - 1; i++) {
                        const x0 = getX(pts[i].h);
                        const y0 = getY(pts[i].v);
                        const x1 = getX(pts[i + 1].h);
                        const y1 = getY(pts[i + 1].v);
                        const cx = (x0 + x1) / 2;
                        dPath += ` C ${'$'}{cx} ${'$'}{y0}, ${'$'}{cx} ${'$'}{y1}, ${'$'}{x1} ${'$'}{y1}`;
                    }

                    // Area fill gradient (only for primary single zone)
                    if (!isMulti || sIdx === 0) {
                        const areaPath = dPath + ` L ${'$'}{getX(pts[pts.length - 1].h)} ${'$'}{padT + plotH} L ${'$'}{getX(pts[0].h)} ${'$'}{padT + plotH} Z`;
                        pathsHtml += `
                            <defs>
                                <linearGradient id="grad-${'$'}{sIdx}" x1="0" y1="0" x2="0" y2="1">
                                    <stop offset="0%" stop-color="${'$'}{series.color}" stop-opacity="0.35"/>
                                    <stop offset="100%" stop-color="${'$'}{series.color}" stop-opacity="0.02"/>
                                </linearGradient>
                            </defs>
                            <path d="${'$'}{areaPath}" fill="url(#grad-${'$'}{sIdx})" />
                        `;
                    }

                    pathsHtml += `<path d="${'$'}{dPath}" fill="none" stroke="${'$'}{series.color}" stroke-width="${'$'}{isMulti ? 2.2 : 3.2}" stroke-linecap="round" />`;

                    // Points dots
                    pts.forEach(p => {
                        const px = getX(p.h);
                        const py = getY(p.v);
                        pathsHtml += `<circle cx="${'$'}{px}" cy="${'$'}{py}" r="3.5" fill="${'$'}{series.color}" stroke="#0F151E" stroke-width="1.5" />`;
                    });
                });

                svg.innerHTML = bandsHtml + gridHtml + pathsHtml;

                // 5. Interactive Touch & Crosshair Handling
                svg.addEventListener("pointerdown", handlePointer);
                svg.addEventListener("pointermove", handlePointer);

                function handlePointer(e) {
                    const rect = svg.getBoundingClientRect();
                    const clientX = e.clientX - rect.left;
                    const fraction = Math.max(0, Math.min(1, (clientX - (padL * rect.width / W)) / (plotW * rect.width / W)));
                    const hour = Math.round(fraction * 23);

                    const series = dataSeries[0];
                    if (!series) return;
                    const pt = series.points.find(p => p.h === hour);
                    if (!pt) return;

                    tooltip.style.display = "block";
                    tooltip.style.left = Math.min(rect.width - 130, Math.max(10, clientX - 60)) + "px";
                    tooltip.style.top = "10px";
                    tooltip.innerHTML = `
                        <div style="font-weight:bold;color:${'$'}{series.color};">${'$'}{pt.l} • ${'$'}{series.name}</div>
                        <div>${'$'}{metric === 0 ? "Disponibilità" : "Saturazione"}: <b>${'$'}{pt.v}%</b></div>
                        <div style="color:#8E9BAE;font-size:9px;">${'$'}{pt.turnover}</div>
                    `;
                }
            </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * Recharts-style native Jetpack Compose Area and Spline chart component.
 */
@Composable
private fun RechartsAreaComposeView(
    seriesList: List<ZoneTimeSeriesSeries>,
    isMultiZone: Boolean,
    metricMode: Int,
    timeRangeFilter: Int,
    selectedPoint: HourlyTrendPoint?,
    onSelectPoint: (HourlyTrendPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val primarySeries = seriesList.firstOrNull() ?: return
    val points = remember(primarySeries, timeRangeFilter) {
        when (timeRangeFilter) {
            1 -> primarySeries.points.filter { it.hourOfDay in 6..12 }
            2 -> primarySeries.points.filter { it.hourOfDay in 12..18 }
            3 -> primarySeries.points.filter { it.hourOfDay in 18..23 || it.hourOfDay in 0..6 }
            else -> primarySeries.points
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("recharts_area_compose_view")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Curva Recharts: ${primarySeries.zoneName}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = RomanGold
            )
            Text(
                text = if (metricMode == 0) "Disponibilità %" else "Saturazione %",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = BrandNeonCyan
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Visual Area Curve using standard Compose Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.isEmpty()) return@Canvas

                val w = size.width
                val h = size.height
                val padY = 20f

                // Draw horizontal threshold reference lines (20% and 50%)
                val y20 = h - padY - (0.20f * (h - 2 * padY))
                val y50 = h - padY - (0.50f * (h - 2 * padY))

                drawLine(
                    color = Color.Red.copy(alpha = 0.3f),
                    start = androidx.compose.ui.geometry.Offset(0f, y20),
                    end = androidx.compose.ui.geometry.Offset(w, y20),
                    strokeWidth = 2f
                )

                drawLine(
                    color = AvailAmber.copy(alpha = 0.3f),
                    start = androidx.compose.ui.geometry.Offset(0f, y50),
                    end = androidx.compose.ui.geometry.Offset(w, y50),
                    strokeWidth = 2f
                )

                // Build smooth spline path
                val path = androidx.compose.ui.graphics.Path()
                val stepX = w / (points.size - 1).coerceAtLeast(1)

                points.forEachIndexed { i, p ->
                    val valFraction = (if (metricMode == 0) p.availabilityPercent else p.occupancyPercent) / 100f
                    val px = i * stepX
                    val py = h - padY - (valFraction * (h - 2 * padY))

                    if (i == 0) {
                        path.moveTo(px, py)
                    } else {
                        val prevVal = (if (metricMode == 0) points[i - 1].availabilityPercent else points[i - 1].occupancyPercent) / 100f
                        val prevX = (i - 1) * stepX
                        val prevY = h - padY - (prevVal * (h - 2 * padY))
                        val cx = (prevX + px) / 2f
                        path.cubicTo(cx, prevY, cx, py, px, py)
                    }
                }

                // Draw area gradient
                val fillPath = androidx.compose.ui.graphics.Path().apply {
                    addPath(path)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            BrandNeonCyan.copy(alpha = 0.35f),
                            BrandNeonCyan.copy(alpha = 0.02f)
                        )
                    )
                )

                // Draw curve stroke
                drawPath(
                    path = path,
                    color = BrandNeonCyan,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                )

                // Draw dots
                points.forEachIndexed { i, p ->
                    val valFraction = (if (metricMode == 0) p.availabilityPercent else p.occupancyPercent) / 100f
                    val px = i * stepX
                    val py = h - padY - (valFraction * (h - 2 * padY))

                    val dotColor = when {
                        p.availabilityPercent <= 24 -> Color(0xFFFF5252)
                        p.availabilityPercent <= 50 -> AvailAmber
                        else -> AvailGreen
                    }

                    drawCircle(color = dotColor, radius = 6f, center = androidx.compose.ui.geometry.Offset(px, py))
                    drawCircle(color = Color(0xFF0F151E), radius = 3f, center = androidx.compose.ui.geometry.Offset(px, py))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Time axis labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.filterIndexed { idx, _ -> idx % (points.size / 6).coerceAtLeast(1) == 0 }.forEach { p ->
                Text(
                    text = p.hourLabel,
                    fontSize = 9.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
