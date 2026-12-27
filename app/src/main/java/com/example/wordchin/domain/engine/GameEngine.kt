package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.GameEvent
import com.example.wordchin.domain.model.GameResult
import com.example.wordchin.domain.model.GameSettings
import com.example.wordchin.domain.model.GameState
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.WordRejectionReason
import com.example.wordchin.domain.validator.WordValidationResult
import com.example.wordchin.domain.validator.WordValidator

/**
 * GameEngine is the primary domain coordinator for the Wordchin game session.
 * It manages state transitions, ensures transition validity, interacts with LetterEngine,
 * WordValidator, and ScoreEngine, and remains completely independent of Android UI.
 */
class GameEngine(
    private val letterEngine: LetterEngine = LetterEngine(),
    private val wordValidator: WordValidator,
    private val scoreEngine: ScoreEngine = ScoreEngine()
) {
    private var _currentState: GameState = GameState.Initial

    val currentState: GameState
        get() = _currentState

    /**
     * Dispatches an event to the game engine, producing a new state and returning a GameResult.
     */
    fun processEvent(event: GameEvent): GameResult {
        return when (event) {
            is GameEvent.Initialize -> handleInitialize(event.letters, event.settings)
            is GameEvent.SelectLetter -> handleSelectLetter(event.letterId)
            is GameEvent.DeselectLetter -> handleDeselectLetter(event.letterId)
            is GameEvent.DeselectLastLetter -> handleDeselectLastLetter()
            is GameEvent.ClearSelection -> handleClearSelection()
            is GameEvent.SubmitCurrentWord -> handleSubmitCurrentWord()
            is GameEvent.DismissWordFeedback -> handleDismissWordFeedback()
            is GameEvent.FinishGame -> handleFinishGame()
            is GameEvent.RestartGame -> handleRestartGame(event.letters)
        }
    }

    private fun handleInitialize(letters: List<LetterItem>, settings: GameSettings): GameResult {
        letterEngine.setPool(letters)
        val newState = GameState.Ready(
            availableLetters = letterEngine.getAvailableLetters(),
            settings = settings
        )
        _currentState = newState
        return GameResult.Success(newState)
    }

    private fun handleSelectLetter(letterId: String): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot select letters in current state: ${_currentState::class.simpleName}"
        )

        val selected = letterEngine.selectLetter(letterId)
        if (!selected) {
            return GameResult.InvalidAction(
                _currentState,
                "Letter instance $letterId could not be selected (already selected or invalid ID)."
            )
        }

        val updated = playingState.copy(
            selectedLetters = letterEngine.getSelectedLetters()
        )
        _currentState = updated
        return GameResult.Success(updated)
    }

    private fun handleDeselectLetter(letterId: String): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot deselect letters in current state: ${_currentState::class.simpleName}"
        )

        val removed = letterEngine.removeSelectedLetter(letterId)
        if (!removed) {
            return GameResult.InvalidAction(
                _currentState,
                "Letter instance $letterId was not currently selected."
            )
        }

        val updated = playingState.copy(
            selectedLetters = letterEngine.getSelectedLetters()
        )
        _currentState = updated
        return GameResult.Success(updated)
    }

    private fun handleDeselectLastLetter(): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot deselect in current state: ${_currentState::class.simpleName}"
        )

        val removed = letterEngine.removeLastSelectedLetter()
        if (removed == null) {
            return GameResult.InvalidAction(_currentState, "No letters currently selected to remove.")
        }

        val updated = playingState.copy(
            selectedLetters = letterEngine.getSelectedLetters()
        )
        _currentState = updated
        return GameResult.Success(updated)
    }

    private fun handleClearSelection(): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot clear selection in current state: ${_currentState::class.simpleName}"
        )

        letterEngine.clearSelection()
        val updated = playingState.copy(
            selectedLetters = letterEngine.getSelectedLetters()
        )
        _currentState = updated
        return GameResult.Success(updated)
    }

    private fun handleSubmitCurrentWord(): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot submit words in current state: ${_currentState::class.simpleName}"
        )

        val rawWord = letterEngine.getSelectedWord()
        if (rawWord.isEmpty()) {
            return GameResult.InvalidAction(_currentState, "No letters selected to submit.")
        }

        // Enter validating state
        val validatingState = GameState.Validating(
            playingState = playingState,
            candidateWord = rawWord
        )
        _currentState = validatingState

        val existingWords = playingState.foundWords.map { it.word }.toSet()
        val validationResult = wordValidator.validate(rawWord, existingWords)

        return when (validationResult) {
            is WordValidationResult.Valid -> {
                val points = scoreEngine.calculateScore(
                    validationResult.normalizedWord,
                    playingState.foundWords.size
                )
                val newFoundWord = FoundWord(
                    word = validationResult.normalizedWord,
                    score = points
                )
                letterEngine.clearSelection()

                val updatedPlaying = playingState.copy(
                    selectedLetters = emptyList(),
                    foundWords = listOf(newFoundWord) + playingState.foundWords,
                    totalScore = playingState.totalScore + points
                )

                val acceptedState = GameState.WordAccepted(
                    playingState = updatedPlaying,
                    word = validationResult.normalizedWord,
                    pointsAwarded = points,
                    message = "واژه «${validationResult.normalizedWord}» پذیرفته شد! (+$points امتیاز)"
                )
                _currentState = acceptedState
                GameResult.Success(acceptedState)
            }

            is WordValidationResult.Duplicate -> {
                val rejectedState = GameState.WordRejected(
                    playingState = playingState,
                    word = validationResult.normalizedWord,
                    reason = WordRejectionReason.DUPLICATE,
                    message = "واژه «${validationResult.normalizedWord}» قبلاً ثبت شده است."
                )
                _currentState = rejectedState
                GameResult.Success(rejectedState)
            }

            is WordValidationResult.TooShort -> {
                val rejectedState = GameState.WordRejected(
                    playingState = playingState,
                    word = rawWord,
                    reason = WordRejectionReason.TOO_SHORT,
                    message = "طول واژه باید حداقل ${validationResult.minLength} حرف باشد."
                )
                _currentState = rejectedState
                GameResult.Success(rejectedState)
            }

            is WordValidationResult.NotFoundInDictionary -> {
                val rejectedState = GameState.WordRejected(
                    playingState = playingState,
                    word = validationResult.normalizedWord,
                    reason = WordRejectionReason.NOT_IN_DICTIONARY,
                    message = "واژه «${validationResult.normalizedWord}» در واژه‌نامه تستی یافت نشد."
                )
                _currentState = rejectedState
                GameResult.Success(rejectedState)
            }

            is WordValidationResult.InvalidCharacters -> {
                val rejectedState = GameState.WordRejected(
                    playingState = playingState,
                    word = validationResult.word,
                    reason = WordRejectionReason.INVALID_CHARACTERS,
                    message = "واژه دارای نویسه‌های نامعتبر است."
                )
                _currentState = rejectedState
                GameResult.Success(rejectedState)
            }
        }
    }

    private fun handleDismissWordFeedback(): GameResult {
        return when (val state = _currentState) {
            is GameState.WordAccepted -> {
                _currentState = state.playingState
                GameResult.Success(state.playingState)
            }
            is GameState.WordRejected -> {
                _currentState = state.playingState
                GameResult.Success(state.playingState)
            }
            else -> GameResult.InvalidAction(_currentState, "No word feedback banner active to dismiss.")
        }
    }

    private fun handleFinishGame(): GameResult {
        val playingState = resolveToPlayingState() ?: return GameResult.InvalidAction(
            _currentState,
            "Cannot finish game from state: ${_currentState::class.simpleName}"
        )

        val finishedState = GameState.Finished(
            finalScore = playingState.totalScore,
            foundWords = playingState.foundWords,
            totalWordsCount = playingState.foundWords.size,
            summary = "دور بازی به پایان رسید. امتیاز نهایی: ${playingState.totalScore}"
        )
        _currentState = finishedState
        return GameResult.Success(finishedState)
    }

    private fun handleRestartGame(letters: List<LetterItem>): GameResult {
        letterEngine.setPool(letters)
        val ready = GameState.Ready(
            availableLetters = letterEngine.getAvailableLetters(),
            settings = when (val s = _currentState) {
                is GameState.Ready -> s.settings
                is GameState.Playing -> s.settings
                is GameState.WordAccepted -> s.playingState.settings
                is GameState.WordRejected -> s.playingState.settings
                else -> GameSettings()
            }
        )
        _currentState = ready
        return GameResult.Success(ready)
    }

    /**
     * Resolves the current state to an active Playing state.
     * Transitions Ready -> Playing on first interaction.
     * Dismisses WordAccepted/WordRejected and returns the underlying Playing state.
     */
    private fun resolveToPlayingState(): GameState.Playing? {
        return when (val state = _currentState) {
            is GameState.Ready -> {
                GameState.Playing(
                    availableLetters = state.availableLetters,
                    selectedLetters = emptyList(),
                    foundWords = emptyList(),
                    totalScore = 0,
                    settings = state.settings
                )
            }
            is GameState.Playing -> state
            is GameState.WordAccepted -> state.playingState
            is GameState.WordRejected -> state.playingState
            else -> null
        }
    }
}
