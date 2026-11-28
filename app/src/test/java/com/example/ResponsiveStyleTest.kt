package com.example

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ScreenFormFactor
import com.example.ui.theme.calculateResponsiveStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveStyleTest {

    @Test
    fun `extra-small mobile viewport calculates specific scaling factors and minimum touch targets`() {
        val style = calculateResponsiveStyle(
            maxWidth = 320.dp,
            maxHeight = 640.dp,
            density = 3.0f,
            fontScale = 1.0f
        )

        assertEquals(ScreenFormFactor.EXTRA_SMALL_MOBILE, style.formFactor)
        assertTrue(style.isExtraSmallMobile)
        assertTrue(style.isCompactMobile)
        assertFalse(style.isTabletOrFoldable)

        // Scaling factors verification
        assertEquals(0.84f, style.scales.textScale, 0.001f)
        assertEquals(1.0f, style.scales.touchTargetScale, 0.001f)
        assertEquals(0.65f, style.scales.paddingScale, 0.001f)
        assertEquals(0.80f, style.scales.iconScale, 0.001f)

        // Strict touch target minimum compliance (>= 48.dp)
        assertTrue("Primary button min height must be >= 48dp", style.button.minHeight >= 48.dp)
        assertTrue("Secondary button min height must be >= 48dp", style.secondaryButton.minHeight >= 48.dp)
        assertEquals(48.dp, style.minimumTouchTargetSize)

        // Compact padding to prevent horizontal layout overflow
        assertEquals(8.dp, style.button.horizontalPadding)
        assertEquals(4.dp, style.button.iconSpacing)
        assertEquals(8.dp, style.container.contentPadding)
        assertFalse(style.container.isSideAnchored)
        assertEquals(320.dp, style.container.maxWidth)
    }

    @Test
    fun `compact mobile viewport calculates correct form factor and button sizes`() {
        val style = calculateResponsiveStyle(
            maxWidth = 375.dp,
            maxHeight = 667.dp,
            density = 3.0f,
            fontScale = 1.0f
        )

        assertEquals(ScreenFormFactor.COMPACT_MOBILE, style.formFactor)
        assertFalse(style.isExtraSmallMobile)
        assertTrue(style.isCompactMobile)
        assertFalse(style.isTabletOrFoldable)

        // Scaling factors
        assertEquals(0.92f, style.scales.textScale, 0.001f)
        assertEquals(1.0f, style.scales.touchTargetScale, 0.001f)
        assertEquals(0.80f, style.scales.paddingScale, 0.001f)

        // Touch target minimum compliance
        assertTrue(style.button.minHeight >= 48.dp)
        assertEquals(12.dp, style.button.cornerRadius)

        // Container should not be side-anchored on compact mobile
        assertFalse(style.container.isSideAnchored)
        assertEquals(375.dp, style.container.maxWidth)
    }

    @Test
    fun `standard smartphone viewport calculates standard sizes`() {
        val style = calculateResponsiveStyle(
            maxWidth = 412.dp,
            maxHeight = 915.dp,
            density = 2.625f,
            fontScale = 1.0f
        )

        assertEquals(ScreenFormFactor.STANDARD_MOBILE, style.formFactor)
        assertFalse(style.isCompactMobile)
        assertFalse(style.isTabletOrFoldable)

        assertEquals(1.0f, style.scales.textScale, 0.001f)
        assertEquals(1.0f, style.scales.touchTargetScale, 0.001f)
        assertEquals(48.dp, style.button.minHeight)
        assertEquals(14.dp, style.button.cornerRadius)
        assertFalse(style.container.isSideAnchored)
        assertEquals(412.dp, style.container.maxWidth)
    }

    @Test
    fun `foldable viewport calculates medium side-anchored layout`() {
        val style = calculateResponsiveStyle(
            maxWidth = 720.dp,
            maxHeight = 840.dp,
            density = 2.0f,
            fontScale = 1.0f
        )

        assertEquals(ScreenFormFactor.FOLDABLE_MEDIUM, style.formFactor)
        assertFalse(style.isCompactMobile)
        assertTrue(style.isTabletOrFoldable)

        // On foldables, cards should float side-anchored with max width 420.dp
        assertTrue(style.container.isSideAnchored)
        assertEquals(420.dp, style.container.maxWidth)
        assertEquals(52.dp, style.button.minHeight)
        assertEquals(16.dp, style.button.cornerRadius)
    }

    @Test
    fun `expanded tablet viewport scales gracefully and maintains touch accessibility`() {
        val extraSmallStyle = calculateResponsiveStyle(
            maxWidth = 320.dp,
            maxHeight = 568.dp,
            density = 2.0f,
            fontScale = 1.0f
        )

        val tabletStyle = calculateResponsiveStyle(
            maxWidth = 1024.dp,
            maxHeight = 768.dp,
            density = 2.0f,
            fontScale = 1.0f
        )

        assertEquals(ScreenFormFactor.EXPANDED_TABLET, tabletStyle.formFactor)
        assertFalse(tabletStyle.isCompactMobile)
        assertTrue(tabletStyle.isTabletOrFoldable)

        // Specific scaling factor comparison
        assertTrue(tabletStyle.scales.textScale > extraSmallStyle.scales.textScale)
        assertTrue(tabletStyle.scales.touchTargetScale >= extraSmallStyle.scales.touchTargetScale)
        assertTrue(tabletStyle.scales.paddingScale > extraSmallStyle.scales.paddingScale)
        assertTrue(tabletStyle.container.contentPadding > extraSmallStyle.container.contentPadding)

        // Both extra small and tablet adhere to accessible touch targets
        assertTrue(extraSmallStyle.button.minHeight >= 48.dp)
        assertTrue(tabletStyle.button.minHeight >= 48.dp)

        assertTrue(tabletStyle.container.isSideAnchored)
        assertEquals(480.dp, tabletStyle.container.maxWidth)
        assertEquals(56.dp, tabletStyle.button.minHeight)
        assertEquals(18.dp, tabletStyle.button.cornerRadius)
    }

    @Test
    fun `density factor dynamically boosts text readability on ultra-dense screens`() {
        val standardDensityStyle = calculateResponsiveStyle(
            maxWidth = 400.dp,
            maxHeight = 800.dp,
            density = 2.0f,
            fontScale = 1.0f
        )

        val ultraDensityStyle = calculateResponsiveStyle(
            maxWidth = 400.dp,
            maxHeight = 800.dp,
            density = 3.5f,
            fontScale = 1.0f
        )

        assertTrue(ultraDensityStyle.button.fontSize.value >= standardDensityStyle.button.fontSize.value)
    }
}
