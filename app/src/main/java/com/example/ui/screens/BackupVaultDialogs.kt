package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
// [DEPRECATED 2026-12-16] Reason: Vault restore and cloud OAuth dialogs restyled to native iOS sheets, action sheets, and iOS form rows. Restore if: Material3 AlertDialog styling is restored.
// import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
// import androidx.compose.material3.Checkbox
// import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// import androidx.compose.material3.OutlinedTextField
// import androidx.compose.material3.RadioButton
// import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
// import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.CloudProviderType
import com.example.model.RestoreMode
import com.example.model.RestorePreview
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosCheckmarkRow
import com.example.ui.components.IosGreenSwitch
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.theme.contrastOn
import com.example.util.CloudBackupClients

@Composable
fun RestorePreviewDialog(
    preview: RestorePreview,
    onDismiss: () -> Unit,
    onConfirmRestore: (RestoreMode, Boolean) -> Unit
) {
    val colors = ExamTheme.colors
    var selectedMode by remember { mutableStateOf(RestoreMode.SMART_MERGE) }
    var mergeAppSettings by remember { mutableStateOf(true) }
    var showUnverifiedConfirm by remember { mutableStateOf(false) }
    val counts = preview.manifest.counts

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        maxWidth = 560.dp,
        maxHeightFraction = 0.90f
    ) {
        IosSheetHeader(
            title = "Inspect & Restore Vault",
            onClose = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(preview.sourceLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.inkBold)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (preview.checksumVerified) colors.greenLight else colors.redLight,
                border = BorderStroke(0.6.dp, if (preview.checksumVerified) colors.green else colors.red),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = preview.checksumDetails,
                    fontSize = 12.sp,
                    color = colors.inkBold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            IosInsetGroupCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("CONTENTS VERIFIED", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.inkMuted)
                    Text("• ${counts.papersCount} Question Sets", fontSize = 12.5.sp, color = colors.inkBold)
                    Text(
                        "• ${counts.notesCount} Knowledge Sets (${counts.knowledgeCoursesCount} Courses + Flashcard SRS)",
                        fontSize = 12.5.sp,
                        color = colors.inkBold
                    )
                    Text("• ${counts.vocabDecksCount} Vocabulary Sets (${counts.vocabWordsCount} Words + SRS & WOTD)", fontSize = 12.5.sp, color = colors.inkBold)
                    Text("• ${counts.foldersCount} Folders • ${counts.promptPresetsCount} AI Presets • ${counts.draftsCount} Drafts", fontSize = 12.5.sp, color = colors.inkBold)
                    Text("• ${counts.countdownsCount} Countdowns • ${counts.todosCount} Tasks", fontSize = 12.5.sp, color = colors.inkBold)
                    Text("• ${counts.attemptsCount} Test Attempts • ${counts.analyticsDaysCount} Study Days", fontSize = 12.5.sp, color = colors.inkBold)
                    if (counts.studyDocumentsCount > 0 || counts.documentAnnotationsCount > 0) {
                        Text(
                            "• ${counts.studyDocumentsCount} Study Documents (${counts.documentAnnotationsCount} Annotated Pages)",
                            fontSize = 12.5.sp,
                            color = colors.inkBold
                        )
                    }
                    if (counts.hasBrainLabData || counts.hasAppSettings) {
                        Text(
                            text = "• " + listOfNotNull(
                                "Theme & App Preferences".takeIf { counts.hasAppSettings },
                                "Brain Lab Stats & Settings".takeIf { counts.hasBrainLabData }
                            ).joinToString(" + "),
                            fontSize = 12.5.sp,
                            color = colors.inkBold
                        )
                    }
                }
            }

            Text("RESTORE MODE", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.inkMuted, modifier = Modifier.padding(start = 4.dp))
            IosInsetGroupCard {
                RestoreMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) IosHairlineDivider(startIndent = 14.dp)
                    IosCheckmarkRow(
                        title = mode.label,
                        subtitle = mode.subtitle,
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode }
                    )
                }
            }

            if (selectedMode == RestoreMode.SMART_MERGE && counts.hasAppSettings) {
                IosInsetGroupCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mergeAppSettings = !mergeAppSettings },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Sync Theme, Typography, Prompt Drafts & Preferences",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkBold
                            )
                            Text(
                                text = "Disable to keep this device's local theme & font scale while merging library data.",
                                fontSize = 11.sp,
                                color = colors.inkMuted,
                                lineHeight = 14.sp
                            )
                        }
                        IosGreenSwitch(
                            checked = mergeAppSettings,
                            onCheckedChange = { mergeAppSettings = it }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val effectiveSettings = if (selectedMode == RestoreMode.FULL_REPLACE) true else mergeAppSettings
                    if (preview.checksumVerified) {
                        onConfirmRestore(selectedMode, effectiveSettings)
                    } else {
                        showUnverifiedConfirm = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (preview.checksumVerified) colors.teal else colors.red,
                    contentColor = contrastOn(if (preview.checksumVerified) colors.teal else colors.red)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    if (preview.checksumVerified) "Restore Now" else "Restore Unverified Archive",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showUnverifiedConfirm) {
        IosActionSheetDialog(
            title = "Confirm Unverified Restore?",
            message = "This archive failed integrity verification (${preview.checksumDetails}). Restoring may import incomplete or corrupted records. Continue anyway?",
            actions = listOf(
                IosActionSheetOption(
                    label = "Yes, Restore Anyway",
                    isDestructive = true,
                    onClick = {
                        showUnverifiedConfirm = false
                        val effectiveSettings = if (selectedMode == RestoreMode.FULL_REPLACE) true else mergeAppSettings
                        onConfirmRestore(selectedMode, effectiveSettings)
                    }
                )
            ),
            cancelLabel = "Go Back",
            onDismiss = { showUnverifiedConfirm = false }
        )
    }
}

