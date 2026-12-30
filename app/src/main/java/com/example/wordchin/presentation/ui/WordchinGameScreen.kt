package com.example.wordchin.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AmberCardMid
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.HintGreenBadge
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.InkWarmMuted
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.DayRestBannerBg
import com.example.ui.theme.LapisMid
import com.example.ui.theme.NightCardBorder
import com.example.ui.theme.NightRestBannerBg
import com.example.ui.theme.NightTextPrimary
import com.example.ui.theme.NightWarmAmberFilter
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import com.example.ui.theme.WordchinTheme
import com.example.wordchin.data.dictionary.AssetPersianDictionaryLoader
import com.example.wordchin.domain.model.LetterItem
import com.example.wordchin.domain.model.WordBankType
import com.example.wordchin.presentation.AppScreen
import com.example.wordchin.presentation.FeedbackBanner
import com.example.wordchin.presentation.GameMode
import com.example.wordchin.presentation.GameUiEvent
import com.example.wordchin.presentation.GameUiState
import com.example.wordchin.presentation.GameViewModel
import com.example.wordchin.presentation.ui.components.CoinJarWidget
import com.example.wordchin.presentation.ui.components.OrnateCircleSpriteButton
import com.example.wordchin.presentation.ui.components.PersianLetterDrawable
import com.example.wordchin.presentation.ui.components.OrnateCoinPill
import com.example.wordchin.presentation.ui.components.OrnateSoundSettingsDialog
import com.example.wordchin.presentation.ui.components.OrnateStageCrest
import com.example.wordchin.presentation.ui.components.PersianBackground
import com.example.wordchin.presentation.ui.components.PersianDigits
import com.example.wordchin.presentation.ui.components.PersianLetterWheel
import com.example.wordchin.presentation.ui.components.RazLoadingScreen
import com.example.wordchin.presentation.ui.components.StageObjectiveBoard
import com.example.wordchin.presentation.audio.BindBackgroundMusic
import com.example.wordchin.presentation.ui.theme.NightBackdropRegistry
import com.example.wordchin.presentation.ui.theme.rememberEffectiveNightMode
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * Root navigation router for Wordchin (HOME <-> GAMEPLAY <-> SETTINGS).
 */
@Composable
fun WordchinApp(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isNightMode = rememberEffectiveNightMode(uiState.darkModePreference)
    BindBackgroundMusic(
        soundEnabled = uiState.soundEnabled,
        masterVolume = uiState.masterVolume,
        musicEnabled = uiState.musicEnabled,
        musicVolume = uiState.musicVolume,
        selectedTrackId = uiState.selectedMusicTrackId,
        customTrackPath = uiState.customMusicTrackPath,
        loopEnabled = uiState.musicLoopEnabled
    )

    WordchinTheme(darkTheme = isNightMode) {
        when (uiState.currentScreen) {
            AppScreen.HOME -> {
                HomeScreen(
                    uiState = uiState,
                    isNightMode = isNightMode,
                    warmFilterEnabled = uiState.warmFilterEnabled,
                    onStartMode = { mode -> viewModel.onEvent(GameUiEvent.StartMode(mode)) },
                    onOpenSettings = { viewModel.onEvent(GameUiEvent.OpenSettings) },
                    onOpenWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.PRIMARY)) },
                    onRefreshStats = { viewModel.onEvent(GameUiEvent.RefreshStats) },
                    modifier = modifier
                )
            }
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    darkModePreference = uiState.darkModePreference,
                    eyeRestReminderEnabled = uiState.eyeRestReminderEnabled,
                    warmFilterEnabled = uiState.warmFilterEnabled,
                    selectedWheelSkinId = uiState.selectedWheelSkinId,
                    totalWordCount = uiState.totalDictionarySize,
                    referenceWordCount = uiState.referenceDictionarySize,
                    pendingWordCount = uiState.pendingWordBankSize,
                    soundEnabled = uiState.soundEnabled,
                    masterVolume = uiState.masterVolume,
                    musicEnabled = uiState.musicEnabled,
                    musicVolume = uiState.musicVolume,
                    sfxEnabled = uiState.sfxEnabled,
                    sfxVolume = uiState.sfxVolume,
                    selectedMusicTrackId = uiState.selectedMusicTrackId,
                    customMusicTrackName = uiState.customMusicTrackName,
                    musicLoopEnabled = uiState.musicLoopEnabled,
                    foundWordsBoxOpacity = uiState.foundWordsBoxOpacity,
                    onDarkModeChange = { viewModel.onEvent(GameUiEvent.SetDarkModePreference(it)) },
                    onEyeRestReminderChange = { viewModel.onEvent(GameUiEvent.SetEyeRestReminderEnabled(it)) },
                    onWarmFilterChange = { viewModel.onEvent(GameUiEvent.SetWarmFilterEnabled(it)) },
                    onWheelSkinChange = { viewModel.onEvent(GameUiEvent.SelectWheelSkin(it)) },
                    onFoundWordsBoxOpacityChange = { viewModel.onEvent(GameUiEvent.SetFoundWordsBoxOpacity(it)) },
                    onOpenSoundSettings = { viewModel.onEvent(GameUiEvent.OpenSoundSettings) },
                    onSelectMusicTrack = { viewModel.onEvent(GameUiEvent.SelectMusicTrack(it)) },
                    onMusicLoopChange = { viewModel.onEvent(GameUiEvent.SetMusicLoopEnabled(it)) },
                    onImportCustomMusic = { viewModel.onEvent(GameUiEvent.ImportCustomMusicFromUri(it)) },
                    onClearCustomMusic = { viewModel.onEvent(GameUiEvent.ClearCustomMusicTrack) },
                    onOpenWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.PRIMARY)) },
                    onOpenReferenceWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.REFERENCE)) },
                    onOpenPendingWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.USER_PENDING)) },
                    onBack = { viewModel.onEvent(GameUiEvent.NavigateBack) },
                    modifier = modifier
                )
            }
            AppScreen.WORD_BANK -> {
                val bankType = uiState.activeWordBankType
                WordBankScreen(
                    words = uiState.wordBankWords,
                    deletedWordsCount = when (bankType) {
                        WordBankType.PRIMARY -> uiState.deletedWordsCount
                        WordBankType.REFERENCE -> uiState.referenceDeletedWordsCount
                        WordBankType.USER_PENDING -> 0
                    },
                    isLoading = uiState.isUpdatingWordBank,
                    bankTitle = stringResource(
                        when (bankType) {
                            WordBankType.PRIMARY -> R.string.word_bank_title
                            WordBankType.REFERENCE -> R.string.word_bank_reference_title
                            WordBankType.USER_PENDING -> R.string.word_bank_pending_title
                        }
                    ),
                    defaultExportFileName = when (bankType) {
                        WordBankType.PRIMARY -> AssetPersianDictionaryLoader.PRIMARY_ASSET_FILE
                        WordBankType.REFERENCE -> AssetPersianDictionaryLoader.REFERENCE_ASSET_FILE
                        WordBankType.USER_PENDING -> "pending_discovered_words.txt"
                    },
                    temporaryWords = emptyList(),
                    wordBadgeLabels = uiState.wordBankMetadataMap,
                    allowRestoreDeleted = bankType != WordBankType.USER_PENDING,
                    feedbackMessage = uiState.wordBankFeedbackMessage,
                    onDismissFeedback = { viewModel.onEvent(GameUiEvent.DismissWordBankMessage) },
                    onImportFromUri = { uri -> viewModel.onEvent(GameUiEvent.ImportWordsFromUri(uri)) },
                    onImportFromText = { text -> viewModel.onEvent(GameUiEvent.ImportWordsFromText(text)) },
                    onExportToUri = { uri, subset -> viewModel.onEvent(GameUiEvent.ExportWordsToUri(uri, subset)) },
                    onClearTemporaryWords = { viewModel.onEvent(GameUiEvent.ClearTemporaryWords) },
                    onDeleteWords = { words -> viewModel.onEvent(GameUiEvent.DeleteWords(words)) },
                    onRestoreAll = { viewModel.onEvent(GameUiEvent.RestoreDeletedWords) },
                    onBack = { viewModel.onEvent(GameUiEvent.NavigateBack) },
                    modifier = modifier
                )
            }
            AppScreen.CONTINUE_PROMPT -> {
                ContinuePromptScreen(
                    stageNumber = uiState.currentStageNumber,
                    currentCoins = uiState.totalScore,
                    onContinue = { viewModel.onEvent(GameUiEvent.ContinueGame) },
                    onRestart = { viewModel.onEvent(GameUiEvent.RestartGameFromZero) },
                    modifier = modifier
                )
            }
            AppScreen.GAMEPLAY -> {
                WordchinGameScreen(
                    viewModel = viewModel,
                    uiState = uiState,
                    isNightMode = isNightMode,
                    modifier = modifier
                )
            }
        }

        if (uiState.showSoundSettingsDialog) {
            OrnateSoundSettingsDialog(
                soundEnabled = uiState.soundEnabled,
                masterVolume = uiState.masterVolume,
                musicEnabled = uiState.musicEnabled,
                musicVolume = uiState.musicVolume,
                sfxEnabled = uiState.sfxEnabled,
                sfxVolume = uiState.sfxVolume,
                selectedTrackId = uiState.selectedMusicTrackId,
                customTrackName = uiState.customMusicTrackName,
                loopEnabled = uiState.musicLoopEnabled,
                onToggleMasterSound = { viewModel.onEvent(GameUiEvent.ToggleSound) },
                onMasterVolumeChange = { viewModel.onEvent(GameUiEvent.SetMasterVolume(it)) },
                onToggleMusic = { viewModel.onEvent(GameUiEvent.SetMusicEnabled(!uiState.musicEnabled)) },
                onMusicVolumeChange = { viewModel.onEvent(GameUiEvent.SetMusicVolume(it)) },
                onToggleSfx = { viewModel.onEvent(GameUiEvent.SetSfxEnabled(!uiState.sfxEnabled)) },
                onSfxVolumeChange = { viewModel.onEvent(GameUiEvent.SetSfxVolume(it)) },
                onSelectTrack = { viewModel.onEvent(GameUiEvent.SelectMusicTrack(it)) },
                onToggleLoop = { viewModel.onEvent(GameUiEvent.SetMusicLoopEnabled(it)) },
                onImportCustomTrack = { viewModel.onEvent(GameUiEvent.ImportCustomMusicFromUri(it)) },
                onClearCustomTrack = { viewModel.onEvent(GameUiEvent.ClearCustomMusicTrack) },
                onDismiss = { viewModel.onEvent(GameUiEvent.DismissSoundSettings) }
            )
        }
    }
}

