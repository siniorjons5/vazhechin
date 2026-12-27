package com.example.wordchin.domain.model

/**
 * Lifecycle status of a Persian vocabulary word.
 *
 * AVAILABLE: The word has not been discovered and may be used in future levels.
 * ACTIVE: The word has been selected for the current level (within the 70% quota).
 * DISCOVERED: The player has successfully discovered this word; it will never award points again.
 */
enum class VocabularyStatus {
    AVAILABLE,
    ACTIVE,
    DISCOVERED
}
