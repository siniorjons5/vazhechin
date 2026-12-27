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
import com.example.wordchin.data.repository.EyeCarePreferencesStore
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

    private val eyeCareStore = EyeCarePreferencesStore(application)
    private val initialEyeCare = eyeCareStore.load()

    private val _uiState = MutableStateFlow(
        GameUiState(
            isLoadingStage = true,
            totalDictionarySize = masterDictionary.size(),
            darkModePreference = initialEyeCare.darkModePreference,
            eyeRestReminderEnabled = initialEyeCare.eyeRestReminderEnabled,
            warmFilterEnabled = initialEyeCare.warmFilterEnabled
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentStageId: Long = 0L
    private var timerJob: Job? = null
    private var eyeRestTimerJob: Job? = null
    private var eyeRestDismissJob: Job? = null
    private var activePlaySecondsForEyeRest: Int = 0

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
            is GameUiEvent.SetDarkModePreference -> {
                eyeCareStore.saveDarkModePreference(event.preference)
                _uiState.update { it.copy(darkModePreference = event.preference) }
            }
            is GameUiEvent.SetEyeRestReminderEnabled -> {
                eyeCareStore.saveEyeRestReminderEnabled(event.enabled)
                _uiState.update {
                    it.copy(
                        eyeRestReminderEnabled = event.enabled,
                        showEyeRestReminder = if (!event.enabled) false else it.showEyeRestReminder
                    )
                }
                if (event.enabled) {
                    activePlaySecondsForEyeRest = 0
                    startEyeRestTimerIfNeeded()
                } else {
                    stopEyeRestTimer()
                }
            }
            is GameUiEvent.SetWarmFilterEnabled -> {
                eyeCareStore.saveWarmFilterEnabled(event.enabled)
                _uiState.update { it.copy(warmFilterEnabled = event.enabled) }
            }
            is GameUiEvent.DismissEyeRestReminder -> {
                eyeRestDismissJob?.cancel()
                _uiState.update { it.copy(showEyeRestReminder = false) }
            }
        }
    }

    private fun startEyeRestTimerIfNeeded() {
        stopEyeRestTimer()
        val snapshot = _uiState.value
        if (!snapshot.eyeRestReminderEnabled || snapshot.currentScreen != AppScreen.GAMEPLAY) {
            return
        }
        eyeRestTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value
                if (!current.eyeRestReminderEnabled || current.currentScreen != AppScreen.GAMEPLAY) {
                    break
                }
                activePlaySecondsForEyeRest++
                if (activePlaySecondsForEyeRest >= GameUiState.EYE_REST_INTERVAL_SECONDS) {
                    activePlaySecondsForEyeRest = 0
                    triggerEyeRestReminder()
                }
            }
        }
    }

    private fun triggerEyeRestReminder() {
        eyeRestDismissJob?.cancel()
        _uiState.update {
            it.copy(
                showEyeRestReminder = true,
                eyeRestTriggerCount = it.eyeRestTriggerCount + 1
            )
        }
        // Softly auto-hide after 15 seconds so gameplay is never interrupted
        eyeRestDismissJob = viewModelScope.launch {
            delay(15_000L)
            _uiState.update { it.copy(showEyeRestReminder = false) }
        }
    }

    private fun stopEyeRestTimer() {
        eyeRestTimerJob?.cancel()
        eyeRestTimerJob = null
    }

    private fun startTimerIfNeeded() {
        stopTimer()
        startEyeRestTimerIfNeeded()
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
        if (_uiState.value.currentScreen != AppScreen.GAMEPLAY) {
            stopEyeRestTimer()
        }
    }

    private fun revealHintLetter() {
        val state = _uiState.value
        if (state.isStageCompleted || state.isTimeUp || state.specialWordFound) return
        val word = state.specialWordText
        if (word.isEmpty()) return

        if (state.hintsUsedInStage >= state.maxHintsPerStage) {
            _uiState.update {
                it.copy(feedback = FeedbackBanner.Info("هر دو راهنمای این مرحله استفاده شده است."))
            }
            return
        }

        val unrevealed = word.indices.filterNot {
            state.revealedSpecialIndices.contains(it) || word[it] == '\u200C' || word[it].isWhitespace()
        }
        if (unrevealed.isEmpty()) {
            _uiState.update {
                it.copy(feedback = FeedbackBanner.Info("دیگر حرف پنهانی برای راهنما باقی نمانده است."))
            }
            return
        }

        val nextIndex = unrevealed.first()
        val revealedChar = word[nextIndex]
        val usedNow = state.hintsUsedInStage + 1
        val remainingNow = (state.maxHintsPerStage - usedNow).coerceAtLeast(0)

        _uiState.update {
            it.copy(
                revealedSpecialIndices = it.revealedSpecialIndices + nextIndex,
                hintsUsedInStage = usedNow,
                hintCostCoins = 0L,
                feedback = FeedbackBanner.Info(
                    "راهنما: یکی از حروف کلمه ویژه «$revealedChar» است ($remainingNow راهنمای باقی‌مانده در این مرحله)."
                )
            )
        }
    }

    private fun calculateHintCost(stageNumber: Long): Long = 0L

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
                hintsUsedInStage = 0,
                maxHintsPerStage = GameUiState.MAX_HINTS_PER_STAGE,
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
                    hintsUsedInStage = 0,
                    maxHintsPerStage = GameUiState.MAX_HINTS_PER_STAGE,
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
                            hintsUsedInStage = 0,
                            maxHintsPerStage = GameUiState.MAX_HINTS_PER_STAGE,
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

        val visibleLen = countVisibleLength(word)
        if (visibleLen < GameUiState.MIN_WORD_LENGTH) {
            letterEngine.clearSelection()
            syncLetterState()
            _uiState.update {
                it.copy(
                    feedback = FeedbackBanner.Error("طول واژه باید حداقل ۳ حرف باشد.")
                )
            }
            return
        }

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
                    letterEngine.clearSelection()
                    syncLetterState()
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» قبلاً در این مرحله ثبت شده است.")
                        )
                    }
                }

                is WordDiscoveryInStageResult.PreviouslyDiscovered -> {
                    letterEngine.clearSelection()
                    syncLetterState()
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» قبلاً در مراحل گذشته کشف شده است.")
                        )
                    }
                }

                is WordDiscoveryInStageResult.NotInStage -> {
                    letterEngine.clearSelection()
                    syncLetterState()
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("کلمه «${result.word}» جزء واژگان مجاز این مرحله نیست.")
                        )
                    }
                }
            }
        }
    }

    private fun countVisibleLength(text: String): Int {
        var count = 0
        for (i in 0 until text.length) {
            val c = text[i]
            if (c != '\u200C' && !c.isWhitespace()) {
                count++
            }
        }
        return count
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
                canSubmit = countVisibleLength(word) >= GameUiState.MIN_WORD_LENGTH,
                canClear = selected.isNotEmpty(),
                canBackspace = selected.isNotEmpty()
            )
        }
    }

    override fun onCleared() {
        stopTimer()
        stopEyeRestTimer()
        eyeRestDismissJob?.cancel()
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
