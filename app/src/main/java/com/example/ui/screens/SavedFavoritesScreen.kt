package com.example.ui.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import com.example.data.model.AvailabilityLevel
import com.example.data.model.FavoriteQuickAccessItem
import com.example.data.model.MicroArea
import com.example.data.model.NavigationTravelMode
import com.example.data.model.SavedCarLocation
import com.example.data.model.UserSettings
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import androidx.compose.material.icons.filled.MyLocation
import com.example.util.NavigationHelper
import com.example.widget.FavoriteParkingWidgetUpdater
import com.google.android.gms.maps.model.LatLng

data class TerminiStreetPreset(
    val name: String,
    val street: String,
    val lat: Double,
    val lng: Double,
    val tariff: String,
    val hasEv: Boolean = false,
    val isZtl: Boolean = false
)

val TERMINI_ESQUILINO_STREET_PRESETS = listOf(
    TerminiStreetPreset(
        name = "Via Giolitti (Termini FS)",
        street = "Via Giovanni Giolitti",
        lat = 41.8978,
        lng = 12.5042,
        tariff = "1,50 €/h",
        hasEv = true,
        isZtl = false
    ),
    TerminiStreetPreset(
        name = "Via Marsala (Termini Nord)",
        street = "Via Marsala",
        lat = 41.9025,
        lng = 12.5015,
        tariff = "1,50 €/h",
        hasEv = false,
        isZtl = false
    ),
    TerminiStreetPreset(
        name = "Piazza dei Cinquecento (Capolinea FS)",
        street = "Piazza dei Cinquecento",
        lat = 41.9015,
        lng = 12.5002,
        tariff = "2,00 €/h",
        hasEv = true,
        isZtl = false
    ),
    TerminiStreetPreset(
        name = "Via Cavour (Esquilino)",
        street = "Via Cavour",
        lat = 41.8967,
        lng = 12.4988,
        tariff = "1,50 €/h",
        hasEv = false,
        isZtl = true
    ),
    TerminiStreetPreset(
        name = "Piazza Vittorio Emanuele II",
        street = "Piazza Vittorio Emanuele II",
        lat = 41.8948,
        lng = 12.5046,
        tariff = "Gratis (Strisce Bianche)",
        hasEv = true,
        isZtl = false
    ),
    TerminiStreetPreset(
        name = "Via Merulana (Asse Esquilino)",
        street = "Via Merulana",
        lat = 41.8920,
        lng = 12.5018,
        tariff = "1,50 €/h",
        hasEv = false,
        isZtl = false
    ),
    TerminiStreetPreset(
        name = "Via Principe Amedeo",
        street = "Via Principe Amedeo",
        lat = 41.8985,
        lng = 12.5022,
        tariff = "1,50 €/h",
        hasEv = false,
        isZtl = true
    ),
    TerminiStreetPreset(
        name = "Via Daniele Manin",
        street = "Via Daniele Manin",
        lat = 41.8998,
        lng = 12.4975,
        tariff = "1,50 €/h",
        hasEv = false,
        isZtl = false
    )
)

