package com.example.wordchin.presentation.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private class WheelTilePhysics(
    val id: String,
    initialLocalAngle: Float
) {
    var localAngle by mutableFloatStateOf(initialLocalAngle)
    var isDetached by mutableStateOf(false)
    var freeX by mutableFloatStateOf(0f)
    var freeY by mutableFloatStateOf(0f)
    var velX by mutableFloatStateOf(0f)
    var velY by mutableFloatStateOf(0f)
}

private const val AUTO_SPIN_SPEED_RAD = 0.18f        // Gentle idle rotation
private const val NIGHT_AUTO_SPIN_SPEED_RAD = 0.10f  // Even calmer idle rotation at night
private const val FLING_THRESHOLD_RAD = 9.0f         // Above this, tiles fly outward
private const val MAX_SPIN_SPEED_RAD = 26.0f         // Maximum spinner speed
private const val SPIN_FRICTION_PER_SEC = 1.25f      // Smooth fidget-spinner coast decay
private const val SCATTER_DAMPING_PER_SEC = 4.0f     // Flying tile air resistance
private const val REGRAB_SPIN_SPEED_RAD = 2.2f       // Below this speed, flung tiles settle nicely

/**
 * Interactive Persian wooden spinner wheel supporting 5 to 8 reusable letters.
 *
 * Features:
 * - Always gently auto-rotates at a calm speed when idle.
 * - Can be grabbed/stopped or spun rapidly from anywhere on the wheel or the center hub (like a fidget spinner).
 * - Above a speed threshold, centrifugal force flings letter tiles outward around the wheel.
 * - Once slowed or held still, flung tiles can be dragged back anywhere inside the wheel ring
 *   (no need to return to their original slot).
 * - Letter glyphs remain upright at all rotation angles for effortless Persian readability.
 * - NO selection order numbers displayed on or next to letters.
 */
