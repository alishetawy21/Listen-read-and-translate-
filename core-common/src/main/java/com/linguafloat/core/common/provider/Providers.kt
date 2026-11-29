package com.linguafloat.core.common.provider

import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.TranslationResult
import kotlinx.coroutines.flow.Flow

interface TranslationProvider {
  val id: String
  val displayName: String
  val isOfflineCapable: Boolean

  suspend fun translate(
    text: String,
    sourceLang: String? = null,
    targetLang: String? = null,
  ): Result<TranslationResult>
}

interface AiAssistantProvider {
  fun askAiStream(
    prompt: String,
    contextText: String? = null,
    uiLanguage: AppLanguage = AppLanguage.EN,
  ): Flow<String>

  suspend fun explainWord(
    word: String,
    contextSentence: String? = null,
    uiLanguage: AppLanguage = AppLanguage.EN,
  ): Result<TranslationResult>

  suspend fun assessPronunciationNotes(
    expectedText: String,
    recognizedText: String,
    uiLanguage: AppLanguage = AppLanguage.EN,
  ): Result<String>

  suspend fun ocrImageToText(
    jpegBytes: ByteArray,
    hint: String = "Extract all English and Arabic text accurately preserving reading order.",
  ): Result<String>
}
