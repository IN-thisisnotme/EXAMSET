package com.example.util

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.DocumentSessionEntity
import com.example.data.ExamSetPreferences
import com.example.data.StudyDocumentEntity
import com.example.data.TabGroupEntity
import com.example.data.WorkspacePresetEntity
import com.example.model.BottomQuickActionConfig
import com.example.model.DocumentSessionModel
import com.example.model.PdfWorkspaceLayoutResolver
import com.example.model.QuickActionId
import com.example.model.ReadingAppearance
import com.example.model.ReadingMode
import com.example.model.SplitDirection
import com.example.model.StudyDocumentJsonCodec
import com.example.model.TabGroupModel
import com.example.model.TabLayoutMode
import com.example.model.WorkspaceVisibility
import com.example.model.ZoomMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36])
class StudyDocumentStage2Test {

    private lateinit var context: Context
    private lateinit var prefs: ExamSetPreferences

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("examset_preferences", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = ExamSetPreferences(context)
    }

    @Test
    fun `workspace layout resolver adapts across portrait phone, landscape, tablet, and display font scale`() {
        // 1. Compact phone portrait (390x844 dp) with 4 open tabs under ADAPTIVE mode
        val phonePortrait = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 390f,
            logicalHeightDp = 844f,
            density = 3.0f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 4,
            quickActionVisible = true
        )
        assertFalse(phonePortrait.isLandscape)
        assertFalse(phonePortrait.isExpandedTablet)
        assertTrue(phonePortrait.isCompactPhonePortrait)
        assertFalse("Portrait phone with 4 tabs must prefer compact switcher + Tab Manager", phonePortrait.showPersistentTabStrip)
        assertTrue(phonePortrait.showCompactActiveTabChip)
        assertFalse("390dp is too narrow for side-by-side split", phonePortrait.canSplitSideBySide)
        assertTrue("844dp height allows top/bottom split", phonePortrait.canSplitTopBottom)
        assertTrue(phonePortrait.reserveBottomBarSpace)

