/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    val containerColor: Color? = null,
    val contentColor: Color? = null,
    val enabled: Boolean = true,
    val content: @Composable () -> Unit,
)

@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<ExpressiveConnectedButtonItem>,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 44.dp,
    spacing: Dp = 3.dp,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp,
    accentLast: Boolean = true,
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
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                onClick = item.onClick,
                enabled = item.enabled,
                shape = connectedButtonShape(
                    index = index,
                    count = items.size,
                    outerRadius = outerRadius,
                    innerRadius = innerRadius,
                ),
                color = item.containerColor ?: defaultContainer,
                contentColor = item.contentColor ?: defaultContent,
                modifier = Modifier
                    .weight(1f)
                    .height(buttonHeight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    item.content()
                }
            }
        }
    }
}

