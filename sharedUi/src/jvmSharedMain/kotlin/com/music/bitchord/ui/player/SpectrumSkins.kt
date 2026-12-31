package com.music.bitchord.ui.player

import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.lerp
import com.music.bitchord.ui.theme.SignalTheme
import com.music.bitchord.ui.theme.SignalColors
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/** How many bars the Bars layout has. */
internal const val BAR_COUNT = 22

/** How many rays go down each side of the Circle layout's cover. */
internal const val RAY_COUNT = 36

private const val ATTACK_S = 0.025f
private const val RELEASE_S = 0.13f
private const val PEAK_HOLD_S = 0.35f
private const val PEAK_FALL_S = 2f

/**
 * The spectrum as it is drawn: quick to rise, slower to fall, with each band's last peak left hanging above it. The
 * song's own loudest passages set the scale, so a quiet master fills the panel as a loud one does.
 */
internal class SpectrumMotion {
    val levels = FloatArray(FINE_BANDS)
    val peaks = FloatArray(FINE_BANDS)
    private val held = FloatArray(FINE_BANDS)
    private var loudest = 0f

    /** Moves on by [dt] seconds toward [heard], or toward rest when nothing is. */
    fun step(heard: FloatArray?, dt: Float) {
        if (heard != null) loudest = max(heard.max(), loudest * exp(-dt / 20f))
        val scale = 0.95f / loudest.coerceIn(QUIETEST, 1f)
        val rise = 1f - exp(-dt / ATTACK_S)
        val fall = 1f - exp(-dt / RELEASE_S)
        for (i in levels.indices) {
            val target = if (heard != null) (heard[i] * scale).coerceIn(0f, 1f) else 0f
            levels[i] += (target - levels[i]) * if (target > levels[i]) rise else fall
            if (levels[i] >= peaks[i]) {
                peaks[i] = levels[i]
                held[i] = 0f
            } else {
                held[i] += dt
                if (held[i] > PEAK_HOLD_S) peaks[i] = max(levels[i], peaks[i] - dt / PEAK_FALL_S)
            }
        }
    }

    val settled: Boolean get() = levels.all { it < 0.003f } && peaks.all { it < 0.003f }

    /** Bar [index] of [BAR_COUNT], from [of]. */
    fun bar(of: FloatArray, index: Int): Float = max(of[index * 2], of[index * 2 + 1])

    /** Ray [index] of [RAY_COUNT] down one side, bass at the top. */
    fun ray(index: Int): Float {
        val at = index * (FINE_BANDS - 1f) / (RAY_COUNT - 1)
        val low = at.toInt().coerceAtMost(FINE_BANDS - 2)
        return levels[low] + (levels[low + 1] - levels[low]) * (at - low)
    }

    private companion object {
        /** Below this a passage is quiet, and is shown quiet. */
        const val QUIETEST = 0.45f
    }
}

/** What [rememberSpectrum] keeps moving. Read [tick] while drawing to be drawn again with each step. */
internal class SpectrumFeed {
    val motion = SpectrumMotion()
    var flash = 0f
    val tick = mutableLongStateOf(0L)
}