@Composable
fun SavedFavoritesScreen(
    savedAreas: List<MicroArea>,
    userSettings: UserSettings,
    isCloudSynced: Boolean,
    onSelectArea: (MicroArea) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onStartNavigation: (MicroArea) -> Unit,
    onExploreMap: () -> Unit,
    onSaveCustomAddress: ((name: String, street: String, lat: Double, lng: Double) -> Unit)? = null,
    savedCarLocation: SavedCarLocation? = null,
    onOpenSavedCar: (() -> Unit)? = null,
    favoriteAlertThreshold: Int = 50,
    favoriteAlertsEnabled: Boolean = true,
    onSetFavoriteAlertThreshold: ((Int) -> Unit)? = null,
    onToggleFavoriteAlerts: ((Boolean) -> Unit)? = null,
    onTestFavoriteAlert: (() -> Unit)? = null,
    monitoredSpotAlertsEnabled: Boolean = true,
    mutedMonitoredAreaIds: Set<String> = emptySet(),
    onToggleMonitoredSpotAlerts: ((Boolean) -> Unit)? = null,
    onToggleAreaSpotMonitoring: ((String) -> Unit)? = null,
    onSimulateMonitoredSpotFreed: ((String?) -> Unit)? = null,
    surroundingDecongestionAlertsEnabled: Boolean = true,
    onToggleSurroundingDecongestionAlerts: ((Boolean) -> Unit)? = null,
    onSimulateSurroundingZoneDecongestion: ((String?) -> Unit)? = null,
    widgetSnapshot: com.example.data.model.FavoriteParkingWidgetSnapshot? = null,
    primaryWidgetFavoriteId: String? = null,
    onPinHomeWidget: (() -> Unit)? = null,
    onRefreshHomeWidget: (() -> Unit)? = null,
    onSetPrimaryWidgetFavorite: ((String) -> Unit)? = null,
    onOpenPriceEstimator: ((MicroArea) -> Unit)? = null,
    currentLocation: LatLng? = null,
    currentCityName: String = "Zona Corrente",
    quickAccessFavorites: List<FavoriteQuickAccessItem> = emptyList(),
    lowSpotsAlertsEnabled: Boolean = true,
    lowSpotsThreshold: Int = 5,
    mutedLowSpotsAreaIds: Set<String> = emptySet(),
    onToggleLowSpotsAlerts: ((Boolean) -> Unit)? = null,
    onToggleAreaLowSpotsAlert: ((String) -> Unit)? = null,
    onSimulateLowSpotsAlert: ((String?) -> Unit)? = null,
    onToggleFavoriteQuickPin: ((String) -> Unit)? = null,
    onRecordFavoriteUsage: ((String) -> Unit)? = null,
    onStartNavigationWithMode: ((MicroArea, NavigationTravelMode) -> Unit)? = null,
    onShareArea: ((MicroArea) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isItalian = userSettings.language == "it"
    val isNight = LocalNightModeActive.current
    val context = LocalContext.current
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var selectedFavNavMode by remember { mutableStateOf(NavigationTravelMode.DRIVE) }

    val screenBg = if (isNight) Color(0xFF0A0D12) else MaterialTheme.colorScheme.background
    val headerBg = if (isNight) Color(0xFF131820) else MaterialTheme.colorScheme.surface
    val cardBg = if (isNight) Color(0xFF161C24) else MaterialTheme.colorScheme.surface
    val subCardBg = if (isNight) Color(0xFF141D2B) else MaterialTheme.colorScheme.surfaceVariant
    val presetBg = if (isNight) Color(0xFF0F141C) else MaterialTheme.colorScheme.surfaceVariant
    val chipNeutralBg = if (isNight) Color(0xFF1E2530) else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF283444) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) Color(0xFF00E5FF) else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)
    val redAccent = if (isNight) Color(0xFFFF8A80) else Color(0xFFC62828)

    val quickAccessById = remember(quickAccessFavorites) {
        quickAccessFavorites.associateBy { it.area.id }
    }
    val orderedSavedAreas = remember(savedAreas, quickAccessFavorites) {
        if (quickAccessFavorites.isEmpty()) {
            savedAreas
        } else {
            val savedById = savedAreas.associateBy { it.id }
            val orderedFromQuick = quickAccessFavorites.mapNotNull { savedById[it.area.id] }
            val remaining = savedAreas.filter { area -> quickAccessFavorites.none { it.area.id == area.id } }
            orderedFromQuick + remaining
        }
    }

    val activePresets = remember(currentCityName, currentLocation) {
        if (currentCityName.contains("Roma", ignoreCase = true) ||
            currentCityName.contains("Termini", ignoreCase = true)
        ) {
            TERMINI_ESQUILINO_STREET_PRESETS
        } else {
            val baseLat = currentLocation?.latitude ?: 45.4642
            val baseLng = currentLocation?.longitude ?: 9.1900
            listOf(
                TerminiStreetPreset(
                    name = "Centro $currentCityName",
                    street = "Piazza Centrale, $currentCityName",
                    lat = baseLat,
                    lng = baseLng,
                    tariff = "Sosta Locale"
                ),
                TerminiStreetPreset(
                    name = "Stazione / Nodo Mobilità",
                    street = "Stazione di $currentCityName",
                    lat = baseLat + 0.0022,
                    lng = baseLng - 0.0018,
                    tariff = "Interscambio EV",
                    hasEv = true
                ),
                TerminiStreetPreset(
                    name = "Parcheggio Scambiatore Nord",
                    street = "Area Scambiatore Nord, $currentCityName",
                    lat = baseLat - 0.0025,
                    lng = baseLng + 0.0021,
                    tariff = "Gratis (Strisce Bianche)"
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .testTag("saved_favorites_screen")
    ) {
        // Section Header
        Surface(
            color = headerBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = TerracottaPrimary.copy(alpha = 0.2f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = TerracottaPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isItalian) "Preferiti & Indirizzi Salvati" else "Saved Favorites & Streets",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = goldAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isCloudSynced) "Firestore Cloud + Cache • $currentCityName" else "Cache Locale • $currentCityName",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = goldAccent
                                )
                            }
                        }
                    }

                    // Add Favorite Street / Address Button
                    Button(
                        onClick = { showAddAddressDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_add_favorite_address")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isItalian) "+ Aggiungi" else "+ Add",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Cloud Sync Status Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val syncStatusColor = if (isCloudSynced) greenAccent else goldAccent
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCloudSynced) greenAccent.copy(alpha = if (isNight) 0.22f else 0.12f) else goldAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, syncStatusColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = syncStatusColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isCloudSynced) "Firestore Sincronizzato" else "Solo Locale (Accedi per Sync Cloud)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = syncStatusColor
                            )
                        }
                    }

                    // Quick access to Saved Car if present
                    if (savedCarLocation != null && onOpenSavedCar != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isNight) Color(0xFF1E2838) else cyanAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onOpenSavedCar() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = cyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Auto parcheggiata",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cyanAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unified scrollable content for all phone & tablet viewports
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("saved_favorites_list"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "quick_presets_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(presetBg, RoundedCornerShape(12.dp))
                        .padding(vertical = 8.dp)
                ) {
            Text(
                text = "Scorciatoie rapide ($currentCityName):",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = goldAccent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentLocation != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isNight) Color(0xFF102A24) else greenAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, greenAccent),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    onSaveCustomAddress?.invoke(
                                        "Posizione GPS ($currentCityName)",
                                        currentCityName,
                                        currentLocation.latitude,
                                        currentLocation.longitude
                                    )
                                }
                                .testTag("btn_save_current_gps_favorite")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Salva posizione attuale",
                                    tint = greenAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Salva Posizione Attuale",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = greenAccent
                                )
                            }
                        }
                    }
                }
                items(activePresets) { preset ->
                    val isAlreadySaved = savedAreas.any { it.name.contains(preset.name.take(12), ignoreCase = true) || it.streetName.equals(preset.street, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAlreadySaved) TerracottaPrimary.copy(alpha = 0.22f) else chipNeutralBg,
                        border = BorderStroke(1.dp, if (isAlreadySaved) TerracottaPrimary else borderColor),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                onSaveCustomAddress?.invoke(preset.name, preset.street, preset.lat, preset.lng)
                            }
                            .testTag("preset_street_chip_${preset.name.take(6)}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isAlreadySaved) Icons.Default.Check else Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (isAlreadySaved) TerracottaPrimary else secondaryText,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = preset.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isAlreadySaved) primaryText else secondaryText
                            )
                        }
                    }
                }
            }
                }
            }

            item(key = "push_settings_card") {
                // Push Notification Availability Alert Configuration Card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = subCardBg),
                    border = BorderStroke(1.dp, if (isNight) Color(0xFF1E3A5F) else borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_availability_push_settings_card")
                ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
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
                        Surface(
                            shape = CircleShape,
                            color = cyanAccent.copy(alpha = 0.15f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = cyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Avvisi FCM Posti nei Preferiti",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Text(
                                text = "Push FCM & monitoraggio: avviso se disponibilità > $favoriteAlertThreshold%",
                                fontSize = 10.sp,
                                color = secondaryText
                            )
                        }
                    }

                    Switch(
                        checked = favoriteAlertsEnabled,
                        onCheckedChange = { onToggleFavoriteAlerts?.invoke(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cyanAccent,
                            checkedTrackColor = cyanAccent.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("toggle_favorite_push_switch")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (favoriteAlertsEnabled) cyanAccent.copy(alpha = 0.12f) else chipNeutralBg,
                    border = BorderStroke(1.dp, if (favoriteAlertsEnabled) cyanAccent.copy(alpha = 0.45f) else borderColor),
                    modifier = Modifier.testTag("fcm_push_status_badge")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (favoriteAlertsEnabled) {
                                "FCM Push Attivo (${if (isCloudSynced) "Firestore" else "Locale"})"
                            } else {
                                "FCM Push Disattivato"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (favoriteAlertsEnabled) cyanAccent else secondaryText
                        )
                        Text(
                            text = "Soglia >$favoriteAlertThreshold%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = goldAccent
                        )
                    }
                }

                if (favoriteAlertsEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Soglia minima di attivazione notifica:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = goldAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(40, 50, 60, 75).forEach { thresholdVal ->
                            val isSelected = favoriteAlertThreshold == thresholdVal
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) cyanAccent.copy(alpha = 0.22f) else chipNeutralBg,
                                border = BorderStroke(1.dp, if (isSelected) cyanAccent else borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { onSetFavoriteAlertThreshold?.invoke(thresholdVal) }
                                    .testTag("threshold_chip_$thresholdVal")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$thresholdVal%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) cyanAccent else primaryText
                                    )
                                    Text(
                                        text = if (thresholdVal == 50) "Consigliata" else if (thresholdVal < 50) "Moderata" else "Alta",
                                        fontSize = 9.sp,
                                        color = if (isSelected) primaryText else secondaryText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Instant Spot-Release Push Toggle (monitors all non-muted saved favorites)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avviso Immediato Posto Liberato",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = greenAccent
                            )
                            Text(
                                text = "Push istantaneo quando un posto si libera in un parcheggio salvato monitorato",
                                fontSize = 10.sp,
                                color = secondaryText
                            )
                        }
                        Switch(
                            checked = monitoredSpotAlertsEnabled,
                            onCheckedChange = { onToggleMonitoredSpotAlerts?.invoke(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = greenAccent,
                                checkedTrackColor = greenAccent.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("toggle_monitored_spot_release_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Surrounding Zone Decongestion Push Toggle (~850m radius around saved favorites)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Decongestione Zona Circostante (~850m)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cyanAccent
                            )
                            Text(
                                text = "Push in tempo reale quando la zona attorno al preferito diventa meno congestionata",
                                fontSize = 10.sp,
                                color = secondaryText
                            )
                        }
                        Switch(
                            checked = surroundingDecongestionAlertsEnabled,
                            onCheckedChange = { onToggleSurroundingDecongestionAlerts?.invoke(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cyanAccent,
                                checkedTrackColor = cyanAccent.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("toggle_surrounding_decongestion_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onTestFavoriteAlert?.invoke() },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNight) Color(0xFF1E3A5F) else cyanAccent.copy(alpha = 0.14f)
                            ),
                            border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_test_favorite_alert")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Test Soglia >%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = cyanAccent
                            )
                        }

                        Button(
                            onClick = { onSimulateMonitoredSpotFreed?.invoke(savedAreas.firstOrNull()?.id) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNight) Color(0xFF123828) else greenAccent.copy(alpha = 0.14f)
                            ),
                            border = BorderStroke(1.dp, greenAccent.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_simulate_monitored_spot_freed")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = null,
                                tint = greenAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Simula Posto Libero",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = greenAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { onSimulateSurroundingZoneDecongestion?.invoke(savedAreas.firstOrNull()?.id) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isNight) Color(0xFF102A3A) else cyanAccent.copy(alpha = 0.14f)
                        ),
                        border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_simulate_surrounding_decongestion")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Simula Decongestione Zona Circostante",
                            tint = cyanAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Simula Zona Scorrevole (-Congestione)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }
                }
            }
        }
            }

            item(key = "home_widget_preview_item") {
                // Home Screen Live Widget Preview & Pinning Card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isNight) Color(0xFF101926) else cardBg),
                    border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_widget_preview_card")
                ) {
            val activeSnap = widgetSnapshot
            val spotsCount = activeSnap?.nearbySpotsCount ?: 0
            val favLabel = if (activeSnap?.hasFavorite == true) activeSnap.favoriteName else (savedAreas.firstOrNull()?.name ?: "Nessun preferito")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cyanAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = "Widget Schermata Home",
                                tint = cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Widget Home Live: $spotsCount posti vicini",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                        Text(
                            text = "Preferito collegato: $favLabel",
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onRefreshHomeWidget?.invoke() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_refresh_home_widget")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Aggiorna Widget Home",
                            tint = cyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Button(
                        onClick = { onPinHomeWidget?.invoke() },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_pin_home_widget")
                    ) {
                        Text(
                            text = "Aggiungi alla Home",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isNight) Color.Black else Color.White
                        )
                    }
                }
            }
            }
            }

            item(key = "low_spots_alert_settings_item") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isNight) Color(0xFF1F1620) else Color(0xFFFFF1F2)),
                    border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorite_low_spots_settings_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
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
                                    color = AvailRed.copy(alpha = 0.16f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = "Avvisi Sotto Soglia Posti",
                                            tint = redAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Avviso Esaurimento (< $lowSpotsThreshold posti)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    Text(
                                        text = "Servizio in tempo reale Room: notifica quando restano meno di $lowSpotsThreshold posti liberi",
                                        fontSize = 10.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                            Switch(
                                checked = lowSpotsAlertsEnabled,
                                onCheckedChange = { onToggleLowSpotsAlerts?.invoke(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = redAccent,
                                    checkedTrackColor = AvailRed.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("toggle_low_spots_alerts_switch")
                            )
                        }

                        if (onSimulateLowSpotsAlert != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onSimulateLowSpotsAlert.invoke(orderedSavedAreas.firstOrNull()?.id) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isNight) Color(0xFF4A1820) else AvailRed.copy(alpha = 0.14f)
                                ),
                                border = BorderStroke(1.dp, AvailRed.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_simulate_low_spots_alert")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Simula Avviso Meno di 5 Posti",
                                    tint = redAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Simula Avviso < $lowSpotsThreshold Posti Rimasti",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = redAccent
                                )
                            }
                        }
                    }
                }
            }

            if (orderedSavedAreas.isNotEmpty()) {
                item(key = "favorites_multimodal_mode_bar") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favorites_multimodal_mode_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(NavigationTravelMode.entries.toList(), key = { it.name }) { mode ->
                            val isSelected = selectedFavNavMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) cyanAccent.copy(alpha = 0.2f) else chipNeutralBg,
                                border = BorderStroke(1.dp, if (isSelected) cyanAccent else borderColor),
                                onClick = { selectedFavNavMode = mode },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("fav_mode_chip_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            NavigationTravelMode.DRIVE -> Icons.Default.DirectionsCar
                                            NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                            NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                            NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                            NavigationTravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                        },
                                        contentDescription = mode.labelIt,
                                        tint = if (isSelected) cyanAccent else secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = mode.shortLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) cyanAccent else primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (orderedSavedAreas.isEmpty()) {
                item(key = "empty_favorites_state") {
                    // Friendly Empty State with instant suggestions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = TerracottaPrimary.copy(alpha = 0.15f),
                            border = BorderStroke(1.5.dp, TerracottaPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = TerracottaPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = if (isItalian) "Nessun indirizzo salvato nei Preferiti" else "No saved favorites yet",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (isItalian)
                                "Salva qui le tue vie e parcheggi frequenti in $currentCityName o qualsiasi località nel mondo. Vengono salvati localmente in Room e sincronizzati sul cloud per un accesso rapido a 1-tap."
                            else
                                "Save your frequent streets and parking spots in $currentCityName or anywhere worldwide. Saved in local Room database and synced to cloud.",
                            fontSize = 12.sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddAddressDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_empty_add_favorite")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isItalian) "Aggiungi Indirizzo" else "Add Street",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            OutlinedButton(
                                onClick = onExploreMap,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RomanGold),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("explore_map_from_saved_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalParking,
                                    contentDescription = null,
                                    tint = RomanGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isItalian) "Esplora Mappa" else "Explore Map",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RomanGold
                                )
                            }
                        }
                    }
                }
            } else {
                items(orderedSavedAreas, key = { it.id }) { area ->
                    val quickMeta = quickAccessById[area.id]
                    val remainingSpots = quickMeta?.availableSpots
                        ?: FavoriteParkingWidgetUpdater.estimateDirectFreeSpots(area, emptyList())
                    val isPinnedQuick = quickMeta?.isPinnedQuickAccess == true
                    val usageCount = quickMeta?.usageCount ?: 0
                    val isLowSpots = remainingSpots < lowSpotsThreshold
                    val availColor = when (area.availabilityLevel) {
                        AvailabilityLevel.HIGH -> AvailGreen
                        AvailabilityLevel.MEDIUM -> AvailAmber
                        AvailabilityLevel.LOW -> AvailRed
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isLowSpots -> AvailRed.copy(alpha = 0.7f)
                                isPinnedQuick -> goldAccent.copy(alpha = 0.7f)
                                else -> borderColor
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onRecordFavoriteUsage?.invoke(area.id)
                                onSelectArea(area)
                            }
                            .testTag("favorite_card_${area.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Top Row: Title, Availability Badge, Pin & Remove Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = area.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    Text(
                                        text = "${area.streetName} • ~${userSettings.formatDistance(area.distanceMeters)}" +
                                            if (usageCount > 0) " • $usageCount usi" else "",
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isLowSpots) AvailRed else availColor
                                    ) {
                                        Text(
                                            text = if (isLowSpots) "⚠️ $remainingSpots posti" else "$remainingSpots posti (${area.baselineAvailability}%)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (onShareArea != null) {
                                                onShareArea(area)
                                            } else {
                                                com.example.util.ParkingSpotShareHelper.shareParkingSpot(
                                                    context = context,
                                                    area = area,
                                                    estimatedFreeSpots = remainingSpots,
                                                    cityName = currentCityName,
                                                    isItalian = isItalian
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("fav_share_btn_${area.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Condividi disponibilità ${area.name}",
                                            tint = cyanAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleFavoriteQuickPin?.invoke(area.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pin_quick_access_btn_${area.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isPinnedQuick) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = if (isPinnedQuick) "Rimuovi da Accesso Rapido" else "Fissa in Accesso Rapido",
                                            tint = if (isPinnedQuick) goldAccent else secondaryText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleFavorite(area.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("remove_fav_btn_${area.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = "Rimuovi dai preferiti",
                                            tint = TerracottaPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Features & Info Pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isNight) Color(0xFF1E2836) else Color(0xFFE0F2FE)
                                ) {
                                    Text(
                                        text = userSettings.formatTariff(area.blueLineTariff),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isNight) Color(0xFF90CAF9) else Color(0xFF0369A1),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }

                                if (area.whiteLineSpots > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = greenAccent.copy(alpha = if (isNight) 0.2f else 0.12f)
                                    ) {
                                        Text(
                                            text = "${area.whiteLineSpots} bianche gratis",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = greenAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (area.hasEvCharging) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = goldAccent.copy(alpha = if (isNight) 0.2f else 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ElectricCar,
                                                contentDescription = null,
                                                tint = goldAccent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("EV Hub", fontSize = 10.sp, color = goldAccent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (area.isZtlBoundary) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFFF5252).copy(alpha = if (isNight) 0.2f else 0.12f)
                                    ) {
                                        Text(
                                            text = "Limite ZTL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = redAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Per-Area Push Monitoring & Widget Pin Controls
                            val isAreaMonitored = monitoredSpotAlertsEnabled && !mutedMonitoredAreaIds.contains(area.id)
                            val isPinnedForWidget = primaryWidgetFavoriteId == area.id ||
                                (primaryWidgetFavoriteId.isNullOrBlank() && savedAreas.firstOrNull()?.id == area.id)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleAreaSpotMonitoring?.invoke(area.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isAreaMonitored) greenAccent else borderColor),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isAreaMonitored) greenAccent.copy(alpha = 0.14f) else Color.Transparent
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("monitor_fav_btn_${area.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isAreaMonitored) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                        contentDescription = if (isAreaMonitored) "Monitoraggio attivo" else "Monitoraggio disattivato",
                                        tint = if (isAreaMonitored) greenAccent else secondaryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isAreaMonitored) "Monitoraggio ON" else "Monitora Posti",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAreaMonitored) greenAccent else secondaryText
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onSetPrimaryWidgetFavorite?.invoke(area.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isPinnedForWidget) cyanAccent else borderColor),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isPinnedForWidget) cyanAccent.copy(alpha = 0.14f) else Color.Transparent
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pin_widget_fav_btn_${area.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Widgets,
                                        contentDescription = "Collega al Widget Home",
                                        tint = if (isPinnedForWidget) cyanAccent else secondaryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isPinnedForWidget) "Nel Widget ✓" else "Usa nel Widget",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPinnedForWidget) cyanAccent else secondaryText
                                    )
                                }
                            }

                            val isAreaLowSpotsMonitored = lowSpotsAlertsEnabled && !mutedLowSpotsAreaIds.contains(area.id)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onToggleAreaLowSpotsAlert?.invoke(area.id) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isAreaLowSpotsMonitored) redAccent else borderColor),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isAreaLowSpotsMonitored) AvailRed.copy(alpha = 0.12f) else Color.Transparent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("low_spots_fav_btn_${area.id}")
                            ) {
                                Icon(
                                    imageVector = if (isAreaLowSpotsMonitored) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                    contentDescription = "Avviso Meno di $lowSpotsThreshold Posti",
                                    tint = if (isAreaLowSpotsMonitored) redAccent else secondaryText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isAreaLowSpotsMonitored) "Avviso < $lowSpotsThreshold posti ON" else "Avviso < $lowSpotsThreshold posti OFF",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAreaLowSpotsMonitored) redAccent else secondaryText
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Single Clean Full-Width In-App Multi-Modal Navigator Button
                            Button(
                                onClick = {
                                    onRecordFavoriteUsage?.invoke(area.id)
                                    if (onStartNavigationWithMode != null) {
                                        onStartNavigationWithMode(area, selectedFavNavMode)
                                    } else {
                                        onStartNavigation(area)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("smart_nav_fav_${area.id}")
                            ) {
                                Icon(
                                    imageVector = when (selectedFavNavMode) {
                                        NavigationTravelMode.DRIVE -> Icons.Default.DirectionsCar
                                        NavigationTravelMode.TRAIN -> Icons.Default.DirectionsTransit
                                        NavigationTravelMode.BUS -> Icons.Default.DirectionsBus
                                        NavigationTravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                                        NavigationTravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedFavNavMode == NavigationTravelMode.DRIVE) {
                                        "Avvia Navigatore (Anti-ZTL)"
                                    } else {
                                        "Avvia Navigatore (${selectedFavNavMode.shortLabel})"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            if (onOpenPriceEstimator != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onOpenPriceEstimator(area) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = goldAccent.copy(alpha = 0.08f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("estimate_price_fav_${area.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = "Calcola Costo Sosta",
                                        tint = goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isItalian) "Calcola Costo Sosta & Tariffe" else "Calculate Parking Cost",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = goldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog to Add Custom Address or Select from Termini Presets
    if (showAddAddressDialog) {
        var customNameInput by remember { mutableStateOf("") }
        var customStreetInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddAddressDialog = false },
            containerColor = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = goldAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aggiungi Indirizzo Preferito",
                        color = primaryText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Salva una via o indirizzo frequente nel database locale Room per avviare la navigazione con un tocco.",
                        color = secondaryText,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = customNameInput,
                        onValueChange = { customNameInput = it },
                        label = { Text("Nome Indirizzo (es. Casa, Ufficio, Centro)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_favorite_name")
                    )

                    OutlinedTextField(
                        value = customStreetInput,
                        onValueChange = { customStreetInput = it },
                        label = { Text("Via o Piazza (es. Via Garibaldi 12)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_favorite_street")
                    )

                    Text(
                        text = "Oppure seleziona un punto rapido in $currentCityName:",
                        color = goldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    activePresets.take(4).forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = chipNeutralBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    onSaveCustomAddress?.invoke(preset.name, preset.street, preset.lat, preset.lng)
                                    showAddAddressDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(preset.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryText)
                                    Text(preset.tariff, fontSize = 10.sp, color = secondaryText)
                                }
                                Text("+ Salva in Room", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = goldAccent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customNameInput.isNotBlank() && customStreetInput.isNotBlank()) {
                            onSaveCustomAddress?.invoke(
                                customNameInput,
                                customStreetInput,
                                currentLocation?.latitude ?: 45.4642,
                                currentLocation?.longitude ?: 9.1900
                            )
                            showAddAddressDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                    enabled = customNameInput.isNotBlank() && customStreetInput.isNotBlank(),
                    modifier = Modifier.height(48.dp).testTag("btn_confirm_save_address")
                ) {
                    Text("Salva in Room", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddAddressDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Annulla", color = secondaryText)
                }
            }
        )
    }
}
