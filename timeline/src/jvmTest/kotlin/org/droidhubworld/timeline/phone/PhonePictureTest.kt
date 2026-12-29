@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.Bitmap
import kotlin.test.Test

/** V11 bindu 1, 2, 4, 6: preview ke pixel. Frame 65..326 x 0..464. */
class PhonePictureTest {
    private fun Desk.pixel(x: Int, y: Int): List<Int> { settle(6); val c = Bitmap.makeFromImage(scene.render(ns)).getColor(x, y); return listOf(c shr 16 and 255, c shr 8 and 255, c and 255) }
    private fun Desk.lit(name: String, x: Int, y: Int = 90) = pixel(x, y).let { check("$name $x", it.sum() > 60, it) }
    private fun Desk.dark(name: String, x: Int, y: Int = 90) = pixel(x, y).let { check("$name $x", it.sum() < 20, it) }

    /** 140% zoom + slide: opacity ya Adjust lagne par bahar wala hissa kaala nahi. */
    @Test fun noStripWhenFaded() {
        val keys = { x: Double, a: Double -> Keys.write(listOf(Key(0.0, x = x, alpha = a), Key(4.0, x = x, alpha = a))) }
        val base = Clip("a.mp4", duration = 4.0, zoom = 1.4)
        for ((name, clip) in mapOf("sirf slide" to base, "opacity" to base.copy(opacity = .9), "rang" to base.copy(adjust = mapOf("sharpen" to .5, "glow" to .3)), "jagah" to base.copy(opacity = .9, place = "0.0,0.0,1.0,0,0")))
            for (x in listOf(-.18, .18)) for (a in listOf(1.0, .9)) desk(Timeline(clips = listOf(clip.copy(keys = keys(x, a)))), w = 390, h = 844) {
                lit("$name $x $a", 70); lit("$name $x $a", 320); if (name == "opacity" && x < 0 && a < 1) save("v11-6-opacity")
            }
    }
    /** Frame se aage khiske to khali jagah kaali hi rahe. */
    @Test fun emptyStaysDark() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, opacity = .9, keys = Keys.write(listOf(Key(0.0, x = .5), Key(4.0, x = .5)))))), w = 390, h = 844) { dark("khali", 80); lit("tasveer", 300) }

    /** Filmstrip 0 par poora band, ulta poora khula. */
    @Test fun stripShuts() {
        val shut = Mask.start("mirror").copy(h = 0.0, feather = .25)
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, mask = shut.write())))
        desk(t, w = 390, h = 844) { for (y in 226..238 step 2) dark("band", 195, y) }
        desk(t.copy(clips = t.clips.map { it.copy(mask = shut.copy(reverse = true).write()) }), w = 390, h = 844) { for (y in 226..238 step 2) lit("khula", 195, y) }
    }
    /** Upar wali patti upar dikhe: neela "a" laal "b" ke upar, kram badlo to ulta. */
    @Test fun laneOrder() {
        fun t(a: Int, b: Int) = Timeline(clips = listOf(Clip("x.mp4", duration = 4.0)), overlays = listOf(Overlay("a.mp4", 0.0, 3.0, lane = a), Overlay("/v/b.png", 0.0, 3.0, lane = b)))
        desk(t(1, 0), w = 390, h = 844) { pixel(140, 198).let { check("video tasveer ke upar", it[2] > it[0], it) }; save("v11-1-order") }
        desk(t(0, 1), w = 390, h = 844) { pixel(140, 198).let { check("tasveer video ke upar", it[0] > it[2], it) } }
    }

    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 5.0)), overlays = listOf(Overlay("/v/pic.jpg", 0.0, 5.0)))
    private fun Desk.rule(by: Int) { val y = (place("Size") ?: run { save("v11-mask-lost"); error("Size nahi") }).center.y + 44; repeat(if (kotlin.math.abs(by) > 20) kotlin.math.abs(by) / 20 else 1) { val d = by.coerceIn(-20, 20) * 7f; drag(195f, y, 195f - d, y) }; wait(100) }
    private fun Desk.openMask(over: Boolean) { if (over) place("pic")!!.center.let { click(it.x, it.y) } else click(232f, mainY); wait(300); tool("Mask"); wait(300) }
    /** Kone, naap 0, reset: main clip aur overlay dono par; popup chhota, timeline dikhti rahe. */
    @Test fun maskAmounts() {
        for (over in listOf(false, true)) for ((w, h) in listOf(390 to 844, 360 to 640)) desk(two, w = w, h = h) {
            fun mask() = Mask.parse(if (over) now.overlays[0].mask else now.clips[0].mask)
            if (over) place("pic")!!.center.let { click(it.x, it.y) } else click(w * .6f, mainY)
            wait(300); tool("Mask"); wait(300); tap("Rectangle"); wait(200); save("v11-mask-shape-$over-$w"); tap("Adjust"); wait(200); save("v11-mask-rule-$over-$w")
            val row = place(if (over) "pic · 5.0s" else "pic")!!.center.y; check("timeline khuli", row < place("Reset".let { "↺  $it" })!!.center.y && row > h * .4f, row)
            if (w < 390) return@desk
            tap("Corner radius"); rule(100); check("100%", mask()?.round == 1.0, mask())
            tap("Size"); rule(-60); check("naap 0", mask()?.h == 0.0 && mask()?.w == 0.0, mask()); rule(60); check("phir khula", mask()!!.let { it.h > .4 && it.w == it.h }, mask())
            tap("Shape"); tap("Circle"); tap("Adjust"); check("gole par kone nahi", !shows("Corner radius"))
        }
    }

    /** Popup khula rakhkar: player patti ka ◆, timeline khiskao, naap badlo = doosra ◆; beech me Graphs. Trim bhi bacha rahe. */
    /** Pen: preview par dabakar bindu, pehle bindu par band, bindu khiskana, rekha par naya, hatana. */
    @Test fun penMask() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, motion = "none"))), w = 390, h = 844) {
        fun m() = Mask.parse(now.clips[0].mask)
        openMask(false); wait(400); tap("Pen"); wait(300); check("khaali", m()?.pen == true && m()!!.nodes.isEmpty(), now.clips[0].mask); save("pen-0")
        val dots = listOf(130f to 90f, 250f to 80f, 260f to 230f, 140f to 240f)
        for ((x, y) in dots) { click(x, y); wait(120) }
        check("4 bindu", m()!!.nodes.size == 4, now.clips[0].mask); save("pen-4")
        click(dots[0].first, dots[0].second); wait(250); check("band hua, bindu utne hi", m()!!.nodes.size == 4 && shows("Drag a point to move it. Tap the line to add one."), m()!!.nodes.size); save("pen-closed")
        val before = m()!!; drag(260f, 230f, 290f, 260f); wait(250); check("bindu khiska", m()!!.nodes.size == 4 && m()!!.w > before.w && m()!!.h > before.h, m()); save("pen-moved")
        click(190f, 85f); wait(250); check("rekha par naya", m()!!.nodes.size == 5, m()!!.nodes); tap("Delete point"); wait(250); check("hata", m()!!.nodes.size == 4, m()!!.nodes.size)
        tap("Adjust"); wait(250); check("Corners bhi", shows("Size")); tap("Done"); wait(200); check("mask raha", m()!!.nodes.size == 4)
    }

    @Test fun maskOpens() {
        for (over in listOf(false, true)) desk(two, w = 390, h = 844) {
            fun mask() = if (over) now.overlays[0].mask else now.clips[0].mask
            openMask(over); tap("Rectangle"); tap("Adjust"); wait(200)
            val bar = place("0:00 / 0:05")!!.center.y; val ruler = bar + 34
            click(219f, bar); check("pehla ◆", MaskKeys.times(mask()) == listOf(0.0), mask())
            drag(300f, ruler, 120f, ruler); wait(300)
            rule(-20); check("doosra ◆ apne aap", MaskKeys.times(mask()).size == 2, mask()); check("purana wahi", MaskKeys.at(mask(), 0.0)!!.h == .6 && MaskKeys.at(mask(), 5.0)!!.h < .5, mask())
            check("jagah ke keyframe nahi bane", now.clips[0].keys.isEmpty() && now.overlays[0].keys.isEmpty())
            drag(120f, ruler, 200f, ruler); wait(300); tap("Graphs"); wait(200); save("v11-maskkeys-$over"); tap("Ease in"); check("chaal", MaskKeys.easeAt(mask(), 0) == "cubein", mask())
            tap("Done"); wait(300); check("band", shows("Delete"))
        }
    }
    /** Preview is pal ka mask dikhaye. */
    @Test fun maskMovesInPreview() {
        val open = MaskKeys.put(MaskKeys.toggle(Mask.start("mirror").copy(h = 0.0).write(), 0.0), 2.0, Mask.start("mirror").copy(h = 3.0).write())
        fun t(from: Double) = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, mask = MaskKeys.shift(open, from))))
        desk(t(0.0), w = 390, h = 844) { dark("band", 195, 232) }
        desk(t(2.0), w = 390, h = 844) { lit("khula", 195, 232); lit("khula", 195, 90) }
        desk(t(1.0), w = 390, h = 844) { lit("aadha", 195, 232) }
    }
}
