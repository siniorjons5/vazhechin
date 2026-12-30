package com.example.wordchin.presentation

import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.WordBankType
import com.example.wordchin.presentation.ui.theme.DarkModePreference

/**
 * Top-level navigation destinations inside Wordchin.
 */
enum class AppScreen {
    HOME,
    GAMEPLAY,
    SETTINGS,
    WORD_BANK,
    CONTINUE_PROMPT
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
    val selectedSlots: List<LetterItem?> = emptyList(),
    val swappingSlotIndex: Int? = null,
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
    val secondSpecialWordFound: Boolean = false,
    val secondSpecialWordLength: Int = 0,
    val secondSpecialWordText: String = "",
    val revealedSecondSpecialIndices: Set<Int> = emptySet(),
    val bonusWordFound: Boolean = false,
    val bonusWordLength: Int = 0,
    val bonusWordText: String = "",
    val isStageCompleted: Boolean = false,
    val isVocabularyExhausted: Boolean = false,
    val isLoadingStage: Boolean = false,
    val loadingMessage: String = "",
    val isStageTransitionActive: Boolean = false,
    val transitionFromStageNumber: Long = 1L,
    val transitionTargetStageNumber: Long = 1L,
    val transitionProgressPercent: Int = 0,
    val transitionPreviewLetters: List<Char> = emptyList(),
    val generationError: String? = null,
    val redHintSwapUsedInStage: Boolean = false,

    // Navigation, Audio & Hint State
    val currentScreen: AppScreen = AppScreen.HOME,
    val previousScreen: AppScreen = AppScreen.HOME,
    val gameMode: GameMode = GameMode.INFINITE,
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 1.0f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val selectedMusicTrackId: String = "random",
    val musicLoopEnabled: Boolean = false,
    val customMusicTrackName: String = "",
    val customMusicTrackPath: String = "",
    val showSoundSettingsDialog: Boolean = false,
    val hintCostCoins: Long = 0L,
    val hintsUsedInStage: Int = 0,
    val maxHintsPerStage: Int = MAX_HINTS_PER_STAGE,
    val availableHints: Int = MAX_GLOBAL_HINTS,
    val specialWordClues: List<String> = emptyList(),
    val secondSpecialWordClues: List<String> = emptyList(),
    val revealedClues: List<String> = emptyList(),
    val revealedSecondClues: List<String> = emptyList(),
    val submitErrorPulseToken: Long = 0L,
    val coinBurstToken: Long = 0L,
    val lastCoinsEarned: Long = 0L,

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
    val selectedWheelSkinId: Int = 1,
    val foundWordsBoxOpacity: Float = 0.85f,

    // Real Stats for Home Utility Dialogs & Dual Word Bank Manager
    val completedStagesCount: Long = 0L,
    val discoveredWordsCount: Int = 0,
    val totalDictionarySize: Int = 0,
    val referenceDictionarySize: Int = 0,
    val pendingWordBankSize: Int = 0,
    val activeWordBankType: WordBankType = WordBankType.PRIMARY,
    val wordBankWords: List<String> = emptyList(),
    val wordBankMetadataMap: Map<String, String> = emptyMap(),
    val deletedWordsCount: Int = 0,
    val referenceDeletedWordsCount: Int = 0,
    val isUpdatingWordBank: Boolean = false,

    // Paid New-Word Skip & Out-of-Coins Continue/Restart State
    val skipWordCostCoins: Long = 2L,
    val showSkipWordConfirmDialog: Boolean = false,
    val showInsufficientCoinsDialog: Boolean = false,

    // User Prompt to Temporarily Add Unknown Word to Unified Validation Bank
    val pendingWordToAdd: String? = null,
    val pendingWordToAddLength: Int = 0,
    val temporaryWords: List<String> = emptyList(),
    val wordBankFeedbackMessage: String? = null
) {
    // Backwards-compatible aliases for legacy references if any
    val currentLevelNumber: Int get() = currentStageNumber.toInt()
    val isLoadingLevel: Boolean get() = isLoadingStage
    val isLevelCompleted: Boolean get() = isStageCompleted
    val activeWordsCount: Int get() = if (secondSpecialWordLength > 0) 2 else 1
    val discoveredActiveWordsCount: Int get() = (if (specialWordFound) 1 else 0) + (if (secondSpecialWordFound) 1 else 0)
    val hasSecondSpecialWord: Boolean get() = secondSpecialWordLength > 0
    val allSpecialWordsFound: Boolean get() = specialWordFound && (!hasSecondSpecialWord || secondSpecialWordFound)
    val canGoPreviousStage: Boolean get() = currentStageNumber > 1L

    val hintsRemaining: Int get() = availableHints.coerceIn(0, MAX_GLOBAL_HINTS)

    companion object {
        const val TIMED_MODE_DURATION_SECONDS = 90
        const val MIN_WORD_LENGTH = 3
        const val MAX_HINTS_PER_STAGE = 2
        const val MAX_GLOBAL_HINTS = 5
        const val EYE_REST_INTERVAL_SECONDS = 20 * 60
    }
}

