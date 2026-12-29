package com.example.wordchin.domain

import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.InMemoryPendingWordRepository
import com.example.wordchin.data.repository.PendingWordRepository
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.StageGenerationEngine
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.VocabularyStatus
import com.example.wordchin.domain.model.WordBankType
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.presentation.GameUiEvent
import com.example.wordchin.presentation.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Random

@OptIn(ExperimentalCoroutinesApi::class)
class PendingWordsFeatureTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createInMemoryVocabDao() = object : VocabularyDao {
        val storage = mutableMapOf<String, WordLifecycleEntity>()
        override suspend fun insertOrIgnoreWords(words: List<WordLifecycleEntity>) {
            words.forEach { if (!storage.containsKey(it.normalizedWord)) storage[it.normalizedWord] = it }
        }
        override suspend fun getWordLifecycle(word: String) = storage[word]
        override suspend fun getDiscoveredWords() = storage.values.filter { it.status == VocabularyStatus.DISCOVERED }.map { it.normalizedWord }
        override suspend fun getDiscoveredWordsOrdered() = storage.values.filter { it.status == VocabularyStatus.DISCOVERED }
        override suspend fun getActiveWords() = storage.values.filter { it.status == VocabularyStatus.ACTIVE }.map { it.normalizedWord }
        override suspend fun getAvailableWords() = storage.values.filter { it.status == VocabularyStatus.AVAILABLE }.map { it.normalizedWord }
        override suspend fun countByStatus(status: VocabularyStatus) = storage.values.count { it.status == status }
        override suspend fun updateWordStatus(word: String, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            storage[word] = WordLifecycleEntity(word, status, activeStageId, updatedAt = updatedAt)
        }
        override suspend fun updateWordsStatus(words: List<String>, status: VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
            words.forEach { updateWordStatus(it, status, activeStageId, updatedAt) }
        }
        override suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long): Int = 0
        override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int = 0
        override suspend fun recycleDiscoveredWordsToAvailable(words: List<String>, updatedAt: Long): Int = 0
        override suspend fun deleteWords(words: List<String>): Int = 0
        override suspend fun resetAllWordsToAvailable(updatedAt: Long): Int = 0
    }

    private fun createInMemoryStageRepo() = object : StageRepository {
        val stages = mutableMapOf<Long, StageEntity>()
        val words = mutableMapOf<Long, MutableList<StageWordEntity>>()
        var nextId = 1L

        override suspend fun saveStageWithWords(stage: StageEntity, words: List<StageWordEntity>): Long {
            val id = nextId++
            stages[id] = stage.copy(id = id)
            this.words[id] = words.map { it.copy(stageId = id) }.toMutableList()
            return id
        }
        override suspend fun getStage(id: Long) = stages[id]
        override suspend fun getStageByNumber(stageNumber: Long) = stages.values.firstOrNull { it.stageNumber == stageNumber }
        override suspend fun getLatestUncompletedStage() = stages.values.filterNot { it.isCompleted }.maxByOrNull { it.stageNumber }
        override suspend fun getStageWords(stageId: Long) = words[stageId] ?: emptyList()
        override suspend fun getStageWord(stageId: Long, word: String) = words[stageId]?.firstOrNull { it.normalizedWord == word }
        override suspend fun addStageWord(stageWord: StageWordEntity) {
            words.getOrPut(stageWord.stageId) { mutableListOf() }.add(stageWord)
        }
        override suspend fun markWordDiscovered(stageId: Long, word: String, reward: Long) = false
        override suspend fun updateStageScore(stageId: Long, score: Long) {}
        override suspend fun completeStage(stageId: Long, finalScore: Long) {}
        override suspend fun getTotalScore() = 0L
        override suspend fun getHighestStageNumber() = stages.values.maxOfOrNull { it.stageNumber } ?: 0L
        override suspend fun countCompletedStages() = 0L
        override suspend fun countDistinctDiscoveredWords() = 0
        override suspend fun deleteStage(stageId: Long) {
            words.remove(stageId)
            stages.remove(stageId)
        }
        override suspend fun resetAllStages() {
            words.clear()
            stages.clear()
        }
    }

    private fun awaitCondition(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            Thread.sleep(15L)
        }
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun pendingWordRespectsCooldownIncludedAsRegularAndNeverBonus() = runBlocking {
        val pendingRepo = InMemoryPendingWordRepository()
        // Saved at stage 1
        assertTrue(pendingRepo.savePendingWord("درخت", foundAtStageNumber = 1L))
        assertFalse(pendingRepo.savePendingWord("درخت", foundAtStageNumber = 1L))

        // Cooldown is 3 stages -> NOT eligible on stage 2 or stage 3; eligible starting stage 4
        assertTrue(pendingRepo.getEligibleWords(2L).isEmpty())
        assertTrue(pendingRepo.getEligibleWords(3L).isEmpty())
        assertEquals(listOf("درخت"), pendingRepo.getEligibleWords(4L).map { it.normalizedWord })

        val dict = MasterPersianDictionary(listOf("سلام", "کتاب", "ایران", "دریا", "خورشید", "درخت"))
        val stageRepo = createInMemoryStageRepo()
        val lifecycle = VocabularyLifecycleManager(createInMemoryVocabDao())
        lifecycle.registerVocabulary(dict.getAllWords())

        val engine = StageGenerationEngine(
            masterDictionary = dict,
            discoveryEngine = WordDiscoveryEngine(dict),
            lifecycleManager = lifecycle,
            stageRepository = stageRepo,
            letterGenerator = LetterGenerator(Random(42)),
            random = Random(42),
            pendingWordRepository = pendingRepo,
            pendingWordInclusionPercent = 100
        )

        // Stage 2: pending word saved at stage 1 must NOT be used yet and must NEVER be BONUS
        val stage2 = engine.generateStage(2L) as StageGenerationResult.Success
        assertNotEquals("درخت", stage2.bonusWord)
        assertFalse(pendingRepo.getWord("درخت")!!.isUsed)

        // Stage 4: cooldown satisfied -> "درخت" is included as REGULAR (never BONUS) and marked used
        val stage4 = engine.generateStage(4L) as StageGenerationResult.Success
        assertNotEquals("درخت", stage4.bonusWord)
        assertTrue(stage4.regularWords.contains("درخت"))

        val storedEntry = pendingRepo.getWord("درخت")
        assertNotNull(storedEntry)
        assertTrue(storedEntry!!.isUsed)
        assertEquals(4L, storedEntry.usedAtStageNumber)

        val stage4WordRow = stageRepo.getStageWord(stage4.stageId, "درخت")
        assertEquals(WordRole.REGULAR, stage4WordRow?.wordRole)
    }

    @Test
    fun deletedPendingWordCannotBeReused() = runBlocking {
        val pendingRepo = InMemoryPendingWordRepository()
        pendingRepo.savePendingWord("سپهر", foundAtStageNumber = 1L)
        assertEquals(1, pendingRepo.countAll())

        pendingRepo.deleteWords(listOf("سپهر"))
        assertEquals(0, pendingRepo.countAll())
        assertTrue(pendingRepo.getEligibleWords(5L).isEmpty())
    }

    @Test
    fun viewModelSavesPendingWordWithoutPointsOrFoundWordsAndResetsErrorPulseOnNextStage() {
        val pendingRepo = InMemoryPendingWordRepository()
        val dict = MasterPersianDictionary(listOf("سلام", "کتاب", "دریا", "ستاره", "باران", "پنجره"))
        val viewModel = GameViewModel(
            application = null,
            masterDictionary = dict,
            customPendingWordRepository = pendingRepo
        )

        awaitCondition { !viewModel.uiState.value.isLoadingStage && viewModel.uiState.value.availableLetters.isNotEmpty() }
        viewModel.onEvent(GameUiEvent.StartMode(com.example.wordchin.presentation.GameMode.INFINITE))
        val stage1State = viewModel.uiState.value
        assertEquals(1L, stage1State.currentStageNumber)

        // Tap 1 letter + submit (< 3 letters) to trigger error pulse on stage 1
        val firstLetterId = stage1State.availableLetters.first().id
        viewModel.onEvent(GameUiEvent.LetterTapped(firstLetterId))
        viewModel.onEvent(GameUiEvent.SubmitTapped)
        assertTrue(viewModel.uiState.value.submitErrorPulseToken > 0L)

        // Advance to stage 2 -> submitErrorPulseToken MUST reset to 0L (no spurious red flash!)
        viewModel.onEvent(GameUiEvent.NextStageTapped)
        awaitCondition { !viewModel.uiState.value.isLoadingStage && viewModel.uiState.value.currentStageNumber == 2L }
        assertEquals(0L, viewModel.uiState.value.submitErrorPulseToken)

        // Form a made-up 4-letter word not in dictionary so pendingWordToAdd opens
        val l0 = viewModel.uiState.value.availableLetters.first()
        repeat(4) { viewModel.onEvent(GameUiEvent.LetterTapped(l0.id)) }
        val customUnknownWord = viewModel.uiState.value.selectedWord
        val scoreBefore = viewModel.uiState.value.totalScore
        val coinsBurstBefore = viewModel.uiState.value.coinBurstToken
        val foundCountBefore = viewModel.uiState.value.foundWords.size

        viewModel.onEvent(GameUiEvent.SubmitTapped)
        awaitCondition { viewModel.uiState.value.pendingWordToAdd == customUnknownWord }

        // Confirm saving into USER_PENDING
        viewModel.onEvent(GameUiEvent.ConfirmAddWordToBank(WordBankType.USER_PENDING))
        awaitCondition { viewModel.uiState.value.pendingWordBankSize == 1 }

        val afterSave = viewModel.uiState.value
        assertNull(afterSave.pendingWordToAdd)
        assertEquals(scoreBefore, afterSave.totalScore)
        assertEquals(coinsBurstBefore, afterSave.coinBurstToken)
        assertEquals(foundCountBefore, afterSave.foundWords.size)

        runBlocking {
            val saved = pendingRepo.getWord(customUnknownWord)
            assertNotNull(saved)
            assertEquals(2L, saved?.foundAtStageNumber)
            assertFalse(saved!!.isUsed)
        }

        // Open USER_PENDING word bank and delete the saved word
        viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.USER_PENDING))
        awaitCondition { !viewModel.uiState.value.isUpdatingWordBank && viewModel.uiState.value.wordBankWords.contains(customUnknownWord) }
        assertEquals(listOf(customUnknownWord), viewModel.uiState.value.wordBankWords)
        assertTrue(viewModel.uiState.value.wordBankMetadataMap[customUnknownWord]?.contains("مرحله ۲") == true)

        viewModel.onEvent(GameUiEvent.DeleteWords(setOf(customUnknownWord)))
        awaitCondition { !viewModel.uiState.value.isUpdatingWordBank && viewModel.uiState.value.wordBankWords.isEmpty() }
        assertEquals(0, viewModel.uiState.value.pendingWordBankSize)
    }
}
