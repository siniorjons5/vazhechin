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

    private val discoveryOrderLock = Any()
    private var lastDiscoveryMark = 0L

    private fun nextDiscoveryMark(): Long = synchronized(discoveryOrderLock) {
        val now = System.currentTimeMillis()
        val next = if (now > lastDiscoveryMark) now else lastDiscoveryMark + 1L
        lastDiscoveryMark = next
        next
    }

    /**
     * Transitions words to DISCOVERED state with strictly increasing numeric discovery marks
     * so oldest-first FIFO recycling remains deterministic even within the same millisecond.
     */
    suspend fun markWordsDiscovered(words: List<String>) {
        val clean = words.map { PersianNormalizer.normalize(it) }.filter { it.length >= 2 }
        if (clean.isEmpty()) return
        registerVocabulary(clean)
        for (word in clean) {
            vocabularyDao.markWordsDiscovered(listOf(word), nextDiscoveryMark())
        }
    }

    /**
     * Checks each visible-letter-length bucket in [masterWords] (the Special & Bonus bank).
     * Whenever DISCOVERED words of a length reach or exceed [consumptionThresholdPercent]% (80%),
     * releases the oldest [releasePercent]% (20%) of DISCOVERED words of that length back to AVAILABLE.
     *
     * @return List of normalized words released back to AVAILABLE.
     */
    suspend fun recycleConsumedWordsIfNeeded(
        masterWords: Collection<String>,
        minWordLength: Int = DEFAULT_MIN_WORD_LENGTH,
        maxWheelSlots: Int = DEFAULT_MAX_WHEEL_SLOTS,
        consumptionThresholdPercent: Int = DEFAULT_CONSUMPTION_THRESHOLD_PERCENT,
        releasePercent: Int = DEFAULT_RELEASE_PERCENT,
        minBucketSize: Int = DEFAULT_MIN_BUCKET_SIZE
    ): List<String> {
        if (masterWords.isEmpty()) return emptyList()
        val discoveredOrdered = vocabularyDao.getDiscoveredWordsOrdered()
        val minDiscoveredNeeded = kotlin.math.ceil(
            minBucketSize * (consumptionThresholdPercent / 100.0)
        ).toInt().coerceAtLeast(1)
        if (discoveredOrdered.size < minDiscoveredNeeded) return emptyList()

        val primaryWordsByLength = HashMap<Int, MutableSet<String>>()
        for (rawWord in masterWords) {
            if (rawWord.length < minWordLength) continue
            val visibleLen = countVisibleChars(rawWord)
            if (visibleLen < minWordLength) continue
            if (countUniqueVisibleChars(rawWord) > maxWheelSlots) continue
            primaryWordsByLength.getOrPut(visibleLen) { HashSet() }.add(rawWord)
        }
        if (primaryWordsByLength.isEmpty()) return emptyList()

        val discoveredPrimaryByLength = HashMap<Int, MutableList<String>>()
        val discoveredSecondaryByLength = HashMap<Int, MutableList<String>>()
        for (entry in discoveredOrdered) {
            val word = entry.normalizedWord
            val visibleLen = countVisibleChars(word)
            if (visibleLen < minWordLength) continue
            val primaryBucket = primaryWordsByLength[visibleLen]
            if (primaryBucket != null && primaryBucket.contains(word)) {
                discoveredPrimaryByLength.getOrPut(visibleLen) { ArrayList() }.add(word)
            } else {
                discoveredSecondaryByLength.getOrPut(visibleLen) { ArrayList() }.add(word)
            }
        }

        val wordsToRecycle = ArrayList<String>()
        for ((length, primaryBucket) in primaryWordsByLength) {
            val totalInLength = primaryBucket.size
            if (totalInLength < minBucketSize) continue
            val discoveredPrimary = discoveredPrimaryByLength[length] ?: continue
            if (discoveredPrimary.size * 100L < totalInLength.toLong() * consumptionThresholdPercent) {
                continue
            }

            val primaryReleaseCount = kotlin.math.ceil(
                discoveredPrimary.size * (releasePercent / 100.0)
            ).toInt().coerceIn(1, discoveredPrimary.size)
            wordsToRecycle.addAll(discoveredPrimary.take(primaryReleaseCount))

            val discoveredSecondary = discoveredSecondaryByLength[length].orEmpty()
            if (discoveredSecondary.isNotEmpty()) {
                val secondaryReleaseCount = kotlin.math.ceil(
                    discoveredSecondary.size * (releasePercent / 100.0)
                ).toInt().coerceIn(1, discoveredSecondary.size)
                wordsToRecycle.addAll(discoveredSecondary.take(secondaryReleaseCount))
            }
        }

        if (wordsToRecycle.isEmpty()) return emptyList()

        val now = System.currentTimeMillis()
        for (chunk in wordsToRecycle.chunked(SQLITE_BATCH_SIZE)) {
            vocabularyDao.recycleDiscoveredWordsToAvailable(chunk, now)
        }
        return wordsToRecycle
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

    private fun countVisibleChars(word: String): Int {
        var count = 0
        for (i in 0 until word.length) {
            val c = word[i]
            if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                count++
            }
        }
        return count
    }

    private fun countUniqueVisibleChars(word: String): Int {
        val seen = HashSet<Char>()
        for (i in 0 until word.length) {
            val c = word[i]
            if (c != PersianNormalizer.ZWNJ && !c.isWhitespace()) {
                seen.add(c)
            }
        }
        return seen.size
    }

    companion object {
        private const val SQLITE_BATCH_SIZE = 500
        const val DEFAULT_MIN_WORD_LENGTH = 3
        const val DEFAULT_MAX_WHEEL_SLOTS = 8
        const val DEFAULT_CONSUMPTION_THRESHOLD_PERCENT = 80
        const val DEFAULT_RELEASE_PERCENT = 20
        const val DEFAULT_MIN_BUCKET_SIZE = 5
    }
}
