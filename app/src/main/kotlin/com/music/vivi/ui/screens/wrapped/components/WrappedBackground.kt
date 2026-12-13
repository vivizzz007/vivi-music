/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.ui.screens.wrapped.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WrappedBackground(
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF0EA5E9),
    secondaryColor: Color = Color(0xFFFB7185),
    content: @Composable BoxScope.() -> Unit = {}
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "wrappedAccent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = secondaryColor,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "wrappedSecondary"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "WrappedBackground")

    // Animations for the glow blobs
    val blob1Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blob1"
    )

    val blob2Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blob2"
    )

    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val blob1Colors = listOf(animatedAccent.copy(alpha = 0.42f), Color.Transparent)
    val blob2Colors = listOf(animatedSecondary.copy(alpha = 0.30f), Color.Transparent)
    val blob3Colors = listOf(animatedAccent.copy(alpha = 0.18f), Color.Transparent)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090D16)) // Deep Midnight Slate Base
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Optimization: Pre-calculate the dot points once based on screen dimensions
        // rather than recalculating in a nested loop 60/120 times per second.
        val dotPoints = remember(widthPx, heightPx) {
            val points = ArrayList<Offset>()
            if (widthPx > 0 && heightPx > 0) {
                val dotSpacing = 30f
                for (x in 0..(widthPx / dotSpacing).toInt()) {
                    for (y in 0..(heightPx / dotSpacing).toInt()) {
                        points.add(Offset(x * dotSpacing, y * dotSpacing))
                    }
                }
            }
            points
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Blob 1: Vibrant Purple
            val b1X = width * 0.3f + sin(blob1Offset) * width * 0.2f
            val b1Y = height * 0.2f + cos(blob1Offset) * height * 0.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = blob1Colors,
                    center = Offset(b1X, b1Y),
                    radius = width * 0.8f * scale
                ),
                radius = width * 0.8f * scale,
                center = Offset(b1X, b1Y)
            )

            // Blob 2: Cyan/Blue
            val b2X = width * 0.7f + cos(blob2Offset) * width * 0.2f
            val b2Y = height * 0.8f + sin(blob2Offset) * height * 0.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = blob2Colors,
                    center = Offset(b2X, b2Y),
                    radius = width * 0.9f * scale
                ),
                radius = width * 0.9f * scale,
                center = Offset(b2X, b2Y)
            )

            // Blob 3: Deep Pink (Fixed)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = blob3Colors,
                    center = Offset(width * 0.1f, height * 0.9f),
                    radius = width * 0.6f
                ),
                radius = width * 0.6f,
                center = Offset(width * 0.1f, height * 0.9f)
            )

            // Optimization: Draw all dot grid texture overlay points in a single, high-performance batch call
            // instead of running ~3,000 separate CPU-to-GPU drawCircle calls per frame.
            if (dotPoints.isNotEmpty()) {
                drawPoints(
                    points = dotPoints,
                    pointMode = PointMode.Points,
                    color = Color.White.copy(alpha = 0.05f),
                    strokeWidth = 3f, // 3px diameter = 1.5px radius
                    cap = StrokeCap.Round
                )
            }
        }
        
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}
