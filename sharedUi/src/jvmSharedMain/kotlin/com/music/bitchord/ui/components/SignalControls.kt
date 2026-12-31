package com.music.bitchord.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.model.Song
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.origin_device
import com.music.bitchord.sharedui.resources.origin_online
import com.music.bitchord.ui.AppUi
import com.music.bitchord.ui.theme.OnSignal
import com.music.bitchord.ui.theme.SignalBrush
import com.music.bitchord.ui.theme.SignalShapes
import org.jetbrains.compose.resources.stringResource

/** One choice in a [SignalChipRow]. */
class SignalChip(
    val label: String,
    val selected: Boolean = false,
    /** Marks a chip that starts music rather than opening or filtering something. */
    val plays: Boolean = false,
    val onClick: () -> Unit,
)

/** A row of rounded-square chips that scrolls; the chosen one carries the gradient. */
@Composable
fun SignalChipRow(
    chips: List<SignalChip>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = PAGE_GUTTER),
) {
    val state = rememberLazyListState()
    val chosen = chips.indexOfFirst { it.selected }
    // Kept in view, so a filter picked at the far end is still on screen when the page comes back.
    LaunchedEffect(chosen) {
        if (chosen >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == chosen }) state.scrollToItem(chosen)
    }
    LazyRow(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(chips, key = { index, chip -> "$index:${chip.label}" }) { _, chip ->
            val ink = if (chip.selected) OnSignal else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .clip(SignalShapes.Chip)
                    .then(
                        if (chip.selected) {
                            Modifier.background(SignalBrush)
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                        },
                    )
                    .selectable(selected = chip.selected, role = Role.Button, onClick = chip.onClick)
                    .heightIn(min = 36.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (chip.plays) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = chip.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** The gradient behind a play glyph: a rounded square, never a circle. */
fun Modifier.signalPlate(shape: Shape = SignalShapes.Control): Modifier = clip(shape).background(SignalBrush)

/** A play button that stands on a card. The card's own tap does the same thing. */
@Composable
fun SignalPlayButton(
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = SignalShapes.Control,
    icon: ImageVector = Icons.Rounded.PlayArrow,
) {
    Box(
        modifier = modifier
            .size(size)
            .signalPlate(shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = OnSignal,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}

/** Whether [song] is a file on this phone: a local one, or an online one already downloaded. */
@Composable
fun isOnDevice(song: Song): Boolean = isOnDevice(song.videoId, song.localUri)

@Composable
fun isOnDevice(videoId: String?, localUri: String? = null): Boolean {
    if (videoId == null) return false
    // Shares are read off another machine, whatever address they are given here.
    if (videoId.startsWith("smb:") || videoId.startsWith("webdav:")) return false
    return localUri != null || videoId in AppUi.host.downloadedIds()
}

/** This app's own mark on a track: whether it comes over the network or is already here. */
@Composable
fun OriginTag(onDevice: Boolean, modifier: Modifier = Modifier) {
    val ink = if (onDevice) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Text(
        text = stringResource(if (onDevice) Res.string.origin_device else Res.string.origin_online),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 0.6.sp),
        color = ink,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .border(1.dp, ink.copy(alpha = 0.45f), SignalShapes.Tag)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

/** Rings spreading from the top right corner, as if the card were receiving. */
fun Modifier.signalArcs(color: Color = Color.White): Modifier = drawWithCache {
    val line = Stroke(1.5.dp.toPx())
    val step = size.minDimension * 0.17f
    onDrawWithContent {
        drawContent()
        repeat(6) { ring ->
            drawCircle(
                color = color.copy(alpha = 0.20f - ring * 0.03f),
                radius = step * (ring + 1),
                center = Offset(size.width, 0f),
                style = line,
            )
        }
    }
}
