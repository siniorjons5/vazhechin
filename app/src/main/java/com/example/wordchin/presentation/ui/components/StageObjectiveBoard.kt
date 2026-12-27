package com.example.wordchin.presentation.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
@Composable
fun StageObjectiveBoard(
    specialWordText: String,
    specialWordFound: Boolean,
    revealedSpecialIndices: Set<Int>,
    bonusWordText: String,
    bonusWordFound: Boolean,
    hasBonusWord: Boolean,
    foundWords: List<FoundWord>,
    isStageCompleted: Boolean,
    isFirstStage: Boolean,
    isNightMode: Boolean = false,
    onNextStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardSurface = if (isNightMode) NightCardSurface else ParchmentInner
    val outerBorderBrush = if (isNightMode) {
        Brush.verticalGradient(listOf(GoldRich.copy(alpha = 0.7f), NightCardBorder, GoldShadow))
    } else {
        Brush.verticalGradient(listOf(GoldBright, ParchmentBorder, GoldShadow))
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = LapisBorderDark)
                .clip(RoundedCornerShape(22.dp))
                .background(cardSurface)
                .border(
                    width = 2.5.dp,
                    brush = outerBorderBrush,
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // Top Lapis Blue Objective Zone (Mystery plaques — NO letter counts!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(LapisLight, LapisMid, LapisDeep))
                    )
                    .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Special Word Column (Gold)
                    Column(
                        modifier = Modifier.weight(1.15f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.special_word_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = GoldHighlight,
                            maxLines = 1
                        )
                        val revealedChars = revealedSpecialIndices
                            .sorted()
                            .mapNotNull { specialWordText.getOrNull(it) }

                        MysteryObjectivePlaque(
                            isSpecial = true,
                            isFound = specialWordFound,
                            revealedWord = specialWordText,
                            hintChars = revealedChars,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Bonus Word Column (Teal)
                    if (hasBonusWord) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.bonus_word_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = TurquoiseGlow.copy(alpha = 0.92f),
                                maxLines = 1
                            )
                            MysteryObjectivePlaque(
                                isSpecial = false,
                                isFound = bonusWordFound,
                                revealedWord = bonusWordText,
                                hintChars = emptyList(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Gold Divider Line between lapis objective area and parchment found words
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Brush.horizontalGradient(listOf(GoldShadow, GoldHighlight, GoldShadow)))
            )

            // Bottom Cream Parchment Zone («کلمات پیدا شده» — single scrollable row)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_ribbon_found),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = stringResource(R.string.found_words_ribbon_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        ),
                        color = InkDarkBrown
                    )
                }

                if (foundWords.isEmpty()) {
                    if (isFirstStage) {
                        Text(
                            text = stringResource(R.string.no_found_words_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = (if (isNightMode) NightTextMuted else InkWarmMuted).copy(alpha = 0.82f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                } else {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("found_words_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(
                            items = foundWords,
                            key = { "${it.role.name}_${it.word}" }
                        ) { found ->
                            when (found.role) {
                                WordRole.SPECIAL, WordRole.BONUS -> {
                                    SpecialOrBonusBanner(foundWord = found)
                                }
                                WordRole.REGULAR -> {
                                    RegularWordBanner(foundWord = found)
                                }
                            }
                        }
                    }
                }

                if (isStageCompleted) {
                    Spacer(modifier = Modifier.height(2.dp))
                    NextStageGoldButton(
                        onClick = onNextStage,
                        modifier = Modifier.fillMaxWidth(0.76f)
                    )
                }
            }
        }

        // Floating Header Plaque overlapping top border
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(min = 148.dp)
                .height(36.dp)
                .shadow(4.dp, RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(LapisLight, LapisMid, LapisDeep)),
                    RoundedCornerShape(18.dp)
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.stage_objective_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                ),
                color = GoldHighlight
            )
        }
    }
}

@Composable
private fun MysteryObjectivePlaque(
    isSpecial: Boolean,
    isFound: Boolean,
    revealedWord: String,
    hintChars: List<Char>,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (isSpecial) {
        if (isFound) {
            Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich))
        } else {
            Brush.verticalGradient(listOf(GoldShadow.copy(alpha = 0.55f), WalnutDark.copy(alpha = 0.65f)))
        }
    } else {
        if (isFound) {
            Brush.verticalGradient(listOf(TurquoiseLight, TurquoiseMid, TurquoiseDeep))
        } else {
            Brush.verticalGradient(listOf(TurquoiseDeep.copy(alpha = 0.65f), LapisDeep.copy(alpha = 0.72f)))
        }
    }
    val borderColor = if (isSpecial) {
        if (isFound) Color.White else GoldHighlight.copy(alpha = 0.85f)
    } else {
        if (isFound) TurquoiseGlow else TurquoiseLight.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .shadow(if (isFound) 4.dp else 2.dp, RoundedCornerShape(12.dp))
            .background(bgBrush, RoundedCornerShape(12.dp))
            .border(width = 1.5.dp, color = borderColor, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isFound -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isSpecial) Icons.Rounded.Star else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isSpecial) WalnutDark else GoldHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = revealedWord,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        ),
                        color = if (isSpecial) InkDarkBrown else Color.White,
                        maxLines = 1
                    )
                }
            }
            hintChars.isNotEmpty() -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = GoldHighlight,
                        modifier = Modifier.size(14.dp)
                    )
                    hintChars.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich)),
                                    RoundedCornerShape(7.dp)
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp
                                ),
                                color = InkDarkBrown
                            )
                        }
                    }
                }
            }
            else -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (isSpecial) GoldHighlight else TurquoiseGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.mystery_word_hidden),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = if (isSpecial) GoldHighlight else TurquoiseGlow.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecialOrBonusBanner(
    foundWord: FoundWord,
    modifier: Modifier = Modifier
) {
    val isSpecial = foundWord.role == WordRole.SPECIAL
    val bgRes = if (isSpecial) R.drawable.ui_banner_special else R.drawable.ui_banner_bonus
    val badgeText = stringResource(
        if (isSpecial) R.string.word_badge_special else R.string.word_badge_bonus
    )

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp)),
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
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = if (isSpecial) Icons.Rounded.Star else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isSpecial) WalnutDark else GoldHighlight,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "${foundWord.word} ($badgeText)",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                ),
                color = if (isSpecial) InkDarkBrown else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RegularWordBanner(
    foundWord: FoundWord
) {
    Box(
        modifier = Modifier
            .widthIn(min = 84.dp)
            .height(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_banner_regular),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.word_badge_regular),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                color = InkWarmMuted
            )
            Text(
                text = foundWord.word,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                ),
                color = InkDarkBrown,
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
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.next_stage_button),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                ),
                color = InkDarkBrown
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = InkDarkBrown,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
