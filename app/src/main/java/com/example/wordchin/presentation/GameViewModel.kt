package com.example.wordchin.presentation

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.wordchin.data.db.WordchinDatabase
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.dictionary.AssetPersianDictionaryLoader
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * GameViewModel managing infinite stage progression, reusable letter selection,
 * hints, timed mode countdown, local 2-player duel, and Room persistence.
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

    // Reuse of the same letter inside a single word is explicitly enabled for Wordchin gameplay.
    private val letterEngine = LetterEngine(allowReuse = true)

    private val lifecycleManager: VocabularyLifecycleManager
    private val stageRepository: StageRepository
    private val letterGenerator = LetterGenerator()
    private val wordDiscoveryEngine = WordDiscoveryEngine(masterDictionary)
    private val stageGenerationEngine: StageGenerationEngine
    private val stageCompletionManager: StageCompletionManager
    val sentenceRepository: SentenceRepository = InMemorySentenceRepository(masterDictionary)

    private val _uiState = MutableStateFlow(
        GameUiState(
            isLoadingStage = true,
            totalDictionarySize = masterDictionary.size()
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentStageId: Long = 0L
    private var timerJob: Job? = null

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
            letterGenerator = letterGenerator,
            allowLetterReuse = true
        )

        stageCompletionManager = customCompletionManager ?: StageCompletionManager(
            stageRepository = stageRepository,
            lifecycleManager = lifecycleManager,
            rewardPolicy = rewardPolicy
        )

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (application != null && masterDictionary is MasterPersianDictionary) {
                    val assetWords = AssetPersianDictionaryLoader.loadFromAssets(application)
                    masterDictionary.replaceAll(assetWords)
                }
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
            }
            resumeOrGenerateStage()
            refreshStats()
        }
    }

    fun onEvent(event: GameUiEvent) {
        when (event) {
            is GameUiEvent.LetterTapped -> {
                val s = _uiState.value
                if (s.isStageCompleted || s.isTimeUp) return
                letterEngine.selectLetter(event.letterId)
                syncLetterState()
            }
            is GameUiEvent.SelectedLetterTapped -> {
                if (_uiState.value.isTimeUp) return
                letterEngine.removeSelectedLetter(event.letterId)
                syncLetterState()
            }
            is GameUiEvent.BackspaceTapped -> {
                if (_uiState.value.isTimeUp) return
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
            is GameUiEvent.HintTapped -> {
                revealHintLetter()
            }
            is GameUiEvent.DismissFeedbackTapped -> {
                _uiState.update { it.copy(feedback = null) }
            }
            is GameUiEvent.NewRoundTapped, is GameUiEvent.RetryStageTapped, is GameUiEvent.RetryLevelTapped -> {
                val currentStage = _uiState.value.currentStageNumber
                loadOrGenerateStage(currentStage)
            }
            is GameUiEvent.RetryTimedTapped -> {
                letterEngine.clearSelection()
                _uiState.update {
                    it.copy(
                        remainingSeconds = GameUiState.TIMED_MODE_DURATION_SECONDS,
                        elapsedSeconds = 0,
                        isTimeUp = false,
                        feedback = null
                    )
                }
                syncLetterState()
                startTimerIfNeeded()
            }
            is GameUiEvent.NextStageTapped, is GameUiEvent.NextLevelTapped -> {
                val nextStage = _uiState.value.currentStageNumber + 1L
                loadOrGenerateStage(nextStage)
            }
            is GameUiEvent.StartMode -> {
                val resetDuel = event.mode == GameMode.DUEL
                _uiState.update {
                    it.copy(
                        gameMode = event.mode,
                        previousScreen = AppScreen.HOME,
                        currentScreen = AppScreen.GAMEPLAY,
                        isTimeUp = false,
                        elapsedSeconds = 0,
                        remainingSeconds = GameUiState.TIMED_MODE_DURATION_SECONDS,
                        duelActivePlayer = if (resetDuel) 1 else it.duelActivePlayer,
                        duelPlayer1Score = if (resetDuel) 0L else it.duelPlayer1Score,
                        duelPlayer2Score = if (resetDuel) 0L else it.duelPlayer2Score,
                        feedback = null
                    )
                }
                if (_uiState.value.isStageCompleted && !_uiState.value.isLoadingStage) {
                    loadOrGenerateStage(_uiState.value.currentStageNumber + 1L)
                } else {
                    startTimerIfNeeded()
                }
            }
            is GameUiEvent.OpenSettings -> {
                stopTimer()
                _uiState.update {
                    it.copy(
                        previousScreen = if (it.currentScreen == AppScreen.SETTINGS) it.previousScreen else it.currentScreen,
                        currentScreen = AppScreen.SETTINGS
                    )
                }
            }
            is GameUiEvent.NavigateBack -> {
                val current = _uiState.value.currentScreen
                when (current) {
                    AppScreen.SETTINGS -> {
                        val dest = _uiState.value.previousScreen
                        _uiState.update { it.copy(currentScreen = dest) }
                        if (dest == AppScreen.GAMEPLAY) startTimerIfNeeded()
                    }
                    AppScreen.GAMEPLAY -> {
                        stopTimer()
                        _uiState.update { it.copy(currentScreen = AppScreen.HOME, feedback = null) }
                        viewModelScope.launch { refreshStats() }
                    }
                    AppScreen.HOME -> Unit
                }
            }
            is GameUiEvent.GoHome -> {
                stopTimer()
                _uiState.update { it.copy(currentScreen = AppScreen.HOME, feedback = null) }
                viewModelScope.launch { refreshStats() }
            }
            is GameUiEvent.ToggleSound -> {
                _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
            }
            is GameUiEvent.RefreshStats -> {
                viewModelScope.launch { refreshStats() }
            }
        }
    }

    private fun startTimerIfNeeded() {
        stopTimer()
        val snapshot = _uiState.value
        if (snapshot.currentScreen != AppScreen.GAMEPLAY || snapshot.isStageCompleted || snapshot.isLoadingStage || snapshot.isTimeUp) {
            return
        }
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value
                if (current.currentScreen != AppScreen.GAMEPLAY || current.isStageCompleted || current.isLoadingStage) {
                    break
                }
                if (current.gameMode == GameMode.TIMED) {
                    val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            elapsedSeconds = it.elapsedSeconds + 1,
                            remainingSeconds = nextRemaining,
                            isTimeUp = nextRemaining == 0
                        )
                    }
                    if (nextRemaining == 0) {
                        break
                    }
                } else {
                    _uiState.update {
                        it.copy(elapsedSeconds = it.elapsedSeconds + 1)
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun revealHintLetter() {
        val state = _uiState.value
        if (state.isStageCompleted || state.isTimeUp || state.specialWordFound) return
        val word = state.specialWordText
        if (word.isEmpty()) return

        val unrevealed = word.indices.filterNot { state.revealedSpecialIndices.contains(it) }
        if (unrevealed.isEmpty()) {
            _uiState.update {
                it.copy(feedback = FeedbackBanner.Info("تمام حروف کلمه ویژه آشکار شده است."))
            }
            return
        }

        val nextIndex = unrevealed.first()
        val revealedChar = word[nextIndex]
        val cost = calculateHintCost(state.currentStageNumber)
        val hasEnoughCoins = state.totalScore >= cost

        if (!hasEnoughCoins && state.revealedSpecialIndices.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    feedback = FeedbackBanner.Error(
                        "برای راهنمای بیشتر حداقل $cost سکه نیاز دارید."
                    )
                )
            }
            return
        }

        val coinDeduction = if (hasEnoughCoins && state.revealedSpecialIndices.isNotEmpty()) cost else 0L
        _uiState.update {
            it.copy(
                revealedSpecialIndices = it.revealedSpecialIndices + nextIndex,
                totalScore = (it.totalScore - coinDeduction).coerceAtLeast(0L),
                hintCostCoins = cost,
                feedback = FeedbackBanner.Info(
                    if (coinDeduction == 0L) {
                        "راهنمای رایگان: حرف «$revealedChar» آشکار شد."
                    } else {
                        "راهنما: حرف «$revealedChar» آشکار شد (−$coinDeduction سکه)."
                    }
                )
            )
        }
    }

    private fun calculateHintCost(stageNumber: Long): Long {
        val base = rewardPolicy.calculateBaseReward(stageNumber)
        return (base).coerceAtLeast(1L)
    }

    private suspend fun refreshStats() {
        val completed = withContext(Dispatchers.IO) {
            stageRepository.countCompletedStages()
        }
        val discovered = withContext(Dispatchers.IO) {
            lifecycleManager.getDiscoveredWords().size
        }
        val total = masterDictionary.size()
        _uiState.update {
            it.copy(
                completedStagesCount = completed,
                discoveredWordsCount = discovered,
                totalDictionarySize = total
            )
        }
    }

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
                hintCostCoins = calculateHintCost(stage.stageNumber),
                specialWordFound = specialDiscovered,
                specialWordLength = stage.specialWord.length,
                specialWordText = stage.specialWord,
                revealedSpecialIndices = emptySet(),
                bonusWordFound = bonusDiscovered,
                bonusWordLength = stage.bonusWord.length,
                bonusWordText = stage.bonusWord,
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
                feedback = null,
                elapsedSeconds = 0,
                remainingSeconds = GameUiState.TIMED_MODE_DURATION_SECONDS,
                isTimeUp = false
            )
        }
        startTimerIfNeeded()
    }

    private fun loadOrGenerateStage(stageNumber: Long) {
        stopTimer()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingStage = true,
                    loadingMessage = "در حال ساخت مرحله $stageNumber...",
                    generationError = null,
                    isStageCompleted = false,
                    isTimeUp = false,
                    elapsedSeconds = 0,
                    remainingSeconds = GameUiState.TIMED_MODE_DURATION_SECONDS,
                    revealedSpecialIndices = emptySet(),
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
                            hintCostCoins = calculateHintCost(result.stageNumber),
                            specialWordFound = false,
                            specialWordLength = result.specialWord.length,
                            specialWordText = result.specialWord,
                            revealedSpecialIndices = emptySet(),
                            bonusWordFound = false,
                            bonusWordLength = result.bonusWord.length,
                            bonusWordText = result.bonusWord,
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
                    startTimerIfNeeded()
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
        val stateBefore = _uiState.value
        if (stateBefore.isTimeUp) return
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
                    val isDuel = _uiState.value.gameMode == GameMode.DUEL
                    val activePlayer = _uiState.value.duelActivePlayer

                    val nextP1 = if (isDuel && activePlayer == 1) _uiState.value.duelPlayer1Score + result.rewardAwarded else _uiState.value.duelPlayer1Score
                    val nextP2 = if (isDuel && activePlayer == 2) _uiState.value.duelPlayer2Score + result.rewardAwarded else _uiState.value.duelPlayer2Score
                    val nextPlayer = if (isDuel && !result.isSpecialWord) {
                        if (activePlayer == 1) 2 else 1
                    } else {
                        activePlayer
                    }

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

                    if (result.isSpecialWord) {
                        stopTimer()
                    }

                    _uiState.update {
                        it.copy(
                            totalScore = newScore,
                            isStageCompleted = result.isSpecialWord,
                            specialWordFound = it.specialWordFound || result.isSpecialWord,
                            bonusWordFound = it.bonusWordFound || (result.role == WordRole.BONUS),
                            foundWords = listOf(newFound) + it.foundWords,
                            duelPlayer1Score = nextP1,
                            duelPlayer2Score = nextP2,
                            duelActivePlayer = nextPlayer,
                            feedback = feedbackBanner
                        )
                    }
                    refreshStats()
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

    override fun onCleared() {
        stopTimer()
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(application) as T
        }
    }
}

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
