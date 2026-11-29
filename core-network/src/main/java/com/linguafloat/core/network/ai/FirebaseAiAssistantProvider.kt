package com.linguafloat.core.network.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.TextRegister
import com.linguafloat.core.common.model.TranslationExample
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.provider.AiAssistantProvider
import com.linguafloat.core.common.provider.TranslationProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class FirebaseAiAssistantProvider : AiAssistantProvider, TranslationProvider {

  override val id: String = "gemini_ai_logic"
  override val displayName: String = "Gemini AI (Firebase AI Logic)"
  override val isOfflineCapable: Boolean = false

  private val generalModel by lazy {
    Firebase.ai.generativeModel(modelName = MODEL_FLASH)
  }

  private val structuredTranslationSchema = Schema.obj(
    properties = mapOf(
      "translatedText" to Schema.string("Primary accurate translation in target language"),
      "contextualMeaning" to Schema.string("Nuanced contextual explanation in Arabic for Arabic learners"),
      "ipa" to Schema.string("British RP IPA transcription e.g. /ˈkʌl.ə/"),
      "britishAlternative" to Schema.string("British English wording/spelling alternative if applicable, else empty"),
      "grammarExplanation" to Schema.string("Concise grammar & usage explanation in Arabic"),
      "register" to Schema.enumeration(listOf("EVERYDAY", "ACADEMIC", "MEDICAL", "IDIOM", "GRAMMAR")),
      "exampleEnglish" to Schema.string("Natural British English example sentence"),
      "exampleArabic" to Schema.string("Natural Arabic translation of the example sentence"),
    ),
    optionalProperties = listOf("britishAlternative", "exampleEnglish", "exampleArabic"),
  )

  private val structuredModel by lazy {
    Firebase.ai.generativeModel(
      modelName = MODEL_FLASH,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = structuredTranslationSchema
      },
    )
  }

  override suspend fun translate(
    text: String,
    sourceLang: String?,
    targetLang: String?,
  ): Result<TranslationResult> {
    return explainWord(
      word = text,
      contextSentence = null,
      uiLanguage = if (targetLang == "en") AppLanguage.EN else AppLanguage.AR,
    )
  }

  override suspend fun explainWord(
    word: String,
    contextSentence: String?,
    uiLanguage: AppLanguage,
  ): Result<TranslationResult> {
    val clean = word.trim()
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Empty text"))
    val src = LanguageDetector.detectLanguageCode(clean)
    val dst = LanguageDetector.oppositeLanguageCode(src)

    val prompt = buildString {
      append("You are an expert British English (en-GB, RP) and Modern Standard Arabic tutor.\n")
      append("Analyze the input text ($src -> $dst):\n")
      append("Input: \"$clean\"\n")
      if (!contextSentence.isNullOrBlank()) {
        append("Context sentence: \"$contextSentence\"\n")
      }
      append("Return structured JSON with accurate translation, British RP IPA, any UK vs US spelling/lexical note, Arabic grammar/context explanation, register classification, and one British English example with its Arabic translation.")
    }

    return try {
      val response = withTimeout(TIMEOUT_MS) {
        structuredModel.generateContent(prompt)
      }
      val rawJson = response.text ?: throw IllegalStateException("Gemini returned an empty response.")
      val json = JSONObject(rawJson)
      val regStr = json.optString("register", "EVERYDAY")
      val register = runCatching { TextRegister.valueOf(regStr) }.getOrDefault(TextRegister.EVERYDAY)
      val exEn = json.optString("exampleEnglish", "")
      val exAr = json.optString("exampleArabic", "")
      val examples = if (exEn.isNotBlank()) listOf(TranslationExample(exEn, exAr)) else emptyList()

      Result.success(
        TranslationResult(
          sourceText = clean,
          sourceLanguage = src,
          targetLanguage = dst,
          translatedText = json.getString("translatedText"),
          contextualMeaning = json.optString("contextualMeaning", ""),
          ipa = json.optString("ipa", ""),
          britishAlternative = json.optString("britishAlternative", ""),
          grammarExplanation = json.optString("grammarExplanation", ""),
          register = register,
          examples = examples,
          providerLabel = displayName,
          isOffline = false,
          confidenceNote = "Generated by Gemini 3.8 Flash via Firebase AI Logic",
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Gemini translation timed out", e)
      Result.failure(Exception("AI translation timed out after 60s. Local dictionary remains available.", e))
    } catch (e: Exception) {
      Log.e(TAG, "Gemini translation failed", e)
      Result.failure(Exception(e.localizedMessage ?: "AI translation failed.", e))
    }
  }

  override fun askAiStream(
    prompt: String,
    contextText: String?,
    uiLanguage: AppLanguage,
  ): Flow<String> = flow {
    val fullPrompt = buildString {
      append("You are LinguaFloat AI, a concise bilingual British English & Arabic tutor. ")
      if (uiLanguage == AppLanguage.AR) {
        append("Respond primarily in clear Arabic with British English examples and IPA where helpful.\n")
      } else {
        append("Respond clearly in British English, including Arabic translations and IPA where helpful.\n")
      }
      if (!contextText.isNullOrBlank()) {
        append("Selected reading context: \"$contextText\"\n")
      }
      append("Learner question: $prompt")
    }
    val buffer = StringBuilder()
    withTimeout(TIMEOUT_MS) {
      generalModel.generateContentStream(fullPrompt).collect { chunk ->
        val piece = chunk.text.orEmpty()
        if (piece.isNotEmpty()) {
          buffer.append(piece)
          emit(buffer.toString())
        }
      }
    }
    if (buffer.isEmpty()) {
      throw IllegalStateException("AI returned an empty response.")
    }
  }.catch { e ->
    if (e is CancellationException) throw e
    Log.e(TAG, "askAiStream failed", e)
    throw e
  }

  override suspend fun assessPronunciationNotes(
    expectedText: String,
    recognizedText: String,
    uiLanguage: AppLanguage,
  ): Result<String> {
    val prompt = """
      Compare the expected British English reading text with the ASR transcript below.
      Expected: "$expectedText"
      ASR Recognized: "$recognizedText"
      Be honest: ASR transcripts cannot verify subtle acoustic vowel quality on their own.
      Give 2-3 practical British English (RP) pronunciation tips in Arabic & English with IPA for any mismatched or tricky words.
    """.trimIndent()
    return try {
      val response = withTimeout(TIMEOUT_MS) { generalModel.generateContent(prompt) }
      val text = response.text
      if (!text.isNullOrBlank()) Result.success(text)
      else Result.failure(IllegalStateException("Empty pronunciation advice response."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "assessPronunciationNotes failed", e)
      Result.failure(e)
    }
  }

  override suspend fun ocrImageToText(jpegBytes: ByteArray, hint: String): Result<String> {
    return try {
      val bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
        ?: return Result.failure(IllegalArgumentException("Unable to decode image bytes."))
      val response = withTimeout(TIMEOUT_MS) {
        generalModel.generateContent(
          content {
            image(bitmap)
            text(hint)
          }
        )
      }
      val text = response.text?.trim().orEmpty()
      if (text.isNotEmpty()) Result.success(text)
      else Result.failure(IllegalStateException("No readable text detected."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "ocrImageToText failed", e)
      Result.failure(e)
    }
  }

  companion object {
    private const val TAG = "FirebaseAiProvider"
    private const val MODEL_FLASH = "gemini-3.8-flash"
    private const val TIMEOUT_MS = 60_000L
  }
}
