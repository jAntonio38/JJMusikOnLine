package com.music.bitchord.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.Modifier.Node
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.player.PlayerSettings
import com.music.bitchord.ui.theme.SignalEnd
import com.music.bitchord.ui.theme.SignalStart
import kotlinx.coroutines.launch

/**
 * How anything tappable answers a finger: it gives a little and springs back. A big card gives less than a button,
 * so each moves about as far.
 */
object SignalPress : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun hashCode(): Int = 7
    override fun equals(other: Any?): Boolean = other === this
}

private class PressNode(private val interactions: InteractionSource) : Node(), DrawModifierNode {
    private val pressed = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            interactions.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> launch { pressed.animateTo(1f, tween(70)) }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch {
                        // A quick tap is let go of before it is drawn; it still gets to give.
                        if (pressed.value < 0.6f && !PlayerSettings.reduceAnimation.value) pressed.animateTo(0.8f, tween(50))
                        pressed.animateTo(0f, tween(120))
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val by = pressed.value
        if (by <= 0f) {
            drawContent()
            return
        }
        if (PlayerSettings.reduceAnimation.value) {
            drawContent()
        } else {
            val given = pressGiven(size.maxDimension / density) * by
            scale(1f - given) { this@draw.drawContent() }
        }
        drawRect(Color.White.copy(alpha = 0.05f * by))
    }
}

/** How much of itself something [sideDp] across gives when pressed: 8 % for a button, 3 % for a full-width card. */
internal fun pressGiven(sideDp: Float): Float = (4.4f / sideDp.coerceAtLeast(1f)).coerceIn(0.03f, 0.08f)

/** The wait, as the app shows it: the logo's signal going out, one arc after another. */
@Composable
fun SignalLoader(modifier: Modifier = Modifier, color: Color = Color.Unspecified, strokeWidth: Dp = Dp.Unspecified) {
    val reduced by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val clock = rememberSignalClock(!reduced)
    val start = SignalStart
    val end = SignalEnd
    Spacer(
        modifier
            .progressSemantics()
            .defaultMinSize(40.dp, 40.dp)
            .drawBehind {
                val side = size.minDimension
                val line = if (strokeWidth == Dp.Unspecified) side * 0.095f else strokeWidth.toPx().coerceAtMost(side * 0.13f)
                val brush = if (color == Color.Unspecified) Brush.linearGradient(listOf(start, end)) else SolidColor(color)
                val from = center - Offset(side * 0.36f, 0f)
                drawCircle(brush, line * 0.85f, from)
                for (arc in 0 until 3) {
                    val r = side * (0.24f + 0.235f * arc)
                    val lit = if (reduced) 0.5f else signalFlash((clock.value % LOADER_MS) / LOADER_MS.toFloat() - 0.15f * arc)
                    drawArc(
                        brush, -46f, 92f, false, from - Offset(r, r), Size(r * 2f, r * 2f),
                        alpha = 0.25f + 0.75f * lit, style = Stroke(line, cap = StrokeCap.Round),
                    )
                }
            },
    )
}

private const val LOADER_MS = 1_200L
