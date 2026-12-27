package com.example.wordchin.presentation.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ParchmentBottom
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.ParchmentTop
import com.example.ui.theme.TileSoftBlue
import com.example.ui.theme.TileSoftGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared warm parchment background with subtle Persian geometric star-tile corner accents.
 */
@Composable
fun PersianBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ParchmentTop, ParchmentMid, ParchmentBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tileSize = 72.dp.toPx()

            // Top-right geometric Persian tile cluster
            drawStarTile(
                origin = Offset(size.width - tileSize, 0f),
                tileSize = tileSize,
                fill = TileSoftGold.copy(alpha = 0.16f),
                accent = TileSoftBlue.copy(alpha = 0.14f)
            )
            drawStarTile(
                origin = Offset(size.width - tileSize * 2f, 0f),
                tileSize = tileSize,
                fill = TileSoftBlue.copy(alpha = 0.12f),
                accent = TileSoftGold.copy(alpha = 0.12f)
            )
            drawStarTile(
                origin = Offset(size.width - tileSize, tileSize),
                tileSize = tileSize,
                fill = TileSoftBlue.copy(alpha = 0.16f),
                accent = TileSoftGold.copy(alpha = 0.16f)
            )
            drawStarTile(
                origin = Offset(size.width - tileSize * 1.45f, tileSize * 1.85f),
                tileSize = tileSize * 0.85f,
                fill = TileSoftGold.copy(alpha = 0.11f),
                accent = TileSoftBlue.copy(alpha = 0.09f)
            )

            // Bottom-left geometric Persian tile cluster
            drawStarTile(
                origin = Offset(0f, size.height - tileSize),
                tileSize = tileSize,
                fill = TileSoftBlue.copy(alpha = 0.15f),
                accent = TileSoftGold.copy(alpha = 0.15f)
            )
            drawStarTile(
                origin = Offset(tileSize, size.height - tileSize),
                tileSize = tileSize,
                fill = TileSoftGold.copy(alpha = 0.14f),
                accent = TileSoftBlue.copy(alpha = 0.12f)
            )
            drawStarTile(
                origin = Offset(0f, size.height - tileSize * 2f),
                tileSize = tileSize,
                fill = TileSoftGold.copy(alpha = 0.13f),
                accent = TileSoftBlue.copy(alpha = 0.12f)
            )

            // Subtle parchment corner vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, TileSoftGold.copy(alpha = 0.08f)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.72f
                ),
                size = size
            )
        }

        content()
    }
}

private fun DrawScope.drawStarTile(
    origin: Offset,
    tileSize: Float,
    fill: Color,
    accent: Color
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
    drawPath(path = path, color = Color.White.copy(alpha = 0.25f))
    drawPath(path = path, color = accent, style = Stroke(width = 1.dp.toPx()))

    // Small center rosette
    drawCircle(
        color = accent.copy(alpha = accent.alpha * 0.85f),
        radius = boxSize * 0.08f,
        center = center
    )
}
