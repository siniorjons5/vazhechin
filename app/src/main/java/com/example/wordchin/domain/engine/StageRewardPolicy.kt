package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.WordRole

/**
 * Stage-dependent dynamic reward policy.
 *
 * Requirements:
 * - Every REGULAR word awards 1 coin throughout the entire game.
 * - Stage-to-stage progression reward (awarded upon completing a stage):
 *   Stages  1..10 -> 10 coins
 *   Stages 11..20 -> 15 coins
 *   Stages 21..30 -> 20 coins
 *   (+5 coins for each subsequent 10-stage tier, no upper ceiling)
 * - Safe calculation using Long to prevent 32-bit Integer overflow.
 */
interface StageRewardPolicy {
    fun calculateBaseReward(stageNumber: Long): Long
    fun calculateWordReward(stageNumber: Long, role: WordRole, wordLength: Int = 3): Long
    fun calculateSpecialWordReward(stageNumber: Long): Long
    fun calculateStageCompletionReward(stageNumber: Long): Long
}

class StandardStageRewardPolicy(
    private val baseStageCompletionReward: Long = 10L,
    private val stageTierStepReward: Long = 5L
) : StageRewardPolicy {

    override fun calculateBaseReward(stageNumber: Long): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        return calculateRegularRewardForLength(3)
    }

    override fun calculateStageCompletionReward(stageNumber: Long): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        val tierIndex = (stageNumber - 1L) / 10L
        return baseStageCompletionReward + (tierIndex * stageTierStepReward)
    }

    override fun calculateSpecialWordReward(stageNumber: Long): Long {
        return calculateStageCompletionReward(stageNumber)
    }

    override fun calculateWordReward(stageNumber: Long, role: WordRole, wordLength: Int): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        val baseForLength = calculateRegularRewardForLength(wordLength)
        return when (role) {
            WordRole.REGULAR -> baseForLength
            WordRole.BONUS -> baseForLength * 2L
            WordRole.SPECIAL -> calculateStageCompletionReward(stageNumber)
        }
    }

    companion object {
        fun calculateRegularRewardForLength(wordLength: Int): Long = when {
            wordLength <= 4 -> 1L
            wordLength <= 6 -> 3L
            wordLength == 7 -> 4L
            else -> 5L
        }
    }
}
