package com.example.wordchin.presentation.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NightBgBottom
import com.example.ui.theme.NightBgMid
import com.example.ui.theme.NightBgTop
import com.example.ui.theme.NightTileBlue
import com.example.ui.theme.NightTileGold
import com.example.ui.theme.ParchmentBottom
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.ParchmentTop
import com.example.ui.theme.TileSoftBlue
import com.example.ui.theme.TileSoftGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared warm Persian background supporting both daytime parchment and eye-care night mode.
 *
 * When [isNightMode] is true and [nightBackgroundRes] is provided (via NightBackdropRegistry),
 * the supplied night background artwork is rendered automatically with a soft calming scrim.
 * Otherwise, a warm dark procedural Persian star-tile backdrop is drawn (avoiding pure black halation).
 */
@Composable
fun PersianBackground(
    modifier: Modifier = Modifier,
    isNightMode: Boolean = false,
    @DrawableRes nightBackgroundRes: Int? = null,
    @DrawableRes dayBackgroundRes: Int? = null,
    isCleanParchment: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val topColor = if (isNightMode) NightBgTop else ParchmentTop
    val midColor = if (isNightMode) NightBgMid else ParchmentMid
    val bottomColor = if (isNightMode) NightBgBottom else ParchmentBottom
    val tileGold = if (isNightMode) NightTileGold else TileSoftGold
    val tileBlue = if (isNightMode) NightTileBlue else TileSoftBlue

    val activeImageRes = if (isNightMode) nightBackgroundRes else dayBackgroundRes

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, midColor, bottomColor)
                )
            )
    ) {
        if (activeImageRes != null) {
            Image(
                painter = painterResource(id = activeImageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Keep clean parchment pure; apply only a very gentle readability veil on rich illustrations
            val veilColor = if (isNightMode) {
                NightBgMid.copy(alpha = 0.24f)
            } else if (isCleanParchment) {
                Color.Transparent
            } else {
                ParchmentMid.copy(alpha = 0.16f)
            }
            if (veilColor.alpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(veilColor)
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tileSize = 72.dp.toPx()
                val baseAlpha = if (isNightMode) 0.22f else 0.15f
                val rosetteWhiteAlpha = if (isNightMode) 0.06f else 0.25f

                // Top-right geometric Persian tile cluster
                drawStarTile(
                    origin = Offset(size.width - tileSize, 0f),
                    tileSize = tileSize,
                    fill = tileGold.copy(alpha = baseAlpha),
                    accent = tileBlue.copy(alpha = baseAlpha * 0.9f),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )
                drawStarTile(
                    origin = Offset(size.width - tileSize * 2f, 0f),
                    tileSize = tileSize,
                    fill = tileBlue.copy(alpha = baseAlpha * 0.8f),
                    accent = tileGold.copy(alpha = baseAlpha * 0.8f),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )
                drawStarTile(
                    origin = Offset(size.width - tileSize, tileSize),
                    tileSize = tileSize,
                    fill = tileBlue.copy(alpha = baseAlpha),
                    accent = tileGold.copy(alpha = baseAlpha),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )
                drawStarTile(
                    origin = Offset(size.width - tileSize * 1.45f, tileSize * 1.85f),
                    tileSize = tileSize * 0.85f,
                    fill = tileGold.copy(alpha = baseAlpha * 0.72f),
                    accent = tileBlue.copy(alpha = baseAlpha * 0.6f),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )

                // Bottom-left geometric Persian tile cluster
                drawStarTile(
                    origin = Offset(0f, size.height - tileSize),
                    tileSize = tileSize,
                    fill = tileBlue.copy(alpha = baseAlpha),
                    accent = tileGold.copy(alpha = baseAlpha),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )
                drawStarTile(
                    origin = Offset(tileSize, size.height - tileSize),
                    tileSize = tileSize,
                    fill = tileGold.copy(alpha = baseAlpha * 0.92f),
                    accent = tileBlue.copy(alpha = baseAlpha * 0.8f),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )
                drawStarTile(
                    origin = Offset(0f, size.height - tileSize * 2f),
                    tileSize = tileSize,
                    fill = tileGold.copy(alpha = baseAlpha * 0.86f),
                    accent = tileBlue.copy(alpha = baseAlpha * 0.8f),
                    rosetteFillAlpha = rosetteWhiteAlpha
                )

                // Subtle corner vignette
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, tileGold.copy(alpha = if (isNightMode) 0.05f else 0.08f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.72f
                    ),
                    size = size
                )
            }
        }

        content()
    }
}

private fun DrawScope.drawStarTile(
    origin: Offset,
    tileSize: Float,
    fill: Color,
    accent: Color,
    rosetteFillAlpha: Float
) {
    val gap = 2.dp.toPx()
    val insetOrigin = Offset(origin.x + gap, origin.y + gap)
    val boxSize = tileSize - gap * 2f
    if (boxSize <= 0f) return

    drawRect(
        color = fill,
        topLeft = insetOrigin,
        size = Size(boxSize, boxSize)
    )
    drawRect(
        color = accent.copy(alpha = accent.alpha * 0.8f),
        topLeft = insetOrigin,
        size = Size(boxSize, boxSize),
        style = Stroke(width = 1.dp.toPx())
    )

    val center = Offset(insetOrigin.x + boxSize / 2f, insetOrigin.y + boxSize / 2f)
    val outerR = boxSize * 0.36f
    val innerR = boxSize * 0.17f
    val path = Path()
    val points = 16
    for (i in 0 until points) {
        val angle = (i * 2.0 * PI / points) - PI / 2.0
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = Color.White.copy(alpha = rosetteFillAlpha))
    drawPath(path = path, color = accent, style = Stroke(width = 1.dp.toPx()))

    // Small center rosette
    drawCircle(
        color = accent.copy(alpha = accent.alpha * 0.85f),
        radius = boxSize * 0.08f,
        center = center
    )
}
