package com.linguafloat.feature.pdf.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.PdfAnnotation
import com.linguafloat.core.common.model.PdfAnnotationCategory
import com.linguafloat.core.common.model.PdfBookmark
import com.linguafloat.core.common.model.PdfDocumentSummary
import com.linguafloat.core.common.model.SpeechComparisonResult
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.model.UiState
import com.linguafloat.core.common.model.WordCoordinate
import com.linguafloat.core.common.model.WordMatchStatus
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.pdf.engine.PdfCoordinateExtractor
import com.linguafloat.feature.pdf.engine.PdfDocumentManager
import com.linguafloat.feature.pronunciation.engine.ReadingComparator
import com.linguafloat.feature.speech.asr.SpeechRecognitionManager
import com.linguafloat.feature.speech.asr.SpeechRecognitionState
import com.linguafloat.feature.speech.tts.BritishTtsManager
import com.linguafloat.feature.speech.tts.TtsPlaybackState
import com.linguafloat.feature.translation.engine.TranslationEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PdfReaderUiState(
  val documents: List<PdfDocumentSummary> = emptyList(),
  val activeDocument: PdfDocumentSummary? = null,
  val currentPage: Int = 0,
  val pageBitmap: Bitmap? = null,
  val isLoadingPage: Boolean = false,
  val pageWords: List<WordCoordinate> = emptyList(),
  val pageText: String = "",
  val isOcrPage: Boolean = false,
  val ocrConfidenceLabel: String = "",
  val pageAnnotations: List<PdfAnnotation> = emptyList(),
  val bookmarks: List<PdfBookmark> = emptyList(),
  val selectedWord: WordCoordinate? = null,
  val selectedAnnotation: PdfAnnotation? = null,
  val wordTranslationState: UiState<TranslationResult> = UiState.Idle,
  val ttsState: TtsPlaybackState = TtsPlaybackState(),
  val speechState: SpeechRecognitionState = SpeechRecognitionState.Idle,
  val lastSpeechComparison: SpeechComparisonResult? = null,
  val exportStatusMessage: String? = null,
  val uiLanguage: AppLanguage = AppLanguage.EN,
)

