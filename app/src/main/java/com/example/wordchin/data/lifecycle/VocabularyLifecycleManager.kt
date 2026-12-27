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
     * Inserts are chunked so very large word banks do not exhaust SQLite bind parameters or memory.
     */
    suspend fun registerVocabulary(words: Collection<String>) {
        if (words.isEmpty()) return
        val batch = ArrayList<WordLifecycleEntity>(SQLITE_BATCH_SIZE)
        for (word in words) {
            val clean = PersianNormalizer.normalize(word)
            if (clean.length >= 2) {
                batch.add(
                    WordLifecycleEntity(
                        normalizedWord = clean,
                        status = VocabularyStatus.AVAILABLE
                    )
                )
                if (batch.size >= SQLITE_BATCH_SIZE) {
                    vocabularyDao.insertOrIgnoreWords(batch)
                    batch.clear()
                }
            }
        }
        if (batch.isNotEmpty()) {
            vocabularyDao.insertOrIgnoreWords(batch)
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
        for (chunk in clean.chunked(SQLITE_BATCH_SIZE)) {
            vocabularyDao.transitionWordsToActive(levelId, chunk)
        }
    }

    /**
     * Transitions words to DISCOVERED state permanently.
     */
    suspend fun markWordsDiscovered(words: List<String>) {
        val clean = words.map { PersianNormalizer.normalize(it) }
        for (chunk in clean.chunked(SQLITE_BATCH_SIZE)) {
            vocabularyDao.markWordsDiscovered(chunk)
        }
    }

    /**
     * Returns any uncompleted ACTIVE words for [levelId] back to AVAILABLE.
     */
    suspend fun returnActiveWordsToAvailable(levelId: Long): Int {
        return vocabularyDao.returnActiveWordsToAvailable(levelId)
    }

    /**
     * Permanently removes user-deleted words from the lifecycle database in safe SQLite chunks.
     */
    suspend fun deleteWords(words: Collection<String>): Int {
        if (words.isEmpty()) return 0
        val clean = words.map { PersianNormalizer.normalize(it) }.filter { it.isNotEmpty() }
        var totalRemoved = 0
        for (chunk in clean.chunked(SQLITE_BATCH_SIZE)) {
            totalRemoved += vocabularyDao.deleteWords(chunk)
        }
        return totalRemoved
    }

    /**
     * Resets all vocabulary word statuses back to AVAILABLE when restarting the game from zero.
     */
    suspend fun resetAllWordsToAvailable(): Int {
        return vocabularyDao.resetAllWordsToAvailable()
    }

    companion object {
        private const val SQLITE_BATCH_SIZE = 500
    }
}
