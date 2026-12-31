package com.music.bitchord.ui.screens

import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.greeting_afternoon
import com.music.bitchord.sharedui.resources.greeting_evening
import com.music.bitchord.sharedui.resources.greeting_morning
import com.music.bitchord.ui.components.SIGNAL_BREATH_MS
import com.music.bitchord.ui.components.signalBreath
import com.music.bitchord.ui.components.signalFlash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalTest {
    @Test
    fun `the breath is dark at its ends, lit in the middle and the same both ways`() {
        assertEquals(0f, signalBreath(0L), 0.001f)
        assertEquals(1f, signalBreath(SIGNAL_BREATH_MS / 2), 0.001f)
        assertEquals(signalBreath(700L), signalBreath(SIGNAL_BREATH_MS - 700L), 0.001f)
        assertEquals(signalBreath(700L), signalBreath(SIGNAL_BREATH_MS * 9 + 700L), 0.001f)
    }

    @Test
    fun `an arc flashes once a round, rests, and takes a delayed start`() {
        assertEquals(1f, signalFlash(0.31f), 0.001f)
        assertEquals(0f, signalFlash(0.8f), 0f)
        assertEquals(signalFlash(0.88f), signalFlash(-0.12f), 0.001f)
        for (step in 0..100) assertTrue(signalFlash(step / 100f) in 0f..1f)
    }

    @Test
    fun `every hour has its greeting`() {
        assertEquals(Res.string.greeting_evening, greetingFor(0))
        assertEquals(Res.string.greeting_evening, greetingFor(4))
        assertEquals(Res.string.greeting_morning, greetingFor(5))
        assertEquals(Res.string.greeting_morning, greetingFor(11))
        assertEquals(Res.string.greeting_afternoon, greetingFor(12))
        assertEquals(Res.string.greeting_afternoon, greetingFor(18))
        assertEquals(Res.string.greeting_evening, greetingFor(19))
    }
}
