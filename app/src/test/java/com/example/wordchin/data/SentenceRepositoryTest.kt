package com.example.wordchin.data

import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.repository.InMemorySentenceRepository
import com.example.wordchin.domain.model.sentence.PersianSentence
import com.example.wordchin.domain.model.sentence.SentenceDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SentenceRepositoryTest {

    private lateinit var dictionary: MasterPersianDictionary
    private lateinit var sentenceRepository: InMemorySentenceRepository

    @Before
    fun setUp() {
        dictionary = MasterPersianDictionary(
            listOf("کار", "نیکو", "کردن", "پر", "خواستن", "توانستن", "است", "شب", "سیه", "سپید")
        )
        sentenceRepository = InMemorySentenceRepository(dictionary)
    }

    @Test
    fun testSentencesLoadedAndCount() {
        assertTrue("Sentences repository should contain default proverbs", sentenceRepository.size() > 0)
    }

    @Test
    fun testSpecialWordValidationAgainstMasterDictionary() {
        // "کار" is in the proverb "کار نیکو کردن از پر کردن است" and also in Master Dictionary
        assertTrue("'کار' should be recognized as a special word", sentenceRepository.isSpecialWord("کار"))

        // An arbitrary word not in any sentence should return false
        assertFalse("Non-sentence word should not be special", sentenceRepository.isSpecialWord("ناموجود"))
    }

    @Test
    fun testConstituentWordsDecoupledAndNormalized() {
        val sentence = sentenceRepository.getSentenceById("prov_2") // "خواستن توانستن است"
        assertNotNull(sentence)
        val words = sentence!!.constituentWords
        assertTrue("Constituent words should contain 'خواستن'", words.contains("خواستن"))
        assertTrue("Constituent words should contain 'توانستن'", words.contains("توانستن"))
    }

    @Test
    fun testSentenceRetrievalByDifficulty() {
        val easySentences = sentenceRepository.getSentencesByDifficulty(SentenceDifficulty.EASY)
        assertTrue(easySentences.isNotEmpty())
        for (s in easySentences) {
            assertEquals(SentenceDifficulty.EASY, s.difficulty)
        }
    }
}
