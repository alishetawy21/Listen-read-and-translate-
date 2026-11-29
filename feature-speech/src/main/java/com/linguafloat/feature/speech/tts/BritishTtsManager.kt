package com.linguafloat.feature.speech.tts

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.TtsVoiceInfo
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TtsPlaybackState(
  val isInitialized: Boolean = false,
  val isPlaying: Boolean = false,
  val isPaused: Boolean = false,
  val currentText: String = "",
  val sentences: List<String> = emptyList(),
  val currentSentenceIndex: Int = 0,
  val activeWordStart: Int = -1,
  val activeWordEnd: Int = -1,
  val activeLocaleTag: String = "en-GB",
  val englishVoiceDisclosure: String = "Checking installed British English voices...",
  val arabicVoiceDisclosure: String = "Checking installed Arabic voices...",
  val isBritishVoiceActive: Boolean = false,
  val isArabicVoiceAvailable: Boolean = false,
  val availableEnglishVoices: List<TtsVoiceInfo> = emptyList(),
  val availableArabicVoices: List<TtsVoiceInfo> = emptyList(),
  val speechRate: Float = 0.95f,
  val pitch: Float = 1.0f,
)

class BritishTtsManager(private val context: Context) : TextToSpeech.OnInitListener {

  private var tts: TextToSpeech? = null
  private val _state = MutableStateFlow(TtsPlaybackState())
  val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

  private var pendingPreferredEnVoice: String = ""
  private var pendingPreferredArVoice: String = ""
  private var currentUtteranceId: String? = null
  private var forceLanguageCode: String? = null

  init {
    tts = TextToSpeech(context.applicationContext, this)
  }

  override fun onInit(status: Int) {
    if (status != TextToSpeech.SUCCESS) {
      _state.update {
        it.copy(
          isInitialized = false,
          englishVoiceDisclosure = "System TTS initialization failed (code $status).",
          arabicVoiceDisclosure = "System TTS unavailable.",
        )
      }
      return
    }
    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
      override fun onStart(utteranceId: String?) {
        _state.update { it.copy(isPlaying = true, isPaused = false) }
      }

      override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
        if (utteranceId == currentUtteranceId) {
          _state.update { it.copy(activeWordStart = start, activeWordEnd = end) }
        }
      }

      override fun onDone(utteranceId: String?) {
        if (utteranceId != currentUtteranceId) return
        val s = _state.value
        val nextIndex = s.currentSentenceIndex + 1
        if (nextIndex < s.sentences.size && !s.isPaused) {
          _state.update {
            it.copy(currentSentenceIndex = nextIndex, activeWordStart = -1, activeWordEnd = -1)
          }
          speakSentenceAt(nextIndex)
        } else {
          _state.update {
            it.copy(isPlaying = false, isPaused = false, activeWordStart = -1, activeWordEnd = -1)
          }
        }
      }

