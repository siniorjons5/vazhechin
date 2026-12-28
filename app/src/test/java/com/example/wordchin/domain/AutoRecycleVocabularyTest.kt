package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.StageGenerationEngine
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.VocabularyStatus
import com.example.wordchin.domain.model.WordRole
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Random

class AutoRecycleVocabularyTest {

    private lateinit var lifecycleDao: InMemoryOrderedVocabularyDao
    private lateinit var lifecycleManager: VocabularyLifecycleManager
    private lateinit var stageRepository: InMemoryTrackingStageRepository

    private class InMemoryOrderedVocabularyDao : VocabularyDao {
        val storage = mutableMapOf<String, WordLifecycleEntity>()

        override suspend fun insertOrIgnoreWords(words: List<WordLifecycleEntity>) {
            words.forEach { if (!storage.containsKey(it.normalizedWord)) storage[it.normalizedWord] = it }
        }

        override suspend fun getWordLifecycle(word: String) = storage[word]

        override suspend fun getDiscoveredWords() =
            storage.values.filter { it.status == VocabularyStatus.DISCOVERED }.map { it.normalizedWord }

        override suspend fun getDiscoveredWordsOrdered() =
            storage.values
                .filter { it.status == VocabularyStatus.DISCOVERED }
                .sortedWith(
                    compareBy<WordLifecycleEntity>(
                        { it.discoveredAtTimestamp ?: it.updatedAt },
                        { it.updatedAt },
                        { it.normalizedWord }
                    )
                )

        override suspend fun getActiveWords() =
            storage.values.filter { it.status == VocabularyStatus.ACTIVE }.map { it.normalizedWord }

        override suspend fun getAvailableWords() =
            storage.values.filter { it.status == VocabularyStatus.AVAILABLE }.map { it.normalizedWord }

        override suspend fun countByStatus(status: VocabularyStatus) =
            storage.values.count { it.status == status }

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
            var count = 0
            storage.values.filter { it.activeStageId == stageId && it.status == VocabularyStatus.ACTIVE }.forEach {
                storage[it.normalizedWord] = it.copy(
                    status = VocabularyStatus.AVAILABLE,
                    activeStageId = null,
                    activeLevelId = null,
                    updatedAt = updatedAt
                )
                count++
            }
            return count
        }

        override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int {
            var count = 0
            words.forEach {
                storage[it] = WordLifecycleEntity(
                    normalizedWord = it,
                    status = VocabularyStatus.DISCOVERED,
                    activeStageId = null,
                    activeLevelId = null,
                    discoveredAtTimestamp = timestamp,
                    updatedAt = timestamp
                )
                count++
            }
            return count
        }

        override suspend fun recycleDiscoveredWordsToAvailable(words: List<String>, updatedAt: Long): Int {
            val wordSet = words.toSet()
            var count = 0
            storage.values
                .filter { it.status == VocabularyStatus.DISCOVERED && wordSet.contains(it.normalizedWord) }
                .forEach {
                    storage[it.normalizedWord] = it.copy(
                        status = VocabularyStatus.AVAILABLE,
                        activeStageId = null,
                        activeLevelId = null,
                        discoveredAtTimestamp = null,
                        updatedAt = updatedAt
                    )
                    count++
                }
            return count
        }

        override suspend fun deleteWords(words: List<String>): Int {
            var count = 0
            words.forEach { if (storage.remove(it) != null) count++ }
            return count
        }

