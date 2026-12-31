package com.music.bitchord.ui.components

import com.music.bitchord.ui.theme.SignalShapes
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

data class BottomTab(
    val label: String,
    val icon: ImageVector,
)

/**
 * The gap between the pill's glass edge and the tabs inside it.
 *
 * Apple's selection sits about 4pt in from its tab bar's edge, measured off
 * the WWDC Liquid Glass frames; it was 8 here, then 6.
 *
 * Shared with [GlassNavBar], which is meant to measure the same as this bar
 * rather than merely near it.
 */
internal val PILL_INSET = 4.dp

/**
 * The tab bar's margin at either side of the screen: Apple's is 19pt, wider
 * than the page's own [BAR_GUTTER].
 */
internal val NAV_BAR_GUTTER = 19.dp

/**
 * How far above [floatingBarInsets] the bar sits: on a gesture inset of 15dp
 * this puts its foot 21dp off the screen's edge, where Apple's is.
 */
internal val NAV_BAR_LIFT = 6.dp

/**
 * How far the floating bars stand off the bottom edge: the system navigation
 * bar's inset, but never less than a gesture bar's.
 *
 * With the gesture hint (or the navigation bar itself) switched off that inset
 * is zero, and the tab bar dropped onto the screen's very edge. It keeps the
 * height it has with the hint showing instead. Three-button navigation is
 * taller than the floor, so it still wins there.
 */
internal val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

/**
 * Left and right safe-area insets for landscape windows: Android's side
 * navigation bar (3-button or gesture) plus any camera punch-hole / display
 * cutout. Zero in portrait, so portrait layouts are untouched to the pixel.
 */
internal val horizontalSafeInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal)

/** A gesture bar's inset — 45px at the test phone's 3x density. */
private val GESTURE_BAR_FLOOR = 15.dp

/**
 * Each tab's own vertical padding, and the counterweight to [PILL_INSET].
 *
 * The pill has no height of its own — it is whatever its contents come to — so
 * taking 2dp off the inset above would have shortened the whole bar by 4. The
 * same 2dp is added back here instead, which leaves the bar's outer height
 * exactly where it was and moves the boundary rather than the bar. The two
 * numbers are a pair: change one and the bar's height moves unless the other
 * moves against it.
 */
internal val TAB_VERTICAL_PADDING = 6.5.dp

/** The gap between a tab's glyph and its label, in both bars. */
internal val TAB_ICON_LABEL_GAP = 1.dp

/**
 * A tab's glyph box. Apple's glyphs stand 21 to 24pt in a bar 61pt tall, a
 * larger share of it than these had at 25dp in 70; at 28 they come out at
 * Apple's sizes, and with the padding above the bar is 62dp.
 */
internal val TAB_ICON_SIZE = 28.dp

/** A tab's label: Apple's 10pt, letter-spaced as SF Pro Text sets it. */
@Composable
internal fun tabLabelStyle(): TextStyle =
    MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp)

/**
 * The spring the selection indicator and the tab glyphs both travel on.
 *
 * Damping 0.72 rather than the 0.5 it was: half-damped overshoots two or three
 * times, and a run of diminishing bounces is what makes a control read as a
 * spring rather than as a material. This settles on the second approach — one
 * soft pass beyond the mark and done — which is the difference between bouncy
 * and alive.
 *
 * Stiffness 320 puts the whole movement at roughly a third of a second, quick
 * enough that the tap and the arrival feel like one event.
 */
internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/** How much wider the chosen tab is than the others: it is the only one that shows its name. */
private const val OPEN_TAB_EXTRA = 1.5f

private val BAR_PADDING = 6.dp
private val TAB_PADDING = 13.dp
private val TAB_GLYPH = 25.dp

