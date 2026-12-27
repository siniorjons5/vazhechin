package com.example.wordchin.data.repository

import com.example.wordchin.domain.model.sentence.PersianSentence
import com.example.wordchin.domain.model.sentence.SentenceDifficulty
import com.example.wordchin.domain.model.sentence.SentenceUsageStatus
import com.example.wordchin.domain.model.sentence.SpecialRewardConfig
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.repository.SentenceRepository
import com.example.wordchin.domain.validator.PersianNormalizer

/**
 * Persian Sentences and Proverbs Bank implementation.
 *
 * Keeps sentence data strictly decoupled from the Master Dictionary,
 * while validating that special words exist in the Master Dictionary.
 */
class InMemorySentenceRepository(
    private val masterDictionary: PersianDictionaryRepository
) : SentenceRepository {

    private val sentences = mutableMapOf<String, PersianSentence>()
    private val wordToSentenceIndex = mutableMapOf<String, MutableSet<String>>()

    init {
        loadDefaultSentences()
    }

    private fun loadDefaultSentences() {
        val initialList = listOf(
            RawSentenceData(
                id = "prov_1",
                raw = "کار نیکو کردن از پر کردن است",
                difficulty = SentenceDifficulty.EASY,
                rewardPoints = 40
            ),
            RawSentenceData(
                id = "prov_2",
                raw = "خواستن توانستن است",
                difficulty = SentenceDifficulty.EASY,
                rewardPoints = 30
            ),
            RawSentenceData(
                id = "prov_3",
                raw = "قطره قطره جمع گردد وانگهی دریا شود",
                difficulty = SentenceDifficulty.MEDIUM,
                rewardPoints = 50
            ),
            RawSentenceData(
                id = "prov_4",
                raw = "پایان شب سیه سپید است",
                difficulty = SentenceDifficulty.EASY,
                rewardPoints = 35
            ),
            RawSentenceData(
                id = "prov_5",
                raw = "سحرخیز باش تا کامروا باشی",
                difficulty = SentenceDifficulty.MEDIUM,
                rewardPoints = 50
            ),
            RawSentenceData(
                id = "prov_6",
                raw = "توانا بود هر که دانا بود",
                difficulty = SentenceDifficulty.EASY,
                rewardPoints = 40
            ),
            RawSentenceData(
                id = "prov_7",
                raw = "آب در کوزه و ما تشنه‌لبان می‌گردیم",
                difficulty = SentenceDifficulty.HARD,
                rewardPoints = 75
            ),
            RawSentenceData(
                id = "prov_8",
                raw = "درخت هر چه بارش بیشتر باشد سرش خمیده‌تر است",
                difficulty = SentenceDifficulty.HARD,
                rewardPoints = 80
            )
        )

        for (item in initialList) {
            val normalizedText = PersianNormalizer.normalize(item.raw)
            val constituent = extractConstituentWords(normalizedText)
            val sentence = PersianSentence(
                id = item.id,
                originalText = item.raw,
                normalizedText = normalizedText,
                constituentWords = constituent,
                difficulty = item.difficulty,
                rewardConfig = SpecialRewardConfig(bonusPoints = item.rewardPoints),
                usageStatus = SentenceUsageStatus.UNASSIGNED
            )
            addSentence(sentence)
        }
    }

    private fun extractConstituentWords(normalizedText: String): List<String> {
        return normalizedText.split("\\s+".toRegex())
            .map { PersianNormalizer.normalize(it) }
            .filter { it.length >= 2 && masterDictionary.contains(it) }
            .distinct()
    }

    override fun getAllSentences(): List<PersianSentence> = sentences.values.toList()

    override fun getSentenceById(id: String): PersianSentence? = sentences[id]

    override fun getSentencesByDifficulty(difficulty: SentenceDifficulty): List<PersianSentence> {
        return sentences.values.filter { it.difficulty == difficulty }
    }

    override fun isSpecialWord(normalizedWord: String): Boolean {
        val clean = PersianNormalizer.normalize(normalizedWord)
        // Must exist in word-to-sentence index AND in Master Dictionary
        return wordToSentenceIndex.containsKey(clean) && masterDictionary.contains(clean)
    }

    override fun getSentencesContainingWord(normalizedWord: String): List<PersianSentence> {
        val clean = PersianNormalizer.normalize(normalizedWord)
        val sentenceIds = wordToSentenceIndex[clean] ?: return emptyList()
        return sentenceIds.mapNotNull { sentences[it] }
    }

    override fun updateUsageStatus(sentenceId: String, status: SentenceUsageStatus) {
        val existing = sentences[sentenceId] ?: return
        sentences[sentenceId] = existing.copy(usageStatus = status)
    }

    override fun addSentence(sentence: PersianSentence) {
        sentences[sentence.id] = sentence
        for (word in sentence.constituentWords) {
            wordToSentenceIndex.getOrPut(word) { mutableSetOf() }.add(sentence.id)
        }
    }

    override fun size(): Int = sentences.size

    private data class RawSentenceData(
        val id: String,
        val raw: String,
        val difficulty: SentenceDifficulty,
        val rewardPoints: Int
    )
}
