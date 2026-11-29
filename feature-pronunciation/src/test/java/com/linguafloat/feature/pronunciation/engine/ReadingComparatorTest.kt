package com.linguafloat.feature.pronunciation.engine

import com.linguafloat.core.common.model.WordMatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingComparatorTest {

  @Test
  fun `detects missing, substituted, and repeated words accurately`() {
    val reference = "Please check the university timetable today"
    val recognized = "Please check university schedule schedule today"

    val result = ReadingComparator.compare(
      referenceText = reference,
      recognizedText = recognized,
      durationMs = 6000L,
      pauseCount = 1,
    )

    assertEquals(1, result.missingCount)
    assertEquals(1, result.substitutedCount)
    assertEquals(1, result.repeatedCount)
    assertTrue(result.items.any { it.status == WordMatchStatus.MISSING && it.expectedWord == "the" })
    assertTrue(result.items.any { it.status == WordMatchStatus.SUBSTITUTED && it.expectedWord == "timetable" })
    assertTrue(result.items.any { it.status == WordMatchStatus.REPEATED && it.recognizedWord == "schedule" })
    assertTrue(result.honestyDisclosure.contains("SpeechRecognizer"))
  }
}
