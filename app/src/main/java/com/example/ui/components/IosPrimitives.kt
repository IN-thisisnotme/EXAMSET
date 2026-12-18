package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn

private val IosSemanticSwitchGreen = Color(0xFF34C759)

@Immutable
data class IosActionSheetOption(
    val label: String,
    val isDestructive: Boolean = false,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Shared native iOS-style modal bottom sheet backed by an edge-to-edge [Dialog] window
 * so IME, navigation-bar, and cutout insets behave consistently across Android OEMs.
 */
@Composable
fun IosBottomSheetDialog(
    onDismissRequest: () -> Unit,
    sheetTestTag: String? = null,
    immersiveSystemBars: Boolean = false,
    maxWidth: Dp = 560.dp,
    maxHeightFraction: Float = 0.88f,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ExamTheme.colors
    // iOS-style presentation: sheet rises from the bottom edge with a spring-like curve, scrim fades in,
    // and scrim tap / back slides it back down before the caller's dismiss callback runs.
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    LaunchedEffect(visibleState.currentState, visibleState.targetState) {
        if (!visibleState.targetState && !visibleState.currentState) currentOnDismiss()
    }
    val requestDismiss: () -> Unit = { visibleState.targetState = false }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (visibleState.targetState) 0.48f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "ios_sheet_scrim"
    )
    Dialog(
        onDismissRequest = requestDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        SyncImmersiveDialogSystemBars(enabled = immersiveSystemBars)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = requestDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isWide = this.maxWidth >= 600.dp
            val isLandscape = this.maxWidth > this.maxHeight
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val stableNavBottom = if (immersiveSystemBars) {
                0.dp
            } else {
                rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
            }
            val minGestureFloor = if (immersiveSystemBars) 12.dp else 28.dp
            val sheetBottomInset = if (imeBottomDp > 0.dp) {
                0.dp
            } else {
                maxOf(composeNavBottom, stableNavBottom, minGestureFloor)
            }
            val composeTopInset = maxOf(
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            )
            val topSafeInset = if (immersiveSystemBars) {
                composeTopInset
            } else {
                maxOf(composeTopInset, rememberStableSafeDrawingTopDp(isLandscape = isLandscape))
            }
            // [DEPRECATED 2026-12-16] Reason: Uncapped maxHeight * maxHeightFraction could overlap the status bar or display cutout on compact/landscape windows. Restore if: reverting to raw fraction sizing.
            // val sheetMaxHeight = (maxHeight * maxHeightFraction).coerceAtLeast(300.dp)
            val availableSheetHeight = (maxHeight - topSafeInset - 12.dp).coerceAtLeast(220.dp)
            val sheetMaxHeight = minOf(maxHeight * maxHeightFraction, availableSheetHeight)
            val sheetShape = if (isWide) {
                RoundedCornerShape(26.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed to 0dp inside Dialog windows on gesture-nav/HyperOS. Replaced with decorView-backed sheetBottomInset. Restore if: reverting to raw navigationBarsPadding.
            // val outerBottomPadding = if (isWide) 24.dp else 0.dp
            val outerBottomPadding = if (isWide) maxOf(24.dp, sheetBottomInset + 12.dp) else 0.dp
            val innerBottomPadding = if (isWide) 0.dp else sheetBottomInset
            val sheetBg = if (colors.isDark) colors.background else colors.background

            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(
                    animationSpec = tween(durationMillis = 380, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f))
                ) { fullHeight -> fullHeight },
                exit = slideOutVertically(
                    animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))
                ) { fullHeight -> fullHeight }
            ) {
                Surface(
                    shape = sheetShape,
                    color = sheetBg,
                    contentColor = colors.inkBold,
                    border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.6f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .padding(bottom = outerBottomPadding)
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .heightIn(max = sheetMaxHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .let { if (!sheetTestTag.isNullOrBlank()) it.testTag(sheetTestTag) else it }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed to 0dp inside Dialog windows; replaced with decorView-backed innerBottomPadding. Restore if: reverting to raw navigationBarsPadding.
                            // .navigationBarsPadding(),
                            .padding(bottom = innerBottomPadding),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Native iOS sheet navigation header with 36x4dp grabber, centered title,
 * optional trailing "Done" label and/or circular close pill (48dp touch area).
 */
@Composable
fun IosSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    doneLabel: String? = null,
    onDone: (() -> Unit)? = null,
    doneTestTag: String? = null,
    closeTestTag: String? = null,
    showClosePill: Boolean = onDone == null,
    showDivider: Boolean = true,
    leadingAction: (@Composable () -> Unit)? = null
) {
    val colors = ExamTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 2.dp)
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(colors.muted.copy(alpha = 0.36f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            if (leadingAction != null) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    leadingAction()
                }
            }

            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 64.dp)
            )

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (doneLabel != null && onDone != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .widthIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onDone)
                            .padding(horizontal = 12.dp)
                            .semantics { contentDescription = doneLabel }
                            .let { if (!doneTestTag.isNullOrBlank()) it.testTag(doneTestTag) else it }
                    ) {
                        Text(
                            text = doneLabel,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.teal
                        )
                    }
                }
                if (showClosePill) {
                    IosCircularIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close",
                        onClick = onClose,
                        modifier = if (!closeTestTag.isNullOrBlank()) Modifier.testTag(closeTestTag) else Modifier
                    )
                }
            }
        }
        if (showDivider) {
            IosHairlineDivider()
        }
    }
}

