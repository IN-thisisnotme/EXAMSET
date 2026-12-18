package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ColorSchemePreset
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.ExamSetPreferences
import com.example.data.NavigationLayoutPreference
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.ui.coordinators.AppearancePrefsCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemePaletteTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("examset_theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val l1 = a.luminance()
        val l2 = b.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    @Test
    fun freshThemePreferences_defaultsToMinimalForLightAndDark() {
        val prefs = ThemePreferences(context)
        assertEquals(ThemeMode.SYSTEM, prefs.getThemeMode())
        assertEquals(ColorSchemePreset.MINIMAL, prefs.getColorSchemePreset())
        assertEquals(ColorSchemePreset.MINIMAL, ColorSchemePreset.fromString(null))
        assertEquals(ColorSchemePreset.MINIMAL, ColorSchemePreset.fromString("UNKNOWN_PRESET"))
        assertEquals(MinimalLightPalette, LightExamColorPalette)
        assertEquals(MinimalDarkPalette, DarkExamColorPalette)
    }

    @Test
    fun allCuratedThemePresets_resolveValidLightAndDarkPalettes_andPassWcagAaContrast() {
        assertTrue(ColorSchemePreset.entries.size >= 13)
        ColorSchemePreset.entries.forEach { preset ->
            val light = resolveExamColorPalette(preset, darkTheme = false, context = context)
            val dark = resolveExamColorPalette(preset, darkTheme = true, context = context)
            assertFalse("Light palette for $preset must report isDark=false", light.isDark)
            assertTrue("Dark palette for $preset must report isDark=true", dark.isDark)

            val m3Light = resolveMaterialColorScheme(preset, darkTheme = false, context = context)
            val m3Dark = resolveMaterialColorScheme(preset, darkTheme = true, context = context)
            assertEquals(light.background, m3Light.background)
            assertEquals(dark.background, m3Dark.background)

            listOf("light" to light, "dark" to dark).forEach { (modeLabel, p) ->
                assertTrue(
                    "$preset ($modeLabel) inkBold on surface contrast must be >= 4.5",
                    contrastRatio(p.inkBold, p.surface) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) ink on background contrast must be >= 4.5",
                    contrastRatio(p.ink, p.background) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) navyBannerText on navyBanner contrast must be >= 4.5",
                    contrastRatio(p.navyBannerText, p.navyBanner) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) badgeSuccess contrast must be >= 4.5",
                    contrastRatio(p.badgeSuccessText, p.badgeSuccessBg) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) badgeWarning contrast must be >= 4.5",
                    contrastRatio(p.badgeWarningText, p.badgeWarningBg) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) badgeDanger contrast must be >= 4.5",
                    contrastRatio(p.badgeDangerText, p.badgeDangerBg) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) primaryButtonText on primaryButtonBg contrast must be >= 4.5",
                    contrastRatio(p.primaryButtonText, p.primaryButtonBg) >= 4.5f
                )
                assertTrue(
                    "$preset ($modeLabel) contrastOn(teal) contrast must be >= 4.5",
                    contrastRatio(contrastOn(p.teal), p.teal) >= 4.5f
                )
            }
        }
    }

    @Test
    fun themePreferences_perProfileOverrides_persistIsolateAndResetCleanly() {
        val prefs = ThemePreferences(context)
        assertTrue(prefs.getCustomizedProfiles().isEmpty())
        AppearanceProfile.entries.forEach { profile ->
            assertFalse(prefs.isProfileCustomized(profile))
            assertEquals(AppearanceSettings.defaultsFor(profile), prefs.getSavedSettingsForProfile(profile))
        }

        // Customize PROFESSIONAL and ADVANCED independently
        val profCustom = AppearanceSettings.defaultsFor(AppearanceProfile.PROFESSIONAL).copy(
            fontChoice = AppFontChoice.SERIF,
            density = ContentDensity.COMPACT,
            navigationLayout = NavigationLayoutPreference.NAVIGATION_RAIL,
            distractionFreeReading = true
        )
        val advCustom = AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED).copy(
            fontChoice = AppFontChoice.MONO,
            cardStyle = CardSurfaceStyle.TONAL,
            cornerRadius = CornerRadiusPreset.ROUNDED,
            animationIntensity = AnimationIntensity.STANDARD
        )

        prefs.setAppearanceSettings(profCustom)
        prefs.setAppearanceSettings(advCustom)

        assertEquals(advCustom, prefs.getAppearanceSettings())
        assertEquals(setOf(AppearanceProfile.PROFESSIONAL, AppearanceProfile.ADVANCED), prefs.getCustomizedProfiles())
        assertTrue(prefs.isProfileCustomized(AppearanceProfile.PROFESSIONAL))
        assertTrue(prefs.isProfileCustomized(AppearanceProfile.ADVANCED))
        assertFalse(prefs.isProfileCustomized(AppearanceProfile.MINIMAL))
        assertEquals(profCustom, prefs.getSavedSettingsForProfile(AppearanceProfile.PROFESSIONAL))
        assertEquals(advCustom, prefs.getSavedSettingsForProfile(AppearanceProfile.ADVANCED))

        // Reverting active profile back to exact defaults clears its customized flag without touching other profiles
        prefs.setAppearanceSettings(AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED))
        assertFalse(prefs.isProfileCustomized(AppearanceProfile.ADVANCED))
        assertEquals(setOf(AppearanceProfile.PROFESSIONAL), prefs.getCustomizedProfiles())

        // Resetting PROFESSIONAL removes only PROFESSIONAL override
        prefs.setAppearanceSettings(advCustom)
        val resetProf = prefs.resetProfileToDefaults(AppearanceProfile.PROFESSIONAL)
        assertEquals(AppearanceSettings.defaultsFor(AppearanceProfile.PROFESSIONAL), resetProf)
        assertFalse(prefs.isProfileCustomized(AppearanceProfile.PROFESSIONAL))
        assertEquals(advCustom, prefs.getAppearanceSettings())
        assertEquals(setOf(AppearanceProfile.ADVANCED), prefs.getCustomizedProfiles())
    }

    @Test
    fun themePreferences_malformedProfileOverride_fallsBackSafelyToDefaults() {
        val rawPrefs = context.getSharedPreferences("examset_theme_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit()
            .putString("key_profile_override_COMFORTABLE", "BAD|CORRUPT")
            .putString("key_profile_override_MINIMAL", "UNKNOWN|BAD|BAD|BAD|BAD|BAD|notABool")
            .commit()

        val prefs = ThemePreferences(context)
        assertEquals(
            AppearanceSettings.defaultsFor(AppearanceProfile.COMFORTABLE),
            prefs.getSavedSettingsForProfile(AppearanceProfile.COMFORTABLE)
        )
        assertFalse(prefs.isProfileCustomized(AppearanceProfile.COMFORTABLE))
        assertFalse(prefs.isProfileCustomized(AppearanceProfile.MINIMAL))
    }

    @Test
    fun appearancePrefsCoordinator_switchesProfilesWithoutLosingOverrides_andReloadsAfterRestore() {
        val themePrefs = ThemePreferences(context)
        val appPrefs = ExamSetPreferences(context)
        val coordinator = AppearancePrefsCoordinator(themePrefs, appPrefs)

        coordinator.selectAppearanceProfile(AppearanceProfile.PROFESSIONAL)
        coordinator.setAppFontChoice(AppFontChoice.SERIF)
        coordinator.setDistractionFreeReading(true)
        assertTrue(AppearanceProfile.PROFESSIONAL in coordinator.customizedProfiles.value)

        // Switching to MINIMAL retains PROFESSIONAL override and loads MINIMAL defaults
        coordinator.selectAppearanceProfile(AppearanceProfile.MINIMAL)
        assertEquals(AppearanceProfile.MINIMAL, coordinator.appearanceSettings.value.profile)
        assertEquals(AppFontChoice.INTER, coordinator.appearanceSettings.value.fontChoice)
        assertTrue(AppearanceProfile.PROFESSIONAL in coordinator.customizedProfiles.value)

        // Switching back to PROFESSIONAL restores SERIF + distractionFreeReading
        coordinator.selectAppearanceProfile(AppearanceProfile.PROFESSIONAL)
        assertEquals(AppFontChoice.SERIF, coordinator.appearanceSettings.value.fontChoice)
        assertTrue(coordinator.appearanceSettings.value.distractionFreeReading)

        // Simulate external vault restore directly writing to ThemePreferences, then reload coordinator
        val restoredAdvanced = AppearanceSettings.defaultsFor(AppearanceProfile.ADVANCED).copy(
            fontChoice = AppFontChoice.MONO
        )
        themePrefs.resetProfileToDefaults(AppearanceProfile.PROFESSIONAL)
        themePrefs.setThemeMode(ThemeMode.DARK)
        themePrefs.setColorSchemePreset(ColorSchemePreset.SOLARIZED_INK)
        themePrefs.setAppearanceSettings(restoredAdvanced)

        coordinator.reloadAfterVaultRestore(setOf("study_planner_tip"))
        assertEquals(ThemeMode.DARK, coordinator.themeMode.value)
        assertEquals(ColorSchemePreset.SOLARIZED_INK, coordinator.colorSchemePreset.value)
        assertEquals(restoredAdvanced, coordinator.appearanceSettings.value)
        assertEquals(setOf(AppearanceProfile.ADVANCED), coordinator.customizedProfiles.value)
    }
}
