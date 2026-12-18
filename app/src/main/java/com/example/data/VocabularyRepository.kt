package com.example.data

import androidx.room.withTransaction
import com.example.model.FlashcardSrsState
import com.example.model.VocabularyDeck
import com.example.model.VocabularyEntryFolderLink
import com.example.model.VocabularyFolder
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class VocabularySnapshot(
    val decks: List<VocabularyDeck> = emptyList(),
    val folders: List<VocabularyFolder> = emptyList(),
    val links: List<VocabularyEntryFolderLink> = emptyList(),
    val srsByDeck: Map<String, Map<String, FlashcardSrsState>> = emptyMap()
)

object VocabularyRepository {
    private val syncMutex = Mutex()

    suspend fun loadSnapshot(
        db: AppDatabase,
        appPrefs: ExamSetPreferences
    ): VocabularySnapshot = syncMutex.withLock {
        ensureMigratedUnlocked(db, appPrefs)
        return readFromRoomUnlocked(db)
    }

    suspend fun ensureMigratedFromPreferences(
        db: AppDatabase,
        appPrefs: ExamSetPreferences
    ) = syncMutex.withLock {
        ensureMigratedUnlocked(db, appPrefs)
    }

    suspend fun replaceSnapshot(
        db: AppDatabase,
        appPrefs: ExamSetPreferences,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        srsByDeck: Map<String, Map<String, FlashcardSrsState>>,
        mirrorToPrefs: Boolean = false
    ) = syncMutex.withLock {
        writeAllToRoomUnlocked(db, decks, folders, links, srsByDeck)
        if (mirrorToPrefs) {
            appPrefs.saveVocabularyDecks(decks)
            appPrefs.saveVocabularyFolders(folders)
            appPrefs.saveVocabularyEntryFolderLinks(links)
            appPrefs.saveAllVocabularySrsMaps(srsByDeck)
        }
        appPrefs.setVocabRoomSyncedEpoch(appPrefs.getVocabPrefsEpoch())
    }

    suspend fun saveDecksSnapshot(
        db: AppDatabase,
        appPrefs: ExamSetPreferences,
        decks: List<VocabularyDeck>
    ) = syncMutex.withLock {
        val dao = db.vocabularyDao()
        val existingFolders = dao.getAllFoldersOnce().map { it.toDomainModel() }
        val existingLinks = dao.getAllEntryFolderLinksOnce().map { it.toDomainModel() }
        val existingSrs = dao.getAllSrsOnce()
            .groupBy { it.deckId }
            .mapValues { (_, list) -> list.associate { it.entryId to it.toDomainModel() } }
        writeAllToRoomUnlocked(db, decks, existingFolders, existingLinks, existingSrs)
        appPrefs.setVocabRoomSyncedEpoch(appPrefs.getVocabPrefsEpoch())
    }

    suspend fun saveFoldersAndLinks(
        db: AppDatabase,
        appPrefs: ExamSetPreferences,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>
    ) = syncMutex.withLock {
        val dao = db.vocabularyDao()
        val validEntryIds = dao.getAllEntriesOnce().map { it.id }.toSet()
        val validFolderIds = folders.map { it.id }.toSet()
        val safeLinks = links.filter { it.entryId in validEntryIds && it.folderId in validFolderIds }
        db.withTransaction {
            dao.deleteAllEntryFolderLinks()
            dao.deleteAllFolders()
            if (folders.isNotEmpty()) {
                dao.insertFolders(folders.map { it.toEntity() })
            }
            if (safeLinks.isNotEmpty()) {
                dao.insertEntryFolderLinks(safeLinks.map { it.toEntity() })
            }
        }
        appPrefs.setVocabRoomSyncedEpoch(appPrefs.getVocabPrefsEpoch())
    }

    suspend fun upsertSrsState(
        db: AppDatabase,
        appPrefs: ExamSetPreferences,
        deckId: String,
        entryId: String,
        state: FlashcardSrsState
    ) = syncMutex.withLock {
        ensureMigratedUnlocked(db, appPrefs)
        db.vocabularyDao().upsertSrsState(state.toVocabEntity(deckId, entryId))
    }

    suspend fun toggleEntryBookmark(
        db: AppDatabase,
        appPrefs: ExamSetPreferences,
        entryId: String,
        isBookmarked: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    ) = syncMutex.withLock {
        ensureMigratedUnlocked(db, appPrefs)
        db.vocabularyDao().updateEntryBookmark(entryId, isBookmarked, updatedAt)
    }

    suspend fun deleteSrsForDeck(db: AppDatabase, deckId: String) = syncMutex.withLock {
        db.vocabularyDao().deleteSrsForDeck(deckId)
    }

    suspend fun deleteSrsForEntry(db: AppDatabase, deckId: String, entryId: String) = syncMutex.withLock {
        db.vocabularyDao().deleteSrsForEntry(deckId, entryId)
    }

