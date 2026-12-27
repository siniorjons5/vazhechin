package com.example.wordchin.domain.engine

/**
 * Policy contract determining letter count and generation parameters per level.
 *
 * Requirements:
 * - More letters in early levels, progressively fewer letters in later levels.
 * - Not hardcoded; independently configurable and testable.
 * - Standard 70% active word quota ratio.
 */
interface LevelDifficultyPolicy {
    fun getLetterCount(levelNumber: Int): Int
    fun getMinEligibleWords(levelNumber: Int): Int = 3
    fun getActiveWordQuotaRatio(): Double = 0.70
}

/**
 * Standard progression difficulty policy:
 * - Levels 1–5: 8 letters (richer scoring and word opportunities for beginners)
 * - Levels 6–15: 7 letters
 * - Levels 16+: 6 letters
 */
class StandardLevelDifficultyPolicy(
    private val earlyLetterCount: Int = 8,
    private val midLetterCount: Int = 7,
    private val advancedLetterCount: Int = 6,
    private val earlyCutoff: Int = 5,
    private val midCutoff: Int = 15
) : LevelDifficultyPolicy {

    override fun getLetterCount(levelNumber: Int): Int {
        return when {
            levelNumber <= earlyCutoff -> earlyLetterCount
            levelNumber <= midCutoff -> midLetterCount
            else -> advancedLetterCount
        }
    }
}
