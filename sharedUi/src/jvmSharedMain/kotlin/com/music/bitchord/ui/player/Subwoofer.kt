package com.music.bitchord.ui.player

import androidx.compose.ui.graphics.lerp
import com.music.bitchord.ui.theme.SignalTheme
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.data.settings.SubwooferIntensity
import com.music.bitchord.data.settings.PlayerVisualizer
import com.music.bitchord.ui.theme.SignalStart
import com.music.bitchord.ui.theme.SignalEnd
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * What stands where the Default player's cover does. [corner] is its box's, as a share of its side, and [overhang]
 * how much wider than the player's column it may be: the subwoofer all but fills the screen.
 */
internal enum class CoverSkinKind(val corner: Float, val overhang: Dp) {
    SUBWOOFER(0.17f, 50.dp),
    BARS(0.2f, 16.dp),
    CIRCLE(0.2f, 16.dp),
}

/** A visualizer goes before the layout it is shown over. */
internal fun coverSkinOf(layout: NowPlayingLayout, visualizer: PlayerVisualizer): CoverSkinKind? = when {
    visualizer == PlayerVisualizer.BARS -> CoverSkinKind.BARS
    visualizer == PlayerVisualizer.CIRCLE -> CoverSkinKind.CIRCLE
    layout == NowPlayingLayout.SUBWOOFER -> CoverSkinKind.SUBWOOFER
    else -> null
}

// Radii, as shares of half the box's side.
private const val RING = 0.945f
private const val RUBBER_OUTER = 0.922f
private const val CONE = 0.858f
private const val CAP = 0.435f
private const val COVER = 0.404f

// Where the screws are, from the box's edges as a share of its side.
private const val SCREW_INSET = 0.075f

/** How much the cap in the centre and the cone round it grow on a full hit. */
internal const val SUBWOOFER_CAP_TRAVEL = 0.06f
internal const val SUBWOOFER_CONE_TRAVEL = 0.026f

/** How many strokes the ring's glow is built from. */
private const val GLOW_VEILS = 28

/** The light ring's brightness with nothing hitting. */
private const val RING_AT_REST = 0.36f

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

/** The cone on its rubber: thrown out by a hit, back at rest about a third of a second later. */
internal class SubwooferSpring {
    var pos = 0f
        private set
    private var vel = 0f

    fun hit(strength: Float) {
        // The speed that carries it to [strength] and no further, from wherever it is.
        vel = max(vel, strength * W / OVERSHOOT)
    }

    fun step(dt: Float) {
        var left = dt.coerceIn(0f, 0.05f)
        while (left > 0f) {
            val h = min(left, 0.001f)
            vel += (-W * W * pos - 2f * DAMPING * W * vel) * h
            pos = (pos + vel * h).coerceIn(-0.4f, 1.2f)
            left -= h
        }
    }

    val settled: Boolean get() = abs(pos) < 0.003f && abs(vel) < 0.03f

    fun reset() {
        pos = 0f
        vel = 0f
    }

