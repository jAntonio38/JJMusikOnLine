package com.music.bitchord.ui.components

import com.music.bitchord.ui.theme.readableOnLight
import com.music.bitchord.ui.theme.SignalPalette
import com.music.bitchord.ui.theme.SignalTheme
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.theme.SignalStart
import com.music.bitchord.ui.theme.SignalEnd
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the header's mark is doing: resting, sending while music plays, or hunting for a stream. */
enum class SignalState { IDLE, PLAYING, SEARCHING }

/**
 * One breath of the two Js, in and out. JJMusik's own logo breathes at the same
 * pace, which is what makes the two apps read as family.
 */
const val SIGNAL_BREATH_MS = 3_600L

/** One round of the arcs: half a breath, so the two never drift apart. */
private const val SIGNAL_WAVE_MS = SIGNAL_BREATH_MS / 2
private const val SIGNAL_SEARCH_MS = SIGNAL_BREATH_MS / 4

/** The outer arc follows the inner by this much of a round. */
private const val OUTER_ARC_DELAY = 0.12f

/** Js, then arcs, once as the mark first appears. */
private const val ENTRANCE_MS = 700L

/** Light this slow looks the same at fifteen frames a second as at sixty. */
private const val BREATH_FRAME_GAP_MS = 60L

/** How lit the breath is at [ms]: 0 at rest, 1 halfway round, the same way up as down. */
fun signalBreath(ms: Long): Float {
    val turn = (ms.mod(SIGNAL_BREATH_MS)).toFloat() / SIGNAL_BREATH_MS
    return (0.5f - 0.5f * cos(2f * PI.toFloat() * turn))
}

/** An arc's flash at [turn] of its round: lit over the first half, then dark until the next. */
internal fun signalFlash(turn: Float): Float {
    val t = turn.mod(1f)
    return if (t >= 0.62f) 0f else sin(PI.toFloat() * t / 0.62f)
}

/**
 * Time for the breathing things in the header, on the device's own clock rather
 * than one started per element, so the logo and the search glass always breathe
 * together. Read it at draw only. Frames stop with the window, and altogether
 * while [running] is false.
 */
@Composable
fun rememberSignalClock(running: Boolean, frameGapMs: Long = BREATH_FRAME_GAP_MS): State<Long> {
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(running, frameGapMs) {
        if (!running) {
            clock.longValue = 0L
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos { clock.longValue = it / 1_000_000L }
            delay(frameGapMs)
        }
    }
    return clock
}

private val JPaths = listOf(
    "M18.5,19v18.5a7,7 0,0 1,-12.4 4.4",
    "M38,19v18.5a7,7 0,0 1,-12.4 4.4",
)
private const val INNER_ARC = "M46.5,26a9.5,9.5 0,0 1,0 12.5"
private const val OUTER_ARC = "M53,19.5a19,19 0,0 1,0 25.5"
private const val J_STROKE = 6.5f
private const val ARC_STROKE = 4.6f

/** The mark's own box, off the launcher icon's 64-unit drawing. */
private const val MARK_WIDTH = 62f
private const val MARK_HEIGHT = 36f
private const val MARK_LEFT = 1f
private const val MARK_TOP = 14f

/**
 * The two Js and their signal.
 *
 * Every part is painted once into a layer of its own; what moves is that
 * layer's alpha and scale, so a frame of it redraws and recomposes nothing.
 */
