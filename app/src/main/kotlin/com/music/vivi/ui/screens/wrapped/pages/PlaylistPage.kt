/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.ui.screens.wrapped.pages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.vivi.R
import com.music.vivi.ui.screens.wrapped.LocalWrappedManager
import com.music.vivi.ui.screens.wrapped.PlaylistCreationState
import com.music.vivi.ui.screens.wrapped.WrappedConstants
import com.music.vivi.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun PlaylistPage(isVisible: Boolean = true) {
    val manager = LocalWrappedManager.current
    val state by manager.state.collectAsState()
    val playlistCreationState = state.playlistCreationState

    val (playlistImageRes, playlistImageName) = remember {
        if (Random.nextBoolean()) {
            Pair(R.drawable.wrappedtwo, "wrappedtwo")
        } else {
            Pair(R.drawable.newwrapped, "newwrapped")
        }
    }

    var startAnimation by remember { mutableStateOf(false) }
    LaunchedEffect(isVisible) {
        if (isVisible) {
            delay(120)
            startAnimation = true
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "playlistAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .alpha(contentAlpha),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AutoResizingText(
            text = stringResource(R.string.wrapped_playlist_ready),
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 40.sp
            )
        )
        Spacer(modifier = Modifier.height(28.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF06B6D4)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = playlistImageRes),
                    contentDescription = stringResource(R.string.album_cover_desc),
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.wrapped_playlist_title, WrappedConstants.YEAR),
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF090D16)
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                if (playlistCreationState == PlaylistCreationState.Idle) {
                    manager.createPlaylist(playlistImageName)
                }
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            contentPadding = PaddingValues(horizontal = 36.dp, vertical = 16.dp)
        ) {
            when (playlistCreationState) {
                is PlaylistCreationState.Idle -> Text(
                    text = stringResource(R.string.wrapped_create_playlist),
                    style = TextStyle(color = Color(0xFF090D16), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                )
                is PlaylistCreationState.Creating -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color(0xFF090D16),
                    strokeWidth = 2.dp
                )
                is PlaylistCreationState.Success -> Text(
                    text = stringResource(R.string.wrapped_playlist_saved),
                    style = TextStyle(color = Color(0xFF090D16), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                )
            }
        }
    }
}
