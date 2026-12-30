package com.example.wordchin.presentation.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.LapisBorderDark
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.WalnutDark
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val RAZ_LOADING_TIPS = listOf(
    "نکته: با پیدا کردن کلمات اضافی، سکه جایزه بگیرید!",
    "نکته: کلمات طولانی‌تر سکه‌ی بیشتری به کوزه شما می‌ریزند!",
    "نکته: کلمه بونوس دو برابر کلمه عادی سکه دارد!",
    "نکته: برای تأیید کلمه یک بار روی مرکز چرخ بزنید.",
    "نکته: با لمس طولانی روی مرکز چرخ، آن را بچرخانید!"
)

private val RAZ_DEFAULT_LETTERS = listOf('ب', 'ا', 'ز', 'ی', 'ک', 'ل', 'م', 'ت')

private val RING_FRAMES = intArrayOf(
    R.drawable.ui_load_ring_01,
    R.drawable.ui_load_ring_02,
    R.drawable.ui_load_ring_03,
    R.drawable.ui_load_ring_04,
    R.drawable.ui_load_ring_05,
    R.drawable.ui_load_ring_06,
    R.drawable.ui_load_ring_07,
    R.drawable.ui_load_ring_08,
    R.drawable.ui_load_ring_09,
    R.drawable.ui_load_ring_10
)

private val BAR_FRAMES = intArrayOf(
    R.drawable.ui_load_bar_01,
    R.drawable.ui_load_bar_02,
    R.drawable.ui_load_bar_03,
    R.drawable.ui_load_bar_04,
    R.drawable.ui_load_bar_05,
    R.drawable.ui_load_bar_06,
    R.drawable.ui_load_bar_07,
    R.drawable.ui_load_bar_08,
    R.drawable.ui_load_bar_09,
    R.drawable.ui_load_bar_10
)

private val PCT_FRAMES = intArrayOf(
    R.drawable.ui_load_pct_01,
    R.drawable.ui_load_pct_02,
    R.drawable.ui_load_pct_03,
    R.drawable.ui_load_pct_04,
    R.drawable.ui_load_pct_05,
    R.drawable.ui_load_pct_06,
    R.drawable.ui_load_pct_07,
    R.drawable.ui_load_pct_08,
    R.drawable.ui_load_pct_09,
    R.drawable.ui_load_pct_10
)

private fun wobbleFramesForPersianChar(ch: Char): IntArray? = when (ch) {
    'ب' -> intArrayOf(R.drawable.ui_load_tile_beh_1, R.drawable.ui_load_tile_beh_2, R.drawable.ui_load_tile_beh_3)
    'ا', 'آ' -> intArrayOf(R.drawable.ui_load_tile_alef_1, R.drawable.ui_load_tile_alef_2, R.drawable.ui_load_tile_alef_3)
    'ز' -> intArrayOf(R.drawable.ui_load_tile_zeh_1, R.drawable.ui_load_tile_zeh_2, R.drawable.ui_load_tile_zeh_3)
    'ی', 'ي' -> intArrayOf(R.drawable.ui_load_tile_yeh_1, R.drawable.ui_load_tile_yeh_2, R.drawable.ui_load_tile_yeh_3)
    'ک', 'ك' -> intArrayOf(R.drawable.ui_load_tile_kaf_1, R.drawable.ui_load_tile_kaf_2, R.drawable.ui_load_tile_kaf_3)
    'ل' -> intArrayOf(R.drawable.ui_load_tile_lam_1, R.drawable.ui_load_tile_lam_2, R.drawable.ui_load_tile_lam_3)
    'م' -> intArrayOf(R.drawable.ui_load_tile_mim_1, R.drawable.ui_load_tile_mim_2, R.drawable.ui_load_tile_mim_3)
    'ت' -> intArrayOf(R.drawable.ui_load_tile_teh_1, R.drawable.ui_load_tile_teh_2, R.drawable.ui_load_tile_teh_3)
    else -> null
}

/**
 * Pixel-accurate Persian loading screen ("راز کلمات") built strictly from the 3 user-provided assets:
 * - Full-screen 9:16 template background (bg_loading_raz)
 * - 10-frame golden progress ring & synchronized 10-frame horizontal bar
 * - 8 wooden letter tiles looping 3-frame wobble around the golden ring
 * - 10-frame Persian percentage sprites (۱۰٪..۱۰۰٪)
 * - Random Persian tip inside the bottom ornate plaque
 * - Blocks all pointer/touch input during loading
 */
