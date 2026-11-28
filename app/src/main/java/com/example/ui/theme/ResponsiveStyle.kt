package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Screen form factors categorized by available width in Dp, supporting
 * extra-small phones (<360dp), compact phones (360-399dp), standard phones (400-599dp),
 * foldables (600-839dp), and tablets (>=840dp).
 */
enum class ScreenFormFactor {
    EXTRA_SMALL_MOBILE, // Width < 360.dp (e.g. 320dp, Galaxy Fold cover, split-screen multi-window)
    COMPACT_MOBILE,     // Width 360.dp .. 399.dp (compact smartphones)
    STANDARD_MOBILE,    // Width 400.dp .. 599.dp (typical smartphones)
    FOLDABLE_MEDIUM,    // Width 600.dp .. 839.dp (unfolded foldables, small tablets)
    EXPANDED_TABLET     // Width >= 840.dp (large tablets, desktop / landscape foldables)
}

/**
 * Specific scaling factors evaluated dynamically using BoxWithConstraints
 * to prevent layout clipping and overflow on small screens while taking advantage
 * of large tablet real estate.
 */
data class ResponsiveScaleFactors(
    val textScale: Float,           // Ratio for typography scaling
    val touchTargetScale: Float,    // Ratio for interactive touch targets (enforcing >= 48dp)
    val paddingScale: Float,        // Ratio for content padding
    val iconScale: Float            // Ratio for icon dimensions
)

/**
 * Responsive button styling attributes that dynamically scale
 * based on screen width and pixel density while guaranteeing
 * accessible touch targets (at least 48.dp).
 */
data class ResponsiveButtonStyle(
    val minHeight: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val iconSize: Dp,
    val fontSize: TextUnit,
    val cornerRadius: Dp,
    val iconSpacing: Dp
) {
    val paddingValues: PaddingValues
        get() = PaddingValues(horizontal = horizontalPadding, vertical = verticalPadding)

    val shape: Shape
        get() = RoundedCornerShape(cornerRadius)
}

/**
 * Responsive container and card styling attributes to structure
 * information layouts cleanly across compact, standard, and wide viewports.
 */
data class ResponsiveContainerStyle(
    val maxWidth: Dp,
    val contentPadding: Dp,
    val cornerRadius: Dp,
    val elevation: Dp,
    val titleSize: TextUnit,
    val subtitleSize: TextUnit,
    val bodySize: TextUnit,
    val itemSpacing: Dp,
    val isSideAnchored: Boolean // Whether card docks to side on wide screens instead of full width
) {
    val shape: Shape
        get() = RoundedCornerShape(cornerRadius)

    val paddingValues: PaddingValues
        get() = PaddingValues(contentPadding)
}

/**
 * Master responsive style bundling scaling factors, button, container, and layout metrics.
 */
data class ResponsiveStyle(
    val formFactor: ScreenFormFactor,
    val screenWidthDp: Dp,
    val screenHeightDp: Dp,
    val densityDpiMultiplier: Float, // local pixel density ratio
    val scales: ResponsiveScaleFactors,
    val button: ResponsiveButtonStyle,
    val container: ResponsiveContainerStyle,
    val secondaryButton: ResponsiveButtonStyle
) {
    val isTabletOrFoldable: Boolean
        get() = formFactor == ScreenFormFactor.FOLDABLE_MEDIUM || formFactor == ScreenFormFactor.EXPANDED_TABLET

    val isCompactMobile: Boolean
        get() = formFactor == ScreenFormFactor.EXTRA_SMALL_MOBILE || formFactor == ScreenFormFactor.COMPACT_MOBILE

    val isExtraSmallMobile: Boolean
        get() = formFactor == ScreenFormFactor.EXTRA_SMALL_MOBILE

    // Touch target compliance minimum
    val minimumTouchTargetSize: Dp = 48.dp
}

/**
 * Computes responsive styling metrics according to width, height, density, and font scaling.
 * Applies specific scaling factors to eliminate layout overflow on extra-small phone displays
 * while scaling gracefully for tablets.
 */