        // 2. Same phone rotated to landscape (844x390 dp) -> shows horizontal tab strip and permits side-by-side split
        val phoneLandscape = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 844f,
            logicalHeightDp = 390f,
            density = 3.0f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 4,
            quickActionVisible = true
        )
        assertTrue(phoneLandscape.isLandscape)
        assertTrue(phoneLandscape.showPersistentTabStrip)
        assertTrue(phoneLandscape.canSplitSideBySide)
        assertFalse("390dp height is too short for top/bottom split", phoneLandscape.canSplitTopBottom)
        assertTrue(phoneLandscape.estimatedTargetWidthPx > phonePortrait.estimatedTargetWidthPx)

        // 3. Large display zoom / accessibility font scale expands minimum readable tab width
        val scaledLandscape = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 640f,
            logicalHeightDp = 360f,
            density = 2.75f,
            fontScale = 1.4f,
            layoutMode = TabLayoutMode.ADAPTIVE,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 4,
            quickActionVisible = false
        )
        assertTrue(scaledLandscape.effectiveMinReadableTabWidthDp >= 150f)
        assertFalse("Quick-action space must be zero when hidden", scaledLandscape.reserveBottomBarSpace)

        // 4. User override ALWAYS_COMPACT_TABS forces persistent strip even in phone portrait (standard visibility)
        val forcedStrip = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 390f,
            logicalHeightDp = 844f,
            density = 3.0f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ALWAYS_COMPACT_TABS,
            visibility = WorkspaceVisibility.STANDARD,
            openTabCount = 8,
            quickActionVisible = true
        )
        assertTrue(forcedStrip.showPersistentTabStrip)
        assertFalse(forcedStrip.showCompactActiveTabChip)

        // 5. Distraction-Free visibility suppresses both tab strip and quick-action bar reservation
        val distractionFree = PdfWorkspaceLayoutResolver.resolveMetrics(
            logicalWidthDp = 960f,
            logicalHeightDp = 720f,
            density = 2.0f,
            fontScale = 1.0f,
            layoutMode = TabLayoutMode.ALWAYS_COMPACT_TABS,
            visibility = WorkspaceVisibility.DISTRACTION_FREE,
            openTabCount = 4,
            quickActionVisible = true
        )
        assertFalse(distractionFree.showPersistentTabStrip)
        assertFalse(distractionFree.showCompactActiveTabChip)
        assertFalse(distractionFree.reserveBottomBarSpace)
    }

    @Test
    fun `stage 2 workspace preferences and JSON codecs round-trip cleanly`() {
        prefs.setPdfTabLayoutMode(TabLayoutMode.USE_TAB_MANAGER)
        prefs.setPdfWorkspaceVisibility(WorkspaceVisibility.IMMERSIVE)
        prefs.setPdfRestoreWorkspaceOnStartup(false)
        prefs.setPdfActiveSessionId("sess-alpha")
        prefs.setPdfSecondarySplitSessionId("sess-beta")
        prefs.setPdfSplitDirection(SplitDirection.VERTICAL)
        prefs.setPdfSplitRatio(0.62f)

        val customQuickConfig = BottomQuickActionConfig(
            visible = false,
            compactOnPhone = true,
            actions = listOf(QuickActionId.LIBRARY, QuickActionId.SPLIT_SCREEN, QuickActionId.TAB_MANAGER),
            floatingToolbarLeft = true,
            floatingToolbarCollapsed = true,
            autoHideImmersiveMs = 5000L
        )
        prefs.savePdfQuickActionConfig(customQuickConfig)

        assertEquals(TabLayoutMode.USE_TAB_MANAGER, prefs.getPdfTabLayoutMode())
        assertEquals(WorkspaceVisibility.IMMERSIVE, prefs.getPdfWorkspaceVisibility())
        assertFalse(prefs.getPdfRestoreWorkspaceOnStartup())
        assertEquals("sess-alpha", prefs.getPdfActiveSessionId())
        assertEquals("sess-beta", prefs.getPdfSecondarySplitSessionId())
        assertEquals(SplitDirection.VERTICAL, prefs.getPdfSplitDirection())
        assertEquals(0.62f, prefs.getPdfSplitRatio(), 0.001f)

        val loadedQuick = prefs.getPdfQuickActionConfig()
        assertFalse(loadedQuick.visible)
        assertTrue(loadedQuick.floatingToolbarLeft)
        assertTrue(loadedQuick.floatingToolbarCollapsed)
        assertEquals(5000L, loadedQuick.autoHideImmersiveMs)
        assertEquals(
            listOf(QuickActionId.LIBRARY, QuickActionId.SPLIT_SCREEN, QuickActionId.TAB_MANAGER),
            loadedQuick.actions
        )

        val group = TabGroupModel(
            id = "grp-optional",
            name = "Optional PSIR",
            colorHex = "#7C3AED",
            sortOrder = 2,
            isCollapsed = true,
            createdAt = 100L,
            updatedAt = 200L
        )
        val decodedGroup = StudyDocumentJsonCodec.parseTabGroup(StudyDocumentJsonCodec.encodeTabGroup(group))
        assertEquals(group, decodedGroup)

        val sessions = listOf(
            DocumentSessionModel(
                sessionId = "s1",
                documentId = "doc1",
                tabOrder = 0,
                tabLabel = "Polity Ref",
                colorTagHex = "#0F766E",
                isPinned = true,
                isLocked = true,
                groupId = "grp-optional",
                currentPage = 18,
                scrollOffset = 420.5f,
                zoomMode = ZoomMode.CUSTOM,
                zoomScale = 1.65f,
                readingMode = ReadingMode.TWO_PAGE,
                readingAppearance = ReadingAppearance.SEPIA,
                brightness = 0.9f,
                contrast = 1.15f,
                viewRotationByPage = mapOf(2 to 90, 5 to 180),
                sidebarOpen = true,
                searchQuery = "Article 32",
                hasPendingEdits = true,
                lastActiveAt = 999L
            )
        )
        val decodedSessions = StudyDocumentJsonCodec.parseSessionSnapshots(
            StudyDocumentJsonCodec.encodeSessionSnapshots(sessions)
        )
        assertEquals(sessions, decodedSessions)
    }

    @Test
    fun `room v16 persists open and closed sessions, tab groups, and presets safely`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking {
            val dao = db.studyDocumentDao()
            val doc = StudyDocumentEntity(
                id = "doc-s2-test",
                title = "Indian Economy.pdf",
                mimeType = "application/pdf",
                sha256Hash = "abcd1234",
                byteSize = 2048L,
                pageCount = 24,
                storageRef = "doc-s2-test.pdf"
            )
            dao.upsertDocument(doc)

            val grp = TabGroupEntity(id = "grp-econ", name = "Economy", sortOrder = 0)
            dao.upsertTabGroup(grp)

            val openSession = DocumentSessionEntity(
                sessionId = "open-1",
                documentId = doc.id,
                tabOrder = 0,
                tabLabel = "Econ Ch 2",
                isPinned = true,
                groupId = grp.id,
                currentPage = 6,
                isClosed = false,
                lastActiveAt = 5000L
            )
            val closedSession = DocumentSessionEntity(
                sessionId = "closed-1",
                documentId = doc.id,
                tabOrder = 1,
                tabLabel = "Econ Appendix",
                isClosed = true,
                lastActiveAt = 4000L
            )
            dao.upsertDocumentSessions(listOf(openSession, closedSession))
            dao.upsertWorkspacePreset(
                WorkspacePresetEntity(
                    id = "preset-1",
                    name = "Prelims Econ",
                    tabsJson = "[]",
                    activeSessionId = openSession.sessionId
                )
            )

            assertEquals(1, dao.getOpenDocumentSessionsOnce().size)
            assertEquals("open-1", dao.getOpenDocumentSessionsOnce().first().sessionId)
            assertEquals(1, dao.getClosedDocumentSessionsOnce().size)
            assertEquals("closed-1", dao.getClosedDocumentSessionsOnce().first().sessionId)

            dao.deleteTabGroupAndDetachSessions(grp.id)
            assertNull(dao.getDocumentSessionById("open-1")?.groupId)
            assertNotNull(dao.getDocumentById(doc.id))
            assertEquals(1, dao.getAllWorkspacePresetsOnce().size)
        }
        db.close()
    }

    @Test
    fun `chunk 2b controller handles 15 tabs, duplicate view isolation, pin lock pending guards, and startup restore`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val dao = db.studyDocumentDao()
        val docsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<StudyDocumentEntity>>(emptyList())

        val docs = (0 until 15).map { idx ->
            StudyDocumentEntity(
                id = "doc_$idx",
                title = "GS Notes $idx.pdf",
                mimeType = "application/pdf",
                sha256Hash = "hash_$idx",
                byteSize = 4096L,
                pageCount = 40,
                storageRef = "doc_$idx.pdf",
                lastOpenedPage = idx
            )
        }
        runBlocking {
            docs.forEach { dao.upsertDocument(it) }
            docsFlow.value = docs

            val dispatcher = kotlinx.coroutines.Dispatchers.Unconfined
            val testJob = kotlinx.coroutines.SupervisorJob()
            val scope = kotlinx.coroutines.CoroutineScope(testJob + dispatcher)
            val evictedSnapshots = mutableListOf<Set<String>>()
            val controller = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = scope,
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {},
                onEvictInactiveDocs = { evictedSnapshots.add(it) }
            )
            controller.hasCompletedInitialRestore.first { it }

            // Open 15 distinct PDFs
            docs.forEach { d -> controller.openOrActivateDocument(d) }
            assertEquals(15, controller.openSessions.value.size)

            // Opening existing doc without duplicateView activates existing tab cleanly
            val reactivated = controller.openOrActivateDocument(docs[2], duplicateView = false)
            assertEquals(15, controller.openSessions.value.size)
            assertEquals(reactivated.sessionId, controller.activeSessionId.value)

            // Duplicate view creates second independent session for same PDF without touching sibling
            val dupView = controller.duplicateSessionView(reactivated.sessionId)
            assertNotNull(dupView)
            assertEquals(16, controller.openSessions.value.size)
            assertEquals(docs[2].id, dupView!!.documentId)
            controller.updateSessionById(dupView.sessionId) {
                it.copy(currentPage = 25, zoomMode = ZoomMode.CUSTOM, zoomScale = 1.9f, readingMode = ReadingMode.TWO_PAGE)
            }
            val originalView = controller.openSessions.value.first { it.sessionId == reactivated.sessionId }
            val updatedDup = controller.openSessions.value.first { it.sessionId == dupView.sessionId }
            assertEquals(2, originalView.currentPage)
            assertEquals(25, updatedDup.currentPage)
            assertEquals(ReadingMode.TWO_PAGE, updatedDup.readingMode)
            assertEquals(ReadingMode.CONTINUOUS, originalView.readingMode)

            // Rename tab label never mutates library document title
            controller.renameTabLabel(updatedDup.sessionId, "Compare Index")
            assertEquals("Compare Index", controller.openSessions.value.first { it.sessionId == updatedDup.sessionId }.tabLabel)
            assertEquals("GS Notes 2.pdf", dao.getDocumentById(docs[2].id)?.title)

            // Pin & lock & pending edits guard close operations
            val s0 = controller.openSessions.value.first { it.documentId == "doc_0" }.sessionId
            val s1 = controller.openSessions.value.first { it.documentId == "doc_1" }.sessionId
            controller.togglePinSession(s0)
            controller.toggleLockSession(s1)
            controller.requestCloseSession(s1, force = false)
            assertNotNull("Locked tab must trigger confirmation instead of silent close", controller.pendingTabCloseConfirmation.value)
            assertTrue(controller.openSessions.value.any { it.sessionId == s1 })
            controller.dismissPendingTabClose()

            // Force close s1 then reopen closed tab
            controller.requestCloseSession(s1, force = true)
            assertFalse(controller.openSessions.value.any { it.sessionId == s1 })
            assertEquals(1, controller.closedSessions.value.size)
            val reopened = controller.reopenLastClosedSession()
            assertEquals(s1, reopened?.sessionId)
            assertTrue(controller.openSessions.value.any { it.sessionId == s1 })

            // Unpinned close preserves pinned s0 and locked s1
            controller.closeUnpinnedSessions()
            assertTrue(controller.openSessions.value.any { it.sessionId == s0 })
            assertTrue(controller.openSessions.value.any { it.sessionId == s1 })
            assertEquals(2, controller.openSessions.value.size)
            testJob.cancel()

            // Startup restore honors restoreWorkspaceOnStartup = true then false
            prefs.setPdfRestoreWorkspaceOnStartup(true)
            val restoredJob = kotlinx.coroutines.SupervisorJob()
            val restoredController = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(restoredJob + dispatcher),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            restoredController.hasCompletedInitialRestore.first { it }
            assertEquals(2, restoredController.openSessions.value.size)
            restoredJob.cancel()

            prefs.setPdfRestoreWorkspaceOnStartup(false)
            val freshJob = kotlinx.coroutines.SupervisorJob()
            val freshController = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(freshJob + dispatcher),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            freshController.hasCompletedInitialRestore.first { it }
            assertEquals(0, freshController.openSessions.value.size)
            assertEquals(15, dao.getAllDocumentsOnce().size)
            freshJob.cancel()
        }
        db.close()
    }

    @Test
    fun `chunk 2b bitmap cache evicts inactive background documents while retaining primary and split docs`() {
        val cache = AndroidBitmapPageCache(maxBudgetBytes = 8L * 1024L * 1024L)
        val docIds = (0 until 6).map { "doc_$it" }
        docIds.forEach { dId ->
            val bmp = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
            cache.put(dId, pageNumber = 0, bucketWidthPx = 480, bitmap = bmp)
        }
        cache.evictInactiveDocuments(activeDocIds = setOf("doc_1", "doc_4"), maxRetainedInactiveBytes = 0L)

        assertNotNull(cache.get("doc_1", 0, 480))
        assertNotNull(cache.get("doc_4", 0, 480))
        assertNull(cache.get("doc_0", 0, 480))
        assertNull(cache.get("doc_2", 0, 480))
        assertNull(cache.get("doc_3", 0, 480))
        assertNull(cache.get("doc_5", 0, 480))
    }

    @Test
    fun `chunk 2c bulk close guards locked and dirty tabs and enforces readable minimum tab width for 15 tabs`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val dao = db.studyDocumentDao()
        val docsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<StudyDocumentEntity>>(emptyList())

        val docs = (0 until 15).map { idx ->
            StudyDocumentEntity(
                id = "c2_doc_$idx",
                title = "Reference Book $idx.pdf",
                mimeType = "application/pdf",
                sha256Hash = "c2_hash_$idx",
                byteSize = 2048L,
                pageCount = 25,
                storageRef = "c2_doc_$idx.pdf"
            )
        }

        runBlocking {
            docs.forEach { dao.upsertDocument(it) }
            docsFlow.value = docs
            val testJob = kotlinx.coroutines.SupervisorJob()
            val controller = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(testJob + kotlinx.coroutines.Dispatchers.Unconfined),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            controller.hasCompletedInitialRestore.first { it }
            docs.forEach { controller.openOrActivateDocument(it) }

            val sessions = controller.openSessions.value
            assertEquals(15, sessions.size)

            // Mark one locked and one dirty, leave another unprotected
            val lockedId = sessions[1].sessionId
            val dirtyId = sessions[2].sessionId
            val plainId = sessions[3].sessionId
            controller.toggleLockSession(lockedId)
            controller.updateSessionById(dirtyId) { it.copy(hasPendingEdits = true) }

            controller.requestCloseBulkSessions(listOf(lockedId, dirtyId, plainId), force = false)
            // Plain tab closes immediately, while protected locked + dirty tabs trigger single bulk confirm prompt
            assertFalse(controller.openSessions.value.any { it.sessionId == plainId })
            assertTrue(controller.openSessions.value.any { it.sessionId == lockedId })
            assertTrue(controller.openSessions.value.any { it.sessionId == dirtyId })
            val prompt = controller.pendingTabCloseConfirmation.value
            assertNotNull(prompt)
            assertEquals(2, prompt!!.targetSessionIds.size)

            // Confirm bulk close forces closing the protected pair
            controller.confirmPendingTabClose()
            assertFalse(controller.openSessions.value.any { it.sessionId == lockedId })
            assertFalse(controller.openSessions.value.any { it.sessionId == dirtyId })
            assertEquals(12, controller.openSessions.value.size)

            // Check readable tab floor remains >= 108dp across 15+ tabs in tablet/landscape strip
            val metrics = PdfWorkspaceLayoutResolver.resolveMetrics(
                logicalWidthDp = 900f,
                logicalHeightDp = 500f,
                density = 2.0f,
                fontScale = 1.0f,
                layoutMode = TabLayoutMode.ADAPTIVE,
                visibility = WorkspaceVisibility.STANDARD,
                openTabCount = 15,
                quickActionVisible = true
            )
            assertTrue(metrics.showPersistentTabStrip)
            assertTrue(metrics.effectiveMinReadableTabWidthDp >= 108f)
            testJob.cancel()
        }
        db.close()
    }

    @Test
    fun `chunk 2d quick-action customization persists reordering visibility and resets cleanly`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val dao = db.studyDocumentDao()
        val docsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<StudyDocumentEntity>>(emptyList())

        runBlocking {
            val testJob = kotlinx.coroutines.SupervisorJob()
            val controller = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(testJob + kotlinx.coroutines.Dispatchers.Unconfined),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            controller.hasCompletedInitialRestore.first { it }

            val custom = BottomQuickActionConfig(
                visible = false,
                compactOnPhone = false,
                actions = listOf(
                    QuickActionId.SEARCH,
                    QuickActionId.TAB_MANAGER,
                    QuickActionId.RECALL_COVER
                ),
                floatingToolbarLeft = true,
                floatingToolbarCollapsed = true,
                autoHideImmersiveMs = 5000L
            )
            controller.updateQuickActionConfig(custom)
            assertEquals(false, controller.quickActionConfig.value.visible)
            assertEquals(true, controller.quickActionConfig.value.floatingToolbarLeft)
            assertEquals(5000L, controller.quickActionConfig.value.autoHideImmersiveMs)

            // Hidden quick bar or immersive mode must reserve ZERO bottom bar space
            val hiddenMetrics = PdfWorkspaceLayoutResolver.resolveMetrics(
                logicalWidthDp = 411f,
                logicalHeightDp = 890f,
                density = 2.6f,
                fontScale = 1.0f,
                layoutMode = TabLayoutMode.ADAPTIVE,
                visibility = WorkspaceVisibility.STANDARD,
                openTabCount = 2,
                quickActionVisible = controller.quickActionConfig.value.visible
            )
            assertFalse(hiddenMetrics.reserveBottomBarSpace)

            // Reset restores factory defaults cleanly
            controller.resetToolbarCustomisation()
            assertTrue(controller.quickActionConfig.value.visible)
            assertFalse(controller.quickActionConfig.value.floatingToolbarLeft)
            assertEquals(
                BottomQuickActionConfig.DEFAULT_ACTIONS,
                controller.quickActionConfig.value.actions
            )
            assertEquals(WorkspaceVisibility.STANDARD, controller.workspaceVisibility.value)
            testJob.cancel()
        }
        db.close()
    }

    @Test
    fun `chunk 2e workspace preset saves split layout restores with missing relink recovery and keeps pdfs intact`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val dao = db.studyDocumentDao()
        val docsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<StudyDocumentEntity>>(emptyList())

        val docA = StudyDocumentEntity(
            id = "e2_doc_a",
            title = "Laxmikanth Polity.pdf",
            mimeType = "application/pdf",
            sha256Hash = "e2_hash_a",
            byteSize = 4096L,
            pageCount = 120,
            storageRef = "e2_doc_a.pdf"
        )
        val docB = StudyDocumentEntity(
            id = "e2_doc_b",
            title = "GS Mains Notes.pdf",
            mimeType = "application/pdf",
            sha256Hash = "e2_hash_b",
            byteSize = 3072L,
            pageCount = 60,
            storageRef = "e2_doc_b.pdf"
        )
        val docC = StudyDocumentEntity(
            id = "e2_doc_c",
            title = "Updated GS Notes.pdf",
            mimeType = "application/pdf",
            sha256Hash = "e2_hash_c",
            byteSize = 3500L,
            pageCount = 70,
            storageRef = "e2_doc_c.pdf"
        )

        runBlocking {
            dao.upsertDocument(docA)
            dao.upsertDocument(docB)
            dao.upsertDocument(docC)
            docsFlow.value = listOf(docA, docB, docC)

            val testJob = kotlinx.coroutines.SupervisorJob()
            val controller = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(testJob + kotlinx.coroutines.Dispatchers.Unconfined),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            controller.hasCompletedInitialRestore.first { it }

            val sA = controller.openOrActivateDocument(docA, startPageOverride = 14)
            val sB = controller.openOrActivateDocument(docB, startPageOverride = 8)
            controller.createTabGroup("GS Prelims", "#0F766E")
            val createdGroup = controller.tabGroups.first { it.isNotEmpty() }.first()
            controller.moveSessionsToGroup(listOf(sA.sessionId, sB.sessionId), createdGroup.id)
            controller.setSplitScreen(SplitDirection.VERTICAL, sB.sessionId, 0.62f)

            controller.saveWorkspacePreset("Polity + Mains Split", "Core revision")
            val savedPreset = controller.workspacePresets.first { it.isNotEmpty() }.first()
            assertEquals(SplitDirection.VERTICAL, savedPreset.splitDirection)
            assertEquals(0.62f, savedPreset.splitRatio, 0.01f)
            assertEquals(2, savedPreset.tabs.size)

            // Delete group detaches sessions while source PDFs remain in DB untouched
            controller.deleteTabGroup(createdGroup.id)
            assertNull(controller.openSessions.value.first { it.sessionId == sA.sessionId }.groupId)
            assertNotNull(dao.getDocumentById(docA.id))
            assertNotNull(dao.getDocumentById(docB.id))

            // Simulate moved/deleted docB, reopen preset -> triggers MissingPresetRecoveryState
            controller.exitSplitScreen()
            controller.closeAllSessions(includePinned = true)
            docsFlow.value = listOf(docA, docC)
            controller.openWorkspacePreset(savedPreset.id)

            val recovery = controller.missingPresetRecovery.value
            assertNotNull(recovery)
            assertEquals(1, recovery!!.missingEntries.size)
            assertEquals(docB.id, recovery.missingEntries.first().missingDocumentId)

            // Relink missing entry to docC -> restores missing tab cleanly at preserved page
            controller.relinkMissingPresetDocument(docB.id, docC)
            assertNull(controller.missingPresetRecovery.value)
            val relinked = controller.openSessions.value.firstOrNull { it.documentId == docC.id }
            assertNotNull(relinked)
            assertEquals(8, relinked!!.currentPage)

            // Delete preset keeps source PDFs intact
            controller.deleteWorkspacePreset(savedPreset.id)
            assertNotNull(dao.getDocumentById(docA.id))
            assertNotNull(dao.getDocumentById(docC.id))
            testJob.cancel()
        }
        db.close()
    }

    @Test
    fun `chunk 2e split screen swaps panes clamps ratio and detects narrow width`() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val dao = db.studyDocumentDao()
        val docsFlow = kotlinx.coroutines.flow.MutableStateFlow<List<StudyDocumentEntity>>(emptyList())

        val doc1 = StudyDocumentEntity(
            id = "split_doc_1",
            title = "Primary.pdf",
            mimeType = "application/pdf",
            sha256Hash = "split_hash_1",
            byteSize = 1024L,
            pageCount = 20,
            storageRef = "split_doc_1.pdf"
        )
        val doc2 = StudyDocumentEntity(
            id = "split_doc_2",
            title = "Secondary.pdf",
            mimeType = "application/pdf",
            sha256Hash = "split_hash_2",
            byteSize = 1024L,
            pageCount = 20,
            storageRef = "split_doc_2.pdf"
        )

        runBlocking {
            dao.upsertDocument(doc1)
            dao.upsertDocument(doc2)
            docsFlow.value = listOf(doc1, doc2)

            val testJob = kotlinx.coroutines.SupervisorJob()
            val controller = com.example.ui.coordinators.PdfWorkspaceSessionController(
                scope = kotlinx.coroutines.CoroutineScope(testJob + kotlinx.coroutines.Dispatchers.Unconfined),
                dao = dao,
                appPreferences = prefs,
                documentsFlow = docsFlow,
                onStatusMessage = {}
            )
            controller.hasCompletedInitialRestore.first { it }

            val s1 = controller.openOrActivateDocument(doc1)
            val s2 = controller.openOrActivateDocument(doc2)
            assertEquals(s2.sessionId, controller.activeSessionId.value)

            // Ratio clamps strictly to 0.25f..0.75f
            controller.setSplitScreen(SplitDirection.VERTICAL, s1.sessionId, 0.92f)
            assertEquals(0.75f, controller.splitRatio.value, 0.001f)
            assertEquals(s2.sessionId, controller.activeSessionId.value)
            assertEquals(s1.sessionId, controller.secondarySplitSessionId.value)

            // Swap panes reverses primary and secondary sessions
            controller.swapSplitPanes()
            assertEquals(s1.sessionId, controller.activeSessionId.value)
            assertEquals(s2.sessionId, controller.secondarySplitSessionId.value)

            // Narrow portrait phone warns against side-by-side split while permitting top/bottom
            val narrowMetrics = PdfWorkspaceLayoutResolver.resolveMetrics(
                logicalWidthDp = 390f,
                logicalHeightDp = 820f,
                density = 2.75f,
                fontScale = 1.0f,
                layoutMode = TabLayoutMode.ADAPTIVE,
                visibility = WorkspaceVisibility.STANDARD,
                openTabCount = 2,
                quickActionVisible = true
            )
            assertFalse(narrowMetrics.canSplitSideBySide)
            assertTrue(narrowMetrics.canSplitTopBottom)

            controller.exitSplitScreen()
            assertEquals(SplitDirection.NONE, controller.splitDirection.value)
            assertNull(controller.secondarySplitSessionId.value)
            testJob.cancel()
        }
        db.close()
    }
}


