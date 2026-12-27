package com.example.wordchin.domain.validator

/**
 * Interface for dictionary lookup abstracted from persistence details.
 */
interface WordDictionary {
    /**
     * Returns true if the normalized word exists in the dictionary.
     */
    fun contains(normalizedWord: String): Boolean

    /**
     * Returns the total count of words in the dictionary.
     */
    fun size(): Int
}

/**
 * Result of validating a candidate word.
 */
sealed interface WordValidationResult {
    data class Valid(val normalizedWord: String) : WordValidationResult
    data class TooShort(val word: String, val minLength: Int) : WordValidationResult
    data class Duplicate(val normalizedWord: String) : WordValidationResult
    data class NotFoundInDictionary(val normalizedWord: String) : WordValidationResult
    data class InvalidCharacters(val word: String) : WordValidationResult
}

/**
 * Contract for validating Persian words submitted during gameplay.
 */
interface WordValidator {
    /**
     * Normalizes Persian text (Arabic characters, ZWNJ, whitespace, diacritics).
     */
    fun normalize(word: String): String

    /**
     * Validates a candidate word against length constraints, duplicate prevention,
     * character validity, and dictionary presence.
     */
    fun validate(word: String, alreadyFoundWords: Set<String>): WordValidationResult
}

/**
 * Default dictionary-backed implementation of [WordValidator].
 */
class DictionaryWordValidator(
    private val dictionary: WordDictionary,
    private val minWordLength: Int = 3
) : WordValidator {

    override fun normalize(word: String): String {
        return PersianNormalizer.normalize(word)
    }

    override fun validate(word: String, alreadyFoundWords: Set<String>): WordValidationResult {
        val normalized = normalize(word)

        if (normalized.length < minWordLength) {
            return WordValidationResult.TooShort(normalized, minWordLength)
        }

        // Prevent accidental duplicate word submissions
        val normalizedFound = alreadyFoundWords.map { normalize(it) }.toSet()
        if (normalizedFound.contains(normalized)) {
            return WordValidationResult.Duplicate(normalized)
        }

        // Validate dictionary presence
        if (!dictionary.contains(normalized)) {
            return WordValidationResult.NotFoundInDictionary(normalized)
        }

        return WordValidationResult.Valid(normalized)
    }
}
