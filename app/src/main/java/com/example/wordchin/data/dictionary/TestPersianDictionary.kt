package com.example.wordchin.data.dictionary

import com.example.wordchin.domain.validator.PersianNormalizer
import com.example.wordchin.domain.validator.WordDictionary

/**
 * Phase 0 Provisional Test Dictionary.
 *
 * NOTE: This is a clearly marked test dictionary intended for architecture validation,
 * testing, and prototype gameplay. It is NOT a complete Persian lexicon.
 * In future phases, it can be replaced with an asset-backed SQLite/Room database,
 * an Aho-Corasick trie, or an external Persian dictionary service without modifying
 * the GameEngine or WordValidator.
 */
class TestPersianDictionary(
    initialWords: Set<String> = DEFAULT_TEST_WORDS
) : WordDictionary {

    private val wordSet: MutableSet<String> = initialWords.map {
        PersianNormalizer.normalize(it)
    }.toMutableSet()

    override fun contains(normalizedWord: String): Boolean {
        return wordSet.contains(PersianNormalizer.normalize(normalizedWord))
    }

    override fun size(): Int = wordSet.size

    /**
     * Allows dynamically registering words during testing or level configuration.
     */
    fun addWord(word: String) {
        wordSet.add(PersianNormalizer.normalize(word))
    }

    fun addAll(words: Collection<String>) {
        words.forEach { addWord(it) }
    }

    companion object {
        /**
         * Curated set of standard Persian test words ranging from 2 to 7+ letters,
         * including common words, natural elements, animals, emotions, and ZWNJ compounds.
         */
        val DEFAULT_TEST_WORDS = setOf(
            // 2 letters
            "آب", "باد", "پا", "دل", "دست", "شب", "مه", "سر", "تن", "زر", "گل", "لب", "دم", "پر", "مو",
            // 3 letters
            "سخن", "واژه", "چین", "سنگ", "چوب", "برف", "باران", "زمین", "هوا", "روز", "نور", "شور", "مهر",
            "یار", "سیب", "میهن", "امید", "بهار", "کتاب", "درخت", "ستاره", "آفتاب", "دانش", "دوست",
            // 4 letters
            "آسمان", "شیرین", "زیبا", "پرواز", "نگاه", "روشن", "کوچه", "پاییز", "تابستان", "زمستان",
            "پرنده", "آهنگ", "چشمه", "دریا", "خنده", "جنگل", "مهربان", "آزادی", "فرهنگ", "اندیشه",
            // 5 letters
            "آرامش", "امیدوار", "تابنده", "ستایش", "پیروز", "دلاور", "سپیده", "فروزان", "گلستان",
            // 6+ letters & ZWNJ compounds
            "واژه‌چین", "دانش‌آموز", "دانشگاه", "ایران‌زمین", "سپاسگزاری", "روشنایی", "شادی‌آفرین"
        )
    }
}
