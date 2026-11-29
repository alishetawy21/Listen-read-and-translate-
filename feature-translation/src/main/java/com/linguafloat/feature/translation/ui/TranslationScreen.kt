package com.linguafloat.feature.translation.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.ui.components.StatusPill
import com.linguafloat.core.ui.strings.LocalAppStrings

@Composable
fun TranslationScreen(
  viewModel: TranslationViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = strings.navTranslate,
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    // Provider Mode Selector
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val modes = listOf(
          TranslationProviderMode.HYBRID_AUTO to "Hybrid Auto",
          TranslationProviderMode.OFFLINE_LOCAL to strings.offlineBadge,
          TranslationProviderMode.ONLINE_REST to strings.onlineRestBadge,
          TranslationProviderMode.GEMINI_AI to strings.onlineAiBadge,
        )
        modes.forEach { (mode, label) ->
          FilterChip(
            selected = state.selectedMode == mode,
            onClick = { viewModel.setProviderMode(mode) },
            label = { Text(label) },
          )
        }
      }
    }

    // Quick sample chips for instant testing
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("diagnosis", "schedule", "break a leg", "colour", "تشخيص طبي").forEach { sample ->
          SuggestionChip(
            onClick = { viewModel.translateNow(sample) },
            label = { Text(sample) },
          )
        }
      }
    }

    // Input Field & Action
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = state.inputText,
            onValueChange = viewModel::onInputChanged,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("translation_input"),
            placeholder = { Text(strings.enterTextHint) },
            minLines = 2,
            maxLines = 5,
            trailingIcon = {
              if (state.inputText.isNotEmpty()) {
                IconButton(onClick = { viewModel.onInputChanged("") }) {
                  Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                }
              }
            },
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = { viewModel.translateNow() },
              modifier = Modifier
                .weight(1f)
                .testTag("translate_button"),
            ) {
              Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(8.dp))
              Text(strings.translateButton)
            }
            OutlinedButton(
              onClick = { viewModel.speakText(state.inputText) },
              enabled = state.inputText.isNotBlank(),
            ) {
              Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = strings.readAloud)
            }
          }
        }
      }
    }

    // Result Card
    item {
      when (val res = state.resultState) {
        UiState.Idle -> Unit
        UiState.Loading -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          ) {
            Text(
              text = res.message,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(14.dp),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
        is UiState.Success -> {
          TranslationResultCard(
            result = res.data,
            savedFeedback = state.savedFeedback,
            onSpeakSource = { viewModel.speakText(res.data.sourceText, res.data.sourceLanguage) },
            onSpeakTarget = { viewModel.speakText(res.data.translatedText, res.data.targetLanguage) },
            onSaveVocab = viewModel::saveCurrentToVocabulary,
          )
        }
      }
    }

    // Ask AI Contextual Tutor Card
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(strings.menuAskAi, style = MaterialTheme.typography.titleMedium)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = state.aiQuestion,
              onValueChange = viewModel::onAiQuestionChanged,
              modifier = Modifier.weight(1f),
              placeholder = { Text(strings.askAiPlaceholder) },
              singleLine = true,
            )
            IconButton(
              onClick = viewModel::askAi,
              modifier = Modifier.testTag("ask_ai_send_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.sendPrompt)
            }
          }
          when (val ai = state.aiAnswerState) {
            UiState.Idle -> Unit
            UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
            is UiState.Error -> Text(ai.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            is UiState.Success -> Text(ai.data, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    // Recent Translation History
    if (state.history.isNotEmpty()) {
      item {
        Text(
          text = "Recent Lookups",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(state.history.take(10), key = { it.id }) { entry ->
        Card(
          onClick = { viewModel.translateNow(entry.sourceText) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(entry.sourceText, style = MaterialTheme.typography.titleSmall)
              Text(entry.translatedText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (entry.ipa.isNotBlank()) {
              Text(entry.ipa, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TranslationResultCard(
  result: TranslationResult,
  savedFeedback: Boolean,
  onSpeakSource: () -> Unit,
  onSpeakTarget: () -> Unit,
  onSaveVocab: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(
          text = result.providerLabel,
          containerColor = if (result.isOffline) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
          contentColor = if (result.isOffline) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
          isOffline = result.isOffline,
          isAi = !result.isOffline && result.providerLabel.contains("Gemini", ignoreCase = true),
        )
        AssistChip(
          onClick = {},
          label = { Text(result.register.name) },
        )
      }

      Text(
        text = result.translatedText,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      if (result.ipa.isNotBlank()) {
        Text(
          text = "${strings.ipaLabel}: ${result.ipa}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (result.britishAlternative.isNotBlank()) {
        Text(
          text = "${strings.ukAlternativeLabel}: ${result.britishAlternative}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      if (result.grammarExplanation.isNotBlank()) {
        Text(
          text = "${strings.grammarExplanationLabel}: ${result.grammarExplanation}",
          style = MaterialTheme.typography.bodyMedium,
        )
      }

      result.examples.forEach { ex ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(ex.english, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (ex.arabic.isNotBlank()) {
              Text(ex.arabic, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

      if (result.confidenceNote.isNotBlank()) {
        Text(
          text = result.confidenceNote,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onSpeakSource,
          modifier = Modifier.testTag("speak_translation_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(if (result.sourceLanguage == "en") "UK Audio" else "AR Audio")
        }
        OutlinedButton(onClick = onSpeakTarget) {
          Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(if (result.targetLanguage == "en") "UK Audio" else "AR Audio")
        }
        Button(
          onClick = onSaveVocab,
          modifier = Modifier.testTag("save_vocab_button"),
        ) {
          Icon(
            if (savedFeedback) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.size(6.dp))
          Text(if (savedFeedback) strings.savedToVocab else strings.saveToVocab)
        }
      }
    }
  }
}
