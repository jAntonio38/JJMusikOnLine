package com.music.bitchord.ui.player

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class CardCornerTest {
    private val density = Density(2f)

    @Test
    fun `a full card stops at the style's corner`() = assertEquals(46.dp, cardCorner(800f, density))

    @Test
    fun `a small cover keeps its corner in proportion`() = assertEquals(13f, cardCorner(200f, density).value, 0.01f)

    @Test
    fun `an unmeasured cover has none`() = assertEquals(0.dp, cardCorner(0f, density))
}