/**
 * Redesigned ornate Persian Gameplay Screen matching user mockup.
 *
 * Key rules honored:
 * - NO selection order numbers displayed on or next to letters.
 * - Reusable letters on the wheel.
 * - Sprite-based top header, objective board, word bar, stopwatch, letter wheel, and hint button.
 */
@Composable
fun WordchinGameScreen(
    viewModel: GameViewModel,
    uiState: GameUiState = viewModel.uiState.collectAsStateWithLifecycle().value,
    isNightMode: Boolean = rememberEffectiveNightMode(uiState.darkModePreference),
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.onEvent(GameUiEvent.NavigateBack)
    }

    val lastBackdropHolder = remember { arrayOfNulls<Int>(1) }
    val activeBackdrop = remember(uiState.currentStageNumber, isNightMode) {
        val picked = NightBackdropRegistry.pickRandomBackdrop(
            isNightMode = isNightMode,
            excludeResId = lastBackdropHolder[0]
        )
        lastBackdropHolder[0] = picked.resId
        picked
    }

    var isLayoutEditMode by remember { mutableStateOf(false) }
    var foundBoxOffset by remember { mutableStateOf(Offset.Zero) }
    var inputBarOffset by remember { mutableStateOf(Offset.Zero) }
    var eraseBtnOffset by remember { mutableStateOf(Offset.Zero) }
    var checkBtnOffset by remember { mutableStateOf(Offset.Zero) }
    var wheelOffset by remember { mutableStateOf(Offset.Zero) }
    var hintOffset by remember { mutableStateOf(Offset.Zero) }
    var clockOffset by remember { mutableStateOf(Offset.Zero) }
    val resetLayoutOffsets = {
        foundBoxOffset = Offset.Zero
        inputBarOffset = Offset.Zero
        eraseBtnOffset = Offset.Zero
        checkBtnOffset = Offset.Zero
        wheelOffset = Offset.Zero
        hintOffset = Offset.Zero
        clockOffset = Offset.Zero
    }
    val density = LocalDensity.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
            PersianBackground(
                isNightMode = isNightMode,
                nightBackgroundRes = if (activeBackdrop.isNight) activeBackdrop.resId else null,
                dayBackgroundRes = if (!activeBackdrop.isNight) activeBackdrop.resId else null,
                isCleanParchment = activeBackdrop.isCleanParchment,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                AnimatedVisibility(
                    visible = uiState.isStageTransitionActive || uiState.isLoadingStage,
                    enter = fadeIn(animationSpec = tween(durationMillis = 180)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 320)),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(90f)
                ) {
                    RazLoadingScreen(
                        stageNumber = if (uiState.isStageTransitionActive) uiState.transitionTargetStageNumber else uiState.currentStageNumber.takeIf { it > 0L },
                        progressPercent = if (uiState.isStageTransitionActive && uiState.transitionProgressPercent > 0) uiState.transitionProgressPercent else null,
                        statusMessage = uiState.loadingMessage.ifBlank { "در حال آماده‌سازی حروف و کلمات..." },
                        previewLetters = if (uiState.transitionPreviewLetters.isNotEmpty()) {
                            uiState.transitionPreviewLetters
                        } else {
                            uiState.availableLetters.map { it.char }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!uiState.isStageTransitionActive && !uiState.isLoadingStage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    run {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val minViewportHeight = maxHeight
                            val centeredTopGap = ((minViewportHeight - 520.dp) * 0.34f).coerceIn(10.dp, 68.dp)
                            val centeredBottomGap = ((minViewportHeight - 520.dp) * 0.30f).coerceIn(8.dp, 58.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 560.dp)
                                    .verticalScroll(rememberScrollState(), enabled = !isLayoutEditMode)
                                    .heightIn(min = minViewportHeight)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // TOP GROUP: Ornate 3-button Header + Unified Objective & Found Words Card
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Top Ornate Header Bar (Menu/Settings/Sound | Stage Plaque | Coin Pill)
                                    OrnateGameplayHeader(
                                        stageNumber = uiState.currentStageNumber,
                                        gameMode = uiState.gameMode,
                                        coins = uiState.totalScore,
                                        coinBurstToken = uiState.coinBurstToken,
                                        lastCoinsEarned = uiState.lastCoinsEarned,
                                        foundWordsBoxOpacity = uiState.foundWordsBoxOpacity,
                                        soundEnabled = uiState.soundEnabled && uiState.masterVolume > 0.001f,
                                        isLayoutEditMode = isLayoutEditMode,
                                        onToggleLayoutEditMode = { isLayoutEditMode = !isLayoutEditMode },
                                        onGoHome = { viewModel.onEvent(GameUiEvent.GoHome) },
                                        onOpenSettings = { viewModel.onEvent(GameUiEvent.OpenSettings) },
                                        onOpenSoundSettings = { viewModel.onEvent(GameUiEvent.OpenSoundSettings) },
                                        onFoundWordsOpacityChange = {
                                            viewModel.onEvent(GameUiEvent.SetFoundWordsBoxOpacity(it))
                                        }
                                    )

                                    // Optional compact Duel Scoreboard when in 2-player local Duel mode
                                    if (uiState.gameMode == GameMode.DUEL) {
                                        DuelScoreBar(
                                            activePlayer = uiState.duelActivePlayer,
                                            player1Score = uiState.duelPlayer1Score,
                                            player2Score = uiState.duelPlayer2Score
                                        )
                                    }

                                    // 2. Unified Objective Board + Found Words + In-Card Hint Clues
                                    val isFirstStage = uiState.currentStageNumber == 1L
                                    DraggableLayoutItem(
                                        label = "found",
                                        offsetPx = foundBoxOffset,
                                        onOffsetChange = { foundBoxOffset = it },
                                        editMode = isLayoutEditMode,
                                        badgeAlignment = Alignment.BottomCenter,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .zIndex(if (isLayoutEditMode) 30f else 1f)
                                    ) {
                                        StageObjectiveBoard(
                                            specialWordText = uiState.specialWordText,
                                            specialWordFound = uiState.specialWordFound,
                                            revealedSpecialIndices = uiState.revealedSpecialIndices,
                                            secondSpecialWordText = uiState.secondSpecialWordText,
                                            secondSpecialWordFound = uiState.secondSpecialWordFound,
                                            revealedSecondSpecialIndices = uiState.revealedSecondSpecialIndices,
                                            bonusWordText = uiState.bonusWordText,
                                            bonusWordFound = uiState.bonusWordFound,
                                            hasBonusWord = uiState.bonusWordLength > 0,
                                            foundWords = uiState.foundWords,
                                            isStageCompleted = uiState.isStageCompleted,
                                            isFirstStage = isFirstStage,
                                            isNightMode = isNightMode,
                                            canGoPreviousStage = uiState.canGoPreviousStage,
                                            foundWordsBoxOpacity = uiState.foundWordsBoxOpacity,
                                            revealedClues = uiState.revealedClues,
                                            revealedSecondClues = uiState.revealedSecondClues,
                                            onPreviousStage = { viewModel.onEvent(GameUiEvent.PreviousStageTapped) },
                                            onNextStage = { viewModel.onEvent(GameUiEvent.NextStageTapped) }
                                        )
                                    }
                                }

                                // Balanced gap positions wheel & input bar closer to screen center (scroll-safe!)
                                Spacer(modifier = Modifier.height(centeredTopGap))

                                // CENTER-LOWER GROUP: Proportional Input Bar + 8-Slot Wheel Deck + Alerts BELOW Wheel
                                val isFirstStage = uiState.currentStageNumber == 1L
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DraggableLayoutItem(
                                        label = "input",
                                        offsetPx = inputBarOffset,
                                        onOffsetChange = { inputBarOffset = it },
                                        editMode = isLayoutEditMode,
                                        captureOnInitialPass = false,
                                        badgeAlignment = Alignment.BottomCenter,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .zIndex(if (isLayoutEditMode) 31f else 2f)
                                    ) {
                                        OrnateWordInputBar(
                                            selectedWord = uiState.selectedWord,
                                            selectedSlots = uiState.selectedSlots,
                                            swappingSlotIndex = uiState.swappingSlotIndex,
                                            showPlaceholderHint = isFirstStage,
                                            canSubmit = uiState.canSubmit && !uiState.isTimeUp,
                                            canClearOrBackspace = uiState.canBackspace && !uiState.isTimeUp,
                                            errorPulseToken = uiState.submitErrorPulseToken,
                                            isLayoutEditMode = isLayoutEditMode,
                                            eraseOffsetPx = eraseBtnOffset,
                                            onEraseOffsetChange = { eraseBtnOffset = it },
                                            checkOffsetPx = checkBtnOffset,
                                            onCheckOffsetChange = { checkBtnOffset = it },
                                            onSubmit = { viewModel.onEvent(GameUiEvent.SubmitTapped) },
                                            onBackspace = { viewModel.onEvent(GameUiEvent.BackspaceTapped) },
                                            onClearAll = { viewModel.onEvent(GameUiEvent.ClearTapped) },
                                            onSlotTap = { idx -> viewModel.onEvent(GameUiEvent.SelectedSlotTapped(idx)) },
                                            onSlotLongPress = { idx -> viewModel.onEvent(GameUiEvent.SelectedSlotLongPressed(idx)) }
                                        )
                                    }

                                    // 4. Play Deck: Hint (1-5) | Full-Area 8-Slot Spinner Wheel | System Clock
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(240.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DraggableLayoutItem(
                                            label = "wheel",
                                            offsetPx = wheelOffset,
                                            onOffsetChange = { wheelOffset = it },
                                            editMode = isLayoutEditMode,
                                            badgeAlignment = Alignment.BottomCenter,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .zIndex(if (isLayoutEditMode) 28f else 5f)
                                        ) {
                                            PersianLetterWheel(
                                                letters = uiState.availableLetters,
                                                enabled = !uiState.isTimeUp && !isLayoutEditMode,
                                                isNightMode = isNightMode,
                                                wheelSkinId = uiState.selectedWheelSkinId,
                                                onLetterClick = { letterId ->
                                                    viewModel.onEvent(GameUiEvent.LetterTapped(letterId))
                                                },
                                                onCenterDoubleTap = {
                                                    viewModel.onEvent(GameUiEvent.SubmitTapped)
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        // Right side in RTL (start) -> Hint Button (1..5 Persian-digit medallions + bulbs)
                                        DraggableLayoutItem(
                                            label = "hint",
                                            offsetPx = hintOffset,
                                            onOffsetChange = { hintOffset = it },
                                            editMode = isLayoutEditMode,
                                            badgeAlignment = Alignment.BottomCenter,
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .zIndex(if (isLayoutEditMode) 35f else 12f)
                                        ) {
                                            OrnateHintSpriteButton(
                                                hintsRemaining = uiState.hintsRemaining,
                                                enabled = !uiState.allSpecialWordsFound &&
                                                    !uiState.isTimeUp &&
                                                    !isLayoutEditMode,
                                                onClick = { viewModel.onEvent(GameUiEvent.HintTapped) }
                                            )
                                        }

                                        // Left side in RTL (end) -> Live System Clock (gentle wiggle on 20-min reminder)
                                        DraggableLayoutItem(
                                            label = "clock",
                                            offsetPx = clockOffset,
                                            onOffsetChange = { clockOffset = it },
                                            editMode = isLayoutEditMode,
                                            badgeAlignment = Alignment.BottomCenter,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .zIndex(if (isLayoutEditMode) 36f else 12f)
                                        ) {
                                            OrnateStopwatchBadge(
                                                countdownSeconds = if (uiState.gameMode == GameMode.TIMED) uiState.remainingSeconds else null,
                                                isLowTime = uiState.gameMode == GameMode.TIMED && uiState.remainingSeconds <= 15,
                                                wiggleTrigger = uiState.eyeRestTriggerCount
                                            )
                                        }
                                    }

                                    // Alerts positioned safely above the bottom navigation bar & clear of the clay jar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 42.dp)
                                            .heightIn(min = 44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = uiState.feedback != null && !isLayoutEditMode,
                                            enter = fadeIn(animationSpec = tween(180)),
                                            exit = fadeOut(animationSpec = tween(220))
                                        ) {
                                            uiState.feedback?.let { feedback ->
                                                OrnateFeedbackToast(
                                                    feedback = feedback,
                                                    onDismiss = { viewModel.onEvent(GameUiEvent.DismissFeedbackTapped) }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Lower breathing room so the background & clay jar show clearly above nav bar
                                Spacer(modifier = Modifier.height(centeredBottomGap.coerceAtLeast(18.dp)))

                                // 5. Soft Non-Intrusive 20-20-20 Eye-Rest Reminder below the wheel
                                AnimatedVisibility(
                                    visible = uiState.showEyeRestReminder && !isLayoutEditMode,
                                    enter = fadeIn(animationSpec = tween(450)),
                                    exit = fadeOut(animationSpec = tween(450))
                                ) {
                                    EyeRestReminderBanner(
                                        isNightMode = isNightMode,
                                        onDismiss = { viewModel.onEvent(GameUiEvent.DismissEyeRestReminder) }
                                    )
                                }
                            }

                            // Physical Bottom-Left Persian Clay Coin Jar (16-frame tumbling coin animation)
                            if (!isLayoutEditMode) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 8.dp, bottom = 6.dp)
                                            .zIndex(18f),
                                        contentAlignment = Alignment.BottomStart
                                    ) {
                                        CoinJarWidget(
                                            coinBurstToken = uiState.coinBurstToken,
                                            lastCoinsEarned = uiState.lastCoinsEarned
                                        )
                                    }
                                }
                            }

                            // Compact bottom control strip shown only during Drag-to-Position calibration mode
                            if (isLayoutEditMode) {
                                LayoutCalibrationBar(
                                    foundDp = foundBoxOffset.toRoundedDpPair(density),
                                    inputDp = inputBarOffset.toRoundedDpPair(density),
                                    eraseDp = eraseBtnOffset.toRoundedDpPair(density),
                                    checkDp = checkBtnOffset.toRoundedDpPair(density),
                                    wheelDp = wheelOffset.toRoundedDpPair(density),
                                    hintDp = hintOffset.toRoundedDpPair(density),
                                    clockDp = clockOffset.toRoundedDpPair(density),
                                    onReset = resetLayoutOffsets,
                                    onDone = { isLayoutEditMode = false },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .zIndex(50f)
                                )
                            }
                        }
                    }

                    // Gentle warm amber blue-light filter overlay when Night Mode + Warm Filter are active
                    if (isNightMode && uiState.warmFilterEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NightWarmAmberFilter.copy(alpha = 0.055f))
                        )
                    }
                }
                }
            }
        }
    }

    if (uiState.isTimeUp && uiState.gameMode == GameMode.TIMED) {
        TimeUpDialog(
            onRetry = { viewModel.onEvent(GameUiEvent.RetryTimedTapped) },
            onHome = { viewModel.onEvent(GameUiEvent.GoHome) }
        )
    }

    uiState.pendingWordToAdd?.let { candidateWord ->
        val wordLen = uiState.pendingWordToAddLength.coerceAtLeast(GameUiState.MIN_WORD_LENGTH)
        AddWordConfirmDialog(
            word = candidateWord,
            wordLength = wordLen,
            stageNumber = uiState.currentStageNumber,
            onConfirm = {
                viewModel.onEvent(GameUiEvent.ConfirmAddWordToBank(WordBankType.USER_PENDING))
            },
            onDismiss = { viewModel.onEvent(GameUiEvent.DismissAddWordToBank) }
        )
    }
}

