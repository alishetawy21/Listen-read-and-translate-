package com.linguafloat.feature.dashboard.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.AppThemeMode
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.ui.strings.LocalAppStrings

@Composable
fun SettingsScreen(
  viewModel: DashboardViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val prefs = state.preferences
  var showClearConfirm by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
    onResult = { uri -> uri?.let { viewModel.exportPersonalData(it) } },
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)
    }

    state.statusMessage?.let { msg ->
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(msg, modifier = Modifier.weight(1f))
            TextButton(onClick = viewModel::dismissStatus) { Text("OK") }
          }
        }
      }
    }

    // Interface Language (Instant RTL / LTR without restart)
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Interface Language (Instant Switch)", style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
              selected = prefs.uiLanguage == AppLanguage.EN,
              onClick = { viewModel.setUiLanguage(AppLanguage.EN) },
              label = { Text("English (LTR)") },
              modifier = Modifier.testTag("lang_en_chip"),
            )
            FilterChip(
              selected = prefs.uiLanguage == AppLanguage.AR,
              onClick = { viewModel.setUiLanguage(AppLanguage.AR) },
              label = { Text("العربية (RTL)") },
              modifier = Modifier.testTag("lang_ar_chip"),
            )
          }
        }
      }
    }

    // Theme Mode
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                label = { Text(mode.name) },
              )
            }
          }
        }
      }
    }

    // British English & Arabic TTS Voice Settings
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.voiceSelection, style = MaterialTheme.typography.titleMedium)
          Text(state.ttsState.englishVoiceDisclosure, style = MaterialTheme.typography.bodySmall)
          Text(state.ttsState.arabicVoiceDisclosure, style = MaterialTheme.typography.bodySmall)

          if (state.ttsState.availableEnglishVoices.isNotEmpty()) {
            Text("English Voices", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              state.ttsState.availableEnglishVoices.take(8).forEach { v ->
                FilterChip(
                  selected = prefs.preferredEnglishVoiceName == v.name,
                  onClick = { viewModel.selectEnglishVoice(v.name) },
                  label = { Text(v.disclosureLabel) },
                )
              }
            }
          }

          Text("${strings.speechRate}: ${"%.2fx".format(prefs.ttsSpeechRate)}", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = prefs.ttsSpeechRate,
            onValueChange = { viewModel.updateTtsRatePitch(it, prefs.ttsPitch) },
            valueRange = 0.5f..1.75f,
          )

          Text("${strings.pitchControl}: ${"%.2f".format(prefs.ttsPitch)}", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = prefs.ttsPitch,
            onValueChange = { viewModel.updateTtsRatePitch(prefs.ttsSpeechRate, it) },
            valueRange = 0.6f..1.5f,
          )

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::testBritishVoice, modifier = Modifier.weight(1f)) {
              Text("Test en-GB")
            }
            OutlinedButton(onClick = viewModel::testArabicVoice, modifier = Modifier.weight(1f)) {
              Text("Test Arabic")
            }
          }
          OutlinedButton(onClick = viewModel::launchInstallVoices, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(strings.downloadVoices)
          }
        }
      }
    }

    // Providers, Privacy & Online AI Disclosure
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.providerModeLabel, style = MaterialTheme.typography.titleMedium)
          Text(strings.onlineAiDisclosure, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TranslationProviderMode.entries.forEach { mode ->
              FilterChip(
                selected = prefs.translationProviderMode == mode,
                onClick = { viewModel.setProviderMode(mode) },
                label = { Text(mode.name) },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Prefer Offline Speech Recognition", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
              checked = prefs.preferOfflineSpeechRecognition,
              onCheckedChange = viewModel::setPreferOfflineAsr,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Optional Gemini AI Context Tutor", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
              checked = prefs.enableOnlineAiEnhancement,
              onCheckedChange = viewModel::setEnableOnlineAi,
            )
          }
        }
      }
    }

    // Export & Delete Personal Learning Data
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Privacy & Learning Data", style = MaterialTheme.typography.titleMedium)
          Button(
            onClick = { exportLauncher.launch("linguafloat_learning_backup.json") },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(strings.exportDataLabel)
          }
          OutlinedButton(
            onClick = { showClearConfirm = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(strings.clearDataLabel)
          }
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text(strings.clearDataLabel) },
      text = { Text("This deletes saved vocabulary, translation history, PDF annotations, and practice records on this device.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearAllPersonalData()
            showClearConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
      },
    )
  }
}
