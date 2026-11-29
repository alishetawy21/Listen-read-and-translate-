package com.linguafloat.feature.pronunciation.engine

import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.AssessmentConfidence
import com.linguafloat.core.common.model.MistakeClassification
import com.linguafloat.core.common.model.SpeechComparisonResult
import com.linguafloat.core.common.model.WordComparisonItem
import com.linguafloat.core.common.model.WordMatchStatus
import kotlin.math.max

object ReadingComparator {

  fun compare(
    referenceText: String,
    recognizedText: String,
    durationMs: Long,
    pauseCount: Int,
  ): SpeechComparisonResult {
    val expectedTokens = LanguageDetector.tokenizeWords(referenceText)
    val actualTokens = LanguageDetector.tokenizeWords(recognizedText)

    val expNorm = expectedTokens.map { LanguageDetector.normalizeForComparison(it) }
    val actNorm = actualTokens.map { LanguageDetector.normalizeForComparison(it) }

    val n = expNorm.size
    val m = actNorm.size

    if (n == 0) {
      return SpeechComparisonResult(
        referenceText = referenceText,
        recognizedText = recognizedText,
        accuracyPercent = 0,
        wordsPerMinute = 0,
        pauseCount = pauseCount,
        items = emptyList(),
        missingCount = 0,
        substitutedCount = 0,
        addedCount = 0,
        repeatedCount = 0,
        honestyDisclosure = HONESTY_DISCLOSURE,
      )
    }

    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in 0..n) dp[i][0] = i
    for (j in 0..m) dp[0][j] = j

    for (i in 1..n) {
      for (j in 1..m) {
        val cost = if (expNorm[i - 1] == actNorm[j - 1]) 0 else 1
        dp[i][j] = minOf(
          dp[i - 1][j] + 1,       // deletion (missing)
          dp[i][j - 1] + 1,       // insertion (added/repeated)
          dp[i - 1][j - 1] + cost // match/substitution
        )
      }
    }

    // Backtrack alignment
    val aligned = mutableListOf<WordComparisonItem>()
    var i = n
    var j = m
    while (i > 0 || j > 0) {
      val isAdjacentRepeat = j >= 2 && actNorm[j - 1] == actNorm[j - 2]
      when {
        isAdjacentRepeat && dp[i][j] == dp[i][j - 1] + 1 -> {
          val actual = actualTokens[j - 1]
          aligned.add(
            WordComparisonItem(
              expectedWord = "",
              recognizedWord = actual,
              status = WordMatchStatus.REPEATED,
              classification = MistakeClassification.READING_MISTAKE,
              confidence = AssessmentConfidence.MEDIUM,
              arabicExplanation = "تكرار الكلمة ($actual) أثناء القراءة.",
              readingOrder = max(0, i - 1),
            )
          )
          j--
        }
        i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + (if (expNorm[i - 1] == actNorm[j - 1]) 0 else 1) -> {
          val expected = expectedTokens[i - 1]
          val actual = actualTokens[j - 1]
          if (expNorm[i - 1] == actNorm[j - 1]) {
            aligned.add(
              WordComparisonItem(
                expectedWord = expected,
                recognizedWord = actual,
                status = WordMatchStatus.EXACT,
                classification = MistakeClassification.ASR_TRANSCRIPTION_MISMATCH,
                confidence = AssessmentConfidence.HIGH,
                readingOrder = i - 1,
              )
            )
          } else {
            val (classification, conf, explanation) = classifySubstitution(expNorm[i - 1], actNorm[j - 1])
            aligned.add(
              WordComparisonItem(
                expectedWord = expected,
                recognizedWord = actual,
                status = WordMatchStatus.SUBSTITUTED,
                classification = classification,
                confidence = conf,
                arabicExplanation = explanation,
                readingOrder = i - 1,
              )
            )
          }
          i--
          j--
        }
        i > 0 && dp[i][j] == dp[i - 1][j] + 1 -> {
          val expected = expectedTokens[i - 1]
          val isGrammar = expNorm[i - 1] in GRAMMAR_FUNCTION_WORDS
          aligned.add(
            WordComparisonItem(
              expectedWord = expected,
              recognizedWord = null,
              status = WordMatchStatus.MISSING,
              classification = if (isGrammar) MistakeClassification.GRAMMAR_NOTE else MistakeClassification.READING_MISTAKE,
              confidence = AssessmentConfidence.MEDIUM,
              arabicExplanation = if (isGrammar) {
                "تم حذف كلمة وظيفية/نحوية ($expected) أثناء القراءة."
              } else {
                "كلمة مفقودة في النص المقروء: $expected"
              },
              readingOrder = i - 1,
            )
          )
          i--
        }
        else -> {
          val actual = actualTokens[j - 1]
          val isRepeated = j >= 2 && actNorm[j - 1] == actNorm[j - 2]
          aligned.add(
            WordComparisonItem(
              expectedWord = "",
              recognizedWord = actual,
              status = if (isRepeated) WordMatchStatus.REPEATED else WordMatchStatus.ADDED,
              classification = MistakeClassification.READING_MISTAKE,
              confidence = AssessmentConfidence.MEDIUM,
              arabicExplanation = if (isRepeated) {
                "تكرار الكلمة ($actual) أثناء القراءة."
              } else {
                "كلمة إضافية لم ترد في النص الأصلي: $actual"
              },
              readingOrder = max(0, i - 1),
            )
          )
          j--
        }
      }
    }