    private companion object {
        const val W = 26f
        const val DAMPING = 0.58f

        /** How much of an impulse's reach this damping leaves: e^(-ζ/√(1-ζ²)·acos ζ). */
        const val OVERSHOOT = 0.51f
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
 * What stands over the cover in the layouts that swap it for something else, or nothing for the others. It fades with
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
    // Laid out once at the largest size it has had and scaled from there, so the pictures it is made of
    // are not drawn again for every frame of the sleeve's way down.
    val side = remember { intArrayOf(0) }
    Box(
        modifier
            .matchParentSize()
            .graphicsLayer { alpha = latestPresence().coerceIn(0f, 1f) }
            .layout { measurable, constraints ->
                val now = min(constraints.maxWidth, constraints.maxHeight)
                side[0] = max(side[0], now)
                val placed = measurable.measure(Constraints.fixed(side[0], side[0]))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val scale = if (side[0] > 0) now / side[0].toFloat() else 1f
                    placed.placeWithLayer(
                        ((constraints.maxWidth - side[0]) / 2f).roundToInt(),
                        ((constraints.maxHeight - side[0]) / 2f).roundToInt(),
                    ) {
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
            CoverSkinKind.SUBWOOFER -> Subwoofer(art, trackKey, isPlaying, Modifier.fillMaxSize())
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
            0f to colors.end.copy(alpha = 0.44f * colors.glow),
            0.62f to colors.end.copy(alpha = 0.34f * colors.glow),
            1f to Color.Transparent,
            radius = reach,
        )
        val drop = 26.dp.toPx()
        val spread = 40.dp.toPx()
        val corner = size.width * skin.corner
        onDrawBehind {
            val shown = presence().coerceIn(0f, 1f)
            if (shown <= 0f) return@onDrawBehind
            drawCircle(light, reach, alpha = shown)
            for (i in 0 until SHADOW_VEILS) {
                val out = spread * (0.5f - i / (SHADOW_VEILS - 1f))
                drawRoundRect(
                    Color.Black, Offset(-out, drop - out), Size(size.width + out * 2f, size.height + out * 2f),
                    CornerRadius((corner + out).coerceAtLeast(0f)), alpha = shown * 0.075f,
                )
            }
        }
    }

private const val SHADOW_VEILS = 12

/** A subwoofer in its box, the cover on the cap in its centre, moved only by the sub-bass being heard. */
@Composable
internal fun Subwoofer(
    art: Any?,
    trackKey: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    /** Holds it at one hit's height instead (previews of the drawing). */
    heldAt: Float? = null,
) {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val intensity by PlayerSettings.subwooferIntensity.collectAsStateWithLifecycle()
    val foreground = com.music.bitchord.ui.rememberIsForeground()
    val push = remember { mutableFloatStateOf(heldAt ?: 0f) }
    val light = remember { mutableFloatStateOf(heldAt ?: 0f) }
    val latestIntensity by rememberUpdatedState(intensity)

    val listening = isPlaying && !reduced && foreground && heldAt == null
    if (listening) {
        DisposableEffect(Unit) {
            PlayerPlatform.host.setVisualizerActive(true)
            onDispose { PlayerPlatform.host.setVisualizerActive(false) }
        }
    }
    val spring = remember { SubwooferSpring() }
    // A new song starts with nothing learnt from the last one.
    LaunchedEffect(trackKey, listening, reduced, foreground) {
        if (heldAt != null) return@LaunchedEffect
        if (reduced || !foreground) {
            spring.reset()
            push.floatValue = 0f
            light.floatValue = 0f
            return@LaunchedEffect
        }
        val hits = SubwooferHits()
        var previous = -1L
        while (listening || !spring.settled || light.floatValue > 0.004f) {
            withInfiniteAnimationFrameNanos { now ->
                val dt = if (previous < 0L) 0f else ((now - previous) / 1e9f).coerceIn(0f, 0.05f)
                previous = now
                // Nothing to be heard (another device is playing, say) is nothing to move to.
                val heard = if (listening) PlayerPlatform.host.readVisualizerSub() else -1f
                val hit = if (heard >= 0f) hits.feed(heard, dt) else 0f
                if (hit > 0f) spring.hit(hit)
                spring.step(dt)
                push.floatValue = spring.pos
                light.floatValue = max(hit, light.floatValue * exp(-dt / 0.16f))
            }
        }
        spring.reset()
        push.floatValue = 0f
        light.floatValue = 0f
    }

    fun moved(travel: Float) = Modifier.graphicsLayer {
        val scale = 1f + travel * latestIntensity.travel * push.floatValue
        scaleX = scale
        scaleY = scale
    }
    // Each part is a picture kept in a layer of its own: a frame only changes a scale or an alpha.
    val picture = Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().then(picture).drawWithCache { onDrawBehind { drawSubwooferBox() } })
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = (RING_AT_REST + (1f - RING_AT_REST) * light.floatValue * latestIntensity.travel).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithCache { onDrawBehind { drawSubwooferLight() } },
        )
        Box(Modifier.fillMaxSize().then(moved(SUBWOOFER_CONE_TRAVEL)).then(picture).drawWithCache { onDrawBehind { drawSubwooferCone() } })
        Box(Modifier.fillMaxSize().then(moved(SUBWOOFER_CAP_TRAVEL)), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().then(picture).drawWithCache { onDrawBehind { drawCapRim() } })
            Box(Modifier.fillMaxSize(COVER).clip(CircleShape)) {
                Crossfade(targetState = art, animationSpec = tween(320), label = "subwooferCover") { cover ->
                    LayoutArtwork(cover, Modifier.fillMaxSize(), allowAutoMix = false)
                }
                Box(Modifier.fillMaxSize().then(picture).drawWithCache { onDrawBehind { drawDome() } })
            }
        }
    }
}

