package com.example.wordchin.data.lifecycle

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.domain.model.VocabularyStatus
import com.example.wordchin.domain.validator.PersianNormalizer

/**
 * Manages persistent word statuses (AVAILABLE, ACTIVE, DISCOVERED)
 * ensuring controlled, persistent consumption of the Persian vocabulary bank.
 */
class VocabularyLifecycleManager(
    private val vocabularyDao: VocabularyDao
) {

    /**
     * Seeds or registers master dictionary words into the lifecycle database as AVAILABLE.
     */
    suspend fun registerVocabulary(words: Collection<String>) {
        val entities = words.mapNotNull { word ->
            val clean = PersianNormalizer.normalize(word)
            if (clean.length >= 2) {
                WordLifecycleEntity(
                    normalizedWord = clean,
                    status = VocabularyStatus.AVAILABLE
                )
            } else null
        }
        if (entities.isNotEmpty()) {
            vocabularyDao.insertOrIgnoreWords(entities)
        }
    }

    /**
     * Returns all words marked as DISCOVERED across previous sessions.
     */
    suspend fun getDiscoveredWords(): Set<String> {
        return vocabularyDao.getDiscoveredWords().toSet()
    }

    /**
     * Returns all words currently assigned as ACTIVE in ongoing levels.
     */
    suspend fun getActiveWords(): Set<String> {
        return vocabularyDao.getActiveWords().toSet()
    }

    /**
     * Returns the lifecycle status of a word, or null if unrecorded.
     */
    suspend fun getWordStatus(word: String): VocabularyStatus? {
        val clean = PersianNormalizer.normalize(word)
        return vocabularyDao.getWordLifecycle(clean)?.status
    }

    /**
     * Transitions selected level words into the ACTIVE state for [levelId].
     */
    suspend fun markWordsActive(levelId: Long, words: List<String>) {
        val clean = words.map { PersianNormalizer.normalize(it) }
        vocabularyDao.transitionWordsToActive(levelId, clean)
    }

    /**
     * Transitions words to DISCOVERED state permanently.
     */
    suspend fun markWordsDiscovered(words: List<String>) {
        val clean = words.map { PersianNormalizer.normalize(it) }
        vocabularyDao.markWordsDiscovered(clean)
    }

    /**
     * Returns any uncompleted ACTIVE words for [levelId] back to AVAILABLE.
     */
    suspend fun returnActiveWordsToAvailable(levelId: Long): Int {
        return vocabularyDao.returnActiveWordsToAvailable(levelId)
    }
}
