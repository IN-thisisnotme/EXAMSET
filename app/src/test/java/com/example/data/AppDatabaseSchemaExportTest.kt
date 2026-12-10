package com.example.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppDatabaseSchemaExportTest {

    private fun resolveExportedSchemaFile(version: Int = 16): File {
        val relative = "schemas/com.example.data.AppDatabase/$version.json"
        val candidates = listOf(
            File(relative),
            File("app", relative)
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Exported Room schema JSON not found at ${candidates.joinToString { it.path }}")
    }

    @Test
    fun roomGeneratedDatabaseImpl_isPresentOnClasspath() {
        val implClass = Class.forName("com.example.data.AppDatabase_Impl")
        assertTrue(
            "Generated Room implementation must extend AppDatabase",
            AppDatabase::class.java.isAssignableFrom(implClass)
        )
    }

    @Test
    fun exportedSchemaJson_existsAndCoversAllVersion16TablesAndIndices() {
        val schemaFile = resolveExportedSchemaFile(16)
        val rawJson = schemaFile.readText()
        assertTrue("Schema JSON must declare formatVersion 1", rawJson.contains("\"formatVersion\": 1"))
        assertTrue("Schema JSON must declare database version 16", rawJson.contains("\"version\": 16"))
        assertTrue(
            "Schema JSON must include non-empty Room identityHash",
            Regex("\"identityHash\"\\s*:\\s*\"[a-f0-9]{32}\"").containsMatchIn(rawJson)
        )

        val expectedTables = listOf(
            "question_papers",
            "test_attempts",
            "daily_study_analytics",
            "study_notes",
            "backup_snapshots",
            "vocab_decks",
            "vocab_entries",
            "vocab_folders",
            "vocab_entry_folders",
            "vocab_srs",
            "study_documents",
            "document_annotations",
            "reading_history",
            "document_sessions",
            "tab_groups",
            "workspace_presets"
        )
        expectedTables.forEach { table ->
            assertTrue(
                "Exported Room schema JSON missing table '$table'",
                rawJson.contains("\"tableName\": \"$table\"")
            )
        }

        val expectedIndices = listOf(
            "index_test_attempts_paperId",
            "index_test_attempts_paperId_createdAt",
            "index_question_papers_folderId",
            "index_question_papers_bookletNumber",
            "index_vocab_decks_language_level",
            "index_vocab_entries_deckId",
            "index_vocab_entries_language_level",
            "index_vocab_entries_wordKey",
            "index_vocab_entries_spellingKey",
            "index_vocab_folders_lang_parent",
            "index_vocab_folders_lang_canonical",
            "index_vocab_entry_folders_entryId",
            "index_vocab_entry_folders_folderId",
            "index_vocab_srs_dueAt",
            "index_vocab_srs_entryId",
            "index_study_documents_sha256Hash",
            "index_study_documents_updatedAt",
            "index_document_annotations_documentId",
            "index_document_annotations_documentId_pageNumber",
            "index_reading_history_documentId",
            "index_reading_history_visitedAt",
            "index_document_sessions_documentId",
            "index_document_sessions_tabOrder",
            "index_document_sessions_lastActiveAt",
            "index_document_sessions_groupId",
            "index_tab_groups_sortOrder",
            "index_workspace_presets_updatedAt"
        )
        expectedIndices.forEach { indexName ->
            assertTrue(
                "Exported Room schema JSON missing index '$indexName'",
                rawJson.contains("\"name\": \"$indexName\"")
            )
        }
    }
}
