package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.validator.PersianNormalizer

/**
 * Discovers all valid Master Dictionary words that can be constructed from a given collection of letters.
 *
 * Requirements:
 * - A letter instance may only be used once per word.
 * - Multiple identical letters allowed only up to their available quantity in the letter collection.
 * - Word order does not matter for availability.
 * - Each dictionary word appears only once.
 * - Only valid words from the Master Persian Dictionary are accepted.
 * - Previously discovered words are excluded.
 * - Uses efficient letter-frequency signature matching (O(D) where D is dictionary size),
 *   avoiding expensive permutation generation (O(N!)).
 */
class WordDiscoveryEngine(
    private val dictionary: PersianDictionaryRepository
) {

    /**
     * Finds all valid, undiscovered dictionary words constructible from [letters].
     *
     * @param letters The generated letter pool.
     * @param discoveredWords Set of words the player has already discovered and should be excluded.
     * @return List of eligible normalized Persian words.
     */
    fun findConstructibleWords(
        letters: List<LetterItem>,
        discoveredWords: Set<String> = emptySet(),
        allowReuse: Boolean = false
    ): List<String> {
        val letterFrequency = computeLetterFrequencies(letters.map { it.char })
        val availableChars = letterFrequency.keys
        val totalAvailableLetters = letters.size

        val normalizedDiscovered = discoveredWords.map {
            PersianNormalizer.normalize(it)
        }.toSet()

        val constructibleWords = mutableListOf<String>()

        for (word in dictionary.getAllWords()) {
            val normalized = PersianNormalizer.normalize(word)

            // 1. Skip if already discovered
            if (normalizedDiscovered.contains(normalized)) {
                continue
            }

            // Extract visible letters (exclude ZWNJ / whitespace)
            val visibleChars = normalized.filter { it != PersianNormalizer.ZWNJ && !it.isWhitespace() }

            // 2. Skip if shorter than 2 letters, or longer than pool when reuse is disabled
            if (visibleChars.length < 2) {
                continue
            }
            if (!allowReuse && visibleChars.length > totalAvailableLetters) {
                continue
            }

            // 3. Matching (reuse-capable set check or strict frequency matching)
            val matches = if (allowReuse) {
                canConstructWithReuse(visibleChars, availableChars)
            } else {
                canConstruct(visibleChars, letterFrequency)
            }
            if (matches) {
                constructibleWords.add(normalized)
            }
        }

        return constructibleWords.distinct()
    }

    /**
     * Checks if [wordChars] can be constructed when each letter in [availableChars] may be reused freely.
     */
    fun canConstructWithReuse(
        wordChars: CharSequence,
        availableChars: Set<Char>
    ): Boolean {
        for (i in 0 until wordChars.length) {
            val c = wordChars[i]
            if (c == PersianNormalizer.ZWNJ || c.isWhitespace()) continue
            if (!availableChars.contains(c)) {
                return false
            }
        }
        return true
    }

    /**
     * Checks if [wordChars] can be constructed using available frequencies in [availableFrequencies].
     */
    fun canConstruct(
        wordChars: CharSequence,
        availableFrequencies: Map<Char, Int>
    ): Boolean {
        val wordFreq = mutableMapOf<Char, Int>()
        for (i in 0 until wordChars.length) {
            val c = wordChars[i]
            if (c == PersianNormalizer.ZWNJ || c.isWhitespace()) continue
            val count = wordFreq.getOrDefault(c, 0) + 1
            val available = availableFrequencies.getOrDefault(c, 0)
            if (count > available) {
                return false
            }
            wordFreq[c] = count
        }
        return true
    }

    companion object {
        fun computeLetterFrequencies(chars: Iterable<Char>): Map<Char, Int> {
            val freq = mutableMapOf<Char, Int>()
            for (c in chars) {
                if (c == PersianNormalizer.ZWNJ || c.isWhitespace()) continue
                freq[c] = freq.getOrDefault(c, 0) + 1
            }
            return freq
        }
    }
}
