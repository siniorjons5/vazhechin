package com.example.wordchin.domain.engine

import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.validator.PersianNormalizer
import java.util.Random
import java.util.UUID

/**
 * Generates random Persian letter collections.
 *
 * Requirements:
 * - Supports multiple occurrences of identical letters.
 * - Each letter instance has a unique ID.
 * - Preserves letter multiplicity.
 * - Supports configurable letter counts.
 * - Fully reproducible in unit tests via an injectable Random instance.
 */
class LetterGenerator(
    private val random: Random = Random(),
    private val seedWords: List<String> = DEFAULT_SEED_WORDS
) {

    /**
     * Generates a collection of LetterItems with the requested count.
     * Uses a blend of anchor Persian roots and weighted Persian letter sampling
     * to ensure high-entropy, natural letter pools with guaranteed word potential.
     */
    fun generateLetterCollection(letterCount: Int): List<LetterItem> {
        val targetCount = maxOf(3, letterCount)
        val selectedChars = mutableListOf<Char>()

        // 1. Pick an anchor Persian seed word if available
        val eligibleSeeds = seedWords.filter {
            val len = it.filter { c -> c != PersianNormalizer.ZWNJ && !c.isWhitespace() }.length
            len in 3..targetCount
        }

        if (eligibleSeeds.isNotEmpty()) {
            val chosenSeed = eligibleSeeds[random.nextInt(eligibleSeeds.size)]
            for (char in chosenSeed) {
                if (char != PersianNormalizer.ZWNJ && !char.isWhitespace()) {
                    selectedChars.add(char)
                }
            }
        }

        // 2. Fill remaining slots with weighted random Persian letters
        while (selectedChars.size < targetCount) {
            val char = sampleWeightedLetter()
            selectedChars.add(char)
        }

        // 3. Shuffle characters to avoid exposing root word order
        selectedChars.shuffle(random)

        // 4. Wrap each letter instance in a unique LetterItem
        return selectedChars.take(targetCount).map { char ->
            LetterItem(
                id = UUID.randomUUID().toString(),
                char = char,
                displayString = char.toString()
            )
        }
    }

    /**
     * Generates letter items directly from a string (useful for deterministic tests).
     */
    fun generateFromCharacters(chars: Iterable<Char>): List<LetterItem> {
        return chars.map { char ->
            LetterItem(
                id = UUID.randomUUID().toString(),
                char = char,
                displayString = char.toString()
            )
        }
    }

    private fun sampleWeightedLetter(): Char {
        val rand = random.nextInt(WEIGHTED_ALPHABET.length)
        return WEIGHTED_ALPHABET[rand]
    }

    companion object {
        // Weighted distribution of Persian letters reflecting frequency in Persian vocabulary
        private const val WEIGHTED_ALPHABET =
            "ااااووووییییههههررررددددننننممممتتتبببسسششککگگززچچپپففللججخخ"

        val DEFAULT_SEED_WORDS = listOf(
            "واژه‌چین", "ستاره", "مهربان", "باران", "تابستان", "زمستان", "خورشید", "پاییز",
            "اندیشه", "دانشگاه", "سپیده", "شادمان", "دلاور", "فروزان", "پرواز", "آرامش",
            "کتاب", "بهار", "درخت", "امید", "دوست", "سیب", "میهن", "آفتاب", "پرنده", "آهنگ",
            "چشمه", "دریا", "خنده", "جنگل", "فرهنگ", "روزگار", "سرزمین", "پیروزی", "سرشار"
        )
    }
}
