package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.platform.LocalContext
import com.example.util.NavigationHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.DoNotDisturbOn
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
import com.example.data.model.AvailabilityLevel
import com.example.data.model.CrowdSourcedVacancyReport
import com.example.data.model.MicroArea
import com.example.data.model.ParkingOccupancyStatus
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailGreenLightSafe
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BlueLineZone
import com.example.ui.theme.BlueLineZoneLightSafe
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.RomanGoldLightSafe
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.ZtlCaution
import com.example.util.ParkingCostEffectivenessComparison
import androidx.compose.material3.ElevatedCard
import androidx.compose.ui.draw.clip

@Composable
fun StreetAvailabilityListView(
    microAreas: List<MicroArea>,
    favoriteIds: Set<String>,
    onSelectArea: (MicroArea) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onReportDeparture: (MicroArea) -> Unit,
    onRegisterParkedStay: (MicroArea) -> Unit,
    onStartNavigation: ((MicroArea) -> Unit)? = null,
    onOpenMlTrends: ((MicroArea) -> Unit)? = null,
    cityName: String = "Zona Locale",
    isSmartValueSortEnabled: Boolean = false,
    onToggleSmartValueSort: () -> Unit = {},
    onFindBestSpot: (() -> Unit)? = null,
    onShareArea: ((MicroArea) -> Unit)? = null,
    crowdSourcedReports: Map<String, CrowdSourcedVacancyReport> = emptyMap(),
    onReportLotFull: ((MicroArea) -> Unit)? = null,
    locationCostComparisons: List<ParkingCostEffectivenessComparison> = emptyList(),
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("street_availability_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val isNightHeader = LocalNightModeActive.current
            val headerGold = if (isNightHeader) RomanGold else RomanGoldLightSafe
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = TerracottaPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Distanze dalla tua posizione GPS • $cityName",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Micro-aree dinamiche (30-75m) con verifica ZTL e tariffe locali",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onFindBestSpot != null) {
                            Button(
                                onClick = onFindBestSpot,
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("list_find_best_spot_btn")
                            ) {
                                Text(
                                    text = "🏆 Miglior Posto Ora",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onToggleSmartValueSort,
                            border = BorderStroke(
                                1.dp,
                                if (isSmartValueSortEnabled) headerGold else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSmartValueSortEnabled) headerGold.copy(alpha = 0.14f) else Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("list_smart_value_sort_btn")
                        ) {
                            Text(
                                text = if (isSmartValueSortEnabled) "★ Smart Attivo" else "Ordina Smart",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSmartValueSortEnabled) headerGold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        items(microAreas, key = { it.id }) { area ->
            MicroAreaCard(
                area = area,
                isFavorite = favoriteIds.contains(area.id),
                onClick = { onSelectArea(area) },
                onToggleFavorite = { onToggleFavorite(area.id) },
                onReportDeparture = { onReportDeparture(area) },
                onRegisterParkedStay = { onRegisterParkedStay(area) },
                onStartNavigation = if (onStartNavigation != null) { { onStartNavigation(area) } } else null,
                onOpenMlTrends = if (onOpenMlTrends != null) { { onOpenMlTrends(area) } } else null,
                onShareArea = {
                    if (onShareArea != null) {
                        onShareArea(area)
                    }
                },
                hasCustomShareHandler = onShareArea != null,
                crowdReport = crowdSourcedReports[area.id],
                onReportLotFull = if (onReportLotFull != null) { { onReportLotFull(area) } } else null,
                costComparison = locationCostComparisons.find { it.area.id == area.id }
            )
        }
    }
}

@Composable
private fun MicroAreaCard(
    area: MicroArea,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onReportDeparture: () -> Unit,
    onRegisterParkedStay: () -> Unit,
    onStartNavigation: (() -> Unit)? = null,
    onOpenMlTrends: (() -> Unit)? = null,
    onShareArea: () -> Unit = {},
    hasCustomShareHandler: Boolean = false,
    crowdReport: CrowdSourcedVacancyReport? = null,
    onReportLotFull: (() -> Unit)? = null,
    costComparison: ParkingCostEffectivenessComparison? = null
) {
    val isNight = LocalNightModeActive.current
    val cyanAccent = if (isNight) BrandNeonCyan else BlueLineZoneLightSafe
    val blueZoneColor = if (isNight) Color(0xFF38BDF8) else BlueLineZoneLightSafe
    val goldAccent = if (isNight) RomanGold else RomanGoldLightSafe
    val greenAccent = if (isNight) AvailGreen else AvailGreenLightSafe
    val levelColor = when (area.availabilityLevel) {
        AvailabilityLevel.HIGH -> greenAccent
        AvailabilityLevel.MEDIUM -> if (isNight) AvailAmber else RomanGoldLightSafe
        AvailabilityLevel.LOW -> AvailRed
    }
    val context = LocalContext.current
    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("area_card_${area.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Name + Navigation + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = area.name,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${area.streetName} • ~${area.distanceMeters}m",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (onStartNavigation != null) {
                                onStartNavigation()
                            } else {
                                onClick()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("list_nav_btn_${area.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = "Avvia Navigatore in-app",
                            tint = cyanAccent
                        )
                    }

                    IconButton(
                        onClick = {
                            if (hasCustomShareHandler) {
                                onShareArea()
                            } else {
                                com.example.util.ParkingSpotShareHelper.shareParkingSpot(
                                    context = context,
                                    area = area,
                                    estimatedFreeSpots = com.example.util.ParkingSpotShareHelper.estimateFreeSpotsForShare(area),
                                    cityName = ""
                                )
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("list_share_btn_${area.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Condividi disponibilità ${area.name}",
                            tint = cyanAccent
                        )
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Preferito",
                            tint = if (isFavorite) TerracottaPrimary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Probability Bar & Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Probabilità stallo libero",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${area.baselineAvailability}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = levelColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { area.baselineAvailability / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = levelColor,
                        trackColor = levelColor.copy(alpha = 0.18f),
                    )
                }
            }

            if (crowdReport != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val isCrowdFull = crowdReport.status == ParkingOccupancyStatus.FULL
                val badgeCol = if (isCrowdFull) AvailRed else cyanAccent
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeCol.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, badgeCol.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("list_crowd_report_badge_${area.id}")
                ) {
                    Text(
                        text = if (isCrowdFull) {
                            "🚫 Segnalato PIENO dalla community (${crowdReport.reportCount}x)"
                        } else {
                            "📡 Community: ${crowdReport.status.shortLabelIt} (${crowdReport.reportCount}x)"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeCol,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tags / Features
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Radius tag
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Raggio ~${area.radiusMeters}m",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Blue line tariff tag
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = blueZoneColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = area.blueLineTariff,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = blueZoneColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (area.whiteLineSpots > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = greenAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${area.whiteLineSpots} bianche",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = greenAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (area.hasEvCharging) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = goldAccent.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "EV",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = goldAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (costComparison != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = cyanAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("list_fuel_cost_badge_${area.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = "Costo carburante e sosta stimato",
                            tint = cyanAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Carb. ${costComparison.formattedFuelCost} + 2h = ${costComparison.formattedTotalCost}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }
                }
            }

            // Upcoming departure forecast note
            if (area.upcomingDeparturesCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RomanGold.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = RomanGold,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${area.upcomingDeparturesCount} sosta programmata in partenza nelle prossime ore",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // ZTL or cleaning warning if applicable
            if (area.isZtlBoundary || area.cleaningSchedule.contains("RIMOZIONE")) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ZtlCaution.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = ZtlCaution,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (area.isZtlBoundary) area.ztlZoneName else area.cleaningSchedule,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (onStartNavigation != null) {
                        onStartNavigation()
                    } else {
                        onClick()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("nav_to_area_${area.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.NearMe,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Avvia Navigatore (Anti-ZTL)",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Compact secondary actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onOpenMlTrends != null) {
                    OutlinedButton(
                        onClick = onOpenMlTrends,
                        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = goldAccent.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ml_trends_btn_${area.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = "Previsione ML Gemini",
                            tint = goldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Trend ML",
                            color = goldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRegisterParkedStay,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("register_stay_btn_${area.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Sosta",
                        color = goldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onReportDeparture,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("report_departure_btn_${area.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Libero",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (onReportLotFull != null) {
                    Button(
                        onClick = onReportLotFull,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AvailRed),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_list_report_full_${area.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoNotDisturbOn,
                            contentDescription = "Segnala Parcheggio Pieno",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Pieno",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
