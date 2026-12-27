package com.example.wordchin.presentation

import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.presentation.ui.theme.DarkModePreference

/**
 * Top-level navigation destinations inside Wordchin.
 */
enum class AppScreen {
    HOME,
    GAMEPLAY,
    SETTINGS
}

/**
 * Playable modes accessible from the Home screen.
 */
enum class GameMode {
    INFINITE,
    TIMED,
    DUEL
}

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
 * Reactive, immutable state model driving the Wordchin Home, Gameplay, and Settings UI.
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
    val specialWordText: String = "",
    val revealedSpecialIndices: Set<Int> = emptySet(),
    val bonusWordFound: Boolean = false,
    val bonusWordLength: Int = 0,
    val bonusWordText: String = "",
    val isStageCompleted: Boolean = false,
    val isVocabularyExhausted: Boolean = false,
    val isLoadingStage: Boolean = false,
    val loadingMessage: String = "",
    val generationError: String? = null,

    // Navigation, Audio & Hint State
    val currentScreen: AppScreen = AppScreen.HOME,
    val previousScreen: AppScreen = AppScreen.HOME,
    val gameMode: GameMode = GameMode.INFINITE,
    val soundEnabled: Boolean = true,
    val hintCostCoins: Long = 0L,
    val hintsUsedInStage: Int = 0,
    val maxHintsPerStage: Int = MAX_HINTS_PER_STAGE,

    // Timer State (used for live elapsed time in Infinite/Duel and countdown in Timed)
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int = TIMED_MODE_DURATION_SECONDS,
    val isTimeUp: Boolean = false,

    // Local 2-Player Pass-and-Play Duel State
    val duelActivePlayer: Int = 1,
    val duelPlayer1Score: Long = 0L,
    val duelPlayer2Score: Long = 0L,

    // Eye-Care & Night Theme State
    val darkModePreference: DarkModePreference = DarkModePreference.AUTO,
    val eyeRestReminderEnabled: Boolean = true,
    val warmFilterEnabled: Boolean = true,
    val showEyeRestReminder: Boolean = false,
    val eyeRestTriggerCount: Int = 0,

    // Real Stats for Home Utility Dialogs
    val completedStagesCount: Long = 0L,
    val discoveredWordsCount: Int = 0,
    val totalDictionarySize: Int = 0
) {
    // Backwards-compatible aliases for legacy references if any
    val currentLevelNumber: Int get() = currentStageNumber.toInt()
    val isLoadingLevel: Boolean get() = isLoadingStage
    val isLevelCompleted: Boolean get() = isStageCompleted
    val activeWordsCount: Int get() = 1
    val discoveredActiveWordsCount: Int get() = if (specialWordFound) 1 else 0

    val hintsRemaining: Int get() = (maxHintsPerStage - hintsUsedInStage).coerceAtLeast(0)

    companion object {
        const val TIMED_MODE_DURATION_SECONDS = 90
        const val MIN_WORD_LENGTH = 3
        const val MAX_HINTS_PER_STAGE = 2
        const val EYE_REST_INTERVAL_SECONDS = 20 * 60
    }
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
    data object HintTapped : GameUiEvent
    data object DismissFeedbackTapped : GameUiEvent
    data object NewRoundTapped : GameUiEvent
    data object NextStageTapped : GameUiEvent
    data object RetryStageTapped : GameUiEvent
    data object RetryTimedTapped : GameUiEvent

    // Navigation & Mode Events
    data class StartMode(val mode: GameMode) : GameUiEvent
    data object OpenSettings : GameUiEvent
    data object NavigateBack : GameUiEvent
    data object GoHome : GameUiEvent
    data object ToggleSound : GameUiEvent
    data object RefreshStats : GameUiEvent

    // Eye-Care & Night Theme Events
    data class SetDarkModePreference(val preference: DarkModePreference) : GameUiEvent
    data class SetEyeRestReminderEnabled(val enabled: Boolean) : GameUiEvent
    data class SetWarmFilterEnabled(val enabled: Boolean) : GameUiEvent
    data object DismissEyeRestReminder : GameUiEvent

    // Backwards-compatible event aliases
    data object NextLevelTapped : GameUiEvent
    data object RetryLevelTapped : GameUiEvent
}