    val items = aligned.reversed()
    val exactCount = items.count { it.status == WordMatchStatus.EXACT }
    val missingCount = items.count { it.status == WordMatchStatus.MISSING }
    val substitutedCount = items.count { it.status == WordMatchStatus.SUBSTITUTED }
    val addedCount = items.count { it.status == WordMatchStatus.ADDED }
    val repeatedCount = items.count { it.status == WordMatchStatus.REPEATED }

    val accuracy = ((exactCount.toFloat() / n.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val minutes = (durationMs.toFloat() / 60_000f).coerceAtLeast(0.05f)
    val wpm = (actualTokens.size / minutes).toInt().coerceIn(0, 320)

    return SpeechComparisonResult(
      referenceText = referenceText,
      recognizedText = recognizedText,
      accuracyPercent = accuracy,
      wordsPerMinute = wpm,
      pauseCount = pauseCount,
      items = items,
      missingCount = missingCount,
      substitutedCount = substitutedCount,
      addedCount = addedCount,
      repeatedCount = repeatedCount,
      honestyDisclosure = HONESTY_DISCLOSURE,
    )
  }

  private fun classifySubstitution(
    expected: String,
    actual: String,
  ): Triple<MistakeClassification, AssessmentConfidence, String> {
    // Check common British/Arabic phonetic confusion patterns
    val pbPair = expected.replace('p', 'b') == actual.replace('p', 'b') && expected != actual
    val vfPair = expected.replace('v', 'f') == actual.replace('v', 'f') && expected != actual
    val thPair = (expected.contains("th") && (actual.contains("s") || actual.contains("z") || actual.contains("d") || actual.contains("t")))
    val inflectedGrammar = expected.removeSuffix("s") == actual || actual.removeSuffix("s") == expected ||
      expected.removeSuffix("ed") == actual || actual.removeSuffix("ed") == expected

    return when {
      pbPair || vfPair || thPair -> Triple(
        MistakeClassification.PRONUNCIATION_REVIEW,
        AssessmentConfidence.LOW_ASR_ONLY,
        "اشتباه في نطق صوت إنجليزي شائع (/p/ مقابل /b/ أو /v/ مقابل /f/ أو th) — يُنصح بمراجعة النطق البريطاني."
      )
      inflectedGrammar -> Triple(
        MistakeClassification.GRAMMAR_NOTE,
        AssessmentConfidence.MEDIUM,
        "اختلاف في النهاية النحوية (-s / -ed) بين '$expected' و '$actual'."
      )
      levenshteinChars(expected, actual) <= 2 -> Triple(
        MistakeClassification.ASR_TRANSCRIPTION_MISMATCH,
        AssessmentConfidence.LOW_ASR_ONLY,
        "تقارب لفظي محتمل أو اختلاف في التعرف الصوتي (ASR) بين '$expected' و '$actual'."
      )
      else -> Triple(
        MistakeClassification.READING_MISTAKE,
        AssessmentConfidence.MEDIUM,
        "استبدال كلمة '$expected' بكلمة '$actual'."
      )
    }
  }

  private fun levenshteinChars(a: String, b: String): Int {
    val dp = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) dp[i][0] = i
    for (j in 0..b.length) dp[0][j] = j
    for (i in 1..a.length) {
      for (j in 1..b.length) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
      }
    }
    return dp[a.length][b.length]
  }

  private val GRAMMAR_FUNCTION_WORDS = setOf(
    "a", "an", "the", "is", "are", "was", "were", "in", "on", "at", "to", "of", "for", "and", "or",
  )

  private const val HONESTY_DISCLOSURE =
    "Transcript comparison uses Android SpeechRecognizer (ASR). Without a phoneme-level acoustic engine, transcription mismatches are flagged for review with honest confidence rather than claimed as confirmed pronunciation errors."
}
