package com.music.bitchord.ui.player

import com.music.bitchord.ui.theme.SignalTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.settings.SubwooferIntensity
import com.music.bitchord.data.settings.PlayerVisualizer
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A visualizer drawn where the Default player's cover stands. [corner] is its panel's, as a share of its shorter side. */
internal enum class CoverSkinKind(val corner: Float) { BARS(0.16f), CIRCLE(0.16f) }

/** A visualizer is shown over whatever layout is picked. */
internal fun coverSkinOf(visualizer: PlayerVisualizer): CoverSkinKind? = when (visualizer) {
    PlayerVisualizer.OFF -> null
    PlayerVisualizer.BARS -> CoverSkinKind.BARS
    PlayerVisualizer.CIRCLE -> CoverSkinKind.CIRCLE
}

/** How much wider than the player's column a visualizer's panel is, which leaves a thin margin at the screen's sides. */
internal val SKIN_OVERHANG = 44.dp

/** The room a visualizer is given: all the width and height there is, short of standing up taller than it is wide. */
internal fun skinPanel(width: Float, height: Float): Size = Size(width, min(height, width * 1.12f))

/**
 * Finds the hits in the sub-bass being heard. Each is measured against the hardest of the last few seconds, so the
 * song's own level sets the scale, but never against less than [FLOOR]: a ballad's soft low notes stay the small
 * thing they are instead of being blown up into a beat. A note that is merely held moves nothing.
 */
internal class SubwooferHits {
    private var hardest = 0f
    private var recent = 0f
    private var last = 0f
    private var since = 1f

    // The hit under way: the level it rose from, and the highest it has reached.
    private var before = 0f
    private var top = 0f

    /**
     * Takes the [heard] sub-bass [dt] seconds after the last; returns how hard it hit, 0..1, or 0 for no hit. One
     * still rising is returned again, harder.
     */
    fun feed(heard: Float, dt: Float): Float {
        since += dt
        hardest = max(heard, hardest * exp(-dt / 10f))
        val level = heard / max(hardest, FLOOR)
        val rise = level - recent
        val hit = rise > 0.16f && level > last && since >= 0.11f
        // A kick takes a few readings to reach its top; what it was found at is only how it began.
        val growing = !hit && since < 0.07f && level > top
        if (hit) {
            since = 0f
            before = recent
        }
        recent += rise * (1f - exp(-dt / if (rise > 0f) 0.05f else 0.16f))
        last = level
        if (!hit && !growing) return 0f
        top = level
        return (level * (0.4f + 0.75f * (level - before))).coerceIn(0f, 1f)
    }

    companion object {
        /** A full-scale kick peaks around 0.5 or more here; a piano's left hand well under a tenth. */
        const val FLOOR = 0.22f
    }
}

/** The same choice, for how far the visualizers reach. */
internal val SubwooferIntensity.reach: Float
    get() = when (this) {
        SubwooferIntensity.SOFT -> 0.7f
        SubwooferIntensity.NORMAL -> 1f
        SubwooferIntensity.STRONG -> 1.25f
    }

internal val SubwooferIntensity.travel: Float
    get() = when (this) {
        SubwooferIntensity.SOFT -> 0.6f
        SubwooferIntensity.NORMAL -> 1f
        SubwooferIntensity.STRONG -> 1.5f
    }

/**
 * What stands over the cover while a visualizer is on, or nothing. It fades with
 * [presence] onto the plain cover underneath, which is what then shrinks into a thumbnail or the mini player.
 */
@Composable
internal fun BoxScope.CoverSkin(
    skin: CoverSkinKind?,
    art: Any?,
    trackKey: String,
    isPlaying: Boolean,
    presence: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (skin == null) return
    val latestPresence by rememberUpdatedState(presence)
    val shown by remember { derivedStateOf { latestPresence() > 0f } }
    if (!shown) return
    // Laid out once at the largest size it has had and scaled from there, so it is not measured again
    // for every frame of the sleeve's way down.
    val full = remember { intArrayOf(0, 0) }
    Box(
        modifier
            .matchParentSize()
            .graphicsLayer { alpha = latestPresence().coerceIn(0f, 1f) }
            .layout { measurable, constraints ->
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                if (width >= full[0]) {
                    full[0] = width
                    full[1] = height
                }
                val placed = measurable.measure(Constraints.fixed(full[0], full[1]))
                layout(width, height) {
                    val scale = if (full[0] > 0) width / full[0].toFloat() else 1f
                    placed.placeWithLayer(((width - full[0]) / 2f).roundToInt(), ((height - full[1]) / 2f).roundToInt()) {
                        scaleX = scale
                        scaleY = scale
                    }
                }
            }
            .clearAndSetSemantics {},
    ) {
        when (skin) {
            CoverSkinKind.BARS -> SpectrumBars(trackKey, isPlaying, Modifier.fillMaxSize())
            CoverSkinKind.CIRCLE -> SpectrumCircle(art, trackKey, isPlaying, Modifier.fillMaxSize())
        }
    }
}

/**
 * What sets a cover skin's box off from the player behind it: a light a quarter wider than the box, brighter than it,
 * and a long shadow under it. Drawn outside the box, so it goes on ahead of anything that clips.
 */
internal fun Modifier.skinHalo(skin: CoverSkinKind?, presence: () -> Float): Modifier =
    if (skin == null) this else drawWithCache {
        val colors = SignalTheme.colors
        val reach = size.minDimension * 0.80f
        val light = Brush.radialGradient(
            0f to colors.end.copy(alpha = 0.40f * colors.glow),
            0.62f to colors.end.copy(alpha = 0.30f * colors.glow),
            1f to Color.Transparent,
            radius = reach,
        )
        val drop = 26.dp.toPx()
        val spread = 40.dp.toPx()
        val corner = size.minDimension * skin.corner
        onDrawBehind {
            val shown = presence().coerceIn(0f, 1f)
            if (shown <= 0f) return@onDrawBehind
            drawCircle(light, reach, alpha = shown)
            for (i in 0 until SHADOW_VEILS) {
                val out = spread * (0.5f - i / (SHADOW_VEILS - 1f))
                drawRoundRect(
                    Color.Black, Offset(-out, drop - out), Size(size.width + out * 2f, size.height + out * 2f),
                    CornerRadius((corner + out).coerceAtLeast(0f)), alpha = shown * 0.017f,
                )
            }
        }
    }

/** Enough that no single step of the shadow can be seen, on a pale page either. */
private const val SHADOW_VEILS = 40
