package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class TextTemplateTest {
    @Test fun soochi() {
        val all = TextTemplates.ALL
        assertTrue(all.size >= 200, "${all.size}"); assertEquals(all.size, all.map { it.id }.toSet().size)
        val same = all.groupBy { it.mark }.filter { it.value.size > 1 }.values.map { l -> l.map { it.id } }; assertTrue(same.isEmpty(), "ek jaise: $same")
        for (g in TextTemplates.GROUPS.indices) assertTrue(TextTemplates.of(g).size >= 4, "${TextTemplates.GROUPS[g]} ${TextTemplates.of(g).size}")
        for (t in all) { for (g in t.groups) assertTrue(g in TextTemplates.GROUPS, "${t.id} $g")
            assertTrue(t.ready <= 3.0, "${t.id} ${t.ready}")
            for (r in t.lines) { val l = r.item.style
                assertEquals(r.item.look, l.write(), t.id); assertTrue(l.deco.isEmpty() || TextDeco.clean(l.deco), "${t.id} ${l.deco}")
                assertTrue(r.item.anim in TextRich.INS && l.out in TextRich.OUTS && l.loop in TextRich.LOOPS && l.font in TextLook.FONTS, "${t.id} ${r.item.anim} ${l.out} ${l.loop} ${l.font}") } }
        for (t in all) { val items = t.items("9:16"); assertEquals(t.id, TextTemplates.worn(items)?.id); assertEquals(t.id, TextTemplates.worn(items.map { it.copy(text = "X", size = 40) })?.id) }
    }

    @Test fun harAksharApniJagah() {
        for (a in TextRich.INS) if (TextRich.spelled(a)) for (k in 0..4) assertEquals(TextPose(1f), Spell(a, 1f, "", 0f, "", 9f).at(k, 5, k / 3, 2), a)
        for (o in TextRich.OUTS) if (TextRich.spelled(o)) for (k in 0..4) { assertEquals(TextPose(1f), Spell("none", 1f, o, 0f, "", 9f).at(k, 5, k / 3, 2), o); val gone = Spell("none", 1f, o, 1f, "", 9f).at(k, 5, k / 3, 2); assertTrue(gone.alpha < .02f || gone.scale < .02f || abs(gone.wide) < .02f, "$o $k $gone") }
        assertEquals("", TextDeco.still("")); val s = TextDeco.still("r,FF0000,1,.3,10,10,10,10/k,FFFFFF,5,.5,1,0,300,0,0"); assertEquals(0f, TextDeco.ready(s)); assertTrue(TextDeco.clean(s))
    }

    /** Samooh ek patti: khisko, kato, nakal, hatao sab par. */
    @Test fun saath() {
        val tpl = TextTemplates.ALL.first { it.id == "headline" }
        val g = Words.newGroup()
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 9.0)), words = tpl.items("9:16").map { TextBlock(it, 1.0, 4.0, 0, g) } + TextBlock(TextItem("akela"), 0.0, 8.0, 1))
        assertEquals(listOf(0, 1), Words.mates(t, 1)); assertEquals(listOf(true, false, true), t.words.indices.map { Words.leads(t, it) }); assertEquals(Words.lanes(t)[0], Words.lanes(t)[1])
        val cut = Words.split(t, 1, 3.0); assertEquals(5, cut.words.size); assertEquals(2, Words.mates(cut, 2).size); assertNotEquals(cut.words[0].group, cut.words[2].group); assertTrue(cut.words[2].start == 3.0 && cut.words[0].duration == 2.0)
        val two = Words.copy(t, 1); assertEquals(5, two.first.words.size); assertEquals(tpl.lines[1].item.text, two.first.words[two.second].item.text); assertEquals(2, Words.mates(two.first, two.second).size)
        assertEquals(listOf("akela"), Words.remove(t, 0).words.map { it.item.text })
        val up = Words.restack(t, 0); assertEquals(2, Words.mates(up.first, up.second).size); assertEquals(3, up.first.words.size)
    }
}
