package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
// [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed inside Dialog windows; replaced with decorView-backed safe floor. Restore if: reverting to raw navigationBarsPadding.
// import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// [DEPRECATED 2026-12-16] Reason: Password input restyled to dark iOS charcoal filled BasicTextField well. Restore if: Material3 OutlinedTextField is restored.
// import androidx.compose.material3.OutlinedTextField
// import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.rememberStableSafeDrawingBottomDp
import com.example.ui.components.rememberStableSafeDrawingTopDp
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.ui.theme.resolvePdfAnnotationUiTokens
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocRenderDiagnostic

/**
 * Chunk 4B-1c / 4B-2e Native iOS Page Diagnostic Alert Card:
 * Rounded grouped surface (18dp), subtle hairline border, tinted icon pill,
 * inset hint container, and high-contrast pill CTA buttons (>= 48dp touch targets).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfPageDiagnosticCard(
    diagnostic: StudyDocRenderDiagnostic,
    pageTagSuffix: String,
    onRetryRender: () -> Unit,
    onUnlockDocument: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val uiTokens = remember(colors.isDark) { resolvePdfAnnotationUiTokens(isLight = !colors.isDark) }
    val isAuthError = when (diagnostic.kind) {
        StudyDocDiagnosticKind.PASSWORD_REQUIRED,
        StudyDocDiagnosticKind.BAD_PASSWORD,
        StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION -> true
        else -> false
    }
    val accentColor = if (isAuthError) uiTokens.amberAccent else uiTokens.danger

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = uiTokens.sheetSurface,
        contentColor = uiTokens.textPrimary,
        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.48f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 440.dp)
            .padding(16.dp)
            .testTag("pdf_diagnostic_card_$pageTagSuffix")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (diagnostic.isUnlockable) Icons.Default.Lock else Icons.Default.ErrorOutline,
                        contentDescription = diagnostic.kind.badgeLabel,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            append(diagnostic.kind.badgeLabel)
                            diagnostic.pageNumber?.let { append(" · P${it + 1}") }
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            }

            Text(
                text = diagnostic.title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = uiTokens.textPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = diagnostic.message,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal,
                color = uiTokens.textSecondary,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = uiTokens.tileSurface,
                border = BorderStroke(0.6.dp, uiTokens.divider.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = diagnostic.platformHint,
                    fontSize = 11.sp,
                    color = uiTokens.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                if (diagnostic.isUnlockable && onUnlockDocument != null) {
                    Button(
                        onClick = onUnlockDocument,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = uiTokens.amberAccent,
                            contentColor = contrastOn(uiTokens.amberAccent)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_diagnostic_unlock_btn_$pageTagSuffix")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock PDF", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (diagnostic.canRetry) {
                    Button(
                        onClick = onRetryRender,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = uiTokens.tileSurface,
                            contentColor = uiTokens.textPrimary
                        ),
                        border = BorderStroke(0.6.dp, uiTokens.border.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_diagnostic_retry_btn_$pageTagSuffix")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = uiTokens.amberAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", fontWeight = FontWeight.SemiBold, color = uiTokens.textPrimary)
                    }
                }
            }
        }
    }
}

/**
 * Chunk 4B-1c / 4B-2e Native iOS Password Unlock Sheet:
 * - Adaptive 28dp bottom sheet on phones / 26dp centered modal sheet on wide screens.
 * - Centered 36x5 grabber, centered title, circular close pill, inset document & error card.
 * - Preserves ephemeral in-memory password clearing on submit, retry (`attemptNonce`), and cancel.
 */
