package com.example.wordchin.presentation

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.wordchin.data.db.WordchinDatabase
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.InMemorySentenceRepository
import com.example.wordchin.data.repository.RoomStageRepository
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.domain.engine.LetterEngine
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.StageCompletionManager
import com.example.wordchin.domain.engine.StageGenerationEngine
import com.example.wordchin.domain.engine.StageRewardPolicy
import com.example.wordchin.domain.engine.StandardStageRewardPolicy
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.engine.WordDiscoveryInStageResult
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.StageGenerationResult
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.repository.SentenceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * GameViewModel managing infinite stage progression, word discovery,
 * dynamic rewards based on stage number, and Room persistence.
 */
class GameViewModel(
    application: Application? = null,
    val masterDictionary: PersianDictionaryRepository = MasterPersianDictionary(),
    customLifecycleManager: VocabularyLifecycleManager? = null,
    customStageRepository: StageRepository? = null,
    customStageEngine: StageGenerationEngine? = null,
    customCompletionManager: StageCompletionManager? = null,
    val rewardPolicy: StageRewardPolicy = StandardStageRewardPolicy()
) : ViewModel() {

    private val letterEngine = LetterEngine()

    private val lifecycleManager: VocabularyLifecycleManager
    private val stageRepository: StageRepository
    private val letterGenerator = LetterGenerator()
    private val wordDiscoveryEngine = WordDiscoveryEngine(masterDictionary)
    private val stageGenerationEngine: StageGenerationEngine
    private val stageCompletionManager: StageCompletionManager
    val sentenceRepository: SentenceRepository = InMemorySentenceRepository(masterDictionary)

    private val _uiState = MutableStateFlow(GameUiState(isLoadingStage = true))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentStageId: Long = 0L

    init {
        val database = application?.let { WordchinDatabase.getInstance(it) }

        lifecycleManager = customLifecycleManager ?: if (database != null) {
            VocabularyLifecycleManager(database.vocabularyDao())
        } else {
            VocabularyLifecycleManager(InMemoryVocabularyDaoFallback())
        }

        stageRepository = customStageRepository ?: if (database != null) {
            RoomStageRepository(database.stageDao())
        } else {
            InMemoryStageRepositoryFallback()
        }

        stageGenerationEngine = customStageEngine ?: StageGenerationEngine(
            masterDictionary = masterDictionary,
            discoveryEngine = wordDiscoveryEngine,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepository,
            letterGenerator = letterGenerator
        )

        stageCompletionManager = customCompletionManager ?: StageCompletionManager(
            stageRepository = stageRepository,
            lifecycleManager = lifecycleManager,
            rewardPolicy = rewardPolicy
        )

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
            }
            resumeOrGenerateStage()
        }
    }

    fun onEvent(event: GameUiEvent) {
        when (event) {
            is GameUiEvent.LetterTapped -> {
                if (_uiState.value.isStageCompleted) return
                letterEngine.selectLetter(event.letterId)
                syncLetterState()
            }
            is GameUiEvent.SelectedLetterTapped -> {
                letterEngine.removeSelectedLetter(event.letterId)
                syncLetterState()
            }
            is GameUiEvent.BackspaceTapped -> {
                letterEngine.removeLastSelectedLetter()
                syncLetterState()
            }
            is GameUiEvent.ClearTapped -> {
                letterEngine.clearSelection()
                syncLetterState()
            }
            is GameUiEvent.SubmitTapped -> {
                submitCurrentWord()
            }
            is GameUiEvent.DismissFeedbackTapped -> {
                _uiState.update { it.copy(feedback = null) }
            }
            is GameUiEvent.NewRoundTapped, is GameUiEvent.RetryStageTapped, is GameUiEvent.RetryLevelTapped -> {
                val currentStage = _uiState.value.currentStageNumber
                loadOrGenerateStage(currentStage)
            }
            is GameUiEvent.NextStageTapped, is GameUiEvent.NextLevelTapped -> {
                val nextStage = _uiState.value.currentStageNumber + 1L
                loadOrGenerateStage(nextStage)
            }
        }
    }

    /**
     * Resumes the ongoing uncompleted stage if one exists;
     * otherwise, generates the next continuous stage.
     */
    private suspend fun resumeOrGenerateStage() {
        val uncompleted = withContext(Dispatchers.IO) {
            stageRepository.getLatestUncompletedStage()
        }

        if (uncompleted != null) {
            resumeExistingStage(uncompleted)
        } else {
            val highestStage = withContext(Dispatchers.IO) {
                stageRepository.getHighestStageNumber()
            }
            val nextStageNumber = if (highestStage <= 0L) 1L else highestStage + 1L
            loadOrGenerateStage(nextStageNumber)
        }
    }

    private suspend fun resumeExistingStage(stage: StageEntity) {
        currentStageId = stage.id
        val letterItems = LetterItem.fromString(stage.lettersRaw)
        letterEngine.setPool(letterItems)

        val stageWords = withContext(Dispatchers.IO) {
            stageRepository.getStageWords(stage.id)
        }
        val discoveredStageWords = stageWords.filter { it.isDiscovered }.map {
            FoundWord(
                word = it.normalizedWord,
                score = it.rewardAwarded,
                role = it.wordRole
            )
        }

        val totalScore = withContext(Dispatchers.IO) {
            stageRepository.getTotalScore()
        }

        val specialDiscovered = stageWords.any { it.wordRole == WordRole.SPECIAL && it.isDiscovered }
        val bonusDiscovered = stageWords.any { it.wordRole == WordRole.BONUS && it.isDiscovered }

        _uiState.update {
            it.copy(
                isLoadingStage = false,
                currentStageNumber = stage.stageNumber,
                stageBaseReward = rewardPolicy.calculateBaseReward(stage.stageNumber),
                specialWordFound = specialDiscovered,
                specialWordLength = stage.specialWord.length,
                bonusWordFound = bonusDiscovered,
                isStageCompleted = stage.isCompleted,
                totalScore = totalScore,
                foundWords = discoveredStageWords,
                availableLetters = letterEngine.getAvailableLetters().map { letter ->
                    UiLetter(
                        id = letter.id,
                        char = letter.char,
                        displayString = letter.displayString,
                        isSelected = false
                    )
                },
                feedback = null
            )
        }
    }

    private fun loadOrGenerateStage(stageNumber: Long) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingStage = true,
                    loadingMessage = "در حال ساخت مرحله $stageNumber...",
                    generationError = null,
                    isStageCompleted = false,
                    selectedLetters = emptyList(),
                    selectedWord = "",
                    canSubmit = false,
                    canClear = false,
                    canBackspace = false
                )
            }

            val result = withContext(Dispatchers.Default) {
                stageGenerationEngine.generateStage(stageNumber)
            }

            when (result) {
                is StageGenerationResult.Success -> {
                    currentStageId = result.stageId
                    letterEngine.setPool(result.letters)

                    val cumulativeScore = withContext(Dispatchers.IO) {
                        stageRepository.getTotalScore()
                    }

                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            currentStageNumber = result.stageNumber,
                            stageBaseReward = rewardPolicy.calculateBaseReward(result.stageNumber),
                            specialWordFound = false,
                            specialWordLength = result.specialWord.length,
                            bonusWordFound = false,
                            isStageCompleted = false,
                            isVocabularyExhausted = false,
                            totalScore = cumulativeScore,
                            foundWords = emptyList(),
                            availableLetters = letterEngine.getAvailableLetters().map { letter ->
                                UiLetter(
                                    id = letter.id,
                                    char = letter.char,
                                    displayString = letter.displayString,
                                    isSelected = false
                                )
                            },
                            feedback = null
                        )
                    }
                }

                is StageGenerationResult.VocabularyExhausted -> {
                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            isVocabularyExhausted = true,
                            isGameOver = true,
                            feedback = FeedbackBanner.Info(
                                "بانک واژگان به پایان رسید! شما تمامی واژگان قابل ساخت را کشف کرده‌اید."
                            )
                        )
                    }
                }

                is StageGenerationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            generationError = result.diagnosticInfo,
                            feedback = FeedbackBanner.Error(result.diagnosticInfo)
                        )
                    }
                }
            }
        }
    }

    private fun submitCurrentWord() {
        val word = letterEngine.getSelectedWord()
        if (word.isEmpty()) return

        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                stageCompletionManager.processWordDiscovery(currentStageId, word)
            }

            when (result) {
                is WordDiscoveryInStageResult.WordDiscovered -> {
                    letterEngine.clearSelection()
                    syncLetterState()

                    val newFound = FoundWord(
                        word = result.word,
                        score = result.rewardAwarded,
                        role = result.role
                    )
                    val newScore = _uiState.value.totalScore + result.rewardAwarded

                    val feedbackBanner = when (result.role) {
                        WordRole.SPECIAL -> {
                            FeedbackBanner.Success(
                                "آفرین! کلمه ویژه «${result.word}» کشف شد! (+${result.rewardAwarded} سکه) — مرحله تکمیل شد!",
                                result.rewardAwarded
                            )
                        }
                        WordRole.BONUS -> {
                            FeedbackBanner.Success(
                                "فوق‌العاده! کلمه بونوس «${result.word}» کشف شد! (+${result.rewardAwarded} سکه)",
                                result.rewardAwarded
                            )
                        }
                        WordRole.REGULAR -> {
                            FeedbackBanner.Success(
                                "کلمه «${result.word}» ثبت شد (+${result.rewardAwarded} سکه)",
                                result.rewardAwarded
                            )
                        }
                    }

                    _uiState.update {
                        it.copy(
                            totalScore = newScore,
                            isStageCompleted = result.isSpecialWord,
                            specialWordFound = it.specialWordFound || result.isSpecialWord,
                            bonusWordFound = it.bonusWordFound || (result.role == WordRole.BONUS),
                            foundWords = listOf(newFound) + it.foundWords,
                            feedback = feedbackBanner
                        )
                    }
                }

                is WordDiscoveryInStageResult.AlreadyDiscoveredInStage -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» قبلاً در این مرحله ثبت شده است.")
                        )
                    }
                }

                is WordDiscoveryInStageResult.PreviouslyDiscovered -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» قبلاً در مراحل گذشته کشف شده است.")
                        )
                    }
                }

                is WordDiscoveryInStageResult.NotInStage -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» جزء واژگان مجاز این مرحله نیست.")
                        )
                    }
                }
            }
        }
    }

    private fun syncLetterState() {
        val selected = letterEngine.getSelectedLetters()
        val word = letterEngine.getSelectedWord()
        val available = letterEngine.getAvailableLetters().map { letter ->
            UiLetter(
                id = letter.id,
                char = letter.char,
                displayString = letter.displayString,
                isSelected = letterEngine.isSelected(letter.id)
            )
        }

        _uiState.update {
            it.copy(
                availableLetters = available,
                selectedLetters = selected,
                selectedWord = word,
                canSubmit = word.length >= 2,
                canClear = selected.isNotEmpty(),
                canBackspace = selected.isNotEmpty()
            )
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(application) as T
        }
    }
}

