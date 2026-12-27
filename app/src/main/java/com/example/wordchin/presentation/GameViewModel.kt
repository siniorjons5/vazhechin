package com.example.wordchin.presentation

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.wordchin.data.db.WordchinDatabase
import com.example.wordchin.data.dictionary.MasterPersianDictionary
import com.example.wordchin.data.lifecycle.VocabularyLifecycleManager
import com.example.wordchin.data.repository.InMemorySentenceRepository
import com.example.wordchin.data.repository.LevelRepository
import com.example.wordchin.data.repository.RoomLevelRepository
import com.example.wordchin.domain.engine.LetterEngine
import com.example.wordchin.domain.engine.LetterGenerator
import com.example.wordchin.domain.engine.LevelCompletionManager
import com.example.wordchin.domain.engine.LevelDifficultyPolicy
import com.example.wordchin.domain.engine.LevelGenerationEngine
import com.example.wordchin.domain.engine.ScoreEngine
import com.example.wordchin.domain.engine.StandardLevelDifficultyPolicy
import com.example.wordchin.domain.engine.WordDiscoveryEngine
import com.example.wordchin.domain.engine.WordDiscoveryInLevelResult
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.LevelGenerationResult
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
 * GameViewModel integrating Master Persian Dictionary, LevelGenerationEngine,
 * Room vocabulary lifecycle, and reactive UI state.
 */
