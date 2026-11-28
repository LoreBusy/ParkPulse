package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.platform.LocalContext
import com.example.util.NavigationHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AvailabilityLevel
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.DepartureSignal
import com.example.data.model.MicroArea
import com.example.util.SpotAvailabilityAnimationHelper
import com.example.util.SpotAvailabilityChangeEvent
import kotlinx.coroutines.delay
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.ZtlRestricted
import androidx.compose.material3.MaterialTheme

@Composable
fun MicroAreaMapCanvas(
    microAreas: List<MicroArea>,
    activeSignals: List<DepartureSignal>,
    selectedArea: MicroArea?,
    onSelectArea: (MicroArea) -> Unit,
    onSignalClick: (DepartureSignal) -> Unit,
    onReportDeparture: (MicroArea) -> Unit = {},
    onRegisterParkedStay: (MicroArea) -> Unit = {},
    onToggleMapEngine: () -> Unit = {},
    cityName: String = "Zona Locale",
    hasNearbyZtl: Boolean = false,
    onShareArea: ((MicroArea) -> Unit)? = null,
    crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
    onStartNavigation: ((MicroArea) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isNight = LocalNightModeActive.current
    val canvasBgColor = if (isNight) Color(0xFF13171C) else Color(0xFFEEF2F7)
    val canvasRoadColor = if (isNight) Color(0xFF222831) else Color(0xFFD5DEE9)
    val canvasRingColor = if (isNight) Color(0xFF283242) else Color(0xFFB6C3D4)
    val selectedOutlineColor = if (isNight) Color.White else Color(0xFF111827)
    val overlayCardBg = if (isNight) DarkSurfaceVariant.copy(alpha = 0.95f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val overlayTextColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val overlaySubTextColor = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

    val previousSpotSnapshots = remember { mutableMapOf<String, Pair<Int, Int>>() }
    val activeSpotChangeEvents = remember { mutableStateMapOf<String, SpotAvailabilityChangeEvent>() }
    var animationClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(microAreas, activeSignals, crowdSourcedReports) {
        val now = System.currentTimeMillis()
        val detected = SpotAvailabilityAnimationHelper.detectSpotChanges(
            areas = microAreas,
            activeSignals = activeSignals,
            crowdSourcedReports = crowdSourcedReports,
            previousSnapshots = previousSpotSnapshots,
            nowMs = now
        )
        detected.forEach { ev ->
            activeSpotChangeEvents[ev.areaId] = ev
        }
        animationClockMs = now
    }

    LaunchedEffect(activeSpotChangeEvents.size, activeSpotChangeEvents.values.maxOfOrNull { it.triggeredAtMs }) {
        while (activeSpotChangeEvents.isNotEmpty()) {
            val now = System.currentTimeMillis()
            animationClockMs = now
            val expired = activeSpotChangeEvents.entries
                .filter { now - it.value.triggeredAtMs >= SpotAvailabilityAnimationHelper.PULSE_ANIMATION_DURATION_MS }
                .map { it.key }
            expired.forEach { activeSpotChangeEvents.remove(it) }
            if (activeSpotChangeEvents.isEmpty()) break
            delay(60L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBgColor)
            .testTag("map_canvas_container")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(microAreas) {
                    detectTapGestures { tapOffset ->
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()

                        val hit = microAreas.minByOrNull { area ->
                            val cx = area.normX * width
                            val cy = area.normY * height
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            dx * dx + dy * dy
                        }

                        if (hit != null) {
                            val cx = hit.normX * width
                            val cy = hit.normY * height
                            val distSq = (tapOffset.x - cx) * (tapOffset.x - cx) + (tapOffset.y - cy) * (tapOffset.y - cy)
                            if (distSq < (60.dp.toPx() * 60.dp.toPx())) {
                                onSelectArea(hit)
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            val roadColor = canvasRoadColor
            val strokeWidthRoad = 16.dp.toPx()
            val strokeWidthMinor = 8.dp.toPx()

            // Tactical Urban Grid & Concentric Range Rings
            for (gx in 1..4) {
                val xPos = w * (gx * 0.2f)
                drawLine(roadColor, start = Offset(xPos, 0f), end = Offset(xPos, h), strokeWidth = strokeWidthMinor)
            }
            for (gy in 1..4) {
                val yPos = h * (gy * 0.2f)
                drawLine(roadColor, start = Offset(0f, yPos), end = Offset(w, yPos), strokeWidth = strokeWidthMinor)
            }
            drawLine(roadColor, start = Offset(w * 0.06f, h * 0.48f), end = Offset(w * 0.94f, h * 0.52f), strokeWidth = strokeWidthRoad)
            drawLine(roadColor, start = Offset(w * 0.50f, h * 0.06f), end = Offset(w * 0.50f, h * 0.94f), strokeWidth = strokeWidthRoad)

            // Concentric city radar rings
            val centerPt = Offset(w * 0.5f, h * 0.5f)
            val maxR = minOf(w, h) * 0.42f
            listOf(0.35f, 0.68f, 1.0f).forEach { factor ->
                drawCircle(
                    color = canvasRingColor,
                    radius = maxR * factor,
                    center = centerPt,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Conditional ZTL boundary indicator only when ZTL exists nearby
            val showZtlLine = hasNearbyZtl || microAreas.any { it.isInsideZtl }
            if (showZtlLine) {
                val ztlPathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 15f), 0f)
                drawLine(
                    color = ZtlRestricted.copy(alpha = 0.75f),
                    start = Offset(w * 0.15f, h * 0.22f),
                    end = Offset(w * 0.22f, h * 0.70f),
                    strokeWidth = 4.dp.toPx(),
                    pathEffect = ztlPathEffect
                )
            }

            // Micro-Areas (30-75m anonymous circles)
            microAreas.forEach { area ->
                val cx = area.normX * w
                val cy = area.normY * h
                val baseRadiusPx = (area.radiusMeters * 0.7f).dp.toPx()

                val baseColor = when (area.availabilityLevel) {
                    AvailabilityLevel.HIGH -> AvailGreen
                    AvailabilityLevel.MEDIUM -> AvailAmber
                    AvailabilityLevel.LOW -> AvailRed
                }

                val isSelected = selectedArea?.id == area.id
                val changeEvent = activeSpotChangeEvents[area.id]
                val effectiveAvail = SpotAvailabilityAnimationHelper.computeEffectiveAvailabilityPercent(
                    area = area,
                    activeSignals = activeSignals,
                    crowdSourcedReports = crowdSourcedReports,
                    nowMs = animationClockMs
                )
                val fillFraction = SpotAvailabilityAnimationHelper.computeAnimatedFillFraction(
                    currentPercent = effectiveAvail,
                    activeEvent = changeEvent,
                    nowMs = animationClockMs
                )
                val hasSignal = area.activeSignalsCount > 0 || changeEvent != null

                if (hasSignal) {
                    val pulseColor = when {
                        changeEvent != null && changeEvent.isIncrease -> AvailGreen
                        changeEvent != null && !changeEvent.isIncrease -> AvailRed
                        else -> baseColor
                    }
                    drawCircle(
                        color = pulseColor.copy(alpha = if (changeEvent != null) 0.34f else 0.24f),
                        radius = baseRadiusPx * pulseScale,
                        center = Offset(cx, cy)
                    )
                    if (changeEvent != null) {
                        drawCircle(
                            color = pulseColor.copy(alpha = 0.72f),
                            radius = baseRadiusPx * (1.0f + (pulseScale - 1.0f) * 1.15f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Inner animated visual fill level (scales smoothly with available spots %)
                drawCircle(
                    color = baseColor.copy(alpha = if (isSelected) 0.42f else 0.28f),
                    radius = baseRadiusPx * fillFraction,
                    center = Offset(cx, cy)
                )

                // Smooth sweep fill arc gauge around perimeter
                drawArc(
                    color = baseColor.copy(alpha = 0.90f),
                    startAngle = -90f,
                    sweepAngle = 360f * fillFraction,
                    useCenter = false,
                    topLeft = Offset(cx - baseRadiusPx, cy - baseRadiusPx),
                    size = Size(baseRadiusPx * 2f, baseRadiusPx * 2f),
                    style = Stroke(width = if (isSelected) 4.dp.toPx() else 3.dp.toPx(), cap = StrokeCap.Round)
                )

                drawCircle(
                    color = if (isSelected) selectedOutlineColor else baseColor.copy(alpha = 0.35f),
                    radius = baseRadiusPx,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (isSelected) 3.5.dp.toPx() else 1.5.dp.toPx())
                )

                drawCircle(
                    color = if (isSelected) selectedOutlineColor else baseColor,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        // Overlay: Active City Vector Header + Live Spot Change Pulse Badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = overlayCardBg
            ) {
                Text(
                    text = "RADAR • ${cityName.uppercase()}",
                    color = overlayTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            val latestChange = activeSpotChangeEvents.values.maxByOrNull { it.triggeredAtMs }
            if (latestChange != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (latestChange.isIncrease) AvailGreen.copy(alpha = 0.92f) else AvailRed.copy(alpha = 0.92f),
                    modifier = Modifier.testTag("canvas_realtime_spot_change_badge")
                ) {
                    Text(
                        text = latestChange.formatBadgeText(isItalian = true),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Overlay: ZTL Warning Banner (only shown if ZTL exists nearby)
        if (hasNearbyZtl || microAreas.any { it.isInsideZtl }) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ZtlRestricted.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "ZTL",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "AREA ZTL LOCALE",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Overlay: Top Right Button to Switch to Google Maps
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = overlayCardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, RomanGold),
            onClick = onToggleMapEngine,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 12.dp)
                .testTag("switch_to_google_maps_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = RomanGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Google Maps SDK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = overlayTextColor
                )
            }
        }

        // Bottom Map Floating Legend and Selected Area Quick Card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Active Signal Alerts Bar if any
            if (activeSignals.isNotEmpty()) {
                val topSignal = activeSignals.first()
                val remainingSec = topSignal.remainingSeconds(System.currentTimeMillis())
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = TerracottaPrimary),
                    onClick = { onSignalClick(topSignal) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("active_signal_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "POSTO IN PARTENZA (${remainingSec / 60}m ${remainingSec % 60}s)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${topSignal.microAreaName} • Affidabilità ${topSignal.userReliabilityPercent}%",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Feedback",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Legend card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = overlayCardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(AvailGreen, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Alta (>60%)", color = overlayTextColor, fontSize = 10.sp)

                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(AvailAmber, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Media (30-60%)", color = overlayTextColor, fontSize = 10.sp)

                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(AvailRed, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bassa (<30%)", color = overlayTextColor, fontSize = 10.sp)
                        }
                    }

                    if (selectedArea != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedArea.name,
                                    color = overlayTextColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${selectedArea.streetName} • Micro-area ~${selectedArea.radiusMeters}m • ${selectedArea.blueLineTariff}",
                                    color = overlaySubTextColor,
                                    fontSize = 11.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (onShareArea != null) {
                                            onShareArea(selectedArea)
                                        } else {
                                            com.example.util.ParkingSpotShareHelper.shareParkingSpot(
                                                context = context,
                                                area = selectedArea,
                                                estimatedFreeSpots = com.example.util.ParkingSpotShareHelper.estimateFreeSpotsForShare(selectedArea, activeSignals),
                                                cityName = cityName
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("canvas_share_spot_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Condividi disponibilità parcheggio",
                                        tint = RomanGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (selectedArea.availabilityLevel) {
                                        AvailabilityLevel.HIGH -> AvailGreen
                                        AvailabilityLevel.MEDIUM -> AvailAmber
                                        AvailabilityLevel.LOW -> AvailRed
                                    }
                                ) {
                                    Text(
                                        text = "${selectedArea.baselineAvailability}%",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Primary In-App Navigator button
                        Button(
                            onClick = {
                                if (onStartNavigation != null) {
                                    onStartNavigation(selectedArea)
                                } else {
                                    NavigationHelper.launchGoogleMaps(
                                        context = context,
                                        latitude = selectedArea.latitude,
                                        longitude = selectedArea.longitude,
                                        destinationName = "${selectedArea.name} (${selectedArea.streetName})"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("navigate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NearMe,
                                contentDescription = "Avvia Navigatore in-app",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Avvia Navigatore",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dual Action Buttons on Canvas
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRegisterParkedStay(selectedArea) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = RomanGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ho parcheggiato", color = RomanGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onReportDeparture(selectedArea) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalParking,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sto liberando", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
