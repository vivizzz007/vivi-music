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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.vivi.R
import com.music.vivi.db.entities.Album
import com.music.vivi.ui.theme.OutfitFontFamily
import com.music.vivi.ui.utils.resize
import kotlinx.coroutines.delay

@Composable
fun WrappedTotalAlbumsScreen(uniqueAlbumCount: Int, isVisible: Boolean) {
    val animatedAlbums = remember { Animatable(0f) }
    val textMeasurer = rememberTextMeasurer()
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible, uniqueAlbumCount) {
        if (isVisible) {
            visible = true
            if (uniqueAlbumCount > 0) {
                animatedAlbums.animateTo(
                    targetValue = uniqueAlbumCount.toFloat(),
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
                text = stringResource(R.string.wrapped_total_albums_title),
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
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    fontFamily = OutfitFontFamily,
                    letterSpacing = (-3).sp
                )
                val textStyle = remember(uniqueAlbumCount, maxWidth) {
                    val finalText = uniqueAlbumCount.toString()
                    var style = baseStyle.copy(fontSize = 112.sp)
                    var textWidth = textMeasurer.measure(finalText, style).size.width
                    while (textWidth > constraints.maxWidth) {
                        style = style.copy(fontSize = style.fontSize * 0.92f)
                        textWidth = textMeasurer.measure(finalText, style).size.width
                    }
                    style.copy(lineHeight = style.fontSize * 1.02f)
                }
                Text(
                    text = animatedAlbums.value.toInt().toString(),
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
                color = Color(0xFF38BDF8)
            ) {
                Text(
                    text = stringResource(R.string.wrapped_total_albums_subtitle),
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

@Composable
fun WrappedTopAlbumScreen(topAlbum: Album?, isVisible: Boolean) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(isVisible) {
        if (isVisible) {
            visible = true
        }
    }

    val cookie9 = MaterialShapes.Cookie9Sided.toShape()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 120)) + slideInVertically(tween(600, delayMillis = 120)) { -20 }
        ) {
            Text(
                text = stringResource(R.string.wrapped_top_album_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            )
        }
        Spacer(modifier = Modifier.height(28.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(700, delayMillis = 240)) + scaleIn(initialScale = 0.9f, animationSpec = tween(700, delayMillis = 240))
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                AsyncImage(
                    model = topAlbum?.thumbnailUrl?.resize(512, 512),
                    contentDescription = stringResource(R.string.album_art_for, topAlbum?.title ?: ""),
                    modifier = Modifier
                        .size(236.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .offset(x = 14.dp, y = (-14).dp)
                        .size(54.dp)
                        .clip(cookie9)
                        .background(Color(0xFF38BDF8)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#1",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = Color(0xFF090D16)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 380)) + slideInVertically(tween(600, delayMillis = 380)) { 24 }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF3B82F6)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = topAlbum?.title ?: stringResource(id = R.string.wrapped_no_data),
                        fontFamily = OutfitFontFamily,
                        fontSize = 26.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.wrapped_album_listening_time, topAlbum?.timeListened?.div(60000) ?: 0),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun WrappedTop5AlbumsScreen(topAlbums: List<Album>, isVisible: Boolean) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(150)
            visible = true
        }
    }

    val cookie9 = MaterialShapes.Cookie9Sided.toShape()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600, delayMillis = 120)) + slideInVertically(tween(600, delayMillis = 120)) { -20 }
        ) {
            Text(
                text = stringResource(R.string.wrapped_top_5_albums_title),
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 40.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            topAlbums.forEachIndexed { index, album ->
                val isFirst = index == 0
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(450, delayMillis = 200 + (index * 100))) +
                        slideInVertically(tween(450, delayMillis = 200 + (index * 100))) { 20 }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isFirst) Color(0xFF38BDF8) else Color(0xFF151A26)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = if (isFirst) 14.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isFirst) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(cookie9)
                                        .background(Color(0xFF090D16)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#1",
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                            } else {
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.width(38.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            AsyncImage(
                                model = album.thumbnailUrl?.resize(128, 128),
                                contentDescription = stringResource(R.string.album_art_for, album.title),
                                modifier = Modifier
                                    .size(if (isFirst) 58.dp else 48.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album.title,
                                    color = if (isFirst) Color(0xFF090D16) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isFirst) 17.sp else 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.wrapped_album_listening_time_minutes, album.timeListened?.div(60000) ?: 0),
                                    color = if (isFirst) Color(0xFF090D16).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.68f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
