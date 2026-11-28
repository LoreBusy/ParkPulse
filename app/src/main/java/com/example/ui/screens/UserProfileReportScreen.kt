package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.ReportCategory
import com.example.data.model.ReportStatus
import com.example.data.model.RoadClosureEvent
import com.example.data.model.SavedCarLocation
import com.example.data.model.TerminiEsquilinoRoadClosureFeed
import com.example.data.model.ThemeMode
import com.example.data.model.UserActivityRecord
import com.example.data.model.UserActivityType
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.model.UserSubmittedReport
import com.example.ui.components.CommunityContributorHeroCard
import com.example.ui.components.DashboardGlobalLeaderboardCard
import com.example.ui.components.DigitalStatusIconEmblem
import com.example.ui.components.EcoPointsGamificationCard
import com.example.ui.components.GamificationVirtualPointsCard
import com.example.ui.components.UserRankBadgePill
import com.example.ui.theme.AvailAmber
import com.example.ui.theme.AvailGreen
import com.example.ui.theme.AvailRed
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LocalNightModeActive
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UserProfileReportScreen(
    userProfile: UserProfile,
    currentUser: FirebaseUser?,
    isGuestMode: Boolean,
    savedCarLocation: SavedCarLocation?,
    activities: List<UserActivityRecord>,
    userReports: List<UserSubmittedReport>,
    roadClosureFeed: TerminiEsquilinoRoadClosureFeed?,
    isRefreshingRoadClosures: Boolean,
    userSettings: UserSettings,
    selectedFilter: UserActivityType?,
    selectedReportCategory: ReportCategory?,
    onSelectFilter: (UserActivityType?) -> Unit,
    onSelectReportCategory: (ReportCategory?) -> Unit,
    onRefreshUserReports: () -> Unit,
    onCancelUserReport: (String) -> Unit,
    onDeleteUserReport: (String) -> Unit,
    onRefreshRoadClosures: () -> Unit,
    onOpenZtlHazardDialog: () -> Unit,
    onOpenDepartureModal: () -> Unit,
    onOpenRegisterStay: () -> Unit,
    onOpenSavedCar: () -> Unit,
    onOpenVehiclePermitDialog: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onToggleZtlAlerts: (Boolean) -> Unit,
    onToggleStreetCleaningAlerts: (Boolean) -> Unit,
    onToggleSmartDepartureReminder: (Boolean) -> Unit,
    onNavigateToSpot: (UserActivityRecord) -> Unit,
    onNavigateToReport: (UserSubmittedReport) -> Unit,
    onResetProfile: () -> Unit = {},
    onOpenContributorDialog: () -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onTestHaptic: () -> Unit = {},
    onToggleAdaptiveGpsBatterySaver: ((Boolean) -> Unit)? = null,
    cityName: String = "Zona Locale",
    ecoSavingsSummary: com.example.ui.viewmodel.EcoSavingsSummary = com.example.ui.viewmodel.EcoSavingsSummary(0.0, 0, 0, 0),
    leaderboardEntries: List<com.example.data.model.LeaderboardEntry> = emptyList(),
    onRecordEcoChoice: ((com.example.data.model.EcoMobilityChoice) -> Unit)? = null,
    onUpdateQuickOccupancy: () -> Unit = {},
    onHelpLocateSpot: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isNight = LocalNightModeActive.current
    val screenBg = if (isNight) DarkSurface else MaterialTheme.colorScheme.background
    val tabBarBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val tabGold = if (isNight) RomanGold else Color(0xFFB45309)
    val tabInactiveText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cardBorder = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val filteredActivities = remember(activities, selectedFilter) {
        if (selectedFilter == null) activities
        else activities.filter { it.type == selectedFilter }
    }

    val filteredUserReports = remember(userReports, selectedReportCategory) {
        if (selectedReportCategory == null) userReports
        else userReports.filter { it.category == selectedReportCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .testTag("user_profile_report_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Profile Identity & Account Header
        item {
            ProfileIdentityCard(
                userProfile = userProfile,
                currentUser = currentUser,
                isGuestMode = isGuestMode,
                onOpenSettings = onOpenSettings,
                onOpenVehiclePermitDialog = onOpenVehiclePermitDialog,
                onOpenLeaderboard = onOpenLeaderboard,
                onLoginClick = onLoginClick
            )
        }

        // 1b. Community Contributor Badge Hero Card & Haptic Awareness
        item {
            CommunityContributorHeroCard(
                userProfile = userProfile,
                onOpenDialog = onOpenContributorDialog,
                onToggleHaptic = onToggleHaptic,
                onTestHaptic = onTestHaptic
            )
        }

        // 1b-bis. Dedicated Gamification & Virtual Points Module Card
        item {
            GamificationVirtualPointsCard(
                userProfile = userProfile,
                onHelpLocateSpot = onHelpLocateSpot,
                onUpdateQuickOccupancy = onUpdateQuickOccupancy
            )
        }

        // 1c. Eco & Cost Savings Dashboard Card
        item {
            EcoAndCostSavingsCard(
                cityName = cityName,
                summary = ecoSavingsSummary
            )
        }

        // 1d. Punti Eco Gamification Card (Low-congestion parking, Bike, Public Transit)
        item {
            EcoPointsGamificationCard(
                userProfile = userProfile,
                onRecordEcoChoice = { choice -> onRecordEcoChoice?.invoke(choice) }
            )
        }

        // 1e. Embedded Classifica Globale Card inside the Dashboard
        item {
            DashboardGlobalLeaderboardCard(
                userProfile = userProfile,
                leaderboardEntries = leaderboardEntries,
                onOpenFullLeaderboard = onOpenLeaderboard
            )
        }

        // 2. Navigation Tabs: Le Mie Segnalazioni | Chiusure & Eventi | Storico | Preferenze
        item {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = tabBarBg,
                contentColor = tabGold,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = tabGold,
                        height = 3.dp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tabBarBg, RoundedCornerShape(12.dp))
                    .testTag("profile_section_tabs")
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Text(
                            text = "Segnalazioni",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == 0) tabGold else tabInactiveText
                        )
                    },
                    modifier = Modifier.testTag("tab_my_reports")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Text(
                            text = "Chiusure Live",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == 1) tabGold else tabInactiveText
                        )
                    },
                    modifier = Modifier.testTag("tab_grounded_events")
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = {
                        Text(
                            text = "Attività",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == 2) tabGold else tabInactiveText
                        )
                    },
                    modifier = Modifier.testTag("tab_activity_history")
                )
                Tab(
                    selected = selectedTabIndex == 3,
                    onClick = { selectedTabIndex = 3 },
                    text = {
                        Text(
                            text = "Preferenze",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selectedTabIndex == 3) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTabIndex == 3) tabGold else tabInactiveText
                        )
                    },
                    modifier = Modifier.testTag("tab_user_preferences")
                )
            }
        }

        // TAB 0: LE MIE SEGNALAZIONI (MY REPORTS)
        if (selectedTabIndex == 0) {
            if (currentUser == null && isGuestMode) {
                item {
                    AuthPromptCard(onLoginClick = onLoginClick)
                }
            } else {
                // Reports Summary Card
                item {
                    UserReportsSummaryCard(
                        reports = userReports,
                        onOpenZtlHazardDialog = onOpenZtlHazardDialog,
                        onRefreshUserReports = onRefreshUserReports
                    )
                }

                // Category Filter Chips for User Reports
                item {
                    UserReportFilterChips(
                        selectedCategory = selectedReportCategory,
                        onSelectCategory = onSelectReportCategory
                    )
                }

                // List of User Reports or Empty State
                if (filteredUserReports.isEmpty()) {
                    item {
                        EmptyReportsPlaceholder(onOpenZtlHazardDialog = onOpenZtlHazardDialog)
                    }
                } else {
                    items(filteredUserReports, key = { it.reportId }) { report ->
                        UserReportItemCard(
                            report = report,
                            onCancelReport = { onCancelUserReport(report.reportId) },
                            onDeleteReport = { onDeleteUserReport(report.reportId) },
                            onNavigateToReport = { onNavigateToReport(report) }
                        )
                    }
                }
            }
        }

        // TAB 1: CHIUSURE STRADALI & CANTIERI (GOOGLE SEARCH GROUNDING)
        else if (selectedTabIndex == 1) {
            item {
                GroundedRoadClosuresHeaderCard(
                    cityName = cityName,
                    feed = roadClosureFeed,
                    isLoading = isRefreshingRoadClosures,
                    onRefresh = onRefreshRoadClosures
                )
            }

            val events = roadClosureFeed?.events.orEmpty()
            if (events.isEmpty() && !isRefreshingRoadClosures) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = greenAccent,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nessuna chiusura stradale critica attiva",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "La viabilità attorno a $cityName risulta regolare.",
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }
                }
            } else {
                items(events, key = { it.id }) { event ->
                    RoadClosureEventCard(event = event)
                }
            }
        }

        // TAB 2: STORICO ATTIVITÀ & FEEDBACK
        else if (selectedTabIndex == 2) {
            // Quick Action shortcuts
            item {
                QuickActionsRow(
                    savedCarLocation = savedCarLocation,
                    onOpenDepartureModal = onOpenDepartureModal,
                    onOpenSavedCar = onOpenSavedCar,
                    onOpenRegisterStay = onOpenRegisterStay
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STORICO PARCHEGGI & VERIFICHE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = tabGold
                    )
                    Text(
                        text = "${filteredActivities.size} eventi",
                        fontSize = 11.sp,
                        color = mutedText
                    )
                }
            }

            item {
                ActivityFilterChips(
                    selectedFilter = selectedFilter,
                    onSelectFilter = onSelectFilter
                )
            }

            if (filteredActivities.isEmpty()) {
                item {
                    EmptyActivityPlaceholder()
                }
            } else {
                items(filteredActivities, key = { it.id }) { activity ->
                    ActivityRecordItemCard(
                        activity = activity,
                        onNavigateToSpot = { onNavigateToSpot(activity) }
                    )
                }
            }
        }

        // TAB 3: PREFERENZE & ACCOUNT
        else if (selectedTabIndex == 3) {
            item {
                PreferencesAndAccountSection(
                    currentUser = currentUser,
                    userSettings = userSettings,
                    userProfile = userProfile,
                    onOpenVehiclePermitDialog = onOpenVehiclePermitDialog,
                    onOpenLeaderboard = onOpenLeaderboard,
                    onLoginClick = onLoginClick,
                    onLogoutClick = onLogoutClick,
                    onUpdateLanguage = onUpdateLanguage,
                    onUpdateThemeMode = onUpdateThemeMode,
                    onToggleZtlAlerts = onToggleZtlAlerts,
                    onToggleStreetCleaningAlerts = onToggleStreetCleaningAlerts,
                    onToggleSmartDepartureReminder = onToggleSmartDepartureReminder,
                    onToggleAdaptiveGpsBatterySaver = onToggleAdaptiveGpsBatterySaver,
                    onResetProfile = onResetProfile
                )
            }
        }
    }
}

