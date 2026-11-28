package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DistrictSector
import com.example.data.model.RadarSubBlockDensity
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.ZtlRestricted
import com.example.util.NavigationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

enum class HeatmapFilter {
    ALL,
    HIGH_CONGESTION,
    EASY_PARKING,
    OUTSIDE_ZTL
}

enum class TimeSimulation(val label: String, val hour: Int) {
    NOW("Ora Reale", -1),
    MORNING_PEAK("Mattina (08:30)", 8),
    AFTERNOON("Pomeriggio (14:30)", 14),
    NIGHT_ZTL("Notte ZTL (22:30)", 22)
}

@Composable
fun NeighborhoodRadarView(
    sectors: List<DistrictSector>,
    radarSubBlocks: List<RadarSubBlockDensity>,
    selectedSubBlock: RadarSubBlockDensity?,
    onSelectSubBlock: (RadarSubBlockDensity?) -> Unit,
    onSelectSector: (DistrictSector) -> Unit,
    cityName: String = "Zona Locale",
    isOfflineMode: Boolean = false,
    lastCacheSyncEpochMs: Long = System.currentTimeMillis(),
    onToggleOfflineMode: () -> Unit = {},
    onStartNavigationToBlock: ((RadarSubBlockDensity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(HeatmapFilter.ALL) }
    var selectedTimeSim by remember { mutableStateOf(TimeSimulation.NOW) }

    // Calculate simulation adjustments based on selected time of day dynamically for any city
    val adjustedSubBlocks = remember(radarSubBlocks, selectedTimeSim) {
        radarSubBlocks.mapIndexed { idx, block ->
            val hasZtl = block.ztlStatusNote.contains("ZTL", ignoreCase = true) && !block.ztlStatusNote.contains("Fuori", ignoreCase = true)
            when (selectedTimeSim) {
                TimeSimulation.NOW -> block
                TimeSimulation.MORNING_PEAK -> {
                    val boost = if (idx < 3 || block.congestionPercent >= 65) 8 else -3
                    val newCongestion = (block.congestionPercent + boost).coerceIn(15, 98)
                    block.copy(
                        congestionPercent = newCongestion,
                        estimatedSearchTimeMinutes = (block.estimatedSearchTimeMinutes * 1.3f).toInt().coerceAtLeast(3)
                    )
                }
                TimeSimulation.AFTERNOON -> {
                    val boost = if (idx % 2 == 1) -7 else 2
                    val newCongestion = (block.congestionPercent + boost).coerceIn(15, 95)
                    block.copy(
                        congestionPercent = newCongestion,
                        estimatedSearchTimeMinutes = (block.estimatedSearchTimeMinutes * 0.9f).toInt().coerceAtLeast(2)
                    )
                }
                TimeSimulation.NIGHT_ZTL -> {
                    val boost = if (hasZtl) 10 else -12
                    val newCongestion = (block.congestionPercent + boost).coerceIn(10, 96)
                    block.copy(
                        congestionPercent = newCongestion,
                        estimatedSearchTimeMinutes = if (hasZtl) 22 else 4
                    )
                }
            }
        }
    }

    // Filter sub-blocks according to active filter chip
    val filteredSubBlocks = remember(adjustedSubBlocks, selectedFilter) {
        adjustedSubBlocks.filter { block ->
            when (selectedFilter) {
                HeatmapFilter.ALL -> true
                HeatmapFilter.HIGH_CONGESTION -> block.congestionPercent >= 60
                HeatmapFilter.EASY_PARKING -> block.congestionPercent < 50
                HeatmapFilter.OUTSIDE_ZTL -> !block.ztlStatusNote.contains("ZTL", ignoreCase = true) || block.ztlStatusNote.contains("Fuori", ignoreCase = true)
            }
        }
    }

    val activeSelectedBlock = selectedSubBlock?.let { sel ->
        adjustedSubBlocks.find { it.id == sel.id }
    } ?: adjustedSubBlocks.firstOrNull()

    val avgCongestion = if (adjustedSubBlocks.isNotEmpty()) {
        adjustedSubBlocks.map { it.congestionPercent }.average().toInt()
    } else 50

    val syncTimeStr = remember(lastCacheSyncEpochMs) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.ITALY)
        sdf.format(Date(lastCacheSyncEpochMs))
    }

    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val elevatedCardBg = if (isNight) Color(0xFF1B2027) else MaterialTheme.colorScheme.surface
    val detailCardBg = if (isNight) Color(0xFF1E242C) else MaterialTheme.colorScheme.surface
    val innerWellBg = if (isNight) Color(0xFF13171C) else MaterialTheme.colorScheme.surfaceVariant
    val heatCardBg = if (isNight) Color(0xFF15191E) else MaterialTheme.colorScheme.surface
    val cardBorder = if (isNight) Color(0xFF2E3846) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val dividerColor = if (isNight) Color(0xFF2A313C) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("radar_density_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Card: Radar Density District Overview & Cache status
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth().testTag("radar_density_header_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(RomanGold.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CompassCalibration,
                                    contentDescription = null,
                                    tint = RomanGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "RADAR DENSITÀ • ${cityName.uppercase()}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    color = primaryText
                                )
                                Text(
                                    text = "Mappa termica congestione in tempo reale",
                                    fontSize = 11.sp,
                                    color = secondaryText
                                )
                            }
                        }

                        // Room Offline Cache status pill
                        val offColor = if (isNight) Color(0xFFFF8A80) else Color(0xFFC62828)
                        val onColor = if (isNight) Color(0xFF81C784) else Color(0xFF2E7D32)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isOfflineMode) Color(0xFFD32F2F).copy(alpha = 0.16f) else Color(0xFF2E7D32).copy(alpha = 0.16f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isOfflineMode) offColor else onColor
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onToggleOfflineMode() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOfflineMode) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = if (isOfflineMode) offColor else onColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isOfflineMode) "Offline (Room)" else "Cache Room ($syncTimeStr)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOfflineMode) offColor else onColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // District summary KPI bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(innerWellBg, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CONGESTIONE MEDIA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = mutedText)
                            Text(
                                text = "$avgCongestion%",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (avgCongestion >= 60) AvailRed else if (avgCongestion >= 40) AvailAmber else AvailGreen
                            )
                        }

                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SOTTO-BLOCCHI", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = mutedText)
                            Text(
                                text = "${radarSubBlocks.size} Aree",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }

                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MIGLIOR ZONA ORA", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = mutedText)
                            val bestZoneLabel = adjustedSubBlocks.minByOrNull { it.congestionPercent }?.shortName ?: "Zona Fluida"
                            Text(
                                text = bestZoneLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvailGreen,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Interactive Heatmap Visualization Canvas
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = heatCardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth().testTag("radar_heatmap_canvas_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MAPPA TERMICA LIVE • ${cityName.uppercase()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RomanGold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Tocca un blocco per dettagli",
                            fontSize = 10.sp,
                            color = mutedText
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Heatmap Canvas with Radial Gradients and Sub-block Centroids
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(Color(0xFF0E1116), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFF222933), RoundedCornerShape(12.dp))
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(adjustedSubBlocks) {
                                    detectTapGestures { tapOffset ->
                                        val w = size.width
                                        val h = size.height
                                        // Find closest sub-block to tap
                                        var closest: RadarSubBlockDensity? = null
                                        var minDist = Float.MAX_VALUE
                                        for (b in adjustedSubBlocks) {
                                            val bx = b.normX * w
                                            val by = b.normY * h
                                            val dx = tapOffset.x - bx
                                            val dy = tapOffset.y - by
                                            val dist = sqrt(dx * dx + dy * dy)
                                            if (dist < minDist && dist <= 75.dp.toPx()) {
                                                minDist = dist
                                                closest = b
                                            }
                                        }
                                        closest?.let { onSelectSubBlock(it) }
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height

                            // Universal Concentric Radar Rings & Arteries
                            val roadColor = Color(0xFF1F2630)
                            drawLine(roadColor, Offset(w * 0.08f, h * 0.30f), Offset(w * 0.92f, h * 0.30f), strokeWidth = 4.dp.toPx())
                            drawLine(roadColor, Offset(w * 0.08f, h * 0.65f), Offset(w * 0.92f, h * 0.65f), strokeWidth = 4.dp.toPx())
                            drawLine(roadColor, Offset(w * 0.35f, h * 0.08f), Offset(w * 0.35f, h * 0.92f), strokeWidth = 4.dp.toPx())
                            drawLine(roadColor, Offset(w * 0.68f, h * 0.08f), Offset(w * 0.68f, h * 0.92f), strokeWidth = 4.dp.toPx())

                            // Central Urban Hub Ring
                            drawCircle(
                                color = Color(0xFF252B35).copy(alpha = 0.55f),
                                radius = minOf(w, h) * 0.30f,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            // ZTL boundary indicator when local ZTL sub-blocks exist
                            val hasAnyZtlBlock = adjustedSubBlocks.any {
                                it.ztlStatusNote.contains("ZTL", ignoreCase = true) && !it.ztlStatusNote.contains("Fuori", ignoreCase = true)
                            }
                            if (hasAnyZtlBlock) {
                                val ztlDash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                drawLine(
                                    color = ZtlRestricted.copy(alpha = 0.6f),
                                    start = Offset(w * 0.18f, h * 0.16f),
                                    end = Offset(w * 0.24f, h * 0.80f),
                                    strokeWidth = 3.dp.toPx(),
                                    pathEffect = ztlDash
                                )
                            }

                            // Render Thermal Heatmap Blobs for Sub-blocks
                            for (block in adjustedSubBlocks) {
                                val cx = block.normX * w
                                val cy = block.normY * h
                                val radiusPx = (block.heatRadiusDp).dp.toPx()

                                val heatColor = when {
                                    block.congestionPercent >= 80 -> Color(0xFFFF1744) // Bright Red
                                    block.congestionPercent >= 60 -> Color(0xFFFF9100) // Deep Orange
                                    block.congestionPercent >= 40 -> Color(0xFFFFD600) // Amber Yellow
                                    else -> Color(0xFF00E676) // Vibrant Green
                                }

                                val radialBrush = Brush.radialGradient(
                                    colors = listOf(
                                        heatColor.copy(alpha = 0.45f),
                                        heatColor.copy(alpha = 0.25f),
                                        heatColor.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = radiusPx
                                )

                                drawCircle(
                                    brush = radialBrush,
                                    radius = radiusPx,
                                    center = Offset(cx, cy)
                                )

                                // Highlight ring if selected
                                val isSelected = activeSelectedBlock?.id == block.id
                                if (isSelected) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = 18.dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 2.5.dp.toPx())
                                    )
                                }

                                // Centroid dot
                                drawCircle(
                                    color = heatColor,
                                    radius = if (isSelected) 8.dp.toPx() else 6.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    radius = if (isSelected) 8.dp.toPx() else 6.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }

                        // Heatmap Overlay Dynamic Landmark labels
                        val hasZtlNote = adjustedSubBlocks.any {
                            it.ztlStatusNote.contains("ZTL", ignoreCase = true) && !it.ztlStatusNote.contains("Fuori", ignoreCase = true)
                        }
                        if (hasZtlNote) {
                            Box(modifier = Modifier.padding(8.dp).align(Alignment.TopStart)) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "Perimetro ZTL",
                                        fontSize = 9.sp,
                                        color = Color(0xFFFF8A80),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.padding(8.dp).align(Alignment.TopCenter)) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "Hub Centrale • $cityName",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.LightGray,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val bestBlockName = adjustedSubBlocks.minByOrNull { it.congestionPercent }?.shortName
                        if (bestBlockName != null) {
                            Box(modifier = Modifier.padding(8.dp).align(Alignment.CenterEnd)) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = bestBlockName,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AvailGreen,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Heatmap Scale Legend Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(innerWellBg, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).background(Color(0xFF00E676), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fluida (<40%)", fontSize = 10.sp, color = secondaryText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).background(Color(0xFFFFD600), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Moderata (40-60%)", fontSize = 10.sp, color = secondaryText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).background(Color(0xFFFF9100), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Elevata (60-80%)", fontSize = 10.sp, color = secondaryText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).background(Color(0xFFFF1744), CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Critica (>80%)", fontSize = 10.sp, color = secondaryText)
                        }
                    }
                }
            }
        }

        // 3. Time-of-Day Simulation Tabs
        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = elevatedCardBg),
                border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = RomanGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PREVISIONE CONGESTIONE PER FASCIA ORARIA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TabRow(
                        selectedTabIndex = TimeSimulation.entries.indexOf(selectedTimeSim),
                        containerColor = innerWellBg,
                        contentColor = RomanGold,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[TimeSimulation.entries.indexOf(selectedTimeSim)]),
                                color = RomanGold
                            )
                        }
                    ) {
                        TimeSimulation.entries.forEach { sim ->
                            Tab(
                                selected = selectedTimeSim == sim,
                                onClick = { selectedTimeSim = sim },
                                text = {
                                    Text(
                                        text = sim.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selectedTimeSim == sim) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedTimeSim == sim) RomanGold else secondaryText
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Filter Chips: Density Level Selection
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == HeatmapFilter.ALL,
                    onClick = { selectedFilter = HeatmapFilter.ALL },
                    label = { Text("Tutti (${adjustedSubBlocks.size})", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RomanGold,
                        selectedLabelColor = Color.Black
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )

                FilterChip(
                    selected = selectedFilter == HeatmapFilter.HIGH_CONGESTION,
                    onClick = { selectedFilter = HeatmapFilter.HIGH_CONGESTION },
                    label = { Text("Alta Congestione", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AvailRed,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )

                FilterChip(
                    selected = selectedFilter == HeatmapFilter.EASY_PARKING,
                    onClick = { selectedFilter = HeatmapFilter.EASY_PARKING },
                    label = { Text("Posti Liberi (>50%)", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AvailGreen,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )

                FilterChip(
                    selected = selectedFilter == HeatmapFilter.OUTSIDE_ZTL,
                    onClick = { selectedFilter = HeatmapFilter.OUTSIDE_ZTL },
                    label = { Text("No ZTL", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF2A5298),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // 5. Selected Sub-Block Inspection Detail Card with Direct Navigation
        activeSelectedBlock?.let { block ->
            item {
                val blockColor = when {
                    block.congestionPercent >= 80 -> AvailRed
                    block.congestionPercent >= 60 -> AvailAmber
                    block.congestionPercent >= 40 -> Color(0xFFFFD600)
                    else -> AvailGreen
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = detailCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, blockColor),
                    modifier = Modifier.fillMaxWidth().testTag("selected_subblock_detail_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = block.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText
                                )
                                Text(
                                    text = block.description,
                                    fontSize = 11.sp,
                                    color = secondaryText
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = blockColor
                            ) {
                                Text(
                                    text = "${block.congestionPercent}% Congestione",
                                    color = if (block.congestionPercent in 40..60) Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Stats Row: Search Time + Estimated Spots + ZTL Status
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(innerWellBg, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = blockColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("RICERCA MEDIA", fontSize = 9.sp, color = mutedText, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "~${block.estimatedSearchTimeMinutes} min",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = blockColor
                                )
                            }

                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocalParking,
                                        contentDescription = null,
                                        tint = RomanGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("STALLI DISPONIBILI", fontSize = 9.sp, color = mutedText, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "~${block.availableSpotsEstimate} posti",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText
                                )
                            }

                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = if (block.ztlStatusNote.contains("ZTL Notturna")) AvailRed else mutedText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ZTL STATO", fontSize = 9.sp, color = mutedText, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = if (block.ztlStatusNote.contains("ZTL")) "Attenzione" else "OK",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (block.ztlStatusNote.contains("ZTL")) AvailRed else AvailGreen
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Recommendation note
                        Text(
                            text = "💡 ${block.recommendation}",
                            fontSize = 11.sp,
                            color = RomanGold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Primary In-App Navigation into Sub-Block
                        Button(
                            onClick = {
                                if (onStartNavigationToBlock != null) {
                                    onStartNavigationToBlock(block)
                                } else {
                                    NavigationHelper.openInExternalMaps(
                                        context = context,
                                        latitude = block.latitude,
                                        longitude = block.longitude,
                                        destinationName = block.name
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_nav_subblock_${block.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NearMe,
                                contentDescription = "Avvia Navigatore nel sotto-blocco",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Avvia Navigatore nella zona",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. Sub-Block Congestion Ranking List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dettaglio Sotto-Blocchi $cityName (${filteredSubBlocks.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ordinati per densità",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        items(filteredSubBlocks, key = { it.id }) { block ->
            SubBlockDensityCard(
                block = block,
                isSelected = activeSelectedBlock?.id == block.id,
                onClick = { onSelectSubBlock(block) },
                onNavigate = {
                    if (onStartNavigationToBlock != null) {
                        onStartNavigationToBlock(block)
                    } else {
                        NavigationHelper.openInExternalMaps(
                            context = context,
                            latitude = block.latitude,
                            longitude = block.longitude,
                            destinationName = block.name
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SubBlockDensityCard(
    block: RadarSubBlockDensity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onNavigate: () -> Unit
) {
    val barColor = when {
        block.congestionPercent >= 80 -> AvailRed
        block.congestionPercent >= 60 -> AvailAmber
        block.congestionPercent >= 40 -> Color(0xFFFFD600)
        else -> AvailGreen
    }

    val isNight = LocalNightModeActive.current
    val selectedCardBg = if (isNight) Color(0xFF222B36) else MaterialTheme.colorScheme.secondaryContainer
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) selectedCardBg else MaterialTheme.colorScheme.surface),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, RomanGold) else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("subblock_card_${block.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${block.shortName} • ~${block.availableSpotsEstimate} stalli stimati",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = barColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "${block.congestionPercent}% Occupato",
                            color = barColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = onNavigate,
                        modifier = Modifier.size(48.dp).testTag("nav_btn_${block.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = "Naviga con Maps o Waze",
                            tint = Color(0xFF1E88E5),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Congestion Linear Gauge
            LinearProgressIndicator(
                progress = { block.congestionPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = barColor,
                trackColor = barColor.copy(alpha = 0.2f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tempo medio ricerca: ~${block.estimatedSearchTimeMinutes} min",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                Text(
                    text = block.ztlStatusNote,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (block.ztlStatusNote.contains("ZTL Notturna")) AvailRed else TerracottaPrimary
                )
            }
        }
    }
}
