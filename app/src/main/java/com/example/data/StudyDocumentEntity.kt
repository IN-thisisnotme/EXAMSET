package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_documents",
    indices = [
        Index(value = ["sha256Hash"]),
        Index(value = ["updatedAt"])
    ]
)
data class StudyDocumentEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val mimeType: String,
    val sha256Hash: String,
    val byteSize: Long,
    val pageCount: Int,
    val storageRef: String,
    val linkedSubject: String = "",
    val lastOpenedPage: Int = 0,
    val bookmarksJson: String = "[]",
    val readingScrollOffset: Float = 0f,
    val viewerPrefsJson: String = "{}",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "document_annotations",
    primaryKeys = ["documentId", "pageNumber"],
    foreignKeys = [
        ForeignKey(
            entity = StudyDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["documentId", "pageNumber"])
    ]
)
data class DocumentAnnotationEntity(
    val documentId: String,
    val pageNumber: Int,
    val annotationsJson: String = "{}",
    val masksJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reading_history",
    foreignKeys = [
        ForeignKey(
            entity = StudyDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["visitedAt"])
    ]
)
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val documentId: String,
    val documentTitle: String,
    val pageNumber: Int,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "document_sessions",
    foreignKeys = [
        ForeignKey(
            entity = StudyDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["tabOrder"]),
        Index(value = ["lastActiveAt"]),
        Index(value = ["groupId"])
    ]
)
data class DocumentSessionEntity(
    @PrimaryKey
    val sessionId: String,
    val documentId: String,
    val tabOrder: Int = 0,
    val tabLabel: String = "",
    val colorTagHex: String = "",
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val groupId: String? = null,
    val currentPage: Int = 0,
    val scrollOffset: Float = 0f,
    val zoomMode: String = "FIT_WIDTH",
    val zoomScale: Float = 1.0f,
    val readingMode: String = "CONTINUOUS",
    val readingAppearance: String = "LIGHT",
    val brightness: Float = 1.0f,
    val contrast: Float = 1.0f,
    val viewRotationsJson: String = "{}",
    val sidebarOpen: Boolean = false,
    val searchQuery: String = "",
    val hasPendingEdits: Boolean = false,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val isClosed: Boolean = false
)

@Entity(
    tableName = "tab_groups",
    indices = [
        Index(value = ["sortOrder"])
    ]
)
data class TabGroupEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorHex: String = "#0F766E",
    val sortOrder: Int = 0,
    val isCollapsed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "workspace_presets",
    indices = [
        Index(value = ["updatedAt"])
    ]
)
data class WorkspacePresetEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String = "",
    val tabsJson: String = "[]",
    val activeSessionId: String? = null,
    val splitDirection: String = "NONE",
    val splitRatio: Float = 0.5f,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "page_search_index",
    primaryKeys = ["documentId", "pageNumber"],
    foreignKeys = [
        ForeignKey(
            entity = StudyDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["status"]),
        Index(value = ["updatedAt"])
    ]
)
data class PageSearchIndexEntity(
    val documentId: String,
    val pageNumber: Int,
    val textContent: String = "",
    val sourceType: String = "NATIVE",
    val status: String = "NOT_INDEXED",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "hierarchical_bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = StudyDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["parentId"]),
        Index(value = ["pageNumber"]),
        Index(value = ["sortOrder"])
    ]
)
data class HierarchicalBookmarkEntity(
    @PrimaryKey
    val id: String,
    val documentId: String,
    val parentId: String? = null,
    val isFolder: Boolean = false,
    val pageNumber: Int = 0,
    val title: String,
    val description: String = "",
    val category: String = "",
    val colorHex: String = "#F59E0B",
    val importance: String = "NORMAL",
    val anchorSnippet: String = "",
    val anchorRectJson: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)


