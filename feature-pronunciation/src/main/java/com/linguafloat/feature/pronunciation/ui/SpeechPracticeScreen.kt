package com.linguafloat.feature.pronunciation.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.common.model.WordMatchStatus
import com.linguafloat.core.ui.strings.LocalAppStrings
import com.linguafloat.core.ui.theme.AnnotationCorrectedGreen
import com.linguafloat.core.ui.theme.AnnotationErrorRed
import com.linguafloat.core.ui.theme.AnnotationReviewOrange
import com.linguafloat.core.ui.theme.AnnotationVocabBlue
import com.linguafloat.feature.speech.asr.SpeechRecognitionState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeechPracticeScreen(
  viewModel: SpeechPracticeViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  var hasMicPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { granted ->
      hasMicPermission = granted
      if (granted) viewModel.startRecording()
    },
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(strings.navSpeak, style = MaterialTheme.typography.headlineMedium)
    }

    // Reference Passage Card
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
            value = state.referenceText,
            onValueChange = viewModel::setReferenceText,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("speech_reference_input"),
            label = { Text("British English Reading Passage") },
            minLines = 2,
            maxLines = 4,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = viewModel::listenToReference,
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(strings.readAloud)
            }
            val isListening = state.recognitionState is SpeechRecognitionState.Listening
            Button(
              onClick = {
                if (isListening) {
                  viewModel.stopRecording()
                } else if (hasMicPermission) {
                  viewModel.startRecording()
                } else {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              },
              modifier = Modifier
                .weight(1f)
                .testTag("record_reading_button"),
              colors = if (isListening) {
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
              } else {
                ButtonDefaults.buttonColors()
              },
            ) {
              Icon(
                if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.size(6.dp))
              Text(if (isListening) strings.stopRecording else strings.startRecording)
            }
          }
          if (!hasMicPermission) {
            Text(
              text = strings.micPermissionRequired,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Live ASR Status
    item {
      when (val asr = state.recognitionState) {
        SpeechRecognitionState.Idle -> Unit
        is SpeechRecognitionState.Listening -> {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Listening (en-GB)...", style = MaterialTheme.typography.titleSmall)
              }
              LinearProgressIndicator(
                progress = { ((asr.rmsDb + 2f) / 14f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth(),
              )
              if (asr.partialText.isNotBlank()) {
                Text(asr.partialText, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
        is SpeechRecognitionState.Error -> {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(asr.message, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
              OutlinedButton(onClick = viewModel::resetRecording) {
                Icon(Icons.Rounded.Refresh, contentDescription = strings.retryRecording)
              }
            }
          }
        }
        is SpeechRecognitionState.Completed -> Unit
      }
    }

    // Comparison Report
    state.comparisonResult?.let { report ->
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MetricBadge(strings.accuracyLabel, "${report.accuracyPercent}%")
              MetricBadge(strings.wpmLabel, "${report.wordsPerMinute}")
              MetricBadge(strings.missingLabel, "${report.missingCount}")
              MetricBadge(strings.substitutedLabel, "${report.substitutedCount}")
            }

            Text(
              text = "Recognized: \"${report.recognizedText}\"",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              report.items.forEach { item ->
                val bgColor = when (item.status) {
                  WordMatchStatus.EXACT -> AnnotationCorrectedGreen.copy(alpha = 0.16f)
                  WordMatchStatus.MISSING -> AnnotationErrorRed.copy(alpha = 0.16f)
                  WordMatchStatus.SUBSTITUTED -> AnnotationReviewOrange.copy(alpha = 0.2f)
                  WordMatchStatus.ADDED, WordMatchStatus.REPEATED -> AnnotationVocabBlue.copy(alpha = 0.16f)
                }
                val textColor = when (item.status) {
                  WordMatchStatus.EXACT -> AnnotationCorrectedGreen
                  WordMatchStatus.MISSING -> AnnotationErrorRed
                  WordMatchStatus.SUBSTITUTED -> AnnotationReviewOrange
                  WordMatchStatus.ADDED, WordMatchStatus.REPEATED -> AnnotationVocabBlue
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = bgColor,
                  modifier = Modifier.clickable { viewModel.selectWord(item) },
                ) {
                  val label = when (item.status) {
                    WordMatchStatus.EXACT -> item.expectedWord
                    WordMatchStatus.MISSING -> "− ${item.expectedWord}"
                    WordMatchStatus.SUBSTITUTED -> "${item.expectedWord} → ${item.recognizedWord}"
                    WordMatchStatus.ADDED -> "+ ${item.recognizedWord}"
                    WordMatchStatus.REPEATED -> "↻ ${item.recognizedWord}"
                  }
                  Text(
                    text = label,
                    color = textColor,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }

            state.selectedWord?.let { selected ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "${selected.expectedWord.ifEmpty { selected.recognizedWord.orEmpty() }} (${selected.classification.name})",
                    style = MaterialTheme.typography.titleSmall,
                  )
                  Text(
                    text = "Confidence: ${selected.confidence.name}",
                    style = MaterialTheme.typography.labelMedium,
                  )
                  if (selected.arabicExplanation.isNotBlank()) {
                    Text(selected.arabicExplanation, style = MaterialTheme.typography.bodyMedium)
                  }
                }
              }
            }

            // Honest Limitation Disclosure
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
              shape = RoundedCornerShape(10.dp),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Column {
                  Text(strings.honestyNoticeTitle, style = MaterialTheme.typography.labelLarge)
                  Text(report.honestyDisclosure, style = MaterialTheme.typography.bodySmall)
                }
              }
            }

            // Optional Gemini AI Phonetic Advice
            OutlinedButton(
              onClick = viewModel::requestAiCoaching,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(8.dp))
              Text("Get British Phonetic Tips (Gemini AI)")
            }

            when (val ai = state.aiCoachingState) {
              UiState.Idle -> Unit
              UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
              is UiState.Error -> Text(ai.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
              is UiState.Success -> Text(ai.data, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }

    if (state.attemptsHistory.isNotEmpty()) {
      item {
        Text("Practice History", style = MaterialTheme.typography.titleMedium)
      }
      items(state.attemptsHistory.take(8), key = { it.id }) { attempt ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(attempt.referenceText.take(65), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "${attempt.accuracyPercent}% · ${attempt.wordsPerMinute} WPM · −${attempt.missingCount} / ⇄${attempt.substitutedCount}",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricBadge(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
