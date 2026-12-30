package com.example.wordchin.presentation.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.InkWarmMuted
import com.example.ui.theme.LapisBorderDark
import com.example.ui.theme.NightTextMuted
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.WordRole

private const val BOARD_ASPECT_RATIO = 1212f / 800f

/**
 * Ornate Persian Stage Objective & Found Words card backed by the clean user-supplied
 * ui_objective_board_v2 sprite (with pre-baked "هدف مرحله", "کلمه ویژه (صعود)",
 * "کلمه بونوس", and "کلمات پیدا شده" headers).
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val boardWidth = maxWidth.coerceAtMost(480.dp)
            val boardHeight = (boardWidth / BOARD_ASPECT_RATIO).coerceIn(238.dp, 304.dp)

            val upperZoneTop = boardHeight * 0.205f
            val upperZoneHeight = boardHeight * 0.195f
            val barHeight = (upperZoneHeight * 0.84f).coerceIn(34.dp, 40.dp)
            val lowerZoneTop = boardHeight * 0.565f
            val lowerZoneBottom = boardHeight * 0.025f

            Box(
                modifier = Modifier
                    .width(boardWidth)
                    .height(boardHeight)
                    .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = WalnutDark)
            ) {
                // Ornate two-tone lapis & dark parchment frame (opacity applies only to frame layer)
                Image(
                    painter = painterResource(id = R.drawable.ui_objective_board_v2),
                    contentDescription = stringResource(R.string.stage_objective_title),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(bgAlpha)
                )

                // UPPER BAND (y = 0.205..0.400): Special Word(s) & Bonus Word directly under baked headers
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = upperZoneTop, start = 16.dp, end = 16.dp)
                        .height(upperZoneHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // RTL Start (Right side under "کلمه ویژه (صعود)"): Special Word(s)
                        Box(
                            modifier = Modifier
                                .weight(1.12f)
                                .testTag("objective_special_section"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (secondSpecialWordText.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ObjectiveMysteryOrFoundBar(
                                        wordText = specialWordText,
                                        isFound = specialWordFound,
                                        isSpecial = true,
                                        barHeight = barHeight,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ObjectiveMysteryOrFoundBar(
                                        wordText = secondSpecialWordText,
                                        isFound = secondSpecialWordFound,
                                        isSpecial = true,
                                        barHeight = barHeight,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                ObjectiveMysteryOrFoundBar(
                                    wordText = specialWordText,
                                    isFound = specialWordFound,
                                    isSpecial = true,
                                    barHeight = barHeight,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // RTL End (Left side under "کلمه بونوس"): Bonus Word
                        if (hasBonusWord) {
                            Box(
                                modifier = Modifier
                                    .weight(0.92f)
                                    .testTag("objective_bonus_section"),
                                contentAlignment = Alignment.Center
                            ) {
                                ObjectiveMysteryOrFoundBar(
                                    wordText = bonusWordText,
                                    isFound = bonusWordFound,
                                    isSpecial = false,
                                    barHeight = barHeight,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(0.92f))
                        }
                    }
                }

                // LOWER BAND (y = 0.565..0.975): Single-row Found Words + Hints & Bottom Stage Button
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = lowerZoneTop,
                            bottom = lowerZoneBottom,
                            start = 14.dp,
                            end = 14.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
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
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = if (isNightMode) NightTextMuted else ParchmentInner.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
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
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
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
    barHeight: Dp = 38.dp,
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
            .height(barHeight)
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
        color = GoldHighlight.copy(alpha = 0.88f),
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
