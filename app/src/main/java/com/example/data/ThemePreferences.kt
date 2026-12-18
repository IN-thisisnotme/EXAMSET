package com.example.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromString(value: String?): ThemeMode {
            return when (value?.uppercase()) {
                "LIGHT" -> LIGHT
                "DARK" -> DARK
                else -> SYSTEM
            }
        }
    }
}

enum class ThemeCategory(val label: String) {
    ALL("All Themes"),
    MINIMAL("Minimal"),
    READING("Eye Protection"),
    ACCENT("Calm Focus")
}

enum class ColorSchemePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ThemeCategory = ThemeCategory.ACCENT,
    val styleTag: String = ""
) {
    MINIMAL(
        id = "MINIMAL",
        title = "Minimal",
        subtitle = "Clean monochrome slate & matte graphite with calm steel accents",
        category = ThemeCategory.MINIMAL,
        styleTag = "Default"
    ),
    EYE_COMFORT(
        id = "EYE_COMFORT",
        title = "Eye Shield",
        subtitle = "Blue-light reduced warm cream & soft olive-sepia for long sessions",
        category = ThemeCategory.READING,
        styleTag = "Eye Care"
    ),
    WARM_PAPER(
        id = "WARM_PAPER",
        title = "Warm Paper",
        subtitle = "Gentle sepia parchment & muted ochre for low-glare reading",
        category = ThemeCategory.READING,
        styleTag = "Parchment"
    ),
    SOLARIZED_INK(
        id = "SOLARIZED_INK",
        title = "Solarized Ink",
        subtitle = "Precision cream & muted cyan-slate engineered for eye comfort",
        category = ThemeCategory.READING,
        styleTag = "Eye Care"
    ),
    STONE_LINEN(
        id = "STONE_LINEN",
        title = "Stone Linen",
        subtitle = "Soft architectural greige & muted espresso neutral tones",
        category = ThemeCategory.MINIMAL,
        styleTag = "Soft Matte"
    ),
    FOREST_SAGE(
        id = "FOREST_SAGE",
        title = "Forest Sage",
        subtitle = "Soothing botanical eucalyptus & soft moss green",
        category = ThemeCategory.READING,
        styleTag = "Botanical"
    ),
    OCEAN_DUSK(
        id = "OCEAN_DUSK",
        title = "Ocean Dusk",
        subtitle = "Calm coastal mist & muted deep marine slate",
        category = ThemeCategory.ACCENT,
        styleTag = "Coastal"
    ),
    NORDIC_SLATE(
        id = "NORDIC_SLATE",
        title = "Nordic Slate",
        subtitle = "Balanced cool slate & classic ocean cyan contrast",
        category = ThemeCategory.ACCENT,
        styleTag = "Classic"
    ),
    ROYAL_INDIGO(
        id = "ROYAL_INDIGO",
        title = "Royal Indigo",
        subtitle = "Academic deep navy & restrained slate-indigo accents",
        category = ThemeCategory.ACCENT,
        styleTag = "Academic"
    ),
    TERRACOTTA_CLAY(
        id = "TERRACOTTA_CLAY",
        title = "Terracotta Clay",
        subtitle = "Warm limestone canvas with muted burnt sienna tones",
        category = ThemeCategory.READING,
        styleTag = "Warm Earth"
    ),
    ROSEWOOD_QUILL(
        id = "ROSEWOOD_QUILL",
        title = "Rosewood Quill",
        subtitle = "Soft ivory paired with calm muted burgundy & plum ink",
        category = ThemeCategory.ACCENT,
        styleTag = "Editorial"
    ),
    MIDNIGHT_AMBER(
        id = "MIDNIGHT_AMBER",
        title = "Midnight Gold",
        subtitle = "Low-glare warm slate with restrained antique brass contrast",
        category = ThemeCategory.ACCENT,
        styleTag = "Studio"
    ),
    OLED_OBSIDIAN(
        id = "OLED_OBSIDIAN",
        title = "OLED Obsidian",
        subtitle = "Pure pitch-black background with softened titanium surfaces",
        category = ThemeCategory.MINIMAL,
        styleTag = "AMOLED"
    ),
    MATERIAL_YOU(
        id = "MATERIAL_YOU",
        title = "Dynamic System",
        subtitle = "Follows device wallpaper dynamic palette (Android 12+)",
        category = ThemeCategory.ACCENT,
        styleTag = "Adaptive"
    );

    companion object {
        fun fromString(value: String?): ColorSchemePreset {
            if (value.isNullOrBlank()) return MINIMAL
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.id.equals(value, ignoreCase = true)
            } ?: MINIMAL
        }
    }
}

