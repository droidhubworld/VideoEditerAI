package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.ChromaKey
import kotlin.test.*

class ChromaKeyTest {
    @Test fun greenScreenGoesSkinStays() {
        val key = ChromaKey.parse("00c000:60")!!
        assertFalse(key.neutral)
        assertEquals(0f, key.alpha(0f, .75f, 0f))
        assertEquals(0f, key.alpha(.1f, .65f, .1f))
        assertEquals(1f, key.alpha(.85f, .65f, .55f))
        assertEquals("00c000:60", key.encode())
        assertNull(ChromaKey.parse(""))
    }

    @Test fun blackBackground() {
        val key = ChromaKey.parse("000000:30")!!
        assertTrue(key.neutral)
        assertEquals(0f, key.alpha(.05f, .05f, .05f))
        assertEquals(1f, key.alpha(.9f, .7f, .2f))
    }
}
