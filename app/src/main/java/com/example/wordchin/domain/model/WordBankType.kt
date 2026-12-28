package com.example.wordchin.domain.model

/**
 * Identifies the two unified word banks used by Wordchin:
 * - [PRIMARY]: The curated (~16k) stage-selection bank used to pick Special and Bonus words.
 * - [REFERENCE]: The large (~60k) Persian validation bank used to verify whether user-found words are valid Persian words.
 */
enum class WordBankType {
    PRIMARY,
    REFERENCE
}
