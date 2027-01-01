package com.music.bitchord.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** The colour themes there are to pick from. Saved by name. */
enum class SignalPalette { SIGNAL, COVER, REEF, LIME, LAVENDER, AMBER, CARBON }

/** One theme's colours. Everything the app tints is worked out from these. */
@Immutable
data class SignalColors(
    val background: Color,
    val surface: Color,
    val start: Color,
    val end: Color,
    val text: Color,
    /** On the gradient: the theme's own darkest colour. */
    val onAccent: Color = background,
    /** How strongly the page's soft lights are drawn. */
    val glow: Float = 1f,
)

fun signalColors(palette: SignalPalette, cover: Color? = null): SignalColors = when (palette) {
    SignalPalette.SIGNAL -> SignalOwn
    SignalPalette.COVER -> cover?.let(::coverColors) ?: SignalOwn
    SignalPalette.REEF -> SignalColors(Color(0xFF06110F), Color(0xFF10231F), Color(0xFFFF8A72), Color(0xFF35D6BD), Color(0xFFF3FBF8))
    SignalPalette.LIME -> SignalColors(Color(0xFF090E07), Color(0xFF162012), Color(0xFFC4EE3F), Color(0xFF27CF83), Color(0xFFF3FAEA))
    SignalPalette.LAVENDER -> SignalColors(Color(0xFF0D0A18), Color(0xFF1D1733), Color(0xFFC9B0FF), Color(0xFF7FB4FF), Color(0xFFF3EFFF))
    SignalPalette.AMBER -> SignalColors(Color(0xFF110C05), Color(0xFF251B0E), Color(0xFFFFC44D), Color(0xFFFF8B45), Color(0xFFFFF6E6))
    SignalPalette.CARBON -> SignalColors(Color.Black, Color(0xFF161616), Color(0xFFF2F2F2), Color(0xFF9C9C9C), Color.White, glow = 0.55f)
}

private val SignalOwn = SignalColors(
    Color(0xFF070A14), Color(0xFF121A2E), Color(0xFF2EE6F0), Color(0xFF7C5CFF), Color(0xFFEAF2FF), onAccent = Color(0xFF04101C),
)

/** A theme out of one colour of a cover: that colour made light enough to read, and its neighbour on the wheel. */
private fun coverColors(cover: Color): SignalColors {
    val start = cover.lightenedTo(0.42f)
    return SignalColors(
        background = lerp(Color(0xFF070910), cover, 0.07f),
        surface = lerp(Color(0xFF131722), cover, 0.14f),
        start = start,
        end = start.turned(48f).lightenedTo(0.24f),
        text = lerp(Color.White, cover, 0.05f),
        onAccent = Color(0xFF06080E),
    )
}

private fun Color.lightenedTo(luminance: Float): Color {
    var by = 0f
    while (by < 1f && lerp(this, Color.White, by).luminance() < luminance) by += 0.05f
    return lerp(this, Color.White, by.coerceAtMost(1f))
}

/** This colour [degrees] further round the wheel. */
private fun Color.turned(degrees: Float): Color {
    val high = max(red, max(green, blue))
    val low = min(red, min(green, blue))
    val span = high - low
    if (span < 0.02f) return this
    val hue = 60f * when (high) {
        red -> (green - blue) / span + 6f
        green -> (blue - red) / span + 2f
        else -> (red - green) / span + 4f
    }
    return Color.hsv((hue + degrees) % 360f, span / high, high)
}

/** [color] dark enough to be read on white, as it is if it already can be. */
fun readableOnLight(color: Color): Color {
    var by = 0f
    while (by < 1f && 1.05f / (lerp(color, Color.Black, by).luminance() + 0.05f) < 4.8f) by += 0.04f
    return lerp(color, Color.Black, by.coerceAtMost(1f))
}

/**
 * The theme in use: the one place its colours are kept, which everything reads as it is composed or drawn. So a new
 * pick shows at once, everywhere.
 */
object SignalTheme {
    var palette by mutableStateOf(SignalPalette.SIGNAL)

    /** The colour of the cover now playing, for [SignalPalette.COVER]. The last one known stays until the next. */
    var cover by mutableStateOf<Color?>(null)

    /** True while the player on screen is the one that takes the cover's colours whatever theme is picked. */
    var wearsCover by mutableStateOf(false)

    /** The theme picked, which the pages are in. */
    val pageColors: SignalColors by derivedStateOf { signalColors(palette, cover) }

    /** The colours to draw in now: the theme picked, or the cover's while [wearsCover]. */
    val colors: SignalColors by derivedStateOf { if (wearsCover && cover != null) signalColors(SignalPalette.COVER, cover) else pageColors }
    internal val brush: Brush by derivedStateOf { Brush.linearGradient(listOf(colors.start, colors.end)) }
    internal val lineBrush: Brush by derivedStateOf { Brush.horizontalGradient(listOf(colors.start, colors.end)) }

    /** Whether the player stands on the theme's own lights. [SignalPalette.COVER] keeps the cover's colours there. */
    val paintsPlayer: Boolean get() = palette != SignalPalette.COVER
}

/** Keeps [SignalTheme.cover] on the song playing, while something wants its colours. */
@Composable
fun SignalCoverEffect(artworkUrl: String?) {
    if (SignalTheme.palette != SignalPalette.COVER && !SignalTheme.wearsCover) return
    val accent = rememberArtworkPlayerAnalysis(artworkUrl).accent
    LaunchedEffect(accent) { if (accent != null) SignalTheme.cover = accent }
}

/** What the player stands on: the theme's darkest colour under its two lights. A new theme fades in. */
@Composable
fun SignalBackdrop(modifier: Modifier = Modifier) {
    val colors = SignalTheme.colors
    val ground by animateColorAsState(colors.background, tween(BACKDROP_FADE_MS), label = "ground")
    val near by animateColorAsState(colors.end.copy(alpha = 0.50f * colors.glow), tween(BACKDROP_FADE_MS), label = "near")
    val far by animateColorAsState(colors.start.copy(alpha = 0.17f * colors.glow), tween(BACKDROP_FADE_MS), label = "far")
    Box(
        modifier.fillMaxSize().drawBehind {
            drawRect(ground)
            val reach = size.maxDimension * 0.62f
            drawRect(Brush.radialGradient(listOf(near, near.copy(alpha = 0f)), Offset(size.width * 0.08f, 0f), reach))
            drawRect(Brush.radialGradient(listOf(far, far.copy(alpha = 0f)), Offset(size.width, size.height * 0.14f), reach))
        },
    )
}

private const val BACKDROP_FADE_MS = 900
