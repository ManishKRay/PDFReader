package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DocFormat(val extension: String, val displayLabel: String) {
    PDF("pdf", "PDF"),
    DOCX("docx", "Word"),
    XLSX("xlsx", "Excel"),
    PPTX("pptx", "Slides"),
    EPUB("epub", "EPUB"),
    TXT("txt", "Text")
}

enum class AnnotationType(val label: String) {
    HIGHLIGHT("Highlight"),
    UNDERLINE("Underline"),
    STRIKETHROUGH("Strike"),
    STICKY_NOTE("Note"),
    FREEHAND("Pen"),
    SHAPE_ARROW("Arrow"),
    SHAPE_BOX("Box"),
    SHAPE_CIRCLE("Circle"),
    SHAPE_CALLOUT("Callout"),
    TEXT_BOX("Text Box"),
    EDIT_TEXT("Edit Text"),
    SIGNATURE("Signature"),
    STAMP("Stamp"),
    IMAGE("Image"),
    REDACTION("Redact"),
    FORM_FIELD("Form")
}

enum class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String
) {
    HINDI("hi", "Hindi", "हिन्दी"),
    MARATHI("mr", "Marathi", "मराठी"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    TELUGU("te", "Telugu", "తెలుగు"),
    BENGALI("bn", "Bengali", "বাংলা"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી"),
    SPANISH("es", "Spanish", "Español"),
    FRENCH("fr", "French", "Français"),
    GERMAN("de", "German", "Deutsch"),
    ARABIC("ar", "Arabic", "العربية"),
    JAPANESE("ja", "Japanese", "日本語"),
    ENGLISH("en", "English", "English");

    companion object {
        fun fromCode(code: String): SupportedLanguage =
            entries.firstOrNull { it.code == code } ?: HINDI
    }
}

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val format: String = DocFormat.PDF.name,
    val folderName: String = "General",
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 1,
    val currentPage: Int = 0,
    val isFavorite: Boolean = false,
    val isPasswordLocked: Boolean = false,
    val isBiometricLocked: Boolean = false,
    val extractedTextCache: String = "",
    val tocJson: String = "[]",
    val driveFileId: String = "",
    val driveModifiedTime: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "annotations",
    indices = [Index(value = ["documentId", "pageIndex"])]
)
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val pageIndex: Int,
    val type: String,
    val colorArgb: Long = 0x88FDE047L,
    val xNorm: Float = 0.1f,
    val yNorm: Float = 0.1f,
    val widthNorm: Float = 0.35f,
    val heightNorm: Float = 0.05f,
    val strokePointsJson: String = "",
    val textContent: String = "",
    val extraPathOrLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["documentId"])]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val pageIndex: Int,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "voice_notes",
    indices = [Index(value = ["documentId", "pageIndex"])]
)
data class VoiceNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val pageIndex: Int,
    val title: String,
    val audioFilePath: String,
    val durationSec: Int = 0,
    val xNorm: Float = 0.85f,
    val yNorm: Float = 0.15f,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vocab_words",
    indices = [Index(value = ["normalizedWord"], unique = true)]
)
data class VocabWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val word: String,
    val normalizedWord: String,
    val partOfSpeech: String = "Term",
    val englishMeaning: String,
    val translatedMeaning: String,
    val languageCode: String = "hi",
    val exampleSentence: String = "",
    val topicTag: String = "General",
    val sourceDocumentId: Long? = null,
    val sourceDocumentTitle: String = "Library",
    val masteryLevel: Int = 0,
    val nextReviewAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["documentId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)
