package com.linguafloat.feature.translation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.database.entity.TranslationHistoryEntity
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.speech.tts.BritishTtsManager
import com.linguafloat.feature.translation.engine.TranslationEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslationUiState(
  val inputText: String = "",
  val selectedMode: TranslationProviderMode = TranslationProviderMode.HYBRID_AUTO,
  val resultState: UiState<TranslationResult> = UiState.Idle,
  val aiQuestion: String = "",
  val aiAnswerState: UiState<String> = UiState.Idle,
  val savedFeedback: Boolean = false,
  val history: List<TranslationHistoryEntity> = emptyList(),
  val uiLanguage: AppLanguage = AppLanguage.EN,
)

class TranslationViewModel(
  private val translationEngine: TranslationEngine,
  private val learningRepository: LearningDataRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val ttsManager: BritishTtsManager,
) : ViewModel() {

  private val _inputText = MutableStateFlow("")
  private val _resultState = MutableStateFlow<UiState<TranslationResult>>(UiState.Idle)
  private val _aiQuestion = MutableStateFlow("")
  private val _aiAnswerState = MutableStateFlow<UiState<String>>(UiState.Idle)
  private val _savedFeedback = MutableStateFlow(false)

  val uiState: StateFlow<TranslationUiState> = combine(
    _inputText,
    _resultState,
    _aiQuestion,
    _aiAnswerState,
    _savedFeedback,
    preferencesRepository.preferencesFlow,
    learningRepository.observeRecentTranslations(),
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    TranslationUiState(
      inputText = values[0] as String,
      resultState = values[1] as UiState<TranslationResult>,
      aiQuestion = values[2] as String,
      aiAnswerState = values[3] as UiState<String>,
      savedFeedback = values[4] as Boolean,
      selectedMode = (values[5] as com.linguafloat.core.common.model.UserPreferences).translationProviderMode,
      uiLanguage = (values[5] as com.linguafloat.core.common.model.UserPreferences).uiLanguage,
      history = values[6] as List<TranslationHistoryEntity>,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = TranslationUiState(),
  )

  fun onInputChanged(text: String) {
    _inputText.value = text
    _savedFeedback.value = false
  }

  fun setProviderMode(mode: TranslationProviderMode) {
    viewModelScope.launch {
      preferencesRepository.setProviderMode(mode)
    }
  }

  fun translateNow(overrideText: String? = null) {
    val query = (overrideText ?: _inputText.value).trim()
    if (query.isEmpty()) return
    if (overrideText != null) _inputText.value = overrideText
    _savedFeedback.value = false
    val mode = uiState.value.selectedMode
    viewModelScope.launch {
      _resultState.value = UiState.Loading
      val res = translationEngine.translate(query, mode)
      _resultState.value = res.fold(
        onSuccess = { UiState.Success(it) },
        onFailure = { UiState.Error(it.localizedMessage ?: "Translation failed.") },
      )
    }
  }

  fun speakText(text: String, languageHint: String? = null) {
    ttsManager.speak(text, languageHint)
  }

  fun saveCurrentToVocabulary() {
    val success = _resultState.value as? UiState.Success ?: return
    val r = success.data
    val englishWord = if (r.sourceLanguage == "en") r.sourceText else r.translatedText
    val arabicMeaning = if (r.sourceLanguage == "ar") r.sourceText else r.translatedText
    viewModelScope.launch {
      learningRepository.saveVocabulary(
        word = englishWord,
        arabicMeaning = arabicMeaning,
        ipa = r.ipa,
        ukAlternative = r.britishAlternative,
        exampleSentence = r.examples.firstOrNull()?.english.orEmpty(),
        register = r.register,
      )
      _savedFeedback.value = true
    }
  }

  fun onAiQuestionChanged(q: String) {
    _aiQuestion.value = q
  }

  fun askAi() {
    val q = _aiQuestion.value.trim()
    if (q.isEmpty()) return
    val contextText = _inputText.value.trim().ifEmpty { null }
    val lang = uiState.value.uiLanguage
    viewModelScope.launch {
      _aiAnswerState.value = UiState.Loading
      try {
        translationEngine.askAiStream(q, contextText, lang).collect { partial ->
          _aiAnswerState.value = UiState.Success(partial)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _aiAnswerState.value = UiState.Error(e.localizedMessage ?: "AI request failed.")
      }
    }
  }
}
