package com.example.wordchin.domain.model

/**
 * Domain representations of game state, transitions, events, and results.
 * Pure Kotlin — completely decoupled from Android UI classes.
 */

data class FoundWord(
    val word: String,
    val score: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val role: WordRole = WordRole.REGULAR
) {
    constructor(word: String, score: Int, timestamp: Long = System.currentTimeMillis()) :
        this(word, score.toLong(), timestamp, WordRole.REGULAR)
}

enum class WordRejectionReason {
    NOT_IN_DICTIONARY,
    DUPLICATE,
    TOO_SHORT,
    INVALID_CHARACTERS
}

data class GameSettings(
    val minWordLength: Int = 2,
    val maxLettersPool: Int = 12,
    val allowClear: Boolean = true,
    val roundDurationSeconds: Int? = null
)

/**
 * Immutable GameState hierarchy representing finite states of the game.
 * Designed to make invalid state transitions difficult.
 */
sealed interface GameState {
    /** Initial state before letters or settings are configured. */
    data object Initial : GameState

    /** Ready state: letters are loaded into the pool, game is ready to begin. */
    data class Ready(
        val availableLetters: List<LetterItem>,
        val settings: GameSettings = GameSettings()
    ) : GameState

    /** Playing state: player is actively interacting with letters and finding words. */
    data class Playing(
        val availableLetters: List<LetterItem>,
        val selectedLetters: List<LetterItem>,
        val foundWords: List<FoundWord>,
        val totalScore: Int,
        val settings: GameSettings = GameSettings()
    ) : GameState

    /** Word validation state: word submission is in-flight for validation. */
    data class Validating(
        val playingState: Playing,
        val candidateWord: String
    ) : GameState

    /** Word accepted state: submitted word was validated, points awarded. */
    data class WordAccepted(
        val playingState: Playing,
        val word: String,
        val pointsAwarded: Int,
        val message: String
    ) : GameState

    /** Word rejected state: submitted word failed validation. */
    data class WordRejected(
        val playingState: Playing,
        val word: String,
        val reason: WordRejectionReason,
        val message: String
    ) : GameState

    /** Game finished state: round is ended. */
    data class Finished(
        val finalScore: Int,
        val foundWords: List<FoundWord>,
        val totalWordsCount: Int,
        val summary: String
    ) : GameState
}

/**
 * Domain events dispatchable to GameEngine.
 */
sealed interface GameEvent {
    data class Initialize(
        val letters: List<LetterItem>,
        val settings: GameSettings = GameSettings()
    ) : GameEvent

    data class SelectLetter(val letterId: String) : GameEvent
    data class DeselectLetter(val letterId: String) : GameEvent
    data object DeselectLastLetter : GameEvent
    data object ClearSelection : GameEvent
    data object SubmitCurrentWord : GameEvent
    data object DismissWordFeedback : GameEvent
    data object FinishGame : GameEvent
    data class RestartGame(val letters: List<LetterItem>) : GameEvent
}

/**
 * Result returned by GameEngine after processing an event.
 */
sealed interface GameResult {
    data class Success(val newState: GameState, val message: String? = null) : GameResult
    data class InvalidAction(val currentState: GameState, val reason: String) : GameResult
}
