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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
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
                    soundEnabled = uiState.soundEnabled,
                    masterVolume = uiState.masterVolume,
                    musicEnabled = uiState.musicEnabled,
                    musicVolume = uiState.musicVolume,
                    sfxEnabled = uiState.sfxEnabled,
                    sfxVolume = uiState.sfxVolume,
                    selectedMusicTrackId = uiState.selectedMusicTrackId,
                    customMusicTrackName = uiState.customMusicTrackName,
                    musicLoopEnabled = uiState.musicLoopEnabled,
                    onDarkModeChange = { viewModel.onEvent(GameUiEvent.SetDarkModePreference(it)) },
                    onEyeRestReminderChange = { viewModel.onEvent(GameUiEvent.SetEyeRestReminderEnabled(it)) },
                    onWarmFilterChange = { viewModel.onEvent(GameUiEvent.SetWarmFilterEnabled(it)) },
                    onWheelSkinChange = { viewModel.onEvent(GameUiEvent.SelectWheelSkin(it)) },
                    onOpenSoundSettings = { viewModel.onEvent(GameUiEvent.OpenSoundSettings) },
                    onSelectMusicTrack = { viewModel.onEvent(GameUiEvent.SelectMusicTrack(it)) },
                    onMusicLoopChange = { viewModel.onEvent(GameUiEvent.SetMusicLoopEnabled(it)) },
                    onImportCustomMusic = { viewModel.onEvent(GameUiEvent.ImportCustomMusicFromUri(it)) },
                    onClearCustomMusic = { viewModel.onEvent(GameUiEvent.ClearCustomMusicTrack) },
                    onOpenWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.PRIMARY)) },
                    onOpenReferenceWordBank = { viewModel.onEvent(GameUiEvent.OpenWordBank(WordBankType.REFERENCE)) },
                    onBack = { viewModel.onEvent(GameUiEvent.NavigateBack) },
                    modifier = modifier
                )
            }
            AppScreen.WORD_BANK -> {
                val isReference = uiState.activeWordBankType == WordBankType.REFERENCE
                WordBankScreen(
                    words = uiState.wordBankWords,
                    deletedWordsCount = if (isReference) uiState.referenceDeletedWordsCount else uiState.deletedWordsCount,
                    isLoading = uiState.isUpdatingWordBank,
                    bankTitle = stringResource(
                        if (isReference) R.string.word_bank_reference_title else R.string.word_bank_title
                    ),
                    defaultExportFileName = if (isReference) {
                        AssetPersianDictionaryLoader.REFERENCE_ASSET_FILE
                    } else {
                        AssetPersianDictionaryLoader.PRIMARY_ASSET_FILE
                    },
                    temporaryWords = emptyList(),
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
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 560.dp)
                                    .verticalScroll(rememberScrollState())
                                    .heightIn(min = minViewportHeight)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // TOP GROUP: Header + Duel Bar + Compact Single-Row Objective & Found Words Board
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Top Ornate Header Bar
                                    OrnateGameplayHeader(
                                        stageNumber = uiState.currentStageNumber,
                                        coins = uiState.totalScore,
                                        gameMode = uiState.gameMode,
                                        soundEnabled = uiState.soundEnabled && uiState.masterVolume > 0.001f,
                                        onGoHome = { viewModel.onEvent(GameUiEvent.GoHome) },
                                        onOpenSettings = { viewModel.onEvent(GameUiEvent.OpenSettings) },
                                        onToggleSound = { viewModel.onEvent(GameUiEvent.OpenSoundSettings) }
                                    )

                                    // Optional compact Duel Scoreboard when in 2-player local Duel mode
                                    if (uiState.gameMode == GameMode.DUEL) {
                                        DuelScoreBar(
                                            activePlayer = uiState.duelActivePlayer,
                                            player1Score = uiState.duelPlayer1Score,
                                            player2Score = uiState.duelPlayer2Score
                                        )
                                    }

                                    // 2. Ornate Lapis & Parchment Stage Objective Board (Found Words permanently open)
                                    val isFirstStage = uiState.currentStageNumber == 1L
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
                                        onPreviousStage = { viewModel.onEvent(GameUiEvent.PreviousStageTapped) },
                                        onNextStage = { viewModel.onEvent(GameUiEvent.NextStageTapped) }
                                    )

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

                                // BOTTOM GROUP: Selected Word Input Bar compactly perched above the 8-slot Wheel
                                val isFirstStage = uiState.currentStageNumber == 1L
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    OrnateWordInputBar(
                                        selectedWord = uiState.selectedWord,
                                        showPlaceholderHint = isFirstStage,
                                        canSubmit = uiState.canSubmit && !uiState.isTimeUp,
                                        canClearOrBackspace = uiState.canBackspace && !uiState.isTimeUp,
                                        onSubmit = { viewModel.onEvent(GameUiEvent.SubmitTapped) },
                                        onBackspace = { viewModel.onEvent(GameUiEvent.BackspaceTapped) },
                                        onClearAll = { viewModel.onEvent(GameUiEvent.ClearTapped) }
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = uiState.feedback != null,
                                            enter = fadeIn(),
                                            exit = fadeOut()
                                        ) {
                                            uiState.feedback?.let { feedback ->
                                                OrnateFeedbackToast(
                                                    feedback = feedback,
                                                    onDismiss = { viewModel.onEvent(GameUiEvent.DismissFeedbackTapped) }
                                                )
                                            }
                                        }
                                    }

                                    // 4. Bottom Play Deck: System Clock | Full-Area 8-Slot Spinner Wheel | Hint Button
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(262.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Full-area spinner wheel layer — stays unlocked after stage completion so player can keep finding words!
                                        PersianLetterWheel(
                                            letters = uiState.availableLetters,
                                            enabled = !uiState.isTimeUp,
                                            isNightMode = isNightMode,
                                            wheelSkinId = uiState.selectedWheelSkinId,
                                            onLetterClick = { letterId ->
                                                viewModel.onEvent(GameUiEvent.LetterTapped(letterId))
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .zIndex(5f)
                                        )

                                        // Right side in RTL (start) -> Hint Button above wheel overlay so taps always register!
                                        OrnateHintSpriteButton(
                                            hintsRemaining = uiState.hintsRemaining,
                                            maxHints = uiState.maxHintsPerStage,
                                            enabled = !uiState.allSpecialWordsFound &&
                                                !uiState.isTimeUp,
                                            onClick = { viewModel.onEvent(GameUiEvent.HintTapped) },
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .zIndex(12f)
                                        )

                                        // Left side in RTL (end) -> Live System Clock (gentle wiggle on 20-min reminder)
                                        OrnateStopwatchBadge(
                                            countdownSeconds = if (uiState.gameMode == GameMode.TIMED) uiState.remainingSeconds else null,
                                            isLowTime = uiState.gameMode == GameMode.TIMED && uiState.remainingSeconds <= 15,
                                            wiggleTrigger = uiState.eyeRestTriggerCount,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .zIndex(12f)
                                        )
                                    }
                                }

                                // 5. Soft Non-Intrusive 20-20-20 Eye-Rest Reminder below the wheel
                                AnimatedVisibility(
                                    visible = uiState.showEyeRestReminder,
                                    enter = fadeIn(animationSpec = tween(450)),
                                    exit = fadeOut(animationSpec = tween(450))
                                ) {
                                    EyeRestReminderBanner(
                                        isNightMode = isNightMode,
                                        onDismiss = { viewModel.onEvent(GameUiEvent.DismissEyeRestReminder) }
                                    )
                                }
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
            onConfirm = { selectedBank ->
                viewModel.onEvent(GameUiEvent.ConfirmAddWordToBank(selectedBank))
            },
            onDismiss = { viewModel.onEvent(GameUiEvent.DismissAddWordToBank) }
        )
    }
}

