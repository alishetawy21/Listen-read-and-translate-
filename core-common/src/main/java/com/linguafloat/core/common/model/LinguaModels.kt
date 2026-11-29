package com.linguafloat.core.common.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val code: String, val isRtl: Boolean) {
  EN("en", false),
  AR("ar", true),
}

@Serializable
enum class AppThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

@Serializable
enum class TranslationProviderMode {
  HYBRID_AUTO,
  OFFLINE_LOCAL,
  ONLINE_REST,
  GEMINI_AI,
}

enum class FloatingMenuAction {
  TRANSLATE,
  READ_ALOUD,
  LISTEN_TO_ME,
  CORRECT_PRONUNCIATION,
  EXPLAIN_WORDS,
  HIGHLIGHT_MISTAKES,
  SAVE_VOCABULARY,
  ASK_AI,
}

@Serializable
enum class TextRegister {
  EVERYDAY,
  ACADEMIC,
  MEDICAL,
  IDIOM,
  GRAMMAR,
}

@Serializable
data class TranslationExample(
  val english: String,
  val arabic: String,
)

@Serializable
data class TranslationResult(
  val sourceText: String,
  val sourceLanguage: String,
  val targetLanguage: String,
  val translatedText: String,
  val contextualMeaning: String = "",
  val ipa: String = "",
  val britishAlternative: String = "",
  val grammarExplanation: String = "",
  val register: TextRegister = TextRegister.EVERYDAY,
  val examples: List<TranslationExample> = emptyList(),
  val providerLabel: String = "Local Dictionary",
  val isOffline: Boolean = true,
  val confidenceNote: String = "",
)

data class TtsVoiceInfo(
  val name: String,
  val localeTag: String,
  val isBritishEnglish: Boolean,
  val isArabic: Boolean,
  val isNetworkRequired: Boolean,
  val quality: Int,
  val isFallback: Boolean,
  val disclosureLabel: String,
)

@Serializable
enum class WordMatchStatus {
  EXACT,
  MISSING,
  SUBSTITUTED,
  ADDED,
  REPEATED,
}

@Serializable
enum class MistakeClassification {
  ASR_TRANSCRIPTION_MISMATCH,
  READING_MISTAKE,
  PRONUNCIATION_REVIEW,
  GRAMMAR_NOTE,
}

@Serializable
enum class AssessmentConfidence {
  HIGH,
  MEDIUM,
  LOW_ASR_ONLY,
}

@Serializable
data class WordComparisonItem(
  val expectedWord: String,
  val recognizedWord: String?,
  val status: WordMatchStatus,
  val classification: MistakeClassification,
  val confidence: AssessmentConfidence,
  val ipa: String = "",
  val arabicExplanation: String = "",
  val readingOrder: Int = 0,
)

@Serializable
data class SpeechComparisonResult(
  val referenceText: String,
  val recognizedText: String,
  val accuracyPercent: Int,
  val wordsPerMinute: Int,
  val pauseCount: Int,
  val items: List<WordComparisonItem>,
  val missingCount: Int,
  val substitutedCount: Int,
  val addedCount: Int,
  val repeatedCount: Int,
  val honestyDisclosure: String,
)

@Serializable
enum class PdfAnnotationCategory {
  ERROR_RED,
  REVIEW_ORANGE,
  CORRECTED_GREEN,
  VOCAB_BLUE,
}

@Serializable
data class WordCoordinate(
  val id: String,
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

@Serializable
data class PdfAnnotation(
  val id: Long = 0,
  val documentId: Long,
  val pageNumber: Int,
  val wordText: String,
  val normLeft: Float,
  val normTop: Float,
  val normRight: Float,
  val normBottom: Float,
  val readingOrder: Int,
  val category: PdfAnnotationCategory,
  val recognizedWord: String? = null,
  val ipa: String = "",
  val arabicExplanation: String = "",
  val note: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)

data class PdfDocumentSummary(
  val id: Long = 0,
  val uriString: String,
  val title: String,
  val pageCount: Int,
  val lastPage: Int = 0,
  val isScannedOcr: Boolean = false,
  val lastOpenedAt: Long = System.currentTimeMillis(),
)

data class PdfBookmark(
  val id: Long = 0,
  val documentId: Long,
  val pageNumber: Int,
  val label: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class VocabularyCard(
  val id: Long = 0,
  val word: String,
  val arabicMeaning: String,
  val ipa: String = "",
  val ukAlternative: String = "",
  val exampleSentence: String = "",
  val register: TextRegister = TextRegister.EVERYDAY,
  val easeFactor: Float = 2.5f,
  val intervalDays: Int = 0,
  val repetitions: Int = 0,
  val nextReviewAt: Long = System.currentTimeMillis(),
  val correctCount: Int = 0,
  val reviewCount: Int = 0,
  val sourceDocId: Long? = null,
)

data class DailyActivityPoint(
  val dayLabel: String,
  val minutesStudied: Int,
  val wordsReviewed: Int,
)

data class LearningDashboardStats(
  val totalReadingMinutes: Int = 0,
  val wordsLearned: Int = 0,
  val dueVocabularyCount: Int = 0,
  val repeatedMistakesCount: Int = 0,
  val reviewedMistakesCount: Int = 0,
  val averageAccuracyPercent: Int = 0,
  val totalSessions: Int = 0,
  val weeklyActivity: List<DailyActivityPoint> = emptyList(),
)

data class UserPreferences(
  val uiLanguage: AppLanguage = AppLanguage.EN,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val translationProviderMode: TranslationProviderMode = TranslationProviderMode.HYBRID_AUTO,
  val ttsSpeechRate: Float = 0.95f,
  val ttsPitch: Float = 1.0f,
  val preferredEnglishVoiceName: String = "",
  val preferredArabicVoiceName: String = "",
  val floatingBubbleX: Int = 24,
  val floatingBubbleY: Int = 260,
  val floatingBubbleOpacity: Float = 0.92f,
  val isFloatingEnabled: Boolean = false,
  val preferOfflineSpeechRecognition: Boolean = true,
  val enableOnlineAiEnhancement: Boolean = true,
)

sealed interface UiState<out T> {
  data object Idle : UiState<Nothing>
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
