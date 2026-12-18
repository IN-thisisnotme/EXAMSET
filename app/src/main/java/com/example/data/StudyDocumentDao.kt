package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDocumentDao {
    @Query("SELECT * FROM study_documents ORDER BY updatedAt DESC")
    fun observeAllDocuments(): Flow<List<StudyDocumentEntity>>

    @Query("SELECT * FROM study_documents ORDER BY updatedAt DESC")
    suspend fun getAllDocumentsOnce(): List<StudyDocumentEntity>

    @Query("SELECT * FROM study_documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): StudyDocumentEntity?

    @Query("SELECT * FROM study_documents WHERE sha256Hash = :sha256 LIMIT 1")
    suspend fun findDocumentBySha256(sha256: String): StudyDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(doc: StudyDocumentEntity)

    @Update
    suspend fun updateDocument(doc: StudyDocumentEntity)

    @Query("UPDATE study_documents SET lastOpenedPage = :page, readingScrollOffset = :scrollOffset, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReadingPosition(id: String, page: Int, scrollOffset: Float, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE study_documents SET viewerPrefsJson = :viewerPrefsJson, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateViewerPrefs(id: String, viewerPrefsJson: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE study_documents SET bookmarksJson = :bookmarksJson, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateBookmarks(id: String, bookmarksJson: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM study_documents WHERE id = :id")
    suspend fun deleteDocumentById(id: String)

    @Query("DELETE FROM study_documents")
    suspend fun deleteAllDocuments()

    @Query("SELECT * FROM document_annotations WHERE documentId = :documentId ORDER BY pageNumber ASC")
    fun observeAnnotationsForDocument(documentId: String): Flow<List<DocumentAnnotationEntity>>

    @Query("SELECT * FROM document_annotations WHERE documentId = :documentId ORDER BY pageNumber ASC")
    suspend fun getAnnotationsForDocumentOnce(documentId: String): List<DocumentAnnotationEntity>

    @Query("SELECT * FROM document_annotations ORDER BY documentId ASC, pageNumber ASC")
    suspend fun getAllAnnotationsOnce(): List<DocumentAnnotationEntity>

    @Query("SELECT * FROM document_annotations WHERE documentId = :documentId AND pageNumber = :pageNumber LIMIT 1")
    suspend fun getPageAnnotation(documentId: String, pageNumber: Int): DocumentAnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPageAnnotation(annotation: DocumentAnnotationEntity)

    @Query("DELETE FROM document_annotations WHERE documentId = :documentId AND pageNumber = :pageNumber")
    suspend fun deletePageAnnotation(documentId: String, pageNumber: Int)

    @Query("DELETE FROM document_annotations WHERE documentId = :documentId")
    suspend fun deleteAllAnnotationsForDocument(documentId: String)

    @Query("SELECT COUNT(*) FROM document_annotations WHERE documentId NOT IN (SELECT id FROM study_documents)")
    suspend fun countOrphanAnnotations(): Int

    @Transaction
    suspend fun replaceDocumentAndAnnotations(
        doc: StudyDocumentEntity,
        annotations: List<DocumentAnnotationEntity>
    ) {
        upsertDocument(doc)
        deleteAllAnnotationsForDocument(doc.id)
        for (ann in annotations) {
            upsertPageAnnotation(ann.copy(documentId = doc.id))
        }
    }

    @Query("SELECT * FROM reading_history ORDER BY visitedAt DESC LIMIT :limit")
    fun observeRecentReadingHistory(limit: Int = 60): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history ORDER BY visitedAt DESC LIMIT :limit")
    suspend fun getRecentReadingHistoryOnce(limit: Int = 60): List<ReadingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingHistory(entry: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history WHERE documentId = :documentId")
    suspend fun clearReadingHistoryForDocument(documentId: String)

    @Query("DELETE FROM reading_history")
    suspend fun clearAllReadingHistory()

    // =====================================================================
    // Stage 2: Document Sessions, Tab Groups & Workspace Presets
    // =====================================================================

    @Query("SELECT * FROM document_sessions WHERE isClosed = 0 ORDER BY isPinned DESC, tabOrder ASC, lastActiveAt DESC")
    fun observeOpenDocumentSessions(): Flow<List<DocumentSessionEntity>>

    @Query("SELECT * FROM document_sessions ORDER BY tabOrder ASC, lastActiveAt DESC")
    suspend fun getAllDocumentSessionsOnce(): List<DocumentSessionEntity>

    @Query("SELECT * FROM document_sessions WHERE isClosed = 0 ORDER BY isPinned DESC, tabOrder ASC")
    suspend fun getOpenDocumentSessionsOnce(): List<DocumentSessionEntity>

    @Query("SELECT * FROM document_sessions WHERE isClosed = 1 ORDER BY lastActiveAt DESC LIMIT :limit")
    suspend fun getClosedDocumentSessionsOnce(limit: Int = 20): List<DocumentSessionEntity>

    @Query("SELECT * FROM document_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getDocumentSessionById(sessionId: String): DocumentSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocumentSession(session: DocumentSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocumentSessions(sessions: List<DocumentSessionEntity>)

    @Query("UPDATE document_sessions SET groupId = NULL WHERE groupId = :groupId")
    suspend fun clearGroupFromSessions(groupId: String)

    @Query("DELETE FROM document_sessions WHERE sessionId = :sessionId")
    suspend fun deleteDocumentSessionById(sessionId: String)

    @Query("DELETE FROM document_sessions WHERE isClosed = 0")
    suspend fun deleteAllOpenDocumentSessions()

    @Query("DELETE FROM document_sessions WHERE documentId = :documentId")
    suspend fun deleteSessionsForDocument(documentId: String)

    @Query("SELECT * FROM tab_groups ORDER BY sortOrder ASC, createdAt ASC")
    fun observeTabGroups(): Flow<List<TabGroupEntity>>

    @Query("SELECT * FROM tab_groups ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllTabGroupsOnce(): List<TabGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabGroup(group: TabGroupEntity)

    @Query("DELETE FROM tab_groups WHERE id = :groupId")
    suspend fun deleteTabGroupById(groupId: String)

    @Transaction
    suspend fun deleteTabGroupAndDetachSessions(groupId: String) {
        clearGroupFromSessions(groupId)
        deleteTabGroupById(groupId)
    }

    @Query("SELECT * FROM workspace_presets ORDER BY updatedAt DESC")
    fun observeWorkspacePresets(): Flow<List<WorkspacePresetEntity>>

    @Query("SELECT * FROM workspace_presets ORDER BY updatedAt DESC")
    suspend fun getAllWorkspacePresetsOnce(): List<WorkspacePresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspacePreset(preset: WorkspacePresetEntity)

    @Query("DELETE FROM workspace_presets WHERE id = :presetId")
    suspend fun deleteWorkspacePresetById(presetId: String)

    // =====================================================================
    // Stage 3: Incremental Search Index & Hierarchical Bookmarks
    // =====================================================================

    @Query("SELECT * FROM page_search_index WHERE documentId = :documentId ORDER BY pageNumber ASC")
    fun observePageIndexesForDocument(documentId: String): Flow<List<PageSearchIndexEntity>>

    @Query("SELECT * FROM page_search_index WHERE documentId = :documentId ORDER BY pageNumber ASC")
    suspend fun getPageIndexesForDocumentOnce(documentId: String): List<PageSearchIndexEntity>

    @Query("SELECT * FROM page_search_index WHERE documentId = :documentId AND pageNumber = :pageNumber LIMIT 1")
    suspend fun getPageIndexOnce(documentId: String, pageNumber: Int): PageSearchIndexEntity?

    @Query("SELECT * FROM page_search_index ORDER BY documentId ASC, pageNumber ASC")
    suspend fun getAllPageIndexesOnce(): List<PageSearchIndexEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPageIndex(entry: PageSearchIndexEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPageIndexes(entries: List<PageSearchIndexEntity>)

    @Query("DELETE FROM page_search_index WHERE documentId = :documentId AND pageNumber = :pageNumber")
    suspend fun invalidatePageIndex(documentId: String, pageNumber: Int)

    @Query("DELETE FROM page_search_index WHERE documentId = :documentId")
    suspend fun invalidateDocumentIndex(documentId: String)

    @Query("SELECT COUNT(*) FROM page_search_index WHERE documentId NOT IN (SELECT id FROM study_documents)")
    suspend fun countOrphanPageIndexes(): Int

    @Query("SELECT * FROM hierarchical_bookmarks WHERE documentId = :documentId ORDER BY isFolder DESC, sortOrder ASC, pageNumber ASC, createdAt ASC")
    fun observeHierarchicalBookmarksForDocument(documentId: String): Flow<List<HierarchicalBookmarkEntity>>

    @Query("SELECT * FROM hierarchical_bookmarks ORDER BY isFolder DESC, sortOrder ASC, pageNumber ASC, createdAt ASC")
    fun observeAllHierarchicalBookmarks(): Flow<List<HierarchicalBookmarkEntity>>

    @Query("SELECT * FROM hierarchical_bookmarks WHERE documentId = :documentId ORDER BY isFolder DESC, sortOrder ASC, pageNumber ASC, createdAt ASC")
    suspend fun getHierarchicalBookmarksForDocumentOnce(documentId: String): List<HierarchicalBookmarkEntity>

    @Query("SELECT * FROM hierarchical_bookmarks ORDER BY documentId ASC, sortOrder ASC, pageNumber ASC")
    suspend fun getAllHierarchicalBookmarksOnce(): List<HierarchicalBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHierarchicalBookmark(bookmark: HierarchicalBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHierarchicalBookmarks(bookmarks: List<HierarchicalBookmarkEntity>)

    @Query("DELETE FROM hierarchical_bookmarks WHERE id = :id")
    suspend fun deleteHierarchicalBookmarkById(id: String)

    @Query("DELETE FROM hierarchical_bookmarks WHERE id IN (:ids)")
    suspend fun deleteHierarchicalBookmarksByIds(ids: List<String>)

    @Query("DELETE FROM hierarchical_bookmarks WHERE documentId = :documentId")
    suspend fun deleteAllHierarchicalBookmarksForDocument(documentId: String)

    @Query("SELECT COUNT(*) FROM hierarchical_bookmarks WHERE documentId NOT IN (SELECT id FROM study_documents)")
    suspend fun countOrphanHierarchicalBookmarks(): Int
}