@Composable
private fun OrnateGameplayHeader(
    stageNumber: Long,
    coins: Long,
    gameMode: GameMode,
    soundEnabled: Boolean,
    onGoHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSound: () -> Unit
) {
    // Use explicit LTR layout inside header so Coin Pill stays visually on the right
    // and Menu/Settings/Sound stay visually on the left, matching attachment #1.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Menu, Settings, Sound circle sprites
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                OrnateCircleSpriteButton(
                    drawableRes = R.drawable.ui_btn_menu,
                    contentDescription = stringResource(R.string.menu_button_description),
                    visualSize = 38.dp,
                    tag = "home_menu_button",
                    onClick = onGoHome
                )
                OrnateCircleSpriteButton(
                    drawableRes = R.drawable.ui_btn_settings,
                    contentDescription = stringResource(R.string.settings_button_description),
                    visualSize = 38.dp,
                    tag = "settings_button",
                    onClick = onOpenSettings
                )
                OrnateCircleSpriteButton(
                    drawableRes = if (soundEnabled) R.drawable.ui_btn_sound_on else R.drawable.ui_btn_sound_off,
                    contentDescription = stringResource(
                        if (soundEnabled) R.string.sound_button_on_description
                        else R.string.sound_button_off_description
                    ),
                    visualSize = 38.dp,
                    isMuted = false,
                    tag = "sound_toggle_button",
                    onClick = onToggleSound
                )
            }

            // Center: Symmetrical lapis & gold stage crest
            val modeGlyph = when (gameMode) {
                GameMode.INFINITE -> "∞"
                GameMode.TIMED -> "⏱"
                GameMode.DUEL -> "⚔"
            }
            OrnateStageCrest(
                stageLabel = stringResource(
                    R.string.stage_label_format,
                    PersianDigits.format(stageNumber)
                ),
                subBadgeText = modeGlyph,
                modifier = Modifier.weight(1f, fill = false)
            )

            // Right: Live Coin Pill
            OrnateCoinPill(
                coins = coins,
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
private fun OrnateWordInputBar(
    selectedWord: String,
    showPlaceholderHint: Boolean,
    canSubmit: Boolean,
    canClearOrBackspace: Boolean,
    onSubmit: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit
) {
    val confirmDesc = stringResource(R.string.confirm_button)
    val backspaceDesc = stringResource(R.string.backspace_button)

    // Keep visual LTR alignment over the sprite so hit zones match X (left) & checkmark (right)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_word_bar),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Assembled word in embossed gold typography
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedWord.isEmpty()) {
                        if (showPlaceholderHint) {
                            Text(
                                text = stringResource(R.string.tap_letters_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                ),
                                color = InkWarmMuted.copy(alpha = 0.65f),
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
                                fontSize = if (selectedWord.length > 7) 22.sp else 28.sp,
                                brush = Brush.verticalGradient(listOf(GoldBright, GoldRich, WalnutDark))
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("selected_word_display")
                        )
                    }
                }
            }

            // Left hit zone: X Backspace button (long press clears all)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
                    .size(50.dp)
                    .testTag("clear_button")
                    .semantics { contentDescription = backspaceDesc }
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = canClearOrBackspace,
                        onClick = onBackspace,
                        onLongClick = onClearAll,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = GoldRich)
                    )
            )

            // Right hit zone: Teal Checkmark Submit button
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(54.dp)
                    .testTag("confirm_button")
                    .semantics { contentDescription = confirmDesc }
                    .clip(CircleShape)
                    .clickable(
                        enabled = canSubmit,
                        onClick = onSubmit,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = Color.White)
                    )
            )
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
    maxHints: Int = GameUiState.MAX_HINTS_PER_STAGE,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greenThreshold = if (maxHints >= 4) 3 else 2
    val hintDrawableRes = when {
        hintsRemaining >= greenThreshold -> R.drawable.ui_hint_btn_green
        hintsRemaining > 0 -> R.drawable.ui_hint_btn_yellow
        else -> R.drawable.ui_hint_btn_red
    }
    val visualAlpha = when {
        hintsRemaining <= 0 -> 1f
        enabled -> 1f
        else -> 0.72f
    }

    Box(
        modifier = modifier
            .testTag("hint_button")
            .size(68.dp)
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
    onConfirm: (WordBankType) -> Unit,
    onDismiss: () -> Unit
) {
    val persianLen = PersianDigits.format(wordLength)
    var selectedBank by remember(word) { mutableStateOf(WordBankType.PRIMARY) }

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
                            persianLen
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 22.sp
                        ),
                        color = InkDarkBrown,
                        textAlign = TextAlign.Center
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.add_word_target_bank_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = WalnutDark
                        )

                        TargetBankChoiceCard(
                            title = stringResource(R.string.add_word_target_primary_title),
                            subtitle = stringResource(R.string.add_word_target_primary_subtitle),
                            selected = selectedBank == WordBankType.PRIMARY,
                            tag = "add_word_bank_primary",
                            onClick = { selectedBank = WordBankType.PRIMARY }
                        )

                        TargetBankChoiceCard(
                            title = stringResource(R.string.add_word_target_reference_title),
                            subtitle = stringResource(R.string.add_word_target_reference_subtitle),
                            selected = selectedBank == WordBankType.REFERENCE,
                            tag = "add_word_bank_reference",
                            onClick = { selectedBank = WordBankType.REFERENCE }
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onConfirm(selectedBank) },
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

@Composable
private fun TargetBankChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) GoldBright.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) TurquoiseMid else GoldRich.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = TurquoiseMid,
                    unselectedColor = WalnutMid
                )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = InkDarkBrown
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = WalnutDark
                )
            }
        }
    }
}
