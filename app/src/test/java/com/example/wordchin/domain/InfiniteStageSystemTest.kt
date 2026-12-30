package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.StageCompletionManager
import com.example.wordchin.domain.engine.StageGenerationEngine
import com.example.wordchin.domain.engine.StandardStageRewardPolicy
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.engine.WordDiscoveryInStageResult
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.VocabularyStatus
import com.example.wordchin.domain.model.WordRole
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Random

class InfiniteStageSystemTest {

    private lateinit var dictionary: MasterPersianDictionary
    private lateinit var discoveryEngine: WordDiscoveryEngine
    private lateinit var lifecycleManager: VocabularyLifecycleManager
    private lateinit var stageRepository: StageRepository
    private lateinit var stageEngine: StageGenerationEngine
    private lateinit var completionManager: StageCompletionManager
    private val rewardPolicy = StandardStageRewardPolicy()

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
            storage[word] = WordLifecycleEntity(word, status, activeStageId, updatedAt = updatedAt)
        }

        override suspend fun updateWordsStatus(words: List<String>, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            words.forEach { updateWordStatus(it, status, activeStageId, updatedAt) }
        }

        override suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long): Int {
            var c = 0
            storage.values.filter { it.activeStageId == stageId && it.status == VocabularyStatus.ACTIVE }.forEach {
                storage[it.normalizedWord] = it.copy(status = VocabularyStatus.AVAILABLE, activeStageId = null, updatedAt = updatedAt)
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

    private val inMemoryStageRepo = object : StageRepository {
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

        override suspend fun getTotalScore(): Long = stages.values.sumOf { it.scoreEarned }
        override suspend fun getHighestStageNumber(): Long = stages.values.maxOfOrNull { it.stageNumber } ?: 0L
        override suspend fun countCompletedStages(): Long = stages.values.count { it.isCompleted }.toLong()
    }

    @Before
    fun setUp() {
        dictionary = MasterPersianDictionary()
        discoveryEngine = WordDiscoveryEngine(dictionary)
        lifecycleManager = VocabularyLifecycleManager(inMemoryLifecycleDao)
        stageRepository = inMemoryStageRepo

        stageEngine = StageGenerationEngine(
            masterDictionary = dictionary,
            discoveryEngine = discoveryEngine,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepository,
            letterGenerator = LetterGenerator(Random(100L)),
            random = Random(100L)
        )

        completionManager = StageCompletionManager(
            stageRepository = stageRepository,
            lifecycleManager = lifecycleManager,
            rewardPolicy = rewardPolicy
        )
    }

    // 1. محاسبه پاداش مرحله ۱ تا ۱۰ (جدول تعداد حروف و ضریب ۲ برای بونوس)
    @Test
    fun testRewardCalculationStage1() {
        val stageNumber = 1L
        assertEquals(1L, rewardPolicy.calculateBaseReward(stageNumber))
        assertEquals(1L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 3))
        assertEquals(1L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 4))
        assertEquals(3L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 5))
        assertEquals(3L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 6))
        assertEquals(4L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 7))
        assertEquals(5L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 8))
        assertEquals(2L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 3))
        assertEquals(2L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 4))
        assertEquals(6L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 5))
        assertEquals(6L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 6))
        assertEquals(8L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 7))
        assertEquals(10L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 8))
        assertEquals(10L, rewardPolicy.calculateStageCompletionReward(stageNumber))
        assertEquals(10L, rewardPolicy.calculateStageCompletionReward(10L))
    }

    // 2. محاسبه پاداش ده مرحله دوم (۱۱ تا ۲۰ -> ۱۵ سکه، ۲۱ تا ۳۰ -> ۲۰ سکه)
    @Test
    fun testRewardCalculationStage6() {
        val stageNumber = 6L
        assertEquals(1L, rewardPolicy.calculateBaseReward(stageNumber))
        assertEquals(1L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 4))
        assertEquals(2L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 4))
        assertEquals(10L, rewardPolicy.calculateStageCompletionReward(stageNumber))
        assertEquals(15L, rewardPolicy.calculateStageCompletionReward(11L))
        assertEquals(15L, rewardPolicy.calculateStageCompletionReward(20L))
        assertEquals(20L, rewardPolicy.calculateStageCompletionReward(21L))
    }

    // 3. محاسبه پاداش مرحله ۵۰ (پاداش اتمام مرحله ۳۰ سکه)
    @Test
    fun testRewardCalculationStage50() {
        val stageNumber = 50L
        assertEquals(1L, rewardPolicy.calculateBaseReward(stageNumber))
        assertEquals(3L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 5))
        assertEquals(6L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 5))
        assertEquals(30L, rewardPolicy.calculateStageCompletionReward(stageNumber))
    }

    // 4. محاسبه پاداش مرحله ۱۰۰۰ (پاداش اتمام مرحله ۵۰۵ سکه)
    @Test
    fun testRewardCalculationStage1000() {
        val stageNumber = 1000L
        assertEquals(1L, rewardPolicy.calculateBaseReward(stageNumber))
        assertEquals(5L, rewardPolicy.calculateWordReward(stageNumber, WordRole.REGULAR, wordLength = 8))
        assertEquals(10L, rewardPolicy.calculateWordReward(stageNumber, WordRole.BONUS, wordLength = 8))
        assertEquals(505L, rewardPolicy.calculateStageCompletionReward(stageNumber))
    }

    // 4b. پاداش اتمام مرحله دوکلمه‌ای (۵۱+) فقط یک بار هنگام کشف آخرین کلمه ویژه پرداخت می‌شود
    @Test
    fun testDualSpecialStageAwardsCompletionRewardOnlyOnce() = runBlocking {
        val stageId = stageRepository.saveStageWithWords(
            StageEntity(
                stageNumber = 51L,
                lettersRaw = "ابردت",
                specialWord = "ابرد",
                bonusWord = "تبر",
                totalConstructibleWordsCount = 4
            ),
            listOf(
                StageWordEntity(stageId = 0L, normalizedWord = "ابرد", wordRole = WordRole.SPECIAL),
                StageWordEntity(stageId = 0L, normalizedWord = "تبد", wordRole = WordRole.SPECIAL),
                StageWordEntity(stageId = 0L, normalizedWord = "تبر", wordRole = WordRole.BONUS),
                StageWordEntity(stageId = 0L, normalizedWord = "در", wordRole = WordRole.REGULAR)
            )
        )

        val regRes = completionManager.processWordDiscovery(stageId, "در") as WordDiscoveryInStageResult.WordDiscovered
        assertEquals(1L, regRes.rewardAwarded)

        val firstSpecial = completionManager.processWordDiscovery(stageId, "ابرد") as WordDiscoveryInStageResult.WordDiscovered
        assertEquals(0L, firstSpecial.rewardAwarded)
        assertFalse(firstSpecial.isStageNowCompleted)

        val secondSpecial = completionManager.processWordDiscovery(stageId, "تبد") as WordDiscoveryInStageResult.WordDiscovered
        assertEquals(35L, secondSpecial.rewardAwarded) // Stage 51 tier = 10 + 5*5 = 35
        assertTrue(secondSpecial.isStageNowCompleted)
        assertEquals(36L, stageRepository.getStage(stageId)!!.scoreEarned)
    }

    // 4c. اطمینان از وجود کلمه بونوس در مراحل تولیدشده
    @Test
    fun testBonusWordReliablyGeneratedAcrossMultipleStages() = runBlocking {
        for (stageNum in 1L..5L) {
            val res = stageEngine.generateStage(stageNum) as StageGenerationResult.Success
            assertTrue(
                "Stage $stageNum should include a bonus word",
                res.bonusWord.isNotEmpty()
            )
            assertNotEquals(res.specialWord, res.bonusWord)
        }
    }

    // 5. افزایش صحیح شماره مرحله
    @Test
    fun testStageNumberIncrementsSequentially() = runBlocking {
        val res1 = stageEngine.generateStage(1L)
        assertTrue(res1 is StageGenerationResult.Success)
        val s1 = res1 as StageGenerationResult.Success
        assertEquals(1L, s1.stageNumber)

        // Completing Stage 1 by finding Special Word
        val disc1 = completionManager.processWordDiscovery(s1.stageId, s1.specialWord)
        assertTrue(disc1 is WordDiscoveryInStageResult.WordDiscovered)
        assertTrue((disc1 as WordDiscoveryInStageResult.WordDiscovered).isSpecialWord)
        assertTrue(stageRepository.getStage(s1.stageId)!!.isCompleted)

        // Next Stage is Stage 2
        val nextStageNumber = s1.stageNumber + 1L
        val res2 = stageEngine.generateStage(nextStageNumber)
        assertTrue(res2 is StageGenerationResult.Success)
        val s2 = res2 as StageGenerationResult.Success
        assertEquals(2L, s2.stageNumber)
    }

    // 6. تولید کلمه ویژه قابل ساخت
    @Test
    fun testSpecialWordIsConstructibleFromGeneratedLetters() = runBlocking {
        val res = stageEngine.generateStage(1L) as StageGenerationResult.Success
        val specialWord = res.specialWord
        val letterChars = res.letters.map { it.char }.toSet()

        assertTrue(
            "Special word '$specialWord' must be constructible from generated letters",
            discoveryEngine.canConstructWithReuse(specialWord, letterChars)
        )
    }

    // 7. تولید کلمه بونوس‌دار متفاوت از کلمه ویژه
    @Test
    fun testBonusWordIsDistinctFromSpecialWord() = runBlocking {
        val res = stageEngine.generateStage(1L) as StageGenerationResult.Success
        val specialWord = res.specialWord
        val bonusWord = res.bonusWord

        assertNotEquals("Special Word and Bonus Word must be strictly different", specialWord, bonusWord)

        val letterChars = res.letters.map { it.char }.toSet()

        assertTrue(
            "Bonus word '$bonusWord' must be constructible from generated letters",
            discoveryEngine.canConstructWithReuse(bonusWord, letterChars)
        )
    }

    // 8. جلوگیری از پاداش مجدد کلمه کشف‌شده
    @Test
    fun testPreventRewardForAlreadyDiscoveredWord() = runBlocking {
        val res = stageEngine.generateStage(1L) as StageGenerationResult.Success
        val bonusWord = res.bonusWord

        // 1. Discover bonus word first time -> awards reward
        val firstDiscovery = completionManager.processWordDiscovery(res.stageId, bonusWord)
        assertTrue(firstDiscovery is WordDiscoveryInStageResult.WordDiscovered)

        // 2. Submitting same word again in same stage -> rejected, 0 coins awarded
        val secondDiscovery = completionManager.processWordDiscovery(res.stageId, bonusWord)
        assertTrue(secondDiscovery is WordDiscoveryInStageResult.AlreadyDiscoveredInStage)

        // 3. In a subsequent stage, same word is globally marked DISCOVERED
        assertTrue(lifecycleManager.getDiscoveredWords().contains(bonusWord))
    }

    // 9. بازیابی صحیح مرحله پس از Restart
    @Test
    fun testStageRecoveryAfterRestart() = runBlocking {
        val res = stageEngine.generateStage(5L) as StageGenerationResult.Success

        // Verify uncompleted stage is stored
        val uncompleted = stageRepository.getLatestUncompletedStage()
        assertNotNull("Uncompleted stage must be retrievable", uncompleted)
        assertEquals(5L, uncompleted!!.stageNumber)
        assertEquals(res.letters.joinToString("") { it.char.toString() }, uncompleted.lettersRaw)
        assertEquals(res.specialWord, uncompleted.specialWord)
        assertEquals(res.bonusWord, uncompleted.bonusWord)
        assertFalse(uncompleted.isCompleted)
    }

    // 10. پایان بازی فقط در صورت اتمام واژگان قابل‌استفاده
    @Test
    fun testGameOverOnlyWhenVocabularyExhausted() = runBlocking {
        // Small custom dictionary with only 2 words
        val smallDict = MasterPersianDictionary(listOf("آب", "باد"))
        val smallDiscovery = WordDiscoveryEngine(smallDict)

        val exhaustedEngine = StageGenerationEngine(
            masterDictionary = smallDict,
            discoveryEngine = smallDiscovery,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepository
        )

        // Mark all words as DISCOVERED
        lifecycleManager.markWordsDiscovered(listOf("آب", "باد"))

        val result = exhaustedEngine.generateStage(1L)
        assertEquals(StageGenerationResult.VocabularyExhausted, result)
    }

    // 11. جلوگیری از تولید مرحله تکراری
    @Test
    fun testPreventDuplicateStageNumber() = runBlocking {
        val res1 = stageEngine.generateStage(10L) as StageGenerationResult.Success
        assertEquals(10L, res1.stageNumber)

        val fetched = stageRepository.getStageByNumber(10L)
        assertNotNull(fetched)
        assertEquals(res1.stageId, fetched!!.id)
    }

    // 12. عدم پرداخت پاداش دوباره در صورت اجرای مجدد عملیات تکمیل مرحله (Idempotent)
    @Test
    fun testIdempotentStageCompletion() = runBlocking {
        val res = stageEngine.generateStage(1L) as StageGenerationResult.Success

        // 1. Complete stage
        completionManager.completeStage(res.stageId, 15L)
        val stageAfterFirst = stageRepository.getStage(res.stageId)!!
        assertTrue(stageAfterFirst.isCompleted)
        assertEquals(15L, stageAfterFirst.scoreEarned)

        // 2. Re-run complete stage -> must not overwrite or add rewards
        completionManager.completeStage(res.stageId, 100L)
        val stageAfterSecond = stageRepository.getStage(res.stageId)!!
        assertEquals(15L, stageAfterSecond.scoreEarned)
    }
}
