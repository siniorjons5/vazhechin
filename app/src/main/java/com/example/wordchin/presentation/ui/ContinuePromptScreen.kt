package com.example.wordchin.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.ParchmentInner
import com.example.wordchin.presentation.ui.components.PersianDigits

/**
 * Ornate Persian Continue / Restart prompt displayed when the player runs out of gold coins.
 * Uses the user's exact parchment frame background and sliced «ادامه بازی» / «شروع مجدد» buttons.
 */
@Composable
fun ContinuePromptScreen(
    stageNumber: Long,
    currentCoins: Long,
    onContinue: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onContinue()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = ParchmentInner
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val frameWidth = maxWidth.coerceAtMost(520.dp)
                val isWide = maxWidth > 560.dp
                val topButtonOffset = (maxHeight * 0.20f).coerceIn(110.dp, 210.dp)

                // Full-bleed ornate Persian parchment frame background
                Image(
                    painter = painterResource(id = R.drawable.bg_continue_prompt),
                    contentDescription = null,
                    contentScale = if (isWide) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Interactive buttons positioned precisely inside the lower empty half of the parchment frame
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = frameWidth)
                            .fillMaxWidth()
                            .padding(top = topButtonOffset),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Subtle status pill showing stage and coin balance
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(ParchmentInner.copy(alpha = 0.88f))
                                .border(
                                    width = 1.2.dp,
                                    color = GoldShadow.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_coin),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.continue_prompt_status_format,
                                    PersianDigits.format(stageNumber),
                                    PersianDigits.format(currentCoins, useGrouping = true)
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = InkDarkBrown
                            )
                        }

                        // Side-by-side ornate buttons matching user mockup:
                        // RTL Start (right) = «شروع مجدد», RTL End (left) = «ادامه بازی»
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrnatePromptImageButton(
                                drawableRes = R.drawable.btn_restart_game,
                                contentDescription = stringResource(R.string.restart_game_button_desc),
                                testTag = "restart_game_button",
                                onClick = onRestart,
                                modifier = Modifier.weight(1f)
                            )
                            OrnatePromptImageButton(
                                drawableRes = R.drawable.btn_continue_game,
                                contentDescription = stringResource(R.string.continue_game_button_desc),
                                testTag = "continue_game_button",
                                onClick = onContinue,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OrnatePromptImageButton(
    drawableRes: Int,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .aspectRatio(1192f / 675f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = GoldBright),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
