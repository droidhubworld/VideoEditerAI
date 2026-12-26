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

    private val Desk.words get() = now.clips[0].texts
    private val Desk.first get() = words.first().style
    /** Preview par text ka beech: frame ka beech (naya text .5, .5). `corner` = dabbe ka neeche-daayan kona. */
    private fun Desk.middle(): androidx.compose.ui.geometry.Offset { val high = near("Done") - 22.5f - 155f - 50f - 16f; return androidx.compose.ui.geometry.Offset(195f, high / 2) }
    private fun Desk.corner() = middle().let { m -> val k = m.y * 2 / 402f; androidx.compose.ui.geometry.Offset(195f + 50f * k, m.y + 18f * k) }
    private fun Desk.tab(name: String) { tap(name, last = true); wait(200) }

    @Test fun addText() = desk(two, w = 390, h = 844) {
        add(); save("m5-add")
        check("nayi line", words.size == 1 && words[0].color == "#FFFFFF", words)
        click(139f, near("Yellow Highlight", -30f)); check("peeli patti", first.plate?.color == "#FFD60A", words)
        click(65f, near("Yellow Highlight", 32f)); check("rang", words[0].color == "#FFD60A", words[0].color)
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

    private fun Desk.titles() { click(320f, 744f); tool("Titles") }

    @Test fun titlesSheet() = desk(two, w = 390, h = 844) {
        titles(); save("m5-titles")
        val Desk_ = { now.clips[1].texts }
        click(72f, near("Bold Heading", -24f)); check("namuna laga", Desk_().singleOrNull()?.color == "gold", Desk_())
        click(72f, near("Neon Glow", -24f)); check("doosra namuna usi line par", Desk_().singleOrNull()?.look?.contains("w=") == true, Desk_())
        click(58f, 820f); check("ek aur line", Desk_().size == 2, Desk_())
        click(250f, near("Apply to all", -1f)); check("sab par", Desk_().all { it.color == "#FFFFFF" }, Desk_())
        click(241f, near("Style")); save("m5-titles-style")
        click(336f, near("Style")); save("m5-titles-motion")
        click(147f, near("Fonts")); save("m5-titles-font")
        click(338f, 820f); check("reset", now == two, now)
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
}
