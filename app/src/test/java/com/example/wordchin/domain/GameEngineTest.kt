package com.example.wordchin.domain

import com.example.wordchin.data.dictionary.TestPersianDictionary
import com.example.wordchin.domain.engine.GameEngine
import com.example.wordchin.domain.engine.LetterEngine
import com.example.wordchin.domain.engine.ScoreEngine
import com.example.wordchin.domain.model.GameEvent
import com.example.wordchin.domain.model.GameResult
import com.example.wordchin.domain.model.GameState
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.WordRejectionReason
import com.example.wordchin.domain.validator.DictionaryWordValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GameEngineTest {

    private lateinit var gameEngine: GameEngine
    private lateinit var letterEngine: LetterEngine
    private lateinit var dictionary: TestPersianDictionary

    @Before
    fun setUp() {
        letterEngine = LetterEngine()
        dictionary = TestPersianDictionary(
            setOf("واژه", "چین", "واژه‌چین", "آب", "باد", "دست")
        )
        val wordValidator = DictionaryWordValidator(dictionary)
        val scoreEngine = ScoreEngine()
        gameEngine = GameEngine(letterEngine, wordValidator, scoreEngine)
    }

    @Test
    fun testCompleteValidWordSubmissionCUJ() {
        // 1. Initialize
        val letters = listOf(
            LetterItem(id = "l1", char = 'و'),
            LetterItem(id = "l2", char = 'ا'),
            LetterItem(id = "l3", char = 'ژ'),
            LetterItem(id = "l4", char = 'ه')
        )
        val initResult = gameEngine.processEvent(GameEvent.Initialize(letters))
        assertTrue(initResult is GameResult.Success)
        assertTrue(gameEngine.currentState is GameState.Ready)

        // 2. Select letters to form "واژه"
        gameEngine.processEvent(GameEvent.SelectLetter("l1"))
        assertTrue(gameEngine.currentState is GameState.Playing)
        gameEngine.processEvent(GameEvent.SelectLetter("l2"))
        gameEngine.processEvent(GameEvent.SelectLetter("l3"))
        gameEngine.processEvent(GameEvent.SelectLetter("l4"))

        val playingState = gameEngine.currentState as GameState.Playing
        assertEquals(4, playingState.selectedLetters.size)

        // 3. Submit valid word
        val submitResult = gameEngine.processEvent(GameEvent.SubmitCurrentWord)
        assertTrue(submitResult is GameResult.Success)
        assertTrue("State must transition to WordAccepted", gameEngine.currentState is GameState.WordAccepted)

        val accepted = gameEngine.currentState as GameState.WordAccepted
        assertEquals("واژه", accepted.word)
        assertEquals(10, accepted.pointsAwarded) // 4 letters = 10 pts
        assertEquals(10, accepted.playingState.totalScore)
        assertEquals(1, accepted.playingState.foundWords.size)
        assertTrue("Letter selection must be cleared upon acceptance", accepted.playingState.selectedLetters.isEmpty())

        // 4. Try submitting the exact same word again -> must be rejected as duplicate
        gameEngine.processEvent(GameEvent.SelectLetter("l1"))
        gameEngine.processEvent(GameEvent.SelectLetter("l2"))
        gameEngine.processEvent(GameEvent.SelectLetter("l3"))
        gameEngine.processEvent(GameEvent.SelectLetter("l4"))

        val dupResult = gameEngine.processEvent(GameEvent.SubmitCurrentWord)
        assertTrue(dupResult is GameResult.Success)
        assertTrue("State must transition to WordRejected", gameEngine.currentState is GameState.WordRejected)
        val rejected = gameEngine.currentState as GameState.WordRejected
        assertEquals(WordRejectionReason.DUPLICATE, rejected.reason)
    }

    @Test
    fun testInvalidWordRejectionAndLetterRetention() {
        val letters = listOf(
            LetterItem(id = "l1", char = 'و'),
            LetterItem(id = "l2", char = 'ژ'),
            LetterItem(id = "l3", char = 'ه')
        )
        gameEngine.processEvent(GameEvent.Initialize(letters))
        gameEngine.processEvent(GameEvent.SelectLetter("l1"))
        gameEngine.processEvent(GameEvent.SelectLetter("l2"))
        gameEngine.processEvent(GameEvent.SelectLetter("l3"))

        // 3-letter word "وژه" not in dictionary
        gameEngine.processEvent(GameEvent.SubmitCurrentWord)
        assertTrue(gameEngine.currentState is GameState.WordRejected)
        val rejected = gameEngine.currentState as GameState.WordRejected
        assertEquals(WordRejectionReason.NOT_IN_DICTIONARY, rejected.reason)

        // User can still clear or backspace to edit the selection in domain engine
        gameEngine.processEvent(GameEvent.DeselectLastLetter)
        val currentPlaying = gameEngine.currentState as GameState.Playing
        assertEquals(2, currentPlaying.selectedLetters.size)
        assertEquals('و', currentPlaying.selectedLetters.first().char)
    }

    @Test
    fun testCannotSubmitEmptyWord() {
        val letters = listOf(LetterItem(id = "l1", char = 'ا'))
        gameEngine.processEvent(GameEvent.Initialize(letters))

        val result = gameEngine.processEvent(GameEvent.SubmitCurrentWord)
        assertTrue(result is GameResult.InvalidAction)
    }

    @Test
    fun testFinishGameTransition() {
        val letters = listOf(LetterItem(id = "l1", char = 'ا'))
        gameEngine.processEvent(GameEvent.Initialize(letters))
        gameEngine.processEvent(GameEvent.SelectLetter("l1"))

        val finishResult = gameEngine.processEvent(GameEvent.FinishGame)
        assertTrue(finishResult is GameResult.Success)
        assertTrue(gameEngine.currentState is GameState.Finished)

        // In finished state, letter selection should be blocked
        val invalidSelect = gameEngine.processEvent(GameEvent.SelectLetter("l1"))
        assertTrue(invalidSelect is GameResult.InvalidAction)
    }
}