/**
 * UI user events emitted from Compose to ViewModel.
 */
sealed interface GameUiEvent {
    data class LetterTapped(val letterId: String) : GameUiEvent
    data class SelectedLetterTapped(val letterId: String) : GameUiEvent
    data class SelectedSlotTapped(val index: Int) : GameUiEvent
    data class SelectedSlotLongPressed(val index: Int) : GameUiEvent
    data object BackspaceTapped : GameUiEvent
    data object ClearTapped : GameUiEvent
    data object SubmitTapped : GameUiEvent
    data object HintTapped : GameUiEvent
    data object DismissFeedbackTapped : GameUiEvent
    data object NewRoundTapped : GameUiEvent
    data object NextStageTapped : GameUiEvent
    data object PreviousStageTapped : GameUiEvent
    data object RetryStageTapped : GameUiEvent
    data object RetryTimedTapped : GameUiEvent

    // Navigation & Mode Events
    data class StartMode(val mode: GameMode) : GameUiEvent
    data object OpenSettings : GameUiEvent
    data object NavigateBack : GameUiEvent
    data object GoHome : GameUiEvent
    data object ToggleSound : GameUiEvent
    data object OpenSoundSettings : GameUiEvent
    data object DismissSoundSettings : GameUiEvent
    data class SetMasterVolume(val volume: Float) : GameUiEvent
    data class SetMusicEnabled(val enabled: Boolean) : GameUiEvent
    data class SetMusicVolume(val volume: Float) : GameUiEvent
    data class SetSfxEnabled(val enabled: Boolean) : GameUiEvent
    data class SetSfxVolume(val volume: Float) : GameUiEvent
    data class SelectMusicTrack(val trackId: String) : GameUiEvent
    data class SetMusicLoopEnabled(val enabled: Boolean) : GameUiEvent
    data class ImportCustomMusicFromUri(val uriString: String) : GameUiEvent
    data object ClearCustomMusicTrack : GameUiEvent
    data object RefreshStats : GameUiEvent

    // Eye-Care & Night Theme Events
    data class SetDarkModePreference(val preference: DarkModePreference) : GameUiEvent
    data class SetEyeRestReminderEnabled(val enabled: Boolean) : GameUiEvent
    data class SetWarmFilterEnabled(val enabled: Boolean) : GameUiEvent
    data object DismissEyeRestReminder : GameUiEvent
    data class SelectWheelSkin(val skinId: Int) : GameUiEvent
    data class SetFoundWordsBoxOpacity(val opacity: Float) : GameUiEvent

    // Word Bank Manager Events (supports both Primary 16k and Reference 60k banks)
    data class OpenWordBank(val bankType: WordBankType = WordBankType.PRIMARY) : GameUiEvent
    data class DeleteWords(val words: Set<String>) : GameUiEvent
    data object RestoreDeletedWords : GameUiEvent
    data class ConfirmAddWordToBank(val targetBank: WordBankType = WordBankType.USER_PENDING) : GameUiEvent
    data object DismissAddWordToBank : GameUiEvent
    data object ClearTemporaryWords : GameUiEvent
    data class ImportWordsFromUri(val uriString: String) : GameUiEvent
    data class ImportWordsFromText(val rawText: String) : GameUiEvent
    data class ExportWordsToUri(val uriString: String, val wordsToExport: List<String>? = null) : GameUiEvent
    data object DismissWordBankMessage : GameUiEvent

    // Paid New-Word Skip & Continue/Restart Events
    data object RequestSkipWord : GameUiEvent
    data object ConfirmSkipWord : GameUiEvent
    data object DismissSkipWordDialog : GameUiEvent
    data object DismissInsufficientCoinsDialog : GameUiEvent
    data object OpenContinuePrompt : GameUiEvent
    data object ContinueGame : GameUiEvent
    data object RestartGameFromZero : GameUiEvent

    // Backwards-compatible event aliases
    data object NextLevelTapped : GameUiEvent
    data object RetryLevelTapped : GameUiEvent
}
