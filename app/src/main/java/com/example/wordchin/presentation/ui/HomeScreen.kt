package com.example.wordchin.presentation.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.R
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.LapisMid
import com.example.ui.theme.NightBgMid
import com.example.ui.theme.NightWarmAmberFilter
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.WalnutDark
import com.example.wordchin.presentation.GameMode
import com.example.wordchin.presentation.GameUiState
import com.example.wordchin.presentation.ui.components.PersianBackground
import com.example.wordchin.presentation.ui.components.PersianDigits
import com.example.wordchin.presentation.ui.theme.NightBackdropRegistry

/**
 * First / Home Screen displaying the user's exact background (including original 'راز کلمات' title),
 * pre-labeled ornate mode cards with tactile press shadow effects, avatar, counters, and dock buttons.
 */
@Composable
fun HomeScreen(
    uiState: GameUiState,
    isNightMode: Boolean = false,
    warmFilterEnabled: Boolean = true,
    onStartMode: (GameMode) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWordBank: () -> Unit = {},
    onRefreshStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStatsDialog by remember { mutableStateOf(false) }
    var showDictionaryDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    val homeBgRes = if (isNightMode && NightBackdropRegistry.NIGHT_HOME_BACKGROUND != null) {
        NightBackdropRegistry.NIGHT_HOME_BACKGROUND
    } else {
        R.drawable.home_background
    }

    PersianBackground(
        isNightMode = isNightMode,
        nightBackgroundRes = NightBackdropRegistry.NIGHT_HOME_BACKGROUND,
        modifier = modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = maxWidth / maxHeight
            val artRatio = 9f / 16f
            val canvasModifier = if (containerRatio > 0.65f) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(artRatio)
            } else {
                Modifier.fillMaxSize()
            }

            BoxWithConstraints(modifier = canvasModifier) {
                val screenW = maxWidth
                val screenH = maxHeight

                // 1. Original Home Background (or registered night background when provided)
                Image(
                    painter = painterResource(id = homeBgRes),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                if (isNightMode && NightBackdropRegistry.NIGHT_HOME_BACKGROUND == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightBgMid.copy(alpha = 0.42f))
                    )
                }
                if (isNightMode && warmFilterEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightWarmAmberFilter.copy(alpha = 0.05f))
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // 2. Top-Left Avatar Sprite snapped into scalloped gold frame
                    val avatarSize = screenW * 0.21f
                    HomePressShadowAvatar(
                        onClick = {
                            onRefreshStats()
                            showStatsDialog = true
                        },
                        modifier = Modifier
                            .offset(
                                x = screenW * 0.114f - avatarSize / 2f,
                                y = screenH * 0.066f - avatarSize / 2f
                            )
                            .size(avatarSize)
                    )

                    // 3. Top Coin Bar Value (live coins overlaid inside baked brown slot)
                    Box(
                        modifier = Modifier
                            .offset(x = screenW * 0.422f, y = screenH * 0.036f)
                            .width(screenW * 0.165f)
                            .height(screenH * 0.038f)
                            .clickable {
                                onRefreshStats()
                                showStatsDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(uiState.totalScore, useGrouping = true),
                            style = TextStyle(
                                fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = (screenW.value * 0.041f).coerceIn(12f, 18f).sp,
                                color = Color.White,
                                shadow = Shadow(
                                    color = WalnutDark,
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 3f
                                )
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }

                    // 4. Top Gem Bar Value (real discovered words count)
                    Box(
                        modifier = Modifier
                            .offset(x = screenW * 0.742f, y = screenH * 0.036f)
                            .width(screenW * 0.160f)
                            .height(screenH * 0.038f)
                            .clickable {
                                onRefreshStats()
                                showDictionaryDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PersianDigits.format(uiState.discoveredWordsCount, useGrouping = true),
                            style = TextStyle(
                                fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = (screenW.value * 0.041f).coerceIn(12f, 18f).sp,
                                color = Color.White,
                                shadow = Shadow(
                                    color = WalnutDark,
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 3f
                                )
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }

                    // 5. 2×2 Pre-Labeled Mode Cards matching exact sprite aspect ratios
                    val gridHorizontalPad = screenW * 0.052f
                    val cardGapX = screenW * 0.036f
                    val cardGapY = screenH * 0.025f
                    val cardW = (screenW - gridHorizontalPad * 2f - cardGapX) / 2f
                    val cardH = cardW * 0.877f
                    val row1Y = screenH * 0.420f
                    val row2Y = row1Y + cardH + cardGapY

                    // Top-Left: بی‌نهایت (520x456)
                    HomeSpriteModeCard(
                        drawableRes = R.drawable.home_card_infinite,
                        contentDescription = stringResource(R.string.mode_infinite),
                        tag = "mode_infinite_card",
                        topBodyOffsetFraction = 0f,
                        onClick = { onStartMode(GameMode.INFINITE) },
                        modifier = Modifier
                            .offset(x = gridHorizontalPad, y = row1Y)
                            .width(cardW)
                            .height(cardH)
                    )

                    // Top-Right: دوئل (520x469 -> swords extend 2.8% above frame)
                    val duelExtraTop = cardW * 0.025f
                    HomeSpriteModeCard(
                        drawableRes = R.drawable.home_card_duel,
                        contentDescription = stringResource(R.string.mode_duel),
                        tag = "mode_duel_card",
                        topBodyOffsetFraction = duelExtraTop / (cardH + duelExtraTop),
                        onClick = { onStartMode(GameMode.DUEL) },
                        modifier = Modifier
                            .offset(x = gridHorizontalPad + cardW + cardGapX, y = row1Y - duelExtraTop)
                            .width(cardW)
                            .height(cardH + duelExtraTop)
                    )

                    // Bottom-Left: زماندار (520x474 -> stopwatch ring extends 3.5% above frame)
                    val timedExtraTop = cardW * 0.035f
                    HomeSpriteModeCard(
                        drawableRes = R.drawable.home_card_timed,
                        contentDescription = stringResource(R.string.mode_timed),
                        tag = "mode_timed_card",
                        topBodyOffsetFraction = timedExtraTop / (cardH + timedExtraTop),
                        onClick = { onStartMode(GameMode.TIMED) },
                        modifier = Modifier
                            .offset(x = gridHorizontalPad, y = row2Y - timedExtraTop)
                            .width(cardW)
                            .height(cardH + timedExtraTop)
                    )

                    // Bottom-Right: تنظیمات (520x456)
                    HomeSpriteModeCard(
                        drawableRes = R.drawable.home_card_settings,
                        contentDescription = stringResource(R.string.mode_settings),
                        tag = "mode_settings_card",
                        topBodyOffsetFraction = 0f,
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .offset(x = gridHorizontalPad + cardW + cardGapX, y = row2Y)
                            .width(cardW)
                            .height(cardH)
                    )

                    // 6. Bottom 3 Ornate Dock Sprite Buttons snapped into background slots
                    val dockSize = (screenW * 0.125f).coerceAtLeast(48.dp)
                    val dockCenterY = screenH * 0.955f

                    HomeDockSpriteButton(
                        drawableRes = R.drawable.home_dock_group,
                        contentDescription = stringResource(R.string.home_dictionary_description),
                        tag = "home_dictionary_button",
                        onClick = {
                            onRefreshStats()
                            showDictionaryDialog = true
                        },
                        modifier = Modifier
                            .offset(
                                x = screenW * 0.364f - dockSize / 2f,
                                y = dockCenterY - dockSize / 2f
                            )
                            .size(dockSize)
                    )

                    HomeDockSpriteButton(
                        drawableRes = R.drawable.home_dock_trophy,
                        contentDescription = stringResource(R.string.home_stats_description),
                        tag = "home_stats_button",
                        onClick = {
                            onRefreshStats()
                            showStatsDialog = true
                        },
                        modifier = Modifier
                            .offset(
                                x = screenW * 0.500f - dockSize / 2f,
                                y = dockCenterY - dockSize / 2f
                            )
                            .size(dockSize)
                    )

                    HomeDockSpriteButton(
                        drawableRes = R.drawable.home_dock_gift,
                        contentDescription = stringResource(R.string.home_licenses_description),
                        tag = "home_licenses_button",
                        onClick = { showLicensesDialog = true },
                        modifier = Modifier
                            .offset(
                                x = screenW * 0.636f - dockSize / 2f,
                                y = dockCenterY - dockSize / 2f
                            )
                            .size(dockSize)
                    )
                }
            }
        }
    }

    if (showStatsDialog) {
        StatsSummaryDialog(
            title = stringResource(R.string.stats_dialog_title),
            rows = listOf(
                stringResource(R.string.stats_completed_stages) to PersianDigits.format(uiState.completedStagesCount),
                stringResource(R.string.stats_total_coins) to PersianDigits.format(uiState.totalScore, useGrouping = true),
                stringResource(R.string.stats_discovered_words) to PersianDigits.format(uiState.discoveredWordsCount)
            ),
            icon = Icons.Rounded.EmojiEvents,
            onDismiss = { showStatsDialog = false }
        )
    }

    if (showDictionaryDialog) {
        StatsSummaryDialog(
            title = stringResource(R.string.dictionary_dialog_title),
            rows = listOf(
                stringResource(R.string.dictionary_special_bonus_words) to PersianDigits.format(uiState.totalDictionarySize, useGrouping = true),
                stringResource(R.string.dictionary_reference_words) to PersianDigits.format(uiState.referenceDictionarySize, useGrouping = true),
                stringResource(R.string.dictionary_pending_words) to PersianDigits.format(uiState.pendingWordBankSize, useGrouping = true),
                stringResource(R.string.dictionary_discovered_words) to PersianDigits.format(uiState.discoveredWordsCount, useGrouping = true)
            ),
            icon = Icons.Rounded.MenuBook,
            primaryActionLabel = stringResource(R.string.manage_word_bank_button),
            onPrimaryAction = {
                showDictionaryDialog = false
                onOpenWordBank()
            },
            onDismiss = { showDictionaryDialog = false }
        )
    }

    if (showLicensesDialog) {
        OpenSourceLicensesDialog(onDismiss = { showLicensesDialog = false })
    }
}

