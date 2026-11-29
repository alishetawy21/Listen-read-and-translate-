package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.appcheck.configureAppCheck
import com.example.di.AppContainer
import com.linguafloat.core.common.model.UserPreferences
import com.linguafloat.core.ui.strings.LocalAppStrings
import com.linguafloat.core.ui.theme.LinguaFloatTheme
import com.linguafloat.feature.dashboard.ui.DashboardScreen
import com.linguafloat.feature.dashboard.ui.SettingsScreen
import com.linguafloat.feature.floating.bridge.FloatingAssistantBridge
import com.linguafloat.feature.floating.ui.FloatingAssistantControlCard
import com.linguafloat.feature.pdf.ui.PdfReaderScreen
import com.linguafloat.feature.pronunciation.ui.SpeechPracticeScreen
import com.linguafloat.feature.translation.ui.TranslationScreen
import com.linguafloat.feature.vocabulary.ui.VocabularyScreen
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object TranslateRoute
@Serializable data object PdfRoute
@Serializable data object SpeakRoute
@Serializable data object VocabRoute
@Serializable data object SettingsRoute

private data class NavTab(
  val route: Any,
  val key: String,
  val icon: ImageVector,
)

class MainActivity : ComponentActivity() {

  private lateinit var appContainer: AppContainer

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Required: configure Firebase App Check with launch intent before any UI or ViewModels.
    configureAppCheck(this, intent)

    appContainer = AppContainer(applicationContext)
    handleIncomingTextIntent(intent)

    enableEdgeToEdge()
    setContent {
      LinguaFloatRootApp(appContainer = appContainer)
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingTextIntent(intent)
  }

  private fun handleIncomingTextIntent(intent: Intent?) {
    if (intent == null) return
    val text = when (intent.action) {
      Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
      Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
      else -> null
    }
    if (!text.isNullOrBlank()) {
      FloatingAssistantBridge.publishIncomingText(text, "TRANSLATE")
    }
  }

  override fun onDestroy() {
    if (isFinishing) {
      appContainer.ttsManager.shutdown()
    }
    super.onDestroy()
  }
}

@Composable
fun LinguaFloatRootApp(appContainer: AppContainer) {
  val prefs by appContainer.preferencesRepository.preferencesFlow
    .collectAsStateWithLifecycle(initialValue = UserPreferences())

  val dashboardVm = remember { appContainer.createDashboardViewModel() }
  val translationVm = remember { appContainer.createTranslationViewModel() }
  val pdfVm = remember { appContainer.createPdfReaderViewModel() }
  val speechVm = remember { appContainer.createSpeechPracticeViewModel() }
  val vocabVm = remember { appContainer.createVocabularyViewModel() }

  val incomingTextEvent by FloatingAssistantBridge.incomingText.collectAsStateWithLifecycle()

  LinguaFloatTheme(
    language = prefs.uiLanguage,
    themeMode = prefs.themeMode,
  ) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    LaunchedEffect(incomingTextEvent) {
      val event = incomingTextEvent ?: return@LaunchedEffect
      FloatingAssistantBridge.consumeIncomingText()
      translationVm.translateNow(event.text)
      navController.navigate(TranslateRoute) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    val tabs = listOf(
      NavTab(HomeRoute, "home", Icons.Rounded.Home),
      NavTab(TranslateRoute, "translate", Icons.Rounded.Translate),
      NavTab(PdfRoute, "pdf", Icons.Rounded.MenuBook),
      NavTab(SpeakRoute, "speak", Icons.Rounded.Mic),
      NavTab(VocabRoute, "vocab", Icons.Rounded.Book),
      NavTab(SettingsRoute, "settings", Icons.Rounded.Settings),
    )

    fun labelFor(key: String): String = when (key) {
      "home" -> strings.navDashboard
      "translate" -> strings.navTranslate
      "pdf" -> strings.navPdf
      "speak" -> strings.navSpeak
      "vocab" -> strings.navVocab
      else -> strings.navSettings
    }

    fun navigateToKey(key: String) {
      val target: Any = when (key) {
        "translate" -> TranslateRoute
        "pdf" -> PdfRoute
        "speak" -> SpeakRoute
        "vocab" -> VocabRoute
        "settings" -> SettingsRoute
        else -> HomeRoute
      }
      navController.navigate(target) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 640.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            ) {
              tabs.forEach { tab ->
                val selected = currentDest?.hasRoute(tab.route::class) == true
                val label = labelFor(tab.key)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToKey(tab.key) },
                  icon = { Icon(tab.icon, contentDescription = label) },
                  label = { Text(label, maxLines = 1) },
                  modifier = Modifier.testTag("nav_${tab.key}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail {
              tabs.forEach { tab ->
                val selected = currentDest?.hasRoute(tab.route::class) == true
                val label = labelFor(tab.key)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToKey(tab.key) },
                  icon = { Icon(tab.icon, contentDescription = label) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("nav_${tab.key}"),
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f)) {
            NavHost(
              navController = navController,
              startDestination = HomeRoute,
              modifier = Modifier.fillMaxSize(),
            ) {
              composable<HomeRoute> {
                DashboardScreen(
                  viewModel = dashboardVm,
                  onNavigateTab = ::navigateToKey,
                  floatingControlSlot = { opacity, onOpacityChange ->
                    FloatingAssistantControlCard(
                      bubbleOpacity = opacity,
                      onOpacityChange = onOpacityChange,
                      onQuickActionNavigate = ::navigateToKey,
                    )
                  },
                )
              }
              composable<TranslateRoute> {
                TranslationScreen(viewModel = translationVm)
              }
              composable<PdfRoute> {
                PdfReaderScreen(viewModel = pdfVm)
              }
              composable<SpeakRoute> {
                SpeechPracticeScreen(viewModel = speechVm)
              }
              composable<VocabRoute> {
                VocabularyScreen(viewModel = vocabVm)
              }
              composable<SettingsRoute> {
                SettingsScreen(viewModel = dashboardVm)
              }
            }
          }
        }
      }
    }
  }
}