/**
 * Fallback in-memory vocabulary DAO for unit tests.
 */
private class InMemoryVocabularyDaoFallback : com.example.wordchin.data.db.dao.VocabularyDao {
    private val db = mutableMapOf<String, com.example.wordchin.data.db.entity.WordLifecycleEntity>()

    override suspend fun insertOrIgnoreWords(words: List<com.example.wordchin.data.db.entity.WordLifecycleEntity>) {
        words.forEach { if (!db.containsKey(it.normalizedWord)) db[it.normalizedWord] = it }
    }

    override suspend fun getWordLifecycle(word: String) = db[word]
    override suspend fun getDiscoveredWords() = db.values.filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED }.map { it.normalizedWord }
    override suspend fun getActiveWords() = db.values.filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.ACTIVE }.map { it.normalizedWord }
    override suspend fun getAvailableWords() = db.values.filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.AVAILABLE }.map { it.normalizedWord }
    override suspend fun countByStatus(status: com.example.wordchin.domain.model.VocabularyStatus) = db.values.count { it.status == status }
    override suspend fun updateWordStatus(word: String, status: com.example.wordchin.domain.model.VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
        db[word] = com.example.wordchin.data.db.entity.WordLifecycleEntity(word, status, activeStageId, updatedAt = updatedAt)
    }
    override suspend fun updateWordsStatus(words: List<String>, status: com.example.wordchin.domain.model.VocabularyStatus, activeStageId: Long?, updatedAt: Long) {
        words.forEach { updateWordStatus(it, status, activeStageId, updatedAt) }
    }
    override suspend fun returnActiveWordsToAvailable(stageId: Long, updatedAt: Long): Int {
        var c = 0
        db.values.filter { (it.activeStageId == stageId || it.activeLevelId == stageId) && it.status == com.example.wordchin.domain.model.VocabularyStatus.ACTIVE }.forEach {
            db[it.normalizedWord] = it.copy(status = com.example.wordchin.domain.model.VocabularyStatus.AVAILABLE, activeStageId = null, activeLevelId = null, updatedAt = updatedAt)
            c++
        }
        return c
    }
    override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int {
        var c = 0
        words.forEach {
            db[it] = com.example.wordchin.data.db.entity.WordLifecycleEntity(it, com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED, null, null, timestamp, timestamp)
            c++
        }
        return c
    }
}

/**
 * Fallback in-memory stage repository for unit tests.
 */
private class InMemoryStageRepositoryFallback : StageRepository {
    private val stages = mutableMapOf<Long, StageEntity>()
    private val words = mutableMapOf<Long, MutableList<StageWordEntity>>()
    private var nextId = 1L

    override suspend fun saveStageWithWords(
        stage: StageEntity,
        wordsList: List<StageWordEntity>
    ): Long {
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
        val s = stages[stageId] ?: return
        stages[stageId] = s.copy(scoreEarned = score)
    }

    override suspend fun completeStage(stageId: Long, finalScore: Long) {
        val s = stages[stageId] ?: return
        stages[stageId] = s.copy(isCompleted = true, scoreEarned = finalScore, completedAt = System.currentTimeMillis())
    }

    override suspend fun getTotalScore(): Long = stages.values.sumOf { it.scoreEarned }
    override suspend fun getHighestStageNumber(): Long = stages.values.maxOfOrNull { it.stageNumber } ?: 0L
    override suspend fun countCompletedStages(): Long = stages.values.count { it.isCompleted }.toLong()
}