@Composable
fun PersianLetterWheel(
    letters: List<UiLetter>,
    onLetterClick: (String) -> Unit,
    enabled: Boolean = true,
    isNightMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val latestOnLetterClick by rememberUpdatedState(onLetterClick)
    val latestEnabled by rememberUpdatedState(enabled)
    val idleSpinSpeed = if (isNightMode) NIGHT_AUTO_SPIN_SPEED_RAD else AUTO_SPIN_SPEED_RAD
    val latestIdleSpinSpeed by rememberUpdatedState(idleSpinSpeed)
    val letterIdsKey = remember(letters) { letters.map { it.id } }
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val tileStates = remember { mutableStateListOf<WheelTilePhysics>() }
    var wheelAngleRad by remember { mutableFloatStateOf(0f) }
    var angularVelocity by remember { mutableFloatStateOf(AUTO_SPIN_SPEED_RAD) }
    var isHoldingWheel by remember { mutableStateOf(false) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }

    // Synchronize physics state list whenever the stage's letter pool changes
    LaunchedEffect(letterIdsKey) {
        val count = letters.size.coerceAtLeast(1)
        tileStates.clear()
        letters.forEachIndexed { idx, letter ->
            val angle = ((idx * 2.0 * PI / count) - PI / 2.0).toFloat()
            tileStates.add(WheelTilePhysics(letter.id, angle))
        }
        wheelAngleRad = 0f
        angularVelocity = AUTO_SPIN_SPEED_RAD
        isHoldingWheel = false
        draggingTileId = null
    }

    val anyDetached = tileStates.any { it.isDetached }

    BoxWithConstraints(
        modifier = modifier.zIndex(if (anyDetached || draggingTileId != null) 12f else 2f),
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
        val outerPx = with(density) { (wheelSize / 2f).toPx() }
        val orbitPx = with(density) { orbitRadius.toPx() }
        val padPx = with(density) { padSize.toPx() }

        // Keep scattered tiles visibly around the wheel without going off-screen
        val scatterMaxX = with(density) { ((wheelSize / 2f) + 64.dp).toPx() }
        val scatterMaxY = with(density) { ((wheelSize / 2f) + 62.dp).toPx() }

        // Continuous physics loop: gentle auto-spin, inertial coasting, centrifugal fling
        LaunchedEffect(letterIdsKey, orbitPx, scatterMaxX, scatterMaxY) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                val hasDetached = tileStates.any { it.isDetached }

                if (!isHoldingWheel) {
                    val omegaAbs = abs(angularVelocity)
                    if (hasDetached) {
                        // Coast smoothly to a stop so the user can calmly drag tiles back in
                        if (omegaAbs > 0.03f) {
                            angularVelocity *= exp(-SPIN_FRICTION_PER_SEC * dt)
                        } else {
                            angularVelocity = 0f
                        }
                    } else if (omegaAbs > latestIdleSpinSpeed + 0.04f) {
                        // Decelerate from a manual flick back down to the calm auto-spin speed
                        val dir = sign(angularVelocity)
                        val decayed = omegaAbs * exp(-SPIN_FRICTION_PER_SEC * dt)
                        angularVelocity = if (decayed < latestIdleSpinSpeed) {
                            dir * latestIdleSpinSpeed
                        } else {
                            dir * decayed
                        }
                    } else {
                        // Steady gentle auto-rotation
                        val targetDir = if (angularVelocity < -0.01f) -1f else 1f
                        angularVelocity = targetDir * latestIdleSpinSpeed
                    }
                    wheelAngleRad = wrapAngle(wheelAngleRad + angularVelocity * dt)
                }

                // Trigger centrifugal fling when spun faster than threshold
                if (abs(angularVelocity) >= FLING_THRESHOLD_RAD) {
                    val omega = angularVelocity
                    tileStates.forEachIndexed { idx, tile ->
                        if (!tile.isDetached) {
                            tile.isDetached = true
                            val worldAngle = wheelAngleRad + tile.localAngle
                            val cosA = cos(worldAngle)
                            val sinA = sin(worldAngle)
                            tile.freeX = orbitPx * cosA
                            tile.freeY = orbitPx * sinA

                            // Radial outward + tangential throw with slight natural spread
                            val spread = 0.85f + ((idx * 37) % 30) / 100f
                            val radialSpeed = (280f + abs(omega) * 18f) * spread
                            val tangentSpeed = omega * orbitPx * 0.16f
                            tile.velX = cosA * radialSpeed - sinA * tangentSpeed
                            tile.velY = sinA * radialSpeed + cosA * tangentSpeed
                        }
                    }
                }

                // Update physics for flying detached tiles (skip the one actively dragged by finger)
                val damping = exp(-SCATTER_DAMPING_PER_SEC * dt)
                for (tile in tileStates) {
                    if (tile.isDetached && tile.id != draggingTileId) {
                        if (abs(tile.velX) > 2f || abs(tile.velY) > 2f) {
                            tile.freeX += tile.velX * dt
                            tile.freeY += tile.velY * dt

                            // Soft bounce off surrounding play area boundary
                            if (tile.freeX > scatterMaxX) {
                                tile.freeX = scatterMaxX
                                tile.velX = -abs(tile.velX) * 0.45f
                            } else if (tile.freeX < -scatterMaxX) {
                                tile.freeX = -scatterMaxX
                                tile.velX = abs(tile.velX) * 0.45f
                            }
                            if (tile.freeY > scatterMaxY) {
                                tile.freeY = scatterMaxY
                                tile.velY = -abs(tile.velY) * 0.45f
                            } else if (tile.freeY < -scatterMaxY) {
                                tile.freeY = -scatterMaxY
                                tile.velY = abs(tile.velY) * 0.45f
                            }

                            tile.velX *= damping
                            tile.velY *= damping
                        } else {
                            tile.velX = 0f
                            tile.velY = 0f
                        }
                    }
                }
            }
        }

        val pulseTransition = rememberInfiniteTransition(label = "dock_ring_pulse")
        val ringPulse by pulseTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ring_alpha"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(letterIdsKey, outerPx, orbitPx, padPx, scatterMaxX, scatterMaxY) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val hitRadius = padPx * 0.65f

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val relDown = downPos - center
                        val distDown = hypot(relDown.x, relDown.y)

                        // 1. First check if grabbing a detached scattered tile to drag it back inside
                        val grabbedDetached = tileStates.lastOrNull { tile ->
                            tile.isDetached &&
                                hypot(relDown.x - tile.freeX, relDown.y - tile.freeY) <= hitRadius * 1.15f
                        }

                        if (grabbedDetached != null) {
                            draggingTileId = grabbedDetached.id
                            grabbedDetached.velX = 0f
                            grabbedDetached.velY = 0f
                            down.consume()

                            var lastPointer = downPos
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    // Drop check: if released inside the wheel, snap into wheel at dropped angle!
                                    val dropDist = hypot(grabbedDetached.freeX, grabbedDetached.freeY)
                                    if (dropDist <= outerPx + padPx * 0.45f) {
                                        val droppedWorldAngle = atan2(grabbedDetached.freeY, grabbedDetached.freeX)
                                        grabbedDetached.localAngle = wrapAngle(droppedWorldAngle - wheelAngleRad)
                                        grabbedDetached.isDetached = false
                                        grabbedDetached.freeX = 0f
                                        grabbedDetached.freeY = 0f
                                        grabbedDetached.velX = 0f
                                        grabbedDetached.velY = 0f
                                    }
                                    draggingTileId = null
                                    change.consume()
                                    break
                                }
                                if (change.positionChanged()) {
                                    val delta = change.position - lastPointer
                                    lastPointer = change.position
                                    grabbedDetached.freeX = (grabbedDetached.freeX + delta.x)
                                        .coerceIn(-scatterMaxX, scatterMaxX)
                                    grabbedDetached.freeY = (grabbedDetached.freeY + delta.y)
                                        .coerceIn(-scatterMaxY, scatterMaxY)
                                    change.consume()
                                }
                            }
                            return@awaitEachGesture
                        }

                        // 2. Check if pressing a docked tile (tap -> select letter, drag -> spin wheel)
                        val pressedDocked = tileStates.lastOrNull { tile ->
                            if (tile.isDetached) return@lastOrNull false
                            val worldA = wheelAngleRad + tile.localAngle
                            val tx = orbitPx * cos(worldA)
                            val ty = orbitPx * sin(worldA)
                            hypot(relDown.x - tx, relDown.y - ty) <= hitRadius
                        }

                        // 3. Only engage wheel spin if touching inside the wheel disc or a docked tile
                        if (pressedDocked == null && distDown > outerPx + 8f) {
                            return@awaitEachGesture
                        }

                        // Brake spinner immediately when grabbed/held (like a fidget spinner)
                        var isSpinDragging = pressedDocked == null
                        if (isSpinDragging) {
                            isHoldingWheel = true
                            angularVelocity = 0f
                        }

                        var prevAngle = atan2(relDown.y, relDown.x)
                        var prevTimeMs = down.uptimeMillis
                        var smoothedOmega = 0f
                        var totalMoveDist = 0f
                        var lastPos = downPos
                        var lastMoveTimeMs = down.uptimeMillis
                        var wasQuickTapCandidate = pressedDocked != null

                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!change.pressed) {
                                if (wasQuickTapCandidate && pressedDocked != null && latestEnabled) {
                                    // Clean tap on a docked letter pad!
                                    latestOnLetterClick(pressedDocked.id)
                                } else if (isSpinDragging) {
                                    val idleMs = change.uptimeMillis - lastMoveTimeMs
                                    angularVelocity = if (idleMs > 90L) {
                                        0f
                                    } else {
                                        smoothedOmega.coerceIn(-MAX_SPIN_SPEED_RAD, MAX_SPIN_SPEED_RAD)
                                    }
                                    isHoldingWheel = false
                                }
                                change.consume()
                                break
                            }

                            val curPos = change.position
                            val step = curPos - lastPos
                            val stepDist = hypot(step.x, step.y)
                            totalMoveDist += stepDist
                            lastPos = curPos

                            if (!isSpinDragging && totalMoveDist > touchSlop) {
                                isSpinDragging = true
                                wasQuickTapCandidate = false
                                isHoldingWheel = true
                                angularVelocity = 0f
                                val curRel = curPos - center
                                prevAngle = atan2(curRel.y, curRel.x)
                                prevTimeMs = change.uptimeMillis
                            }

                            if (isSpinDragging && change.positionChanged()) {
                                val curRel = curPos - center
                                val curDist = hypot(curRel.x, curRel.y)
                                val dtSec = ((change.uptimeMillis - prevTimeMs).coerceAtLeast(1L)) / 1000f

                                // Support spinning smoothly even from close to the center hub!
                                if (curDist > 12f) {
                                    val curAngle = atan2(curRel.y, curRel.x)
                                    val deltaAngle = shortestAngleDelta(prevAngle, curAngle)
                                    wheelAngleRad = wrapAngle(wheelAngleRad + deltaAngle)
                                    val instantOmega = (deltaAngle / dtSec)
                                        .coerceIn(-MAX_SPIN_SPEED_RAD, MAX_SPIN_SPEED_RAD)
                                    smoothedOmega = smoothedOmega * 0.45f + instantOmega * 0.55f
                                    angularVelocity = smoothedOmega
                                    prevAngle = curAngle
                                    lastMoveTimeMs = change.uptimeMillis
                                }
                                prevTimeMs = change.uptimeMillis
                                change.consume()
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Rotating wooden wheel base, inlays, star, and center spinner hub
            val rotationDegrees = (wheelAngleRad * 180.0 / PI).toFloat()
            Canvas(modifier = Modifier.size(wheelSize)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f

                // Static drop shadow rim underneath the spinning wheel
                drawCircle(
                    color = WalnutDark.copy(alpha = 0.25f),
                    radius = outerR,
                    center = Offset(center.x, center.y + 3.dp.toPx())
                )

                // Rotate the wheel body, inlays, star, and spinner hub ticks together
                rotate(degrees = rotationDegrees, pivot = center) {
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

                    // Decorative turquoise diamond inlays between letter slots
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

                    // Persian turquoise star surrounding the center spinner hub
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

                    // Inner wooden spinner hub medallion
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
                    // Subtle radial gold spokes so hub spinning is unmistakably tactile
                    for (k in 0 until 6) {
                        val spokeAngle = k * PI / 3.0
                        val r1 = medallionR * 0.32f
                        val r2 = medallionR * 0.78f
                        drawLine(
                            color = GoldBright.copy(alpha = 0.38f),
                            start = Offset(
                                center.x + (r1 * cos(spokeAngle)).toFloat(),
                                center.y + (r1 * sin(spokeAngle)).toFloat()
                            ),
                            end = Offset(
                                center.x + (r2 * cos(spokeAngle)).toFloat(),
                                center.y + (r2 * sin(spokeAngle)).toFloat()
                            ),
                            strokeWidth = 1.8.dp.toPx()
                        )
                    }
                    // Center spinner cap dot
                    drawCircle(
                        color = GoldBright.copy(alpha = 0.75f),
                        radius = medallionR * 0.16f,
                        center = center
                    )
                    drawCircle(
                        color = GoldBright.copy(alpha = 0.7f),
                        radius = medallionR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Gentle pulsing drop-zone ring when tiles have been flung outside
                if (anyDetached) {
                    val alpha = if (abs(angularVelocity) < REGRAB_SPIN_SPEED_RAD) ringPulse else 0.25f
                    drawCircle(
                        color = TurquoiseGlow.copy(alpha = alpha),
                        radius = outerR + 3.dp.toPx(),
                        center = center,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }
            }

            // Letter pads (docked tiles orbit with the wheel; flung tiles rest/drag freely around it)
            letters.forEachIndexed { idx, letter ->
                val physics = tileStates.getOrNull(idx)
                val xPx: Float
                val yPx: Float
                val isDetached = physics?.isDetached == true
                val isBeingDragged = draggingTileId == letter.id

                if (physics != null && physics.isDetached) {
                    xPx = physics.freeX
                    yPx = physics.freeY
                } else {
                    val angle = if (physics != null) {
                        wheelAngleRad + physics.localAngle
                    } else {
                        ((idx * 2.0 * PI / count) - PI / 2.0).toFloat() + wheelAngleRad
                    }
                    xPx = orbitPx * cos(angle)
                    yPx = orbitPx * sin(angle)
                }

                WheelLetterPad(
                    letter = letter,
                    padSizeDp = padSize,
                    isDetached = isDetached,
                    isBeingDragged = isBeingDragged,
                    enabled = enabled && !isDetached,
                    isNightMode = isNightMode,
                    onAccessibleClick = { latestOnLetterClick(letter.id) },
                    modifier = Modifier
                        .zIndex(if (isBeingDragged) 20f else if (isDetached) 10f else 1f)
                        .offset {
                            IntOffset(xPx.roundToInt(), yPx.roundToInt())
                        }
                )
            }
        }
    }
}

private fun wrapAngle(angle: Float): Float {
    val twoPi = (2.0 * PI).toFloat()
    var a = angle % twoPi
    if (a > PI.toFloat()) a -= twoPi
    if (a < -PI.toFloat()) a += twoPi
    return a
}

private fun shortestAngleDelta(from: Float, to: Float): Float {
    return wrapAngle(to - from)
}

@Composable
private fun WheelLetterPad(
    letter: UiLetter,
    padSizeDp: Dp,
    isDetached: Boolean,
    isBeingDragged: Boolean,
    enabled: Boolean,
    isNightMode: Boolean = false,
    onAccessibleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetScale = when {
        isBeingDragged -> 1.16f
        isDetached -> 1.04f
        letter.isSelected -> 1.06f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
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
                role = Role.Button
                contentDescription = if (isDetached) {
                    "حرف ${letter.displayString} (بکشید داخل چرخ)"
                } else {
                    "حرف ${letter.displayString}"
                }
                if (enabled) {
                    onClick {
                        onAccessibleClick()
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer turquoise halo when selected OR gold highlight when scattered/dragged
        if (letter.isSelected || isDetached) {
            val haloColor = if (isDetached) GoldBright else TurquoiseGlow
            val haloMaxAlpha = if (isNightMode) 0.52f else 0.85f
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloColor.copy(alpha = haloMaxAlpha),
                            haloColor.copy(alpha = haloMaxAlpha * 0.42f),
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
                    elevation = if (isBeingDragged) 10.dp else if (letter.isSelected || isDetached) 6.dp else 3.dp,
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
                    width = if (letter.isSelected || isBeingDragged) 2.5.dp else 1.8.dp,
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
