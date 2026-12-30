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
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.draw.clipToBounds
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

// Equal 45-degree angular positions around the eslimi circle, keeping top ("مرحله ...")
// and bottom ("۱۰۰٪") vertical axes unobstructed.
private val RAZ_TILE_ANGLES_DEG = floatArrayOf(
    -67.5f, -22.5f, 22.5f, 67.5f, 112.5f, 157.5f, 202.5f, 247.5f
)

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

// Normalized coordinates strictly relative to the 9:16 bg_loading_raz artwork (1080x1920)
private object RazTemplateMetrics {
    const val ASPECT_RATIO = 9f / 16f // 1080 / 1920

    // Exact center of the blue eslimi ring surrounding the book & key (540, 940 in 1080x1920)
    const val ESLIMI_CENTER_X_FRAC = 0.5000f
    const val ESLIMI_CENTER_Y_FRAC = 0.4896f

    // Ring sprite sized so its gold arc sits cleanly on the blue eslimi band outside book & key
    const val RING_SIZE_W_FRAC = 0.905f

    // Percentage sprite centered horizontally in the empty space below the book inside the ring
    const val PCT_CENTER_Y_FRAC = 0.5960f
    const val PCT_WIDTH_W_FRAC = 0.162f
    const val PCT_ASPECT = 114f / 180f

    // 8 wooden letter tiles evenly spaced around the exact same eslimi center
    const val TILE_ORBIT_RADIUS_W_FRAC = 0.360f
    const val TILE_SIZE_W_FRAC = 0.100f

    // Stage title, horizontal progress bar, status label, and tip plaque
    const val STAGE_TITLE_CENTER_Y_FRAC = 0.270f
    const val STAGE_TITLE_FONT_W_FRAC = 0.056f
    const val BAR_WIDTH_W_FRAC = 0.638f
    const val BAR_HEIGHT_H_FRAC = 0.029f
    const val BAR_CENTER_Y_FRAC = 0.7330f
    const val STATUS_CENTER_Y_FRAC = 0.768f
    const val TIP_WIDTH_W_FRAC = 0.650f
    const val TIP_HEIGHT_H_FRAC = 0.072f
    const val TIP_CENTER_Y_FRAC = 0.862f
}

/**
 * Pixel-accurate Persian loading screen ("راز کلمات") rendered inside a single locked 9:16
 * coordinate container matching bg_loading_raz (1080x1920) so every layer stays aligned on
 * all screen ratios without drift.
 */
