package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.PlacesAutocompleteService
import java.util.Locale
import com.example.R
import com.example.data.model.MicroArea
import com.example.data.model.ParkingTypeCategory
import com.example.data.model.PlacePrediction
import com.example.data.model.PublicPoiCategory
import com.example.data.model.UserProfile
import com.example.ui.theme.BrandNeonCyan
import com.example.ui.theme.RomanGold
import com.example.ui.theme.TerracottaPrimary
import com.example.util.AiCameraVisionScanResult
import com.example.util.ZtlStatusHelper
import com.example.util.ZtlStatusResult

@Composable
fun GoogleMapsStylePatchPanel(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: ((String) -> Unit)? = null,
    predictions: List<PlacePrediction>,
    isSearching: Boolean,
    selectedCategory: ParkingTypeCategory,
    onSelectCategory: (ParkingTypeCategory) -> Unit,
    onSelectPrediction: (PlacePrediction) -> Unit,
    onUseCurrentLocation: () -> Unit,
    selectedCityName: String = "La tua Zona",
    onOpenCityPicker: () -> Unit = {},
    userProfile: UserProfile,
    onOpenProfile: () -> Unit,
    onOpenAiCameraSheet: () -> Unit,
    onOpenGeminiChat: () -> Unit,
    aiCameraScanResult: AiCameraVisionScanResult?,
    isAiCameraScanning: Boolean,
    onOpenContributorBadges: () -> Unit = {},
    isZtlMapFilterActive: Boolean = false,
    onToggleZtlMapFilter: () -> Unit = {},
    ztlStatusResult: ZtlStatusResult = ZtlStatusHelper.checkUniversalZoneStatus(null, emptyList()),
    isFreeWhiteSelected: Boolean = false,
    isMeteredBlueSelected: Boolean = false,
    isSmartValueSortEnabled: Boolean = false,
    onToggleFreeWhite: () -> Unit = { onSelectCategory(ParkingTypeCategory.PUBLIC) },
    onToggleMeteredBlue: () -> Unit = { onSelectCategory(ParkingTypeCategory.PUBLIC) },
    onToggleSmartValueSort: () -> Unit = {},
    selectedPoiCategory: PublicPoiCategory = PublicPoiCategory.PARKING,
    onSelectPoiCategory: (PublicPoiCategory) -> Unit = {},
    partialSuggestions: List<PlacesAutocompleteService.PartialQuerySuggestion> = emptyList(),
    onApplyPartialSuggestion: (PlacesAutocompleteService.PartialQuerySuggestion) -> Unit = {},
    favoriteAreas: List<MicroArea> = emptyList(),
    onSelectFavoriteArea: (MicroArea) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isSearchFocused by remember { mutableStateOf(false) }
    val responsiveStyle = com.example.ui.theme.LocalResponsiveStyle.current
    val isExtraSmall = responsiveStyle.isExtraSmallMobile
    val isNight = com.example.ui.theme.LocalNightModeActive.current
    val searchCardBg = if (isNight) Color(0xFF171E28) else MaterialTheme.colorScheme.surface
    val searchCardBorder = if (isNight) Color(0xFF2E3B4D) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val searchTextColor = if (isNight) Color.White else MaterialTheme.colorScheme.onSurface
    val searchPlaceholderColor = if (isNight) Color.LightGray.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val dropdownBg = if (isNight) Color(0xFF141A22) else MaterialTheme.colorScheme.surface
    val dropdownBorder = if (isNight) Color(0xFF2C394A) else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    val chipUnselectedBg = if (isNight) Color(0xFF1E2633) else MaterialTheme.colorScheme.surfaceVariant
    val chipUnselectedBorder = if (isNight) Color(0xFF2C394A) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val chipUnselectedText = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val accentCyan = if (isNight) BrandNeonCyan else Color(0xFF0369A1)
    val goldAccent = if (isNight) RomanGold else Color(0xFFB45309)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isExtraSmall) 6.dp else 10.dp, vertical = 2.dp)
            .testTag("google_maps_patch_panel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Google Maps Style Search Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = searchCardBg),
            border = BorderStroke(1.dp, searchCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .testTag("top_maps_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isExtraSmall) 8.dp else 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading Search Icon
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Cerca",
                    tint = accentCyan,
                    modifier = Modifier
                        .size(if (isExtraSmall) 18.dp else 22.dp)
                        .padding(start = 2.dp)
                )

                Spacer(modifier = Modifier.width(if (isExtraSmall) 6.dp else 8.dp))

                // Spacious Search Input Field
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isExtraSmall) "Cerca via, bar, benzina..." else "Cerca via, ristorante, carburante o città...",
                            color = searchPlaceholderColor,
                            fontSize = if (isExtraSmall) 12.sp else 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = searchTextColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(accentCyan),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            onSubmitSearch?.invoke(searchQuery)
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState -> isSearchFocused = focusState.isFocused }
                            .testTag("places_search_input")
                    )
                }

                if (isSearching) {
                    CircularProgressIndicator(
                        color = accentCyan,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            onSubmitSearch?.invoke(searchQuery)
                        },
                        modifier = Modifier.size(48.dp).testTag("btn_trigger_search")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cerca destinazione",
                            tint = accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(48.dp).testTag("clear_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Cancella testo",
                            tint = searchPlaceholderColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    // AI Public Camera Scanner Quick Button
                    IconButton(
                        onClick = onOpenAiCameraSheet,
                        modifier = Modifier.size(48.dp).testTag("btn_quick_ai_cameras")
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "AI Camera Vision",
                                tint = if (aiCameraScanResult != null) accentCyan else searchPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                            if (aiCameraScanResult != null && aiCameraScanResult.totalVacantSpotsDetected > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF00E676), CircleShape)
                                )
                            }
                        }
                    }

                    // GPS Target Icon
                    IconButton(
                        onClick = onUseCurrentLocation,
                        modifier = Modifier.size(48.dp).testTag("search_gps_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Usa posizione GPS attuale",
                            tint = goldAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // User Profile Avatar with Digital Status Icon Badge
                val contributorStatus = userProfile.contributorStatus
                val tierBadgeColor = Color(contributorStatus.badgeColorHex)
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tierBadgeColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.4.dp, tierBadgeColor),
                        onClick = onOpenProfile,
                        modifier = Modifier.size(36.dp).testTag("top_patch_profile_avatar")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (userProfile.username.isNotBlank()) userProfile.username.take(1).uppercase() else "P",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = tierBadgeColor
                            )
                        }
                    }

                    // Digital Status Badge Glyph Overlay
                    Surface(
                        shape = CircleShape,
                        color = if (isNight) Color(0xFF0F1520) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, tierBadgeColor),
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .clickable(onClick = onOpenContributorBadges)
                            .testTag("top_patch_contributor_badge_icon")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = contributorStatus.badgeEmoji,
                                fontSize = 8.sp
                            )
                        }
                    }
                }
            }
        }

        // Quick-Recall Favorites Strip when Search Bar is Focused
        AnimatedVisibility(
            visible = favoriteAreas.isNotEmpty() && isSearchFocused && searchQuery.isBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 4.dp)
                    .horizontalScroll(rememberScrollState())
                    .testTag("search_favorites_quick_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                favoriteAreas.take(6).forEach { fav ->
                    SuggestionChip(
                        onClick = {
                            focusManager.clearFocus()
                            onSelectFavoriteArea(fav)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Richiama preferito ${fav.name}",
                                tint = goldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${fav.name} • ${fav.baselineAvailability}%",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = searchTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = chipUnselectedBg
                        ),
                        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("search_favorite_chip_${fav.id}")
                    )
                }
            }
        }

        // Partial-Query Auto-Suggestion Strip (supports incomplete prefixes, street abbreviations & recents)
        AnimatedVisibility(
            visible = partialSuggestions.isNotEmpty() && (searchQuery.isNotBlank() || isSearchFocused),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 4.dp)
                    .horizontalScroll(rememberScrollState())
                    .testTag("partial_query_suggestions_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                partialSuggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = {
                            if (suggestion.prediction != null) {
                                focusManager.clearFocus()
                            }
                            onApplyPartialSuggestion(suggestion)
                        },
                        icon = {
                            Icon(
                                imageVector = if (suggestion.isRecent) Icons.Default.History else Icons.Default.Search,
                                contentDescription = null,
                                tint = if (suggestion.isRecent) goldAccent else accentCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = suggestion.displayLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = searchTextColor,
                                    maxLines = 1
                                )
                                if (suggestion.zoneHint.isNotBlank()) {
                                    Text(
                                        text = "• ${suggestion.zoneHint}",
                                        fontSize = 10.sp,
                                        color = accentCyan,
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = chipUnselectedBg
                        ),
                        border = BorderStroke(1.dp, chipUnselectedBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("partial_suggestion_chip_${suggestion.id}")
                    )
                }
            }
        }

        // Suggestions Dropdown with Zone Disambiguation & Proximity Badges
        AnimatedVisibility(
            visible = searchQuery.isNotBlank() && predictions.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = dropdownBg),
                border = BorderStroke(1.dp, dropdownBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 4.dp)
                    .testTag("places_predictions_dropdown")
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp, max = 280.dp)
                ) {
                    items(predictions, key = { it.placeId }) { pred ->
                        val badgeTint = when {
                            pred.isAmbiguousDuplicate -> goldAccent
                            pred.isCity -> goldAccent
                            else -> accentCyan
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    onSelectPrediction(pred)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("prediction_item_${pred.placeId}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = badgeTint.copy(alpha = 0.18f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (pred.isCity) Icons.Default.LocationCity else Icons.Default.Place,
                                        contentDescription = null,
                                        tint = badgeTint,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = pred.primaryText,
                                        color = searchTextColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = badgeTint.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = if (pred.isCity) "Località" else "Indirizzo",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeTint,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                        )
                                    }
                                    if (pred.distanceKm != null) {
                                        val distLabel = if (pred.distanceKm < 1.0) {
                                            "${(pred.distanceKm * 1000).toInt()} m"
                                        } else {
                                            String.format(Locale.US, "%.1f km", pred.distanceKm)
                                        }
                                        Text(
                                            text = distLabel,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentCyan
                                        )
                                    }
                                }
                                val zoneText = pred.resolvedZoneLabel
                                if (zoneText.isNotBlank() || pred.isAmbiguousDuplicate) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (pred.isAmbiguousDuplicate) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = goldAccent.copy(alpha = 0.22f),
                                                modifier = Modifier.testTag("ambiguous_zone_badge_${pred.placeId}")
                                            ) {
                                                Text(
                                                    text = "Omonimo • Zona:",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = goldAccent,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (zoneText.isNotBlank()) {
                                            Text(
                                                text = zoneText,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (pred.isAmbiguousDuplicate) searchTextColor else accentCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = pred.secondaryText,
                                    color = searchPlaceholderColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSelectPrediction(pred)
                                },
                                modifier = Modifier.size(48.dp).testTag("direct_nav_pred_${pred.placeId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = "Naviga a questa destinazione",
                                    tint = accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Clean Horizontal Category Filter Chips Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Community Contributor Digital Status Badge Pill
            CommunityContributorPill(
                status = userProfile.contributorStatus,
                onClick = onOpenContributorBadges
            )

            // Best Smart Value Ranker
            CategoryPillChip(
                label = "Migliori (Valore)",
                icon = Icons.Default.AutoAwesome,
                isSelected = isSmartValueSortEnabled,
                onClick = onToggleSmartValueSort,
                testTag = "filter_chip_smart_value"
            )

            // All
            CategoryPillChip(
                label = "Tutti",
                icon = Icons.Default.LocalParking,
                isSelected = selectedCategory == ParkingTypeCategory.ALL && !isFreeWhiteSelected && !isMeteredBlueSelected,
                onClick = { onSelectCategory(ParkingTypeCategory.ALL) },
                testTag = "filter_chip_all"
            )

            // Free White Spots (Independent filter)
            CategoryPillChip(
                label = "Strisce Bianche (Free)",
                icon = Icons.Default.DirectionsCar,
                isSelected = isFreeWhiteSelected,
                onClick = onToggleFreeWhite,
                testTag = "filter_chip_free_white"
            )

            // Metered Blue (Independent filter)
            CategoryPillChip(
                label = "Strisce Blu",
                icon = Icons.Default.LocalParking,
                isSelected = isMeteredBlueSelected,
                onClick = onToggleMeteredBlue,
                testTag = "filter_chip_metered_blue"
            )

            // EV Charging
            CategoryPillChip(
                label = "Ricarica EV",
                icon = Icons.Default.ElectricCar,
                isSelected = selectedCategory == ParkingTypeCategory.EV_CHARGING,
                onClick = { onSelectCategory(ParkingTypeCategory.EV_CHARGING) },
                testTag = "filter_chip_ev_charging"
            )

            // Covered Garage
            CategoryPillChip(
                label = "Garage Coperti",
                icon = Icons.Default.Warehouse,
                isSelected = selectedCategory == ParkingTypeCategory.PRIVATE,
                onClick = { onSelectCategory(ParkingTypeCategory.PRIVATE) },
                testTag = "filter_chip_garage"
            )

            // Disabled Accessible
            CategoryPillChip(
                label = "Disabili H",
                icon = Icons.AutoMirrored.Filled.Accessible,
                isSelected = selectedCategory == ParkingTypeCategory.ACCESSIBLE,
                onClick = { onSelectCategory(ParkingTypeCategory.ACCESSIBLE) },
                testTag = "filter_chip_accessible"
            )

            // Public Places Discovery Chips (Restaurants, Fuel/EV, Transit, Health, Radar, All Places)
            CategoryPillChip(
                label = "Ristoranti",
                icon = Icons.Default.Restaurant,
                isSelected = selectedPoiCategory == PublicPoiCategory.RESTAURANTS,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.RESTAURANTS) PublicPoiCategory.PARKING else PublicPoiCategory.RESTAURANTS
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_restaurants"
            )
            CategoryPillChip(
                label = "Carburanti & EV",
                icon = Icons.Default.LocalGasStation,
                isSelected = selectedPoiCategory == PublicPoiCategory.FUEL_STATIONS,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.FUEL_STATIONS) PublicPoiCategory.PARKING else PublicPoiCategory.FUEL_STATIONS
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_fuel"
            )
            CategoryPillChip(
                label = "Treni & Metro",
                icon = Icons.Default.DirectionsTransit,
                isSelected = selectedPoiCategory == PublicPoiCategory.TRANSIT_HUBS,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.TRANSIT_HUBS) PublicPoiCategory.PARKING else PublicPoiCategory.TRANSIT_HUBS
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_transit"
            )
            CategoryPillChip(
                label = "Ospedali & Farmacie",
                icon = Icons.Default.LocalHospital,
                isSelected = selectedPoiCategory == PublicPoiCategory.HEALTH_SERVICES,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.HEALTH_SERVICES) PublicPoiCategory.PARKING else PublicPoiCategory.HEALTH_SERVICES
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_health"
            )
            CategoryPillChip(
                label = "Autovelox & Waze",
                icon = Icons.Default.Speed,
                isSelected = selectedPoiCategory == PublicPoiCategory.SPEED_RADAR,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.SPEED_RADAR) PublicPoiCategory.PARKING else PublicPoiCategory.SPEED_RADAR
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_radar"
            )
            CategoryPillChip(
                label = "Luoghi Pubblici",
                icon = Icons.Default.Public,
                isSelected = selectedPoiCategory == PublicPoiCategory.ALL_PUBLIC,
                onClick = {
                    val next = if (selectedPoiCategory == PublicPoiCategory.ALL_PUBLIC) PublicPoiCategory.PARKING else PublicPoiCategory.ALL_PUBLIC
                    onSelectPoiCategory(next)
                },
                testTag = "poi_chip_all_public"
            )

            // AI Camera Vision Quick Filter
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (aiCameraScanResult != null) accentCyan.copy(alpha = 0.2f) else chipUnselectedBg,
                border = BorderStroke(1.dp, if (aiCameraScanResult != null) accentCyan else chipUnselectedBorder),
                onClick = onOpenAiCameraSheet,
                modifier = Modifier.testTag("filter_chip_ai_cameras")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (aiCameraScanResult != null) "AI Vision (${aiCameraScanResult.totalVacantSpotsDetected} liberi)" else "Telecamere AI Vision",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (aiCameraScanResult != null) accentCyan else chipUnselectedText
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPillChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isNight = com.example.ui.theme.LocalNightModeActive.current
    val chipBg = if (isNight) Color(0xFF1E2633) else MaterialTheme.colorScheme.surfaceVariant
    val chipLabel = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant
    val chipBorder = if (isNight) Color(0xFF2C394A) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(13.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TerracottaPrimary,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
            containerColor = chipBg,
            labelColor = chipLabel
        ),
        border = BorderStroke(1.dp, if (isSelected) TerracottaPrimary else chipBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun ProminentZtlStatusToggleButton(
    isZtlActive: Boolean,
    isFilterActive: Boolean,
    onToggleFilter: () -> Unit,
    ztlStatusResult: ZtlStatusResult,
    modifier: Modifier = Modifier
) {
    val isNight = com.example.ui.theme.LocalNightModeActive.current
    val infiniteTransition = rememberInfiniteTransition(label = "ztl_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val activeRed = if (isNight) Color(0xFFFF5252) else Color(0xFFB91C1C)
    val safeGreen = if (isNight) Color(0xFF00E676) else Color(0xFF047857)
    val surfaceBg = when {
        isNight && isZtlActive -> if (isFilterActive) Color(0xFF2E1116) else Color(0xFF221317)
        isNight -> Color(0xFF0F2618)
        isZtlActive -> if (isFilterActive) Color(0xFFFEE2E2) else Color(0xFFFEF2F2)
        else -> Color(0xFFECFDF5)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surfaceBg,
        border = BorderStroke(
            width = if (isFilterActive) 1.5.dp else 1.dp,
            color = if (isZtlActive) {
                if (isFilterActive) activeRed else activeRed.copy(alpha = 0.65f)
            } else {
                safeGreen.copy(alpha = 0.75f)
            }
        ),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        onClick = onToggleFilter,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("prominent_ztl_toggle_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status Icon Indicator with Pulse if Active
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .scale(if (isZtlActive) pulseScale else 1f)
                    .background(
                        color = (if (isZtlActive) activeRed else safeGreen).copy(alpha = 0.2f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (isZtlActive) activeRed else safeGreen,
                            shape = CircleShape
                        )
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Text Description
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isZtlActive) "ZTL ATTIVA" else "ZTL LIBERA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.3.sp,
                    color = if (isZtlActive) activeRed else safeGreen,
                    maxLines = 1
                )
                Text(
                    text = if (isZtlActive) {
                        if (isFilterActive) "Filtro Sicuro ON" else "Varchi Accesi"
                    } else {
                        "Transito consentito"
                    },
                    fontSize = 9.sp,
                    color = if (isNight) Color.LightGray else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Action Pill / Status Indicator
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isZtlActive) {
                    if (isFilterActive) activeRed else activeRed.copy(alpha = 0.16f)
                } else {
                    safeGreen.copy(alpha = 0.18f)
                },
                border = BorderStroke(
                    0.8.dp,
                    if (isZtlActive) activeRed.copy(alpha = 0.65f) else safeGreen
                )
            ) {
                Text(
                    text = if (isZtlActive) {
                        if (isFilterActive) "ON ✓" else "Filtra"
                    } else {
                        "OK"
                    },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isZtlActive && isFilterActive -> Color.White
                        isNight -> Color.White
                        isZtlActive -> activeRed
                        else -> safeGreen
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

