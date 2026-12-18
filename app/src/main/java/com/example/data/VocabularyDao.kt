package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface VocabularyDao {
    @Query("SELECT COUNT(*) FROM vocab_decks")
    suspend fun getDeckCount(): Int

    @Query("SELECT COUNT(*) FROM vocab_entries")
    suspend fun getEntryCount(): Int

    @Query("SELECT * FROM vocab_decks ORDER BY updatedAt DESC")
    suspend fun getAllDecksOnce(): List<VocabDeckEntity>

    @Query("SELECT * FROM vocab_entries ORDER BY word COLLATE NOCASE ASC")
    suspend fun getAllEntriesOnce(): List<VocabEntryEntity>

    @Query("SELECT * FROM vocab_folders ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAllFoldersOnce(): List<VocabFolderEntity>

    @Query("SELECT * FROM vocab_entry_folders")
    suspend fun getAllEntryFolderLinksOnce(): List<VocabEntryFolderCrossRef>

    @Query("SELECT * FROM vocab_srs")
    suspend fun getAllSrsOnce(): List<VocabSrsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecks(decks: List<VocabDeckEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<VocabEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<VocabFolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: VocabFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntryFolderLinks(links: List<VocabEntryFolderCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntryFolderLink(link: VocabEntryFolderCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSrsList(states: List<VocabSrsEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSrsState(state: VocabSrsEntity)

    @Query("UPDATE vocab_entries SET isBookmarked = :isBookmarked, updatedAt = :updatedAt WHERE id = :entryId")
    suspend fun updateEntryBookmark(entryId: String, isBookmarked: Boolean, updatedAt: Long)

    @Query("DELETE FROM vocab_decks WHERE id = :deckId")
    suspend fun deleteDeckById(deckId: String)

    @Query("DELETE FROM vocab_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String)

    @Query("DELETE FROM vocab_folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: String)

    @Query("DELETE FROM vocab_entry_folders WHERE entryId = :entryId AND folderId = :folderId")
    suspend fun deleteEntryFolderLink(entryId: String, folderId: String)

    @Query("DELETE FROM vocab_srs WHERE deckId = :deckId")
    suspend fun deleteSrsForDeck(deckId: String)

    @Query("DELETE FROM vocab_srs WHERE deckId = :deckId AND entryId = :entryId")
    suspend fun deleteSrsForEntry(deckId: String, entryId: String)

    @Query("DELETE FROM vocab_entry_folders")
    suspend fun deleteAllEntryFolderLinks()

    @Query("DELETE FROM vocab_folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM vocab_srs")
    suspend fun deleteAllSrs()

    @Query("DELETE FROM vocab_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM vocab_decks")
    suspend fun deleteAllDecks()
}
