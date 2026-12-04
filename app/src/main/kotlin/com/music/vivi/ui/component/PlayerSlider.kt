/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

const val DEFAULT_PLAYER_SLIDER_THICKNESS = 1.0f
const val MIN_PLAYER_SLIDER_THICKNESS = 0.4f
const val MAX_PLAYER_SLIDER_THICKNESS = 2.0f

/** Clamps and snaps player slider thickness scale to 10% increments within safe bounds. */
fun sanitizePlayerSliderThickness(scale: Float): Float {
    val clamped = if (scale.isFinite()) {
        scale.coerceIn(MIN_PLAYER_SLIDER_THICKNESS, MAX_PLAYER_SLIDER_THICKNESS)
    } else {
        DEFAULT_PLAYER_SLIDER_THICKNESS
    }
    return (clamped * 10f).roundToInt() / 10f
}

/** Returns true when [scale] resolves to the default 100% slider thickness. */
fun isDefaultPlayerSliderThickness(scale: Float): Boolean =
    (sanitizePlayerSliderThickness(scale) * 100f).roundToInt() == 100

/** Scaled track height for the Material 3 `SliderStyle.DEFAULT` seek bar. */
fun scaledDefaultSliderTrackHeight(scale: Float): Dp =
    16.dp * sanitizePlayerSliderThickness(scale)

/** Scaled stroke width for wavy/squiggly sliders from each style's [base] stroke. */
fun scaledWavySliderStrokeWidth(base: Dp, scale: Float): Dp =
    base * sanitizePlayerSliderThickness(scale)

/** Scaled thumb radius balanced with thicker or thinner wavy slider strokes. */
fun scaledWavySliderThumbRadius(scale: Float): Dp =
    6.dp + 2.dp * sanitizePlayerSliderThickness(scale)

/**
 * Ensures `LinearWavyProgressIndicator` keeps enough vertical headroom beyond [strokeWidth]
 * so sinusoidal waves remain clearly visible at higher thickness scales.
 */
fun scaledWavyIndicatorContainerHeight(
    strokeWidth: Dp,
    minContainerHeight: Dp = 10.dp,
): Dp {
    val waveHeadroom = maxOf(6.dp, strokeWidth)
    return maxOf(minContainerHeight, strokeWidth + waveHeadroom)
}

/** Scaled track height for `SliderStyle.SLIM` in idle and active states. */
fun scaledSlimSliderHeight(isActive: Boolean, scale: Float): Dp =
    (if (isActive) 16.dp else 10.dp) * sanitizePlayerSliderThickness(scale)

/** Scaled track height for `SliderStyle.THIN` in idle and active states. */
fun scaledThinSliderHeight(isActive: Boolean, scale: Float): Dp =
    (if (isActive) 12.dp else 7.25.dp) * sanitizePlayerSliderThickness(scale)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaledDefaultSliderTrack(
    sliderState: SliderState,
    colors: SliderColors,
    enabled: Boolean,
    thicknessScale: Float,
) {
    val sanitizedScale = sanitizePlayerSliderThickness(thicknessScale)
    if (isDefaultPlayerSliderThickness(sanitizedScale)) {
        SliderDefaults.Track(
            sliderState = sliderState,
            colors = colors,
            enabled = enabled,
        )
    } else {
        SliderDefaults.Track(
            sliderState = sliderState,
            modifier = Modifier.height(scaledDefaultSliderTrackHeight(sanitizedScale)),
            colors = colors,
            enabled = enabled,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderTrack(
    sliderState: SliderState,
    modifier: Modifier = Modifier,
    colors: SliderColors = SliderDefaults.colors(),
    trackHeight: Dp = 7.25.dp
) {
    val inactiveTrackColor = colors.inactiveTrackColor
    val activeTrackColor = colors.activeTrackColor
    val inactiveTickColor = colors.inactiveTickColor
    val activeTickColor = colors.activeTickColor
    val valueRange = sliderState.valueRange
    Canvas(
        modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        drawTrack(
            stepsToTickFractions(sliderState.steps),
            0f,
            calcFraction(
                valueRange.start,
                valueRange.endInclusive,
                sliderState.value.coerceIn(valueRange.start, valueRange.endInclusive)
            ),
            inactiveTrackColor,
            activeTrackColor,
            inactiveTickColor,
            activeTickColor,
            trackHeight
        )
    }
}

private fun DrawScope.drawTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    inactiveTrackColor: Color,
    activeTrackColor: Color,
    inactiveTickColor: Color,
    activeTickColor: Color,
    trackHeight: Dp = 7.25.dp
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val sliderLeft = Offset(0f, center.y)
    val sliderRight = Offset(size.width, center.y)
    val sliderStart = if (isRtl) sliderRight else sliderLeft
    val sliderEnd = if (isRtl) sliderLeft else sliderRight
    val tickSize = 2.0.dp.toPx()
    val trackStrokeWidth = trackHeight.toPx()

    val cornerRadius = CornerRadius(trackStrokeWidth / 2f, trackStrokeWidth / 2f)
    val trackPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = center.y - trackStrokeWidth / 2f,
                right = size.width,
                bottom = center.y + trackStrokeWidth / 2f,
                cornerRadius = cornerRadius
            )
        )
    }
    clipPath(trackPath) {
        // 1. Inactive track
        drawLine(
            color = inactiveTrackColor,
            start = sliderStart,
            end = sliderEnd,
            strokeWidth = trackStrokeWidth,
            cap = StrokeCap.Butt
        )
        // 2. Active track
        if (activeRangeEnd > activeRangeStart) {
            val sliderValueEnd = Offset(
                sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeEnd,
                center.y
            )
            val sliderValueStart = Offset(
                sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeStart,
                center.y
            )
            drawLine(
                color = activeTrackColor,
                start = sliderValueStart,
                end = sliderValueEnd,
                strokeWidth = trackStrokeWidth,
                cap = StrokeCap.Butt
            )
        }
    }

    for (tick in tickFractions) {
        val outsideFraction = tick > activeRangeEnd || tick < activeRangeStart
        drawCircle(
            color = if (outsideFraction) inactiveTickColor else activeTickColor,
            center = Offset(lerp(sliderStart, sliderEnd, tick).x, center.y),
            radius = tickSize / 2f
        )
    }
}

private fun stepsToTickFractions(steps: Int): FloatArray {
    return if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
}

private fun calcFraction(a: Float, b: Float, pos: Float) =
    (if (b - a == 0f) 0f else (pos - a) / (b - a)).coerceIn(0f, 1f)
