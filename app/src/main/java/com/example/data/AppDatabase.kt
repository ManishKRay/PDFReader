package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        DocumentEntity::class,
        AnnotationEntity::class,
        BookmarkEntity::class,
        VoiceNoteEntity::class,
        VocabWordEntity::class,
        ChatMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun vocabDao(): VocabDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE documents ADD COLUMN driveFileId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE documents ADD COLUMN driveModifiedTime TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "foliopdf_offline.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class FolioRepository(private val db: AppDatabase) {
    val allDocuments: Flow<List<DocumentEntity>> = db.documentDao().observeAllDocuments()
    val allVocabWords: Flow<List<VocabWordEntity>> = db.vocabDao().observeAll()

    fun searchDocuments(query: String): Flow<List<DocumentEntity>> =
        if (query.isBlank()) allDocuments else db.documentDao().searchFullText(query.trim())

    suspend fun getDocumentById(id: Long): DocumentEntity? = db.documentDao().getById(id)
    suspend fun findByDriveFileId(driveFileId: String): DocumentEntity? = db.documentDao().findByDriveFileId(driveFileId)
    suspend fun getAllDocumentsSnapshot(): List<DocumentEntity> = db.documentDao().getAllSnapshot()
    suspend fun insertDocument(doc: DocumentEntity): Long = db.documentDao().insert(doc)
    suspend fun updateDocument(doc: DocumentEntity) = db.documentDao().update(doc)
    suspend fun updateDriveSyncMeta(docId: Long, driveFileId: String, modifiedTime: String, fileSizeBytes: Long) =
        db.documentDao().updateDriveSyncMeta(docId, driveFileId, modifiedTime, fileSizeBytes)
    suspend fun updateDrivePulledDocument(docId: Long, driveFileId: String, modifiedTime: String, fileSizeBytes: Long, pageCount: Int) =
        db.documentDao().updateDrivePulledDocument(docId, driveFileId, modifiedTime, fileSizeBytes, pageCount)
    suspend fun updateProgress(docId: Long, page: Int) = db.documentDao().updateProgress(docId, page)
    suspend fun removeFromRecent(docId: Long) = db.documentDao().clearFromRecent(docId)
    suspend fun setFavorite(docId: Long, fav: Boolean) = db.documentDao().setFavorite(docId, fav)
    suspend fun setBiometricLocked(docId: Long, locked: Boolean) = db.documentDao().setBiometricLocked(docId, locked)
    suspend fun setPasswordLockState(docId: Long, locked: Boolean, filePath: String) =
        db.documentDao().setPasswordLockState(docId, locked, filePath)
    suspend fun updateExtractedText(docId: Long, text: String) = db.documentDao().updateExtractedText(docId, text)
    suspend fun deleteDocument(docId: Long) {
        db.annotationDao().deleteForDocument(docId)
        db.chatDao().clearForDocument(docId)
        db.documentDao().deleteById(docId)
    }

    fun observeAnnotations(docId: Long): Flow<List<AnnotationEntity>> = db.annotationDao().observeForDocument(docId)
    suspend fun getAnnotationsSnapshot(docId: Long): List<AnnotationEntity> = db.annotationDao().getForDocumentSnapshot(docId)
    suspend fun getAllAnnotationsSnapshot(): List<AnnotationEntity> = db.annotationDao().getAllSnapshot()
    suspend fun insertAnnotation(annotation: AnnotationEntity): Long = db.annotationDao().insert(annotation)
    suspend fun updateAnnotation(annotation: AnnotationEntity) = db.annotationDao().update(annotation)
    suspend fun deleteAnnotationById(id: Long) = db.annotationDao().deleteById(id)
    suspend fun clearAnnotationsForDocument(docId: Long) = db.annotationDao().deleteForDocument(docId)
    suspend fun clearPageAnnotationsOfType(docId: Long, pageIndex: Int, type: String) =
        db.annotationDao().deleteByPageAndType(docId, pageIndex, type)

    fun observeBookmarks(docId: Long): Flow<List<BookmarkEntity>> = db.bookmarkDao().observeForDocument(docId)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long = db.bookmarkDao().insert(bookmark)
    suspend fun deleteBookmark(id: Long) = db.bookmarkDao().deleteById(id)

    fun observeVoiceNotes(docId: Long): Flow<List<VoiceNoteEntity>> = db.voiceNoteDao().observeForDocument(docId)
    suspend fun insertVoiceNote(note: VoiceNoteEntity): Long = db.voiceNoteDao().insert(note)
    suspend fun deleteVoiceNote(id: Long) = db.voiceNoteDao().deleteById(id)

    suspend fun getAllVocabChronological(): List<VocabWordEntity> = db.vocabDao().getAllChronological()

    /**
     * 1-Tap Save with Duplicate Prevention.
     * Returns true if newly inserted, false if already saved in the vault.
     */
    suspend fun saveVocabWordUnique(word: VocabWordEntity): Boolean {
        val normalized = word.word.trim().lowercase()
        val existing = db.vocabDao().findByNormalized(normalized)
        if (existing != null) return false
        val rowId = db.vocabDao().insertIfAbsent(word.copy(normalizedWord = normalized))
        return rowId != -1L
    }

    suspend fun updateVocabWord(word: VocabWordEntity) = db.vocabDao().update(word)
    suspend fun deleteVocabWord(id: Long) = db.vocabDao().deleteById(id)

    fun observeChatMessages(docId: Long): Flow<List<ChatMessageEntity>> = db.chatDao().observeForDocument(docId)
    suspend fun addChatMessage(docId: Long, role: String, content: String): Long =
        db.chatDao().insert(ChatMessageEntity(documentId = docId, role = role, content = content))
    suspend fun clearChat(docId: Long) = db.chatDao().clearForDocument(docId)
}
