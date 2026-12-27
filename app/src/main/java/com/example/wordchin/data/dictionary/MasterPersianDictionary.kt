package com.example.wordchin.data.dictionary

import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.validator.PersianNormalizer
import java.util.Collections

/**
 * Master Persian Dictionary repository implementation.
 *
 * Requirements:
 * - Authoritative vocabulary bank.
 * - Words normalized before storage and comparison.
 * - Normalizes Arabic ي/ك, ZWNJ, Tashkeel, whitespace.
 * - Prevents duplicate dictionary entries.
 * - Searchable structure with length indexing.
 * - Allows runtime and asset expansion without engine modifications.
 */
class MasterPersianDictionary(
    initialWords: Collection<String> = MASTER_VOCABULARY
) : PersianDictionaryRepository {

    @Volatile
    private var wordsSet: MutableSet<String> = LinkedHashSet()
    @Volatile
    private var readOnlyWordsView: Set<String> = Collections.unmodifiableSet(wordsSet)
    @Volatile
    private var lengthIndex: MutableMap<Int, MutableList<String>> = HashMap()

    init {
        addAll(initialWords)
    }

    override fun contains(normalizedWord: String): Boolean {
        val clean = PersianNormalizer.normalize(normalizedWord)
        if (clean.isEmpty()) return false
        return wordsSet.contains(clean)
    }

    override fun getAllWords(): Set<String> = readOnlyWordsView

    override fun getWordsByLength(length: Int): List<String> {
        return lengthIndex[length]?.toList() ?: emptyList()
    }

    @Synchronized
    override fun addWord(word: String): Boolean {
        val clean = PersianNormalizer.normalize(word)
        if (clean.length < 2) return false
        if (wordsSet.contains(clean)) return false

        wordsSet.add(clean)
        lengthIndex.getOrPut(clean.length) { mutableListOf() }.add(clean)
        return true
    }

    @Synchronized
    override fun addAll(words: Collection<String>): Int {
        var added = 0
        for (w in words) {
            if (addWord(w)) added++
        }
        return added
    }

    /**
     * Atomically replaces all dictionary entries with [words] (already normalized or raw).
     * Useful when loading a large word bank asynchronously from `assets/persian_words.txt`.
     */
    fun replaceAll(words: Collection<String>): Int {
        val newWords = LinkedHashSet<String>(words.size)
        val newLengthIndex = HashMap<Int, MutableList<String>>()
        for (w in words) {
            val clean = PersianNormalizer.normalize(w)
            if (clean.length >= 2 && newWords.add(clean)) {
                newLengthIndex.getOrPut(clean.length) { mutableListOf() }.add(clean)
            }
        }
        val newReadOnly = Collections.unmodifiableSet(newWords)
        synchronized(this) {
            wordsSet = newWords
            lengthIndex = newLengthIndex
            readOnlyWordsView = newReadOnly
        }
        return newWords.size
    }

    override fun removeWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val toRemove = HashSet<String>(words.size)
        for (raw in words) {
            val clean = PersianNormalizer.normalize(raw)
            if (clean.isNotEmpty()) {
                toRemove.add(clean)
            }
        }
        if (toRemove.isEmpty()) return 0

        synchronized(this) {
            val newWords = LinkedHashSet<String>(wordsSet.size)
            val newLengthIndex = HashMap<Int, MutableList<String>>()
            var removed = 0
            for (word in wordsSet) {
                if (toRemove.contains(word)) {
                    removed++
                } else {
                    newWords.add(word)
                    newLengthIndex.getOrPut(word.length) { mutableListOf() }.add(word)
                }
            }
            if (removed > 0) {
                wordsSet = newWords
                lengthIndex = newLengthIndex
                readOnlyWordsView = Collections.unmodifiableSet(newWords)
            }
            return removed
        }
    }

    override fun size(): Int = wordsSet.size

    companion object {
        /**
         * Rich curated Persian Master Vocabulary across diverse root stems,
         * categories (nature, literature, emotions, everyday life, science, culture),
         * and lengths from 2 to 8 letters.
         */
        val MASTER_VOCABULARY: List<String> = listOf(
            // 2 letters
            "آب", "باد", "پا", "دل", "دست", "شب", "مه", "سر", "تن", "زر", "گل", "لب", "دم", "پر", "مو",
            "جا", "بو", "رو", "مو", "زن", "مرد", "ده", "پل", "در", "بر", "وز", "نو", "هو", "جو", "رخ",
            "خط", "حس", "غم", "تب", "سد", "یخ", "رگ", "تیغ", "ساز", "راز", "باز", "فال", "مال", "چال",
            "نان", "جان", "خان", "ران", "شام", "نام", "کام", "گام", "دام", "بام", "جام", "خام", "رام",

            // 3 letters
            "سخن", "واژه", "چین", "سنگ", "چوب", "برف", "زمین", "هوا", "روز", "نور", "شور", "مهر",
            "یار", "سیب", "میهن", "امید", "بهار", "کتاب", "درخت", "ستاره", "آفتاب", "دانش", "دوست",
            "پرواز", "نگاه", "روشن", "کوچه", "پاییز", "چشمه", "دریا", "خنده", "جنگل", "مهربان", "آزادی",
            "فرهنگ", "اندیشه", "ماه", "راه", "کوه", "رود", "دشت", "باغ", "راغ", "کاخ", "شاخ", "برگ",
            "تیر", "شیر", "پیر", "سیر", "میر", "زرد", "سرد", "درد", "گرد", "فرد", "مرد", "کارد", "تار",
            "بار", "کار", "یار", "مار", "غار", "سار", "دار", "نار", "شور", "کور", "مور", "دور", "زور",
            "تور", "بور", "گور", "سود", "دود", "رود", "جود", "پود", "گود", "خرد", "برد", "خورد", "بست",
            "شست", "مست", "پست", "رست", "جست", "خواست", "شاد", "یاد", "داد", "راد", "باد", "صاد",

            // 4 letters
            "آسمان", "شیرین", "زیبا", "پرنده", "آهنگ", "باران", "تابستان", "زمستان", "خورشید", "مهتاب",
            "گلزار", "گلستان", "سپیده", "شادمان", "پیروز", "دلاور", "فروزان", "خاموش", "پژواک", "شبنم",
            "پیمان", "ایمان", "فرمان", "درمان", "سامان", "تابان", "گریان", "خندان", "سوزان", "ریزان",
            "پنهان", "پیدا", "گوهر", "جوهر", "گویا", "پویا", "رویا", "شیدا", "دانا", "توانا", "بینا",
            "شنوا", "گویا", "شتاب", "نقاب", "حجاب", "شباب", "عتاب", "طناب", "سراب", "خراب", "ثواب",
            "جواب", "عذاب", "کباب", "حباب", "گلاب", "دولاب", "سیماب", "دستور", "انگور", "منشور",

            // 5 letters
            "آرامش", "امیدوار", "تابنده", "ستایش", "پیروزی", "دلاوری", "سپیده‌دم", "فروغ", "فروزش",
            "سرسبز", "سرشار", "سرود", "چکامه", "ترانه", "افسانه", "داستان", "کوشش", "پویش", "کاوش",
            "بینش", "دانشگاه", "پژوهش", "آموزش", "پرورش", "فرزانگی", "بزرگی", "کوچکی", "روشنی", "تاریکی",
            "زیبایی", "شادمانی", "دوستی", "یاری", "مهربانی", "همدلی", "همراهی", "آشتی", "آزادی",

            // 6+ letters & ZWNJ compounds
            "واژه‌چین", "دانش‌آموز", "ایران‌زمین", "سپاسگزاری", "روشنایی", "شادی‌آفرین", "دست‌نوشته",
            "دل‌انگیز", "مهرآفرین", "دانش‌پژوه", "سرزمین", "خداوند", "آفرینش", "بزرگوار", "روزگار"
        )
    }
}