private fun DrawScope.signalSweep() = Brush.linearGradient(
    listOf(SignalStart, SignalEnd),
    start = Offset(size.width * 0.1f, size.height * 0.15f),
    end = Offset(size.width * 0.9f, size.height * 0.85f),
)

/** The box, its screws, the ring as it is when dark, and the rubber the cone hangs in. */
private fun DrawScope.drawSubwooferBox() {
    val theme = SignalTheme.colors
    val half = size.minDimension / 2f
    if (half <= 0f) return
    val edge = 1.5.dp.toPx()
    val corner = CornerRadius(size.width * CoverSkinKind.SUBWOOFER.corner)
    drawRoundRect(
        Brush.linearGradient(listOf(lerp(theme.surface, theme.end, 0.20f), theme.surface, lerp(theme.surface, theme.background, 0.7f))),
        cornerRadius = corner,
    )
    drawRoundRect(
        Brush.verticalGradient(
            0f to lerp(theme.start, Color.White, 0.35f).copy(alpha = 0.55f), 0.12f to theme.start.copy(alpha = 0.38f), 1f to theme.end.copy(alpha = 0.32f),
        ),
        topLeft = Offset(edge / 2f, edge / 2f),
        size = Size(size.width - edge, size.height - edge),
        cornerRadius = corner,
        style = Stroke(edge),
    )
    val inset = size.width * SCREW_INSET
    for (x in floatArrayOf(inset, size.width - inset)) {
        for (y in floatArrayOf(inset, size.height - inset)) drawBoxScrew(Offset(x, y), size.width * 0.02f)
    }
    // A shadow the driver sits down into, then the ring's unlit tube.
    drawCircle(
        Brush.radialGradient(0.94f to Color.Black.copy(alpha = 0.55f), 1f to Color.Transparent, radius = half),
        half,
    )
    drawCircle(signalSweep(), half * RING, alpha = 0.42f, style = Stroke(half * 0.018f))
    val rubber = Brush.radialGradient(
        CONE / RUBBER_OUTER to Color(0xFF05070E),
        0.945f to lerp(Color(0xFF05070C), theme.start, 0.13f),
        0.965f to lerp(Color(0xFF04050A), theme.start, 0.07f),
        1f to Color(0xFF020306),
        radius = half * RUBBER_OUTER,
    )
    drawCircle(Color(0xFF020306), half * RUBBER_OUTER)
    drawCircle(rubber, half * RUBBER_OUTER)
}

private fun DrawScope.drawBoxScrew(at: Offset, r: Float) {
    drawCircle(Color.Black.copy(alpha = 0.45f), r * 1.25f, at + Offset(0f, r * 0.2f))
    drawCircle(Brush.linearGradient(listOf(lerp(SignalTheme.colors.surface, Color.White, 0.18f), SignalTheme.colors.background), at - Offset(r, r), at + Offset(r, r)), r, at)
    drawCircle(lerp(SignalTheme.colors.text, SignalTheme.colors.surface, 0.45f), r, at, style = Stroke(r * 0.14f))
    val arm = r * 0.42f
    val line = r * 0.24f
    drawLine(lerp(SignalTheme.colors.text, SignalTheme.colors.surface, 0.28f), at - Offset(arm, arm), at + Offset(arm, arm), line, StrokeCap.Round)
    drawLine(lerp(SignalTheme.colors.text, SignalTheme.colors.surface, 0.28f), at + Offset(-arm, arm), at + Offset(arm, -arm), line, StrokeCap.Round)
}

