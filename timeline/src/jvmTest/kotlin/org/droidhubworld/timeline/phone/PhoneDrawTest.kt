package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.drawn
import org.droidhubworld.timeline.preview.pngBytes
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.*

class PhoneDrawTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private fun line(vararg p: Float, brush: String = "pen", erase: Boolean = false) = Ink(brush, "#FFFFFF", .04f, 1f, p, erase)

    @Test fun savedAndBack() {
        val d = Drawing.Saved(CropRect(.1, .2, .3, .4), true, listOf(line(.1f, .2f, .3f, .4f), line(.5f, .5f, brush = "star"), line(.1f, .1f, .2f, .2f, erase = true)))
        val b = Drawing.parse(Drawing.write(d))!!
        assertEquals(d.box, b.box); assertTrue(b.inside); assertEquals(listOf("pen", "star", "pen"), b.inks.map { it.brush }); assertContentEquals(d.inks[0].points, b.inks[0].points); assertTrue(b.inks[2].erase)
        assertTrue(Drawing.isDrawing("/p/draw-ab.png") && !Drawing.isDrawing("/p/draw-ab.map.png") && Drawing.isInside(Drawing.file("x", true)))
    }

    /** Naksha: pehle bana hissa pehle ka samay, baad wala baad ka; adhoori drawing utni hi dikhe. */
    @Test fun orderMap() {
        val d = drawn(listOf(line(.2f, .3f, .8f, .3f), line(.2f, .6f, .8f, .6f)), 1080, 1920, false)!!
        val m = ImageIO.read(pngBytes(d.map).inputStream()); fun at(x: Double, y: Double) = (m.getRGB(((x - d.box.x) / d.box.w * m.width).toInt().coerceIn(0, m.width - 1), ((y - d.box.y) / d.box.h * m.height).toInt().coerceIn(0, m.height - 1)) and 255) / 255f
        val seen = listOf(at(.25, .3), at(.75, .3), at(.25, .6), at(.75, .6)); assertEquals(seen.sorted(), seen); assertTrue(seen[1] in .35f.. .5f && seen[3] > .85f, "$seen")
        val half = Drawing.at(Drawing.ORDER, "", .75, 3.0, 1.5).single(); assertTrue(half.alpha(seen[1]) > .9f && half.alpha(seen[2]) < .5f)
        val back = Drawing.at(Drawing.BACK, "", .75, 3.0, 1.5).single(); assertTrue(back.alpha(seen[3]) > .9f && back.alpha(seen[0]) < .1f)
        val out = Drawing.at("", Drawing.ORDER, 2.25, 3.0, 1.5).single(); assertTrue(out.alpha(seen[0]) < .1f && out.alpha(seen[3]) > .9f, "jaate waqt pehle bana pehle mitta hai")
        assertTrue(Drawing.at(Drawing.ORDER, "", 2.0, 3.0, 1.5).isEmpty())
    }

    @Test fun shapesStayInTheBox() { for (k in Drawing.SHAPES) for (p in Drawing.shape(k, .2f, .3f, .6f, .5f, 1080f, 1920f)) for (i in p.indices) assertTrue(p[i] in (if (i % 2 == 0) .1f.. .7f else .24f.. .56f), "$k ${p[i]}") }

    /** Saare brush aur aakritiyan ek tasveer me (build/shots/draw-brushes.png). */
    @Test fun brushSheet() {
        val all = (Drawing.BASIC + Drawing.PATTERN).mapIndexed { i, b -> Ink(b, listOf("#FFFFFF", "#FFC107", "#FF2D87", "#00B8E6")[i % 4], .05f, if (b == "marker") .8f else 1f, FloatArray(80) { k -> val t = k / 2 / 39f; if (k % 2 == 0) .08f + .84f * t else .04f + i * .056f + .012f * kotlin.math.sin(t * 12f) }) }
        File("build/shots").mkdirs(); File("build/shots/draw-brushes.png").writeBytes(pngBytes(drawn(all, 1080, 1920, false)!!.picture))
    }

    private fun Desk.swipe(x: Float, y: Float, a: Float, b: Float) = drag(x, y, a, b)

    @Test fun drawAndPlay() = desk(one, w = 390, h = 844) {
        tool("Draw"); wait(400); save("v11-draw-open"); check("popup", shows("Pattern"))
        swipe(110f, 150f, 280f, 150f); swipe(195f, 150f, 195f, 330f); wait(100); save("v11-draw-lines")
        tap("Pattern"); wait(100); swipe(100f, 380f, 290f, 380f); tap("Shapes"); wait(100); save("v11-draw-shapes"); click(196f, near("Size", -80f)); swipe(100f, 200f, 170f, 290f); wait(100); save("v11-draw-all")
        tap("Done"); wait(1200)
        val o = now.overlays.single(); check("overlay bani", Drawing.isDrawing(o.source) && o.animIn == "order" && host.drawings.size == 3, o); check("ek undo", history.past.size == 1, history.past.size)
        check("jagah", abs(o.x - .5) < .06 && o.width in .6.. .95, o); save("v11-draw-done")
        val s = Drawing.parse(host.drawings[Drawing.notes(o.source)]!!.decodeToString())!!; check("lakeerein yaad", s.inks.size >= 4, s.inks.size)
        tool("Edit drawing"); wait(500); check("wahi lakeerein khuli", now.overlays[0].hidden && shows("Pattern"), now.overlays[0]); save("v11-draw-edit")
        swipe(110f, 420f, 280f, 420f); tap("Done"); wait(1200); check("badli, wahin", now.overlays.single().let { it.source != o.source && !it.hidden } && history.past.size == 2, now.overlays)
        tool("Animation"); wait(300); check("naye naam", shows("Draw on") && shows("Draw back"), ""); save("v11-draw-anim")
    }

    @Test fun insideAndCancel() = desk(one, w = 390, h = 844) {
        tool("Draw"); wait(300); swipe(110f, 150f, 280f, 300f); tap("Video inside"); wait(200); save("v11-draw-inside"); tap("Done"); wait(1500)
        check("poora frame", now.overlays.single().let { Drawing.isInside(it.source) && it.width == 1.0 && it.animOut == "fade" }, now.overlays)
        tool("Edit drawing"); wait(500); click(26f, near("Done")); wait(300); check("✕ = jaisa tha", now.overlays.single().let { !it.hidden } && history.past.size == 1, now.overlays)
    }
}
