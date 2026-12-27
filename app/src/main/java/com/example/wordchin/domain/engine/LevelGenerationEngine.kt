package com.example.wordchin.domain.engine

import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.LevelRepository
import com.example.wordchin.domain.model.LevelGenerationFailure
import com.example.wordchin.domain.model.LevelGenerationResult
import java.util.Random
import kotlin.math.ceil

/**
 * Intelligent Level Generation Engine for Wordchin.
 *
 * Implements the exact 11-step generation algorithm:
 * 1. Generate random letter collection.
 * 2. Find all valid dictionary words constructible from letters.
 * 3. Remove words already marked as DISCOVERED.
 * 4. Calculate remaining eligible word count.
 * 5. Reject candidate if eligible words < 3.
 * 6. Calculate active word quota: ceil(eligibleCount * 0.70).
 * 7. Randomly select activeWordCount words from eligible candidates.
 * 8. Mark selected words as ACTIVE.
 * 9. Keep unselected eligible words as AVAILABLE.
 * 10. Persist the generated level and vocabulary assignments.
 * 11. Report level is ready only after successful persistence.
 */
class LevelGenerationEngine(
    private val letterGenerator: LetterGenerator,
    private val discoveryEngine: WordDiscoveryEngine,
    private val lifecycleManager: VocabularyLifecycleManager,
    private val levelRepository: LevelRepository,
    private val difficultyPolicy: LevelDifficultyPolicy = StandardLevelDifficultyPolicy(),
    private val random: Random = Random(),
    private val maxAttempts: Int = 50
) {

    /**
     * Calculates the 70% active quota using ceiling calculation.
     * Examples:
     * - 3 eligible -> 3 active
     * - 4 eligible -> 3 active
     * - 10 eligible -> 7 active
     * - 11 eligible -> 8 active
     */
    fun calculateActiveQuota(eligibleCount: Int, ratio: Double = 0.70): Int {
        if (eligibleCount <= 0) return 0
        return ceil(eligibleCount * ratio).toInt()
    }

    /**
     * Generates and persists the next game level.
     */
    suspend fun generateLevel(levelNumber: Int): LevelGenerationResult {
        val letterCount = difficultyPolicy.getLetterCount(levelNumber)
        val minEligibleWords = difficultyPolicy.getMinEligibleWords(levelNumber)
        val quotaRatio = difficultyPolicy.getActiveWordQuotaRatio()

        val discoveredWords = lifecycleManager.getDiscoveredWords()
        val activeWordsAcrossLevels = lifecycleManager.getActiveWords()

        var attempts = 0
        while (attempts < maxAttempts) {
            attempts++

            // STEP 1: Generate candidate random letter collection
            val candidateLetters = letterGenerator.generateLetterCollection(letterCount)

            // STEP 2 & 3: Find valid constructible dictionary words excluding DISCOVERED words
            val constructibleWords = discoveryEngine.findConstructibleWords(
                letters = candidateLetters,
                discoveredWords = discoveredWords
            )

            // Also exclude words currently ACTIVE in another unfinished level if any
            val eligibleWords = constructibleWords.filterNot { activeWordsAcrossLevels.contains(it) }

            // STEP 4 & 5: Check minimum eligible word threshold
            if (eligibleWords.size < minEligibleWords) {
                // Reject candidate and retry
                continue
            }

            // STEP 6: Calculate active word quota (ceil(eligibleCount * 0.70))
            val activeWordCount = calculateActiveQuota(eligibleWords.size, quotaRatio)
            val reservedWordCount = eligibleWords.size - activeWordCount

            // STEP 7: Randomly select activeWordCount words
            val shuffledEligible = eligibleWords.shuffled(random)
            val selectedActiveWords = shuffledEligible.take(activeWordCount)
            val reservedWords = shuffledEligible.drop(activeWordCount) // Remaining 30%

            // STEP 8 & 9 & 10: Persist level and vocabulary assignments in database
            val lettersRaw = candidateLetters.joinToString("") { it.char.toString() }
            val levelEntity = LevelEntity(
                levelNumber = levelNumber,
                lettersRaw = lettersRaw,
                totalEligibleWordsCount = eligibleWords.size,
                activeQuotaCount = activeWordCount,
                reservedWordsCount = reservedWordCount,
                scoreEarned = 0,
                isCompleted = false
            )

            return try {
                val persistedLevelId = levelRepository.saveLevelWithWords(
                    level = levelEntity,
                    activeWords = selectedActiveWords,
                    reservedWords = reservedWords
                )

                // Mark selected words as ACTIVE in lifecycle database
                lifecycleManager.markWordsActive(persistedLevelId, selectedActiveWords)

                // STEP 11: Only after successful persistence, report level ready
                LevelGenerationResult.Success(
                    levelId = persistedLevelId,
                    levelNumber = levelNumber,
                    letters = candidateLetters,
                    activeWords = selectedActiveWords,
                    reservedWords = reservedWords,
                    totalEligibleCount = eligibleWords.size,
                    activeQuotaCount = activeWordCount
                )
            } catch (e: Exception) {
                LevelGenerationResult.Failure(
                    reason = LevelGenerationFailure.DATABASE_ERROR,
                    attemptsCount = attempts,
                    diagnosticInfo = "Database persistence failed: ${e.message}"
                )
            }
        }

        return LevelGenerationResult.Failure(
            reason = LevelGenerationFailure.EXCEEDED_MAX_ATTEMPTS,
            attemptsCount = attempts,
            diagnosticInfo = "Could not generate a candidate letter pool with at least $minEligibleWords eligible words after $attempts attempts."
        )
    }
}
