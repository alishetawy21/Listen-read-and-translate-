package com.linguafloat.feature.pronunciation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.SpeechComparisonResult
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.common.model.WordComparisonItem
import com.linguafloat.core.common.provider.AiAssistantProvider
import com.linguafloat.core.database.entity.PronunciationAttemptEntity
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.pronunciation.engine.ReadingComparator
import com.linguafloat.feature.speech.asr.SpeechRecognitionManager
import com.linguafloat.feature.speech.asr.SpeechRecognitionState
import com.linguafloat.feature.speech.tts.BritishTtsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SpeechPracticeUiState(
  val referenceText: String = DEFAULT_PRACTICE_TEXT,
  val recognitionState: SpeechRecognitionState = SpeechRecognitionState.Idle,
  val comparisonResult: SpeechComparisonResult? = null,
  val selectedWord: WordComparisonItem? = null,
  val aiCoachingState: UiState<String> = UiState.Idle,
  val attemptsHistory: List<PronunciationAttemptEntity> = emptyList(),
  val preferOfflineAsr: Boolean = true,
  val uiLanguage: AppLanguage = AppLanguage.EN,
  val isSpeechAvailable: Boolean = true,
) {
  companion object {
    const val DEFAULT_PRACTICE_TEXT =
      "Good morning. Please check the university timetable before taking the lift to the third floor library."
  }
}

class SpeechPracticeViewModel(
  private val speechManager: SpeechRecognitionManager,
  private val ttsManager: BritishTtsManager,
  private val learningRepository: LearningDataRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val aiProvider: AiAssistantProvider,
) : ViewModel() {

  private val _referenceText = MutableStateFlow(SpeechPracticeUiState.DEFAULT_PRACTICE_TEXT)
  private val _comparison = MutableStateFlow<SpeechComparisonResult?>(null)
  private val _selectedWord = MutableStateFlow<WordComparisonItem?>(null)
  private val _aiCoaching = MutableStateFlow<UiState<String>>(UiState.Idle)

  val uiState: StateFlow<SpeechPracticeUiState> = combine(
    _referenceText,
    speechManager.state,
    _comparison,
    _selectedWord,
    _aiCoaching,
    learningRepository.observePronunciationAttempts(),
    preferencesRepository.preferencesFlow,
  ) { values ->
    val asr = values[1] as SpeechRecognitionState
    val prefs = values[6] as com.linguafloat.core.common.model.UserPreferences
    SpeechPracticeUiState(
      referenceText = values[0] as String,
      recognitionState = asr,
      comparisonResult = values[2] as SpeechComparisonResult?,
      selectedWord = values[3] as WordComparisonItem?,
      aiCoachingState = values[4] as UiState<String>,
      attemptsHistory = @Suppress("UNCHECKED_CAST") (values[5] as List<PronunciationAttemptEntity>),
      preferOfflineAsr = prefs.preferOfflineSpeechRecognition,
      uiLanguage = prefs.uiLanguage,
      isSpeechAvailable = speechManager.isAvailable(),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = SpeechPracticeUiState(),
  )

  init {
    viewModelScope.launch {
      speechManager.state.collect { st ->
        if (st is SpeechRecognitionState.Completed) {
          val result = ReadingComparator.compare(
            referenceText = _referenceText.value,
            recognizedText = st.transcript,
            durationMs = st.durationMs,
            pauseCount = st.pauseCount,
          )
          _comparison.value = result
          learningRepository.logPronunciationAttempt(result)
        }
      }
    }
  }

  fun setReferenceText(text: String) {
    _referenceText.value = text
    _comparison.value = null
    _selectedWord.value = null
    _aiCoaching.value = UiState.Idle
  }

  fun startRecording() {
    _comparison.value = null
    _selectedWord.value = null
    _aiCoaching.value = UiState.Idle
    speechManager.startListening(
      languageTag = "en-GB",
      preferOffline = uiState.value.preferOfflineAsr,
    )
  }

  fun stopRecording() {
    speechManager.stopListening()
  }

  fun resetRecording() {
    speechManager.reset()
    _comparison.value = null
  }

  fun listenToReference() {
    ttsManager.speak(_referenceText.value, "en")
  }

  fun speakWord(word: String) {
    if (word.isNotBlank()) ttsManager.speak(word, "en")
  }

  fun selectWord(item: WordComparisonItem) {
    _selectedWord.value = item
    if (item.expectedWord.isNotBlank()) {
      speakWord(item.expectedWord)
    }
  }

  fun requestAiCoaching() {
    val comp = _comparison.value ?: return
    val lang = uiState.value.uiLanguage
    viewModelScope.launch {
      _aiCoaching.value = UiState.Loading
      try {
        val res = aiProvider.assessPronunciationNotes(comp.referenceText, comp.recognizedText, lang)
        _aiCoaching.value = res.fold(
          onSuccess = { UiState.Success(it) },
          onFailure = { UiState.Error(it.localizedMessage ?: "Coaching unavailable offline.") },
        )
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  override fun onCleared() {
    speechManager.stopAndDestroy()
    super.onCleared()
  }
}
