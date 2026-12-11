package com.example.ui.screens.pdfstudio

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.StudyDocumentEntity
import com.example.model.AnnotationLayerKey
import com.example.model.BottomQuickActionConfig
import com.example.model.ContinuousVisibleItemGeometry
import com.example.model.DocumentSessionModel
import com.example.model.FloatingToolbarOrientation
import com.example.model.HierarchicalBookmarkModel
import com.example.model.HighlightKind
import com.example.model.LimitExceededReason
import com.example.model.PageAnnotationsPayload
import com.example.model.PdfAnnotationInteractionMode
import com.example.model.PdfInteractionBehavior
import com.example.model.PdfLinkHitbox
import com.example.model.PdfResponsiveWorkspaceMetrics
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.PenPresetItem
import com.example.model.QuickActionId
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.ShapeKind
import com.example.model.SplitDirection
import com.example.model.StudioTool
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabLayoutMode
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.WorkspaceVisibility
import com.example.model.ZoomMode
import com.example.model.resolveActiveOutlineChapterTitle
import com.example.model.resolveDominantContinuousPage
import com.example.model.resolvePdfInteractionBehavior
import com.example.ui.MainViewModel
import com.example.ui.components.rememberFullscreenCutoutPadding
// [DEPRECATED 2026-12-10] Reason: Reader uses strictly displayCutout insets so hidden systemBars never trigger transient padding jumps. Restore if: non-fullscreen reader layout is restored.
// import com.example.ui.components.rememberStableSafeDrawingPadding
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.example.ui.theme.contrastOn
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocPageRenderResult
import com.example.util.StudyDocRenderDiagnostic
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun formatFileBytes(bytes: Long): String =
    StudyDocumentGeometry.formatBytesHuman(bytes)