/** The spectrum of what is being heard, moving only while there is something to move it and someone to see it. */
@Composable
private fun rememberSpectrum(trackKey: String, isPlaying: Boolean, held: FloatArray?): SpectrumFeed {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val foreground = com.music.bitchord.ui.rememberIsForeground()
    val feed = remember(trackKey) { SpectrumFeed() }
    if (held != null) {
        remember(held) {
            repeat(60) { feed.motion.step(held, 0.016f) }
            repeat(3) { feed.motion.step(FloatArray(FINE_BANDS) { held[it] * 0.6f }, 0.05f) }
            feed.flash = 0.6f
        }
        return feed
    }
    val listening = isPlaying && !reduced && foreground
    if (listening) {
        DisposableEffect(Unit) {
            PlayerPlatform.host.setVisualizerDetailed(true)
            PlayerPlatform.host.setVisualizerActive(true)
            onDispose {
                PlayerPlatform.host.setVisualizerActive(false)
                PlayerPlatform.host.setVisualizerDetailed(false)
            }
        }
    }
    LaunchedEffect(feed, listening, reduced, foreground) {
        val hits = SubwooferHits()
        val heard = FloatArray(FINE_BANDS)
        var previous = -1L
        while (listening || !feed.motion.settled || feed.flash > 0.004f) {
            withInfiniteAnimationFrameNanos { now ->
                if (previous < 0L) previous = now
                // A 120 Hz screen gains nothing over sixty of these a second.
                if (now - previous < MIN_STEP_NS) return@withInfiniteAnimationFrameNanos
                val dt = ((now - previous) / 1e9f).coerceIn(0f, 0.05f)
                previous = now
                val known = listening && PlayerPlatform.host.readVisualizerFine(heard)
                feed.motion.step(heard.takeIf { known }, dt)
                val sub = if (listening) PlayerPlatform.host.readVisualizerSub() else -1f
                val hit = if (sub >= 0f) hits.feed(sub, dt) else 0f
                feed.flash = max(hit, feed.flash * exp(-dt / 0.18f))
                feed.tick.longValue = now
            }
        }
    }
    return feed
}

private const val MIN_STEP_NS = 14_000_000L

/** The dark panel both are drawn on: lit faintly from its top corner in the theme's colours. */
private fun DrawScope.drawSpectrumPanel(colors: SignalColors, cornerPx: Float) {
    drawRect(lerp(colors.background, colors.surface, 0.75f))
    drawRect(
        Brush.radialGradient(
            listOf(colors.start.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.1f, 0f), radius = size.width * 0.9f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            listOf(colors.end.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width, size.height), radius = size.width * 0.8f,
        ),
    )
    val edge = 1.5.dp.toPx()
    drawRoundRect(
        Brush.linearGradient(listOf(colors.start.copy(alpha = 0.5f), Color.White.copy(alpha = 0.10f), colors.end.copy(alpha = 0.5f))),
        topLeft = Offset(edge / 2f, edge / 2f),
        size = Size(size.width - edge, size.height - edge),
        cornerRadius = CornerRadius(cornerPx),
        style = Stroke(edge),
    )
}

/** The Bars visualizer: the spectrum as thick bars standing on their own reflection. */
@Composable
internal fun SpectrumBars(trackKey: String, isPlaying: Boolean, modifier: Modifier = Modifier, held: FloatArray? = null) {
    val feed = rememberSpectrum(trackKey, isPlaying, held)
    val colors = SignalTheme.colors
    val intensity by PlayerSettings.subwooferIntensity.collectAsStateWithLifecycle()
    val strength by rememberUpdatedState(intensity.reach)
    Box(modifier.drawWithCache {
        val base = size.height * 0.76f
        val tallest = size.height * 0.66f
        val room = size.width * 0.91f
        val slot = room / (BAR_COUNT - 1f / 3f)
        val width = slot * 2f / 3f
        val left = (size.width - room) / 2f
        val corner = CornerRadius(width / 2f)
        val fill = Brush.verticalGradient(listOf(colors.start, colors.end), startY = base - tallest, endY = base)
        val mirror = Brush.verticalGradient(
            listOf(colors.end.copy(alpha = 0.34f), Color.Transparent), startY = base, endY = base + tallest * 0.38f,
        )
        onDrawBehind {
            drawSpectrumPanel(colors, size.minDimension * CoverSkinKind.BARS.corner)
            feed.tick.longValue
            val motion = feed.motion
            for (i in 0 until BAR_COUNT) {
                val x = left + slot * i
                val level = (motion.bar(motion.levels, i) * strength).coerceAtMost(1f)
                val high = max(width, tallest * level)
                // Light round the bar, then the bar.
                val glow = width * 0.45f
                drawRoundRect(
                    fill, Offset(x - glow, base - high - glow), Size(width + glow * 2f, high + glow * 2f),
                    CornerRadius(width / 2f + glow), alpha = 0.16f * level,
                )
                drawRoundRect(fill, Offset(x, base - high), Size(width, high), corner)
                drawRoundRect(mirror, Offset(x, base + size.height * 0.024f), Size(width, high * 0.36f), corner)
                val top = tallest * (motion.bar(motion.peaks, i) * strength).coerceAtMost(1f)
                if (top > width * 1.2f) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.85f),
                        Offset(x, base - top - size.height * 0.03f), Size(width, width * 0.42f), CornerRadius(width * 0.21f),
                    )
                }
            }
        }
    })
}

