package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextAlign
import com.example.data.model.HistoricalTariffRecord
import com.example.data.model.MicroArea
import com.example.data.model.PriceEstimateResult
import com.example.data.model.VehicleFuelType
import com.example.data.model.VehiclePermitType
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.ParkingCostEffectivenessComparison
import com.example.util.ParkingFuelCostComparator
import com.example.util.ParkingPriceEstimator
import com.google.android.gms.maps.model.LatLng
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceEstimatorSheet(
    estimate: PriceEstimateResult?,
    currentDurationMinutes: Int,
    selectedArea: MicroArea?,
    availableAreas: List<MicroArea>,
    historicalTariffs: List<HistoricalTariffRecord>,
    vehiclePermit: VehiclePermitType,
    onDurationChange: (Int) -> Unit,
    onAreaChange: (MicroArea) -> Unit,
    onApplyToMeter: () -> Unit,
    onSaveEstimate: () -> Unit,
    onStartNavigation: (MicroArea) -> Unit,
    onDismiss: () -> Unit,
    locationCostComparisons: List<ParkingCostEffectivenessComparison> = emptyList(),
    vehicleFuelType: VehicleFuelType = VehicleFuelType.HYBRID,
    isRoundTripFuel: Boolean = true,
    onToggleRoundTripFuel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNight = LocalNightModeActive.current
    val sheetBg = if (isNight) Color(0xFF0F1724) else MaterialTheme.colorScheme.surface
    val cardBg = if (isNight) Color(0xFF162132) else MaterialTheme.colorScheme.surfaceVariant
    val primaryCardBg = if (isNight) Color(0xFF131F33) else MaterialTheme.colorScheme.surfaceVariant
    val fuelCardBg = if (isNight) Color(0xFF111D2E) else MaterialTheme.colorScheme.surfaceVariant
    val bannerBg = if (isNight) Color(0xFF0B1422) else MaterialTheme.colorScheme.surface
    val evCardBg = if (isNight) Color(0xFF102422) else Color(0xFFECFDF5)
    val cardBorder = if (isNight) Color(0xFF24364F) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = primaryText,
        modifier = modifier.testTag("price_estimator_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = RomanGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.6f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = RomanGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Calcolatore Tariffa Sosta",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                        Text(
                            text = "Stima basata su durata e dati storici Firestore",
                            fontSize = 11.sp,
                            color = cyanAccent
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("btn_close_estimator")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Chiudi",
                        tint = secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Area Selection Pill & Details
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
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
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = selectedArea?.name ?: "Zona Selezionata",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedArea?.streetName ?: "Area Locale",
                                    fontSize = 11.sp,
                                    color = secondaryText
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = cyanAccent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, cyanAccent)
                        ) {
                            Text(
                                text = selectedArea?.blueLineTariff ?: "€1,50/h",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cyanAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (vehiclePermit == VehiclePermitType.ELECTRIC_VEHICLE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AvailGreen.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ElectricCar,
                                    contentDescription = null,
                                    tint = AvailGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Veicolo Elettrico registrato: Esenzione totale tariffa strisce blu!",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AvailGreen
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Duration Input Controls (Preset Chips + Interactive Slider)
            Text(
                text = "Durata prevista sosta:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = RomanGold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Preset Quick Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    30 to "30m",
                    60 to "1h",
                    120 to "2h",
                    240 to "4h (Cap)",
                    480 to "8h"
                )

                presets.forEach { (minutes, label) ->
                    val isSelected = currentDurationMinutes == minutes
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) RomanGold.copy(alpha = 0.25f) else cardBg,
                        border = BorderStroke(1.dp, if (isSelected) RomanGold else cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onDurationChange(minutes) }
                            .testTag("duration_chip_$minutes")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) RomanGold else primaryText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Slider with hours and minutes display
            val hours = currentDurationMinutes / 60
            val mins = currentDurationMinutes % 60
            val durationLabel = when {
                hours > 0 && mins > 0 -> "$hours ore e $mins min ($currentDurationMinutes min)"
                hours > 0 -> "$hours ore ($currentDurationMinutes min)"
                else -> "$mins minuti"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Regola durata precisa:",
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
                Text(
                    text = durationLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            }

            Slider(
                value = currentDurationMinutes.toFloat(),
                onValueChange = { onDurationChange(it.toInt()) },
                valueRange = 15f..480f,
                steps = 30,
                colors = SliderDefaults.colors(
                    thumbColor = RomanGold,
                    activeTrackColor = RomanGold,
                    inactiveTrackColor = if (isNight) Color(0xFF202E42) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("duration_slider")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Main Estimated Cost Display Card
            if (estimate != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = primaryCardBg),
                    border = BorderStroke(1.5.dp, if (estimate.projectedCostEur == 0.0) AvailGreen else RomanGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("projected_cost_display")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Costo Stimato Complessivo",
                                    fontSize = 11.sp,
                                    color = secondaryText,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = estimate.formattedCost,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (estimate.projectedCostEur == 0.0) AvailGreen else RomanGold
                                )
                            }

                            // Ticket type pill
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (estimate.projectedCostEur == 0.0) AvailGreen.copy(alpha = 0.2f) else RomanGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (estimate.projectedCostEur == 0.0) AvailGreen else RomanGold)
                            ) {
                                Text(
                                    text = estimate.suggestedTicketType,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (estimate.projectedCostEur == 0.0) AvailGreen else RomanGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Historical Firestore Benchmark Banner
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bannerBg,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (estimate.isCheaperThanHistorical) Icons.AutoMirrored.Filled.TrendingDown else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = cyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Confronto Dati Storici Firestore:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cyanAccent
                                    )
                                    Text(
                                        text = if (estimate.savingsEur > 0) {
                                            "Stai risparmiando ${estimate.formattedSavings} grazie a agevolazioni di fascia o tariffa forfettaria!"
                                        } else {
                                            "In linea con la tariffa locale rilevata (€${String.format(java.util.Locale.ITALY, "%.2f", estimate.appliedHourlyRateEur)}/h)"
                                        },
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Cost Breakdown Items
                        Text(
                            text = "Dettaglio componenti di costo:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        estimate.costBreakdown.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (item.isDiscountOrFree) AvailGreen else primaryText
                                    )
                                    Text(
                                        text = item.detail,
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                }
                                Text(
                                    text = if (item.amountEur == 0.0) "Gratis" else String.format(java.util.Locale.ITALY, "%s€ %.2f", if (item.amountEur < 0) "" else "", item.amountEur),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isDiscountOrFree) AvailGreen else primaryText
                                )
                            }
                        }

                        // Fine risk protection footnote
                        if (estimate.potentialFineRiskEur > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = RomanGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Impostando il timer eviti possibili sanzioni per sosta scaduta",
                                    fontSize = 10.sp,
                                    color = RomanGold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fuel Cost + Parking Tariff Cost-Effectiveness Comparator
            var localRoundTrip by remember(isRoundTripFuel) { mutableStateOf(isRoundTripFuel) }
            val effectiveRoundTrip = if (onToggleRoundTripFuel != null) isRoundTripFuel else localRoundTrip
            val resolvedComparisons = remember(
                locationCostComparisons,
                availableAreas,
                selectedArea,
                currentDurationMinutes,
                vehicleFuelType,
                vehiclePermit,
                historicalTariffs,
                effectiveRoundTrip,
                isRoundTripFuel
            ) {
                if (locationCostComparisons.isNotEmpty() && effectiveRoundTrip == isRoundTripFuel) {
                    locationCostComparisons
                } else if (availableAreas.isNotEmpty()) {
                    val fallbackOrigin = selectedArea?.let { LatLng(it.latitude, it.longitude) }
                        ?: LatLng(availableAreas.first().latitude, availableAreas.first().longitude)
                    ParkingFuelCostComparator.compareLocationsCostEffectiveness(
                        origin = fallbackOrigin,
                        areas = availableAreas,
                        durationMinutes = currentDurationMinutes,
                        fuelType = vehicleFuelType,
                        vehiclePermit = vehiclePermit,
                        historicalTariffs = historicalTariffs,
                        roundTrip = effectiveRoundTrip
                    )
                } else {
                    emptyList()
                }
            }

            if (resolvedComparisons.isNotEmpty()) {
                val activeComparison = resolvedComparisons.find { it.area.id == selectedArea?.id }
                    ?: resolvedComparisons.first()

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = fuelCardBg),
                    border = BorderStroke(1.2.dp, cyanAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fuel_parking_cost_comparison_section")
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
                                Icon(
                                    imageVector = Icons.Default.LocalGasStation,
                                    contentDescription = "Costo carburante e sosta",
                                    tint = cyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Column {
                                    Text(
                                        text = "Carburante + Sosta (${vehicleFuelType.label})",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${activeComparison.fuelTripCost.travelDistanceKm} km • ${activeComparison.fuelTripCost.unitsConsumed} ${activeComparison.fuelTripCost.unitLabel}",
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (onToggleRoundTripFuel != null) {
                                        onToggleRoundTripFuel()
                                    } else {
                                        localRoundTrip = !localRoundTrip
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, cyanAccent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("toggle_round_trip_fuel")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Alterna sola andata o andata e ritorno",
                                    tint = cyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (effectiveRoundTrip) "A/R (2x)" else "Solo Andata",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cyanAccent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Combined Total Summary Banner for active area
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bannerBg,
                            border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("combined_fuel_plus_parking_total")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Totale Stimato Viaggio + Sosta",
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                    Text(
                                        text = "Carb. ${activeComparison.formattedFuelCost} + Sosta ${activeComparison.formattedParkingFee}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cyanAccent
                                    )
                                }
                                Text(
                                    text = activeComparison.formattedTotalCost,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    color = RomanGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Confronto Convenienza Zone (${resolvedComparisons.take(4).size} opzioni ordinate):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RomanGold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        resolvedComparisons.take(4).forEach { item ->
                            val isSelectedCard = item.area.id == selectedArea?.id
                            val borderAccent = when {
                                isSelectedCard -> cyanAccent
                                item.isBestValue -> AvailGreen
                                else -> cardBorder
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelectedCard) {
                                    if (isNight) Color(0xFF182A42) else MaterialTheme.colorScheme.secondaryContainer
                                } else bannerBg,
                                border = BorderStroke(if (isSelectedCard || item.isBestValue) 1.3.dp else 1.dp, borderAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { onAreaChange(item.area) }
                                    .testTag("cost_comparison_item_${item.area.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "#${item.costEffectivenessRank} ${item.area.name}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (item.isBestValue) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = AvailGreen
                                                ) {
                                                    Text(
                                                        text = "TOP",
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.Black,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = item.efficiencyVerdictIt,
                                            fontSize = 9.5.sp,
                                            color = if (item.area.baselineAvailability <= 20) AvailRed else secondaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.fuelTripCost.travelDistanceKm}km • Carb. ${item.formattedFuelCost} + Sosta ${item.formattedParkingFee}",
                                            fontSize = 9.5.sp,
                                            color = cyanAccent
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = item.formattedTotalCost,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (item.isCheapestTotal) AvailGreen else RomanGold
                                        )
                                        OutlinedButton(
                                            onClick = { onAreaChange(item.area) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, if (isSelectedCard) cyanAccent else RomanGold),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("btn_select_cost_effective_${item.area.id}")
                                        ) {
                                            Text(
                                                text = if (isSelectedCard) "Scelto" else "Scegli",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelectedCard) cyanAccent else RomanGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Interactive EV Charging kWh Estimator Card
            var showEvCalc by remember { mutableStateOf(selectedArea?.hasEvCharging == true || vehiclePermit == VehiclePermitType.ELECTRIC_VEHICLE) }
            var kwhNeeded by remember { mutableDoubleStateOf(25.0) }
            var chargerPowerKw by remember { mutableDoubleStateOf(22.0) }
            val evEstimate = ParkingPriceEstimator.estimateEvChargingCost(
                kwhNeeded = kwhNeeded,
                chargerPowerKw = chargerPowerKw
            )
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = evCardBg),
                border = BorderStroke(1.dp, AvailGreen.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("ev_charging_estimator_card")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showEvCalc = !showEvCalc },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ElectricCar,
                                contentDescription = "Simulatore Ricarica EV",
                                tint = AvailGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Simulatore Ricarica Colonnina EV",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AvailGreen
                            )
                        }
                        Text(
                            text = if (showEvCalc) "Nascondi" else "Apri ⚡",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }

                    if (showEvCalc) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Energia desiderata: ${kwhNeeded.toInt()} kWh • +${evEstimate.estimatedRangeAddedKm} km autonomia",
                            fontSize = 11.sp,
                            color = primaryText,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = kwhNeeded.toFloat(),
                            onValueChange = { kwhNeeded = it.toDouble() },
                            valueRange = 5f..80f,
                            colors = SliderDefaults.colors(
                                thumbColor = AvailGreen,
                                activeTrackColor = AvailGreen
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("ev_kwh_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7.4 to "7kW AC", 22.0 to "22kW AC", 50.0 to "50kW DC", 150.0 to "150kW HPC").forEach { (kw, label) ->
                                val selected = chargerPowerKw == kw
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) AvailGreen.copy(alpha = 0.25f) else bannerBg,
                                    border = BorderStroke(1.dp, if (selected) AvailGreen else cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { chargerPowerKw = kw }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) AvailGreen else secondaryText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tempo stimato: ${evEstimate.estimatedMinutesToTarget} min",
                                fontSize = 11.sp,
                                color = secondaryText
                            )
                            Text(
                                text = String.format(java.util.Locale.ITALY, "Stima Ricarica: € %.2f", evEstimate.chargingCostEur),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AvailGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Apply to meter timer (CTA)
                Button(
                    onClick = onApplyToMeter,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RomanGold),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("btn_apply_to_meter")
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Imposta Timer Sosta",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }

                // Save estimate to Firestore Cloud
                OutlinedButton(
                    onClick = onSaveEstimate,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, cyanAccent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_save_estimate")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        tint = cyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Salva",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = cyanAccent
                    )
                }
            }

            // Quick navigation link to the estimated spot
            selectedArea?.let { area ->
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onStartNavigation(area)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isNight) Color(0xFF1B2A3D) else MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_navigate_to_estimated_area")
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        tint = cyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Naviga a ${area.name}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cyanAccent
                    )
                }
            }
        }
    }
}
