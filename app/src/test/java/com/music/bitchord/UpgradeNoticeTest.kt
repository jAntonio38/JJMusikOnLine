package com.music.bitchord

import com.music.bitchord.data.sources.SourceKind
import com.music.bitchord.ui.app.awaitUpgradeSearch
import com.music.bitchord.ui.app.upgradeStartNotice
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradeNoticeTest {
    private val youTube = SourceKind.YOUTUBE

    @Test
    fun `it says why there is nowhere to look`() {
        assertEquals(R.string.upgrade_no_sources, upgradeStartNotice(listOf(youTube), listOf(youTube)))
        assertEquals(R.string.upgrade_capped, upgradeStartNotice(listOf(SourceKind.ADDON, youTube), listOf(youTube)))
        assertEquals(R.string.upgrade_searching, upgradeStartNotice(listOf(SourceKind.JIOSAAVN, youTube), listOf(SourceKind.JIOSAAVN, youTube)))
    }

    @Test
    fun `it waits for this song's search to end, not another's`() = runBlocking {
        val inFlight = MutableStateFlow(setOf("a", "b"))
        val done = async { awaitUpgradeSearch("a", inFlight) }
        repeat(3) { yield() }
        inFlight.value = setOf("a")
        repeat(3) { yield() }
        assertFalse(done.isCompleted)
        inFlight.value = emptySet()
        assertTrue(done.await())
    }
}