@Composable
fun RazLoadingScreen(
    modifier: Modifier = Modifier,
    stageNumber: Long? = null,
    progressPercent: Int? = null,
    statusMessage: String = "در حال آماده‌سازی حروف و کلمات...",
    previewLetters: List<Char> = emptyList()
) {
    // Track highest progress shown in this screen instance so animation never restarts backwards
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
                .clipToBounds()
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
            val templateAspect = RazTemplateMetrics.ASPECT_RATIO
            val containerAspect = if (containerH > 0f) containerW / containerH else templateAspect

            // Single fixed 9:16 template frame centered on screen:
            // fills height on all phones/tablets so every element stays locked 1:1 to bg_loading_raz.
            val templateH = if (containerAspect > templateAspect) {
                containerH
            } else {
                maxOf(containerH, containerW / templateAspect)
            }
            val templateW = templateH * templateAspect
            val templateWDp = with(density) { templateW.toDp() }
            val templateHDp = with(density) { templateH.toDp() }

            // Shared vertical offset from container center (0.5) to the eslimi circle center (0.4896)
            val eslimiOffsetYPx = (RazTemplateMetrics.ESLIMI_CENTER_Y_FRAC - 0.5f) * templateH
            val ringSizePx = templateW * RazTemplateMetrics.RING_SIZE_W_FRAC
            val ringSizeDp = with(density) { ringSizePx.toDp() }
            val orbitRadiusPx = templateW * RazTemplateMetrics.TILE_ORBIT_RADIUS_W_FRAC
            val tileSizePx = templateW * RazTemplateMetrics.TILE_SIZE_W_FRAC
            val tileSizeDp = with(density) { tileSizePx.toDp() }

            Box(
                modifier = Modifier
                    .requiredSize(width = templateWDp, height = templateHDp)
                    .align(Alignment.Center)
            ) {
                // 1. Static 9:16 template background filling this single container exactly 1:1
                Image(
                    painter = painterResource(id = R.drawable.bg_loading_raz),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )

                // Optional dynamic stage title right above the outer eslimi ring
                if (stageNumber != null && stageNumber >= 1L) {
                    val stageOffsetYPx = (RazTemplateMetrics.STAGE_TITLE_CENTER_Y_FRAC - 0.5f) * templateH
                    val stageFontSp = with(density) {
                        (templateW * RazTemplateMetrics.STAGE_TITLE_FONT_W_FRAC)
                            .coerceIn(22.sp.toPx(), 32.sp.toPx())
                            .toSp()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .offset { IntOffset(0, stageOffsetYPx.roundToInt()) },
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "مرحله ${PersianDigits.format(stageNumber)}",
                                style = TextStyle(
                                    fontSize = stageFontSp,
                                    fontWeight = FontWeight.Black,
                                    brush = Brush.verticalGradient(
                                        listOf(GoldHighlight, GoldBright, GoldRich, GoldShadow)
                                    ),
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

                // 2. Center Golden Ring (re-centered sprites) aligned concentrically with the eslimi circle
                Image(
                    painter = painterResource(id = RING_FRAMES[stepIndex]),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(0, eslimiOffsetYPx.roundToInt()) }
                        .size(ringSizeDp)
                        .testTag("loading_ring_image")
                )

                // 3. Persian percentage sprite centered horizontally below the book inside the golden ring
                val pctWidthPx = templateW * RazTemplateMetrics.PCT_WIDTH_W_FRAC
                val pctHeightPx = pctWidthPx * RazTemplateMetrics.PCT_ASPECT
                val pctOffsetYPx = (RazTemplateMetrics.PCT_CENTER_Y_FRAC - 0.5f) * templateH
                Image(
                    painter = painterResource(id = PCT_FRAMES[stepIndex]),
                    contentDescription = "${PersianDigits.format((stepIndex + 1) * 10)}٪",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(0, pctOffsetYPx.roundToInt()) }
                        .width(with(density) { pctWidthPx.toDp() })
                        .height(with(density) { pctHeightPx.toDp() })
                        .testTag("loading_percent_sprite")
                )

                // 4. 8 wooden letter tiles evenly distributed around the exact same eslimi center
                val fallbackTileSizePx = tileSizePx * 0.86f
                val fallbackTileSizeDp = with(density) { fallbackTileSizePx.toDp() }
                ringLetters.forEachIndexed { idx, ch ->
                    val rad = RAZ_TILE_ANGLES_DEG[idx] * (PI / 180.0)
                    val tx = (orbitRadiusPx * cos(rad)).toFloat()
                    val ty = eslimiOffsetYPx + (orbitRadiusPx * sin(rad)).toFloat()
                    val frameIdx = (wobbleTick + idx) % 3
                    val spriteSet = wobbleFramesForPersianChar(ch)

                    if (spriteSet != null) {
                        Image(
                            painter = painterResource(id = spriteSet[frameIdx]),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                .size(tileSizeDp)
                        )
                    } else {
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
                                .align(Alignment.Center)
                                .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                .size(fallbackTileSizeDp)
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
                                    fontSize = with(density) {
                                        (tileSizePx * 0.42f).coerceIn(15.sp.toPx(), 23.sp.toPx()).toSp()
                                    }
                                ),
                                color = InkDarkBrown,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 5. Synchronized horizontal golden progress bar centered inside the ornate bar frame
                val barWidthPx = templateW * RazTemplateMetrics.BAR_WIDTH_W_FRAC
                val barHeightPx = templateH * RazTemplateMetrics.BAR_HEIGHT_H_FRAC
                val barOffsetYPx = (RazTemplateMetrics.BAR_CENTER_Y_FRAC - 0.5f) * templateH

                Image(
                    painter = painterResource(id = BAR_FRAMES[stepIndex]),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(0, barOffsetYPx.roundToInt()) }
                        .width(with(density) { barWidthPx.toDp() })
                        .height(with(density) { barHeightPx.toDp() })
                        .testTag("loading_bar_image")
                )

                // 6. Status text centered directly beneath the horizontal progress bar (RTL)
                val statusOffsetYPx = (RazTemplateMetrics.STATUS_CENTER_Y_FRAC - 0.5f) * templateH
                Box(
                    modifier = Modifier
                        .width(with(density) { (templateW * 0.72f).toDp() })
                        .align(Alignment.Center)
                        .offset { IntOffset(0, statusOffsetYPx.roundToInt()) },
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = with(density) {
                                    (templateW * 0.032f).coerceIn(12.sp.toPx(), 15.sp.toPx()).toSp()
                                },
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

                // 7. Random Persian tip centered inside the bottom ornate plaque
                val tipWidthPx = templateW * RazTemplateMetrics.TIP_WIDTH_W_FRAC
                val tipHeightPx = templateH * RazTemplateMetrics.TIP_HEIGHT_H_FRAC
                val tipOffsetYPx = (RazTemplateMetrics.TIP_CENTER_Y_FRAC - 0.5f) * templateH

                Box(
                    modifier = Modifier
                        .width(with(density) { tipWidthPx.toDp() })
                        .height(with(density) { tipHeightPx.toDp() })
                        .align(Alignment.Center)
                        .offset { IntOffset(0, tipOffsetYPx.roundToInt()) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = tipText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = with(density) {
                                    (templateW * 0.028f).coerceIn(11.sp.toPx(), 13.5.sp.toPx()).toSp()
                                },
                                lineHeight = with(density) {
                                    (templateW * 0.041f).coerceIn(16.sp.toPx(), 20.sp.toPx()).toSp()
                                }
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
}