@Composable
private fun OrnateGameplayHeader(
    stageNumber: Long,
    gameMode: GameMode,
    coins: Long,
    coinBurstToken: Long,
    lastCoinsEarned: Long,
    foundWordsBoxOpacity: Float,
    soundEnabled: Boolean,
    isLayoutEditMode: Boolean,
    onToggleLayoutEditMode: () -> Unit,
    onGoHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onFoundWordsOpacityChange: (Float) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val modeSubBadge = when (gameMode) {
        GameMode.INFINITE -> "∞"
        GameMode.TIMED -> "زمان"
        GameMode.DUEL -> "دوئل"
    }

    // Explicit LTR layout keeps [Menu] on left, Stage Crest centered, 6+ digit Coin Pill on right
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Single circular teal-and-gold Menu button (contains Settings, Sound, Home, Opacity)
            Box(
                modifier = Modifier.widthIn(min = 56.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                OrnateCircleSpriteButton(
                    drawableRes = R.drawable.ui_btn_menu_teal,
                    contentDescription = "منو",
                    onClick = { menuExpanded = true },
                    visualSize = 38.dp,
                    tag = "hamburger_menu_button"
                )

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .width(248.dp)
                        .background(ParchmentInner)
                        .border(1.5.dp, GoldRich, RoundedCornerShape(12.dp))
                ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "تنظیمات",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkDarkBrown
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = LapisMid
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("menu_item_settings")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (soundEnabled) "صدا و موسیقی" else "صدا (بی‌صدا)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkDarkBrown
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (soundEnabled) TurquoiseMid else CrimsonMid
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSoundSettings()
                        },
                        modifier = Modifier.testTag("menu_item_sound")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "خانه",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkDarkBrown
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = WalnutDark
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onGoHome()
                        },
                        modifier = Modifier.testTag("menu_item_home")
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isLayoutEditMode) "بستن جابه‌جایی آیکون‌ها" else "تنظیم دستی جایگاه آیکون‌ها",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = if (isLayoutEditMode) CrimsonDeep else InkDarkBrown
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = null,
                                tint = if (isLayoutEditMode) CrimsonDeep else GoldShadow
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleLayoutEditMode()
                        },
                        modifier = Modifier.testTag("menu_item_layout_edit")
                    )

                    HorizontalDivider(
                        color = GoldRich.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    // Live opacity slider directly inside the menu!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Opacity,
                                    contentDescription = null,
                                    tint = LapisMid,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "شفافیت کادر کلمات",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = InkDarkBrown
                                )
                            }
                            Text(
                                text = "${PersianDigits.format((foundWordsBoxOpacity * 100).toInt())}٪",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = LapisMid
                            )
                        }
                        Slider(
                            value = foundWordsBoxOpacity,
                            onValueChange = onFoundWordsOpacityChange,
                            valueRange = 0.15f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = LapisMid,
                                activeTrackColor = GoldRich,
                                inactiveTrackColor = WalnutLight.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.testTag("menu_opacity_slider")
                        )
                    }
                }
            }
            }

            // Center: Ornate Blue & Gold Stage Crest with bottom mode sub-badge (∞)
            OrnateStageCrest(
                stageLabel = stringResource(
                    R.string.stage_label_format,
                    PersianDigits.format(stageNumber)
                ),
                subBadgeText = modeSubBadge
            )

            // Right: Live Coin Pill widened for at least 6 digits with flying-coin sparkle burst
            OrnateCoinPill(
                coins = coins,
                coinBurstToken = coinBurstToken,
                lastCoinsEarned = lastCoinsEarned,
                modifier = Modifier.testTag("score_display")
            )
        }
    }
}

