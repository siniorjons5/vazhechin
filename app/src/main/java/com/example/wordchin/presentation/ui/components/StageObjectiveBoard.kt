package com.example.wordchin.presentation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.InkWarmMuted
import com.example.ui.theme.LapisBorderDark
import com.example.ui.theme.NightCardBorder
import com.example.ui.theme.NightCardSurface
import com.example.ui.theme.NightTextMuted
import com.example.ui.theme.NightTextPrimary
import com.example.ui.theme.ObjectiveLapisBottom
import com.example.ui.theme.ObjectiveLapisTop
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.ParchmentTop
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.WordRole

/**
 * Unified two-tone Persian Stage Objective & Found Words card matching the ornate mockup.
 *
 * Rules strictly enforced:
 * - Never reveals the letter count of Special or Bonus words prior to discovery.
 * - Special and Bonus words appear ONLY in the top dark-blue "هدف مرحله" panel once discovered
 *   (and are excluded from the lower "کلمات پیدا شده" section).
 * - Hint reveals (sequential JSON clues and fallback revealed letters) render INSIDE the
 *   "کلمات پیدا شده" parchment section.
 * - Until the special word is found, displays the Previous Stage button (when stage > 1).
 *   Once the special word is found, swaps cleanly to the Next Stage button ("صعود به مرحله بعد").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StageObjectiveBoard(
    specialWordText: String,
    specialWordFound: Boolean,
    revealedSpecialIndices: Set<Int>,
    secondSpecialWordText: String = "",
    secondSpecialWordFound: Boolean = false,
    revealedSecondSpecialIndices: Set<Int> = emptySet(),
    bonusWordText: String,
    bonusWordFound: Boolean,
    hasBonusWord: Boolean,
    foundWords: List<FoundWord>,
    isStageCompleted: Boolean,
    isFirstStage: Boolean,
    isNightMode: Boolean = false,
    canGoPreviousStage: Boolean = false,
    foundWordsBoxOpacity: Float = 0.85f,
    skipWordCostCoins: Long = 0L,
    revealedClues: List<String> = emptyList(),
    revealedSecondClues: List<String> = emptyList(),
    onRequestSkipWord: (() -> Unit)? = null,
    onPreviousStage: (() -> Unit)? = null,
    onNextStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgAlpha = foundWordsBoxOpacity.coerceIn(0.15f, 1f)
    val regularFoundWords = remember(foundWords) {
        foundWords.filter { it.role == WordRole.REGULAR }
    }
    val revealedChars1 = remember(revealedSpecialIndices, specialWordText) {
        revealedSpecialIndices.sorted().mapNotNull { specialWordText.getOrNull(it) }
    }
    val revealedChars2 = remember(revealedSecondSpecialIndices, secondSpecialWordText) {
        revealedSecondSpecialIndices.sorted().mapNotNull { secondSpecialWordText.getOrNull(it) }
    }
    val hasAnyHintItems = revealedClues.isNotEmpty() ||
        revealedSecondClues.isNotEmpty() ||
        revealedChars1.isNotEmpty() ||
        revealedChars2.isNotEmpty()

    val cardShape = RoundedCornerShape(16.dp)
    val lowerCardBg = if (isNightMode) {
        NightCardSurface.copy(alpha = bgAlpha)
    } else {
        ParchmentInner.copy(alpha = bgAlpha)
    }
    val lowerCardBgBrush = if (isNightMode) {
        Brush.verticalGradient(
            listOf(
                NightCardSurface.copy(alpha = bgAlpha),
                NightCardSurface.copy(alpha = (bgAlpha * 0.94f).coerceIn(0.12f, 1f))
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                ParchmentTop.copy(alpha = bgAlpha),
                ParchmentMid.copy(alpha = bgAlpha)
            )
        )
    }
    val borderBrush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow))

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            // Top ornate protruding "هدف مرحله" crest
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-13).dp)
                    .zIndex(5f)
                    .widthIn(min = 148.dp, max = 188.dp)
                    .height(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ui_objective_top_crest),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = stringResource(R.string.stage_objective_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    ),
                    color = GoldHighlight,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Unified Gold-Framed Two-Section Board
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, cardShape, ambientColor = WalnutDark)
                    .clip(cardShape)
                    .border(2.dp, borderBrush, cardShape)
            ) {
                // UPPER SECTION: Deep Lapis Blue Stage Objective Panel (Special + Bonus)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObjectiveLapisTop.copy(alpha = (bgAlpha + 0.10f).coerceIn(0.25f, 1f)),
                                    ObjectiveLapisBottom.copy(alpha = (bgAlpha + 0.10f).coerceIn(0.25f, 1f))
                                )
                            )
                        )
                ) {
                    // Ornate corner arabesques matching the sprite sheet
                    Image(
                        painter = painterResource(id = R.drawable.ui_corner_arabesque_tl),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alpha = (bgAlpha + 0.10f).coerceIn(0.25f, 1f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(38.dp)
                            .graphicsLayer { scaleX = -1f }
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ui_corner_arabesque_tl),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alpha = (bgAlpha + 0.10f).coerceIn(0.25f, 1f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(38.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // RTL Start (Right side): Special Word(s) — zero letter count revealed!
                        Column(
                            modifier = Modifier
                                .weight(if (hasBonusWord) 1.15f else 1f)
                                .testTag("objective_special_section"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.special_word_title),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp
                                ),
                                color = GoldHighlight,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (secondSpecialWordText.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ObjectiveMysteryOrFoundBar(
                                        wordText = specialWordText,
                                        isFound = specialWordFound,
                                        isSpecial = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ObjectiveMysteryOrFoundBar(
                                        wordText = secondSpecialWordText,
                                        isFound = secondSpecialWordFound,
                                        isSpecial = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                ObjectiveMysteryOrFoundBar(
                                    wordText = specialWordText,
                                    isFound = specialWordFound,
                                    isSpecial = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // RTL End (Left side): Bonus Word — zero letter count revealed!
                        if (hasBonusWord) {
                            Column(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("objective_bonus_section"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.bonus_word_title),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = TurquoiseGlow,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                ObjectiveMysteryOrFoundBar(
                                    wordText = bonusWordText,
                                    isFound = bonusWordFound,
                                    isSpecial = false,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Gold hairline divider between blue Objective and parchment Found Words
                HorizontalDivider(thickness = 1.5.dp, color = GoldRich.copy(alpha = 0.85f))

                // LOWER SECTION: Warm Parchment Found Words + Revealed Hints + Stage Action
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(lowerCardBgBrush)
                        .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Ornate Parchment Header Strip: "کلمات پیدا شده"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = (if (isNightMode) NightCardBorder else GoldRich).copy(alpha = 0.55f)
                        )
                        Box(
                            modifier = Modifier
                                .widthIn(min = 132.dp, max = 166.dp)
                                .height(25.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_found_ribbon_scroll),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = stringResource(R.string.found_words_ribbon_title),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                ),
                                color = InkDarkBrown,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = (if (isNightMode) NightCardBorder else GoldRich).copy(alpha = 0.55f)
                        )
                    }

                    // Found Regular Words + Revealed Hints/Clues INSIDE this same section
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp, max = 88.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("found_words_row"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (regularFoundWords.isEmpty() && !hasAnyHintItems) {
                            Text(
                                text = if (isFirstStage) {
                                    stringResource(R.string.no_found_words_hint)
                                } else {
                                    stringResource(R.string.no_words_yet)
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp
                                ),
                                color = if (isNightMode) NightTextMuted else InkWarmMuted,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // 1. Hint Clues & Revealed Letters inside "کلمات پیدا شده"
                                revealedClues.forEachIndexed { idx, clue ->
                                    HintCluePill(
                                        label = "${stringResource(R.string.hint_clue_prefix)} ${PersianDigits.format(idx + 1)}: $clue",
                                        modifier = Modifier.testTag("hint_clue_pill_$idx")
                                    )
                                }
                                revealedSecondClues.forEachIndexed { idx, clue ->
                                    HintCluePill(
                                        label = "${stringResource(R.string.hint_clue_prefix)} دوم ${PersianDigits.format(idx + 1)}: $clue",
                                        modifier = Modifier.testTag("hint_second_clue_pill_$idx")
                                    )
                                }
                                (revealedChars1 + revealedChars2).forEachIndexed { idx, ch ->
                                    HintCluePill(
                                        label = "${stringResource(R.string.hint_clue_prefix)}: $ch",
                                        modifier = Modifier.testTag("hint_letter_pill_$idx")
                                    )
                                }

                                // 2. ONLY REGULAR words here (Bonus & Special are excluded!)
                                regularFoundWords.forEach { found ->
                                    OrnateRegularWordPill(word = found.word)
                                }
                            }
                        }
                    }

                    // Bottom Action Slot:
                    // - Special key found -> "صعود به مرحله بعد" (Next Stage)
                    // - Special key NOT found & stage > 1 -> "برگشت به مرحله قبل" (Previous Stage)
                    if (isStageCompleted) {
                        NextStageGoldButton(
                            onClick = onNextStage,
                            modifier = Modifier.fillMaxWidth(0.76f)
                        )
                    } else if (canGoPreviousStage && onPreviousStage != null) {
                        PreviousStageButton(
                            onClick = onPreviousStage,
                            modifier = Modifier.fillMaxWidth(0.68f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Mystery-until-found bar for Special (gold + star) and Bonus (teal + sparkles) words.
 * Never displays character count or blank letter slots prior to discovery.
 */
