package com.example.wordchin.domain.repository

import com.example.wordchin.domain.model.sentence.PersianSentence
import com.example.wordchin.domain.model.sentence.SentenceDifficulty
import com.example.wordchin.domain.model.sentence.SentenceUsageStatus

interface SentenceRepository {
    fun getAllSentences(): List<PersianSentence>
    fun getSentenceById(id: String): PersianSentence?
    fun getSentencesByDifficulty(difficulty: SentenceDifficulty): List<PersianSentence>
    fun isSpecialWord(normalizedWord: String): Boolean
    fun getSentencesContainingWord(normalizedWord: String): List<PersianSentence>
    fun updateUsageStatus(sentenceId: String, status: SentenceUsageStatus)
    fun addSentence(sentence: PersianSentence)
    fun size(): Int
}
