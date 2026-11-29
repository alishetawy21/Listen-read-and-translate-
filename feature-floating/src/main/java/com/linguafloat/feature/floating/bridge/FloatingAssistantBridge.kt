package com.linguafloat.feature.floating.bridge

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.linguafloat.core.common.provider.AiAssistantProvider
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.speech.asr.SpeechRecognitionManager
import com.linguafloat.feature.speech.tts.BritishTtsManager
import com.linguafloat.feature.translation.engine.TranslationEngine
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

data class FloatingSharedTextEvent(
  val text: String,
  val actionHint: String = "TRANSLATE",
  val timestamp: Long = System.currentTimeMillis(),
)

interface FloatingServiceDependencies {
  val translationEngine: TranslationEngine
  val ttsManager: BritishTtsManager
  val speechManager: SpeechRecognitionManager
  val learningRepository: LearningDataRepository
  val preferencesRepository: UserPreferencesRepository
  val aiProvider: AiAssistantProvider
}

object FloatingAssistantBridge {
  @Volatile var dependencies: FloatingServiceDependencies? = null

  private val _isRunning = MutableStateFlow(false)
  val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _incomingText = MutableStateFlow<FloatingSharedTextEvent?>(null)
  val incomingText: StateFlow<FloatingSharedTextEvent?> = _incomingText.asStateFlow()

  fun setRunning(running: Boolean) {
    _isRunning.value = running
  }

  fun publishIncomingText(text: String, actionHint: String = "TRANSLATE") {
    if (text.isNotBlank()) {
      _incomingText.value = FloatingSharedTextEvent(text.trim(), actionHint)
    }
  }

  fun consumeIncomingText() {
    _incomingText.value = null
  }
}

object ScreenshotOcrHelper {
  suspend fun extractTextFromImageUri(
    context: Context,
    uri: Uri,
    aiProvider: AiAssistantProvider?,
  ): Result<String> {
    return runCatching {
      val input = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Unable to read selected image.")
      val bitmap = android.graphics.BitmapFactory.decodeByteArray(input, 0, input.size)
        ?: error("Invalid image file.")

      // Try local on-device ML Kit first (free & offline)
      val localText = runCatching { recognizeWithMlKit(bitmap) }.getOrNull().orEmpty()
      if (localText.isNotBlank()) return@runCatching localText

      // Fall back to Gemini multimodal for Arabic/mixed screenshots if online
      if (aiProvider != null) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        return aiProvider.ocrImageToText(baos.toByteArray())
      }
      error("No readable text detected in the selected image.")
    }
  }

  private suspend fun recognizeWithMlKit(bitmap: Bitmap): String =
    suspendCancellableCoroutine { cont ->
      val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      recognizer.process(InputImage.fromBitmap(bitmap, 0))
        .addOnSuccessListener { result -> cont.resume(result.text.trim()) }
        .addOnFailureListener { e -> cont.resumeWithException(e) }
    }
}
