package com.example.wordchin.domain.model

/**
 * Functional role of a word within a game stage.
 *
 * REGULAR: Standard valid dictionary word; awards base stage reward.
 * BONUS: Optional bonus word; awards base reward plus extra bonus.
 * SPECIAL: Primary objective of the stage; discovering this immediately completes the stage!
 */
enum class WordRole {
    REGULAR,
    BONUS,
    SPECIAL
}
