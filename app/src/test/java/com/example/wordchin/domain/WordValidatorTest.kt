package com.example.wordchin.domain

import com.example.wordchin.data.dictionary.TestPersianDictionary
import com.example.wordchin.domain.validator.DictionaryWordValidator
import com.example.wordchin.domain.validator.WordValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WordValidatorTest {

    private lateinit var dictionary: TestPersianDictionary
    private lateinit var validator: DictionaryWordValidator

    @Before
    fun setUp() {
        dictionary = TestPersianDictionary(
            setOf("سلام", "کتاب", "بهار", "واژه‌چین", "آب", "دوست")
        )
        validator = DictionaryWordValidator(dictionary = dictionary, minWordLength = 2)
    }

    @Test
    fun testValidWordAcceptance() {
        val result = validator.validate("سلام", emptySet())
        assertTrue("Valid Persian dictionary word must be accepted", result is WordValidationResult.Valid)
        assertEquals("سلام", (result as WordValidationResult.Valid).normalizedWord)
    }

    @Test
    fun testNormalizedValidWordAcceptance() {
        // Submitted with Arabic Kaf and Yeh: "كتاب" -> should normalize to "کتاب" and be accepted
        val result = validator.validate("كتاب", emptySet())
        assertTrue("Arabic Kaf must be normalized and accepted", result is WordValidationResult.Valid)
        assertEquals("کتاب", (result as WordValidationResult.Valid).normalizedWord)
    }

    @Test
    fun testInvalidWordRejection() {
        val result = validator.validate("ناموجود", emptySet())
        assertTrue(
            "Word not in dictionary must be rejected with NotFoundInDictionary",
            result is WordValidationResult.NotFoundInDictionary
        )
        assertEquals("ناموجود", (result as WordValidationResult.NotFoundInDictionary).normalizedWord)
    }

    @Test
    fun testDuplicateWordPrevention() {
        val alreadyFoundWords = setOf("سلام", "بهار")

        val result = validator.validate("سلام", alreadyFoundWords)
        assertTrue(
            "Already submitted word must be rejected with Duplicate result",
            result is WordValidationResult.Duplicate
        )
        assertEquals("سلام", (result as WordValidationResult.Duplicate).normalizedWord)
    }

    @Test
    fun testDuplicateWordPreventionWithDifferentForms() {
        // Already found: "کتاب". User submits with Arabic kaf: "كتاب"
        val alreadyFoundWords = setOf("کتاب")

        val result = validator.validate("كتاب", alreadyFoundWords)
        assertTrue(
            "Normalized duplicate must also be detected and prevented",
            result is WordValidationResult.Duplicate
        )
    }

    @Test
    fun testTooShortWordRejection() {
        val result = validator.validate("آ", emptySet())
        assertTrue(
            "Single-character input must be rejected as TooShort",
            result is WordValidationResult.TooShort
        )
        assertEquals(2, (result as WordValidationResult.TooShort).minLength)
    }
}
