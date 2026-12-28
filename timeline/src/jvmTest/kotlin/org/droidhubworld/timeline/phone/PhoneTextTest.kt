@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M5: "Add Text" aur "Titles" sheet, 390 x 844 (tasveer build/shots/m5-*.png). */
class PhoneTextTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")))

    private fun Desk.add() { click(26f, 808f); wait(200) }

    private val Desk.words get() = now.words.map { it.item }
    private val Desk.first get() = words.first().style
    /** Preview par text ka beech: frame ka beech (naya text .5, .5). `corner` = dabbe ka neeche-daayan kona. */
    private fun Desk.middle(): androidx.compose.ui.geometry.Offset { val high = .56f * (844f - 16f); return androidx.compose.ui.geometry.Offset(195f, high / 2) }
    private fun Desk.corner() = middle().let { m -> val k = m.y * 2 / 402f; androidx.compose.ui.geometry.Offset(195f + 50f * k, m.y + 18f * k) }
    private fun Desk.tab(name: String) { tap(name, last = true); wait(200) }

    @Test fun addText() = desk(two, w = 390, h = 844) {
        add(); save("m5-add")
        check("nayi line", words.size == 1 && words[0].color == "#FFFFFF", words)
        click(139f, near("Yellow Highlight", -30f)); check("peeli patti", first.plate?.color == "#FFD60A", words)
        wheel(200f, near("Yellow Highlight"), 0f, 6f); wait(200); click(65f, place("Yellow Highlight")!!.center.y + 32f); save("m5-add-rang"); check("rang", words[0].color == "#FFD60A", words[0].color)
        val c = middle(); drag(c.x, c.y, c.x + 20f, c.y + 40f); check("khiskaya", first.x!! > .55 && first.y!! > .55, "${first.x} ${first.y}")
        tap("Done"); check("rakha, ek undo", words.size == 1 && history.past.size == 1, history.past.size)
    }

    @Test fun cancel() = desk(two, w = 390, h = 844) {
        add(); click(26f, near("Done")); check("cross = kuch nahi", now == two, now)
    }

    @Test fun handles() = desk(two, w = 390, h = 844) {
        add()
        val was = words[0].size
        val c = middle(); val k = corner(); drag(k.x, k.y, k.x + 25f, k.y + 20f); check("bada", words[0].size > was + 20, words[0].size)
        drag(c.x, c.y, c.x, c.y); check("sirf chhuna", first.x == .5, first.x)
        save("m5-handles")
        click(20f, 200f); check("bahar dabaya = band", words.size == 1 && history.past.size == 1, history.past.size)
    }

    @Test fun tabs() = desk(two, w = 390, h = 844) {
        add()
        tab("Font"); save("m5-font"); click(100f, near("Done", 160f)); save("m5-font-picked")
        tab("Color"); save("m5-color")
        tab("Animation"); save("m5-animation"); click(150f, near("Done", 150f)); save("m5-animation-picked")
        tab("Bubble"); save("m5-bubble")
        tab("Effects"); save("m5-effects"); click(195f, near("Done", 150f)); save("m5-effects-picked")
        check("asar", words.isNotEmpty(), words)
    }

    private fun Desk.titles() { click(320f, mainY); tool("Titles") }

    @Test fun titlesSheet() = desk(two, w = 390, h = 844) {
        titles(); save("m5-titles")
        val Desk_ = { now.words.map { it.item } }
        click(72f, near("Bold Heading", -24f)); check("namuna laga", Desk_().singleOrNull()?.color == "gold", Desk_())
        click(72f, near("Neon Glow", -24f)); check("doosra namuna usi line par", Desk_().singleOrNull()?.look?.contains("w=") == true, Desk_())
        click(58f, popupBottom()!! - 24f); check("ek aur line", Desk_().size == 2, Desk_())
        click(250f, near("Apply to all", -1f)); check("sab par", Desk_().all { it.color == "#FFFFFF" }, Desk_())
        click(241f, near("Style")); save("m5-titles-style")
        click(336f, near("Style")); save("m5-titles-motion")
        click(147f, near("Fonts")); save("m5-titles-font")
        click(338f, popupBottom()!! - 24f); check("reset", now == two, now)
        click(96f, near("Templates")); click(39f, near("Templates")); click(72f, near("Bold Heading", -24f)); click(340f, near("Done", -1f))
        check("rakha, ek undo", Desk_().size == 1 && history.past.size == 1, "${Desk_().size} ${history.past.size}")
    }

    private fun looks(vararg texts: TextItem) = two.copy(clips = two.clips.mapIndexed { i, c -> if (i == 0) c.copy(texts = texts.toList()) else c })
    private fun word(text: String, y: Double, size: Int = 90, change: TextLook.() -> TextLook) = TextItem(text, size = size, color = "white", anim = "none", look = TextLook(x = .5, y = y).change().write())

    /** Khaas dabbe, glitch aur mudav preview me; `Tools/textanim` ka card isi se milaya jata hai (scripts me `card-looks.json`). */
    @Test fun newLooks() {
        val plates = PlateShape.KINDS.mapIndexed { i, k -> word(k, .14 + i * .24) { copy(plate = TextPlate(if (k == "neon") "#FF2D87" else "#E5392E", 1.0, 30.0, 24.0, k)) } }.toTypedArray()
        val bent = arrayOf(
            word("नमस्ते दोस्तों", .2, 120) { copy(arc = 120.0) }, word("Smile please", .42, 120) { copy(arc = -90.0, stroke = TextStroke("#000000", 6.0)) },
            word("GLITCH", .62, 190) { copy(shade = null, glitch = true) }, word("ek line\ndoosri lambi line", .84, 80) { copy(arc = 60.0, plate = TextPlate("#000000", .7)) })
        desk(looks(*plates), w = 500, h = 1000) { save("m12-plates") }
        desk(looks(*bent), w = 500, h = 1000) { save("m12-bent") }
        for (t in plates + bent) kotlin.test.assertEquals(t.look, TextLook.parse(t.look).write())
        java.io.File("build/shots/card-looks.txt").writeText((plates + bent).joinToString("\n") { it.text.replace("\n", "\\n") + "\t" + it.size + "\t" + it.look })
    }

    /** Justify: chhoti line ki khali jagah failti hai, ek shabd wali beech me. Export (rich.js) isi se milaya jata hai. */
    @Test fun justified() {
        val three = word("aaj ki taza khabar\nबिहार की कहानी\nShabd", .3, 90) { copy(align = 2, underline = true) }
        val plain = word("aaj ki taza khabar\nबिहार की कहानी", .7, 90) { copy(align = -1) }
        desk(looks(three, plain), w = 500, h = 1000) { save("m12-justify") }
        kotlin.test.assertEquals(2, TextLook.parse(three.look).align)
        java.io.File("build/shots/card-justify.txt").writeText(listOf(three, plain).joinToString("\n") { it.text.replace("\n", "\\n") + "\t" + it.size + "\t" + it.look })
    }

    @Test fun newTools() = desk(two, w = 390, h = 844) {
        add(); tab("Bubble"); save("m12-bubble-tab"); click(195f, near("Done", 150f)); check("speech", first.plate?.kind == "speech", words); save("m12-bubble")
        tab("Effects"); save("m12-effects")
        tab("Animation"); save("m12-animation")
    }

    /** Poore frame ka overlay ho tab bhi text uske upar; text chunne par clip nahi chuni jati, uske option neeche ki patti me. */
    @Test fun textOverOverlay() {
        val covered = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), overlays = List(3) { Overlay("o$it.png", 0.0, 6.0, .5, .5, 1.6) },
            voices = listOf(Voice("dhol.mp3", 0.0, 6.0)))
        desk(covered, w = 390, h = 844) {
            save("v11-text-before"); add(); wait(500); save("v11-text-over")
            tap("Done"); wait(500); save("v11-text-picked")
            check("juda", words.size == 1 && first.placed, words)
            for (name in listOf("Edit text", "Font", "Color", "Bubble")) { tool(name); wait(300); save("v11-text-" + name.take(4).trim()); tap("Done"); wait(200) }
            tool("Color"); wait(200); click(126f, near("Solid", 40f)); tap("Done"); check("rang badla, har popup ek undo", words[0].color != "#FFFFFF" && history.past.size == 2, "${words[0].color} ${history.past.size}")
            tool("Put behind"); check("peechhe", first.under, words[0].look); wait(300); save("v11-text-behind"); tool("Bring to front"); check("upar", !first.under, words[0].look)
            tool("Duplicate"); check("nakal", words.size == 2 && words[1].style.y!! > words[0].style.y!!, words)
            tool("Delete"); check("hata", words.size == 1, words)
        }
    }

    /** Text apni patti par: khisakta hai, kinare se lamba hota hai, ✂ se katta hai; clip se bandha nahi. */
    @Test fun ownTrack() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 2.0, motion = "none"), Clip("b.mp4", duration = 4.0, motion = "none"))), w = 390, h = 844) {
        add(); tap("Done"); wait(400); val w = now.words.single(); check("3 s", w.start == 0.0 && w.duration == 3.0, w); save("v11-word-track")
        val y = place("Your text · 3.0s")!!.center.y; drag(300f, 560f, 195f, 560f); wait(200)   // playhead 1.5 s: daayan kinara parde par
        val edge = place("0:03")!!.center.x; drag(edge + 9, y, edge + 9 - 70f, y); check("chhota", now.words[0].duration in 1.7..2.3, now.words[0]); save("v11-word-trim")
        click(26f, 808f); wait(200); click(26f, 808f); wait(300); tap("Done"); wait(300)
        check("doosra text, alag patti", now.words.size == 2 && now.words[1].lane == 1 && now.words[1].start > 1.0, now.words); save("v11-word-two")
        tool("Delete"); check("hata", now.words.size == 1, now.words)
    }

    /** Overlay ka kinara ungli se video ke ant ke aage: peechhe kaala hissa apne aap; chhota karo to gayab. */
    @Test fun overlayPastTheEnd() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 2.0, motion = "none")), overlays = listOf(Overlay("b.png", 0.0, 2.0, width = .5))), w = 390, h = 844) {
        drag(300f, 540f, 195f, 540f); wait(200); val y = place("Add text")!!.center.y + 35f
        click(200f, y); wait(300); save("v11-end-before")
        val edge = place("0:02")!!.center.x; drag(edge + 9, y, edge + 9 + 105f, y); wait(300); save("v11-end-long")
        check("overlay lamba", now.overlays[0].duration in 3.2..3.8, now.overlays[0]); check("kaala hissa juda", now.clips.size == 2 && Ending.isBlank(now.clips[1].source) && kotlin.math.abs(now.totalSeconds - now.overlays[0].duration) < .01, now.clips)
        val far = edge + (now.overlays[0].duration.toFloat() - 2f) * 70f; drag(far + 9, y, far + 9 - 140f, y); wait(300); save("v11-end-short")
        check("wapas", now.clips.size == 1 && now.overlays[0].duration < 2.0, "${now.clips.size} ${now.overlays[0].duration}")
    }

    /** Purane project ka clip wala text: dabate hi apni patti par, dikhna wahi. */
    @Test fun oldTextMoves() = desk(looks(word("Namaste", .4) { this }, word("Dosto", .6) { copy(from = .2, till = .8) }), w = 390, h = 844) {
        val at = place("Namaste · Dosto")!!.center; click(at.x, at.y); wait(300)
        check("do tukde", now.clips.all { it.texts.isEmpty() } && now.words.map { it.item.text } == listOf("Namaste", "Dosto") && now.words[1].start == .2 && now.words[1].duration == .6, now.words)
        check("undo ka kadam nahi", history.past.isEmpty()); check("chuna hua", shows("Edit text")); save("v11-word-old")
    }

    @Test fun wordsAndEnding() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 5.0))); val item = word("A", .5) { this }
        val a = Words.add(t, item, 4.0); kotlin.test.assertEquals(4.0 to 1.0, a.words[0].let { it.start to it.duration })
        val b = Words.trim(a, 0, false, 8.0); kotlin.test.assertEquals(4.0, b.words[0].duration)
        val c = Ending.fit(b, "/p/${Ending.FILE}"); kotlin.test.assertEquals(8.0, c.totalSeconds, 1e-6); kotlin.test.assertEquals(5.0, Ending.real(c), 1e-6)
        kotlin.test.assertEquals(c, Ending.fit(c, "/p/${Ending.FILE}")); kotlin.test.assertEquals(t.clips, Ending.fit(Words.remove(c, 0), "/p/x").clips); kotlin.test.assertEquals(t.clips, Ending.fit(Words.remove(c, 0), null).clips)
        val over = Ending.fit(TimelineModel.placeOverlay(t.copy(overlays = listOf(Overlay("b.mp4", 1.0, 3.0))), 0, Overlay("b.mp4", 4.5, 3.0), room = Ending.ROOM), "/p/${Ending.FILE}")
        kotlin.test.assertEquals(7.5, over.totalSeconds, 1e-6); kotlin.test.assertEquals(3.0, over.overlays[0].duration)
        // main clip hati: uske upar shuru hua text bhi (jude hue), baaki khiske
        val two = Timeline(clips = listOf(Clip("a.mp4", duration = 2.0), Clip("b.mp4", duration = 4.0)), words = listOf(TextBlock(item, .5, 1.0), TextBlock(item, 3.0, 1.0)))
        kotlin.test.assertEquals(listOf(1.0), TimelineModel.delete(two, 0).words.map { it.start })
        val cut = Words.split(two, 1, 3.4); kotlin.test.assertEquals(listOf(.4, .6), cut.words.drop(1).map { it.duration }); kotlin.test.assertEquals("none", cut.words[2].item.anim)
        kotlin.test.assertEquals(listOf(0, 1), Words.lanes(two.copy(words = listOf(TextBlock(item, 0.0, 2.0), TextBlock(item, 1.0, 2.0)))))
        // clip ke andar text ho to pehli patti uski
        kotlin.test.assertEquals(listOf(1), Words.lanes(two.copy(clips = two.clips.map { it.copy(texts = listOf(item)) }, words = listOf(TextBlock(item, 0.0, 2.0)))))
    }

    @Test fun splitText() {
        val t = listOf(word("Namaste", .5) { this })
        val cut = TextRich.split(t, 0, 2.0, 6.0, "9:16")!!
        kotlin.test.assertEquals(listOf(0.0 to 2.0, 2.0 to 0.0), cut.map { it.style.from to it.style.till })
        kotlin.test.assertNull(TextRich.split(t, 0, .1, 6.0, "9:16")); kotlin.test.assertNull(TextRich.split(cut, 1, 1.0, 6.0, "9:16"))
        kotlin.test.assertTrue(TextRich.onTop(t[0].look) && !TextRich.onTop("") && !TextRich.onTop(t[0].styled { it.copy(under = true) }.look))
    }
}
