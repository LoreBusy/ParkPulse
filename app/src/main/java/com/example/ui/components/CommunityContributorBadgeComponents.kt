package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CommunityContributorStatus
import com.example.data.model.ContributorLevel
import com.example.data.model.UserProfile
import com.example.data.model.UserRankBadgeInfo
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold

/**
 * DigitalStatusIconEmblem renders a high-tech metallic digital badge emblem
 * according to the ContributorLevel (Bronze, Silver, Gold, Platinum, Diamond).
 */
@Composable
fun DigitalStatusIconEmblem(
    level: ContributorLevel,
    modifier: Modifier = Modifier,
    sizeDp: Int = 48,
    isPulsing: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge_halo")
    val pulseScale by if (isPulsing && level.rankNumber >= 3) {
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val primaryColor = Color(level.colorHex)
    val secondaryColor = when (level) {
        ContributorLevel.NEWBIE -> Color(0xFF546E7A)
        ContributorLevel.BRONZE -> Color(0xFF8D5524)
        ContributorLevel.SILVER -> Color(0xFFECEFF1)
        ContributorLevel.GOLD -> Color(0xFFFFF176)
        ContributorLevel.PLATINUM -> Color(0xFF80DEEA)
        ContributorLevel.DIAMOND -> Color(0xFF80D8FF)
    }

    val gradientBrush = Brush.linearGradient(
        colors = listOf(primaryColor, secondaryColor, primaryColor)
    )

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .scale(pulseScale),
        contentAlignment = Alignment.Center
    ) {
        // Outer glowing ring
        Surface(
            shape = CircleShape,
            color = primaryColor.copy(alpha = 0.18f),
            border = BorderStroke(1.5.dp, gradientBrush),
            modifier = Modifier.size(sizeDp.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
            ) {
                Text(
                    text = level.badgeIconEmoji,
                    fontSize = (sizeDp * 0.46).sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Compact pill for top bars or profile summaries showing the digital status icon + tier name.
 */
@Composable
fun CommunityContributorPill(
    status: CommunityContributorStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val tierColor = Color(status.badgeColorHex)
    val pillBg = if (isNight) DarkSurfaceVariant.copy(alpha = 0.95f) else MaterialTheme.colorScheme.surfaceVariant
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = pillBg,
        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.7f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag("contributor_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DigitalStatusIconEmblem(
                level = status.level,
                sizeDp = 20,
                isPulsing = false
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = status.level.shortTag,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tierColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "• ${status.accuracyPercent}%",
                fontSize = 10.sp,
                color = secondaryText
            )
        }
    }
}

/**
 * CommunityContributorHeroCard displays the contributor status, live frequency and accuracy meters,
 * and next tier progress in the profile dashboard.
 */
@Composable
fun CommunityContributorHeroCard(
    userProfile: UserProfile,
    onOpenDialog: () -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onTestHaptic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val status = userProfile.contributorStatus
    val tierColor = Color(status.badgeColorHex)
    val cardBg = if (isNight) DarkSurface else MaterialTheme.colorScheme.surface
    val metricTileBg = if (isNight) Color(0xFF161E2E) else MaterialTheme.colorScheme.surfaceVariant
    val borderStrokeColor = if (isNight) Color(0xFF26354D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("community_contributor_hero_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Badge Emblem, Title, Info Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DigitalStatusIconEmblem(
                    level = status.level,
                    sizeDp = 52
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "COMMUNITY CONTRIBUTOR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = tierColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.MilitaryTech,
                            contentDescription = null,
                            tint = tierColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = status.level.titleIt,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tierColor.copy(alpha = 0.15f),
                    border = BorderStroke(0.8.dp, tierColor),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onOpenDialog)
                        .testTag("btn_open_contributor_details")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "Dettagli",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Two-column frequency & accuracy metric gauges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Metric 1: Frequency
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = metricTileBg,
                    border = BorderStroke(0.8.dp, borderStrokeColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "FREQUENZA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = mutedText
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${status.reportsSharedCount}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = primaryText
                        )
                        Text(
                            text = "${status.occupancyUpdatesCount} stati occupazione",
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }

                // Metric 2: Accuracy
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = metricTileBg,
                    border = BorderStroke(0.8.dp, borderStrokeColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = greenAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "ACCURATEZZA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = mutedText
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${status.accuracyPercent}%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = greenAccent
                        )
                        Text(
                            text = "Confermata dai driver",
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress bar to next tier
            if (status.nextLevel != null) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Avanzamento a ${status.nextLevel.shortTag} ${status.nextLevel.badgeIconEmoji}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = secondaryText
                        )
                        Text(
                            text = "${(status.progressToNextFraction * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierColor
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { status.progressToNextFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = tierColor,
                        trackColor = if (isNight) Color(0xFF253347) else borderStrokeColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Servono ancora ${status.reportsNeededForNext} segnalazioni e ${status.nextLevel.minAccuracy}% accuratezza.",
                        fontSize = 10.sp,
                        color = mutedText
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cyanAccent.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, cyanAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = cyanAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Grado Massimo Raggiunto: Paladino della Mobilità Urbana",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = borderStrokeColor, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Haptic Feedback Quick Toggle Row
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
                        imageVector = Icons.Default.Vibration,
                        contentDescription = null,
                        tint = if (userProfile.hapticFeedbackEnabled) cyanAccent else mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Avvisi Tattili / Vibrazione",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                        Text(
                            text = "Vibra su zone monitorate & aree AI dense",
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onTestHaptic,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_test_haptic_short")
                    ) {
                        Text(
                            text = "Test",
                            fontSize = 11.sp,
                            color = cyanAccent
                        )
                    }
                    Switch(
                        checked = userProfile.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHaptic,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cyanAccent,
                            checkedTrackColor = cyanAccent.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("switch_haptic_hero")
                    )
                }
            }
        }
    }
}

/**
 * Full interactive dialog explaining the Community Contributor Badge system,
 * showing all tiers, unlocked privileges, and haptic test buttons.
 */
@Composable
fun CommunityContributorBadgeDialog(
    userProfile: UserProfile,
    onDismiss: () -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onTestMonitoredZoneHaptic: () -> Unit,
    onTestHighDensityHaptic: () -> Unit,
    onTestPromotionHaptic: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val status = userProfile.contributorStatus
    val tierColor = Color(status.badgeColorHex)
    val dialogBg = if (isNight) DarkBackground else MaterialTheme.colorScheme.surface
    val cardBg = if (isNight) DarkSurface else MaterialTheme.colorScheme.surfaceVariant
    val subCardBg = if (isNight) Color(0xFF161E2E) else MaterialTheme.colorScheme.surfaceVariant
    val rankChipBg = if (isNight) Color(0xFF141A25) else MaterialTheme.colorScheme.surfaceVariant
    val rankDetailBg = if (isNight) Color(0xFF131A26) else MaterialTheme.colorScheme.surfaceVariant
    val borderStrokeColor = if (isNight) Color(0xFF26354D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = dialogBg,
            border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.7f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f)
                .padding(16.dp)
                .testTag("dialog_community_contributor_badges")
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                // Fixed Header with Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DigitalStatusIconEmblem(
                            level = status.level,
                            sizeDp = 34
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Gradi & Badge Community",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Text(
                                text = "Il tuo livello: ${status.level.titleIt}",
                                fontSize = 11.sp,
                                color = tierColor
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("btn_close_contributor_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Chiudi",
                            tint = secondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable content area
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Simple explanatory hero card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DigitalStatusIconEmblem(
                                level = status.level,
                                sizeDp = 56
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = status.level.titleIt,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tierColor
                            )
                            Text(
                                text = "Badge digitale attivo sul tuo profilo",
                                fontSize = 11.sp,
                                color = secondaryText
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${status.reportsSharedCount}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = primaryText
                                    )
                                    Text(
                                        text = "Report Inviati",
                                        fontSize = 10.sp,
                                        color = mutedText
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(borderStrokeColor)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${status.accuracyPercent}%",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = greenAccent
                                    )
                                    Text(
                                        text = "Precisione",
                                        fontSize = 10.sp,
                                        color = mutedText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Simple beginner-friendly explanation
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = subCardBg,
                        border = BorderStroke(0.8.dp, borderStrokeColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "💡 Come funziona:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = goldAccent
                            )
                            Text(
                                text = "Ogni volta che segnali un posto libero o un ostacolo, aiuti gli automobilisti. Più report precisi invii, più alto è il tuo badge e la tua affidabilità!",
                                fontSize = 11.sp,
                                color = secondaryText,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Simplified Tier Roadmap
                    var selectedRankView by remember { mutableStateOf(status.level) }

                    Text(
                        text = "I 6 GRADI DELLA COMMUNITY (Tocca un grado):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        color = secondaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Horizontal compact rank chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContributorLevel.entries.forEach { lvl ->
                            val isSelected = lvl == selectedRankView
                            val isCurrent = lvl == status.level
                            val lvlColor = Color(lvl.colorHex)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) lvlColor.copy(alpha = 0.25f) else rankChipBg,
                                border = BorderStroke(
                                    width = if (isSelected || isCurrent) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) lvlColor else if (isCurrent) goldAccent else borderStrokeColor
                                ),
                                onClick = { selectedRankView = lvl },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("rank_chip_${lvl.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = lvl.badgeIconEmoji, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = lvl.titleIt,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) primaryText else secondaryText
                                    )
                                    if (isCurrent) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = RomanGold
                                        ) {
                                            Text(
                                                text = "TU",
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Detail Card for the selected rank
                    val activeColor = Color(selectedRankView.colorHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = rankDetailBg,
                        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("rank_detail_card")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = selectedRankView.badgeIconEmoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = selectedRankView.titleIt,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeColor
                                        )
                                        if (selectedRankView == status.level) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "(Il tuo grado attuale)",
                                                fontSize = 10.sp,
                                                color = goldAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Requisiti: ${selectedRankView.minReports} report inviati • min. ${selectedRankView.minAccuracy}% precisione",
                                        fontSize = 11.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                        }
                    }


                    Spacer(modifier = Modifier.height(12.dp))

                    // Haptic Feedback Toggle Row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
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
                                        imageVector = Icons.Default.Vibration,
                                        contentDescription = null,
                                        tint = cyanAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "Vibrazione per guida",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryText
                                        )
                                        Text(
                                            text = "Avviso tattile su zone monitorate",
                                            fontSize = 10.sp,
                                            color = secondaryText
                                        )
                                    }
                                }
                                Switch(
                                    checked = userProfile.hapticFeedbackEnabled,
                                    onCheckedChange = onToggleHaptic,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = cyanAccent,
                                        checkedTrackColor = cyanAccent.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.testTag("switch_haptic_dialog")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onTestMonitoredZoneHaptic,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_test_monitored_haptic"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    border = BorderStroke(0.8.dp, goldAccent)
                                ) {
                                    Text("Test Zona", fontSize = 10.sp, color = goldAccent, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onTestHighDensityHaptic,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_test_high_density_haptic"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    border = BorderStroke(0.8.dp, cyanAccent)
                                ) {
                                    Text("Test Densità", fontSize = 10.sp, color = cyanAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // FIXED STICKY DISMISS BUTTON AT BOTTOM: ALWAYS VISIBLE WITHOUT SCROLLING!
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_dismiss_contributor_dialog"),
                    colors = ButtonDefaults.buttonColors(containerColor = tierColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Ho Capito",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

/**
 * Prominent 'User Rank' Badge shown in the user profile identity section.
 */
@Composable
fun UserRankBadgePill(
    rankInfo: UserRankBadgeInfo,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val rankColor = Color(rankInfo.colorHex)
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = rankColor.copy(alpha = if (isNight) 0.16f else 0.12f),
        border = BorderStroke(1.2.dp, rankColor.copy(alpha = 0.85f)),
        modifier = modifier.testTag("user_rank_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = rankColor.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, rankColor),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = rankInfo.badgeEmoji, fontSize = 18.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "USER RANK",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = rankColor
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = rankColor
                    ) {
                        Text(
                            text = rankInfo.shortBadgeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = rankInfo.titleIt,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${rankInfo.virtualPoints} pt",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = goldAccent
                )
                Text(
                    text = "Punti Virtuali",
                    fontSize = 9.sp,
                    color = secondaryText
                )
            }
        }
    }
}

/**
 * Dedicated Gamification Module card showcasing virtual points earned from
 * reporting accurate parking availability, updating occupancy status, and helping drivers locate spots.
 */
@Composable
fun GamificationVirtualPointsCard(
    userProfile: UserProfile,
    onHelpLocateSpot: () -> Unit,
    onUpdateQuickOccupancy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val rankInfo = userProfile.userRankInfo
    val rankColor = Color(rankInfo.colorHex)
    val cardBg = if (isNight) Color(0xFF131A26) else MaterialTheme.colorScheme.surface
    val statTileBg = if (isNight) Color(0xFF1A2434) else MaterialTheme.colorScheme.surfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gamification_virtual_points_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Modulo Gamification",
                        tint = goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "GAMIFICATION & PUNTI VIRTUALI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            color = goldAccent
                        )
                        Text(
                            text = "Premi per occupazione accurata & aiuto driver",
                            fontSize = 11.sp,
                            color = secondaryText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rankColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, rankColor)
                ) {
                    Text(
                        text = "${userProfile.points} pt",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statTileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${userProfile.occupancyUpdatesCount}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = cyanAccent
                        )
                        Text(
                            text = "Stati Occupazione",
                            fontSize = 9.sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statTileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${userProfile.signalsVerifiedCount}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = greenAccent
                        )
                        Text(
                            text = "Report Accurati",
                            fontSize = 9.sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statTileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${userProfile.helpfulActionsCount}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = goldAccent
                        )
                        Text(
                            text = "Driver Aiutati",
                            fontSize = 9.sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onUpdateQuickOccupancy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_gamification_occupancy_update")
                ) {
                    Text(
                        text = "Aggiorna Stato (+50 pt)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isNight) Color.Black else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onHelpLocateSpot,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, goldAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_gamification_help_driver")
                ) {
                    Text(
                        text = "Aiuta Driver (+45 pt)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
