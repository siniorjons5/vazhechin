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
    private val dictionary: PersianDictionaryRepository,
    private val secondaryDictionary: PersianDictionaryRepository? = null
) {

    /**
     * Finds all valid, undiscovered dictionary words constructible from [letters].
     * Searches both [dictionary] (primary 16k bank) and [secondaryDictionary] (reference 60k validation bank) if provided.
     *
     * @param letters The generated letter pool.
     * @param discoveredWords Set of words the player has already discovered and should be excluded.
     * @return List of eligible normalized Persian words.
     */
    fun findConstructibleWords(
        letters: List<LetterItem>,
        discoveredWords: Set<String> = emptySet(),
        allowReuse: Boolean = false,
        minWordLength: Int = 2
    ): List<String> {
        val letterFrequency = computeLetterFrequencies(letters.map { it.char })
        val availableChars = letterFrequency.keys
        val totalAvailableLetters = letters.size

        val normalizedDiscovered = discoveredWords.map {
            PersianNormalizer.normalize(it)
        }.toSet()

        val constructibleSet = LinkedHashSet<String>()

        fun scanWords(words: Set<String>) {
            for (word in words) {
                val normalized = if (needsNormalization(word)) {
                    PersianNormalizer.normalize(word)
                } else {
                    word
                }

                // 1. Skip if already discovered or already added
                if (normalizedDiscovered.contains(normalized) || constructibleSet.contains(normalized)) {
                    continue
                }

                // Count visible letters (exclude ZWNJ / whitespace) without allocating a new String
                var visibleLength = 0
                for (i in 0 until normalized.length) {
                    val c = normalized[i]
                    if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                        visibleLength++
                    }
                }

                // 2. Skip if shorter than minWordLength, or longer than pool when reuse is disabled
                if (visibleLength < minWordLength) {
                    continue
                }
                if (!allowReuse && visibleLength > totalAvailableLetters) {
                    continue
                }

                // 3. Matching (reuse-capable set check or strict frequency matching)
                val matches = if (allowReuse) {
                    canConstructWithReuse(normalized, availableChars)
                } else {
                    canConstruct(normalized, letterFrequency)
                }
                if (matches) {
                    constructibleSet.add(normalized)
                }
            }
        }

        scanWords(dictionary.getAllWords())
        secondaryDictionary?.getAllWords()?.let { refWords ->
            if (refWords.isNotEmpty() && refWords !== dictionary.getAllWords()) {
                scanWords(refWords)
            }
        }

        return constructibleSet.toList()
    }

    private fun needsNormalization(text: String): Boolean {
        if (text.isEmpty()) return false
        val first = text[0]
        val last = text[text.length - 1]
        if (first.isWhitespace() || first == PersianNormalizer.ZWNJ ||
            last.isWhitespace() || last == PersianNormalizer.ZWNJ
        ) {
            return true
        }
        var prevSpaceOrZwnj = false
        for (i in 0 until text.length) {
            val c = text[i]
            if (c == '\u064A' || c == '\u0649' || c == '\u0643' || c == '\u0670' || c in '\u064B'..'\u065F') {
                return true
            }
            val isSpaceOrZwnj = c.isWhitespace() || c == PersianNormalizer.ZWNJ
            if (isSpaceOrZwnj && prevSpaceOrZwnj) {
                return true
            }
            prevSpaceOrZwnj = isSpaceOrZwnj
        }
        return false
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
