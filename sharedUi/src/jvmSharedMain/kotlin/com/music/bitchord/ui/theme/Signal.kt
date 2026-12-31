package com.music.bitchord.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The first of the theme's two accents: hearts, chosen things, where the gradient starts. Cyan in the app's own. */
val SignalStart: Color get() = SignalTheme.colors.start

/** The second, where the gradient lands. Violet in the app's own. */
val SignalEnd: Color get() = SignalTheme.colors.end

/** What is written or drawn on top of the gradient. */
val OnSignal: Color get() = SignalTheme.colors.onAccent

/**
 * The app's one gradient, top left to bottom right. Kept for what matters on a
 * page — play, the chosen chip, progress — so that it goes on meaning that.
 */
val SignalBrush: Brush get() = SignalTheme.brush

/** The same two colours along a line, for progress. */
val SignalLineBrush: Brush get() = SignalTheme.lineBrush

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

/** The two soft lights at the head of a page: the first accent on the left, the second on the right. */
fun Modifier.signalGlow(light: Boolean): Modifier = drawWithCache {
    val strength = (if (light) 0.45f else 1f) * SignalTheme.colors.glow
    val reach = size.width.coerceAtMost(size.height) * 0.95f
    val cyan = Brush.radialGradient(
        listOf(SignalStart.copy(alpha = 0.18f * strength), Color.Transparent),
        center = Offset(size.width * 0.08f, -reach * 0.12f),
        radius = reach.coerceAtLeast(1f),
    )
    val violet = Brush.radialGradient(
        listOf(SignalEnd.copy(alpha = 0.25f * strength), Color.Transparent),
        center = Offset(size.width * 0.95f, reach * 0.05f),
        radius = reach.coerceAtLeast(1f),
    )
    onDrawBehind {
        drawRect(cyan)
        drawRect(violet)
    }
}
