package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EcoMobilityChoice
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UserProfile
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary

/**
 * Interactive Punti Eco Gamification Card displayed in the user dashboard.
 * Awards Eco Points for choosing low-congestion parking, bicycle trips, or public transit.
 */
@Composable
fun EcoPointsGamificationCard(
    userProfile: UserProfile,
    onRecordEcoChoice: (EcoMobilityChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) Color(0xFF0E231D) else Color(0xFFEDF7F2)
    val subtitleColor = if (isNight) Color(0xFFC8E6C9) else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val actionTileBg = if (isNight) Color(0xFF13332C) else MaterialTheme.colorScheme.surface

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.2.dp, AvailGreen.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("eco_points_gamification_card")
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
                    Surface(
                        shape = CircleShape,
                        color = AvailGreen.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, AvailGreen),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = "Punti Eco",
                                tint = AvailGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "GAMIFICATION MOBILITÀ ECO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            color = AvailGreen
                        )
                        Text(
                            text = "Guadagna Punti Eco con scelte sostenibili",
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AvailGreen.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, AvailGreen),
                    modifier = Modifier.testTag("eco_points_total_badge")
                ) {
                    Text(
                        text = "${userProfile.ecoPoints} Punti Eco",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AvailGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Breakdown counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EcoStatTile(
                    label = "Zone Fluide",
                    value = "${userProfile.lowCongestionChoicesCount}",
                    accent = cyanAccent,
                    modifier = Modifier.weight(1f)
                )
                EcoStatTile(
                    label = "Bici",
                    value = "${userProfile.bikeUsageCount}",
                    accent = AvailGreen,
                    modifier = Modifier.weight(1f)
                )
                EcoStatTile(
                    label = "Mezzi Pubblici",
                    value = "${userProfile.publicTransitCount}",
                    accent = RomanGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Registra una scelta sostenibile oggi:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EcoActionButton(
                    icon = Icons.Default.LocalParking,
                    title = "Parcheggio Poco Congestionato",
                    subtitle = "Area fluida (>=60% posti liberi)",
                    pointsLabel = "+${EcoMobilityChoice.LOW_CONGESTION_PARKING.ecoPointsReward} Eco",
                    containerColor = actionTileBg,
                    accentColor = cyanAccent,
                    testTag = "btn_eco_low_congestion",
                    onClick = { onRecordEcoChoice(EcoMobilityChoice.LOW_CONGESTION_PARKING) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EcoActionCompactButton(
                        icon = Icons.AutoMirrored.Filled.DirectionsBike,
                        label = "Bicicletta",
                        pointsLabel = "+${EcoMobilityChoice.BICYCLE.ecoPointsReward} Eco",
                        accentColor = AvailGreen,
                        testTag = "btn_eco_bike",
                        onClick = { onRecordEcoChoice(EcoMobilityChoice.BICYCLE) },
                        modifier = Modifier.weight(1f)
                    )
                    EcoActionCompactButton(
                        icon = Icons.Default.DirectionsBus,
                        label = "Mezzi Pubblici",
                        pointsLabel = "+${EcoMobilityChoice.PUBLIC_TRANSIT.ecoPointsReward} Eco",
                        accentColor = RomanGold,
                        testTag = "btn_eco_transit",
                        onClick = { onRecordEcoChoice(EcoMobilityChoice.PUBLIC_TRANSIT) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EcoStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val tileBg = if (isNight) Color(0xFF153028) else MaterialTheme.colorScheme.surface
    val labelCol = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tileBg,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = accent
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = labelCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EcoActionButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    pointsLabel: String,
    containerColor: Color,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val compactBg = if (isNight) Color(0xFF152B25) else MaterialTheme.colorScheme.surface

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.2f)
            ) {
                Text(
                    text = pointsLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun EcoActionCompactButton(
    icon: ImageVector,
    label: String,
    pointsLabel: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val compactBg = if (isNight) Color(0xFF152B25) else MaterialTheme.colorScheme.surface
    val compactTitle = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = compactBg),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = compactTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pointsLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor
                )
            }
        }
    }
}

/**
 * Embedded Global Leaderboard displayed directly in the Dashboard screen,
 * supporting Eco Points sorting vs Overall Leaderboard points.
 */
@Composable
fun DashboardGlobalLeaderboardCard(
    userProfile: UserProfile,
    leaderboardEntries: List<LeaderboardEntry>,
    onOpenFullLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sortByEcoPoints by remember { mutableStateOf(true) }

    val baseEntries = leaderboardEntries.ifEmpty { LeaderboardEntry.DEFAULT_COMMUNITY_LEADERBOARD }
    val mergedEntries = remember(baseEntries, userProfile, sortByEcoPoints) {
        val hasCurrentUser = baseEntries.any { it.isCurrentUser }
        val raw = if (hasCurrentUser) {
            baseEntries.map { entry ->
                if (entry.isCurrentUser) {
                    entry.copy(
                        username = userProfile.username.ifBlank { entry.username },
                        points = maxOf(entry.points, userProfile.points),
                        ecoPoints = maxOf(entry.ecoPoints, userProfile.ecoPoints),
                        karmaScore = userProfile.karmaScore
                    )
                } else entry
            }
        } else {
            baseEntries + LeaderboardEntry(
                userId = "current_user_local",
                username = userProfile.username.ifBlank { "Tu" },
                points = userProfile.points,
                karmaScore = userProfile.karmaScore,
                rank = baseEntries.size + 1,
                badgeTitle = userProfile.levelRank,
                signalsShared = userProfile.signalsSharedCount,
                isCurrentUser = true,
                ecoPoints = userProfile.ecoPoints,
                lowCongestionChoicesCount = userProfile.lowCongestionChoicesCount,
                bikeUsageCount = userProfile.bikeUsageCount,
                publicTransitCount = userProfile.publicTransitCount
            )
        }
        val sorted = if (sortByEcoPoints) {
            raw.sortedByDescending { it.ecoPoints }
        } else {
            raw.sortedByDescending { it.points }
        }
        sorted.mapIndexed { index, entry -> entry.copy(rank = index + 1) }.take(5)
    }

    val isNight = LocalNightModeActive.current
    val leaderboardCardBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surface
    val leaderboardRowBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val neutralRowBorder = if (isNight) Color(0xFF283344) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = leaderboardCardBg),
        border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_global_leaderboard_card")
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
                    Surface(
                        shape = CircleShape,
                        color = RomanGold.copy(alpha = 0.18f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Classifica Globale",
                                tint = RomanGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "CLASSIFICA GLOBALE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp,
                            color = RomanGold
                        )
                        Text(
                            text = if (sortByEcoPoints) "Top Driver per Punti Eco" else "Top Driver per Punti Totali",
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sortByEcoPoints,
                        onClick = { sortByEcoPoints = true },
                        label = { Text("Eco", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AvailGreen.copy(alpha = 0.25f),
                            selectedLabelColor = AvailGreen
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("leaderboard_mode_eco")
                    )
                    FilterChip(
                        selected = !sortByEcoPoints,
                        onClick = { sortByEcoPoints = false },
                        label = { Text("Totali", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RomanGold.copy(alpha = 0.25f),
                            selectedLabelColor = RomanGold
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("leaderboard_mode_total")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mergedEntries.forEach { entry ->
                    val medalColor = when (entry.rank) {
                        1 -> Color(0xFFFFD700)
                        2 -> Color(0xFFC0C0C0)
                        3 -> Color(0xFFCD7F32)
                        else -> secondaryText
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (entry.isCurrentUser) TerracottaPrimary.copy(alpha = 0.22f) else leaderboardRowBg,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isCurrentUser) TerracottaPrimary else if (entry.rank <= 3) medalColor.copy(alpha = 0.5f) else neutralRowBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_leaderboard_row_${entry.rank}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = medalColor.copy(alpha = 0.18f),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${entry.rank}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = medalColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.username,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.isCurrentUser) {
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = TerracottaPrimary
                                            ) {
                                                Text(
                                                    text = "TU",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${entry.badgeTitle} • ${entry.points} PT totali",
                                        fontSize = 10.sp,
                                        color = secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sortByEcoPoints) AvailGreen.copy(alpha = 0.18f) else RomanGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (sortByEcoPoints) "${entry.ecoPoints} Eco" else "${entry.points} pt",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (sortByEcoPoints) AvailGreen else RomanGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenFullLeaderboard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RomanGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_dashboard_full_leaderboard")
            ) {
                Text(
                    text = "Apri Classifica Globale Completa & Badge",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RomanGold
                )
            }
        }
    }
}
