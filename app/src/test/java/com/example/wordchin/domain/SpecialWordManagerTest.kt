package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.dictionary.SpecialWordManager
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.SpecialWordUsageStore
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.StageCompletionManager
import com.example.wordchin.domain.engine.StageGenerationEngine
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.engine.WordDiscoveryInStageResult
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.VocabularyStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream
import java.util.Random
import java.util.concurrent.atomic.AtomicInteger

class SpecialWordManagerTest {

    private val sampleJson = """
        [
          { "word": "بهار", "length": 4, "clues": ["فصل", "شکوفه", "سبز", "نوروز", "باران"] },
          { "word": "بارش", "length": 4, "clues": ["ابر", "قطره", "چتر", "خیس", "رعد"] },
          { "word": "دریا", "length": 4, "clues": ["آب", "موج", "ساحل", "ماهی", "آبی"] },
          { "word": "باران", "length": 5, "clues": ["قطره", "ابر", "چتر", "خیس", "رطوبت"] },
          { "word": "آبشار", "length": 5, "clues": ["ریزش", "رود", "ارتفاع", "طبیعت", "صخره"] }
        ]
    """.trimIndent()

    private class InMemoryUsageStore : SpecialWordUsageStore {
        private val map = HashMap<Int, Set<String>>()
        override fun loadUsedWords(length: Int): Set<String> = map[length].orEmpty()
        override fun saveUsedWords(length: Int, words: Set<String>) { map[length] = words.toSet() }
        override fun clearUsedWords(length: Int) { map.remove(length) }
        override fun clearAll() { map.clear() }
    }

