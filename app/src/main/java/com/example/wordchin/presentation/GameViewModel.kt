package com.example.wordchin.presentation

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import com.example.wordchin.data.db.WordchinDatabase
import com.example.wordchin.data.db.entity.PendingWordEntity
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.dictionary.AssetPersianDictionaryLoader
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.dictionary.SpecialWordManager
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.EyeCarePreferencesStore
import com.example.wordchin.data.repository.ImportedWordBankStore
import com.example.wordchin.data.repository.InMemoryPendingWordRepository
import com.example.wordchin.data.repository.InMemorySentenceRepository
import com.example.wordchin.data.repository.PendingWordRepository
import com.example.wordchin.data.repository.RoomPendingWordRepository
import com.example.wordchin.data.repository.RoomStageRepository
import com.example.wordchin.data.repository.SharedPrefsSpecialWordUsageStore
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
import com.example.wordchin.domain.model.WordBankType
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.domain.repository.PersianDictionaryRepository
import com.example.wordchin.domain.repository.SentenceRepository
import com.example.wordchin.domain.validator.PersianNormalizer
import com.example.wordchin.presentation.audio.MusicTrackRegistry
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
    val rewardPolicy: StageRewardPolicy = StandardStageRewardPolicy(),
    val validationDictionary: PersianDictionaryRepository = MasterPersianDictionary(emptyList()),
    customSpecialWordManager: SpecialWordManager? = null,
    customPendingWordRepository: PendingWordRepository? = null
) : ViewModel() {

    // Reuse of the same letter inside a single word is explicitly enabled for Wordchin gameplay.
    private val letterEngine = LetterEngine(allowReuse = true)

    private val lifecycleManager: VocabularyLifecycleManager
    private val stageRepository: StageRepository
    val pendingWordRepository: PendingWordRepository
    private val letterGenerator = LetterGenerator()
    private val wordDiscoveryEngine = WordDiscoveryEngine(
        dictionary = masterDictionary,
        secondaryDictionary = validationDictionary
    )
    private val stageGenerationEngine: StageGenerationEngine
    private val stageCompletionManager: StageCompletionManager
    val specialWordManager: SpecialWordManager
    val sentenceRepository: SentenceRepository = InMemorySentenceRepository(masterDictionary)

    private val eyeCareStore = EyeCarePreferencesStore(application)
    private val primaryDeletionStore = WordBankDeletionStore(application, WordBankDeletionStore.PRIMARY_FILE_NAME)
    private val primaryImportedStore = ImportedWordBankStore(application, ImportedWordBankStore.PRIMARY_FILE_NAME)
    private val referenceDeletionStore = WordBankDeletionStore(application, WordBankDeletionStore.REFERENCE_FILE_NAME)
    private val referenceImportedStore = ImportedWordBankStore(application, ImportedWordBankStore.REFERENCE_FILE_NAME)
    private val sessionTemporaryWords = LinkedHashSet<String>()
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
            sfxVolume = initialEyeCare.sfxVolume,
            selectedMusicTrackId = if (
                initialEyeCare.selectedMusicTrackId == MusicTrackRegistry.TRACK_ID_CUSTOM &&
                (initialEyeCare.customMusicTrackPath.isBlank() || !File(initialEyeCare.customMusicTrackPath).exists())
            ) {
                MusicTrackRegistry.TRACK_ID_RANDOM
            } else {
                initialEyeCare.selectedMusicTrackId
            },
            musicLoopEnabled = initialEyeCare.musicLoopEnabled,
            customMusicTrackName = initialEyeCare.customMusicTrackName,
            customMusicTrackPath = initialEyeCare.customMusicTrackPath,
            availableHints = initialEyeCare.availableHints,
            foundWordsBoxOpacity = initialEyeCare.foundWordsBoxOpacity
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentStageId: Long = 0L
    private var spentCoins: Long = initialEyeCare.spentCoins
    private var needsContinuePrompt: Boolean = initialEyeCare.needsContinuePrompt
    private var redHintSwapStageNumber: Long = initialEyeCare.redHintSwapStageNumber
    private var highestRewardedHintStageNumber: Long = initialEyeCare.highestRewardedHintStageNumber
    private var timerJob: Job? = null
    private var eyeRestTimerJob: Job? = null
    private var eyeRestDismissJob: Job? = null
    private var feedbackDismissJob: Job? = null
    private var transitionProgressJob: Job? = null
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

        pendingWordRepository = customPendingWordRepository ?: if (database != null) {
            RoomPendingWordRepository(database.pendingWordDao())
        } else {
            InMemoryPendingWordRepository()
        }

        val specialUsageStore = SharedPrefsSpecialWordUsageStore(application)
        specialWordManager = customSpecialWordManager ?: if (application != null) {
            SpecialWordManager(
                context = application,
                usageStore = specialUsageStore
            )
        } else {
            SpecialWordManager(usageStore = specialUsageStore)
        }

        stageGenerationEngine = customStageEngine ?: StageGenerationEngine(
            masterDictionary = masterDictionary,
            discoveryEngine = wordDiscoveryEngine,
            lifecycleManager = lifecycleManager,
            stageRepository = stageRepository,
            letterGenerator = letterGenerator,
            allowLetterReuse = true,
            specialWordManager = specialWordManager,
            pendingWordRepository = pendingWordRepository
        )

        stageCompletionManager = customCompletionManager ?: StageCompletionManager(
            stageRepository = stageRepository,
            lifecycleManager = lifecycleManager,
            rewardPolicy = rewardPolicy
        )

        viewModelScope.launch {
            val (primaryDeletedCount, refDeletedCount, refSize) = withContext(Dispatchers.IO) {
                // 1. Load Primary (16k Special/Bonus) bank
                val primaryDeleted = primaryDeletionStore.loadDeletedWords()
                val primaryImported = primaryImportedStore.loadAllImportedWords()
                if (application != null && masterDictionary is MasterPersianDictionary) {
                    val assetWords = AssetPersianDictionaryLoader.loadPrimaryFromAssets(application)
                    val combinedWords = LinkedHashSet<String>(assetWords.size + primaryImported.size).apply {
                        addAll(assetWords)
                        addAll(primaryImported)
                    }
                    val filteredWords = if (primaryDeleted.isEmpty()) {
                        combinedWords
                    } else {
                        combinedWords.filterNotTo(LinkedHashSet()) { primaryDeleted.contains(it) }
                    }
                    masterDictionary.replaceAll(filteredWords)
                } else {
                    if (primaryImported.isNotEmpty()) {
                        masterDictionary.addAll(primaryImported)
                    }
                    if (primaryDeleted.isNotEmpty()) {
                        masterDictionary.removeWords(primaryDeleted)
                    }
                }
                if (primaryDeleted.isNotEmpty()) {
                    lifecycleManager.deleteWords(primaryDeleted)
                }
                // Preload curated special_words_clean.json once (offline-first, UTF-8, cached in memory)
                specialWordManager.ensureLoaded()
                val curatedSpecialWords = specialWordManager.getAllWords()
                if (curatedSpecialWords.isNotEmpty()) {
                    masterDictionary.addAll(curatedSpecialWords)
                }
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
                lifecycleManager.recycleConsumedWordsIfNeeded(masterDictionary.getAllWords())

                // 2. Load Reference (60k validation) bank
                val refDeleted = referenceDeletionStore.loadDeletedWords()
                val refImported = referenceImportedStore.loadAllImportedWords()
                if (application != null && validationDictionary is MasterPersianDictionary) {
                    val refAssetWords = AssetPersianDictionaryLoader.loadReferenceFromAssets(application)
                    val combinedRef = LinkedHashSet<String>(refAssetWords.size + refImported.size).apply {
                        addAll(refAssetWords)
                        addAll(refImported)
                    }
                    val filteredRef = if (refDeleted.isEmpty()) {
                        combinedRef
                    } else {
                        combinedRef.filterNotTo(LinkedHashSet()) { refDeleted.contains(it) }
                    }
                    validationDictionary.replaceAll(filteredRef)
                } else {
                    if (refImported.isNotEmpty()) {
                        validationDictionary.addAll(refImported)
                    }
                    if (refDeleted.isNotEmpty()) {
                        validationDictionary.removeWords(refDeleted)
                    }
                }

                Triple(primaryDeleted.size, refDeleted.size, validationDictionary.size())
            }
            _uiState.update {
                it.copy(
                    deletedWordsCount = primaryDeletedCount,
                    referenceDeletedWordsCount = refDeletedCount,
                    referenceDictionarySize = refSize
                )
            }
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
                syncLetterState(clearSwapSelection = true)
            }
            is GameUiEvent.SelectedSlotTapped -> {
                val s = _uiState.value
                if (s.isTimeUp) return
                val slots = letterEngine.getSelectedSlots()
                if (event.index !in slots.indices) return
                val currentSwap = s.swappingSlotIndex
                when {
                    currentSwap == null -> {
                        _uiState.update { it.copy(swappingSlotIndex = event.index) }
                    }
                    currentSwap == event.index -> {
                        _uiState.update { it.copy(swappingSlotIndex = null) }
                    }
                    else -> {
                        letterEngine.swapSelectedSlots(currentSwap, event.index)
                        syncLetterState(clearSwapSelection = true)
                    }
                }
            }
            is GameUiEvent.SelectedSlotLongPressed -> {
                val s = _uiState.value
                if (s.isTimeUp) return
                val cleared = letterEngine.clearSelectedSlot(event.index)
                if (cleared) {
                    syncLetterState(clearSwapSelection = true)
                } else if (letterEngine.hasEmptySlot()) {
                    setTimedFeedback(FeedbackBanner.Info("اول جای خالی قبلی را پر کنید."))
                }
            }
            is GameUiEvent.BackspaceTapped -> {
                if (_uiState.value.isTimeUp) return
                letterEngine.removeLastSelectedLetter()
                syncLetterState(clearSwapSelection = true)
            }
            is GameUiEvent.ClearTapped -> {
                letterEngine.clearSelection()
                syncLetterState(clearSwapSelection = true)
            }
            is GameUiEvent.SubmitTapped -> {
                submitCurrentWord()
            }
            is GameUiEvent.HintTapped -> {
                revealHintLetter()
            }
            is GameUiEvent.DismissFeedbackTapped -> {
                feedbackDismissJob?.cancel()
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
                goToStage(nextStage, showTransitionScreen = true)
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
            is GameUiEvent.SelectMusicTrack -> {
                eyeCareStore.saveSelectedMusicTrackId(event.trackId)
                if (! _uiState.value.musicEnabled) {
                    eyeCareStore.saveMusicEnabled(true)
                }
                _uiState.update {
                    it.copy(
                        selectedMusicTrackId = event.trackId,
                        musicEnabled = true
                    )
                }
            }
            is GameUiEvent.SetMusicLoopEnabled -> {
                eyeCareStore.saveMusicLoopEnabled(event.enabled)
                _uiState.update { it.copy(musicLoopEnabled = event.enabled) }
            }
            is GameUiEvent.ImportCustomMusicFromUri -> {
                importCustomMusicFromUri(event.uriString)
            }
            is GameUiEvent.ClearCustomMusicTrack -> {
                clearCustomMusicTrack()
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
            is GameUiEvent.SetFoundWordsBoxOpacity -> {
                val clamped = event.opacity.coerceIn(
                    EyeCarePreferencesStore.MIN_FOUND_WORDS_OPACITY,
                    1f
                )
                eyeCareStore.saveFoundWordsBoxOpacity(clamped)
                _uiState.update { it.copy(foundWordsBoxOpacity = clamped) }
            }
            is GameUiEvent.OpenWordBank -> {
                stopTimer()
                _uiState.update {
                    it.copy(
                        previousScreen = if (it.currentScreen == AppScreen.WORD_BANK) it.previousScreen else it.currentScreen,
                        currentScreen = AppScreen.WORD_BANK,
                        activeWordBankType = event.bankType,
                        wordBankWords = emptyList(),
                        wordBankMetadataMap = emptyMap(),
                        isUpdatingWordBank = true,
                        wordBankFeedbackMessage = null
                    )
                }
                refreshWordBankList(event.bankType)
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
                confirmAddPendingWord(event.targetBank)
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
            is GameUiEvent.ExportWordsToUri -> {
                exportWordsToUri(event.uriString, event.wordsToExport)
            }
            is GameUiEvent.DismissWordBankMessage -> {
                _uiState.update { it.copy(wordBankFeedbackMessage = null) }
            }
        }
    }

    private fun dictionaryFor(bankType: WordBankType): PersianDictionaryRepository =
        when (bankType) {
            WordBankType.PRIMARY -> masterDictionary
            WordBankType.REFERENCE, WordBankType.USER_PENDING -> validationDictionary
        }

    private fun deletionStoreFor(bankType: WordBankType): WordBankDeletionStore =
        when (bankType) {
            WordBankType.PRIMARY -> primaryDeletionStore
            WordBankType.REFERENCE, WordBankType.USER_PENDING -> referenceDeletionStore
        }

    private fun importedStoreFor(bankType: WordBankType): ImportedWordBankStore =
        when (bankType) {
            WordBankType.PRIMARY -> primaryImportedStore
            WordBankType.REFERENCE, WordBankType.USER_PENDING -> referenceImportedStore
        }

    private fun buildPendingMetadataMap(entries: List<PendingWordEntity>): Map<String, String> =
        entries.associate { entry ->
            val foundFa = PersianDigits.format(entry.foundAtStageNumber)
            val label = if (entry.isUsed && entry.usedAtStageNumber != null) {
                "مرحله $foundFa ← استفاده در ${PersianDigits.format(entry.usedAtStageNumber)}"
            } else {
                "مرحله $foundFa • در انتظار"
            }
            entry.normalizedWord to label
        }

    private fun refreshWordBankList(bankType: WordBankType = _uiState.value.activeWordBankType) {
        viewModelScope.launch {
            if (bankType == WordBankType.USER_PENDING) {
                val entries = withContext(Dispatchers.IO) {
                    pendingWordRepository.getAllPendingWords()
                }
                val words = entries.map { it.normalizedWord }
                val metadata = buildPendingMetadataMap(entries)
                _uiState.update { state ->
                    if (state.activeWordBankType != bankType) return@update state
                    state.copy(
                        wordBankWords = words,
                        wordBankMetadataMap = metadata,
                        pendingWordBankSize = words.size,
                        isUpdatingWordBank = false
                    )
                }
                return@launch
            }

            val (sortedWords, deletedCount) = withContext(Dispatchers.Default) {
                val words = dictionaryFor(bankType).getAllWords().sorted()
                val deleted = deletionStoreFor(bankType).loadDeletedWords().size
                words to deleted
            }
            _uiState.update { state ->
                if (state.activeWordBankType != bankType) return@update state
                when (bankType) {
                    WordBankType.PRIMARY -> state.copy(
                        wordBankWords = sortedWords,
                        wordBankMetadataMap = emptyMap(),
                        deletedWordsCount = deletedCount,
                        totalDictionarySize = sortedWords.size,
                        isUpdatingWordBank = false
                    )
                    WordBankType.REFERENCE -> state.copy(
                        wordBankWords = sortedWords,
                        wordBankMetadataMap = emptyMap(),
                        referenceDeletedWordsCount = deletedCount,
                        referenceDictionarySize = sortedWords.size,
                        isUpdatingWordBank = false
                    )
                    WordBankType.USER_PENDING -> state
                }
            }
        }
    }

    private fun deleteWordsFromBank(wordsToDelete: Set<String>) {
        if (wordsToDelete.isEmpty()) return
        val bankType = _uiState.value.activeWordBankType
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            if (bankType == WordBankType.USER_PENDING) {
                val entries = withContext(Dispatchers.IO) {
                    pendingWordRepository.deleteWords(wordsToDelete)
                    pendingWordRepository.getAllPendingWords()
                }
                val words = entries.map { it.normalizedWord }
                val metadata = buildPendingMetadataMap(entries)
                _uiState.update { state ->
                    state.copy(
                        wordBankWords = words,
                        wordBankMetadataMap = metadata,
                        pendingWordBankSize = words.size,
                        isUpdatingWordBank = false
                    )
                }
                refreshStats()
                return@launch
            }

            val (sortedWords, deletedCount, tempSnapshot) = withContext(Dispatchers.IO) {
                val targetDict = dictionaryFor(bankType)
                val targetDeletion = deletionStoreFor(bankType)
                val targetImported = importedStoreFor(bankType)
                targetDeletion.addDeletedWords(wordsToDelete)
                targetImported.removeWords(wordsToDelete)
                removeWordsFromTemporarySession(wordsToDelete)
                targetDict.removeWords(wordsToDelete)
                if (bankType == WordBankType.PRIMARY) {
                    lifecycleManager.deleteWords(wordsToDelete)
                }
                val updatedWords = targetDict.getAllWords().sorted()
                Triple(updatedWords, targetDeletion.loadDeletedWords().size, snapshotTemporaryWords())
            }
            _uiState.update { state ->
                when (bankType) {
                    WordBankType.PRIMARY -> state.copy(
                        wordBankWords = sortedWords,
                        wordBankMetadataMap = emptyMap(),
                        deletedWordsCount = deletedCount,
                        totalDictionarySize = sortedWords.size,
                        temporaryWords = tempSnapshot,
                        isUpdatingWordBank = false
                    )
                    WordBankType.REFERENCE -> state.copy(
                        wordBankWords = sortedWords,
                        wordBankMetadataMap = emptyMap(),
                        referenceDeletedWordsCount = deletedCount,
                        referenceDictionarySize = sortedWords.size,
                        temporaryWords = tempSnapshot,
                        isUpdatingWordBank = false
                    )
                    WordBankType.USER_PENDING -> state
                }
            }
            refreshStats()
        }
    }

    private fun restoreAllDeletedWords() {
        val bankType = _uiState.value.activeWordBankType
        if (bankType == WordBankType.USER_PENDING) {
            refreshWordBankList(WordBankType.USER_PENDING)
            return
        }
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            val restoredWords = withContext(Dispatchers.IO) {
                val targetDict = dictionaryFor(bankType)
                val targetDeletion = deletionStoreFor(bankType)
                val targetImported = importedStoreFor(bankType)
                targetDeletion.restoreAll()
                val importedWords = targetImported.loadAllImportedWords()
                val tempWords = if (bankType == WordBankType.REFERENCE) currentTemporaryWordsSet() else emptySet()

                if (appContext != null && targetDict is MasterPersianDictionary) {
                    val assetWords = when (bankType) {
                        WordBankType.PRIMARY -> AssetPersianDictionaryLoader.loadPrimaryFromAssets(appContext)
                        WordBankType.REFERENCE, WordBankType.USER_PENDING -> AssetPersianDictionaryLoader.loadReferenceFromAssets(appContext)
                    }
                    val combined = LinkedHashSet<String>(
                        assetWords.size + importedWords.size + tempWords.size
                    ).apply {
                        addAll(assetWords)
                        addAll(importedWords)
                        addAll(tempWords)
                    }
                    targetDict.replaceAll(combined)
                } else if (targetDict is MasterPersianDictionary) {
                    val base = if (bankType == WordBankType.PRIMARY) {
                        MasterPersianDictionary.MASTER_VOCABULARY
                    } else {
                        emptyList()
                    }
                    val combined = LinkedHashSet<String>(
                        base.size + importedWords.size + tempWords.size
                    ).apply {
                        addAll(base)
                        addAll(importedWords)
                        addAll(tempWords)
                    }
                    targetDict.replaceAll(combined)
                }
                if (bankType == WordBankType.PRIMARY) {
                    lifecycleManager.registerVocabulary(targetDict.getAllWords())
                }
                targetDict.getAllWords().sorted()
            }
            _uiState.update { state ->
                when (bankType) {
                    WordBankType.PRIMARY -> state.copy(
                        wordBankWords = restoredWords,
                        wordBankMetadataMap = emptyMap(),
                        deletedWordsCount = 0,
                        totalDictionarySize = restoredWords.size,
                        isUpdatingWordBank = false
                    )
                    WordBankType.REFERENCE -> state.copy(
                        wordBankWords = restoredWords,
                        wordBankMetadataMap = emptyMap(),
                        referenceDeletedWordsCount = 0,
                        referenceDictionarySize = restoredWords.size,
                        isUpdatingWordBank = false
                    )
                    WordBankType.USER_PENDING -> state
                }
            }
            refreshStats()
        }
    }

    private fun importWordsFromUri(uriString: String) {
        val context = appContext ?: return
        val bankType = _uiState.value.activeWordBankType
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
            applyImportedWordSet(bankType, parsedResult.getOrDefault(emptySet()))
        }
    }

    private fun importWordsFromText(rawText: String) {
        val bankType = _uiState.value.activeWordBankType
        _uiState.update { it.copy(isUpdatingWordBank = true, wordBankFeedbackMessage = null) }
        viewModelScope.launch {
            val parsedWords = withContext(Dispatchers.Default) {
                AssetPersianDictionaryLoader.parseWords(rawText)
            }
            applyImportedWordSet(bankType, parsedWords)
        }
    }

    private suspend fun applyImportedWordSet(bankType: WordBankType, parsedWords: Set<String>) {
        if (parsedWords.isEmpty()) {
            _uiState.update {
                it.copy(
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = "هیچ کلمه معتبری در ورودی پیدا نشد."
                )
            }
            return
        }

        if (bankType == WordBankType.USER_PENDING) {
            val stageNum = _uiState.value.currentStageNumber.coerceAtLeast(1L)
            val (entries, addedCount, existingCount) = withContext(Dispatchers.IO) {
                val added = pendingWordRepository.savePendingWords(parsedWords, stageNum)
                val updatedEntries = pendingWordRepository.getAllPendingWords()
                Triple(updatedEntries, added, parsedWords.size - added)
            }
            val words = entries.map { it.normalizedWord }
            val metadata = buildPendingMetadataMap(entries)
            val message = if (addedCount == 0) {
                "همه ${PersianDigits.format(parsedWords.size, useGrouping = true)} کلمه از قبل در بانک کلمات جدید موجود بودند."
            } else {
                "${PersianDigits.format(addedCount, useGrouping = true)} کلمه جدید به بانک کلمات جدید اضافه شد (${PersianDigits.format(existingCount, useGrouping = true)} کلمه تکراری بود)."
            }
            _uiState.update {
                it.copy(
                    wordBankWords = words,
                    wordBankMetadataMap = metadata,
                    pendingWordBankSize = words.size,
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = message
                )
            }
            refreshStats()
            return
        }

        val (sortedWords, deletedCount, feedbackMsg) = withContext(Dispatchers.IO) {
            val targetDict = dictionaryFor(bankType)
            val targetDeletion = deletionStoreFor(bankType)
            val targetImported = importedStoreFor(bankType)
            val newWords = parsedWords.filterNot { targetDict.contains(it) }
            val existingCount = parsedWords.size - newWords.size

            if (newWords.isNotEmpty()) {
                targetDeletion.removeDeletedWords(newWords)
                targetImported.addWords(newWords)
                targetDict.addAll(newWords)
                if (bankType == WordBankType.PRIMARY) {
                    lifecycleManager.registerVocabulary(newWords)
                }
            }

            val updatedWords = targetDict.getAllWords().sorted()
            val currentDeleted = targetDeletion.loadDeletedWords().size
            val bankLabel = if (bankType == WordBankType.PRIMARY) "بانک اصلی (ویژه و بونوس)" else "بانک مرجع فارسی"
            val message = if (newWords.isEmpty()) {
                "همه ${PersianDigits.format(parsedWords.size, useGrouping = true)} کلمه از قبل در $bankLabel موجود بودند."
            } else {
                "${PersianDigits.format(newWords.size, useGrouping = true)} کلمه جدید به $bankLabel اضافه شد (${PersianDigits.format(existingCount, useGrouping = true)} کلمه تکراری بود)."
            }
            Triple(updatedWords, currentDeleted, message)
        }

        _uiState.update { state ->
            when (bankType) {
                WordBankType.PRIMARY -> state.copy(
                    wordBankWords = sortedWords,
                    wordBankMetadataMap = emptyMap(),
                    deletedWordsCount = deletedCount,
                    totalDictionarySize = sortedWords.size,
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = feedbackMsg
                )
                WordBankType.REFERENCE -> state.copy(
                    wordBankWords = sortedWords,
                    wordBankMetadataMap = emptyMap(),
                    referenceDeletedWordsCount = deletedCount,
                    referenceDictionarySize = sortedWords.size,
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = feedbackMsg
                )
                WordBankType.USER_PENDING -> state
            }
        }
        refreshStats()
    }

    private fun exportWordsToUri(uriString: String, explicitWords: List<String>?) {
        val context = appContext ?: return
        val bankType = _uiState.value.activeWordBankType
        _uiState.update { it.copy(isUpdatingWordBank = true, wordBankFeedbackMessage = null) }
        viewModelScope.launch {
            val exportResult = withContext(Dispatchers.IO) {
                runCatching {
                    val wordsList = if (!explicitWords.isNullOrEmpty()) {
                        explicitWords
                    } else if (bankType == WordBankType.USER_PENDING) {
                        pendingWordRepository.getAllPendingWords().map { it.normalizedWord }
                    } else {
                        dictionaryFor(bankType).getAllWords().sorted()
                    }
                    val uri = Uri.parse(uriString)
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                            wordsList.forEachIndexed { index, word ->
                                if (index > 0) writer.newLine()
                                writer.write(word)
                            }
                        }
                    } ?: error("Cannot open output stream")
                    wordsList.size
                }
            }
            val bankLabel = when (bankType) {
                WordBankType.PRIMARY -> "کلمات ویژه و بونوس"
                WordBankType.REFERENCE -> "بانک واژگان فارسی"
                WordBankType.USER_PENDING -> "کلمات جدید ذخیره‌شده"
            }
            _uiState.update {
                it.copy(
                    isUpdatingWordBank = false,
                    wordBankFeedbackMessage = exportResult.fold(
                        onSuccess = { count ->
                            "${PersianDigits.format(count, useGrouping = true)} کلمه از «$bankLabel» با موفقیت ذخیره شد."
                        },
                        onFailure = {
                            "خطا در ذخیره فایل خروجی."
                        }
                    )
                )
            }
        }
    }

    private fun importCustomMusicFromUri(uriString: String) {
        val context = appContext ?: return
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    val displayName = context.contentResolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) cursor.getString(idx) else null
                        } else {
                            null
                        }
                    }?.takeIf { it.isNotBlank() } ?: "آهنگ دلخواه شما"

                    val outFile = File(context.filesDir, "custom_bgm_track")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: error("Cannot read selected audio file")
                    displayName to outFile.absolutePath
                }
            }
            imported.onSuccess { (displayName, filePath) ->
                eyeCareStore.saveCustomMusicTrack(displayName, filePath)
                eyeCareStore.saveSelectedMusicTrackId(MusicTrackRegistry.TRACK_ID_CUSTOM)
                if (!_uiState.value.musicEnabled) {
                    eyeCareStore.saveMusicEnabled(true)
                }
                _uiState.update {
                    it.copy(
                        customMusicTrackName = displayName,
                        customMusicTrackPath = filePath,
                        selectedMusicTrackId = MusicTrackRegistry.TRACK_ID_CUSTOM,
                        musicEnabled = true
                    )
                }
            }
        }
    }

    private fun clearCustomMusicTrack() {
        val currentPath = _uiState.value.customMusicTrackPath
        viewModelScope.launch(Dispatchers.IO) {
            if (currentPath.isNotBlank()) {
                runCatching { File(currentPath).delete() }
            }
        }
        eyeCareStore.saveCustomMusicTrack("", "")
        val fallbackTrack = if (_uiState.value.selectedMusicTrackId == MusicTrackRegistry.TRACK_ID_CUSTOM) {
            MusicTrackRegistry.TRACK_ID_RANDOM
        } else {
            _uiState.value.selectedMusicTrackId
        }
        eyeCareStore.saveSelectedMusicTrackId(fallbackTrack)
        _uiState.update {
            it.copy(
                customMusicTrackName = "",
                customMusicTrackPath = "",
                selectedMusicTrackId = fallbackTrack
            )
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

    private fun setTimedFeedback(banner: FeedbackBanner?) {
        feedbackDismissJob?.cancel()
        _uiState.update { it.copy(feedback = banner) }
        if (banner != null) {
            feedbackDismissJob = viewModelScope.launch {
                delay(FEEDBACK_AUTO_DISMISS_MS)
                _uiState.update { current ->
                    if (current.feedback === banner) current.copy(feedback = null) else current
                }
            }
        }
    }

    private fun consumeOneGlobalHint(): Int {
        val next = (_uiState.value.availableHints - 1).coerceIn(0, GameUiState.MAX_GLOBAL_HINTS)
        eyeCareStore.saveAvailableHints(next)
        return next
    }

    private fun revealHintLetter() {
        val state = _uiState.value
        if (state.isTimeUp || state.allSpecialWordsFound || state.isLoadingStage) return

        // Global persistent hint limiter: 0..5 across stages (+1 on advancing to each new stage)
        if (state.availableHints <= 0) {
            setTimedFeedback(
                FeedbackBanner.Info("کمکی باقی نمانده! با رفتن به مرحله بعد ۱ کمک اضافه می‌شود.")
            )
            return
        }

        // Choose which unfound special word to hint for
        val revealPrimary = !state.specialWordFound && state.specialWordText.isNotEmpty()
        val targetWord = if (revealPrimary) state.specialWordText else state.secondSpecialWordText
        if (targetWord.isEmpty()) return

        // Prefer sequential 5-clue hints from special_words_clean.json when available
        val activeClues = if (revealPrimary) state.specialWordClues else state.secondSpecialWordClues
        val alreadyRevealedClues = if (revealPrimary) state.revealedClues else state.revealedSecondClues
        if (activeClues.isNotEmpty() && alreadyRevealedClues.size < activeClues.size) {
            val clueIndex = alreadyRevealedClues.size
            val nextClue = activeClues[clueIndex]
            val updatedRevealed = alreadyRevealedClues + nextClue
            val usedNow = state.hintsUsedInStage + 1
            val remainingGlobal = consumeOneGlobalHint()
            val clueNumberFa = PersianDigits.format(clueIndex + 1)
            val clueTotalFa = PersianDigits.format(activeClues.size)
            val banner = FeedbackBanner.Info("سرنخ $clueNumberFa از $clueTotalFa: «$nextClue»")
            _uiState.update {
                it.copy(
                    revealedClues = if (revealPrimary) updatedRevealed else it.revealedClues,
                    revealedSecondClues = if (!revealPrimary) updatedRevealed else it.revealedSecondClues,
                    hintsUsedInStage = usedNow,
                    availableHints = remainingGlobal,
                    hintCostCoins = 0L
                )
            }
            setTimedFeedback(banner)
            return
        }

        // If primary clues are exhausted and a second special word still has unrevealed clues (stages 51+)
        if (revealPrimary && state.hasSecondSpecialWord && !state.secondSpecialWordFound &&
            state.revealedSecondClues.size < state.secondSpecialWordClues.size
        ) {
            val clueIndex = state.revealedSecondClues.size
            val nextClue = state.secondSpecialWordClues[clueIndex]
            val updatedRevealed = state.revealedSecondClues + nextClue
            val usedNow = state.hintsUsedInStage + 1
            val remainingGlobal = consumeOneGlobalHint()
            val clueNumberFa = PersianDigits.format(clueIndex + 1)
            val clueTotalFa = PersianDigits.format(state.secondSpecialWordClues.size)
            val banner = FeedbackBanner.Info("سرنخ دوم ($clueNumberFa از $clueTotalFa): «$nextClue»")
            _uiState.update {
                it.copy(
                    revealedSecondClues = updatedRevealed,
                    hintsUsedInStage = usedNow,
                    availableHints = remainingGlobal,
                    hintCostCoins = 0L
                )
            }
            setTimedFeedback(banner)
            return
        }

        // Fallback: letter-reveal hint for words without JSON clues
        val currentRevealed = if (revealPrimary) state.revealedSpecialIndices else state.revealedSecondSpecialIndices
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
                setTimedFeedback(FeedbackBanner.Info("دیگر راهنمایی برای این مرحله باقی نمانده است."))
                return
            }
            finalPrimary = false
            finalWord = state.secondSpecialWordText
            finalIndex = secUnrevealed.first()
        } else {
            setTimedFeedback(FeedbackBanner.Info("دیگر راهنمایی برای این مرحله باقی نمانده است."))
            return
        }

        val revealedChar = finalWord[finalIndex]
        val usedNow = state.hintsUsedInStage + 1
        val remainingGlobal = consumeOneGlobalHint()
        val banner = FeedbackBanner.Info("حرف «$revealedChar» در کلمه ویژه وجود دارد.")

        _uiState.update {
            it.copy(
                revealedSpecialIndices = if (finalPrimary) it.revealedSpecialIndices + finalIndex else it.revealedSpecialIndices,
                revealedSecondSpecialIndices = if (!finalPrimary) it.revealedSecondSpecialIndices + finalIndex else it.revealedSecondSpecialIndices,
                hintsUsedInStage = usedNow,
                availableHints = remainingGlobal,
                hintCostCoins = 0L
            )
        }
        setTimedFeedback(banner)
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
                pendingWordRepository.unmarkWordsUsedForStage(stageNumber)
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

    private fun goToStage(
        stageNumber: Long,
        feedback: FeedbackBanner? = null,
        showTransitionScreen: Boolean = false
    ) {
        if (stageNumber < 1L) return
        stopTimer()
        val fromStage = _uiState.value.currentStageNumber.coerceAtLeast(1L)
        if (showTransitionScreen) {
            beginStageTransition(fromStage = fromStage, targetStage = stageNumber)
        }
        viewModelScope.launch {
            val existing = withContext(Dispatchers.IO) {
                stageRepository.getStageByNumber(stageNumber)
            }
            if (existing != null) {
                if (showTransitionScreen) {
                    val existingLetters = LetterItem.fromString(existing.lettersRaw).map { it.char }
                    completeStageTransitionAnimation(existingLetters)
                }
                resumeExistingStage(existing, initialFeedback = feedback)
            } else {
                loadOrGenerateStage(
                    stageNumber = stageNumber,
                    initialFeedback = feedback,
                    showTransitionScreen = showTransitionScreen
                )
            }
        }
    }

    private var transitionStartTimeMs: Long = 0L

    private fun beginStageTransition(fromStage: Long, targetStage: Long) {
        transitionProgressJob?.cancel()
        transitionStartTimeMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                isLoadingStage = true,
                isStageTransitionActive = true,
                transitionFromStageNumber = fromStage,
                transitionTargetStageNumber = targetStage,
                transitionProgressPercent = 10,
                transitionPreviewLetters = emptyList(),
                loadingMessage = "در حال آماده‌سازی مرحله ${PersianDigits.format(targetStage)}..."
            )
        }
        if (appContext == null) return
        transitionProgressJob = viewModelScope.launch {
            val steps = listOf(20, 30, 40, 50, 60, 70, 80, 90)
            for (pct in steps) {
                delay(280L)
                _uiState.update { state ->
                    if (state.isStageTransitionActive && state.transitionProgressPercent < pct) {
                        state.copy(transitionProgressPercent = pct)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private suspend fun completeStageTransitionAnimation(letters: List<Char>) {
        // Strictly monotonic ramp up to 100% and hold at 100% until total transition >= 3000ms
        transitionProgressJob?.cancel()
        val currentPct = _uiState.value.transitionProgressPercent
        val ramp = buildList {
            for (step in listOf(30, 50, 70, 85, 95, 100)) {
                if (currentPct < step) add(step)
            }
            if (isEmpty() || last() != 100) add(100)
        }
        _uiState.update {
            it.copy(
                transitionPreviewLetters = letters.take(8)
            )
        }
        for (pct in ramp) {
            _uiState.update { state ->
                if (state.isStageTransitionActive) {
                    state.copy(transitionProgressPercent = maxOf(state.transitionProgressPercent, pct))
                } else {
                    state
                }
            }
            if (appContext != null && pct < 100) {
                delay(180L)
            }
        }
        if (appContext != null) {
            val elapsedMs = System.currentTimeMillis() - transitionStartTimeMs
            val remainingMs = (3000L - elapsedMs).coerceAtLeast(0L)
            if (remainingMs > 0L) {
                delay(remainingMs)
            }
        }
    }

    private fun cancelStageTransition() {
        transitionProgressJob?.cancel()
        _uiState.update {
            it.copy(
                isStageTransitionActive = false,
                transitionProgressPercent = 0,
                transitionPreviewLetters = emptyList()
            )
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
                pendingWordRepository.unmarkWordsUsedForStage(stageNumber)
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
                availableHints = GameUiState.MAX_GLOBAL_HINTS,
                submitErrorPulseToken = 0L,
                pendingWordToAdd = null,
                pendingWordToAddLength = 0,
                feedback = null
            )
        }
        viewModelScope.launch {
            spentCoins = 0L
            needsContinuePrompt = false
            redHintSwapStageNumber = 0L
            highestRewardedHintStageNumber = 1L
            eyeCareStore.saveSpentCoins(0L)
            eyeCareStore.saveNeedsContinuePrompt(false)
            eyeCareStore.saveRedHintSwapStageNumber(0L)
            eyeCareStore.saveAvailableHints(GameUiState.MAX_GLOBAL_HINTS)
            eyeCareStore.saveHighestRewardedHintStageNumber(1L)
            currentStageId = 0L
            withContext(Dispatchers.IO) {
                stageRepository.resetAllStages()
                lifecycleManager.resetAllWordsToAvailable()
                specialWordManager.resetUsedWords()
                pendingWordRepository.resetAllUsage()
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
            maxOf(
                stageRepository.countDistinctDiscoveredWords(),
                lifecycleManager.getDiscoveredWords().size
            )
        }
        val pendingCount = withContext(Dispatchers.IO) {
            pendingWordRepository.countAll()
        }
        val total = masterDictionary.size()
        val refTotal = validationDictionary.size()
        _uiState.update {
            it.copy(
                completedStagesCount = completed,
                discoveredWordsCount = discovered,
                totalDictionarySize = total,
                referenceDictionarySize = refTotal,
                pendingWordBankSize = pendingCount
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
        val hasMissingBonusOnFreshStage = !stage.isCompleted &&
            stage.bonusWord.isEmpty() &&
            stageWords.none { it.isDiscovered } &&
            masterDictionary.size() >= 3

        if (
            letterItems.size > StageGenerationEngine.MAX_WHEEL_SLOTS ||
            uniqueLetterCount > StageGenerationEngine.MAX_WHEEL_SLOTS ||
            hasLengthMismatch ||
            hasCountMismatch ||
            hasMissingBonusOnFreshStage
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
        val primaryClues = withContext(Dispatchers.IO) {
            specialWordManager.getClues(primarySpecialText)
        }
        val secondaryClues = if (secondarySpecialText.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                specialWordManager.getClues(secondarySpecialText)
            }
        } else {
            emptyList()
        }
        if (primarySpecialText.isNotEmpty()) {
            specialWordManager.markWordUsed(primarySpecialText)
        }
        if (secondarySpecialText.isNotEmpty()) {
            specialWordManager.markWordUsed(secondarySpecialText)
        }
        val totalCluesCount = primaryClues.size + secondaryClues.size
        val maxHints = if (totalCluesCount > 0) {
            totalCluesCount
        } else {
            StageGenerationEngine.maxHintsForStage(stage.stageNumber)
        }

        transitionProgressJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingStage = false,
                isStageTransitionActive = false,
                transitionProgressPercent = 0,
                transitionPreviewLetters = emptyList(),
                currentStageNumber = stage.stageNumber,
                stageBaseReward = rewardPolicy.calculateBaseReward(stage.stageNumber),
                skipWordCostCoins = calculateSkipWordCost(stage.stageNumber),
                hintCostCoins = calculateHintCost(stage.stageNumber),
                hintsUsedInStage = 0,
                maxHintsPerStage = maxHints,
                specialWordClues = primaryClues,
                secondSpecialWordClues = secondaryClues,
                revealedClues = emptyList(),
                revealedSecondClues = emptyList(),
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
                submitErrorPulseToken = 0L,
                pendingWordToAdd = null,
                pendingWordToAddLength = 0,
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
        onFailureFallbackToPrevious: Boolean = false,
        showTransitionScreen: Boolean = false
    ) {
        stopTimer()
        val maxHints = StageGenerationEngine.maxHintsForStage(stageNumber)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingStage = true,
                    loadingMessage = "در حال ساخت مرحله $stageNumber...",
                    isStageTransitionActive = showTransitionScreen || it.isStageTransitionActive,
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
                    canBackspace = false,
                    submitErrorPulseToken = 0L,
                    pendingWordToAdd = null,
                    pendingWordToAddLength = 0,
                    feedback = null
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
                    val primaryClues = withContext(Dispatchers.IO) {
                        specialWordManager.getClues(result.specialWord)
                    }
                    val secondaryClues = if (result.secondSpecialWord.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            specialWordManager.getClues(result.secondSpecialWord)
                        }
                    } else {
                        emptyList()
                    }
                    val totalCluesCount = primaryClues.size + secondaryClues.size
                    val resolvedMaxHints = if (totalCluesCount > 0) totalCluesCount else maxHints

                    // Award +1 hint (max 5) ONLY when reaching a brand-new stage
                    val updatedHints = if (result.stageNumber > highestRewardedHintStageNumber) {
                        highestRewardedHintStageNumber = result.stageNumber
                        eyeCareStore.saveHighestRewardedHintStageNumber(result.stageNumber)
                        val nextCount = (_uiState.value.availableHints + 1)
                            .coerceAtMost(GameUiState.MAX_GLOBAL_HINTS)
                        eyeCareStore.saveAvailableHints(nextCount)
                        nextCount
                    } else {
                        _uiState.value.availableHints
                    }

                    if (showTransitionScreen || _uiState.value.isStageTransitionActive) {
                        completeStageTransitionAnimation(result.letters.map { it.char })
                    } else {
                        transitionProgressJob?.cancel()
                    }

                    _uiState.update {
                        it.copy(
                            isLoadingStage = false,
                            isStageTransitionActive = false,
                            transitionProgressPercent = 0,
                            transitionPreviewLetters = emptyList(),
                            currentStageNumber = result.stageNumber,
                            stageBaseReward = rewardPolicy.calculateBaseReward(result.stageNumber),
                            skipWordCostCoins = calculateSkipWordCost(result.stageNumber),
                            hintCostCoins = calculateHintCost(result.stageNumber),
                            hintsUsedInStage = 0,
                            maxHintsPerStage = resolvedMaxHints,
                            availableHints = updatedHints,
                            specialWordClues = primaryClues,
                            secondSpecialWordClues = secondaryClues,
                            revealedClues = emptyList(),
                            revealedSecondClues = emptyList(),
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
                            submitErrorPulseToken = 0L,
                            pendingWordToAdd = null,
                            pendingWordToAddLength = 0,
                            totalScore = cumulativeScore,
                            foundWords = emptyList(),
                            availableLetters = letterEngine.getAvailableLetters().map { letter ->
                                UiLetter(
                                    id = letter.id,
                                    char = letter.char,
                                    displayString = letter.displayString,
                                    isSelected = false
                                )
                            }
                        )
                    }
                    setTimedFeedback(initialFeedback)
                    startTimerIfNeeded()
                }

                is StageGenerationResult.VocabularyExhausted -> {
                    cancelStageTransition()
                    if (onFailureFallbackToPrevious && stageNumber > 1L) {
                        goToPreviousStageInternal(
                            targetStageNumber = stageNumber - 1L,
                            feedback = FeedbackBanner.Info("امکان تعویض کلمه ویژه وجود نداشت؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید.")
                        )
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingStage = false,
                                isStageTransitionActive = false,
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
                    cancelStageTransition()
                    if (onFailureFallbackToPrevious && stageNumber > 1L) {
                        goToPreviousStageInternal(
                            targetStageNumber = stageNumber - 1L,
                            feedback = FeedbackBanner.Info("امکان تعویض کلمه ویژه وجود نداشت؛ برای جمع‌آوری طلا به مرحله قبل منتقل شدید.")
                        )
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoadingStage = false,
                                isStageTransitionActive = false,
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
                    submitErrorPulseToken = it.submitErrorPulseToken + 1L,
                    feedback = null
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
                    // Turn check button red and clear word; suppress duplicate toast per UX request
                    letterEngine.clearSelection()
                    syncLetterState()
                    _uiState.update {
                        it.copy(
                            submitErrorPulseToken = it.submitErrorPulseToken + 1L,
                            feedback = null
                        )
                    }
                }

                is WordDiscoveryInStageResult.PreviouslyDiscovered -> {
                    // Turn check button red and clear word; suppress duplicate toast per UX request
                    letterEngine.clearSelection()
                    syncLetterState()
                    _uiState.update {
                        it.copy(
                            submitErrorPulseToken = it.submitErrorPulseToken + 1L,
                            feedback = null
                        )
                    }
                }

                is WordDiscoveryInStageResult.NotInStage -> {
                    val cleanWord = PersianNormalizer.normalize(word)
                    val (inValidBank, alreadyGloballyDiscovered, existingPending, fallbackDiscovery) = withContext(Dispatchers.IO) {
                        val inBank = masterDictionary.contains(cleanWord) || validationDictionary.contains(cleanWord)
                        val discoveredBefore = if (inBank) {
                            lifecycleManager.getDiscoveredWords().contains(cleanWord)
                        } else {
                            false
                        }
                        val savedPending = if (!inBank) pendingWordRepository.getWord(cleanWord) else null
                        val recoveredResult = if (inBank && !discoveredBefore && currentStageId > 0L) {
                            lifecycleManager.registerVocabulary(listOf(cleanWord))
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
                        PendingWordCheckResult(inBank, discoveredBefore, savedPending, recoveredResult)
                    }

                    when {
                        fallbackDiscovery is WordDiscoveryInStageResult.WordDiscovered -> {
                            applyWordDiscoveredResult(fallbackDiscovery)
                        }
                        inValidBank && alreadyGloballyDiscovered -> {
                            letterEngine.clearSelection()
                            syncLetterState()
                            _uiState.update {
                                it.copy(
                                    submitErrorPulseToken = it.submitErrorPulseToken + 1L,
                                    feedback = null
                                )
                            }
                        }
                        existingPending != null -> {
                            letterEngine.clearSelection()
                            syncLetterState()
                            val infoMessage = if (!existingPending.isUsed) {
                                "کلمه «$cleanWord» قبلاً در مرحله ${PersianDigits.format(existingPending.foundAtStageNumber)} ذخیره شده و در مراحل بعدی فعال می‌شود."
                            } else {
                                "کلمه «$cleanWord» از قبل در بانک کلمات جدید موجود است."
                            }
                            setTimedFeedback(FeedbackBanner.Info(infoMessage))
                        }
                        else -> {
                            // Clear word + flash check button red, and offer saving the new word to the separate pending bank
                            letterEngine.clearSelection()
                            syncLetterState()
                            _uiState.update {
                                it.copy(
                                    submitErrorPulseToken = it.submitErrorPulseToken + 1L,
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
        // Suppress routine "word registered / points earned" toast per UX request to keep the backdrop clean.
        // Coin-increase animation and colored pill badge in Found Words give instant rewarding feedback.
        val feedbackBanner = customBanner

        if (result.isStageNowCompleted) {
            stopTimer()
        }

        _uiState.update {
            it.copy(
                totalScore = newScore,
                coinBurstToken = if (result.rewardAwarded > 0L) it.coinBurstToken + 1L else it.coinBurstToken,
                lastCoinsEarned = if (result.rewardAwarded > 0L) result.rewardAwarded else it.lastCoinsEarned,
                isStageCompleted = isStageNowCompleted,
                specialWordFound = it.specialWordFound || matchedPrimarySpecial || (result.isSpecialWord && !matchedSecondarySpecial),
                secondSpecialWordFound = it.secondSpecialWordFound || matchedSecondarySpecial,
                bonusWordFound = it.bonusWordFound || (result.role == WordRole.BONUS),
                foundWords = listOf(newFound) + it.foundWords,
                duelPlayer1Score = nextP1,
                duelPlayer2Score = nextP2,
                duelActivePlayer = nextPlayer
            )
        }
        setTimedFeedback(feedbackBanner)
        withContext(Dispatchers.IO) {
            lifecycleManager.recycleConsumedWordsIfNeeded(masterDictionary.getAllWords())
        }
        refreshStats()
    }

    private fun confirmAddPendingWord(targetBank: WordBankType = WordBankType.USER_PENDING) {
        val snapshot = _uiState.value
        val wordToAdd = snapshot.pendingWordToAdd ?: return
        val stageNum = snapshot.currentStageNumber.coerceAtLeast(1L)

        letterEngine.clearSelection()
        syncLetterState()
        _uiState.update {
            it.copy(
                pendingWordToAdd = null,
                pendingWordToAddLength = 0
            )
        }

        // Save strictly into the separate pending_discovered_words table with stage number:
        // - Zero points / coins awarded
        // - NOT added to current stage's foundWords
        // - Eligible randomly after cooldown stages as a REGULAR word only (never BONUS)
        viewModelScope.launch {
            val (savedNow, pendingCount) = withContext(Dispatchers.IO) {
                val inserted = pendingWordRepository.savePendingWord(
                    word = wordToAdd,
                    foundAtStageNumber = stageNum
                )
                val totalPending = pendingWordRepository.countAll()
                inserted to totalPending
            }

            _uiState.update {
                it.copy(pendingWordBankSize = pendingCount)
            }

            val message = if (savedNow) {
                "کلمه «$wordToAdd» بدون امتیاز در بانک کلمات جدید (مرحله ${PersianDigits.format(stageNum)}) ذخیره شد."
            } else {
                "کلمه «$wordToAdd» از قبل در بانک کلمات جدید ذخیره شده است."
            }
            setTimedFeedback(FeedbackBanner.Info(message))
            refreshStats()
        }
    }

    private fun clearTemporarySessionWords() {
        val toRemove = currentTemporaryWordsSet()
        if (toRemove.isEmpty()) return
        val bankType = _uiState.value.activeWordBankType
        _uiState.update { it.copy(isUpdatingWordBank = true) }
        viewModelScope.launch {
            val (sortedWords, refSize) = withContext(Dispatchers.IO) {
                synchronized(sessionTemporaryWords) {
                    sessionTemporaryWords.clear()
                }
                validationDictionary.removeWords(toRemove)
                lifecycleManager.deleteWords(toRemove)
                dictionaryFor(bankType).getAllWords().sorted() to validationDictionary.size()
            }
            _uiState.update {
                it.copy(
                    wordBankWords = sortedWords,
                    referenceDictionarySize = refSize,
                    temporaryWords = emptyList(),
                    isUpdatingWordBank = false
                )
            }
            refreshStats()
        }
    }

    private fun addWordToTemporarySession(cleanWord: String) {
        synchronized(sessionTemporaryWords) {
            sessionTemporaryWords.add(cleanWord)
        }
    }

    private fun removeWordsFromTemporarySession(words: Collection<String>) {
        if (words.isEmpty()) return
        val normalized = words.map { PersianNormalizer.normalize(it) }.toSet()
        synchronized(sessionTemporaryWords) {
            sessionTemporaryWords.removeAll(normalized)
        }
    }

    private fun currentTemporaryWordsSet(): Set<String> {
        synchronized(sessionTemporaryWords) {
            return LinkedHashSet(sessionTemporaryWords)
        }
    }

    private fun snapshotTemporaryWords(): List<String> {
        synchronized(sessionTemporaryWords) {
            return sessionTemporaryWords.toList()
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

    private fun syncLetterState(clearSwapSelection: Boolean = false) {
        val slots = letterEngine.getSelectedSlots()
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
            val nextSwapIndex = if (clearSwapSelection) {
                null
            } else {
                it.swappingSlotIndex?.takeIf { idx -> idx in slots.indices }
            }
            it.copy(
                availableLetters = available,
                selectedLetters = selected,
                selectedSlots = slots,
                swappingSlotIndex = nextSwapIndex,
                selectedWord = word,
                canSubmit = countVisibleLength(word) >= GameUiState.MIN_WORD_LENGTH,
                canClear = selected.isNotEmpty() || slots.isNotEmpty(),
                canBackspace = selected.isNotEmpty() || slots.isNotEmpty()
            )
        }
    }

    override fun onCleared() {
        stopTimer()
        stopEyeRestTimer()
        eyeRestDismissJob?.cancel()
        feedbackDismissJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val FEEDBACK_AUTO_DISMISS_MS = 2_000L
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(application) as T
        }
    }
}

private data class PendingWordCheckResult(
    val inValidBank: Boolean,
    val alreadyGloballyDiscovered: Boolean,
    val existingPending: com.example.wordchin.data.db.entity.PendingWordEntity?,
    val fallbackDiscovery: WordDiscoveryInStageResult?
)

private class InMemoryVocabularyDaoFallback : com.example.wordchin.data.db.dao.VocabularyDao {
    private val db = mutableMapOf<String, com.example.wordchin.data.db.entity.WordLifecycleEntity>()

    override suspend fun insertOrIgnoreWords(words: List<com.example.wordchin.data.db.entity.WordLifecycleEntity>) {
        words.forEach { if (!db.containsKey(it.normalizedWord)) db[it.normalizedWord] = it }
    }

    override suspend fun getWordLifecycle(word: String) = db[word]
    override suspend fun getDiscoveredWords() = db.values.filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED }.map { it.normalizedWord }
    override suspend fun getDiscoveredWordsOrdered() = db.values
        .filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED }
        .sortedWith(
            compareBy<com.example.wordchin.data.db.entity.WordLifecycleEntity>(
                { it.discoveredAtTimestamp ?: it.updatedAt },
                { it.updatedAt },
                { it.normalizedWord }
            )
        )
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
    override suspend fun recycleDiscoveredWordsToAvailable(words: List<String>, updatedAt: Long): Int {
        val wordSet = words.toSet()
        var c = 0
        db.values.filter { it.status == com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED && wordSet.contains(it.normalizedWord) }.forEach {
            db[it.normalizedWord] = it.copy(
                status = com.example.wordchin.domain.model.VocabularyStatus.AVAILABLE,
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
    override suspend fun countDistinctDiscoveredWords(): Int =
        words.values.asSequence().flatten().filter { it.isDiscovered }.map { it.normalizedWord }.distinct().count()
    override suspend fun deleteStage(stageId: Long) {
        words.remove(stageId)
        stages.remove(stageId)
    }
    override suspend fun resetAllStages() {
        words.clear()
        stages.clear()
    }
}
