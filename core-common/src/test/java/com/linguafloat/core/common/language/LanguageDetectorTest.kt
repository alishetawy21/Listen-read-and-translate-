package com.linguafloat.core.common.language

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageDetectorTest {
  @Test
  fun `detects English and Arabic scripts accurately`() {
    assertEquals("en", LanguageDetector.detectLanguageCode("British English pronunciation"))
    assertEquals("ar", LanguageDetector.detectLanguageCode("مرحباً بكم في التعلم"))
    assertEquals("ar", LanguageDetector.oppositeLanguageCode("en"))
    assertEquals("en", LanguageDetector.oppositeLanguageCode("ar"))
  }

  @Test
  fun `tokenizes bilingual words cleanly`() {
    val tokens = LanguageDetector.tokenizeWords("Hello, check the timetable! مرحبا")
    assertEquals(listOf("Hello", "check", "the", "timetable", "مرحبا"), tokens)
  }
}
