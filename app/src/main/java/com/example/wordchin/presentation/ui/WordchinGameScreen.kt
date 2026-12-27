package com.example.wordchin.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.InkWarmMuted
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.LapisMid
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import com.example.wordchin.presentation.AppScreen
import com.example.wordchin.presentation.FeedbackBanner
import com.example.wordchin.presentation.GameMode
import com.example.wordchin.presentation.GameUiEvent
import com.example.wordchin.presentation.GameUiState
import com.example.wordchin.presentation.GameViewModel
import com.example.wordchin.presentation.ui.components.OrnateCircleSpriteButton
import com.example.wordchin.presentation.ui.components.OrnateCoinPill
import com.example.wordchin.presentation.ui.components.OrnateStageCrest
import com.example.wordchin.presentation.ui.components.PersianBackground
import com.example.wordchin.presentation.ui.components.PersianDigits
import com.example.wordchin.presentation.ui.components.PersianLetterWheel
import com.example.wordchin.presentation.ui.components.StageObjectiveBoard

/**
 * Root navigation router for Wordchin (HOME <-> GAMEPLAY <-> SETTINGS).
 */
@Composable
fun WordchinApp(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (uiState.currentScreen) {
        AppScreen.HOME -> {
            HomeScreen(
                uiState = uiState,
                onStartMode = { mode -> viewModel.onEvent(GameUiEvent.StartMode(mode)) },
                onOpenSettings = { viewModel.onEvent(GameUiEvent.OpenSettings) },
                onRefreshStats = { viewModel.onEvent(GameUiEvent.RefreshStats) },
                modifier = modifier
            )
        }
        AppScreen.SETTINGS -> {
            SettingsScreen(
                onBack = { viewModel.onEvent(GameUiEvent.NavigateBack) },
                modifier = modifier
            )
        }
        AppScreen.GAMEPLAY -> {
            WordchinGameScreen(
                viewModel = viewModel,
                uiState = uiState,
                modifier = modifier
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
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.onEvent(GameUiEvent.NavigateBack)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
            PersianBackground(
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
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 560.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 1. Top Ornate Header Bar
                            OrnateGameplayHeader(
                                stageNumber = uiState.currentStageNumber,
                                coins = uiState.totalScore,
                                gameMode = uiState.gameMode,
                                soundEnabled = uiState.soundEnabled,
                                onGoHome = { viewModel.onEvent(GameUiEvent.GoHome) },
                                onOpenSettings = { viewModel.onEvent(GameUiEvent.OpenSettings) },
                                onToggleSound = { viewModel.onEvent(GameUiEvent.ToggleSound) }
                            )

                            // Optional compact Duel Scoreboard when in 2-player local Duel mode
                            if (uiState.gameMode == GameMode.DUEL) {
                                DuelScoreBar(
                                    activePlayer = uiState.duelActivePlayer,
                                    player1Score = uiState.duelPlayer1Score,
                                    player2Score = uiState.duelPlayer2Score
                                )
                            }

                            // 2. Ornate Lapis & Parchment Stage Objective Board
                            StageObjectiveBoard(
                                specialWordLength = uiState.specialWordLength,
                                specialWordText = uiState.specialWordText,
                                specialWordFound = uiState.specialWordFound,
                                revealedSpecialIndices = uiState.revealedSpecialIndices,
                                bonusWordLength = uiState.bonusWordLength,
                                bonusWordText = uiState.bonusWordText,
                                bonusWordFound = uiState.bonusWordFound,
                                foundWords = uiState.foundWords,
                                isStageCompleted = uiState.isStageCompleted,
                                onNextStage = { viewModel.onEvent(GameUiEvent.NextStageTapped) }
                            )

                            // 3. Feedback Banner (compact floating parchment alert)
                            AnimatedVisibility(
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

                            // 4. Ornate Selected Word Bar (sprite with teal check & X button)
                            OrnateWordInputBar(
                                selectedWord = uiState.selectedWord,
                                canSubmit = uiState.canSubmit && !uiState.isStageCompleted && !uiState.isTimeUp,
                                canClearOrBackspace = uiState.canBackspace && !uiState.isStageCompleted && !uiState.isTimeUp,
                                onSubmit = { viewModel.onEvent(GameUiEvent.SubmitTapped) },
                                onBackspace = { viewModel.onEvent(GameUiEvent.BackspaceTapped) },
                                onClearAll = { viewModel.onEvent(GameUiEvent.ClearTapped) }
                            )

                            // 5. Bottom Play Deck: Stopwatch | Dynamic Wooden Letter Wheel | Hint Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Right side in RTL (start) -> Hint Button
                                OrnateHintSpriteButton(
                                    enabled = !uiState.isStageCompleted && !uiState.specialWordFound && !uiState.isTimeUp,
                                    onClick = { viewModel.onEvent(GameUiEvent.HintTapped) },
                                    modifier = Modifier.padding(top = 6.dp)
                                )

                                // Center -> Dynamic Persian Wooden Letter Wheel (NO numbers!)
                                PersianLetterWheel(
                                    letters = uiState.availableLetters,
                                    enabled = !uiState.isStageCompleted && !uiState.isTimeUp,
                                    onLetterClick = { letterId ->
                                        viewModel.onEvent(GameUiEvent.LetterTapped(letterId))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                )

                                // Left side in RTL (end) -> Ornate Stopwatch
                                OrnateStopwatchBadge(
                                    seconds = if (uiState.gameMode == GameMode.TIMED) uiState.remainingSeconds else uiState.elapsedSeconds,
                                    isCountdown = uiState.gameMode == GameMode.TIMED,
                                    isLowTime = uiState.gameMode == GameMode.TIMED && uiState.remainingSeconds <= 15,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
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
                    drawableRes = R.drawable.ui_btn_sound,
                    contentDescription = stringResource(
                        if (soundEnabled) R.string.sound_button_on_description
                        else R.string.sound_button_off_description
                    ),
                    visualSize = 38.dp,
                    isMuted = !soundEnabled,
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
                .height(68.dp),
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
    seconds: Int,
    isCountdown: Boolean,
    isLowTime: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 68.dp, height = 88.dp),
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
                text = PersianDigits.formatTimer(seconds),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                ),
                color = if (isLowTime) CrimsonDeep else InkDarkBrown,
                maxLines = 1
            )
            Text(
                text = stringResource(
                    if (isCountdown) R.string.timer_label_seconds else R.string.timer_label_elapsed
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                ),
                color = if (isLowTime) CrimsonMid else InkWarmMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OrnateHintSpriteButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag("hint_button")
            .size(width = 68.dp, height = 74.dp)
            .clip(CircleShape)
            .alpha(if (enabled) 1f else 0.55f)
            .clickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = GoldHighlight)
            )
            .semantics {
                contentDescription = "راهنما"
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_hint_button),
            contentDescription = stringResource(R.string.hint_button_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = stringResource(R.string.hint_button_label),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            ),
            color = GoldHighlight,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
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
