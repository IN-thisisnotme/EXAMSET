package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.data.ColorSchemePreset
import com.example.model.WorkspaceVisibility
import com.example.ui.theme.ExamSetTheme
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.example.ui.theme.PdfReaderCharcoalTokens
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PdfStudioChunk4AUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun contrastRatio(a: Color, b: Color): Float {
        val lumA = a.luminance()
        val lumB = b.luminance()
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun pdfReaderCharcoalTheme_locksCharcoalPaletteAndOverridesLightGlobalTheme() {
        var outerIsDark: Boolean? = null
        var innerIsDark: Boolean? = null
        var innerBackground: Color? = null
        var innerSurface: Color? = null
        var innerSurfaceVariant: Color? = null
        var innerBorder: Color? = null
        var innerInk: Color? = null
        var innerMuted: Color? = null
        var innerAccent: Color? = null
        var innerWarmAccent: Color? = null
        var innerOnAccent: Color? = null
        var innerDisabled: Color? = null
        var innerMaterialBackground: Color? = null
        var innerMaterialPrimary: Color? = null
        var innerMaterialOnPrimary: Color? = null

        composeTestRule.setContent {
            ExamSetTheme(
                darkTheme = false,
                colorSchemePreset = ColorSchemePreset.OCEAN_DUSK
            ) {
                outerIsDark = ExamTheme.colors.isDark
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    val colors = ExamTheme.colors
                    val tokens = LocalPdfReaderTokens.current
                    val scheme = MaterialTheme.colorScheme
                    innerIsDark = colors.isDark
                    innerBackground = colors.background
                    innerSurface = colors.surface
                    innerSurfaceVariant = colors.surfaceVariant
                    innerBorder = colors.border
                    innerInk = colors.ink
                    innerMuted = colors.muted
                    innerAccent = colors.teal
                    innerWarmAccent = colors.tealDark
                    innerOnAccent = colors.primaryButtonText
                    innerDisabled = tokens.disabled
                    innerMaterialBackground = scheme.background
                    innerMaterialPrimary = scheme.primary
                    innerMaterialOnPrimary = scheme.onPrimary
                }
            }
        }

        assertFalse(outerIsDark ?: true)
        assertTrue(innerIsDark == true)
        assertEquals(Color(0xFF14161A), innerBackground)
        assertEquals(Color(0xFF1B1F26), innerSurface)
        assertEquals(Color(0xFF21262F), innerSurfaceVariant)
        assertEquals(Color(0xFF282E38), innerBorder)
        assertEquals(Color(0xFFF3F5F8), innerInk)
        assertEquals(Color(0xFFA8B1BF), innerMuted)
        assertEquals(Color(0xFFF59E0B), innerAccent)
        assertEquals(Color(0xFFFBBF24), innerWarmAccent)
        assertEquals(Color(0xFF14161A), innerOnAccent)
        assertEquals(Color(0xFF6E7785), innerDisabled)
        assertEquals(Color(0xFF14161A), innerMaterialBackground)
        assertEquals(Color(0xFFF59E0B), innerMaterialPrimary)
        assertEquals(Color(0xFF14161A), innerMaterialOnPrimary)
    }

    @Test
    fun pdfReaderAccessibilityContrast_meetsWcagRequirementsForCharcoalTokens() {
        val t = PdfReaderCharcoalTokens.Default
        assertTrue(contrastRatio(t.textPrimary, t.background) >= 12.0f)
        assertTrue(contrastRatio(t.textSecondary, t.surfaceElevated) >= 6.0f)
        assertTrue(contrastRatio(t.onAccent, t.accentAmber) >= 8.0f)
        assertTrue(contrastRatio(t.disabled, t.surfaceElevated) >= 3.0f)
    }

    @Test
    fun pdfReaderSlotHost_rendersAllArchitecturalSlotsAndHidesChromeCleanly() {
        var topVisibleState by mutableStateOf(true)
        var tabsVisibleState by mutableStateOf(true)
        var bottomVisibleState by mutableStateOf(true)
        var stageHeightPx by mutableIntStateOf(0)
        var initialStageHeightPx = 0

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    Box(modifier = Modifier.size(width = 411.dp, height = 800.dp)) {
                        PdfReaderSlotHost(
                            safeInsets = PaddingValues(top = 24.dp, bottom = 16.dp),
                            topChromeVisible = topVisibleState,
                            documentTabsVisible = tabsVisibleState,
                            bottomDockVisible = bottomVisibleState,
                            topChromeContent = {
                                Text("Top Chrome", modifier = Modifier.height(48.dp))
                            },
                            documentTabsContent = {
                                Text("Doc Tabs", modifier = Modifier.height(40.dp))
                            },
                            stageContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onSizeChanged { stageHeightPx = it.height }
                                        .testTag("test_stage_body")
                                )
                            },
                            floatingPageHudContent = {
                                Text("1 / 12", modifier = Modifier.testTag("test_hud_pill"))
                            },
                            bottomDockContent = {
                                Text("Bottom Dock", modifier = Modifier.height(52.dp))
                            }
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("pdf_reader_shell_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_top_chrome_slot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_document_tabs_slot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_stage_overlay_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_floating_page_hud_slot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_bottom_dock_slot").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_stage_body").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_hud_pill").assertIsDisplayed()
        initialStageHeightPx = stageHeightPx
        assertTrue(initialStageHeightPx > 0)

        // Switching to full-bleed presentation / distraction-free removes chrome with zero reserved height.
        composeTestRule.runOnUiThread {
            topVisibleState = false
            tabsVisibleState = false
            bottomVisibleState = false
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pdf_reader_shell_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pdf_top_chrome_slot").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_document_tabs_slot").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_bottom_dock_slot").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pdf_stage_overlay_container").assertIsDisplayed()
        assertTrue(stageHeightPx > initialStageHeightPx)
    }

    @Test
    fun pdfReaderSlotHost_adaptsToPhonePortraitFullBleed() {
        var widthPx by mutableIntStateOf(0)
        var heightPx by mutableIntStateOf(0)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfReaderSlotHost(
                        safeInsets = PaddingValues(0.dp),
                        topChromeVisible = true,
                        documentTabsVisible = true,
                        bottomDockVisible = true,
                        topChromeContent = { Text("Top", modifier = Modifier.fillMaxWidth()) },
                        documentTabsContent = { Text("Tabs", modifier = Modifier.fillMaxWidth()) },
                        stageContent = { Box(modifier = Modifier.fillMaxSize()) },
                        floatingPageHudContent = { Text("1/2") },
                        bottomDockContent = { Text("Dock", modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.onSizeChanged {
                            widthPx = it.width
                            heightPx = it.height
                        }
                    )
                }
            }
        }

        assertTrue(widthPx > 0)
        assertTrue(heightPx > widthPx)
    }

    @Test
    @Config(qualifiers = "w960dp-h640dp-xhdpi", sdk = [36])
    fun pdfReaderSlotHost_adaptsToTabletLandscapeFullBleed() {
        var widthPx by mutableIntStateOf(0)
        var heightPx by mutableIntStateOf(0)

        composeTestRule.setContent {
            ExamSetTheme(darkTheme = false) {
                PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = false) {
                    PdfReaderSlotHost(
                        safeInsets = PaddingValues(0.dp),
                        topChromeVisible = true,
                        documentTabsVisible = true,
                        bottomDockVisible = true,
                        topChromeContent = { Text("Top", modifier = Modifier.fillMaxWidth()) },
                        documentTabsContent = { Text("Tabs", modifier = Modifier.fillMaxWidth()) },
                        stageContent = { Box(modifier = Modifier.fillMaxSize()) },
                        floatingPageHudContent = { Text("1/2") },
                        bottomDockContent = { Text("Dock", modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.onSizeChanged {
                            widthPx = it.width
                            heightPx = it.height
                        }
                    )
                }
            }
        }

        assertTrue(widthPx >= 1800)
        assertTrue(widthPx > heightPx)
    }

    @Test
    fun resolvePdfReaderBackAction_enforcesDeterministicStage4APriority() {
        assertEquals(
            PdfReaderBackAction.EXIT_PRESENTATION,
            resolvePdfReaderBackAction(
                isPresentationMode = true,
                isDrawerOpen = true,
                isExpandedRailOpen = true,
                showSearchPanel = true,
                showViewPanel = true,
                showLayerPanel = true,
                showCoverPanel = true,
                workspaceVisibility = WorkspaceVisibility.DISTRACTION_FREE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_DRAWER,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = true,
                isExpandedRailOpen = true,
                showSearchPanel = true,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_EXPANDED_RAIL,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = true,
                showSearchPanel = true,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_SEARCH_PANEL,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = true,
                showViewPanel = true,
                showLayerPanel = true,
                showCoverPanel = true,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_VIEW_PANEL,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = true,
                showLayerPanel = true,
                showCoverPanel = true,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_LAYER_PANEL,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = true,
                showCoverPanel = true,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_COVER_PANEL,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = true,
                workspaceVisibility = WorkspaceVisibility.IMMERSIVE
            )
        )
        assertEquals(
            PdfReaderBackAction.RESET_VISIBILITY,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.DISTRACTION_FREE
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_PAGE_HUD,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showFloatingPageHud = true,
                showSearchPanel = true,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD
            )
        )
        assertEquals(
            PdfReaderBackAction.CLOSE_DOCUMENT,
            resolvePdfReaderBackAction(
                isPresentationMode = false,
                isDrawerOpen = false,
                isExpandedRailOpen = false,
                showSearchPanel = false,
                showViewPanel = false,
                showLayerPanel = false,
                showCoverPanel = false,
                workspaceVisibility = WorkspaceVisibility.STANDARD
            )
        )
    }
}
