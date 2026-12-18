package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.model.VocabularyCategorizationExclusion
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntry
import com.example.ui.theme.ExamColorPalette
import com.example.ui.theme.ExamTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VocabularyDiscardLockPanel(
    language: String,
    exclusions: List<VocabularyCategorizationExclusion>,
    languageDecks: List<VocabularyDeck>,
    approvedRecheckEntryIds: Set<String>,
    colors: ExamColorPalette,
    onUnlockRecheckForEntries: (Set<String>) -> Unit,
    onRemoveExclusion: (exclusionId: String) -> Unit,
    onClearAllForLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIds = remember(exclusions) { mutableStateMapOf<String, Boolean>() }
    var showRecheckPermissionGate by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var pendingUnlockExclusion by remember { mutableStateOf<VocabularyCategorizationExclusion?>(null) }

    val entryIdByWordKey = remember(languageDecks) {
        val map = mutableMapOf<String, String>()
        languageDecks.forEach { deck ->
            deck.entries.forEach { entry ->
                val wk = entry.normalizedWordKey()
                if (wk.isNotBlank() && !map.containsKey(wk)) {
                    map[wk] = entry.id
                }
            }
        }
        map
    }

    val resolvedEntryIdByExclusion = remember(exclusions, entryIdByWordKey) {
        exclusions.associate { ex ->
            val resolved = ex.entryId.takeIf { it.isNotBlank() }
                ?: entryIdByWordKey[ex.wordKey.trim().lowercase(Locale.ROOT)].orEmpty()
            ex.id to resolved
        }
    }

    val selectedRecheckEntryIds = remember(selectedIds.toMap(), resolvedEntryIdByExclusion) {
        exclusions
            .filter { selectedIds[it.id] == true }
            .mapNotNull { resolvedEntryIdByExclusion[it.id]?.takeIf { eid -> eid.isNotBlank() } }
            .toSet()
    }

    val tokens = ExamTheme.tokens
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
    ) {
        // [DEPRECATED 2026-12-01] Reason: Replaced amberLight/amber banner colors with high-contrast badgeWarningBg/badgeWarningText. Restore if: theme token mapping reverts.
        Surface(
            shape = RoundedCornerShape(tokens.cardRadius),
            color = colors.badgeWarningBg.copy(alpha = 0.65f),
            border = BorderStroke(0.9.dp, colors.amber.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = colors.badgeWarningText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Discard Exclusion Lock (${exclusions.size})",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
                Text(
                    text = "These $language words were marked uncategorizable and are skipped by future AI prompts. A1–C2 decks, SM-2 review history, and Word of the Day remain untouched. To re-evaluate any word, you must grant explicit recheck permission.",
                    fontSize = 11.5.sp,
                    color = colors.ink,
                    lineHeight = 16.sp
                )
                if (approvedRecheckEntryIds.isNotEmpty()) {
                    Text(
                        text = "Session unlock active for ${approvedRecheckEntryIds.size} word(s) — ready in AI Organizer.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.tealDark
                    )
                }
            }
        }

        if (exclusions.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp)
            ) {
                Text(
                    text = "No discarded $language words are locked.",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val allSelected = exclusions.isNotEmpty() && exclusions.all { selectedIds[it.id] == true }
                    TextButton(
                        onClick = {
                            val nextVal = !allSelected
                            exclusions.forEach { selectedIds[it.id] = nextVal }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (allSelected) "Deselect All" else "Select All (${exclusions.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.tealDark
                        )
                    }
                    TextButton(
                        onClick = { showClearAllConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Unlock All", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.red)
                    }
                }

                Button(
                    onClick = { showRecheckPermissionGate = true },
                    enabled = selectedRecheckEntryIds.isNotEmpty(),
                    shape = RoundedCornerShape(tokens.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeWarningBg,
                        contentColor = colors.badgeWarningText
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = tokens.minTouchTarget)
                        .testTag("vocab_request_recheck_button")
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Recheck Selected (${selectedRecheckEntryIds.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.spacingSm)
            ) {
                items(exclusions, key = { it.id }) { ex ->
                    val isChecked = selectedIds[ex.id] == true
                    val hasEntryMatch = resolvedEntryIdByExclusion[ex.id]?.isNotBlank() == true
                    Surface(
                        shape = RoundedCornerShape(tokens.cardRadius),
                        color = if (isChecked) colors.amberLight.copy(alpha = 0.25f) else tokens.cardContainerColor(colors),
                        border = tokens.cardBorderStroke(colors, highlighted = isChecked, highlightColor = colors.amber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedIds[ex.id] = !isChecked }
                            .testTag("vocab_discard_lock_row_${ex.wordKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { selectedIds[ex.id] = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.amber)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ex.word,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ex.recheckCount > 0) {
                                        Surface(shape = RoundedCornerShape(tokens.pillRadius), color = colors.surfaceVariant) {
                                            Text(
                                                text = "Rechecked ${ex.recheckCount}x",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.inkMuted,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (!hasEntryMatch) {
                                        Text(
                                            text = "(not in current decks)",
                                            fontSize = 10.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                                if (ex.reason.isNotBlank()) {
                                    Text(
                                        text = ex.reason,
                                        fontSize = 11.5.sp,
                                        color = colors.inkMuted,
                                        lineHeight = 15.sp
                                    )
                                }
                                Text(
                                    text = "Locked ${dateFormatter.format(Date(ex.discardedAt))}",
                                    fontSize = 10.sp,
                                    color = colors.inkMuted
                                )
                            }
                            IconButton(
                                onClick = { pendingUnlockExclusion = ex },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = "Unlock ${ex.word}",
                                    tint = colors.tealDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecheckPermissionGate) {
        AlertDialog(
            onDismissRequest = { showRecheckPermissionGate = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 480.dp)
                .testTag("vocab_recheck_permission_dialog"),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = {
                Text(
                    text = "Explicit Recheck Permission Required",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "You previously locked ${selectedRecheckEntryIds.size} discarded word(s) so AI categorization prompts would skip them.\n\nDo you explicitly grant one-time permission to include these words in the next AI categorization prompt? Once processed, they will either join a folder or re-lock automatically.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRecheckPermissionGate = false
                        onUnlockRecheckForEntries(selectedRecheckEntryIds)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeWarningBg,
                        contentColor = colors.badgeWarningText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vocab_grant_recheck_permission_button")
                ) {
                    Text("Grant Recheck Permission", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRecheckPermissionGate = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Locked", color = colors.inkBold)
                }
            }
        )
    }

    pendingUnlockExclusion?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingUnlockExclusion = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Unlock \"${target.word}\"?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove the discard lock on \"${target.word}\" so it re-enters future AI categorization batches?",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveExclusion(target.id)
                        pendingUnlockExclusion = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryButtonBg,
                        contentColor = colors.primaryButtonText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Unlock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingUnlockExclusion = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Locked", color = colors.inkMuted)
                }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            shape = RoundedCornerShape(tokens.dialogRadius),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp),
            containerColor = colors.surface,
            titleContentColor = colors.inkBold,
            textContentColor = colors.ink,
            title = { Text("Unlock All Discarded $language Words?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "All ${exclusions.size} discard lock(s) for $language will be removed so those words re-enter the standard categorization queue.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        onClearAllForLanguage()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.badgeDangerBg,
                        contentColor = colors.badgeDangerText
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unlock All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel", color = colors.inkMuted) }
            }
        )
    }
}
