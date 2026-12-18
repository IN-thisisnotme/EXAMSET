package com.example.ui.screens.pdfstudio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// [DEPRECATED 2026-12-16] Reason: Replaced Material OutlinedButton with iOS tinted Surface button. Restore if: reverting View Setting sheet reset buttons to M3 OutlinedButton.
// import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BottomQuickActionConfig
import com.example.model.DocumentViewerPrefs
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ReadingRulerState
import com.example.model.ZoomMode
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val FlexcilSheetBg = Color(0xFF111113)
private val FlexcilCardBg = Color(0xFF222225)
private val FlexcilFooterBg = Color(0xFF18181B)
private val FlexcilHairline = Color(0xFF38383A)
private val FlexcilHeaderHairline = Color(0xFF2C2C2E)
private val FlexcilTextPrimary = Color(0xFFF5F5F7)
private val FlexcilTextSecondary = Color(0xFF8E8E93)
private val FlexcilAmber = Color(0xFFF5B731)
private val FlexcilSwitchOff = Color(0xFF39393D)
private val FlexcilTileUnselected = Color(0xFF545458)

@Composable
internal fun PdfStudioViewSettingSheet(
    viewerPrefs: DocumentViewerPrefs,
    quickActionConfig: BottomQuickActionConfig,
    currentPage: Int,
    canJumpBack: Boolean,
    canJumpForward: Boolean,
    onJumpBack: () -> Unit,
    onJumpForward: () -> Unit,
    onZoomChange: (ZoomMode, Float) -> Unit,
    onOpenCustomZoomDialog: () -> Unit,
    onRotateCurrentPage: () -> Unit,
    onResetRotations: () -> Unit,
    onSetReadingMode: (ReadingMode) -> Unit,
    onSetAppearance: (ReadingAppearance) -> Unit,
    onSetBrightnessAndContrast: (Float, Float) -> Unit,
    onUpdateReadingRuler: (ReadingRulerState) -> Unit,
    onToggleShowAllAnnotations: () -> Unit,
    onUpdateQuickActionConfig: (BottomQuickActionConfig) -> Unit,
    onOpenAppSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleCropMarginPreview: () -> Unit = {}
) {
    var showZoomMenu by remember { mutableStateOf(false) }

    val readingMode = viewerPrefs.readingMode
    val appearance = viewerPrefs.readingAppearance
    val zoomMode = viewerPrefs.zoomMode
    val zoomScale = viewerPrefs.zoomScale.coerceIn(0.5f, 4.0f)
    val brightness = viewerPrefs.brightness
    val contrast = viewerPrefs.contrast
    val readingRuler = viewerPrefs.readingRuler
    val showAllAnnotations = viewerPrefs.showAllAnnotations

    Surface(
        color = FlexcilSheetBg,
        contentColor = FlexcilTextPrimary,
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("pdf_view_controls_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Centered iOS Sheet Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View Setting",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FlexcilTextPrimary
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = FlexcilHeaderHairline)

            // Scrollable Grouped Inset Lists
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // 1. Background Document
                    IosSectionHeader("Background Document")
                    IosInsetCard {
                        // Scrolling Direction
                        IosSettingRowBase(label = "Scrolling Direction") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DirectionPickerTile(
                                    selected = quickActionConfig.scrollingDirectionVertical,
                                    isVertical = true,
                                    contentDesc = "Vertical scrolling direction",
                                    testTag = "pdf_scroll_dir_vertical",
                                    onClick = {
                                        onUpdateQuickActionConfig(
                                            quickActionConfig.copy(scrollingDirectionVertical = true)
                                        )
                                    }
                                )
                                DirectionPickerTile(
                                    selected = !quickActionConfig.scrollingDirectionVertical,
                                    isVertical = false,
                                    contentDesc = "Horizontal scrolling direction",
                                    testTag = "pdf_scroll_dir_horizontal",
                                    onClick = {
                                        onUpdateQuickActionConfig(
                                            quickActionConfig.copy(scrollingDirectionVertical = false)
                                        )
                                    }
                                )
                            }
                        }
                        IosInsetDivider()

                        // Multi-page View
                        IosSettingRowBase(label = "Multi-page View") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MultiPagePickerTile(
                                    selected = readingMode == ReadingMode.SINGLE_PAGE,
                                    mode = ReadingMode.SINGLE_PAGE,
                                    contentDesc = "Single page view",
                                    testTag = "pdf_reading_mode_${ReadingMode.SINGLE_PAGE.wireName}",
                                    onClick = { onSetReadingMode(ReadingMode.SINGLE_PAGE) }
                                )
                                MultiPagePickerTile(
                                    selected = readingMode == ReadingMode.TWO_PAGE,
                                    mode = ReadingMode.TWO_PAGE,
                                    contentDesc = "Two page spread view",
                                    testTag = "pdf_reading_mode_${ReadingMode.TWO_PAGE.wireName}",
                                    onClick = { onSetReadingMode(ReadingMode.TWO_PAGE) }
                                )
                                MultiPagePickerTile(
                                    selected = readingMode == ReadingMode.CONTINUOUS,
                                    mode = ReadingMode.CONTINUOUS,
                                    contentDesc = "Continuous multi-page view",
                                    testTag = "pdf_reading_mode_${ReadingMode.CONTINUOUS.wireName}",
                                    onClick = { onSetReadingMode(ReadingMode.CONTINUOUS) }
                                )
                            }
                        }
                        IosInsetDivider()

                        IosSwitchRow(
                            label = "First Page Alone",
                            checked = quickActionConfig.firstPageAlone,
                            testTag = "pdf_first_page_alone_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(firstPageAlone = it))
                            }
                        )
                        IosInsetDivider()

                        IosSwitchRow(
                            label = "1-Page Flipping",
                            checked = quickActionConfig.onePageFlipping,
                            testTag = "pdf_one_page_flipping_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(onePageFlipping = it))
                            }
                        )
                        IosInsetDivider()

                        // Document Color Swatches
                        IosSettingRowBase(label = "Document Color") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DocumentColorSwatch(
                                    appearance = ReadingAppearance.LIGHT,
                                    selected = appearance == ReadingAppearance.LIGHT,
                                    testTag = "pdf_appearance_${ReadingAppearance.LIGHT.wireName}",
                                    onClick = { onSetAppearance(ReadingAppearance.LIGHT) }
                                )
                                DocumentColorSwatch(
                                    appearance = ReadingAppearance.DARK,
                                    selected = appearance == ReadingAppearance.DARK,
                                    testTag = "pdf_appearance_${ReadingAppearance.DARK.wireName}",
                                    onClick = { onSetAppearance(ReadingAppearance.DARK) }
                                )
                                DocumentColorSwatch(
                                    appearance = ReadingAppearance.PAPER,
                                    selected = appearance == ReadingAppearance.PAPER,
                                    testTag = "pdf_appearance_${ReadingAppearance.PAPER.wireName}",
                                    onClick = { onSetAppearance(ReadingAppearance.PAPER) }
                                )
                                DocumentColorSwatch(
                                    appearance = ReadingAppearance.SEPIA,
                                    selected = appearance == ReadingAppearance.SEPIA,
                                    testTag = "pdf_appearance_${ReadingAppearance.SEPIA.wireName}",
                                    onClick = { onSetAppearance(ReadingAppearance.SEPIA) }
                                )
                            }
                        }
                        IosInsetDivider()

                        // Reading Ruler Line-Guide (preserves existing toggle + testTag)
                        IosSwitchRow(
                            label = "Reading Ruler Line-Guide",
                            checked = readingRuler.enabled,
                            testTag = "pdf_reading_ruler_switch",
                            onCheckedChange = {
                                onUpdateReadingRuler(readingRuler.copy(enabled = it))
                            }
                        )
                        IosInsetDivider()

                        IosSwitchRow(
                            label = "Crop Margin Preview",
                            checked = viewerPrefs.cropMarginPreview,
                            testTag = "pdf_crop_margin_switch",
                            onCheckedChange = { onToggleCropMarginPreview() }
                        )
                        IosInsetDivider()

                        // Preserved Jump History / Zoom / Rotate controls inside Background Document
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = onJumpBack,
                                    enabled = canJumpBack,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_jump_back_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Jump back in page history",
                                        tint = if (canJumpBack) FlexcilAmber else FlexcilTextSecondary.copy(alpha = 0.4f)
                                    )
                                }
                                IconButton(
                                    onClick = onJumpForward,
                                    enabled = canJumpForward,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_jump_forward_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Jump forward in page history",
                                        tint = if (canJumpForward) FlexcilAmber else FlexcilTextSecondary.copy(alpha = 0.4f)
                                    )
                                }
                                IconButton(
                                    onClick = { onZoomChange(ZoomMode.CUSTOM, (zoomScale - 0.25f).coerceIn(0.5f, 4.0f)) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_zoom_out_btn")
                                ) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = FlexcilTextPrimary)
                                }
                                Box {
                                    Surface(
                                        onClick = { showZoomMenu = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF2C2C2E),
                                        border = BorderStroke(0.8.dp, FlexcilHairline),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_zoom_menu_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            val zoomText = when (zoomMode) {
                                                ZoomMode.FIT_WIDTH -> "Fit W"
                                                ZoomMode.FIT_PAGE -> "Fit P"
                                                ZoomMode.ACTUAL_100 -> "100%"
                                                ZoomMode.CUSTOM -> "${(zoomScale * 100).roundToInt()}%"
                                            }
                                            Text(
                                                text = zoomText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = FlexcilTextPrimary
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showZoomMenu,
                                        onDismissRequest = { showZoomMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Fit Width") },
                                            onClick = {
                                                onZoomChange(ZoomMode.FIT_WIDTH, 1.0f)
                                                showZoomMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Fit Page") },
                                            onClick = {
                                                onZoomChange(ZoomMode.FIT_PAGE, 1.0f)
                                                showZoomMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("100% Actual Size") },
                                            onClick = {
                                                onZoomChange(ZoomMode.ACTUAL_100, 1.0f)
                                                showZoomMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Custom %…") },
                                            onClick = {
                                                showZoomMenu = false
                                                onOpenCustomZoomDialog()
                                            }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onZoomChange(ZoomMode.CUSTOM, (zoomScale + 0.25f).coerceIn(0.5f, 4.0f)) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_zoom_in_btn")
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = FlexcilTextPrimary)
                                }
                                IconButton(
                                    onClick = onRotateCurrentPage,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pdf_rotate_page_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                        contentDescription = "Rotate page ${currentPage + 1} 90 degrees",
                                        tint = FlexcilTextPrimary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Brightness ${(brightness * 100).roundToInt()}%",
                                        fontSize = 13.sp,
                                        color = FlexcilTextSecondary
                                    )
                                    Slider(
                                        value = brightness,
                                        onValueChange = { onSetBrightnessAndContrast(it, contrast) },
                                        valueRange = 0.65f..1.4f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = FlexcilAmber,
                                            activeTrackColor = FlexcilAmber,
                                            inactiveTrackColor = FlexcilSwitchOff
                                        )
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Contrast ${(contrast * 100).roundToInt()}%",
                                        fontSize = 13.sp,
                                        color = FlexcilTextSecondary
                                    )
                                    Slider(
                                        value = contrast,
                                        onValueChange = { onSetBrightnessAndContrast(brightness, it) },
                                        valueRange = 0.65f..1.4f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = FlexcilAmber,
                                            activeTrackColor = FlexcilAmber,
                                            inactiveTrackColor = FlexcilSwitchOff
                                        )
                                    )
                                }
                            }

                            if (viewerPrefs.pageRotations.isNotEmpty() || brightness != 1f || contrast != 1f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (viewerPrefs.pageRotations.isNotEmpty()) {
                                        // [DEPRECATED 2026-12-16] Reason: Replaced M3 OutlinedButton with dark iOS tinted action button. Restore if: reverting to OutlinedButton.
                                        Surface(
                                            onClick = onResetRotations,
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF2C2C2E),
                                            border = BorderStroke(0.6.dp, FlexcilHairline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Text(
                                                    text = "Reset Rotations",
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = FlexcilAmber
                                                )
                                            }
                                        }
                                    }
                                    if (brightness != 1f || contrast != 1f) {
                                        Surface(
                                            onClick = { onSetBrightnessAndContrast(1f, 1f) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF2C2C2E),
                                            border = BorderStroke(0.6.dp, FlexcilHairline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Text(
                                                    text = "Reset Filters",
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = FlexcilAmber
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Reading Option
                    IosSectionHeader("Reading Option")
                    IosInsetCard {
                        IosSwitchRow(
                            label = "Status Bar",
                            checked = quickActionConfig.showStatusBar,
                            testTag = "pdf_status_bar_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(showStatusBar = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Reference Link",
                            checked = quickActionConfig.referenceLinkEnabled,
                            testTag = "pdf_reference_link_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(referenceLinkEnabled = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Annotation Marker",
                            checked = quickActionConfig.annotationMarkerEnabled,
                            testTag = "pdf_annotation_marker_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(annotationMarkerEnabled = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Show all annotations",
                            checked = showAllAnnotations,
                            testTag = "pdf_show_all_annotations_switch",
                            onCheckedChange = { next ->
                                if (next != showAllAnnotations) onToggleShowAllAnnotations()
                            }
                        )
                    }

                    // 3. Pen Tool
                    IosSectionHeader("Pen Tool")
                    IosInsetCard {
                        IosChevronRow(
                            label = "Customize Toolbar",
                            testTag = "pdf_customize_toolbar_row",
                            onClick = onOpenAppSettings
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Finer Pen Thickness",
                            checked = quickActionConfig.finerPenThickness,
                            testTag = "pdf_finer_pen_thickness_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(finerPenThickness = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Straight Angle Correction",
                            checked = quickActionConfig.straightAngleCorrection,
                            testTag = "pdf_straight_angle_correction_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(straightAngleCorrection = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Masking pen answer pop-up",
                            checked = quickActionConfig.maskingPenAnswerPopup,
                            testTag = "pdf_masking_answer_popup_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(maskingPenAnswerPopup = it))
                            }
                        )
                    }

                    // 4. Gesture
                    IosSectionHeader("Gesture")
                    IosInsetCard {
                        IosSwitchRow(
                            label = "Capture with Annotations",
                            checked = quickActionConfig.captureWithAnnotations,
                            testTag = "pdf_capture_with_annotations_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(captureWithAnnotations = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "One Finger Swipe (Gesture)",
                            checked = quickActionConfig.oneFingerSwipeGesture,
                            testTag = "pdf_one_finger_swipe_gesture_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(oneFingerSwipeGesture = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "One Finger Swipe (Pen)",
                            checked = quickActionConfig.oneFingerSwipePen,
                            testTag = "pdf_one_finger_swipe_pen_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(oneFingerSwipePen = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Eraser Gesture in Pen Mode",
                            checked = quickActionConfig.eraserGestureInPenMode,
                            testTag = "pdf_eraser_gesture_pen_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(eraserGestureInPenMode = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Touch & Hold in Pen Mode",
                            checked = quickActionConfig.touchAndHoldInPenMode,
                            testTag = "pdf_touch_hold_pen_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(touchAndHoldInPenMode = it))
                            }
                        )
                    }

                    // 5. App Settings
                    IosSectionHeader("App Settings")
                    IosInsetCard {
                        IosSwitchRow(
                            label = "Keep screen awake",
                            checked = quickActionConfig.keepScreenAwake,
                            testTag = "pdf_keep_screen_awake_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(keepScreenAwake = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Navigation Bar",
                            checked = quickActionConfig.showNavigationBar,
                            testTag = "pdf_navigation_bar_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(showNavigationBar = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Disable Back Button",
                            checked = quickActionConfig.disableBackButton,
                            testTag = "pdf_disable_back_button_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(disableBackButton = it))
                            }
                        )
                        IosInsetDivider()
                        IosSwitchRow(
                            label = "Use Stylus Pressure",
                            checked = quickActionConfig.useStylusPressure,
                            testTag = "pdf_use_stylus_pressure_switch",
                            onCheckedChange = {
                                onUpdateQuickActionConfig(quickActionConfig.copy(useStylusPressure = it))
                            }
                        )
                        IosInsetDivider()
                        IosChevronRow(
                            label = "Import Policy",
                            testTag = "pdf_import_policy_row",
                            onClick = onOpenAppSettings
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Pinned Full-Width Footer (unaffected by scroll)
            HorizontalDivider(thickness = 0.5.dp, color = FlexcilHairline)
            Surface(
                color = FlexcilFooterBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(onClick = onClose)
                        .testTag("pdf_view_setting_close_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Close",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = FlexcilAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun IosSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = FlexcilTextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 18.dp, bottom = 6.dp)
    )
}

@Composable
private fun IosInsetCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = FlexcilCardBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun IosInsetDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = FlexcilHairline,
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
private fun IosSettingRowBase(
    label: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            color = FlexcilTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        trailing()
    }
}

@Composable
private fun IosSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    IosSettingRowBase(label = label) {
        IosAmberSwitch(
            checked = checked,
            contentDesc = label,
            testTag = testTag,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun IosChevronRow(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            color = FlexcilTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Open $label",
            tint = FlexcilAmber,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun IosAmberSwitch(
    checked: Boolean,
    contentDesc: String,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) FlexcilAmber else FlexcilSwitchOff,
        animationSpec = tween(160),
        label = "iosSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(160),
        label = "iosSwitchThumb"
    )
    Box(
        modifier = Modifier
            .size(width = 51.dp, height = 48.dp)
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .semantics { this.contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(51.dp)
                .height(31.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(27.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun DirectionPickerTile(
    selected: Boolean,
    isVertical: Boolean,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tileBg = if (selected) FlexcilAmber else FlexcilTileUnselected
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tileBg),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(width = 30.dp, height = 24.dp)) {
                val stroke = 1.6.dp.toPx()
                val fg = if (selected) Color.White else Color(0xFFD1D1D6)
                if (isVertical) {
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.08f),
                        size = Size(size.width * 0.56f, size.height * 0.84f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                        style = Stroke(width = stroke)
                    )
                    drawRect(
                        color = fg,
                        topLeft = Offset(size.width * 0.28f, size.height * 0.24f),
                        size = Size(size.width * 0.44f, size.height * 0.52f)
                    )
                } else {
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(size.width * 0.08f, size.height * 0.16f),
                        size = Size(size.width * 0.84f, size.height * 0.68f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                        style = Stroke(width = stroke)
                    )
                    drawRect(
                        color = fg,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.24f),
                        size = Size(size.width * 0.56f, size.height * 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiPagePickerTile(
    selected: Boolean,
    mode: ReadingMode,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tileBg = if (selected) FlexcilAmber else FlexcilTileUnselected
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tileBg),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(width = 28.dp, height = 22.dp)) {
                val fg = if (selected) Color.White else Color(0xFFD1D1D6)
                when (mode) {
                    ReadingMode.SINGLE_PAGE -> {
                        drawRoundRect(
                            color = fg,
                            topLeft = Offset(size.width * 0.24f, size.height * 0.12f),
                            size = Size(size.width * 0.52f, size.height * 0.76f),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                    ReadingMode.TWO_PAGE -> {
                        drawRoundRect(
                            color = fg,
                            topLeft = Offset(size.width * 0.08f, size.height * 0.14f),
                            size = Size(size.width * 0.38f, size.height * 0.72f),
                            cornerRadius = CornerRadius(1.5.dp.toPx())
                        )
                        drawRoundRect(
                            color = fg,
                            topLeft = Offset(size.width * 0.54f, size.height * 0.14f),
                            size = Size(size.width * 0.38f, size.height * 0.72f),
                            cornerRadius = CornerRadius(1.5.dp.toPx())
                        )
                    }
                    ReadingMode.CONTINUOUS -> {
                        val cw = size.width * 0.38f
                        val ch = size.height * 0.32f
                        drawRoundRect(fg, Offset(size.width * 0.08f, size.height * 0.10f), Size(cw, ch), CornerRadius(1.5.dp.toPx()))
                        drawRoundRect(fg, Offset(size.width * 0.54f, size.height * 0.10f), Size(cw, ch), CornerRadius(1.5.dp.toPx()))
                        drawRoundRect(fg, Offset(size.width * 0.08f, size.height * 0.56f), Size(cw, ch), CornerRadius(1.5.dp.toPx()))
                        drawRoundRect(fg, Offset(size.width * 0.54f, size.height * 0.56f), Size(cw, ch), CornerRadius(1.5.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentColorSwatch(
    appearance: ReadingAppearance,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val outerModifier = Modifier
        .size(48.dp)
        .clickable(onClick = onClick)
        .semantics { contentDescription = "Document color ${appearance.label}" }
        .testTag(testTag)

    Box(modifier = outerModifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .then(
                    if (selected) {
                        Modifier
                            .border(2.dp, FlexcilAmber, CircleShape)
                            .padding(3.dp)
                    } else {
                        Modifier
                    }
                )
                .clip(CircleShape)
                .background(
                    when (appearance) {
                        ReadingAppearance.LIGHT -> Color(0xFFFFFFFF)
                        ReadingAppearance.DARK -> Color(0xFF0A0A0C)
                        ReadingAppearance.PAPER -> Color(0xFF8E8E93)
                        ReadingAppearance.SEPIA -> Color(0xFFF4ECD8)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when (appearance) {
                ReadingAppearance.LIGHT -> {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val r = size.minDimension * 0.25f
                        drawCircle(Color(0xFF1C1C1E), radius = r, style = Stroke(width = 1.6.dp.toPx()))
                        for (i in 0 until 8) {
                            val ang = i * (Math.PI / 4.0)
                            val x1 = center.x + (r * 1.45f) * cos(ang).toFloat()
                            val y1 = center.y + (r * 1.45f) * sin(ang).toFloat()
                            val x2 = center.x + (r * 1.95f) * cos(ang).toFloat()
                            val y2 = center.y + (r * 1.95f) * sin(ang).toFloat()
                            drawLine(Color(0xFF1C1C1E), Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.5.dp.toPx())
                        }
                    }
                }
                ReadingAppearance.DARK -> {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawCircle(Color.White, radius = size.minDimension * 0.38f, style = Stroke(width = 1.5.dp.toPx()))
                        drawCircle(Color(0xFF0A0A0C), radius = size.minDimension * 0.30f, center = Offset(center.x + size.width * 0.16f, center.y - size.height * 0.10f))
                    }
                }
                ReadingAppearance.PAPER -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            color = Color(0xFF545458),
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width * 0.5f, size.height)
                        )
                        drawRect(
                            color = Color(0xFFC7C7CC),
                            topLeft = Offset(size.width * 0.5f, 0f),
                            size = Size(size.width * 0.5f, size.height)
                        )
                    }
                }
                ReadingAppearance.SEPIA -> {
                    Text(
                        text = "A",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1C1C1E)
                    )
                }
            }
        }
    }
}
