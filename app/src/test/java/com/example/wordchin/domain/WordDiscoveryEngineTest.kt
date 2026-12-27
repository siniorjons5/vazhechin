package com.example.wordchin.domain

import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.model.LetterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WordDiscoveryEngineTest {

    private lateinit var dictionary: MasterPersianDictionary
    private lateinit var discoveryEngine: WordDiscoveryEngine

    @Before
    fun setUp() {
        dictionary = MasterPersianDictionary(
            listOf(
                "آب", "باد", "باغ", "بار", "باران", "انار", "ابر", "ربا",
                "سخن", "واژه", "چین", "واژه‌چین", "دست", "ستاره"
            )
        )
        discoveryEngine = WordDiscoveryEngine(dictionary)
    }

    @Test
    fun testFindingWordsFromGeneratedLetters() {
        // Letters: 'و', 'ا', 'ژ', 'ه', 'چ', 'ی', 'ن'
        val letters = LetterItem.fromCharacters(listOf('و', 'ا', 'ژ', 'ه', 'چ', 'ی', 'ن'))
        val words = discoveryEngine.findConstructibleWords(letters)

        assertTrue("Should construct 'واژه'", words.contains("واژه"))
        assertTrue("Should construct 'چین'", words.contains("چین"))
        assertTrue("Should construct 'واژه‌چین'", words.contains("واژه‌چین"))
        assertFalse("Should not construct 'دست' (no د or س or ت)", words.contains("دست"))
    }

    @Test
    fun testHandlingRepeatedLetters() {
        // Pool has TWO 'ا', ONE 'ب', ONE 'ر', ONE 'ن' -> can construct "باران" (which needs two 'ا')
        val letters = LetterItem.fromCharacters(listOf('ب', 'ا', 'ر', 'ا', 'ن'))
        val words = discoveryEngine.findConstructibleWords(letters)

        assertTrue("Should construct 'باران' with two 'ا's", words.contains("باران"))
        assertTrue("Should construct 'انار' with two 'ا's", words.contains("انار"))
        assertTrue("Should construct 'بار' with one 'ا'", words.contains("بار"))
        assertTrue("Should construct 'ابر' with one 'ا'", words.contains("ابر"))
    }

    @Test
    fun testPreventReuseOfLetterInstance() {
        // Pool has only ONE 'ا', ONE 'ب', ONE 'ر', ONE 'ن' -> CANNOT construct "باران" (which needs two 'ا')
        val letters = LetterItem.fromCharacters(listOf('ب', 'ا', 'ر', 'ن'))
        val words = discoveryEngine.findConstructibleWords(letters)

        assertFalse("Cannot construct 'باران' with only one 'ا' available", words.contains("باران"))
        assertTrue("Can construct 'بار' with one 'ا'", words.contains("بار"))
        assertTrue("Can construct 'ابر' with one 'ا'", words.contains("ابر"))
    }

    @Test
    fun testExcludingDiscoveredWords() {
        val letters = LetterItem.fromCharacters(listOf('و', 'ا', 'ژ', 'ه', 'چ', 'ی', 'ن'))
        val discoveredWords = setOf("واژه")

        val words = discoveryEngine.findConstructibleWords(letters, discoveredWords = discoveredWords)

        assertFalse("Previously discovered word 'واژه' must be excluded", words.contains("واژه"))
        assertTrue("Undiscovered word 'چین' must still be included", words.contains("چین"))
        assertTrue("Undiscovered word 'واژه‌چین' must still be included", words.contains("واژه‌چین"))
    }

    @Test
    fun testExcludingDiscoveredWordsNormalized() {
        // Discovered entered with Arabic kaf/yeh: "كتاب"
        val customDict = MasterPersianDictionary(listOf("کتاب", "تاب"))
        val engine = WordDiscoveryEngine(customDict)
        val letters = LetterItem.fromCharacters(listOf('ک', 'ت', 'ا', 'ب'))

        val discoveredWords = setOf("كتاب") // Arabic Kaf
        val words = engine.findConstructibleWords(letters, discoveredWords = discoveredWords)

        assertFalse("Normalized match must also exclude discovered word", words.contains("کتاب"))
        assertTrue("Other words remain constructible", words.contains("تاب"))
    }
}
