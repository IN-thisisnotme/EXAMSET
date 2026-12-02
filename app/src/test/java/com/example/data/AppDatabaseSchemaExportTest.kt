package com.example.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppDatabaseSchemaExportTest {

    private fun resolveExportedSchemaFile(): File {
        val relative = "schemas/com.example.data.AppDatabase/13.json"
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
    fun exportedSchemaJson_existsAndCoversAllVersion13TablesAndIndices() {
        val schemaFile = resolveExportedSchemaFile()
        val rawJson = schemaFile.readText()
        assertTrue("Schema JSON must declare formatVersion 1", rawJson.contains("\"formatVersion\": 1"))
        assertTrue("Schema JSON must declare database version 13", rawJson.contains("\"version\": 13"))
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
            "vocab_srs"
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
            "index_vocab_srs_entryId"
        )
        expectedIndices.forEach { indexName ->
            assertTrue(
                "Exported Room schema JSON missing index '$indexName'",
                rawJson.contains("\"name\": \"$indexName\"")
            )
        }
    }
}
