package com.example.wordchin.domain.model

/**
 * Result of attempting to generate a new Wordchin stage.
 */
sealed interface StageGenerationResult {
    data class Success(
        val stageId: Long,
        val stageNumber: Long,
        val letters: List<LetterItem>,
        val specialWord: String,
        val bonusWord: String,
        val regularWords: List<String>,
        val allConstructibleWords: List<String>,
        val secondSpecialWord: String = ""
    ) : StageGenerationResult

    data class Failure(
        val reason: StageGenerationFailure,
        val attemptsCount: Int,
        val diagnosticInfo: String
    ) : StageGenerationResult

    /**
     * Emitted when all eligible words in the vocabulary bank have been discovered
     * and no new stages can be generated.
     */
    data object VocabularyExhausted : StageGenerationResult
}

enum class StageGenerationFailure {
    CANNOT_FIND_SPECIAL_WORD,
    CANNOT_FIND_BONUS_WORD,
    CANNOT_FIT_LETTERS,
    EXCEEDED_MAX_ATTEMPTS,
    DATABASE_ERROR
}
