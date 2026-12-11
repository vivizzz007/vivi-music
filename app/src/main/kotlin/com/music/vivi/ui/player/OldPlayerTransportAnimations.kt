/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.player

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.isFinished
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.vivi.R

private fun smoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun Modifier.observePress(enabled: Boolean, onPressedChange: (Boolean) -> Unit): Modifier =
    pointerInput(enabled) {
        if (!enabled) {
            onPressedChange(false)
            return@pointerInput
        }
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onPressedChange(true)
            waitForUpOrCancellation(pass = PointerEventPass.Initial)
            onPressedChange(false)
        }
    }

@Composable
fun Modifier.oldPlayerPressCircle(
    tint: Color,
    enabled: Boolean = true,
    diameter: Dp = 60.dp,
): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val opacity = remember { Animatable(0f) }

    LaunchedEffect(pressed, enabled) {
        if (!enabled) {
            opacity.snapTo(0f)
        } else if (pressed) {
            opacity.animateTo(1f, tween(45, easing = LinearOutSlowInEasing))
        } else {
            opacity.animateTo(0f, tween(100, delayMillis = 90))
        }
    }

    return this
        .observePress(enabled) { pressed = it }
        .drawWithCache {
            val radius = diameter.toPx() / 2f
            val fill = tint.copy(alpha = tint.alpha * 0.08f)
            val brush = Brush.radialGradient(
                0f to fill,
                0.92f to fill,
                1f to tint.copy(alpha = 0f),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = radius,
            )
            onDrawBehind {
                if (enabled && opacity.value > 0f) drawCircle(brush, radius = radius, alpha = opacity.value)
            }
        }
}

@Composable
fun OldPlayerPlayPauseIcon(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val phase = remember { Animatable(if (isPlaying) 1f else 0f, visibilityThreshold = 0.0001f) }
    LaunchedEffect(isPlaying) {
        phase.animateTo(
            targetValue = if (isPlaying) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 170f, visibilityThreshold = 0.0001f),
        )
    }

    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(100, easing = LinearOutSlowInEasing),
        label = "oldPlayPausePress",
    )

    val playPainter = painterResource(R.drawable.ic_player_play)
    val pausePainter = painterResource(R.drawable.ic_player_pause)

    Box(
        modifier = modifier
            .observePress(true) { pressed = it }
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
    ) {
        for (isPause in listOf(false, true)) {
            Image(
                painter = if (isPause) pausePainter else playPainter,
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val weight = if (isPause) phase.value else 1f - phase.value
                        alpha = smoothStep(weight)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val r = size.width * 0.16f * (1f - weight.coerceIn(0f, 1f))
                            renderEffect = if (alpha > 0f && r > 0f) BlurEffect(r, r, TileMode.Decal) else null
                        }
                        val s = weight.coerceIn(0.35f, 1.08f)
                        scaleX = s
                        scaleY = s
                    },
            )
        }
    }
}

private fun findSkipPath(group: VectorGroup, ox: Float = 0f, oy: Float = 0f): Triple<List<PathNode>, Float, Float>? {
    val tx = ox + group.translationX
    val ty = oy + group.translationY
    for (i in 0 until group.size) {
        when (val node = group[i]) {
            is VectorPath -> return Triple(node.pathData, tx, ty)
            is VectorGroup -> findSkipPath(node, tx, ty)?.let { return it }
        }
    }
    return null
}

@Composable
fun OldPlayerSkipButton(
    @DrawableRes iconRes: Int,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var cycles by remember { mutableStateOf(AnimationState(0f)) }
    var targetCycles by remember { mutableFloatStateOf(0f) }
    var taps by remember { mutableIntStateOf(0) }

    LaunchedEffect(taps) {
        val distance = targetCycles - cycles.value
        if (distance > 0f) {
            val continuing = !cycles.isFinished
            val velocity = if (continuing && cycles.velocity > 0f) cycles.velocity else distance * 1000f / 600f
            val duration = minOf(600, (2f * distance * 1000f / velocity).toInt()).coerceAtLeast(1)
            val slope = (velocity * duration / (distance * 1000f)).coerceIn(0f, 2f)
            cycles.animateTo(
                targetValue = targetCycles,
                animationSpec = tween(
                    durationMillis = duration,
                    easing = Easing { t -> (slope - 1f) * t * t * t + 2f * (1f - slope) * t * t + slope * t },
                ),
                sequentialAnimation = continuing,
            )
        }
    }

    val vector = ImageVector.vectorResource(iconRes)
    val split = remember(vector) {
        findSkipPath(vector.root)?.let { (nodes, ox, oy) ->
            val cut = nodes.indexOfLast { it is PathNode.MoveTo }
            if (cut > 0) {
                val back = nodes.subList(0, cut).toPath()
                val front = nodes.subList(cut, nodes.size).toPath()
                listOf(back, front, back.getBounds().center, front.getBounds().center, ox, oy)
            } else null
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .oldPlayerPressCircle(tint = color, enabled = enabled)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = {
                    val boundary = cycles.value - cycles.value % 1f + 1f
                    targetCycles = if (cycles.value < targetCycles) boundary + 1f else boundary
                    taps++
                    onClick()
                },
            )
            .alpha(if (enabled) 1f else 0.5f),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = modifier.drawWithContent {
                val p = cycles.value % 1f
                if (split == null || p == 0f || p >= 0.90f) {
                    drawContent()
                } else {
                    val back = split[0] as androidx.compose.ui.graphics.Path
                    val front = split[1] as androidx.compose.ui.graphics.Path
                    val backCenter = split[2] as Offset
                    val frontCenter = split[3] as Offset
                    val ox = split[4] as Float
                    val oy = split[5] as Float

                    val frontT = (p / 0.35f).coerceIn(0f, 1f)
                    val frontScale = 1f - smoothStep(frontT)
                    val travelT = (p / 0.90f).coerceIn(0f, 1f)
                    val travel = travelT + travelT * travelT * (1f - travelT)
                    val newGrowth = smoothStep((p - 0.28f) / 0.62f)

                    scale(size.width / vector.viewportWidth, size.height / vector.viewportHeight, Offset.Zero) {
                        translate(ox, oy) {
                            if (frontScale > 0f) {
                                scale(frontScale, pivot = frontCenter) {
                                    drawPath(front, color, alpha = 1f - smoothStep(frontT * frontT))
                                }
                            }
                            translate((frontCenter.x - backCenter.x) * travel, (frontCenter.y - backCenter.y) * travel) {
                                drawPath(back, color)
                            }
                            if (newGrowth > 0f) {
                                scale(newGrowth, pivot = backCenter) { drawPath(back, color, alpha = newGrowth) }
                            }
                        }
                    }
                }
            },
        )
    }
}
