package com.linguafloat.feature.vocabulary.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.ui.strings.LocalAppStrings

@Composable
fun VocabularyScreen(
  viewModel: VocabularyViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  var showAddDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        modifier = Modifier.testTag("add_vocab_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.saveToVocab)
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(strings.navVocab, style = MaterialTheme.typography.headlineMedium)
      }

      // Due SRS Flashcard Deck
      state.dueCards.firstOrNull()?.let { currentDue ->
        item {
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { viewModel.toggleFlip() }
              .testTag("srs_flashcard"),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${strings.vocabDueToday} (${state.dueCards.size})",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = { viewModel.speakWord(currentDue.word) }) {
                  Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = strings.readAloud)
                }
              }

              AnimatedContent(targetState = state.isCardFlipped, label = "flashcard_flip") { flipped ->
                if (!flipped) {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = currentDue.word,
                      style = MaterialTheme.typography.headlineMedium,
                    )
                    if (currentDue.ipa.isNotBlank()) {
                      Text(currentDue.ipa, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                      text = strings.vocabFlipPrompt,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                } else {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      text = currentDue.arabicMeaning,
                      style = MaterialTheme.typography.headlineSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                    if (currentDue.ukAlternative.isNotBlank()) {
                      Text(currentDue.ukAlternative, style = MaterialTheme.typography.bodySmall)
                    }
                    if (currentDue.exampleSentence.isNotBlank()) {
                      Text(currentDue.exampleSentence, style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }

              if (state.isCardFlipped) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  OutlinedButton(onClick = { viewModel.reviewCard(currentDue, 0) }, modifier = Modifier.weight(1f)) {
                    Text(strings.vocabAgain, maxLines = 1)
                  }
                  OutlinedButton(onClick = { viewModel.reviewCard(currentDue, 3) }, modifier = Modifier.weight(1f)) {
                    Text(strings.vocabHard, maxLines = 1)
                  }
                  Button(onClick = { viewModel.reviewCard(currentDue, 4) }, modifier = Modifier.weight(1f)) {
                    Text(strings.vocabGood, maxLines = 1)
                  }
                  Button(onClick = { viewModel.reviewCard(currentDue, 5) }, modifier = Modifier.weight(1f)) {
                    Text(strings.vocabEasy, maxLines = 1)
                  }
                }
              }
            }
          }
        }
      }

      // Search & Filter
      item {
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = viewModel::setSearchQuery,
          modifier = Modifier.fillMaxWidth(),
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          placeholder = { Text("Search vocabulary...") },
          singleLine = true,
        )
      }

      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          VocabFilter.entries.forEach { f ->
            FilterChip(
              selected = state.filter == f,
              onClick = { viewModel.setFilter(f) },
              label = { Text(f.name) },
            )
          }
        }
      }

      if (state.cards.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "No vocabulary cards yet. Translate words or tap any word in a PDF to save them for spaced repetition.",
              modifier = Modifier.padding(16.dp),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      } else {
        items(state.cards, key = { it.id }) { card ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.word, style = MaterialTheme.typography.titleMedium)
                Text(card.arabicMeaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                if (card.ipa.isNotBlank()) {
                  Text(card.ipa, style = MaterialTheme.typography.labelSmall)
                }
              }
              IconButton(onClick = { viewModel.speakWord(card.word) }) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = strings.readAloud)
              }
              IconButton(onClick = { viewModel.deleteCard(card.id) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    var word by remember { mutableStateOf("") }
    var arabic by remember { mutableStateOf("") }
    var ipa by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text(strings.saveToVocab) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("British English") }, singleLine = true)
          OutlinedTextField(value = arabic, onValueChange = { arabic = it }, label = { Text("Arabic Meaning") }, singleLine = true)
          OutlinedTextField(value = ipa, onValueChange = { ipa = it }, label = { Text("IPA (optional)") }, singleLine = true)
          OutlinedTextField(value = example, onValueChange = { example = it }, label = { Text("Example (optional)") })
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.addWord(word, arabic, ipa, example)
          showAddDialog = false
        }) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
      },
    )
  }
}
