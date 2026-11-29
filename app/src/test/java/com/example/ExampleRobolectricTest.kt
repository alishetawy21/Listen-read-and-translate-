package com.example

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.linguafloat.core.database.db.LinguaFloatDatabase
import com.linguafloat.core.database.seed.DictionarySeeder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app name and offline dictionary seed work`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("LinguaFloat AI", context.getString(R.string.app_name))

    val db = LinguaFloatDatabase.getInstance(context)
    DictionarySeeder.ensureSeeded(db.dictionaryDao())
    val diagnosis = db.dictionaryDao().findExactEnglish("diagnosis")
    assertEquals("تشخيص طبي", diagnosis?.arabicText)
  }

  @Test
  fun `bilingual language toggle switches UI to Arabic and back`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("switch_language_button").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithText("أتقن الإنجليزية البريطانية").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("أتقن الإنجليزية البريطانية").assertIsDisplayed()

    composeTestRule.onNodeWithTag("switch_language_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithText("Master British English").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Master British English").assertIsDisplayed()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `navigates to translate screen and translates offline word`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_translate").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("translation_input").performTextInput("colour")
    composeTestRule.onNodeWithTag("translate_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithText("لون", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onAllNodesWithText("لون", substring = true).onFirst().performScrollTo().assertIsDisplayed()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `navigates to PDF screen and opens built-in sample lesson`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_pdf").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("open_sample_pdf_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithText("British English Lesson", substring = true).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNode(hasText("British English Lesson", substring = true)).assertIsDisplayed()
  }
}
