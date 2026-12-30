package com.example.wordchin.presentation.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Formats integers/longs with Persian digits and optional thousands separator.
 */
object PersianDigits {
    private val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun format(number: Long, useGrouping: Boolean = false): String {
        val negative = number < 0
        val raw = if (negative) (-number).toString() else number.toString()
        val grouped = if (useGrouping && raw.length > 3) {
            buildString {
                raw.forEachIndexed { idx, c ->
                    if (idx > 0 && (raw.length - idx) % 3 == 0) append('،')
                    append(c)
                }
            }
        } else {
            raw
        }
        val mapped = buildString(grouped.length + 1) {
            if (negative) append('-')
            for (c in grouped) {
                if (c in '0'..'9') append(digits[c - '0']) else append(c)
            }
        }
        return mapped
    }

    fun format(number: Int, useGrouping: Boolean = false): String =
        format(number.toLong(), useGrouping)

    fun formatTimer(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        val minStr = mins.toString().padStart(2, '0')
        val secStr = secs.toString().padStart(2, '0')
        return buildString {
            for (c in "$minStr:$secStr") {
                if (c in '0'..'9') append(digits[c - '0']) else append(c)
            }
        }
    }

    fun formatClock(hour24: Int, minute: Int): String {
        val hStr = hour24.coerceIn(0, 23).toString().padStart(2, '0')
        val mStr = minute.coerceIn(0, 59).toString().padStart(2, '0')
        return buildString {
            for (c in "$hStr:$mStr") {
                if (c in '0'..'9') append(digits[c - '0']) else append(c)
            }
        }
    }
}

/**
 * Ornate walnut & gold pill displaying live coin count with the extracted coin sprite.
 */
