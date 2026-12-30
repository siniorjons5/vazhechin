package com.example.wordchin.presentation.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.GoldHighlight
import kotlinx.coroutines.delay

private val JAR_ANIMATION_FRAMES = intArrayOf(
    R.drawable.ui_jar_frame_01,
    R.drawable.ui_jar_frame_02,
    R.drawable.ui_jar_frame_03,
    R.drawable.ui_jar_frame_04,
    R.drawable.ui_jar_frame_05,
    R.drawable.ui_jar_frame_06,
    R.drawable.ui_jar_frame_07,
    R.drawable.ui_jar_frame_08,
    R.drawable.ui_jar_frame_09,
    R.drawable.ui_jar_frame_10,
    R.drawable.ui_jar_frame_11,
    R.drawable.ui_jar_frame_12,
    R.drawable.ui_jar_frame_13,
    R.drawable.ui_jar_frame_14,
    R.drawable.ui_jar_frame_15,
    R.drawable.ui_jar_frame_16
)

/**
 * Animated Persian terracotta clay coin jar anchored at the bottom-left corner of gameplay.
 * Plays the 16-frame tumbling archer-coin drop + golden spark burst whenever coins are earned.
 */
@Composable
fun CoinJarWidget(
    coinBurstToken: Long,
    lastCoinsEarned: Long,
    modifier: Modifier = Modifier
) {
    var activeFrameIndex by remember { mutableIntStateOf(-1) }
    var lastPlayedToken by remember { mutableLongStateOf(coinBurstToken) }
    var showFloatingAmount by remember { mutableStateOf(false) }
    var floatingAmountValue by remember { mutableLongStateOf(0L) }
    val wobbleAngle = remember { Animatable(0f) }
    val floatProgress = remember { Animatable(0f) }
    val impactScale = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }

    // Play the 16-frame drop animation whenever coinBurstToken advances
    LaunchedEffect(coinBurstToken) {
        if (coinBurstToken > lastPlayedToken && lastCoinsEarned > 0L) {
            lastPlayedToken = coinBurstToken
            floatingAmountValue = lastCoinsEarned
            showFloatingAmount = true
            floatProgress.snapTo(0f)

            // Play strictly one falling-coin drop per coin earned (capped at 10 drops for large stage payouts)
            val drops = lastCoinsEarned.coerceIn(1L, 10L).toInt()
            val frameMs = when {
                drops >= 6 -> 42L
                drops >= 3 -> 54L
                else -> 68L
            }
            repeat(drops) { dropIdx ->
                for (i in JAR_ANIMATION_FRAMES.indices) {
                    activeFrameIndex = i
                    // Subtle joyful squash-pop on impact frame 11 (0-based)
                    if (i == 11) {
                        impactScale.snapTo(1.07f)
                        impactScale.animateTo(1f, animationSpec = tween(durationMillis = 120))
                    }
                    delay(frameMs)
                }
                if (dropIdx < drops - 1) {
                    activeFrameIndex = -1
                    delay(120L)
                }
            }
            activeFrameIndex = -1
        } else {
            lastPlayedToken = coinBurstToken
        }
    }

    // Float "+N" upward above the jar mouth when coins land
    LaunchedEffect(showFloatingAmount, coinBurstToken) {
        if (showFloatingAmount) {
            floatProgress.snapTo(0f)
            floatProgress.animateTo(1f, animationSpec = tween(durationMillis = 2850))
            showFloatingAmount = false
        }
    }

    // Gentle tactile wobble when the player taps the clay jar directly
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            val seq = listOf(-6f, 6f, -4f, 3f, 0f)
            for (angle in seq) {
                wobbleAngle.animateTo(angle, animationSpec = tween(durationMillis = 70))
            }
        }
    }

    val currentDrawable = if (activeFrameIndex in JAR_ANIMATION_FRAMES.indices) {
        JAR_ANIMATION_FRAMES[activeFrameIndex]
    } else {
        R.drawable.ui_jar_idle
    }

    Box(
        modifier = modifier
            .size(width = 74.dp, height = 96.dp)
            .testTag("coin_jar_widget")
            .semantics {
                contentDescription = "کوزه سکه‌های طلا"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { tapCount += 1 }
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(id = currentDrawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = wobbleAngle.value
                    scaleX = impactScale.value
                    scaleY = 1f / impactScale.value.coerceAtLeast(0.85f)
                }
        )

        if (showFloatingAmount && floatingAmountValue > 0L) {
            val p = floatProgress.value
            Text(
                text = "+${PersianDigits.format(floatingAmountValue)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                ),
                color = GoldHighlight,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
                    .zIndex(20f)
                    .graphicsLayer {
                        translationY = (-24f * p).dp.toPx()
                        alpha = (1f - p * p).coerceIn(0f, 1f)
                        val s = 0.9f + 0.28f * kotlin.math.sin(p * Math.PI).toFloat()
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}
