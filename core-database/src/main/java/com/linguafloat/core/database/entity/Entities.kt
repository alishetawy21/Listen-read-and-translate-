package com.linguafloat.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "vocabulary_cards",
  indices = [Index(value = ["word"], unique = true)],
)
data class VocabularyEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val word: String,
  val arabicMeaning: String,
  val ipa: String = "",
  val ukAlternative: String = "",
  val exampleSentence: String = "",
  val register: String = "EVERYDAY",
  val easeFactor: Float = 2.5f,
  val intervalDays: Int = 0,
  val repetitions: Int = 0,
  val nextReviewAt: Long = System.currentTimeMillis(),
  val correctCount: Int = 0,
  val reviewCount: Int = 0,
  val sourceDocId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "translation_history")
data class TranslationHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sourceText: String,
  val sourceLanguage: String,
  val targetLanguage: String,
  val translatedText: String,
  val ipa: String = "",
  val ukAlternative: String = "",
  val grammarExplanation: String = "",
  val register: String = "EVERYDAY",
  val providerLabel: String = "Local Dictionary",
  val isOffline: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "pdf_documents",
  indices = [Index(value = ["uriString"], unique = true)],
)
data class PdfDocumentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val uriString: String,
  val title: String,
  val pageCount: Int,
  val lastPage: Int = 0,
  val isScannedOcr: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val lastOpenedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "pdf_bookmarks",
  indices = [Index(value = ["documentId", "pageNumber"])],
)
data class PdfBookmarkEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val documentId: Long,
  val pageNumber: Int,
  val label: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "pdf_word_coordinates",
  indices = [Index(value = ["documentId", "pageNumber"])],
)
data class PdfWordCoordinateEntity(
  @PrimaryKey val id: String,
  val documentId: Long,
  val pageNumber: Int,
  val wordText: String,
  val normLeft: Float,
  val normTop: Float,
  val normRight: Float,
  val normBottom: Float,
  val readingOrder: Int,
  val charStart: Int,
  val charEnd: Int,
  val isOcr: Boolean = false,
  val confidence: Float = 1.0f,
)

@Entity(
  tableName = "pdf_annotations",
  indices = [Index(value = ["documentId", "pageNumber"])],
)
data class PdfAnnotationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val documentId: Long,
  val pageNumber: Int,
  val wordText: String,
  val normLeft: Float,
  val normTop: Float,
  val normRight: Float,
  val normBottom: Float,
  val readingOrder: Int,
  val category: String,
  val recognizedWord: String? = null,
  val ipa: String = "",
  val arabicExplanation: String = "",
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reading_sessions")
data class ReadingSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val documentId: Long? = null,
  val durationSeconds: Int,
  val wordsRead: Int,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pronunciation_attempts")
data class PronunciationAttemptEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val documentId: Long? = null,
  val pageNumber: Int? = null,
  val referenceText: String,
  val recognizedText: String,
  val accuracyPercent: Int,
  val wordsPerMinute: Int,
  val missingCount: Int,
  val substitutedCount: Int,
  val repeatedCount: Int,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "local_dictionary",
  indices = [Index(value = ["englishLower"]), Index(value = ["arabicText"])],
)
data class DictionaryEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val englishWord: String,
  val englishLower: String,
  val arabicText: String,
  val ipa: String,
  val ukAlternative: String = "",
  val register: String = "EVERYDAY",
  val grammarExplanation: String = "",
  val exampleEnglish: String = "",
  val exampleArabic: String = "",
)
