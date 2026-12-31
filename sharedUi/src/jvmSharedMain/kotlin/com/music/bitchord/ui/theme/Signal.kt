package com.music.bitchord.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The signal gradient's two ends: cyan where it starts, violet where it lands. */
val SignalCyan = Color(0xFF2EE6F0)
val SignalViolet = Color(0xFF7C5CFF)

/** What is written or drawn on top of the gradient, in either theme. */
val OnSignal = Color(0xFF04101C)

/**
 * The app's one gradient, top left to bottom right. Kept for what matters on a
 * page — play, the chosen chip, progress — so that it goes on meaning that.
 */
val SignalBrush: Brush = Brush.linearGradient(listOf(SignalCyan, SignalViolet))

/** The same two colours along a line, for progress. */
val SignalLineBrush: Brush = Brush.horizontalGradient(listOf(SignalCyan, SignalViolet))

/** Rounded squares throughout: nothing here is a circle or a full pill. */
object SignalShapes {
    val Card = RoundedCornerShape(30.dp)
    val Panel = RoundedCornerShape(28.dp)
    val Bar = RoundedCornerShape(25.dp)
    val BarItem = RoundedCornerShape(20.dp)
    val MiniPlayer = RoundedCornerShape(22.dp)
    val Tile = RoundedCornerShape(22.dp)
    val Thumb = RoundedCornerShape(16.dp)
    val Control = RoundedCornerShape(15.dp)
    val Chip = RoundedCornerShape(13.dp)
    val Tag = RoundedCornerShape(6.dp)
}

/** The two soft lights at the head of a page: cyan on the left, violet on the right. */
fun Modifier.signalGlow(light: Boolean): Modifier = drawWithCache {
    val strength = if (light) 0.45f else 1f
    val reach = size.width.coerceAtMost(size.height) * 0.95f
    val cyan = Brush.radialGradient(
        listOf(SignalCyan.copy(alpha = 0.18f * strength), Color.Transparent),
        center = Offset(size.width * 0.08f, -reach * 0.12f),
        radius = reach.coerceAtLeast(1f),
    )
    val violet = Brush.radialGradient(
        listOf(SignalViolet.copy(alpha = 0.25f * strength), Color.Transparent),
        center = Offset(size.width * 0.95f, reach * 0.05f),
        radius = reach.coerceAtLeast(1f),
    )
    onDrawBehind {
        drawRect(cyan)
        drawRect(violet)
    }
}