/**
 * The tabs in one rounded bar. Only the chosen one shows its name, beside its glyph on
 * a cyan tint; it opens as the last one closes, on one spring, so choosing a tab reads
 * as the name sliding along the bar.
 *
 * A finger drawn along the bar carries the choice with it, and lets go on a tab.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun FloatingBottomBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    /** Called when the user taps the currently active tab (scroll-to-top). */
    onActiveTabTap: () -> Unit = {},
) {
    val shape = SignalShapes.Bar
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    // The tab under a finger being drawn along the bar, ahead of it being chosen.
    var dragged by remember { mutableStateOf<Int?>(null) }
    val shown = dragged ?: selectedIndex
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentCount by rememberUpdatedState(tabs.size)
    val currentRtl by rememberUpdatedState(rtl)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    Box(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (reduceDynamicBlur) {
                    Modifier.background(container)
                } else if (useGlass) {
                    Modifier.liquidGlass(shape = shape)
                } else {
                    Modifier.optimizedHazeEffect(
                        state = hazeState,
                        style = HazeMaterials.thick(container),
                    )
                },
            )
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
            .padding(BAR_PADDING),
    ) {
        // A real glass pill samples whatever artwork is behind it, not the theme's surface
        // colour, so its glyphs are black or white by the backdrop instead of the theme's grey.
        val glassTint = glassContentColor().takeIf { useGlass && !reduceDynamicBlur }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .pointerInput(Unit) {
                    var x = 0f
                    fun track() {
                        val at = tabAt(if (currentRtl) size.width - x else x, size.width.toFloat(), currentCount, dragged ?: currentSelected)
                        if (at != dragged) {
                            if (dragged != null) haptics.play(Haptic.Tick)
                            dragged = at
                        }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            x = start.x
                            track()
                        },
                        onDragCancel = { dragged = null },
                        onDragEnd = {
                            dragged?.takeIf { it != currentSelected }?.let { currentOnTabSelected(it) }
                            dragged = null
                        },
                        onHorizontalDrag = { change, _ ->
                            x = change.position.x
                            track()
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val open by animateFloatAsState(
                    targetValue = if (index == shown) 1f else 0f,
                    animationSpec = if (reduceAnimation) snap() else TabSpring,
                    label = "tabOpen",
                )
                BottomBarItem(
                    tab = tab,
                    selected = index == selectedIndex,
                    open = open,
                    glassTint = glassTint,
                    onClick = {
                        if (index == selectedIndex) onActiveTabTap() else haptics.play(Haptic.Select)
                        onTabSelected(index)
                    },
                    modifier = Modifier.weight(1f + OPEN_TAB_EXTRA * open.coerceIn(0f, 1f)),
                )
            }
        }
    }
}

/** No overshoot: a tab that sprang past its width would shove its neighbours about. */
private val TabSpring = spring<Float>(dampingRatio = 1f, stiffness = 420f)

/** The tab at [x] along a bar [width] wide with [open] of its [count] tabs open. */
internal fun tabAt(x: Float, width: Float, count: Int, open: Int): Int {
    if (count <= 0 || width <= 0f) return 0
    val unit = width / (count + OPEN_TAB_EXTRA)
    var edge = 0f
    for (index in 0 until count) {
        edge += unit * if (index == open) 1f + OPEN_TAB_EXTRA else 1f
        if (x < edge) return index
    }
    return count - 1
}

@Composable
private fun BottomBarItem(
    tab: BottomTab,
    selected: Boolean,
    /** 0 as a bare glyph, 1 with its name out. */
    open: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Overrides the theme's tints on liquid glass. */
    glassTint: Color? = null,
) {
    val accent = glassTint ?: MaterialTheme.colorScheme.primary
    val rest = glassTint?.copy(alpha = 0.65f) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val shownOpen = open.coerceIn(0f, 1f)
    val tint = lerp(rest, accent, shownOpen)
    Row(
        modifier = modifier
            .clip(SignalShapes.BarItem)
            .background(accent.copy(alpha = 0.16f * shownOpen))
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = TAB_PADDING, horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(TAB_GLYPH),
        )
        if (shownOpen > 0f) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    // The glyph already carries the name for a screen reader.
                    .clearAndSetSemantics {}
                    .layout { measurable, constraints ->
                        val gap = 7.dp.roundToPx()
                        val text = measurable.measure(
                            constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - gap).coerceAtLeast(0)),
                        )
                        layout(((text.width + gap) * shownOpen).roundToInt(), text.height) {
                            text.placeRelative(gap, 0)
                        }
                    }
                    .graphicsLayer { alpha = shownOpen },
            )
        }
    }
}
