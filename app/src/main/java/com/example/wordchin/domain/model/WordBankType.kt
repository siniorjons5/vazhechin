package com.example.wordchin.domain.model

/**
 * Identifies the word banks used by Wordchin:
 * - [PRIMARY]: The curated (~16k) stage-selection bank used to pick Special and Bonus words.
 * - [REFERENCE]: The large (~60k) Persian validation bank used to verify whether user-found words are valid Persian words.
 * - [USER_PENDING]: Dedicated table storing newly discovered user-saved words for random reuse as REGULAR words in future stages (never BONUS).
 */
enum class WordBankType {
    PRIMARY,
    REFERENCE,
    USER_PENDING
}
