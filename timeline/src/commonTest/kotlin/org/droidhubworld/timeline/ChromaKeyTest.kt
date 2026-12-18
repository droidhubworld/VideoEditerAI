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

    @Test fun extraControlsRoundTripAndOldFilesUnchanged() {
        val old = ChromaKey.parse("00b140:50")!!
        assertEquals("00b140:50", old.encode())                       // purani file jaisi
        assertEquals(.06f, old.blend, 0.001f)                         // purana dhal wahi
        val k = ChromaKey.parse("00b140:20:40:70:15:-2")!!
        assertEquals(listOf(20, 40, 70, 15, -2), listOf(k.intensity, k.sensitivity, k.reflection, k.edgeBlur, k.thickness))
        assertEquals("00b140:20:40:70:15:-2", k.encode())
        assertTrue(k.blend > old.blend - .001f)
        assertTrue(ChromaKey.parse("00b140:50:30:0:0:5")!!.similarity < old.similarity)   // moota = kam kata
    }

    @Test fun despillPullsDominantChannelOnly() {
        val key = ChromaKey.parse("00b140:50:30:100:0:0")!!
        val out = key.apply(0xFF80E060.toInt())                          // hare jhalak wala pixel
        assertTrue((out shr 8 and 255) < 0xE0)
        assertEquals(0x80, out shr 16 and 255)                          // laal / neela nahi chhua
        assertEquals(0xFF80E060.toInt() and 0xFFFFFF, ChromaKey.parse("00b140:50")!!.apply(0xFF80E060.toInt()) and 0xFFFFFF)   // 0 par kuch nahi
    }
}
