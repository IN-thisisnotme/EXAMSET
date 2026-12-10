package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.contrastOn
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocRenderDiagnostic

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
    val tokens = ExamTheme.tokens
    val accentColor = when (diagnostic.kind) {
        StudyDocDiagnosticKind.PASSWORD_REQUIRED,
        StudyDocDiagnosticKind.BAD_PASSWORD,
        StudyDocDiagnosticKind.UNSUPPORTED_ENCRYPTION -> colors.amber
        else -> colors.red
    }

    Surface(
        shape = RoundedCornerShape(tokens.cardRadius),
        color = colors.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .widthIn(max = 460.dp)
            .padding(16.dp)
            .testTag("pdf_diagnostic_card_$pageTagSuffix")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.pillRadius),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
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
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildString {
                            append(diagnostic.kind.badgeLabel)
                            diagnostic.pageNumber?.let { append(" • PAGE ${it + 1}") }
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                }
            }

            Text(
                text = diagnostic.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBold,
                textAlign = TextAlign.Center
            )

            Text(
                text = diagnostic.message,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.inkBold,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(tokens.controlRadius),
                color = colors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = diagnostic.platformHint,
                    fontSize = 11.sp,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (diagnostic.isUnlockable && onUnlockDocument != null) {
                    Button(
                        onClick = onUnlockDocument,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.amber,
                            contentColor = contrastOn(colors.amber)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_diagnostic_unlock_btn_$pageTagSuffix")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock PDF", fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (diagnostic.canRetry) {
                    OutlinedButton(
                        onClick = onRetryRender,
                        border = BorderStroke(1.dp, colors.teal),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_diagnostic_retry_btn_$pageTagSuffix")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Page Render", fontWeight = FontWeight.Bold, color = colors.inkBold)
                    }
                }
            }
        }
    }
}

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
    val tokens = ExamTheme.tokens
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
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        if (syncSystemBarsForReader) {
            SyncPdfDialogSystemBars(enabled = true)
        }
        Surface(
            shape = RoundedCornerShape(tokens.dialogRadius),
            color = colors.surface,
            border = BorderStroke(1.dp, if (isBadPassword) colors.red else colors.border),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp)
                .testTag("${tagPrefix}_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Encrypted PDF",
                        tint = colors.amber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }

                Text(
                    text = documentName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkBold
                )

                Text(
                    text = message,
                    fontSize = 12.sp,
                    color = if (isBadPassword) colors.red else colors.inkMuted
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Document password") },
                    singleLine = true,
                    isError = isBadPassword,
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
                    trailingIcon = {
                        IconButton(
                            onClick = { revealPassword = !revealPassword },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("${tagPrefix}_visibility_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (revealPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (revealPassword) "Hide password" else "Show password",
                                tint = colors.inkMuted
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${tagPrefix}_input")
                )

                Text(
                    text = "Kept in memory for this active session only — never saved to disk or logs.",
                    fontSize = 10.5.sp,
                    color = colors.inkMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = cancelAndClear,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${tagPrefix}_cancel_btn")
                    ) {
                        Text("Cancel", color = colors.inkMuted)
                    }
                    Button(
                        onClick = submitAndClear,
                        enabled = passwordInput.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${tagPrefix}_submit_btn")
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                    }
                }
            }
        }
    }
}
