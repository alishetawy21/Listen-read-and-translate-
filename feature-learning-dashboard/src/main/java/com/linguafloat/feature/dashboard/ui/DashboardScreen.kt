package com.linguafloat.feature.dashboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linguafloat.core.common.model.DailyActivityPoint
import com.linguafloat.core.ui.R as CoreUiR
import com.linguafloat.core.ui.strings.LocalAppStrings

@Composable
fun DashboardScreen(
  viewModel: DashboardViewModel,
  onNavigateTab: (String) -> Unit,
  floatingControlSlot: @Composable (opacity: Float, onOpacityChange: (Float) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Editorial Hero Banner with Quick Language Switch
    item {
      Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        ) {
          Image(
            painter = painterResource(id = CoreUiR.drawable.img_hero_study),
            contentDescription = strings.heroTitle,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0x55082A27), Color(0xDF072421))
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x33FFFFFF),
                contentColor = Color.White,
              ) {
                Text(
                  text = strings.appName,
                  style = MaterialTheme.typography.labelLarge,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
              OutlinedButton(
                onClick = viewModel::toggleUiLanguage,
                modifier = Modifier.testTag("switch_language_button"),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                  containerColor = Color(0x990B534D),
                  contentColor = Color.White,
                ),
              ) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.switchLanguageLabel)
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Text(
                text = strings.heroSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE0ECE9),
              )
            }
          }
        }
      }
    }

    // Quick Start Actions
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { onNavigateTab("pdf") },
          modifier = Modifier
            .weight(1f)
            .testTag("dash_pdf_button"),
        ) {
          Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(strings.navPdf)
        }
        OutlinedButton(
          onClick = { onNavigateTab("translate") },
          modifier = Modifier
            .weight(1f)
            .testTag("dash_translate_button"),
        ) {
          Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(strings.navTranslate)
        }
      }
    }

    // Floating Assistant Control Slot
    item {
      floatingControlSlot(state.preferences.floatingBubbleOpacity, viewModel::setFloatingOpacity)
    }

    // British English & Arabic TTS Voice Status Disclosure
    item {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = if (state.ttsState.isBritishVoiceActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
          } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
          }
        ),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(state.ttsState.englishVoiceDisclosure, style = MaterialTheme.typography.labelLarge)
            Text(state.ttsState.arabicVoiceDisclosure, style = MaterialTheme.typography.bodySmall)
          }
          OutlinedButton(onClick = viewModel::testBritishVoice) {
            Text("Test UK")
          }
        }
      }
    }

    // 4 Metrics Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = strings.readingTimeLabel,
            value = "${state.stats.totalReadingMinutes}m",
            icon = Icons.Rounded.Timer,
            modifier = Modifier.weight(1f),
          )
          StatCard(
            title = strings.wordsLearnedLabel,
            value = "${state.stats.wordsLearned}",
            icon = Icons.Rounded.School,
            modifier = Modifier.weight(1f),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatCard(
            title = strings.repeatedMistakesLabel,
            value = "${state.stats.repeatedMistakesCount}",
            icon = Icons.Rounded.WarningAmber,
            modifier = Modifier.weight(1f),
          )
          StatCard(
            title = strings.pronunciationProgressLabel,
            value = "${state.stats.averageAccuracyPercent}%",
            icon = Icons.Rounded.Mic,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 7-Day Activity Bar Chart
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(strings.weeklyActivityLabel, style = MaterialTheme.typography.titleMedium)
          WeeklyActivityChart(points = state.stats.weeklyActivity)
        }
      }
    }
  }
}

@Composable
private fun StatCard(
  title: String,
  value: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
      Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun WeeklyActivityChart(points: List<DailyActivityPoint>) {
  val primary = MaterialTheme.colorScheme.primary
  val track = MaterialTheme.colorScheme.surfaceVariant
  val displayPoints = if (points.isEmpty()) {
    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").map { DailyActivityPoint(it, 0, 0) }
  } else points
  val maxVal = (displayPoints.maxOfOrNull { it.minutesStudied + it.wordsReviewed } ?: 1).coerceAtLeast(5)

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(110.dp)
        .clip(RoundedCornerShape(12.dp)),
    ) {
      val count = displayPoints.size.coerceAtLeast(1)
      val slotW = size.width / count
      val barW = (slotW * 0.48f).coerceAtMost(34f)
      displayPoints.forEachIndexed { idx, pt ->
        val total = (pt.minutesStudied + pt.wordsReviewed).toFloat()
        val ratio = (total / maxVal.toFloat()).coerceIn(0.08f, 1f)
        val x = idx * slotW + (slotW - barW) / 2f
        drawRoundRect(
          color = track,
          topLeft = Offset(x, 0f),
          size = Size(barW, size.height),
          cornerRadius = CornerRadius(10f, 10f),
        )
        val barH = size.height * ratio
        drawRoundRect(
          color = primary,
          topLeft = Offset(x, size.height - barH),
          size = Size(barW, barH),
          cornerRadius = CornerRadius(10f, 10f),
        )
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      displayPoints.forEach { pt ->
        Text(pt.dayLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
