package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Step 1: Pre-validation - Ensure question_papers exists and has required v1 columns
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        val requiredV1Columns = setOf(
            "id", "title", "subject", "topic", "exam",
            "questionCount", "answerKeyCount", "explanationCount",
            "rawText", "createdAt", "updatedAt"
        )
        val missingColumns = requiredV1Columns - existingColumns
        if (missingColumns.isNotEmpty()) {
            throw IllegalStateException(
                "Unsupported database schema at version 1: missing required columns $missingColumns in question_papers. Migration aborted to prevent data loss."
            )
        }

        // If setNumber already exists, skip table rebuild
        if (existingColumns.contains("setNumber")) {
            return
        }

        // Step 2: Record original row count
        val countCursor = db.query("SELECT COUNT(*) FROM `question_papers`")
        var originalRowCount = 0
        try {
            if (countCursor.moveToFirst()) {
                originalRowCount = countCursor.getInt(0)
            }
        } finally {
            countCursor.close()
        }

        // Step 3: Create staging table question_papers_v2 with exact 12-column Room v5 schema (dflt_value = null)
        db.execSQL(
            "CREATE TABLE `question_papers_v2` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`subject` TEXT NOT NULL, " +
                "`topic` TEXT NOT NULL, " +
                "`setNumber` TEXT NOT NULL, " +
                "`exam` TEXT NOT NULL, " +
                "`questionCount` INTEGER NOT NULL, " +
                "`answerKeyCount` INTEGER NOT NULL, " +
                "`explanationCount` INTEGER NOT NULL, " +
                "`rawText` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL" +
            ")"
        )

        // Step 4: Copy data, populating setNumber with 'Set A'
        db.execSQL(
            "INSERT INTO `question_papers_v2` (" +
                "`id`, `title`, `subject`, `topic`, `setNumber`, `exam`, " +
                "`questionCount`, `answerKeyCount`, `explanationCount`, `rawText`, " +
                "`createdAt`, `updatedAt`" +
            ") " +
            "SELECT `id`, `title`, `subject`, `topic`, 'Set A', `exam`, " +
            "`questionCount`, `answerKeyCount`, `explanationCount`, `rawText`, " +
            "`createdAt`, `updatedAt` " +
            "FROM `question_papers`"
        )

        // Step 5: Post-copy invariant checks before dropping original table
        val newCountCursor = db.query("SELECT COUNT(*) FROM `question_papers_v2`")
        var newRowCount = 0
        try {
            if (newCountCursor.moveToFirst()) {
                newRowCount = newCountCursor.getInt(0)
            }
        } finally {
            newCountCursor.close()
        }

        if (newRowCount != originalRowCount) {
            throw IllegalStateException(
                "Migration 1->2 invariant failure: row count mismatch. Expected $originalRowCount, found $newRowCount. Migration aborted to prevent data loss."
            )
        }

        // Verify all IDs preserved
        val missingIdCursor = db.query(
            "SELECT COUNT(*) FROM `question_papers` WHERE `id` NOT IN (SELECT `id` FROM `question_papers_v2`)"
        )
        var missingIdCount = 0
        try {
            if (missingIdCursor.moveToFirst()) {
                missingIdCount = missingIdCursor.getInt(0)
            }
        } finally {
            missingIdCursor.close()
        }

        if (missingIdCount > 0) {
            throw IllegalStateException(
                "Migration 1->2 invariant failure: $missingIdCount records lost during staging copy. Migration aborted to prevent data loss."
            )
        }

        // Step 6: Drop original table and rename staging table
        db.execSQL("DROP TABLE `question_papers`")
        db.execSQL("ALTER TABLE `question_papers_v2` RENAME TO `question_papers`")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `test_attempts` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`paperId` INTEGER NOT NULL, " +
                "`answersJson` TEXT NOT NULL, " +
                "`isSubmitted` INTEGER NOT NULL, " +
                "`score` REAL NOT NULL, " +
                "`correctCount` INTEGER NOT NULL, " +
                "`incorrectCount` INTEGER NOT NULL, " +
                "`unansweredCount` INTEGER NOT NULL, " +
                "`totalQuestions` INTEGER NOT NULL, " +
                "`timeSpentSeconds` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`submittedAt` INTEGER, " +
                "FOREIGN KEY(`paperId`) REFERENCES `question_papers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Version 4 maintenance migration - ensure schema integrity for test_attempts
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `test_attempts` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`paperId` INTEGER NOT NULL, " +
                "`answersJson` TEXT NOT NULL, " +
                "`isSubmitted` INTEGER NOT NULL, " +
                "`score` REAL NOT NULL, " +
                "`correctCount` INTEGER NOT NULL, " +
                "`incorrectCount` INTEGER NOT NULL, " +
                "`unansweredCount` INTEGER NOT NULL, " +
                "`totalQuestions` INTEGER NOT NULL, " +
                "`timeSpentSeconds` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`submittedAt` INTEGER, " +
                "FOREIGN KEY(`paperId`) REFERENCES `question_papers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `daily_study_analytics` (" +
                "`dateString` TEXT NOT NULL, " +
                "`totalTestTimeSeconds` INTEGER NOT NULL, " +
                "`testsCompletedCount` INTEGER NOT NULL, " +
                "`testsStartedCount` INTEGER NOT NULL, " +
                "`questionsAttemptedCount` INTEGER NOT NULL, " +
                "`correctAnswersCount` INTEGER NOT NULL, " +
                "`dailyGoalSeconds` INTEGER NOT NULL, " +
                "`lastUpdatedTimestamp` INTEGER NOT NULL, " +
                "PRIMARY KEY(`dateString`)" +
            ")"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Pre-validate existing columns to ensure idempotent migration
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("folderId")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `folderId` TEXT DEFAULT NULL")
        }
        if (!existingColumns.contains("rollNumber")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `rollNumber` TEXT NOT NULL DEFAULT ''")
        }
        if (!existingColumns.contains("bookletNumber")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `bookletNumber` TEXT NOT NULL DEFAULT ''")
        }
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("durationMinutes")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `durationMinutes` INTEGER NOT NULL DEFAULT 60")
        }
        if (!existingColumns.contains("positiveMarks")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `positiveMarks` REAL NOT NULL DEFAULT 4.0")
        }
        if (!existingColumns.contains("negativeMarks")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `negativeMarks` REAL NOT NULL DEFAULT 1.0")
        }
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("manualCategory")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `manualCategory` TEXT NOT NULL DEFAULT ''")
        }

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `study_notes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`folderId` TEXT DEFAULT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`subject` TEXT NOT NULL, " +
                "`sourceAi` TEXT NOT NULL, " +
                "`rawContent` TEXT NOT NULL, " +
                "`bookmarkedLinesJson` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL" +
            ")"
        )
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`study_notes`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("collectionType")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `collectionType` TEXT NOT NULL DEFAULT 'ONE_LINERS'")
        }
        if (!existingColumns.contains("customLabel")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `customLabel` TEXT NOT NULL DEFAULT ''")
        }
        if (!existingColumns.contains("linkedPaperId")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `linkedPaperId` INTEGER DEFAULT NULL")
        }
        if (!existingColumns.contains("formatRuleJson")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `formatRuleJson` TEXT NOT NULL DEFAULT '{}'")
        }
        if (!existingColumns.contains("masteredBlocksJson")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `masteredBlocksJson` TEXT NOT NULL DEFAULT '[]'")
        }
        if (!existingColumns.contains("syncUid")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `syncUid` TEXT NOT NULL DEFAULT ''")
        }

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `backup_snapshots` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`provider` TEXT NOT NULL, " +
                "`fileName` TEXT NOT NULL, " +
                "`localPath` TEXT NOT NULL, " +
                "`remoteFileId` TEXT NOT NULL, " +
                "`checksumSha256` TEXT NOT NULL, " +
                "`papersCount` INTEGER NOT NULL, " +
                "`notesCount` INTEGER NOT NULL, " +
                "`foldersCount` INTEGER NOT NULL, " +
                "`attemptsCount` INTEGER NOT NULL, " +
                "`sizeBytes` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`details` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL" +
            ")"
        )
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("unattendedMarks")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `unattendedMarks` REAL NOT NULL DEFAULT 0.0")
        }
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_test_attempts_paperId` ON `test_attempts` (`paperId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_test_attempts_paperId_createdAt` ON `test_attempts` (`paperId`, `createdAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_question_papers_folderId` ON `question_papers` (`folderId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_question_papers_bookletNumber` ON `question_papers` (`bookletNumber`)")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`study_notes`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("course")) {
            db.execSQL("ALTER TABLE `study_notes` ADD COLUMN `course` TEXT NOT NULL DEFAULT ''")
        }
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vocab_decks` (" +
                "`id` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`language` TEXT NOT NULL, " +
                "`languageVariant` TEXT NOT NULL, " +
                "`translationLanguage` TEXT NOT NULL, " +
                "`levelCode` TEXT NOT NULL, " +
                "`customLevelLabel` TEXT NOT NULL, " +
                "`domain` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`)" +
            ")"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_vocab_decks_language_level` ON `vocab_decks` (`language`, `levelCode`)"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vocab_entries` (" +
                "`id` TEXT NOT NULL, " +
                "`deckId` TEXT NOT NULL, " +
                "`language` TEXT NOT NULL, " +
                "`languageVariant` TEXT NOT NULL, " +
                "`translationLanguage` TEXT NOT NULL, " +
                "`levelCode` TEXT NOT NULL, " +
                "`customLevelLabel` TEXT NOT NULL, " +
                "`word` TEXT NOT NULL, " +
                "`normalizedWordKey` TEXT NOT NULL, " +
                "`canonicalSpellingKey` TEXT NOT NULL, " +
                "`pronunciation` TEXT NOT NULL, " +
                "`partOfSpeech` TEXT NOT NULL, " +
                "`meaning` TEXT NOT NULL, " +
                "`translation` TEXT NOT NULL, " +
                "`examplesJson` TEXT NOT NULL, " +
                "`synonymsJson` TEXT NOT NULL, " +
                "`antonymsJson` TEXT NOT NULL, " +
                "`collocationsJson` TEXT NOT NULL, " +
                "`usageNote` TEXT NOT NULL, " +
                "`glossaryDetailsJson` TEXT NOT NULL, " +
                "`isBookmarked` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`deckId`) REFERENCES `vocab_decks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entries_deckId` ON `vocab_entries` (`deckId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entries_language_level` ON `vocab_entries` (`language`, `levelCode`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entries_wordKey` ON `vocab_entries` (`normalizedWordKey`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entries_spellingKey` ON `vocab_entries` (`canonicalSpellingKey`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vocab_folders` (" +
                "`id` TEXT NOT NULL, " +
                "`language` TEXT NOT NULL, " +
                "`parentId` TEXT, " +
                "`name` TEXT NOT NULL, " +
                "`canonicalPathKey` TEXT NOT NULL, " +
                "`aliasesJson` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`)" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_folders_lang_parent` ON `vocab_folders` (`language`, `parentId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vocab_folders_lang_canonical` ON `vocab_folders` (`language`, `canonicalPathKey`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vocab_entry_folders` (" +
                "`entryId` TEXT NOT NULL, " +
                "`folderId` TEXT NOT NULL, " +
                "`isPrimary` INTEGER NOT NULL, " +
                "`folderNote` TEXT NOT NULL, " +
                "`assignedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`entryId`, `folderId`), " +
                "FOREIGN KEY(`entryId`) REFERENCES `vocab_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`folderId`) REFERENCES `vocab_folders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entry_folders_entryId` ON `vocab_entry_folders` (`entryId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_entry_folders_folderId` ON `vocab_entry_folders` (`folderId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `vocab_srs` (" +
                "`deckId` TEXT NOT NULL, " +
                "`entryId` TEXT NOT NULL, " +
                "`repetitions` INTEGER NOT NULL, " +
                "`easeFactor` REAL NOT NULL, " +
                "`intervalDays` INTEGER NOT NULL, " +
                "`dueAtMillis` INTEGER NOT NULL, " +
                "`lastReviewedAtMillis` INTEGER NOT NULL, " +
                "`lapses` INTEGER NOT NULL, " +
                "`lastRating` TEXT NOT NULL, " +
                "`reviewCount` INTEGER NOT NULL, " +
                "`correctCount` INTEGER NOT NULL, " +
                "PRIMARY KEY(`deckId`, `entryId`)" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_srs_dueAt` ON `vocab_srs` (`dueAtMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocab_srs_entryId` ON `vocab_srs` (`entryId`)")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val cursorInfo = db.query("PRAGMA table_info(`question_papers`)")
        val existingColumns = mutableSetOf<String>()
        try {
            val nameColIdx = cursorInfo.getColumnIndex("name")
            while (cursorInfo.moveToNext()) {
                if (nameColIdx >= 0) {
                    existingColumns.add(cursorInfo.getString(nameColIdx))
                }
            }
        } finally {
            cursorInfo.close()
        }

        if (!existingColumns.contains("markingScheme")) {
            db.execSQL("ALTER TABLE `question_papers` ADD COLUMN `markingScheme` TEXT NOT NULL DEFAULT 'CUSTOM'")
        }

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `study_documents` (" +
                "`id` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`mimeType` TEXT NOT NULL, " +
                "`sha256Hash` TEXT NOT NULL, " +
                "`byteSize` INTEGER NOT NULL, " +
                "`pageCount` INTEGER NOT NULL, " +
                "`storageRef` TEXT NOT NULL, " +
                "`linkedSubject` TEXT NOT NULL, " +
                "`lastOpenedPage` INTEGER NOT NULL, " +
                "`bookmarksJson` TEXT NOT NULL, " +
                "`readingScrollOffset` REAL NOT NULL, " +
                "`viewerPrefsJson` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`)" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_documents_sha256Hash` ON `study_documents` (`sha256Hash`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_documents_updatedAt` ON `study_documents` (`updatedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `document_annotations` (" +
                "`documentId` TEXT NOT NULL, " +
                "`pageNumber` INTEGER NOT NULL, " +
                "`annotationsJson` TEXT NOT NULL, " +
                "`masksJson` TEXT NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`documentId`, `pageNumber`), " +
                "FOREIGN KEY(`documentId`) REFERENCES `study_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_annotations_documentId` ON `document_annotations` (`documentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_annotations_documentId_pageNumber` ON `document_annotations` (`documentId`, `pageNumber`)")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `reading_history` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`documentId` TEXT NOT NULL, " +
                "`documentTitle` TEXT NOT NULL, " +
                "`pageNumber` INTEGER NOT NULL, " +
                "`visitedAt` INTEGER NOT NULL, " +
                "FOREIGN KEY(`documentId`) REFERENCES `study_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_history_documentId` ON `reading_history` (`documentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_history_visitedAt` ON `reading_history` (`visitedAt`)")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `document_sessions` (" +
                "`sessionId` TEXT NOT NULL, " +
                "`documentId` TEXT NOT NULL, " +
                "`tabOrder` INTEGER NOT NULL, " +
                "`tabLabel` TEXT NOT NULL, " +
                "`colorTagHex` TEXT NOT NULL, " +
                "`isPinned` INTEGER NOT NULL, " +
                "`isLocked` INTEGER NOT NULL, " +
                "`groupId` TEXT, " +
                "`currentPage` INTEGER NOT NULL, " +
                "`scrollOffset` REAL NOT NULL, " +
                "`zoomMode` TEXT NOT NULL, " +
                "`zoomScale` REAL NOT NULL, " +
                "`readingMode` TEXT NOT NULL, " +
                "`readingAppearance` TEXT NOT NULL, " +
                "`brightness` REAL NOT NULL, " +
                "`contrast` REAL NOT NULL, " +
                "`viewRotationsJson` TEXT NOT NULL, " +
                "`sidebarOpen` INTEGER NOT NULL, " +
                "`searchQuery` TEXT NOT NULL, " +
                "`hasPendingEdits` INTEGER NOT NULL, " +
                "`lastActiveAt` INTEGER NOT NULL, " +
                "`isClosed` INTEGER NOT NULL, " +
                "PRIMARY KEY(`sessionId`), " +
                "FOREIGN KEY(`documentId`) REFERENCES `study_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_sessions_documentId` ON `document_sessions` (`documentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_sessions_tabOrder` ON `document_sessions` (`tabOrder`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_sessions_lastActiveAt` ON `document_sessions` (`lastActiveAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_sessions_groupId` ON `document_sessions` (`groupId`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tab_groups` (" +
                "`id` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`colorHex` TEXT NOT NULL, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`isCollapsed` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`)" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tab_groups_sortOrder` ON `tab_groups` (`sortOrder`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workspace_presets` (" +
                "`id` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`tabsJson` TEXT NOT NULL, " +
                "`activeSessionId` TEXT, " +
                "`splitDirection` TEXT NOT NULL, " +
                "`splitRatio` REAL NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`)" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workspace_presets_updatedAt` ON `workspace_presets` (`updatedAt`)")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `page_search_index` (" +
                "`documentId` TEXT NOT NULL, " +
                "`pageNumber` INTEGER NOT NULL, " +
                "`textContent` TEXT NOT NULL, " +
                "`sourceType` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`documentId`, `pageNumber`), " +
                "FOREIGN KEY(`documentId`) REFERENCES `study_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_page_search_index_documentId` ON `page_search_index` (`documentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_page_search_index_status` ON `page_search_index` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_page_search_index_updatedAt` ON `page_search_index` (`updatedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `hierarchical_bookmarks` (" +
                "`id` TEXT NOT NULL, " +
                "`documentId` TEXT NOT NULL, " +
                "`parentId` TEXT, " +
                "`isFolder` INTEGER NOT NULL, " +
                "`pageNumber` INTEGER NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`colorHex` TEXT NOT NULL, " +
                "`importance` TEXT NOT NULL, " +
                "`anchorSnippet` TEXT NOT NULL, " +
                "`anchorRectJson` TEXT NOT NULL, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`documentId`) REFERENCES `study_documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
            ")"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_hierarchical_bookmarks_documentId` ON `hierarchical_bookmarks` (`documentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_hierarchical_bookmarks_parentId` ON `hierarchical_bookmarks` (`parentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_hierarchical_bookmarks_pageNumber` ON `hierarchical_bookmarks` (`pageNumber`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_hierarchical_bookmarks_sortOrder` ON `hierarchical_bookmarks` (`sortOrder`)")
    }
}

@Database(
    entities = [
        PaperEntity::class,
        AttemptEntity::class,
        DailyStudyAnalyticsEntity::class,
        StudyNoteEntity::class,
        BackupSnapshotEntity::class,
        VocabDeckEntity::class,
        VocabEntryEntity::class,
        VocabFolderEntity::class,
        VocabEntryFolderCrossRef::class,
        VocabSrsEntity::class,
        StudyDocumentEntity::class,
        DocumentAnnotationEntity::class,
        ReadingHistoryEntity::class,
        DocumentSessionEntity::class,
        TabGroupEntity::class,
        WorkspacePresetEntity::class,
        PageSearchIndexEntity::class,
        HierarchicalBookmarkEntity::class
    ],
    // [DEPRECATED 2026-12-08] Reason: Room bumped to v17 for Stage 3 page_search_index and hierarchical_bookmarks tables. Restore if: reverting Stage 3 additive tables.
    // version = 16,
    version = 17,
    // [DEPRECATED 2026-12-02] Reason: Room schema export disabled previously, hiding schema diffs. Restore if: schema JSON export is intentionally disabled.
    // exportSchema = false
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paperDao(): PaperDao
    abstract fun studyNoteDao(): StudyNoteDao
    abstract fun backupSnapshotDao(): BackupSnapshotDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun studyDocumentDao(): StudyDocumentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "examset_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17
                    )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

