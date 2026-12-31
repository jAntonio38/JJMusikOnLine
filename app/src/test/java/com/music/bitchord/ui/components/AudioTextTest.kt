package com.music.bitchord.ui.components

import com.music.bitchord.playback.audio.AudioFidelity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AudioTextTest {
    @Test
    fun `every grade the score can give has Spanish words`() {
        listOf(
            AudioFidelity.GRADE_BIT_PERFECT,
            AudioFidelity.GRADE_DIRECT,
            AudioFidelity.GRADE_ORIGINAL,
            AudioFidelity.GRADE_CHECKING,
            AudioFidelity.LABEL_STANDARD,
            AudioFidelity.LABEL_CONVERTED,
            AudioFidelity.LABEL_DIRECT_USB,
            AudioFidelity.LABEL_WIRED_HIRES,
            AudioFidelity.DSD_SOFTWARE_VOLUME_LABEL,
        ).forEach { assertNotEquals("$it is untranslated", it, audioTextSpanish(it)) }
    }

    @Test
    fun `what follows a known opening is kept`() {
        assertEquals("Remuestreado 44.1 kHz → 48 kHz", audioTextSpanish("Resampled 44.1 kHz → 48 kHz"))
        assertEquals("Remuestreado", audioTextSpanish("Resampled"))
    }

    @Test
    fun `names are shown as they came`() {
        listOf("c2.android.opus.decoder", "Bluetooth", "48 kHz", "—", "").forEach {
            assertEquals(it, audioTextSpanish(it))
        }
    }
}