        override suspend fun resetAllWordsToAvailable(updatedAt: Long): Int {
            val total = storage.size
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
            return total
        }
    }

    private class InMemoryTrackingStageRepository : StageRepository {
        val stages = mutableMapOf<Long, StageEntity>()
        val words = mutableMapOf<Long, MutableList<StageWordEntity>>()
        var nextId = 1L

        override suspend fun saveStageWithWords(stage: StageEntity, wordsList: List<StageWordEntity>): Long {
            val id = nextId++
            stages[id] = stage.copy(id = id)
            words[id] = wordsList.map { it.copy(stageId = id) }.toMutableList()
            return id
        }

        override suspend fun getStage(id: Long) = stages[id]
        override suspend fun getStageByNumber(stageNumber: Long) = stages.values.firstOrNull { it.stageNumber == stageNumber }
        override suspend fun getLatestUncompletedStage() = stages.values.filterNot { it.isCompleted }.maxByOrNull { it.stageNumber }
        override suspend fun getStageWords(stageId: Long) = words[stageId] ?: emptyList()
        override suspend fun getStageWord(stageId: Long, word: String) = words[stageId]?.firstOrNull { it.normalizedWord == word }

        override suspend fun markWordDiscovered(stageId: Long, word: String, reward: Long): Boolean {
            val list = words[stageId] ?: return false
            val idx = list.indexOfFirst { it.normalizedWord == word }
            if (idx != -1) {
                list[idx] = list[idx].copy(isDiscovered = true, discoveredAt = System.currentTimeMillis(), rewardAwarded = reward)
                return true
            }
            return false
        }

        override suspend fun updateStageScore(stageId: Long, score: Long) {
            stages[stageId]?.let { stages[stageId] = it.copy(scoreEarned = score) }
        }

        override suspend fun completeStage(stageId: Long, finalScore: Long) {
            stages[stageId]?.let { stages[stageId] = it.copy(isCompleted = true, scoreEarned = finalScore, completedAt = System.currentTimeMillis()) }
        }

        override suspend fun getTotalScore() = stages.values.sumOf { it.scoreEarned }
        override suspend fun getHighestStageNumber() = stages.values.maxOfOrNull { it.stageNumber } ?: 0L
        override suspend fun countCompletedStages() = stages.values.count { it.isCompleted }.toLong()
        override suspend fun countDistinctDiscoveredWords(): Int =
            words.values.asSequence().flatten().filter { it.isDiscovered }.map { it.normalizedWord }.distinct().count()
    }

    @Before
    fun setUp() {
        lifecycleDao = InMemoryOrderedVocabularyDao()
        lifecycleManager = VocabularyLifecycleManager(lifecycleDao)
        stageRepository = InMemoryTrackingStageRepository()
    }

    @Test
    fun testMonotonicHistoricalMarksAndFifo80To20RecyclePerLength() = runBlocking {
        val fourLetterWords = listOf(
            "بهار", "بارش", "برگت", "بندر", "بافت",
            "پایی", "پروا", "پویا", "پتوی", "پناه"
        )
        val fiveLetterWords = listOf(
            "دریاس", "دوستی", "دانای", "دوران", "دربار"
        )
        val allPrimary = fourLetterWords + fiveLetterWords
        lifecycleManager.registerVocabulary(allPrimary)

        // Discover 7 of 10 four-letter words (70% < 80%) and 2 of 5 five-letter words (40%)
        lifecycleManager.markWordsDiscovered(fourLetterWords.take(7))
        lifecycleManager.markWordsDiscovered(fiveLetterWords.take(2))

        // Verify strictly increasing historical timestamps
        val marks = fourLetterWords.take(7).mapNotNull { lifecycleDao.getWordLifecycle(it)?.discoveredAtTimestamp }
        assertEquals(7, marks.size)
        for (i in 1 until marks.size) {
            assertTrue("Each discovery mark must strictly increase", marks[i] > marks[i - 1])
        }

        // At 70%, nothing should recycle
        val beforeThreshold = lifecycleManager.recycleConsumedWordsIfNeeded(allPrimary)
        assertTrue(beforeThreshold.isEmpty())

        // Discover 8th four-letter word -> reaches 80% for 4-letter bucket
        lifecycleManager.markWordsDiscovered(listOf(fourLetterWords[7]))
        val recycled = lifecycleManager.recycleConsumedWordsIfNeeded(allPrimary)

        // 20% of 8 discovered = ceil(1.6) = 2 oldest 4-letter words must be released
        assertEquals(listOf(fourLetterWords[0], fourLetterWords[1]), recycled)
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(fourLetterWords[0]))
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(fourLetterWords[1]))

        // Newer 6 four-letter words and untouched 5-letter words remain DISCOVERED
        for (i in 2..7) {
            assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus(fourLetterWords[i]))
        }
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus(fiveLetterWords[0]))
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus(fiveLetterWords[1]))
    }

    @Test
    fun testActiveWordsAndReferenceBankDoNotCorruptRecycleTrigger() = runBlocking {
        val primaryFour = listOf("ابری", "ادبی", "ارزش", "اسیر", "اشکب")
        val referenceFour = listOf("امید", "انار", "اوجی", "ایمن", "ایزد", "باده", "بامب", "بانی", "ببرک", "بتون")

        lifecycleManager.registerVocabulary(primaryFour + referenceFour)
        // Mark 1 primary word ACTIVE in a live stage
        lifecycleManager.markWordsActive(99L, listOf(primaryFour[4]))
        // Mark 4 primary words DISCOVERED (4/5 = 80%) and 5 reference words DISCOVERED
        lifecycleManager.markWordsDiscovered(referenceFour.take(5))
        lifecycleManager.markWordsDiscovered(primaryFour.take(4))

        val recycled = lifecycleManager.recycleConsumedWordsIfNeeded(primaryFour)

        // Oldest 20% of discovered primary (1) and oldest 20% of discovered reference (1) recycled
        assertTrue(recycled.contains(primaryFour[0]))
        assertTrue(recycled.contains(referenceFour[0]))
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(primaryFour[0]))
        assertEquals(VocabularyStatus.AVAILABLE, lifecycleManager.getWordStatus(referenceFour[0]))
        // ACTIVE word stays strictly ACTIVE
        assertEquals(VocabularyStatus.ACTIVE, lifecycleManager.getWordStatus(primaryFour[4]))
        // Newer DISCOVERED words remain DISCOVERED
        assertEquals(VocabularyStatus.DISCOVERED, lifecycleManager.getWordStatus(primaryFour[3]))
    }

    @Test
    fun testStageGenerationTriggersAutoRecycleAndPreservesLifetimeCount() = runBlocking {
        val fourLetterWords = listOf(
            "بهار", "بارش", "برگت", "بندر", "بافت",
            "پایی", "پروا", "پویا", "پتوی", "پناه"
        )
        val dict = MasterPersianDictionary(fourLetterWords)
        val discoveryEngine = WordDiscoveryEngine(dict)
        val engine = StageGenerationEngine(
            masterDictionary = dict,
            discoveryEngine = discoveryEngine,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepository,
            letterGenerator = LetterGenerator(Random(7L)),
            random = Random(7L)
        )

        // Seed past stage history so lifetime count stays preserved across recycle
        val pastStageId = stageRepository.saveStageWithWords(
            StageEntity(stageNumber = 1L, lettersRaw = "بهارشب", specialWord = fourLetterWords[0], bonusWord = fourLetterWords[1], totalConstructibleWordsCount = 2),
            fourLetterWords.map { StageWordEntity(stageId = 0L, normalizedWord = it, wordRole = WordRole.REGULAR, isDiscovered = true) }
        )
        assertNotNull(stageRepository.getStage(pastStageId))

        // Mark 100% (10/10) discovered before calling generateStage(1L)
        lifecycleManager.markWordsDiscovered(fourLetterWords)

        val result = engine.generateStage(stageNumber = 1L, strictTargetLength = true)
        assertTrue("Stage generation must succeed after auto-recycling oldest 20%", result is StageGenerationResult.Success)
        val success = result as StageGenerationResult.Success
        assertTrue(
            "Recycled special word must come from oldest 20% (${fourLetterWords[0]}, ${fourLetterWords[1]})",
            success.specialWord == fourLetterWords[0] || success.specialWord == fourLetterWords[1]
        )
        assertEquals(10, stageRepository.countDistinctDiscoveredWords())
    }
}