@Composable
private fun DuelScoreBar(
    activePlayer: Int,
    player1Score: Long,
    player2Score: Long
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ParchmentInner.copy(alpha = 0.92f), RoundedCornerShape(14.dp))
            .border(1.5.dp, GoldRich.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DuelPlayerPill(
            name = stringResource(R.string.duel_player_1),
            score = player1Score,
            isActive = activePlayer == 1,
            modifier = Modifier.weight(1f)
        )
        DuelPlayerPill(
            name = stringResource(R.string.duel_player_2),
            score = player2Score,
            isActive = activePlayer == 2,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DuelPlayerPill(
    name: String,
    score: Long,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = if (isActive) CrimsonMid else WalnutLight.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) GoldHighlight else GoldRich.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (isActive) GoldHighlight else InkDarkBrown
        )
        Text(
            text = PersianDigits.format(score),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isActive) Color.White else LapisMid
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OrnateWordInputBar(
    selectedWord: String,
    showPlaceholderHint: Boolean,
    canSubmit: Boolean,
    canClearOrBackspace: Boolean,
    selectedSlots: List<LetterItem?> = emptyList(),
    swappingSlotIndex: Int? = null,
    errorPulseToken: Long = 0L,
    isLayoutEditMode: Boolean = false,
    eraseOffsetPx: Offset = Offset.Zero,
    onEraseOffsetChange: (Offset) -> Unit = {},
    checkOffsetPx: Offset = Offset.Zero,
    onCheckOffsetChange: (Offset) -> Unit = {},
    onSubmit: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onSlotTap: (Int) -> Unit = {},
    onSlotLongPress: (Int) -> Unit = {}
) {
    var lastHandledToken by remember { mutableLongStateOf(errorPulseToken) }
    val shakeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(errorPulseToken) {
        if (errorPulseToken > lastHandledToken) {
            lastHandledToken = errorPulseToken
            listOf(-10f, 10f, -7f, 7f, -4f, 0f).forEach { target ->
                shakeOffsetX.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
        } else {
            lastHandledToken = errorPulseToken
        }
    }

    val effectiveSlots: List<LetterItem?> = remember(selectedSlots, selectedWord) {
        if (selectedSlots.isNotEmpty()) {
            selectedSlots
        } else {
            selectedWord.mapIndexed { idx, c -> LetterItem(id = "fallback_$idx", char = c) }
        }
    }

    // Seamless full ornate parchment bar (buttons removed; center double-tap submits, tiles tap-to-swap / long-press to leave 1 empty slot)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .height(60.dp)
                .graphicsLayer { translationX = shakeOffsetX.value },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_input_bar_full),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (effectiveSlots.isEmpty()) {
                        if (showPlaceholderHint) {
                            Text(
                                text = stringResource(R.string.tap_letters_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = InkWarmMuted.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("selected_word_display")
                            )
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .size(1.dp)
                                    .testTag("selected_word_display")
                            )
                        }
                    } else {
                        val slotCount = effectiveSlots.size
                        val tileSize = when {
                            slotCount >= 8 -> 27.dp
                            slotCount >= 7 -> 30.dp
                            slotCount >= 6 -> 33.dp
                            slotCount >= 5 -> 36.dp
                            else -> 40.dp
                        }
                        val tileSpacing = if (slotCount >= 7) 3.dp else 5.dp

                        Row(
                            modifier = Modifier
                                .testTag("selected_word_display")
                                .semantics { contentDescription = selectedWord },
                            horizontalArrangement = Arrangement.spacedBy(tileSpacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            effectiveSlots.forEachIndexed { idx, slotItem ->
                                val isSwapSelected = swappingSlotIndex == idx
                                if (slotItem == null) {
                                    // Single empty slot placeholder (filled first by next wheel tap)
                                    Box(
                                        modifier = Modifier
                                            .size(tileSize)
                                            .testTag("empty_slot_$idx")
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(ParchmentInner.copy(alpha = 0.55f))
                                            .border(
                                                width = if (isSwapSelected) 2.5.dp else 1.8.dp,
                                                color = if (isSwapSelected) TurquoiseMid else GoldRich.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(7.dp)
                                            )
                                            .clickable { onSlotTap(idx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "؟",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            ),
                                            color = GoldShadow.copy(alpha = 0.72f)
                                        )
                                    }
                                } else {
                                    val tileRes = PersianLetterDrawable.squareDrawableFor(slotItem.char)
                                    Box(
                                        modifier = Modifier
                                            .size(tileSize)
                                            .testTag("selected_slot_$idx")
                                            .graphicsLayer {
                                                if (isSwapSelected) {
                                                    scaleX = 1.12f
                                                    scaleY = 1.12f
                                                    translationY = (-3).dp.toPx()
                                                }
                                            }
                                            .shadow(if (isSwapSelected) 6.dp else 3.dp, RoundedCornerShape(7.dp))
                                            .clip(RoundedCornerShape(7.dp))
                                            .then(
                                                if (isSwapSelected) {
                                                    Modifier.border(2.2.dp, TurquoiseLight, RoundedCornerShape(7.dp))
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .combinedClickable(
                                                onClick = { onSlotTap(idx) },
                                                onLongClick = { onSlotLongPress(idx) }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (tileRes != null) {
                                            Image(
                                                painter = painterResource(id = tileRes),
                                                contentDescription = slotItem.char.toString(),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(GoldBright, RoundedCornerShape(7.dp))
                                                    .border(1.5.dp, GoldRich, RoundedCornerShape(7.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = slotItem.char.toString(),
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Black
                                                    ),
                                                    color = InkDarkBrown
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrnateStopwatchBadge(
    countdownSeconds: Int?,
    isLowTime: Boolean,
    wiggleTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val initialCal = remember { Calendar.getInstance() }
    var hour24 by remember { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var second by remember { mutableIntStateOf(initialCal.get(Calendar.SECOND)) }

    val wiggleAngle = remember { Animatable(0f) }

    LaunchedEffect(wiggleTrigger) {
        if (wiggleTrigger > 0) {
            val sequence = listOf(10f, -10f, 7f, -7f, 4f, -4f, 0f)
            for (target in sequence) {
                wiggleAngle.animateTo(target, animationSpec = tween(durationMillis = 85))
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            hour24 = cal.get(Calendar.HOUR_OF_DAY)
            minute = cal.get(Calendar.MINUTE)
            second = cal.get(Calendar.SECOND)
            val delayMs = (1000L - cal.get(Calendar.MILLISECOND)).coerceIn(50L, 1000L)
            delay(delayMs)
        }
    }

    val systemClockText = remember(hour24, minute) {
        PersianDigits.formatClock(hour24, minute)
    }
    val secondsText = remember(second) {
        PersianDigits.format(second).padStart(2, '۰')
    }

    Column(
        modifier = modifier.graphicsLayer { rotationZ = wiggleAngle.value },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 88.dp)
                .semantics {
                    contentDescription = "$systemClockText:$secondsText"
                }
                .testTag("system_clock_badge"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_stopwatch_ornate),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            // Live analog watch hands aligned to the cream dial inside ui_stopwatch_ornate
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.502f, size.height * 0.596f)
                val dialRadius = size.height * 0.275f

                fun handEnd(angleDeg: Float, length: Float): Offset {
                    val rad = (angleDeg - 90f) * (PI / 180.0)
                    return Offset(
                        x = center.x + (length * cos(rad)).toFloat(),
                        y = center.y + (length * sin(rad)).toFloat()
                    )
                }

                val hourAngle = ((hour24 % 12) + minute / 60f) * 30f
                val minuteAngle = (minute + second / 60f) * 6f
                val secondAngle = second * 6f

                // Hour hand
                drawLine(
                    color = InkDarkBrown.copy(alpha = 0.85f),
                    start = center,
                    end = handEnd(hourAngle, dialRadius * 0.48f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Minute hand
                drawLine(
                    color = InkDarkBrown.copy(alpha = 0.90f),
                    start = center,
                    end = handEnd(minuteAngle, dialRadius * 0.72f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Ticking crimson second hand with short counterweight tail
                drawLine(
                    color = CrimsonDeep,
                    start = handEnd(secondAngle + 180f, dialRadius * 0.20f),
                    end = handEnd(secondAngle, dialRadius * 0.84f),
                    strokeWidth = 1.15.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Center brass pivot pin
                drawCircle(
                    color = GoldRich,
                    radius = 2.7.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = InkDarkBrown,
                    radius = 1.0.dp.toPx(),
                    center = center
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = 19.dp)
                    .background(
                        color = ParchmentInner.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    text = systemClockText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        lineHeight = 11.sp
                    ),
                    color = InkDarkBrown,
                    maxLines = 1
                )
                Text(
                    text = secondsText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        lineHeight = 9.sp
                    ),
                    color = CrimsonDeep,
                    maxLines = 1
                )
            }
        }
        if (countdownSeconds != null) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (isLowTime) CrimsonDeep else LapisMid,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isLowTime) GoldHighlight else GoldRich,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = PersianDigits.formatTimer(countdownSeconds),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    ),
                    color = if (isLowTime) Color.White else GoldHighlight,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun OrnateHintSpriteButton(
    hintsRemaining: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (medallionRes, restBulbRes, altBulbRes) = when (hintsRemaining.coerceIn(0, GameUiState.MAX_GLOBAL_HINTS)) {
        5 -> Triple(R.drawable.ui_hint_count_5, R.drawable.ui_hint_bulb_5, R.drawable.ui_hint_bulb_5_alt)
        4 -> Triple(R.drawable.ui_hint_count_4, R.drawable.ui_hint_bulb_4, R.drawable.ui_hint_bulb_4_alt)
        3 -> Triple(R.drawable.ui_hint_count_3, R.drawable.ui_hint_bulb_3, R.drawable.ui_hint_bulb_3_alt)
        2 -> Triple(R.drawable.ui_hint_count_2, R.drawable.ui_hint_bulb_2, R.drawable.ui_hint_bulb_2_alt)
        1 -> Triple(R.drawable.ui_hint_count_1, R.drawable.ui_hint_bulb_1, R.drawable.ui_hint_bulb_1_alt)
        else -> Triple(0, 0, 0)
    }

    var tapBurstToken by remember { mutableLongStateOf(0L) }
    var showAltBulb by remember { mutableStateOf(false) }

    // Idle bulb animations per tier
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "hint_bulb_anim")
    
    val bulbScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = when (hintsRemaining) {
            5 -> 1.06f
            2 -> 1.10f
            else -> 1.03f
        },
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = when (hintsRemaining) {
                    1 -> 1200
                    2 -> 2400
                    else -> 4200
                },
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "bulb_scale"
    )

    val bulbRotation by infiniteTransition.animateFloat(
        initialValue = when (hintsRemaining) {
            1 -> -8f
            4 -> -4f
            3 -> 0f
            else -> -2f
        },
        targetValue = when (hintsRemaining) {
            1 -> 8f
            4 -> 2f
            3 -> 6f
            else -> 2f
        },
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = when (hintsRemaining) {
                    1 -> 660
                    else -> 3600
                },
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "bulb_rot"
    )

    // Periodic flash of alt frame (3x slower)
    LaunchedEffect(hintsRemaining) {
        while (true) {
            kotlinx.coroutines.delay(kotlin.random.Random.nextLong(7500, 15000))
            showAltBulb = true
            kotlinx.coroutines.delay(1950)
            showAltBulb = false
        }
    }

    val burstScale = remember { Animatable(0.75f) }
    val burstAlpha = remember { Animatable(0f) }

    LaunchedEffect(tapBurstToken) {
        if (tapBurstToken > 0L) {
            burstScale.snapTo(0.72f)
            burstAlpha.snapTo(1f)
            burstScale.animateTo(1.38f, animationSpec = tween(durationMillis = 1080))
            burstAlpha.animateTo(0f, animationSpec = tween(durationMillis = 480))
            tapBurstToken = 0L
        }
    }

    val visualAlpha = when {
        hintsRemaining <= 0 -> 0.92f
        enabled -> 1f
        else -> 0.65f
    }
    val persianCount = PersianDigits.format(hintsRemaining.coerceAtLeast(0))

    Box(
        modifier = modifier
            .testTag("hint_button")
            .size(66.dp)
            .alpha(visualAlpha),
        contentAlignment = Alignment.Center
    ) {
        // Main Clickable Medallion Box
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    onClick = {
                        tapBurstToken = System.currentTimeMillis()
                        onClick()
                    },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = GoldHighlight)
                )
                .semantics {
                    contentDescription = "راهنما ($persianCount باقی‌مانده)"
                },
            contentAlignment = Alignment.Center
        ) {
            if (hintsRemaining <= 0) {
                Image(
                    painter = painterResource(id = R.drawable.ui_hint_btn_red),
                    contentDescription = stringResource(R.string.hint_button_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // 1. Base Persian-digit Medallion (۵ ۴ ۳ ۲ ۱)
                Image(
                    painter = painterResource(id = medallionRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // 2. Layered Glowing Bulb seated in the open dome above the Persian digit
                val currentBulbRes = if (showAltBulb) altBulbRes else restBulbRes
                val bulbSize = if (showAltBulb) 34.dp else 29.dp
                if (currentBulbRes != 0) {
                    Image(
                        painter = painterResource(id = currentBulbRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(bulbSize)
                            .align(Alignment.TopCenter)
                            .offset(y = if (showAltBulb) 4.dp else 6.5.dp)
                            .graphicsLayer(
                                scaleX = bulbScale,
                                scaleY = bulbScale,
                                rotationZ = bulbRotation
                            )
                    )
                }
            }
        }

        // 3. Unclipped radiant golden tap-burst bulb above the medallion rim
        if (burstAlpha.value > 0.01f) {
            Image(
                painter = painterResource(id = R.drawable.ui_hint_bulb_burst),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(58.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
                    .zIndex(5f)
                    .graphicsLayer(
                        scaleX = burstScale.value,
                        scaleY = burstScale.value,
                        alpha = burstAlpha.value
                    )
            )
        }
    }
}

@Composable
private fun EyeRestReminderBanner(
    isNightMode: Boolean,
    onDismiss: () -> Unit
) {
    val bgColor = if (isNightMode) NightRestBannerBg else DayRestBannerBg
    val borderColor = if (isNightMode) NightCardBorder else GoldRich.copy(alpha = 0.65f)
    val textColor = if (isNightMode) NightTextPrimary else InkDarkBrown

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eye_rest_banner")
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor.copy(alpha = 0.94f))
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.eye_rest_banner_message),
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            ),
            color = textColor,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close_button),
            tint = textColor.copy(alpha = 0.7f),
            modifier = Modifier
                .padding(start = 8.dp)
                .size(16.dp)
        )
    }
}

@Composable
private fun OrnateFeedbackToast(
    feedback: FeedbackBanner,
    onDismiss: () -> Unit
) {
    val (bgColor, borderColor, textColor) = when (feedback) {
        is FeedbackBanner.Success -> Triple(
            TurquoiseDeep.copy(alpha = 0.94f),
            GoldBright,
            Color.White
        )
        is FeedbackBanner.Error -> Triple(
            CrimsonDeep.copy(alpha = 0.94f),
            GoldBright.copy(alpha = 0.8f),
            Color.White
        )
        is FeedbackBanner.Info -> Triple(
            WalnutMid.copy(alpha = 0.94f),
            GoldBright,
            GoldHighlight
        )
    }
    val message = when (feedback) {
        is FeedbackBanner.Success -> feedback.message
        is FeedbackBanner.Error -> feedback.message
        is FeedbackBanner.Info -> feedback.message
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .background(bgColor, RoundedCornerShape(14.dp))
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            color = textColor,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close_button),
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OrnateLoadingView(message: String) {
    RazLoadingScreen(
        statusMessage = message.ifBlank { "در حال آماده‌سازی حروف و کلمات..." },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun TimeUpDialog(
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    Dialog(
        onDismissRequest = onHome,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 380.dp),
                shape = RoundedCornerShape(24.dp),
                color = ParchmentInner,
                border = BorderStroke(2.5.dp, GoldRich),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.time_up_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = CrimsonDeep
                    )
                    Text(
                        text = stringResource(R.string.time_up_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkDarkBrown,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoiseMid)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.retry_stage_button),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Button(
                        onClick = onHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LapisMid)
                    ) {
                        Text(
                            text = stringResource(R.string.menu_button_description),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldHighlight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddWordConfirmDialog(
    word: String,
    wordLength: Int,
    stageNumber: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val persianLen = PersianDigits.format(wordLength)
    val persianStage = PersianDigits.format(stageNumber.coerceAtLeast(1L))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 410.dp)
                    .testTag("add_word_confirm_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = ParchmentInner,
                border = BorderStroke(2.5.dp, GoldRich),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.add_word_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = LapisMid,
                        textAlign = TextAlign.Center
                    )

                    // Highlighted word pill
                    Box(
                        modifier = Modifier
                            .background(LapisMid.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                            .border(1.2.dp, GoldRich.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = word,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = InkDarkBrown
                        )
                    }

                    Text(
                        text = stringResource(
                            R.string.add_word_dialog_message_format,
                            word,
                            persianLen,
                            persianStage
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 22.sp
                        ),
                        color = InkDarkBrown,
                        textAlign = TextAlign.Center
                    )

                    // Destination bank + recorded stage badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TurquoiseMid.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, TurquoiseMid.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_word_pending_bank_pill")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.add_word_pending_bank_pill_format,
                                persianStage
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TurquoiseDeep,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    // Explicit warning: 0 coins, NOT added to current Found Words, don't save meaningless words
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonMid.copy(alpha = 0.08f),
                        border = BorderStroke(1.4.dp, CrimsonMid.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_word_warning_box")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CrimsonDeep,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.add_word_warning_title),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CrimsonDeep
                                )
                                Text(
                                    text = stringResource(R.string.add_word_warning_message),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 19.sp
                                    ),
                                    color = InkDarkBrown
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_add_word_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseMid)
                        ) {
                            Text(
                                text = stringResource(R.string.add_word_confirm_button),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cancel_add_word_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonMid)
                        ) {
                            Text(
                                text = stringResource(R.string.add_word_cancel_button),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Offset.toRoundedDpPair(density: androidx.compose.ui.unit.Density): Pair<Int, Int> =
    with(density) { x.toDp().value.roundToInt() to y.toDp().value.roundToInt() }

private fun formatSignedDp(value: Int): String = when {
    value > 0 -> "+$value"
    else -> value.toString()
}

/**
 * Interactive drag-to-position wrapper used during layout calibration mode.
 * Uses root-space coordinates (`localToRoot`) so dragging stays 100% smooth with zero jitter,
 * and shows live dp offsets in readable LTR monospace digits for easy screenshot sharing.
 */
@Composable
private fun DraggableLayoutItem(
    label: String,
    offsetPx: Offset,
    onOffsetChange: (Offset) -> Unit,
    editMode: Boolean,
    captureOnInitialPass: Boolean = true,
    badgeAlignment: Alignment = Alignment.BottomCenter,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val latestOffset by rememberUpdatedState(offsetPx)
    val latestOnOffsetChange by rememberUpdatedState(onOffsetChange)
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val pointerPass = if (captureOnInitialPass) {
        androidx.compose.ui.input.pointer.PointerEventPass.Initial
    } else {
        androidx.compose.ui.input.pointer.PointerEventPass.Main
    }

    val dragModifier = if (editMode) {
        Modifier
            .onGloballyPositioned { coordinates = it }
            .border(
                width = 1.5.dp,
                color = GoldHighlight.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp)
            )
            .pointerInput(captureOnInitialPass) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = !captureOnInitialPass,
                        pass = pointerPass
                    )
                    val startCoords = coordinates ?: return@awaitEachGesture
                    var lastRootPos = startCoords.localToRoot(down.position)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent(pass = pointerPass)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val currentCoords = coordinates
                        if (currentCoords != null) {
                            val currentRootPos = currentCoords.localToRoot(change.position)
                            val delta = currentRootPos - lastRootPos
                            lastRootPos = currentRootPos
                            if (delta != Offset.Zero) {
                                latestOnOffsetChange(latestOffset + delta)
                            }
                        }
                        change.consume()
                    }
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .offset { IntOffset(offsetPx.x.roundToInt(), offsetPx.y.roundToInt()) }
            .then(dragModifier)
    ) {
        content()

        if (editMode) {
            val (xDp, yDp) = offsetPx.toRoundedDpPair(density)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .align(badgeAlignment)
                        .offset(
                            y = if (badgeAlignment == Alignment.TopCenter || badgeAlignment == Alignment.TopStart || badgeAlignment == Alignment.TopEnd) {
                                (-18).dp
                            } else {
                                18.dp
                            }
                        )
                        .zIndex(60f)
                        .background(
                            color = Color.Black.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(1.dp, GoldHighlight.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$label: ${formatSignedDp(xDp)}, ${formatSignedDp(yDp)}",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = GoldHighlight,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutCalibrationBar(
    foundDp: Pair<Int, Int>,
    inputDp: Pair<Int, Int>,
    eraseDp: Pair<Int, Int>,
    checkDp: Pair<Int, Int>,
    wheelDp: Pair<Int, Int>,
    hintDp: Pair<Int, Int>,
    clockDp: Pair<Int, Int>,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .testTag("layout_calibration_bar"),
        color = Color.Black.copy(alpha = 0.86f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, GoldRich),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "found(${formatSignedDp(foundDp.first)},${formatSignedDp(foundDp.second)})  " +
                        "input(${formatSignedDp(inputDp.first)},${formatSignedDp(inputDp.second)})\n" +
                        "erase(${formatSignedDp(eraseDp.first)},${formatSignedDp(eraseDp.second)})  " +
                        "check(${formatSignedDp(checkDp.first)},${formatSignedDp(checkDp.second)})\n" +
                        "wheel(${formatSignedDp(wheelDp.first)},${formatSignedDp(wheelDp.second)})  " +
                        "hint(${formatSignedDp(hintDp.first)},${formatSignedDp(hintDp.second)})  " +
                        "clock(${formatSignedDp(clockDp.first)},${formatSignedDp(clockDp.second)})",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        lineHeight = 13.5.sp
                    ),
                    color = GoldHighlight,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onReset,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("layout_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "بازنشانی",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoiseMid,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("layout_done_button")
                ) {
                    Text(
                        text = "بستن و تایید",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

