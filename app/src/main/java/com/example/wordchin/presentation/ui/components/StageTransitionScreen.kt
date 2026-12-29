package com.example.wordchin.presentation.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val DEFAULT_ORBIT_LETTERS = listOf('ب', 'ا', 'ز', 'ی', 'ک', 'ل', 'م', 'م')

/**
 * Full-screen ornate "مرحله بعدی" transition overlay using the user-provided
 * background template, 10-step glowing golden progress rings, wooden tile sprites,
 * sparkles, rotating Persian tips, and 10-stage milestone bar.
 *
 * Uses exact 9:16 template coordinate mapping inside [BoxWithConstraints] so every
 * dynamic element stays aligned to the template flourishes, book, tip plaque, and
 * bottom milestone track across compact phones, tall devices, and tablets.
 */
@Composable
fun StageTransitionScreen(
    fromStageNumber: Long,
    targetStageNumber: Long,
    progressPercent: Int,
    previewLetters: List<Char>,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progressPercent.coerceIn(0, 100)
    val smoothProgress by animateFloatAsState(
        targetValue = clampedProgress.toFloat(),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "transition_progress"
    )

    val ringRes = remember(clampedProgress) {
        when {
            clampedProgress >= 96 -> R.drawable.ui_ring_progress_100
            clampedProgress >= 85 -> R.drawable.ui_ring_progress_90
            clampedProgress >= 75 -> R.drawable.ui_ring_progress_80
            clampedProgress >= 65 -> R.drawable.ui_ring_progress_70
            clampedProgress >= 55 -> R.drawable.ui_ring_progress_60
            clampedProgress >= 45 -> R.drawable.ui_ring_progress_50
            clampedProgress >= 35 -> R.drawable.ui_ring_progress_40
            clampedProgress >= 25 -> R.drawable.ui_ring_progress_30
            clampedProgress >= 15 -> R.drawable.ui_ring_progress_20
            else -> R.drawable.ui_ring_progress_10
        }
    }

    val orbitLetters = remember(previewLetters) {
        if (previewLetters.size >= 8) {
            previewLetters.take(8)
        } else if (previewLetters.isNotEmpty()) {
            List(8) { idx -> previewLetters[idx % previewLetters.size] }
        } else {
            DEFAULT_ORBIT_LETTERS
        }
    }

    val tipIndex = remember(targetStageNumber) {
        ((targetStageNumber - 1L).coerceAtLeast(0L) % 4L).toInt()
    }
    val tipTitle = when (tipIndex) {
        0 -> stringResource(R.string.transition_tip_1_title)
        1 -> stringResource(R.string.transition_tip_2_title)
        2 -> stringResource(R.string.transition_tip_3_title)
        else -> stringResource(R.string.transition_tip_4_title)
    }
    val tipBody = when (tipIndex) {
        0 -> stringResource(R.string.transition_tip_1_body)
        1 -> stringResource(R.string.transition_tip_2_body)
        2 -> stringResource(R.string.transition_tip_3_body)
        else -> stringResource(R.string.transition_tip_4_body)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "stage_transition_fx")
    val orbitAngleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val sparkleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_alpha"
    )

    val tilePopScale by animateFloatAsState(
        targetValue = if (clampedProgress >= 5) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tile_pop"
    )

    val density = LocalDensity.current
    val stageTierPos = remember(targetStageNumber) {
        (((targetStageNumber - 1L).coerceAtLeast(0L) % 10L) + 1L).toInt()
    }
    val tierFraction = (stageTierPos / 10f).coerceIn(0.1f, 1f)

    val tileDrawables = remember {
        listOf(
            R.drawable.ui_transition_tile_light,
            R.drawable.ui_transition_tile_mid,
            R.drawable.ui_transition_tile_dark
        )
    }

    // Use LTR coordinate space for mapping to the baked 1080x1920 template background
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(LapisBorderDark)
                .testTag("stage_transition_screen")
        ) {
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }
            val templateAspect = 1080f / 1920f
            val containerAspect = if (containerH > 0f) containerW / containerH else templateAspect

            // Compute exact ContentScale.Crop bounding rect of the 9:16 template image
            val imgW: Float
            val imgH: Float
            if (containerAspect > templateAspect) {
                // Wider screen (tablet/landscape) -> fit height so flourishes stay intact
                imgH = containerH
                imgW = imgH * templateAspect
            } else {
                // Normal or tall phone -> crop horizontally to keep full vertical composition
                imgW = containerW
                imgH = containerH
            }
            val mapScale = if (containerAspect > templateAspect) {
                imgW
            } else {
                // On tall phones, ContentScale.Crop fills height and crops sides slightly
                maxOf(containerW, containerH * templateAspect)
            }
            val cropW = mapScale
            val cropH = if (containerAspect > templateAspect) containerH else maxOf(containerH, containerW / templateAspect)
            val cropLeft = (containerW - cropW) / 2f
            val cropTop = (containerH - cropH) / 2f

            // Background clean template matching mockup exactly
            Image(
                painter = painterResource(id = R.drawable.bg_stage_transition),
                contentDescription = null,
                contentScale = if (containerAspect > templateAspect) ContentScale.FillHeight else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            )

            // Reference metrics scaled from template dimensions
            val stageTitleCenterY = cropTop + cropH * 0.239f
            val centerX = cropLeft + cropW * 0.500f
            val centerY = cropTop + cropH * 0.481f
            val ringSizePx = minOf(containerW * 0.60f, cropH * 0.34f)
            val ringSizeDp = with(density) { ringSizePx.toDp() }
            val orbitRadiusPx = ringSizePx * 0.675f
            val tileSizeDp = with(density) { (ringSizePx * 0.225f).toDp() }
            val statusTopY = centerY + orbitRadiusPx + with(density) { (tileSizeDp * 0.72f).toPx() }
            val tipCenterY = cropTop + cropH * 0.844f
            val tipWidthDp = with(density) { minOf(containerW * 0.87f, cropW * 0.86f).toDp() }
            val tipHeightDp = with(density) { (cropH * 0.084f).toDp() }

            // 1. Dynamic Gold Stage Title ("مرحله ۲۴") centered between flourishes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (stageTitleCenterY - with(density) { 28.dp.toPx() }).roundToInt()
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val stageTitle = stringResource(
                        R.string.stage_label_format,
                        PersianDigits.format(targetStageNumber)
                    )
                    Text(
                        text = stageTitle,
                        style = TextStyle(
                            fontSize = with(density) { (ringSizePx * 0.195f).coerceIn(34.sp.toPx(), 48.sp.toPx()).toSp() },
                            fontWeight = FontWeight.Black,
                            brush = Brush.verticalGradient(
                                listOf(GoldHighlight, GoldBright, GoldRich, GoldShadow)
                            ),
                            shadow = Shadow(
                                color = WalnutDark.copy(alpha = 0.85f),
                                offset = Offset(0f, 5f),
                                blurRadius = 10f
                            ),
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("transition_stage_title")
                    )
                }
            }

            // 2. Center Golden Progress Ring + Book Glow + Orbiting Tiles + Percentage
            Box(
                modifier = Modifier
                    .size(ringSizeDp * 1.72f)
                    .offset {
                        val half = with(density) { (ringSizeDp * 1.72f).toPx() } / 2f
                        IntOffset((centerX - half).roundToInt(), (centerY - half).roundToInt())
                    },
                contentAlignment = Alignment.Center
            ) {
                // Soft ambient starburst shimmer behind ring
                Image(
                    painter = painterResource(id = R.drawable.ui_transition_sparkle_dots),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(ringSizeDp * 1.38f)
                        .graphicsLayer {
                            rotationZ = -orbitAngleDeg * 0.45f
                            scaleX = glowPulse
                            scaleY = glowPulse
                            alpha = sparkleAlpha * 0.68f
                        }
                )

                // Golden progress ring sprite (10%..100%)
                Image(
                    painter = painterResource(id = ringRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(ringSizeDp)
                        .graphicsLayer {
                            val boost = if (clampedProgress >= 96) glowPulse else 1f
                            scaleX = boost
                            scaleY = boost
                        }
                        .testTag("transition_progress_ring")
                )

                // Extra corner sparkle burst at completion / high progress
                Image(
                    painter = painterResource(id = R.drawable.ui_transition_sparkle_stars),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(ringSizeDp * 0.28f)
                        .offset(x = ringSizeDp * 0.42f, y = -ringSizeDp * 0.34f)
                        .alpha(sparkleAlpha)
                )
                Image(
                    painter = painterResource(id = R.drawable.ui_transition_sparkle_burst),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(ringSizeDp * 0.24f)
                        .offset(x = -ringSizeDp * 0.44f, y = ringSizeDp * 0.26f)
                        .alpha(0.4f + sparkleAlpha * 0.5f)
                )

                // Percentage readout tucked right under the open book inside the ring
                Text(
                    text = "${PersianDigits.format(smoothProgress.roundToInt())}٪",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        shadow = Shadow(
                            color = LapisBorderDark.copy(alpha = 0.9f),
                            offset = Offset(0f, 3f),
                            blurRadius = 6f
                        )
                    ),
                    color = GoldHighlight,
                    maxLines = 1,
                    modifier = Modifier
                        .offset(y = ringSizeDp * 0.255f)
                        .testTag("transition_progress_percent")
                )

                // 8 Orbiting wooden letter tiles around the ring
                orbitLetters.forEachIndexed { index, ch ->
                    val baseAngleDeg = (index * 45f) - 90f + orbitAngleDeg
                    val angleRad = baseAngleDeg * (PI / 180.0)
                    val tx = (orbitRadiusPx * cos(angleRad)).toFloat()
                    val ty = (orbitRadiusPx * sin(angleRad)).toFloat()
                    val tiltDeg = (sin((index * 1.15f + orbitAngleDeg * 0.03f).toDouble()) * 11.0).toFloat()
                    val tileRes = tileDrawables[index % tileDrawables.size]
                    val staggerFactor = ((smoothProgress / 100f) * 1.6f - index * 0.08f).coerceIn(0.45f, 1f)

                    Box(
                        modifier = Modifier
                            .size(tileSizeDp)
                            .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                            .graphicsLayer {
                                val s = tilePopScale * staggerFactor
                                scaleX = s
                                scaleY = s
                                rotationZ = tiltDeg
                            }
                            .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = WalnutDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = tileRes),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = ch.toString(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = with(density) { (tileSizeDp.toPx() * 0.50f).coerceIn(18.sp.toPx(), 26.sp.toPx()).toSp() },
                                shadow = Shadow(
                                    color = ParchmentInner.copy(alpha = 0.55f),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 2f
                                )
                            ),
                            color = InkDarkBrown,
                            maxLines = 1
                        )
                    }
                }
            }

            // 3. Status Caption ("در حال چیدن حروف..." / "لطفاً کمی صبر کنید")
            val clampedStatusY = minOf(
                statusTopY,
                tipCenterY - with(density) { tipHeightDp.toPx() } * 0.5f - with(density) { 58.dp.toPx() }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, clampedStatusY.roundToInt()) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = stringResource(R.string.transition_arranging_letters),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.7f),
                                offset = Offset(0f, 2f),
                                blurRadius = 6f
                            )
                        ),
                        color = ParchmentInner,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.transition_please_wait),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp
                        ),
                        color = ParchmentInner.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
            }

            // 4. Tip text inside the baked dark-blue gold-framed plaque
            Box(
                modifier = Modifier
                    .width(tipWidthDp)
                    .height(tipHeightDp)
                    .offset {
                        val x = ((containerW - with(density) { tipWidthDp.toPx() }) / 2f).roundToInt()
                        val y = (tipCenterY - with(density) { tipHeightDp.toPx() } / 2f).roundToInt()
                        IntOffset(x, y)
                    }
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tipTitle,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            ),
                            color = GoldHighlight,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tipBody,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp
                            ),
                            color = ParchmentInner.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 5. Bottom 10-Stage Milestone Progress Track + Stage Badges (23 -> 24 -> Trophy)
            val barCenterY = cropTop + cropH * 0.959f
            val trackStartX = cropLeft + cropW * 0.062f
            val trackWidthPx = cropW * 0.525f
            val trackWidthDp = with(density) { trackWidthPx.toDp() }
            val badgesStartX = cropLeft + cropW * 0.618f
            val badgesWidthDp = with(density) { (cropW * 0.250f).toDp() }

            // Glowing golden progress fill inside baked track
            Box(
                modifier = Modifier
                    .width(trackWidthDp)
                    .height(26.dp)
                    .offset {
                        IntOffset(
                            x = trackStartX.roundToInt(),
                            y = (barCenterY - with(density) { 13.dp.toPx() }).roundToInt()
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(tierFraction)
                        .height(14.dp)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_transition_progress_bar),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.CenterStart,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Golden milestone stars along the 10-stage tier bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(2, 4, 6, 8).forEach { milestone ->
                        val reached = stageTierPos >= milestone
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (reached) GoldHighlight else GoldShadow.copy(alpha = 0.40f),
                            modifier = Modifier
                                .size(15.dp)
                                .offset(y = if (milestone % 4 == 2) (-10).dp else 10.dp)
                        )
                    }
                }
            }

            // Stage Transition Circular Badges (from -> target ->) leading into the baked Trophy
            Row(
                modifier = Modifier
                    .width(badgesWidthDp)
                    .offset {
                        IntOffset(
                            x = badgesStartX.roundToInt(),
                            y = (barCenterY - with(density) { 16.dp.toPx() }).roundToInt()
                        )
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StageMiniBadge(number = fromStageNumber, highlighted = false)
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(14.dp)
                )
                StageMiniBadge(number = targetStageNumber, highlighted = true)
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StageMiniBadge(
    number: Long,
    highlighted: Boolean
) {
    val bgBrush = if (highlighted) {
        Brush.verticalGradient(listOf(GoldHighlight, GoldRich))
    } else {
        Brush.verticalGradient(listOf(GoldBright.copy(alpha = 0.85f), GoldShadow))
    }
    Box(
        modifier = Modifier
            .size(if (highlighted) 30.dp else 26.dp)
            .shadow(if (highlighted) 4.dp else 2.dp, CircleShape, ambientColor = WalnutDark)
            .clip(CircleShape)
            .background(bgBrush)
            .border(
                width = if (highlighted) 1.6.dp else 1.dp,
                color = if (highlighted) Color.White.copy(alpha = 0.85f) else GoldHighlight.copy(alpha = 0.7f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = PersianDigits.format(number),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = if (highlighted) 10.5.sp else 9.5.sp
            ),
            color = InkDarkBrown,
            maxLines = 1,
            softWrap = false
        )
    }
}
