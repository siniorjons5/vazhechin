package com.example.wordchin.presentation

import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.LetterItem

/**
 * Letter tile display model with explicit selection state.
 */
data class UiLetter(
    val id: String,
    val char: Char,
    val displayString: String,
    val isSelected: Boolean
)

/**
 * User feedback message banner state (word accepted / rejected / special).
 */
sealed interface FeedbackBanner {
    data class Success(val message: String, val points: Int) : FeedbackBanner
    data class Error(val message: String) : FeedbackBanner
    data class Info(val message: String) : FeedbackBanner
}

/**
 * Reactive, immutable state model driving the Wordchin UI.
 */
data class GameUiState(
    val availableLetters: List<UiLetter> = emptyList(),
    val selectedLetters: List<LetterItem> = emptyList(),
    val selectedWord: String = "",
    val totalScore: Int = 0,
    val foundWords: List<FoundWord> = emptyList(),
    val canSubmit: Boolean = false,
    val canClear: Boolean = false,
    val canBackspace: Boolean = false,
    val feedback: FeedbackBanner? = null,
    val isGameOver: Boolean = false,
    val isInitializing: Boolean = false,
    // Phase 1: Level Generation & Progress state
    val currentLevelNumber: Int = 1,
    val activeWordsCount: Int = 0,
    val discoveredActiveWordsCount: Int = 0,
    val isLoadingLevel: Boolean = false,
    val loadingMessage: String = "",
    val isLevelCompleted: Boolean = false,
    val generationError: String? = null
)

/**
 * UI user events emitted from Compose to ViewModel.
 */
sealed interface GameUiEvent {
    data class LetterTapped(val letterId: String) : GameUiEvent
    data class SelectedLetterTapped(val letterId: String) : GameUiEvent
    data object BackspaceTapped : GameUiEvent
    data object ClearTapped : GameUiEvent
    data object SubmitTapped : GameUiEvent
    data object DismissFeedbackTapped : GameUiEvent
    data object NewRoundTapped : GameUiEvent
    data object NextLevelTapped : GameUiEvent
    data object RetryLevelTapped : GameUiEvent
}
