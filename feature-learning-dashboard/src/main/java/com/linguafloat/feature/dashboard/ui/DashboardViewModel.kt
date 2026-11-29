package com.linguafloat.feature.dashboard.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.AppThemeMode
import com.linguafloat.core.common.model.LearningDashboardStats
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.UserPreferences
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.speech.tts.BritishTtsManager
import com.linguafloat.feature.speech.tts.TtsPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
  val stats: LearningDashboardStats = LearningDashboardStats(),
  val preferences: UserPreferences = UserPreferences(),
  val ttsState: TtsPlaybackState = TtsPlaybackState(),
  val statusMessage: String? = null,
)

class DashboardViewModel(
  private val context: Context,
  private val learningRepository: LearningDataRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val ttsManager: BritishTtsManager,
) : ViewModel() {

  private val _statusMsg = MutableStateFlow<String?>(null)

  val uiState: StateFlow<DashboardUiState> = combine(
    learningRepository.observeDashboardStats(),
    preferencesRepository.preferencesFlow,
    ttsManager.state,
    _statusMsg,
  ) { stats, prefs, tts, msg ->
    DashboardUiState(
      stats = stats,
      preferences = prefs,
      ttsState = tts,
      statusMessage = msg,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = DashboardUiState(),
  )

  fun toggleUiLanguage() {
    val current = uiState.value.preferences.uiLanguage
    val next = if (current == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
    setUiLanguage(next)
  }

  fun setUiLanguage(language: AppLanguage) {
    viewModelScope.launch { preferencesRepository.setUiLanguage(language) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  fun setProviderMode(mode: TranslationProviderMode) {
    viewModelScope.launch { preferencesRepository.setProviderMode(mode) }
  }

  fun updateTtsRatePitch(rate: Float, pitch: Float) {
    viewModelScope.launch {
      preferencesRepository.setTtsSettings(rate, pitch)
      val prefs = uiState.value.preferences
      ttsManager.updateSettings(rate, pitch, prefs.preferredEnglishVoiceName, prefs.preferredArabicVoiceName)
    }
  }

  fun selectEnglishVoice(voiceName: String) {
    viewModelScope.launch {
      preferencesRepository.setPreferredEnglishVoice(voiceName)
      val prefs = uiState.value.preferences
      ttsManager.updateSettings(prefs.ttsSpeechRate, prefs.ttsPitch, voiceName, prefs.preferredArabicVoiceName)
    }
  }

  fun selectArabicVoice(voiceName: String) {
    viewModelScope.launch {
      preferencesRepository.setPreferredArabicVoice(voiceName)
      val prefs = uiState.value.preferences
      ttsManager.updateSettings(prefs.ttsSpeechRate, prefs.ttsPitch, prefs.preferredEnglishVoiceName, voiceName)
    }
  }

  fun setFloatingOpacity(opacity: Float) {
    viewModelScope.launch { preferencesRepository.setFloatingOpacity(opacity) }
  }

  fun setPreferOfflineAsr(prefer: Boolean) {
    viewModelScope.launch { preferencesRepository.setPreferOfflineAsr(prefer) }
  }

  fun setEnableOnlineAi(enable: Boolean) {
    viewModelScope.launch { preferencesRepository.setEnableOnlineAi(enable) }
  }

  fun testBritishVoice() {
    ttsManager.speak("Good morning! Welcome to LinguaFloat AI in British English.", "en")
  }

  fun testArabicVoice() {
    ttsManager.speak("مرحباً بك في تطبيق LinguaFloat AI لتعلم الإنجليزية البريطانية.", "ar")
  }

  fun launchInstallVoices() {
    runCatching {
      context.startActivity(ttsManager.createInstallVoicesIntent())
    }.onFailure {
      _statusMsg.value = "Open Android Settings > Accessibility > Text-to-speech output to install voices."
    }
  }

  fun exportPersonalData(destUri: Uri) {
    viewModelScope.launch {
      runCatching {
        val jsonPayload = learningRepository.exportPersonalDataJson()
        context.contentResolver.openOutputStream(destUri)?.use { out ->
          out.write(jsonPayload.toByteArray(Charsets.UTF_8))
        } ?: error("Cannot write to selected file.")
      }.fold(
        onSuccess = { _statusMsg.value = "Learning data exported successfully." },
        onFailure = { _statusMsg.value = it.localizedMessage ?: "Export failed." },
      )
    }
  }

  fun clearAllPersonalData() {
    viewModelScope.launch {
      learningRepository.clearAllPersonalData()
      _statusMsg.value = "Personal learning history cleared."
    }
  }

  fun dismissStatus() {
    _statusMsg.value = null
  }
}
