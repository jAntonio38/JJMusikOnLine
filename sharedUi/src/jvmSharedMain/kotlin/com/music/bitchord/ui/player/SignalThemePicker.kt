package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.theme.SignalPalette
import com.music.bitchord.ui.theme.SignalShapes
import com.music.bitchord.ui.theme.SignalTheme
import com.music.bitchord.ui.theme.signalColors
import dev.chrisbanes.haze.HazeState
import org.jetbrains.compose.resources.stringResource

@Composable
private fun paletteName(palette: SignalPalette): String = stringResource(
    when (palette) {
        SignalPalette.SIGNAL -> Res.string.theme_signal
        SignalPalette.COVER -> Res.string.theme_cover
        SignalPalette.REEF -> Res.string.theme_reef
        SignalPalette.LIME -> Res.string.theme_lime
        SignalPalette.LAVENDER -> Res.string.theme_lavender
        SignalPalette.AMBER -> Res.string.theme_amber
        SignalPalette.CARBON -> Res.string.theme_carbon
    },
)

@Composable
private fun paletteLine(palette: SignalPalette): String = stringResource(
    when (palette) {
        SignalPalette.SIGNAL -> Res.string.theme_signal_line
        SignalPalette.COVER -> Res.string.theme_cover_line
        SignalPalette.REEF -> Res.string.theme_reef_line
        SignalPalette.LIME -> Res.string.theme_lime_line
        SignalPalette.LAVENDER -> Res.string.theme_lavender_line
        SignalPalette.AMBER -> Res.string.theme_amber_line
        SignalPalette.CARBON -> Res.string.theme_carbon_line
    },
)

/** The name of the theme in use, for a settings row. */
@Composable
fun signalThemeName(): String = paletteName(SignalTheme.palette)

/** The themes, each by its colours, its name and a few words. A tap is all it takes: the app changes behind it. */
@Composable
fun SignalThemeList(onPick: (SignalPalette) -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SignalPalette.entries.forEach { palette ->
            val colors = signalColors(palette, SignalTheme.cover)
            val picked = SignalTheme.palette == palette
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(ROW_SHAPE)
                    .background(if (picked) colors.start.copy(alpha = 0.14f) else ink.copy(alpha = 0.05f))
                    .then(if (picked) Modifier.border(1.dp, colors.start.copy(alpha = 0.5f), ROW_SHAPE) else Modifier)
                    .selectable(selected = picked, role = Role.RadioButton) { onPick(palette) }
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(Brush.linearGradient(listOf(colors.start, colors.end)), SignalShapes.Control)
                        .border(3.dp, colors.background, SignalShapes.Control)
                        .border(1.dp, ink.copy(alpha = 0.22f), SignalShapes.Control),
                    contentAlignment = Alignment.Center,
                ) {
                    if (picked) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(paletteName(palette), style = MaterialTheme.typography.titleMedium, color = ink)
                    Text(
                        paletteLine(palette), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = ink.copy(alpha = 0.66f),
                    )
                }
            }
        }
    }
}

/** Opens the player's list of themes from outside it, as its menu does. */
fun openPlayerThemes() { PlayerThemes.open = true }

/** Whether the player's list of themes is up: opened from its header, drawn with its other drawers. */
internal object PlayerThemes {
    var open by mutableStateOf(false)
}

@Composable
internal fun PlayerThemesDrawer(hazeState: HazeState) {
    if (!PlayerThemes.open) return
    PlayerBackHandler(enabled = true) { PlayerThemes.open = false }
    val shortcuts = LocalPlayerShortcuts.current
    PlayerDrawer(
        hazeState = hazeState,
        title = stringResource(Res.string.theme_title),
        onDismiss = { PlayerThemes.open = false },
        maxHeight = androidx.compose.ui.unit.Dp.Unspecified,
    ) { SignalThemeList(onPick = { shortcuts?.onPickTheme?.invoke(it) }) }
}

/** How tall the strip over the artwork is: the header's room, or only the pull handle's. */
internal fun playerTopStrip(header: Boolean) = if (header) 58.dp else DISMISS_STRIP_HEIGHT

/** Whether the player wears its header. Full-screen art comes up under the status bar and keeps the plain handle. */
internal fun showsPlayerHeader(layout: NowPlayingLayout, fullBleed: Boolean): Boolean = layout == NowPlayingLayout.DEFAULT && !fullBleed

/** The head of the player: the way down, where the music is coming from, and the themes. */
@Composable
internal fun PlayerHeader(song: Song, playedBy: String?, onOpenOrigin: () -> Unit, modifier: Modifier = Modifier) {
    val hidden by PlayerSettings.hideSongStatus.collectAsStateWithLifecycle()
    val shortcuts = LocalPlayerShortcuts.current
    Row(
        modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = PLAYER_GUTTER - 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleGlyph(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(Res.string.player_close),
            onClick = { shortcuts?.onDismiss?.invoke() },
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .then(if (hidden) Modifier else Modifier.clip(SignalShapes.Chip).selectable(false, role = Role.Button, onClick = onOpenOrigin)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!hidden) {
                Text(
                    stringResource(if (playedBy != null) Res.string.player_played_by else Res.string.player_playing_from).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.W500),
                    color = LocalPlayerAccent.current.copy(alpha = 0.62f),
                    maxLines = 1,
                )
                Text(
                    playedBy ?: song.radioName ?: song.playbackSource ?: song.albumName ?: stringResource(Res.string.queue),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = LocalPlayerAccent.current,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        CircleGlyph(
            icon = Icons.Rounded.Palette,
            contentDescription = stringResource(Res.string.theme_title),
            onClick = { PlayerThemes.open = true },
        )
    }
}