@Composable
private fun ObjectiveMysteryOrFoundBar(
    wordText: String,
    isFound: Boolean,
    isSpecial: Boolean,
    modifier: Modifier = Modifier
) {
    val bgRes = if (isSpecial) R.drawable.ui_pill_special_gold_star else R.drawable.ui_pill_bonus_teal_sparkle
    val textColor = if (isSpecial) InkDarkBrown else Color.White
    val hiddenLabel = if (isSpecial) {
        stringResource(R.string.mystery_word_locked)
    } else {
        stringResource(R.string.mystery_bonus_locked)
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .alpha(if (isFound) 1f else 0.72f)
            .testTag(if (isSpecial) "objective_special_bar" else "objective_bonus_bar"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        if (isFound) {
            Text(
                text = wordText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = if (wordText.length > 7) 13.sp else 15.sp
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = hiddenLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    ),
                    color = textColor.copy(alpha = 0.90f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrnateRegularWordPill(
    word: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .widthIn(min = 78.dp)
            .height(31.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_pill_cream_word),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.word_badge_regular),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                ),
                color = InkWarmMuted,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = word,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                ),
                color = InkDarkBrown,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HintCluePill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(30.dp),
        shape = RoundedCornerShape(10.dp),
        color = GoldHighlight.copy(alpha = 0.78f),
        border = BorderStroke(1.2.dp, GoldRich),
        shadowElevation = 2.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = WalnutDark,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                ),
                color = InkDarkBrown,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun PreviousStageButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag("previous_stage_button")
            .height(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .shadow(3.dp, RoundedCornerShape(12.dp), ambientColor = LapisBorderDark)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(TurquoiseMid, TurquoiseDeep)))
                .border(
                    width = 1.4.dp,
                    color = GoldHighlight.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = GoldHighlight,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.previous_stage_button),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NextStageGoldButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag("next_stage_button")
            .height(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(39.dp)
                .shadow(5.dp, RoundedCornerShape(12.dp), ambientColor = GoldShadow),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_next_stage_arrow_pill),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = stringResource(R.string.next_stage_button),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 13.5.sp
                ),
                color = InkDarkBrown,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 34.dp, end = 16.dp)
            )
        }
    }
}
