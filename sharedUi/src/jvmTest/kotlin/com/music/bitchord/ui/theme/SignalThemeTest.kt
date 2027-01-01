package com.music.bitchord.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.music.bitchord.ui.components.pressGiven
import com.music.bitchord.ui.screens.firstName
import kotlin.math.max
import kotlin.math.min
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignalThemeTest {
    private fun contrast(a: Color, b: Color): Float =
        (max(a.luminance(), b.luminance()) + 0.05f) / (min(a.luminance(), b.luminance()) + 0.05f)

    @AfterTest
    fun restore() {
        SignalTheme.palette = SignalPalette.SIGNAL
        SignalTheme.cover = null
        SignalTheme.wearsCover = false
    }

    @Test
    fun `every theme can be read`() {
        val covers = listOf(Color.Red, Color.Blue, Color.Black, Color.White, Color(0xFF7A5230), Color(0xFF101840))
        val all = SignalPalette.entries.map { signalColors(it) } + covers.map { signalColors(SignalPalette.COVER, it) }
        for (colors in all) {
            assertTrue(contrast(colors.text, colors.surface) > 7f, "text: $colors")
            assertTrue(contrast(colors.start, colors.background) > 4.5f, "accent: $colors")
            assertTrue(contrast(colors.onAccent, colors.start) > 4.5f, "on the gradient: $colors")
            assertTrue(contrast(colors.onAccent, colors.end) > 4f, "on the gradient's end: $colors")
            assertTrue(contrast(readableOnLight(colors.start), Color.White) > 4.5f, "on a light page: $colors")
        }
    }

    @Test
    fun `a new pick is read everywhere at once`() {
        SignalTheme.palette = SignalPalette.AMBER
        assertEquals(Color(0xFFFFC44D), SignalStart)
        assertEquals(Color(0xFFFF8B45), SignalEnd)
        SignalTheme.palette = SignalPalette.COVER
        assertEquals(Color(0xFF2EE6F0), SignalStart, "The house colours until a cover is known")
        SignalTheme.cover = Color.Red
        assertNotEquals(Color(0xFF2EE6F0), SignalStart)
    }

    @Test
    fun `a player in the cover's colours leaves the pages in the theme's`() {
        SignalTheme.cover = Color.Red
        SignalTheme.wearsCover = true
        assertEquals(signalColors(SignalPalette.COVER, Color.Red), SignalTheme.colors)
        assertEquals(signalColors(SignalPalette.SIGNAL), SignalTheme.pageColors)
    }

    @Test
    fun `a button gives more of itself than a card`() {
        assertEquals(0.08f, pressGiven(40f))
        assertEquals(0.03f, pressGiven(380f))
    }

    @Test
    fun `a name is used only when it is one`() {
        assertEquals("Ana", firstName("Ana López"))
        assertNull(firstName("user1234"))
        assertNull(firstName("  "))
        assertNull(firstName(null))
    }
}
