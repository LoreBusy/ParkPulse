package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyFormat
import com.example.data.model.DistanceUnit
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.ZtlMonitorServiceStatus
import androidx.compose.material3.MaterialTheme

@Composable
fun SettingsDialog(
    userSettings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit,
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    ztlMonitorServiceStatus: ZtlMonitorServiceStatus = ZtlMonitorServiceStatus()
) {
    val isItalian = userSettings.language == "it"
    val isNight = LocalNightModeActive.current
    val dialogContainer = if (isNight) Color(0xFF141B26) else MaterialTheme.colorScheme.surface
    val cardUnselectedBg = if (isNight) Color(0xFF1E2530) else MaterialTheme.colorScheme.surfaceVariant
    val cardBorderUnselected = if (isNight) Color(0xFF2E3846) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val primaryTextColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val accentGoldColor = if (isNight) RomanGold else MaterialTheme.colorScheme.secondary

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogContainer,
        modifier = modifier.testTag("app_settings_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = TerracottaPrimary.copy(alpha = 0.2f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = TerracottaPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isItalian) "Impostazioni App" else "App Settings",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Text(
                        text = if (isItalian) "Personalizza interfaccia, unità e lingua" else "Customize theme, units, and language",
                        fontSize = 11.sp,
                        color = accentGoldColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Theme Mode
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = null,
                            tint = accentGoldColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isItalian) "Tema Grafico (Material 3)" else "Appearance (Material 3)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.values().forEach { mode ->
                            val isSelected = userSettings.themeMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) TerracottaPrimary else cardUnselectedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) TerracottaPrimary else cardBorderUnselected
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateSettings(userSettings.copy(themeMode = mode)) }
                                    .testTag("theme_btn_${mode.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.LIGHT -> Icons.Default.LightMode
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                            ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else secondaryTextColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when (mode) {
                                            ThemeMode.LIGHT -> if (isItalian) "Chiaro" else "Light"
                                            ThemeMode.DARK -> if (isItalian) "Scuro" else "Dark"
                                            ThemeMode.SYSTEM -> if (isItalian) "Auto" else "Auto"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else secondaryTextColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Language Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = accentGoldColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isItalian) "Lingua dell'Applicazione" else "App Language",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isItalian) TerracottaPrimary else cardUnselectedBg,
                            border = BorderStroke(1.dp, if (isItalian) TerracottaPrimary else cardBorderUnselected),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSettings(userSettings.copy(language = "it")) }
                                .testTag("settings_lang_it")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text("🇮🇹 Italiano", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isItalian) Color.White else primaryTextColor)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isItalian) TerracottaPrimary else cardUnselectedBg,
                            border = BorderStroke(1.dp, if (!isItalian) TerracottaPrimary else cardBorderUnselected),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSettings(userSettings.copy(language = "en")) }
                                .testTag("settings_lang_en")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text("🇬🇧 English", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (!isItalian) Color.White else primaryTextColor)
                            }
                        }
                    }
                }

                // Section 3: Distance Measurement Units
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            tint = accentGoldColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isItalian) "Unità di Misura Distanza" else "Distance Units",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isMetric = userSettings.distanceUnit == DistanceUnit.METRIC
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMetric) TerracottaPrimary else cardUnselectedBg,
                            border = BorderStroke(1.dp, if (isMetric) TerracottaPrimary else cardBorderUnselected),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSettings(userSettings.copy(distanceUnit = DistanceUnit.METRIC)) }
                                .testTag("unit_metric_btn")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isItalian) "Metrico" else "Metric",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMetric) Color.White else primaryTextColor
                                )
                                Text("m / km", fontSize = 10.sp, color = if (isMetric) Color.White.copy(alpha = 0.9f) else accentGoldColor)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isMetric) TerracottaPrimary else cardUnselectedBg,
                            border = BorderStroke(1.dp, if (!isMetric) TerracottaPrimary else cardBorderUnselected),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpdateSettings(userSettings.copy(distanceUnit = DistanceUnit.IMPERIAL)) }
                                .testTag("unit_imperial_btn")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isItalian) "Imperiale" else "Imperial",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isMetric) Color.White else primaryTextColor
                                )
                                Text("ft / mi", fontSize = 10.sp, color = if (!isMetric) Color.White.copy(alpha = 0.9f) else accentGoldColor)
                            }
                        }
                    }
                }

                // Section 4: Currency Format
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            tint = accentGoldColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isItalian) "Valuta Tariffe Parcheggio" else "Parking Currency",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyFormat.values().forEach { curr ->
                            val isSelected = userSettings.currencyFormat == curr
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) TerracottaPrimary else cardUnselectedBg,
                                border = BorderStroke(1.dp, if (isSelected) TerracottaPrimary else cardBorderUnselected),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateSettings(userSettings.copy(currencyFormat = curr)) }
                                    .testTag("currency_btn_${curr.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = curr.symbol,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) Color.White else accentGoldColor
                                    )
                                    Text(
                                        text = curr.code,
                                        fontSize = 10.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.9f) else secondaryTextColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 5: Adaptive Background GPS Battery Saver
                val batterySaverActive = userSettings.adaptiveGpsBatterySaverEnabled
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = cardUnselectedBg),
                    border = BorderStroke(
                        1.dp,
                        if (batterySaverActive) AvailGreen.copy(alpha = 0.65f) else cardBorderUnselected
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_battery_gps_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                                    imageVector = Icons.Default.BatterySaver,
                                    contentDescription = if (isItalian) "Risparmio batteria GPS" else "GPS Battery Saver",
                                    tint = if (batterySaverActive) AvailGreen else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isItalian) {
                                            "Risparmio Batteria GPS Background"
                                        } else {
                                            "Background GPS Battery Saver"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor
                                    )
                                    Text(
                                        text = if (isItalian) {
                                            "Riduce la frequenza GPS quando sei fermo (60s) o fuori da ZTL attive (20s)"
                                        } else {
                                            "Lowers GPS polling when stationary (60s) or outside active ZTL (20s)"
                                        },
                                        fontSize = 10.sp,
                                        color = secondaryTextColor
                                    )
                                }
                            }

                            Switch(
                                checked = batterySaverActive,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(
                                        userSettings.copy(adaptiveGpsBatterySaverEnabled = enabled)
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AvailGreen
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("switch_adaptive_gps_battery_saver")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        val modeLabel = if (batterySaverActive) {
                            if (ztlMonitorServiceStatus.isRunning) {
                                if (isItalian) {
                                    "Attivo: ${ztlMonitorServiceStatus.pollingMode.labelIt}"
                                } else {
                                    "Active: ${ztlMonitorServiceStatus.pollingMode.labelEn}"
                                }
                            } else {
                                if (isItalian) {
                                    "Attivo: Scansione adattiva (4s in ZTL • 20s fuori • 60s fermo)"
                                } else {
                                    "Active: Adaptive polling (4s in ZTL • 20s outside • 60s stationary)"
                                }
                            }
                        } else {
                            if (isItalian) {
                                "Disattivo: Alta precisione continua (ogni 4s)"
                            } else {
                                "Off: Continuous high accuracy (every 4s)"
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (batterySaverActive) AvailGreen.copy(alpha = 0.14f) else RomanGold.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = modeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (batterySaverActive) AvailGreen else RomanGold,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("settings_battery_gps_status_text")
                            )
                        }
                    }
                }

                // Live Preview Card
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = cardUnselectedBg),
                    border = BorderStroke(1.dp, cardBorderUnselected),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (isItalian) "Anteprima Formattazione:" else "Live Formatting Preview:",
                            fontSize = 10.sp,
                            color = accentGoldColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Distanza: ${userSettings.formatDistance(350)} • ${userSettings.formatDistance(2400)}",
                                fontSize = 11.sp,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Tariffa: ${userSettings.formatTariff("€1,80/h")}",
                                fontSize = 11.sp,
                                color = AvailGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Replay Onboarding Button
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReplayOnboarding()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accentGoldColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replay_onboarding_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = accentGoldColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isItalian) "Rivedi Tutorial Introduttivo" else "Replay Onboarding Guide",
                        fontSize = 12.sp,
                        color = accentGoldColor
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                modifier = Modifier.testTag("close_settings_btn")
            ) {
                Text(if (isItalian) "Chiudi" else "Close", color = Color.White)
            }
        }
    )
}
