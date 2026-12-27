package com.example.wordchin.domain.engine

/**
 * Pluggable scoring policy interface to support custom rules, difficulty scaling,
 * or future bonus mechanics without modifying engine or UI.
 */
interface ScoringPolicy {
    /**
     * Calculates score awarded for a valid word of the given character length.
     * @param wordLength Number of letters in the valid word.
     * @param totalWordsFoundSoFar Count of valid words already submitted in the session.
     */
    fun calculateWordScore(wordLength: Int, totalWordsFoundSoFar: Int = 0): Int
}

/**
 * Standard Phase 0 provisional scoring table:
 * - 2 letters: 2 points
 * - 3 letters: 5 points
 * - 4 letters: 10 points
 * - 5 letters: 18 points
 * - 6 letters: 30 points
 * - 7 or more letters: 45 points (+15 for each letter beyond 7)
 */
class StandardScoringPolicy : ScoringPolicy {
    override fun calculateWordScore(wordLength: Int, totalWordsFoundSoFar: Int): Int {
        return when {
            wordLength < 2 -> 0
            wordLength == 2 -> 2
            wordLength == 3 -> 5
            wordLength == 4 -> 10
            wordLength == 5 -> 18
            wordLength == 6 -> 30
            wordLength == 7 -> 45
            else -> 45 + ((wordLength - 7) * 15)
        }
    }
}

/**
 * Core Score Engine responsible for calculating word scores and maintaining
 * total session scoring rules decoupled from presentation.
 */
class ScoreEngine(
    private val scoringPolicy: ScoringPolicy = StandardScoringPolicy()
) {
    /**
     * Computes the point value for a validated word.
     */
    fun calculateScore(word: String, totalWordsFoundSoFar: Int = 0): Int {
        // Exclude ZWNJ from character count for scoring so users are scored fairly on visible letters
        val letterCount = word.filter { it != '\u200C' && !it.isWhitespace() }.length
        return scoringPolicy.calculateWordScore(letterCount, totalWordsFoundSoFar)
    }
}
