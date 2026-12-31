package com.music.bitchord.ui.app

import androidx.annotation.StringRes
import com.music.bitchord.R
import com.music.bitchord.data.sources.SourceKind
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What to say when a better copy is asked for, before any search: why there can be none, or that one is under way.
 * [enabled] is every source switched on, [permitted] those the audio quality chosen for this connection lets play.
 */
@StringRes
internal fun upgradeStartNotice(enabled: List<SourceKind>, permitted: List<SourceKind>): Int = when {
    permitted.any { it != SourceKind.YOUTUBE } -> R.string.upgrade_searching
    enabled.any { it != SourceKind.YOUTUBE } -> R.string.upgrade_capped
    else -> R.string.upgrade_no_sources
}

/**
 * Waits out the search for [videoId], as [inFlight] tells it. False when none ever started, which is what a request
 * too soon after the last one comes to.
 */
internal suspend fun awaitUpgradeSearch(videoId: String, inFlight: StateFlow<Set<String>>): Boolean {
    withTimeoutOrNull(STARTS_WITHIN_MS) { inFlight.first { videoId in it } } ?: return false
    withTimeoutOrNull(ENDS_WITHIN_MS) { inFlight.first { videoId !in it } }
    return true
}

private const val STARTS_WITHIN_MS = 6_000L
private const val ENDS_WITHIN_MS = 120_000L
