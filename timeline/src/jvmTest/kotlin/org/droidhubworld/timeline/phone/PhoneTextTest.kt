@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone ka Text: mode, ek popup (Style, Font, Template, Art, Animation), 390 x 844 (tasveer build/shots/tx-*.png). */
class PhoneTextTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")))

    /** Main menu ka Text: mode; phir Add: popup. */
    private fun Desk.add() { if (place("Add", last = true)?.let { it.center.y > 770f } != true) { click(26f, 808f); wait(250) }; tool("Add"); wait(250) }
    private fun Desk.done() { tap("Done"); wait(300) }
    /** Chalna rukne do. */
    private fun Desk.rest() = wait(4200)

    private val Desk.words get() = now.words.map { it.item }
    private val Desk.first get() = words.first().style
    /** Preview par text ka beech: frame ka beech (naya text .5, .5). `corner` = dabbe ka neeche-daayan kona. */
    private fun Desk.middle(): androidx.compose.ui.geometry.Offset { val high = .56f * (844f - 16f); return androidx.compose.ui.geometry.Offset(195f, high / 2) }
    private fun Desk.corner() = middle().let { m -> val k = m.y * 2 / 402f; androidx.compose.ui.geometry.Offset(195f + 50f * k, m.y + 18f * k) }
    private fun Desk.tab(name: String) { tap(name); wait(200) }
    /** Rang ki qataar: 0 dropper, 1 chaukor, 2.. rang; `none` = pehle ⊘ (-1). */
    private fun Desk.ink(k: Int, y: Float, none: Boolean = false) = click((if (none) 39f else 0f) + if (k < 2) 30f + 39f * k else 115f + 37f * (k - 2), y)

    /** Video jaisa: Text = sirf text wali timeline; Add = popup aur keyboard; Done = text chuna hua aur shuru se chalta hai. */
    @Test fun flow() = desk(two, w = 390, h = 844) {
        click(26f, 808f); wait(300); save("tx-mode"); check("mode, popup nahi", popupTop() == null && shows("Add") && shows("Captions") && now == two)
        tool("Add"); wait(300); save("tx-add"); check("naya text", words.size == 1 && words[0].color == "#FFFFFF", words)
        type("Namaste"); check("seedhe likha gaya", words[0].text == "Namaste", words[0].text); save("tx-typed")
        done(); check("rakha, ek undo", words.size == 1 && history.past.size == 1, history.past.size); save("tx-picked")
        for (n in listOf("Edit text", "Style", "Font", "Template", "Art", "Animation", "Put behind")) check(n, shows(n))
        rest(); save("tx-played"); check("chuna raha", shows("Edit text"))
        tool("Add"); wait(200); click(26f, near("Done")); wait(200); check("cross = naya nahi", words.size == 1, words)
    }

    @Test fun cancel() = desk(two, w = 390, h = 844) {
        add(); type("Hi"); click(26f, near("Done")); check("cross = kuch nahi", now == two, now); check("mode me hi", shows("Add") && !shows("Edit text"))
    }

    @Test fun handles() = desk(two, w = 390, h = 844) {
        add()
        val was = words[0].size
        val c = middle(); val k = corner(); drag(k.x, k.y, k.x + 25f, k.y + 20f); check("bada", words[0].size > was + 20, words[0].size)
        drag(c.x, c.y, c.x, c.y); check("sirf chhuna", first.x == .5, first.x)
        save("m5-handles")
        click(20f, 200f); check("bahar dabaya = band", words.size == 1 && history.past.size == 1, history.past.size)
    }

    /** User ka 29 disambar ka video: kone ka gola bada bhi karta aur ghumata bhi hai, frame se bahar tak; beech aur seedhe kon par chipakta hai; ✕ hatata, ✎ likhna kholta hai. */
    @Test fun stage() = desk(two, w = 390, h = 844) {
        add(); val c = middle(); val k = corner()
        drag(k.x, k.y, k.x + 190f, k.y + 70f); check("frame se bada", first.free && words[0].size > 260, words[0]); save("tx-big")
        drag(c.x, c.y, c.x + 40f, c.y + 60f); check("khiska", first.y!! > .55, words[0].look); drag(c.x + 40f, c.y + 60f, c.x + 3f, c.y + 2f); check("beech par chipka", first.x == .5 && first.y == .5, words[0].look)
        done(); val n = history.past.size; check("ek undo", n == 1, n)
        rest(); save("tx-stage"); click(12f, 12f + c.y - 60f); wait(200)
    }

    /** Dropper khula: text dikhta rahe, chhune se pehle rang na badle, khinchte hi badle; popup khula hi rahe. */
    @Test fun dropper() = desk(two, w = 390, h = 844) {
        add(); type("anand"); val was = words[0].color; ink(0, near("Text") + 38f); wait(300); check("chhune se pehle wahi rang", words[0].color == was, words[0].color); save("tx-drop-open")
        drag(200f, 200f, 240f, 260f); check("ungli ke saath badla", words[0].color != was, words[0].color); save("tx-drop-live"); done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    /** Style ke saat hisse. */
    @Test fun style() = desk(two, w = 390, h = 844) {
        add(); val top = near("Style"); click(14f + 19f + 46f * 5, top + 45f); check("taiyar roop: peela, kaali rekha", words[0].color == "#F7DC3C" && first.stroke?.color == "#000000", words[0]); save("tx-style")
        ink(4, near("Text") + 38f); check("rang", words[0].color == "#9E9E9E", words[0].color)
        near("Uppercase").let { click(place("Uppercase")!!.center.x, it) }; check("bade akshar", first.case == 1, words[0].look)
        near("Text"); tap("Border"); save("tx-border"); ink(-1, near("Border") + 32f, true); check("rekha hati", first.stroke == null, words[0].look); ink(6, near("Border") + 32f, true); check("rekha lagi", first.stroke?.color == "#000000", words[0].look)
        tap("Background"); ink(4, near("Background") + 32f, true); save("tx-background"); check("dabba", first.plate?.alpha == 1.0, words[0].look)
        near("Height").let { click(240f, it) }; check("unchai alag", first.plate!!.tall != first.plate!!.pad && first.plate!!.tall > 0, words[0].look); near("Background")
        tap("Shadow"); save("tx-shadow"); tap("Glow"); save("tx-glow"); tap("Align"); click(150f, near("Letter gap")); check("doori", first.gap in .05..(.4), words[0].look); click(260f, near("Line gap")); check("pankti", first.row > .1, words[0].look); save("tx-align")
        near("Align"); tap("Position"); save("tx-position"); click(place("Top left")!!.center.x, near("Top left") - 20f); check("upar baayen", first.x!! < .45 && first.y!! < .2, words[0].look); save("tx-topleft")
        click(place("Free")!!.center.x, near("Free") - 20f); check("apni jagah wapas", first.x == .5 && first.y == .5, words[0].look)
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    /** Rang ka chaukor: ✕ purana rang, Done naya; saheja rang agli baar qataar me. Dropper preview par. */
    @Test fun colours() = desk(two, w = 390, h = 844) {
        add(); ink(1, near("Text") + 38f); wait(200); save("tx-mix"); check("chaukor", shows("Color"))
        click(300f, 650f); val c = words[0].color; check("rang badla", c != "#FFFFFF", c); click(26f, near("Done")); check("cross = purana", words[0].color == "#FFFFFF", words[0].color)
        ink(1, near("Text") + 38f); wait(200); click(300f, 650f); tap("＋ Save color"); done(); val kept = words[0].color; check("naya rang", kept != "#FFFFFF", kept); save("tx-mix-done")
        ink(3, near("Text") + 38f); check("saheja pehle", words[0].color == "#FFFFFF", words[0].color); ink(2, near("Text") + 38f); check("saheja rang laga", words[0].color == kept, "${words[0].color} $kept")
        ink(0, near("Text") + 38f); wait(300); save("tx-drop"); drag(200f, 200f, 240f, 260f); save("tx-dropped")
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun tabs() = desk(two, w = 390, h = 844) {
        add()
        tab("Font"); save("tx-font"); click(100f, near("Serif")); check("font", first.font == "serif", words[0].look)
        tab("Template"); wait(300); save("tx-template"); check("samooh", shows("Trending") && shows("Basic")); tile("Trending", 1); check("Weekly Vlog", words.single().text == "Weekly Vlog" && now.words[0].group.isNotEmpty(), now.words); wait(400); save("tx-template-on")
        rest(); save("tx-template-rest"); check("jhalak ke baad text dikhta hai", shows("0:02 / 0:06"))
        tile("Trending", 0); check("saada wapas", words.single().let { it.text == "Your text" && it.style.deco.isEmpty() } && now.words[0].group.isEmpty(), now.words)
        tab("Art"); wait(300); save("tx-art"); val row = near("Trending"); click(140f, row + 50f); check("sunehra", words[0].color == "gold", words[0]); click(50f, row + 116f); check("art laga", first.art.isNotEmpty(), words[0])
        tap("Neon"); wait(300); save("tx-art-neon"); click(140f, near("Neon") + 50f); val neon = first.art; check("neon", neon == TextArts.of(12)[0].art, neon); tap("Horror"); wait(300); save("tx-art-horror")
        tab("Style"); ink(3, near("Text") + 38f); check("rang badla: art hata", first.art.isEmpty(), words[0]); tab("Art"); click(50f, near("Trending") + 50f); check("saada", first.art.isEmpty() && words[0].color == "#FFFFFF", words[0])
        tab("Animation"); save("tx-animation"); click(150f, near("Fade In", -20f)); check("asar", words.isNotEmpty(), words)
        tab("Style"); near("Apply to all text"); save("tx-all"); done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    /** Template ki jaali me `k`-va khana (0 = ⊘), chip `name` ki qataar se naapa. */
    private fun Desk.tile(name: String, k: Int) { val y = near(name); click(54f + 93f * (k % 4), y + 50f + 66f * (k / 4)); wait(250) }

    /** Kai pankti wala template: ek hi patti; ⇅ ya preview se pankti; apne shabd template badalne par bhi; saath khisakna, bada hona, katna, nakal, hatna. */
    @Test fun lines() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Titles"); wait(400); save("tx-titles"); check("seedhe Template", shows("Trending"))
        tile("Trending", 2); check("do pankti, ek samooh", words.size == 2 && now.words.map { it.group }.toSet().size == 1, now.words); wait(1500); save("tx-two")
        val w = popupTop()!! + 28f; click(150f, w); type(" X"); click(247f, w); wait(200); click(150f, w); type(" Y"); check("dono panktiyan alag likhi", words.count { it.text.endsWith("X") } == 1 && words.count { it.text.endsWith("Y") } == 1, words)
        val typed = words.map { it.text }
        tile("Trending", 5); check("apne shabd bache", words.size == 2 && words.map { it.text } == typed && words[0].style.font == "montserrat", words)
        tile("Trending", 2); done(); rest(); save("tx-two-done"); check("ek undo", history.past.size == 1, history.past.size)
        val y0 = words.map { it.style.y!! }; val c = middle(); drag(c.x, c.y, c.x, c.y + 60f); check("saath khiske", words.map { it.style.y!! }.zip(y0).all { (a, b) -> a - b in .03..(.2) } && kotlin.math.abs((words[1].style.y!! - words[0].style.y!!) - (y0[1] - y0[0])) < .001, words.map { it.style.y })
        click(255f, 757f); wait(300); check("nakal poori", words.size == 4 && now.words.map { it.group }.toSet().size == 2, now.words); save("tx-two-copy")
        click(292f, 757f); wait(300); check("nakal poori hati", words.size == 2, words.size)
    }

    /** Khoj: naam ya samooh se. */
    @Test fun search() = desk(two, w = 390, h = 844) {
        add(); tab("Template"); wait(200); click(27f, near("Trending")); wait(200); type("diwali"); wait(300); save("tx-template-find"); val y = popupTop()!! + 110f; click(54f + 93f, y + 48f); wait(200); check("diwali", words.any { it.text == "दीपावली" }, words)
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

    /** Poore frame ka overlay ho tab bhi text uske upar; text chunne par clip nahi chuni jati, uske option neeche ki patti me. */
    @Test fun textOverOverlay() {
        val covered = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), overlays = List(3) { Overlay("o$it.png", 0.0, 6.0, .5, .5, 1.6) },
            voices = listOf(Voice("dhol.mp3", 0.0, 6.0)))
        desk(covered, w = 390, h = 844) {
            save("v11-text-before"); add(); wait(300); save("v11-text-over")
            done(); rest(); save("v11-text-picked")
            check("juda", words.size == 1 && first.placed, words)
            for (name in listOf("Edit text", "Font", "Art", "Animation")) { tool(name); wait(300); done() }
            check("bina badle undo nahi", history.past.size == 1, history.past.size)
            tool("Style"); wait(200); ink(6, near("Text") + 38f); done(); check("rang badla, ek aur undo", words[0].color != "#FFFFFF" && history.past.size == 2, "${words[0].color} ${history.past.size}"); rest()
            tool("Put behind"); check("peechhe", first.under, words[0].look); wait(300); save("v11-text-behind"); tool("Bring to front"); check("upar", !first.under, words[0].look)
        }
    }

    /** Text apni patti par: khisakta hai, kinare se lamba hota hai, ✂ se katta hai; clip se bandha nahi. */
    @Test fun ownTrack() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 2.0, motion = "none"), Clip("b.mp4", duration = 4.0, motion = "none"))), w = 390, h = 844) {
        add(); done(); rest(); drag(120f, 700f, 300f, 700f); wait(300); val w = now.words.single(); check("3 s", w.start == 0.0 && w.duration == 3.0, w); save("v11-word-track")
        val y = place("Your text · 3.0s")!!.center.y; drag(300f, 560f, 195f, 560f); wait(200)   // playhead 1.5 s: daayan kinara parde par
        val edge = place("0:03")!!.center.x; drag(edge + 9, y, edge + 9 - 70f, y); check("chhota", now.words[0].duration in 1.7..2.3, now.words[0]); save("v11-word-trim")
        add(); done(); rest()
        check("doosra text, alag patti", now.words.size == 2 && now.words[1].lane == 1 && now.words[1].start > 1.0, now.words); save("v11-word-two")
        click(292f, 757f); wait(200); check("tairti patti se hata", now.words.size == 1, now.words)
    }

    /** Das pattiyan: nayi (sabse neeche wali) tairti patti ke upar dikhe. */
    @Test fun manyRows() = desk(two.copy(words = List(9) { TextBlock(word("T$it", .1 + it * .08, 60) { this }, 0.0, 3.0, it) }), w = 390, h = 844) {
        add(); done(); rest(); save("tx-many"); val y = place("Your text · 3.0s")!!.center.y; check("tairti patti ke upar", y < 735f, y)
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