@Composable
fun IosCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    circleSize: Dp = 32.dp,
    iconSize: Dp = 17.dp
) {
    val colors = ExamTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(circleSize)
                .clip(CircleShape)
                .background(colors.surfaceVariant.copy(alpha = 0.85f))
                .border(0.6.dp, colors.border.copy(alpha = 0.55f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: colors.inkBold,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Native iOS inset grouped surface card (`16.dp` radius, subtle `0.6.dp` hairline border).
 */
@Composable
fun IosInsetGroupCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ExamTheme.colors
    val cardColor = containerColor ?: if (colors.isDark) colors.surfaceElevated else colors.surface
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardColor,
        contentColor = colors.inkBold,
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.55f)),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun IosHairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp
) {
    val colors = ExamTheme.colors
    HorizontalDivider(
        modifier = if (startIndent > 0.dp) modifier.padding(start = startIndent) else modifier,
        thickness = 0.6.dp,
        color = colors.border.copy(alpha = 0.55f)
    )
}

@Composable
fun IosGreenSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = IosSemanticSwitchGreen,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (colors.isDark) colors.surfaceVariant else colors.muted.copy(alpha = 0.55f),
            uncheckedBorderColor = colors.border
        ),
        modifier = modifier
    )
}

@Composable
fun IosGroupNavigationRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    iconTint: Color? = null,
    selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val resolvedTint = iconTint ?: if (selected) colors.teal else colors.inkBold
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) colors.tealLight.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(resolvedTint.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.inkBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.tealLight
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.muted.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Native iOS bottom Action Sheet with grouped title/message + action stack
 * and a separated bold Cancel pill.
 */
@Composable
fun IosActionSheetDialog(
    title: String,
    message: String,
    actions: List<IosActionSheetOption>,
    cancelLabel: String = "Cancel",
    onDismiss: () -> Unit,
    immersiveSystemBars: Boolean = false,
    cancelTestTag: String? = null
) {
    val colors = ExamTheme.colors
    val sheetSurface = if (colors.isDark) colors.surfaceElevated else colors.surface
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        SyncImmersiveDialogSystemBars(enabled = immersiveSystemBars)
        val density = LocalDensity.current
        val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val stableNavBottom = if (immersiveSystemBars) {
            0.dp
        } else {
            rememberStableSafeDrawingBottomDp()
        }
        val minGestureFloor = if (immersiveSystemBars) 12.dp else 28.dp
        val actionSheetBottomInset = if (imeBottomDp > 0.dp) {
            0.dp
        } else {
            maxOf(composeNavBottom, stableNavBottom, minGestureFloor)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed to 0dp inside Dialog windows; replaced with decorView-backed actionSheetBottomInset. Restore if: reverting to raw navigationBarsPadding.
                // .navigationBarsPadding()
                // .padding(horizontal = 12.dp, vertical = 14.dp),
                .padding(
                    start = 12.dp,
                    top = 14.dp,
                    end = 12.dp,
                    bottom = 14.dp + actionSheetBottomInset
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = sheetSurface,
                    border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.55f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = message,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        actions.forEach { option ->
                            IosHairlineDivider()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Button, onClick = option.onClick)
                                    .padding(horizontal = 16.dp)
                                    .let {
                                        if (!option.testTag.isNullOrBlank()) it.testTag(option.testTag) else it
                                    }
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (option.isDestructive) colors.red else colors.teal
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    color = sheetSurface,
                    border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.55f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .let { if (!cancelTestTag.isNullOrBlank()) it.testTag(cancelTestTag) else it }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cancelLabel,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.teal
                        )
                    }
                }
            }
        }
    }
}


