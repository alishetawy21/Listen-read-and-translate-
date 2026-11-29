package com.linguafloat.feature.translation.provider

import com.linguafloat.core.common.language.LanguageDetector
import com.linguafloat.core.common.model.TextRegister
import com.linguafloat.core.common.model.TranslationExample
import com.linguafloat.core.common.model.TranslationResult
import com.linguafloat.core.common.provider.TranslationProvider
import com.linguafloat.core.database.dao.DictionaryDao
import com.linguafloat.core.database.seed.DictionarySeeder

class LocalDictionaryTranslationProvider(
  private val dictionaryDao: DictionaryDao,
) : TranslationProvider {

  override val id: String = "local_dictionary"
  override val displayName: String = "Offline Bilingual Dictionary"
  override val isOfflineCapable: Boolean = true

  private val usToUkMap = mapOf(
    "color" to "colour",
    "favorite" to "favourite",
    "honor" to "honour",
    "flavor" to "flavour",
    "center" to "centre",
    "theater" to "theatre",
    "analyze" to "analyse",
    "organize" to "organise",
    "realize" to "realise",
    "apartment" to "flat",
    "elevator" to "lift",
    "pharmacy" to "chemist's",
    "sidewalk" to "pavement",
    "subway" to "the Underground / Tube",
    "vacation" to "holiday",
    "cookie" to "biscuit",
    "fall" to "autumn",
    "schedule" to "timetable (/ˈʃed.juːl/)",
    "line" to "queue",
  )

  override suspend fun translate(
    text: String,
    sourceLang: String?,
    targetLang: String?,
  ): Result<TranslationResult> {
    DictionarySeeder.ensureSeeded(dictionaryDao)
    val clean = text.trim()
    if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Enter text to translate."))

    val src = sourceLang ?: LanguageDetector.detectLanguageCode(clean)
    val dst = targetLang ?: LanguageDetector.oppositeLanguageCode(src)

    if (src == "en") {
      val exact = dictionaryDao.findExactEnglish(clean.lowercase())
      if (exact != null) {
        return Result.success(
          TranslationResult(
            sourceText = clean,
            sourceLanguage = "en",
            targetLanguage = "ar",
            translatedText = exact.arabicText,
            contextualMeaning = exact.grammarExplanation,
            ipa = exact.ipa,
            britishAlternative = exact.ukAlternative,
            grammarExplanation = exact.grammarExplanation,
            register = runCatching { TextRegister.valueOf(exact.register) }.getOrDefault(TextRegister.EVERYDAY),
            examples = if (exact.exampleEnglish.isNotBlank()) {
              listOf(TranslationExample(exact.exampleEnglish, exact.exampleArabic))
            } else emptyList(),
            providerLabel = displayName,
            isOffline = true,
            confidenceNote = "Exact match from offline British English dictionary",
          )
        )
      }

      // Word-by-word offline sentence gloss + US->UK hints
      val tokens = LanguageDetector.tokenizeWords(clean)
      val matchedParts = mutableListOf<String>()
      val ipaParts = mutableListOf<String>()
      val ukNotes = mutableListOf<String>()

      for (token in tokens) {
        val lower = token.lowercase()
        usToUkMap[lower]?.let { ukNotes.add("$token → UK: $it") }
        val entry = dictionaryDao.findExactEnglish(lower)
          ?: dictionaryDao.findExactEnglish(lower.removeSuffix("s"))
          ?: dictionaryDao.findExactEnglish(lower.removeSuffix("ed"))
          ?: dictionaryDao.findExactEnglish(lower.removeSuffix("ing"))
        if (entry != null) {
          matchedParts.add("${entry.arabicText} ($token)")
          ipaParts.add(entry.ipa)
        }
      }

      if (matchedParts.isNotEmpty()) {
        return Result.success(
          TranslationResult(
            sourceText = clean,
            sourceLanguage = "en",
            targetLanguage = "ar",
            translatedText = matchedParts.joinToString(" · "),
            contextualMeaning = "ترجمة معجمية محلية للكلمات المطابقة دون إنترنت.",
            ipa = ipaParts.joinToString(" "),
            britishAlternative = ukNotes.joinToString(" | "),
            grammarExplanation = "Offline dictionary matched ${matchedParts.size} of ${tokens.size} words. Enable Gemini AI or Online Provider for full sentence syntax translation.",
            register = TextRegister.EVERYDAY,
            providerLabel = displayName,
            isOffline = true,
            confidenceNote = "Partial offline glossary (${matchedParts.size}/${tokens.size} words)",
          )
        )
      }

      val prefixMatches = dictionaryDao.searchEnglishPrefix(clean.lowercase().take(4))
      if (prefixMatches.isNotEmpty()) {
        val first = prefixMatches.first()
        return Result.success(
          TranslationResult(
            sourceText = clean,
            sourceLanguage = "en",
            targetLanguage = "ar",
            translatedText = "أقرب مطابقة محلية (${first.englishWord}): ${first.arabicText}",
            ipa = first.ipa,
            britishAlternative = first.ukAlternative,
            grammarExplanation = first.grammarExplanation,
            providerLabel = displayName,
            isOffline = true,
            confidenceNote = "Fuzzy prefix match in offline dictionary",
          )
        )
      }
    } else {
      val arMatches = dictionaryDao.searchArabic(clean)
      if (arMatches.isNotEmpty()) {
        val best = arMatches.first()
        return Result.success(
          TranslationResult(
            sourceText = clean,
            sourceLanguage = "ar",
            targetLanguage = "en",
            translatedText = best.englishWord,
            contextualMeaning = best.arabicText,
            ipa = best.ipa,
            britishAlternative = best.ukAlternative,
            grammarExplanation = best.grammarExplanation,
            register = runCatching { TextRegister.valueOf(best.register) }.getOrDefault(TextRegister.EVERYDAY),
            examples = if (best.exampleEnglish.isNotBlank()) {
              listOf(TranslationExample(best.exampleEnglish, best.exampleArabic))
            } else emptyList(),
            providerLabel = displayName,
            isOffline = true,
            confidenceNote = "Offline Arabic-to-British English dictionary match",
          )
        )
      }
    }

    return Result.failure(
      NoSuchElementException("Not found in offline core dictionary. Try Hybrid/AI mode when online.")
    )
  }
}
