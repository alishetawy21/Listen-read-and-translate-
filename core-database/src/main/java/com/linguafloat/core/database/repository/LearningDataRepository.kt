package com.linguafloat.core.database.repository

import com.linguafloat.core.common.model.DailyActivityPoint
import com.linguafloat.core.common.model.LearningDashboardStats
import com.linguafloat.core.common.model.PdfAnnotation
import com.linguafloat.core.common.model.PdfAnnotationCategory
import com.linguafloat.core.common.model.PdfBookmark
import com.linguafloat.core.common.model.PdfDocumentSummary
import com.linguafloat.core.common.model.SpeechComparisonResult
import com.linguafloat.core.common.model.TextRegister
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.model.VocabularyCard
import com.linguafloat.core.common.model.WordCoordinate
import com.linguafloat.core.database.db.LinguaFloatDatabase
import com.linguafloat.core.database.entity.PdfAnnotationEntity
import com.linguafloat.core.database.entity.PdfBookmarkEntity
import com.linguafloat.core.database.entity.PdfDocumentEntity
import com.linguafloat.core.database.entity.PdfWordCoordinateEntity
import com.linguafloat.core.database.entity.PronunciationAttemptEntity
import com.linguafloat.core.database.entity.ReadingSessionEntity
import com.linguafloat.core.database.entity.TranslationHistoryEntity
import com.linguafloat.core.database.entity.VocabularyEntity
import com.linguafloat.core.database.seed.DictionarySeeder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class LearningDataRepository(private val db: LinguaFloatDatabase) {

  private val json = Json { prettyPrint = true }

  suspend fun ensureDictionarySeeded() {
    DictionarySeeder.ensureSeeded(db.dictionaryDao())
  }

  // --- Vocabulary & SM-2 Spaced Repetition ---
  fun observeAllVocabulary(): Flow<List<VocabularyCard>> =
    db.vocabularyDao().observeAll().map { list -> list.map { it.toModel() } }

  fun observeDueVocabulary(): Flow<List<VocabularyCard>> =
    db.vocabularyDao().observeDue(System.currentTimeMillis()).map { list -> list.map { it.toModel() } }

  suspend fun saveVocabulary(
    word: String,
    arabicMeaning: String,
    ipa: String = "",
    ukAlternative: String = "",
    exampleSentence: String = "",
    register: TextRegister = TextRegister.EVERYDAY,
    sourceDocId: Long? = null,
  ): Long {
    return db.vocabularyDao().upsert(
      VocabularyEntity(
        word = word.trim(),
        arabicMeaning = arabicMeaning.trim(),
        ipa = ipa,
        ukAlternative = ukAlternative,
        exampleSentence = exampleSentence,
        register = register.name,
        sourceDocId = sourceDocId,
      )
    )
  }

  /**
   * Quality: 0 (Again), 3 (Hard), 4 (Good), 5 (Easy)
   */
  suspend fun recordVocabularyReview(card: VocabularyCard, quality: Int) {
    val q = quality.coerceIn(0, 5)
    var reps = card.repetitions
    var interval = card.intervalDays
    var ef = card.easeFactor

    if (q < 3) {
      reps = 0
      interval = 1
    } else {
      when (reps) {
        0 -> interval = 1
        1 -> interval = 6
        else -> interval = (interval * ef).toInt().coerceAtLeast(1)
      }
      reps += 1
    }
    ef = (ef + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f))).coerceAtLeast(1.3f)
    val millisPerDay = 86_400_000L
    val nextReview = if (q == 0) {
      System.currentTimeMillis() + 60_000L // 1 minute retry for "Again"
    } else {
      System.currentTimeMillis() + interval * millisPerDay
    }

    db.vocabularyDao().update(
      VocabularyEntity(
        id = card.id,
        word = card.word,
        arabicMeaning = card.arabicMeaning,
        ipa = card.ipa,
        ukAlternative = card.ukAlternative,
        exampleSentence = card.exampleSentence,
        register = card.register.name,
        easeFactor = ef,
        intervalDays = interval,
        repetitions = reps,
        nextReviewAt = nextReview,
        correctCount = card.correctCount + if (q >= 3) 1 else 0,
        reviewCount = card.reviewCount + 1,
        sourceDocId = card.sourceDocId,
      )
    )
  }

  suspend fun deleteVocabulary(id: Long) = db.vocabularyDao().deleteById(id)

  // --- Translations ---
  fun observeRecentTranslations(): Flow<List<TranslationHistoryEntity>> =
    db.translationDao().observeRecent()

  suspend fun saveTranslationHistory(result: TranslationResult) {
    db.translationDao().insert(
      TranslationHistoryEntity(
        sourceText = result.sourceText,
        sourceLanguage = result.sourceLanguage,
        targetLanguage = result.targetLanguage,
        translatedText = result.translatedText,
        ipa = result.ipa,
        ukAlternative = result.britishAlternative,
        grammarExplanation = result.grammarExplanation,
        register = result.register.name,
        providerLabel = result.providerLabel,
        isOffline = result.isOffline,
      )
    )
  }

  // --- PDF Documents, Coordinates, Annotations, Bookmarks ---
  fun observePdfDocuments(): Flow<List<PdfDocumentSummary>> =
    db.pdfDao().observeDocuments().map { docs ->
      docs.map {
        PdfDocumentSummary(
          id = it.id,
          uriString = it.uriString,
          title = it.title,
          pageCount = it.pageCount,
          lastPage = it.lastPage,
          isScannedOcr = it.isScannedOcr,
          lastOpenedAt = it.lastOpenedAt,
        )
      }
    }

  suspend fun upsertPdfDocument(
    uriString: String,
    title: String,
    pageCount: Int,
    isScannedOcr: Boolean = false,
  ): PdfDocumentSummary {
    val existing = db.pdfDao().getByUri(uriString)
    val id = if (existing != null) {
      db.pdfDao().updateProgress(existing.id, existing.lastPage, System.currentTimeMillis(), isScannedOcr || existing.isScannedOcr)
      existing.id
    } else {
      db.pdfDao().upsertDocument(
        PdfDocumentEntity(
          uriString = uriString,
          title = title,
          pageCount = pageCount,
          isScannedOcr = isScannedOcr,
        )
      )
    }
    return db.pdfDao().getById(id)!!.let {
      PdfDocumentSummary(
        id = it.id,
        uriString = it.uriString,
        title = it.title,
        pageCount = it.pageCount,
        lastPage = it.lastPage,
        isScannedOcr = it.isScannedOcr,
        lastOpenedAt = it.lastOpenedAt,
      )
    }
  }

  suspend fun updatePdfProgress(docId: Long, page: Int, isOcr: Boolean) {
    db.pdfDao().updateProgress(docId, page, System.currentTimeMillis(), isOcr)
  }

  fun observeBookmarks(docId: Long): Flow<List<PdfBookmark>> =
    db.pdfDao().observeBookmarks(docId).map { list ->
      list.map { PdfBookmark(it.id, it.documentId, it.pageNumber, it.label, it.createdAt) }
    }

  suspend fun addBookmark(docId: Long, pageNumber: Int, label: String) {
    db.pdfDao().insertBookmark(
      PdfBookmarkEntity(documentId = docId, pageNumber = pageNumber, label = label)
    )
  }

  suspend fun deleteBookmark(id: Long) = db.pdfDao().deleteBookmark(id)

  suspend fun getCachedCoordinates(docId: Long, pageNumber: Int): List<WordCoordinate> =
    db.pdfDao().getCoordinatesForPage(docId, pageNumber).map {
      WordCoordinate(
        id = it.id,
        documentId = it.documentId,
        pageNumber = it.pageNumber,
        wordText = it.wordText,
        normLeft = it.normLeft,
        normTop = it.normTop,
        normRight = it.normRight,
        normBottom = it.normBottom,
        readingOrder = it.readingOrder,
        charStart = it.charStart,
        charEnd = it.charEnd,
        isOcr = it.isOcr,
        confidence = it.confidence,
      )
    }

  suspend fun savePageCoordinates(docId: Long, pageNumber: Int, coords: List<WordCoordinate>) {
    db.pdfDao().clearCoordinatesForPage(docId, pageNumber)
    db.pdfDao().insertCoordinates(
      coords.map {
        PdfWordCoordinateEntity(
          id = it.id,
          documentId = it.documentId,
          pageNumber = it.pageNumber,
          wordText = it.wordText,
          normLeft = it.normLeft,
          normTop = it.normTop,
          normRight = it.normRight,
          normBottom = it.normBottom,
          readingOrder = it.readingOrder,
          charStart = it.charStart,
          charEnd = it.charEnd,
          isOcr = it.isOcr,
          confidence = it.confidence,
        )
      }
    )
  }

  fun observeAnnotationsForPage(docId: Long, pageNumber: Int): Flow<List<PdfAnnotation>> =
    db.pdfDao().observeAnnotationsForPage(docId, pageNumber).map { list -> list.map { it.toModel() } }

  fun observeAnnotationsForDocument(docId: Long): Flow<List<PdfAnnotation>> =
    db.pdfDao().observeAnnotationsForDocument(docId).map { list -> list.map { it.toModel() } }

  suspend fun getAnnotationsSnapshot(docId: Long): List<PdfAnnotation> =
    db.pdfDao().getAnnotationsSnapshot(docId).map { it.toModel() }

  suspend fun upsertPdfAnnotation(annotation: PdfAnnotation): Long {
    return db.pdfDao().upsertAnnotation(
      PdfAnnotationEntity(
        id = annotation.id,
        documentId = annotation.documentId,
        pageNumber = annotation.pageNumber,
        wordText = annotation.wordText,
        normLeft = annotation.normLeft,
        normTop = annotation.normTop,
        normRight = annotation.normRight,
        normBottom = annotation.normBottom,
        readingOrder = annotation.readingOrder,
        category = annotation.category.name,
        recognizedWord = annotation.recognizedWord,
        ipa = annotation.ipa,
        arabicExplanation = annotation.arabicExplanation,
        note = annotation.note,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deletePdfAnnotation(id: Long) = db.pdfDao().deleteAnnotation(id)

  // --- Sessions & Pronunciation Attempts ---
  suspend fun logReadingSession(documentId: Long?, durationSeconds: Int, wordsRead: Int) {
    if (durationSeconds <= 0 && wordsRead <= 0) return
    db.learningActivityDao().insertReadingSession(
      ReadingSessionEntity(
        documentId = documentId,
        durationSeconds = durationSeconds,
        wordsRead = wordsRead,
      )
    )
  }

  suspend fun logPronunciationAttempt(
    result: SpeechComparisonResult,
    documentId: Long? = null,
    pageNumber: Int? = null,
  ) {
    db.learningActivityDao().insertPronunciationAttempt(
      PronunciationAttemptEntity(
        documentId = documentId,
        pageNumber = pageNumber,
        referenceText = result.referenceText,
        recognizedText = result.recognizedText,
        accuracyPercent = result.accuracyPercent,
        wordsPerMinute = result.wordsPerMinute,
        missingCount = result.missingCount,
        substitutedCount = result.substitutedCount,
        repeatedCount = result.repeatedCount,
      )
    )
  }

  fun observePronunciationAttempts(): Flow<List<PronunciationAttemptEntity>> =
    db.learningActivityDao().observePronunciationAttempts()

  // --- Dashboard Stats ---
  fun observeDashboardStats(): Flow<LearningDashboardStats> {
    return combine(
      db.vocabularyDao().observeAll(),
      db.learningActivityDao().observeReadingSessions(),
      db.learningActivityDao().observePronunciationAttempts(),
      db.pdfDao().observeActiveMistakeAnnotationsCount(),
      db.pdfDao().observeCorrectedAnnotationsCount(),
    ) { vocab, sessions, attempts, activeMistakes, corrected ->
      val totalMinutes = (sessions.sumOf { it.durationSeconds } / 60).coerceAtLeast(
        if (sessions.isNotEmpty()) 1 else 0
      )
      val avgAccuracy = if (attempts.isEmpty()) 0 else attempts.map { it.accuracyPercent }.average().toInt()
      val dueCount = vocab.count { it.nextReviewAt <= System.currentTimeMillis() }

      val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
      val cal = Calendar.getInstance()
      val weekly = (6 downTo 0).map { daysAgo ->
        val dayCal = (cal.clone() as Calendar).apply {
          add(Calendar.DAY_OF_YEAR, -daysAgo)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val start = dayCal.timeInMillis
        val end = start + 86_400_000L
        val mins = (sessions.filter { it.timestamp in start until end }.sumOf { it.durationSeconds } / 60) +
          attempts.count { it.timestamp in start until end }
        val reviewed = vocab.count { it.createdAt in start until end }
        DailyActivityPoint(
          dayLabel = dayFormat.format(Date(start)),
          minutesStudied = mins,
          wordsReviewed = reviewed,
        )
      }

      LearningDashboardStats(
        totalReadingMinutes = totalMinutes,
        wordsLearned = vocab.size,
        dueVocabularyCount = dueCount,
        repeatedMistakesCount = activeMistakes + attempts.sumOf { it.missingCount + it.substitutedCount },
        reviewedMistakesCount = corrected,
        averageAccuracyPercent = avgAccuracy,
        totalSessions = sessions.size + attempts.size,
        weeklyActivity = weekly,
      )
    }
  }

  @Serializable
  data class ExportPayload(
    val exportedAt: Long,
    val vocabulary: List<VocabularyCard>,
    val translationsCount: Int,
    val attemptsCount: Int,
    val readingSessionsCount: Int,
  )

  suspend fun exportPersonalDataJson(): String {
    val vocab = db.vocabularyDao().getAllSnapshot().map { it.toModel() }
    val translations = db.translationDao().getAllSnapshot()
    val attempts = db.learningActivityDao().getPronunciationAttemptsSnapshot()
    val sessions = db.learningActivityDao().getReadingSessionsSnapshot()
    return json.encodeToString(
      ExportPayload(
        exportedAt = System.currentTimeMillis(),
        vocabulary = vocab,
        translationsCount = translations.size,
        attemptsCount = attempts.size,
        readingSessionsCount = sessions.size,
      )
    )
  }

  suspend fun clearAllPersonalData() {
    db.vocabularyDao().deleteAll()
    db.translationDao().deleteAll()
    db.pdfDao().deleteAllAnnotations()
    db.pdfDao().deleteAllBookmarks()
    db.learningActivityDao().deleteAllSessions()
    db.learningActivityDao().deleteAllAttempts()
  }

  private fun VocabularyEntity.toModel() = VocabularyCard(
    id = id,
    word = word,
    arabicMeaning = arabicMeaning,
    ipa = ipa,
    ukAlternative = ukAlternative,
    exampleSentence = exampleSentence,
    register = runCatching { TextRegister.valueOf(register) }.getOrDefault(TextRegister.EVERYDAY),
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    repetitions = repetitions,
    nextReviewAt = nextReviewAt,
    correctCount = correctCount,
    reviewCount = reviewCount,
    sourceDocId = sourceDocId,
  )

  private fun PdfAnnotationEntity.toModel() = PdfAnnotation(
    id = id,
    documentId = documentId,
    pageNumber = pageNumber,
    wordText = wordText,
    normLeft = normLeft,
    normTop = normTop,
    normRight = normRight,
    normBottom = normBottom,
    readingOrder = readingOrder,
    category = runCatching { PdfAnnotationCategory.valueOf(category) }
      .getOrDefault(PdfAnnotationCategory.REVIEW_ORANGE),
    recognizedWord = recognizedWord,
    ipa = ipa,
    arabicExplanation = arabicExplanation,
    note = note,
    updatedAt = updatedAt,
  )
}
