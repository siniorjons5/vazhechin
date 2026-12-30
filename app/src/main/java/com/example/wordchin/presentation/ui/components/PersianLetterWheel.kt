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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.example.wordchin.presentation.UiLetter
import com.example.wordchin.presentation.ui.theme.WheelSkinRegistry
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

private const val TOTAL_WHEEL_SLOTS = 8               // Every stage wheel always has exactly 8 slots
private const val IDLE_NUDGE_INTERVAL_SEC = 10.0f    // Gentle nudge every 10 seconds when idle
private const val IDLE_NUDGE_DURATION_SEC = 0.85f    // Smooth cubic ease duration
private const val IDLE_NUDGE_ANGLE_RAD = 0.38f       // Small ~22-degree nudge
private const val FLING_THRESHOLD_RAD = 9.0f         // Unused; tiles stay permanently docked in wheel
private const val MAX_SPIN_SPEED_RAD = 28.0f         // Maximum spinner speed
private const val MAX_HOLD_SPIN_SPEED_RAD = 24.0f    // Soothing max speed during center press-and-hold
private const val HOLD_SPIN_START_DELAY_SEC = 0.08f  // Immediate gentle response when holding center
private const val CENTER_TAP_SPIN_SPEED_RAD = 12.0f  // Smooth launch speed on quick center tap
private const val CENTER_TAP_BOOST_RAD = 5.5f        // Extra boost per repeated center tap
private const val SPIN_FRICTION_PER_SEC = 0.62f      // Realistic low-friction fidget-spinner coast decay
private const val SCATTER_DAMPING_PER_SEC = 4.0f     // Unused; kept for constant compatibility
private const val REGRAB_SPIN_SPEED_RAD = 2.2f       // Below this speed, wheel is nearly at rest

/**
 * Interactive 8-slot Persian gem-inlaid wooden spinner wheel supporting up to 8 reusable letters.
 *
 * Features:
 * - Uses only the 6 user-provided 8-slot wooden wheels (no classic fallback wheel).
 * - Fills empty slots (< 8 unique letters) with real precious gemstone sprites locked to the wheel.
 * - Rests calmly and performs only a gentle, subtle nudge every 10 seconds when idle.
 * - Can be grabbed/stopped or spun smoothly from anywhere on the wheel or center hub.
 * - Letters and decorative gemstones stay permanently locked inside their wheel slots at all spin speeds.
 * - Letter glyphs remain upright at all rotation angles for effortless Persian readability.
 * - NO selection order numbers displayed on or next to letters.
 */
