package com.example.wordchin.domain

import com.example.wordchin.domain.engine.ScoreEngine
import com.example.wordchin.domain.engine.StandardScoringPolicy
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ScoreEngineTest {

    private lateinit var scoreEngine: ScoreEngine

    @Before
    fun setUp() {
        scoreEngine = ScoreEngine(StandardScoringPolicy())
    }

    @Test
    fun testScoreCalculationByWordLength() {
        // Provisional Scoring Table:
        // 2 letters: 2 points
        // 3 letters: 5 points
        // 4 letters: 10 points
        // 5 letters: 18 points
        // 6 letters: 30 points
        // 7 letters: 45 points
        // 8 letters: 60 points (+15 per letter beyond 7)

        assertEquals(0, scoreEngine.calculateScore("ا"))
        assertEquals(2, scoreEngine.calculateScore("آب")) // 2 letters
        assertEquals(5, scoreEngine.calculateScore("سخن")) // 3 letters
        assertEquals(10, scoreEngine.calculateScore("کتاب")) // 4 letters
        assertEquals(18, scoreEngine.calculateScore("ستاره")) // 5 letters
        assertEquals(30, scoreEngine.calculateScore("گلستان")) // 6 letters
        assertEquals(45, scoreEngine.calculateScore("تابستان")) // 7 letters
        assertEquals(60, scoreEngine.calculateScore("امیدواری")) // 8 letters
        assertEquals(75, scoreEngine.calculateScore("سپاسگزاری")) // 9 letters
    }

    @Test
    fun testZwnjDoesNotInflateLetterCountScore() {
        // "واژه‌چین": letters are و، ا، ژ، ه، چ، ی، ن -> 7 letters + 1 ZWNJ
        // Score should be evaluated on the 7 actual letters (45 points)
        val score = scoreEngine.calculateScore("واژه‌چین")
        assertEquals(45, score)
    }
}
