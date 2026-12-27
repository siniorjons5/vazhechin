package com.example.wordchin.presentation.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CreamPadDark
import com.example.ui.theme.CreamPadLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import com.example.wordchin.presentation.UiLetter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dynamic carved Persian wooden wheel supporting 5 to 8 reusable letters.
 *
 * Strictly obeys user requirements:
 * - NO selection order numbers displayed next to letters.
 * - Letters remain always enabled/clickable so the same letter can be reused within a word.
 * - Selected letters glow with a crisp turquoise halo ring.
 */
@Composable
fun PersianLetterWheel(
    letters: List<UiLetter>,
    onLetterClick: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val wheelSize = min(maxWidth, maxHeight).coerceIn(196.dp, 260.dp)
        val count = letters.size.coerceAtLeast(1)
        val padSize = when {
            count <= 6 -> 58.dp
            count == 7 -> 52.dp
            else -> 48.dp
        }
        val orbitRadius = (wheelSize / 2f) - (padSize / 2f) - 10.dp
        val density = LocalDensity.current
        val orbitPx = with(density) { orbitRadius.toPx() }
        val padPx = with(density) { padSize.toPx() }

        Box(
            modifier = Modifier.size(wheelSize),
            contentAlignment = Alignment.Center
        ) {
            // Outer carved walnut & turquoise star wheel base
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f

                // Drop shadow rim
                drawCircle(
                    color = WalnutDark.copy(alpha = 0.25f),
                    radius = outerR,
                    center = Offset(center.x, center.y + 3.dp.toPx())
                )

                // Main walnut base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(WalnutLight, WalnutMid, WalnutDark),
                        center = Offset(center.x - outerR * 0.2f, center.y - outerR * 0.2f),
                        radius = outerR * 1.15f
                    ),
                    radius = outerR - 1.dp.toPx(),
                    center = center
                )

                // Subtle carved inner ring groove
                drawCircle(
                    color = WalnutDark.copy(alpha = 0.55f),
                    radius = outerR - 5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = GoldRich.copy(alpha = 0.55f),
                    radius = outerR - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Decorative turquoise diamond inlays between letter pads
                for (i in 0 until count) {
                    val midAngle = ((i + 0.5) * 2.0 * PI / count) - PI / 2.0
                    val inlayR = outerR - 11.dp.toPx()
                    val ix = center.x + (inlayR * cos(midAngle)).toFloat()
                    val iy = center.y + (inlayR * sin(midAngle)).toFloat()
                    val diamondPath = Path().apply {
                        val dr = 4.5.dp.toPx()
                        moveTo(ix, iy - dr)
                        lineTo(ix + dr, iy)
                        lineTo(ix, iy + dr)
                        lineTo(ix - dr, iy)
                        close()
                    }
                    drawPath(diamondPath, color = GoldRich.copy(alpha = 0.8f))
                    drawPath(
                        Path().apply {
                            val dr = 2.8.dp.toPx()
                            moveTo(ix, iy - dr)
                            lineTo(ix + dr, iy)
                            lineTo(ix, iy + dr)
                            lineTo(ix - dr, iy)
                            close()
                        },
                        color = TurquoiseMid
                    )
                }

                // Persian 12-point turquoise star surrounding center medallion
                val starPoints = count * 2
                val starOuterR = outerR * 0.44f
                val starInnerR = outerR * 0.30f
                val starPath = Path()
                for (i in 0 until starPoints * 2) {
                    val angle = (i * PI / starPoints) - PI / 2.0
                    val r = if (i % 2 == 0) starOuterR else starInnerR
                    val sx = center.x + (r * cos(angle)).toFloat()
                    val sy = center.y + (r * sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
                }
                starPath.close()
                drawPath(
                    path = starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(TurquoiseLight, TurquoiseMid, TurquoiseDeep),
                        center = center,
                        radius = starOuterR
                    )
                )
                drawPath(
                    path = starPath,
                    color = GoldBright.copy(alpha = 0.85f),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Inner wooden medallion
                val medallionR = outerR * 0.27f
                drawCircle(
                    color = WalnutDark,
                    radius = medallionR + 2.dp.toPx(),
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(WalnutLight, WalnutMid, WalnutDark),
                        center = Offset(center.x - medallionR * 0.25f, center.y - medallionR * 0.25f),
                        radius = medallionR * 1.3f
                    ),
                    radius = medallionR,
                    center = center
                )
                drawCircle(
                    color = GoldBright.copy(alpha = 0.7f),
                    radius = medallionR,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Letter pads positioned evenly in a circle around the medallion
            letters.forEachIndexed { index, letter ->
                val angle = (index * 2.0 * PI / count) - PI / 2.0
                val offsetX = (orbitPx * cos(angle)).roundToInt()
                val offsetY = (orbitPx * sin(angle)).roundToInt()

                WheelLetterPad(
                    letter = letter,
                    padSizeDp = padSize,
                    enabled = enabled,
                    onClick = { onLetterClick(letter.id) },
                    modifier = Modifier.offset {
                        IntOffset(offsetX, offsetY)
                    }
                )
            }
        }
    }
}

@Composable
private fun WheelLetterPad(
    letter: UiLetter,
    padSizeDp: androidx.compose.ui.unit.Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (letter.isSelected) 1.06f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "pad_scale"
    )
    val drawableRes = remember(letter.char) { PersianLetterDrawable.drawableFor(letter.char) }

    Box(
        modifier = modifier
            .testTag("letter_tile_${letter.id}")
            .size(padSizeDp.coerceAtLeast(48.dp))
            .scale(scale)
            .semantics {
                contentDescription = "حرف ${letter.displayString}"
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = TurquoiseGlow),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer turquoise glow halo ONLY when selected (NO numbers!)
        if (letter.isSelected) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TurquoiseGlow.copy(alpha = 0.85f),
                            TurquoiseGlow.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension / 2f
                )
            }
        }

        // Cream carved wooden pad
        Box(
            modifier = Modifier
                .size(padSizeDp - 6.dp)
                .shadow(
                    elevation = if (letter.isSelected) 6.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = if (letter.isSelected) TurquoiseGlow else WalnutDark
                )
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CreamPadLight, CreamPadDark)
                    ),
                    shape = CircleShape
                )
                .border(
                    width = if (letter.isSelected) 2.5.dp else 1.8.dp,
                    brush = if (letter.isSelected) {
                        Brush.verticalGradient(listOf(Color.White, TurquoiseGlow, TurquoiseLight))
                    } else {
                        Brush.verticalGradient(listOf(GoldBright, GoldRich, GoldShadow))
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (drawableRes != null) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size((padSizeDp - 14.dp).coerceAtLeast(30.dp))
                )
            } else {
                Text(
                    text = letter.displayString,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    ),
                    color = InkDarkBrown
                )
            }
        }
    }
}