@Composable
internal fun PdfStudioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val activeDocument by viewModel.activeStudyDocument.collectAsStateWithLifecycle()
    // [DEPRECATED 2026-12-09] Reason: BackHandler moved inside PdfStudioReaderScreen with full Stage 4A panel/drawer/visibility priority via resolvePdfReaderBackAction(). Restore if: reader back logic is hoisted back to PdfStudioScreen.
    // val isPresentationMode by viewModel.isStudyDocPresentationMode.collectAsStateWithLifecycle()
    // BackHandler(enabled = activeDocument != null && !isPresentationMode) {
    //     viewModel.closeActiveStudyDocument()
    // }

    val doc = activeDocument
    if (doc == null) {
        PdfStudioLibraryScreen(
            viewModel = viewModel,
            modifier = modifier
        )
    } else {
        val globalIsDarkTheme = ExamTheme.colors.isDark
        PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = globalIsDarkTheme) {
            PdfStudioReaderScreen(
                viewModel = viewModel,
                document = doc,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun PdfStudioLibraryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val density = LocalDensity.current

    val documents by viewModel.studyDocuments.collectAsStateWithLifecycle()
    val openTabSessions by viewModel.pdfOpenTabSessions.collectAsStateWithLifecycle()
    val activeTabSessionId by viewModel.pdfActiveTabSessionId.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImportingStudyDoc.collectAsStateWithLifecycle()
    val importProgress by viewModel.studyDocImportProgress.collectAsStateWithLifecycle()
    val importError by viewModel.studyDocImportError.collectAsStateWithLifecycle()
    val pendingDuplicate by viewModel.pendingStudyDocDuplicate.collectAsStateWithLifecycle()
    val quotaState by viewModel.studyDocImportQuotaState.collectAsStateWithLifecycle()
    val defaultAppearance by viewModel.defaultPdfReadingAppearance.collectAsStateWithLifecycle()
    val defaultReadingMode by viewModel.defaultPdfReadingMode.collectAsStateWithLifecycle()
    val tabLayoutMode by viewModel.pdfTabLayoutMode.collectAsStateWithLifecycle()
    val workspaceVisibility by viewModel.pdfWorkspaceVisibility.collectAsStateWithLifecycle()
    val quickActionConfig by viewModel.pdfQuickActionConfig.collectAsStateWithLifecycle()
    val restoreWorkspaceOnStartup by viewModel.pdfRestoreWorkspaceOnStartup.collectAsStateWithLifecycle()
    val tabGroups by viewModel.pdfTabGroups.collectAsStateWithLifecycle()
    val workspacePresets by viewModel.pdfWorkspacePresets.collectAsStateWithLifecycle()
    val splitDirection by viewModel.pdfSplitDirection.collectAsStateWithLifecycle()
    val missingPresetRecovery by viewModel.pdfMissingPresetRecovery.collectAsStateWithLifecycle()
    val limitExceeded by viewModel.studyDocLimitExceeded.collectAsStateWithLifecycle()
    val pendingPassword by viewModel.pendingStudyDocPassword.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showGroupsPresetsDialog by remember { mutableStateOf(false) }
    var pendingRelinkImportOldDocId by remember { mutableStateOf<String?>(null) }

    var defaultSubjectTag by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var subjectFilter by rememberSaveable { mutableStateOf("ALL") }

    var editingDoc by remember { mutableStateOf<StudyDocumentEntity?>(null) }
    var editTitleText by remember { mutableStateOf("") }
    var editSubjectText by remember { mutableStateOf("") }

    var confirmDeleteDoc by remember { mutableStateOf<StudyDocumentEntity?>(null) }

    val relinkImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val oldDocId = pendingRelinkImportOldDocId
        pendingRelinkImportOldDocId = null
        if (uri != null && !oldDocId.isNullOrBlank()) {
            viewModel.importStudyDocumentFromUri(
                uri = uri,
                linkedSubject = defaultSubjectTag.trim(),
                relinkMissingPresetOldDocId = oldDocId
            )
        }
    }

    // SAF OpenDocument for PDF & Images (no broad storage permissions required)
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importStudyDocumentFromUri(uri, defaultSubjectTag.trim())
        }
    }

    // Zero-permission Android Photo Picker for Images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importStudyDocumentFromUri(uri, defaultSubjectTag.trim())
        }
    }

    val availableSubjects = remember(documents) {
        documents.mapNotNull { it.linkedSubject.trim().takeIf { s -> s.isNotEmpty() } }
            .distinct()
            .sorted()
    }

    val filteredDocs = remember(documents, searchQuery, subjectFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        documents.filter { d ->
            val matchesSubject = subjectFilter == "ALL" || d.linkedSubject.trim() == subjectFilter
            val matchesSearch = q.isEmpty() ||
                d.title.lowercase(Locale.ROOT).contains(q) ||
                d.linkedSubject.lowercase(Locale.ROOT).contains(q) ||
                d.mimeType.lowercase(Locale.ROOT).contains(q)
            matchesSubject && matchesSearch
        }
    }

    val quickSubjectSuggestions = remember {
        UPSC_PRELIMS_SUBJECTS.take(5).map { it.name } + listOf("NCERT (6-12)", "Maps & Rivers")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        // Resume Open Multi-Tab Workspace Banner
        if (openTabSessions.isNotEmpty()) {
            item {
                Surface(
                    onClick = {
                        val resumeId = activeTabSessionId ?: openTabSessions.first().sessionId
                        viewModel.activatePdfTabSession(resumeId)
                    },
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.tealLight,
                    border = BorderStroke(1.dp, colors.teal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("pdf_library_resume_workspace_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tab,
                                contentDescription = null,
                                tint = colors.tealDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Resume Open Workspace (${openTabSessions.size} ${if (openTabSessions.size == 1) "tab" else "tabs"})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.tealDark
                                )
                                val activeDocTitle = openTabSessions
                                    .firstOrNull { it.sessionId == activeTabSessionId }
                                    ?.let { sess ->
                                        sess.tabLabel.ifBlank {
                                            documents.firstOrNull { it.id == sess.documentId }?.title
                                        }
                                    }
                                if (!activeDocTitle.isNullOrBlank()) {
                                    Text(
                                        text = "Active: $activeDocTitle",
                                        fontSize = 11.sp,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Resume →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.tealDark
                        )
                    }
                }
            }
        }

        // Header & Safe Import Card
        item {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.pdf_studio_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showGroupsPresetsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_library_presets_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = "Open Tab Groups and Workspace Presets",
                                tint = colors.tealDark
                            )
                        }
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_studio_open_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "PDF Studio settings and import limits",
                                tint = colors.tealDark
                            )
                        }
                    }

                    Text(
                        text = "Annotate study PDFs & diagram photos offline in app-private storage under your configured size policy. Originals are never altered.",
                        fontSize = 12.sp,
                        color = colors.inkMuted
                    )

                    // Active Policy & Quota Status Strip
                    Surface(
                        onClick = { showSettingsDialog = true },
                        shape = RoundedCornerShape(tokens.controlRadius),
                        color = colors.surfaceVariant,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_studio_quota_strip")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Policy: ${quotaState.policyPreset.label} • Cap ${formatFileBytes(quotaState.effectivePerFileLimitBytes)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark
                                )
                                Text(
                                    text = "Adjust",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.teal
                                )
                            }
                            if (quotaState.monthlyBudgetEnabled) {
                                val used = quotaState.monthlyUsedBytes
                                val cap = quotaState.monthlyBudgetBytes.coerceAtLeast(1L)
                                val frac = (used.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
                                Text(
                                    text = "Monthly (${quotaState.periodKey}): ${formatFileBytes(used)} / ${formatFileBytes(cap)}${if (quotaState.monthlyLockEnabled) " (Strict lock)" else ""}",
                                    fontSize = 10.5.sp,
                                    color = colors.inkMuted
                                )
                                LinearProgressIndicator(
                                    progress = { frac },
                                    color = if (frac >= 0.95f) colors.red else colors.teal,
                                    trackColor = colors.borderLight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = defaultSubjectTag,
                        onValueChange = { defaultSubjectTag = it },
                        label = { Text("Optional subject/module tag for import") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_studio_import_subject_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSubjectSuggestions.forEach { subj ->
                            val selected = defaultSubjectTag == subj
                            Surface(
                                onClick = { defaultSubjectTag = if (selected) "" else subj },
                                shape = RoundedCornerShape(tokens.pillRadius),
                                color = if (selected) colors.tealLight else colors.surfaceVariant,
                                border = BorderStroke(0.8.dp, if (selected) colors.teal else colors.border),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = subj,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) colors.tealDark else colors.inkBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            enabled = !isImporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.teal,
                                contentColor = contrastOn(colors.teal)
                            ),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_studio_import_doc_btn")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isImporting) "Importing…" else stringResource(R.string.pdf_studio_import_doc),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isImporting,
                            border = BorderStroke(1.dp, colors.teal),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_studio_pick_photo_btn")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pdf_studio_pick_photo),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark,
                                maxLines = 1
                            )
                        }
                    }

                    if (isImporting) {
                        Surface(
                            color = colors.tealLight,
                            border = BorderStroke(1.dp, colors.teal),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val prog = importProgress
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = prog?.stageLabel ?: "Verifying & streaming file…",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.tealDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { viewModel.cancelStudyDocImport() },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pdf_import_cancel_btn")
                                    ) {
                                        Text("Cancel", color = colors.red, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (prog != null && prog.totalBytes > 0L) {
                                    val frac = (prog.bytesCopied.toFloat() / prog.totalBytes.toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = colors.teal,
                                        trackColor = colors.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                    )
                                    Text(
                                        text = "${formatFileBytes(prog.bytesCopied)} / ${formatFileBytes(prog.totalBytes)}",
                                        fontSize = 10.5.sp,
                                        color = colors.inkMuted
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = colors.teal,
                                        trackColor = colors.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    importError?.let { err ->
                        Surface(
                            color = colors.redLight,
                            border = BorderStroke(1.dp, colors.red),
                            shape = RoundedCornerShape(tokens.controlRadius),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    fontSize = 11.5.sp,
                                    color = colors.red,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearStudyDocImportError() },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss import error", tint = colors.red)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search & Filter Bar
        if (documents.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search imported PDFs & images...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search documents") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_studio_search_input")
                    )

                    if (availableSubjects.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf("ALL") + availableSubjects).forEach { subj ->
                                val active = subjectFilter == subj
                                Surface(
                                    onClick = { subjectFilter = subj },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (active) colors.teal else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) colors.teal else colors.border),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = if (subj == "ALL") "All Docs (${documents.size})" else subj,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) contrastOn(colors.teal) else colors.inkBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filteredDocs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (documents.isEmpty()) "No study PDFs or images imported yet" else "No matching documents",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Use Import PDF / Doc or Pick Image above to annotate NCERTs, maps, PYQ booklets, or notes.",
                            fontSize = 12.sp,
                            color = colors.inkMuted
                        )
                    }
                }
            }
        } else {
            items(filteredDocs, key = { it.id }) { doc ->
                val bookmarks = remember(doc.bookmarksJson) {
                    StudyDocumentJsonCodec.parseNamedBookmarks(doc.bookmarksJson)
                }
                val docPrefs = remember(doc.viewerPrefsJson) {
                    StudyDocumentJsonCodec.parseViewerPrefs(doc.viewerPrefsJson)
                }
                val readProgressPct = remember(docPrefs, doc.pageCount, doc.lastOpenedPage) {
                    docPrefs.progressPercent(doc.pageCount, doc.lastOpenedPage)
                }
                val isPdf = doc.mimeType.equals("application/pdf", ignoreCase = true)
                Surface(
                    onClick = { viewModel.openStudyDocument(doc.id) },
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_doc_card_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(tokens.controlRadius),
                            color = if (isPdf) colors.redLight else colors.tealLight,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                                    contentDescription = if (isPdf) "PDF Document" else "Study Image",
                                    tint = if (isPdf) colors.red else colors.tealDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = doc.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.pageCount}p • ${formatFileBytes(doc.byteSize)} • Resume p.${doc.lastOpenedPage + 1} • $readProgressPct% read",
                                fontSize = 11.sp,
                                color = colors.inkMuted
                            )
                            LinearProgressIndicator(
                                progress = { (readProgressPct / 100f).coerceIn(0f, 1f) },
                                color = colors.teal,
                                trackColor = colors.borderLight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (doc.linkedSubject.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(tokens.pillRadius),
                                        color = colors.tealLight
                                    ) {
                                        Text(
                                            text = doc.linkedSubject,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.tealDark,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (bookmarks.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(tokens.pillRadius),
                                        color = colors.amberLight
                                    ) {
                                        Text(
                                            text = "${bookmarks.size} ★",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.amber,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                editingDoc = doc
                                editTitleText = doc.title
                                editSubjectText = doc.linkedSubject
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_doc_edit_${doc.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename or tag document", tint = colors.inkBold)
                        }

                        IconButton(
                            onClick = { confirmDeleteDoc = doc },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_doc_delete_${doc.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete document", tint = colors.red)
                        }
                    }
                }
            }
        }
    }

    // Dismissible Limit-Exceeded Dialog with right-swipe gesture (swipe ONLY cancels, never overrides)
    limitExceeded?.let { details ->
        var dragOffsetPx by remember(details) { mutableFloatStateOf(0f) }
        val dismissThresholdPx = with(density) { 120.dp.toPx() }
        Dialog(onDismissRequest = { viewModel.dismissStudyDocLimitExceeded() }) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(dragOffsetPx.roundToInt().coerceAtLeast(0), 0) }
                    .pointerInput(details) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragOffsetPx > dismissThresholdPx) {
                                    viewModel.dismissStudyDocLimitExceeded()
                                } else {
                                    dragOffsetPx = 0f
                                }
                            },
                            onDragCancel = { dragOffsetPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                            }
                        )
                    }
                    .testTag("pdf_limit_exceeded_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when (details.reason) {
                            LimitExceededReason.PER_FILE_CAP -> "File Exceeds Per-File Limit"
                            LimitExceededReason.MONTHLY_BUDGET_LOCKED -> "Monthly Import Budget Reached"
                            LimitExceededReason.INSUFFICIENT_STORAGE -> "Insufficient Device Storage"
                        },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.red
                    )
                    Text(
                        text = details.explanation,
                        fontSize = 12.5.sp,
                        color = colors.inkBold
                    )
                    Surface(
                        color = colors.surfaceVariant,
                        shape = RoundedCornerShape(tokens.controlRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("File: ${details.fileName} (${formatFileBytes(details.fileSizeBytes)})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                            Text("Configured Cap: ${formatFileBytes(details.configuredCapBytes)}", fontSize = 11.sp, color = colors.inkMuted)
                            details.remainingMonthlyBytes?.let { rem ->
                                Text("Remaining Monthly Budget: ${formatFileBytes(rem)}", fontSize = 11.sp, color = colors.inkMuted)
                            }
                            Text("Available Free Space: ${formatFileBytes(details.availableStorageBytes)}", fontSize = 11.sp, color = colors.inkMuted)
                        }
                    }
                    Text(
                        text = "Tip: Swipe right or tap Cancel to abort safely without importing.",
                        fontSize = 10.5.sp,
                        color = colors.inkMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.dismissStudyDocLimitExceeded() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_limit_cancel_btn")
                        ) {
                            Text("Cancel", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.dismissStudyDocLimitExceeded()
                                showSettingsDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_limit_settings_btn")
                        ) {
                            Text("Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (details.canOneTimeOverride) {
                        Button(
                            onClick = { viewModel.confirmOneTimeStudyDocLimitOverride() },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.amber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pdf_limit_override_btn")
                        ) {
                            Text(
                                text = "Allow Once & Import (${formatFileBytes(details.fileSizeBytes)})",
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }
        }
    }

    // Password-Protected PDF Unlock Prompt
    pendingPassword?.let { prompt ->
        PdfPasswordUnlockDialog(
            title = "Unlock Password-Protected PDF",
            documentName = prompt.displayName,
            message = prompt.message,
            isBadPassword = prompt.isBadPassword,
            confirmLabel = "Unlock & Import",
            attemptNonce = prompt.attemptNonce,
            syncSystemBarsForReader = false,
            tagPrefix = "pdf_password_unlock",
            onSubmitPassword = { password -> viewModel.submitStudyDocPassword(password) },
            onDismiss = { viewModel.dismissStudyDocPasswordPrompt() }
        )
    }

    // Settings & Quota Dialog
    if (showSettingsDialog) {
        PdfStudioSettingsDialog(
            quotaState = quotaState,
            defaultAppearance = defaultAppearance,
            defaultReadingMode = defaultReadingMode,
            onDismiss = { showSettingsDialog = false },
            onSaveQuotaSettings = { preset, customMb, budgetEnabled, budgetMb, lockEnabled ->
                viewModel.updatePdfImportQuotaSettings(preset, customMb, budgetEnabled, budgetMb, lockEnabled)
            },
            onResetMonthlyQuota = { viewModel.resetPdfMonthlyQuota() },
            onSetDefaultAppearance = { viewModel.setDefaultPdfReadingAppearance(it) },
            onSetDefaultReadingMode = { viewModel.setDefaultPdfReadingMode(it) },
            tabLayoutMode = tabLayoutMode,
            onSetTabLayoutMode = { viewModel.setPdfTabLayoutMode(it) },
            restoreWorkspaceOnStartup = restoreWorkspaceOnStartup,
            onSetRestoreWorkspaceOnStartup = { viewModel.setPdfRestoreWorkspaceOnStartup(it) },
            workspaceVisibility = workspaceVisibility,
            onSetWorkspaceVisibility = { viewModel.setPdfWorkspaceVisibility(it) },
            quickActionConfig = quickActionConfig,
            onSaveQuickActionConfig = { viewModel.updatePdfQuickActionConfig(it) },
            onResetToolbars = { viewModel.resetPdfToolbarCustomisation() }
        )
    }

    // SHA-256 Duplicate Prompt
    pendingDuplicate?.let { dup ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDuplicateStudyDocPrompt() },
            containerColor = colors.surface,
            title = { Text("Duplicate File Detected", fontWeight = FontWeight.Bold, color = colors.inkBold) },
            text = {
                Text(
                    text = "\"${dup.displayName}\" matches existing library file \"${dup.existingDocument.title}\" (identical SHA-256 checksum). Open the existing copy or import a separate copy?",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.openExistingDuplicateStudyDoc() },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_dup_open_existing_btn")
                ) {
                    Text("Open Existing", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = { viewModel.dismissDuplicateStudyDocPrompt() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = colors.inkMuted)
                    }
                    OutlinedButton(
                        onClick = { viewModel.confirmImportDuplicateStudyDoc() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pdf_dup_import_anyway_btn")
                    ) {
                        Text("Import Copy Anyway", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    // Rename & Subject Link Dialog
    editingDoc?.let { target ->
        AlertDialog(
            onDismissRequest = { editingDoc = null },
            containerColor = colors.surface,
            title = { Text("Rename & Link Subject", fontWeight = FontWeight.Bold, color = colors.inkBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitleText,
                        onValueChange = { editTitleText = it },
                        label = { Text("Document Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editSubjectText,
                        onValueChange = { editSubjectText = it },
                        label = { Text("Linked Subject / Module") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateStudyDocumentMetadata(
                            documentId = target.id,
                            title = editTitleText,
                            linkedSubject = editSubjectText
                        )
                        editingDoc = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingDoc = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    // Cascade Delete Confirm
    confirmDeleteDoc?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteDoc = null },
            containerColor = colors.surface,
            title = { Text("Delete Study Document?", fontWeight = FontWeight.Bold, color = colors.inkBold) },
            text = {
                Text(
                    text = "Deletes \"${target.title}\", its private file copy, and all saved highlights/notes/masks.",
                    fontSize = 13.sp,
                    color = colors.inkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStudyDocumentCascade(target.id)
                        confirmDeleteDoc = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold, color = contrastOn(colors.red))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDeleteDoc = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    if (showGroupsPresetsDialog) {
        PdfStudioWorkspacePresetsDialog(
            openSessions = openTabSessions,
            tabGroups = tabGroups,
            workspacePresets = workspacePresets,
            splitDirection = splitDirection,
            onDismiss = { showGroupsPresetsDialog = false },
            onSaveWorkspacePreset = { name, desc -> viewModel.savePdfWorkspacePreset(name, desc) },
            onOpenWorkspacePreset = { presetId -> viewModel.openPdfWorkspacePreset(presetId) },
            onDeleteWorkspacePreset = { presetId -> viewModel.deletePdfWorkspacePreset(presetId) },
            onCreateTabGroup = { name, colorHex -> viewModel.createPdfTabGroup(name, colorHex) },
            onRenameTabGroup = { id, name -> viewModel.renamePdfTabGroup(id, name) },
            onToggleTabGroupCollapsed = { id -> viewModel.togglePdfTabGroupCollapsed(id) },
            onDeleteTabGroup = { id -> viewModel.deletePdfTabGroup(id) }
        )
    }

    missingPresetRecovery?.let { recovery ->
        PdfStudioMissingPresetRelinkDialog(
            recoveryState = recovery,
            libraryDocuments = documents,
            onRelinkWithExistingDocument = { oldDocId, replacement ->
                viewModel.relinkMissingPdfPresetDocument(oldDocId, replacement)
            },
            onImportReplacementDocument = { oldDocId ->
                pendingRelinkImportOldDocId = oldDocId
                relinkImportLauncher.launch(arrayOf("application/pdf", "image/*"))
            },
            onDismiss = { viewModel.dismissMissingPdfPresetRecovery() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PdfStudioReaderScreen(
    viewModel: MainViewModel,
    document: StudyDocumentEntity,
    modifier: Modifier = Modifier
) {
    val colors = ExamTheme.colors
    val tokens = ExamTheme.tokens
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val currentPage by viewModel.currentStudyDocPage.collectAsStateWithLifecycle()
    val currentScrollOffset by viewModel.currentStudyDocScrollOffset.collectAsStateWithLifecycle()
    val bitmap by viewModel.activeStudyDocBitmap.collectAsStateWithLifecycle()
    val isRendering by viewModel.isRenderingStudyDocPage.collectAsStateWithLifecycle()
    val renderError by viewModel.studyDocRenderError.collectAsStateWithLifecycle()
    val renderDiagnostic by viewModel.studyDocRenderDiagnostic.collectAsStateWithLifecycle()
    val renderRetryNonce by viewModel.studyDocRenderRetryNonce.collectAsStateWithLifecycle()
    val pendingImportPassword by viewModel.pendingStudyDocPassword.collectAsStateWithLifecycle()
    val pendingDocUnlock by viewModel.pendingStudyDocUnlock.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExportingStudyDoc.collectAsStateWithLifecycle()
    val annotationsByPage by viewModel.activeStudyDocAnnotationsByPage.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndoStudyDocPage.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedoStudyDocPage.collectAsStateWithLifecycle()
    val docSearchQuery by viewModel.studyDocSearchQuery.collectAsStateWithLifecycle()
    val docSearchResults by viewModel.studyDocSearchResults.collectAsStateWithLifecycle()
    val searchFilters by viewModel.studyDocSearchFilters.collectAsStateWithLifecycle()
    val activeSearchMatchIndex by viewModel.studyDocActiveSearchMatchIndex.collectAsStateWithLifecycle()
    val searchResultsStale by viewModel.studyDocSearchResultsStale.collectAsStateWithLifecycle()
    val docIndexSummary by viewModel.studyDocIndexSummary.collectAsStateWithLifecycle()
    val hierarchicalBookmarks by viewModel.activeStudyDocHierarchicalBookmarks.collectAsStateWithLifecycle()
    val isSearchingDoc by viewModel.isSearchingStudyDoc.collectAsStateWithLifecycle()
    val docSearchProgress by viewModel.studyDocSearchProgress.collectAsStateWithLifecycle()
    val isRunningOcr by viewModel.isRunningStudyDocOcr.collectAsStateWithLifecycle()
    val ocrResult by viewModel.studyDocOcrResult.collectAsStateWithLifecycle()
    val currentPaper by viewModel.currentPaper.collectAsStateWithLifecycle()

    val backStack by viewModel.studyDocBackPageStack.collectAsStateWithLifecycle()
    val forwardStack by viewModel.studyDocForwardPageStack.collectAsStateWithLifecycle()
    val isPresentationMode by viewModel.isStudyDocPresentationMode.collectAsStateWithLifecycle()
    val embeddedOutlines by viewModel.studyDocEmbeddedOutlines.collectAsStateWithLifecycle()
    val pdfLinksByPage by viewModel.studyDocPdfLinksByPage.collectAsStateWithLifecycle()
    val readingHistory by viewModel.studyDocReadingHistory.collectAsStateWithLifecycle()
    val quotaState by viewModel.studyDocImportQuotaState.collectAsStateWithLifecycle()
    val defaultAppearance by viewModel.defaultPdfReadingAppearance.collectAsStateWithLifecycle()
    val defaultReadingMode by viewModel.defaultPdfReadingMode.collectAsStateWithLifecycle()

    val allDocuments by viewModel.studyDocuments.collectAsStateWithLifecycle()
    val openSessions by viewModel.pdfOpenTabSessions.collectAsStateWithLifecycle()
    val closedSessions by viewModel.pdfClosedTabSessions.collectAsStateWithLifecycle()
    val activeTabSession by viewModel.pdfActiveTabSession.collectAsStateWithLifecycle()
    val tabGroups by viewModel.pdfTabGroups.collectAsStateWithLifecycle()
    val workspacePresets by viewModel.pdfWorkspacePresets.collectAsStateWithLifecycle()
    val missingPresetRecovery by viewModel.pdfMissingPresetRecovery.collectAsStateWithLifecycle()
    val tabLayoutMode by viewModel.pdfTabLayoutMode.collectAsStateWithLifecycle()
    val workspaceVisibility by viewModel.pdfWorkspaceVisibility.collectAsStateWithLifecycle()
    val tabBarHidden by viewModel.pdfTabBarHidden.collectAsStateWithLifecycle()
    val interactionMode by viewModel.pdfInteractionMode.collectAsStateWithLifecycle()
    val quickActionConfig by viewModel.pdfQuickActionConfig.collectAsStateWithLifecycle()
    val restoreWorkspaceOnStartup by viewModel.pdfRestoreWorkspaceOnStartup.collectAsStateWithLifecycle()
    val splitDirection by viewModel.pdfSplitDirection.collectAsStateWithLifecycle()
    val splitRatio by viewModel.pdfSplitRatio.collectAsStateWithLifecycle()
    val secondarySplitSession by viewModel.pdfSecondarySplitSession.collectAsStateWithLifecycle()
    val secondarySplitDocument by viewModel.pdfSecondarySplitDocument.collectAsStateWithLifecycle()
    val secondarySplitEffectiveViewerPrefs by viewModel.pdfSecondarySplitEffectiveViewerPrefs.collectAsStateWithLifecycle()
    val secondarySplitAnnotationsByPage by viewModel.pdfSecondarySplitAnnotationsByPage.collectAsStateWithLifecycle()
    val secondarySplitPdfLinksByPage by viewModel.pdfSecondarySplitPdfLinksByPage.collectAsStateWithLifecycle()
    val splitScratchNotes by viewModel.pdfSplitScratchNotes.collectAsStateWithLifecycle()
    val pendingTabClose by viewModel.pdfPendingTabCloseConfirmation.collectAsStateWithLifecycle()

    val documentsById = remember(allDocuments) {
        allDocuments.associateBy { it.id }
    }

    val viewerPrefs by viewModel.pdfActiveEffectiveViewerPrefs.collectAsStateWithLifecycle()
    val interactionBehavior = remember(interactionMode, viewerPrefs) {
        resolvePdfInteractionBehavior(mode = interactionMode, viewerPrefs = viewerPrefs)
    }
    val zoomScale = viewerPrefs.zoomScale.coerceIn(0.5f, 4.0f)
    val readingMode = viewerPrefs.readingMode
    val zoomMode = viewerPrefs.zoomMode
    val readingAppearance = viewerPrefs.readingAppearance
    val brightness = viewerPrefs.brightness
    val contrast = viewerPrefs.contrast
    val readingRuler = viewerPrefs.readingRuler

    // True full-screen edge-to-edge immersion for the active reader window
    PdfStudioSystemBarsEffect(enabled = true)

    var activeTool by rememberSaveable { mutableStateOf(quickActionConfig.floatingCapsuleActiveTool) }
    var activePenPreset by remember {
        mutableStateOf(
            quickActionConfig.floatingCapsulePenPresets.firstOrNull {
                it.id == quickActionConfig.floatingCapsuleActivePresetId
            } ?: quickActionConfig.floatingCapsulePenPresets.firstOrNull()
        )
    }
    var shapeVariant by rememberSaveable { mutableStateOf(ShapeKind.RECT) }
    var highlightVariant by rememberSaveable {
        mutableStateOf(activePenPreset?.family?.mappedHighlightKind() ?: HighlightKind.BOX)
    }
    var activeColorHex by rememberSaveable { mutableStateOf(quickActionConfig.floatingCapsuleColorHex) }
    var strokeWidthNorm by rememberSaveable { mutableFloatStateOf(quickActionConfig.floatingCapsuleStrokeWidthNorm) }

    var showLayerPanel by rememberSaveable { mutableStateOf(false) }
    var showCoverPanel by rememberSaveable { mutableStateOf(false) }
    var showSearchPanel by rememberSaveable { mutableStateOf(false) }
    var showViewPanel by rememberSaveable { mutableStateOf(false) }
    var showExpandedRail by rememberSaveable { mutableStateOf(false) }
    var showZoomMenu by remember { mutableStateOf(false) }
    var showCustomZoomDialog by remember { mutableStateOf(false) }
    var customZoomInput by remember { mutableStateOf("125") }

    var searchDraft by rememberSaveable(document.id) { mutableStateOf(docSearchQuery) }
    LaunchedEffect(docSearchQuery, activeTabSession?.sessionId) {
        if (docSearchQuery != searchDraft) {
            searchDraft = docSearchQuery
        }
    }
    // [DEPRECATED 2026-12-08] Reason: Replaced flat named bookmark dialog state with hierarchical bookmark editor and JSON/Markdown import dialogs. Restore if: reverting Stage 3 bookmarks.
    // var showBookmarkDialog by remember { mutableStateOf(false) }
    // var bookmarkLabelDraft by remember { mutableStateOf("") }
    var showHierarchicalBookmarkEditor by remember { mutableStateOf(false) }
    var editingBookmarkItem by remember { mutableStateOf<HierarchicalBookmarkModel?>(null) }
    var bookmarkEditorIsFolder by remember { mutableStateOf(false) }
    var bookmarkEditorParentId by remember { mutableStateOf<String?>(null) }
    var showBookmarkImportDialog by remember { mutableStateOf(false) }
    var pendingBookmarkExportPayload by remember { mutableStateOf<String?>(null) }
    var pendingBookmarkImportReplace by remember { mutableStateOf(false) }

    var showDirectJumpDialog by remember { mutableStateOf(false) }
    var directJumpInput by remember { mutableStateOf("") }
    var directJumpError by remember { mutableStateOf<String?>(null) }
    var showFloatingPageHud by rememberSaveable { mutableStateOf(false) }
    var showExportPrintDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var pendingExternalUri by remember { mutableStateOf<String?>(null) }

    // [DEPRECATED 2026-12-10] Reason: Consolidated single showFloatingPageHud reset into activeSessionKey LaunchedEffect covering drawer/panels/focus/HUD pill. Restore if: per-panel session isolation is split.
    // LaunchedEffect(activeTabSession?.sessionId) {
    //     showFloatingPageHud = false
    // }

    // Chunk 2C & 2E: Tab Manager, Groups/Presets, Split-Screen & Context Dialog States
    var showTabManagerDialog by rememberSaveable { mutableStateOf(false) }
    var showGroupsPresetsDialog by rememberSaveable { mutableStateOf(false) }
    var splitSecondaryModeNotes by rememberSaveable { mutableStateOf(false) }
    var showNarrowSplitWarningDialog by remember { mutableStateOf(false) }
    var pendingNarrowSplitTargetSessionId by remember { mutableStateOf<String?>(null) }
    var pendingRelinkImportOldDocId by remember { mutableStateOf<String?>(null) }
    var latestCanSplitSideBySide by remember { mutableStateOf(true) }
    var latestLogicalWidthDp by remember { mutableIntStateOf(600) }
    var renameTargetSession by remember { mutableStateOf<DocumentSessionModel?>(null) }
    var colorTagTargetSession by remember { mutableStateOf<DocumentSessionModel?>(null) }
    var moveGroupTargetSession by remember { mutableStateOf<DocumentSessionModel?>(null) }
    var infoTargetDoc by remember { mutableStateOf<StudyDocumentEntity?>(null) }
    var requestedDrawerSectionKey by remember { mutableStateOf<String?>(null) }
    var isExpandedTabletLayout by remember { mutableStateOf(false) }

    var ocrEditedText by remember { mutableStateOf("") }
    var selectedClearLayer by rememberSaveable { mutableStateOf(AnnotationLayerKey.HIGHLIGHTS) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val activeSessionKey = activeTabSession?.sessionId ?: document.id
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val currentFlushCheckpoint by rememberUpdatedState(newValue = { viewModel.flushStudyDocReadingCheckpoint() })

    // Chunk 4B-1b: Unified Chrome Collapse + Flexcil Tab Switcher + Audio Recorder
    var isChromeCollapsed by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    var showCollapsedPenCapsule by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    var showTabSwitcherSheet by rememberSaveable { mutableStateOf(false) }
    var showAudioSheet by rememberSaveable { mutableStateOf(false) }
    var showMoreDrawer by rememberSaveable { mutableStateOf(false) }
    val audioController = rememberPdfAudioRecorderController(document.id)

    LaunchedEffect(interactionMode) {
        if (interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION) {
            activeTool = StudioTool.PAN_ZOOM
            showCollapsedPenCapsule = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                currentFlushCheckpoint()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            currentFlushCheckpoint()
        }
    }

    var showFloatingPageHudPill by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    var hudActivityNonce by remember { mutableIntStateOf(0) }
    var drawerActionGeneration by remember { mutableIntStateOf(0) }
    val revealFloatingPageHudPill: () -> Unit = {
        showFloatingPageHudPill = true
        hudActivityNonce++
    }

    LaunchedEffect(showFloatingPageHudPill, showFloatingPageHud, hudActivityNonce, isPresentationMode) {
        if (showFloatingPageHudPill && !showFloatingPageHud && !isPresentationMode) {
            delay(2400L)
            showFloatingPageHudPill = false
        }
    }

    var lastHudObservedSession by remember { mutableStateOf<String?>(null) }
    var lastHudObservedPage by remember { mutableIntStateOf(currentPage) }
    LaunchedEffect(activeSessionKey, currentPage) {
        if (lastHudObservedSession != activeSessionKey) {
            lastHudObservedSession = activeSessionKey
            lastHudObservedPage = currentPage
        } else if (currentPage != lastHudObservedPage) {
            lastHudObservedPage = currentPage
            revealFloatingPageHudPill()
        }
    }

    LaunchedEffect(activeSessionKey) {
        drawerActionGeneration++
        showFloatingPageHud = false
        showFloatingPageHudPill = false
        showCollapsedPenCapsule = false
        showExpandedRail = false
        showSearchPanel = false
        showViewPanel = false
        showLayerPanel = false
        showCoverPanel = false
        showMoreDrawer = false
        requestedDrawerSectionKey = null
        focusManager.clearFocus()
        if (drawerState.isOpen) {
            drawerState.close()
        }
    }

    LaunchedEffect(ocrResult) {
        ocrResult?.let { ocrEditedText = it.text }
    }

    // [DEPRECATED 2026-12-07] Reason: Caching displayMetrics.widthPixels in remember(context) kept stale portrait dimensions across rotation/multi-window resize. Restore if: reverting reactive layout metrics.
    // val screenWidthPx = remember(context) {
    //     context.resources.displayMetrics.widthPixels.coerceAtLeast(720)
    // }

    val addTabImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importStudyDocumentFromUri(uri)
        }
    }

    val relinkImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val oldDocId = pendingRelinkImportOldDocId
        pendingRelinkImportOldDocId = null
        if (uri != null && !oldDocId.isNullOrBlank()) {
            viewModel.importStudyDocumentFromUri(
                uri = uri,
                relinkMissingPresetOldDocId = oldDocId
            )
        }
    }

    val requestStartSplitScreen: (SplitDirection, String?) -> Unit = { requestedDir, targetSessionId ->
        val resolvedTargetId = targetSessionId
            ?: openSessions.firstOrNull { it.sessionId != activeTabSession?.sessionId }?.sessionId
        if (resolvedTargetId == null) {
            // Single open tab: open split with Quick Study Notes by default
            splitSecondaryModeNotes = true
            val dir = if (requestedDir == SplitDirection.VERTICAL && !latestCanSplitSideBySide) {
                SplitDirection.HORIZONTAL
            } else {
                requestedDir
            }
            viewModel.setPdfSplitScreen(dir, null)
        } else {
            splitSecondaryModeNotes = false
            if (requestedDir == SplitDirection.VERTICAL && !latestCanSplitSideBySide) {
                pendingNarrowSplitTargetSessionId = resolvedTargetId
                showNarrowSplitWarningDialog = true
            } else {
                viewModel.setPdfSplitScreen(requestedDir, resolvedTargetId)
            }
        }
    }

    val createAnnotatedPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportAnnotatedStudyDocPdf(uri)
        }
    }

    val triggerExportAnnotatedPdf = {
        val safeBase = document.title
            .replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
            .substringBeforeLast('.')
            .ifBlank { "study_doc" }
        createAnnotatedPdfLauncher.launch("${safeBase}_annotated.pdf")
    }

    val triggerShareAnnotatedPdf = {
        viewModel.shareAnnotatedStudyDocPdf { shareUri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, "${document.title} (Annotated)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "Share Annotated PDF")
            )
        }
    }

    val exportBookmarksJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingBookmarkExportPayload ?: viewModel.exportStudyDocBookmarksJson()
        pendingBookmarkExportPayload = null
        if (uri != null && !payload.isNullOrBlank()) {
            coroutineScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output file")
                    }.isSuccess
                }
                android.widget.Toast.makeText(
                    context,
                    if (ok) "Bookmarks JSON exported" else "Failed to export bookmarks JSON",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportBookmarksMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val payload = pendingBookmarkExportPayload ?: viewModel.exportStudyDocBookmarksMarkdown()
        pendingBookmarkExportPayload = null
        if (uri != null && !payload.isNullOrBlank()) {
            coroutineScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(payload.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output file")
                    }.isSuccess
                }
                android.widget.Toast.makeText(
                    context,
                    if (ok) "Bookmarks Markdown exported" else "Failed to export bookmarks Markdown",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val replaceExisting = pendingBookmarkImportReplace
        pendingBookmarkImportReplace = false
        if (uri != null) {
            coroutineScope.launch {
                val readRes = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            val buf = input.readNBytes(2 * 1024 * 1024 + 1)
                            if (buf.size > 2 * 1024 * 1024) error("Import file exceeds 2 MB safety limit")
                            buf
                        } ?: error("Unable to read selected file")
                        String(bytes, Charsets.UTF_8)
                    }
                }
                readRes.onSuccess { raw ->
                    val uriStr = uri.toString().lowercase(Locale.ROOT)
                    val mime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
                    val isMd = uriStr.endsWith(".md") || uriStr.endsWith(".markdown") ||
                        mime.contains("markdown") ||
                        (!raw.trimStart().startsWith("{") && !raw.trimStart().startsWith("["))
                    viewModel.importStudyDocBookmarks(raw, isMd, replaceExisting)
                }.onFailure { err ->
                    android.widget.Toast.makeText(
                        context,
                        err.message ?: "Failed to read bookmark file",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val triggerExportBookmarksJson = {
        val safeBase = document.title
            .replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
            .substringBeforeLast('.')
            .ifBlank { "study_doc" }
        pendingBookmarkExportPayload = viewModel.exportStudyDocBookmarksJson()
        exportBookmarksJsonLauncher.launch("${safeBase}_bookmarks.json")
    }

    val triggerExportBookmarksMarkdown = {
        val safeBase = document.title
            .replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
            .substringBeforeLast('.')
            .ifBlank { "study_doc" }
        pendingBookmarkExportPayload = viewModel.exportStudyDocBookmarksMarkdown()
        exportBookmarksMarkdownLauncher.launch("${safeBase}_bookmarks.md")
    }

    val pageSnapshot = annotationsByPage[currentPage]
    val pagePayload = pageSnapshot?.payload ?: PageAnnotationsPayload()
    val pageMasks = pageSnapshot?.masks ?: emptyList()

    val readProgressPct = remember(viewerPrefs, document.pageCount, document.lastOpenedPage) {
        viewerPrefs.progressPercent(document.pageCount, document.lastOpenedPage)
    }
    val namedBookmarks = remember(document.bookmarksJson) {
        StudyDocumentJsonCodec.parseNamedBookmarks(document.bookmarksJson)
    }
    val currentBookmarkItem = namedBookmarks.firstOrNull { it.page == currentPage }
    val currentHierBookmarkOnPage = remember(hierarchicalBookmarks, currentPage) {
        hierarchicalBookmarks.firstOrNull { !it.isFolder && it.pageNumber == currentPage }
    }
    val isCurrentBookmarked = currentHierBookmarkOnPage != null || currentBookmarkItem != null

    // Chunk 2D: Immersive & Distraction-Free Chrome Visibility + Auto-Hide
    var isImmersiveChromeRevealed by rememberSaveable(workspaceVisibility) {
        mutableStateOf(workspaceVisibility == WorkspaceVisibility.STANDARD)
    }
    var immersiveInteractionNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(workspaceVisibility) {
        isImmersiveChromeRevealed = workspaceVisibility == WorkspaceVisibility.STANDARD
    }
    LaunchedEffect(
        workspaceVisibility,
        isImmersiveChromeRevealed,
        immersiveInteractionNonce,
        quickActionConfig.autoHideImmersiveMs,
        showViewPanel,
        showSearchPanel,
        showLayerPanel,
        showCoverPanel
    ) {
        if (workspaceVisibility == WorkspaceVisibility.IMMERSIVE &&
            isImmersiveChromeRevealed &&
            !showViewPanel && !showSearchPanel && !showLayerPanel && !showCoverPanel
        ) {
            delay(quickActionConfig.autoHideImmersiveMs.coerceIn(1500L, 12000L))
            isImmersiveChromeRevealed = false
        }
    }
    val effectiveChromeVisible = !isPresentationMode && !isChromeCollapsed && (
        workspaceVisibility == WorkspaceVisibility.STANDARD ||
            (workspaceVisibility == WorkspaceVisibility.IMMERSIVE && isImmersiveChromeRevealed)
        )
    val onTouchImmersiveChrome: () -> Unit = {
        if (workspaceVisibility == WorkspaceVisibility.IMMERSIVE) {
            isImmersiveChromeRevealed = true
            immersiveInteractionNonce++
        }
    }
    val onStageSingleTap: (() -> Unit)? = if (
        !isPresentationMode &&
        (workspaceVisibility == WorkspaceVisibility.IMMERSIVE || showFloatingPageHud)
    ) {
        {
            if (showFloatingPageHud) {
                showFloatingPageHud = false
            }
            if (workspaceVisibility == WorkspaceVisibility.IMMERSIVE) {
                isImmersiveChromeRevealed = !isImmersiveChromeRevealed
                if (isImmersiveChromeRevealed) immersiveInteractionNonce++
            }
        }
    } else null

    // [DEPRECATED 2026-12-09] Reason: Consolidated multiple separate BackHandlers into single deterministic Stage 4A priority order (presentation -> drawer -> rail -> page HUD -> open panels -> visibility -> close document). Restore if: separate per-state BackHandlers are desired.
    BackHandler(enabled = true) {
        when (
            resolvePdfReaderBackAction(
                isPresentationMode = isPresentationMode,
                showAudioSheet = showAudioSheet,
                showTabSwitcherSheet = showTabSwitcherSheet,
                showMoreDrawer = showMoreDrawer,
                isDrawerOpen = drawerState.isOpen,
                isExpandedRailOpen = isExpandedTabletLayout && showExpandedRail,
                showFloatingPageHud = showFloatingPageHud,
                showSearchPanel = showSearchPanel,
                showViewPanel = showViewPanel,
                showLayerPanel = showLayerPanel,
                showCoverPanel = showCoverPanel,
                isChromeCollapsed = isChromeCollapsed,
                workspaceVisibility = workspaceVisibility
            )
        ) {
            PdfReaderBackAction.EXIT_PRESENTATION -> viewModel.setStudyDocPresentationMode(false)
            PdfReaderBackAction.CLOSE_AUDIO_SHEET -> showAudioSheet = false
            PdfReaderBackAction.CLOSE_TAB_SWITCHER -> showTabSwitcherSheet = false
            PdfReaderBackAction.CLOSE_MORE_DRAWER -> showMoreDrawer = false
            PdfReaderBackAction.CLOSE_DRAWER -> {
                drawerActionGeneration++
                focusManager.clearFocus()
                coroutineScope.launch { drawerState.close() }
            }
            PdfReaderBackAction.CLOSE_EXPANDED_RAIL -> {
                drawerActionGeneration++
                focusManager.clearFocus()
                showExpandedRail = false
            }
            PdfReaderBackAction.CLOSE_PAGE_HUD -> showFloatingPageHud = false
            PdfReaderBackAction.CLOSE_SEARCH_PANEL -> showSearchPanel = false
            PdfReaderBackAction.CLOSE_VIEW_PANEL -> showViewPanel = false
            PdfReaderBackAction.CLOSE_LAYER_PANEL -> showLayerPanel = false
            PdfReaderBackAction.CLOSE_COVER_PANEL -> showCoverPanel = false
            PdfReaderBackAction.EXPAND_COLLAPSED_CHROME -> {
                isChromeCollapsed = false
                showCollapsedPenCapsule = false
            }
            PdfReaderBackAction.RESET_VISIBILITY -> viewModel.setPdfWorkspaceVisibility(WorkspaceVisibility.STANDARD)
            PdfReaderBackAction.CLOSE_DOCUMENT -> viewModel.closeActiveStudyDocument()
        }
    }

    val navDrawerContent: @Composable () -> Unit = {
        PdfStudioNavDrawerContent(
            document = document,
            currentPage = currentPage,
            embeddedOutlines = embeddedOutlines,
            customOutlines = viewerPrefs.customOutline,
            namedBookmarks = namedBookmarks,
            hierarchicalBookmarks = hierarchicalBookmarks,
            readingHistory = readingHistory,
            annotationsByPage = annotationsByPage,
            loadThumbnail = { doc, page -> viewModel.loadStudyDocThumbnailBitmap(doc, page) },
            onJumpToPage = { page -> viewModel.selectStudyDocPage(page, recordNavigationJump = true) },
            onAddCustomOutline = { title, page, level, parentId ->
                viewModel.addStudyDocCustomOutline(title, page, level, parentId)
            },
            onRenameCustomOutline = { id, title -> viewModel.renameStudyDocCustomOutline(id, title) },
            onDeleteCustomOutline = { id -> viewModel.deleteStudyDocCustomOutline(id) },
            onRemoveBookmark = { page -> viewModel.removeStudyDocNamedBookmark(page) },
            onCreateHierarchicalBookmark = { isFolder, parentId ->
                editingBookmarkItem = null
                bookmarkEditorIsFolder = isFolder
                bookmarkEditorParentId = parentId
                showHierarchicalBookmarkEditor = true
            },
            onEditHierarchicalBookmark = { item ->
                editingBookmarkItem = item
                bookmarkEditorIsFolder = item.isFolder
                bookmarkEditorParentId = item.parentId
                showHierarchicalBookmarkEditor = true
            },
            onDeleteHierarchicalBookmark = { bmId, deleteChildren ->
                viewModel.deleteStudyDocHierarchicalBookmark(bmId, deleteChildren)
            },
            onExportBookmarksJson = triggerExportBookmarksJson,
            onExportBookmarksMarkdown = triggerExportBookmarksMarkdown,
            onOpenBookmarkImport = { showBookmarkImportDialog = true },
            onClearHistory = { viewModel.clearStudyDocReadingHistory() },
            onOpenSearch = {
                drawerActionGeneration++
                focusManager.clearFocus()
                showSearchPanel = true
                showLayerPanel = false
                showCoverPanel = false
                showViewPanel = false
                coroutineScope.launch { drawerState.close() }
                showExpandedRail = false
            },
            onCloseDrawer = {
                drawerActionGeneration++
                focusManager.clearFocus()
                coroutineScope.launch { drawerState.close() }
                showExpandedRail = false
            },
            requestedSectionKey = requestedDrawerSectionKey,
            onClearRequestedSection = { requestedDrawerSectionKey = null },
            sessionKey = activeSessionKey
        )
    }

    // [DEPRECATED 2026-12-10] Reason: rememberStableSafeDrawingPadding latched systemBars top/bottom height while bars are hidden, causing flicker/padding gap on entry. Use displayCutout-only insets in fullscreen reader. Restore if: systemBars stay visible in reader.
    // val readerSafeInsets = rememberStableSafeDrawingPadding()
    val readerSafeInsets = rememberFullscreenCutoutPadding()
    val readerLayoutDir = LocalLayoutDirection.current

    val readerBodyContent: @Composable (metrics: PdfResponsiveWorkspaceMetrics) -> Unit = { metrics ->
        val isExpandedWidth = metrics.isExpandedTablet
        val screenWidthPx = metrics.estimatedTargetWidthPx
        LaunchedEffect(document.id, currentPage, zoomScale, readingMode, screenWidthPx) {
            if (readingMode == ReadingMode.SINGLE_PAGE) {
                val targetWidthPx = (screenWidthPx * zoomScale).roundToInt().coerceIn(480, 2400)
                viewModel.requestRenderStudyDocPage(currentPage, targetWidthPx)
            }
        }
        val stageBgColor = if (isPresentationMode) Color(0xFF0B0F17) else colors.background
        val expandedRailActive = !isPresentationMode && isExpandedWidth && showExpandedRail
        val stageSafeInsets = PaddingValues(
            start = if (expandedRailActive) 0.dp else readerSafeInsets.calculateStartPadding(readerLayoutDir),
            top = readerSafeInsets.calculateTopPadding(),
            end = readerSafeInsets.calculateEndPadding(readerLayoutDir),
            bottom = readerSafeInsets.calculateBottomPadding()
        )
        val openNavDrawerForSection: (String?) -> Unit = { sectionKey ->
            requestedDrawerSectionKey = sectionKey
            onTouchImmersiveChrome()
            val gen = ++drawerActionGeneration
            val targetSession = activeSessionKey
            if (isExpandedWidth) {
                if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                    showExpandedRail = true
                }
            } else {
                coroutineScope.launch {
                    if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                        drawerState.open()
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(stageBgColor)
        ) {
            if (expandedRailActive) {
                Surface(
                    color = colors.surface,
                    contentColor = colors.inkBold,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .padding(
                            start = readerSafeInsets.calculateStartPadding(readerLayoutDir),
                            top = readerSafeInsets.calculateTopPadding(),
                            bottom = readerSafeInsets.calculateBottomPadding()
                        )
                ) {
                    navDrawerContent()
                }
            }

            val showBottomDock = effectiveChromeVisible &&
                quickActionConfig.visible &&
                quickActionConfig.actions.isNotEmpty()
            val hudBottomEnd = !showFloatingPageHud && !isPresentationMode

            PdfReaderSlotHost(
                safeInsets = stageSafeInsets,
                topChromeVisible = effectiveChromeVisible,
                documentTabsVisible = effectiveChromeVisible && !tabBarHidden && metrics.showPersistentTabStrip && openSessions.isNotEmpty(),
                bottomDockVisible = showBottomDock,
                stageBackgroundColor = stageBgColor,
                floatingHudAlignment = if (hudBottomEnd) Alignment.BottomEnd else Alignment.BottomCenter,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                topChromeContent = {
                    // Compact Top Command Bar (strict separation: Hamburger Nav vs Three-Dot Overflow)
                    PdfStudioTopCommandBar(
                        document = document,
                        activeSession = activeTabSession,
                        openSessions = openSessions,
                        closedSessionsCount = closedSessions.size,
                        currentPage = currentPage,
                        isCurrentBookmarked = isCurrentBookmarked,
                        showViewPanel = showViewPanel,
                        showSearchPanel = showSearchPanel,
                        isExporting = isExporting,
                        isSplitActive = splitDirection != SplitDirection.NONE,
                        metrics = metrics,
                        onBackToLibrary = { viewModel.closeActiveStudyDocument() },
                        onToggleNavDrawer = {
                            onTouchImmersiveChrome()
                            val gen = ++drawerActionGeneration
                            val targetSession = activeSessionKey
                            if (isExpandedWidth) {
                                if (showExpandedRail) focusManager.clearFocus()
                                showExpandedRail = !showExpandedRail
                            } else {
                                coroutineScope.launch {
                                    if (drawerActionGeneration != gen || activeSessionKey != targetSession) return@launch
                                    if (drawerState.isOpen) {
                                        focusManager.clearFocus()
                                        drawerState.close()
                                    } else {
                                        drawerState.open()
                                    }
                                }
                            }
                        },
                        onOpenDirectJump = {
                            onTouchImmersiveChrome()
                            directJumpInput = (currentPage + 1).toString()
                            directJumpError = null
                            showDirectJumpDialog = true
                        },
                        onToggleSearch = {
                            onTouchImmersiveChrome()
                            showSearchPanel = !showSearchPanel
                            if (showSearchPanel) {
                                showLayerPanel = false
                                showCoverPanel = false
                                showViewPanel = false
                            }
                        },
                        onToggleBookmarkDialog = {
                            onTouchImmersiveChrome()
                            editingBookmarkItem = currentHierBookmarkOnPage
                            bookmarkEditorIsFolder = false
                            bookmarkEditorParentId = currentHierBookmarkOnPage?.parentId
                            showHierarchicalBookmarkEditor = true
                        },
                        onOpenTabManager = {
                            onTouchImmersiveChrome()
                            showTabManagerDialog = true
                        },
                        onAddFromLibrary = { viewModel.closeActiveStudyDocument() },
                        onImportFromDevice = {
                            onTouchImmersiveChrome()
                            addTabImportLauncher.launch(arrayOf("application/pdf", "image/*"))
                        },
                        onOpenRecentHistory = { openNavDrawerForSection("HISTORY") },
                        onDuplicateCurrentView = {
                            onTouchImmersiveChrome()
                            val sid = activeTabSession?.sessionId
                            if (sid != null) {
                                viewModel.duplicatePdfTabSession(sid)
                            } else {
                                viewModel.openStudyDocument(document.id)
                            }
                        },
                        onToggleViewPanel = {
                            onTouchImmersiveChrome()
                            showViewPanel = !showViewPanel
                            if (showViewPanel) {
                                showLayerPanel = false
                                showCoverPanel = false
                                showSearchPanel = false
                            }
                        },
                        onEnterPresentationMode = { viewModel.setStudyDocPresentationMode(true) },
                        onToggleSplitScreen = {
                            onTouchImmersiveChrome()
                            if (splitDirection != SplitDirection.NONE) {
                                viewModel.exitPdfSplitScreen()
                            } else {
                                requestStartSplitScreen(SplitDirection.VERTICAL, null)
                            }
                        },
                        onOpenGroupsAndPresets = {
                            onTouchImmersiveChrome()
                            showGroupsPresetsDialog = true
                        },
                        onShowDocumentInfo = {
                            onTouchImmersiveChrome()
                            infoTargetDoc = document
                        },
                        onExportAnnotatedPdf = triggerExportAnnotatedPdf,
                        onShareAnnotatedPdf = triggerShareAnnotatedPdf,
                        onOpenSettings = {
                            onTouchImmersiveChrome()
                            showSettingsDialog = true
                        },
                        onReopenLastClosedTab = {
                            onTouchImmersiveChrome()
                            viewModel.reopenLastClosedPdfTab()
                        },
                        workspaceVisibility = workspaceVisibility,
                        onSetWorkspaceVisibility = { viewModel.setPdfWorkspaceVisibility(it) },
                        isAnnotationActive = !quickActionConfig.floatingToolbarCollapsed && activeTool != StudioTool.PAN_ZOOM,
                        onOpenPageOverview = { openNavDrawerForSection("PAGES") },
                        onToggleQuickAnnotation = {
                            onTouchImmersiveChrome()
                            if (interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION) {
                                viewModel.setPdfInteractionMode(PdfAnnotationInteractionMode.READING_ANNOTATION)
                            }
                            viewModel.updatePdfQuickActionConfig(
                                quickActionConfig.copy(
                                    floatingToolbarCollapsed = !quickActionConfig.floatingToolbarCollapsed
                                )
                            )
                        },
                        interactionMode = interactionMode,
                        onSetInteractionMode = { mode ->
                            onTouchImmersiveChrome()
                            viewModel.setPdfInteractionMode(mode)
                        },
                        tabBarHidden = tabBarHidden,
                        onToggleTabBarHidden = {
                            onTouchImmersiveChrome()
                            viewModel.togglePdfTabBarHidden()
                        },
                        onOpenTabSwitcher = {
                            onTouchImmersiveChrome()
                            showTabSwitcherSheet = true
                        },
                        onOpenAudioRecorder = {
                            onTouchImmersiveChrome()
                            showAudioSheet = true
                        },
                        isRecordingAudio = audioController.isRecording,
                        recordingElapsedSec = audioController.recordingElapsedSec,
                        onCycleReadingMode = {
                            onTouchImmersiveChrome()
                            viewModel.cyclePdfReadingModeStage()
                        },
                        onToggleHideDrawnAnnotations = {
                            onTouchImmersiveChrome()
                            viewModel.togglePdfHideDrawnAnnotations()
                        },
                        onToggleChromeCollapsed = {
                            isChromeCollapsed = true
                            showCollapsedPenCapsule = false
                            showMoreDrawer = false
                            showSearchPanel = false
                            showViewPanel = false
                            showLayerPanel = false
                            showCoverPanel = false
                            showFloatingPageHud = false
                        }
                    )

                    // [DEPRECATED 2026-12-08] Reason: Replaced top-docked annotation bar with movable/dockable/collapsible PdfStudioFloatingAnnotationToolbar inside the reading stage Box for vertical space efficiency. Restore if: reverting floating stage toolbar.
                    // PdfStudioToolBar(...)

                    // Collapsible View / Reading Modes / Appearance / Zoom / Navigation Panel
                    AnimatedVisibility(visible = showViewPanel) {
                        Surface(
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            shape = RoundedCornerShape(tokens.cardRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("pdf_view_controls_panel")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.goBackStudyDocPage() },
                                        enabled = backStack.isNotEmpty(),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pdf_jump_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Jump back in page history",
                                            tint = if (backStack.isNotEmpty()) colors.tealDark else colors.muted.copy(alpha = 0.35f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.goForwardStudyDocPage() },
                                        enabled = forwardStack.isNotEmpty(),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pdf_jump_forward_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Jump forward in page history",
                                            tint = if (forwardStack.isNotEmpty()) colors.tealDark else colors.muted.copy(alpha = 0.35f)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.setStudyDocZoom(ZoomMode.CUSTOM, (zoomScale - 0.25f).coerceIn(0.5f, 4.0f))
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pdf_zoom_out_btn")
                                    ) {
                                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = colors.inkBold)
                                    }
                                    Box {
                                        Surface(
                                            onClick = { showZoomMenu = true },
                                            shape = RoundedCornerShape(tokens.pillRadius),
                                            color = colors.surfaceVariant,
                                            border = BorderStroke(0.8.dp, colors.border),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_zoom_menu_btn")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                val zoomText = when (zoomMode) {
                                                    ZoomMode.FIT_WIDTH -> "Fit W"
                                                    ZoomMode.FIT_PAGE -> "Fit P"
                                                    ZoomMode.ACTUAL_100 -> "100%"
                                                    ZoomMode.CUSTOM -> "${(zoomScale * 100).roundToInt()}%"
                                                }
                                                Text(
                                                    text = zoomText,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.inkBold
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
                                                    viewModel.setStudyDocZoom(ZoomMode.FIT_WIDTH, 1.0f)
                                                    showZoomMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Fit Page") },
                                                onClick = {
                                                    viewModel.setStudyDocZoom(ZoomMode.FIT_PAGE, 1.0f)
                                                    showZoomMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("100% Actual Size") },
                                                onClick = {
                                                    viewModel.setStudyDocZoom(ZoomMode.ACTUAL_100, 1.0f)
                                                    showZoomMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Custom %…") },
                                                onClick = {
                                                    customZoomInput = (zoomScale * 100).roundToInt().toString()
                                                    showZoomMenu = false
                                                    showCustomZoomDialog = true
                                                }
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.setStudyDocZoom(ZoomMode.CUSTOM, (zoomScale + 0.25f).coerceIn(0.5f, 4.0f))
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pdf_zoom_in_btn")
                                    ) {
                                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = colors.inkBold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.rotateStudyDocPage(currentPage, 90) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("pdf_rotate_page_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RotateRight,
                                            contentDescription = "Rotate current page 90 degrees",
                                            tint = colors.inkBold
                                        )
                                    }
                                }

                                Text(
                                    text = "Reading Mode",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ReadingMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = readingMode == mode,
                                            onClick = { viewModel.setStudyDocReadingMode(mode) },
                                            label = { Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.tealLight,
                                                selectedLabelColor = colors.tealDark
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_reading_mode_${mode.wireName}")
                                        )
                                    }
                                }

                                Text(
                                    text = "Page Appearance",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ReadingAppearance.entries.forEach { app ->
                                        FilterChip(
                                            selected = readingAppearance == app,
                                            onClick = { viewModel.setStudyDocReadingAppearance(app) },
                                            label = { Text(app.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = colors.tealLight,
                                                selectedLabelColor = colors.tealDark
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("pdf_appearance_${app.wireName}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Brightness ${(brightness * 100).roundToInt()}%", fontSize = 10.5.sp, color = colors.inkMuted)
                                        Slider(
                                            value = brightness,
                                            onValueChange = { viewModel.setStudyDocBrightnessAndContrast(it, contrast) },
                                            valueRange = 0.65f..1.4f,
                                            colors = SliderDefaults.colors(thumbColor = colors.teal, activeTrackColor = colors.teal)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Contrast ${(contrast * 100).roundToInt()}%", fontSize = 10.5.sp, color = colors.inkMuted)
                                        Slider(
                                            value = contrast,
                                            onValueChange = { viewModel.setStudyDocBrightnessAndContrast(brightness, it) },
                                            valueRange = 0.65f..1.4f,
                                            colors = SliderDefaults.colors(thumbColor = colors.teal, activeTrackColor = colors.teal)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Reading Ruler Line-Guide", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.inkBold)
                                    Switch(
                                        checked = readingRuler.enabled,
                                        onCheckedChange = {
                                            viewModel.updateStudyDocReadingRuler(readingRuler.copy(enabled = it))
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.teal),
                                        modifier = Modifier.testTag("pdf_reading_ruler_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (viewerPrefs.pageRotations.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { viewModel.resetStudyDocPageRotations() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Reset Rotations", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (brightness != 1f || contrast != 1f) {
                                        OutlinedButton(
                                            onClick = { viewModel.setStudyDocBrightnessAndContrast(1f, 1f) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Reset Filters", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Reading progress bar & Named Bookmark chips strip
                    LinearProgressIndicator(
                        progress = { (readProgressPct / 100f).coerceIn(0f, 1f) },
                        color = colors.teal,
                        trackColor = colors.borderLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )

                    if (namedBookmarks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceVariant)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = "Saved page bookmarks",
                                tint = colors.amber,
                                modifier = Modifier.size(15.dp)
                            )
                            namedBookmarks.forEach { bm ->
                                val isActive = bm.page == currentPage
                                Surface(
                                    onClick = { viewModel.selectStudyDocPage(bm.page) },
                                    shape = RoundedCornerShape(tokens.pillRadius),
                                    color = if (isActive) colors.amberLight else colors.surface,
                                    border = BorderStroke(1.dp, if (isActive) colors.amber else colors.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_named_bookmark_chip_${bm.page}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "p.${bm.page + 1}: ${bm.label.ifBlank { "Bookmark" }}",
                                            fontSize = 11.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                            color = colors.inkBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 160.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearchPanel) {
                        // [DEPRECATED 2026-12-08] Reason: Replaced basic inline search Surface with Stage 3 PdfStudioSearchPanel supporting multi-scope, exact/whole-word/case filters, source filters, Prev/Next, and incremental background indexing. Restore if: reverting Stage 3 search.
                        PdfStudioSearchPanel(
                            queryDraft = searchDraft,
                            activeQuery = docSearchQuery,
                            filters = searchFilters,
                            results = docSearchResults,
                            activeResultIndex = activeSearchMatchIndex,
                            isSearching = isSearchingDoc,
                            isStale = searchResultsStale,
                            progress = docSearchProgress,
                            indexSummary = docIndexSummary,
                            currentDocId = document.id,
                            currentPage = currentPage,
                            totalPages = document.pageCount,
                            onQueryDraftChange = { searchDraft = it },
                            onUpdateFilters = { next -> viewModel.updateStudyDocSearchFilters(next) },
                            onSubmitSearch = { q -> viewModel.searchStudyDoc(q) },
                            onCancelSearch = { viewModel.cancelStudyDocSearch() },
                            onClearSearch = {
                                searchDraft = ""
                                viewModel.clearStudyDocSearch()
                            },
                            onSelectMatch = { idx -> viewModel.selectStudyDocSearchMatch(idx) },
                            onStepMatch = { delta -> viewModel.stepStudyDocSearchMatch(delta) },
                            onStartOrResumeIndexing = { viewModel.startOrResumeStudyDocIndexing(false) },
                            onPauseIndexing = { viewModel.pauseStudyDocIndexing() },
                            onInvalidateCurrentPage = { viewModel.invalidateStudyDocPageIndex(document.id, currentPage) },
                            onClosePanel = { showSearchPanel = false }
                        )
                    }

                    AnimatedVisibility(visible = showLayerPanel) {
                        PdfStudioLayerVisibilityPanel(
                            viewerPrefs = viewerPrefs,
                            selectedClearLayer = selectedClearLayer,
                            onSelectClearLayer = { selectedClearLayer = it },
                            onToggleShowAll = { viewModel.toggleStudyDocShowAllAnnotations() },
                            onToggleLayer = { viewModel.toggleStudyDocLayerVisibility(it) },
                            onClearSelectedLayer = { viewModel.clearStudyDocLayer(selectedClearLayer) },
                            onClearCurrentPage = { viewModel.clearStudyDocPage() },
                            onOpenNotesList = {
                                showLayerPanel = false
                                openNavDrawerForSection("NOTES")
                            }
                        )
                    }

                    AnimatedVisibility(visible = showCoverPanel) {
                        PdfStudioCoverSheetPanel(
                            coverSheet = viewerPrefs.coverSheet,
                            onUpdateCoverSheet = { viewModel.updateStudyDocCoverSheet(it) }
                        )
                    }

                    if (activeTool == StudioTool.OCR_CROP || isRunningOcr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.tealLight)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isRunningOcr) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = colors.tealDark, strokeWidth = 2.dp)
                                Text(
                                    text = "Extracting cropped text with offline OCR…",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark
                                )
                            } else {
                                Text(
                                    text = "OCR Crop: Drag a box around a question or note to extract into MCQ Creator.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.tealDark
                                )
                            }
                        }
                    }

                    if (isExporting) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.tealLight)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = colors.tealDark, strokeWidth = 2.dp)
                            Text(
                                text = "Rendering annotated PDF copy (original file untouched)…",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark
                            )
                        }
                    }
                },
                documentTabsContent = {
                    PdfStudioDocumentTabStrip(
                        sessions = openSessions,
                        documentsById = documentsById,
                        tabGroups = tabGroups,
                        activeSessionId = activeTabSession?.sessionId,
                        closedSessionsCount = closedSessions.size,
                        metrics = metrics,
                        onActivateTab = {
                            onTouchImmersiveChrome()
                            viewModel.activatePdfTabSession(it)
                        },
                        onCloseTab = {
                            onTouchImmersiveChrome()
                            viewModel.closePdfTabSession(it)
                        },
                        onAddFromLibrary = { viewModel.closeActiveStudyDocument() },
                        onDuplicateTab = {
                            onTouchImmersiveChrome()
                            viewModel.duplicatePdfTabSession(it)
                        },
                        onTogglePin = {
                            onTouchImmersiveChrome()
                            viewModel.togglePinPdfTab(it)
                        },
                        onToggleLock = {
                            onTouchImmersiveChrome()
                            viewModel.toggleLockPdfTab(it)
                        },
                        onCloseOthers = { viewModel.closeOtherPdfTabSessions(it) },
                        onCloseToRight = { viewModel.closePdfTabSessionsToRight(it) },
                        onCloseUnpinned = { viewModel.closeUnpinnedPdfTabSessions() },
                        onCloseAll = { viewModel.closeAllPdfTabSessions() },
                        onReopenLastClosed = { viewModel.reopenLastClosedPdfTab() },
                        onRequestRenameLabel = { renameTargetSession = it },
                        onRequestColorTag = { colorTagTargetSession = it },
                        onRequestMoveToGroup = { moveGroupTargetSession = it },
                        onOpenInSplitScreen = { targetSess ->
                            requestStartSplitScreen(SplitDirection.VERTICAL, targetSess.sessionId)
                        },
                        onShowDocumentInfo = { docEntity -> infoTargetDoc = docEntity },
                        onOpenTabManager = {
                            onTouchImmersiveChrome()
                            showTabManagerDialog = true
                        },
                        onImportFromDevice = {
                            onTouchImmersiveChrome()
                            addTabImportLauncher.launch(arrayOf("application/pdf", "image/*"))
                        },
                        onOpenRecentHistory = { openNavDrawerForSection("HISTORY") },
                        onDuplicateCurrentView = {
                            onTouchImmersiveChrome()
                            val sid = activeTabSession?.sessionId
                            if (sid != null) {
                                viewModel.duplicatePdfTabSession(sid)
                            } else {
                                viewModel.openStudyDocument(document.id)
                            }
                        },
                        onHideTabBar = {
                            onTouchImmersiveChrome()
                            viewModel.setPdfTabBarHidden(true)
                        }
                    )
                },
                stageContent = {
                    // Main Reader Stage (Single-Pane or Split-Screen Comparison + Floating Toolbar)
                    val renderPrimaryViewport: @Composable (Int) -> Unit = { paneWidthPx ->
                        when (readingMode) {
                            ReadingMode.SINGLE_PAGE -> {
                                PdfStudioCanvasView(
                                    documentKey = "${activeSessionKey}_$currentPage",
                                    bitmap = bitmap,
                                    isRendering = isRendering,
                                    renderError = renderError,
                                    renderDiagnostic = renderDiagnostic,
                                    zoomScale = zoomScale,
                                    initialScrollOffset = currentScrollOffset,
                                    activeTool = activeTool,
                                    shapeVariant = shapeVariant,
                                    highlightVariant = highlightVariant,
                                    activeColorHex = activeColorHex,
                                    strokeWidthNorm = strokeWidthNorm,
                                    payload = pagePayload,
                                    masks = pageMasks,
                                    viewerPrefs = viewerPrefs,
                                    rotationDeg = viewerPrefs.rotationForPage(currentPage),
                                    zoomMode = zoomMode,
                                    readingAppearance = readingAppearance,
                                    brightness = brightness,
                                    contrast = contrast,
                                    pdfLinks = pdfLinksByPage[currentPage].orEmpty(),
                                    readingRuler = readingRuler,
                                    onUpdateReadingRuler = { viewModel.updateStudyDocReadingRuler(it) },
                                    onGoToInternalPage = { target -> viewModel.selectStudyDocPage(target, recordNavigationJump = true) },
                                    onOpenExternalUri = { uri -> pendingExternalUri = uri },
                                    onZoomChange = { nextScale -> viewModel.setStudyDocZoom(ZoomMode.CUSTOM, nextScale) },
                                    onRetryRender = {
                                        val targetW = (paneWidthPx * zoomScale).roundToInt()
                                        viewModel.requestRenderStudyDocPage(currentPage, targetW)
                                    },
                                    onUnlockDocument = {
                                        viewModel.requestUnlockStudyDoc(
                                            documentId = document.id,
                                            pageNumber = currentPage,
                                            reasonMessage = renderDiagnostic?.message
                                        )
                                    },
                                    onScrollOffsetChanged = { viewModel.updateStudyDocScrollOffset(it) },
                                    onMutatePage = { nextPayload, nextMasks ->
                                        viewModel.mutateStudyDocCurrentPage(nextPayload, nextMasks)
                                    },
                                    onToggleMaskReveal = { maskId -> viewModel.toggleStudyDocMaskReveal(maskId) },
                                    onUpdateCoverSheet = { cover -> viewModel.updateStudyDocCoverSheet(cover) },
                                    onOcrCropSelected = { normRect -> viewModel.runStudyDocOcrCrop(normRect) },
                                    onStageSingleTap = onStageSingleTap,
                                    cachedAspectRatio = viewModel.getCachedStudyDocPageAspectRatio(document.id, currentPage),
                                    onMeaningfulScrollDelta = revealFloatingPageHudPill,
                                    interactionBehavior = interactionBehavior,
                                    activePenPreset = activePenPreset,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            ReadingMode.CONTINUOUS -> {
                                key(activeSessionKey) {
                                    ContinuousPdfViewport(
                                        sessionKey = activeSessionKey,
                                        document = document,
                                        currentPage = currentPage,
                                        initialScrollOffsetPx = currentScrollOffset.roundToInt().coerceAtLeast(0),
                                        zoomScale = zoomScale,
                                        zoomMode = zoomMode,
                                        readingAppearance = readingAppearance,
                                        brightness = brightness,
                                        contrast = contrast,
                                        activeTool = activeTool,
                                        shapeVariant = shapeVariant,
                                        highlightVariant = highlightVariant,
                                        activeColorHex = activeColorHex,
                                        strokeWidthNorm = strokeWidthNorm,
                                        viewerPrefs = viewerPrefs,
                                        annotationsByPage = annotationsByPage,
                                        pdfLinksByPage = pdfLinksByPage,
                                        screenWidthPx = paneWidthPx,
                                        loadPageBitmap = { doc, page, targetW -> viewModel.loadStudyDocPageBitmap(doc, page, targetW) },
                                        loadPageResult = { doc, page, targetW -> viewModel.loadStudyDocPageWithDiagnostic(doc, page, targetW) },
                                        renderRetrySignal = renderRetryNonce,
                                        onRequestUnlockDocument = { docId, page, msg ->
                                            viewModel.requestUnlockStudyDoc(docId, page, msg)
                                        },
                                        getCachedAspectRatio = { docId, page -> viewModel.getCachedStudyDocPageAspectRatio(docId, page) },
                                        loadAspectRatio = { doc, page -> viewModel.loadStudyDocPageAspectRatio(doc, page) },
                                        onVisiblePageTracked = { page, targetW, scrollOff ->
                                            viewModel.onStudyDocVisiblePageTracked(page, targetW, scrollOff)
                                        },
                                        onMeaningfulScrollDelta = revealFloatingPageHudPill,
                                        onMutatePage = { page, nextPayload, nextMasks -> viewModel.mutateStudyDocPage(page, nextPayload, nextMasks) },
                                        onToggleMaskRevealOnPage = { page, maskId -> viewModel.toggleStudyDocMaskRevealOnPage(page, maskId) },
                                        onUpdateCoverSheet = { viewModel.updateStudyDocCoverSheet(it) },
                                        onUpdateReadingRuler = { viewModel.updateStudyDocReadingRuler(it) },
                                        onGoToInternalPage = { target -> viewModel.selectStudyDocPage(target, recordNavigationJump = true) },
                                        onOpenExternalUri = { uri -> pendingExternalUri = uri },
                                        onZoomChange = { nextScale -> viewModel.setStudyDocZoom(ZoomMode.CUSTOM, nextScale) },
                                        onOcrCropSelected = { page, rect ->
                                            viewModel.selectStudyDocPage(page, recordNavigationJump = false)
                                            viewModel.runStudyDocOcrCrop(rect)
                                        },
                                        onStageSingleTap = onStageSingleTap,
                                        interactionBehavior = interactionBehavior,
                                        activePenPreset = activePenPreset,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            ReadingMode.TWO_PAGE -> {
                                TwoPageSpreadViewport(
                                    document = document,
                                    currentPage = currentPage,
                                    isExpandedWidth = isExpandedWidth && splitDirection == SplitDirection.NONE,
                                    zoomScale = zoomScale,
                                    zoomMode = zoomMode,
                                    readingAppearance = readingAppearance,
                                    brightness = brightness,
                                    contrast = contrast,
                                    activeTool = activeTool,
                                    shapeVariant = shapeVariant,
                                    highlightVariant = highlightVariant,
                                    activeColorHex = activeColorHex,
                                    strokeWidthNorm = strokeWidthNorm,
                                    viewerPrefs = viewerPrefs,
                                    annotationsByPage = annotationsByPage,
                                    pdfLinksByPage = pdfLinksByPage,
                                    screenWidthPx = paneWidthPx,
                                    loadPageBitmap = { doc, page, targetW -> viewModel.loadStudyDocPageBitmap(doc, page, targetW) },
                                    loadPageResult = { doc, page, targetW -> viewModel.loadStudyDocPageWithDiagnostic(doc, page, targetW) },
                                    renderRetrySignal = renderRetryNonce,
                                    onRequestUnlockDocument = { docId, page, msg ->
                                        viewModel.requestUnlockStudyDoc(docId, page, msg)
                                    },
                                    onMutatePage = { page, nextPayload, nextMasks -> viewModel.mutateStudyDocPage(page, nextPayload, nextMasks) },
                                    onToggleMaskRevealOnPage = { page, maskId -> viewModel.toggleStudyDocMaskRevealOnPage(page, maskId) },
                                    onUpdateCoverSheet = { viewModel.updateStudyDocCoverSheet(it) },
                                    onUpdateReadingRuler = { viewModel.updateStudyDocReadingRuler(it) },
                                    onGoToInternalPage = { target -> viewModel.selectStudyDocPage(target, recordNavigationJump = true) },
                                    onOpenExternalUri = { uri -> pendingExternalUri = uri },
                                    onZoomChange = { nextScale -> viewModel.setStudyDocZoom(ZoomMode.CUSTOM, nextScale) },
                                    onOcrCropSelected = { page, rect ->
                                        viewModel.selectStudyDocPage(page, recordNavigationJump = false)
                                        viewModel.runStudyDocOcrCrop(rect)
                                    },
                                    onStageSingleTap = onStageSingleTap,
                                    interactionBehavior = interactionBehavior,
                                    activePenPreset = activePenPreset,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (splitDirection == SplitDirection.NONE) {
                        renderPrimaryViewport(screenWidthPx)
                    } else {
                        val effectiveSecondaryNotes = splitSecondaryModeNotes ||
                            secondarySplitSession == null ||
                            secondarySplitDocument == null
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (effectiveChromeVisible) {
                                PdfStudioSplitControlBar(
                                    splitDirection = splitDirection,
                                    canSplitSideBySide = metrics.canSplitSideBySide,
                                    openSessions = openSessions,
                                    activeSessionId = activeTabSession?.sessionId,
                                    secondarySession = secondarySplitSession,
                                    documentsById = documentsById,
                                    isNotesMode = effectiveSecondaryNotes,
                                    onToggleDirection = {
                                        val nextDir = if (splitDirection == SplitDirection.VERTICAL) {
                                            SplitDirection.HORIZONTAL
                                        } else {
                                            SplitDirection.VERTICAL
                                        }
                                        if (nextDir == SplitDirection.VERTICAL && !metrics.canSplitSideBySide) {
                                            pendingNarrowSplitTargetSessionId = secondarySplitSession?.sessionId
                                            showNarrowSplitWarningDialog = true
                                        } else {
                                            viewModel.setPdfSplitScreen(nextDir, secondarySplitSession?.sessionId, splitRatio)
                                        }
                                    },
                                    onSwapPanes = { viewModel.swapPdfSplitPanes() },
                                    onSelectSecondarySession = { targetId ->
                                        splitSecondaryModeNotes = false
                                        viewModel.setPdfSplitScreen(splitDirection, targetId, splitRatio)
                                    },
                                    onDuplicatePrimaryIntoSplit = {
                                        val currentSessId = activeTabSession?.sessionId
                                        if (currentSessId != null) {
                                            viewModel.duplicatePdfTabSession(currentSessId)
                                        }
                                    },
                                    onSelectNotesMode = { splitSecondaryModeNotes = true },
                                    onExitSplit = {
                                        splitSecondaryModeNotes = false
                                        viewModel.exitPdfSplitScreen()
                                    }
                                )
                            }

                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                val containerDensity = LocalDensity.current
                                val totalExtentPx = with(containerDensity) {
                                    if (splitDirection == SplitDirection.VERTICAL) maxWidth.toPx() else maxHeight.toPx()
                                }
                                val primaryW = if (splitDirection == SplitDirection.VERTICAL) {
                                    (screenWidthPx * splitRatio).roundToInt().coerceIn(360, 2000)
                                } else {
                                    screenWidthPx
                                }
                                val secondaryW = if (splitDirection == SplitDirection.VERTICAL) {
                                    (screenWidthPx * (1f - splitRatio)).roundToInt().coerceIn(360, 2000)
                                } else {
                                    screenWidthPx
                                }
                                val clampedRatio = splitRatio.coerceIn(0.25f, 0.75f)
                                val renderSecondary: @Composable () -> Unit = {
                                    val secSess = secondarySplitSession
                                    val secDoc = secondarySplitDocument
                                    if (effectiveSecondaryNotes || secSess == null || secDoc == null) {
                                        PdfStudioQuickNotesSplitPane(
                                            notesText = splitScratchNotes,
                                            primaryTitle = document.title,
                                            primaryCurrentPage = currentPage,
                                            hasOtherPdfTabs = openSessions.any { it.sessionId != activeTabSession?.sessionId },
                                            onNotesChange = { viewModel.updatePdfSplitScratchNotes(it) },
                                            onSwitchBackToPdf = {
                                                splitSecondaryModeNotes = false
                                                val fallbackId = secondarySplitSession?.sessionId
                                                    ?: openSessions.firstOrNull { it.sessionId != activeTabSession?.sessionId }?.sessionId
                                                if (fallbackId != null) {
                                                    viewModel.setPdfSplitScreen(splitDirection, fallbackId, clampedRatio)
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        PdfStudioSecondaryDocumentPane(
                                            session = secSess,
                                            document = secDoc,
                                            viewerPrefs = secondarySplitEffectiveViewerPrefs,
                                            annotationsByPage = secondarySplitAnnotationsByPage,
                                            pdfLinksByPage = secondarySplitPdfLinksByPage,
                                            paneWidthPx = secondaryW,
                                            activeTool = activeTool,
                                            shapeVariant = shapeVariant,
                                            highlightVariant = highlightVariant,
                                            activeColorHex = activeColorHex,
                                            strokeWidthNorm = strokeWidthNorm,
                                            loadPageBitmap = { d, p, w -> viewModel.loadStudyDocPageBitmap(d, p, w) },
                                            loadPageResult = { d, p, w -> viewModel.loadStudyDocPageWithDiagnostic(d, p, w) },
                                            retrySignal = renderRetryNonce,
                                            onRequestUnlockDocument = { docId, page, msg ->
                                                viewModel.requestUnlockStudyDoc(docId, page, msg)
                                            },
                                            onSelectPage = { p -> viewModel.selectPdfSessionPage(secSess.sessionId, p) },
                                            onZoomChange = { mode, scale -> viewModel.setPdfSessionZoom(secSess.sessionId, mode, scale) },
                                            onCycleAppearance = { app -> viewModel.setPdfSessionReadingAppearance(secSess.sessionId, app) },
                                            onRotatePage = { pageIdx -> viewModel.rotatePdfSessionPage(secSess.sessionId, pageIdx, 90) },
                                            onMutatePage = { pageIdx, payload, masks ->
                                                viewModel.mutateStudyDocPageForDocument(secDoc.id, pageIdx, payload, masks)
                                            },
                                            onToggleMaskRevealOnPage = { pageIdx, maskId ->
                                                viewModel.toggleStudyDocMaskRevealForDocument(secDoc.id, pageIdx, maskId)
                                            },
                                            onUpdateCoverSheet = { cover -> viewModel.updateStudyDocCoverSheet(cover) },
                                            onUpdateReadingRuler = { ruler -> viewModel.updateStudyDocReadingRuler(ruler) },
                                            onOpenExternalUri = { uri -> pendingExternalUri = uri },
                                            interactionBehavior = resolvePdfInteractionBehavior(
                                                mode = interactionMode,
                                                viewerPrefs = secondarySplitEffectiveViewerPrefs
                                            ),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (splitDirection == SplitDirection.VERTICAL) {
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(clampedRatio)
                                                .fillMaxHeight()
                                        ) {
                                            renderPrimaryViewport(primaryW)
                                        }
                                        PdfStudioSplitDividerHandle(
                                            direction = SplitDirection.VERTICAL,
                                            totalExtentPx = totalExtentPx,
                                            currentRatio = clampedRatio,
                                            onRatioChange = { next ->
                                                viewModel.setPdfSplitScreen(
                                                    direction = SplitDirection.VERTICAL,
                                                    secondarySessionId = secondarySplitSession?.sessionId,
                                                    ratio = next
                                                )
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f - clampedRatio)
                                                .fillMaxHeight()
                                        ) {
                                            renderSecondary()
                                        }
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(clampedRatio)
                                                .fillMaxWidth()
                                        ) {
                                            renderPrimaryViewport(primaryW)
                                        }
                                        PdfStudioSplitDividerHandle(
                                            direction = SplitDirection.HORIZONTAL,
                                            totalExtentPx = totalExtentPx,
                                            currentRatio = clampedRatio,
                                            onRatioChange = { next ->
                                                viewModel.setPdfSplitScreen(
                                                    direction = SplitDirection.HORIZONTAL,
                                                    secondarySessionId = secondarySplitSession?.sessionId,
                                                    ratio = next
                                                )
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f - clampedRatio)
                                                .fillMaxWidth()
                                        ) {
                                            renderSecondary()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating, Movable, Vertical <-> Horizontal, Collapsible Annotation Capsule (Chunk 4C)
                    if (!isPresentationMode &&
                        interactionBehavior.showFloatingAnnotationToolbar &&
                        (effectiveChromeVisible || (isChromeCollapsed && showCollapsedPenCapsule))
                    ) {
                        PdfStudioFloatingAnnotationToolbar(
                            activeTool = activeTool,
                            shapeVariant = shapeVariant,
                            highlightVariant = highlightVariant,
                            activeColorHex = activeColorHex,
                            strokeWidthNorm = strokeWidthNorm,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            viewerPrefs = viewerPrefs,
                            showLayerPanel = showLayerPanel,
                            showCoverPanel = showCoverPanel,
                            // [DEPRECATED 2026-12-11] Legacy isDockedLeft / onToggleDockedSide replaced by free 2D XY capsule + orientation memory.
                            isCollapsed = if (isChromeCollapsed) false else quickActionConfig.floatingToolbarCollapsed,
                            onToggleCollapsed = {
                                onTouchImmersiveChrome()
                                if (isChromeCollapsed) {
                                    showCollapsedPenCapsule = false
                                } else {
                                    viewModel.updatePdfQuickActionConfig(
                                        quickActionConfig.copy(floatingToolbarCollapsed = !quickActionConfig.floatingToolbarCollapsed)
                                    )
                                }
                            },
                            onSelectTool = { tool ->
                                onTouchImmersiveChrome()
                                activeTool = tool
                                viewModel.updatePdfQuickActionConfig(
                                    quickActionConfig.copy(floatingCapsuleActiveTool = tool)
                                )
                            },
                            onSelectShapeVariant = {
                                onTouchImmersiveChrome()
                                shapeVariant = it
                            },
                            onSelectHighlightVariant = {
                                onTouchImmersiveChrome()
                                highlightVariant = it
                            },
                            onSelectColorHex = {
                                onTouchImmersiveChrome()
                                activeColorHex = it
                                viewModel.updatePdfQuickActionConfig(
                                    quickActionConfig.copy(floatingCapsuleColorHex = it)
                                )
                            },
                            onSelectStrokeWidth = {
                                onTouchImmersiveChrome()
                                strokeWidthNorm = it
                                viewModel.updatePdfQuickActionConfig(
                                    quickActionConfig.copy(floatingCapsuleStrokeWidthNorm = it)
                                )
                            },
                            quickActionConfig = quickActionConfig,
                            isLandscape = metrics.isLandscape,
                            onUpdateQuickActionConfig = { nextCfg ->
                                onTouchImmersiveChrome()
                                viewModel.updatePdfQuickActionConfig(nextCfg)
                            },
                            onActivePenPresetChanged = { preset ->
                                activePenPreset = preset
                            },
                            onUndo = {
                                onTouchImmersiveChrome()
                                viewModel.undoStudyDocPage()
                            },
                            onRedo = {
                                onTouchImmersiveChrome()
                                viewModel.redoStudyDocPage()
                            },
                            onToggleShowAll = {
                                onTouchImmersiveChrome()
                                viewModel.toggleStudyDocShowAllAnnotations()
                            },
                            onToggleLayerPanel = {
                                onTouchImmersiveChrome()
                                showLayerPanel = !showLayerPanel
                                if (showLayerPanel) {
                                    showCoverPanel = false
                                    showSearchPanel = false
                                    showViewPanel = false
                                }
                            },
                            onToggleCoverPanel = {
                                onTouchImmersiveChrome()
                                showCoverPanel = !showCoverPanel
                                if (showCoverPanel) {
                                    showLayerPanel = false
                                    showSearchPanel = false
                                    showViewPanel = false
                                }
                            }
                        )
                    }

                    // Non-collapsed "Annotations Hidden" indicator & quick-restore pill
                    if (!isPresentationMode && effectiveChromeVisible && interactionBehavior.showHiddenAnnotationsBanner) {
                        Surface(
                            onClick = { viewModel.setPdfInteractionMode(PdfAnnotationInteractionMode.READING_ANNOTATION) },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.navyBanner.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, colors.amber),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_annotations_hidden_banner_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Annotations are hidden. Tap to show notes.",
                                    tint = colors.amber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Annotations Hidden • Show Notes",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.navyBannerText
                                )
                            }
                        }
                    }

                    // Flexcil Collapsed Chrome Corner Floating Pills (`<-`, Pen, Mode, Show Notes, Tabs | Mic, `^`)
                    if (!isPresentationMode && isChromeCollapsed) {
                        PdfStudioCollapsedCornerHud(
                            interactionMode = interactionMode,
                            isRecordingAudio = audioController.isRecording,
                            recordingElapsedSeconds = audioController.elapsedSeconds,
                            audioClipsCount = audioController.clips.size,
                            isTabBarHidden = tabBarHidden,
                            openTabsCount = openSessions.size.coerceAtLeast(1),
                            isPenLauncherActive = showCollapsedPenCapsule,
                            onBack = { viewModel.closeActiveStudyDocument() },
                            onLaunchPenCapsule = {
                                if (interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION) {
                                    viewModel.setPdfInteractionMode(PdfAnnotationInteractionMode.READING_ANNOTATION)
                                    showCollapsedPenCapsule = true
                                } else {
                                    showCollapsedPenCapsule = !showCollapsedPenCapsule
                                }
                            },
                            onSelectInteractionMode = { mode -> viewModel.setPdfInteractionMode(mode) },
                            onCycleReadingMode = { viewModel.cyclePdfReadingModeStage() },
                            onToggleHideDrawnAnnotations = { viewModel.togglePdfHideDrawnAnnotations() },
                            onOpenTabSwitcher = { showTabSwitcherSheet = true },
                            onOpenAudioSheet = { showAudioSheet = true },
                            onExpandChrome = {
                                isChromeCollapsed = false
                                showCollapsedPenCapsule = false
                            }
                        )
                    }

                    // Conflict-free Immersive Reveal / Exit Distraction-Free Floating Pill (when not in Collapsed Chrome)
                    if (!isPresentationMode && !effectiveChromeVisible && !isChromeCollapsed) {
                        val isImmersiveMode = workspaceVisibility == WorkspaceVisibility.IMMERSIVE
                        Surface(
                            onClick = {
                                if (isImmersiveMode) {
                                    isImmersiveChromeRevealed = true
                                    immersiveInteractionNonce++
                                } else {
                                    viewModel.setPdfWorkspaceVisibility(WorkspaceVisibility.STANDARD)
                                }
                            },
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.navyBanner.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, colors.teal),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .heightIn(min = 48.dp)
                                .testTag(if (isImmersiveMode) "pdf_immersive_reveal_btn" else "pdf_exit_distraction_free_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isImmersiveMode) Icons.Default.Tune else Icons.Default.FullscreenExit,
                                    contentDescription = if (isImmersiveMode) "Reveal workspace controls" else "Exit distraction-free mode",
                                    tint = colors.navyBannerText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isImmersiveMode) "Controls" else "Exit Focus",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.navyBannerText
                                )
                            }
                        }
                    }

                    if (showTabSwitcherSheet) {
                        PdfStudioTabSwitcherSheet(
                            openSessions = openSessions,
                            activeSessionId = activeTabSession?.sessionId,
                            documentsById = documentsById,
                            closedSessionsCount = closedSessions.size,
                            isTabBarHidden = tabBarHidden,
                            loadCoverThumbnail = { docEntity -> viewModel.loadStudyDocThumbnailBitmap(docEntity, 0) },
                            onToggleHideTabBar = { viewModel.togglePdfTabBarHidden() },
                            onActivateTab = { sid -> viewModel.activatePdfTabSession(sid) },
                            onCloseTab = { sid -> viewModel.closePdfTabSession(sid) },
                            onCloseOtherTabs = { sid -> viewModel.closeOtherPdfTabSessions(sid) },
                            onCloseAllTabs = { viewModel.closeAllPdfTabSessions() },
                            onReopenLastClosed = { viewModel.reopenLastClosedPdfTab() },
                            onAddFromLibrary = { viewModel.closeActiveStudyDocument() },
                            onOpenFullTabManager = { showTabManagerDialog = true },
                            onDismiss = { showTabSwitcherSheet = false }
                        )
                    }

                    if (showAudioSheet) {
                        PdfStudioAudioRecorderSheet(
                            documentTitle = document.title,
                            controller = audioController,
                            onDismiss = { showAudioSheet = false }
                        )
                    }
                },
                floatingPageHudContent = {
                    if (isPresentationMode) {
                        // Presentation Floating Bottom HUD (slotted into FloatingPageHudSlot)
                        Surface(
                            shape = RoundedCornerShape(tokens.pillRadius),
                            color = colors.navyBanner.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, colors.teal),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("pdf_presentation_hud")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.selectStudyDocPage(currentPage - 1) },
                                    enabled = currentPage > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous slide/page", tint = colors.navyBannerText)
                                }
                                Text(
                                    text = "${currentPage + 1} / ${document.pageCount}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.navyBannerText
                                )
                                IconButton(
                                    onClick = { viewModel.selectStudyDocPage(currentPage + 1) },
                                    enabled = currentPage + 1 < document.pageCount,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Next slide/page", tint = colors.navyBannerText)
                                }
                                Button(
                                    onClick = { viewModel.setStudyDocPresentationMode(false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_presentation_exit_btn")
                                ) {
                                    Icon(Icons.Default.FullscreenExit, contentDescription = null, tint = contrastOn(colors.teal), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Exit", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                                }
                            }
                        }
                    } else {
                        val activeChapterTitle = remember(embeddedOutlines, viewerPrefs.customOutline, currentPage) {
                            resolveActiveOutlineChapterTitle(
                                embeddedOutlines = embeddedOutlines,
                                customOutlines = viewerPrefs.customOutline,
                                pageIndex = currentPage
                            )
                        }
                        PdfStudioFloatingPageHud(
                            currentPage = currentPage,
                            pageCount = document.pageCount,
                            chapterTitle = activeChapterTitle,
                            expanded = showFloatingPageHud,
                            pillVisible = true,
                            alignEnd = hudBottomEnd,
                            onExpandedChange = { nextExpanded ->
                                showFloatingPageHud = nextExpanded
                                if (nextExpanded) {
                                    revealFloatingPageHudPill()
                                    onTouchImmersiveChrome()
                                }
                            },
                            onJumpToPage = { page, record ->
                                revealFloatingPageHudPill()
                                onTouchImmersiveChrome()
                                viewModel.selectStudyDocPage(page, recordNavigationJump = record)
                            }
                        )
                    }
                },
                bottomDockContent = {
                    /*
                     * [DEPRECATED 2026-12-09]
                     * Reason: Chunk 4B replaced the permanently mounted full-width bottom page scrubber with the floating `14 / 128` pill and expandable navigator (`PdfStudioFloatingPageHud`) inside `FloatingPageHudSlot`.
                     * Restore if: reverting to an always-visible bottom full-width page slider bar.
                     *
                     * if (document.pageCount > 1) { ... }
                     */

                    // Slim 4-Icon Bottom Bar (zero blank space when hidden)
                    if (quickActionConfig.visible && quickActionConfig.actions.isNotEmpty()) {
                        PdfStudioBottomQuickActionBar(
                            config = quickActionConfig,
                            metrics = metrics,
                            isAnnotationActive = !quickActionConfig.floatingToolbarCollapsed && activeTool != StudioTool.PAN_ZOOM,
                            isSplitActive = splitDirection != SplitDirection.NONE,
                            isCoverActive = viewerPrefs.coverSheet.enabled || showCoverPanel,
                            openTabsCount = openSessions.size,
                            isInspectorActive = showLayerPanel,
                            isMoreActive = showMoreDrawer,
                            onAction = { actionId ->
                                onTouchImmersiveChrome()
                                when (actionId) {
                                    QuickActionId.LIBRARY -> viewModel.closeActiveStudyDocument()
                                    QuickActionId.SEARCH -> {
                                        showSearchPanel = !showSearchPanel
                                        if (showSearchPanel) {
                                            showLayerPanel = false
                                            showCoverPanel = false
                                            showViewPanel = false
                                        }
                                    }
                                    QuickActionId.ANNOTATE -> {
                                        if (quickActionConfig.floatingToolbarCollapsed) {
                                            viewModel.updatePdfQuickActionConfig(
                                                quickActionConfig.copy(floatingToolbarCollapsed = false)
                                            )
                                        } else {
                                            viewModel.updatePdfQuickActionConfig(
                                                quickActionConfig.copy(floatingToolbarCollapsed = true)
                                            )
                                        }
                                    }
                                    QuickActionId.NOTES_INSPECTOR -> {
                                        showLayerPanel = !showLayerPanel
                                        if (showLayerPanel) {
                                            showCoverPanel = false
                                            showSearchPanel = false
                                            showViewPanel = false
                                        }
                                    }
                                    QuickActionId.BOOKMARKS_OUTLINE -> openNavDrawerForSection("OUTLINE")
                                    QuickActionId.PAGE_NAV -> openNavDrawerForSection("PAGES")
                                    QuickActionId.EXPORT_PRINT -> showExportPrintDialog = true
                                    QuickActionId.RECALL_COVER -> {
                                        viewModel.updateStudyDocCoverSheet(
                                            viewerPrefs.coverSheet.copy(enabled = !viewerPrefs.coverSheet.enabled)
                                        )
                                    }
                                    QuickActionId.SPLIT_SCREEN -> {
                                        if (splitDirection != SplitDirection.NONE) {
                                            splitSecondaryModeNotes = false
                                            viewModel.exitPdfSplitScreen()
                                        } else {
                                            requestStartSplitScreen(SplitDirection.VERTICAL, null)
                                        }
                                    }
                                    QuickActionId.TAB_MANAGER -> showTabManagerDialog = true
                                    QuickActionId.MORE -> {
                                        showMoreDrawer = true
                                    }
                                }
                            }
                        )
                    }
                }
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val responsiveMetrics = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = maxWidth.value,
            logicalHeightDp = maxHeight.value,
            density = density.density,
            fontScale = density.fontScale,
            layoutMode = tabLayoutMode,
            visibility = if (effectiveChromeVisible) WorkspaceVisibility.STANDARD else WorkspaceVisibility.DISTRACTION_FREE,
            openTabCount = openSessions.size.coerceAtLeast(1),
            quickActionVisible = effectiveChromeVisible && quickActionConfig.visible,
            tabBarHidden = tabBarHidden
        )
        SideEffect {
            isExpandedTabletLayout = responsiveMetrics.isExpandedTablet
            latestCanSplitSideBySide = responsiveMetrics.canSplitSideBySide
            latestLogicalWidthDp = responsiveMetrics.logicalWidthDp.roundToInt()
        }
        if (responsiveMetrics.isExpandedTablet) {
            readerBodyContent(responsiveMetrics)
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !isPresentationMode && activeTool == StudioTool.PAN_ZOOM,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = colors.surface,
                        drawerContentColor = colors.inkBold,
                        drawerTonalElevation = 0.dp,
                        windowInsets = WindowInsets(0),
                        modifier = Modifier
                            .widthIn(min = 270.dp, max = 330.dp)
                            .padding(
                                start = readerSafeInsets.calculateStartPadding(readerLayoutDir),
                                top = readerSafeInsets.calculateTopPadding(),
                                bottom = readerSafeInsets.calculateBottomPadding()
                            )
                    ) {
                        navDrawerContent()
                    }
                }
            ) {
                readerBodyContent(responsiveMetrics)
            }
        }
    }

    if (showMoreDrawer) {
        PdfStudioMoreDrawer(
            currentPage = currentPage,
            openTabsCount = openSessions.size.coerceAtLeast(1),
            closedSessionsCount = closedSessions.size,
            isSplitActive = splitDirection != SplitDirection.NONE,
            hideDrawnAnnotations = interactionMode == PdfAnnotationInteractionMode.READING_HIDE_ANNOTATIONS,
            isCoverActive = viewerPrefs.coverSheet.enabled,
            isCurrentBookmarked = isCurrentBookmarked,
            tabBarHidden = tabBarHidden,
            workspaceVisibility = workspaceVisibility,
            onDismiss = { showMoreDrawer = false },
            onOpenSettings = {
                onTouchImmersiveChrome()
                showSettingsDialog = true
            },
            onToggleSplitScreen = {
                onTouchImmersiveChrome()
                if (splitDirection != SplitDirection.NONE) {
                    splitSecondaryModeNotes = false
                    viewModel.exitPdfSplitScreen()
                } else {
                    requestStartSplitScreen(SplitDirection.VERTICAL, null)
                }
            },
            onToggleHideDrawnAnnotations = {
                onTouchImmersiveChrome()
                viewModel.togglePdfHideDrawnAnnotations()
            },
            onShowDocumentInfo = {
                onTouchImmersiveChrome()
                infoTargetDoc = document
            },
            onToggleSearch = {
                onTouchImmersiveChrome()
                showSearchPanel = !showSearchPanel
                if (showSearchPanel) {
                    showLayerPanel = false
                    showCoverPanel = false
                    showViewPanel = false
                }
            },
            onToggleViewPanel = {
                onTouchImmersiveChrome()
                showViewPanel = !showViewPanel
                if (showViewPanel) {
                    showLayerPanel = false
                    showCoverPanel = false
                    showSearchPanel = false
                }
            },
            onToggleCoverSheet = {
                onTouchImmersiveChrome()
                viewModel.updateStudyDocCoverSheet(
                    viewerPrefs.coverSheet.copy(enabled = !viewerPrefs.coverSheet.enabled)
                )
            },
            onToggleBookmark = {
                onTouchImmersiveChrome()
                editingBookmarkItem = currentHierBookmarkOnPage
                bookmarkEditorIsFolder = false
                bookmarkEditorParentId = currentHierBookmarkOnPage?.parentId
                showHierarchicalBookmarkEditor = true
            },
            onToggleTabBarHidden = {
                onTouchImmersiveChrome()
                viewModel.togglePdfTabBarHidden()
            },
            onOpenTabSwitcher = {
                onTouchImmersiveChrome()
                showTabSwitcherSheet = true
            },
            onOpenTabManager = {
                onTouchImmersiveChrome()
                showTabManagerDialog = true
            },
            onDuplicateCurrentView = {
                onTouchImmersiveChrome()
                val sid = activeTabSession?.sessionId
                if (sid != null) {
                    viewModel.duplicatePdfTabSession(sid)
                } else {
                    viewModel.openStudyDocument(document.id)
                }
            },
            onReopenLastClosedTab = {
                onTouchImmersiveChrome()
                viewModel.reopenLastClosedPdfTab()
            },
            onOpenRecentHistory = {
                requestedDrawerSectionKey = "HISTORY"
                onTouchImmersiveChrome()
                val gen = ++drawerActionGeneration
                val targetSession = activeSessionKey
                if (isExpandedTabletLayout) {
                    if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                        showExpandedRail = true
                    }
                } else {
                    coroutineScope.launch {
                        if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                            drawerState.open()
                        }
                    }
                }
            },
            onOpenGroupsAndPresets = {
                onTouchImmersiveChrome()
                showGroupsPresetsDialog = true
            },
            onEnterPresentationMode = { viewModel.setStudyDocPresentationMode(true) },
            onSetWorkspaceVisibility = { viewModel.setPdfWorkspaceVisibility(it) }
        )
    }

    // Direct Page Jump Dialog
    if (showDirectJumpDialog) {
        AlertDialog(
            onDismissRequest = { showDirectJumpDialog = false },
            containerColor = colors.surface,
            modifier = Modifier.testTag("pdf_direct_jump_dialog"),
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text(
                        text = "Go to Page (1–${document.pageCount})",
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = directJumpInput,
                        onValueChange = {
                            directJumpInput = it
                            directJumpError = null
                        },
                        label = { Text("Page number") },
                        singleLine = true,
                        isError = directJumpError != null,
                        supportingText = directJumpError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_direct_jump_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.selectStudyDocPage(0, recordNavigationJump = true)
                                showDirectJumpDialog = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("First (1)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.selectStudyDocPage(document.pageCount - 1, recordNavigationJump = true)
                                showDirectJumpDialog = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Last (${document.pageCount})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (val parsed = StudyDocumentGeometry.validateDirectPageInput(directJumpInput, document.pageCount)) {
                            is StudyDocumentGeometry.DirectPageParseResult.Valid -> {
                                viewModel.selectStudyDocPage(parsed.zeroBasedPage, recordNavigationJump = true)
                                showDirectJumpDialog = false
                            }
                            is StudyDocumentGeometry.DirectPageParseResult.Invalid -> {
                                directJumpError = parsed.errorMessage
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_direct_jump_confirm_btn")
                ) {
                    Text("Jump", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDirectJumpDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    // Custom Zoom % Dialog
    if (showCustomZoomDialog) {
        val parsedZoomPct = customZoomInput.trim().toIntOrNull()
        val isZoomValid = parsedZoomPct != null && parsedZoomPct in 50..400
        AlertDialog(
            onDismissRequest = { showCustomZoomDialog = false },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text("Custom Zoom Percentage", fontWeight = FontWeight.Bold, color = colors.inkBold)
                }
            },
            text = {
                OutlinedTextField(
                    value = customZoomInput,
                    onValueChange = { customZoomInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Zoom (50% – 400%)") },
                    singleLine = true,
                    isError = !isZoomValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val scale = ((parsedZoomPct ?: 100).coerceIn(50, 400)) / 100f
                        viewModel.setStudyDocZoom(ZoomMode.CUSTOM, scale)
                        showCustomZoomDialog = false
                    },
                    enabled = isZoomValid,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCustomZoomDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    // External PDF Hyperlink Confirmation Dialog
    pendingExternalUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingExternalUri = null },
            containerColor = colors.surface,
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text("Open External PDF Link?", fontWeight = FontWeight.Bold, color = colors.inkBold)
                }
            },
            text = {
                Text(
                    text = "This PDF hyperlink points to an external address:\n$uri",
                    fontSize = 12.sp,
                    color = colors.inkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                        }
                        pendingExternalUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Open Browser", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingExternalUri = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        )
    }

    // Settings Dialog inside Reader
    if (showSettingsDialog) {
        PdfStudioSettingsDialog(
            quotaState = quotaState,
            defaultAppearance = defaultAppearance,
            defaultReadingMode = defaultReadingMode,
            onDismiss = { showSettingsDialog = false },
            onSaveQuotaSettings = { preset, customMb, budgetEnabled, budgetMb, lockEnabled ->
                viewModel.updatePdfImportQuotaSettings(preset, customMb, budgetEnabled, budgetMb, lockEnabled)
            },
            onResetMonthlyQuota = { viewModel.resetPdfMonthlyQuota() },
            onSetDefaultAppearance = { viewModel.setDefaultPdfReadingAppearance(it) },
            onSetDefaultReadingMode = { viewModel.setDefaultPdfReadingMode(it) },
            tabLayoutMode = tabLayoutMode,
            onSetTabLayoutMode = { viewModel.setPdfTabLayoutMode(it) },
            restoreWorkspaceOnStartup = restoreWorkspaceOnStartup,
            onSetRestoreWorkspaceOnStartup = { viewModel.setPdfRestoreWorkspaceOnStartup(it) },
            workspaceVisibility = workspaceVisibility,
            onSetWorkspaceVisibility = { viewModel.setPdfWorkspaceVisibility(it) },
            quickActionConfig = quickActionConfig,
            onSaveQuickActionConfig = { viewModel.updatePdfQuickActionConfig(it) },
            onResetToolbars = { viewModel.resetPdfToolbarCustomisation() },
            immersiveSystemBars = true
        )
    }

    // [DEPRECATED 2026-12-08] Reason: Replaced flat Named Bookmarks dialog with Stage 3 PdfStudioBookmarkEditorDialog & PdfStudioBookmarkImportDialog supporting folders, category, colour, importance, passage anchors, and JSON/Markdown import/export. Restore if: reverting Stage 3 bookmarks.
    if (showHierarchicalBookmarkEditor) {
        PdfStudioBookmarkEditorDialog(
            initialItem = editingBookmarkItem,
            initialIsFolder = bookmarkEditorIsFolder,
            initialParentId = bookmarkEditorParentId,
            currentPage = currentPage,
            totalPages = document.pageCount,
            allBookmarks = hierarchicalBookmarks,
            onDismiss = {
                showHierarchicalBookmarkEditor = false
                editingBookmarkItem = null
            },
            onSave = { bookmarkId, title, isFolder, parentId, pageNumber, description, category, colorHex, importance, anchorSnippet ->
                viewModel.upsertStudyDocHierarchicalBookmark(
                    bookmarkId = bookmarkId,
                    title = title,
                    isFolder = isFolder,
                    parentId = parentId,
                    pageNumber = pageNumber,
                    description = description,
                    category = category,
                    colorHex = colorHex,
                    importance = importance,
                    anchorSnippet = anchorSnippet
                )
            },
            onDeleteExisting = { bmId ->
                viewModel.deleteStudyDocHierarchicalBookmark(bmId, deleteChildren = true)
            }
        )
    }

    if (showBookmarkImportDialog) {
        PdfStudioBookmarkImportDialog(
            onDismiss = { showBookmarkImportDialog = false },
            onPickFile = { replaceExisting ->
                pendingBookmarkImportReplace = replaceExisting
                importBookmarksLauncher.launch(arrayOf("application/json", "text/markdown", "text/plain", "*/*"))
            },
            onImportRaw = { rawContent, isMarkdown, replaceExisting ->
                viewModel.importStudyDocBookmarks(rawContent, isMarkdown, replaceExisting)
            }
        )
    }

    // OCR-to-MCQ Bridge Dialog
    ocrResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.clearStudyDocOcrResult() },
            containerColor = colors.surface,
            modifier = Modifier.testTag("pdf_ocr_bridge_dialog"),
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text(
                        text = "OCR Crop (Page ${result.pageNumber + 1})",
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Review or edit extracted text, then send it to MCQ Creator or append questions directly to the active paper.",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                    OutlinedTextField(
                        value = ocrEditedText,
                        onValueChange = { ocrEditedText = it },
                        label = { Text("Extracted Question / Study Text") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_ocr_bridge_text_input")
                    )
                    if (currentPaper != null) {
                        OutlinedButton(
                            onClick = {
                                val text = ocrEditedText.trim()
                                if (text.isNotEmpty()) {
                                    viewModel.appendQuestionsFromRawText(text)
                                    viewModel.clearStudyDocOcrResult()
                                }
                            },
                            enabled = ocrEditedText.isNotBlank(),
                            border = BorderStroke(1.dp, colors.teal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pdf_ocr_append_paper_btn")
                        ) {
                            Icon(Icons.Default.PostAdd, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Append to Current Paper (${currentPaper?.metadata?.title ?: "Active"})",
                                fontWeight = FontWeight.Bold,
                                color = colors.tealDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = ocrEditedText.trim()
                        if (text.isNotEmpty()) {
                            viewModel.clearStudyDocOcrResult()
                            viewModel.openInputSheetWithDraft(text)
                        }
                    },
                    enabled = ocrEditedText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.teal),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pdf_ocr_send_to_creator_btn")
                ) {
                    Text("Send to MCQ Creator", fontWeight = FontWeight.Bold, color = contrastOn(colors.teal))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.clearStudyDocOcrResult() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = colors.inkMuted)
                }
            }
        )
    }

    // Chunk 2C: Searchable Tab Manager & Context Action Dialogs
    if (showTabManagerDialog) {
        PdfStudioTabManagerDialog(
            openSessions = openSessions,
            closedSessions = closedSessions,
            activeSessionId = activeTabSession?.sessionId,
            documentsById = documentsById,
            tabGroups = tabGroups,
            isExpandedTablet = isExpandedTabletLayout,
            onDismiss = { showTabManagerDialog = false },
            onActivateTab = { viewModel.activatePdfTabSession(it) },
            onCloseTab = { viewModel.closePdfTabSession(it) },
            onCloseOthers = { viewModel.closeOtherPdfTabSessions(it) },
            onCloseToRight = { viewModel.closePdfTabSessionsToRight(it) },
            onCloseUnpinned = { viewModel.closeUnpinnedPdfTabSessions() },
            onCloseAll = { viewModel.closeAllPdfTabSessions() },
            onReopenLastClosed = { viewModel.reopenLastClosedPdfTab() },
            onTogglePin = { viewModel.togglePinPdfTab(it) },
            onToggleLock = { viewModel.toggleLockPdfTab(it) },
            onDuplicateTab = { viewModel.duplicatePdfTabSession(it) },
            onRequestRenameLabel = { renameTargetSession = it },
            onRequestColorTag = { colorTagTargetSession = it },
            onRequestMoveToGroup = { moveGroupTargetSession = it },
            onOpenInSplitScreen = { sess ->
                requestStartSplitScreen(SplitDirection.VERTICAL, sess.sessionId)
            },
            onShowDocumentInfo = { docEntity -> infoTargetDoc = docEntity },
            onBulkCloseTabs = { ids -> viewModel.bulkClosePdfTabSessions(ids) },
            onBulkMoveToGroup = { ids, grpId -> viewModel.movePdfTabsToGroup(ids, grpId) },
            onCreateTabGroup = { name -> viewModel.createPdfTabGroup(name) },
            onAddFromLibrary = {
                showTabManagerDialog = false
                viewModel.closeActiveStudyDocument()
            },
            onOpenGroupsAndPresets = {
                showTabManagerDialog = false
                showGroupsPresetsDialog = true
            }
        )
    }

    if (showGroupsPresetsDialog) {
        PdfStudioWorkspacePresetsDialog(
            openSessions = openSessions,
            tabGroups = tabGroups,
            workspacePresets = workspacePresets,
            splitDirection = splitDirection,
            onDismiss = { showGroupsPresetsDialog = false },
            onSaveWorkspacePreset = { name, desc -> viewModel.savePdfWorkspacePreset(name, desc) },
            onOpenWorkspacePreset = { presetId -> viewModel.openPdfWorkspacePreset(presetId) },
            onDeleteWorkspacePreset = { presetId -> viewModel.deletePdfWorkspacePreset(presetId) },
            onCreateTabGroup = { name, colorHex -> viewModel.createPdfTabGroup(name, colorHex) },
            onRenameTabGroup = { id, name -> viewModel.renamePdfTabGroup(id, name) },
            onToggleTabGroupCollapsed = { id -> viewModel.togglePdfTabGroupCollapsed(id) },
            onDeleteTabGroup = { id -> viewModel.deletePdfTabGroup(id) },
            immersiveSystemBars = true
        )
    }

    missingPresetRecovery?.let { recovery ->
        PdfStudioMissingPresetRelinkDialog(
            recoveryState = recovery,
            libraryDocuments = allDocuments,
            onRelinkWithExistingDocument = { oldDocId, replacement ->
                viewModel.relinkMissingPdfPresetDocument(oldDocId, replacement)
            },
            onImportReplacementDocument = { oldDocId ->
                pendingRelinkImportOldDocId = oldDocId
                relinkImportLauncher.launch(arrayOf("application/pdf", "image/*"))
            },
            onDismiss = { viewModel.dismissMissingPdfPresetRecovery() },
            immersiveSystemBars = true
        )
    }

    if (showNarrowSplitWarningDialog) {
        PdfStudioSplitNarrowWarningDialog(
            logicalWidthDp = latestLogicalWidthDp,
            onUseTopBottom = {
                val secId = pendingNarrowSplitTargetSessionId
                pendingNarrowSplitTargetSessionId = null
                showNarrowSplitWarningDialog = false
                splitSecondaryModeNotes = false
                viewModel.setPdfSplitScreen(SplitDirection.HORIZONTAL, secId)
            },
            onProceedSideBySideAnyway = {
                val secId = pendingNarrowSplitTargetSessionId
                pendingNarrowSplitTargetSessionId = null
                showNarrowSplitWarningDialog = false
                splitSecondaryModeNotes = false
                viewModel.setPdfSplitScreen(SplitDirection.VERTICAL, secId)
            },
            onDismiss = {
                pendingNarrowSplitTargetSessionId = null
                showNarrowSplitWarningDialog = false
            }
        )
    }

    renameTargetSession?.let { target ->
        val docTitle = documentsById[target.documentId]?.title ?: "Document"
        PdfStudioRenameTabLabelDialog(
            initialLabel = target.tabLabel,
            sourcePdfTitle = docTitle,
            onDismiss = { renameTargetSession = null },
            onSave = { nextLabel ->
                viewModel.renamePdfTabLabel(target.sessionId, nextLabel)
                renameTargetSession = null
            }
        )
    }

    colorTagTargetSession?.let { target ->
        PdfStudioColorTagDialog(
            currentColorHex = target.colorTagHex,
            onDismiss = { colorTagTargetSession = null },
            onSelectColor = { hex ->
                viewModel.setPdfTabColorTag(target.sessionId, hex)
                colorTagTargetSession = null
            }
        )
    }

    moveGroupTargetSession?.let { target ->
        PdfStudioMoveToGroupDialog(
            tabGroups = tabGroups,
            currentGroupId = target.groupId,
            onDismiss = { moveGroupTargetSession = null },
            onSelectGroup = { grpId ->
                viewModel.movePdfTabsToGroup(listOf(target.sessionId), grpId)
                moveGroupTargetSession = null
            },
            onCreateGroup = { name -> viewModel.createPdfTabGroup(name) }
        )
    }

    infoTargetDoc?.let { targetDoc ->
        PdfStudioDocumentInfoDialog(
            doc = targetDoc,
            onDismiss = { infoTargetDoc = null }
        )
    }

    pendingTabClose?.let { closeReq ->
        PdfStudioPendingCloseConfirmDialog(
            request = closeReq,
            onConfirmClose = { viewModel.confirmPendingPdfTabClose() },
            onDismiss = { viewModel.dismissPendingPdfTabClose() }
        )
    }

    if (showExportPrintDialog) {
        AlertDialog(
            onDismissRequest = { showExportPrintDialog = false },
            containerColor = colors.surface,
            modifier = Modifier.testTag("pdf_export_print_dialog"),
            title = {
                Column {
                    SyncPdfDialogSystemBars(enabled = true)
                    Text(
                        text = "Export & Share Document",
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Export a flattened copy with annotations or share it directly. Your original source file remains untouched.",
                        fontSize = 12.sp,
                        color = colors.inkMuted
                    )
                    OutlinedButton(
                        onClick = {
                            showExportPrintDialog = false
                            triggerExportAnnotatedPdf()
                        },
                        enabled = !isExporting,
                        border = BorderStroke(1.dp, colors.teal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_dialog_export_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pdf_studio_export_pdf),
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showExportPrintDialog = false
                            triggerShareAnnotatedPdf()
                        },
                        enabled = !isExporting,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_dialog_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pdf_studio_share_pdf),
                            fontWeight = FontWeight.Bold,
                            color = colors.inkBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showExportPrintDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = colors.inkMuted)
                }
            }
        )
    }

    pendingDocUnlock?.let { unlock ->
        PdfPasswordUnlockDialog(
            title = "Unlock Encrypted PDF",
            documentName = unlock.displayName,
            message = unlock.message,
            isBadPassword = unlock.isBadPassword,
            confirmLabel = "Unlock Session",
            attemptNonce = unlock.attemptNonce,
            syncSystemBarsForReader = true,
            tagPrefix = "pdf_reader_unlock",
            onSubmitPassword = { password -> viewModel.submitStudyDocSessionUnlockPassword(password) },
            onDismiss = { viewModel.dismissStudyDocSessionUnlockPrompt() }
        )
    }

    pendingImportPassword?.let { prompt ->
        PdfPasswordUnlockDialog(
            title = "Unlock Password-Protected PDF",
            documentName = prompt.displayName,
            message = prompt.message,
            isBadPassword = prompt.isBadPassword,
            confirmLabel = "Unlock & Import",
            attemptNonce = prompt.attemptNonce,
            syncSystemBarsForReader = true,
            tagPrefix = "pdf_reader_import_password",
            onSubmitPassword = { password -> viewModel.submitStudyDocPassword(password) },
            onDismiss = { viewModel.dismissStudyDocPasswordPrompt() }
        )
    }
}

@Composable
internal fun ContinuousPdfViewport(
    document: StudyDocumentEntity,
    currentPage: Int,
    zoomScale: Float,
    zoomMode: ZoomMode,
    readingAppearance: ReadingAppearance,
    brightness: Float,
    contrast: Float,
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    viewerPrefs: com.example.model.DocumentViewerPrefs,
    annotationsByPage: Map<Int, com.example.ui.coordinators.PageAnnotationSnapshot>,
    pdfLinksByPage: Map<Int, List<PdfLinkHitbox>>,
    screenWidthPx: Int,
    loadPageBitmap: suspend (StudyDocumentEntity, Int, Int) -> Bitmap?,
    onVisiblePageTracked: (Int, Int, Float) -> Unit,
    onMutatePage: (Int, PageAnnotationsPayload, List<com.example.model.MaskTapeBox>) -> Unit,
    onToggleMaskRevealOnPage: (Int, String) -> Unit,
    onUpdateCoverSheet: (com.example.model.CoverSheetState) -> Unit,
    onUpdateReadingRuler: (com.example.model.ReadingRulerState) -> Unit,
    onGoToInternalPage: (Int) -> Unit,
    onOpenExternalUri: (String) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOcrCropSelected: (Int, com.example.model.NormalizedRect) -> Unit,
    onStageSingleTap: (() -> Unit)? = null,
    sessionKey: String = document.id,
    initialScrollOffsetPx: Int = 0,
    getCachedAspectRatio: (String, Int) -> Float? = { _, _ -> null },
    loadAspectRatio: suspend (StudyDocumentEntity, Int) -> Float? = { _, _ -> null },
    onMeaningfulScrollDelta: () -> Unit = {},
    interactionBehavior: PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> StudyDocPageRenderResult)? = null,
    renderRetrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null,
    modifier: Modifier = Modifier
) {
    val maxPageIdx = (document.pageCount - 1).coerceAtLeast(0)
    val initialClampedPage = currentPage.coerceIn(0, maxPageIdx)
    val initialClampedOffset = initialScrollOffsetPx.coerceAtLeast(0)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialClampedPage,
        initialFirstVisibleItemScrollOffset = initialClampedOffset
    )
    var lastScrolledFromTracker by remember(sessionKey, document.id) { mutableIntStateOf(initialClampedPage) }
    var restoreSettled by remember(sessionKey, document.id) { mutableStateOf(false) }

    val targetWidthPx = (screenWidthPx * zoomScale).roundToInt().coerceIn(480, 2000)
    val density = LocalDensity.current
    val deltaThresholdPx = with(density) { 12.dp.toPx() }

    LaunchedEffect(sessionKey, document.id) {
        lastScrolledFromTracker = initialClampedPage
        if (listState.firstVisibleItemIndex != initialClampedPage ||
            kotlin.math.abs(listState.firstVisibleItemScrollOffset - initialClampedOffset) > 4
        ) {
            listState.scrollToItem(initialClampedPage, initialClampedOffset)
        }
        restoreSettled = true
    }

    LaunchedEffect(listState, sessionKey, document.id, targetWidthPx) {
        var lastDeltaAnchorIdx = -1
        var lastDeltaAnchorOff = -1
        snapshotFlow {
            val info = listState.layoutInfo
            val items = info.visibleItemsInfo.map {
                ContinuousVisibleItemGeometry(
                    pageIndex = it.index,
                    offsetPx = it.offset,
                    sizePx = it.size
                )
            }
            Triple(
                items,
                info.viewportStartOffset to info.viewportEndOffset,
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
            )
        }
            .distinctUntilChanged()
            .collect { (items, viewportBounds, firstPos) ->
                if (!restoreSettled) return@collect
                val dominantPage = resolveDominantContinuousPage(
                    visibleItems = items,
                    viewportStartPx = viewportBounds.first,
                    viewportEndPx = viewportBounds.second,
                    currentPage = lastScrolledFromTracker
                ).coerceIn(0, maxPageIdx)
                val scrollOffsetPx = firstPos.second.toFloat().coerceAtLeast(0f)
                lastScrolledFromTracker = dominantPage
                onVisiblePageTracked(dominantPage, targetWidthPx, scrollOffsetPx)

                if (lastDeltaAnchorIdx < 0) {
                    lastDeltaAnchorIdx = firstPos.first
                    lastDeltaAnchorOff = firstPos.second
                } else if (firstPos.first != lastDeltaAnchorIdx ||
                    kotlin.math.abs(firstPos.second - lastDeltaAnchorOff) >= deltaThresholdPx
                ) {
                    lastDeltaAnchorIdx = firstPos.first
                    lastDeltaAnchorOff = firstPos.second
                    onMeaningfulScrollDelta()
                }
            }
    }

    LaunchedEffect(currentPage, sessionKey, document.id) {
        if (restoreSettled && currentPage != lastScrolledFromTracker && currentPage in 0..maxPageIdx) {
            lastScrolledFromTracker = currentPage
            listState.animateScrollToItem(currentPage, 0)
        }
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = activeTool == StudioTool.PAN_ZOOM,
        modifier = modifier.testTag("pdf_continuous_feed"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(document.pageCount, key = { it }) { pageIdx ->
            ContinuousOrSpreadPageItem(
                document = document,
                pageIndex = pageIdx,
                targetWidthPx = targetWidthPx,
                zoomScale = zoomScale,
                zoomMode = zoomMode,
                readingAppearance = readingAppearance,
                brightness = brightness,
                contrast = contrast,
                activeTool = activeTool,
                shapeVariant = shapeVariant,
                highlightVariant = highlightVariant,
                activeColorHex = activeColorHex,
                strokeWidthNorm = strokeWidthNorm,
                viewerPrefs = viewerPrefs,
                snapshot = annotationsByPage[pageIdx],
                pdfLinks = pdfLinksByPage[pageIdx].orEmpty(),
                loadPageBitmap = loadPageBitmap,
                getCachedAspectRatio = getCachedAspectRatio,
                loadAspectRatio = loadAspectRatio,
                onMutatePage = { p, m -> onMutatePage(pageIdx, p, m) },
                onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(pageIdx, maskId) },
                onUpdateCoverSheet = onUpdateCoverSheet,
                onUpdateReadingRuler = onUpdateReadingRuler,
                onGoToInternalPage = onGoToInternalPage,
                onOpenExternalUri = onOpenExternalUri,
                onZoomChange = onZoomChange,
                onOcrCropSelected = { rect -> onOcrCropSelected(pageIdx, rect) },
                onStageSingleTap = onStageSingleTap,
                interactionBehavior = interactionBehavior,
                loadPageResult = loadPageResult,
                renderRetrySignal = renderRetrySignal,
                onRequestUnlockDocument = onRequestUnlockDocument,
                activePenPreset = activePenPreset
            )
        }
    }
}

@Composable
internal fun TwoPageSpreadViewport(
    document: StudyDocumentEntity,
    currentPage: Int,
    isExpandedWidth: Boolean,
    zoomScale: Float,
    zoomMode: ZoomMode,
    readingAppearance: ReadingAppearance,
    brightness: Float,
    contrast: Float,
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    viewerPrefs: com.example.model.DocumentViewerPrefs,
    annotationsByPage: Map<Int, com.example.ui.coordinators.PageAnnotationSnapshot>,
    pdfLinksByPage: Map<Int, List<PdfLinkHitbox>>,
    screenWidthPx: Int,
    loadPageBitmap: suspend (StudyDocumentEntity, Int, Int) -> Bitmap?,
    onMutatePage: (Int, PageAnnotationsPayload, List<com.example.model.MaskTapeBox>) -> Unit,
    onToggleMaskRevealOnPage: (Int, String) -> Unit,
    onUpdateCoverSheet: (com.example.model.CoverSheetState) -> Unit,
    onUpdateReadingRuler: (com.example.model.ReadingRulerState) -> Unit,
    onGoToInternalPage: (Int) -> Unit,
    onOpenExternalUri: (String) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOcrCropSelected: (Int, com.example.model.NormalizedRect) -> Unit,
    onStageSingleTap: (() -> Unit)? = null,
    interactionBehavior: PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> StudyDocPageRenderResult)? = null,
    renderRetrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null,
    modifier: Modifier = Modifier
) {
    val spreads = remember(document.pageCount) {
        StudyDocumentGeometry.buildTwoPageSpreads(document.pageCount)
    }
    if (spreads.isEmpty()) return

    val spreadIndex = StudyDocumentGeometry.spreadIndexForPage(currentPage, document.pageCount)
        .coerceIn(0, spreads.lastIndex)
    val spread = spreads[spreadIndex]
    val perPageTargetW = ((if (isExpandedWidth && spread.rightPage != null) screenWidthPx / 2 else screenWidthPx) * zoomScale)
        .roundToInt()
        .coerceIn(420, 1800)

    BoxWithConstraints(
        modifier = modifier
            .verticalScroll(rememberScrollState(), enabled = activeTool == StudioTool.PAN_ZOOM)
            .padding(vertical = 8.dp)
            .testTag("pdf_two_page_viewport")
    ) {
        if (isExpandedWidth && spread.rightPage != null) {
            val colMaxW = (maxWidth / 2).coerceAtLeast(220.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ContinuousOrSpreadPageItem(
                        document = document,
                        pageIndex = spread.leftPage,
                        targetWidthPx = perPageTargetW,
                        zoomScale = zoomScale,
                        zoomMode = zoomMode,
                        readingAppearance = readingAppearance,
                        brightness = brightness,
                        contrast = contrast,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        viewerPrefs = viewerPrefs,
                        snapshot = annotationsByPage[spread.leftPage],
                        pdfLinks = pdfLinksByPage[spread.leftPage].orEmpty(),
                        loadPageBitmap = loadPageBitmap,
                        onMutatePage = { p, m -> onMutatePage(spread.leftPage, p, m) },
                        onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(spread.leftPage, maskId) },
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onGoToInternalPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = onZoomChange,
                        onOcrCropSelected = { rect -> onOcrCropSelected(spread.leftPage, rect) },
                        maxAvailableWidthDp = colMaxW,
                        onStageSingleTap = onStageSingleTap,
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = renderRetrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    ContinuousOrSpreadPageItem(
                        document = document,
                        pageIndex = spread.rightPage,
                        targetWidthPx = perPageTargetW,
                        zoomScale = zoomScale,
                        zoomMode = zoomMode,
                        readingAppearance = readingAppearance,
                        brightness = brightness,
                        contrast = contrast,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        viewerPrefs = viewerPrefs,
                        snapshot = annotationsByPage[spread.rightPage],
                        pdfLinks = pdfLinksByPage[spread.rightPage].orEmpty(),
                        loadPageBitmap = loadPageBitmap,
                        onMutatePage = { p, m -> onMutatePage(spread.rightPage, p, m) },
                        onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(spread.rightPage, maskId) },
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onGoToInternalPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = onZoomChange,
                        onOcrCropSelected = { rect -> onOcrCropSelected(spread.rightPage, rect) },
                        maxAvailableWidthDp = colMaxW,
                        onStageSingleTap = onStageSingleTap,
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = renderRetrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ContinuousOrSpreadPageItem(
                    document = document,
                    pageIndex = spread.leftPage,
                    targetWidthPx = perPageTargetW,
                    zoomScale = zoomScale,
                    zoomMode = zoomMode,
                    readingAppearance = readingAppearance,
                    brightness = brightness,
                    contrast = contrast,
                    activeTool = activeTool,
                    shapeVariant = shapeVariant,
                    highlightVariant = highlightVariant,
                    activeColorHex = activeColorHex,
                    strokeWidthNorm = strokeWidthNorm,
                    viewerPrefs = viewerPrefs,
                    snapshot = annotationsByPage[spread.leftPage],
                    pdfLinks = pdfLinksByPage[spread.leftPage].orEmpty(),
                    loadPageBitmap = loadPageBitmap,
                    onMutatePage = { p, m -> onMutatePage(spread.leftPage, p, m) },
                    onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(spread.leftPage, maskId) },
                    onUpdateCoverSheet = onUpdateCoverSheet,
                    onUpdateReadingRuler = onUpdateReadingRuler,
                    onGoToInternalPage = onGoToInternalPage,
                    onOpenExternalUri = onOpenExternalUri,
                    onZoomChange = onZoomChange,
                    onOcrCropSelected = { rect -> onOcrCropSelected(spread.leftPage, rect) },
                    onStageSingleTap = onStageSingleTap,
                    interactionBehavior = interactionBehavior,
                    loadPageResult = loadPageResult,
                    renderRetrySignal = renderRetrySignal,
                    onRequestUnlockDocument = onRequestUnlockDocument,
                    activePenPreset = activePenPreset
                )
                spread.rightPage?.let { rp ->
                    ContinuousOrSpreadPageItem(
                        document = document,
                        pageIndex = rp,
                        targetWidthPx = perPageTargetW,
                        zoomScale = zoomScale,
                        zoomMode = zoomMode,
                        readingAppearance = readingAppearance,
                        brightness = brightness,
                        contrast = contrast,
                        activeTool = activeTool,
                        shapeVariant = shapeVariant,
                        highlightVariant = highlightVariant,
                        activeColorHex = activeColorHex,
                        strokeWidthNorm = strokeWidthNorm,
                        viewerPrefs = viewerPrefs,
                        snapshot = annotationsByPage[rp],
                        pdfLinks = pdfLinksByPage[rp].orEmpty(),
                        loadPageBitmap = loadPageBitmap,
                        onMutatePage = { p, m -> onMutatePage(rp, p, m) },
                        onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(rp, maskId) },
                        onUpdateCoverSheet = onUpdateCoverSheet,
                        onUpdateReadingRuler = onUpdateReadingRuler,
                        onGoToInternalPage = onGoToInternalPage,
                        onOpenExternalUri = onOpenExternalUri,
                        onZoomChange = onZoomChange,
                        onOcrCropSelected = { rect -> onOcrCropSelected(rp, rect) },
                        onStageSingleTap = onStageSingleTap,
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = renderRetrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinuousOrSpreadPageItem(
    document: StudyDocumentEntity,
    pageIndex: Int,
    targetWidthPx: Int,
    zoomScale: Float,
    zoomMode: ZoomMode,
    readingAppearance: ReadingAppearance,
    brightness: Float,
    contrast: Float,
    activeTool: StudioTool,
    shapeVariant: ShapeKind,
    highlightVariant: HighlightKind,
    activeColorHex: String,
    strokeWidthNorm: Float,
    viewerPrefs: com.example.model.DocumentViewerPrefs,
    snapshot: com.example.ui.coordinators.PageAnnotationSnapshot?,
    pdfLinks: List<PdfLinkHitbox>,
    loadPageBitmap: suspend (StudyDocumentEntity, Int, Int) -> Bitmap?,
    onMutatePage: (PageAnnotationsPayload, List<com.example.model.MaskTapeBox>) -> Unit,
    onToggleMaskReveal: (String) -> Unit,
    onUpdateCoverSheet: (com.example.model.CoverSheetState) -> Unit,
    onUpdateReadingRuler: (com.example.model.ReadingRulerState) -> Unit,
    onGoToInternalPage: (Int) -> Unit,
    onOpenExternalUri: (String) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOcrCropSelected: (com.example.model.NormalizedRect) -> Unit,
    maxAvailableWidthDp: Dp? = null,
    onStageSingleTap: (() -> Unit)? = null,
    getCachedAspectRatio: (String, Int) -> Float? = { _, _ -> null },
    loadAspectRatio: suspend (StudyDocumentEntity, Int) -> Float? = { _, _ -> null },
    interactionBehavior: PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> StudyDocPageRenderResult)? = null,
    renderRetrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null
) {
    val colors = ExamTheme.colors
    var pageBitmap by remember(document.id, pageIndex, targetWidthPx) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(document.id, pageIndex, targetWidthPx) { mutableStateOf(true) }
    var loadError by remember(document.id, pageIndex, targetWidthPx) { mutableStateOf<String?>(null) }
    var pageDiagnostic by remember(document.id, pageIndex, targetWidthPx) {
        mutableStateOf<StudyDocRenderDiagnostic?>(null)
    }
    var retryCounter by remember(document.id, pageIndex) { mutableIntStateOf(0) }
    var cachedAspectRatio by remember(document.id, pageIndex) {
        mutableStateOf(getCachedAspectRatio(document.id, pageIndex))
    }

    LaunchedEffect(document.id, pageIndex, renderRetrySignal) {
        if (cachedAspectRatio == null) {
            cachedAspectRatio = loadAspectRatio(document, pageIndex)
        }
    }

    LaunchedEffect(document.id, pageIndex, targetWidthPx, retryCounter, renderRetrySignal) {
        isLoading = true
        loadError = null
        pageDiagnostic = null
        val res = if (loadPageResult != null) {
            loadPageResult.invoke(document, pageIndex, targetWidthPx)
        } else {
            val loaded = loadPageBitmap(document, pageIndex, targetWidthPx)
            StudyDocPageRenderResult(
                bitmap = loaded,
                diagnostic = if (loaded == null) {
                    StudyDocRenderDiagnostic(
                        kind = StudyDocDiagnosticKind.RENDERER_CRASH,
                        message = "Unable to render page ${pageIndex + 1}.",
                        pageNumber = pageIndex
                    )
                } else null
            )
        }
        val loaded = res.bitmap
        pageBitmap = loaded
        pageDiagnostic = res.diagnostic
        if (loaded == null) {
            loadError = res.diagnostic?.message ?: "Unable to render page ${pageIndex + 1}."
        } else if (cachedAspectRatio == null && loaded.height > 0) {
            cachedAspectRatio = loaded.width.toFloat() / loaded.height.toFloat()
        }
        isLoading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Page ${pageIndex + 1} of ${document.pageCount}",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = colors.inkMuted,
            modifier = Modifier.padding(top = 2.dp)
        )
        PdfStudioCanvasView(
            documentKey = "${document.id}_$pageIndex",
            bitmap = pageBitmap,
            isRendering = isLoading,
            renderError = loadError,
            renderDiagnostic = pageDiagnostic,
            zoomScale = zoomScale,
            initialScrollOffset = 0f,
            activeTool = activeTool,
            shapeVariant = shapeVariant,
            highlightVariant = highlightVariant,
            activeColorHex = activeColorHex,
            strokeWidthNorm = strokeWidthNorm,
            payload = snapshot?.payload ?: PageAnnotationsPayload(),
            masks = snapshot?.masks ?: emptyList(),
            viewerPrefs = viewerPrefs,
            rotationDeg = viewerPrefs.rotationForPage(pageIndex),
            zoomMode = zoomMode,
            readingAppearance = readingAppearance,
            brightness = brightness,
            contrast = contrast,
            pdfLinks = pdfLinks,
            readingRuler = viewerPrefs.readingRuler,
            onUpdateReadingRuler = onUpdateReadingRuler,
            onGoToInternalPage = onGoToInternalPage,
            onOpenExternalUri = onOpenExternalUri,
            onZoomChange = onZoomChange,
            onRetryRender = { retryCounter++ },
            onUnlockDocument = onRequestUnlockDocument?.let { unlock ->
                { unlock(document.id, pageIndex, pageDiagnostic?.message) }
            },
            onScrollOffsetChanged = {},
            onMutatePage = onMutatePage,
            onToggleMaskReveal = onToggleMaskReveal,
            onUpdateCoverSheet = onUpdateCoverSheet,
            onOcrCropSelected = onOcrCropSelected,
            embeddedInScrollFeed = true,
            maxAvailableWidthDp = maxAvailableWidthDp,
            onStageSingleTap = onStageSingleTap,
            cachedAspectRatio = cachedAspectRatio,
            interactionBehavior = interactionBehavior,
            activePenPreset = activePenPreset
        )
    }
}
