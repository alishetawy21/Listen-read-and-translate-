package com.linguafloat.core.common.language

object LanguageDetector {

  fun detectLanguageCode(text: String): String {
    if (text.isBlank()) return "en"
    var arabicCount = 0
    var latinCount = 0
    for (ch in text) {
      val block = Character.UnicodeBlock.of(ch)
      when {
        block == Character.UnicodeBlock.ARABIC ||
          block == Character.UnicodeBlock.ARABIC_SUPPLEMENT ||
          block == Character.UnicodeBlock.ARABIC_EXTENDED_A ||
          block == Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_A ||
          block == Character.UnicodeBlock.ARABIC_PRESENTATION_FORMS_B -> arabicCount++
        ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
      }
    }
    return if (arabicCount > latinCount) "ar" else "en"
  }

  fun oppositeLanguageCode(sourceCode: String): String =
    if (sourceCode == "ar") "en" else "ar"

  fun tokenizeWords(text: String): List<String> {
    return Regex("[\\p{L}\\p{N}'’-]+")
      .findAll(text)
      .map { it.value }
      .toList()
  }

  fun normalizeForComparison(word: String): String {
    return word
      .lowercase()
      .replace(Regex("[^\\p{L}\\p{N}]"), "")
  }
}
