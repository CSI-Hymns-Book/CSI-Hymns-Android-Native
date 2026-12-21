package com.reyzie.hymns.ui.season

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

private const val WASH_ALPHA = 0.16f
private val WASH_HEIGHT = 220.dp

/**
 * Reader backdrop for the season: the screen background with a soft wash of the
 * season accent at the top. Pure drawing, no bitmaps. No-op outside the season.
 */
@Composable
fun Modifier.seasonReaderFrame(): Modifier {
    if (LocalSeasonDay.current == null) return this
    val background = MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary
    return drawBehind {
        drawRect(background)
        val washHeight = WASH_HEIGHT.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = WASH_ALPHA), accent.copy(alpha = 0f)),
                startY = 0f,
                endY = washHeight,
            ),
            topLeft = Offset.Zero,
            size = size.copy(height = washHeight),
        )
    }
}

/** True when the season look applies (and Christmas does not). */
@Composable
fun isSeasonLook(): Boolean = LocalSeasonDay.current != null
