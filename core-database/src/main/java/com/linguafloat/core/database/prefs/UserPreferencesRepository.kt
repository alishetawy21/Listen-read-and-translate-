package com.linguafloat.core.database.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.AppThemeMode
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linguaDataStore: DataStore<Preferences> by preferencesDataStore(name = "linguafloat_prefs")

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val UI_LANGUAGE = stringPreferencesKey("ui_language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PROVIDER_MODE = stringPreferencesKey("provider_mode")
    val TTS_RATE = floatPreferencesKey("tts_rate")
    val TTS_PITCH = floatPreferencesKey("tts_pitch")
    val EN_VOICE = stringPreferencesKey("en_voice")
    val AR_VOICE = stringPreferencesKey("ar_voice")
    val BUBBLE_X = intPreferencesKey("bubble_x")
    val BUBBLE_Y = intPreferencesKey("bubble_y")
    val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
    val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
    val PREFER_OFFLINE_ASR = booleanPreferencesKey("prefer_offline_asr")
    val ENABLE_ONLINE_AI = booleanPreferencesKey("enable_online_ai")
  }

  val preferencesFlow: Flow<UserPreferences> = context.linguaDataStore.data.map { prefs ->
    UserPreferences(
      uiLanguage = runCatching {
        AppLanguage.valueOf(prefs[Keys.UI_LANGUAGE] ?: AppLanguage.EN.name)
      }.getOrDefault(AppLanguage.EN),
      themeMode = runCatching {
        AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name)
      }.getOrDefault(AppThemeMode.SYSTEM),
      translationProviderMode = runCatching {
        TranslationProviderMode.valueOf(
          prefs[Keys.PROVIDER_MODE] ?: TranslationProviderMode.HYBRID_AUTO.name
        )
      }.getOrDefault(TranslationProviderMode.HYBRID_AUTO),
      ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 0.95f,
      ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.0f,
      preferredEnglishVoiceName = prefs[Keys.EN_VOICE] ?: "",
      preferredArabicVoiceName = prefs[Keys.AR_VOICE] ?: "",
      floatingBubbleX = prefs[Keys.BUBBLE_X] ?: 24,
      floatingBubbleY = prefs[Keys.BUBBLE_Y] ?: 260,
      floatingBubbleOpacity = prefs[Keys.BUBBLE_OPACITY] ?: 0.92f,
      isFloatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: false,
      preferOfflineSpeechRecognition = prefs[Keys.PREFER_OFFLINE_ASR] ?: true,
      enableOnlineAiEnhancement = prefs[Keys.ENABLE_ONLINE_AI] ?: true,
    )
  }

  suspend fun setUiLanguage(language: AppLanguage) {
    context.linguaDataStore.edit { it[Keys.UI_LANGUAGE] = language.name }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.linguaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setProviderMode(mode: TranslationProviderMode) {
    context.linguaDataStore.edit { it[Keys.PROVIDER_MODE] = mode.name }
  }

  suspend fun setTtsSettings(rate: Float, pitch: Float) {
    context.linguaDataStore.edit {
      it[Keys.TTS_RATE] = rate.coerceIn(0.5f, 2.0f)
      it[Keys.TTS_PITCH] = pitch.coerceIn(0.5f, 2.0f)
    }
  }

  suspend fun setPreferredEnglishVoice(voiceName: String) {
    context.linguaDataStore.edit { it[Keys.EN_VOICE] = voiceName }
  }

  suspend fun setPreferredArabicVoice(voiceName: String) {
    context.linguaDataStore.edit { it[Keys.AR_VOICE] = voiceName }
  }

  suspend fun setFloatingPosition(x: Int, y: Int) {
    context.linguaDataStore.edit {
      it[Keys.BUBBLE_X] = x
      it[Keys.BUBBLE_Y] = y
    }
  }

  suspend fun setFloatingOpacity(opacity: Float) {
    context.linguaDataStore.edit { it[Keys.BUBBLE_OPACITY] = opacity.coerceIn(0.35f, 1.0f) }
  }

  suspend fun setFloatingEnabled(enabled: Boolean) {
    context.linguaDataStore.edit { it[Keys.FLOATING_ENABLED] = enabled }
  }

  suspend fun setPreferOfflineAsr(preferOffline: Boolean) {
    context.linguaDataStore.edit { it[Keys.PREFER_OFFLINE_ASR] = preferOffline }
  }

  suspend fun setEnableOnlineAi(enabled: Boolean) {
    context.linguaDataStore.edit { it[Keys.ENABLE_ONLINE_AI] = enabled }
  }
}