      @Deprecated("Deprecated in Java")
      override fun onError(utteranceId: String?) {
        _state.update { it.copy(isPlaying = false, isPaused = false) }
      }
    })
    refreshVoices()
  }

  fun refreshVoices() {
    val engine = tts ?: return
    val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())

    val enVoices = voices
      .filter { it.locale?.language.equals("en", ignoreCase = true) }
      .sortedWith(
        compareByDescending<Voice> { it.locale?.country.equals("GB", ignoreCase = true) }
          .thenBy { it.isNetworkConnectionRequired }
          .thenByDescending { it.quality }
      )
      .map { v ->
        val isUk = v.locale?.country.equals("GB", ignoreCase = true)
        TtsVoiceInfo(
          name = v.name,
          localeTag = v.locale?.toLanguageTag() ?: "en",
          isBritishEnglish = isUk,
          isArabic = false,
          isNetworkRequired = v.isNetworkConnectionRequired,
          quality = v.quality,
          isFallback = !isUk,
          disclosureLabel = if (isUk) "British English (${v.locale.toLanguageTag()})"
          else "Fallback (${v.locale?.toLanguageTag() ?: "en"}) — not en-GB",
        )
      }

    val arVoices = voices
      .filter { it.locale?.language.equals("ar", ignoreCase = true) }
      .sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenByDescending { it.quality })
      .map { v ->
        TtsVoiceInfo(
          name = v.name,
          localeTag = v.locale?.toLanguageTag() ?: "ar",
          isBritishEnglish = false,
          isArabic = true,
          isNetworkRequired = v.isNetworkConnectionRequired,
          quality = v.quality,
          isFallback = false,
          disclosureLabel = "Arabic (${v.locale?.toLanguageTag() ?: "ar"})",
        )
      }

    val ukAvailable = engine.isLanguageAvailable(Locale.UK) >= TextToSpeech.LANG_AVAILABLE ||
      enVoices.any { it.isBritishEnglish }
    val selectedEn = enVoices.firstOrNull { it.name == pendingPreferredEnVoice }
      ?: enVoices.firstOrNull { it.isBritishEnglish }
      ?: enVoices.firstOrNull()

    val arAvailable = engine.isLanguageAvailable(Locale.forLanguageTag("ar")) >= TextToSpeech.LANG_AVAILABLE ||
      arVoices.isNotEmpty()

    val enDisclosure = when {
      selectedEn != null && selectedEn.isBritishEnglish ->
        "British English active (${selectedEn.localeTag})"
      ukAvailable ->
        "British English (en-GB) ready"
      selectedEn != null ->
        "Fallback voice active (${selectedEn.localeTag}) — en-GB voice pack not installed"
      else ->
        "No English TTS voice detected — tap Install System Voices"
    }

    val arDisclosure = when {
      arVoices.isNotEmpty() -> "Arabic TTS active (${arVoices.first().localeTag})"
      arAvailable -> "Arabic TTS ready"
      else -> "Arabic TTS voice not installed — tap Install System Voices"
    }

    _state.update {
      it.copy(
        isInitialized = true,
        isBritishVoiceActive = (selectedEn?.isBritishEnglish == true) || ukAvailable,
        isArabicVoiceAvailable = arAvailable,
        englishVoiceDisclosure = enDisclosure,
        arabicVoiceDisclosure = arDisclosure,
        availableEnglishVoices = enVoices,
        availableArabicVoices = arVoices,
      )
    }
  }

  fun updateSettings(
    rate: Float,
    pitch: Float,
    preferredEnVoice: String,
    preferredArVoice: String,
  ) {
    pendingPreferredEnVoice = preferredEnVoice
    pendingPreferredArVoice = preferredArVoice
    tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
    _state.update { it.copy(speechRate = rate, pitch = pitch) }
    refreshVoices()
  }

  fun speak(text: String, languageHint: String? = null) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    forceLanguageCode = languageHint
    val sentences = splitIntoSentences(clean)
    _state.update {
      it.copy(
        currentText = clean,
        sentences = sentences,
        currentSentenceIndex = 0,
        activeWordStart = -1,
        activeWordEnd = -1,
        isPaused = false,
      )
    }
    speakSentenceAt(0)
  }

  fun pause() {
    tts?.stop()
    _state.update { it.copy(isPlaying = false, isPaused = true) }
  }

  fun resume() {
    val s = _state.value
    if (s.sentences.isNotEmpty()) {
      _state.update { it.copy(isPaused = false) }
      speakSentenceAt(s.currentSentenceIndex.coerceIn(0, s.sentences.lastIndex))
    }
  }

  fun repeatCurrentSentence() {
    val s = _state.value
    if (s.sentences.isNotEmpty()) {
      speakSentenceAt(s.currentSentenceIndex.coerceIn(0, s.sentences.lastIndex))
    } else if (s.currentText.isNotBlank()) {
      speak(s.currentText, forceLanguageCode)
    }
  }

  fun stop() {
    currentUtteranceId = null
    tts?.stop()
    _state.update {
      it.copy(isPlaying = false, isPaused = false, activeWordStart = -1, activeWordEnd = -1)
    }
  }

  private fun speakSentenceAt(index: Int) {
    val engine = tts ?: return
    val sentence = _state.value.sentences.getOrNull(index) ?: return
    val detected = forceLanguageCode ?: LanguageDetector.detectLanguageCode(sentence)

    if (detected == "ar") {
      val chosenAr = _state.value.availableArabicVoices.firstOrNull { it.name == pendingPreferredArVoice }
        ?: _state.value.availableArabicVoices.firstOrNull()
      val arLocale = chosenAr?.let { Locale.forLanguageTag(it.localeTag) } ?: Locale.forLanguageTag("ar-SA")
      engine.language = arLocale
      if (chosenAr != null) {
        engine.voices?.firstOrNull { it.name == chosenAr.name }?.let { engine.voice = it }
      }
      _state.update { it.copy(activeLocaleTag = arLocale.toLanguageTag()) }
    } else {
      val chosenEn = _state.value.availableEnglishVoices.firstOrNull { it.name == pendingPreferredEnVoice }
        ?: _state.value.availableEnglishVoices.firstOrNull { it.isBritishEnglish }
        ?: _state.value.availableEnglishVoices.firstOrNull()
      val targetLocale = chosenEn?.let { Locale.forLanguageTag(it.localeTag) } ?: Locale.UK
      engine.language = targetLocale
      if (chosenEn != null) {
        engine.voices?.firstOrNull { it.name == chosenEn.name }?.let { engine.voice = it }
      }
      _state.update {
        it.copy(
          activeLocaleTag = targetLocale.toLanguageTag(),
          isBritishVoiceActive = targetLocale.country.equals("GB", ignoreCase = true),
        )
      }
    }

    engine.setSpeechRate(_state.value.speechRate)
    engine.setPitch(_state.value.pitch)
    val uid = UUID.randomUUID().toString()
    currentUtteranceId = uid
    engine.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, uid)
  }

  fun createInstallVoicesIntent(): Intent =
    Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
  }

  private fun splitIntoSentences(text: String): List<String> {
    val parts = text.split(Regex("(?<=[.!?؟\\n])\\s+"))
      .map { it.trim() }
      .filter { it.isNotEmpty() }
    return if (parts.isEmpty()) listOf(text) else parts
  }
}
