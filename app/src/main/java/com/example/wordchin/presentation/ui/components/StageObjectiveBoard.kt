package com.example.wordchin.presentation.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.InkWarmMuted
import com.example.ui.theme.LapisBorderDark
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.LapisLight
import com.example.ui.theme.LapisMid
import com.example.ui.theme.NightCardBorder
import com.example.ui.theme.NightCardSurface
import com.example.ui.theme.NightTextMuted
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.WordRole

/**
 * Ornate Persian lapis-and-parchment Objective Board.
 *
 * Rules enforced:
 * - Never reveals the letter count of Special or Bonus words prior to discovery.
 * - Special and Bonus words appear only after being discovered by the player.
 * - Revealed hint letters for the Special word appear as standalone chips (no blank slots).
 * - Found words render in a single horizontally scrollable row.
 * - Onboarding/tutorial copy renders only on Stage 1.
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
    onRequestSkipWord: (() -> Unit)? = null,
    onPreviousStage: (() -> Unit)? = null,
    onNextStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgAlpha = foundWordsBoxOpacity.coerceIn(0.15f, 1f)
    val revealedChars1 = revealedSpecialIndices.sorted().mapNotNull { specialWordText.getOrNull(it) }
    val revealedChars2 = revealedSecondSpecialIndices.sorted().mapNotNull { secondSpecialWordText.getOrNull(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Ornate dark-blue gold-rimmed Found Words container with overlapping top pill tab
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            // Background frame respects user's adjustable opacity slider so artwork shines through!
            Image(
                painter = painterResource(id = R.drawable.ui_found_box_frame),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                alpha = bgAlpha,
                modifier = Modifier.fillMaxSize()
            )

            // Tab title stays crisp and readable at full opacity inside the top overlapping tab
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.found_words_ribbon_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    ),
                    color = GoldHighlight,
                    maxLines = 1
                )
            }

            // Inside panel: Found Words rendered cleanly as the 4 colored ornate pills
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 18.dp, top = 38.dp, bottom = 14.dp)
                    .testTag("found_words_row"),
                contentAlignment = Alignment.Center
            ) {
                if (foundWords.isEmpty() && revealedChars1.isEmpty() && revealedChars2.isEmpty()) {
                    Text(
                        text = if (isFirstStage) {
                            stringResource(R.string.no_found_words_hint)
                        } else {
                            stringResource(R.string.no_words_yet)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = GoldHighlight.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        // Show any fallback letter-hint chips neatly if revealed
                        if (revealedChars1.isNotEmpty() || revealedChars2.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                (revealedChars1 + revealedChars2).forEach { ch ->
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(
                                                Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich)),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ch.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                fontSize = 12.sp
                                            ),
                                            color = InkDarkBrown
                                        )
                                    }
                                }
                            }
                        }

                        if (foundWords.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                foundWords.forEachIndexed { idx, found ->
                                    OrnateFoundWordPill(
                                        foundWord = found,
                                        alternateIndex = idx
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact stage navigation buttons below the panel when needed
        if (isStageCompleted || (canGoPreviousStage && onPreviousStage != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canGoPreviousStage && onPreviousStage != null) {
                    PreviousStageButton(
                        onClick = onPreviousStage,
                        modifier = if (isStageCompleted) Modifier.weight(0.95f) else Modifier.fillMaxWidth(0.58f)
                    )
                }
                if (isStageCompleted) {
                    NextStageGoldButton(
                        onClick = onNextStage,
                        modifier = if (canGoPreviousStage && onPreviousStage != null) {
                            Modifier.weight(1.05f)
                        } else {
                            Modifier.fillMaxWidth(0.72f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OrnateFoundWordPill(
    foundWord: FoundWord,
    alternateIndex: Int,
    modifier: Modifier = Modifier
) {
    val (bgRes, textColor, iconVector, iconTint) = when (foundWord.role) {
        WordRole.SPECIAL -> PillStyle(
            bgRes = R.drawable.ui_word_pill_gold,
            textColor = InkDarkBrown,
            icon = Icons.Rounded.Star,
            iconTint = WalnutDark
        )
        WordRole.BONUS -> PillStyle(
            bgRes = R.drawable.ui_word_pill_light_blue,
            textColor = Color.White,
            icon = Icons.Rounded.AutoAwesome,
            iconTint = GoldHighlight
        )
        WordRole.REGULAR -> {
            if (alternateIndex % 2 == 0) {
                PillStyle(
                    bgRes = R.drawable.ui_word_pill_dark_blue,
                    textColor = GoldHighlight,
                    icon = null,
                    iconTint = GoldHighlight
                )
            } else {
                PillStyle(
                    bgRes = R.drawable.ui_word_pill_silver,
                    textColor = InkDarkBrown,
                    icon = null,
                    iconTint = InkDarkBrown
                )
            }
        }
    }

    Box(
        modifier = modifier
            .widthIn(min = 84.dp)
            .height(38.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (iconVector != null) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = foundWord.word,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private data class PillStyle(
    val bgRes: Int,
    val textColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector?,
    val iconTint: Color
)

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
                .shadow(3.dp, RoundedCornerShape(14.dp), ambientColor = LapisBorderDark)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(TurquoiseMid, TurquoiseDeep)))
                .border(
                    width = 1.4.dp,
                    color = GoldHighlight.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = GoldHighlight,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.previous_stage_button),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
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
            .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = GoldShadow)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich)))
            .border(
                width = 2.dp,
                color = WalnutDark.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.next_stage_button),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp
                ),
                color = InkDarkBrown,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = InkDarkBrown,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
