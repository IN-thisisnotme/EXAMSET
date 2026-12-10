package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.data.AppFontScaleMode
import com.example.data.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ExamSetTheme
import com.example.util.AppUpdateCacheCleaner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
// [DEPRECATED 2026-11-26] Reason: Firebase App Check is unused after moving Speak to Test 100% offline. Restore if: Firebase services are re-enabled.
// import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // [DEPRECATED 2026-11-26] Reason: Firebase App Check removed alongside Firebase dependencies. Restore if: Firebase services are re-enabled.
        // configureAppCheck(this, intent)
        lifecycleScope.launch(Dispatchers.IO) {
            AppUpdateCacheCleaner.decacheIfUpdated(applicationContext)
        }
        enableEdgeToEdge()
        handleOAuthIntent(intent)
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val colorSchemePreset by viewModel.colorSchemePreset.collectAsStateWithLifecycle()
            val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            // In-App Typography Scaling:
            // STANDARD_FIXED locks fontScale to 1.0f, immunizing the app against OS system font changes.
            // FOLLOW_SYSTEM safely clamps system font scale to prevent aggressive wrapping or truncation.
            val fontScaleMode by viewModel.fontScaleMode.collectAsStateWithLifecycle()
            val currentDensity = LocalDensity.current
            val effectiveFontScale = when (fontScaleMode) {
                // [DEPRECATED 2026-11-25] Reason: Expanded safe upper clamp to 1.6f now that adaptive layouts and dialogs wrap cleanly. Restore if: restricting OS scaling to 1.35f.
                // AppFontScaleMode.FOLLOW_SYSTEM -> currentDensity.fontScale.coerceIn(0.85f, 1.35f)
                AppFontScaleMode.FOLLOW_SYSTEM -> currentDensity.fontScale.coerceIn(0.85f, 1.6f)
                else -> fontScaleMode.scaleFactor
            }

            val stableDensity = remember(currentDensity.density, effectiveFontScale) {
                Density(
                    density = currentDensity.density,
                    fontScale = effectiveFontScale
                )
            }

            CompositionLocalProvider(
                LocalDensity provides stableDensity
            ) {
                ExamSetTheme(
                    darkTheme = isDark,
                    colorSchemePreset = colorSchemePreset,
                    appearanceSettings = appearanceSettings
                ) {
                    HomeScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        viewModel.trimStudyDocMemory(level)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        val schemeMatches = data.scheme.equals(BuildConfig.APPLICATION_ID, ignoreCase = true)
        val pathMatches = data.path?.trimEnd('/') == "/oauth2redirect"
        if (schemeMatches && pathMatches) {
            viewModel.handleOAuthRedirectUri(data)
        }
    }
}