class PdfReaderViewModel(
  private val context: Context,
  private val pdfManager: PdfDocumentManager,
  private val extractor: PdfCoordinateExtractor,
  private val learningRepository: LearningDataRepository,
  private val preferencesRepository: UserPreferencesRepository,
  private val translationEngine: TranslationEngine,
  private val ttsManager: BritishTtsManager,
  private val speechManager: SpeechRecognitionManager,
) : ViewModel() {

  private val _activeDoc = MutableStateFlow<PdfDocumentSummary?>(null)
  private val _currentPage = MutableStateFlow(0)
  private val _pageBitmap = MutableStateFlow<Bitmap?>(null)
  private val _isLoadingPage = MutableStateFlow(false)
  private val _pageWords = MutableStateFlow<List<WordCoordinate>>(emptyList())
  private val _pageText = MutableStateFlow("")
  private val _isOcrPage = MutableStateFlow(false)
  private val _ocrLabel = MutableStateFlow("")
  private val _selectedWord = MutableStateFlow<WordCoordinate?>(null)
  private val _selectedAnnotation = MutableStateFlow<PdfAnnotation?>(null)
  private val _wordTranslation = MutableStateFlow<UiState<TranslationResult>>(UiState.Idle)
  private val _lastComparison = MutableStateFlow<SpeechComparisonResult?>(null)
  private val _exportMsg = MutableStateFlow<String?>(null)

  private var pageOpenedAtMs = System.currentTimeMillis()
  private var loadJob: Job? = null

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  private val annotationsFlow = combine(_activeDoc, _currentPage) { doc, page -> doc?.id to page }
    .flatMapLatest { (docId, page) ->
      if (docId == null) flowOf(emptyList())
      else learningRepository.observeAnnotationsForPage(docId, page)
    }

  @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
  private val bookmarksFlow = _activeDoc.flatMapLatest { doc ->
    if (doc == null) flowOf(emptyList())
    else learningRepository.observeBookmarks(doc.id)
  }

  val uiState: StateFlow<PdfReaderUiState> = combine(
    learningRepository.observePdfDocuments(),
    _activeDoc,
    _currentPage,
    _pageBitmap,
    _isLoadingPage,
    _pageWords,
    _pageText,
    _isOcrPage,
    _ocrLabel,
    annotationsFlow,
    bookmarksFlow,
    _selectedWord,
    _selectedAnnotation,
    _wordTranslation,
    ttsManager.state,
    speechManager.state,
    _lastComparison,
    _exportMsg,
    preferencesRepository.preferencesFlow,
  ) { args ->
    @Suppress("UNCHECKED_CAST")
    PdfReaderUiState(
      documents = args[0] as List<PdfDocumentSummary>,
      activeDocument = args[1] as PdfDocumentSummary?,
      currentPage = args[2] as Int,
      pageBitmap = args[3] as Bitmap?,
      isLoadingPage = args[4] as Boolean,
      pageWords = args[5] as List<WordCoordinate>,
      pageText = args[6] as String,
      isOcrPage = args[7] as Boolean,
      ocrConfidenceLabel = args[8] as String,
      pageAnnotations = args[9] as List<PdfAnnotation>,
      bookmarks = args[10] as List<PdfBookmark>,
      selectedWord = args[11] as WordCoordinate?,
      selectedAnnotation = args[12] as PdfAnnotation?,
      wordTranslationState = args[13] as UiState<TranslationResult>,
      ttsState = args[14] as TtsPlaybackState,
      speechState = args[15] as SpeechRecognitionState,
      lastSpeechComparison = args[16] as SpeechComparisonResult?,
      exportStatusMessage = args[17] as String?,
      uiLanguage = (args[18] as com.linguafloat.core.common.model.UserPreferences).uiLanguage,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = PdfReaderUiState(),
  )

  init {
    viewModelScope.launch {
      speechManager.state.collect { st ->
        if (st is SpeechRecognitionState.Completed && _activeDoc.value != null) {
          applySpeechComparisonToPdf(st.transcript, st.durationMs, st.pauseCount)
        }
      }
    }
  }

  fun importPdfUri(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      val uriStr = uri.toString()
      val title = pdfManager.resolveDisplayName(uri)
      val count = pdfManager.getPageCount(uriStr).coerceAtLeast(1)
      val doc = learningRepository.upsertPdfDocument(uriStr, title, count)
      openDocument(doc)
    }
  }

  fun openSampleLesson() {
    viewModelScope.launch {
      val uri = pdfManager.ensureSampleLessonPdfUri()
      val count = pdfManager.getPageCount(uri.toString()).coerceAtLeast(1)
      val doc = learningRepository.upsertPdfDocument(
        uriString = uri.toString(),
        title = "British English Lesson (Built-in)",
        pageCount = count,
      )
      openDocument(doc)
    }
  }

  fun openDocument(doc: PdfDocumentSummary) {
    _activeDoc.value = doc
    loadPage(doc, doc.lastPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)))
  }

  fun closeDocument() {
    logCurrentReadingDuration()
    ttsManager.stop()
    _activeDoc.value = null
    _pageBitmap.value = null
    _pageWords.value = emptyList()
    _selectedWord.value = null
  }

  fun goToPage(page: Int) {
    val doc = _activeDoc.value ?: return
    val clamped = page.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    if (clamped == _currentPage.value && _pageBitmap.value != null) return
    logCurrentReadingDuration()
    loadPage(doc, clamped)
  }

  private fun loadPage(doc: PdfDocumentSummary, page: Int) {
    loadJob?.cancel()
    _currentPage.value = page
    _selectedWord.value = null
    _selectedAnnotation.value = null
    _lastComparison.value = null
    pageOpenedAtMs = System.currentTimeMillis()

    loadJob = viewModelScope.launch {
      _isLoadingPage.value = true
      val bmp = pdfManager.renderPage(doc.uriString, page)
      _pageBitmap.value = bmp

      val cached = learningRepository.getCachedCoordinates(doc.id, page)
      if (cached.isNotEmpty()) {
        _pageWords.value = cached
        _pageText.value = cached.joinToString(" ") { it.wordText }
        val isOcr = cached.any { it.isOcr }
        _isOcrPage.value = isOcr
        _ocrLabel.value = if (isOcr) "OCR mode (cached coordinates)" else "Embedded PDF text"
        learningRepository.updatePdfProgress(doc.id, page, isOcr)
      } else {
        val extracted = extractor.extractPageWords(
          documentId = doc.id,
          pageIndex = page,
          openInputStream = { pdfManager.openInputStream(doc.uriString) },
          fallbackBitmapProvider = { bmp },
        )
        _pageWords.value = extracted.words
        _pageText.value = extracted.fullText
        _isOcrPage.value = extracted.isOcr
        _ocrLabel.value = extracted.confidenceLabel
        if (extracted.words.isNotEmpty()) {
          learningRepository.savePageCoordinates(doc.id, page, extracted.words)
        }
        learningRepository.updatePdfProgress(doc.id, page, extracted.isOcr)
      }
      _isLoadingPage.value = false
    }
  }

  fun onCanvasTap(normX: Float, normY: Float) {
    val words = _pageWords.value
    if (words.isEmpty()) return
    val pad = 0.014f
    val hit = words.firstOrNull { w ->
      normX in (w.normLeft - pad)..(w.normRight + pad) &&
        normY in (w.normTop - pad)..(w.normBottom + pad)
    } ?: words.minByOrNull { w ->
      val cx = (w.normLeft + w.normRight) / 2f
      val cy = (w.normTop + w.normBottom) / 2f
      (cx - normX) * (cx - normX) + (cy - normY) * (cy - normY)
    }?.takeIf { w ->
      val cx = (w.normLeft + w.normRight) / 2f
      val cy = (w.normTop + w.normBottom) / 2f
      ((cx - normX) * (cx - normX) + (cy - normY) * (cy - normY)) < 0.008f
    }

    if (hit != null) {
      selectWord(hit)
    }
  }

  fun selectWord(word: WordCoordinate) {
    _selectedWord.value = word
    val existingAnn = uiState.value.pageAnnotations.firstOrNull {
      it.readingOrder == word.readingOrder && it.wordText == word.wordText
    }
    _selectedAnnotation.value = existingAnn
    ttsManager.speak(word.wordText, "en")

    viewModelScope.launch {
      _wordTranslation.value = UiState.Loading
      val res = translationEngine.explainWordInContext(
        word = word.wordText.trim(',', '.', ';', ':', '!', '?'),
        contextSentence = _pageText.value.take(240),
        mode = TranslationProviderMode.HYBRID_AUTO,
        uiLanguage = uiState.value.uiLanguage,
      )
      _wordTranslation.value = res.fold(
        onSuccess = { UiState.Success(it) },
        onFailure = { UiState.Error(it.localizedMessage ?: "No offline translation found.") },
      )
    }
  }

  fun dismissWordSheet() {
    _selectedWord.value = null
    _selectedAnnotation.value = null
  }

  fun annotateSelectedWord(category: PdfAnnotationCategory, note: String = "") {
    val word = _selectedWord.value ?: return
    val doc = _activeDoc.value ?: return
    val trans = (_wordTranslation.value as? UiState.Success)?.data
    val existing = _selectedAnnotation.value
    viewModelScope.launch {
      val ann = PdfAnnotation(
        id = existing?.id ?: 0,
        documentId = doc.id,
        pageNumber = word.pageNumber,
        wordText = word.wordText,
        normLeft = word.normLeft,
        normTop = word.normTop,
        normRight = word.normRight,
        normBottom = word.normBottom,
        readingOrder = word.readingOrder,
        category = category,
        recognizedWord = existing?.recognizedWord,
        ipa = trans?.ipa ?: existing?.ipa.orEmpty(),
        arabicExplanation = trans?.translatedText ?: existing?.arabicExplanation.orEmpty(),
        note = note.ifBlank { existing?.note.orEmpty() },
      )
      learningRepository.upsertPdfAnnotation(ann)
      _selectedAnnotation.value = ann
    }
  }

  fun saveSelectedWordToVocab() {
    val word = _selectedWord.value ?: return
    val trans = (_wordTranslation.value as? UiState.Success)?.data
    viewModelScope.launch {
      learningRepository.saveVocabulary(
        word = word.wordText.trim(',', '.', ';', ':', '!', '?'),
        arabicMeaning = trans?.translatedText ?: "Saved from PDF",
        ipa = trans?.ipa.orEmpty(),
        ukAlternative = trans?.britishAlternative.orEmpty(),
        exampleSentence = trans?.examples?.firstOrNull()?.english.orEmpty(),
        sourceDocId = _activeDoc.value?.id,
      )
      annotateSelectedWord(PdfAnnotationCategory.VOCAB_BLUE)
    }
  }

  fun readPageAloud() {
    val text = _pageText.value
    if (text.isNotBlank()) {
      ttsManager.speak(text)
    }
  }

  fun pauseOrResumeAudio() {
    val tts = ttsManager.state.value
    if (tts.isPlaying) ttsManager.pause() else if (tts.isPaused) ttsManager.resume() else readPageAloud()
  }

  fun stopAudio() = ttsManager.stop()

  fun startPageReadingPractice() {
    speechManager.startListening("en-GB", preferOffline = true)
  }

  fun stopPageReadingPractice() {
    speechManager.stopListening()
  }

  private suspend fun applySpeechComparisonToPdf(
    transcript: String,
    durationMs: Long,
    pauseCount: Int,
  ) {
    val doc = _activeDoc.value ?: return
    val page = _currentPage.value
    val pageCoords = _pageWords.value
    val reference = _pageText.value
    if (reference.isBlank() || pageCoords.isEmpty()) return

    val comparison = ReadingComparator.compare(reference, transcript, durationMs, pauseCount)
    _lastComparison.value = comparison
    learningRepository.logPronunciationAttempt(comparison, doc.id, page)

    // Map reading errors & pronunciation review items directly onto PDF word coordinates!
    var coordCursor = 0
    for (item in comparison.items) {
      if (item.expectedWord.isBlank()) continue
      val matchIdx = (coordCursor until pageCoords.size).firstOrNull { idx ->
        LanguageDetector.normalizeForComparison(pageCoords[idx].wordText) ==
          LanguageDetector.normalizeForComparison(item.expectedWord)
      }
      if (matchIdx != null) {
        val coord = pageCoords[matchIdx]
        coordCursor = matchIdx + 1
        val cat = when (item.status) {
          WordMatchStatus.MISSING -> PdfAnnotationCategory.ERROR_RED
          WordMatchStatus.SUBSTITUTED -> PdfAnnotationCategory.REVIEW_ORANGE
          else -> null
        }
        if (cat != null) {
          learningRepository.upsertPdfAnnotation(
            PdfAnnotation(
              documentId = doc.id,
              pageNumber = page,
              wordText = coord.wordText,
              normLeft = coord.normLeft,
              normTop = coord.normTop,
              normRight = coord.normRight,
              normBottom = coord.normBottom,
              readingOrder = coord.readingOrder,
              category = cat,
              recognizedWord = item.recognizedWord,
              arabicExplanation = item.arabicExplanation,
              note = item.classification.name,
            )
          )
        }
      }
    }
  }

  fun addBookmark() {
    val doc = _activeDoc.value ?: return
    val page = _currentPage.value
    viewModelScope.launch {
      learningRepository.addBookmark(doc.id, page, "Page ${page + 1}")
    }
  }

  fun deleteBookmark(id: Long) {
    viewModelScope.launch { learningRepository.deleteBookmark(id) }
  }

  fun exportAnnotatedCopy(destUri: Uri) {
    val doc = _activeDoc.value ?: return
    viewModelScope.launch {
      _exportMsg.value = "Exporting review copy..."
      val allAnnots = learningRepository.getAnnotationsSnapshot(doc.id)
      val res = pdfManager.exportAnnotatedReviewPdf(doc.uriString, destUri, allAnnots)
      _exportMsg.value = res.fold(
        onSuccess = { "Review copy PDF exported (${allAnnots.size} annotations)." },
        onFailure = { it.localizedMessage ?: "Export failed." },
      )
    }
  }

  fun clearExportMessage() {
    _exportMsg.value = null
  }

  private fun logCurrentReadingDuration() {
    val doc = _activeDoc.value ?: return
    val seconds = ((System.currentTimeMillis() - pageOpenedAtMs) / 1000L).toInt().coerceAtLeast(1)
    val words = _pageWords.value.size
    viewModelScope.launch {
      learningRepository.logReadingSession(doc.id, seconds, words)
    }
  }
}
