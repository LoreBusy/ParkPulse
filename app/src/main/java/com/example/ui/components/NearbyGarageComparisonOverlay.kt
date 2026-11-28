package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GarageRateSortOption
import com.example.data.model.NearbyGarageRate
import com.example.data.model.VehicleFuelType
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.util.NearbyGarageRatesService
import com.example.util.ParkingFuelCostComparator
import com.google.android.gms.maps.model.LatLng
import java.util.Locale

/**
 * Interactive Map UI overlay fetching and displaying current hourly parking rates for
 * nearby garages, enabling instant side-by-side price comparison directly on the map.
 */
@Composable
fun NearbyGarageComparisonOverlay(
    garages: List<NearbyGarageRate>,
    sortOption: GarageRateSortOption,
    selectedCompareIds: Set<String>,
    isLoading: Boolean,
    isItalian: Boolean = true,
    onChangeSort: (GarageRateSortOption) -> Unit,
    onToggleCompare: (String) -> Unit,
    onRefresh: () -> Unit,
    onNavigateToGarage: (NearbyGarageRate) -> Unit,
    onDismiss: () -> Unit,
    userLocation: LatLng? = null,
    fuelType: VehicleFuelType = VehicleFuelType.HYBRID,
    compareDurationHours: Double = 2.0,
    isRoundTripFuel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val summary = remember(garages) {
        NearbyGarageRatesService.computeComparisonSummary(garages)
    }
    val pinnedComparisonGarages = remember(garages, selectedCompareIds) {
        garages.filter { selectedCompareIds.contains(it.id) }.take(2)
    }
    val fuelOrigin = remember(userLocation, garages) {
        userLocation ?: garages.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(41.9009, 12.5020)
    }

    val isNight = LocalNightModeActive.current
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val overlayBg = if (isNight) Color(0xFF0E1726).copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
    val subPanelBg = if (isNight) Color(0xFF152236) else MaterialTheme.colorScheme.surfaceVariant
    val cardBg = if (isNight) Color(0xFF172336) else MaterialTheme.colorScheme.surfaceVariant
    val neutralSubCardBg = if (isNight) Color(0xFF1E2B40) else MaterialTheme.colorScheme.surface
    val chipUnselectedBg = if (isNight) Color(0xFF182235) else MaterialTheme.colorScheme.surfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val coveredColor = if (isNight) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
    val subtleBorder = if (isNight) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = overlayBg),
        border = BorderStroke(1.3.dp, cyanAccent.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearby_garage_comparison_overlay")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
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
                        color = cyanAccent.copy(alpha = 0.18f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = "Tariffe Orarie Garage Vicini",
                                tint = cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isItalian) "Confronto Tariffe Garage (€/h)" else "Nearby Garage Hourly Rates",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (garages.isEmpty()) {
                                if (isItalian) "Ricerca autorimesse in corso..." else "Searching nearby garages..."
                            } else {
                                "${garages.size} garage vicini • Tariffa oraria live"
                            },
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = cyanAccent
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_refresh_garage_rates")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Aggiorna tariffe garage",
                                tint = cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_close_garage_comparison")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi confronto tariffe",
                            tint = secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Cheapest savings banner
            summary.cheapestGarage?.let { cheapest ->
                val savingsText = String.format(Locale.ITALIAN, "%.2f", summary.maxHourlySavings)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AvailGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "💰 Migliore: ${cheapest.name} (${cheapest.formattedHourlyRate})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AvailGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (summary.maxHourlySavings >= 0.10) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AvailGreen
                            ) {
                                Text(
                                    text = "-€$savingsText/h",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Sort chips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(GarageRateSortOption.entries) { option ->
                    val selected = option == sortOption
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeSort(option) },
                        label = {
                            Text(
                                text = if (isItalian) option.labelIt else option.labelEn,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cyanAccent,
                            selectedLabelColor = if (isNight) Color.Black else Color.White,
                            containerColor = chipUnselectedBg,
                            labelColor = secondaryText
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chip_garage_sort_${option.name.lowercase()}")
                    )
                }
            }

            // Side-by-side matrix when 2 garages are pinned for comparison
            if (pinnedComparisonGarages.size == 2) {
                val first = pinnedComparisonGarages[0]
                val second = pinnedComparisonGarages[1]
                val cheaper = if (first.hourlyRateEur <= second.hourlyRateEur) first else second
                val hourlyDiff = kotlin.math.abs(first.hourlyRateEur - second.hourlyRateEur)
                val diffStr = String.format(Locale.ITALIAN, "%.2f", hourlyDiff)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = subPanelBg,
                    border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("garage_side_by_side_matrix")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Confronto diretto garage",
                                tint = RomanGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Confronto Diretto: ${cheaper.name} conviene di €${diffStr}/h",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RomanGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pinnedComparisonGarages.forEach { g ->
                                val isWinner = g.id == cheaper.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isWinner) AvailGreen.copy(alpha = 0.12f) else neutralSubCardBg,
                                    border = BorderStroke(1.dp, if (isWinner) AvailGreen else subtleBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = g.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${g.formattedHourlyRate} • Max ${g.formattedDailyMax}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isWinner) AvailGreen else AvailAmber
                                        )
                                        Text(
                                            text = "3h: €${String.format(Locale.ITALIAN, "%.2f", g.estimatedThreeHoursCost)} • ${g.distanceMeters}m",
                                            fontSize = 9.5.sp,
                                            color = secondaryText
                                        )
                                        val matrixFuel = remember(g.id, fuelOrigin, fuelType, compareDurationHours, isRoundTripFuel) {
                                            ParkingFuelCostComparator.compareGarageWithFuelCost(
                                                origin = fuelOrigin,
                                                garage = g,
                                                durationHours = compareDurationHours,
                                                fuelType = fuelType,
                                                roundTrip = isRoundTripFuel
                                            )
                                        }
                                        Text(
                                            text = "Carb.+${compareDurationHours.toInt()}h: ${matrixFuel.formattedTotal}",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cyanAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Horizontal carousel of nearby garage cards
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(garages, key = { it.id }) { garage ->
                    val isCheapest = summary.cheapestGarage?.id == garage.id
                    val isPinnedCompare = selectedCompareIds.contains(garage.id)
                    val accent = when {
                        isCheapest -> AvailGreen
                        garage.hourlyRateEur <= 2.20 -> cyanAccent
                        else -> AvailAmber
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (isPinnedCompare || isCheapest) 1.5.dp else 1.dp,
                            color = if (isPinnedCompare) RomanGold else accent.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .width(232.dp)
                            .testTag("garage_rate_card_${garage.id}")
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, accent)
                                ) {
                                    Text(
                                        text = garage.formattedHourlyRate,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (isCheapest) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AvailGreen
                                    ) {
                                        Text(
                                            text = "PIÙ ECONOMICO",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.Black,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${garage.distanceMeters}m",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = secondaryText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = garage.name,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${garage.address} • ${garage.availableSpotsEstimate} posti liberi",
                                fontSize = 10.sp,
                                color = secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            val fuelBreakdown = remember(garage.id, fuelOrigin, fuelType, compareDurationHours, isRoundTripFuel) {
                                ParkingFuelCostComparator.compareGarageWithFuelCost(
                                    origin = fuelOrigin,
                                    garage = garage,
                                    durationHours = compareDurationHours,
                                    fuelType = fuelType,
                                    roundTrip = isRoundTripFuel
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Max ${garage.formattedDailyMax}",
                                    fontSize = 9.5.sp,
                                    color = RomanGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (garage.isCovered) {
                                    Text(
                                        text = "• Coperto",
                                        fontSize = 9.5.sp,
                                        color = coveredColor
                                    )
                                }
                                if (garage.evChargingAvailable) {
                                    Icon(
                                        imageVector = Icons.Default.EvStation,
                                        contentDescription = "Ricarica EV disponibile",
                                        tint = AvailGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cyanAccent.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("garage_fuel_total_${garage.id}")
                            ) {
                                Text(
                                    text = "⛽ Carb. ${fuelBreakdown.formattedFuelCost} + ${compareDurationHours.toInt()}h = ${fuelBreakdown.formattedTotal}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cyanAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleCompare(garage.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPinnedCompare) RomanGold else subtleBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_compare_garage_${garage.id}")
                                ) {
                                    if (isPinnedCompare) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selezionato per confronto",
                                            tint = RomanGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (isPinnedCompare) "Nel Conf." else "Confronta",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPinnedCompare) RomanGold else primaryText,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { onNavigateToGarage(garage) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_navigate_garage_${garage.id}")
                                ) {
                                    val navTextCol = if (isNight) Color.Black else Color.White
                                    Icon(
                                        imageVector = Icons.Default.Navigation,
                                        contentDescription = "Naviga verso garage",
                                        tint = navTextCol,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Naviga",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = navTextCol,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
