package com.music.bitchord

import com.music.bitchord.ui.components.tabAt
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarTabAtTest {
    // Four tabs, one open: 5.5 shares of 100px each, the open one taking 2.5.
    @Test
    fun `a finger finds the tab under it whichever one is open`() {
        assertEquals(0, tabAt(249f, 550f, 4, open = 0))
        assertEquals(1, tabAt(251f, 550f, 4, open = 0))
        assertEquals(0, tabAt(99f, 550f, 4, open = 3))
        assertEquals(3, tabAt(301f, 550f, 4, open = 3))
    }

    @Test
    fun `past either end it holds the last tab there`() {
        assertEquals(0, tabAt(-40f, 550f, 4, open = 1))
        assertEquals(3, tabAt(900f, 550f, 4, open = 1))
        assertEquals(0, tabAt(10f, 0f, 4, open = 1))
    }
}
