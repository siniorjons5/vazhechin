package com.example.wordchin.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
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
import kotlin.math.roundToInt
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
import com.example.wordchin.domain.model.WordBankType
import com.example.wordchin.presentation.AppScreen
import com.example.wordchin.presentation.FeedbackBanner
import com.example.wordchin.presentation.GameMode
import com.example.wordchin.presentation.GameUiEvent
import com.example.wordchin.presentation.GameUiState
import com.example.wordchin.presentation.GameViewModel
import com.example.wordchin.presentation.ui.components.OrnateCircleSpriteButton
import com.example.wordchin.presentation.ui.components.OrnateCoinPill
import com.example.wordchin.presentation.ui.components.OrnateSoundSettingsDialog
import com.example.wordchin.presentation.ui.components.OrnateStageCrest
import com.example.wordchin.presentation.ui.components.PersianBackground
import com.example.wordchin.presentation.ui.components.PersianDigits
import com.example.wordchin.presentation.ui.components.PersianLetterWheel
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (uiState.isLoadingStage) {
                        OrnateLoadingView(message = uiState.loadingMessage)
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val minViewportHeight = maxHeight
                            val centeredTopGap = ((minViewportHeight - 470.dp) * 0.38f).coerceIn(14.dp, 88.dp)
                            val centeredBottomGap = ((minViewportHeight - 470.dp) * 0.34f).coerceIn(12.dp, 76.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 560.dp)
                                    .verticalScroll(rememberScrollState(), enabled = !isLayoutEditMode)
                                    .heightIn(min = minViewportHeight)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // TOP GROUP: Clean Hamburger Header + Compact Single-Row Found Words Panel
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Top Ornate Header Bar (Hamburger Menu | Centered Stage Plaque | Animated Coin Pill)
                                    OrnateGameplayHeader(
                                        stageNumber = uiState.currentStageNumber,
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

                                    // 2. Clean Found Words Panel (compact single scrollable row, draggable in edit mode)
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
                                            onPreviousStage = { viewModel.onEvent(GameUiEvent.PreviousStageTapped) },
                                            onNextStage = { viewModel.onEvent(GameUiEvent.NextStageTapped) }
                                        )
                                    }

                                    // 2.5 Sequential RTL Clues revealed from special_words_clean.json
                                    AnimatedVisibility(
                                        visible = uiState.revealedClues.isNotEmpty() || uiState.revealedSecondClues.isNotEmpty(),
                                        enter = fadeIn(animationSpec = tween(260)),
                                        exit = fadeOut(animationSpec = tween(200))
                                    ) {
                                        OrnateCluesStrip(
                                            primaryClues = uiState.revealedClues,
                                            primaryTotalClues = uiState.specialWordClues.size,
                                            secondaryClues = uiState.revealedSecondClues,
                                            secondaryTotalClues = uiState.secondSpecialWordClues.size,
                                            isNightMode = isNightMode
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
                                            onClearAll = { viewModel.onEvent(GameUiEvent.ClearTapped) }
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
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        // Right side in RTL (start) -> Hint Button (1..5 green bulb icons)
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

                                    // Alerts positioned BELOW the wheel & auto-hidden after 2 seconds
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 42.dp),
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

                                // Lower breathing room so the background shows beneath the wheel too
                                Spacer(modifier = Modifier.height(centeredBottomGap))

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

    // Explicit LTR layout keeps 3-line Menu on left, Stage plaque EXACTLY centered, Coin Pill on right
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            // Left: 3-line Hamburger Menu button (houses Settings, Volume, Home & live Opacity slider)
            Box(
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hamburger_menu_button")
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, radius = 24.dp),
                            onClick = { menuExpanded = true }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(4.dp, CircleShape, ambientColor = WalnutDark)
                            .background(
                                Brush.verticalGradient(listOf(LapisMid, LapisDeep)),
                                CircleShape
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "منو",
                            tint = GoldHighlight,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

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

            // Exact Center: Ornate Blue & Gold Stage Plaque
            OrnateStageCrest(
                stageLabel = stringResource(
                    R.string.stage_label_format,
                    PersianDigits.format(stageNumber)
                ),
                modifier = Modifier.align(Alignment.Center)
            )

            // Right: Live Coin Pill with flying-coin sparkle burst
            OrnateCoinPill(
                coins = coins,
                coinBurstToken = coinBurstToken,
                lastCoinsEarned = lastCoinsEarned,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("score_display")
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
private fun OrnateWordInputBar(
    selectedWord: String,
    showPlaceholderHint: Boolean,
    canSubmit: Boolean,
    canClearOrBackspace: Boolean,
    errorPulseToken: Long = 0L,
    isLayoutEditMode: Boolean = false,
    eraseOffsetPx: Offset = Offset.Zero,
    onEraseOffsetChange: (Offset) -> Unit = {},
    checkOffsetPx: Offset = Offset.Zero,
    onCheckOffsetChange: (Offset) -> Unit = {},
    onSubmit: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit
) {
    val confirmDesc = stringResource(R.string.confirm_button)
    val backspaceDesc = stringResource(R.string.backspace_button)

    var isErrorFlash by remember { mutableStateOf(false) }
    var lastHandledToken by remember { mutableLongStateOf(errorPulseToken) }
    val shakeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(errorPulseToken) {
        if (errorPulseToken > lastHandledToken) {
            lastHandledToken = errorPulseToken
            isErrorFlash = true
            // Crisp horizontal tactile shake while check button glows red
            listOf(-10f, 10f, -7f, 7f, -4f, 0f).forEach { target ->
                shakeOffsetX.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
            delay(420L)
            isErrorFlash = false
        } else {
            lastHandledToken = errorPulseToken
        }
    }

    val checkSprite = if (isErrorFlash) R.drawable.ui_btn_check_red else R.drawable.ui_btn_check_teal
    val backSprite = if (isErrorFlash) R.drawable.ui_btn_back_red else R.drawable.ui_btn_back_gold

    // Seamless full ornate parchment bar at its natural 1000x160 (~6.25:1) proportions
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

            // Assembled word strictly centered between the erase icon and confirm medallion
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 84.dp, end = 78.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedWord.isEmpty()) {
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
                        Text(
                            text = selectedWord,
                            style = TextStyle(
                                fontFamily = MaterialTheme.typography.headlineMedium.fontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = if (selectedWord.length > 7) 20.sp else 25.sp,
                                brush = Brush.verticalGradient(listOf(GoldShadow, WalnutDark, InkDarkBrown))
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("selected_word_display")
                        )
                    }
                }
            }

            // Left button: ornate gold/red Backspace-X sprite cleanly inside left parchment pocket (individually draggable in edit mode)
            DraggableLayoutItem(
                label = "erase",
                offsetPx = eraseOffsetPx,
                onOffsetChange = onEraseOffsetChange,
                editMode = isLayoutEditMode,
                captureOnInitialPass = true,
                badgeAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 34.dp)
                    .zIndex(if (isLayoutEditMode) 40f else 1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("clear_button")
                        .semantics { contentDescription = backspaceDesc }
                        .clip(CircleShape)
                        .combinedClickable(
                            enabled = !isLayoutEditMode && (canClearOrBackspace || isErrorFlash),
                            onClick = onBackspace,
                            onLongClick = onClearAll,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = GoldRich)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = backSprite),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(width = 36.dp, height = 24.dp)
                            .alpha(if (canClearOrBackspace || isErrorFlash || isLayoutEditMode) 1f else 0.55f)
                    )
                }
            }

            // Right button: ornate teal/red Checkmark medallion cleanly inside right parchment pocket (individually draggable in edit mode)
            DraggableLayoutItem(
                label = "check",
                offsetPx = checkOffsetPx,
                onOffsetChange = onCheckOffsetChange,
                editMode = isLayoutEditMode,
                captureOnInitialPass = true,
                badgeAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 28.dp)
                    .zIndex(if (isLayoutEditMode) 41f else 1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("confirm_button")
                        .semantics { contentDescription = confirmDesc }
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isLayoutEditMode && canSubmit,
                            onClick = onSubmit,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = checkSprite),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (canSubmit || isErrorFlash || isLayoutEditMode) 1f else 0.72f)
                    )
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
    var systemClockText by remember {
        val cal = Calendar.getInstance()
        mutableStateOf(
            PersianDigits.formatClock(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
        )
    }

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
            systemClockText = PersianDigits.formatClock(
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE)
            )
            val delayMs = ((60 - cal.get(Calendar.SECOND)).coerceAtLeast(1)) * 1000L
            delay(delayMs)
        }
    }

    Column(
        modifier = modifier.graphicsLayer { rotationZ = wiggleAngle.value },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 88.dp)
                .testTag("system_clock_badge"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_stopwatch),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Text(
                    text = systemClockText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    ),
                    color = InkDarkBrown,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.timer_label_elapsed),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    color = InkWarmMuted,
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
private fun OrnateHintSpriteButton(
    hintsRemaining: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hintDrawableRes = when (hintsRemaining.coerceIn(0, GameUiState.MAX_GLOBAL_HINTS)) {
        5 -> R.drawable.ui_hint_count_5
        4 -> R.drawable.ui_hint_count_4
        3 -> R.drawable.ui_hint_count_3
        2 -> R.drawable.ui_hint_count_2
        1 -> R.drawable.ui_hint_count_1
        else -> R.drawable.ui_hint_btn_red
    }
    val visualAlpha = when {
        hintsRemaining <= 0 -> 0.92f
        enabled -> 1f
        else -> 0.65f
    }

    Box(
        modifier = modifier
            .testTag("hint_button")
            .size(66.dp)
            .alpha(visualAlpha)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = GoldHighlight)
            )
            .semantics {
                contentDescription = "راهنما ($hintsRemaining باقی‌مانده)"
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = hintDrawableRes),
            contentDescription = stringResource(R.string.hint_button_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun OrnateCluesStrip(
    primaryClues: List<String>,
    primaryTotalClues: Int,
    secondaryClues: List<String>,
    secondaryTotalClues: Int,
    isNightMode: Boolean
) {
    val bgColor = if (isNightMode) NightRestBannerBg.copy(alpha = 0.94f) else DayRestBannerBg.copy(alpha = 0.95f)
    val borderColor = if (isNightMode) NightCardBorder else GoldRich.copy(alpha = 0.72f)
    val labelColor = if (isNightMode) GoldHighlight else LapisDeep
    val textColor = if (isNightMode) NightTextPrimary else InkDarkBrown
    val chipBg = if (isNightMode) LapisMid.copy(alpha = 0.55f) else GoldHighlight.copy(alpha = 0.22f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("clues_strip")
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (primaryClues.isNotEmpty()) {
                ClueRowLine(
                    title = "سرنخ‌ها (${PersianDigits.format(primaryClues.size)}/${PersianDigits.format(primaryTotalClues.coerceAtLeast(primaryClues.size))}):",
                    clues = primaryClues,
                    labelColor = labelColor,
                    textColor = textColor,
                    chipBg = chipBg,
                    borderColor = borderColor
                )
            }
            if (secondaryClues.isNotEmpty()) {
                ClueRowLine(
                    title = "سرنخ دوم (${PersianDigits.format(secondaryClues.size)}/${PersianDigits.format(secondaryTotalClues.coerceAtLeast(secondaryClues.size))}):",
                    clues = secondaryClues,
                    labelColor = labelColor,
                    textColor = textColor,
                    chipBg = chipBg,
                    borderColor = borderColor
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ClueRowLine(
    title: String,
    clues: List<String>,
    labelColor: Color,
    textColor: Color,
    chipBg: Color,
    borderColor: Color
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = labelColor,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        clues.forEachIndexed { index, clue ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(chipBg)
                    .border(0.8.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${PersianDigits.format(index + 1)}. $clue",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = textColor
                )
            }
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ParchmentInner,
            border = BorderStroke(2.dp, GoldRich),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(46.dp),
                    color = LapisMid,
                    strokeWidth = 4.dp
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkDarkBrown,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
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

