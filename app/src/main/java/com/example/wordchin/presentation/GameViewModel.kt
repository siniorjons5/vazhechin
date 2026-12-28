package com.example.wordchin.presentation

import android.app.Application
import android.net.Uri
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
import com.example.wordchin.data.repository.ImportedWordBankStore
import com.example.wordchin.data.repository.InMemorySentenceRepository
import com.example.wordchin.data.repository.RoomStageRepository
import com.example.wordchin.data.repository.StageRepository
import com.example.wordchin.data.repository.WordBankDeletionStore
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
import com.example.wordchin.domain.validator.PersianNormalizer
import com.example.wordchin.presentation.ui.components.PersianDigits
import com.example.wordchin.presentation.ui.theme.WheelSkinRegistry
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
    private val deletionStore = WordBankDeletionStore(application)
    private val importedWordBankStore = ImportedWordBankStore(application)
    private val sessionTemporaryWords = LinkedHashMap<Int, LinkedHashSet<String>>()
    private val appContext = application
    private val initialEyeCare = eyeCareStore.load()

    private val _uiState = MutableStateFlow(
        GameUiState(
            isLoadingStage = true,
            totalDictionarySize = masterDictionary.size(),
            darkModePreference = initialEyeCare.darkModePreference,
            eyeRestReminderEnabled = initialEyeCare.eyeRestReminderEnabled,
            warmFilterEnabled = initialEyeCare.warmFilterEnabled,
            selectedWheelSkinId = initialEyeCare.selectedWheelSkinId,
            soundEnabled = initialEyeCare.soundEnabled,
            masterVolume = initialEyeCare.masterVolume,
            musicEnabled = initialEyeCare.musicEnabled,
            musicVolume = initialEyeCare.musicVolume,
            sfxEnabled = initialEyeCare.sfxEnabled,
            sfxVolume = initialEyeCare.sfxVolume
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentStageId: Long = 0L
    private var spentCoins: Long = initialEyeCare.spentCoins
    private var needsContinuePrompt: Boolean = initialEyeCare.needsContinuePrompt
    private var redHintSwapStageNumber: Long = initialEyeCare.redHintSwapStageNumber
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
            val deletedCount = withContext(Dispatchers.IO) {
                val deletedWords = deletionStore.loadDeletedWords()
                val importedWords = importedWordBankStore.loadAllImportedWords()
                if (application != null && masterDictionary is MasterPersianDictionary) {
                    val assetWords = AssetPersianDictionaryLoader.loadFromAssets(application)
                    val combinedWords = LinkedHashSet<String>(assetWords.size + importedWords.size).apply {
                        addAll(assetWords)
                        addAll(importedWords)
                    }
                    val filteredWords = if (deletedWords.isEmpty()) {
                        combinedWords
                    } else {
                        combinedWords.filterNotTo(LinkedHashSet()) { deletedWords.contains(it) }
                    }
                    masterDictionary.replaceAll(filteredWords)
                } else {
                    if (importedWords.isNotEmpty()) {
                        masterDictionary.addAll(importedWords)
                    }
                    if (deletedWords.isNotEmpty()) {
                        masterDictionary.removeWords(deletedWords)
                    }
                }
                if (deletedWords.isNotEmpty()) {
                    lifecycleManager.deleteWords(deletedWords)
                }
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
                deletedWords.size
            }
            _uiState.update { it.copy(deletedWordsCount = deletedCount) }
            resumeOrGenerateStage()
            refreshStats()
            val s = _uiState.value
            if (shouldShowContinuePrompt(s.currentStageNumber, s.completedStagesCount, s.discoveredWordsCount, s.totalScore)) {
                _uiState.update { it.copy(currentScreen = AppScreen.CONTINUE_PROMPT) }
            }
        }
    }

    fun onEvent(event: GameUiEvent) {
        when (event) {
            is GameUiEvent.LetterTapped -> {
                val s = _uiState.value
                if (s.isTimeUp) return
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
                goToStage(nextStage)
            }
            is GameUiEvent.PreviousStageTapped -> {
                goToPreviousStage()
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
                startTimerIfNeeded()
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
                    AppScreen.WORD_BANK -> {
                        val dest = _uiState.value.previousScreen
                        _uiState.update {
                            it.copy(
                                currentScreen = dest,
                                previousScreen = if (dest == AppScreen.SETTINGS) AppScreen.HOME else AppScreen.HOME
                            )
                        }
                        if (dest == AppScreen.GAMEPLAY) startTimerIfNeeded()
                    }
                    AppScreen.SETTINGS -> {
                        val dest = _uiState.value.previousScreen
                        _uiState.update { it.copy(currentScreen = dest) }
                        if (dest == AppScreen.GAMEPLAY) startTimerIfNeeded()
                    }
                    AppScreen.GAMEPLAY -> {
                        stopTimer()
                        viewModelScope.launch {
                            refreshStats()
                            val s = _uiState.value
                            val target = if (shouldShowContinuePrompt(s.currentStageNumber, s.completedStagesCount, s.discoveredWordsCount, s.totalScore)) {
                                AppScreen.CONTINUE_PROMPT
                            } else {
                                AppScreen.HOME
                            }
                            _uiState.update { it.copy(currentScreen = target, feedback = null) }
                        }
                    }
                    AppScreen.CONTINUE_PROMPT -> {
                        _uiState.update { it.copy(currentScreen = AppScreen.HOME, feedback = null) }
                    }
                    AppScreen.HOME -> Unit
                }
            }
            is GameUiEvent.GoHome -> {
                stopTimer()
                viewModelScope.launch {
                    refreshStats()
                    val s = _uiState.value
                    val target = if (shouldShowContinuePrompt(s.currentStageNumber, s.completedStagesCount, s.discoveredWordsCount, s.totalScore)) {
                        AppScreen.CONTINUE_PROMPT
                    } else {
                        AppScreen.HOME
                    }
                    _uiState.update {
                        it.copy(
                            currentScreen = target,
                            showInsufficientCoinsDialog = false,
                            showSkipWordConfirmDialog = false,
                            feedback = null
                        )
                    }
                }
            }
            is GameUiEvent.ToggleSound -> {
                val nextEnabled = !_uiState.value.soundEnabled
                eyeCareStore.saveSoundEnabled(nextEnabled)
                _uiState.update { it.copy(soundEnabled = nextEnabled) }
            }
            is GameUiEvent.OpenSoundSettings -> {
                _uiState.update { it.copy(showSoundSettingsDialog = true) }
            }
            is GameUiEvent.DismissSoundSettings -> {
                _uiState.update { it.copy(showSoundSettingsDialog = false) }
            }
            is GameUiEvent.SetMasterVolume -> {
                val clamped = event.volume.coerceIn(0f, 1f)
                val shouldEnable = if (clamped > 0f) true else _uiState.value.soundEnabled
                eyeCareStore.saveMasterVolume(clamped)
                if (shouldEnable != _uiState.value.soundEnabled) {
                    eyeCareStore.saveSoundEnabled(shouldEnable)
                }
                _uiState.update { it.copy(masterVolume = clamped, soundEnabled = shouldEnable) }
            }
            is GameUiEvent.SetMusicEnabled -> {
                eyeCareStore.saveMusicEnabled(event.enabled)
                _uiState.update { it.copy(musicEnabled = event.enabled) }
            }
            is GameUiEvent.SetMusicVolume -> {
                val clamped = event.volume.coerceIn(0f, 1f)
                val shouldEnable = if (clamped > 0f) true else _uiState.value.musicEnabled
                eyeCareStore.saveMusicVolume(clamped)
                if (shouldEnable != _uiState.value.musicEnabled) {
                    eyeCareStore.saveMusicEnabled(shouldEnable)
                }
                _uiState.update { it.copy(musicVolume = clamped, musicEnabled = shouldEnable) }
            }
            is GameUiEvent.SetSfxEnabled -> {
                eyeCareStore.saveSfxEnabled(event.enabled)
                _uiState.update { it.copy(sfxEnabled = event.enabled) }
            }
            is GameUiEvent.SetSfxVolume -> {
                val clamped = event.volume.coerceIn(0f, 1f)
                val shouldEnable = if (clamped > 0f) true else _uiState.value.sfxEnabled
                eyeCareStore.saveSfxVolume(clamped)
                if (shouldEnable != _uiState.value.sfxEnabled) {
                    eyeCareStore.saveSfxEnabled(shouldEnable)
                }
                _uiState.update { it.copy(sfxVolume = clamped, sfxEnabled = shouldEnable) }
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
            is GameUiEvent.SelectWheelSkin -> {
                val validId = WheelSkinRegistry.optionFor(event.skinId).id
                eyeCareStore.saveSelectedWheelSkinId(validId)
                _uiState.update { it.copy(selectedWheelSkinId = validId) }
            }
            is GameUiEvent.OpenWordBank -> {
                stopTimer()
                _uiState.update {
                    it.copy(
                        previousScreen = if (it.currentScreen == AppScreen.WORD_BANK) it.previousScreen else it.currentScreen,
                        currentScreen = AppScreen.WORD_BANK,
                        isUpdatingWordBank = true
                    )
                }
                refreshWordBankList()
            }
            is GameUiEvent.RequestSkipWord -> {
                handleRequestSkipWord()
            }
            is GameUiEvent.ConfirmSkipWord -> {
                handleConfirmSkipWord()
            }
            is GameUiEvent.DismissSkipWordDialog -> {
                _uiState.update { it.copy(showSkipWordConfirmDialog = false) }
            }
            is GameUiEvent.DismissInsufficientCoinsDialog -> {
                _uiState.update { it.copy(showInsufficientCoinsDialog = false) }
            }
            is GameUiEvent.OpenContinuePrompt -> {
                stopTimer()
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.CONTINUE_PROMPT,
                        showInsufficientCoinsDialog = false,
                        showSkipWordConfirmDialog = false,
                        feedback = null
                    )
                }
            }
            is GameUiEvent.ContinueGame -> {
                needsContinuePrompt = false
                eyeCareStore.saveNeedsContinuePrompt(false)
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.GAMEPLAY,
                        feedback = null
                    )
                }
                startTimerIfNeeded()
            }
            is GameUiEvent.RestartGameFromZero -> {
                handleRestartGameFromZero()
            }
            is GameUiEvent.DeleteWords -> {
                deleteWordsFromBank(event.words)
            }
            is GameUiEvent.RestoreDeletedWords -> {
                restoreAllDeletedWords()
            }
            is GameUiEvent.ConfirmAddWordToBank -> {
                confirmAddPendingWord()
            }
            is GameUiEvent.DismissAddWordToBank -> {
                dismissPendingWordDialog()
            }
            is GameUiEvent.ClearTemporaryWords -> {
                clearTemporarySessionWords()
            }
            is GameUiEvent.ImportWordsFromUri -> {
                importWordsFromUri(event.uriString)
            }
            is GameUiEvent.ImportWordsFromText -> {
                importWordsFromText(event.rawText)
            }
            is GameUiEvent.DismissWordBankMessage -> {
                _uiState.update { it.copy(wordBankFeedbackMessage = null) }
            }
        }
    }

    private fun refreshWordBankList() {
        viewModelScope.launch {
            val (sortedWords, deletedCount) = withContext(Dispatchers.Default) {
                val words = masterDictionary.getAllWords().sorted()
                val deleted = deletionStore.loadDeletedWords().size
                words to deleted
            }
            _uiState.update {
                it.copy(
                    wordBankWords = sortedWords,
                    deletedWordsCount = deletedCount,
                    totalDictionarySize = sortedWords.size,
                    isUpdatingWordBank = false
                )
            }
        }
    }

    private fun deleteWordsFromBank(wordsToDelete: Set<String>) {
        if (wordsToDelete.isEmpty()) return
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            val (sortedWords, deletedCount, tempSnapshot) = withContext(Dispatchers.IO) {
                deletionStore.addDeletedWords(wordsToDelete)
                importedWordBankStore.removeWords(wordsToDelete)
                removeWordsFromTemporarySession(wordsToDelete)
                masterDictionary.removeWords(wordsToDelete)
                lifecycleManager.deleteWords(wordsToDelete)
                val updatedWords = masterDictionary.getAllWords().sorted()
                Triple(updatedWords, deletionStore.loadDeletedWords().size, snapshotTemporaryWordsByLength())
            }
            _uiState.update {
                it.copy(
                    wordBankWords = sortedWords,
                    deletedWordsCount = deletedCount,
                    totalDictionarySize = sortedWords.size,
                    temporaryWordsByLength = tempSnapshot,
                    isUpdatingWordBank = false
                )
            }
            refreshStats()
        }
    }

    private fun restoreAllDeletedWords() {
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            val restoredWords = withContext(Dispatchers.IO) {
                deletionStore.restoreAll()
                val tempWords = currentTemporaryWordsSet()
                val importedWords = importedWordBankStore.loadAllImportedWords()
                if (appContext != null && masterDictionary is MasterPersianDictionary) {
                    val assetWords = AssetPersianDictionaryLoader.loadFromAssets(appContext)
                    val combined = LinkedHashSet<String>(
                        assetWords.size + importedWords.size + tempWords.size
                    ).apply {
                        addAll(assetWords)
                        addAll(importedWords)
                        addAll(tempWords)
                    }
                    masterDictionary.replaceAll(combined)
                } else if (masterDictionary is MasterPersianDictionary) {
                    val combined = LinkedHashSet<String>(
                        MasterPersianDictionary.MASTER_VOCABULARY.size + importedWords.size + tempWords.size
                    ).apply {
                        addAll(MasterPersianDictionary.MASTER_VOCABULARY)
                        addAll(importedWords)
                        addAll(tempWords)
                    }
                    masterDictionary.replaceAll(combined)
                }
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
                masterDictionary.getAllWords().sorted()
            }
            _uiState.update {
                it.copy(
                    wordBankWords = restoredWords,
                    deletedWordsCount = 0,
                    totalDictionarySize = restoredWords.size,
                    isUpdatingWordBank = false
                )
            }
            refreshStats()
        }
    }

    private fun importWordsFromUri(uriString: String) {
        val context = appContext ?: return
        _uiState.update { it.copy(isUpdatingWordBank = true, wordBankFeedbackMessage = null) }
        viewModelScope.launch {
            val parsedResult = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        AssetPersianDictionaryLoader.readWords(stream)
                    } ?: emptySet()
                }
            }
            if (parsedResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isUpdatingWordBank = false,
                        wordBankFeedbackMessage = "خطا در خواندن فایل انتخاب‌شده."
                    )
                }
                return@launch
            }
            applyImportedWordSet(parsedResult.getOrDefault(emptySet()))
        }
    }

    private fun importWordsFromText(rawText: String) {
        _uiState.update { it.copy(isUpdatingWordBank = true, wordBankFeedbackMessage = null) }
        viewModelScope.launch {
            val parsedWords = withContext(Dispatchers.Default) {
                AssetPersianDictionaryLoader.parseWords(rawText)
            }
            applyImportedWordSet(parsedWords)
        }
    }

    private suspend fun applyImportedWordSet(parsedWords: Set<String>) {
        if (parsedWords.isEmpty()) {
            _uiState.update {
                it.copy(
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = "هیچ کلمه معتبری در ورودی پیدا نشد."
                )
            }
            return
        }

        val (sortedWords, deletedCount, feedbackMsg) = withContext(Dispatchers.IO) {
            val newWords = parsedWords.filterNot { masterDictionary.contains(it) }
            val existingCount = parsedWords.size - newWords.size

            if (newWords.isNotEmpty()) {
                deletionStore.removeDeletedWords(newWords)
                importedWordBankStore.addWords(newWords)
                masterDictionary.addAll(newWords)
                lifecycleManager.registerVocabulary(newWords)
            }

            val updatedWords = masterDictionary.getAllWords().sorted()
            val currentDeleted = deletionStore.loadDeletedWords().size
            val message = if (newWords.isEmpty()) {
                "همه ${PersianDigits.format(parsedWords.size, useGrouping = true)} کلمه از قبل در بانک موجود بودند."
            } else {
                "${PersianDigits.format(newWords.size, useGrouping = true)} کلمه جدید به بانک اضافه شد (${PersianDigits.format(existingCount, useGrouping = true)} کلمه تکراری بود)."
            }
            Triple(updatedWords, currentDeleted, message)
        }

        _uiState.update {
            it.copy(
                wordBankWords = sortedWords,
                deletedWordsCount = deletedCount,
                totalDictionarySize = sortedWords.size,
                isUpdatingWordBank = false,
                wordBankFeedbackMessage = feedbackMsg
            )
        }
        refreshStats()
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
        if (state.isTimeUp || state.allSpecialWordsFound || state.isLoadingStage) return

        // When Hint button is RED (0 hints left): allow a ONE-TIME free swap of the special word(s).
        // If swap is impossible or already used in this stage, return to previous stage to collect gold.
        if (state.hintsUsedInStage >= state.maxHintsPerStage) {
            handleRedHintRescue()
            return
        }

        // Choose which unfound special word to reveal a hint letter for
        val revealPrimary = !state.specialWordFound && state.specialWordText.isNotEmpty()
        val targetWord = if (revealPrimary) state.specialWordText else state.secondSpecialWordText
        val currentRevealed = if (revealPrimary) state.revealedSpecialIndices else state.revealedSecondSpecialIndices
        if (targetWord.isEmpty()) return

        val unrevealed = targetWord.indices.filterNot {
            currentRevealed.contains(it) || targetWord[it] == '\u200C' || targetWord[it].isWhitespace()
        }
        val finalPrimary: Boolean
        val finalWord: String
        val finalIndex: Int
        if (unrevealed.isNotEmpty()) {
            finalPrimary = revealPrimary
            finalWord = targetWord
            finalIndex = unrevealed.first()
        } else if (revealPrimary && state.hasSecondSpecialWord && !state.secondSpecialWordFound) {
            val secUnrevealed = state.secondSpecialWordText.indices.filterNot {
                state.revealedSecondSpecialIndices.contains(it) ||
                    state.secondSpecialWordText[it] == '\u200C' ||
                    state.secondSpecialWordText[it].isWhitespace()
            }
            if (secUnrevealed.isEmpty()) {
                _uiState.update {
                    it.copy(feedback = FeedbackBanner.Info("دیگر حرف پنهانی برای راهنما باقی نمانده است."))
                }
                return
            }
            finalPrimary = false
            finalWord = state.secondSpecialWordText
            finalIndex = secUnrevealed.first()
        } else {
            _uiState.update {
                it.copy(feedback = FeedbackBanner.Info("دیگر حرف پنهانی برای راهنما باقی نمانده است."))
            }
            return
        }

        val revealedChar = finalWord[finalIndex]
        val usedNow = state.hintsUsedInStage + 1
        val remainingNow = (state.maxHintsPerStage - usedNow).coerceAtLeast(0)
        val extraNote = if (remainingNow == 0 && !state.redHintSwapUsedInStage) {
            " (با لمس دوباره دکمه قرمز می‌توانید یک‌بار کلمه ویژه را عوض کنید)"
        } else {
            ""
        }

        _uiState.update {
            it.copy(
                revealedSpecialIndices = if (finalPrimary) it.revealedSpecialIndices + finalIndex else it.revealedSpecialIndices,
                revealedSecondSpecialIndices = if (!finalPrimary) it.revealedSecondSpecialIndices + finalIndex else it.revealedSecondSpecialIndices,
                hintsUsedInStage = usedNow,
                hintCostCoins = 0L,
                feedback = FeedbackBanner.Info(
                    "راهنما: یکی از حروف کلمه ویژه «$revealedChar» است ($remainingNow راهنمای باقی‌مانده).$extraNote"
                )
            )
        }
    }

    private fun handleRedHintRescue() {
        val state = _uiState.value
        val stageNumber = state.currentStageNumber
        val oldStageId = currentStageId

        if (state.redHintSwapUsedInStage || redHintSwapStageNumber == stageNumber) {
            if (stageNumber > 1L) {
                goToPreviousStage(
                    feedback = FeedbackBanner.Info(
                        "فرصت تعویض رایگان این مرحله قبلاً استفاده شده است؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید."
                    )
                )
            } else {
                _uiState.update {
                    it.copy(
                        feedback = FeedbackBanner.Info(
                            "فرصت تعویض رایگان مرحله اول قبلاً استفاده شده است."
                        )
                    )
                }
            }
            return
        }

        val excluded = buildSet {
            if (state.specialWordText.isNotEmpty()) add(state.specialWordText)
            if (state.secondSpecialWordText.isNotEmpty()) add(state.secondSpecialWordText)
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStage = true, loadingMessage = "در حال تعویض کلمه ویژه...") }
            val canReplace = withContext(Dispatchers.Default) {
                stageGenerationEngine.hasReplacementSpecialWord(stageNumber, excluded)
            }
            if (!canReplace) {
                if (stageNumber > 1L) {
                    goToPreviousStageInternal(
                        targetStageNumber = stageNumber - 1L,
                        feedback = FeedbackBanner.Info(
                            "امکان تعویض کلمه ویژه وجود نداشت؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید."
                        )
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            feedback = FeedbackBanner.Info("امکان تعویض کلمه ویژه در مرحله اول وجود ندارد.")
                        )
                    }
                }
                return@launch
            }

            redHintSwapStageNumber = stageNumber
            eyeCareStore.saveRedHintSwapStageNumber(stageNumber)

            withContext(Dispatchers.IO) {
                if (oldStageId > 0L) {
                    lifecycleManager.returnActiveWordsToAvailable(oldStageId)
                    stageRepository.deleteStage(oldStageId)
                }
            }
            loadOrGenerateStage(
                stageNumber = stageNumber,
                excludedSpecialWords = excluded,
                strictTargetLength = true,
                markRedHintSwapUsed = true,
                initialFeedback = FeedbackBanner.Info("کلمه ویژه عوض شد! (فرصت تعویض رایگان این مرحله استفاده شد)"),
                onFailureFallbackToPrevious = true
            )
        }
    }

    private fun goToStage(stageNumber: Long, feedback: FeedbackBanner? = null) {
        if (stageNumber < 1L) return
        stopTimer()
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) {
                stageRepository.getStageByNumber(stageNumber)
            }
            if (existing != null) {
                resumeExistingStage(existing, initialFeedback = feedback)
            } else {
                loadOrGenerateStage(stageNumber, initialFeedback = feedback)
            }
        }
    }

    private fun goToPreviousStage(feedback: FeedbackBanner? = null) {
        val current = _uiState.value.currentStageNumber
        if (current <= 1L) return
        stopTimer()
        viewModelScope.launch {
            goToPreviousStageInternal(current - 1L, feedback)
        }
    }

    private suspend fun goToPreviousStageInternal(
        targetStageNumber: Long,
        feedback: FeedbackBanner? = null
    ) {
        val prevStage = withContext(Dispatchers.IO) {
            stageRepository.getStageByNumber(targetStageNumber)
        }
        if (prevStage != null) {
            resumeExistingStage(prevStage, initialFeedback = feedback)
        } else {
            loadOrGenerateStage(targetStageNumber, initialFeedback = feedback)
        }
    }

    private fun calculateHintCost(stageNumber: Long): Long = 0L

    private fun calculateSkipWordCost(stageNumber: Long): Long {
        return 2L * rewardPolicy.calculateBaseReward(stageNumber)
    }

    private fun shouldShowContinuePrompt(
        stageNumber: Long,
        completedStages: Long,
        discoveredWords: Int,
        availableCoins: Long
    ): Boolean {
        val hasProgress = completedStages > 0L || discoveredWords > 0 || stageNumber > 1L
        return hasProgress && (needsContinuePrompt || availableCoins <= 0L)
    }

    private suspend fun getAvailableCoins(): Long {
        val earned = withContext(Dispatchers.IO) {
            stageRepository.getTotalScore()
        }
        return (earned - spentCoins).coerceAtLeast(0L)
    }

    private fun handleRequestSkipWord() {
        val state = _uiState.value
        if (state.isStageCompleted || state.specialWordFound || state.isTimeUp || state.isLoadingStage) return
        val cost = calculateSkipWordCost(state.currentStageNumber)
        if (state.totalScore >= cost) {
            _uiState.update {
                it.copy(
                    skipWordCostCoins = cost,
                    showSkipWordConfirmDialog = true,
                    showInsufficientCoinsDialog = false
                )
            }
        } else {
            needsContinuePrompt = true
            eyeCareStore.saveNeedsContinuePrompt(true)
            _uiState.update {
                it.copy(
                    skipWordCostCoins = cost,
                    showSkipWordConfirmDialog = false,
                    showInsufficientCoinsDialog = true
                )
            }
        }
    }

    private fun handleConfirmSkipWord() {
        val state = _uiState.value
        val cost = calculateSkipWordCost(state.currentStageNumber)
        if (state.totalScore < cost) {
            needsContinuePrompt = true
            eyeCareStore.saveNeedsContinuePrompt(true)
            _uiState.update {
                it.copy(
                    showSkipWordConfirmDialog = false,
                    showInsufficientCoinsDialog = true
                )
            }
            return
        }

        val oldStageId = currentStageId
        val stageNumber = state.currentStageNumber
        _uiState.update { it.copy(showSkipWordConfirmDialog = false, isLoadingStage = true) }

        viewModelScope.launch {
            spentCoins += cost
            eyeCareStore.saveSpentCoins(spentCoins)
            val coinsAfter = getAvailableCoins()
            if (coinsAfter <= 0L) {
                needsContinuePrompt = true
                eyeCareStore.saveNeedsContinuePrompt(true)
            }

            withContext(Dispatchers.IO) {
                if (oldStageId > 0L) {
                    lifecycleManager.returnActiveWordsToAvailable(oldStageId)
                    stageRepository.deleteStage(oldStageId)
                }
            }
            loadOrGenerateStage(
                stageNumber = stageNumber,
                initialFeedback = FeedbackBanner.Info("کلمه جدید ساخته شد (−$cost سکه طلا)")
            )
        }
    }

    private fun handleRestartGameFromZero() {
        stopTimer()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAMEPLAY,
                isLoadingStage = true,
                showSkipWordConfirmDialog = false,
                showInsufficientCoinsDialog = false,
                duelActivePlayer = 1,
                duelPlayer1Score = 0L,
                duelPlayer2Score = 0L,
                totalScore = 0L,
                completedStagesCount = 0L,
                discoveredWordsCount = 0,
                feedback = null
            )
        }
        viewModelScope.launch {
            spentCoins = 0L
            needsContinuePrompt = false
            redHintSwapStageNumber = 0L
            eyeCareStore.saveSpentCoins(0L)
            eyeCareStore.saveNeedsContinuePrompt(false)
            eyeCareStore.saveRedHintSwapStageNumber(0L)
            currentStageId = 0L
            withContext(Dispatchers.IO) {
                stageRepository.resetAllStages()
                lifecycleManager.resetAllWordsToAvailable()
            }
            refreshStats()
            loadOrGenerateStage(1L)
        }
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

    private suspend fun resumeExistingStage(
        stage: StageEntity,
        initialFeedback: FeedbackBanner? = null
    ) {
        val letterItems = LetterItem.fromString(stage.lettersRaw)
        val uniqueLetterCount = letterItems.map { it.char }.toSet().size
        val stageWords = withContext(Dispatchers.IO) {
            stageRepository.getStageWords(stage.id)
        }
        val specialRows = stageWords.filter { it.wordRole == WordRole.SPECIAL }
        val expectedLength = StageGenerationEngine.requiredSpecialWordLength(stage.stageNumber)
        val expectedSpecialCount = StageGenerationEngine.requiredSpecialWordCount(stage.stageNumber)
        val hasLengthMismatch = !stage.isCompleted &&
            countVisibleLength(stage.specialWord) != expectedLength &&
            masterDictionary.getAllWords().any { countVisibleLength(it) == expectedLength }
        val hasCountMismatch = !stage.isCompleted && specialRows.size != expectedSpecialCount && expectedSpecialCount == 2

        if (
            letterItems.size > StageGenerationEngine.MAX_WHEEL_SLOTS ||
            uniqueLetterCount > StageGenerationEngine.MAX_WHEEL_SLOTS ||
            hasLengthMismatch ||
            hasCountMismatch
        ) {
            withContext(Dispatchers.IO) {
                lifecycleManager.returnActiveWordsToAvailable(stage.id)
                stageRepository.deleteStage(stage.id)
            }
            loadOrGenerateStage(stage.stageNumber, initialFeedback = initialFeedback)
            return
        }

        currentStageId = stage.id
        letterEngine.setPool(letterItems)

        val discoveredStageWords = stageWords.filter { it.isDiscovered }.map {
            FoundWord(
                word = it.normalizedWord,
                score = it.rewardAwarded,
                role = it.wordRole
            )
        }

        val totalScore = getAvailableCoins()

        val primarySpecialRow = specialRows.firstOrNull { it.normalizedWord == stage.specialWord }
            ?: specialRows.firstOrNull()
        val secondarySpecialRow = specialRows.firstOrNull { it.normalizedWord != primarySpecialRow?.normalizedWord }
        val primarySpecialText = primarySpecialRow?.normalizedWord ?: stage.specialWord
        val secondarySpecialText = secondarySpecialRow?.normalizedWord ?: ""
        val primarySpecialFound = primarySpecialRow?.isDiscovered == true
        val secondarySpecialFound = secondarySpecialRow?.isDiscovered == true
        val bonusDiscovered = stageWords.any { it.wordRole == WordRole.BONUS && it.isDiscovered }
        val maxHints = StageGenerationEngine.maxHintsForStage(stage.stageNumber)

        _uiState.update {
            it.copy(
                isLoadingStage = false,
                currentStageNumber = stage.stageNumber,
                stageBaseReward = rewardPolicy.calculateBaseReward(stage.stageNumber),
                skipWordCostCoins = calculateSkipWordCost(stage.stageNumber),
                hintCostCoins = calculateHintCost(stage.stageNumber),
                hintsUsedInStage = 0,
                maxHintsPerStage = maxHints,
                redHintSwapUsedInStage = redHintSwapStageNumber == stage.stageNumber,
                specialWordFound = primarySpecialFound,
                specialWordLength = primarySpecialText.length,
                specialWordText = primarySpecialText,
                revealedSpecialIndices = emptySet(),
                secondSpecialWordFound = secondarySpecialFound,
                secondSpecialWordLength = secondarySpecialText.length,
                secondSpecialWordText = secondarySpecialText,
                revealedSecondSpecialIndices = emptySet(),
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
                feedback = initialFeedback,
                elapsedSeconds = 0,
                remainingSeconds = GameUiState.TIMED_MODE_DURATION_SECONDS,
                isTimeUp = false
            )
        }
        startTimerIfNeeded()
    }

    private fun loadOrGenerateStage(
        stageNumber: Long,
        initialFeedback: FeedbackBanner? = null,
        excludedSpecialWords: Set<String> = emptySet(),
        strictTargetLength: Boolean = false,
        markRedHintSwapUsed: Boolean = false,
        onFailureFallbackToPrevious: Boolean = false
    ) {
        stopTimer()
        val maxHints = StageGenerationEngine.maxHintsForStage(stageNumber)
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
                    revealedSecondSpecialIndices = emptySet(),
                    hintsUsedInStage = 0,
                    maxHintsPerStage = maxHints,
                    selectedLetters = emptyList(),
                    selectedWord = "",
                    canSubmit = false,
                    canClear = false,
                    canBackspace = false
                )
            }

            val result = withContext(Dispatchers.Default) {
                stageGenerationEngine.generateStage(
                    stageNumber = stageNumber,
                    excludedSpecialWords = excludedSpecialWords,
                    strictTargetLength = strictTargetLength
                )
            }

            when (result) {
                is StageGenerationResult.Success -> {
                    currentStageId = result.stageId
                    letterEngine.setPool(result.letters)

                    val cumulativeScore = getAvailableCoins()

                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            currentStageNumber = result.stageNumber,
                            stageBaseReward = rewardPolicy.calculateBaseReward(result.stageNumber),
                            skipWordCostCoins = calculateSkipWordCost(result.stageNumber),
                            hintCostCoins = calculateHintCost(result.stageNumber),
                            hintsUsedInStage = 0,
                            maxHintsPerStage = maxHints,
                            redHintSwapUsedInStage = markRedHintSwapUsed || redHintSwapStageNumber == result.stageNumber,
                            specialWordFound = false,
                            specialWordLength = result.specialWord.length,
                            specialWordText = result.specialWord,
                            revealedSpecialIndices = emptySet(),
                            secondSpecialWordFound = false,
                            secondSpecialWordLength = result.secondSpecialWord.length,
                            secondSpecialWordText = result.secondSpecialWord,
                            revealedSecondSpecialIndices = emptySet(),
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
                            feedback = initialFeedback
                        )
                    }
                    startTimerIfNeeded()
                }

                is StageGenerationResult.VocabularyExhausted -> {
                    if (onFailureFallbackToPrevious && stageNumber > 1L) {
                        goToPreviousStageInternal(
                            targetStageNumber = stageNumber - 1L,
                            feedback = FeedbackBanner.Info("امکان تعویض کلمه ویژه وجود نداشت؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید.")
                        )
                    } else {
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
                }

                is StageGenerationResult.Failure -> {
                    if (onFailureFallbackToPrevious && stageNumber > 1L) {
                        goToPreviousStageInternal(
                            targetStageNumber = stageNumber - 1L,
                            feedback = FeedbackBanner.Info("امکان تعویض کلمه ویژه وجود نداشت؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید.")
                        )
                    } else {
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
                    applyWordDiscoveredResult(result)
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
                    val cleanWord = PersianNormalizer.normalize(word)
                    val (inMasterBank, alreadyGloballyDiscovered, fallbackDiscovery) = withContext(Dispatchers.IO) {
                        val inBank = masterDictionary.contains(cleanWord)
                        val discoveredBefore = if (inBank) {
                            lifecycleManager.getDiscoveredWords().contains(cleanWord)
                        } else {
                            false
                        }
                        val recoveredResult = if (inBank && !discoveredBefore && currentStageId > 0L) {
                            stageRepository.addStageWord(
                                StageWordEntity(
                                    stageId = currentStageId,
                                    normalizedWord = cleanWord,
                                    wordRole = WordRole.REGULAR
                                )
                            )
                            stageCompletionManager.processWordDiscovery(currentStageId, cleanWord)
                        } else {
                            null
                        }
                        Triple(inBank, discoveredBefore, recoveredResult)
                    }

                    when {
                        fallbackDiscovery is WordDiscoveryInStageResult.WordDiscovered -> {
                            applyWordDiscoveredResult(fallbackDiscovery)
                        }
                        inMasterBank && alreadyGloballyDiscovered -> {
                            letterEngine.clearSelection()
                            syncLetterState()
                            _uiState.update {
                                it.copy(
                                    feedback = FeedbackBanner.Error("کلمه «$cleanWord» قبلاً در مراحل گذشته کشف شده است.")
                                )
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    pendingWordToAdd = cleanWord,
                                    pendingWordToAddLength = visibleLen,
                                    feedback = null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun applyWordDiscoveredResult(
        result: WordDiscoveryInStageResult.WordDiscovered,
        customBanner: FeedbackBanner.Success? = null
    ) {
        letterEngine.clearSelection()
        syncLetterState()

        val currentState = _uiState.value
        val matchedPrimarySpecial = result.role == WordRole.SPECIAL && result.word == currentState.specialWordText
        val matchedSecondarySpecial = result.role == WordRole.SPECIAL &&
            currentState.secondSpecialWordText.isNotEmpty() &&
            result.word == currentState.secondSpecialWordText
        val newFound = FoundWord(
            word = result.word,
            score = result.rewardAwarded,
            role = result.role
        )
        val newScore = currentState.totalScore + result.rewardAwarded
        val isDuel = currentState.gameMode == GameMode.DUEL
        val activePlayer = currentState.duelActivePlayer

        val nextP1 = if (isDuel && activePlayer == 1) currentState.duelPlayer1Score + result.rewardAwarded else currentState.duelPlayer1Score
        val nextP2 = if (isDuel && activePlayer == 2) currentState.duelPlayer2Score + result.rewardAwarded else currentState.duelPlayer2Score
        val nextPlayer = if (isDuel && !result.isSpecialWord) {
            if (activePlayer == 1) 2 else 1
        } else {
            activePlayer
        }

        val isStageNowCompleted = currentState.isStageCompleted || result.isStageNowCompleted
        val feedbackBanner = customBanner ?: when (result.role) {
            WordRole.SPECIAL -> {
                if (result.isStageNowCompleted) {
                    FeedbackBanner.Success(
                        "آفرین! کلمه ویژه «${result.word}» کشف شد! (+${result.rewardAwarded} سکه) — می‌توانید در همین مرحله بمانید یا به مرحله بعد بروید.",
                        result.rewardAwarded
                    )
                } else {
                    FeedbackBanner.Success(
                        "عالی! اولین کلمه ویژه «${result.word}» کشف شد! (+${result.rewardAwarded} سکه) — یک کلمه ویژه دیگر باقی مانده است.",
                        result.rewardAwarded
                    )
                }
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

        if (result.isStageNowCompleted) {
            stopTimer()
        }

        _uiState.update {
            it.copy(
                totalScore = newScore,
                isStageCompleted = isStageNowCompleted,
                specialWordFound = it.specialWordFound || matchedPrimarySpecial || (result.isSpecialWord && !matchedSecondarySpecial),
                secondSpecialWordFound = it.secondSpecialWordFound || matchedSecondarySpecial,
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

    private fun confirmAddPendingWord() {
        val snapshot = _uiState.value
        val wordToAdd = snapshot.pendingWordToAdd ?: return
        val wordLength = snapshot.pendingWordToAddLength.takeIf { it >= GameUiState.MIN_WORD_LENGTH }
            ?: countVisibleLength(wordToAdd)

        letterEngine.clearSelection()
        syncLetterState()
        _uiState.update {
            it.copy(
                pendingWordToAdd = null,
                pendingWordToAddLength = 0
            )
        }

        viewModelScope.launch {
            val targetFileName = AssetPersianDictionaryLoader.fileNameForLength(wordLength)
            val (stageResult, newDictSize, tempSnapshot) = withContext(Dispatchers.IO) {
                addWordToTemporarySession(wordLength, wordToAdd)
                deletionStore.removeDeletedWords(listOf(wordToAdd))
                masterDictionary.addWord(wordToAdd)
                lifecycleManager.registerVocabulary(listOf(wordToAdd))

                val discovery = if (currentStageId > 0L && !_uiState.value.isTimeUp) {
                    stageRepository.addStageWord(
                        StageWordEntity(
                            stageId = currentStageId,
                            normalizedWord = wordToAdd,
                            wordRole = WordRole.REGULAR
                        )
                    )
                    stageCompletionManager.processWordDiscovery(currentStageId, wordToAdd)
                } else {
                    null
                }
                Triple(discovery, masterDictionary.size(), snapshotTemporaryWordsByLength())
            }

            _uiState.update {
                it.copy(
                    totalDictionarySize = newDictSize,
                    temporaryWordsByLength = tempSnapshot
                )
            }

            val persianLen = PersianDigits.format(wordLength)
            if (stageResult is WordDiscoveryInStageResult.WordDiscovered) {
                val banner = FeedbackBanner.Success(
                    "کلمه «$wordToAdd» موقتاً به دسته $persianLen حرفی ($targetFileName) اضافه و ثبت شد (+${stageResult.rewardAwarded} سکه)",
                    stageResult.rewardAwarded
                )
                applyWordDiscoveredResult(stageResult, customBanner = banner)
            } else {
                _uiState.update {
                    it.copy(
                        feedback = FeedbackBanner.Success(
                            "کلمه «$wordToAdd» موقتاً به دسته $persianLen حرفی ($targetFileName) اضافه شد.",
                            0L
                        )
                    )
                }
                refreshStats()
            }
        }
    }

    private fun clearTemporarySessionWords() {
        val toRemove = currentTemporaryWordsSet()
        if (toRemove.isEmpty()) return
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            val sortedWords = withContext(Dispatchers.IO) {
                synchronized(sessionTemporaryWords) {
                    sessionTemporaryWords.clear()
                }
                masterDictionary.removeWords(toRemove)
                lifecycleManager.deleteWords(toRemove)
                masterDictionary.getAllWords().sorted()
            }
            _uiState.update {
                it.copy(
                    wordBankWords = sortedWords,
                    totalDictionarySize = sortedWords.size,
                    temporaryWordsByLength = emptyMap(),
                    isUpdatingWordBank = false
                )
            }
            refreshStats()
        }
    }

    private fun addWordToTemporarySession(length: Int, cleanWord: String) {
        synchronized(sessionTemporaryWords) {
            sessionTemporaryWords.getOrPut(length) { LinkedHashSet() }.add(cleanWord)
        }
    }

    private fun removeWordsFromTemporarySession(words: Collection<String>) {
        if (words.isEmpty()) return
        val normalized = words.map { PersianNormalizer.normalize(it) }.toSet()
        synchronized(sessionTemporaryWords) {
            val iter = sessionTemporaryWords.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                entry.value.removeAll(normalized)
                if (entry.value.isEmpty()) {
                    iter.remove()
                }
            }
        }
    }

    private fun currentTemporaryWordsSet(): Set<String> {
        synchronized(sessionTemporaryWords) {
            val out = LinkedHashSet<String>()
            for (set in sessionTemporaryWords.values) {
                out.addAll(set)
            }
            return out
        }
    }

    private fun snapshotTemporaryWordsByLength(): Map<Int, List<String>> {
        synchronized(sessionTemporaryWords) {
            if (sessionTemporaryWords.isEmpty()) return emptyMap()
            return sessionTemporaryWords.entries
                .sortedBy { it.key }
                .associate { (len, words) -> len to words.toList() }
        }
    }

    private fun dismissPendingWordDialog() {
        letterEngine.clearSelection()
        syncLetterState()
        _uiState.update {
            it.copy(
                pendingWordToAdd = null,
                pendingWordToAddLength = 0
            )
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
    override suspend fun deleteWords(words: List<String>): Int {
        var c = 0
        words.forEach {
            if (db.remove(it) != null) c++
        }
        return c
    }
    override suspend fun resetAllWordsToAvailable(updatedAt: Long): Int {
        val count = db.size
        db.keys.toList().forEach { key ->
            val old = db[key] ?: return@forEach
            db[key] = old.copy(
                status = com.example.wordchin.domain.model.VocabularyStatus.AVAILABLE,
                activeStageId = null,
                activeLevelId = null,
                discoveredAtTimestamp = null,
                updatedAt = updatedAt
            )
        }
        return count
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
    override suspend fun addStageWord(stageWord: StageWordEntity) {
        val list = words.getOrPut(stageWord.stageId) { mutableListOf() }
        val clean = PersianNormalizer.normalize(stageWord.normalizedWord)
        if (list.none { it.normalizedWord == clean }) {
            list.add(stageWord.copy(normalizedWord = clean))
        }
    }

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
    override suspend fun deleteStage(stageId: Long) {
        words.remove(stageId)
        stages.remove(stageId)
    }
    override suspend fun resetAllStages() {
        words.clear()
        stages.clear()
    }
}
