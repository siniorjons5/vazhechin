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
 * User feedback message banner state.
 */
sealed interface FeedbackBanner {
    data class Success(val message: String, val points: Long) : FeedbackBanner {
        constructor(message: String, points: Int) : this(message, points.toLong())
    }
    data class Error(val message: String) : FeedbackBanner
    data class Info(val message: String) : FeedbackBanner
}

/**
 * Reactive, immutable state model driving the Wordchin Stage UI.
 *
 * Requirements:
 * - Dynamic infinite stage number without ceiling (Long).
 * - Base reward calculation: baseReward = currentStageNumber.
 * - Tracks Special Word (completion trigger) and Bonus Word discoveries.
 * - Handles VocabularyExhausted game status.
 */
data class GameUiState(
    val availableLetters: List<UiLetter> = emptyList(),
    val selectedLetters: List<LetterItem> = emptyList(),
    val selectedWord: String = "",
    val totalScore: Long = 0L,
    val foundWords: List<FoundWord> = emptyList(),
    val canSubmit: Boolean = false,
    val canClear: Boolean = false,
    val canBackspace: Boolean = false,
    val feedback: FeedbackBanner? = null,
    val isGameOver: Boolean = false,
    val isInitializing: Boolean = false,

    // Infinite Stages Architecture Properties
    val currentStageNumber: Long = 1L,
    val stageBaseReward: Long = 1L,
    val specialWordFound: Boolean = false,
    val specialWordLength: Int = 0,
    val bonusWordFound: Boolean = false,
    val isStageCompleted: Boolean = false,
    val isVocabularyExhausted: Boolean = false,
    val isLoadingStage: Boolean = false,
    val loadingMessage: String = "",
    val generationError: String? = null
) {
    // Backwards-compatible aliases for legacy references if any
    val currentLevelNumber: Int get() = currentStageNumber.toInt()
    val isLoadingLevel: Boolean get() = isLoadingStage
    val isLevelCompleted: Boolean get() = isStageCompleted
    val activeWordsCount: Int get() = 1
    val discoveredActiveWordsCount: Int get() = if (specialWordFound) 1 else 0
}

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
    data object NextStageTapped : GameUiEvent
    data object RetryStageTapped : GameUiEvent

    // Backwards-compatible event aliases
    data object NextLevelTapped : GameUiEvent
    data object RetryLevelTapped : GameUiEvent
}