@Composable
fun SignalMark(
    state: SignalState,
    animate: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 24.dp,
) {
    val clock = rememberSignalClock(animate)
    // Counts up once, as the mark first appears, and rests at its end from then on.
    val entrance = rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(animate) {
        if (!animate) entrance.longValue = ENTRANCE_MS
        if (entrance.longValue >= ENTRANCE_MS) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (entrance.longValue < ENTRANCE_MS) {
            withFrameNanos { entrance.longValue = ((it - start) / 1_000_000L).coerceAtMost(ENTRANCE_MS) }
        }
    }
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val near = if (light) SignalStartOnLight else SignalStart
    Box(modifier.size(width = height * (MARK_WIDTH / MARK_HEIGHT), height = height)) {
        SignalStrokes(
            JPaths,
            J_STROKE,
            near,
            Modifier.graphicsLayer {
                val seen = (entrance.longValue / (ENTRANCE_MS * 0.6f)).coerceIn(0f, 1f)
                alpha = seen
                val scale = 0.8f + 0.2f * seen
                scaleX = scale
                scaleY = scale
            },
        )
        // The brighter copy and its halo, which only ever fades in and out over the first.
        SignalStrokes(
            JPaths,
            J_STROKE,
            near,
            Modifier.graphicsLayer {
                // Held half lit when it may not move, so a phone on battery saver still has a lit logo.
                alpha = if (animate) signalBreath(clock.value) else 0.5f
            },
            lit = true,
        )
        listOf(INNER_ARC, OUTER_ARC).forEachIndexed { index, arc ->
            val rest = if (index == 0) 0.62f else 0.38f
            SignalStrokes(
                listOf(arc),
                ARC_STROKE,
                near,
                Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.68f, 0.5f)
                    val entered = ((entrance.longValue - ENTRANCE_MS * (0.45f + 0.2f * index)) / (ENTRANCE_MS * 0.35f)).coerceIn(0f, 1f)
                    val flash = when {
                        !animate || state == SignalState.IDLE -> 0f
                        else -> {
                            val round = if (state == SignalState.SEARCHING) SIGNAL_SEARCH_MS else SIGNAL_WAVE_MS
                            signalFlash(clock.value.mod(round).toFloat() / round - OUTER_ARC_DELAY * index)
                        }
                    }
                    alpha = entered * if (state == SignalState.IDLE) {
                        // Nothing to send: the arcs only breathe with the Js.
                        rest + if (animate) 0.22f * signalBreath(clock.value) else 0f
                    } else {
                        0.32f + 0.68f * flash
                    }
                    val scale = 1f + 0.07f * flash
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}

@Composable
private fun SignalStrokes(
    paths: List<String>,
    strokeWidth: Float,
    near: Color,
    modifier: Modifier,
    lit: Boolean = false,
) {
    val shapes: List<Path> = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Box(
        // The layer reaches past the mark on every side, or it would cut the halo off square.
        Modifier
            .layout { measurable, constraints ->
                val bleed = (constraints.maxHeight / MARK_HEIGHT * BLEED).roundToInt()
                val placeable = measurable.measure(
                    Constraints.fixed(constraints.maxWidth + bleed * 2, constraints.maxHeight + bleed * 2),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-bleed, -bleed) }
            }
            .then(modifier)
            .drawWithCache {
                val unit = size.height / (MARK_HEIGHT + BLEED * 2)
                val halo = gradient(near, SignalEnd)
                val brush = if (lit) gradient(lerp(near, Color.White, 0.5f), lerp(SignalEnd, Color.White, 0.4f)) else halo
                onDrawBehind {
                    withTransform({
                        scale(unit, unit, pivot = Offset.Zero)
                        translate(BLEED - MARK_LEFT, BLEED - MARK_TOP)
                    }) {
                        shapes.forEach { shape ->
                            if (lit) {
                                // A halo without a blur: the same stroke again, wider and fainter.
                                HALO.forEach { (extra, alpha) ->
                                    drawPath(shape, halo, alpha, Stroke(strokeWidth + extra, cap = StrokeCap.Round))
                                }
                            }
                            drawPath(shape, brush, style = Stroke(strokeWidth, cap = StrokeCap.Round))
                        }
                    }
                }
            },
    )
}

private fun gradient(from: Color, to: Color) = Brush.linearGradient(listOf(from, to), Offset(9f, 14f), Offset(54f, 50f))

/** Extra width and alpha of each pass, widest first. Many faint ones, so no edge shows between them. */
private val HALO = List(8) { pass -> (16f - pass * 2f) to 0.085f }

/** Room round the mark for the widest halo, in its own units. */
private const val BLEED = 12f

/** The cyan end where the page is white: the bright one all but vanishes there. */
private val SignalStartOnLight: Color
    get() = if (SignalTheme.palette == SignalPalette.SIGNAL) Color(0xFF0A9FB5) else readableOnLight(SignalStart)

/** The header's logo: the mark, and the name with its Js in the gradient. Tapped, it opens [onClick]. */
@Composable
fun SignalWordmark(
    name: String,
    state: SignalState,
    animate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "wordmarkPress")
    val plain = MaterialTheme.colorScheme.onBackground
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val text = remember(name, plain, light) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = if (light) SignalStartOnLight else SignalStart)) { append(name.take(2)) }
            withStyle(SpanStyle(color = plain)) { append(name.drop(2)) }
        }
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = press, indication = null, onClick = onClick)
            .clearAndSetSemantics { contentDescription = name },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalMark(state = state, animate = animate)
        Box {
            val style = MaterialTheme.typography.titleLarge
            Text(text = text, style = style, maxLines = 1, softWrap = false)
            // The name's own Js breathe with the mark's: a lit copy over them that only fades.
            val clock = rememberSignalClock(animate)
            val glow = if (light) SignalStartOnLight else SignalStart
            Text(
                text = name.take(2),
                style = style.copy(
                    color = lerp(glow, Color.White, if (light) 0f else 0.55f),
                    shadow = Shadow(glow, blurRadius = with(LocalDensity.current) { 11.dp.toPx() }),
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    alpha = if (animate) signalBreath(clock.value) else 0.5f
                    clip = false
                    // Unclipped only while the layer isn't flattened to its own bounds first.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
            )
        }
    }
}