enum class AppearanceProfile(
    val title: String,
    val subtitle: String
) {
    MINIMAL(
        title = "Minimal",
        subtitle = "Clean hairline surfaces, calm Inter typography, zero clutter"
    ),
    PROFESSIONAL(
        title = "Professional",
        subtitle = "Structured hierarchy, subtle elevation, balanced clarity"
    ),
    ADVANCED(
        title = "Advanced",
        subtitle = "High information density, compact spacing & side rail priority"
    ),
    COMFORTABLE(
        title = "Comfortable",
        subtitle = "Generous cushions, softer corners & relaxed reading rhythm"
    );

    companion object {
        fun fromString(value: String?): AppearanceProfile =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MINIMAL
    }
}

enum class AppFontChoice(
    val title: String,
    val subtitle: String
) {
    INTER("Inter (Default)", "Crisp modern sans-serif engineered for screens"),
    PLUS_JAKARTA("Plus Jakarta", "Warm geometric headings paired with Inter body"),
    SERIF("Editorial Serif", "Book-like serif rhythm for long-form reading"),
    MONO("JetBrains Mono", "Technical tabular cadence for code & formulas"),
    SYSTEM("System Default", "Device native sans-serif typeface");

    companion object {
        fun fromString(value: String?): AppFontChoice =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: INTER
    }
}

enum class ContentDensity(val title: String) {
    COMPACT("Compact"),
    BALANCED("Balanced"),
    COMFORTABLE("Comfortable");

    companion object {
        fun fromString(value: String?): ContentDensity =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BALANCED
    }
}

enum class CardSurfaceStyle(val title: String) {
    OUTLINED("Crisp Hairline"),
    ELEVATED("Subtle Shadow"),
    TONAL("Soft Tonal");

    companion object {
        fun fromString(value: String?): CardSurfaceStyle =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OUTLINED
    }
}

enum class CornerRadiusPreset(val title: String) {
    SHARP("Crisp (8dp)"),
    BALANCED("Balanced (12dp)"),
    ROUNDED("Soft (16dp)");

    companion object {
        fun fromString(value: String?): CornerRadiusPreset =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BALANCED
    }
}

enum class NavigationLayoutPreference(val title: String, val subtitle: String) {
    AUTO("Adaptive", "Bottom bar on phones, Rail on landscape & tablets"),
    BOTTOM_BAR("Bottom Bar", "Always prefer bottom navigation bar"),
    NAVIGATION_RAIL("Side Rail", "Always prefer compact side navigation rail");