@Composable
fun RazLoadingScreen(
    modifier: Modifier = Modifier,
    stageNumber: Long? = null,
    progressPercent: Int? = null,
    statusMessage: String = "در حال آماده‌سازی حروف و کلمات...",
    previewLetters: List<Char> = emptyList()
) {
    // Track highest progress shown in this screen instance so animation NEVER restarts backwards (even during fade-out)
    val highestProgress = remember { mutableIntStateOf((progressPercent ?: 10).coerceIn(10, 100)) }
    val autoProgress = remember { Animatable(highestProgress.intValue.toFloat()) }

    LaunchedEffect(Unit) {
        if (progressPercent == null && highestProgress.intValue < 100) {
            autoProgress.snapTo(highestProgress.intValue.toFloat())
            autoProgress.animateTo(
                targetValue = 100f,
                animationSpec = tween(durationMillis = 2700, easing = LinearEasing)
            )
        }
    }

    val rawPercent = (progressPercent ?: autoProgress.value.roundToInt()).coerceIn(10, 100)
    if (rawPercent > highestProgress.intValue) {
        highestProgress.intValue = rawPercent
    }
    val effectivePercent = highestProgress.intValue.coerceIn(10, 100)
    val stepIndex = ((effectivePercent - 1) / 10).coerceIn(0, 9) // 10%->0 .. 100%->9

    // Continuous 3-frame wobble ticker for surrounding wooden letter tiles
    var wobbleTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(220L)
            wobbleTick = (wobbleTick + 1) % 3
        }
    }

    val tipText = remember {
        RAZ_LOADING_TIPS[Random.nextInt(RAZ_LOADING_TIPS.size)]
    }

    val ringLetters = remember(previewLetters) {
        if (previewLetters.size >= 8) {
            previewLetters.take(8)
        } else if (previewLetters.isNotEmpty()) {
            List(8) { idx -> previewLetters[idx % previewLetters.size] }
        } else {
            RAZ_DEFAULT_LETTERS
        }
    }

    val density = LocalDensity.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(LapisBorderDark)
                // Ignore all clicks/touches strictly during loading
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("raz_loading_screen")
        ) {
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }
            val templateAspect = 1080f / 1920f
            val containerAspect = if (containerH > 0f) containerW / containerH else templateAspect

            val cropW = if (containerAspect > templateAspect) containerH * templateAspect else maxOf(containerW, containerH * templateAspect)
            val cropH = if (containerAspect > templateAspect) containerH else maxOf(containerH, containerW / templateAspect)
            val cropLeft = (containerW - cropW) / 2f
            val cropTop = (containerH - cropH) / 2f

            // 1. Static raw 9:16 template background (title, book & key, empty bar & tip frames)
            Image(
                painter = painterResource(id = R.drawable.bg_loading_raz),
                contentDescription = null,
                contentScale = if (containerAspect > templateAspect) ContentScale.FillHeight else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            )

            val centerX = containerW / 2f
            val centerY = cropTop + cropH * 0.484f
            val ringSizePx = minOf(containerW * 0.62f, cropH * 0.30f)
            val ringSizeDp = with(density) { ringSizePx.toDp() }
            val orbitRadiusPx = ringSizePx * 0.61f
            val tileSizePx = ringSizePx * 0.195f
            val tileSizeDp = with(density) { tileSizePx.toDp() }

            // Optional dynamic stage title right above the golden ring (matching reference mockup)
            if (stageNumber != null && stageNumber >= 1L) {
                val stageTitleY = cropTop + cropH * 0.282f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, (stageTitleY - with(density) { 22.dp.toPx() }).roundToInt()) },
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "مرحله ${PersianDigits.format(stageNumber)}",
                            style = TextStyle(
                                fontSize = with(density) { (cropW * 0.068f).coerceIn(24.sp.toPx(), 34.sp.toPx()).toSp() },
                                fontWeight = FontWeight.Black,
                                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldBright, GoldRich, GoldShadow)),
                                shadow = Shadow(
                                    color = WalnutDark.copy(alpha = 0.85f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 8f
                                ),
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // 2. Center Golden Ring (10 frames) + Orbiting Wooden Tiles (3-frame wobble) + Persian Percentage
            // Use a full-size layer so Compose never clamps a wide wrapper to maxWidth and shifts content off-center.
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = RING_FRAMES[stepIndex]),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(ringSizeDp)
                        .offset {
                            IntOffset(
                                (centerX - ringSizePx / 2f).roundToInt(),
                                (centerY - ringSizePx / 2f).roundToInt()
                            )
                        }
                        .testTag("loading_ring_image")
                )

                // Persian percentage sprite directly beneath the open book inside the ring
                val pctWidthPx = ringSizePx * 0.36f
                val pctHeightPx = ringSizePx * 0.22f
                Image(
                    painter = painterResource(id = PCT_FRAMES[stepIndex]),
                    contentDescription = "${PersianDigits.format((stepIndex + 1) * 10)}٪",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(with(density) { pctWidthPx.toDp() })
                        .height(with(density) { pctHeightPx.toDp() })
                        .offset {
                            IntOffset(
                                (centerX - pctWidthPx / 2f).roundToInt(),
                                (centerY + ringSizePx * 0.27f - pctHeightPx / 2f).roundToInt()
                            )
                        }
                        .testTag("loading_percent_sprite")
                )

                // 8 wooden letter tiles arranged symmetrically around the golden ring
                val tileAnglesDeg = floatArrayOf(-50f, -15f, 18f, 52f, 128f, 162f, 195f, 230f)
                val fallbackTileSizePx = tileSizePx * 0.86f
                val fallbackTileSizeDp = with(density) { fallbackTileSizePx.toDp() }
                ringLetters.forEachIndexed { idx, ch ->
                    val rad = tileAnglesDeg[idx] * (PI / 180.0)
                    val tx = (orbitRadiusPx * cos(rad)).toFloat()
                    val ty = (orbitRadiusPx * sin(rad)).toFloat()
                    val frameIdx = (wobbleTick + idx) % 3
                    val spriteSet = wobbleFramesForPersianChar(ch)

                    if (spriteSet != null) {
                        Image(
                            painter = painterResource(id = spriteSet[frameIdx]),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(tileSizeDp)
                                .offset {
                                    IntOffset(
                                        (centerX + tx - tileSizePx / 2f).roundToInt(),
                                        (centerY + ty - tileSizePx / 2f).roundToInt()
                                    )
                                }
                        )
                    } else {
                        // Fallback wooden tile sprite with exact dynamic letter & gentle 3-step wobble tilt
                        val fallbackRes = when (frameIdx) {
                            0 -> R.drawable.ui_transition_tile_light
                            1 -> R.drawable.ui_transition_tile_mid
                            else -> R.drawable.ui_transition_tile_dark
                        }
                        val tilt = when (frameIdx) {
                            0 -> -7f
                            1 -> 0f
                            else -> 7f
                        }
                        Box(
                            modifier = Modifier
                                .size(fallbackTileSizeDp)
                                .offset {
                                    IntOffset(
                                        (centerX + tx - fallbackTileSizePx / 2f).roundToInt(),
                                        (centerY + ty - fallbackTileSizePx / 2f).roundToInt()
                                    )
                                }
                                .graphicsLayer { rotationZ = tilt },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = fallbackRes),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = with(density) { (tileSizePx * 0.42f).coerceIn(16.sp.toPx(), 24.sp.toPx()).toSp() }
                                ),
                                color = InkDarkBrown,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 3. Synchronized horizontal golden progress bar fitted cleanly inside the ornate bar frame
            val barWidthPx = cropW * 0.638f
            val barHeightPx = cropH * 0.029f
            val barLeftPx = cropLeft + cropW * 0.181f
            val barTopPx = cropTop + cropH * 0.7185f

            Image(
                painter = painterResource(id = BAR_FRAMES[stepIndex]),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .width(with(density) { barWidthPx.toDp() })
                    .height(with(density) { barHeightPx.toDp() })
                    .offset { IntOffset(barLeftPx.roundToInt(), barTopPx.roundToInt()) }
                    .testTag("loading_bar_image")
            )

            // 4. Status text right beneath the horizontal progress bar (RTL)
            val statusTopPx = cropTop + cropH * 0.768f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, statusTopPx.roundToInt()) }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 2f),
                                blurRadius = 4f
                            )
                        ),
                        color = ParchmentInner,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 5. Random Persian Tip inside the bottom ornate plaque (nothing extra below!)
            val tipWidthPx = cropW * 0.65f
            val tipHeightPx = cropH * 0.078f
            val tipLeftPx = cropLeft + (cropW - tipWidthPx) / 2f
            val tipTopPx = cropTop + cropH * 0.824f

            Box(
                modifier = Modifier
                    .width(with(density) { tipWidthPx.toDp() })
                    .height(with(density) { tipHeightPx.toDp() })
                    .offset { IntOffset(tipLeftPx.roundToInt(), tipTopPx.roundToInt()) }
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = tipText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = ParchmentInner,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("loading_tip_text")
                    )
                }
            }
        }
    }
}