// -------------------------------------------------------------
// SUB-COMPOSABLES: IDENTITY CARD
// -------------------------------------------------------------

@Composable
private fun ProfileIdentityCard(
    userProfile: UserProfile,
    currentUser: FirebaseUser?,
    isGuestMode: Boolean,
    onOpenSettings: () -> Unit,
    onOpenVehiclePermitDialog: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onLoginClick: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val tileBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_identity_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = cyanAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.5.dp, cyanAccent),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Avatar",
                                tint = cyanAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        val name = currentUser?.displayName
                            ?: currentUser?.email?.substringBefore("@")
                            ?: if (isGuestMode) "Ospite ParkPulse" else "Pilota ParkPulse"

                        Text(
                            text = name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )

                        val authStatus = when {
                            currentUser != null && currentUser.isEmailVerified -> "Account Verificato & Cloud Sync"
                            currentUser != null -> "Autenticato (Google Identity)"
                            else -> "Modalità Ospite (Locale)"
                        }
                        Text(
                            text = authStatus,
                            fontSize = 12.sp,
                            color = if (currentUser != null) greenAccent else goldAccent
                        )
                    }
                }

                if (currentUser == null) {
                    Button(
                        onClick = onLoginClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_header_login")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = if (isNight) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Accedi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isNight) Color.Black else Color.White
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(48.dp).testTag("btn_profile_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Impostazioni",
                            tint = secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Prominent User Rank Badge
            UserRankBadgePill(
                rankInfo = userProfile.userRankInfo,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Karma & Reliability Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tileBg, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LIVELLO COMMUNITY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = goldAccent
                    )
                    Text(
                        text = userProfile.levelRank,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = greenAccent.copy(alpha = if (isNight) 0.2f else 0.12f),
                    border = BorderStroke(1.dp, greenAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = greenAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${userProfile.karmaScore}% Affidabilità",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = greenAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Points & Progress to Next Level
            val pointsNeeded = remember(userProfile.points) { 100 - (userProfile.points % 100) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${userProfile.points} Punti Karma",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }

                Text(
                    text = "Prossimo rank: $pointsNeeded pt",
                    fontSize = 11.sp,
                    color = mutedText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            val progressFraction = (userProfile.points % 100).toFloat() / 100f
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = goldAccent,
                trackColor = if (isNight) Color(0xFF263248) else borderColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Vehicle & Permit button and Leaderboard button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenVehiclePermitDialog,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryText),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_profile_vehicle_permit")
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = goldAccent
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Veicolo & ZTL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNight) Color(0xFF1E2B45) else goldAccent.copy(alpha = 0.14f),
                        contentColor = goldAccent
                    ),
                    border = if (isNight) null else BorderStroke(1.dp, goldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_profile_leaderboard")
                ) {
                    Icon(
                        imageVector = Icons.Default.Leaderboard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = goldAccent
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Classifica", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 0 SUB-COMPOSABLES: MY REPORTS SECTION
// -------------------------------------------------------------

@Composable
private fun AuthPromptCard(onLoginClick: () -> Unit) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surface
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, TerracottaPrimary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = TerracottaPrimary,
                modifier = Modifier.size(42.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Accesso Richiesto per le Segnalazioni",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Per garantire l'alta affidabilità della mappa, l'invio di segnalazioni di posti e pericoli ZTL richiede un account verificato. Accedi con Google per sincronizzare i tuoi report e guadagnare punti karma.",
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLoginClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_login_prompt")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Login,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Accedi con Google", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UserReportsSummaryCard(
    reports: List<UserSubmittedReport>,
    onOpenZtlHazardDialog: () -> Unit,
    onRefreshUserReports: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surface
    val tileBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    val totalCount = reports.size
    val activeCount = reports.count { it.status == ReportStatus.ACTIVE || it.status == ReportStatus.VERIFIED }
    val totalKarma = reports.sumOf { it.karmaAwarded }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LE MIE SEGNALAZIONI ATTIVE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = goldAccent
                    )
                    Text(
                        text = "$activeCount attive su $totalCount registrate",
                        fontSize = 13.sp,
                        color = secondaryText
                    )
                }

                IconButton(
                    onClick = onRefreshUserReports,
                    modifier = Modifier.size(48.dp).testTag("btn_refresh_user_reports")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Aggiorna segnalazioni",
                        tint = cyanAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stat 1: Total Reports
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Totale", fontSize = 10.sp, color = mutedText)
                        Text("$totalCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryText)
                    }
                }

                // Stat 2: Active / Verified
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Attive/Verificate", fontSize = 10.sp, color = mutedText)
                        Text("$activeCount", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = greenAccent)
                    }
                }

                // Stat 3: Karma Earned
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Karma Generato", fontSize = 10.sp, color = mutedText)
                        Text("+$totalKarma pt", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = goldAccent)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action button: Nuova Segnalazione ZTL / Pericolo
            Button(
                onClick = onOpenZtlHazardDialog,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_create_ztl_hazard_report")
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Nuova Segnalazione ZTL / Pericolo (+60 pt)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UserReportFilterChips(
    selectedCategory: ReportCategory?,
    onSelectCategory: (ReportCategory?) -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val redAccent = if (isNight) Color(0xFFFF5252) else Color(0xFFC62828)
    val amberAccent = if (isNight) Color(0xFFFFB74D) else Color(0xFFB45309)

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
                label = { Text("Tutte", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cyanAccent.copy(alpha = 0.2f),
                    selectedLabelColor = cyanAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_all_reports")
            )
        }

        item {
            FilterChip(
                selected = selectedCategory == ReportCategory.PARKING_DEPARTURE,
                onClick = { onSelectCategory(ReportCategory.PARKING_DEPARTURE) },
                label = { Text("Posti Liberati", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TerracottaPrimary.copy(alpha = 0.25f),
                    selectedLabelColor = TerracottaPrimary
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_parking_reports")
            )
        }

        item {
            FilterChip(
                selected = selectedCategory == ReportCategory.ZTL_HAZARD,
                onClick = { onSelectCategory(ReportCategory.ZTL_HAZARD) },
                label = { Text("Varchi ZTL", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = redAccent.copy(alpha = 0.2f),
                    selectedLabelColor = redAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_ztl_hazard_reports")
            )
        }

        item {
            FilterChip(
                selected = selectedCategory == ReportCategory.ROAD_WORK_HAZARD,
                onClick = { onSelectCategory(ReportCategory.ROAD_WORK_HAZARD) },
                label = { Text("Cantieri", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = amberAccent.copy(alpha = 0.2f),
                    selectedLabelColor = amberAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_roadwork_reports")
            )
        }
    }
}

@Composable
private fun EmptyReportsPlaceholder(onOpenZtlHazardDialog: () -> Unit) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF263248) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = mutedText,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Nessuna segnalazione in questa categoria",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Segnala una partenza o un'anomalia di varco ZTL per guadagnare punti karma e aiutare la community.",
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onOpenZtlHazardDialog,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_empty_create_report")
            ) {
                Text("Crea Segnalazione", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UserReportItemCard(
    report: UserSubmittedReport,
    onCancelReport: () -> Unit,
    onDeleteReport: () -> Unit,
    onNavigateToReport: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val dividerColor = if (isNight) Color(0xFF263248) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val bodyNoteText = if (isNight) Color(0xFFB0BEC5) else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    val dateFormat = remember { SimpleDateFormat("HH:mm - dd MMM", Locale.ITALY) }
    val formattedDate = remember(report.timestampEpochMs) {
        dateFormat.format(Date(report.timestampEpochMs))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_report_item_${report.reportId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Category & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(report.category.iconBadgeHex).copy(alpha = 0.2f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (report.category) {
                                    ReportCategory.PARKING_DEPARTURE -> Icons.Default.LocalParking
                                    ReportCategory.ZTL_HAZARD -> Icons.Default.Warning
                                    ReportCategory.ROAD_WORK_HAZARD -> Icons.Default.Construction
                                    ReportCategory.TRAFFIC_CONGESTION -> Icons.Default.Traffic
                                    else -> Icons.Default.DirectionsCar
                                },
                                contentDescription = null,
                                tint = Color(report.category.iconBadgeHex),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = report.category.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(report.status.badgeColorHex).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(report.status.badgeColorHex))
                ) {
                    Text(
                        text = report.status.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(report.status.badgeColorHex),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title & Street
            Text(
                text = report.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = cyanAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${report.streetAddress} (${report.cityName})",
                    fontSize = 12.sp,
                    color = secondaryText
                )
            }

            // Note & Telemetry
            if (report.statusNote.isNotBlank()) {
                Text(
                    text = report.statusNote,
                    fontSize = 11.sp,
                    color = bodyNoteText,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Community Confirmations & Karma
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = null,
                        tint = greenAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${report.confirmationsCount} conferme dalla community",
                        fontSize = 11.sp,
                        color = greenAccent
                    )
                }

                Text(
                    text = "+${report.karmaAwarded} pt • $formattedDate",
                    fontSize = 11.sp,
                    color = goldAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = dividerColor, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(8.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Delete button
                IconButton(
                    onClick = onDeleteReport,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_delete_report_${report.reportId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Rimuovi",
                        tint = mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Navigate shortcut
                OutlinedButton(
                    onClick = onNavigateToReport,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, borderColor),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_navigate_report_${report.reportId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = cyanAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Posizione", fontSize = 11.sp, color = primaryText)
                }

                // If active, allow marking as resolved
                if (report.status == ReportStatus.ACTIVE || report.status == ReportStatus.VERIFIED || report.status == ReportStatus.PENDING) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onCancelReport,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isNight) Color(0xFF2A364F) else greenAccent.copy(alpha = 0.14f)
                        ),
                        border = if (isNight) null else BorderStroke(1.dp, greenAccent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_cancel_report_${report.reportId}")
                    ) {
                        Text("Segna Risolta", fontSize = 11.sp, color = greenAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EcoAndCostSavingsCard(
    cityName: String,
    summary: com.example.ui.viewmodel.EcoSavingsSummary
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) Color(0xFF10241B) else Color(0xFFEDF7F2)
    val tileBg = if (isNight) Color(0xFF173327) else MaterialTheme.colorScheme.surface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, greenAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eco_cost_savings_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BILANCIO ECO & RISPARMI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = greenAccent
                )
                Text(
                    text = cityName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = goldAccent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "€ ${String.format(Locale.US, "%.2f", summary.estimatedEuroSaved)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = greenAccent
                        )
                        Text("Risparmiati", fontSize = 10.sp, color = secondaryText)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "-${summary.co2SavedGrams} g",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cyanAccent
                        )
                        Text("CO₂ Evitata", fontSize = 10.sp, color = secondaryText)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tileBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.minutesSaved} min",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = goldAccent
                        )
                        Text("Tempo Risparmiato", fontSize = 10.sp, color = secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 1 SUB-COMPOSABLES: GOOGLE SEARCH GROUNDED CLOSURES
// -------------------------------------------------------------

@Composable
private fun GroundedRoadClosuresHeaderCard(
    cityName: String,
    feed: TerminiEsquilinoRoadClosureFeed?,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = cyanAccent.copy(alpha = 0.15f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "GOOGLE SEARCH GROUNDING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = goldAccent
                        )
                        Text(
                            text = "Live Web Data • $cityName",
                            fontSize = 12.sp,
                            color = cyanAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = cyanAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(48.dp).testTag("btn_refresh_grounded_closures")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Aggiorna dati traffico live",
                            tint = cyanAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = feed?.summary ?: "Monitoraggio continuo cantieri, lavori stradali e chiusure temporanee nella tua area ($cityName).",
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            feed?.let {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aggiornato: ${it.lastUpdated}",
                        fontSize = 10.sp,
                        color = mutedText
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = greenAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, greenAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Grounding Attivo",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = greenAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadClosureEventCard(event: RoadClosureEvent) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val tileBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val bodyDescText = if (isNight) Color(0xFFB0BEC5) else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val amberAccent = if (isNight) AvailAmber else Color(0xFFB45309)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("road_closure_card_${event.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header with Impact badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (event.impactLevel) {
                        "ALTO" -> AvailRed.copy(alpha = 0.16f)
                        "MEDIO" -> amberAccent.copy(alpha = 0.16f)
                        else -> cyanAccent.copy(alpha = 0.16f)
                    },
                    border = BorderStroke(
                        1.dp,
                        when (event.impactLevel) {
                            "ALTO" -> AvailRed
                            "MEDIO" -> amberAccent
                            else -> cyanAccent
                        }
                    )
                ) {
                    Text(
                        text = "IMPATTO ${event.impactLevel}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (event.impactLevel) {
                            "ALTO" -> AvailRed
                            "MEDIO" -> amberAccent
                            else -> cyanAccent
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = event.category,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = goldAccent
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = event.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = TerracottaPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = event.streetAffected,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = event.description,
                fontSize = 12.sp,
                color = bodyDescText,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Parking Impact & AI Recommendation
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tileBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "IMPATTO SOSTA & CONSIGLIO:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = goldAccent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = event.parkingImpact,
                        fontSize = 11.sp,
                        color = primaryText,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Orario / Durata: ${event.schedule}",
                        fontSize = 10.sp,
                        color = mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Citation footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.sourceCitation,
                    fontSize = 9.sp,
                    color = mutedText
                )
                Text(
                    text = "Verificato: ${event.verifiedDate}",
                    fontSize = 9.sp,
                    color = mutedText
                )
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 2 SUB-COMPOSABLES: HISTORICAL ACTIVITY
// -------------------------------------------------------------

@Composable
private fun QuickActionsRow(
    savedCarLocation: SavedCarLocation?,
    onOpenDepartureModal: () -> Unit,
    onOpenSavedCar: () -> Unit,
    onOpenRegisterStay: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Sto Liberando un Posto
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TerracottaPrimary.copy(alpha = 0.12f)),
            border = BorderStroke(1.5.dp, TerracottaPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenDepartureModal() }
                .testTag("action_report_departure_card")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = TerracottaPrimary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Sto liberando un posto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        Text(
                            "Segnala in anticipo per +15 pt karma",
                            fontSize = 11.sp,
                            color = if (isNight) Color(0xFFFFB499) else TerracottaPrimary
                        )
                    }
                }
                Button(
                    onClick = onOpenDepartureModal,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_report_departure_now")
                ) {
                    Text("Segnala", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Dove ho parcheggiato?
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, if (savedCarLocation != null) cyanAccent else borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenSavedCar() }
                .testTag("action_saved_car_card")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (savedCarLocation != null) cyanAccent.copy(alpha = 0.2f) else borderColor.copy(alpha = 0.4f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = if (savedCarLocation != null) cyanAccent else mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Dove ho parcheggiato?", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        val status = if (savedCarLocation != null) {
                            if (savedCarLocation.isMeterActive) "Scadenza sosta: ${savedCarLocation.remainingMeterMinutes} min"
                            else "Auto salvata (${savedCarLocation.address})"
                        } else "Nessuna auto salvata. Tocca per memorizzare."
                        Text(status, fontSize = 11.sp, color = if (savedCarLocation != null) cyanAccent else mutedText)
                    }
                }
                IconButton(
                    onClick = onOpenSavedCar,
                    modifier = Modifier.size(48.dp).testTag("btn_open_saved_car_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Timer Sosta",
                        tint = if (savedCarLocation != null) cyanAccent else secondaryText
                    )
                }
            }
        }

        // Registra Sosta Corrente
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenRegisterStay() }
                .testTag("action_register_stay_card")
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = greenAccent.copy(alpha = 0.15f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = greenAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Registra Sosta e Orario", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryText)
                    Text("Imposta promemoria scadenza e pulizia strade", fontSize = 11.sp, color = secondaryText)
                }
            }
        }
    }
}

@Composable
private fun ActivityFilterChips(
    selectedFilter: UserActivityType?,
    onSelectFilter: (UserActivityType?) -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = selectedFilter == null,
                onClick = { onSelectFilter(null) },
                label = { Text("Tutti", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cyanAccent.copy(alpha = 0.2f),
                    selectedLabelColor = cyanAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_all_activities")
            )
        }
        item {
            FilterChip(
                selected = selectedFilter == UserActivityType.REPORTED_DEPARTURE,
                onClick = { onSelectFilter(UserActivityType.REPORTED_DEPARTURE) },
                label = { Text("Partenze Segnalate", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TerracottaPrimary.copy(alpha = 0.25f),
                    selectedLabelColor = TerracottaPrimary
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_departure_activities")
            )
        }
        item {
            FilterChip(
                selected = selectedFilter == UserActivityType.REGISTERED_STAY,
                onClick = { onSelectFilter(UserActivityType.REGISTERED_STAY) },
                label = { Text("Soste Registrate", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = greenAccent.copy(alpha = 0.2f),
                    selectedLabelColor = greenAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_stay_activities")
            )
        }
        item {
            FilterChip(
                selected = selectedFilter == UserActivityType.VERIFIED_SPOT,
                onClick = { onSelectFilter(UserActivityType.VERIFIED_SPOT) },
                label = { Text("Verifiche", fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = goldAccent.copy(alpha = 0.2f),
                    selectedLabelColor = goldAccent
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("filter_feedback_activities")
            )
        }
    }
}

@Composable
private fun EmptyActivityPlaceholder() {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF263248) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = mutedText,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Nessuna attività registrata",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Segnala una partenza o registra una sosta per guadagnare punti karma!",
                fontSize = 12.sp,
                color = secondaryText,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun ActivityRecordItemCard(
    activity: UserActivityRecord,
    onNavigateToSpot: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceVariant else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    val dateFormat = remember { SimpleDateFormat("HH:mm - dd MMM", Locale.ITALY) }
    val formattedTime = remember(activity.timestampEpochMs) {
        dateFormat.format(Date(activity.timestampEpochMs))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToSpot() }
            .testTag("activity_record_${activity.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (activity.type) {
                        UserActivityType.REPORTED_DEPARTURE -> TerracottaPrimary.copy(alpha = 0.2f)
                        UserActivityType.REGISTERED_STAY -> greenAccent.copy(alpha = 0.2f)
                        UserActivityType.VERIFIED_SPOT, UserActivityType.FOUND_SPOT -> goldAccent.copy(alpha = 0.2f)
                        UserActivityType.COMMUNITY_BONUS -> cyanAccent.copy(alpha = 0.2f)
                        UserActivityType.OCCUPANCY_STATUS_UPDATE -> cyanAccent.copy(alpha = 0.2f)
                        UserActivityType.HELPED_DRIVER_SPOT -> goldAccent.copy(alpha = 0.2f)
                        UserActivityType.ECO_LOW_CONGESTION_PARKING -> cyanAccent.copy(alpha = 0.2f)
                        UserActivityType.ECO_BIKE_MOBILITY -> greenAccent.copy(alpha = 0.2f)
                        UserActivityType.ECO_PUBLIC_TRANSIT -> goldAccent.copy(alpha = 0.2f)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (activity.type) {
                                UserActivityType.REPORTED_DEPARTURE -> Icons.Default.LocalParking
                                UserActivityType.REGISTERED_STAY -> Icons.Default.HourglassTop
                                UserActivityType.VERIFIED_SPOT, UserActivityType.FOUND_SPOT -> Icons.Default.RateReview
                                UserActivityType.COMMUNITY_BONUS -> Icons.Default.EmojiEvents
                                UserActivityType.OCCUPANCY_STATUS_UPDATE -> Icons.Default.LocalParking
                                UserActivityType.HELPED_DRIVER_SPOT -> Icons.Default.EmojiEvents
                                UserActivityType.ECO_LOW_CONGESTION_PARKING -> Icons.Default.Eco
                                UserActivityType.ECO_BIKE_MOBILITY -> Icons.AutoMirrored.Filled.DirectionsBike
                                UserActivityType.ECO_PUBLIC_TRANSIT -> Icons.Default.DirectionsBus
                            },
                            contentDescription = null,
                            tint = when (activity.type) {
                                UserActivityType.REPORTED_DEPARTURE -> TerracottaPrimary
                                UserActivityType.REGISTERED_STAY -> greenAccent
                                UserActivityType.VERIFIED_SPOT, UserActivityType.FOUND_SPOT -> goldAccent
                                UserActivityType.COMMUNITY_BONUS -> cyanAccent
                                UserActivityType.OCCUPANCY_STATUS_UPDATE -> cyanAccent
                                UserActivityType.HELPED_DRIVER_SPOT -> goldAccent
                                UserActivityType.ECO_LOW_CONGESTION_PARKING -> cyanAccent
                                UserActivityType.ECO_BIKE_MOBILITY -> greenAccent
                                UserActivityType.ECO_PUBLIC_TRANSIT -> goldAccent
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = activity.microAreaName.ifBlank { activity.title },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Text(
                        text = "$formattedTime • ${activity.statusNotes.ifBlank { activity.streetAddress }}",
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = goldAccent.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "+${activity.rewardPoints} pt",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = goldAccent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3 SUB-COMPOSABLES: PREFERENCES & ACCOUNT MANAGEMENT
// -------------------------------------------------------------

@Composable
private fun PreferencesAndAccountSection(
    currentUser: FirebaseUser?,
    userSettings: UserSettings,
    userProfile: UserProfile,
    onOpenVehiclePermitDialog: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onUpdateLanguage: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onToggleZtlAlerts: (Boolean) -> Unit,
    onToggleStreetCleaningAlerts: (Boolean) -> Unit,
    onToggleSmartDepartureReminder: (Boolean) -> Unit,
    onToggleAdaptiveGpsBatterySaver: ((Boolean) -> Unit)? = null,
    onResetProfile: () -> Unit
) {
    val isNight = LocalNightModeActive.current
    val cardBg = if (isNight) DarkSurfaceElevated else MaterialTheme.colorScheme.surface
    val borderColor = if (isNight) Color(0xFF2E384D) else MaterialTheme.colorScheme.outlineVariant
    val dividerColor = if (isNight) Color(0xFF263248) else MaterialTheme.colorScheme.outlineVariant
    val primaryText = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val mutedText = if (isNight) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant
    val cyanAccent = if (isNight) BrandNeonCyan else Color(0xFF0284C7)
    val greenAccent = if (isNight) AvailGreen else Color(0xFF15803D)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)
    val dangerAccent = if (isNight) Color(0xFFFF5252) else Color(0xFFC62828)
    val dangerTitle = if (isNight) Color(0xFFFF8A80) else Color(0xFFC62828)
    val dangerCardBg = if (isNight) DarkSurfaceElevated else Color(0xFFFFF1F2)
    val dangerBorder = if (isNight) Color(0xFF4A2525) else Color(0xFFFCA5A5)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Section: Veicolo & Permessi ZTL
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "VEICOLO & PERMESSI ZTL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = goldAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val plate = userProfile.licensePlate.ifBlank { "Nessuna targa salvata" }
                        val model = userProfile.vehicleModel.ifBlank { "Imposta veicolo per filtro ZTL" }
                        Text(text = plate, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryText)
                        Text(text = model, fontSize = 12.sp, color = secondaryText)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenVehiclePermitDialog,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_manage_vehicle_permits")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Modifica", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section: Notifiche Smart
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "NOTIFICHE INTELLIGENTI & AVVISI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = goldAccent
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Toggle 1: ZTL Warnings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = dangerAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Avviso varchi ZTL attivi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
                            Text("Allerta sonora quando ti avvicini a varchi non autorizzati", fontSize = 11.sp, color = mutedText)
                        }
                    }
                    Switch(
                        checked = userSettings.notifyZtlBreach,
                        onCheckedChange = onToggleZtlAlerts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TerracottaPrimary
                        ),
                        modifier = Modifier.testTag("switch_ztl_alerts")
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 10.dp))

                // Toggle 2: Street Cleaning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = cyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Lavaggio strade & Divieti", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
                            Text("Promemoria orari pulizia strade nella tua zona di sosta", fontSize = 11.sp, color = mutedText)
                        }
                    }
                    Switch(
                        checked = userSettings.notifyStreetCleaning,
                        onCheckedChange = onToggleStreetCleaningAlerts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = cyanAccent
                        ),
                        modifier = Modifier.testTag("switch_street_cleaning_alerts")
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 10.dp))

                // Toggle 3: Departure Reminders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = greenAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Posti liberati nelle vicinanze", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
                            Text("Notifica istantanea quando un autista libera un posto vicino a te", fontSize = 11.sp, color = mutedText)
                        }
                    }
                    Switch(
                        checked = userSettings.notifyDepartureAlerts,
                        onCheckedChange = onToggleSmartDepartureReminder,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = greenAccent
                        ),
                        modifier = Modifier.testTag("switch_departure_alerts")
                    )
                }

                if (onToggleAdaptiveGpsBatterySaver != null) {
                    HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 10.dp))

                    // Toggle 4: Adaptive Background GPS Battery Saver
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BatterySaver,
                                contentDescription = "Risparmio batteria GPS",
                                tint = greenAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Risparmio batteria GPS background", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryText)
                                Text("Riduce la frequenza GPS quando sei fermo o fuori da ZTL attive", fontSize = 11.sp, color = mutedText)
                            }
                        }
                        Switch(
                            checked = userSettings.adaptiveGpsBatterySaverEnabled,
                            onCheckedChange = onToggleAdaptiveGpsBatterySaver,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = greenAccent
                            ),
                            modifier = Modifier.testTag("profile_switch_adaptive_gps_battery_saver")
                        )
                    }
                }
            }
        }

        // Section: Aspetto & Lingua
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "LINGUA & TEMA VISIVO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = goldAccent
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Language
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = goldAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Lingua App", fontSize = 13.sp, color = primaryText)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = userSettings.language == "it",
                            onClick = { onUpdateLanguage("it") },
                            label = { Text("Italiano", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = goldAccent.copy(alpha = 0.25f),
                                selectedLabelColor = goldAccent
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_language_it")
                        )
                        FilterChip(
                            selected = userSettings.language == "en",
                            onClick = { onUpdateLanguage("en") },
                            label = { Text("English", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = goldAccent.copy(alpha = 0.25f),
                                selectedLabelColor = goldAccent
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("toggle_language_en")
                        )
                    }
                }

                HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(vertical = 10.dp))

                // Theme Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tema Interfaccia", fontSize = 13.sp, color = primaryText)
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = userSettings.themeMode == ThemeMode.DARK,
                            onClick = { onUpdateThemeMode(ThemeMode.DARK) },
                            label = { Text("Scuro", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyanAccent.copy(alpha = 0.25f),
                                selectedLabelColor = cyanAccent
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("theme_chip_dark")
                        )
                        FilterChip(
                            selected = userSettings.themeMode == ThemeMode.LIGHT,
                            onClick = { onUpdateThemeMode(ThemeMode.LIGHT) },
                            label = { Text("Chiaro", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyanAccent.copy(alpha = 0.25f),
                                selectedLabelColor = cyanAccent
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("theme_chip_light")
                        )
                    }
                }
            }
        }

        // Section: Sessione & Logout
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (currentUser != null) {
                    Text(
                        text = "ACCOUNT AUTENTICATO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = goldAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentUser.email ?: "Account Google",
                        fontSize = 13.sp,
                        color = primaryText,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onLogoutClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF37474F)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_logout")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Disconnetti Account", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                } else {
                    Button(
                        onClick = onLoginClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_preferences_login")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Accedi con Google", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Section: Azzeramento Profilo & Nuovo Utente ("azzera tutte le info dei profili, devono essere nuovi")
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = dangerCardBg),
            border = BorderStroke(1.dp, dangerBorder),
            modifier = Modifier.fillMaxWidth().testTag("card_reset_profile_section")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = dangerAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GESTIONE PROFILO & AZZERAMENTO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = dangerTitle
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Azzera tutte le informazioni del profilo, le targhe registrate, i permessi ZTL e lo storico per ripartire come nuovo pilota a 0 XP.",
                    fontSize = 12.sp,
                    color = secondaryText,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onResetProfile,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_reset_user_profile")
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Azzera Profilo (Nuovo Utente)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
