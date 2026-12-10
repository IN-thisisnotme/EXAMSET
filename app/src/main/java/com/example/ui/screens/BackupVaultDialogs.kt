package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.CloudProviderType
import com.example.model.RestoreMode
import com.example.model.RestorePreview
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.MonospaceFontFamily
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
    val counts = preview.manifest.counts

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inspect & Restore Vault", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(preview.sourceLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (preview.checksumVerified) colors.greenLight else colors.redLight,
                    border = BorderStroke(0.8.dp, if (preview.checksumVerified) colors.green else colors.red),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = preview.checksumDetails,
                        fontSize = 11.5.sp,
                        color = colors.inkBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Contents Verified:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                        Text("• ${counts.papersCount} Question Sets", fontSize = 12.sp, color = colors.inkBold)
                        Text(
                            "• ${counts.notesCount} Knowledge Sets (${counts.knowledgeCoursesCount} Courses + Flashcard SRS)",
                            fontSize = 12.sp,
                            color = colors.inkBold
                        )
                        Text("• ${counts.vocabDecksCount} Vocabulary Sets (${counts.vocabWordsCount} Words + SRS & WOTD)", fontSize = 12.sp, color = colors.inkBold)
                        Text("• ${counts.foldersCount} Folders • ${counts.promptPresetsCount} AI Presets • ${counts.draftsCount} Drafts", fontSize = 12.sp, color = colors.inkBold)
                        Text("• ${counts.countdownsCount} Countdowns • ${counts.todosCount} Tasks", fontSize = 12.sp, color = colors.inkBold)
                        Text("• ${counts.attemptsCount} Test Attempts • ${counts.analyticsDaysCount} Study Days", fontSize = 12.sp, color = colors.inkBold)
                        if (counts.studyDocumentsCount > 0 || counts.documentAnnotationsCount > 0) {
                            Text(
                                "• ${counts.studyDocumentsCount} Study Documents (${counts.documentAnnotationsCount} Annotated Pages)",
                                fontSize = 12.sp,
                                color = colors.inkBold
                            )
                        }
                        if (counts.hasBrainLabData || counts.hasAppSettings) {
                            Text(
                                text = "• " + listOfNotNull(
                                    "Theme & App Preferences".takeIf { counts.hasAppSettings },
                                    "Brain Lab Stats & Settings".takeIf { counts.hasBrainLabData }
                                ).joinToString(" + "),
                                fontSize = 12.sp,
                                color = colors.inkBold
                            )
                        }
                    }
                }

                Text("Choose Restore Mode:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                RestoreMode.entries.forEach { mode ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedMode == mode) colors.tealLight.copy(alpha = 0.45f) else colors.surface,
                        border = BorderStroke(1.dp, if (selectedMode == mode) colors.teal else colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = mode }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.teal)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(mode.label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                                Text(mode.subtitle, fontSize = 11.sp, color = colors.inkMuted, lineHeight = 15.sp)
                            }
                        }
                    }
                }

                if (selectedMode == RestoreMode.SMART_MERGE && counts.hasAppSettings) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(0.8.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mergeAppSettings = !mergeAppSettings }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = mergeAppSettings,
                                onCheckedChange = { mergeAppSettings = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.teal)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync Theme, Typography, Prompt Drafts & Preferences",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkBold
                                )
                                Text(
                                    text = "Disable to keep this device's local theme & font scale while merging library data.",
                                    fontSize = 10.5.sp,
                                    color = colors.inkMuted,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            var showUnverifiedConfirm by remember { mutableStateOf(false) }
            Button(
                onClick = {
                    val effectiveSettings = if (selectedMode == RestoreMode.FULL_REPLACE) true else mergeAppSettings
                    if (preview.checksumVerified) {
                        onConfirmRestore(selectedMode, effectiveSettings)
                    } else {
                        showUnverifiedConfirm = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (preview.checksumVerified) colors.teal else colors.red
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    if (preview.checksumVerified) "Restore Now" else "Restore Unverified Archive",
                    fontWeight = FontWeight.Bold
                )
            }
            if (showUnverifiedConfirm) {
                AlertDialog(
                    onDismissRequest = { showUnverifiedConfirm = false },
                    title = { Text("Confirm Unverified Restore?", fontWeight = FontWeight.Bold, color = colors.red) },
                    text = {
                        Text(
                            text = "This archive failed integrity verification (${preview.checksumDetails}). Restoring may import incomplete or corrupted records. Continue anyway?",
                            fontSize = 12.5.sp,
                            color = colors.inkBold
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showUnverifiedConfirm = false
                                val effectiveSettings = if (selectedMode == RestoreMode.FULL_REPLACE) true else mergeAppSettings
                                onConfirmRestore(selectedMode, effectiveSettings)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.red),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Yes, Restore Anyway", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showUnverifiedConfirm = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Go Back")
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${provider.displayName} OAuth Setup", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (provider == CloudProviderType.GOOGLE_DRIVE) {
                        "Create an Android OAuth Client ID in Google Cloud Console with the Package Name below, enable Custom URI Scheme, and enable Google Drive API (scope: drive.file)."
                    } else {
                        "Register a Mobile / Public Client app in Microsoft Entra ID with the Redirect URI below (scope: Files.ReadWrite.AppFolder)."
                    },
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )

                // Package Name copy row
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Android Package Name:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                            Text(
                                text = BuildConfig.APPLICATION_ID,
                                fontSize = 11.sp,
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
                }

                // Redirect URI copy row
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Redirect URI:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.inkMuted)
                            Text(
                                text = CloudBackupClients.REDIRECT_URI,
                                fontSize = 11.sp,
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

                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("OAuth Client ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(clientId.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
