package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY lastOpenedAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DocumentEntity?

    @Query("SELECT * FROM documents ORDER BY lastOpenedAt DESC")
    suspend fun getAllSnapshot(): List<DocumentEntity>

    @Query(
        "SELECT * FROM documents WHERE title LIKE '%' || :query || '%' " +
            "OR folderName LIKE '%' || :query || '%' " +
            "OR extractedTextCache LIKE '%' || :query || '%' " +
            "ORDER BY lastOpenedAt DESC"
    )
    fun searchFullText(query: String): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: DocumentEntity): Long

    @Update
    suspend fun update(doc: DocumentEntity)

    @Query("UPDATE documents SET currentPage = :page, lastOpenedAt = :timestamp WHERE id = :docId")
    suspend fun updateProgress(docId: Long, page: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET lastOpenedAt = 0 WHERE id = :docId")
    suspend fun clearFromRecent(docId: Long)

    @Query("UPDATE documents SET isFavorite = :favorite WHERE id = :docId")
    suspend fun setFavorite(docId: Long, favorite: Boolean)

    @Query("UPDATE documents SET isBiometricLocked = :locked WHERE id = :docId")
    suspend fun setBiometricLocked(docId: Long, locked: Boolean)

    @Query("UPDATE documents SET isPasswordLocked = :locked, filePath = :filePath WHERE id = :docId")
    suspend fun setPasswordLockState(docId: Long, locked: Boolean, filePath: String)

    @Query("UPDATE documents SET extractedTextCache = :text WHERE id = :docId")
    suspend fun updateExtractedText(docId: Long, text: String)

    @Query("SELECT * FROM documents WHERE driveFileId = :driveFileId LIMIT 1")
    suspend fun findByDriveFileId(driveFileId: String): DocumentEntity?

    @Query("UPDATE documents SET driveFileId = :driveFileId, driveModifiedTime = :modifiedTime, fileSizeBytes = :fileSizeBytes WHERE id = :docId")
    suspend fun updateDriveSyncMeta(docId: Long, driveFileId: String, modifiedTime: String, fileSizeBytes: Long)

    @Query("UPDATE documents SET driveFileId = :driveFileId, driveModifiedTime = :modifiedTime, fileSizeBytes = :fileSizeBytes, pageCount = :pageCount WHERE id = :docId")
    suspend fun updateDrivePulledDocument(docId: Long, driveFileId: String, modifiedTime: String, fileSizeBytes: Long, pageCount: Int)

    @Query("DELETE FROM documents WHERE id = :docId")
    suspend fun deleteById(docId: Long)
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    fun observeForDocument(docId: Long): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getForDocumentSnapshot(docId: Long): List<AnnotationEntity>

    @Query("SELECT * FROM annotations")
    suspend fun getAllSnapshot(): List<AnnotationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(annotation: AnnotationEntity): Long

    @Update
    suspend fun update(annotation: AnnotationEntity)

    @Delete
    suspend fun delete(annotation: AnnotationEntity)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM annotations WHERE documentId = :docId AND pageIndex = :pageIndex AND type = :type")
    suspend fun deleteByPageAndType(docId: Long, pageIndex: Int, type: String)

    @Query("DELETE FROM annotations WHERE documentId = :docId")
    suspend fun deleteForDocument(docId: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
    fun observeForDocument(docId: Long): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt DESC")
    fun observeForDocument(docId: Long): Flow<List<VoiceNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: VoiceNoteEntity): Long

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VocabDao {
    @Query("SELECT * FROM vocab_words ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VocabWordEntity>>

    @Query("SELECT * FROM vocab_words ORDER BY createdAt ASC")
    suspend fun getAllChronological(): List<VocabWordEntity>

    @Query("SELECT * FROM vocab_words WHERE normalizedWord = :normalized LIMIT 1")
    suspend fun findByNormalized(normalized: String): VocabWordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(word: VocabWordEntity): Long

    @Update
    suspend fun update(word: VocabWordEntity)

    @Query("DELETE FROM vocab_words WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE documentId = :docId ORDER BY createdAt ASC")
    fun observeForDocument(docId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE documentId = :docId")
    suspend fun clearForDocument(docId: Long)
}
