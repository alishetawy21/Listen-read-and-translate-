package com.linguafloat.feature.pdf.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.common.model.PdfAnnotationCategory
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.ui.R as CoreUiR
import com.linguafloat.core.ui.strings.LocalAppStrings
import com.linguafloat.core.ui.theme.AnnotationCorrectedGreen
import com.linguafloat.core.ui.theme.AnnotationErrorRed
import com.linguafloat.core.ui.theme.AnnotationReviewOrange
import com.linguafloat.core.ui.theme.AnnotationVocabBlue
import com.linguafloat.feature.speech.asr.SpeechRecognitionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
  viewModel: PdfReaderViewModel,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  val openPdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri -> uri?.let { viewModel.importPdfUri(it) } },
  )

  val exportPdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
    onResult = { uri -> uri?.let { viewModel.exportAnnotatedCopy(it) } },
  )

  var showBookmarksSheet by remember { mutableStateOf(false) }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { granted ->
      if (granted) viewModel.startPageReadingPractice()
    },
  )

  val activeDoc = state.activeDocument
  if (activeDoc == null) {
    // PDF Library View
    LazyColumn(
      modifier = modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(strings.navPdf, style = MaterialTheme.typography.headlineMedium)
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
            modifier = Modifier
              .weight(1f)
              .testTag("import_pdf_button"),
          ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(strings.importPdf)
          }
          OutlinedButton(
            onClick = viewModel::openSampleLesson,
            modifier = Modifier
              .weight(1f)
              .testTag("open_sample_pdf_button"),
          ) {
            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(strings.openSamplePdf)
          }
        }
      }

      if (state.documents.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Image(
                painter = painterResource(id = CoreUiR.drawable.img_empty_library),
                contentDescription = strings.emptyLibraryTitle,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(170.dp),
                contentScale = ContentScale.Crop,
              )
              Text(strings.emptyLibraryTitle, style = MaterialTheme.typography.titleLarge)
              Text(
                strings.emptyLibrarySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(state.documents, key = { it.id }) { doc ->
          Card(
            onClick = { viewModel.openDocument(doc) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column(modifier = Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${strings.pageLabel} ${doc.lastPage + 1} / ${doc.pageCount}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
    return
  }

  BackHandler { viewModel.closeDocument() }

  // Active PDF Reader with Word-Level Coordinate Overlay
  Column(modifier = modifier.fillMaxSize()) {
    // Top Toolbar
    Surface(tonalElevation = 2.dp) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(onClick = viewModel::closeDocument) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(activeDoc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
          Text(
            "${strings.pageLabel} ${state.currentPage + 1} / ${activeDoc.pageCount}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = viewModel::addBookmark) {
          Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.addBookmark)
        }
        IconButton(onClick = { showBookmarksSheet = true }) {
          Icon(Icons.Rounded.Bookmarks, contentDescription = strings.bookmarks)
        }
        IconButton(
          onClick = { exportPdfLauncher.launch("${activeDoc.title.removeSuffix(".pdf")}_review.pdf") },
        ) {
          Icon(Icons.Rounded.IosShare, contentDescription = strings.exportReviewPdf)
        }
      }
    }

    // Audio & Speech Practice Action Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AssistChip(
        onClick = viewModel::pauseOrResumeAudio,
        leadingIcon = {
          Icon(
            if (state.ttsState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
          )
        },
        label = {
          Text(
            when {
              state.ttsState.isPlaying -> strings.pauseAudio
              state.ttsState.isPaused -> strings.resumeAudio
              else -> strings.readAloud
            }
          )
        },
      )
      if (state.ttsState.isPlaying || state.ttsState.isPaused) {
        AssistChip(
          onClick = viewModel::stopAudio,
          leadingIcon = { Icon(Icons.Rounded.Stop, contentDescription = null) },
          label = { Text(strings.stopAudio) },
        )
      }
      val isListening = state.speechState is SpeechRecognitionState.Listening
      AssistChip(
        onClick = {
          if (isListening) {
            viewModel.stopPageReadingPractice()
          } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
              PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.startPageReadingPractice()
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
          }
        },
        leadingIcon = {
          Icon(
            if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
            contentDescription = null,
            tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
          )
        },
        label = { Text(if (isListening) strings.stopRecording else strings.startRecording) },
      )
    }

    if (state.isOcrPage) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = state.ocrConfidenceLabel.ifBlank { strings.ocrFallbackNotice },
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    state.exportStatusMessage?.let { msg ->
      Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(msg, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
          OutlinedButton(onClick = viewModel::clearExportMessage) { Text("OK") }
        }
      }
    }

    state.lastSpeechComparison?.let { comp ->
      Surface(color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "${strings.accuracyLabel}: ${comp.accuracyPercent}% · ${comp.wordsPerMinute} ${strings.wpmLabel} · −${comp.missingCount} ${strings.missingLabel} · ⇄${comp.substitutedCount} ${strings.substitutedLabel}",
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    // Main PDF Page + Interactive Word-Level Overlay
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(12.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      val bmp = state.pageBitmap
      if (state.isLoadingPage && bmp == null) {
        CircularProgressIndicator(modifier = Modifier.padding(32.dp))
      } else if (bmp != null) {
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect),
        ) {
          Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "${activeDoc.title} page ${state.currentPage + 1}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
          )

          // Word-Level Coordinate Highlight Overlay
          val activeSentence = state.ttsState.sentences.getOrNull(state.ttsState.currentSentenceIndex).orEmpty()
          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .testTag("pdf_word_overlay_canvas")
              .pointerInput(state.pageWords) {
                detectTapGestures { offset ->
                  val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                  val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                  viewModel.onCanvasTap(nx, ny)
                }
              },
          ) {
            // Subtle word hit-box indicators or active TTS highlight
            val spokenStart = state.ttsState.activeWordStart
            val spokenEnd = state.ttsState.activeWordEnd
            val activeSpokenToken = if (state.ttsState.isPlaying && spokenStart >= 0 && spokenEnd > spokenStart && spokenEnd <= activeSentence.length) {
              activeSentence.substring(spokenStart, spokenEnd).trim()
            } else ""

            if (activeSpokenToken.isNotEmpty()) {
              state.pageWords.firstOrNull {
                it.wordText.equals(activeSpokenToken, ignoreCase = true)
              }?.let { word ->
                drawRoundRect(
                  color = Color(0x55FFD54F),
                  topLeft = Offset(word.normLeft * size.width, word.normTop * size.height),
                  size = Size(
                    (word.normRight - word.normLeft) * size.width,
                    (word.normBottom - word.normTop) * size.height,
                  ),
                  cornerRadius = CornerRadius(6f, 6f),
                )
              }
            }

            // Draw persistent word-level annotations (RED / ORANGE / GREEN / BLUE)
            for (ann in state.pageAnnotations) {
              val fill = when (ann.category) {
                PdfAnnotationCategory.ERROR_RED -> AnnotationErrorRed.copy(alpha = 0.28f)
                PdfAnnotationCategory.REVIEW_ORANGE -> AnnotationReviewOrange.copy(alpha = 0.28f)
                PdfAnnotationCategory.CORRECTED_GREEN -> AnnotationCorrectedGreen.copy(alpha = 0.24f)
                PdfAnnotationCategory.VOCAB_BLUE -> AnnotationVocabBlue.copy(alpha = 0.24f)
              }
              val stroke = when (ann.category) {
                PdfAnnotationCategory.ERROR_RED -> AnnotationErrorRed
                PdfAnnotationCategory.REVIEW_ORANGE -> AnnotationReviewOrange
                PdfAnnotationCategory.CORRECTED_GREEN -> AnnotationCorrectedGreen
                PdfAnnotationCategory.VOCAB_BLUE -> AnnotationVocabBlue
              }
              val tl = Offset(ann.normLeft * size.width, ann.normTop * size.height)
              val sz = Size(
                ((ann.normRight - ann.normLeft) * size.width).coerceAtLeast(12f),
                ((ann.normBottom - ann.normTop) * size.height).coerceAtLeast(12f),
              )
              drawRoundRect(
                color = fill,
                topLeft = tl,
                size = sz,
                cornerRadius = CornerRadius(6f, 6f),
              )
              drawRoundRect(
                color = stroke,
                topLeft = tl,
                size = sz,
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2.5f),
              )
            }

            // Selected word outline
            state.selectedWord?.let { w ->
              drawRoundRect(
                color = Color(0xFF0B534D),
                topLeft = Offset(w.normLeft * size.width, w.normTop * size.height),
                size = Size(
                  ((w.normRight - w.normLeft) * size.width).coerceAtLeast(12f),
                  ((w.normBottom - w.normTop) * size.height).coerceAtLeast(12f),
                ),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 3.5f),
              )
            }
          }
        }
      }
    }

    // Bottom Page Switcher + Hint
    Surface(tonalElevation = 2.dp) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { viewModel.goToPage(state.currentPage - 1) },
          enabled = state.currentPage > 0,
        ) {
          Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
        }
        Text(
          text = strings.tapWordHint,
          style = MaterialTheme.typography.labelMedium,
          modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
          maxLines = 1,
        )
        IconButton(
          onClick = { viewModel.goToPage(state.currentPage + 1) },
          enabled = state.currentPage < activeDoc.pageCount - 1,
        ) {
          Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
        }
      }
    }
  }

  // Word Correction & Explanation Bottom Sheet
  state.selectedWord?.let { selected ->
    ModalBottomSheet(onDismissRequest = viewModel::dismissWordSheet) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(selected.wordText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          IconButton(onClick = { viewModel.selectWord(selected) }) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = strings.readAloud)
          }
        }

        when (val wt = state.wordTranslationState) {
          UiState.Idle, UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
          is UiState.Error -> Text(wt.message, style = MaterialTheme.typography.bodyMedium)
          is UiState.Success -> {
            val r = wt.data
            Text(r.translatedText, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            if (r.ipa.isNotBlank()) Text("${strings.ipaLabel}: ${r.ipa}", style = MaterialTheme.typography.labelSmall)
            if (r.britishAlternative.isNotBlank()) Text(r.britishAlternative, style = MaterialTheme.typography.bodyMedium)
            if (r.grammarExplanation.isNotBlank()) Text(r.grammarExplanation, style = MaterialTheme.typography.bodyMedium)
          }
        }

        Text("Highlight Category", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val categories = listOf(
            PdfAnnotationCategory.ERROR_RED to strings.annotationErrorRed,
            PdfAnnotationCategory.REVIEW_ORANGE to strings.annotationReviewOrange,
            PdfAnnotationCategory.CORRECTED_GREEN to strings.annotationCorrectedGreen,
            PdfAnnotationCategory.VOCAB_BLUE to strings.annotationVocabBlue,
          )
          categories.forEach { (cat, label) ->
            FilterChip(
              selected = state.selectedAnnotation?.category == cat,
              onClick = { viewModel.annotateSelectedWord(cat) },
              label = { Text(label) },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { viewModel.annotateSelectedWord(PdfAnnotationCategory.CORRECTED_GREEN) },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("Mark Corrected")
          }
          Button(
            onClick = viewModel::saveSelectedWordToVocab,
            modifier = Modifier.weight(1f),
          ) {
            Text(strings.saveToVocab)
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  // Bookmarks Sheet
  if (showBookmarksSheet) {
    ModalBottomSheet(onDismissRequest = { showBookmarksSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(strings.bookmarks, style = MaterialTheme.typography.titleLarge)
        if (state.bookmarks.isEmpty()) {
          Text("No bookmarks yet. Tap the bookmark icon in the toolbar to save a page.")
        } else {
          state.bookmarks.forEach { bm ->
            Card(onClick = {
              viewModel.goToPage(bm.pageNumber)
              showBookmarksSheet = false
            }) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("${bm.label} (${strings.pageLabel} ${bm.pageNumber + 1})")
                OutlinedButton(onClick = { viewModel.deleteBookmark(bm.id) }) {
                  Text("Remove")
                }
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}
