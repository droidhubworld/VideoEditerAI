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
    private fun Desk.tab(x: Float) = click(x, 462f)

    @Test fun addText() = desk(two, w = 390, h = 844) {
        add(); save("m5-add")
        check("nayi line", words.size == 1 && words[0].color == "#FFFFFF", words)
        click(139f, 572f); check("peeli patti", first.plate?.color == "#FFD60A", words)
        click(65f, 628f); check("rang", words[0].color == "#FFD60A", words[0].color)
        drag(195f, 149f, 215f, 199f); check("khiskaya", first.x!! > .55 && first.y!! > .55, "${first.x} ${first.y}")
        click(366f, 383f); check("rakha, ek undo", words.size == 1 && history.past.size == 1, history.past.size)
    }

    @Test fun cancel() = desk(two, w = 390, h = 844) {
        add(); click(30f, 383f); check("cross = kuch nahi", now == two, now)
    }

    @Test fun handles() = desk(two, w = 390, h = 844) {
        add()
        val was = words[0].size
        drag(240f, 166f, 270f, 190f); check("bada", words[0].size > was + 20, words[0].size)
        drag(195f, 149f, 195f, 149f); check("sirf chhuna", first.x == .5, first.x)
        save("m5-handles")
        click(20f, 200f); check("bahar dabaya = band", words.size == 1 && history.past.size == 1, history.past.size)
    }

    @Test fun tabs() = desk(two, w = 390, h = 844) {
        add()
        tab(30f); save("m5-font"); click(100f, 610f); save("m5-font-picked")
        tab(131f); save("m5-color")
        tab(196f); save("m5-animation"); click(150f, 560f); save("m5-animation-picked")
        tab(267f); save("m5-bubble")
        tab(328f); save("m5-effects"); click(195f, 560f); save("m5-effects-picked")
        check("asar", words.isNotEmpty(), words)
    }

    /** Doosri clip chuno, patti ke ant ke paas "Titles". */
    private fun Desk.titles() {
        click(320f, 744f); move(200f, 808f)
        scene.sendPointerEvent(PointerEventType.Scroll, position = Offset(200f, 808f), scrollDelta = Offset(130f, 0f), timeMillis = ns / 1_000_000, type = PointerType.Mouse)
        ns += 30_000_000L; settle(30); click(298f, 808f); wait(200)
    }

    @Test fun titlesSheet() = desk(two, w = 390, h = 844) {
        titles(); save("m5-titles")
        val Desk_ = { now.clips[1].texts }
        click(72f, 518f); check("namuna laga", Desk_().singleOrNull()?.color == "gold", Desk_())
        click(72f, 592f); check("doosra namuna usi line par", Desk_().singleOrNull()?.look?.contains("w=") == true, Desk_())
        click(58f, 820f); check("ek aur line", Desk_().size == 2, Desk_())
        click(250f, 419f); check("sab par", Desk_().all { it.color == "#FFFFFF" }, Desk_())
        click(241f, 460f); save("m5-titles-style")
        click(336f, 460f); save("m5-titles-motion")
        click(147f, 460f); save("m5-titles-font")
        click(338f, 820f); check("reset", now == two, now)
        click(96f, 460f); click(39f, 460f); click(72f, 518f); click(340f, 419f)
        check("rakha, ek undo", Desk_().size == 1 && history.past.size == 1, "${Desk_().size} ${history.past.size}")
    }
}