fun calculateResponsiveStyle(
    maxWidth: Dp,
    maxHeight: Dp,
    density: Float,
    fontScale: Float
): ResponsiveStyle {
    val formFactor = when {
        maxWidth < 360.dp -> ScreenFormFactor.EXTRA_SMALL_MOBILE
        maxWidth < 400.dp -> ScreenFormFactor.COMPACT_MOBILE
        maxWidth < 600.dp -> ScreenFormFactor.STANDARD_MOBILE
        maxWidth < 840.dp -> ScreenFormFactor.FOLDABLE_MEDIUM
        else -> ScreenFormFactor.EXPANDED_TABLET
    }

    // Specific scaling factors calibrated per form factor
    val scales = when (formFactor) {
        ScreenFormFactor.EXTRA_SMALL_MOBILE -> ResponsiveScaleFactors(
            textScale = 0.84f,
            touchTargetScale = 1.0f, // Enforce 48dp minimum touch target
            paddingScale = 0.65f,    // Compact padding to prevent horizontal overflow
            iconScale = 0.80f
        )
        ScreenFormFactor.COMPACT_MOBILE -> ResponsiveScaleFactors(
            textScale = 0.92f,
            touchTargetScale = 1.0f,
            paddingScale = 0.80f,
            iconScale = 0.90f
        )
        ScreenFormFactor.STANDARD_MOBILE -> ResponsiveScaleFactors(
            textScale = 1.0f,
            touchTargetScale = 1.0f,
            paddingScale = 1.0f,
            iconScale = 1.0f
        )
        ScreenFormFactor.FOLDABLE_MEDIUM -> ResponsiveScaleFactors(
            textScale = 1.10f,
            touchTargetScale = 1.10f,
            paddingScale = 1.20f,
            iconScale = 1.12f
        )
        ScreenFormFactor.EXPANDED_TABLET -> ResponsiveScaleFactors(
            textScale = 1.22f,
            touchTargetScale = 1.20f,
            paddingScale = 1.45f,
            iconScale = 1.25f
        )
    }

    // High density multiplier adjustments (ensures readability and touch safety)
    val densityFactor = if (density > 3.0f) 1.04f else 1.0f

    val primaryButton = when (formFactor) {
        ScreenFormFactor.EXTRA_SMALL_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp, // Touch target minimum 48.dp
            horizontalPadding = 8.dp,
            verticalPadding = 4.dp,
            iconSize = 15.dp,
            fontSize = (11.5f * densityFactor).sp,
            cornerRadius = 10.dp,
            iconSpacing = 4.dp
        )
        ScreenFormFactor.COMPACT_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp, // Touch target minimum 48.dp
            horizontalPadding = 12.dp,
            verticalPadding = 6.dp,
            iconSize = 17.dp,
            fontSize = (12.5f * densityFactor).sp,
            cornerRadius = 12.dp,
            iconSpacing = 5.dp
        )
        ScreenFormFactor.STANDARD_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp,
            horizontalPadding = 16.dp,
            verticalPadding = 8.dp,
            iconSize = 20.dp,
            fontSize = (14f * densityFactor).sp,
            cornerRadius = 14.dp,
            iconSpacing = 8.dp
        )
        ScreenFormFactor.FOLDABLE_MEDIUM -> ResponsiveButtonStyle(
            minHeight = 52.dp,
            horizontalPadding = 20.dp,
            verticalPadding = 10.dp,
            iconSize = 22.dp,
            fontSize = (15f * densityFactor).sp,
            cornerRadius = 16.dp,
            iconSpacing = 10.dp
        )
        ScreenFormFactor.EXPANDED_TABLET -> ResponsiveButtonStyle(
            minHeight = 56.dp,
            horizontalPadding = 24.dp,
            verticalPadding = 12.dp,
            iconSize = 24.dp,
            fontSize = (16f * densityFactor).sp,
            cornerRadius = 18.dp,
            iconSpacing = 12.dp
        )
    }

    val secondaryButton = when (formFactor) {
        ScreenFormFactor.EXTRA_SMALL_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp, // Touch target minimum 48.dp
            horizontalPadding = 8.dp,
            verticalPadding = 3.dp,
            iconSize = 14.dp,
            fontSize = 11.sp,
            cornerRadius = 8.dp,
            iconSpacing = 3.dp
        )
        ScreenFormFactor.COMPACT_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp, // Touch target minimum 48.dp
            horizontalPadding = 10.dp,
            verticalPadding = 4.dp,
            iconSize = 16.dp,
            fontSize = 12.sp,
            cornerRadius = 10.dp,
            iconSpacing = 4.dp
        )
        ScreenFormFactor.STANDARD_MOBILE -> ResponsiveButtonStyle(
            minHeight = 48.dp,
            horizontalPadding = 12.dp,
            verticalPadding = 6.dp,
            iconSize = 18.dp,
            fontSize = 13.sp,
            cornerRadius = 12.dp,
            iconSpacing = 6.dp
        )
        ScreenFormFactor.FOLDABLE_MEDIUM -> ResponsiveButtonStyle(
            minHeight = 48.dp,
            horizontalPadding = 16.dp,
            verticalPadding = 8.dp,
            iconSize = 20.dp,
            fontSize = 14.sp,
            cornerRadius = 14.dp,
            iconSpacing = 8.dp
        )
        ScreenFormFactor.EXPANDED_TABLET -> ResponsiveButtonStyle(
            minHeight = 50.dp,
            horizontalPadding = 18.dp,
            verticalPadding = 8.dp,
            iconSize = 22.dp,
            fontSize = 15.sp,
            cornerRadius = 16.dp,
            iconSpacing = 8.dp
        )
    }

    val container = when (formFactor) {
        ScreenFormFactor.EXTRA_SMALL_MOBILE -> ResponsiveContainerStyle(
            maxWidth = maxWidth,
            contentPadding = 8.dp, // Compact padding prevents card content from wrapping awkwardly
            cornerRadius = 12.dp,
            elevation = 3.dp,
            titleSize = (13f * densityFactor).sp,
            subtitleSize = (11f * densityFactor).sp,
            bodySize = (10.5f * densityFactor).sp,
            itemSpacing = 4.dp,
            isSideAnchored = false
        )
        ScreenFormFactor.COMPACT_MOBILE -> ResponsiveContainerStyle(
            maxWidth = maxWidth,
            contentPadding = 10.dp,
            cornerRadius = 14.dp,
            elevation = 3.dp,
            titleSize = (14f * densityFactor).sp,
            subtitleSize = (12f * densityFactor).sp,
            bodySize = (11f * densityFactor).sp,
            itemSpacing = 6.dp,
            isSideAnchored = false
        )
        ScreenFormFactor.STANDARD_MOBILE -> ResponsiveContainerStyle(
            maxWidth = maxWidth,
            contentPadding = 14.dp,
            cornerRadius = 18.dp,
            elevation = 4.dp,
            titleSize = 16.sp,
            subtitleSize = 13.sp,
            bodySize = 12.sp,
            itemSpacing = 8.dp,
            isSideAnchored = false
        )
        ScreenFormFactor.FOLDABLE_MEDIUM -> ResponsiveContainerStyle(
            maxWidth = 420.dp, // clean floating pane on foldables
            contentPadding = 16.dp,
            cornerRadius = 20.dp,
            elevation = 6.dp,
            titleSize = 18.sp,
            subtitleSize = 14.sp,
            bodySize = 13.sp,
            itemSpacing = 10.dp,
            isSideAnchored = true
        )
        ScreenFormFactor.EXPANDED_TABLET -> ResponsiveContainerStyle(
            maxWidth = 480.dp, // comfortable desktop/tablet master-detail pane
            contentPadding = 20.dp,
            cornerRadius = 24.dp,
            elevation = 8.dp,
            titleSize = 20.sp,
            subtitleSize = 15.sp,
            bodySize = 14.sp,
            itemSpacing = 12.dp,
            isSideAnchored = true
        )
    }

    return ResponsiveStyle(
        formFactor = formFactor,
        screenWidthDp = maxWidth,
        screenHeightDp = maxHeight,
        densityDpiMultiplier = density,
        scales = scales,
        button = primaryButton,
        container = container,
        secondaryButton = secondaryButton
    )
}

