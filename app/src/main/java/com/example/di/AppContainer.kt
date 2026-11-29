package com.example.di

import android.content.Context
import com.linguafloat.core.database.db.LinguaFloatDatabase
import com.linguafloat.core.database.prefs.UserPreferencesRepository
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.core.network.ai.FirebaseAiAssistantProvider
import com.linguafloat.core.network.translate.MyMemoryTranslationProvider
import com.linguafloat.feature.dashboard.ui.DashboardViewModel
import com.linguafloat.feature.dashboard.worker.DailyStudyReminderWorker
import com.linguafloat.feature.floating.bridge.FloatingAssistantBridge
import com.linguafloat.feature.floating.bridge.FloatingServiceDependencies
import com.linguafloat.feature.pdf.engine.PdfCoordinateExtractor
import com.linguafloat.feature.pdf.engine.PdfDocumentManager
import com.linguafloat.feature.pdf.ui.PdfReaderViewModel
import com.linguafloat.feature.pronunciation.ui.SpeechPracticeViewModel
import com.linguafloat.feature.speech.asr.SpeechRecognitionManager
import com.linguafloat.feature.speech.tts.BritishTtsManager
import com.linguafloat.feature.translation.engine.TranslationEngine
import com.linguafloat.feature.translation.provider.LocalDictionaryTranslationProvider
import com.linguafloat.feature.translation.ui.TranslationViewModel
import com.linguafloat.feature.vocabulary.ui.VocabularyViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) : FloatingServiceDependencies {
  private val appContext = context.applicationContext
  private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: LinguaFloatDatabase by lazy { LinguaFloatDatabase.getInstance(appContext) }
  override val preferencesRepository: UserPreferencesRepository by lazy {
    UserPreferencesRepository(appContext)
  }
  override val learningRepository: LearningDataRepository by lazy {
    LearningDataRepository(database)
  }

  override val aiProvider: FirebaseAiAssistantProvider by lazy {
    FirebaseAiAssistantProvider()
  }
  private val onlineRestProvider by lazy { MyMemoryTranslationProvider() }
  private val localDictionaryProvider by lazy {
    LocalDictionaryTranslationProvider(database.dictionaryDao())
  }

  override val translationEngine: TranslationEngine by lazy {
    TranslationEngine(
      localProvider = localDictionaryProvider,
      onlineRestProvider = onlineRestProvider,
      aiProvider = aiProvider,
      aiTranslationProvider = aiProvider,
      learningRepository = learningRepository,
    )
  }

  override val ttsManager: BritishTtsManager by lazy { BritishTtsManager(appContext) }
  override val speechManager: SpeechRecognitionManager by lazy { SpeechRecognitionManager(appContext) }
  val pdfManager: PdfDocumentManager by lazy { PdfDocumentManager(appContext) }
  val pdfExtractor: PdfCoordinateExtractor by lazy { PdfCoordinateExtractor(appContext) }

  init {
    FloatingAssistantBridge.dependencies = this
    initScope.launch {
      learningRepository.ensureDictionarySeeded()
    }
    runCatching {
      DailyStudyReminderWorker.schedule(appContext)
    }
  }

  fun createDashboardViewModel(): DashboardViewModel = DashboardViewModel(
    context = appContext,
    learningRepository = learningRepository,
    preferencesRepository = preferencesRepository,
    ttsManager = ttsManager,
  )

  fun createTranslationViewModel(): TranslationViewModel = TranslationViewModel(
    translationEngine = translationEngine,
    learningRepository = learningRepository,
    preferencesRepository = preferencesRepository,
    ttsManager = ttsManager,
  )

  fun createPdfReaderViewModel(): PdfReaderViewModel = PdfReaderViewModel(
    context = appContext,
    pdfManager = pdfManager,
    extractor = pdfExtractor,
    learningRepository = learningRepository,
    preferencesRepository = preferencesRepository,
    translationEngine = translationEngine,
    ttsManager = ttsManager,
    speechManager = speechManager,
  )

  fun createSpeechPracticeViewModel(): SpeechPracticeViewModel = SpeechPracticeViewModel(
    speechManager = speechManager,
    ttsManager = ttsManager,
    learningRepository = learningRepository,
    preferencesRepository = preferencesRepository,
    aiProvider = aiProvider,
  )

  fun createVocabularyViewModel(): VocabularyViewModel = VocabularyViewModel(
    learningRepository = learningRepository,
    ttsManager = ttsManager,
  )
}
