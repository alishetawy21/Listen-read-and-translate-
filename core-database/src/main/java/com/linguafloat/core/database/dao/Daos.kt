package com.linguafloat.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linguafloat.core.database.entity.DictionaryEntryEntity
import com.linguafloat.core.database.entity.PdfAnnotationEntity
import com.linguafloat.core.database.entity.PdfBookmarkEntity
import com.linguafloat.core.database.entity.PdfDocumentEntity
import com.linguafloat.core.database.entity.PdfWordCoordinateEntity
import com.linguafloat.core.database.entity.PronunciationAttemptEntity
import com.linguafloat.core.database.entity.ReadingSessionEntity
import com.linguafloat.core.database.entity.TranslationHistoryEntity
import com.linguafloat.core.database.entity.VocabularyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyDao {
  @Query("SELECT * FROM vocabulary_cards ORDER BY nextReviewAt ASC")
  fun observeAll(): Flow<List<VocabularyEntity>>

  @Query("SELECT * FROM vocabulary_cards WHERE nextReviewAt <= :now ORDER BY nextReviewAt ASC")
  fun observeDue(now: Long): Flow<List<VocabularyEntity>>

  @Query("SELECT * FROM vocabulary_cards")
  suspend fun getAllSnapshot(): List<VocabularyEntity>

  @Query("SELECT COUNT(*) FROM vocabulary_cards")
  fun observeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: VocabularyEntity): Long

  @Update
  suspend fun update(entity: VocabularyEntity)

  @Query("DELETE FROM vocabulary_cards WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM vocabulary_cards")
  suspend fun deleteAll()
}

@Dao
interface TranslationDao {
  @Query("SELECT * FROM translation_history ORDER BY createdAt DESC LIMIT 50")
  fun observeRecent(): Flow<List<TranslationHistoryEntity>>

  @Query("SELECT * FROM translation_history ORDER BY createdAt DESC")
  suspend fun getAllSnapshot(): List<TranslationHistoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: TranslationHistoryEntity): Long

  @Query("DELETE FROM translation_history")
  suspend fun deleteAll()
}

@Dao
interface PdfDao {
  @Query("SELECT * FROM pdf_documents ORDER BY lastOpenedAt DESC")
  fun observeDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE uriString = :uriString LIMIT 1")
  suspend fun getByUri(uriString: String): PdfDocumentEntity?

  @Query("SELECT * FROM pdf_documents WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): PdfDocumentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDocument(entity: PdfDocumentEntity): Long

  @Query("UPDATE pdf_documents SET lastPage = :page, lastOpenedAt = :openedAt, isScannedOcr = :isOcr WHERE id = :docId")
  suspend fun updateProgress(docId: Long, page: Int, openedAt: Long, isOcr: Boolean)

  @Query("SELECT * FROM pdf_bookmarks WHERE documentId = :docId ORDER BY pageNumber ASC")
  fun observeBookmarks(docId: Long): Flow<List<PdfBookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(entity: PdfBookmarkEntity): Long

  @Query("DELETE FROM pdf_bookmarks WHERE id = :id")
  suspend fun deleteBookmark(id: Long)

  @Query("SELECT * FROM pdf_word_coordinates WHERE documentId = :docId AND pageNumber = :pageNumber ORDER BY readingOrder ASC")
  suspend fun getCoordinatesForPage(docId: Long, pageNumber: Int): List<PdfWordCoordinateEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCoordinates(items: List<PdfWordCoordinateEntity>)

  @Query("DELETE FROM pdf_word_coordinates WHERE documentId = :docId AND pageNumber = :pageNumber")
  suspend fun clearCoordinatesForPage(docId: Long, pageNumber: Int)

  @Query("SELECT * FROM pdf_annotations WHERE documentId = :docId ORDER BY pageNumber ASC, readingOrder ASC")
  fun observeAnnotationsForDocument(docId: Long): Flow<List<PdfAnnotationEntity>>

  @Query("SELECT * FROM pdf_annotations WHERE documentId = :docId AND pageNumber = :pageNumber ORDER BY readingOrder ASC")
  fun observeAnnotationsForPage(docId: Long, pageNumber: Int): Flow<List<PdfAnnotationEntity>>

  @Query("SELECT * FROM pdf_annotations WHERE documentId = :docId ORDER BY pageNumber ASC, readingOrder ASC")
  suspend fun getAnnotationsSnapshot(docId: Long): List<PdfAnnotationEntity>

  @Query("SELECT COUNT(*) FROM pdf_annotations WHERE category = 'ERROR_RED' OR category = 'REVIEW_ORANGE'")
  fun observeActiveMistakeAnnotationsCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM pdf_annotations WHERE category = 'CORRECTED_GREEN'")
  fun observeCorrectedAnnotationsCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAnnotation(entity: PdfAnnotationEntity): Long

  @Query("DELETE FROM pdf_annotations WHERE id = :id")
  suspend fun deleteAnnotation(id: Long)

  @Query("DELETE FROM pdf_annotations")
  suspend fun deleteAllAnnotations()

  @Query("DELETE FROM pdf_bookmarks")
  suspend fun deleteAllBookmarks()
}

@Dao
interface LearningActivityDao {
  @Query("SELECT * FROM reading_sessions ORDER BY timestamp DESC")
  fun observeReadingSessions(): Flow<List<ReadingSessionEntity>>

  @Query("SELECT * FROM reading_sessions ORDER BY timestamp DESC")
  suspend fun getReadingSessionsSnapshot(): List<ReadingSessionEntity>

  @Insert
  suspend fun insertReadingSession(entity: ReadingSessionEntity): Long

  @Query("SELECT * FROM pronunciation_attempts ORDER BY timestamp DESC LIMIT 50")
  fun observePronunciationAttempts(): Flow<List<PronunciationAttemptEntity>>

  @Query("SELECT * FROM pronunciation_attempts ORDER BY timestamp DESC")
  suspend fun getPronunciationAttemptsSnapshot(): List<PronunciationAttemptEntity>

  @Insert
  suspend fun insertPronunciationAttempt(entity: PronunciationAttemptEntity): Long

  @Query("DELETE FROM reading_sessions")
  suspend fun deleteAllSessions()

  @Query("DELETE FROM pronunciation_attempts")
  suspend fun deleteAllAttempts()
}

@Dao
interface DictionaryDao {
  @Query("SELECT COUNT(*) FROM local_dictionary")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<DictionaryEntryEntity>)

  @Query("SELECT * FROM local_dictionary WHERE englishLower = :queryLower LIMIT 1")
  suspend fun findExactEnglish(queryLower: String): DictionaryEntryEntity?

  @Query("SELECT * FROM local_dictionary WHERE arabicText LIKE '%' || :query || '%' LIMIT 5")
  suspend fun searchArabic(query: String): List<DictionaryEntryEntity>

  @Query("SELECT * FROM local_dictionary WHERE englishLower LIKE :prefix || '%' LIMIT 8")
  suspend fun searchEnglishPrefix(prefix: String): List<DictionaryEntryEntity>

  @Query("SELECT * FROM local_dictionary")
  suspend fun getAll(): List<DictionaryEntryEntity>
}
