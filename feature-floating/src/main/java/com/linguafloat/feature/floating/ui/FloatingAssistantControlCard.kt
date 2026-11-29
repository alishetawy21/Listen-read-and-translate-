package com.linguafloat.feature.floating.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.ui.strings.LocalAppStrings
import com.linguafloat.feature.floating.bridge.FloatingAssistantBridge
import com.linguafloat.feature.floating.bridge.ScreenshotOcrHelper
import com.linguafloat.feature.floating.service.FloatingAssistantService
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingAssistantControlCard(
  bubbleOpacity: Float,
  onOpacityChange: (Float) -> Unit,
  onQuickActionNavigate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()
  val isRunning by FloatingAssistantBridge.isRunning.collectAsStateWithLifecycle()
  var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
  var ocrResultMessage by remember { mutableStateOf<String?>(null) }

  val overlayPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
    onResult = {
      canOverlay = Settings.canDrawOverlays(context)
      if (canOverlay) FloatingAssistantService.start(context)
    },
  )

  val screenshotOcrLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        scope.launch {
          ocrResultMessage = "Scanning image for English/Arabic text..."
          val ai = FloatingAssistantBridge.dependencies?.aiProvider
          val res = ScreenshotOcrHelper.extractTextFromImageUri(context, uri, ai)
          res.fold(
            onSuccess = { extracted ->
              ocrResultMessage = extracted
              FloatingAssistantBridge.publishIncomingText(extracted, "TRANSLATE")
            },
            onFailure = { ocrResultMessage = it.localizedMessage ?: "OCR failed." },
          )
        }
      }
    },
  )

  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.BubbleChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(strings.floatingAssistantTitle, style = MaterialTheme.typography.titleMedium)
        }
        Text(
          text = if (isRunning) strings.floatingActive else strings.floatingInactive,
          style = MaterialTheme.typography.labelMedium,
          color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (!canOverlay) {
        Text(
          text = strings.overlayPermissionExplainer,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = {
            val intent = Intent(
              Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
              Uri.parse("package:${context.packageName}"),
            )
            overlayPermissionLauncher.launch(intent)
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("grant_overlay_button"),
        ) {
          Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(8.dp))
          Text(strings.grantOverlayPermission)
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              if (isRunning) FloatingAssistantService.stop(context)
              else FloatingAssistantService.start(context)
            },
            modifier = Modifier
              .weight(1f)
              .testTag("toggle_floating_button"),
          ) {
            Icon(
              if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(if (isRunning) strings.stopFloating else strings.startFloating)
          }
          OutlinedButton(
            onClick = {
              screenshotOcrLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.testTag("screenshot_ocr_button"),
          ) {
            Icon(Icons.Rounded.ImageSearch, contentDescription = "Scan screenshot")
            Spacer(Modifier.size(6.dp))
            Text("OCR")
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Opacity", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = bubbleOpacity,
            onValueChange = onOpacityChange,
            valueRange = 0.4f..1.0f,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Quick 8-menu preview / in-app launcher
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AssistChip(onClick = { onQuickActionNavigate("translate") }, leadingIcon = { Icon(Icons.Rounded.Translate, null, Modifier.size(16.dp)) }, label = { Text(strings.menuTranslate) })
        AssistChip(onClick = { onQuickActionNavigate("pdf") }, leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, null, Modifier.size(16.dp)) }, label = { Text(strings.menuReadAloud) })
        AssistChip(onClick = { onQuickActionNavigate("speak") }, leadingIcon = { Icon(Icons.Rounded.Mic, null, Modifier.size(16.dp)) }, label = { Text(strings.menuListenToMe) })
        AssistChip(onClick = { onQuickActionNavigate("vocab") }, leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(16.dp)) }, label = { Text(strings.menuSaveVocabulary) })
        AssistChip(onClick = { onQuickActionNavigate("translate") }, leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) }, label = { Text(strings.menuAskAi) })
      }

      ocrResultMessage?.let { msg ->
        Text(
          text = "OCR Extract: $msg",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