class GameViewModel(
    application: Application? = null,
    val masterDictionary: PersianDictionaryRepository = MasterPersianDictionary(),
    customLifecycleManager: VocabularyLifecycleManager? = null,
    customLevelRepository: LevelRepository? = null,
    customLevelEngine: LevelGenerationEngine? = null,
    customCompletionManager: LevelCompletionManager? = null
) : ViewModel() {

    private val letterEngine = LetterEngine()
    private val scoreEngine = ScoreEngine()

    private val lifecycleManager: VocabularyLifecycleManager
    private val levelRepository: LevelRepository
    private val letterGenerator = LetterGenerator()
    private val wordDiscoveryEngine = WordDiscoveryEngine(masterDictionary)
    private val difficultyPolicy: LevelDifficultyPolicy = StandardLevelDifficultyPolicy()
    private val levelGenerationEngine: LevelGenerationEngine
    private val levelCompletionManager: LevelCompletionManager
    val sentenceRepository: SentenceRepository = InMemorySentenceRepository(masterDictionary)

    private val _uiState = MutableStateFlow(GameUiState(isLoadingLevel = true))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var currentLevelId: Long = 0L

    init {
        val database = application?.let { WordchinDatabase.getInstance(it) }

        lifecycleManager = customLifecycleManager ?: if (database != null) {
            VocabularyLifecycleManager(database.vocabularyDao())
        } else {
            // In-memory fallback if no DB provided
            VocabularyLifecycleManager(InMemoryVocabularyDaoFallback())
        }

        levelRepository = customLevelRepository ?: if (database != null) {
            RoomLevelRepository(database.levelDao())
        } else {
            InMemoryLevelRepositoryFallback()
        }

        levelGenerationEngine = customLevelEngine ?: LevelGenerationEngine(
            letterGenerator = letterGenerator,
            discoveryEngine = wordDiscoveryEngine,
            lifecycleManager = lifecycleManager,
            levelRepository = levelRepository,
            difficultyPolicy = difficultyPolicy
        )

        levelCompletionManager = customCompletionManager ?: LevelCompletionManager(
            levelRepository = levelRepository,
            lifecycleManager = lifecycleManager,
            scoreEngine = scoreEngine
        )

        // Seed master dictionary and start level loading asynchronously
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                lifecycleManager.registerVocabulary(masterDictionary.getAllWords())
            }
            loadOrGenerateLevel(1)
        }
    }

    fun onEvent(event: GameUiEvent) {
        when (event) {
            is GameUiEvent.LetterTapped -> {
                if (_uiState.value.isLevelCompleted) return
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
            is GameUiEvent.NewRoundTapped, is GameUiEvent.RetryLevelTapped -> {
                val currentLevel = _uiState.value.currentLevelNumber
                loadOrGenerateLevel(currentLevel)
            }
            is GameUiEvent.NextLevelTapped -> {
                val nextLevel = _uiState.value.currentLevelNumber + 1
                loadOrGenerateLevel(nextLevel)
            }
        }
    }

    private fun loadOrGenerateLevel(levelNumber: Int) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLevel = true,
                    loadingMessage = "در حال پردازش واژه‌نامه و ساخت مرحله $levelNumber...",
                    generationError = null,
                    isLevelCompleted = false,
                    selectedLetters = emptyList(),
                    selectedWord = "",
                    canSubmit = false,
                    canClear = false,
                    canBackspace = false
                )
            }

            // Asynchronous level generation off the Main Thread
            val result = withContext(Dispatchers.Default) {
                levelGenerationEngine.generateLevel(levelNumber)
            }

            when (result) {
                is LevelGenerationResult.Success -> {
                    currentLevelId = result.levelId
                    letterEngine.setPool(result.letters)

                    val cumulativeScore = withContext(Dispatchers.IO) {
                        levelRepository.getTotalScore()
                    }

                    _uiState.update {
                        it.copy(
                            isLoadingLevel = false,
                            currentLevelNumber = result.levelNumber,
                            activeWordsCount = result.activeQuotaCount,
                            discoveredActiveWordsCount = 0,
                            isLevelCompleted = false,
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
                is LevelGenerationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingLevel = false,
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
                levelCompletionManager.processWordDiscovery(currentLevelId, word)
            }

            when (result) {
                is WordDiscoveryInLevelResult.ActiveWordFound -> {
                    letterEngine.clearSelection()
                    syncLetterState()

                    val newFound = FoundWord(word = result.word, score = result.pointsAwarded)
                    val newDiscoveredCount = _uiState.value.discoveredActiveWordsCount + 1
                    val newScore = _uiState.value.totalScore + result.pointsAwarded

                    val feedbackMessage = if (result.isLevelCompleted) {
                        "آفرین! تمام واژه‌های مرحله ${_uiState.value.currentLevelNumber} با موفقیت کشف شدند! (+${result.pointsAwarded} امتیاز)"
                    } else {
                        "واژه «${result.word}» کشف شد! (+${result.pointsAwarded} امتیاز) — ${result.remainingActiveCount} واژه دیگر باقیست"
                    }

                    _uiState.update {
                        it.copy(
                            totalScore = newScore,
                            discoveredActiveWordsCount = newDiscoveredCount,
                            isLevelCompleted = result.isLevelCompleted,
                            foundWords = listOf(newFound) + it.foundWords,
                            feedback = FeedbackBanner.Success(feedbackMessage, result.pointsAwarded)
                        )
                    }
                }

                is WordDiscoveryInLevelResult.ReservedWordFound -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Info(
                                "واژه «${result.word}» معتبر است اما جزء اهداف این مرحله نیست و برای مراحل بعدی ذخیره می‌ماند!"
                            )
                        )
                    }
                }

                is WordDiscoveryInLevelResult.AlreadyDiscoveredInLevel -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("واژه «${result.word}» قبلاً در این مرحله ثبت شده است.")
                        )
                    }
                }

                is WordDiscoveryInLevelResult.NotAssignedToLevel -> {
                    _uiState.update {
                        it.copy(
                            feedback = FeedbackBanner.Error("واژه «${result.word}» در واژه‌نامه یافت نشد یا جزء کلمات مرحله نیست.")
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
 * Fallback in-memory lifecycle manager for testing without an Android context.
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
    override suspend fun updateWordStatus(word: String, status: com.example.wordchin.domain.model.VocabularyStatus, activeLevelId: Long?, updatedAt: Long) {
        db[word] = com.example.wordchin.data.db.entity.WordLifecycleEntity(word, status, activeLevelId, updatedAt = updatedAt)
    }
    override suspend fun updateWordsStatus(words: List<String>, status: com.example.wordchin.domain.model.VocabularyStatus, activeLevelId: Long?, updatedAt: Long) {
        words.forEach { updateWordStatus(it, status, activeLevelId, updatedAt) }
    }
    override suspend fun returnActiveWordsToAvailable(levelId: Long, updatedAt: Long): Int {
        var c = 0
        db.values.filter { it.activeLevelId == levelId && it.status == com.example.wordchin.domain.model.VocabularyStatus.ACTIVE }.forEach {
            db[it.normalizedWord] = it.copy(status = com.example.wordchin.domain.model.VocabularyStatus.AVAILABLE, activeLevelId = null, updatedAt = updatedAt)
            c++
        }
        return c
    }
    override suspend fun markWordsDiscovered(words: List<String>, timestamp: Long): Int {
        var c = 0
        words.forEach {
            db[it] = com.example.wordchin.data.db.entity.WordLifecycleEntity(it, com.example.wordchin.domain.model.VocabularyStatus.DISCOVERED, null, timestamp, timestamp)
            c++
        }
        return c
    }
}

/**
 * Fallback in-memory level repository for testing without an Android context.
 */
private class InMemoryLevelRepositoryFallback : LevelRepository {
    private val levels = mutableMapOf<Long, com.example.wordchin.data.db.entity.LevelEntity>()
    private val words = mutableMapOf<Long, MutableList<com.example.wordchin.data.db.entity.LevelWordEntity>>()
    private var nextId = 1L

    override suspend fun saveLevelWithWords(
        level: com.example.wordchin.data.db.entity.LevelEntity,
        activeWords: List<String>,
        reservedWords: List<String>
    ): Long {
        val id = nextId++
        levels[id] = level.copy(id = id)
        val list = mutableListOf<com.example.wordchin.data.db.entity.LevelWordEntity>()
        activeWords.forEach { list.add(com.example.wordchin.data.db.entity.LevelWordEntity(id, it, isActive = true)) }
        reservedWords.forEach { list.add(com.example.wordchin.data.db.entity.LevelWordEntity(id, it, isActive = false)) }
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
        val l = levels[levelId] ?: return
        levels[levelId] = l.copy(scoreEarned = score)
    }
    override suspend fun completeLevel(levelId: Long, finalScore: Int) {
        val l = levels[levelId] ?: return
        levels[levelId] = l.copy(isCompleted = true, scoreEarned = finalScore, completedAt = System.currentTimeMillis())
    }
    override suspend fun getTotalScore() = levels.values.filter { it.isCompleted }.sumOf { it.scoreEarned }
    override suspend fun getCompletedLevelsCount() = levels.values.count { it.isCompleted }
}