/**
 * CompositionLocal providing current responsive style throughout Compose hierarchy.
 */
val LocalResponsiveStyle = staticCompositionLocalOf {
    calculateResponsiveStyle(
        maxWidth = 390.dp,
        maxHeight = 844.dp,
        density = 2.5f,
        fontScale = 1.0f
    )
}

/**
 * Root or container responsive wrapper that evaluates [BoxWithConstraints]
 * and provides dynamic, pixel-density aware styling tokens to all children.
 */
@Composable
fun ResponsiveBox(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxWithConstraintsScope.(style: ResponsiveStyle) -> Unit
) {
    val density = LocalDensity.current.density
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        val style = remember(maxWidth, maxHeight, density, fontScale) {
            calculateResponsiveStyle(maxWidth, maxHeight, density, fontScale)
        }

        CompositionLocalProvider(LocalResponsiveStyle provides style) {
            content(style)
        }
    }
}

/**
 * Reusable dynamic button responding to screen density and form factor.
 * Guarantees minimum interactive touch target of 48.dp.
 */
@Composable
fun ResponsiveAdaptiveButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ),
    isSecondary: Boolean = false,
    contentDescription: String? = null
) {
    val currentStyle = LocalResponsiveStyle.current
    val buttonStyle = if (isSecondary) currentStyle.secondaryButton else currentStyle.button

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = buttonStyle.shape,
        colors = colors,
        contentPadding = buttonStyle.paddingValues,
        modifier = modifier
            .defaultMinSize(minHeight = buttonStyle.minHeight)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(buttonStyle.iconSize)
                )
                Spacer(modifier = Modifier.width(buttonStyle.iconSpacing))
            }
            Text(
                text = text,
                fontSize = buttonStyle.fontSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable informative container card that scales padding, corner radius,
 * max width and elevation based on device form factor and pixel density,
 * preventing layout overflow.
 */
@Composable
fun ResponsiveInfoContainer(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleTrailing: @Composable (() -> Unit)? = null,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface
    ),
    border: BorderStroke? = null,
    content: @Composable (style: ResponsiveContainerStyle) -> Unit
) {
    val currentStyle = LocalResponsiveStyle.current
    val containerStyle = currentStyle.container

    Card(
        shape = containerStyle.shape,
        colors = colors,
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = containerStyle.elevation),
        modifier = modifier
            .widthIn(max = containerStyle.maxWidth)
    ) {
        Box(
            modifier = Modifier.padding(containerStyle.paddingValues)
        ) {
            Column {
                if (title != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = containerStyle.itemSpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = containerStyle.titleSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        titleTrailing?.invoke()
                    }
                }
                content(containerStyle)
            }
        }
    }
}