    companion object {
        fun fromString(value: String?): NavigationLayoutPreference =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

enum class AnimationIntensity(val title: String) {
    STANDARD("Smooth"),
    SUBTLE("Subtle"),
    REDUCED("Reduced Motion");

    companion object {
        fun fromString(value: String?): AnimationIntensity =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: STANDARD
    }
}

data class AppearanceSettings(
    val profile: AppearanceProfile = AppearanceProfile.MINIMAL,
    val fontChoice: AppFontChoice = AppFontChoice.INTER,
    val density: ContentDensity = ContentDensity.BALANCED,
    val cardStyle: CardSurfaceStyle = CardSurfaceStyle.OUTLINED,
    val cornerRadius: CornerRadiusPreset = CornerRadiusPreset.BALANCED,
    val navigationLayout: NavigationLayoutPreference = NavigationLayoutPreference.AUTO,
    val animationIntensity: AnimationIntensity = AnimationIntensity.STANDARD,
    val distractionFreeReading: Boolean = false
) {
    companion object {
        fun defaultsFor(profile: AppearanceProfile): AppearanceSettings = when (profile) {
            AppearanceProfile.MINIMAL -> AppearanceSettings(
                profile = AppearanceProfile.MINIMAL,
                fontChoice = AppFontChoice.INTER,
                density = ContentDensity.BALANCED,
                cardStyle = CardSurfaceStyle.OUTLINED,
                cornerRadius = CornerRadiusPreset.BALANCED,
                navigationLayout = NavigationLayoutPreference.AUTO,
                animationIntensity = AnimationIntensity.SUBTLE,
                distractionFreeReading = false
            )
            AppearanceProfile.PROFESSIONAL -> AppearanceSettings(
                profile = AppearanceProfile.PROFESSIONAL,
                fontChoice = AppFontChoice.PLUS_JAKARTA,
                density = ContentDensity.BALANCED,
                cardStyle = CardSurfaceStyle.ELEVATED,
                cornerRadius = CornerRadiusPreset.SHARP,
                navigationLayout = NavigationLayoutPreference.AUTO,
                animationIntensity = AnimationIntensity.STANDARD,
                distractionFreeReading = false
            )
            AppearanceProfile.ADVANCED -> AppearanceSettings(
                profile = AppearanceProfile.ADVANCED,
                fontChoice = AppFontChoice.INTER,
                density = ContentDensity.COMPACT,
                cardStyle = CardSurfaceStyle.OUTLINED,
                cornerRadius = CornerRadiusPreset.SHARP,
                navigationLayout = NavigationLayoutPreference.AUTO,
                animationIntensity = AnimationIntensity.REDUCED,
                distractionFreeReading = false
            )
            AppearanceProfile.COMFORTABLE -> AppearanceSettings(
                profile = AppearanceProfile.COMFORTABLE,
                fontChoice = AppFontChoice.INTER,
                density = ContentDensity.COMFORTABLE,
                cardStyle = CardSurfaceStyle.TONAL,
                cornerRadius = CornerRadiusPreset.ROUNDED,
                navigationLayout = NavigationLayoutPreference.AUTO,
                animationIntensity = AnimationIntensity.STANDARD,
                distractionFreeReading = true
            )
        }
    }

    val isCustomized: Boolean
        get() = this != defaultsFor(profile)
}

class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("examset_theme_prefs", Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.fromString(saved)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getColorSchemePreset(): ColorSchemePreset {
        val saved = prefs.getString(KEY_COLOR_SCHEME_PRESET, ColorSchemePreset.MINIMAL.name)
        return ColorSchemePreset.fromString(saved)
    }

    fun setColorSchemePreset(preset: ColorSchemePreset) {
        prefs.edit().putString(KEY_COLOR_SCHEME_PRESET, preset.name).apply()
    }

    fun getSavedSettingsForProfile(profile: AppearanceProfile): AppearanceSettings {
        val base = AppearanceSettings.defaultsFor(profile)
        val packed = prefs.getString(profileOverrideKey(profile), null)?.trim().orEmpty()
        if (packed.isEmpty()) return base
        val parts = packed.split("|")
        if (parts.size < 7) return base
        return AppearanceSettings(
            profile = profile,
            fontChoice = AppFontChoice.entries.firstOrNull { it.name.equals(parts[0], ignoreCase = true) } ?: base.fontChoice,
            density = ContentDensity.entries.firstOrNull { it.name.equals(parts[1], ignoreCase = true) } ?: base.density,
            cardStyle = CardSurfaceStyle.entries.firstOrNull { it.name.equals(parts[2], ignoreCase = true) } ?: base.cardStyle,
            cornerRadius = CornerRadiusPreset.entries.firstOrNull { it.name.equals(parts[3], ignoreCase = true) } ?: base.cornerRadius,
            navigationLayout = NavigationLayoutPreference.entries.firstOrNull { it.name.equals(parts[4], ignoreCase = true) } ?: base.navigationLayout,
            animationIntensity = AnimationIntensity.entries.firstOrNull { it.name.equals(parts[5], ignoreCase = true) } ?: base.animationIntensity,
            distractionFreeReading = parts[6].toBooleanStrictOrNull() ?: base.distractionFreeReading
        )
    }

    fun isProfileCustomized(profile: AppearanceProfile): Boolean =
        getSavedSettingsForProfile(profile).isCustomized

    fun getCustomizedProfiles(): Set<AppearanceProfile> =
        AppearanceProfile.entries.filterTo(linkedSetOf()) { isProfileCustomized(it) }

    fun getAppearanceSettings(): AppearanceSettings {
        val profile = AppearanceProfile.fromString(prefs.getString(KEY_PROFILE, AppearanceProfile.MINIMAL.name))
        val base = AppearanceSettings.defaultsFor(profile)
        val hasActiveKeys = prefs.contains(KEY_FONT_CHOICE) || prefs.contains(KEY_DENSITY)
        if (!hasActiveKeys) {
            return getSavedSettingsForProfile(profile)
        }
        return AppearanceSettings(
            profile = profile,
            fontChoice = AppFontChoice.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_FONT_CHOICE, base.fontChoice.name), ignoreCase = true)
            } ?: base.fontChoice,
            density = ContentDensity.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_DENSITY, base.density.name), ignoreCase = true)
            } ?: base.density,
            cardStyle = CardSurfaceStyle.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_CARD_STYLE, base.cardStyle.name), ignoreCase = true)
            } ?: base.cardStyle,
            cornerRadius = CornerRadiusPreset.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_CORNER_RADIUS, base.cornerRadius.name), ignoreCase = true)
            } ?: base.cornerRadius,
            navigationLayout = NavigationLayoutPreference.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_NAV_LAYOUT, base.navigationLayout.name), ignoreCase = true)
            } ?: base.navigationLayout,
            animationIntensity = AnimationIntensity.entries.firstOrNull {
                it.name.equals(prefs.getString(KEY_ANIMATION_INTENSITY, base.animationIntensity.name), ignoreCase = true)
            } ?: base.animationIntensity,
            distractionFreeReading = prefs.getBoolean(KEY_DISTRACTION_FREE, base.distractionFreeReading)
        )
    }

    fun setAppearanceSettings(settings: AppearanceSettings) {
        val editor = prefs.edit()
            .putString(KEY_PROFILE, settings.profile.name)
            .putString(KEY_FONT_CHOICE, settings.fontChoice.name)
            .putString(KEY_DENSITY, settings.density.name)
            .putString(KEY_CARD_STYLE, settings.cardStyle.name)
            .putString(KEY_CORNER_RADIUS, settings.cornerRadius.name)
            .putString(KEY_NAV_LAYOUT, settings.navigationLayout.name)
            .putString(KEY_ANIMATION_INTENSITY, settings.animationIntensity.name)
            .putBoolean(KEY_DISTRACTION_FREE, settings.distractionFreeReading)

        val overrideKey = profileOverrideKey(settings.profile)
        if (settings.isCustomized) {
            editor.putString(
                overrideKey,
                listOf(
                    settings.fontChoice.name,
                    settings.density.name,
                    settings.cardStyle.name,
                    settings.cornerRadius.name,
                    settings.navigationLayout.name,
                    settings.animationIntensity.name,
                    settings.distractionFreeReading.toString()
                ).joinToString("|")
            )
        } else {
            editor.remove(overrideKey)
        }
        editor.apply()
    }

    fun resetProfileToDefaults(profile: AppearanceProfile): AppearanceSettings {
        val defaults = AppearanceSettings.defaultsFor(profile)
        val editor = prefs.edit().remove(profileOverrideKey(profile))
        val activeProfile = AppearanceProfile.fromString(prefs.getString(KEY_PROFILE, AppearanceProfile.MINIMAL.name))
        if (activeProfile == profile) {
            editor
                .putString(KEY_PROFILE, defaults.profile.name)
                .putString(KEY_FONT_CHOICE, defaults.fontChoice.name)
                .putString(KEY_DENSITY, defaults.density.name)
                .putString(KEY_CARD_STYLE, defaults.cardStyle.name)
                .putString(KEY_CORNER_RADIUS, defaults.cornerRadius.name)
                .putString(KEY_NAV_LAYOUT, defaults.navigationLayout.name)
                .putString(KEY_ANIMATION_INTENSITY, defaults.animationIntensity.name)
                .putBoolean(KEY_DISTRACTION_FREE, defaults.distractionFreeReading)
        }
        editor.apply()
        return defaults
    }

    private fun profileOverrideKey(profile: AppearanceProfile): String =
        "$KEY_PROFILE_OVERRIDE_PREFIX${profile.name}"

    companion object {
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_COLOR_SCHEME_PRESET = "key_color_scheme_preset"
        private const val KEY_PROFILE = "key_appearance_profile"
        private const val KEY_FONT_CHOICE = "key_font_choice"
        private const val KEY_DENSITY = "key_content_density"
        private const val KEY_CARD_STYLE = "key_card_style"
        private const val KEY_CORNER_RADIUS = "key_corner_radius"
        private const val KEY_NAV_LAYOUT = "key_navigation_layout"
        private const val KEY_ANIMATION_INTENSITY = "key_animation_intensity"
        private const val KEY_DISTRACTION_FREE = "key_distraction_free_reading"
        private const val KEY_PROFILE_OVERRIDE_PREFIX = "key_profile_override_"
    }
}
