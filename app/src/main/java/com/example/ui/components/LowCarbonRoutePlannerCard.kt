package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.NightParkingMapTheme
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.LowCarbonRoutePlan
import com.example.util.LowCarbonStrategy
import com.example.util.SegmentTransportMode

@Composable
fun LowCarbonRoutePlannerCard(
    plans: List<LowCarbonRoutePlan>,
    activePlan: LowCarbonRoutePlan?,
    isItalian: Boolean = true,
    onSelectPlan: (LowCarbonRoutePlan) -> Unit,
    onActivateAndEarnEco: (LowCarbonRoutePlan) -> Unit,
    onNavigateToLegTarget: (LowCarbonRoutePlan) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = activePlan ?: plans.firstOrNull() ?: return
    val isNight = LocalNightModeActive.current
    val palette = NightParkingMapTheme.palette(isNight)

    val cardBg = if (isNight) Color(0xFF101926) else MaterialTheme.colorScheme.surface
    val cardBorder = if (isNight) Color(0xFF00E676).copy(alpha = 0.7f) else AvailGreen.copy(alpha = 0.75f)
    val titleColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val subTextColor = if (isNight) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant
    val innerBlockBg = if (isNight) Color(0xFF182232) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val accentEmerald = if (isNight) Color(0xFF00E676) else Color(0xFF047857)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.5.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("low_carbon_route_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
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
                        color = accentEmerald.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                tint = accentEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isItalian) "Percorso Low-CO₂" else "Low-Carbon Route",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor
                        )
                        Text(
                            text = selected.destinationName,
                            fontSize = 11.sp,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // CO2 Saved Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentEmerald.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("low_carbon_co2_saved_badge")
                ) {
                    Text(
                        text = if (selected.co2SavedGrams > 0) {
                            "-${selected.co2SavedGrams}g CO₂ (-${selected.co2ReductionPercent}%)"
                        } else {
                            "${selected.totalCo2Grams}g CO₂"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = accentEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_close_low_carbon_card")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isItalian) "Chiudi pianificatore" else "Close route planner",
                        tint = subTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Strategy Selector Row (Cycling / Public Transit / Direct Car Comparison)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                plans.forEach { plan ->
                    val isSelected = plan.strategy == selected.strategy && plan.id == selected.id
                    val tag = when (plan.strategy) {
                        LowCarbonStrategy.PARK_AND_BIKE -> "chip_low_carbon_bike"
                        LowCarbonStrategy.PARK_AND_TRANSIT -> "chip_low_carbon_transit"
                        LowCarbonStrategy.CAR_ECO_DIRECT,
                        LowCarbonStrategy.AUTO_LOWEST_CO2 -> "chip_low_carbon_car"
                    }
                    val modeColor = when (plan.strategy) {
                        LowCarbonStrategy.PARK_AND_BIKE -> palette.cyclingRouteColor
                        LowCarbonStrategy.PARK_AND_TRANSIT -> palette.transitRouteColor
                        LowCarbonStrategy.CAR_ECO_DIRECT,
                        LowCarbonStrategy.AUTO_LOWEST_CO2 -> palette.drivingRouteColor
                    }
                    val shortTitle = when (plan.strategy) {
                        LowCarbonStrategy.PARK_AND_BIKE -> if (isItalian) "Bici / Bike" else "Cycling"
                        LowCarbonStrategy.PARK_AND_TRANSIT -> if (isItalian) "Mezzi" else "Transit"
                        LowCarbonStrategy.CAR_ECO_DIRECT,
                        LowCarbonStrategy.AUTO_LOWEST_CO2 -> if (isItalian) "Solo Auto" else "Car Only"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) modeColor.copy(alpha = 0.22f) else innerBlockBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) modeColor else subTextColor.copy(alpha = 0.25f)
                        ),
                        onClick = { onSelectPlan(plan) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag(tag)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = shortTitle,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) modeColor else titleColor
                            )
                            Text(
                                text = "${plan.totalDurationMinutes}m • ${plan.totalCo2Grams}g CO₂",
                                fontSize = 9.5.sp,
                                color = subTextColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Active Plan Summary & Transfer Hub
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = innerBlockBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selected.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = selected.subtitle,
                        fontSize = 10.5.sp,
                        color = subTextColor
                    )

                    selected.segments.forEach { seg ->
                        val segColor = when (seg.mode) {
                            SegmentTransportMode.DRIVE -> palette.drivingRouteColor
                            SegmentTransportMode.CYCLING -> palette.cyclingRouteColor
                            SegmentTransportMode.PUBLIC_TRANSIT -> palette.transitRouteColor
                            SegmentTransportMode.WALKING -> palette.walkingRouteColor
                        }
                        val segIcon = when (seg.mode) {
                            SegmentTransportMode.DRIVE -> Icons.Default.DirectionsCar
                            SegmentTransportMode.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
                            SegmentTransportMode.PUBLIC_TRANSIT -> Icons.Default.DirectionsTransit
                            SegmentTransportMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = segColor.copy(alpha = 0.2f),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = segIcon,
                                        contentDescription = seg.label,
                                        tint = segColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = seg.instruction,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${seg.streetHint} • ${seg.durationMinutes} min • ${seg.co2Grams}g CO₂",
                                    fontSize = 9.5.sp,
                                    color = subTextColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // CTA Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigateToLegTarget(selected) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerracottaPrimary.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_navigate_low_carbon_hub")
                ) {
                    Icon(
                        imageVector = Icons.Default.NearMe,
                        contentDescription = null,
                        tint = TerracottaPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selected.transferHubName != null) {
                            if (isItalian) "Naviga all'Hub" else "Drive to Hub"
                        } else {
                            if (isItalian) "Avvia Mappa" else "Start Route"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TerracottaPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onActivateAndEarnEco(selected) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentEmerald),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_activate_low_carbon_plan")
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = null,
                        tint = if (isNight) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (selected.ecoPointsBonus > 0) {
                            if (isItalian) "Scegli Eco (+${selected.ecoPointsBonus} pt)" else "Use Eco (+${selected.ecoPointsBonus} pt)"
                        } else {
                            if (isItalian) "Usa Percorso" else "Use Route"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isNight) Color.Black else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