@Composable
fun PersianLetterWheel(
    letters: List<UiLetter>,
    onLetterClick: (String) -> Unit,
    onCenterDoubleTap: () -> Unit = {},
    enabled: Boolean = true,
    isNightMode: Boolean = false,
    wheelSkinId: Int = WheelSkinRegistry.DEFAULT_SKIN_ID,
    modifier: Modifier = Modifier
) {
    val latestOnLetterClick by rememberUpdatedState(onLetterClick)
    val latestOnCenterDoubleTap by rememberUpdatedState(onCenterDoubleTap)
    val latestEnabled by rememberUpdatedState(enabled)
    val wheelSkin = remember(wheelSkinId) { WheelSkinRegistry.optionFor(wheelSkinId) }
    val letterIdsKey = remember(letters) { letters.map { it.id } }
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val tileStates = remember { mutableStateListOf<WheelTilePhysics>() }
    var wheelAngleRad by remember { mutableFloatStateOf(0f) }
    var angularVelocity by remember { mutableFloatStateOf(0f) }
    var isHoldingWheel by remember { mutableStateOf(false) }
    var isCenterHoldAccelerating by remember { mutableStateOf(false) }
    var centerHoldElapsedSec by remember { mutableFloatStateOf(0f) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    var idleElapsedSec by remember { mutableFloatStateOf(0f) }
    var nudgeElapsedSec by remember { mutableFloatStateOf(-1f) }
    var nudgeStartAngleRad by remember { mutableFloatStateOf(0f) }
    var nudgeDirection by remember { mutableFloatStateOf(1f) }
    var centerTapDirection by remember { mutableFloatStateOf(1f) }
    var lastCenterTapMs by remember { mutableStateOf(0L) }

    // Synchronize physics state list whenever the stage's letter pool or selected skin changes
    LaunchedEffect(letterIdsKey, wheelSkin.id) {
        tileStates.clear()
        letters.take(TOTAL_WHEEL_SLOTS).forEachIndexed { idx, letter ->
            val angle = (wheelSkin.slotAngleOffsetRad + (idx * 2.0 * PI / TOTAL_WHEEL_SLOTS) - PI / 2.0).toFloat()
            tileStates.add(WheelTilePhysics(letter.id, angle))
        }
        wheelAngleRad = 0f
        angularVelocity = 0f
        isHoldingWheel = false
        isCenterHoldAccelerating = false
        centerHoldElapsedSec = 0f
        draggingTileId = null
        idleElapsedSec = 0f
        nudgeElapsedSec = -1f
        nudgeDirection = 1f
    }

    val anyDetached = tileStates.any { it.isDetached }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Reserve generous space on each side so the Hint & System Clock icons breathe comfortably away from the wheel
        val availableCenterWidth = (maxWidth - 172.dp).coerceAtLeast(160.dp)
        val wheelSize = min(availableCenterWidth, maxHeight - 8.dp).coerceIn(160.dp, 224.dp)
        // Use measured per-skin socket geometry so circular letter medallions seat flush inside sockets
        val builtInPadDiameter = (wheelSize * wheelSkin.padDiameterRatio).coerceIn(34.dp, 58.dp)
        val padSize = builtInPadDiameter.coerceAtLeast(48.dp)
        val orbitRadius = (wheelSize / 2f) * wheelSkin.slotOrbitRatio
        val outerPx = with(density) { (wheelSize / 2f).toPx() }
        val orbitPx = with(density) { orbitRadius.toPx() }
        val padPx = with(density) { padSize.toPx() }

        // Keep scattered tiles visibly and touchably strictly inside this full-area Box
        val scatterMaxX = with(density) { ((maxWidth / 2f) - (padSize / 2f) - 4.dp).coerceAtLeast(wheelSize / 2f).toPx() }
        val scatterMaxY = with(density) { ((maxHeight / 2f) - (padSize / 2f) - 4.dp).coerceAtLeast(wheelSize / 2f).toPx() }

        // Continuous physics loop: gentle auto-spin, inertial coasting, centrifugal fling
        LaunchedEffect(letterIdsKey, orbitPx, scatterMaxX, scatterMaxY) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                val hasDetached = tileStates.any { it.isDetached }

                if (isCenterHoldAccelerating) {
                    // Soothing fidget-spinner hold: start slow, progressively accelerate up to max speed
                    idleElapsedSec = 0f
                    nudgeElapsedSec = -1f
                    centerHoldElapsedSec += dt
                    if (centerHoldElapsedSec >= HOLD_SPIN_START_DELAY_SEC) {
                        val activeHold = centerHoldElapsedSec - HOLD_SPIN_START_DELAY_SEC
                        val currentSpeed = abs(angularVelocity)
                        val accelRate = 2.4f + (activeHold * 3.6f).coerceAtMost(14.0f)
                        val nextSpeed = (currentSpeed + accelRate * dt)
                            .coerceAtMost(MAX_HOLD_SPIN_SPEED_RAD)
                        angularVelocity = centerTapDirection * nextSpeed
                        wheelAngleRad = wrapAngle(wheelAngleRad + angularVelocity * dt)
                    }
                } else if (!isHoldingWheel) {
                    val omegaAbs = abs(angularVelocity)
                    if (omegaAbs > 0.03f) {
                        // Coast smoothly to a complete stop like a real low-friction fidget spinner
                        nudgeElapsedSec = -1f
                        idleElapsedSec = 0f
                        angularVelocity *= exp(-SPIN_FRICTION_PER_SEC * dt)
                        if (abs(angularVelocity) <= 0.03f) {
                            angularVelocity = 0f
                        }
                        wheelAngleRad = wrapAngle(wheelAngleRad + angularVelocity * dt)
                    } else {
                        angularVelocity = 0f
                        if (hasDetached) {
                            nudgeElapsedSec = -1f
                            idleElapsedSec = 0f
                        } else if (nudgeElapsedSec >= 0f) {
                            // Animate gentle small nudge using smooth cubic ease-in-out
                            nudgeElapsedSec += dt
                            val progress = (nudgeElapsedSec / IDLE_NUDGE_DURATION_SEC).coerceIn(0f, 1f)
                            val eased = if (progress < 0.5f) {
                                4f * progress * progress * progress
                            } else {
                                val f = -2f * progress + 2f
                                1f - (f * f * f) / 2f
                            }
                            wheelAngleRad = wrapAngle(nudgeStartAngleRad + nudgeDirection * IDLE_NUDGE_ANGLE_RAD * eased)
                            if (progress >= 1f) {
                                nudgeElapsedSec = -1f
                                idleElapsedSec = 0f
                            }
                        } else {
                            // Rest calmly for 10 seconds before the next subtle nudge
                            idleElapsedSec += dt
                            if (idleElapsedSec >= IDLE_NUDGE_INTERVAL_SEC) {
                                idleElapsedSec = 0f
                                nudgeElapsedSec = 0f
                                nudgeStartAngleRad = wheelAngleRad
                                nudgeDirection = if (nudgeDirection >= 0f) 1f else -1f
                            }
                        }
                    }
                } else {
                    idleElapsedSec = 0f
                    nudgeElapsedSec = -1f
                }

                // Letters always stay permanently docked inside the wheel — never fling or detach outside!
                for (tile in tileStates) {
                    if (tile.isDetached) {
                        tile.isDetached = false
                        tile.freeX = 0f
                        tile.freeY = 0f
                        tile.velX = 0f
                        tile.velY = 0f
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
                .pointerInput(letterIdsKey, wheelSkin.id, outerPx, orbitPx, padPx, scatterMaxX, scatterMaxY) {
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

                        val isCenterHubDown = pressedDocked == null && distDown <= outerPx * 0.44f
                        val preDownVelocity = angularVelocity

                        idleElapsedSec = 0f
                        nudgeElapsedSec = -1f
                        var isSpinDragging = pressedDocked == null && !isCenterHubDown
                        if (isCenterHubDown) {
                            // Holding the center smoothly spins up the fidget spinner from current speed or rest
                            isHoldingWheel = true
                            isCenterHoldAccelerating = true
                            centerHoldElapsedSec = 0f
                            if (abs(preDownVelocity) > 0.6f) {
                                centerTapDirection = sign(preDownVelocity)
                            }
                        } else if (isSpinDragging) {
                            // Grabbing the outer rim brakes immediately like a real spinner
                            isHoldingWheel = true
                            isCenterHoldAccelerating = false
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
                                } else if (isCenterHoldAccelerating) {
                                    val holdSec = centerHoldElapsedSec
                                    isCenterHoldAccelerating = false
                                    isHoldingWheel = false
                                    if (holdSec < 0.25f && totalMoveDist <= touchSlop) {
                                        val nowMs = change.uptimeMillis
                                        if (latestEnabled && nowMs - lastCenterTapMs in 40L..340L) {
                                            // Double-tap on center hub submits the selected word!
                                            lastCenterTapMs = 0L
                                            latestOnCenterDoubleTap()
                                        } else {
                                            lastCenterTapMs = nowMs
                                            // Single quick tap on center gives a gentle soothing push/boost
                                            val spinDir = when {
                                                abs(preDownVelocity) > 0.6f -> sign(preDownVelocity)
                                                else -> {
                                                    val dir = centerTapDirection
                                                    centerTapDirection = -dir
                                                    dir
                                                }
                                            }
                                            val nextSpeed = if (abs(preDownVelocity) > 1.2f) {
                                                (abs(preDownVelocity) + CENTER_TAP_BOOST_RAD)
                                                    .coerceAtMost(MAX_SPIN_SPEED_RAD)
                                            } else {
                                                CENTER_TAP_SPIN_SPEED_RAD
                                            }
                                            angularVelocity = spinDir * nextSpeed
                                        }
                                    }
                                    // Otherwise keep the accelerated velocity so it coasts naturally with inertia!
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
                                isCenterHoldAccelerating = false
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
                                if (curDist > 6f) {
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
            // Rotating 8-slot gem-inlaid wooden wheel base.
            // Drawn inside a single Canvas at zIndex 0f; wheelAngleRad is read in draw phase to stay locked 1:1 with letters & gems.
            val skinDrawable = wheelSkin.drawableRes
            val context = LocalContext.current
            val skinBitmap = remember(context, skinDrawable) {
                ImageBitmap.imageResource(res = context.resources, id = skinDrawable)
            }
            Canvas(
                modifier = Modifier
                    .size(wheelSize)
                    .zIndex(0f)
            ) {
                val rotationDegrees = (wheelAngleRad * 180.0 / PI).toFloat()
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f
                val drawDiameter = (outerR * 2f).roundToInt().coerceAtLeast(1)
                val dstOffset = IntOffset(
                    ((size.width - drawDiameter) / 2f).roundToInt(),
                    ((size.height - drawDiameter) / 2f).roundToInt()
                )
                val dstSize = IntSize(drawDiameter, drawDiameter)

                // Subtle static drop shadow rim underneath the spinning wheel
                drawCircle(
                    color = WalnutDark.copy(alpha = 0.28f),
                    radius = outerR - 1.dp.toPx(),
                    center = Offset(center.x, center.y + 3.dp.toPx())
                )

                val circleClipPath = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = center.x - outerR,
                            top = center.y - outerR,
                            right = center.x + outerR,
                            bottom = center.y + outerR
                        )
                    )
                }
                clipPath(circleClipPath) {
                    rotate(degrees = rotationDegrees, pivot = center) {
                        drawImage(
                            image = skinBitmap,
                            dstOffset = dstOffset,
                            dstSize = dstSize,
                            filterQuality = FilterQuality.Medium
                        )
                    }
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

            // Dedicated top overlay Box guarantees letters & real gemstones always render above the wheel
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f),
                contentAlignment = Alignment.Center
            ) {
                val activeLetters = letters.take(TOTAL_WHEEL_SLOTS)
                val stageGemDrawables = remember(letterIdsKey) {
                    val gems = WheelSkinRegistry.GEMSTONE_DRAWABLES
                    val seed = kotlin.math.abs(letterIdsKey.joinToString("").hashCode())
                    val picked = mutableListOf<Int>()
                    var idx = seed % gems.size
                    repeat(TOTAL_WHEEL_SLOTS) { step ->
                        picked.add(gems[(idx + step * 3) % gems.size])
                    }
                    picked
                }

                // Fill leftover empty slots (< 8 unique letters) with real precious gemstone sprites
                if (activeLetters.size < TOTAL_WHEEL_SLOTS) {
                    for (slotIdx in activeLetters.size until TOTAL_WHEEL_SLOTS) {
                        val slotBaseAngle = (wheelSkin.slotAngleOffsetRad + (slotIdx * 2.0 * PI / TOTAL_WHEEL_SLOTS) - PI / 2.0).toFloat()
                        val gemRes = stageGemDrawables[slotIdx % stageGemDrawables.size]
                        WheelGemstoneFiller(
                            gemDrawableRes = gemRes,
                            gemSizeDp = (builtInPadDiameter * wheelSkin.gemDiameterRatio).coerceIn(28.dp, 54.dp),
                            modifier = Modifier
                                .zIndex(0.5f)
                                .graphicsLayer {
                                    val angle = wheelAngleRad + slotBaseAngle
                                    translationX = orbitPx * cos(angle)
                                    translationY = orbitPx * sin(angle)
                                }
                        )
                    }
                }

                // Letter pads (sub-pixel GPU translation reads wheelAngleRad in draw/layer phase -> zero spin lag!)
                activeLetters.forEachIndexed { idx, letter ->
                    WheelLetterPad(
                        letter = letter,
                        padSizeDp = builtInPadDiameter,
                        isDetached = false,
                        isBeingDragged = false,
                        useBuiltInPad = true,
                        enabled = enabled,
                        isNightMode = isNightMode,
                        onAccessibleClick = { latestOnLetterClick(letter.id) },
                        modifier = Modifier
                            .zIndex(1f)
                            .graphicsLayer {
                                val currentPhysics = tileStates.getOrNull(idx)
                                val baseAngle = currentPhysics?.localAngle
                                    ?: (wheelSkin.slotAngleOffsetRad + (idx * 2.0 * PI / TOTAL_WHEEL_SLOTS) - PI / 2.0).toFloat()
                                val angle = wheelAngleRad + baseAngle
                                translationX = orbitPx * cos(angle)
                                translationY = orbitPx * sin(angle)
                            }
                    )
                }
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
    useBuiltInPad: Boolean = false,
    enabled: Boolean,
    isNightMode: Boolean = false,
    onAccessibleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetScale = when {
        isBeingDragged -> 1.16f
        isDetached -> 1.04f
        letter.isSelected -> 1.08f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 120),
        label = "pad_scale"
    )
    val drawableRes = remember(letter.char, letter.isSelected) {
        if (letter.isSelected) {
            PersianLetterDrawable.selectedDrawableFor(letter.char)
                ?: PersianLetterDrawable.drawableFor(letter.char)
        } else {
            PersianLetterDrawable.drawableFor(letter.char)
        }
    }

    Box(
        modifier = modifier
            .testTag("letter_tile_${letter.id}")
            .size((padSizeDp * 1.18f).coerceAtLeast(48.dp))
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
        // Outer golden/turquoise halo when selected OR dragged
        if (letter.isSelected || isDetached) {
            val haloColor = if (isDetached) GoldBright else GoldBright
            val haloMaxAlpha = if (isNightMode) 0.45f else 0.72f
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloColor.copy(alpha = haloMaxAlpha),
                            haloColor.copy(alpha = haloMaxAlpha * 0.40f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension / 2f
                )
            }
        }

        if (useBuiltInPad) {
            // Render full circular embossed medallion (classic ivory/gold or glowing jewel when selected)
            // Jewel PNGs carry extra outer sparkle margin (82.2% vs 93.5% circle fill), so scale to match rim
            val medallionSize = if (letter.isSelected) padSizeDp * 1.18f else padSizeDp
            Box(
                modifier = Modifier.size(medallionSize),
                contentAlignment = Alignment.Center
            ) {
                if (drawableRes != null) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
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
        } else {
            // Cream carved wooden pad (classic wheel, detached flying tiles, or 5/7/8-letter stages)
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
}

@Composable
private fun WheelGemstoneFiller(
    @androidx.annotation.DrawableRes gemDrawableRes: Int,
    gemSizeDp: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(gemSizeDp + 4.dp)
            .semantics { contentDescription = "سنگ قیمتی تزئینی" },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(gemSizeDp)
                .shadow(elevation = 4.dp, shape = CircleShape, ambientColor = WalnutDark)
                .border(
                    width = 1.6.dp,
                    brush = Brush.verticalGradient(listOf(GoldBright, GoldRich, GoldShadow)),
                    shape = CircleShape
                )
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = gemDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
