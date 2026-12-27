package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.WordRole

/**
 * Stage-dependent dynamic reward policy.
 *
 * Requirements:
 * - baseReward = currentStageNumber (no upper ceiling).
 * - Safe calculation using Long to prevent 32-bit Integer overflow.
 * - Exact base rewards:
 *   Stage 1    -> 1 coin
 *   Stage 2    -> 2 coins
 *   Stage 6    -> 6 coins
 *   Stage 10   -> 10 coins
 *   Stage 50   -> 50 coins
 *   Stage 100  -> 100 coins
 *   Stage 1000 -> 1000 coins
 * - Bonus word: baseReward + bonus (e.g. stageNumber * 2L).
 * - Special word: primary objective reward (e.g. stageNumber * 3L).
 */
interface StageRewardPolicy {
    fun calculateBaseReward(stageNumber: Long): Long
    fun calculateWordReward(stageNumber: Long, role: WordRole): Long
    fun calculateSpecialWordReward(stageNumber: Long): Long
}

class StandardStageRewardPolicy(
    private val bonusMultiplier: Long = 2L,
    private val specialMultiplier: Long = 3L
) : StageRewardPolicy {

    override fun calculateBaseReward(stageNumber: Long): Long {
        require(stageNumber >= 1L) { "Stage number must be positive and at least 1" }
        return stageNumber
    }

    override fun calculateSpecialWordReward(stageNumber: Long): Long {
        return calculateBaseReward(stageNumber) * specialMultiplier
    }

    override fun calculateWordReward(stageNumber: Long, role: WordRole): Long {
        val base = calculateBaseReward(stageNumber)
        return when (role) {
            WordRole.REGULAR -> base
            WordRole.BONUS -> base * bonusMultiplier
            WordRole.SPECIAL -> base * specialMultiplier
        }
    }
}
