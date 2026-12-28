package com.example.wordchin.domain.engine

import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.domain.validator.PersianNormalizer

sealed interface WordDiscoveryInStageResult {
    data class WordDiscovered(
        val word: String,
        val role: WordRole,
        val rewardAwarded: Long,
        val totalStageScore: Long,
        val isSpecialWord: Boolean,
        val isStageNowCompleted: Boolean = isSpecialWord
    ) : WordDiscoveryInStageResult

    data class AlreadyDiscoveredInStage(val word: String) : WordDiscoveryInStageResult
    data class PreviouslyDiscovered(val word: String) : WordDiscoveryInStageResult
    data class NotInStage(val word: String) : WordDiscoveryInStageResult
}

/**
 * Manages word submission, stage completion triggering via Special Word,
 * and vocabulary lifecycle recovery for undiscovered words.
 */
class StageCompletionManager(
    private val stageRepository: StageRepository,
    private val lifecycleManager: VocabularyLifecycleManager,
    private val rewardPolicy: StageRewardPolicy = StandardStageRewardPolicy()
) {

    /**
     * Processes word submission against the current stage.
     * When the Special Word is found, immediately calculates reward and completes the stage!
     */
    suspend fun processWordDiscovery(
        stageId: Long,
        candidateWord: String
    ): WordDiscoveryInStageResult {
        val cleanWord = PersianNormalizer.normalize(candidateWord)
        val stage = stageRepository.getStage(stageId)
            ?: return WordDiscoveryInStageResult.NotInStage(cleanWord)

        val stageWord = stageRepository.getStageWord(stageId, cleanWord)
            ?: return WordDiscoveryInStageResult.NotInStage(cleanWord)

        if (stageWord.isDiscovered) {
            return WordDiscoveryInStageResult.AlreadyDiscoveredInStage(cleanWord)
        }

        // Check if already discovered globally across past stages
        // Special words explicitly assigned to the current stage (including recycled ones after length exhaustion)
        // must always remain completable.
        if (stageWord.wordRole != WordRole.SPECIAL && lifecycleManager.getDiscoveredWords().contains(cleanWord)) {
            return WordDiscoveryInStageResult.PreviouslyDiscovered(cleanWord)
        }

        // Calculate safe reward based on word role and stage number
        val reward = rewardPolicy.calculateWordReward(stage.stageNumber, stageWord.wordRole)

        // Update word discovery status
        stageRepository.markWordDiscovered(stageId, cleanWord, reward)
        val newStageScore = stage.scoreEarned + reward
        stageRepository.updateStageScore(stageId, newStageScore)

        // Mark discovered in persistent vocabulary lifecycle
        lifecycleManager.markWordsDiscovered(listOf(cleanWord))

        val isSpecial = stageWord.wordRole == WordRole.SPECIAL
        val isStageNowCompleted = if (isSpecial) {
            val allSpecialWords = stageRepository.getStageWords(stageId)
                .filter { it.wordRole == WordRole.SPECIAL }
            val allFound = allSpecialWords.isNotEmpty() && allSpecialWords.all { it.isDiscovered }
            if (allFound) {
                completeStage(stageId, newStageScore)
            }
            allFound
        } else {
            false
        }

        return WordDiscoveryInStageResult.WordDiscovered(
            word = cleanWord,
            role = stageWord.wordRole,
            rewardAwarded = reward,
            totalStageScore = newStageScore,
            isSpecialWord = isSpecial,
            isStageNowCompleted = isStageNowCompleted
        )
    }

    /**
     * Idempotently completes the stage.
     * Guaranteed not to duplicate rewards if executed repeatedly.
     * Returns all undiscovered active words back to the AVAILABLE state.
     */
    suspend fun completeStage(stageId: Long, finalScore: Long) {
        val stage = stageRepository.getStage(stageId) ?: return
        if (stage.isCompleted) {
            // Idempotent: already completed, avoid re-processing
            return
        }

        stageRepository.completeStage(stageId, finalScore)

        // Undiscovered active words return to AVAILABLE for future stages
        lifecycleManager.returnActiveWordsToAvailable(stageId)
    }

    suspend fun abandonStage(stageId: Long) {
        lifecycleManager.returnActiveWordsToAvailable(stageId)
    }
}