@Composable
internal fun CloudClientIdConfigDialog(
    provider: CloudProviderType,
    initialClientId: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExamTheme.colors
    val context = LocalContext.current
    var clientId by remember { mutableStateOf(initialClientId) }

    fun copyValue(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    IosBottomSheetDialog(
        onDismissRequest = onDismiss,
        maxWidth = 540.dp
    ) {
        IosSheetHeader(
            title = "${provider.displayName} OAuth Setup",
            doneLabel = "Save",
            onDone = { onSave(clientId.trim()) },
            onClose = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (provider == CloudProviderType.GOOGLE_DRIVE) {
                    "Create an Android OAuth Client ID in Google Cloud Console with the Package Name below, enable Custom URI Scheme, and enable Google Drive API (scope: drive.file)."
                } else {
                    "Register a Mobile / Public Client app in Microsoft Entra ID with the Redirect URI below (scope: Files.ReadWrite.AppFolder)."
                },
                fontSize = 12.5.sp,
                color = colors.inkMuted
            )

            IosInsetGroupCard {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Android Package Name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.inkMuted)
                        Text(
                            text = BuildConfig.APPLICATION_ID,
                            fontSize = 11.5.sp,
                            fontFamily = MonospaceFontFamily,
                            color = colors.inkBold
                        )
                    }
                    IconButton(
                        onClick = { copyValue("Package Name", BuildConfig.APPLICATION_ID) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Package Name", modifier = Modifier.size(16.dp))
                    }
                }
                IosHairlineDivider(startIndent = 14.dp)
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Redirect URI", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.inkMuted)
                        Text(
                            text = CloudBackupClients.REDIRECT_URI,
                            fontSize = 11.5.sp,
                            fontFamily = MonospaceFontFamily,
                            color = colors.inkBold
                        )
                    }
                    IconButton(
                        onClick = { copyValue("Redirect URI", CloudBackupClients.REDIRECT_URI) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Redirect URI", modifier = Modifier.size(16.dp))
                    }
                }
            }

            IosInsetGroupCard(contentPadding = PaddingValues(14.dp)) {
                IosTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = "OAuth Client ID",
                    placeholder = "Paste client ID"
                )
            }
        }
    }
}
