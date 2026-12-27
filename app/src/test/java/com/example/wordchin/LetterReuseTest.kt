package com.example.wordchin

import com.example.wordchin.domain.engine.LetterEngine
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.presentation.ui.components.PersianDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterReuseTest {

    @Test
    fun letterEngineWithReuseAllowsRepeatedSelectionAndRemovesLast() {
        val pool = listOf(
            LetterItem(id = "1", char = 'ب', displayString = "ب"),
            LetterItem(id = "2", char = 'ا', displayString = "ا"),
            LetterItem(id = "3", char = 'ز', displayString = "ز"),
            LetterItem(id = "4", char = 'ر', displayString = "ر")
        )
        val engine = LetterEngine(initialPool = pool, allowReuse = true)

        assertTrue(engine.selectLetter("1")) // ب
        assertTrue(engine.selectLetter("2")) // ا
        assertTrue(engine.selectLetter("3")) // ز
        assertTrue(engine.selectLetter("2")) // ا (reused!)
        assertTrue(engine.selectLetter("4")) // ر

        assertEquals("بازار", engine.getSelectedWord())
        assertTrue(engine.isSelected("2"))

        // Removing ID "2" removes the last 'ا' (leaving ب-ا-ز-ر)
        assertTrue(engine.removeSelectedLetter("2"))
        assertEquals("بازر", engine.getSelectedWord())
        assertTrue(engine.isSelected("2"))

        // Removing ID "2" again removes the remaining 'ا'
        assertTrue(engine.removeSelectedLetter("2"))
        assertEquals("بزر", engine.getSelectedWord())
        assertFalse(engine.isSelected("2"))
    }

    @Test
    fun wordDiscoveryWithReuseFindsRepeatedLetterWords() {
        val repo = object : PersianDictionaryRepository {
            private val words = mutableSetOf("بازار", "باران", "برگ")
            override fun getAllWords(): Set<String> = words
            override fun contains(normalizedWord: String): Boolean = words.contains(normalizedWord)
            override fun getWordsByLength(length: Int): List<String> = words.filter { it.length == length }
            override fun addWord(word: String): Boolean = words.add(word)
            override fun addAll(words: Collection<String>): Int {
                val before = this.words.size
                this.words.addAll(words)
                return this.words.size - before
            }
            override fun size(): Int = words.size
        }
        val engine = WordDiscoveryEngine(repo)
        val uniquePool = listOf(
            LetterItem("1", 'ب', "ب"),
            LetterItem("2", 'ا', "ا"),
            LetterItem("3", 'ز', "ز"),
            LetterItem("4", 'ر', "ر"),
            LetterItem("5", 'ن', "ن")
        )

        val withoutReuse = engine.findConstructibleWords(uniquePool, allowReuse = false)
        assertTrue(withoutReuse.isEmpty())

        val withReuse = engine.findConstructibleWords(uniquePool, allowReuse = true)
        assertTrue(withReuse.contains("بازار"))
        assertTrue(withReuse.contains("باران"))
        assertFalse(withReuse.contains("برگ"))
    }

    @Test
    fun persianDigitsFormatsNumbersAndTimers() {
        assertEquals("۱۲،۴۵۰", PersianDigits.format(12450L, useGrouping = true))
        assertEquals("۱۲۸", PersianDigits.format(128L))
        assertEquals("۰۱:۳۰", PersianDigits.formatTimer(90))
        assertEquals("۰۰:۰۵", PersianDigits.formatTimer(5))
    }
}