/** The Circle visualizer: the cover in the middle, still, with the spectrum standing out from its ring. */
@Composable
internal fun SpectrumCircle(
    art: Any?, trackKey: String, isPlaying: Boolean, modifier: Modifier = Modifier, held: FloatArray? = null,
) {
    val feed = rememberSpectrum(trackKey, isPlaying, held)
    val colors = SignalTheme.colors
    val intensity by PlayerSettings.subwooferIntensity.collectAsStateWithLifecycle()
    val strength by rememberUpdatedState(intensity.reach)
    Box(
        modifier.drawWithCache {
            val side = size.minDimension
            val ring = side * 0.243f
            val foot = side * 0.268f
            val reach = side * 0.215f
            val thick = side * 0.0105f
            val sweep = Brush.linearGradient(listOf(colors.start, colors.end), Offset(side * 0.2f, side * 0.15f), Offset(side * 0.8f, side * 0.85f))
            onDrawBehind {
                drawSpectrumPanel(colors, size.minDimension * CoverSkinKind.CIRCLE.corner)
                feed.tick.longValue
                for (i in 0 until RAY_COUNT) {
                    val level = (feed.motion.ray(i) * strength).coerceAtMost(1f)
                    val length = side * 0.014f + reach * level
                    val angle = PI.toFloat() * (i + 0.5f) / RAY_COUNT
                    for (mirrored in 0..1) {
                        val across = if (mirrored == 0) sin(angle) else -sin(angle)
                        val out = Offset(across, -cos(angle))
                        val from = center + out * foot
                        val to = center + out * (foot + length)
                        drawLine(sweep, from, to, thick * 2.6f, StrokeCap.Round, alpha = 0.18f * level)
                        drawLine(sweep, from, to, thick, StrokeCap.Round)
                    }
                }
                drawCircle(sweep, ring, style = Stroke(side * 0.010f))
                // The two arcs of the logo's signal, one each side, that light up on the hits.
                // Out by the panel's sides where it is wider than the circle needs.
                val arc = (size.width * 0.462f).coerceAtMost(side * 0.62f)
                val flash = (feed.flash * strength).coerceIn(0f, 1f)
                for (start in floatArrayOf(-34f, 146f)) {
                    if (flash > 0.02f) {
                        drawArc(
                            sweep, start, 68f, false, center - Offset(arc, arc), Size(arc * 2f, arc * 2f),
                            alpha = 0.22f * flash, style = Stroke(side * 0.034f, cap = StrokeCap.Round),
                        )
                    }
                    drawArc(
                        sweep, start, 68f, false, center - Offset(arc, arc), Size(arc * 2f, arc * 2f),
                        alpha = 0.34f + 0.66f * flash, style = Stroke(side * 0.011f, cap = StrokeCap.Round),
                    )
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = art, animationSpec = tween(320), label = "circleCover") { cover ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LayoutArtwork(cover, Modifier.squareOf(0.435f).clip(CircleShape), allowAutoMix = false)
            }
        }
    }
}

/** A square [share] of the shorter side across, however wide the room is. */
private fun Modifier.squareOf(share: Float): Modifier = layout { measurable, constraints ->
    val side = (minOf(constraints.maxWidth, constraints.maxHeight) * share).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}