/**
 * Native iOS centered alert: rounded 14dp panel, centered title/message, optional content slot
 * (e.g. [IosTextField]) and a hairline-separated button row (regular cancel, semibold confirm).
 */
@Composable
fun IosAlertDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    confirmEnabled: Boolean = true,
    confirmDestructive: Boolean = false,
    confirmTestTag: String? = null,
    dismissLabel: String? = "Cancel",
    onDismiss: (() -> Unit)? = null,
    dismissTestTag: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = ExamTheme.colors
    val panel = if (colors.isDark) colors.surfaceElevated else colors.surface
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val density = LocalDensity.current
        val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val alertTopInset = maxOf(
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            rememberStableSafeDrawingTopDp()
        )
        val alertBottomInset = if (imeBottomDp > 0.dp) {
            0.dp
        } else {
            maxOf(
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                rememberStableSafeDrawingBottomDp(),
                24.dp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .imePadding()
                // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed to 0dp inside Dialog windows; replaced with decorView-backed top/bottom safe insets. Restore if: reverting to raw navigationBarsPadding.
                // .navigationBarsPadding()
                // .padding(horizontal = 24.dp, vertical = 24.dp),
                .padding(
                    start = 24.dp,
                    top = maxOf(24.dp, alertTopInset + 12.dp),
                    end = 24.dp,
                    bottom = maxOf(24.dp, alertBottomInset + 12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = panel,
                contentColor = colors.inkBold,
                border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.45f)),
                shadowElevation = 18.dp,
                modifier = modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold,
                            textAlign = TextAlign.Center
                        )
                        if (!message.isNullOrBlank()) {
                            Text(
                                text = message,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (content != null) {
                            content()
                        }
                    }
                    IosHairlineDivider()
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        if (dismissLabel != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clickable(role = Role.Button, onClick = onDismiss ?: onDismissRequest)
                                    .let { if (!dismissTestTag.isNullOrBlank()) it.testTag(dismissTestTag) else it }
                            ) {
                                Text(text = dismissLabel, fontSize = 17.sp, color = colors.teal)
                            }
                            Box(
                                modifier = Modifier
                                    .width(0.6.dp)
                                    .fillMaxHeight()
                                    .background(colors.border.copy(alpha = 0.55f))
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .clickable(enabled = confirmEnabled, role = Role.Button, onClick = onConfirm)
                                .let { if (!confirmTestTag.isNullOrBlank()) it.testTag(confirmTestTag) else it }
                        ) {
                            Text(
                                text = confirmLabel,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    !confirmEnabled -> colors.muted.copy(alpha = 0.6f)
                                    confirmDestructive -> colors.red
                                    else -> colors.teal
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * iOS-style text field: optional small caption label above, filled 10dp well, 16sp text, teal caret,
 * optional leading/trailing slots (search glyph, clear button). [modifier] is applied to the editable
 * node so test tags and focus behave exactly as with the previous Material field.
 */
@Composable
fun IosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    minHeight: Dp = 44.dp,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = ExamTheme.colors
    val resolvedMinHeight = if (!singleLine && minLines > 1) (minLines * 22 + 20).dp else minHeight
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = colors.inkMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = TextStyle(fontSize = 16.sp, color = if (enabled) colors.inkBold else colors.inkMuted),
            cursorBrush = SolidColor(colors.teal),
            modifier = modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = resolvedMinHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (colors.isDark) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (leading != null) leading()
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                fontSize = 16.sp,
                                color = colors.inkMuted.copy(alpha = 0.8f),
                                maxLines = if (singleLine) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                    if (trailing != null) trailing()
                }
            }
        )
    }
}

