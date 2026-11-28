package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import com.example.data.model.ZtlZone
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.ZtlMonitorServiceStatus

/**
 * Bottom sheet that allows users to quickly toggle the visibility of ZTL zones
 * on the map overlay, with presets for 'All', 'Only Active Now', and 'None',
 * plus live GeoJSON GPS/Geofence Sentinel monitoring controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZtlVisibilityBottomSheet(
    isZtlLayerVisible: Boolean,
    visibleZtlZoneIds: Set<String>,
    ztlZones: List<ZtlZone>,
    onToggleMasterZtlLayer: () -> Unit,
    onToggleZoneVisibility: (String) -> Unit,
    onSetAllZonesVisible: (Boolean) -> Unit,
    onSetOnlyActiveZonesVisible: () -> Unit,
    onDismiss: () -> Unit,
    isZtlGeoJsonMonitorEnabled: Boolean = true,
    ztlMonitorServiceStatus: ZtlMonitorServiceStatus = ZtlMonitorServiceStatus(),
    onToggleZtlGeoJsonMonitor: ((Boolean) -> Unit)? = null,
    onSimulateGeoJsonZtlEntry: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNight = LocalNightModeActive.current
    val sheetBg = if (isNight) Color(0xFF191D24) else MaterialTheme.colorScheme.surface
    val cardBg = if (isNight) Color(0xFF222832) else MaterialTheme.colorScheme.surfaceVariant
    val sentinelCardBg = if (isNight) Color(0xFF1F2631) else MaterialTheme.colorScheme.surfaceVariant
    val presetBg = if (isNight) Color(0xFF232A36) else MaterialTheme.colorScheme.surfaceVariant
    val zoneItemBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val subtleBorder = if (isNight) Color(0x33FFFFFF) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        modifier = Modifier.testTag("ztl_visibility_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerracottaPrimary.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, TerracottaPrimary),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = TerracottaPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "VISIBILITÀ ZONE ZTL",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = primaryText
                        )
                        Text(
                            text = "Personalizza perimetri e varchi sulla mappa",
                            fontSize = 11.sp,
                            color = RomanGold
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("close_ztl_visibility_sheet_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Chiudi",
                        tint = secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Master Toggle Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, if (isZtlLayerVisible) TerracottaPrimary else subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isZtlLayerVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = if (isZtlLayerVisible) TerracottaPrimary else Color.Gray,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Layer ZTL Generale Mappa",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Text(
                                text = if (isZtlLayerVisible) "Tutti i perimetri selezionati visibili" else "Layer ZTL disattivato",
                                fontSize = 10.sp,
                                color = secondaryText
                            )
                        }
                    }

                    Switch(
                        checked = isZtlLayerVisible,
                        onCheckedChange = { onToggleMasterZtlLayer() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TerracottaPrimary
                        ),
                        modifier = Modifier.testTag("master_ztl_layer_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sentinel GPS ZTL (GeoJSON) Live Push Alert Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = sentinelCardBg),
                border = BorderStroke(
                    1.dp,
                    if (isZtlGeoJsonMonitorEnabled) AvailGreen.copy(alpha = 0.7f) else subtleBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ztl_geojson_sentinel_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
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
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = "Sentinel GPS GeoJSON",
                                tint = if (isZtlGeoJsonMonitorEnabled) AvailGreen else Color.Gray,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Sentinel GPS ZTL (GeoJSON)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (ztlMonitorServiceStatus.isRunning) {
                                            AvailGreen.copy(alpha = 0.2f)
                                        } else {
                                            RomanGold.copy(alpha = 0.18f)
                                        }
                                    ) {
                                        Text(
                                            text = if (ztlMonitorServiceStatus.isRunning) "LIVE GPS" else if (isZtlGeoJsonMonitorEnabled) "PRONTO" else "PAUSA",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ztlMonitorServiceStatus.isRunning) AvailGreen else RomanGold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${ztlMonitorServiceStatus.monitoredGeoJsonZonesCount} zone GeoJSON • ${ztlMonitorServiceStatus.registeredGeofencesCount} geofence",
                                    fontSize = 10.sp,
                                    color = secondaryText
                                )
                            }
                        }

                        Switch(
                            checked = isZtlGeoJsonMonitorEnabled,
                            onCheckedChange = { enabled ->
                                onToggleZtlGeoJsonMonitor?.invoke(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AvailGreen
                            ),
                            modifier = Modifier.testTag("ztl_geojson_monitor_switch")
                        )
                    }

                    if (onSimulateGeoJsonZtlEntry != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onSimulateGeoJsonZtlEntry,
                            border = BorderStroke(1.dp, TerracottaPrimary.copy(alpha = 0.85f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_simulate_geojson_ztl_entry")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = RomanGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Simula Ingresso ZTL (GeoJSON)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Preset Action Chips
            Text(
                text = "Preimpostazioni Rapide:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = presetBg,
                    border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.5f)),
                    onClick = { onSetAllZonesVisible(true) },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("preset_ztl_all_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = RomanGold, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tutte", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryText)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = presetBg,
                    border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.5f)),
                    onClick = { onSetOnlyActiveZonesVisible() },
                    modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp).testTag("preset_ztl_only_active_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(AvailRed, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Solo Attive Ora", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryText)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = presetBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    onClick = { onSetAllZonesVisible(false) },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("preset_ztl_none_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = secondaryText, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nessuna", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = secondaryText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Zones List with individual toggles
            Text(
                text = if (ztlZones.isNotEmpty()) "Zone ZTL / Ambientali Rilevate:" else "Nessuna ZTL attiva nella tua area locale",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (ztlZones.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = zoneItemBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nessun varco ZTL o zona ambientale registrata nel raggio attuale. Circolazione libera.",
                        fontSize = 12.sp,
                        color = AvailGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ztlZones.forEach { zone ->
                    val isActiveNow = zone.isCurrentlyActive()
                    val isZoneVisible = isZtlLayerVisible && (visibleZtlZoneIds.isEmpty() || zone.id in visibleZtlZoneIds)

                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = zoneItemBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleZoneVisibility(zone.id) }
                            .testTag("ztl_zone_item_${zone.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = zone.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (isActiveNow) AvailRed.copy(alpha = 0.2f) else AvailGreen.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = if (isActiveNow) "ATTIVA ORA" else "Non attiva",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActiveNow) AvailRed else AvailGreen,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Text(
                                    text = "Orari: ${zone.dayActiveSchedule}",
                                    fontSize = 10.sp,
                                    color = secondaryText
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = RomanGold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${zone.gates.size} varchi elettronici monitorati",
                                        fontSize = 9.sp,
                                        color = RomanGold
                                    )
                                }
                            }

                            Switch(
                                checked = isZoneVisible,
                                onCheckedChange = { onToggleZoneVisibility(zone.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = if (isActiveNow) TerracottaPrimary else RomanGold
                                ),
                                modifier = Modifier.testTag("ztl_toggle_${zone.id}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_close_ztl_visibility_sheet")
            ) {
                Text(
                    text = "Applica & Visualizza Mappa",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
