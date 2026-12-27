package com.example.wordchin.presentation.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid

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
    onClick: (() -> Unit)? = null
) {
    val pillShape = RoundedCornerShape(50)
    val baseModifier = modifier
        .height(40.dp)
        .widthIn(min = 96.dp)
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
        // Carved walnut pill body with gold rim
        Box(
            modifier = Modifier
                .height(34.dp)
                .widthIn(min = 84.dp)
                .shadow(4.dp, pillShape, ambientColor = WalnutDark)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(WalnutLight, WalnutMid, WalnutDark)
                    ),
                    shape = pillShape
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                    shape = pillShape
                )
                .padding(start = 12.dp, end = 34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = PersianDigits.format(coins, useGrouping = true),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Extracted sparkling coin sprite anchored cleanly on the edge
        Image(
            painter = painterResource(id = R.drawable.ic_coin),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(38.dp)
                .offset(x = 2.dp)
                .shadow(3.dp, CircleShape)
        )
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
 * Symmetrical lapis-and-gold Persian crest displaying the stage number in the main blue body
 * and the mode glyph (e.g., ∞) centered inside the lower hexagonal badge socket.
 */
@Composable
fun OrnateStageCrest(
    stageLabel: String,
    subBadgeText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .widthIn(min = 142.dp, max = 168.dp)
            .height(72.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_stage_crest),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Stage label centered inside the main lapis blue crest body (vertical center ~44%)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 15.dp)
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stageLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    lineHeight = 16.sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                        includeFontPadding = false
                    )
                ),
                color = GoldHighlight,
                maxLines = 1,
                softWrap = false
            )
        }

        // Mode glyph (∞ / ⏱ / ⚔) centered squarely inside the lower hexagonal badge pocket (~83%)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
                .size(width = 36.dp, height = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = subBadgeText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    lineHeight = 14.sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                        includeFontPadding = false
                    )
                ),
                color = GoldBright,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
