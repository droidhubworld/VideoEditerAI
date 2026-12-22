package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class TextLookTest {
    private val full = TextLook("serif", false, true, true, true, 1, "#FF7A00", .5, TextStroke("#112233", 6.0), TextShade("#E5392E", 0.0, 14.0, 45.0, 1.0), TextPlate("#FFFFFF", 1.0, 12.0, 20.0), TextGlow("#35E6FF", 30.0),
        .25, .75, -12.5, .8, "fade", 1.2, "pulse", 1.0, 3.5)

    @Test fun likhnaPadhna() {
        assertEquals(full, TextLook.parse(full.write())); assertEquals("", TextLook().write()); assertEquals(TextLook(), TextLook.parse(""))
        assertNull(TextLook.parse(TextLook(shade = null).write()).shade); TextLook.parse("kachra;a=x;s=red;p=;d=")
    }

    @Test fun puranaTextWaisaHi() {
        assertFalse(TextItem("Hi", "gold", "zin", 100).rich); assertTrue(TextItem("Hi", "#FF0000").rich); assertTrue(TextItem("A\nB").rich); assertTrue(TextItem("Hi", look = "b=0").rich)
    }

    @Test fun kataar() {
        val t = listOf(TextItem("A", size = 100), TextItem("B", size = 100), TextItem("C", size = 100, look = "p=0.5:0.1"))
        val m = TextRich.middles(t, "9:16")
        assertEquals(1.0, m[0] + m[1], 1e-9); assertEquals(.1, m[2])
        val pinned = TextRich.pin(t, "9:16"); TextRich.middles(pinned, "9:16").zip(m).forEach { (a, b) -> assertTrue(abs(a - b) < 1e-3) }
        assertTrue(TextRich.scrim(t)); assertFalse(TextRich.scrim(pinned))
    }

    @Test fun samay() {
        val look = TextLook(from = 1.0, till = 3.0, out = "fade")
        assertEquals(0f, TextRich.pose("fade", look, .9f, 0f, 5f).alpha); assertEquals(1f, TextRich.pose("fade", look, 2f, 0f, 5f).alpha); assertEquals(0f, TextRich.pose("fade", look, 3f, 0f, 5f).alpha)
        assertTrue(TextRich.pose("fade", look, 2.9f, 0f, 5f).alpha < .5f)
        for (a in TextRich.INS) assertEquals(TextPose(1f), TextRich.enter(a, 1f)); for (o in TextRich.OUTS) assertEquals(TextPose(1f), TextRich.leave(o, 0f))
    }

    @Test fun typewriter() {
        assertEquals(listOf(4, 6), TextRich.steps("हिन्दी".let { "न्दी" + "हि" }).takeLast(2).let { TextRich.steps("न्दीहि") })   // matra aur jude akshar saath
        assertEquals(listOf(-1, 0), TextRich.typed(listOf("ab", "cd"), .5f)); assertEquals(listOf(-1, -1), TextRich.typed(listOf("ab", "cd"), 1f))
    }

    @Test fun presetKitna() {
        val p = Presets.BUNDLES[0]; val c = PresetMark.put(Clip(rest = "ep"), p, p.key)
        assertEquals("", c.rest); assertEquals("oldfilm", c.motion)
        val half = PresetMark.level(c.copy(adjust = c.adjust + ("warmth" to .2)), p, .5)
        assertEquals(.5, half.strength); assertEquals(.2, half.adjust["warmth"]); assertEquals(-.5, half.adjust[Filters.MIX]); assertEquals("preset:retro|0.5", half.preset)
        val back = PresetMark.level(half, p, 1.0); assertEquals(c.adjust + ("warmth" to .2), back.adjust); assertEquals(p.key, back.preset)
        val zero = PresetMark.level(c, p, 0.0); assertEquals(0.0, PresetMark.level(zero.preset)); assertEquals(p.key, PresetMark.key(zero.preset)); assertNull(Filters.grade(zero.filter, zero.adjust)?.takeIf { g -> g.indices.any { abs(g[it] - if (it < 9 && it % 4 == 0) 1f else 0f) > .01f } })
        val gone = PresetMark.strip(c); assertEquals("none", gone.motion); assertTrue(gone.adjust.isEmpty() && gone.filter.isEmpty() && gone.preset.isEmpty())
    }

    @Test fun effectKitna() {
        assertEquals(Triple(1.0, .5, .5), Effects.camera("in", .7, 2.0, strength = 0.0))
        val full = Effects.color(null, "xray", 0.0)!!; val none = Effects.color(null, "xray", 0.0, 0.0)!!
        for (i in 0..11) assertEquals(if (i < 9 && i % 4 == 0) 1f else 0f, none[i], 1e-5f); assertNotEquals(full[0], none[0])
    }

    @Test fun chaal() { for (e in Transitions.EASES) { assertEquals(Transitions.pose("wipe", 0f), Transitions.pose("wipe", 0f, e)); assertEquals(Transitions.pose("slide", 1f).shiftX, Transitions.pose("slide", 1f, e).shiftX, 1e-4f) } }

    @Test fun ekHissaBand() {
        val t = Timeline(clips = listOf(Clip(motion = "vhs", filter = "warm", transition = "fade", rest = Rest.set("", Rest.EFFECT, true)))).shown().clips[0]
        assertEquals("none", t.motion); assertEquals("warm", t.filter); assertEquals("fade", t.transition)
        assertEquals("ep", Rest.set(Rest.set("", "p", true), "e", true)); assertEquals("p", Rest.set("ep", "e", false))
    }
}
