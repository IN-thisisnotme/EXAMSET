package com.example.ui.theme

import androidx.compose.ui.unit.dp
import com.example.data.AppFontChoice
import com.example.data.NavigationLayoutPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveUiMetricsTest {

    @Test
    fun windowTiers_classifyMiniCompactMediumAndExpandedCorrectly() {
        val mini = resolveAdaptiveUiMetrics(320f, 640f, 2.0f, 1.0f, AppFontChoice.INTER)
        val compact = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.0f, AppFontChoice.INTER)
        val medium = resolveAdaptiveUiMetrics(680f, 900f, 2.5f, 1.0f, AppFontChoice.INTER)
        val expanded = resolveAdaptiveUiMetrics(1024f, 768f, 2.0f, 1.0f, AppFontChoice.INTER)

        assertEquals(WindowSizeTier.MINI_NARROW, mini.windowTier)
        assertTrue(mini.isMiniWindow)
        assertTrue(mini.shouldStackPairedControls)
        assertTrue(mini.drawerMaxWidthDp < 300.dp)

        assertEquals(WindowSizeTier.COMPACT, compact.windowTier)
        assertFalse(compact.isMiniWindow)

        assertEquals(WindowSizeTier.MEDIUM, medium.windowTier)
        assertTrue(medium.shouldUseRail(NavigationLayoutPreference.AUTO))

        assertEquals(WindowSizeTier.EXPANDED, expanded.windowTier)
        assertTrue(expanded.shouldUseRail(NavigationLayoutPreference.AUTO))
    }

    @Test
    fun fontStyleWidthFactorAndFontScale_compoundIntoEffectiveTextScale() {
        val standardInter = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.0f, AppFontChoice.INTER)
        val monoNormal = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.0f, AppFontChoice.MONO)
        val monoLarge = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.35f, AppFontChoice.MONO)
        val interExtreme = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.6f, AppFontChoice.INTER)

        assertEquals(1.0f, standardInter.fontWidthFactor, 0.001f)
        assertFalse(standardInter.shouldStackPairedControls)

        assertTrue(monoNormal.fontWidthFactor > standardInter.fontWidthFactor)
        assertTrue(monoNormal.effectiveTextScale > 1.15f)
        assertTrue(monoNormal.shouldStackPairedControls)

        assertTrue(monoLarge.isHighTextScale)
        assertTrue(monoLarge.headlineScaleFactor < 1.0f)

        assertTrue(interExtreme.isHighTextScale)
        assertEquals(0.88f, interExtreme.headlineScaleFactor, 0.001f)
    }

    @Test
    fun splitScreenAndShortHeight_suppressAutoRailAndClampDrawerAndDialogs() {
        val shortTabletSplit = resolveAdaptiveUiMetrics(640f, 420f, 2.0f, 1.0f, AppFontChoice.INTER)
        assertTrue(shortTabletSplit.isShortHeight)
        assertFalse(shortTabletSplit.shouldUseRail(NavigationLayoutPreference.AUTO))
        assertTrue(shortTabletSplit.shouldUseRail(NavigationLayoutPreference.NAVIGATION_RAIL))

        val narrowSplit = resolveAdaptiveUiMetrics(280f, 520f, 3.5f, 1.2f, AppFontChoice.PLUS_JAKARTA)
        assertTrue(narrowSplit.drawerMaxWidthDp >= 240.dp)
        assertTrue(narrowSplit.drawerMaxWidthDp <= 332.dp)
        assertTrue(narrowSplit.dialogMaxWidthDp >= 250.dp)
        assertFalse(narrowSplit.shouldUseRail(NavigationLayoutPreference.NAVIGATION_RAIL))
    }

    @Test
    fun resolveTypography_scalesDisplaySizesSmoothlyUnderHighScale() {
        val normal = resolveTypography(AppFontChoice.PLUS_JAKARTA, headlineScaleFactor = 1.0f)
        val tight = resolveTypography(AppFontChoice.PLUS_JAKARTA, headlineScaleFactor = 0.88f)

        assertTrue(tight.headlineLarge.fontSize < normal.headlineLarge.fontSize)
        assertTrue(tight.headlineMedium.fontSize < normal.headlineMedium.fontSize)
        assertTrue(tight.titleLarge.fontSize < normal.titleLarge.fontSize)
        assertEquals(normal.bodyMedium.fontSize, tight.bodyMedium.fontSize)
    }

    @Test
    fun dialogMaxWidthDp_clampsGracefullyAcrossExtremeMiniSplitAndTabletWidths() {
        val extremeMini = resolveAdaptiveUiMetrics(240f, 520f, 3.0f, 1.0f, AppFontChoice.INTER)
        val phoneCompact = resolveAdaptiveUiMetrics(390f, 844f, 3.0f, 1.0f, AppFontChoice.INTER)
        val splitMedium = resolveAdaptiveUiMetrics(540f, 640f, 2.5f, 1.0f, AppFontChoice.INTER)
        val largeTablet = resolveAdaptiveUiMetrics(1280f, 800f, 2.0f, 1.0f, AppFontChoice.INTER)

        assertEquals(272.dp, extremeMini.dialogMaxWidthDp)
        assertEquals(10.dp, extremeMini.contentHorizontalPaddingDp)

        assertEquals(366.dp, phoneCompact.dialogMaxWidthDp)
        assertEquals(14.dp, phoneCompact.contentHorizontalPaddingDp)

        assertEquals(516.dp, splitMedium.dialogMaxWidthDp)
        assertEquals(14.dp, splitMedium.contentHorizontalPaddingDp)

        assertEquals(620.dp, largeTablet.dialogMaxWidthDp)
        assertEquals(20.dp, largeTablet.contentHorizontalPaddingDp)
    }

    @Test
    fun shouldStackPairedControls_triggersForNarrowWidthHighFontScaleAndWideFontMetrics() {
        val normalCompact = resolveAdaptiveUiMetrics(405f, 840f, 2.75f, 1.0f, AppFontChoice.INTER)
        val narrowMidFontScale = resolveAdaptiveUiMetrics(405f, 840f, 2.75f, 1.15f, AppFontChoice.INTER)
        val mediumWideHighScale = resolveAdaptiveUiMetrics(700f, 900f, 2.0f, 1.25f, AppFontChoice.INTER)
        val compactPlusJakarta = resolveAdaptiveUiMetrics(400f, 800f, 3.0f, 1.08f, AppFontChoice.PLUS_JAKARTA)

        assertFalse(normalCompact.shouldStackPairedControls)
        assertTrue(narrowMidFontScale.shouldStackPairedControls)
        assertTrue(mediumWideHighScale.shouldStackPairedControls)
        assertTrue(compactPlusJakarta.shouldStackPairedControls)
    }
}
