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
    fun calculateWordReward(stageNumber: Long, role: WordRole): Long
    fun calculateSpecialWordReward(stageNumber: Long): Long
    fun calculateStageCompletionReward(stageNumber: Long): Long
}

class StandardStageRewardPolicy(
    private val regularWordReward: Long = 1L,
    private val bonusWordReward: Long = 3L,
    private val baseStageCompletionReward: Long = 10L,
    private val stageTierStepReward: Long = 5L
) : StageRewardPolicy {

    override fun calculateBaseReward(stageNumber: Long): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        return regularWordReward
    }

    override fun calculateStageCompletionReward(stageNumber: Long): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        val tierIndex = (stageNumber - 1L) / 10L
        return baseStageCompletionReward + (tierIndex * stageTierStepReward)
    }

    override fun calculateSpecialWordReward(stageNumber: Long): Long {
        return calculateStageCompletionReward(stageNumber)
    }

    override fun calculateWordReward(stageNumber: Long, role: WordRole): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        return when (role) {
            WordRole.REGULAR -> regularWordReward
            WordRole.BONUS -> bonusWordReward
            WordRole.SPECIAL -> calculateStageCompletionReward(stageNumber)
        }
    }
}
