package com.music.bitchord.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpectrumMotionTest {
    private val dt = 1f / 60f
    private fun flat(level: Float) = FloatArray(FINE_BANDS) { level }

    @Test
    fun `it rises in a blink and falls more slowly`() {
        val motion = SpectrumMotion()
        repeat(6) { motion.step(flat(0.9f), dt) }
        assertTrue(motion.levels[0] > 0.9f, "${motion.levels[0]}")
        repeat(6) { motion.step(flat(0f), dt) }
        assertTrue(motion.levels[0] in 0.3f..0.6f, "${motion.levels[0]}")
    }

    @Test
    fun `a peak hangs, then takes about two seconds to come down`() {
        val motion = SpectrumMotion()
        repeat(12) { motion.step(flat(0.9f), dt) }
        val top = motion.peaks[0]
        repeat(18) { motion.step(null, dt) }
        assertEquals(top, motion.peaks[0], 0.001f)
        repeat(60) { motion.step(null, dt) }
        assertTrue(motion.peaks[0] in 0.4f..0.6f, "${motion.peaks[0]}")
        repeat(90) { motion.step(null, dt) }
        assertTrue(motion.settled)
    }

    @Test
    fun `a quiet master fills the panel as a loud one does, near silence does not`() {
        fun height(level: Float) = SpectrumMotion().apply { repeat(60) { step(flat(level), dt) } }.levels[0]
        assertEquals(height(0.9f), height(0.55f), 0.02f)
        assertTrue(height(0.1f) < 0.25f)
    }

    @Test
    fun `bars and rays run from the bass to the treble`() {
        val motion = SpectrumMotion()
        val ramp = FloatArray(FINE_BANDS) { it / (FINE_BANDS - 1f) }
        repeat(60) { motion.step(ramp, dt) }
        val bars = List(BAR_COUNT) { motion.bar(motion.levels, it) }
        val rays = List(RAY_COUNT) { motion.ray(it) }
        assertEquals(bars.sorted(), bars)
        assertEquals(rays.sorted(), rays)
        assertEquals(motion.levels.last(), rays.last())
    }
}
