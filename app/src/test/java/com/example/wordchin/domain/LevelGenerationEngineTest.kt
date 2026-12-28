package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.LevelRepository
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.LevelDifficultyPolicy
import com.example.wordchin.domain.engine.LevelGenerationEngine
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.model.LevelGenerationFailure
import com.example.wordchin.domain.model.LevelGenerationResult
import com.example.wordchin.domain.model.VocabularyStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Random

class LevelGenerationEngineTest {

    private lateinit var dictionary: MasterPersianDictionary
    private lateinit var discoveryEngine: WordDiscoveryEngine
    private lateinit var lifecycleManager: VocabularyLifecycleManager
    private lateinit var levelRepository: LevelRepository
    private lateinit var engine: LevelGenerationEngine

    // In-memory test doubles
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
        dictionary = MasterPersianDictionary()
        discoveryEngine = WordDiscoveryEngine(dictionary)
        lifecycleManager = VocabularyLifecycleManager(inMemoryLifecycleDao)
        levelRepository = inMemoryLevelRepo

        val deterministicRandom = Random(42L)
        val letterGenerator = LetterGenerator(random = deterministicRandom)

        engine = LevelGenerationEngine(
            letterGenerator = letterGenerator,
            discoveryEngine = discoveryEngine,
            lifecycleManager = lifecycleManager,
            levelRepository = levelRepository,
            random = deterministicRandom
        )
    }

    @Test
    fun testExact70PercentQuotaCalculation() {
        // Requirement exact values:
        // 3 eligible -> 3 active
        assertEquals(3, engine.calculateActiveQuota(3))

        // 4 eligible -> 3 active
        assertEquals(3, engine.calculateActiveQuota(4))

        // 10 eligible -> 7 active
        assertEquals(7, engine.calculateActiveQuota(10))

        // 11 eligible -> 8 active
        assertEquals(8, engine.calculateActiveQuota(11))

        // Additional edge tests
        assertEquals(0, engine.calculateActiveQuota(0))
        assertEquals(1, engine.calculateActiveQuota(1))
        assertEquals(2, engine.calculateActiveQuota(2))
    }

    @Test
    fun testReproducibleRandomGenerationWithSeed() {
        val seed = 12345L
        val gen1 = LetterGenerator(random = Random(seed))
        val gen2 = LetterGenerator(random = Random(seed))

        val letters1 = gen1.generateLetterCollection(7).map { it.char }
        val letters2 = gen2.generateLetterCollection(7).map { it.char }

        assertEquals("Same seed must generate identical letter collections", letters1, letters2)
    }

    @Test
    fun testSuccessfulLevelGenerationFollowsExact11StepSequence() = runBlocking {
        val result = engine.generateLevel(1)

        assertTrue("Level generation must succeed", result is LevelGenerationResult.Success)
        val success = result as LevelGenerationResult.Success

        // Verify min eligible threshold (>= 3 words)
        assertTrue(success.totalEligibleCount >= 3)

        // Verify 70% quota
        val expectedQuota = engine.calculateActiveQuota(success.totalEligibleCount)
        assertEquals(expectedQuota, success.activeQuotaCount)
        assertEquals(expectedQuota, success.activeWords.size)

        // Verify remaining 30% are in reservedWords
        assertEquals(success.totalEligibleCount - expectedQuota, success.reservedWords.size)

        // Verify active words are marked ACTIVE in lifecycle manager
        for (word in success.activeWords) {
            assertEquals(VocabularyStatus.ACTIVE, lifecycleManager.getWordStatus(word))
        }

        // Verify reserved words remain AVAILABLE (NOT DISCOVERED)
        for (word in success.reservedWords) {
            val status = lifecycleManager.getWordStatus(word)
            assertTrue(status == null || status == VocabularyStatus.AVAILABLE)
        }
    }

    @Test
    fun testRejectCandidatesWithFewerThan3Words() = runBlocking {
        // Create an engine with an impossible dictionary (no matching words)
        val emptyDict = MasterPersianDictionary(listOf("غیرممکن"))
        val strictDiscovery = WordDiscoveryEngine(emptyDict)
        val strictEngine = LevelGenerationEngine(
            letterGenerator = LetterGenerator(random = Random(1L)),
            discoveryEngine = strictDiscovery,
            lifecycleManager = lifecycleManager,
            levelRepository = levelRepository,
            maxAttempts = 5
        )

        val result = strictEngine.generateLevel(1)
        assertTrue("Must fail when fewer than 3 words are possible", result is LevelGenerationResult.Failure)
        val failure = result as LevelGenerationResult.Failure
        assertEquals(LevelGenerationFailure.EXCEEDED_MAX_ATTEMPTS, failure.reason)
        assertEquals(5, failure.attemptsCount)
    }
}
