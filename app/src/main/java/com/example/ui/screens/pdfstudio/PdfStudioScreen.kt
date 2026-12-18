package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.layout.ime
import androidx.compose.animation.animateContentSize
import com.example.model.stripDocumentExtension
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.ui.platform.LocalConfiguration
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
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
// [DEPRECATED 2026-12-16] Reason: Library & Reader popups/inputs restyled to native iOS sheets, action sheets, and iOS inputs. Restore if: Material3 AlertDialog/OutlinedButton/OutlinedTextField styling is restored.
// import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
// [DEPRECATED 2026-12-13] Reason: Replaced always-mounted M3 ModalNavigationDrawer with explicitly gated overlay sidebar so Document Navigator never mounts or opens on PDF entry. Restore if: Material3 swipe-from-edge drawer wrapper is re-enabled.
// import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
// import androidx.compose.material3.FilterChip
// import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
// import androidx.compose.material3.ModalDrawerSheet
// import androidx.compose.material3.ModalNavigationDrawer
// import androidx.compose.material3.OutlinedButton
// import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
// import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.model.EraserSettingsConfig
import com.example.model.FloatingToolbarOrientation
import com.example.model.GlowPenSettingsConfig
import com.example.model.HierarchicalBookmarkModel
import com.example.model.HighlightKind
import com.example.model.LimitExceededReason
import com.example.model.NormalizedPoint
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
import com.example.model.ShapeSettingsConfig
import com.example.model.SplitDirection
import com.example.model.StudioTool
import com.example.model.StudyDocumentGeometry
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabLayoutMode
import com.example.model.TextNoteAnnotation
import com.example.model.UPSC_PRELIMS_SUBJECTS
import com.example.model.WorkspaceVisibility
import com.example.model.ZoomMode
import com.example.model.resolveActiveOutlineChapterTitle
import com.example.model.resolveDominantContinuousPage
import com.example.model.resolvePdfInteractionBehavior
import com.example.ui.MainViewModel
import com.example.ui.components.IosActionSheetDialog
import com.example.ui.components.IosActionSheetOption
import com.example.ui.components.IosBottomSheetDialog
import com.example.ui.components.IosFilterPill
import com.example.ui.components.IosInsetGroupCard
import com.example.ui.components.IosSheetHeader
import com.example.ui.components.IosTextField
import com.example.ui.components.IosTintedButton
import com.example.ui.components.rememberFullscreenCutoutPadding
// [DEPRECATED 2026-12-10] Reason: Reader uses strictly displayCutout insets so hidden systemBars never trigger transient padding jumps. Restore if: non-fullscreen reader layout is restored.
// import com.example.ui.components.rememberStableSafeDrawingPadding
import com.example.ui.theme.ExamTheme
import com.example.ui.theme.LocalPdfReaderTokens
import com.example.ui.theme.PdfReaderCharcoalTheme
import com.example.ui.theme.contrastOn
import com.example.util.StudyDocDiagnosticKind
import com.example.util.StudyDocPageRenderResult
import com.example.util.StudyDocRenderDiagnostic
import java.util.Locale
import java.util.UUID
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
        PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = ExamTheme.colors.isDark) {
            PdfStudioLibraryScreen(
                viewModel = viewModel,
                modifier = modifier
            )
        }
    } else {
        val globalIsDarkTheme = ExamTheme.colors.isDark
        PdfReaderCharcoalTheme(restoreGlobalDarkThemeOnDispose = globalIsDarkTheme) {
            val cropPrefs by viewModel.pdfActiveEffectiveViewerPrefs.collectAsStateWithLifecycle()
            androidx.compose.runtime.CompositionLocalProvider(
                LocalCropMarginPreview provides cropPrefs.cropMarginPreview
            ) {
                PdfStudioReaderScreen(
                    viewModel = viewModel,
                    document = doc,
                    modifier = modifier
                )
            }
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
    var librarySortMode by rememberSaveable { mutableStateOf("RECENT") }
    var showFolderManager by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    val libraryContext = LocalContext.current
    val libraryScope = rememberCoroutineScope()
    val libraryUiPrefs = remember(libraryContext) {
        libraryContext.getSharedPreferences("pdf_library_ui", android.content.Context.MODE_PRIVATE)
    }
    var libraryGridView by remember { mutableStateOf(libraryUiPrefs.getBoolean("grid", true)) }
    var favoriteDocIds by remember {
        mutableStateOf(libraryUiPrefs.getStringSet("favorites", emptySet()).orEmpty().toSet())
    }
    val libraryColumns = (LocalConfiguration.current.screenWidthDp / 160).coerceIn(2, 6)
        .let { if (LocalConfiguration.current.screenWidthDp >= 360) maxOf(it, 3) else it }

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

    val libraryFolders = remember(documents) {
        com.example.util.StudyDocFolders.listFolders(documents.map { it.id to it.linkedSubject })
    }
    val availableSubjects = remember(libraryFolders) { libraryFolders.map { it.name } }
    val unfiledCount = remember(documents) {
        documents.count { com.example.util.StudyDocFolders.matchesFilter(it.linkedSubject, com.example.util.StudyDocFolders.FILTER_UNFILED) }
    }

    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showFavoriteFilterMenu by remember { mutableStateOf(false) }
    // Null when not multi-selecting.
    var selectedDocIds by remember { mutableStateOf<Set<String>?>(null) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var noteSheetMode by rememberSaveable { mutableStateOf<LibraryNoteMode?>(null) }
    val filteredDocs = remember(documents, searchQuery, subjectFilter, librarySortMode, favoritesOnly, favoriteDocIds) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val matched = documents.filter { d ->
            val matchesSubject = com.example.util.StudyDocFolders.matchesFilter(d.linkedSubject, subjectFilter)
            val matchesSearch = q.isEmpty() ||
                d.title.lowercase(Locale.ROOT).contains(q) ||
                d.linkedSubject.lowercase(Locale.ROOT).contains(q) ||
                d.mimeType.lowercase(Locale.ROOT).contains(q)
            matchesSubject && matchesSearch && (!favoritesOnly || d.id in favoriteDocIds)
        }
        when (librarySortMode) {
            "TITLE" -> matched.sortedBy { it.title.lowercase(Locale.ROOT) }
            "PAGES" -> matched.sortedWith(compareByDescending<StudyDocumentEntity> { it.pageCount }.thenBy { it.title.lowercase(Locale.ROOT) })
            "FOLDER" -> matched.sortedWith(
                compareBy<StudyDocumentEntity> { com.example.util.StudyDocFolders.normalize(it.linkedSubject).isEmpty() }
                    .thenBy { com.example.util.StudyDocFolders.normalize(it.linkedSubject).lowercase(Locale.ROOT) }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
            else -> matched.sortedByDescending { it.updatedAt }
        }
    }

    val quickSubjectSuggestions = remember {
        UPSC_PRELIMS_SUBJECTS.take(5).map { it.name } + listOf("NCERT (6-12)", "Maps & Rivers")
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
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
            IosInsetGroupCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_studio_quota_strip")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Policy: ${quotaState.policyPreset.label} • Cap ${formatFileBytes(quotaState.effectivePerFileLimitBytes)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.tealDark
                                )
                                Text(
                                    text = "Adjust",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.teal
                                )
                            }
                            // [DEPRECATED 2026-12-13] Reason: Monthly Budget UI strip retired per Krishna's decision.
                        }
                    }

                    IosTextField(
                        value = defaultSubjectTag,
                        onValueChange = { defaultSubjectTag = it },
                        label = "Optional subject/module tag for import",
                        placeholder = "e.g. Polity, Geography, NCERT",
                        modifier = Modifier.testTag("pdf_studio_import_subject_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickSubjectSuggestions.forEach { subj ->
                            val selected = defaultSubjectTag == subj
                            IosFilterPill(
                                label = subj,
                                selected = selected,
                                onClick = { defaultSubjectTag = if (selected) "" else subj },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                openDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "text/*", "application/epub+zip", "application/octet-stream"))
                            },
                            enabled = !isImporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.teal,
                                contentColor = contrastOn(colors.teal)
                            ),
                            shape = RoundedCornerShape(12.dp),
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
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        IosTintedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isImporting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pdf_studio_pick_photo_btn")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.pdf_studio_pick_photo),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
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
                    IosTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search imported PDFs & images...",
                        leading = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search documents",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailing = if (searchQuery.isNotEmpty()) {
                            {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(24.dp)
                                        .clickable { searchQuery = "" }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = colors.inkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.testTag("pdf_studio_search_input")
                    )

                    if (availableSubjects.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (listOf("ALL") + (if (unfiledCount > 0) listOf(com.example.util.StudyDocFolders.FILTER_UNFILED) else emptyList()) + availableSubjects).forEach { subj ->
                                val active = subjectFilter == subj
                                IosFilterPill(
                                    label = when (subj) {
                                        "ALL" -> "All Docs (${documents.size})"
                                        com.example.util.StudyDocFolders.FILTER_UNFILED -> "Unfiled ($unfiledCount)"
                                        else -> subj
                                    },
                                    selected = active,
                                    onClick = { subjectFilter = subj },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            IosTintedButton(
                                onClick = { showSortMenu = true },
                                contentColor = colors.inkBold,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_library_sort_button")
                            ) {
                                Text(
                                    text = "Sort: " + when (librarySortMode) {
                                        "TITLE" -> "Title A–Z"
                                        "FOLDER" -> "Folder"
                                        "PAGES" -> "Most pages"
                                        else -> "Recent"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                listOf("RECENT" to "Recently updated", "TITLE" to "Title A–Z", "FOLDER" to "Folder", "PAGES" to "Most pages")
                                    .forEach { (mode, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                librarySortMode = mode
                                                showSortMenu = false
                                            }
                                        )
                                    }
                            }
                        }
                        if (libraryFolders.isNotEmpty()) {
                            IosTintedButton(
                                onClick = { showFolderManager = true },
                                contentColor = colors.inkBold,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_library_manage_folders")
                            ) {
                                Text("Manage folders", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (showFolderManager) {
                        PdfStudioFolderManagerDialog(
                            folders = libraryFolders,
                            onRename = { oldName, newName ->
                                viewModel.renameStudyDocFolder(oldName, newName)
                                if (subjectFilter == oldName) subjectFilter = com.example.util.StudyDocFolders.normalize(newName)
                            },
                            onUnfile = { name ->
                                viewModel.unfileStudyDocFolder(name)
                                if (subjectFilter == name) subjectFilter = "ALL"
                            },
                            onDismiss = { showFolderManager = false }
                        )
                    }
                }
            }
        }

        item(key = "pdf_library_view_toggle") {
            // Only documents that are both ticked and currently visible can be deleted.
            val pickedCount = filteredDocs.count { it.id in selectedDocIds.orEmpty() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(
                        onClick = { showFavoriteFilterMenu = true },
                        modifier = Modifier.testTag("pdf_library_filter_pill")
                    ) {
                        Text(if (favoritesOnly) "Favorites ▾" else "All ▾")
                    }
                    DropdownMenu(
                        expanded = showFavoriteFilterMenu,
                        onDismissRequest = { showFavoriteFilterMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All") },
                            onClick = { favoritesOnly = false; showFavoriteFilterMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Favorites") },
                            onClick = { favoritesOnly = true; showFavoriteFilterMenu = false }
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selectedDocIds != null) {
                    TextButton(
                        onClick = { confirmBulkDelete = true },
                        enabled = pickedCount > 0,
                        modifier = Modifier.testTag("pdf_library_delete_selected")
                    ) {
                        Text("Delete ($pickedCount)")
                    }
                }
                TextButton(
                    onClick = { selectedDocIds = if (selectedDocIds == null) emptySet() else null },
                    modifier = Modifier.testTag("pdf_library_select")
                ) {
                    Text(if (selectedDocIds == null) "Select" else "Cancel")
                }
                IconButton(
                    onClick = {
                        libraryGridView = !libraryGridView
                        libraryUiPrefs.edit().putBoolean("grid", libraryGridView).apply()
                    },
                    modifier = Modifier.size(48.dp).testTag("pdf_library_view_toggle")
                ) {
                    Icon(
                        imageVector = if (libraryGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = if (libraryGridView) "Show as list" else "Show as grid",
                        tint = colors.inkBold
                    )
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
        } else if (libraryGridView || selectedDocIds != null) {
            items(filteredDocs.chunked(libraryColumns), key = { row -> row.first().id }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { doc ->
                        PdfStudioLibraryGridCard(
                            document = doc,
                            sizeLabel = formatFileBytes(doc.byteSize),
                            loadThumbnail = { viewModel.loadStudyDocThumbnailBitmap(it, 0) },
                            selected = selectedDocIds?.let { doc.id in it },
                            onOpen = {
                                val picked = selectedDocIds
                                if (picked == null) {
                                    viewModel.openStudyDocument(doc.id)
                                } else {
                                    selectedDocIds = if (doc.id in picked) picked - doc.id else picked + doc.id
                                }
                            },
                            onEdit = {
                                editingDoc = doc
                                editTitleText = doc.title
                                editSubjectText = doc.linkedSubject
                            },
                            onDelete = { confirmDeleteDoc = doc },
                            modifier = Modifier.weight(1f),
                            isFavorite = doc.id in favoriteDocIds,
                            onToggleFavorite = {
                                favoriteDocIds =
                                    if (doc.id in favoriteDocIds) favoriteDocIds - doc.id else favoriteDocIds + doc.id
                                libraryUiPrefs.edit().putStringSet("favorites", favoriteDocIds).apply()
                            }
                        )
                    }
                    repeat(libraryColumns - row.size) { Spacer(Modifier.weight(1f)) }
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
                    shape = RoundedCornerShape(16.dp),
                    color = if (colors.isDark) colors.surfaceElevated else colors.surface,
                    border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.65f)),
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
                                text = (if (doc.id in favoriteDocIds) "★ " else "") +
                                    (if (rememberHasAudioNotes(doc.id)) "🎙 " else "") + doc.title,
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

                        PdfStudioReflowButton(doc.id, stripDocumentExtension(doc.title), colors.inkBold)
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
    BackHandler(enabled = selectedDocIds != null) { selectedDocIds = null }
    if (confirmBulkDelete) {
        val targets = filteredDocs.filter { it.id in selectedDocIds.orEmpty() }
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            title = { Text("Delete ${targets.size} selected?") },
            text = { Text("The documents and their annotations will be deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        targets.forEach { viewModel.deleteStudyDocumentCascade(it.id) }
                        confirmBulkDelete = false
                        selectedDocIds = null
                    },
                    modifier = Modifier.testTag("pdf_library_confirm_bulk_delete")
                ) { Text("Delete", color = colors.red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkDelete = false }) { Text("Cancel") }
            }
        )
    }
    PdfStudioLibraryFab(
        onNewFolder = { showFolderManager = true },
        onImportFiles = { openDocumentLauncher.launch(arrayOf("application/pdf", "image/*", "text/*", "application/epub+zip", "application/octet-stream")) },
        importEnabled = !isImporting,
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        onQuickNote = { noteSheetMode = LibraryNoteMode.QUICK },
        onNewNote = { noteSheetMode = LibraryNoteMode.NEW }
    )
    }

    noteSheetMode?.let { mode ->
        PdfStudioNoteSheet(
            mode = mode,
            onDismiss = { noteSheetMode = null },
            onSave = { noteTitle, noteBody ->
                noteSheetMode = null
                libraryScope.launch {
                    val draft = withContext(Dispatchers.IO) {
                        runCatching {
                            val title = if (mode == LibraryNoteMode.QUICK) "" else noteTitle
                            com.example.util.NoteDraftFiles.writeDraft(libraryContext.cacheDir, title, noteBody)
                        }
                    }
                    draft.onSuccess { file ->
                        // Same import path as a picked .md file; saved to Library, never auto-opened (4C-3).
                        viewModel.importStudyDocumentFromUri(
                            android.net.Uri.fromFile(file),
                            defaultSubjectTag.trim()
                        )
                    }.onFailure { err ->
                        android.widget.Toast.makeText(
                            libraryContext,
                            err.message ?: "Could not save note",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    // Dismissible Limit-Exceeded Sheet with right-swipe gesture (swipe ONLY cancels, never overrides)
    limitExceeded?.let { details ->
        var dragOffsetPx by remember(details) { mutableFloatStateOf(0f) }
        val dismissThresholdPx = with(density) { 120.dp.toPx() }
        IosBottomSheetDialog(
            onDismissRequest = { viewModel.dismissStudyDocLimitExceeded() },
            sheetTestTag = "pdf_limit_exceeded_dialog"
        ) {
            IosSheetHeader(
                title = when (details.reason) {
                    LimitExceededReason.PER_FILE_CAP -> "File Exceeds Per-File Limit"
                    LimitExceededReason.INSUFFICIENT_STORAGE -> "Insufficient Device Storage"
                },
                onClose = { viewModel.dismissStudyDocLimitExceeded() }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = details.explanation,
                    fontSize = 13.sp,
                    color = colors.inkBold
                )
                IosInsetGroupCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "File: ${details.fileName} (${formatFileBytes(details.fileSizeBytes)})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBold
                        )
                        Text(
                            text = "Configured Cap: ${formatFileBytes(details.configuredCapBytes)}",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                        Text(
                            text = "Available Free Space: ${formatFileBytes(details.availableStorageBytes)}",
                            fontSize = 11.5.sp,
                            color = colors.inkMuted
                        )
                    }
                }
                Text(
                    text = "Tip: Swipe right or tap Cancel to abort safely without importing.",
                    fontSize = 11.sp,
                    color = colors.inkMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTintedButton(
                        onClick = { viewModel.dismissStudyDocLimitExceeded() },
                        contentColor = colors.inkBold,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_limit_cancel_btn")
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    IosTintedButton(
                        onClick = {
                            viewModel.dismissStudyDocLimitExceeded()
                            showSettingsDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pdf_limit_settings_btn")
                    ) {
                        Text("Settings", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (details.canOneTimeOverride) {
                    Button(
                        onClick = { viewModel.confirmOneTimeStudyDocLimitOverride() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.amber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_limit_override_btn")
                    ) {
                        Text(
                            text = "Allow Once & Import (${formatFileBytes(details.fileSizeBytes)})",
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1E293B)
                        )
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
            onSaveQuotaSettings = { preset, customMb ->
                viewModel.updatePdfImportQuotaSettings(preset, customMb)
            },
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
        IosActionSheetDialog(
            title = "Duplicate File Detected",
            message = "\"${dup.displayName}\" matches existing library file \"${dup.existingDocument.title}\" (identical SHA-256 checksum). Open the existing copy or import a separate copy?",
            actions = listOf(
                IosActionSheetOption(
                    label = "Open Existing",
                    testTag = "pdf_dup_open_existing_btn",
                    onClick = { viewModel.openExistingDuplicateStudyDoc() }
                ),
                IosActionSheetOption(
                    label = "Import Copy Anyway",
                    testTag = "pdf_dup_import_anyway_btn",
                    onClick = { viewModel.confirmImportDuplicateStudyDoc() }
                )
            ),
            cancelLabel = "Cancel",
            onDismiss = { viewModel.dismissDuplicateStudyDocPrompt() }
        )
    }

    // Rename & Subject Link Sheet
    editingDoc?.let { target ->
        IosBottomSheetDialog(
            onDismissRequest = { editingDoc = null }
        ) {
            IosSheetHeader(
                title = "Rename & Link Subject",
                doneLabel = "Save",
                onDone = {
                    viewModel.updateStudyDocumentMetadata(
                        documentId = target.id,
                        title = editTitleText,
                        linkedSubject = editSubjectText
                    )
                    editingDoc = null
                },
                onClose = { editingDoc = null }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosInsetGroupCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        IosTextField(
                            value = editTitleText,
                            onValueChange = { editTitleText = it },
                            label = "Document Title"
                        )
                        IosTextField(
                            value = editSubjectText,
                            onValueChange = { editSubjectText = it },
                            label = "Linked Subject / Module"
                        )
                    }
                }
            }
        }
    }

    // Cascade Delete Confirm
    confirmDeleteDoc?.let { target ->
        IosActionSheetDialog(
            title = "Delete Study Document?",
            message = "Deletes \"${target.title}\", its private file copy, and all saved highlights/notes/masks.",
            actions = listOf(
                IosActionSheetOption(
                    label = "Delete Document",
                    isDestructive = true,
                    onClick = {
                        viewModel.deleteStudyDocumentCascade(target.id)
                        confirmDeleteDoc = null
                    }
                )
            ),
            cancelLabel = "Cancel",
            onDismiss = { confirmDeleteDoc = null }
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
    PdfStudioSystemBarsEffect(
        enabled = true,
        showStatusBar = quickActionConfig.showStatusBar,
        showNavigationBar = quickActionConfig.showNavigationBar
    )
    val hostReaderView = LocalView.current
    DisposableEffect(hostReaderView, quickActionConfig.keepScreenAwake) {
        val prevKeepOn = hostReaderView.keepScreenOn
        hostReaderView.keepScreenOn = quickActionConfig.keepScreenAwake
        onDispose {
            hostReaderView.keepScreenOn = prevKeepOn
        }
    }

    var activeTool by rememberSaveable {
        mutableStateOf(
            if (quickActionConfig.penGestureMode) StudioTool.PAN_ZOOM else quickActionConfig.floatingCapsuleActiveTool
        )
    }
    val isPenGestureMode = quickActionConfig.penGestureMode
    var activePenPreset by remember {
        mutableStateOf(
            quickActionConfig.floatingCapsulePenPresets.firstOrNull {
                it.id == quickActionConfig.floatingCapsuleActivePresetId
            } ?: quickActionConfig.floatingCapsulePenPresets.firstOrNull()
        )
    }
    // Auto is the default shape mode: it recognizes every defined shape from one freehand stroke.
    var shapeVariant by rememberSaveable { mutableStateOf(ShapeKind.AUTO) }
    var highlightVariant by rememberSaveable {
        mutableStateOf(activePenPreset?.family?.mappedHighlightKind() ?: HighlightKind.FREEHAND)
    }
    var activeColorHex by rememberSaveable { mutableStateOf(quickActionConfig.floatingCapsuleColorHex) }
    var strokeWidthNorm by rememberSaveable { mutableFloatStateOf(quickActionConfig.floatingCapsuleStrokeWidthNorm) }
    var hasLassoSelection by remember { mutableStateOf(false) }
    var lastDrawingToolForEraser by remember { mutableStateOf(StudioTool.INK) }
    LaunchedEffect(activeTool, isPenGestureMode) {
        if (!isPenGestureMode && activeTool != StudioTool.ERASER && activeTool != StudioTool.PAN_ZOOM) {
            lastDrawingToolForEraser = activeTool
        }
    }
    val effectiveShapeConfig = remember(quickActionConfig.shapeConfig, shapeVariant) {
        quickActionConfig.shapeConfig.copy(shapeKind = shapeVariant)
    }
    val reducedMotion = tokens.motionDurationMs(100) == 0

    var showLayerPanel by rememberSaveable { mutableStateOf(false) }
    var showCoverPanel by rememberSaveable { mutableStateOf(false) }
    var showSearchPanel by rememberSaveable { mutableStateOf(false) }
    var showViewPanel by rememberSaveable { mutableStateOf(false) }
    var showPageOverview by rememberSaveable { mutableStateOf(false) }
    // [DEPRECATED 2026-12-13] Reason: Unified compact drawer & tablet rail into single session-scoped isNavDrawerOpen gate so Document Navigator never opens on entry. Restore if: separate docked tablet rail state is re-added.
    // var showExpandedRail by rememberSaveable { mutableStateOf(false) }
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

    var selectedClearLayer by rememberSaveable { mutableStateOf(AnnotationLayerKey.HIGHLIGHTS) }

    // [DEPRECATED 2026-12-13] Reason: Replaced unkeyed M3 rememberDrawerState with session-scoped isNavDrawerOpen boolean so Document Navigator is never composed or shown until explicitly requested. Restore if: M3 DrawerState is re-enabled.
    // val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val activeSessionKey = activeTabSession?.sessionId ?: document.id
    var isNavDrawerOpen by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val currentFlushCheckpoint by rememberUpdatedState(newValue = { viewModel.flushStudyDocReadingCheckpoint() })

    // Chunk 4B-1b: Unified Chrome Collapse + Flexcil Tab Switcher + Audio Recorder
    var isChromeCollapsed by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    var showCollapsedPenCapsule by rememberSaveable(activeSessionKey) { mutableStateOf(false) }
    var showTabSwitcherSheet by rememberSaveable { mutableStateOf(false) }
    var showAudioSheet by rememberSaveable { mutableStateOf(false) }
    var showMoreDrawer by rememberSaveable { mutableStateOf(false) }
    var showViewerStickyNoteSheet by rememberSaveable { mutableStateOf(false) }
    var viewerEditingNoteId by remember { mutableStateOf<String?>(null) }
    val audioController = rememberPdfAudioRecorderController(document.id)

    LaunchedEffect(interactionMode) {
        if (interactionMode != PdfAnnotationInteractionMode.READING_ANNOTATION) {
            activeTool = StudioTool.PAN_ZOOM
            showCollapsedPenCapsule = false
            showViewerStickyNoteSheet = false
            viewerEditingNoteId = null
        } else if (!quickActionConfig.penGestureMode && activeTool == StudioTool.PAN_ZOOM) {
            activeTool = quickActionConfig.floatingCapsuleActiveTool.takeIf { it != StudioTool.PAN_ZOOM }
                ?: lastDrawingToolForEraser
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
            showViewerStickyNoteSheet = false
            viewerEditingNoteId = null
        } else if (currentPage != lastHudObservedPage) {
            lastHudObservedPage = currentPage
            revealFloatingPageHudPill()
        }
    }

    LaunchedEffect(activeSessionKey) {
        drawerActionGeneration++
        isNavDrawerOpen = false
        showFloatingPageHud = false
        showFloatingPageHudPill = false
        showCollapsedPenCapsule = false
        showSearchPanel = false
        showViewPanel = false
        showPageOverview = false
        showLayerPanel = false
        showCoverPanel = false
        showMoreDrawer = false
        requestedDrawerSectionKey = null
        focusManager.clearFocus()
    }


    // [DEPRECATED 2026-12-07] Reason: Caching displayMetrics.widthPixels in remember(context) kept stale portrait dimensions across rotation/multi-window resize. Restore if: reverting reactive layout metrics.
    // val screenWidthPx = remember(context) {
    //     context.resources.displayMetrics.widthPixels.coerceAtLeast(720)
    // }

    val addTabImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            // [DEPRECATED 2026-12-12] Reason: Importing from inside an active reader previously switched away from the open PDF immediately; Option B keeps the current PDF open and saves the imported file to Library. Restore if: immediate tab switch on in-reader import is requested.
            // viewModel.importStudyDocumentFromUri(uri)
            viewModel.importStudyDocumentFromUri(uri, openAfterImport = false)
        }
    }

    val canvasImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            PdfImagePlacement.pendingUri = uri // placed on the next tap on a page
        }
    }

    SideEffect {
        PdfTextActions.outline = { title, page -> viewModel.addStudyDocCustomOutline(title, page) }
        PdfTextActions.bookmark = { label, page -> viewModel.upsertStudyDocNamedBookmark(page, label) }
        PdfTextActions.search = { query ->
            searchDraft = query
            showSearchPanel = true
            viewModel.searchStudyDoc(query)
        }
    }

    var showImageSourceMenu by remember { mutableStateOf(false) }
    PdfImageSourceHost(
        visible = showImageSourceMenu,
        onDismiss = { showImageSourceMenu = false },
        onGallery = {
            canvasImagePickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPlace = { uri, page, point -> viewModel.insertStudyDocImageFromUri(uri, page, point) }
    )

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
            viewModel.exportAnnotatedStudyDocPdf(
                destinationUri = uri,
                includeAnnotations = quickActionConfig.captureWithAnnotations
            )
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
        viewModel.shareAnnotatedStudyDocPdf(
            includeAnnotations = quickActionConfig.captureWithAnnotations
        ) { shareUri ->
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

    var pendingSummaryPayload by remember { mutableStateOf<String?>(null) }
    val exportStudySummaryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val payload = pendingSummaryPayload
        pendingSummaryPayload = null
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
                    if (ok) "Study summary exported" else "Failed to export study summary",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    val triggerExportStudySummary: () -> Unit = {
        val safeBase = document.title
            .replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
            .substringBeforeLast('.')
            .ifBlank { "study_doc" }
        val clipLabels = buildMap {
            audioController.clips.forEach { c ->
                put(c.id, c.displayName)
                put(java.io.File(c.filePath).name, c.displayName)
            }
        }
        val audioRefs = audioController.annotationLinks.mapValues { (_, link) ->
            com.example.util.StudySummaryAudioRef(
                clipLabel = clipLabels[link.clipId].orEmpty(),
                offsetMs = link.offsetMs
            )
        }
        coroutineScope.launch {
            val md = viewModel.buildStudyDocSummaryMarkdown(audioRefs)
            if (md.isNullOrBlank()) {
                android.widget.Toast.makeText(context, "Nothing to export yet", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                pendingSummaryPayload = md
                exportStudySummaryLauncher.launch("${safeBase}_study_summary.md")
            }
        }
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

    // Chunk 4I: Bidirectional audio <-> PDF synchronisation.
    // (a) Follow Mode: playback asks the reader to show the page that was open at that moment.
    val pendingFollowCommand = audioController.followCommand
    LaunchedEffect(pendingFollowCommand?.nonce) {
        val command = pendingFollowCommand ?: return@LaunchedEffect
        if (command.page in 0 until document.pageCount.coerceAtLeast(1) && command.page != currentPage) {
            viewModel.selectStudyDocPage(command.page, recordNavigationJump = false)
        }
        audioController.consumeFollowCommand(command)
    }
    // (b) Page changes feed auto-cues while recording; a manual page change pauses Follow Mode.
    LaunchedEffect(document.id, currentPage) {
        audioController.onReaderPageChanged(currentPage)
    }
    // (c) New bookmarks while recording drop a cue.
    val bookmarkedPagesKey = remember(namedBookmarks, hierarchicalBookmarks) {
        (namedBookmarks.map { it.page } + hierarchicalBookmarks.filter { !it.isFolder }.map { it.pageNumber })
            .toSortedSet()
            .toList()
    }
    var lastBookmarkedPages by remember(document.id) { mutableStateOf(bookmarkedPagesKey) }
    LaunchedEffect(bookmarkedPagesKey) {
        val added = bookmarkedPagesKey.filter { it !in lastBookmarkedPages }
        lastBookmarkedPages = bookmarkedPagesKey
        added.forEach { audioController.noteBookmarkAdded(it) }
    }
    // (d) New annotations on the visible page while recording drop a cue linked to that annotation.
    val pageAnnotationIds = remember(pagePayload) {
        buildSet {
            pagePayload.highlights.forEach { add(it.id) }
            pagePayload.inkStrokes.forEach { add(it.id) }
            pagePayload.textNotes.forEach { add(it.id) }
            pagePayload.shapes.forEach { add(it.id) }
        }
    }
    var annotationBaseline by remember(document.id) { mutableStateOf<Pair<Int, Set<String>>?>(null) }
    LaunchedEffect(document.id, currentPage, pageAnnotationIds) {
        val baseline = annotationBaseline
        if (baseline != null && baseline.first == currentPage) {
            (pageAnnotationIds - baseline.second).forEach { id ->
                audioController.noteAnnotationCreated(currentPage, id)
            }
        }
        annotationBaseline = currentPage to pageAnnotationIds
    }
    val audioAnnotationLinks = remember(audioController.annotationLinks, context) {
        PdfAudioAnnotationLinks(
            linkedIds = audioController.annotationLinks.keys.toSet(),
            onPlay = { annotationId ->
                if (!audioController.playFromAnnotation(annotationId)) {
                    android.widget.Toast.makeText(
                        context,
                        "Linked audio is no longer available",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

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
                isDrawerOpen = !isExpandedTabletLayout && isNavDrawerOpen,
                isExpandedRailOpen = isExpandedTabletLayout && isNavDrawerOpen,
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
            PdfReaderBackAction.CLOSE_DRAWER,
            PdfReaderBackAction.CLOSE_EXPANDED_RAIL -> {
                drawerActionGeneration++
                focusManager.clearFocus()
                isNavDrawerOpen = false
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
            PdfReaderBackAction.CLOSE_DOCUMENT -> {
                if (quickActionConfig.disableBackButton) {
                    android.widget.Toast.makeText(
                        context,
                        "Back button disabled in App Settings",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    viewModel.closeActiveStudyDocument()
                }
            }
        }
    }

    // Chunk 4G-2: phone inspector height.
    var inspectorDetent by rememberSaveable(activeSessionKey) { mutableStateOf(InspectorDetent.HALF) }
    var inspectorLandscape by remember { mutableStateOf(false) }

    val navDrawerContent: @Composable (androidx.compose.ui.unit.Dp, Boolean) -> Unit = { topSafeInset, asBottomSheet ->
        PdfStudioNavDrawerContent(
            asBottomSheet = asBottomSheet,
            peek = asBottomSheet && inspectorDetent == InspectorDetent.PEEK,
            onSheetSwipe = if (asBottomSheet) { up ->
                val next = inspectorDetent.swiped(up, inspectorLandscape)
                if (next == null) {
                    drawerActionGeneration++
                    focusManager.clearFocus()
                    isNavDrawerOpen = false
                } else {
                    if (next == InspectorDetent.PEEK) focusManager.clearFocus()
                    inspectorDetent = next
                }
            } else null,
            onAfterJump = {
                drawerActionGeneration++
                focusManager.clearFocus()
                if (asBottomSheet) inspectorDetent = InspectorDetent.PEEK else isNavDrawerOpen = false
            },
            audioLinks = audioController.annotationLinks,
            onPlayAudio = audioAnnotationLinks.onPlay,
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
                isNavDrawerOpen = false
            },
            onCloseDrawer = {
                drawerActionGeneration++
                focusManager.clearFocus()
                isNavDrawerOpen = false
            },
            requestedSectionKey = requestedDrawerSectionKey,
            onClearRequestedSection = { requestedDrawerSectionKey = null },
            topContentInset = topSafeInset,
            sessionKey = activeSessionKey,
            pdfLinksByPage = pdfLinksByPage,
            onOpenExternalUri = { uri -> pendingExternalUri = uri },
            onClearAllAnnotations = { viewModel.clearAllStudyDocAnnotations() },
            onMutatePage = { page, payload, masks -> viewModel.mutateStudyDocPage(page, payload, masks) },
            searchQueryDraft = searchDraft,
            onSearchQueryDraftChange = { searchDraft = it },
            searchResults = docSearchResults,
            isSearching = isSearchingDoc,
            onSubmitSearch = { q -> viewModel.searchStudyDoc(q) },
            onSelectSearchMatch = { idx -> viewModel.selectStudyDocSearchMatch(idx) }
        )
    }

    // [DEPRECATED 2026-12-10] Reason: rememberStableSafeDrawingPadding latched systemBars top/bottom height while bars are hidden, causing flicker/padding gap on entry. Use displayCutout-only insets in fullscreen reader. Restore if: systemBars stay visible in reader.
    // val readerSafeInsets = rememberStableSafeDrawingPadding()
    val readerSafeInsets = rememberFullscreenCutoutPadding(
        includeStatusBar = quickActionConfig.showStatusBar,
        includeNavigationBar = quickActionConfig.showNavigationBar
    )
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
        val stageSafeInsets = readerSafeInsets
        val openNavDrawerForSection: (String?) -> Unit = { sectionKey ->
            requestedDrawerSectionKey = sectionKey
            onTouchImmersiveChrome()
            val gen = ++drawerActionGeneration
            val targetSession = activeSessionKey
            if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                isNavDrawerOpen = true
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(stageBgColor)
        ) {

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
                        showNavDrawer = isNavDrawerOpen,
                        onToggleMoreDrawer = {
                            onTouchImmersiveChrome()
                            showMoreDrawer = !showMoreDrawer
                        },
                        onBackToLibrary = { viewModel.closeActiveStudyDocument() },
                        onToggleNavDrawer = {
                            onTouchImmersiveChrome()
                            val gen = ++drawerActionGeneration
                            val targetSession = activeSessionKey
                            if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                                if (isNavDrawerOpen) {
                                    focusManager.clearFocus()
                                    isNavDrawerOpen = false
                                } else {
                                    isNavDrawerOpen = true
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
                            addTabImportLauncher.launch(arrayOf("application/pdf", "image/*", "text/*", "application/epub+zip", "application/octet-stream"))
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
                        isAnnotationActive = !quickActionConfig.floatingToolbarCollapsed && !isPenGestureMode,
                        onOpenPageOverview = {
                            onTouchImmersiveChrome()
                            showPageOverview = true
                        },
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
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onUndo = {
                            onTouchImmersiveChrome()
                            viewModel.undoStudyDocPage()
                        },
                        onRedo = {
                            onTouchImmersiveChrome()
                            viewModel.redoStudyDocPage()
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

                    // [DEPRECATED 2026-12-14] Reason: Replaced inline View controls card with full-height dark iOS Grouped List PdfStudioViewSettingSheet overlay matching Flexcil reference. Restore if: inline dropdown controls card is requested.
                    /*
                    AnimatedVisibility(visible = showViewPanel) {
                        Surface(
                            ...
                        ) { ... }
                    }
                    */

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
                            addTabImportLauncher.launch(arrayOf("application/pdf", "image/*", "text/*", "application/epub+zip", "application/octet-stream"))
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
                        },
                        onOpenTabSwitcher = {
                            onTouchImmersiveChrome()
                            showTabSwitcherSheet = true
                        }
                    )
                },
                stageContent = {
                    val stepSinglePageBy: (Int) -> Unit = { delta ->
                        val lastIdx = (document.pageCount - 1).coerceAtLeast(0)
                        val next = (currentPage + delta).coerceIn(0, lastIdx)
                        if (next != currentPage) {
                            revealFloatingPageHudPill()
                            viewModel.selectStudyDocPage(next, recordNavigationJump = false)
                        }
                    }
                    val stepTwoPageBy: (Int) -> Unit = { delta ->
                        val lastIdx = (document.pageCount - 1).coerceAtLeast(0)
                        if (quickActionConfig.onePageFlipping) {
                            val next = (currentPage + delta).coerceIn(0, lastIdx)
                            if (next != currentPage) {
                                revealFloatingPageHudPill()
                                viewModel.selectStudyDocPage(next, recordNavigationJump = false)
                            }
                        } else {
                            val spreads = StudyDocumentGeometry.buildTwoPageSpreads(
                                document.pageCount,
                                quickActionConfig.firstPageAlone
                            )
                            if (spreads.isNotEmpty()) {
                                val curSpread = StudyDocumentGeometry.spreadIndexForPage(
                                    currentPage,
                                    document.pageCount,
                                    quickActionConfig.firstPageAlone
                                )
                                val nextSpread = (curSpread + delta).coerceIn(0, spreads.lastIndex)
                                if (nextSpread != curSpread) {
                                    revealFloatingPageHudPill()
                                    viewModel.selectStudyDocPage(
                                        spreads[nextSpread].leftPage,
                                        recordNavigationJump = false
                                    )
                                }
                            }
                        }
                    }

                    // Main Reader Stage (Single-Pane or Split-Screen Comparison + Floating Toolbar)
                    val renderPrimaryViewport: @Composable (Int) -> Unit = { paneWidthPx ->
                        when (readingMode) {
                            ReadingMode.SINGLE_PAGE -> {
                                PdfStudioCanvasView(
                                    documentKey = "${activeSessionKey}_$currentPage",
                                    textSelectionFile = rememberSelectablePdfFile(document),
                                    textSelectionPage = currentPage,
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
                                    onStageSingleTap = onStageSingleTap,
                                    cachedAspectRatio = viewModel.getCachedStudyDocPageAspectRatio(document.id, currentPage),
                                    onMeaningfulScrollDelta = revealFloatingPageHudPill,
                                    interactionBehavior = interactionBehavior,
                                    activePenPreset = activePenPreset,
                                    eraserConfig = quickActionConfig.eraserConfig,
                                    shapeConfig = effectiveShapeConfig,
                                    glowPenConfig = quickActionConfig.glowPenConfig,
                                    reducedMotion = reducedMotion,
                                    activeStickerRef = quickActionConfig.activeStickerRef,
                                    onAutoDeselectEraser = {
                                        val fallbackTool = lastDrawingToolForEraser
                                        activeTool = fallbackTool
                                        viewModel.updatePdfQuickActionConfig(
                                            quickActionConfig.copy(
                                                floatingCapsuleActiveTool = fallbackTool,
                                                penGestureMode = false
                                            )
                                        )
                                    },
                                    onLassoSelectionChanged = { hasLassoSelection = it },
                                    isPenGestureMode = isPenGestureMode,
                                    useStylusPressure = quickActionConfig.useStylusPressure,
                                    finerPenThickness = quickActionConfig.finerPenThickness,
                                    straightAngleCorrection = quickActionConfig.straightAngleCorrection,
                                    maskingPenAnswerPopup = quickActionConfig.maskingPenAnswerPopup,
                                    referenceLinkEnabled = quickActionConfig.referenceLinkEnabled,
                                    annotationMarkerEnabled = quickActionConfig.annotationMarkerEnabled,
                                    oneFingerSwipeGesture = quickActionConfig.oneFingerSwipeGesture,
                                    oneFingerSwipePen = quickActionConfig.oneFingerSwipePen,
                                    eraserGestureInPenMode = quickActionConfig.eraserGestureInPenMode,
                                    touchAndHoldInPenMode = quickActionConfig.touchAndHoldInPenMode,
                                    scrollingDirectionVertical = quickActionConfig.scrollingDirectionVertical,
                                    onFlipPrevPage = { stepSinglePageBy(-1) },
                                    onFlipNextPage = { stepSinglePageBy(1) },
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
                                        onStageSingleTap = onStageSingleTap,
                                        interactionBehavior = interactionBehavior,
                                        activePenPreset = activePenPreset,
                                        eraserConfig = quickActionConfig.eraserConfig,
                                        shapeConfig = effectiveShapeConfig,
                                        glowPenConfig = quickActionConfig.glowPenConfig,
                                        reducedMotion = reducedMotion,
                                        activeStickerRef = quickActionConfig.activeStickerRef,
                                        onAutoDeselectEraser = {
                                            val fallbackTool = lastDrawingToolForEraser
                                            activeTool = fallbackTool
                                            viewModel.updatePdfQuickActionConfig(
                                                quickActionConfig.copy(
                                                    floatingCapsuleActiveTool = fallbackTool,
                                                    penGestureMode = false
                                                )
                                            )
                                        },
                                        onLassoSelectionChanged = { hasLassoSelection = it },
                                        isPenGestureMode = isPenGestureMode,
                                        useStylusPressure = quickActionConfig.useStylusPressure,
                                        finerPenThickness = quickActionConfig.finerPenThickness,
                                        straightAngleCorrection = quickActionConfig.straightAngleCorrection,
                                        maskingPenAnswerPopup = quickActionConfig.maskingPenAnswerPopup,
                                        referenceLinkEnabled = quickActionConfig.referenceLinkEnabled,
                                        annotationMarkerEnabled = quickActionConfig.annotationMarkerEnabled,
                                        oneFingerSwipeGesture = quickActionConfig.oneFingerSwipeGesture,
                                        oneFingerSwipePen = quickActionConfig.oneFingerSwipePen,
                                        eraserGestureInPenMode = quickActionConfig.eraserGestureInPenMode,
                                        touchAndHoldInPenMode = quickActionConfig.touchAndHoldInPenMode,
                                        scrollingDirectionVertical = quickActionConfig.scrollingDirectionVertical,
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
                                    onStageSingleTap = onStageSingleTap,
                                    interactionBehavior = interactionBehavior,
                                    activePenPreset = activePenPreset,
                                    eraserConfig = quickActionConfig.eraserConfig,
                                    shapeConfig = effectiveShapeConfig,
                                    glowPenConfig = quickActionConfig.glowPenConfig,
                                    reducedMotion = reducedMotion,
                                    activeStickerRef = quickActionConfig.activeStickerRef,
                                    onAutoDeselectEraser = {
                                        val fallbackTool = lastDrawingToolForEraser
                                        activeTool = fallbackTool
                                        viewModel.updatePdfQuickActionConfig(
                                            quickActionConfig.copy(
                                                floatingCapsuleActiveTool = fallbackTool,
                                                penGestureMode = false
                                            )
                                        )
                                    },
                                    onLassoSelectionChanged = { hasLassoSelection = it },
                                    isPenGestureMode = isPenGestureMode,
                                    useStylusPressure = quickActionConfig.useStylusPressure,
                                    finerPenThickness = quickActionConfig.finerPenThickness,
                                    straightAngleCorrection = quickActionConfig.straightAngleCorrection,
                                    maskingPenAnswerPopup = quickActionConfig.maskingPenAnswerPopup,
                                    referenceLinkEnabled = quickActionConfig.referenceLinkEnabled,
                                    annotationMarkerEnabled = quickActionConfig.annotationMarkerEnabled,
                                    oneFingerSwipeGesture = quickActionConfig.oneFingerSwipeGesture,
                                    oneFingerSwipePen = quickActionConfig.oneFingerSwipePen,
                                    eraserGestureInPenMode = quickActionConfig.eraserGestureInPenMode,
                                    touchAndHoldInPenMode = quickActionConfig.touchAndHoldInPenMode,
                                    scrollingDirectionVertical = quickActionConfig.scrollingDirectionVertical,
                                    firstPageAlone = quickActionConfig.firstPageAlone,
                                    onFlipPrevPage = { stepTwoPageBy(-1) },
                                    onFlipNextPage = { stepTwoPageBy(1) },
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
                                            activePenPreset = activePenPreset,
                                            eraserConfig = quickActionConfig.eraserConfig,
                                            shapeConfig = effectiveShapeConfig,
                                            glowPenConfig = quickActionConfig.glowPenConfig,
                                            reducedMotion = reducedMotion,
                                            activeStickerRef = quickActionConfig.activeStickerRef,
                                            onAutoDeselectEraser = {
                                                val fallbackTool = lastDrawingToolForEraser
                                                activeTool = fallbackTool
                                                viewModel.updatePdfQuickActionConfig(
                                                    quickActionConfig.copy(
                                                        floatingCapsuleActiveTool = fallbackTool,
                                                        penGestureMode = false
                                                    )
                                                )
                                            },
                                            onLassoSelectionChanged = { hasLassoSelection = it },
                                            isPenGestureMode = isPenGestureMode,
                                            useStylusPressure = quickActionConfig.useStylusPressure,
                                            finerPenThickness = quickActionConfig.finerPenThickness,
                                            straightAngleCorrection = quickActionConfig.straightAngleCorrection,
                                            maskingPenAnswerPopup = quickActionConfig.maskingPenAnswerPopup,
                                            referenceLinkEnabled = quickActionConfig.referenceLinkEnabled,
                                            annotationMarkerEnabled = quickActionConfig.annotationMarkerEnabled,
                                            oneFingerSwipeGesture = quickActionConfig.oneFingerSwipeGesture,
                                            oneFingerSwipePen = quickActionConfig.oneFingerSwipePen,
                                            eraserGestureInPenMode = quickActionConfig.eraserGestureInPenMode,
                                            touchAndHoldInPenMode = quickActionConfig.touchAndHoldInPenMode,
                                            scrollingDirectionVertical = quickActionConfig.scrollingDirectionVertical,
                                            firstPageAlone = quickActionConfig.firstPageAlone,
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
                            hasLassoSelection = hasLassoSelection,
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
                            },
                            onClearPageRequested = {
                                onTouchImmersiveChrome()
                                viewModel.clearStudyDocPage()
                            },
                            onRequestInsertImage = {
                                onTouchImmersiveChrome()
                                showImageSourceMenu = true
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

                    // Compact viewer-level yellow Sticky Note shortcut (active in both Pen Mode and Gesture Mode)
                    if (!isPresentationMode &&
                        interactionBehavior.annotationsEditable &&
                        (effectiveChromeVisible || (isChromeCollapsed && showCollapsedPenCapsule))
                    ) {
                        val readerTokens = LocalPdfReaderTokens.current
                        Surface(
                            onClick = {
                                onTouchImmersiveChrome()
                                viewerEditingNoteId = pagePayload.textNotes.lastOrNull()?.id
                                showViewerStickyNoteSheet = true
                            },
                            shape = CircleShape,
                            color = readerTokens.surfaceElevated.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, readerTokens.border),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 12.dp, bottom = 14.dp)
                                .size(48.dp)
                                .semantics {
                                    contentDescription = if (pagePayload.textNotes.isEmpty()) {
                                        "Add sticky note to page ${currentPage + 1}"
                                    } else {
                                        "Sticky notes on page ${currentPage + 1} (${pagePayload.textNotes.size})"
                                    }
                                }
                                .testTag("pdf_viewer_sticky_note_shortcut")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                PdfYellowRetroStickyNoteMarkerIcon(
                                    badgeCount = pagePayload.textNotes.size
                                )
                            }
                        }
                    }

                    if (showViewerStickyNoteSheet && interactionBehavior.annotationsEditable) {
                        val selectedNote = pagePayload.textNotes.firstOrNull { it.id == viewerEditingNoteId }
                        PdfFloatingStickyNoteBox(
                            isEditing = selectedNote != null,
                            initialText = selectedNote?.text.orEmpty(),
                            pageNumberOneBased = currentPage + 1,
                            existingNotes = pagePayload.textNotes,
                            selectedNoteId = selectedNote?.id,
                            onSelectExistingNote = { note -> viewerEditingNoteId = note.id },
                            onCreateNewMode = { viewerEditingNoteId = null },
                            onCloseAndKeep = { trimmed ->
                                val editing = selectedNote
                                if (editing != null) {
                                    if (trimmed.isNotEmpty() && trimmed != editing.text) {
                                        viewModel.mutateStudyDocCurrentPage(
                                            nextPayload = pagePayload.copy(
                                                textNotes = pagePayload.textNotes.map { n ->
                                                    if (n.id == editing.id) n.copy(text = trimmed) else n
                                                }
                                            ),
                                            nextMasks = pageMasks
                                        )
                                    }
                                } else if (trimmed.isNotEmpty()) {
                                    val created = TextNoteAnnotation(
                                        id = "note_${UUID.randomUUID().toString().take(8)}",
                                        position = NormalizedPoint(0.5f, 0.45f),
                                        text = trimmed,
                                        colorHex = "#FEF08A"
                                    )
                                    viewModel.mutateStudyDocCurrentPage(
                                        nextPayload = pagePayload.copy(
                                            textNotes = pagePayload.textNotes + created
                                        ),
                                        nextMasks = pageMasks
                                    )
                                }
                                showViewerStickyNoteSheet = false
                                viewerEditingNoteId = null
                            },
                            onDelete = {
                                if (selectedNote != null) {
                                    viewModel.mutateStudyDocCurrentPage(
                                        nextPayload = pagePayload.copy(
                                            textNotes = pagePayload.textNotes.filterNot { it.id == selectedNote.id }
                                        ),
                                        nextMasks = pageMasks
                                    )
                                }
                                showViewerStickyNoteSheet = false
                                viewerEditingNoteId = null
                            }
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
                            isAnnotationActive = !quickActionConfig.floatingToolbarCollapsed && !isPenGestureMode,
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
        val drawerTopSafeInset = maxOf(
            readerSafeInsets.calculateTopPadding(),
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
            28.dp
        )
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalPdfAudioAnnotationLinks provides audioAnnotationLinks) {
                readerBodyContent(responsiveMetrics)
            }

            if (audioController.isRecording && !showAudioSheet && !isPresentationMode) {
                PdfStudioAudioLivePill(
                    elapsedSeconds = audioController.elapsedSeconds,
                    onOpen = { showAudioSheet = true },
                    onStop = { audioController.stopRecording() }
                )
            }

            if (audioController.showResumeFollowPill && !isPresentationMode) {
                PdfStudioAudioResumeFollowPill(
                    onResume = { audioController.resumeFollow() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 76.dp)
                )
            }

            // [DEPRECATED 2026-12-13] Reason: M3 ModalNavigationDrawer kept Document Navigator mounted offscreen and placed header/X at top=0dp on notchless emulators. State-gated iOS-style overlay sidebar only mounts when explicitly opened and guarantees top safe clearance + scrim tap/swipe-left dismissal. Restore if: M3 ModalNavigationDrawer wrapper is requested.
            val drawerSheetVisible = isNavDrawerOpen && !isPresentationMode
            val inspectorAsSheet = !responsiveMetrics.isExpandedTablet
            val landscape = responsiveMetrics.isLandscape
            SideEffect { inspectorLandscape = landscape }
            LaunchedEffect(drawerSheetVisible) {
                if (drawerSheetVisible) inspectorDetent = InspectorDetent.opening(landscape)
            }
            // Typing in the sheet needs the full height. PEEK is skipped so page text boxes don't raise it.
            val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            LaunchedEffect(keyboardOpen) {
                if (keyboardOpen && inspectorDetent == InspectorDetent.HALF) inspectorDetent = InspectorDetent.FULL
            }
            val sheetDetent = inspectorDetent.fitted(landscape)
            AnimatedVisibility(
                // Below full height the page stays usable, so there is no scrim.
                visible = drawerSheetVisible && (!inspectorAsSheet || sheetDetent == InspectorDetent.FULL),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                drawerActionGeneration++
                                focusManager.clearFocus()
                                isNavDrawerOpen = false
                            }
                        )
                        .testTag("pdf_nav_drawer_scrim")
                )
            }
            // Chunk 4B-2c: phones get a bottom sheet, expanded tablets (>= 720dp) keep the side sidebar.
            // One composition path for both, so the selected tab survives a rotation between them.
            AnimatedVisibility(
                visible = drawerSheetVisible,
                enter = if (inspectorAsSheet) {
                    slideInVertically(initialOffsetY = { it }) + fadeIn()
                } else {
                    slideInHorizontally(initialOffsetX = { it }) + fadeIn()
                },
                exit = if (inspectorAsSheet) {
                    slideOutVertically(targetOffsetY = { it }) + fadeOut()
                } else {
                    slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
                },
                modifier = if (inspectorAsSheet) {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .imePadding()
                } else {
                    Modifier.align(Alignment.CenterEnd)
                }
            ) {
                var drawerDragDelta by remember { mutableFloatStateOf(0f) }
                Surface(
                    color = Color(0xFF141416),
                    contentColor = Color(0xFFF5F5F7),
                    tonalElevation = 0.dp,
                    shadowElevation = 12.dp,
                    shape = if (inspectorAsSheet) {
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    } else {
                        RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                    },
                    border = BorderStroke(0.8.dp, Color(0xFF2C2C2E)),
                    modifier = Modifier
                        .then(
                            if (inspectorAsSheet) {
                                Modifier
                                    .padding(top = drawerTopSafeInset)
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .then(
                                        when (sheetDetent) {
                                            InspectorDetent.PEEK -> Modifier.height(96.dp)
                                            InspectorDetent.HALF -> Modifier.fillMaxHeight(0.5f)
                                            // Short landscape phones need nearly the full height for the list.
                                            InspectorDetent.FULL -> Modifier.fillMaxHeight(if (landscape) 0.96f else 0.82f)
                                        }
                                    )
                            } else {
                                Modifier
                                    .width(340.dp)
                                    .fillMaxHeight()
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .then(
                            if (inspectorAsSheet) {
                                Modifier.testTag("pdf_inspector_bottom_sheet")
                            } else {
                                // Swipe-right-to-close applies to the side sidebar only.
                                Modifier.pointerInput(activeSessionKey) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { drawerDragDelta = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            drawerDragDelta += dragAmount
                                            if (drawerDragDelta >= 56f) {
                                                drawerDragDelta = 0f
                                                drawerActionGeneration++
                                                focusManager.clearFocus()
                                                isNavDrawerOpen = false
                                            }
                                        }
                                    )
                                }
                            }
                        )
                        .padding(
                            end = readerSafeInsets.calculateEndPadding(readerLayoutDir),
                            bottom = if (inspectorAsSheet) {
                                // Keep the Close footer clear of the gesture area.
                                maxOf(readerSafeInsets.calculateBottomPadding(), 12.dp)
                            } else {
                                readerSafeInsets.calculateBottomPadding()
                            },
                            start = if (inspectorAsSheet) {
                                readerSafeInsets.calculateStartPadding(readerLayoutDir)
                            } else {
                                0.dp
                            }
                        )
                ) {
                    navDrawerContent(drawerTopSafeInset, inspectorAsSheet)
                }
            }

            AnimatedVisibility(
                visible = showViewPanel && !isPresentationMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(readerSafeInsets)
                ) {
                    PdfStudioViewSettingSheet(
                        onToggleCropMarginPreview = { viewModel.toggleStudyDocCropMarginPreview() },
                        viewerPrefs = viewerPrefs,
                        quickActionConfig = quickActionConfig,
                        currentPage = currentPage,
                        canJumpBack = backStack.isNotEmpty(),
                        canJumpForward = forwardStack.isNotEmpty(),
                        onJumpBack = { viewModel.goBackStudyDocPage() },
                        onJumpForward = { viewModel.goForwardStudyDocPage() },
                        onZoomChange = { mode, scale -> viewModel.setStudyDocZoom(mode, scale) },
                        onOpenCustomZoomDialog = {
                            customZoomInput = (zoomScale * 100).roundToInt().toString()
                            showCustomZoomDialog = true
                        },
                        onRotateCurrentPage = { viewModel.rotateStudyDocPage(currentPage, 90) },
                        onResetRotations = { viewModel.resetStudyDocPageRotations() },
                        onSetReadingMode = { viewModel.setStudyDocReadingMode(it) },
                        onSetAppearance = { viewModel.setStudyDocReadingAppearance(it) },
                        onSetBrightnessAndContrast = { b, c ->
                            viewModel.setStudyDocBrightnessAndContrast(b, c)
                        },
                        onUpdateReadingRuler = { viewModel.updateStudyDocReadingRuler(it) },
                        onToggleShowAllAnnotations = { viewModel.toggleStudyDocShowAllAnnotations() },
                        onUpdateQuickActionConfig = { nextCfg ->
                            viewModel.updatePdfQuickActionConfig(nextCfg)
                        },
                        onOpenAppSettings = {
                            showViewPanel = false
                            showSettingsDialog = true
                        },
                        onClose = { showViewPanel = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (showPageOverview && !isPresentationMode) {
                PdfStudioPageOverviewOverlay(
                    document = document,
                    currentPage = currentPage,
                    namedBookmarks = namedBookmarks,
                    hierarchicalBookmarks = hierarchicalBookmarks,
                    annotationsByPage = annotationsByPage,
                    loadThumbnail = { docEntity, pageIdx ->
                        viewModel.loadStudyDocThumbnailBitmap(docEntity, pageIdx)
                    },
                    onJumpToPage = { pageIdx ->
                        viewModel.selectStudyDocPage(pageIdx, recordNavigationJump = true)
                    },
                    onDismiss = { showPageOverview = false }
                )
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
                if (drawerActionGeneration == gen && activeSessionKey == targetSession) {
                    isNavDrawerOpen = true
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

    // Direct Page Jump Sheet
    if (showDirectJumpDialog) {
        val submitDirectJump = {
            when (val parsed = StudyDocumentGeometry.validateDirectPageInput(directJumpInput, document.pageCount)) {
                is StudyDocumentGeometry.DirectPageParseResult.Valid -> {
                    viewModel.selectStudyDocPage(parsed.zeroBasedPage, recordNavigationJump = true)
                    showDirectJumpDialog = false
                }
                is StudyDocumentGeometry.DirectPageParseResult.Invalid -> {
                    directJumpError = parsed.errorMessage
                }
            }
        }
        IosBottomSheetDialog(
            onDismissRequest = { showDirectJumpDialog = false },
            sheetTestTag = "pdf_direct_jump_dialog",
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Go to Page (1–${document.pageCount})",
                onClose = { showDirectJumpDialog = false }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosInsetGroupCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IosTextField(
                            value = directJumpInput,
                            onValueChange = {
                                directJumpInput = it
                                directJumpError = null
                            },
                            label = "Page number",
                            placeholder = "1–${document.pageCount}",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.testTag("pdf_direct_jump_input")
                        )
                        directJumpError?.let { err ->
                            Text(
                                text = err,
                                fontSize = 11.5.sp,
                                color = colors.red
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTintedButton(
                        onClick = {
                            viewModel.selectStudyDocPage(0, recordNavigationJump = true)
                            showDirectJumpDialog = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("First (1)", fontWeight = FontWeight.SemiBold)
                    }
                    IosTintedButton(
                        onClick = {
                            viewModel.selectStudyDocPage(document.pageCount - 1, recordNavigationJump = true)
                            showDirectJumpDialog = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Last (${document.pageCount})", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = submitDirectJump,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.teal,
                        contentColor = contrastOn(colors.teal)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_direct_jump_confirm_btn")
                ) {
                    Text("Jump to Page", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Custom Zoom % Sheet
    if (showCustomZoomDialog) {
        val parsedZoomPct = customZoomInput.trim().toIntOrNull()
        val isZoomValid = parsedZoomPct != null && parsedZoomPct in 50..400
        IosBottomSheetDialog(
            onDismissRequest = { showCustomZoomDialog = false },
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Custom Zoom Percentage",
                onClose = { showCustomZoomDialog = false }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosInsetGroupCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IosTextField(
                            value = customZoomInput,
                            onValueChange = { customZoomInput = it.filter { ch -> ch.isDigit() } },
                            label = "Zoom (50% – 400%)",
                            placeholder = "50–400",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (!isZoomValid) {
                            Text(
                                text = "Enter a whole number between 50 and 400.",
                                fontSize = 11.5.sp,
                                color = colors.red
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val scale = ((parsedZoomPct ?: 100).coerceIn(50, 400)) / 100f
                        viewModel.setStudyDocZoom(ZoomMode.CUSTOM, scale)
                        showCustomZoomDialog = false
                    },
                    enabled = isZoomValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.teal,
                        contentColor = contrastOn(colors.teal)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Apply Zoom", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // External PDF Hyperlink Confirmation Action Sheet
    pendingExternalUri?.let { uri ->
        IosActionSheetDialog(
            title = "Open External PDF Link?",
            message = "This PDF hyperlink points to an external address:\n$uri",
            actions = listOf(
                IosActionSheetOption(
                    label = "Open in Browser",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                        }
                        pendingExternalUri = null
                    }
                )
            ),
            cancelLabel = "Cancel",
            onDismiss = { pendingExternalUri = null },
            immersiveSystemBars = true
        )
    }

    // Settings Dialog inside Reader
    if (showSettingsDialog) {
        PdfStudioSettingsDialog(
            quotaState = quotaState,
            defaultAppearance = defaultAppearance,
            defaultReadingMode = defaultReadingMode,
            onDismiss = { showSettingsDialog = false },
            onSaveQuotaSettings = { preset, customMb ->
                viewModel.updatePdfImportQuotaSettings(preset, customMb)
            },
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
        IosBottomSheetDialog(
            onDismissRequest = { showExportPrintDialog = false },
            sheetTestTag = "pdf_export_print_dialog",
            immersiveSystemBars = true
        ) {
            IosSheetHeader(
                title = "Export & Share Document",
                doneLabel = "Close",
                onDone = { showExportPrintDialog = false },
                onClose = { showExportPrintDialog = false }
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Export a flattened copy with annotations or share it directly. Your original source file remains untouched.",
                    fontSize = 12.5.sp,
                    color = colors.inkMuted
                )
                IosTintedButton(
                    onClick = {
                        showExportPrintDialog = false
                        triggerExportAnnotatedPdf()
                    },
                    enabled = !isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_dialog_export_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.pdf_studio_export_pdf),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IosTintedButton(
                    onClick = {
                        showExportPrintDialog = false
                        triggerShareAnnotatedPdf()
                    },
                    enabled = !isExporting,
                    contentColor = colors.inkBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_dialog_share_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.pdf_studio_share_pdf),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IosTintedButton(
                    onClick = {
                        showExportPrintDialog = false
                        triggerExportStudySummary()
                    },
                    contentColor = colors.inkBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pdf_dialog_export_summary_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = colors.tealDark, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.pdf_studio_export_summary_md),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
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

@OptIn(ExperimentalFoundationApi::class)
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
    eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    reducedMotion: Boolean = ExamTheme.tokens.motionDurationMs(100) == 0,
    activeStickerRef: String = "STAR",
    onAutoDeselectEraser: (() -> Unit)? = null,
    onLassoSelectionChanged: ((Boolean) -> Unit)? = null,
    isPenGestureMode: Boolean = false,
    useStylusPressure: Boolean = true,
    finerPenThickness: Boolean = false,
    straightAngleCorrection: Boolean = true,
    maskingPenAnswerPopup: Boolean = true,
    referenceLinkEnabled: Boolean = true,
    annotationMarkerEnabled: Boolean = true,
    oneFingerSwipeGesture: Boolean = true,
    oneFingerSwipePen: Boolean = false,
    eraserGestureInPenMode: Boolean = false,
    touchAndHoldInPenMode: Boolean = true,
    scrollingDirectionVertical: Boolean = true,
    modifier: Modifier = Modifier
) {
    val maxPageIdx = (document.pageCount - 1).coerceAtLeast(0)
    val initialClampedPage = currentPage.coerceIn(0, maxPageIdx)
    val initialClampedOffset = initialScrollOffsetPx.coerceAtLeast(0)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialClampedPage,
        initialFirstVisibleItemScrollOffset = initialClampedOffset
    )
    val sharedHScroll = rememberScrollState()
    val viewportScope = rememberCoroutineScope()
    var lastScrolledFromTracker by remember(sessionKey, document.id) { mutableIntStateOf(initialClampedPage) }
    var restoreSettled by remember(sessionKey, document.id) { mutableStateOf(false) }

    val targetWidthPx = (screenWidthPx * zoomScale).roundToInt().coerceIn(480, 2000)
    val density = LocalDensity.current
    val deltaThresholdPx = with(density) { 12.dp.toPx() }
    val isGestureScrollEnabled = activeTool == StudioTool.PAN_ZOOM ||
        (activeTool == StudioTool.INK && oneFingerSwipePen)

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

    BoxWithConstraints(modifier = modifier) {
        val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(300f)
        val viewportMaxWidthDp = maxWidth
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pdfTwoFingerPinchZoom(zoomScale = zoomScale) { nextZoom, focalDx, focalDy ->
                        onZoomChange(nextZoom)
                        viewportScope.launch {
                            if (scrollingDirectionVertical) {
                                if (kotlin.math.abs(focalDy) > 1f) {
                                    listState.scrollBy(-focalDy)
                                }
                                if (kotlin.math.abs(focalDx) > 1f) {
                                    sharedHScroll.scrollBy(-focalDx)
                                }
                            } else {
                                if (kotlin.math.abs(focalDx) > 1f) {
                                    listState.scrollBy(-focalDx)
                                }
                            }
                        }
                    }
                    .iosVerticalRubberBandBounce(
                        viewportHeightPx = { viewportHeightPx },
                        enabled = isGestureScrollEnabled && scrollingDirectionVertical
                    )
            ) {
                if (scrollingDirectionVertical) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = isGestureScrollEnabled,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("pdf_continuous_feed"),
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
                                onStageSingleTap = onStageSingleTap,
                                interactionBehavior = interactionBehavior,
                                loadPageResult = loadPageResult,
                                renderRetrySignal = renderRetrySignal,
                                onRequestUnlockDocument = onRequestUnlockDocument,
                                activePenPreset = activePenPreset,
                                eraserConfig = eraserConfig,
                                shapeConfig = shapeConfig,
                                glowPenConfig = glowPenConfig,
                                reducedMotion = reducedMotion,
                                activeStickerRef = activeStickerRef,
                                onAutoDeselectEraser = onAutoDeselectEraser,
                                onLassoSelectionChanged = onLassoSelectionChanged,
                                isPenGestureMode = isPenGestureMode,
                                useStylusPressure = useStylusPressure,
                                finerPenThickness = finerPenThickness,
                                straightAngleCorrection = straightAngleCorrection,
                                maskingPenAnswerPopup = maskingPenAnswerPopup,
                                referenceLinkEnabled = referenceLinkEnabled,
                                annotationMarkerEnabled = annotationMarkerEnabled,
                                oneFingerSwipeGesture = oneFingerSwipeGesture,
                                oneFingerSwipePen = oneFingerSwipePen,
                                eraserGestureInPenMode = eraserGestureInPenMode,
                                touchAndHoldInPenMode = touchAndHoldInPenMode,
                                scrollingDirectionVertical = true,
                                externalHorizontalScrollState = sharedHScroll,
                                onDoubleTapZoomAt = { nextZoom, _ ->
                                    onZoomChange(nextZoom)
                                }
                            )
                        }
                    }
                } else {
                    LazyRow(
                        state = listState,
                        userScrollEnabled = isGestureScrollEnabled,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("pdf_continuous_feed"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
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
                                maxAvailableWidthDp = (viewportMaxWidthDp - 16.dp).coerceAtLeast(220.dp),
                                getCachedAspectRatio = getCachedAspectRatio,
                                loadAspectRatio = loadAspectRatio,
                                onMutatePage = { p, m -> onMutatePage(pageIdx, p, m) },
                                onToggleMaskReveal = { maskId -> onToggleMaskRevealOnPage(pageIdx, maskId) },
                                onUpdateCoverSheet = onUpdateCoverSheet,
                                onUpdateReadingRuler = onUpdateReadingRuler,
                                onGoToInternalPage = onGoToInternalPage,
                                onOpenExternalUri = onOpenExternalUri,
                                onZoomChange = onZoomChange,
                                onStageSingleTap = onStageSingleTap,
                                interactionBehavior = interactionBehavior,
                                loadPageResult = loadPageResult,
                                renderRetrySignal = renderRetrySignal,
                                onRequestUnlockDocument = onRequestUnlockDocument,
                                activePenPreset = activePenPreset,
                                eraserConfig = eraserConfig,
                                shapeConfig = shapeConfig,
                                glowPenConfig = glowPenConfig,
                                reducedMotion = reducedMotion,
                                activeStickerRef = activeStickerRef,
                                onAutoDeselectEraser = onAutoDeselectEraser,
                                onLassoSelectionChanged = onLassoSelectionChanged,
                                isPenGestureMode = isPenGestureMode,
                                useStylusPressure = useStylusPressure,
                                finerPenThickness = finerPenThickness,
                                straightAngleCorrection = straightAngleCorrection,
                                maskingPenAnswerPopup = maskingPenAnswerPopup,
                                referenceLinkEnabled = referenceLinkEnabled,
                                annotationMarkerEnabled = annotationMarkerEnabled,
                                oneFingerSwipeGesture = oneFingerSwipeGesture,
                                oneFingerSwipePen = oneFingerSwipePen,
                                eraserGestureInPenMode = eraserGestureInPenMode,
                                touchAndHoldInPenMode = touchAndHoldInPenMode,
                                scrollingDirectionVertical = false,
                                externalHorizontalScrollState = null,
                                onDoubleTapZoomAt = { nextZoom, _ ->
                                    onZoomChange(nextZoom)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    onStageSingleTap: (() -> Unit)? = null,
    interactionBehavior: PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> StudyDocPageRenderResult)? = null,
    renderRetrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null,
    eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    reducedMotion: Boolean = ExamTheme.tokens.motionDurationMs(100) == 0,
    activeStickerRef: String = "STAR",
    onAutoDeselectEraser: (() -> Unit)? = null,
    onLassoSelectionChanged: ((Boolean) -> Unit)? = null,
    isPenGestureMode: Boolean = false,
    useStylusPressure: Boolean = true,
    finerPenThickness: Boolean = false,
    straightAngleCorrection: Boolean = true,
    maskingPenAnswerPopup: Boolean = true,
    referenceLinkEnabled: Boolean = true,
    annotationMarkerEnabled: Boolean = true,
    oneFingerSwipeGesture: Boolean = true,
    oneFingerSwipePen: Boolean = false,
    eraserGestureInPenMode: Boolean = false,
    touchAndHoldInPenMode: Boolean = true,
    scrollingDirectionVertical: Boolean = true,
    firstPageAlone: Boolean = true,
    onFlipPrevPage: (() -> Unit)? = null,
    onFlipNextPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spreads = remember(document.pageCount, firstPageAlone) {
        StudyDocumentGeometry.buildTwoPageSpreads(document.pageCount, firstPageAlone)
    }
    if (spreads.isEmpty()) return

    val spreadIndex = StudyDocumentGeometry.spreadIndexForPage(currentPage, document.pageCount, firstPageAlone)
        .coerceIn(0, spreads.lastIndex)
    val spread = spreads[spreadIndex]
    val perPageTargetW = ((if (isExpandedWidth && spread.rightPage != null) screenWidthPx / 2 else screenWidthPx) * zoomScale)
        .roundToInt()
        .coerceIn(420, 1800)
    val isGestureScrollEnabled = activeTool == StudioTool.PAN_ZOOM ||
        (activeTool == StudioTool.INK && oneFingerSwipePen)
    val vScroll = rememberScrollState()
    val sharedHScroll = rememberScrollState()
    val viewportScope = rememberCoroutineScope()

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        BoxWithConstraints(modifier = modifier) {
            val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(300f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pdfTwoFingerPinchZoom(zoomScale = zoomScale) { nextZoom, focalDx, focalDy ->
                        onZoomChange(nextZoom)
                        viewportScope.launch {
                            if (kotlin.math.abs(focalDy) > 1f) {
                                vScroll.scrollBy(-focalDy)
                            }
                            if (kotlin.math.abs(focalDx) > 1f) {
                                sharedHScroll.scrollBy(-focalDx)
                            }
                        }
                    }
                    .iosVerticalRubberBandBounce(
                        viewportHeightPx = { viewportHeightPx },
                        enabled = isGestureScrollEnabled
                    )
                    .verticalScroll(vScroll, enabled = isGestureScrollEnabled)
                    .padding(vertical = 8.dp)
                    .testTag("pdf_two_page_viewport")
            ) {
                val innerWidth = this@BoxWithConstraints.maxWidth
                if (isExpandedWidth && spread.rightPage != null) {
                    val colMaxW = (innerWidth / 2).coerceAtLeast(220.dp)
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
                            maxAvailableWidthDp = colMaxW,
                            onStageSingleTap = onStageSingleTap,
                            interactionBehavior = interactionBehavior,
                            loadPageResult = loadPageResult,
                            renderRetrySignal = renderRetrySignal,
                            onRequestUnlockDocument = onRequestUnlockDocument,
                            activePenPreset = activePenPreset,
                            eraserConfig = eraserConfig,
                            shapeConfig = shapeConfig,
                            glowPenConfig = glowPenConfig,
                            reducedMotion = reducedMotion,
                            activeStickerRef = activeStickerRef,
                            onAutoDeselectEraser = onAutoDeselectEraser,
                            onLassoSelectionChanged = onLassoSelectionChanged,
                            isPenGestureMode = isPenGestureMode,
                            useStylusPressure = useStylusPressure,
                            finerPenThickness = finerPenThickness,
                            straightAngleCorrection = straightAngleCorrection,
                            maskingPenAnswerPopup = maskingPenAnswerPopup,
                            referenceLinkEnabled = referenceLinkEnabled,
                            annotationMarkerEnabled = annotationMarkerEnabled,
                            oneFingerSwipeGesture = oneFingerSwipeGesture,
                            oneFingerSwipePen = oneFingerSwipePen,
                            eraserGestureInPenMode = eraserGestureInPenMode,
                            touchAndHoldInPenMode = touchAndHoldInPenMode,
                            scrollingDirectionVertical = scrollingDirectionVertical,
                            onFlipPrevPage = onFlipPrevPage,
                            onFlipNextPage = onFlipNextPage,
                            externalHorizontalScrollState = sharedHScroll,
                            onDoubleTapZoomAt = { nextZoom, _ -> onZoomChange(nextZoom) }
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
                            maxAvailableWidthDp = colMaxW,
                            onStageSingleTap = onStageSingleTap,
                            interactionBehavior = interactionBehavior,
                            loadPageResult = loadPageResult,
                            renderRetrySignal = renderRetrySignal,
                            onRequestUnlockDocument = onRequestUnlockDocument,
                            activePenPreset = activePenPreset,
                            eraserConfig = eraserConfig,
                            shapeConfig = shapeConfig,
                            glowPenConfig = glowPenConfig,
                            reducedMotion = reducedMotion,
                            activeStickerRef = activeStickerRef,
                            onAutoDeselectEraser = onAutoDeselectEraser,
                            onLassoSelectionChanged = onLassoSelectionChanged,
                            isPenGestureMode = isPenGestureMode,
                            useStylusPressure = useStylusPressure,
                            finerPenThickness = finerPenThickness,
                            straightAngleCorrection = straightAngleCorrection,
                            maskingPenAnswerPopup = maskingPenAnswerPopup,
                            referenceLinkEnabled = referenceLinkEnabled,
                            annotationMarkerEnabled = annotationMarkerEnabled,
                            oneFingerSwipeGesture = oneFingerSwipeGesture,
                            oneFingerSwipePen = oneFingerSwipePen,
                            eraserGestureInPenMode = eraserGestureInPenMode,
                            touchAndHoldInPenMode = touchAndHoldInPenMode,
                            scrollingDirectionVertical = scrollingDirectionVertical,
                            onFlipPrevPage = onFlipPrevPage,
                            onFlipNextPage = onFlipNextPage,
                            externalHorizontalScrollState = sharedHScroll,
                            onDoubleTapZoomAt = { nextZoom, _ -> onZoomChange(nextZoom) }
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
                        onStageSingleTap = onStageSingleTap,
                        interactionBehavior = interactionBehavior,
                        loadPageResult = loadPageResult,
                        renderRetrySignal = renderRetrySignal,
                        onRequestUnlockDocument = onRequestUnlockDocument,
                        activePenPreset = activePenPreset,
                        eraserConfig = eraserConfig,
                        shapeConfig = shapeConfig,
                        glowPenConfig = glowPenConfig,
                        reducedMotion = reducedMotion,
                        activeStickerRef = activeStickerRef,
                        onAutoDeselectEraser = onAutoDeselectEraser,
                        onLassoSelectionChanged = onLassoSelectionChanged,
                        isPenGestureMode = isPenGestureMode,
                        useStylusPressure = useStylusPressure,
                        finerPenThickness = finerPenThickness,
                        straightAngleCorrection = straightAngleCorrection,
                        maskingPenAnswerPopup = maskingPenAnswerPopup,
                        referenceLinkEnabled = referenceLinkEnabled,
                        annotationMarkerEnabled = annotationMarkerEnabled,
                        oneFingerSwipeGesture = oneFingerSwipeGesture,
                        oneFingerSwipePen = oneFingerSwipePen,
                        eraserGestureInPenMode = eraserGestureInPenMode,
                        touchAndHoldInPenMode = touchAndHoldInPenMode,
                        scrollingDirectionVertical = scrollingDirectionVertical,
                        onFlipPrevPage = onFlipPrevPage,
                        onFlipNextPage = onFlipNextPage,
                        externalHorizontalScrollState = sharedHScroll,
                        onDoubleTapZoomAt = { nextZoom, _ -> onZoomChange(nextZoom) }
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
                            onStageSingleTap = onStageSingleTap,
                            interactionBehavior = interactionBehavior,
                            loadPageResult = loadPageResult,
                            renderRetrySignal = renderRetrySignal,
                            onRequestUnlockDocument = onRequestUnlockDocument,
                            activePenPreset = activePenPreset,
                            eraserConfig = eraserConfig,
                            shapeConfig = shapeConfig,
                            glowPenConfig = glowPenConfig,
                            reducedMotion = reducedMotion,
                            activeStickerRef = activeStickerRef,
                            onAutoDeselectEraser = onAutoDeselectEraser,
                            onLassoSelectionChanged = onLassoSelectionChanged,
                            isPenGestureMode = isPenGestureMode,
                            useStylusPressure = useStylusPressure,
                            finerPenThickness = finerPenThickness,
                            straightAngleCorrection = straightAngleCorrection,
                            maskingPenAnswerPopup = maskingPenAnswerPopup,
                            referenceLinkEnabled = referenceLinkEnabled,
                            annotationMarkerEnabled = annotationMarkerEnabled,
                            oneFingerSwipeGesture = oneFingerSwipeGesture,
                            oneFingerSwipePen = oneFingerSwipePen,
                            eraserGestureInPenMode = eraserGestureInPenMode,
                            touchAndHoldInPenMode = touchAndHoldInPenMode,
                            scrollingDirectionVertical = scrollingDirectionVertical,
                            onFlipPrevPage = onFlipPrevPage,
                            onFlipNextPage = onFlipNextPage,
                            externalHorizontalScrollState = sharedHScroll,
                            onDoubleTapZoomAt = { nextZoom, _ -> onZoomChange(nextZoom) }
                        )
                    }
                }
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
    maxAvailableWidthDp: Dp? = null,
    onStageSingleTap: (() -> Unit)? = null,
    getCachedAspectRatio: (String, Int) -> Float? = { _, _ -> null },
    loadAspectRatio: suspend (StudyDocumentEntity, Int) -> Float? = { _, _ -> null },
    interactionBehavior: PdfInteractionBehavior? = null,
    loadPageResult: (suspend (StudyDocumentEntity, Int, Int) -> StudyDocPageRenderResult)? = null,
    renderRetrySignal: Int = 0,
    onRequestUnlockDocument: ((String, Int?, String?) -> Unit)? = null,
    activePenPreset: PenPresetItem? = null,
    eraserConfig: EraserSettingsConfig = EraserSettingsConfig(),
    shapeConfig: ShapeSettingsConfig = ShapeSettingsConfig(),
    glowPenConfig: GlowPenSettingsConfig = GlowPenSettingsConfig(),
    reducedMotion: Boolean = ExamTheme.tokens.motionDurationMs(100) == 0,
    activeStickerRef: String = "STAR",
    onAutoDeselectEraser: (() -> Unit)? = null,
    onLassoSelectionChanged: ((Boolean) -> Unit)? = null,
    isPenGestureMode: Boolean = false,
    useStylusPressure: Boolean = true,
    finerPenThickness: Boolean = false,
    straightAngleCorrection: Boolean = true,
    maskingPenAnswerPopup: Boolean = true,
    referenceLinkEnabled: Boolean = true,
    annotationMarkerEnabled: Boolean = true,
    oneFingerSwipeGesture: Boolean = true,
    oneFingerSwipePen: Boolean = false,
    eraserGestureInPenMode: Boolean = false,
    touchAndHoldInPenMode: Boolean = true,
    scrollingDirectionVertical: Boolean = true,
    onFlipPrevPage: (() -> Unit)? = null,
    onFlipNextPage: (() -> Unit)? = null,
    externalHorizontalScrollState: ScrollState? = null,
    onDoubleTapZoomAt: ((Float, Offset) -> Unit)? = null
) {
    val colors = ExamTheme.colors
    // Retain existing bitmap across pinch/double-tap targetWidthPx changes to prevent flashing blank states
    var pageBitmap by remember(document.id, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(document.id, pageIndex) { mutableStateOf(true) }
    var loadError by remember(document.id, pageIndex) { mutableStateOf<String?>(null) }
    var pageDiagnostic by remember(document.id, pageIndex) {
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
        isLoading = pageBitmap == null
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
        if (loaded != null || pageBitmap == null) {
            pageBitmap = loaded
        }
        pageDiagnostic = res.diagnostic
        if (loaded == null && pageBitmap == null) {
            loadError = res.diagnostic?.message ?: "Unable to render page ${pageIndex + 1}."
        } else if (loaded != null && cachedAspectRatio == null && loaded.height > 0) {
            cachedAspectRatio = loaded.width.toFloat() / loaded.height.toFloat()
        }
        isLoading = false
    }

    Column(
        modifier = if (scrollingDirectionVertical) Modifier.fillMaxWidth() else Modifier.wrapContentWidth(),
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
            textSelectionFile = rememberSelectablePdfFile(document),
            textSelectionPage = pageIndex,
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
            embeddedInScrollFeed = true,
            maxAvailableWidthDp = maxAvailableWidthDp,
            onStageSingleTap = onStageSingleTap,
            cachedAspectRatio = cachedAspectRatio,
            interactionBehavior = interactionBehavior,
            activePenPreset = activePenPreset,
            eraserConfig = eraserConfig,
            shapeConfig = shapeConfig,
            glowPenConfig = glowPenConfig,
            reducedMotion = reducedMotion,
            activeStickerRef = activeStickerRef,
            onAutoDeselectEraser = onAutoDeselectEraser,
            onLassoSelectionChanged = onLassoSelectionChanged,
            isPenGestureMode = isPenGestureMode,
            useStylusPressure = useStylusPressure,
            externalHorizontalScrollState = externalHorizontalScrollState,
            onDoubleTapZoomAt = onDoubleTapZoomAt,
            finerPenThickness = finerPenThickness,
            straightAngleCorrection = straightAngleCorrection,
            maskingPenAnswerPopup = maskingPenAnswerPopup,
            referenceLinkEnabled = referenceLinkEnabled,
            annotationMarkerEnabled = annotationMarkerEnabled,
            oneFingerSwipeGesture = oneFingerSwipeGesture,
            oneFingerSwipePen = oneFingerSwipePen,
            eraserGestureInPenMode = eraserGestureInPenMode,
            touchAndHoldInPenMode = touchAndHoldInPenMode,
            scrollingDirectionVertical = scrollingDirectionVertical,
            onFlipPrevPage = onFlipPrevPage,
            onFlipNextPage = onFlipNextPage
        )
    }
}
