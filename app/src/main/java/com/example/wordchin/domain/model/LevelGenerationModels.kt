package com.example.wordchin.domain.model

/**
 * Result of attempting to generate a new Wordchin level.
 */
sealed interface LevelGenerationResult {
    data class Success(
        val levelId: Long,
        val levelNumber: Int,
        val letters: List<LetterItem>,
        val activeWords: List<String>,
        val reservedWords: List<String>,
        val totalEligibleCount: Int,
        val activeQuotaCount: Int
    ) : LevelGenerationResult

    data class Failure(
        val reason: LevelGenerationFailure,
        val attemptsCount: Int,
        val diagnosticInfo: String
    ) : LevelGenerationResult
}

enum class LevelGenerationFailure {
    INSUFFICIENT_ELIGIBLE_WORDS,
    EXCEEDED_MAX_ATTEMPTS,
    DATABASE_ERROR
}