/** The ring fully lit, its glow over the box, and the light it throws on the rubber. */
private fun DrawScope.drawSubwooferLight() {
    val half = size.minDimension / 2f
    if (half <= 0f) return
    val sweep = signalSweep()
    // Many thin veils, wider ones further apart, so the glow thins out with no edge to it.
    for (i in GLOW_VEILS downTo 1) {
        val out = i / GLOW_VEILS.toFloat()
        drawCircle(sweep, half * RING, alpha = 0.034f * (1.25f - out), style = Stroke(half * (0.02f + 0.17f * out * out)))
    }
    drawCircle(sweep, half * RING, style = Stroke(half * 0.022f))
    drawCircle(Color.White, half * RING, alpha = 0.45f, style = Stroke(half * 0.007f))
    drawCircle(sweep, half * 0.888f, alpha = 0.32f, style = Stroke(half * 0.03f))
}

/** The cone: a dished disc covered in rings of dots, darker toward the cap. */
private fun DrawScope.drawSubwooferCone() {
    val theme = SignalTheme.colors
    val dot = lerp(lerp(theme.start, theme.end, 0.55f), theme.surface, 0.30f)
    val half = size.minDimension / 2f
    if (half <= 0f) return
    val rim = half * CONE
    drawCircle(
        Brush.radialGradient(
            0.45f to theme.background,
            0.72f to lerp(theme.surface, theme.end, 0.10f),
            0.94f to lerp(theme.background, theme.surface, 0.7f),
            1f to theme.background,
            radius = rim,
        ),
        rim,
    )
    val gap = half * 0.031f
    var r = half * (CAP + 0.05f)
    var ring = 0
    while (r < rim - gap * 0.7f) {
        val count = (2f * PI.toFloat() * r / gap).roundToInt()
        val turn = if (ring % 2 == 0) 0f else 0.5f
        val across = (r / half - CAP) / (CONE - CAP)
        val dots = List(count) { i ->
            val a = 2f * PI.toFloat() * (i + turn) / count
            center + Offset(cos(a) * r, sin(a) * r)
        }
        drawPoints(
            dots, PointMode.Points,
            dot.copy(alpha = 0.22f + 0.36f * sin(PI.toFloat() * across.coerceIn(0f, 1f))),
            strokeWidth = half * 0.0125f, cap = StrokeCap.Round,
        )
        r += gap
        ring++
    }
    // Light from the top left, and the lip where it meets the rubber.
    drawCircle(
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.07f), Color.Transparent, Color.Black.copy(alpha = 0.28f)),
            center - Offset(rim * 0.7f, rim * 0.7f), center + Offset(rim * 0.7f, rim * 0.7f),
        ),
        rim,
    )
    drawCircle(lerp(theme.start, theme.surface, 0.5f), rim, alpha = 0.55f, style = Stroke(half * 0.007f))
}

/** The shadow the cap throws on the cone, and the ring the cover is set in. */
private fun DrawScope.drawCapRim() {
    val half = size.minDimension / 2f
    if (half <= 0f) return
    drawCircle(
        Brush.radialGradient(0.70f to Color.Black.copy(alpha = 0.75f), 1f to Color.Transparent, center = center + Offset(0f, half * 0.02f), radius = half * 0.56f),
        half * 0.56f, center + Offset(0f, half * 0.02f),
    )
    drawCircle(SignalTheme.colors.background, half * CAP)
    drawCircle(
        Brush.linearGradient(
            listOf(lerp(SignalTheme.colors.start, Color.White, 0.65f), lerp(SignalTheme.colors.end, SignalTheme.colors.surface, 0.35f)),
            center - Offset(half * CAP, half * CAP), center + Offset(half * CAP, half * CAP),
        ),
        half * CAP, style = Stroke(half * 0.011f),
    )
}

/** What makes the flat cover a dome: light at the top left, shade gathering at its far edge. */
private fun DrawScope.drawDome() {
    val r = size.minDimension / 2f
    if (r <= 0f) return
    drawCircle(
        Brush.radialGradient(
            0f to Color.Transparent, 0.62f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.62f),
            center = center - Offset(r * 0.14f, r * 0.18f), radius = r * 1.2f,
        ),
        r,
    )
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.34f), 1f to Color.Transparent,
            center = center - Offset(r * 0.36f, r * 0.46f), radius = r * 0.72f,
        ),
        r,
    )
}
