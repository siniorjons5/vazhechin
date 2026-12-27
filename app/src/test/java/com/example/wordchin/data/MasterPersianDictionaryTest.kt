package com.example.wordchin.data

import com.example.wordchin.data.dictionary.MasterPersianDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MasterPersianDictionaryTest {

    private lateinit var dictionary: MasterPersianDictionary

    @Before
    fun setUp() {
        dictionary = MasterPersianDictionary(listOf("سلام", "کتاب", "بهار", "واژه", "چین"))
    }

    @Test
    fun testPersianCharacterNormalizationOnLookup() {
        // Look up with Arabic Kaf and Yeh: "كتاب"
        assertTrue("Arabic Kaf must be normalized on lookup", dictionary.contains("كتاب"))
        assertTrue("Normalized Persian word must be present", dictionary.contains("کتاب"))
    }

    @Test
    fun testDuplicateDictionaryWordPrevention() {
        val initialSize = dictionary.size()

        // Adding exact duplicate
        val addedExact = dictionary.addWord("کتاب")
        assertFalse("Duplicate word must not be added", addedExact)

        // Adding Arabic variant that normalizes to existing word
        val addedArabic = dictionary.addWord("كتاب")
        assertFalse("Normalized duplicate word must not be added", addedArabic)

        assertEquals("Dictionary size must not increase on duplicate addition", initialSize, dictionary.size())
    }

    @Test
    fun testDictionaryExpansion() {
        val initialSize = dictionary.size()
        val added = dictionary.addWord("ستاره")
        assertTrue("New Persian word should be successfully added", added)
        assertTrue(dictionary.contains("ستاره"))
        assertEquals(initialSize + 1, dictionary.size())
    }

    @Test
    fun testWordsByLengthLookup() {
        val fourLetterWords = dictionary.getWordsByLength(4)
        assertTrue("Should include 'کتاب'", fourLetterWords.contains("کتاب"))
        assertTrue("Should include 'بهار'", fourLetterWords.contains("بهار"))
        assertTrue("Should include 'واژه'", fourLetterWords.contains("واژه"))
    }
}
