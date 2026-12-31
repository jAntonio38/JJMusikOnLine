package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.PlayerVisualizer
import com.music.bitchord.data.settings.SubwooferIntensity
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.components.PillSegmentedControl
import com.music.bitchord.ui.theme.OnSignal
import com.music.bitchord.ui.theme.SignalBrush
import com.music.bitchord.ui.theme.SignalShapes
import com.music.bitchord.ui.theme.SignalStart
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.stringResource

/** Whether the player's visualizers are being picked from: opened from its bottom bar. */
internal object PlayerVisualizers {
    var open by mutableStateOf(false)
}

/** The visualizers, apart from the layouts: none, or one shown over whichever layout is picked. */
@Composable
internal fun PlayerVisualizerDrawer(hazeState: HazeState) {
    if (!PlayerVisualizers.open) return
    PlayerBackHandler(enabled = true) { PlayerVisualizers.open = false }
    val shortcuts = LocalPlayerShortcuts.current
    val picked by PlayerSettings.visualizer.collectAsStateWithLifecycle()
    val movement by PlayerSettings.subwooferIntensity.collectAsStateWithLifecycle()
    PlayerDrawer(
        hazeState = hazeState,
        title = stringResource(Res.string.visualizer_title),
        onDismiss = { PlayerVisualizers.open = false },
        maxHeight = androidx.compose.ui.unit.Dp.Unspecified,
    ) {
        VisualizerList(picked) { shortcuts?.onPickVisualizer?.invoke(it) }
        Text(
            stringResource(Res.string.visualizer_movement),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        )
        PillSegmentedControl(
            options = listOf(Res.string.movement_soft, Res.string.movement_normal, Res.string.movement_strong).map { stringResource(it) },
            selectedIndex = movement.ordinal,
            onSelect = { shortcuts?.onPickMovement?.invoke(SubwooferIntensity.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun VisualizerList(picked: PlayerVisualizer, onPick: (PlayerVisualizer) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PlayerVisualizer.entries.forEach { visualizer ->
            val (icon, name, line) = when (visualizer) {
                PlayerVisualizer.OFF -> Triple(Icons.Rounded.Album, Res.string.visualizer_off, Res.string.visualizer_off_line)
                PlayerVisualizer.BARS -> Triple(Icons.Rounded.BarChart, Res.string.visualizer_bars, Res.string.visualizer_bars_line)
                PlayerVisualizer.CIRCLE -> Triple(Icons.Rounded.TripOrigin, Res.string.visualizer_circle, Res.string.visualizer_circle_line)
            }
            val on = visualizer == picked
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(ROW_SHAPE)
                    .background(if (on) SignalStart.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f))
                    .then(if (on) Modifier.border(1.dp, SignalStart.copy(alpha = 0.5f), ROW_SHAPE) else Modifier)
                    .selectable(selected = on, role = Role.RadioButton) { onPick(visualizer) }
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(42.dp).clip(SignalShapes.Control).then(
                        if (on) Modifier.background(SignalBrush) else Modifier.background(SignalStart.copy(alpha = 0.12f)),
                    ),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, contentDescription = null, tint = if (on) OnSignal else SignalStart, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(name), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        stringResource(line), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.66f),
                    )
                }
            }
        }
    }
}