@Composable
fun OrnateCoinPill(
    coins: Long,
    modifier: Modifier = Modifier,
    coinBurstToken: Long = 0L,
    lastCoinsEarned: Long = 0L,
    onClick: (() -> Unit)? = null
) {
    val pillShape = RoundedCornerShape(50)
    val burstProgress = remember { Animatable(1f) }
    val spinFrames = remember {
        intArrayOf(
            R.drawable.ui_coin_spin_01,
            R.drawable.ui_coin_spin_02,
            R.drawable.ui_coin_spin_03,
            R.drawable.ui_coin_spin_04,
            R.drawable.ui_coin_spin_05,
            R.drawable.ui_coin_spin_06
        )
    }
    val spinFrameIndex = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val spinFrameRes = spinFrames[spinFrameIndex.intValue % spinFrames.size]

    LaunchedEffect(coinBurstToken) {
        if (coinBurstToken > 0L) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing)
            )
            spinFrameIndex.intValue = 0
        }
    }

    // Smoothly spin the coin frames during reward burst and gentle idle sheen
    LaunchedEffect(coinBurstToken) {
        if (coinBurstToken > 0L) {
            repeat(18) { step ->
                spinFrameIndex.intValue = step % spinFrames.size
                kotlinx.coroutines.delay(90L)
            }
            spinFrameIndex.intValue = 0
        }
    }

    val p = burstProgress.value
    val isBursting = coinBurstToken > 0L && p < 0.99f
    // Impact pulse on the pill around p = 0.30..0.72
    val pillScale = if (isBursting && p in 0.30f..0.72f) {
        val local = (p - 0.30f) / 0.42f
        1f + 0.14f * sin(local * PI).toFloat()
    } else {
        1f
    }

    val formattedCoins = PersianDigits.format(coins, useGrouping = true)
    val coinFontSize = when {
        formattedCoins.length >= 9 -> 11.sp
        formattedCoins.length >= 7 -> 12.5.sp
        formattedCoins.length >= 5 -> 14.sp
        else -> 15.5.sp
    }

    val baseModifier = modifier
        .height(44.dp)
        .widthIn(min = 68.dp, max = 100.dp)
        .graphicsLayer {
            scaleX = pillScale
            scaleY = pillScale
        }
        .then(
            if (onClick != null) {
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onClick)
            } else Modifier
        )

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.CenterEnd
    ) {
        // Carved walnut pill body with ornate gold rim (ui_coin_pill) — shrunk to 2/3 width
        Box(
            modifier = Modifier
                .height(35.dp)
                .widthIn(min = 64.dp, max = 98.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_coin_pill),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = formattedCoins,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = coinFontSize
                ),
                color = if (isBursting && p in 0.32f..0.72f) GoldHighlight else Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.padding(start = 10.dp, end = 32.dp)
            )
        }

        // Animated spinning coin sprite anchored cleanly on the edge
        Image(
            painter = painterResource(id = spinFrameRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(36.dp)
                .offset(x = 2.dp)
                .graphicsLayer {
                    if (isBursting && p in 0.32f..0.68f) {
                        val lp = (p - 0.32f) / 0.36f
                        val s = 1f + 0.28f * sin(lp * PI).toFloat()
                        scaleX = s
                        scaleY = s
                        rotationZ = 22f * sin(lp * PI).toFloat()
                    }
                }
                .shadow(3.dp, CircleShape)
        )

        // Transparent radial sparkle burst overlay (no duplicate flying coin — coins fall directly into the clay jar!)
        if (isBursting) {
            // Radiant golden star-burst ring and twinkling sparks (0.18 -> 0.96)
            if (p >= 0.18f) {
                val sp = ((p - 0.34f) / 0.62f).coerceIn(0f, 1f)
                val sparkAlpha = (1f - sp).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .size(92.dp)
                        .align(Alignment.CenterEnd)
                        .offset(x = 26.dp)
                        .zIndex(19f)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension * 0.48f
                    drawCircle(
                        color = GoldHighlight.copy(alpha = sparkAlpha * 0.55f),
                        radius = 12.dp.toPx() + maxRadius * sp,
                        center = center,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = (2.8f * (1f - sp * 0.6f)).dp.toPx()
                        )
                    )
                    val rayCount = 8
                    for (i in 0 until rayCount) {
                        val angle = (i * 2.0 * PI / rayCount) + sp * 0.4
                        val rDist = (14f + 30f * sp).dp.toPx()
                        val pt = Offset(
                            center.x + (cos(angle) * rDist).toFloat(),
                            center.y + (sin(angle) * rDist).toFloat()
                        )
                        drawCircle(
                            color = (if (i % 2 == 0) Color.White else GoldBright)
                                .copy(alpha = sparkAlpha),
                            radius = (3.4f - 1.8f * sp).dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // 3. Subtle floating "+N" indicator drifting up and fading away
            if (lastCoinsEarned > 0L && p >= 0.25f) {
                val tp = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                Text(
                    text = "+${PersianDigits.format(lastCoinsEarned)}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    ),
                    color = GoldHighlight,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(21f)
                        .graphicsLayer {
                            translationY = (-8f - 24f * tp).dp.toPx()
                            alpha = (1f - tp * tp).coerceIn(0f, 1f)
                        }
                )
            }
        }
    }
}

/**
 * Circular sprite button (Menu / Settings / Sound) with guaranteed >= 48dp touch target.
 */
@Composable
fun OrnateCircleSpriteButton(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 44.dp,
    isMuted: Boolean = false,
    tag: String = ""
) {
    Box(
        modifier = modifier
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 24.dp),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(visualSize)
                .alpha(if (isMuted) 0.65f else 1f)
        )
        if (isMuted) {
            Canvas(modifier = Modifier.size(visualSize)) {
                drawLine(
                    color = CrimsonMid,
                    start = Offset(size.width * 0.2f, size.height * 0.2f),
                    end = Offset(size.width * 0.8f, size.height * 0.8f),
                    strokeWidth = 3.5.dp.toPx()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .background(CrimsonMid, CircleShape)
                    .border(1.dp, GoldBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/**
 * Symmetrical lapis-and-gold Persian plaque displaying the stage number centered inside
 * and an optional bottom badge (e.g. ∞ for infinite mode).
 */
@Composable
fun OrnateStageCrest(
    stageLabel: String,
    subBadgeText: String = "∞",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .widthIn(min = 104.dp, max = 136.dp)
            .height(62.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_stage_crest_v2),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        lineHeight = 15.sp,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                            includeFontPadding = false
                        )
                    ),
                    color = GoldHighlight,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (subBadgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .height(17.dp)
                        .padding(bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = subBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = if (subBadgeText == "∞") 13.sp else 9.sp,
                            lineHeight = 13.sp,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                                includeFontPadding = false
                            )
                        ),
                        color = GoldHighlight,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
