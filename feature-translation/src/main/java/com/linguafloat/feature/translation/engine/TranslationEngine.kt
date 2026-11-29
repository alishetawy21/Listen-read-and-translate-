package com.linguafloat.feature.translation.engine

import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.provider.AiAssistantProvider
import com.linguafloat.core.common.provider.TranslationProvider
import com.linguafloat.core.database.repository.LearningDataRepository
import kotlinx.coroutines.flow.Flow

class TranslationEngine(
  private val localProvider: TranslationProvider,
  private val onlineRestProvider: TranslationProvider,
  private val aiProvider: AiAssistantProvider,
  private val aiTranslationProvider: TranslationProvider,
  private val learningRepository: LearningDataRepository,
) {

  private val extraProviders = mutableListOf<TranslationProvider>()

  fun registerProvider(provider: TranslationProvider) {
    extraProviders.add(provider)
  }

  suspend fun translate(
    text: String,
    mode: TranslationProviderMode,
    sourceLang: String? = null,
    targetLang: String? = null,
    saveToHistory: Boolean = true,
  ): Result<TranslationResult> {
    val clean = text.trim()
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Please enter text to translate."))

    val detectedSrc = sourceLang ?: LanguageDetector.detectLanguageCode(clean)
    val resolvedTarget = targetLang ?: LanguageDetector.oppositeLanguageCode(detectedSrc)
    val wordCount = LanguageDetector.tokenizeWords(clean).size

    val result = when (mode) {
      TranslationProviderMode.OFFLINE_LOCAL -> {
        localProvider.translate(clean, detectedSrc, resolvedTarget)
      }
      TranslationProviderMode.ONLINE_REST -> {
        onlineRestProvider.translate(clean, detectedSrc, resolvedTarget)
          .recoverCatching { localProvider.translate(clean, detectedSrc, resolvedTarget).getOrThrow() }
      }
      TranslationProviderMode.GEMINI_AI -> {
        aiTranslationProvider.translate(clean, detectedSrc, resolvedTarget)
      }
      TranslationProviderMode.HYBRID_AUTO -> {
        // Free-first: single words or exact dictionary hits resolve offline instantly;
        // longer sentences try Gemini AI or free REST and fall back cleanly to local dictionary.
        val localResult = localProvider.translate(clean, detectedSrc, resolvedTarget)
        if (wordCount <= 2 && localResult.isSuccess) {
          localResult
        } else {
          val onlineRes = aiTranslationProvider.translate(clean, detectedSrc, resolvedTarget)
          if (onlineRes.isSuccess) {
            onlineRes
          } else {
            val restRes = onlineRestProvider.translate(clean, detectedSrc, resolvedTarget)
            if (restRes.isSuccess) restRes else localResult
          }
        }
      }
    }

    if (saveToHistory) {
      result.getOrNull()?.let { learningRepository.saveTranslationHistory(it) }
    }
    return result
  }

  suspend fun explainWordInContext(
    word: String,
    contextSentence: String?,
    mode: TranslationProviderMode,
    uiLanguage: AppLanguage,
  ): Result<TranslationResult> {
    if (mode == TranslationProviderMode.OFFLINE_LOCAL) {
      return localProvider.translate(word, null, null)
    }
    val aiRes = aiProvider.explainWord(word, contextSentence, uiLanguage)
    return if (aiRes.isSuccess) aiRes else localProvider.translate(word, null, null)
  }

  fun askAiStream(
    prompt: String,
    contextText: String?,
    uiLanguage: AppLanguage,
  ): Flow<String> = aiProvider.askAiStream(prompt, contextText, uiLanguage)
}
