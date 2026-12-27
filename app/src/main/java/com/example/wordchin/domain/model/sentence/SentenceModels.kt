package com.example.wordchin.domain.model.sentence

enum class SentenceDifficulty {
    EASY,
    MEDIUM,
    HARD
}

enum class SentenceUsageStatus {
    UNASSIGNED,
    ACTIVE,
    COMPLETED
}

data class SpecialRewardConfig(
    val bonusPoints: Int = 50,
    val rewardTitle: String = "جایزه واژه ویژه"
)

/**
 * Domain representation of a famous Persian sentence, proverb, or idiom.
 */
data class PersianSentence(
    val id: String,
    val originalText: String,
    val normalizedText: String,
    val constituentWords: List<String>,
    val difficulty: SentenceDifficulty = SentenceDifficulty.MEDIUM,
    val rewardConfig: SpecialRewardConfig = SpecialRewardConfig(),
    val usageStatus: SentenceUsageStatus = SentenceUsageStatus.UNASSIGNED
)
