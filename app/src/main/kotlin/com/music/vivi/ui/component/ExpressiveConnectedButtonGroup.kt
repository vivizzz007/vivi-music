/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

fun connectedButtonShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp,
): Shape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index == 0 -> RoundedCornerShape(
        topStart = outerRadius,
        bottomStart = outerRadius,
        topEnd = innerRadius,
        bottomEnd = innerRadius,
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        bottomStart = innerRadius,
        topEnd = outerRadius,
        bottomEnd = outerRadius,
    )
    else -> RoundedCornerShape(innerRadius)
}

data class ExpressiveConnectedButtonItem(
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
    val containerColor: Color? = null,
    val contentColor: Color? = null,
    val border: BorderStroke? = null,
    val enabled: Boolean = true,
    val content: @Composable () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<ExpressiveConnectedButtonItem>,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 36.dp,
    spacing: Dp = 2.dp,
    outerRadius: Dp = 18.dp,
    innerRadius: Dp = 4.dp,
    accentLast: Boolean = true,
    hazeState: HazeState? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            val isAccented = accentLast && index == items.lastIndex && items.size > 1
            val defaultContainer = if (isAccented) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val defaultContent = if (isAccented) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            val resolvedContainer = item.containerColor ?: defaultContainer
            val resolvedContent = item.contentColor ?: defaultContent
            val shape = connectedButtonShape(
                index = index,
                count = items.size,
                outerRadius = outerRadius,
                innerRadius = innerRadius,
            )
            val blurStyle = if (hazeState != null) {
                remember(resolvedContainer) {
                    HazeBlurStyle {
                        blurRadius(18.dp)
                        backgroundColor(resolvedContainer)
                        colorEffects(listOf(HazeColorEffect.tint(resolvedContainer.copy(alpha = 0.65f))))
                    }
                }
            } else {
                null
            }
            val buttonModifier = Modifier
                .weight(1f)
                .height(buttonHeight)
                .let { base ->
                    if (hazeState != null && blurStyle != null) {
                        base
                            .clip(shape)
                            .hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
                    } else {
                        base
                    }
                }
            val surfaceColor = if (hazeState != null) Color.Transparent else resolvedContainer

            if (item.onLongClick != null) {
                Surface(
                    shape = shape,
                    color = surfaceColor,
                    contentColor = resolvedContent,
                    border = item.border,
                    modifier = buttonModifier
                        .clip(shape)
                        .combinedClickable(
                            enabled = item.enabled,
                            onClick = item.onClick,
                            onLongClick = item.onLongClick,
                        ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        item.content()
                    }
                }
            } else {
                Surface(
                    onClick = item.onClick,
                    enabled = item.enabled,
                    shape = shape,
                    color = surfaceColor,
                    contentColor = resolvedContent,
                    border = item.border,
                    modifier = buttonModifier,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        item.content()
                    }
                }
            }
        }
    }
}

