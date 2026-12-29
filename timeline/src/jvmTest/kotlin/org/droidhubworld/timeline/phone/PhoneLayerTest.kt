package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M7: Overlay aur Sticker sheet, 390 x 844 (tasveer build/shots/m7-*.png). */
class PhoneLayerTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val two = one.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = 0.5, y = 0.3)))

    private fun Desk.overlay() { click(122f, 808f); wait(400) }
    private fun Desk.sticker() { tool("Sticker"); wait(400) }
    /** Sheet ke neeche ki patti ka i-wan tool. */
    private fun Desk.strip(i: Int, of: Int = 6) { click(390f / of * (i + .5f), popupBottom()!! - 30f); wait(300) }

    @Test fun overlayLook() = desk(two, w = 390, h = 844) {
        overlay(); save("m7-ov-main")
        strip(0); save("m7-ov-chroma")
        strip(1); save("m7-ov-blend")
        strip(2); save("m7-ov-mask")
        strip(3); save("m7-ov-opacity")
        strip(4); save("m7-ov-replace")
        strip(5); save("m7-ov-transform")
    }

    @Test fun blend() = desk(two, w = 390, h = 844) {
        overlay(); strip(1)
        tile("Multiply"); save("m11-ov-multiply"); check("multiply", now.overlays[0].blend == "multiply", now.overlays[0].blend)
        tile("Normal"); check("wapas normal", now.overlays[0].blend == "", now.overlays[0].blend)
    }

    @Test fun stickerLook() = desk(one, w = 390, h = 844) {
        sticker(); save("m7-st-add"); check("lagbhag poora parda", popupTop()!! < 80f, popupTop())
    }

    /** Chuna sticker: uske tool neeche ki patti se; popup ke andar bhi wahi patti. */
    @Test fun stickerTools() = desk(one.copy(overlays = listOf(Overlay("sticker:fire", 0.0, 4.0, width = 0.45))), w = 390, h = 844) {
        val row = place("Add audio")!!.center; click(row.x, row.y - 35f); wait(300)
        tool("Opacity"); wait(300); save("m7-st-opacity"); check("chhota popup", popupTop()!! > 500f, popupTop())
        strip(1, 7); save("m7-st-animation")
        strip(3, 7); save("m7-st-transform")
        strip(4, 7); save("m7-st-duplicate")
        check("copy bani", now.overlays.size == 2, now.overlays)
        strip(5, 7); save("m7-st-deleted")
        check("ek hati", now.overlays.size == 1, now.overlays)
    }

    @Test fun emptyOverlay() = desk(one, w = 390, h = 844) { overlay(); save("m7-ov-empty"); strip(3); save("m7-ov-need") }

    private fun Desk.done() = click(340f, near("Done", -2f))
    private fun Desk.cross() = click(26f, near("Overlay · Replace", -2f))
    private val first get() = 0

    @Test fun overlayWorks() = desk(two, w = 390, h = 844) {
        overlay()
        click(278f, near("Done", 134f)); check("chup", now.overlays[first].volume == 0.0, now.overlays[first])
        click(278f, near("Done", 134f)); check("aawaz wapas", now.overlays[first].volume == 1.0, now.overlays[first])
        strip(0); click(117f, near("Done", 124f)); check("hara rang", now.overlays[0].chroma.startsWith("00b140"), now.overlays[0].chroma)
        save("m7-ov-chroma-on")
        strip(2); click(254f, near("Circle", -43f)); check("gol mask", now.overlays[0].mask.startsWith("circle"), now.overlays[0].mask)
        save("m7-ov-mask-on")
        strip(3); tap("50%"); check("50%", now.overlays[0].opacity == 0.5, now.overlays[0].opacity)
        strip(5); tap("Mirror"); check("mirror", Place.parse(now.overlays[0].place).flipX, now.overlays[0].place)
        done(); save("m7-ov-picked")
        check("ek hi undo", history.past.size == 1, history.past.size)
        check("overlay bana raha", now.overlays.size == 1, now.overlays)
    }

    @Test fun crossAndReplace() = desk(two, w = 390, h = 844) {
        overlay(); strip(4); click(160f, near("Current", -26f)); save("m7-ov-replace-picked")
        click(337f, near("Done", 147f)); wait(200); save("m7-ov-replaced")
        check("badla", now.overlays[0].source == "a.mp4" && now.overlays[0].width == 0.5 && now.overlays[0].y == 0.3, now.overlays[0])
        cross(); wait(200)
        check("cross = kuch nahi", now == two && history.past.isEmpty(), now.overlays)
    }

    /** Sticker dabate hi popup band, sticker preview par chuna hua. */
    @Test fun stickerWorks() = desk(one, w = 390, h = 844) {
        sticker(); click(146f, near("Done", 150f)); wait(400)
        check("juda", now.overlays.size == 1 && now.overlays[0].source == "sticker:like", now.overlays)
        check("popup band, wahi chuna", popupTop() == null && shows("Animation"), popupTop()); save("m7-st-picked")
        check("ek undo", history.past.size == 1, history.past.size)
        tool("Opacity"); wait(300); strip(1, 7); click(240f, near("Pop", -23f)); check("pop", now.overlays[0].animIn == "pop", now.overlays[0])
        wait(1500)
        strip(5, 7); check("hata", now.overlays.isEmpty(), now.overlays)
        save("m7-st-deleted-empty")
        click(132f, near("↺  Undo", -2f)); check("wapas", now.overlays.size == 1 && now.overlays[0].animIn == "pop", now.overlays)
        done()
    }
}
