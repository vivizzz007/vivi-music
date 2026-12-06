/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.wrapped.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.vivi.R
import com.music.vivi.db.entities.Artist
import com.music.vivi.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

@Composable
fun WrappedTop5ArtistsScreen(topArtists: List<Artist>, isVisible: Boolean) {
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
                text = stringResource(id = R.string.wrapped_top_5_artists_title),
                fontSize = 34.sp,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 40.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            topArtists.forEachIndexed { index, artist ->
                val isFirst = index == 0
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(450, delayMillis = 200 + (index * 100))) +
                        slideInVertically(tween(450, delayMillis = 200 + (index * 100))) { 20 }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isFirst) Color(0xFFFB923C) else Color(0xFF151A26)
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
                                        color = Color(0xFFFB923C)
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
                                model = artist.artist.thumbnailUrl,
                                contentDescription = "Artist image",
                                modifier = Modifier
                                    .size(if (isFirst) 58.dp else 48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.artist.name,
                                    color = if (isFirst) Color(0xFF090D16) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isFirst) 17.sp else 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(id = R.string.wrapped_artist_listening_time, (artist.timeListened ?: 0) / 60000),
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
