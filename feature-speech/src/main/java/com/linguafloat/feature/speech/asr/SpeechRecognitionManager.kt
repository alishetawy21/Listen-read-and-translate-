package com.linguafloat.feature.speech.asr

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SpeechRecognitionState {
  data object Idle : SpeechRecognitionState
  data class Listening(
    val partialText: String = "",
    val rmsDb: Float = 0f,
  ) : SpeechRecognitionState
  data class Completed(
    val transcript: String,
    val durationMs: Long,
    val pauseCount: Int,
    val usedOfflinePreference: Boolean,
  ) : SpeechRecognitionState
  data class Error(val message: String, val errorCode: Int) : SpeechRecognitionState
}

class SpeechRecognitionManager(private val context: Context) {

  private var recognizer: SpeechRecognizer? = null
  private val _state = MutableStateFlow<SpeechRecognitionState>(SpeechRecognitionState.Idle)
  val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

  private var sessionStartMs: Long = 0L
  private var lastSpeechActiveMs: Long = 0L
  private var detectedPauses: Int = 0
  private var lastUsedOffline: Boolean = true

  fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

  fun startListening(
    languageTag: String = "en-GB",
    preferOffline: Boolean = true,
  ) {
    if (!isAvailable()) {
      _state.value = SpeechRecognitionState.Error(
        message = "Android SpeechRecognizer service is unavailable on this device.",
        errorCode = -1,
      )
      return
    }
    stopAndDestroy()
    lastUsedOffline = preferOffline
    sessionStartMs = System.currentTimeMillis()
    lastSpeechActiveMs = sessionStartMs
    detectedPauses = 0

    val sr = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
    recognizer = sr
    sr.setRecognitionListener(object : RecognitionListener {
      override fun onReadyForSpeech(params: Bundle?) {
        _state.value = SpeechRecognitionState.Listening()
      }

      override fun onBeginningOfSpeech() {
        lastSpeechActiveMs = System.currentTimeMillis()
      }

      override fun onRmsChanged(rmsdB: Float) {
        val now = System.currentTimeMillis()
        if (rmsdB > 2.5f) {
          if (now - lastSpeechActiveMs > 900L) {
            detectedPauses += 1
          }
          lastSpeechActiveMs = now
        }
        val current = _state.value
        if (current is SpeechRecognitionState.Listening) {
          _state.value = current.copy(rmsDb = rmsdB.coerceIn(-2f, 12f))
        }
      }

      override fun onBufferReceived(buffer: ByteArray?) = Unit
      override fun onEndOfSpeech() = Unit

      override fun onError(error: Int) {
        val msg = when (error) {
          SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
          SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
          SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Network unavailable for online speech recognition"
          SpeechRecognizer.ERROR_NO_MATCH -> "No clear speech detected — please try again"
          SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out before speech was heard"
          else -> "Speech recognition error ($error)"
        }
        _state.value = SpeechRecognitionState.Error(msg, error)
      }

      override fun onResults(results: Bundle?) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        val transcript = matches.firstOrNull().orEmpty().trim()
        val duration = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(500L)
        if (transcript.isEmpty()) {
          _state.value = SpeechRecognitionState.Error("No speech recognized.", SpeechRecognizer.ERROR_NO_MATCH)
        } else {
          _state.value = SpeechRecognitionState.Completed(
            transcript = transcript,
            durationMs = duration,
            pauseCount = detectedPauses,
            usedOfflinePreference = lastUsedOffline,
          )
        }
      }

      override fun onPartialResults(partialResults: Bundle?) {
        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
          ?.firstOrNull().orEmpty()
        val current = _state.value
        if (current is SpeechRecognitionState.Listening) {
          _state.value = current.copy(partialText = partial)
        }
      }

      override fun onEvent(eventType: Int, params: Bundle?) = Unit
    })

    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
    }
    _state.value = SpeechRecognitionState.Listening()
    sr.startListening(intent)
  }

  fun stopListening() {
    recognizer?.stopListening()
  }

  fun reset() {
    stopAndDestroy()
    _state.value = SpeechRecognitionState.Idle
  }

  fun stopAndDestroy() {
    runCatching {
      recognizer?.cancel()
      recognizer?.destroy()
    }
    recognizer = null
  }
}
