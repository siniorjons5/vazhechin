package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.LevelRepository
import com.example.wordchin.domain.engine.LevelCompletionManager
import com.example.wordchin.domain.engine.ScoreEngine
import com.example.wordchin.domain.engine.WordDiscoveryInLevelResult
import com.example.wordchin.domain.model.VocabularyStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VocabularyLifecycleTest {

    private lateinit var lifecycleManager: VocabularyLifecycleManager
    private lateinit var levelRepository: LevelRepository
    private lateinit var completionManager: LevelCompletionManager

    private val inMemoryLifecycleDao = object : VocabularyDao {
        val storage = mutableMapOf<String, WordLifecycleEntity>()

        override suspend fun insertOrIgnoreWords(words: List<WordLifecycleEntity>) {
            words.forEach { if (!storage.containsKey(it.normalizedWord)) storage[it.normalizedWord] = it }
        }

        override suspend fun getWordLifecycle(word: String) = storage[word]
        override suspend fun getDiscoveredWords() = storage.values.filter { it.status == VocabularyStatus.DISCOVERED }.map { it.normalizedWord }
        override suspend fun getDiscoveredWordsOrdered() = storage.values
            .filter { it.status == VocabularyStatus.DISCOVERED }
            .sortedWith(compareBy({ it.discoveredAtTimestamp ?: it.updatedAt }, { it.updatedAt }, { it.normalizedWord }))
        override suspend fun getActiveWords() = storage.values.filter { it.status == VocabularyStatus.ACTIVE }.map { it.normalizedWord }
        override suspend fun getAvailableWords() = storage.values.filter { it.status == VocabularyStatus.AVAILABLE }.map { it.normalizedWord }
        override suspend fun countByStatus(status: VocabularyStatus) = storage.values.count { it.status == status }

        override suspend fun updateWordStatus(word: String, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            storage[word] = WordLifecycleEntity(
                normalizedWord = word,
                status = status,
                activeStageId = activeStageId,
                activeLevelId = activeStageId,
                updatedAt = updatedAt
            )
        }

        override suspend fun updateWordsStatus(words: List<String>, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            words.forEach { updateWordStatus(it, status, activeStageId, updatedAt) }
        }

        override suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long): Int {
            var c = 0
            storage.values.filter { (it.activeStageId == stageId || it.activeLevelId == stageId) && it.status == VocabularyStatus.ACTIVE }.forEach {
                storage[it.normalizedWord] = it.copy(status = VocabularyStatus.AVAILABLE, activeStageId = null, activeLevelId = null, updatedAt = updatedAt)
                c++
            }
            return c
        }

        override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int {
            var c = 0
            words.forEach {
                storage[it] = WordLifecycleEntity(it, VocabularyStatus.DISCOVERED, null, null, timestamp, timestamp)
                c++
            }
            return c
        }

        override suspend fun recycleDiscoveredWordsToAvailable(words: List<String>, updatedAt: Long): Int {
            val wordSet = words.toSet()
            var c = 0
            storage.values.filter { it.status == VocabularyStatus.DISCOVERED && wordSet.contains(it.normalizedWord) }.forEach {
                storage[it.normalizedWord] = it.copy(
                    status = VocabularyStatus.AVAILABLE,
                    activeStageId = null,
                    activeLevelId = null,
                    discoveredAtTimestamp = null,
                    updatedAt = updatedAt
                )
                c++
            }
            return c
        }

        override suspend fun deleteWords(words: List<String>): Int {
            var c = 0
            words.forEach { if (storage.remove(it) != null) c++ }
            return c
        }

        override suspend fun resetAllWordsToAvailable(updatedAt: Long): Int {
            val count = storage.size
            storage.keys.toList().forEach { key ->
                storage[key]?.let { old ->
                    storage[key] = old.copy(
                        status = VocabularyStatus.AVAILABLE,
                        activeStageId = null,
                        activeLevelId = null,
                        discoveredAtTimestamp = null,
                        updatedAt = updatedAt
                    )
                }
            }
            return count
        }
    }

    private val inMemoryLevelRepo = object : LevelRepository {
        val levels = mutableMapOf<Long, LevelEntity>()
        val words = mutableMapOf<Long, MutableList<LevelWordEntity>>()
        var nextId = 1L

        override suspend fun saveLevelWithWords(level: LevelEntity, activeWords: List<String>, reservedWords: List<String>): Long {
            val id = nextId++
            levels[id] = level.copy(id = id)
            val list = mutableListOf<LevelWordEntity>()
            activeWords.forEach { list.add(LevelWordEntity(id, it, isActive = true)) }
            reservedWords.forEach { list.add(LevelWordEntity(id, it, isActive = false)) }
            words[id] = list
            return id
        }

        override suspend fun getLevel(id: Long) = levels[id]
        override suspend fun getLevelByNumber(levelNumber: Int) = levels.values.firstOrNull { it.levelNumber == levelNumber }
        override suspend fun getLatestUncompletedLevel() = levels.values.filterNot { it.isCompleted }.maxByOrNull { it.levelNumber }
        override suspend fun getLevelWords(levelId: Long) = words[levelId] ?: emptyList()
        override suspend fun getActiveWordsForLevel(levelId: Long) = (words[levelId] ?: emptyList()).filter { it.isActive }.map { it.normalizedWord }
        override suspend fun getReservedWordsForLevel(levelId: Long) = (words[levelId] ?: emptyList()).filter { !it.isActive }.map { it.normalizedWord }

        override suspend fun markWordDiscovered(levelId: Long, word: String): Boolean {
            val list = words[levelId] ?: return false
            val idx = list.indexOfFirst { it.normalizedWord == word }
            if (idx != -1) {
                list[idx] = list[idx].copy(isDiscovered = true, discoveredAt = System.currentTimeMillis())
                return true
            }
            return false
        }

        override suspend fun updateLevelScore(levelId: Long, score: Int) {
            levels[levelId]?.let { levels[levelId] = it.copy(scoreEarned = score) }
        }

        override suspend fun completeLevel(levelId: Long, finalScore: Int) {
            levels[levelId]?.let { levels[levelId] = it.copy(isCompleted = true, scoreEarned = finalScore, completedAt = System.currentTimeMillis()) }
        }

        override suspend fun getTotalScore() = levels.values.filter { it.isCompleted }.sumOf { it.scoreEarned }
        override suspend fun getCompletedLevelsCount() = levels.values.count { it.isCompleted }
    }

    @Before
    fun setUp() {
        lifecycleManager = VocabularyLifecycleManager(inMemoryLifecycleDao)
        levelRepository = inMemoryLevelRepo
        completionManager = LevelCompletionManager(levelRepository, lifecycleManager, ScoreEngine())
    }

    @Test
    fun testWordLifecycleTransitions() = runBlocking {
        val word = "بهار"

        // 1. Initially AVAILABLE
        lifecycleManager.registerVocabulary(listOf(word))
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(word))

        // 2. Marked ACTIVE for Level 10
        lifecycleManager.markWordsActive(10L, listOf(word))
        assertEquals(VocabularyStatus.ACTIVE, lifecycleManager.getWordStatus(word))

        // 3. Marked DISCOVERED
        lifecycleManager.markWordsDiscovered(listOf(word))
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus(word))
        assertTrue(lifecycleManager.getDiscoveredWords().contains(word))
    }

    @Test
    fun testReturnUnconsumedActiveWordsToAvailableOnLevelAbandon() = runBlocking {
        val activeWords = listOf("کتاب", "درخت", "ستاره")
        val levelId = 5L

        lifecycleManager.registerVocabulary(activeWords)
        lifecycleManager.markWordsActive(levelId, activeWords)

        for (w in activeWords) {
            assertEquals(VocabularyStatus.ACTIVE, lifecycleManager.getWordStatus(w))
        }

        // Abandon level -> unconsumed words must return to AVAILABLE
        completionManager.abandonLevel(levelId)

        for (w in activeWords) {
            assertEquals("Unconsumed active words must return to AVAILABLE", VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(w))
        }
    }

    @Test
    fun testLevelCompletionAndPermanentScorePreservation() = runBlocking {
        val activeWords = listOf("آب", "باد")
        val reservedWords = listOf("پا")

        val levelEntity = LevelEntity(
            levelNumber = 1,
            lettersRaw = "آبادپا",
            totalEligibleWordsCount = 3,
            activeQuotaCount = 2,
            reservedWordsCount = 1
        )

        val levelId = levelRepository.saveLevelWithWords(levelEntity, activeWords, reservedWords)
        lifecycleManager.registerVocabulary(activeWords + reservedWords)
        lifecycleManager.markWordsActive(levelId, activeWords)

        // Discover first word: "آب" (2 letters = 2 pts)
        val res1 = completionManager.processWordDiscovery(levelId, "آب")
        assertTrue(res1 is WordDiscoveryInLevelResult.ActiveWordFound)
        val activeRes1 = res1 as WordDiscoveryInLevelResult.ActiveWordFound
        assertEquals(2, activeRes1.pointsAwarded)
        assertEquals(1, activeRes1.remainingActiveCount)
        assertFalse(activeRes1.isLevelCompleted)

        // Discover second word: "باد" (3 letters = 5 pts) -> All active words now discovered!
        val res2 = completionManager.processWordDiscovery(levelId, "باد")
        assertTrue(res2 is WordDiscoveryInLevelResult.ActiveWordFound)
        val activeRes2 = res2 as WordDiscoveryInLevelResult.ActiveWordFound
        assertEquals(5, activeRes2.pointsAwarded)
        assertEquals(0, activeRes2.remainingActiveCount)
        assertTrue("Level must now be completed", activeRes2.isLevelCompleted)

        // Verify active words transitioned to DISCOVERED
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus("آب"))
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus("باد"))

        // Verify reserved word remains AVAILABLE
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus("پا"))

        // Verify total score persisted (2 + 5 = 7)
        assertEquals(7, levelRepository.getTotalScore())
        assertEquals(1, levelRepository.getCompletedLevelsCount())
    }
}