    private class SimpleVocabDao : VocabularyDao {
        private val storage = HashMap<String, WordLifecycleEntity>()
        override suspend fun insertOrIgnoreWords(words: List<WordLifecycleEntity>) {
            words.forEach { storage.putIfAbsent(it.normalizedWord, it) }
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
            storage[word] = WordLifecycleEntity(word, status, activeStageId, activeStageId, null, updatedAt)
        }
        override suspend fun updateWordsStatus(words: List<String>, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            words.forEach { updateWordStatus(it, status, activeStageId, updatedAt) }
        }
        override suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long): Int {
            var c = 0
            storage.values.filter { it.activeStageId == stageId && it.status == VocabularyStatus.ACTIVE }.forEach {
                storage[it.normalizedWord] = it.copy(status = VocabularyStatus.AVAILABLE, activeStageId = null, activeLevelId = null, updatedAt = updatedAt)
                c++
            }
            return c
        }
        override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int {
            words.forEach { storage[it] = WordLifecycleEntity(it, VocabularyStatus.DISCOVERED, null, null, timestamp, timestamp) }
            return words.size
        }
        override suspend fun recycleDiscoveredWordsToAvailable(words: List<String>, updatedAt: Long): Int {
            val set = words.toSet()
            var c = 0
            storage.values.filter { it.status == VocabularyStatus.DISCOVERED && set.contains(it.normalizedWord) }.forEach {
                storage[it.normalizedWord] = it.copy(status = VocabularyStatus.AVAILABLE, activeStageId = null, activeLevelId = null, discoveredAtTimestamp = null, updatedAt = updatedAt)
                c++
            }
            return c
        }
        override suspend fun deleteWords(words: List<String>): Int = words.count { storage.remove(it) != null }
        override suspend fun resetAllWordsToAvailable(updatedAt: Long): Int {
            storage.keys.toList().forEach { k -> storage[k] = storage[k]!!.copy(status = VocabularyStatus.AVAILABLE, discoveredAtTimestamp = null, updatedAt = updatedAt) }
            return storage.size
        }
    }

    private class SimpleStageRepo : StageRepository {
        private val stages = HashMap<Long, StageEntity>()
        private val words = HashMap<Long, MutableList<StageWordEntity>>()
        private var nextId = 1L

        override suspend fun saveStageWithWords(stage: StageEntity, words: List<StageWordEntity>): Long {
            val id = nextId++
            stages[id] = stage.copy(id = id)
            this.words[id] = words.map { it.copy(stageId = id) }.toMutableList()
            return id
        }
        override suspend fun getStage(id: Long) = stages[id]
        override suspend fun getStageByNumber(stageNumber: Long) = stages.values.firstOrNull { it.stageNumber == stageNumber }
        override suspend fun getLatestUncompletedStage() = stages.values.filterNot { it.isCompleted }.maxByOrNull { it.stageNumber }
        override suspend fun getStageWords(stageId: Long) = words[stageId].orEmpty()
        override suspend fun getStageWord(stageId: Long, word: String) = words[stageId]?.firstOrNull { it.normalizedWord == word }
        override suspend fun markWordDiscovered(stageId: Long, word: String, reward: Long): Boolean {
            val list = words[stageId] ?: return false
            val idx = list.indexOfFirst { it.normalizedWord == word }
            if (idx == -1) return false
            list[idx] = list[idx].copy(isDiscovered = true, discoveredAt = System.currentTimeMillis(), rewardAwarded = reward)
            return true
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
        override suspend fun countDistinctDiscoveredWords() = words.values.flatten().filter { it.isDiscovered }.map { it.normalizedWord }.distinct().count()
    }

    @Test
    fun testRealAssetJsonLoadsValidUtf8With5CluesPerWord() = runBlocking {
        val assetFile = File("src/main/assets/special_words_clean.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/special_words_clean.json")
        assertTrue("special_words_clean.json must exist in assets", assetFile.exists())

        val loadCount = AtomicInteger(0)
        val manager = SpecialWordManager(
            jsonProvider = {
                loadCount.incrementAndGet()
                FileInputStream(assetFile)
            }
        )

        manager.ensureLoaded()
        manager.ensureLoaded()
        manager.ensureLoaded()

        assertEquals("JSON must be loaded lazily and cached exactly once", 1, loadCount.get())
        assertEquals(1000, manager.getTotalCount())
        assertEquals(85, manager.getTotalCount(4))
        assertEquals(111, manager.getTotalCount(5))
        assertEquals(141, manager.getTotalCount(6))
        assertEquals(298, manager.getTotalCount(7))
        assertEquals(313, manager.getTotalCount(8))

        val apartmentClues = manager.getClues("آپارتمان")
        assertEquals(listOf("ساختمان", "واحد", "طبقه", "آسانسور", "همسایه"), apartmentClues)
    }

    @Test
    fun testNonRepeatingRandomSelectionAndAutoResetPerLength() = runBlocking {
        val store = InMemoryUsageStore()
        val manager = SpecialWordManager.fromJson(sampleJson, usageStore = store, random = Random(42L))
        manager.ensureLoaded()

        // Exhaust all 3 four-letter words without repeats
        val firstCycle = mutableSetOf<String>()
        repeat(3) {
            val pick = manager.getRandomWordByLength(4)
            assertNotNull(pick)
            assertTrue("Word must not repeat before exhaustion", firstCycle.add(pick!!.word))
        }
        assertEquals(setOf("بهار", "بارش", "دریا"), firstCycle)
        assertEquals(3, manager.getUsedCount(4))

        // Mark a 5-letter word used to verify resetting 4-letter bucket leaves 5-letter untouched
        val fivePick = manager.getRandomWordByLength(5)
        assertNotNull(fivePick)
        assertEquals(1, manager.getUsedCount(5))

        // 4th request for length 4 must auto-reset only length 4 and return a valid word
        val afterReset = manager.getRandomWordByLength(4)
        assertNotNull(afterReset)
        assertTrue(firstCycle.contains(afterReset!!.word))
        assertEquals(1, manager.getUsedCount(4))
        assertEquals("5-letter bucket must remain untouched", 1, manager.getUsedCount(5))
    }

    @Test
    fun testSequentialCluesAndArabicNormalizationLookup() = runBlocking {
        val manager = SpecialWordManager.fromJson(sampleJson)
        manager.ensureLoaded()

        // Lookup using Arabic ي should still resolve to Persian ی
        assertEquals("آب", manager.getNextClue("دریا", 0))
        assertEquals("موج", manager.getNextClue("دريا", 1))
        assertEquals("ساحل", manager.getNextClue("دریا", 2))
        assertEquals("ماهی", manager.getNextClue("دریا", 3))
        assertEquals("آبی", manager.getNextClue("دریا", 4))
        assertNull(manager.getNextClue("دریا", 5))
    }

    @Test
    fun testStageGenerationAndCompletionWorkAfterLengthCycleResets() = runBlocking {
        val manager = SpecialWordManager.fromJson(sampleJson, random = Random(9L))
        manager.ensureLoaded()

        val masterDict = MasterPersianDictionary(listOf("آب", "باد", "سنگ"))
        val discoveryEngine = WordDiscoveryEngine(masterDict)
        val lifecycleManager = VocabularyLifecycleManager(SimpleVocabDao())
        val stageRepo = SimpleStageRepo()
        val engine = StageGenerationEngine(
            masterDictionary = masterDict,
            discoveryEngine = discoveryEngine,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepo,
            letterGenerator = LetterGenerator(Random(9L)),
            random = Random(9L),
            specialWordManager = manager
        )
        val completionManager = StageCompletionManager(stageRepo, lifecycleManager)

        // Pre-mark all 4-letter special words as discovered AND used to simulate a full cycle wrap-around
        val fourLetterWords = listOf("بهار", "بارش", "دریا")
        lifecycleManager.markWordsDiscovered(fourLetterWords)
        fourLetterWords.forEach { manager.markWordUsed(it) }

        val res = engine.generateStage(stageNumber = 1L)
        assertTrue("Stage generation must succeed by resetting special word bucket", res is StageGenerationResult.Success)
        val success = res as StageGenerationResult.Success
        assertTrue(fourLetterWords.contains(success.specialWord))

        val disc = completionManager.processWordDiscovery(success.stageId, success.specialWord)
        assertTrue("Recycled special word must still complete the stage", disc is WordDiscoveryInStageResult.WordDiscovered)
        assertTrue((disc as WordDiscoveryInStageResult.WordDiscovered).isStageNowCompleted)
    }
}
