package com.example.ui.coordinators

import com.example.data.AnimationIntensity
import com.example.data.AppFontChoice
import com.example.data.AppFontScaleMode
import com.example.data.AppearanceProfile
import com.example.data.AppearanceSettings
import com.example.data.CardSurfaceStyle
import com.example.data.ColorSchemePreset
import com.example.data.ContentDensity
import com.example.data.CornerRadiusPreset
import com.example.data.DashboardPreferences
import com.example.data.ExamSetPreferences
import com.example.data.NavigationLayoutPreference
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import com.example.model.ExamMode
import com.example.model.SecondThoughtEntry
import com.example.model.UpscPaperTarget
import com.example.model.UpscProfileState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class AppearancePrefsCoordinator(
    private val themePreferences: ThemePreferences,
    private val appPreferences: ExamSetPreferences
) {
    private val _themeMode = MutableStateFlow(themePreferences.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _colorSchemePreset = MutableStateFlow(themePreferences.getColorSchemePreset())
    val colorSchemePreset: StateFlow<ColorSchemePreset> = _colorSchemePreset.asStateFlow()

    private val _appearanceSettings = MutableStateFlow(themePreferences.getAppearanceSettings())
    val appearanceSettings: StateFlow<AppearanceSettings> = _appearanceSettings.asStateFlow()

    private val _customizedProfiles = MutableStateFlow(themePreferences.getCustomizedProfiles())
    val customizedProfiles: StateFlow<Set<AppearanceProfile>> = _customizedProfiles.asStateFlow()

    private val _dashboardPreferences = MutableStateFlow(appPreferences.getDashboardPreferences())
    val dashboardPreferences: StateFlow<DashboardPreferences> = _dashboardPreferences.asStateFlow()

    private val _isCardBoxed = MutableStateFlow(true)
    val isCardBoxed: StateFlow<Boolean> = _isCardBoxed.asStateFlow()

    private val _fontScaleMode = MutableStateFlow(appPreferences.getFontScaleMode())
    val fontScaleMode: StateFlow<AppFontScaleMode> = _fontScaleMode.asStateFlow()

    private val _fontSizeScale = MutableStateFlow(appPreferences.getFontSizeScale())
    val fontSizeScale: StateFlow<Float> = _fontSizeScale.asStateFlow()

    private val _cbtFontScaleStep = MutableStateFlow(appPreferences.getCbtFontScaleStep())
    val cbtFontScaleStep: StateFlow<Int> = _cbtFontScaleStep.asStateFlow()

    private val _dismissedFormatTips = MutableStateFlow(
        listOf("input_mcq_formats", "empty_library_welcome", "study_planner_tip")
            .filter { appPreferences.isFormatTipDismissed(it) }
            .toSet()
    )
    val dismissedFormatTips: StateFlow<Set<String>> = _dismissedFormatTips.asStateFlow()

    private val _examMode = MutableStateFlow(appPreferences.getExamMode())
    val examMode: StateFlow<ExamMode> = _examMode.asStateFlow()

    private val _upscProfileState = MutableStateFlow(appPreferences.getUpscProfileState())
    val upscProfileState: StateFlow<UpscProfileState> = _upscProfileState.asStateFlow()

    fun setExamMode(mode: ExamMode) {
        _examMode.value = mode
        appPreferences.setExamMode(mode)
    }

    fun toggleExamMode(): ExamMode {
        val next = if (_examMode.value == ExamMode.UPSC_CSE) ExamMode.STANDARD else ExamMode.UPSC_CSE
        setExamMode(next)
        return next
    }

    fun updateUpscWorkspaceSettings(
        mode: ExamMode,
        targetYear: Int,
        preferredPaper: UpscPaperTarget
    ) {
        setExamMode(mode)
        val updated = _upscProfileState.value.copy(
            targetYear = targetYear.coerceIn(2024, 2040),
            preferredPaper = preferredPaper,
            updatedAt = System.currentTimeMillis()
        )
        _upscProfileState.value = updated
        appPreferences.saveUpscProfileState(updated)
    }

    fun toggleUpscQuestionBookmark(questionKey: String): Boolean {
        if (questionKey.isBlank()) return false
        val current = _upscProfileState.value
        val nextSet = current.bookmarkedQuestionKeys.toMutableSet()
        val added = if (questionKey in nextSet) {
            nextSet.remove(questionKey)
            false
        } else {
            nextSet.add(questionKey)
            true
        }
        val updated = current.copy(
            bookmarkedQuestionKeys = nextSet,
            updatedAt = System.currentTimeMillis()
        )
        _upscProfileState.value = updated
        appPreferences.saveUpscProfileState(updated)
        return added
    }

    fun toggleUpscMistakeResolved(questionKey: String): Boolean {
        if (questionKey.isBlank()) return false
        val current = _upscProfileState.value
        val nextSet = current.resolvedMistakeKeys.toMutableSet()
        val resolved = if (questionKey in nextSet) {
            nextSet.remove(questionKey)
            false
        } else {
            nextSet.add(questionKey)
            true
        }
        val updated = current.copy(
            resolvedMistakeKeys = nextSet,
            updatedAt = System.currentTimeMillis()
        )
        _upscProfileState.value = updated
        appPreferences.saveUpscProfileState(updated)
        return resolved
    }

    fun recordSecondThoughts(attemptKey: String, entries: List<SecondThoughtEntry>) {
        if (attemptKey.isBlank() || entries.isEmpty()) return
        val current = _upscProfileState.value
        val nextMap = current.secondThoughtsByAttemptKey.toMutableMap()
        nextMap[attemptKey] = entries
        val updated = current.copy(
            secondThoughtsByAttemptKey = nextMap,
            updatedAt = System.currentTimeMillis()
        )
        _upscProfileState.value = updated
        appPreferences.saveUpscProfileState(updated)
    }

    fun setFontScaleMode(mode: AppFontScaleMode) {
        _fontScaleMode.value = mode
        appPreferences.setFontScaleMode(mode)
        _fontSizeScale.value = mode.scaleFactor
    }

    fun setFontSizeScale(scale: Float) {
        _fontSizeScale.value = scale
        appPreferences.setFontSizeScale(scale)
    }

    fun setCbtFontScaleStep(step: Int) {
        val clamped = step.coerceIn(-1, 1)
        _cbtFontScaleStep.value = clamped
        appPreferences.setCbtFontScaleStep(clamped)
    }

    fun isFormatTipDismissed(tipId: String): Boolean {
        return tipId in _dismissedFormatTips.value || appPreferences.isFormatTipDismissed(tipId)
    }

    fun dismissFormatTip(tipId: String) {
        appPreferences.dismissFormatTip(tipId)
        _dismissedFormatTips.value = _dismissedFormatTips.value + tipId
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        themePreferences.setThemeMode(mode)
    }

    fun toggleThemeMode() {
        val nextMode = when (_themeMode.value) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(nextMode)
    }

    fun setColorSchemePreset(preset: ColorSchemePreset) {
        _colorSchemePreset.value = preset
        themePreferences.setColorSchemePreset(preset)
    }

    private fun updateAppearanceSettings(transform: (AppearanceSettings) -> AppearanceSettings) {
        val next = transform(_appearanceSettings.value)
        _appearanceSettings.value = next
        themePreferences.setAppearanceSettings(next)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
    }

    fun selectAppearanceProfile(
        profile: AppearanceProfile,
        resetToDefaults: Boolean = false
    ) {
        // [DEPRECATED 2026-12-03] Reason: Unconditionally overwriting AppearanceSettings with defaultsFor(profile) wiped user customisations on profile switches. Restore saved per-profile customisations unless resetToDefaults=true. Restore if: profile switch must always discard custom overrides.
        // val next = AppearanceSettings.defaultsFor(profile)
        val next = if (resetToDefaults) {
            themePreferences.resetProfileToDefaults(profile)
        } else {
            themePreferences.getSavedSettingsForProfile(profile)
        }
        _appearanceSettings.value = next
        themePreferences.setAppearanceSettings(next)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
    }

    fun savedSettingsForProfile(profile: AppearanceProfile): AppearanceSettings =
        themePreferences.getSavedSettingsForProfile(profile)

    fun setAppFontChoice(choice: AppFontChoice) = updateAppearanceSettings { it.copy(fontChoice = choice) }
    fun setContentDensity(density: ContentDensity) = updateAppearanceSettings { it.copy(density = density) }
    fun setCardSurfaceStyle(style: CardSurfaceStyle) = updateAppearanceSettings { it.copy(cardStyle = style) }
    fun setCornerRadiusPreset(preset: CornerRadiusPreset) = updateAppearanceSettings { it.copy(cornerRadius = preset) }
    fun setNavigationLayoutPreference(pref: NavigationLayoutPreference) = updateAppearanceSettings { it.copy(navigationLayout = pref) }
    fun setAnimationIntensity(intensity: AnimationIntensity) = updateAppearanceSettings { it.copy(animationIntensity = intensity) }
    fun setDistractionFreeReading(enabled: Boolean) = updateAppearanceSettings { it.copy(distractionFreeReading = enabled) }

    fun resetAppearanceToProfile(profile: AppearanceProfile = _appearanceSettings.value.profile) {
        selectAppearanceProfile(profile = profile, resetToDefaults = true)
    }

    fun applyAppearanceStudioSelection(
        themeMode: ThemeMode,
        colorSchemePreset: ColorSchemePreset,
        appearanceSettings: AppearanceSettings,
        fontScaleMode: AppFontScaleMode,
        profileSnapshots: Map<AppearanceProfile, AppearanceSettings> = emptyMap()
    ) {
        _themeMode.value = themeMode
        themePreferences.setThemeMode(themeMode)
        _colorSchemePreset.value = colorSchemePreset
        themePreferences.setColorSchemePreset(colorSchemePreset)
        profileSnapshots.forEach { (profile, snapshot) ->
            if (profile != appearanceSettings.profile) {
                if (snapshot.isCustomized) {
                    themePreferences.setAppearanceSettings(snapshot)
                } else {
                    themePreferences.resetProfileToDefaults(profile)
                }
            }
        }
        _appearanceSettings.value = appearanceSettings
        themePreferences.setAppearanceSettings(appearanceSettings)
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
        setFontScaleMode(fontScaleMode)
    }

    fun updateDashboardPreferences(prefs: DashboardPreferences) {
        _dashboardPreferences.value = prefs
        appPreferences.saveDashboardPreferences(prefs)
    }

    fun resetDashboardPreferences() {
        _dashboardPreferences.value = appPreferences.resetDashboardPreferences()
    }

    fun toggleCardBoxed() {
        _isCardBoxed.value = !_isCardBoxed.value
    }

    fun reloadAfterVaultRestore(dismissedTips: Set<String>) {
        _themeMode.value = themePreferences.getThemeMode()
        _colorSchemePreset.value = themePreferences.getColorSchemePreset()
        _appearanceSettings.value = themePreferences.getAppearanceSettings()
        _customizedProfiles.value = themePreferences.getCustomizedProfiles()
        _fontScaleMode.value = appPreferences.getFontScaleMode()
        _fontSizeScale.value = appPreferences.getFontSizeScale()
        _cbtFontScaleStep.value = appPreferences.getCbtFontScaleStep()
        _dismissedFormatTips.value = dismissedTips
        _examMode.value = appPreferences.getExamMode()
        _upscProfileState.value = appPreferences.getUpscProfileState()
    }
}
