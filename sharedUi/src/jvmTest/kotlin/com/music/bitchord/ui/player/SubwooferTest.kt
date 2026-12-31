package com.music.bitchord.ui.player

import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.data.settings.SubwooferIntensity
import com.music.bitchord.data.settings.PlayerVisualizer
import com.music.bitchord.data.settings.usesDefaultFrame
import kotlin.math.abs
import kotlin.math.exp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubwooferTest {
    private val dt = 1f / 60f

    /** Kicks peaking at [level] twice a second for [seconds]; returns the hits found. */
    private fun kicks(level: Float, seconds: Float = 6f, floor: Float = 0f, hits: SubwooferHits = SubwooferHits()): List<Float> = buildList {
        var t = 0f
        while (t < seconds) {
            val into = t % 0.5f
            hits.feed(floor + (level - floor) * exp(-into / 0.09f), dt).takeIf { it > 0f }?.let(::add)
            t += dt
        }
    }

    @Test
    fun `every kick is one hit`() = assertTrue(kicks(0.6f).size in 11..13)

    @Test
    fun `a quieter master hits as hard as a loud one`() {
        val loud = kicks(0.8f).drop(2).average()
        val quiet = kicks(0.3f).drop(2).average()
        assertTrue(loud > 0.6, "loud hits land: $loud")
        assertTrue(abs(loud - quiet) < 0.1, "$loud against $quiet")
    }

    @Test
    fun `a ballad's soft low notes barely move it`() {
        val ballad = kicks(0.03f)
        assertTrue(ballad.all { it < 0.1f }, "$ballad")
    }

    @Test
    fun `a held bass note is not a beat`() {
        val hits = SubwooferHits()
        repeat(30) { hits.feed(0.5f, dt) }
        assertTrue((0 until 300).all { hits.feed(0.5f + 0.02f * (it % 3), dt) == 0f })
    }

    @Test
    fun `a kick that takes a moment to rise still lands in full`() {
        val hits = SubwooferHits()
        kicks(0.6f, hits = hits)
        repeat(20) { hits.feed(0f, dt) }
        val found = listOf(0.15f, 0.35f, 0.6f, 0.5f).map { hits.feed(it, dt) }
        assertTrue(found[0] in 0.01f..0.3f && found[2] > 0.8f && found[3] == 0f, "$found")
    }

    @Test
    fun `a soft hit after a hard one is a small one`() {
        val hits = SubwooferHits()
        val hard = kicks(0.7f, hits = hits).last()
        val soft = kicks(0.25f, seconds = 0.5f, hits = hits).maxOrNull() ?: 0f
        assertTrue(soft < hard / 2f, "$soft against $hard")
    }

    @Test
    fun `the cone reaches the hit and is back in about a third of a second`() {
        val spring = SubwooferSpring()
        spring.hit(1f)
        var top = 0f
        repeat(120) { spring.step(1f / 240f); top = maxOf(top, spring.pos) }
        assertEquals(1f, top, 0.08f)
        assertTrue(abs(spring.pos) < 0.08f, "still at ${spring.pos}")
    }

    @Test
    fun `the cap keeps to its few per cent at every strength`() {
        assertTrue(SUBWOOFER_CAP_TRAVEL * SubwooferIntensity.NORMAL.travel in 0.05f..0.07f)
        assertTrue(SUBWOOFER_CONE_TRAVEL * SubwooferIntensity.NORMAL.travel in 0.02f..0.03f)
        assertTrue(SubwooferIntensity.SOFT.travel < 1f && SubwooferIntensity.STRONG.travel > 1f)
    }

    @Test
    fun `a visualizer is shown over any layout and the layout comes back without it`() {
        for (layout in NowPlayingLayout.entries) {
            assertEquals(CoverSkinKind.BARS, coverSkinOf(layout, PlayerVisualizer.BARS))
            assertEquals(CoverSkinKind.CIRCLE, coverSkinOf(layout, PlayerVisualizer.CIRCLE))
        }
        assertEquals(CoverSkinKind.SUBWOOFER, coverSkinOf(NowPlayingLayout.SUBWOOFER, PlayerVisualizer.OFF))
        assertEquals(null, coverSkinOf(NowPlayingLayout.DEFAULT, PlayerVisualizer.OFF))
        assertEquals(null, coverSkinOf(NowPlayingLayout.VINYL, PlayerVisualizer.OFF))
        assertTrue(NowPlayingLayout.SUBWOOFER.usesDefaultFrame)
        assertFalse(NowPlayingLayout.SPEAKER.usesDefaultFrame)
    }
}
