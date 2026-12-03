package com.example.ui.theme

import androidx.compose.ui.unit.dp
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.DashboardPreferences
import com.example.data.NavigationLayoutPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceStateUnitTest {

    @Test
    fun profileDefaults_areDistinctAndNotCustomized() {
        val profiles = AppearanceProfile.entries
        val defaults = profiles.map { AppearanceSettings.defaultsFor(it) }

        defaults.forEach { settings ->
            assertFalse(
                "Default settings for ${settings.profile} must not be marked customized",
                settings.isCustomized
            )
        }

        // Verify all 4 profiles remain distinct presets
        assertEquals(4, defaults.toSet().size)
        assertEquals(ContentDensity.COMPACT, AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED).density)
        assertEquals(AnimationIntensity.REDUCED, AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED).animationIntensity)
        assertEquals(ContentDensity.COMFORTABLE, AppearanceSettings.defaultsFor(AppearanceProfile.COMFORTABLE).density)
        assertTrue(AppearanceSettings.defaultsFor(AppearanceProfile.COMFORTABLE).distractionFreeReading)
        assertEquals(CardSurfaceStyle.ELEVATED, AppearanceSettings.defaultsFor(AppearanceProfile.PROFESSIONAL).cardStyle)
        assertEquals(CardSurfaceStyle.OUTLINED, AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).cardStyle)
    }

    @Test
    fun appearanceSettings_isCustomized_detectsSingleFieldChanges() {
        val base = AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL)
        assertFalse(base.isCustomized)

        assertTrue(base.copy(fontChoice = AppFontChoice.SERIF).isCustomized)
        assertTrue(base.copy(density = ContentDensity.COMPACT).isCustomized)
        assertTrue(base.copy(cardStyle = CardSurfaceStyle.TONAL).isCustomized)
        assertTrue(base.copy(cornerRadius = CornerRadiusPreset.ROUNDED).isCustomized)
        assertTrue(base.copy(navigationLayout = NavigationLayoutPreference.NAVIGATION_RAIL).isCustomized)
        assertTrue(base.copy(animationIntensity = AnimationIntensity.REDUCED).isCustomized)
        assertTrue(base.copy(distractionFreeReading = true).isCustomized)

        // Reverting back to profile defaults clears customized state
        val reverted = base.copy(fontChoice = AppFontChoice.SERIF).copy(fontChoice = base.fontChoice)
        assertFalse(reverted.isCustomized)
    }

    @Test
    fun resolveExamDesignTokens_appliesMonotonicSpacingRadiiMotionAndTouchTarget() {
        val compact = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(density = ContentDensity.COMPACT)
        )
        val balanced = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(density = ContentDensity.BALANCED)
        )
        val comfortable = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(density = ContentDensity.COMFORTABLE)
        )

        assertTrue(compact.spacingMd < balanced.spacingMd)
        assertTrue(balanced.spacingMd < comfortable.spacingMd)
        assertTrue(compact.cardPaddingVertical < balanced.cardPaddingVertical)
        assertTrue(balanced.cardPaddingVertical < comfortable.cardPaddingVertical)

        val sharp = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(cornerRadius = CornerRadiusPreset.SHARP)
        )
        val rounded = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(cornerRadius = CornerRadiusPreset.ROUNDED)
        )
        assertTrue(sharp.cardRadius < balanced.cardRadius)
        assertTrue(balanced.cardRadius < rounded.cardRadius)

        val reducedMotion = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED)
        )
        val standardMotion = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.COMFORTABLE)
        )
        assertEquals(0, reducedMotion.motionDurationMs(300))
        assertTrue(balanced.motionDurationMs(300) in 80 until 300)
        assertEquals(300, standardMotion.motionDurationMs(300))

        // Accessibility minimum touch target must stay >= 48dp across every density
        listOf(compact, balanced, comfortable).forEach { tokens ->
            assertTrue(tokens.minTouchTarget >= 48.dp)
        }
    }

    @Test
    fun resolveExamDesignTokens_cardStyleBorderAndElevationMatchSpec() {
        val outlined = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(cardStyle = CardSurfaceStyle.OUTLINED)
        )
        val elevated = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(cardStyle = CardSurfaceStyle.ELEVATED)
        )
        val tonal = resolveExamDesignTokens(
            AppearanceSettings.defaultsFor(AppearanceProfile.MINIMAL).copy(cardStyle = CardSurfaceStyle.TONAL)
        )

        assertTrue(outlined.cardBorderWidth > 0.dp)
        assertEquals(0.dp, outlined.cardElevation)
        assertTrue(elevated.cardElevation > 0.dp)
        assertEquals(0.dp, tonal.cardBorderWidth)
        assertEquals(0.dp, tonal.cardElevation)
        assertNotEquals(outlined, tonal)
    }

    @Test
    fun dashboardPreferences_roundTripAndInvalidFallback() {
        val defaults = DashboardPreferences()
        assertEquals(5, defaults.visibleCount)
        assertEquals(defaults, DashboardPreferences.deserialize(null))
        assertEquals(defaults, DashboardPreferences.deserialize(""))
        assertEquals(defaults, DashboardPreferences.deserialize("malformed-payload"))

        val customized = DashboardPreferences(
            showContinueWorking = true,
            showStudyOverview = false,
            showQuickActions = true,
            showRecentSets = false,
            showRecentActivity = true
        )
        assertEquals(3, customized.visibleCount)

        val serialized = DashboardPreferences.serialize(customized)
        val restored = DashboardPreferences.deserialize(serialized)
        assertEquals(customized, restored)
    }

    @Test
    fun appearanceEnums_fallBackSafelyOnUnknownValues() {
        assertEquals(AppearanceProfile.MINIMAL, AppearanceProfile.fromString("unknown"))
        assertEquals(AppFontChoice.INTER, AppFontChoice.fromString(null))
        assertEquals(ContentDensity.BALANCED, ContentDensity.fromString("bad"))
        assertEquals(CardSurfaceStyle.OUTLINED, CardSurfaceStyle.fromString(""))
        assertEquals(CornerRadiusPreset.BALANCED, CornerRadiusPreset.fromString("missing"))
        assertEquals(NavigationLayoutPreference.AUTO, NavigationLayoutPreference.fromString("x"))
        assertEquals(AnimationIntensity.STANDARD, AnimationIntensity.fromString("y"))
    }
}
