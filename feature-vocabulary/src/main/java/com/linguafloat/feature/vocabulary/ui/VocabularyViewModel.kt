package com.linguafloat.feature.vocabulary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linguafloat.core.common.model.TextRegister
import com.linguafloat.core.common.model.VocabularyCard
import com.linguafloat.core.database.repository.LearningDataRepository
import com.linguafloat.feature.speech.tts.BritishTtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VocabFilter { ALL, DUE, MASTERED }

data class VocabularyUiState(
  val cards: List<VocabularyCard> = emptyList(),
  val dueCards: List<VocabularyCard> = emptyList(),
  val filter: VocabFilter = VocabFilter.ALL,
  val searchQuery: String = "",
  val isCardFlipped: Boolean = false,
)

class VocabularyViewModel(
  private val learningRepository: LearningDataRepository,
  private val ttsManager: BritishTtsManager,
) : ViewModel() {

  private val _filter = MutableStateFlow(VocabFilter.ALL)
  private val _query = MutableStateFlow("")
  private val _flipped = MutableStateFlow(false)

  val uiState: StateFlow<VocabularyUiState> = combine(
    learningRepository.observeAllVocabulary(),
    learningRepository.observeDueVocabulary(),
    _filter,
    _query,
    _flipped,
  ) { all, due, filter, q, flipped ->
    val filtered = all.filter { card ->
      val matchesQuery = q.isBlank() ||
        card.word.contains(q, ignoreCase = true) ||
        card.arabicMeaning.contains(q, ignoreCase = true)
      val matchesFilter = when (filter) {
        VocabFilter.ALL -> true
        VocabFilter.DUE -> card.nextReviewAt <= System.currentTimeMillis()
        VocabFilter.MASTERED -> card.repetitions >= 3
      }
      matchesQuery && matchesFilter
    }
    VocabularyUiState(
      cards = filtered,
      dueCards = due,
      filter = filter,
      searchQuery = q,
      isCardFlipped = flipped,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = VocabularyUiState(),
  )

  fun setFilter(filter: VocabFilter) {
    _filter.value = filter
  }

  fun setSearchQuery(q: String) {
    _query.value = q
  }

  fun toggleFlip() {
    _flipped.value = !_flipped.value
  }

  fun reviewCard(card: VocabularyCard, quality: Int) {
    _flipped.value = false
    viewModelScope.launch {
      learningRepository.recordVocabularyReview(card, quality)
    }
  }

  fun addWord(word: String, arabicMeaning: String, ipa: String, example: String) {
    if (word.isBlank() || arabicMeaning.isBlank()) return
    viewModelScope.launch {
      learningRepository.saveVocabulary(
        word = word,
        arabicMeaning = arabicMeaning,
        ipa = ipa,
        exampleSentence = example,
        register = TextRegister.EVERYDAY,
      )
    }
  }

  fun deleteCard(id: Long) {
    viewModelScope.launch {
      learningRepository.deleteVocabulary(id)
    }
  }

  fun speakWord(word: String) {
    ttsManager.speak(word, "en")
  }
}