@Composable
private fun HomePressShadowAvatar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "avatar_scale"
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.28f else 0f,
        animationSpec = tween(durationMillis = 100),
        label = "avatar_shadow"
    )

    Box(
        modifier = modifier
            .testTag("home_profile_button")
            .scale(scale)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics { contentDescription = "نشان بازیکن" },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.home_avatar),
            contentDescription = stringResource(R.string.player_profile_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        if (shadowAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = shadowAlpha), CircleShape)
            )
        }
    }
}

/**
 * Displays a pre-labeled ornate card sprite with a clean tactile shadow + slight press-in effect on click.
 */
@Composable
private fun HomeSpriteModeCard(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    tag: String,
    topBodyOffsetFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "card_scale"
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.30f else 0f,
        animationSpec = tween(durationMillis = 100),
        label = "card_shadow"
    )
    val frameShape = RoundedCornerShape(18.dp)

    BoxWithConstraints(
        modifier = modifier
            .testTag(tag)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        // Pre-labeled card artwork
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Tactile pressed shadow overlay aligned cleanly over the card body (keeps protruding swords/ring sharp)
        if (shadowAlpha > 0f) {
            val topPad = maxHeight * topBodyOffsetFraction
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPad, start = 2.dp, end = 2.dp, bottom = 2.dp)
                    .clip(frameShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = shadowAlpha * 0.85f),
                                Color.Black.copy(alpha = shadowAlpha * 1.1f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun HomeDockSpriteButton(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "dock_scale"
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.30f else 0f,
        animationSpec = tween(durationMillis = 100),
        label = "dock_shadow"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .testTag(tag)
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        if (shadowAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = shadowAlpha), shape)
            )
        }
    }
}

@Composable
private fun StatsSummaryDialog(
    title: String,
    rows: List<Pair<String, String>>,
    icon: ImageVector,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 420.dp),
                shape = RoundedCornerShape(24.dp),
                color = ParchmentInner,
                border = BorderStroke(2.5.dp, GoldRich),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = LapisMid,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = LapisDeep
                        )
                    }

                    HorizontalDivider(color = GoldRich.copy(alpha = 0.4f))

                    rows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .border(1.dp, GoldRich.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = InkDarkBrown
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = LapisMid,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    if (primaryActionLabel != null && onPrimaryAction != null) {
                        Button(
                            onClick = onPrimaryAction,
                            modifier = Modifier
                                .testTag("dictionary_manage_words_button")
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldRich)
                        ) {
                            Text(
                                text = primaryActionLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkDarkBrown
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LapisMid)
                    ) {
                        Text(
                            text = stringResource(R.string.close_button),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldHighlight
                        )
                    }
                }
            }
        }
    }
}