@Composable
internal fun PdfPasswordUnlockDialog(
    title: String,
    documentName: String,
    message: String,
    isBadPassword: Boolean,
    confirmLabel: String,
    attemptNonce: Long,
    syncSystemBarsForReader: Boolean,
    tagPrefix: String,
    onSubmitPassword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val uiTokens = remember(colors.isDark) { resolvePdfAnnotationUiTokens(isLight = !colors.isDark) }
    var passwordInput by remember(documentName, message, attemptNonce) { mutableStateOf("") }
    var revealPassword by remember(documentName, attemptNonce) { mutableStateOf(false) }

    val submitAndClear: () -> Unit = {
        val candidate = passwordInput
        passwordInput = ""
        revealPassword = false
        if (candidate.isNotEmpty()) {
            onSubmitPassword(candidate)
        }
    }

    val cancelAndClear: () -> Unit = {
        passwordInput = ""
        revealPassword = false
        onDismiss()
    }

    Dialog(
        onDismissRequest = cancelAndClear,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        if (syncSystemBarsForReader) {
            SyncPdfDialogSystemBars(enabled = true)
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = cancelAndClear
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val isWide = maxWidth >= 600.dp
            val isLandscape = maxWidth > maxHeight
            val density = LocalDensity.current
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
            val composeNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val stableNavBottom = if (syncSystemBarsForReader) 0.dp else rememberStableSafeDrawingBottomDp(isLandscape = isLandscape)
            val minGestureFloor = if (syncSystemBarsForReader) 12.dp else 28.dp
            val sheetBottomInset = if (imeBottomDp > 0.dp) 0.dp else maxOf(composeNavBottom, stableNavBottom, minGestureFloor)
            val composeTopInset = maxOf(
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
            )
            val topSafeInset = if (syncSystemBarsForReader) {
                composeTopInset
            } else {
                maxOf(composeTopInset, rememberStableSafeDrawingTopDp(isLandscape = isLandscape))
            }
            val availableSheetHeight = (maxHeight - topSafeInset - 12.dp).coerceAtLeast(220.dp)
            val sheetMaxHeight = minOf(maxHeight * 0.88f, availableSheetHeight)
            val sheetShape = if (isWide) {
                RoundedCornerShape(26.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            }
            // [DEPRECATED 2026-12-16] Reason: Raw .navigationBarsPadding() collapsed inside Dialog windows; replaced with decorView-backed top/bottom safe insets. Restore if: reverting to raw navigationBarsPadding.
            // val outerBottomPadding = if (isWide) 24.dp else 0.dp
            val outerBottomPadding = if (isWide) maxOf(24.dp, sheetBottomInset + 12.dp) else 0.dp
            val innerBottomPadding = if (isWide) 0.dp else sheetBottomInset

            Surface(
                shape = sheetShape,
                color = uiTokens.sheetSurface,
                contentColor = uiTokens.textPrimary,
                border = BorderStroke(
                    width = 0.6.dp,
                    color = if (isBadPassword) uiTokens.danger.copy(alpha = 0.65f) else uiTokens.border.copy(alpha = 0.65f)
                ),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .padding(bottom = outerBottomPadding)
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("${tagPrefix}_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // .navigationBarsPadding()
                        .padding(bottom = innerBottomPadding)
                ) {
                    // iOS Sheet Grabber + Centered Title + Circular Close Pill
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(width = 36.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(uiTokens.textSecondary.copy(alpha = 0.38f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = uiTokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 48.dp)
                            )
                            IconButton(
                                onClick = cancelAndClear,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(48.dp)
                                    .testTag("${tagPrefix}_close_btn")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(uiTokens.tileSurface)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cancel password unlock",
                                        tint = uiTokens.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = uiTokens.divider.copy(alpha = 0.45f))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inset Grouped Document + Status Block
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = uiTokens.tileSurface,
                            border = BorderStroke(
                                width = 0.6.dp,
                                color = if (isBadPassword) uiTokens.danger.copy(alpha = 0.55f) else uiTokens.divider.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(uiTokens.amberMutedContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Encrypted PDF",
                                            tint = uiTokens.amberAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = documentName,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = uiTokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = uiTokens.divider.copy(alpha = 0.45f)
                                )
                                Text(
                                    text = message,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isBadPassword) FontWeight.Medium else FontWeight.Normal,
                                    color = if (isBadPassword) uiTokens.danger else uiTokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        // [DEPRECATED 2026-12-16] Reason: Replaced M3 OutlinedTextField with charcoal iOS filled BasicTextField well. Restore if: OutlinedTextField styling is restored.
                        BasicTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                color = uiTokens.textPrimary
                            ),
                            cursorBrush = SolidColor(uiTokens.amberAccent),
                            visualTransformation = if (revealPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (passwordInput.isNotEmpty()) {
                                        submitAndClear()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${tagPrefix}_input"),
                            decorationBox = { inner ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(uiTokens.tileSurface)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (isBadPassword) uiTokens.danger else uiTokens.divider.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(start = 14.dp, end = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (passwordInput.isEmpty()) {
                                            Text(
                                                text = "Document password",
                                                color = uiTokens.textSecondary,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        inner()
                                    }
                                    IconButton(
                                        onClick = { revealPassword = !revealPassword },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("${tagPrefix}_visibility_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (revealPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (revealPassword) "Hide password" else "Show password",
                                            tint = uiTokens.textSecondary
                                        )
                                    }
                                }
                            }
                        )

                        Text(
                            text = "Kept in memory for this active session only — never saved to disk or logs.",
                            fontSize = 11.sp,
                            color = uiTokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = cancelAndClear,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${tagPrefix}_cancel_btn")
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = uiTokens.textSecondary
                                )
                            }
                            Button(
                                onClick = submitAndClear,
                                enabled = passwordInput.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = uiTokens.amberAccent,
                                    contentColor = contrastOn(uiTokens.amberAccent),
                                    disabledContainerColor = uiTokens.tileSurface,
                                    disabledContentColor = uiTokens.textSecondary.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("${tagPrefix}_submit_btn")
                            ) {
                                Text(
                                    text = confirmLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