/**
 * iOS segmented control: inset track, raised selected thumb, 32dp height.
 */
@Composable
fun <T> IosSegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
    testTagFor: ((T) -> String?)? = null
) {
    val colors = ExamTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.9f else 0.75f))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val tag = testTagFor?.invoke(option)
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isSelected) (if (colors.isDark) colors.surfaceElevated else colors.surface) else Color.Transparent,
                shadowElevation = if (isSelected) 1.5.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .let { if (!tag.isNullOrBlank()) it.testTag(tag) else it }
                    .semantics { contentDescription = label(option) }
                    .clickable(role = Role.Tab, onClick = { onSelect(option) })
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                    Text(
                        text = label(option),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = colors.inkBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * iOS selection row: title with trailing teal checkmark when selected (replaces RadioButton rows).
 */
@Composable
fun IosCheckmarkRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = ExamTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, fontSize = 16.sp, color = colors.inkBold)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, fontSize = 12.5.sp, color = colors.inkMuted)
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = colors.teal,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}


/**
 * iOS capsule filter pill (replaces Material FilterChip): tinted capsule when selected,
 * quiet filled capsule otherwise. Semantic tints may be passed per pill.
 */
@Composable
fun IosFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color? = null,
    selectedContentColor: Color? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
    leadingIcon: ImageVector? = null
) {
    val colors = ExamTheme.colors
    val container = if (selected) (selectedContainerColor ?: colors.tealLight) else colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.9f else 0.7f)
    val content = if (selected) (selectedContentColor ?: colors.tealDark) else colors.inkBold
    Surface(
        shape = CircleShape,
        color = container,
        modifier = modifier
            .heightIn(min = 36.dp)
            .semantics { contentDescription = label }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(imageVector = leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = content,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}


/**
 * iOS "tinted" button (replaces OutlinedButton): borderless 12dp tinted fill, 44dp minimum height.
 * Pass [contentColor] = red for destructive, an ink colour for neutral (gray) style; default is teal.
 */
@Composable
fun IosTintedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = ExamTheme.colors
    val tint = contentColor ?: colors.teal
    val isNeutral = contentColor != null && contentColor != colors.teal && contentColor != colors.red
    val container = if (isNeutral) colors.surfaceVariant.copy(alpha = 0.85f) else tint.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = container,
        contentColor = if (enabled) tint else tint.copy(alpha = 0.4f),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            content = content
        )
    }
}

/**
 * iOS primary filled button: 12dp rounded pill-rect, 48dp minimum touch height,
 * luminance-safe [contrastOn] foreground unless [contentColor] is explicitly provided.
 */
@Composable
fun IosPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = ExamTheme.colors
    val bg = containerColor ?: colors.teal
    val fg = contentColor ?: contrastOn(bg)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) bg else bg.copy(alpha = 0.4f),
        contentColor = if (enabled) fg else fg.copy(alpha = 0.7f),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            content = content
        )
    }
}

@Immutable
data class IosPickerOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false
)

/**
 * Native iOS bottom sheet option picker (replaces anchored Material DropdownMenus for actions/pickers).
 */
@Composable
fun <T> IosOptionSheetDialog(
    title: String,
    options: List<IosPickerOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    sheetTestTag: String? = null
) {
    val colors = ExamTheme.colors
    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        sheetTestTag = sheetTestTag,
        maxWidth = 500.dp,
        maxHeightFraction = 0.80f
    ) {
        IosSheetHeader(title = title, onClose = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IosInsetGroupCard {
                options.forEachIndexed { index, option ->
                    if (index > 0) {
                        IosHairlineDivider(startIndent = if (option.icon != null) 48.dp else 14.dp)
                    }
                    val isSelected = selectedValue != null && option.value == selectedValue
                    val rowTint = if (option.isDestructive) colors.red else colors.teal
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable(role = Role.Button) {
                                onSelect(option.value)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = rowTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.title,
                                fontSize = 15.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (option.isDestructive) colors.red else colors.inkBold
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Text(
                                    text = option.subtitle,
                                    fontSize = 12.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = colors.teal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
