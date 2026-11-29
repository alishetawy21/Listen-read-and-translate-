package com.linguafloat.feature.floating.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.common.model.FloatingMenuAction
import com.linguafloat.core.common.model.TranslationProviderMode
import com.linguafloat.feature.floating.bridge.FloatingAssistantBridge
import com.linguafloat.feature.pronunciation.engine.ReadingComparator
import com.linguafloat.feature.speech.asr.SpeechRecognitionState
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FloatingAssistantService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var windowManager: WindowManager? = null
  private var bubbleContainer: FrameLayout? = null
  private var expandedContainer: LinearLayout? = null
  private var bubbleParams: WindowManager.LayoutParams? = null
  private var expandedParams: WindowManager.LayoutParams? = null

  private var isExpanded = false
  private var isMinimized = false
  private var currentInputEdit: EditText? = null
  private var currentOutputText: TextView? = null
  private var speechCollectJob: Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    startForeground(NOTIFICATION_ID, buildNotification())
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return
    }

    FloatingAssistantBridge.setRunning(true)
    setupOverlayViews()

    serviceScope.launch {
      FloatingAssistantBridge.incomingText.collect { event ->
        if (event != null) {
          FloatingAssistantBridge.consumeIncomingText()
          if (!isExpanded) toggleExpanded(true)
          currentInputEdit?.setText(event.text)
          when (event.actionHint) {
            "READ_ALOUD" -> executeAction(FloatingMenuAction.READ_ALOUD)
            "EXPLAIN" -> executeAction(FloatingMenuAction.EXPLAIN_WORDS)
            else -> executeAction(FloatingMenuAction.TRANSLATE)
          }
        }
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_EXPAND -> {
        if (!isExpanded) toggleExpanded(true)
      }
    }
    return START_STICKY
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    val wm = windowManager ?: return
    val metrics = resources.displayMetrics
    bubbleParams?.let { lp ->
      lp.x = lp.x.coerceIn(0, (metrics.widthPixels - dp(56)).coerceAtLeast(0))
      lp.y = lp.y.coerceIn(0, (metrics.heightPixels - dp(56)).coerceAtLeast(0))
      bubbleContainer?.let { runCatching { wm.updateViewLayout(it, lp) } }
    }
  }

  private fun setupOverlayViews() {
    val wm = windowManager ?: return
    val deps = FloatingAssistantBridge.dependencies
    val prefs = runCatching { kotlinx.coroutines.runBlocking { deps?.preferencesRepository?.preferencesFlow?.first() } }.getOrNull()

    val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

    val bubbleLp = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      overlayType,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = prefs?.floatingBubbleX ?: dp(16)
      y = prefs?.floatingBubbleY ?: dp(160)
    }
    bubbleParams = bubbleLp

    val bubble = createBubbleView(prefs?.floatingBubbleOpacity ?: 0.92f)
    bubbleContainer = bubble
    wm.addView(bubble, bubbleLp)

    val panelLp = WindowManager.LayoutParams(
      (resources.displayMetrics.widthPixels * 0.86f).toInt().coerceAtMost(dp(360)),
      WindowManager.LayoutParams.WRAP_CONTENT,
      overlayType,
      WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.CENTER
    }
    expandedParams = panelLp
    expandedContainer = createExpandedMenuPanel()
  }

  private fun createBubbleView(opacity: Float): FrameLayout {
    val root = FrameLayout(this).apply {
      alpha = opacity.coerceIn(0.4f, 1.0f)
    }
    val pill = TextView(this).apply {
      text = if (isMinimized) "LF" else "LF·AI"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      gravity = Gravity.CENTER
      setPadding(dp(14), dp(12), dp(14), dp(12))
      background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#CC0B534D"))
        setStroke(dp(2), Color.parseColor("#FFF2C264"))
      }
      elevation = dp(6).toFloat()
    }
    root.addView(pill)

    var initX = 0
    var initY = 0
    var touchX = 0f
    var touchY = 0f
    var moved = false

    root.setOnTouchListener { _, event ->
      val lp = bubbleParams ?: return@setOnTouchListener false
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          initX = lp.x
          initY = lp.y
          touchX = event.rawX
          touchY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).toInt()
          val dy = (event.rawY - touchY).toInt()
          if (abs(dx) > 8 || abs(dy) > 8) moved = true
          val maxW = (resources.displayMetrics.widthPixels - dp(56)).coerceAtLeast(0)
          val maxH = (resources.displayMetrics.heightPixels - dp(56)).coerceAtLeast(0)
          lp.x = (initX + dx).coerceIn(0, maxW)
          lp.y = (initY + dy).coerceIn(0, maxH)
          runCatching { windowManager?.updateViewLayout(root, lp) }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (moved) {
            serviceScope.launch {
              FloatingAssistantBridge.dependencies?.preferencesRepository?.setFloatingPosition(lp.x, lp.y)
            }
          } else {
            if (isMinimized) {
              isMinimized = false
              pill.text = "LF·AI"
              pill.alpha = 1f
            } else {
              toggleExpanded(!isExpanded)
            }
          }
          true
        }
        else -> false
      }
    }
    return root
  }

  private fun createExpandedMenuPanel(): LinearLayout {
    val card = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dp(14), dp(12), dp(14), dp(12))
      background = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        setColor(Color.parseColor("#F5FAF8F2"))
        setStroke(dp(1), Color.parseColor("#440B534D"))
      }
      elevation = dp(10).toFloat()
    }

    // Header: Title + Minimize + Close
    val header = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    val title = TextView(this).apply {
      text = "LinguaFloat Assistant"
      setTextColor(Color.parseColor("#0B534D"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val minBtn = makeHeaderBtn("—") {
      isMinimized = true
      toggleExpanded(false)
    }
    val closeBtn = makeHeaderBtn("✕") {
      stopSelf()
    }
    header.addView(title)
    header.addView(minBtn)
    header.addView(closeBtn)
    card.addView(header)

    // Input text box + Paste Clipboard
    val inputRow = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(0, dp(8), 0, dp(6))
    }
    val edit = EditText(this).apply {
      hint = "Word or sentence (EN / AR)..."
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      setTextColor(Color.parseColor("#132220"))
      setHintTextColor(Color.parseColor("#6B7B78"))
      maxLines = 3
      ellipsize = TextUtils.TruncateAt.END
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    currentInputEdit = edit
    val pasteBtn = makeActionChip("Paste") {
      val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
      val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
      if (clip.isNotBlank()) edit.setText(clip)
    }
    inputRow.addView(edit)
    inputRow.addView(pasteBtn)
    card.addView(inputRow)

    // 8 Compact Menu Actions in 2 rows of 4
    val actions = listOf(
      FloatingMenuAction.TRANSLATE to "Translate",
      FloatingMenuAction.READ_ALOUD to "Read aloud",
      FloatingMenuAction.LISTEN_TO_ME to "Listen",
      FloatingMenuAction.CORRECT_PRONUNCIATION to "Pronunciation",
      FloatingMenuAction.EXPLAIN_WORDS to "Explain",
      FloatingMenuAction.HIGHLIGHT_MISTAKES to "Mistakes",
      FloatingMenuAction.SAVE_VOCABULARY to "Save vocab",
      FloatingMenuAction.ASK_AI to "Ask AI",
    )

    actions.chunked(2).forEach { pair ->
      val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(2), 0, dp(2))
      }
      pair.forEach { (action, label) ->
        val btn = makeActionChip(label) { executeAction(action) }.apply {
          layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(4)
          }
        }
        row.addView(btn)
      }
      card.addView(row)
    }

    // Output Scroll Area
    val scroll = ScrollView(this).apply {
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(120),
      ).apply { topMargin = dp(8) }
    }
    val output = TextView(this).apply {
      text = "Tap any action or paste text from another app."
      setTextColor(Color.parseColor("#132220"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      setPadding(dp(8), dp(8), dp(8), dp(8))
      setBackgroundColor(Color.parseColor("#120B534D"))
    }
    currentOutputText = output
    scroll.addView(output)
    card.addView(scroll)

    return card
  }

  private fun executeAction(action: FloatingMenuAction) {
    val deps = FloatingAssistantBridge.dependencies
    if (deps == null) {
      currentOutputText?.text = "Open LinguaFloat AI once to initialize assistant engines."
      return
    }
    val text = currentInputEdit?.text?.toString()?.trim().orEmpty()

    when (action) {
      FloatingMenuAction.TRANSLATE, FloatingMenuAction.EXPLAIN_WORDS -> {
        if (text.isEmpty()) {
          currentOutputText?.text = "Enter or paste a word or sentence first."
          return
        }
        currentOutputText?.text = "Translating..."
        serviceScope.launch {
          val res = if (action == FloatingMenuAction.EXPLAIN_WORDS) {
            deps.translationEngine.explainWordInContext(text, null, TranslationProviderMode.HYBRID_AUTO, AppLanguage.AR)
          } else {
            deps.translationEngine.translate(text, TranslationProviderMode.HYBRID_AUTO)
          }
          currentOutputText?.text = res.fold(
            onSuccess = { r ->
              buildString {
                append("${r.translatedText}\n")
                if (r.ipa.isNotBlank()) append("IPA: ${r.ipa}\n")
                if (r.britishAlternative.isNotBlank()) append("UK: ${r.britishAlternative}\n")
                if (r.grammarExplanation.isNotBlank()) append(r.grammarExplanation)
              }.trim()
            },
            onFailure = { it.localizedMessage ?: "Not found locally." },
          )
        }
      }

      FloatingMenuAction.READ_ALOUD -> {
        if (text.isEmpty()) {
          currentOutputText?.text = "Enter text to read aloud in British English / Arabic."
          return
        }
        deps.ttsManager.speak(text)
        currentOutputText?.text = "Reading aloud (${deps.ttsManager.state.value.activeLocaleTag})..."
      }

      FloatingMenuAction.LISTEN_TO_ME -> {
        deps.speechManager.startListening("en-GB", preferOffline = true)
        currentOutputText?.text = "Listening (en-GB)..."
        speechCollectJob?.cancel()
        speechCollectJob = serviceScope.launch {
          deps.speechManager.state.collect { st ->
            when (st) {
              is SpeechRecognitionState.Listening -> {
                if (st.partialText.isNotBlank()) currentOutputText?.text = "Heard: ${st.partialText}"
              }
              is SpeechRecognitionState.Completed -> {
                currentInputEdit?.setText(st.transcript)
                currentOutputText?.text = "Transcribed: ${st.transcript}"
              }
              is SpeechRecognitionState.Error -> currentOutputText?.text = st.message
              SpeechRecognitionState.Idle -> Unit
            }
          }
        }
      }

      FloatingMenuAction.CORRECT_PRONUNCIATION, FloatingMenuAction.HIGHLIGHT_MISTAKES -> {
        if (text.isEmpty()) {
          currentOutputText?.text = "Paste reference sentence first, then tap Listen to compare."
          return
        }
        val lastAsr = deps.speechManager.state.value as? SpeechRecognitionState.Completed
        if (lastAsr == null) {
          currentOutputText?.text = "Tap 'Listen' and read the text aloud first to detect mistakes."
          return
        }
        val comp = ReadingComparator.compare(text, lastAsr.transcript, lastAsr.durationMs, lastAsr.pauseCount)
        currentOutputText?.text = buildString {
          append("Match: ${comp.accuracyPercent}% · ${comp.wordsPerMinute} WPM\n")
          append("Missing: ${comp.missingCount} · Substituted: ${comp.substitutedCount} · Repeated: ${comp.repeatedCount}\n")
          comp.items.filter { it.arabicExplanation.isNotBlank() }.take(4).forEach {
            append("• ${it.expectedWord}: ${it.arabicExplanation}\n")
          }
        }.trim()
      }

      FloatingMenuAction.SAVE_VOCABULARY -> {
        if (text.isEmpty()) {
          currentOutputText?.text = "Enter a word first."
          return
        }
        serviceScope.launch {
          val res = deps.translationEngine.translate(text, TranslationProviderMode.HYBRID_AUTO, saveToHistory = false)
          val meaning = res.getOrNull()?.translatedText ?: "Saved from Floating Assistant"
          val ipa = res.getOrNull()?.ipa.orEmpty()
          deps.learningRepository.saveVocabulary(text, meaning, ipa)
          currentOutputText?.text = "Saved '$text' → $meaning"
        }
      }

      FloatingMenuAction.ASK_AI -> {
        if (text.isEmpty()) {
          currentOutputText?.text = "Enter a question or phrase to ask Gemini AI."
          return
        }
        currentOutputText?.text = "Asking Gemini AI..."
        serviceScope.launch {
          try {
            deps.translationEngine.askAiStream(text, null, AppLanguage.AR).collect { partial ->
              currentOutputText?.text = partial
            }
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            currentOutputText?.text = e.localizedMessage ?: "AI unavailable offline."
          }
        }
      }
    }
  }

  private fun toggleExpanded(expand: Boolean) {
    val wm = windowManager ?: return
    val panel = expandedContainer ?: return
    val panelLp = expandedParams ?: return
    if (expand == isExpanded) return
    isExpanded = expand
    if (expand) {
      runCatching { wm.addView(panel, panelLp) }
    } else {
      runCatching { wm.removeViewImmediate(panel) }
    }
  }

  private fun makeHeaderBtn(label: String, onClick: () -> Unit): Button =
    Button(this).apply {
      text = label
      setTextColor(Color.parseColor("#0B534D"))
      setBackgroundColor(Color.TRANSPARENT)
      setPadding(dp(8), dp(2), dp(8), dp(2))
      minimumWidth = dp(40)
      minimumHeight = dp(40)
      setOnClickListener { onClick() }
    }

  private fun makeActionChip(label: String, onClick: () -> Unit): Button =
    Button(this).apply {
      text = label
      isAllCaps = false
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
      setTextColor(Color.parseColor("#0B534D"))
      background = GradientDrawable().apply {
        cornerRadius = dp(10).toFloat()
        setColor(Color.parseColor("#220B534D"))
      }
      setPadding(dp(8), dp(4), dp(8), dp(4))
      minimumHeight = dp(38)
      setOnClickListener { onClick() }
    }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
      val channel = NotificationChannel(
        CHANNEL_ID,
        "LinguaFloat Floating Assistant",
        NotificationManager.IMPORTANCE_LOW,
      )
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val stopIntent = Intent(this, FloatingAssistantService::class.java).apply { action = ACTION_STOP }
    val stopPending = PendingIntent.getService(
      this,
      1,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle("LinguaFloat AI Assistant")
      .setContentText("Floating bubble active — tap to translate or read aloud")
      .setSmallIcon(android.R.drawable.ic_btn_speak_now)
      .setOngoing(true)
      .addAction(0, "Stop", stopPending)
      .build()
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

  override fun onDestroy() {
    FloatingAssistantBridge.setRunning(false)
    val wm = windowManager
    bubbleContainer?.let { runCatching { wm?.removeViewImmediate(it) } }
    expandedContainer?.let { if (isExpanded) runCatching { wm?.removeViewImmediate(it) } }
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    const val CHANNEL_ID = "linguafloat_overlay_channel"
    const val NOTIFICATION_ID = 7001
    const val ACTION_STOP = "com.linguafloat.floating.STOP"
    const val ACTION_EXPAND = "com.linguafloat.floating.EXPAND"

    fun start(context: Context) {
      val intent = Intent(context, FloatingAssistantService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, FloatingAssistantService::class.java))
    }
  }
}
