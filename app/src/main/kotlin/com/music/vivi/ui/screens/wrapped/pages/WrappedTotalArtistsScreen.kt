/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.vivi.R
import com.music.vivi.ui.theme.OutfitFontFamily

@Composable
fun WrappedTotalArtistsScreen(
    uniqueArtistCount: Int,
    isVisible: Boolean
) {
    val animatedArtists = remember { Animatable(0f) }
    val textMeasurer = rememberTextMeasurer()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, uniqueArtistCount) {
        if (isVisible) {
            visible = true
            if (uniqueArtistCount > 0) {
                animatedArtists.animateTo(
                    targetValue = uniqueArtistCount.toFloat(),
                    animationSpec = tween(1400, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 100)) + slideInVertically(tween(600, delayMillis = 100)) { -20 }
        ) {
            Text(
                text = stringResource(id = R.string.wrapped_total_artists_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            )
        }
        Spacer(Modifier.height(16.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 200))
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val baseStyle = MaterialTheme.typography.displayLarge.copy(
                    color = Color(0xFFFB923C),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    fontFamily = OutfitFontFamily,
                    letterSpacing = (-3).sp
                )
                val textStyle = remember(uniqueArtistCount, maxWidth) {
                    val finalText = uniqueArtistCount.toString()
                    var style = baseStyle.copy(fontSize = 112.sp)
                    var textWidth = textMeasurer.measure(finalText, style).size.width
                    while (textWidth > constraints.maxWidth) {
                        style = style.copy(fontSize = style.fontSize * 0.92f)
                        textWidth = textMeasurer.measure(finalText, style).size.width
                    }
                    style.copy(lineHeight = style.fontSize * 1.02f)
                }
                Text(
                    text = animatedArtists.value.toInt().toString(),
                    style = textStyle,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 360)) + slideInVertically(tween(600, delayMillis = 360)) { 24 }
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFF97316)
            ) {
                Text(
                    text = stringResource(id = R.string.wrapped_total_artists_subtitle),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color(0xFF090D16),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}
