package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class TextLookTest {
    private val full = TextLook("serif", false, true, true, 1, 1, "#FF7A00", .5, TextStroke("#112233", 6.0), TextShade("#E5392E", 0.0, 14.0, 45.0, 1.0), TextPlate("#FFFFFF", 1.0, 12.0, 20.0), TextGlow("#35E6FF", 30.0),
        .25, .75, -12.5, .8, "fade", 1.2, "pulse", 1.0, 3.5)

    @Test fun presetKeepsTheClipsOwnTone() {
        val p = Presets.COLOR[0]   // contrast .25, saturation .1, warmth .1, vignette .35
        val clip = Clip("a.mp4", filter = "warm", adjust = mapOf("contrast" to .2, "brightness" to .3, Filters.SPACE to .5))
        val on = PresetMark.put(clip, p, p.key)
        assertEquals(.45, on.adjust["contrast"]!!, 1e-9); assertEquals(.3, on.adjust["brightness"]); assertEquals("warm", on.filter); assertEquals(.5, on.adjust[Filters.SPACE])
        // dobara lagao / doosra preset: apni setting do baar nahi judti
        assertEquals(on.adjust, PresetMark.put(on, p, p.key).adjust)
        val other = PresetMark.put(on, Presets.COLOR[2], Presets.COLOR[2].key)
        assertEquals(.32, other.adjust["contrast"]!!, 1e-9); assertNull(other.adjust["warmth"])
        // band: sirf preset; wapas chalu: apni setting lautti hai
        val off = PresetMark.keep(on, p, false)
        assertEquals(.25, off.adjust["contrast"]!!, 1e-9); assertNull(off.adjust["brightness"]); assertEquals("", off.filter); assertEquals(.5, off.adjust[Filters.SPACE])
        assertFalse(PresetMark.keeps(off.under))
        assertEquals(on.adjust, PresetMark.keep(off, p, true).adjust); assertEquals("warm", PresetMark.keep(off, p, true).filter)
        // band rahte doosra preset bhi sirf apna
        assertNull(PresetMark.put(off, Presets.COLOR[2], Presets.COLOR[2].key).adjust["brightness"])
        // preset hatao: clip ki apni setting
        for (c in listOf(on, off, other)) assertEquals(clip.adjust to "warm", PresetMark.strip(c).let { it.adjust to it.filter })
    }

    @Test fun colorSpaceChangesColoursAndStaysWithTheClip() {
        assertNull(Filters.look("", Filters.spaced(emptyMap(), 0)))
        val p3 = Filters.look("", Filters.spaced(emptyMap(), 1))!!; val wide = Filters.look("", Filters.spaced(emptyMap(), 2))!!
        assertTrue(p3[0] > 1.2f && wide[0] > 1.6f, "$p3 $wide")
        for (m in listOf(p3, wide)) for (row in 0..2) assertEquals(1f, m[row * 3] + m[row * 3 + 1] + m[row * 3 + 2], .002f)   // safed safed hi
        assertEquals(2, Filters.space(Filters.spaced(emptyMap(), 2)))
    }

    @Test fun justifyStretchesOnlyLinesWithGaps() {
        val look = TextLook(align = 2)
        assertEquals(listOf("a b", "c"), TextRich.lines("  a b \nc", look))
        assertEquals(5f, TextRich.stretch(look, "a b c", 90f, 100f))
        assertEquals(0f, TextRich.stretch(look, "shabd", 90f, 100f))
        assertEquals(0f, TextRich.stretch(look.copy(arc = 90.0), "a b", 90f, 100f))
        assertEquals(0f, TextRich.stretch(look.copy(align = 0), "a b", 90f, 100f))
    }

    @Test fun likhnaPadhna() {
        assertEquals(full, TextLook.parse(full.write())); assertEquals("", TextLook().write()); assertEquals(TextLook(), TextLook.parse(""))
        assertNull(TextLook.parse(TextLook(shade = null).write()).shade); TextLook.parse("kachra;a=x;s=red;p=;d=")
    }

    /** Doori, bade-chhote akshar, rekha ki opacity, dabbe ki unchai: likhna-padhna aur ganit. */
    @Test fun nayeHisse() {
        val l = TextLook(case = 3, gap = .25, row = -.2, stroke = TextStroke("#112233", 6.0, .4), plate = TextPlate("#FFFFFF", 1.0, 12.0, 20.0, "", 5.0))
        assertEquals(l, TextLook.parse(l.write())); assertEquals("d=0;x=#FFFFFF:1:12:20", TextLook(shade = null, plate = TextPlate("#FFFFFF", 1.0, 12.0, 20.0)).write())   // purana roop waisa hi likha jaye
        assertEquals("Aaj Ki", TextRich.lines("aaj KI", l)[0]); assertEquals("aaj ki", TextRich.cased("AAJ ki", 2)); assertEquals("AAJ", TextRich.cased("aaj", 1)); assertTrue(TextLook.parse("c=1").caps)
        // doori: har akshar ke baad utni hi, matra apne akshar ke saath; khali jagah par justify ka hissa
        assertEquals(listOf(Triple(0, 1, 0f), Triple(1, 2, 15f), Triple(2, 3, 37f)), TextRich.pieces("a b", 5f, 7f) { it * 10f })
        assertEquals(2, TextRich.pieces("नीला", 5f, 0f) { 0f }.size)
    }

    /** Art ki har pankti padhi ja sake, project me saheji ja sake, aur koi do ek jaisi na hon. */
    @Test fun artSoochi() {
        assertTrue(TextArts.ALL.size > 500, "${TextArts.ALL.size}"); assertEquals(TextArts.ALL.size, TextArts.ALL.map { it.art }.toSet().size); assertEquals(TextArts.ALL.size, TextArts.ALL.map { it.id }.toSet().size)
        for (one in TextArts.ALL) {
            assertTrue(TextArt.clean(one.art), "${one.id} ${one.art}"); assertTrue(one.groups.isNotEmpty() && one.groups.all { it in TextArts.GROUPS }, "${one.id}"); assertTrue(TextArt.parse(one.art).any { it.kind in "fo" }, "${one.id}")
            val t = TextArts.wear(TextItem("A", look = TextLook(font = "hind", x = .3, y = .4).write()), one); assertEquals(one.art, t.style.art); assertEquals("hind" to .3, t.style.let { it.font to it.x }); assertTrue(t.rich)
        }
        for (g in TextArts.GROUPS.indices) assertTrue(TextArts.of(g).size >= 7, "$g")
        // rang haath se badla to Art hat jata hai; peechhe ka dabba badalne se nahi
        val t = TextArts.wear(TextItem("A"), TextArts.ALL[0]); assertEquals("", TextReady.paint(t, TextReady.TEXT, "#FF0000").style.art); assertEquals(TextArts.ALL[0].art, TextReady.paint(t, TextReady.PLATE, "#FF0000").style.art)
        assertTrue(TextArt.parse("kachra/s/f0,ZZ").isEmpty())
    }

    @Test fun taiyarRoop() {
        val t = TextItem("A", size = 200, look = TextLook(font = "bebas", x = .2, y = .3).write())
        for (i in 0 until TextReady.count) { val d = TextReady.dress(i, t); assertEquals(i, TextReady.worn(d)); assertEquals("bebas" to .2, d.style.let { it.font to it.x }); assertEquals(d.look, d.style.write()) }
        assertEquals(26, TextReady.count); assertEquals(-1, TextReady.worn(TextReady.dress(3, t).styled { it.copy(glow = TextGlow()) }))
        for (part in 0..4) { val d = TextReady.paint(t, part, "#123456"); assertEquals("#123456", TextReady.ink(d, part)); if (part > 0) assertEquals("", TextReady.ink(TextReady.bare(d, part), part)) }
        // chhota text kinare se andar, bahut chauda beech me
        assertEquals(.5 to .5, TextReady.spot(1, 200.0, 100.0, 1080.0, 1920.0)); assertEquals(.1426 to .9040, TextReady.spot(4, 200.0, 100.0, 1080.0, 1920.0)); assertEquals(.5, TextReady.spot(7, 1070.0, 100.0, 1080.0, 1920.0).first)
        val w = Timeline(clips = listOf(Clip("a.mp4", duration = 5.0)), words = listOf(TextBlock(t), TextBlock(t.copy(text = "B"))))
        assertEquals("BA" to 1, Words.restack(w, 0).let { (n, at) -> n.words.joinToString("") { it.item.text } to at }); assertEquals("BA" to 0, Words.restack(w, 1).let { (n, at) -> n.words.joinToString("") { it.item.text } to at })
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
