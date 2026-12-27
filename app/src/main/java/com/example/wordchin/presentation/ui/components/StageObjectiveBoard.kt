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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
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
 * Ornate Persian lapis-and-parchment Objective Board matching the gameplay mockup.
 *
 * Displays:
 * - Floating lapis header plaque («هدف مرحله»)
 * - Gold Special Word tiles (blank until hinted or discovered)
 * - Teal Bonus Word tiles (blank until discovered)
 * - Inner parchment «کلمات پیدا شده» section with role-specific sprite banners
 * - Golden «صعود به مرحله بعد» button once completed
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StageObjectiveBoard(
    specialWordLength: Int,
    specialWordText: String,
    specialWordFound: Boolean,
    revealedSpecialIndices: Set<Int>,
    bonusWordLength: Int,
    bonusWordText: String,
    bonusWordFound: Boolean,
    foundWords: List<FoundWord>,
    isStageCompleted: Boolean,
    onNextStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        // Main Outer Board Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = LapisBorderDark)
                .clip(RoundedCornerShape(22.dp))
                .background(ParchmentInner)
                .border(
                    width = 2.5.dp,
                    brush = Brush.verticalGradient(listOf(GoldBright, ParchmentBorder, GoldShadow)),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            // Top Lapis Blue Objective Zone (Special + Bonus letter tiles)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(LapisLight, LapisMid, LapisDeep))
                    )
                    .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Special Word Column (Gold)
                    Column(
                        modifier = Modifier.weight(1.25f),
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
                        Row(
                            modifier = Modifier
                                .shadow(4.dp, RoundedCornerShape(10.dp), ambientColor = GoldHighlight)
                                .border(
                                    width = 1.5.dp,
                                    color = GoldHighlight.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .background(GoldShadow.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val count = specialWordLength.coerceIn(1, 8)
                            val tileSize = if (count >= 6) 28.dp else 32.dp
                            for (i in 0 until count) {
                                val char = if (specialWordFound || revealedSpecialIndices.contains(i)) {
                                    specialWordText.getOrNull(i)
                                } else {
                                    null
                                }
                                ObjectiveLetterTile(
                                    letter = char,
                                    isSpecial = true,
                                    isHighlighted = specialWordFound || revealedSpecialIndices.contains(i),
                                    tileSize = tileSize
                                )
                            }
                        }
                    }

                    // Bonus Word Column (Teal)
                    if (bonusWordLength > 0) {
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
                            Row(
                                modifier = Modifier
                                    .border(
                                        width = 1.2.dp,
                                        color = TurquoiseLight.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .background(TurquoiseDeep.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val count = bonusWordLength.coerceIn(1, 7)
                                val tileSize = if (count >= 5) 26.dp else 30.dp
                                for (i in 0 until count) {
                                    val char = if (bonusWordFound) bonusWordText.getOrNull(i) else null
                                    ObjectiveLetterTile(
                                        letter = char,
                                        isSpecial = false,
                                        isHighlighted = bonusWordFound,
                                        tileSize = tileSize
                                    )
                                }
                            }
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

            // Bottom Cream Parchment Zone («کلمات پیدا شده»)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Ribbon Header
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
                    Text(
                        text = stringResource(R.string.no_found_words_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkWarmMuted.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val specialAndBonus = foundWords.filter { it.role == WordRole.SPECIAL || it.role == WordRole.BONUS }
                    val regulars = foundWords.filter { it.role == WordRole.REGULAR }

                    if (specialAndBonus.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            specialAndBonus.forEach { found ->
                                SpecialOrBonusBanner(
                                    foundWord = found,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (regulars.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            regulars.forEach { found ->
                                RegularWordBanner(foundWord = found)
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
private fun ObjectiveLetterTile(
    letter: Char?,
    isSpecial: Boolean,
    isHighlighted: Boolean,
    tileSize: androidx.compose.ui.unit.Dp
) {
    val bgBrush = if (isSpecial) {
        Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich))
    } else {
        Brush.verticalGradient(listOf(TurquoiseLight, TurquoiseMid, TurquoiseDeep))
    }
    val borderColor = if (isSpecial) {
        if (isHighlighted) Color.White else GoldRich
    } else {
        if (isHighlighted) TurquoiseGlow else TurquoiseDeep
    }

    Box(
        modifier = Modifier
            .size(tileSize)
            .shadow(if (isHighlighted) 3.dp else 1.dp, RoundedCornerShape(7.dp))
            .background(bgBrush, RoundedCornerShape(7.dp))
            .border(1.4.dp, borderColor, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (letter != null) {
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                ),
                color = if (isSpecial) InkDarkBrown else Color.White
            )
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
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = if (isSpecial) Icons.Rounded.Star else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isSpecial) WalnutDark else GoldHighlight,
                modifier = Modifier.size(16.dp)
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