    private suspend fun ensureMigratedUnlocked(
        db: AppDatabase,
        appPrefs: ExamSetPreferences
    ) {
        val dao = db.vocabularyDao()
        val roomDeckCount = dao.getDeckCount()
        val prefsEpoch = appPrefs.getVocabPrefsEpoch()
        val syncedEpoch = appPrefs.getVocabRoomSyncedEpoch()

        val prefsDecks = appPrefs.getVocabularyDecks()
        val prefsFolders = appPrefs.getVocabularyFolders()
        val prefsLinks = appPrefs.getVocabularyEntryFolderLinks()
        val prefsSrs = appPrefs.getAllVocabularySrsMaps()
        val prefsHasData = prefsDecks.isNotEmpty() || prefsFolders.isNotEmpty() || prefsSrs.isNotEmpty()

        val shouldPullFromPrefs = when {
            prefsEpoch > syncedEpoch && (prefsHasData || syncedEpoch >= 0L) -> true
            roomDeckCount == 0 && prefsHasData -> true
            else -> false
        }

        if (shouldPullFromPrefs) {
            writeAllToRoomUnlocked(db, prefsDecks, prefsFolders, prefsLinks, prefsSrs)
            appPrefs.setVocabRoomSyncedEpoch(prefsEpoch)
        } else if (syncedEpoch < 0L) {
            appPrefs.setVocabRoomSyncedEpoch(prefsEpoch)
        }
    }

    private suspend fun readFromRoomUnlocked(db: AppDatabase): VocabularySnapshot {
        val dao = db.vocabularyDao()
        val deckEntities = dao.getAllDecksOnce()
        val entryEntities = dao.getAllEntriesOnce()
        val folderEntities = dao.getAllFoldersOnce()
        val linkEntities = dao.getAllEntryFolderLinksOnce()
        val srsEntities = dao.getAllSrsOnce()

        val folderIdsByEntryId = linkEntities
            .groupBy { it.entryId }
            .mapValues { (_, list) -> list.map { it.folderId }.distinct() }

        val entriesByDeckId = entryEntities
            .groupBy { it.deckId }
            .mapValues { (_, list) ->
                list.map { e -> e.toDomainModel(folderIdsByEntryId[e.id].orEmpty()) }
            }

        val decks = deckEntities.map { d ->
            VocabularyDeck(
                id = d.id,
                title = d.title,
                language = d.language,
                languageVariant = d.languageVariant,
                translationLanguage = d.translationLanguage,
                levelCode = d.levelCode,
                customLevelLabel = d.customLevelLabel,
                domain = d.domain,
                entries = entriesByDeckId[d.id].orEmpty(),
                createdAt = d.createdAt,
                updatedAt = d.updatedAt
            )
        }

        val srsByDeck = srsEntities
            .groupBy { it.deckId }
            .mapValues { (_, list) ->
                list.associate { it.entryId to it.toDomainModel() }
            }

        return VocabularySnapshot(
            decks = decks,
            folders = folderEntities.map { it.toDomainModel() },
            links = linkEntities.map { it.toDomainModel() },
            srsByDeck = srsByDeck
        )
    }

    private suspend fun writeAllToRoomUnlocked(
        db: AppDatabase,
        decks: List<VocabularyDeck>,
        folders: List<VocabularyFolder>,
        links: List<VocabularyEntryFolderLink>,
        srsByDeck: Map<String, Map<String, FlashcardSrsState>>
    ) {
        val dao = db.vocabularyDao()
        val deckEntities = decks.map { it.toEntity() }
        val entryEntities = decks.flatMap { deck ->
            deck.entries.map { entry -> entry.toEntity(deck.id, deck.language) }
        }
        val validEntryIds = entryEntities.map { it.id }.toSet()
        val folderEntities = folders.map { it.toEntity() }
        val validFolderIds = folderEntities.map { it.id }.toSet()

        val dedupedLinks = linkedMapOf<Pair<String, String>, VocabularyEntryFolderLink>()
        links.forEach { l ->
            if (l.entryId in validEntryIds && l.folderId in validFolderIds) {
                dedupedLinks[l.entryId to l.folderId] = l
            }
        }
        decks.forEach { d ->
            d.entries.forEach { e ->
                e.folderIds.forEach { fId ->
                    if (fId in validFolderIds) {
                        val key = e.id to fId
                        if (!dedupedLinks.containsKey(key)) {
                            dedupedLinks[key] = VocabularyEntryFolderLink(
                                entryId = e.id,
                                folderId = fId,
                                isPrimary = true,
                                assignedAt = maxOf(e.updatedAt, e.createdAt)
                            )
                        }
                    }
                }
            }
        }

        val srsEntities = buildList {
            srsByDeck.forEach { (deckId, entryMap) ->
                if (deckId.isNotBlank()) {
                    entryMap.forEach { (entryId, st) ->
                        if (entryId.isNotBlank()) {
                            add(st.toVocabEntity(deckId, entryId))
                        }
                    }
                }
            }
        }

        db.withTransaction {
            dao.deleteAllSrs()
            dao.deleteAllEntryFolderLinks()
            dao.deleteAllFolders()
            dao.deleteAllEntries()
            dao.deleteAllDecks()

            if (deckEntities.isNotEmpty()) dao.insertDecks(deckEntities)
            if (entryEntities.isNotEmpty()) dao.insertEntries(entryEntities)
            if (folderEntities.isNotEmpty()) dao.insertFolders(folderEntities)
            if (dedupedLinks.isNotEmpty()) {
                dao.insertEntryFolderLinks(dedupedLinks.values.map { it.toEntity() })
            }
            if (srsEntities.isNotEmpty()) dao.insertSrsList(srsEntities)
        }
    }
}
