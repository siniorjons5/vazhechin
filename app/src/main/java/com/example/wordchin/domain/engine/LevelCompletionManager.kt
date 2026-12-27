package com.example.wordchin.domain.engine

import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.LevelRepository
import com.example.wordchin.domain.validator.PersianNormalizer

sealed interface WordDiscoveryInLevelResult {
    data class ActiveWordFound(
        val word: String,
        val pointsAwarded: Int,
        val remainingActiveCount: Int,
        val isLevelCompleted: Boolean
    ) : WordDiscoveryInLevelResult

    data class AlreadyDiscoveredInLevel(val word: String) : WordDiscoveryInLevelResult
    data class ReservedWordFound(val word: String) : WordDiscoveryInLevelResult
    data class NotAssignedToLevel(val word: String) : WordDiscoveryInLevelResult
}

/**
 * Manages level progression, active word discovery verification,
 * and level completion lifecycle.
 */
class LevelCompletionManager(
    private val levelRepository: LevelRepository,
    private val lifecycleManager: VocabularyLifecycleManager,
    private val scoreEngine: ScoreEngine = ScoreEngine()
) {

    /**
     * Processes a validated Persian word against active level vocabulary.
     */
    suspend fun processWordDiscovery(
        levelId: Long,
        candidateWord: String
    ): WordDiscoveryInLevelResult {
        val cleanWord = PersianNormalizer.normalize(candidateWord)
        val levelWords = levelRepository.getLevelWords(levelId)

        val targetWord = levelWords.firstOrNull { it.normalizedWord == cleanWord }
            ?: return WordDiscoveryInLevelResult.NotAssignedToLevel(cleanWord)

        if (!targetWord.isActive) {
            // It's a valid 30% reserved word; reserved words remain available for future levels
            return WordDiscoveryInLevelResult.ReservedWordFound(cleanWord)
        }

        if (targetWord.isDiscovered) {
            return WordDiscoveryInLevelResult.AlreadyDiscoveredInLevel(cleanWord)
        }

        // 1. Mark word as discovered in this level
        levelRepository.markWordDiscovered(levelId, cleanWord)

        // 2. Calculate score
        val wordScore = scoreEngine.calculateScore(cleanWord)
        val level = levelRepository.getLevel(levelId)
        val currentScore = (level?.scoreEarned ?: 0) + wordScore
        levelRepository.updateLevelScore(levelId, currentScore)

        // 3. Check remaining active words
        val activeWords = levelRepository.getActiveWordsForLevel(levelId)
        val updatedLevelWords = levelRepository.getLevelWords(levelId)
        val remainingActive = updatedLevelWords.filter { it.isActive && !it.isDiscovered }

        val isCompleted = remainingActive.isEmpty()
        if (isCompleted) {
            // Level completed!
            // 1. Mark active words as DISCOVERED in lifecycle database
            lifecycleManager.markWordsDiscovered(activeWords)
            // 2. Mark level completed in level repository
            levelRepository.completeLevel(levelId, currentScore)
        }

        return WordDiscoveryInLevelResult.ActiveWordFound(
            word = cleanWord,
            pointsAwarded = wordScore,
            remainingActiveCount = remainingActive.size,
            isLevelCompleted = isCompleted
        )
    }

    /**
     * Recovers vocabulary if a level is cancelled or abandoned.
     * Returns undiscovered ACTIVE words back to AVAILABLE.
     */
    suspend fun abandonLevel(levelId: Long) {
        lifecycleManager.returnActiveWordsToAvailable(levelId)
    }
}
