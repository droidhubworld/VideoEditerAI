package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class BackgroundTest {
    @Test fun likhnaPadhna() {
        assertEquals("#800000", CanvasBack.parse(CanvasBack.color("#FF0000", 50))!!.color)
        CanvasBack.parse("#FF0000*50")!!.let { assertEquals("#FF0000", it.base); assertEquals(50, it.opacity) }
        val g = Gradient("#112233", "#445566", 90, true)
        assertEquals(g, CanvasBack.parse(CanvasBack.gradient(g))!!.gradient)
        assertEquals("wood", CanvasBack.parse("tex:wood")!!.texture); assertNull(CanvasBack.parse("tex:../x"))
        CanvasBack.parse(CanvasBack.image("/a/b.jpg"))!!.let { assertEquals("/a/b.jpg", it.image); assertFalse(it.baked) }
        CanvasBack.parse(CanvasBack.image("/a/b|c.jpg", true, 20, 80))!!.let { assertEquals("/a/b|c.jpg", it.image); assertTrue(it.fit && it.imageBlur == 20 && it.brightness == 80 && it.baked) }
        assertNull(CanvasBack.parse("off:#FF0000"))
        assertEquals("#FF0000", CanvasBack.switched("off:#FF0000", true)); assertEquals("off:tex:wood", CanvasBack.switched("tex:wood", false)); assertEquals("", CanvasBack.switched("", false))
    }
}
