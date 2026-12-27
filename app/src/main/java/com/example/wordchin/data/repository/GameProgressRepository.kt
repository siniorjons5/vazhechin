package com.example.wordchin.data.repository

/**
 * Data model for accumulated game progress, stats, and achievements.
 */
data class GameProgress(
    val highScore: Int = 0,
    val totalWordsBuilt: Int = 0,
    val roundsPlayed: Int = 0
)

/**
 * Repository interface for saving game progress and records.
 * Prepares the architecture for future Room persistence.
 */
interface GameProgressRepository {
    fun getProgress(): GameProgress
    fun recordFinishedRound(score: Int, wordsCount: Int)
}

/**
 * Phase 0 in-memory implementation of GameProgressRepository.
 * Prevents unnecessary database complexity in Phase 0 while defining a stable contract.
 */
class InMemoryGameProgressRepository : GameProgressRepository {
    private var progress = GameProgress()

    override fun getProgress(): GameProgress = progress

    override fun recordFinishedRound(score: Int, wordsCount: Int) {
        progress = progress.copy(
            highScore = maxOf(progress.highScore, score),
            totalWordsBuilt = progress.totalWordsBuilt + wordsCount,
            roundsPlayed = progress.roundsPlayed + 1
        )
    }
}
