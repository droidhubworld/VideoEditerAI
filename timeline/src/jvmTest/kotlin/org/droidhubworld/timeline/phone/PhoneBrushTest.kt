package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Remove background → Custom: brush se cheez chunna. */
class PhoneBrushTest {
    private val base = Timeline(clips = listOf(Clip("x.mp4", duration = 6.0)), overlays = listOf(Overlay("p.mp4", 0.0, 6.0, total = 9.0)))
    @Test fun brushThenFollow() = desk(base, w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(400)
        tap("Custom"); wait(500); save("brush-open")
        check("brush ke naam", listOf("Quick brush", "Brush", "Object", "Quick erase", "Erase").all { shows(it) })
        tap("Done"); wait(300); check("bina chune: kuchh nahi", now.overlays[0].chroma == "", now.overlays[0].chroma)
    }
    @Test fun paintUndoDone() = desk(base, w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(400); tap("Custom"); wait(600)
        drag(180f, 190f, 215f, 300f); wait(900); save("brush-painted")
        drag(215f, 230f, 205f, 290f, "brush-loupe"); wait(700)
        check("Undo dikhe", shows("↶"))
        wait(1500); val early = host.cuts.size; check("Done se pehle hi peechhe ban gaya", early >= 1, host.cuts)
        tap("Done"); wait(1200); save("brush-done"); check("dobara nahi bana", host.cuts.size == early, host.cuts)
        check("mask bana", host.followed.size == 1 && host.followed[0].on.count { it } > 50, host.followed.map { m -> m.on.count { it } })
        check("nishaan laga", Cutout.isCustom(now.overlays[0].chroma), now.overlays[0].chroma)
        check("rang ki kunji nahi", ChromaKey.parse(now.overlays[0].chroma) == null)
        check("alag folder", Cutout.folder(Cutout.source("/a/p.mp4", now.overlays[0].chroma)).startsWith("/a/.cutout8/p.mp4@c") && !Cutout.isPhoto("/a/p.mp4@c00000001") && Cutout.isPhoto("/a/p.jpg@c00000001"))
    }
    /** Zoom karke rangna: bindu sahi jagah gire, brush utna hi bareek ho. */
    @Test fun zoomThenPaint() = desk(base, w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(400); tap("Custom"); wait(600); tap("Brush"); tap("🔍 1×"); wait(200)
        check("2 guna", shows("🔍 2×")); drag(195f, 257f, 215f, 257f); wait(700); save("brush-zoom"); tap("Done"); wait(1000)
        val m = host.followed[0]; val on = m.on.indices.filter { m.on[it] }
        val x = on.map { it % m.w }.average() / m.w; val y = on.map { it / m.w }.average() / m.h
        check("beech ke paas", x in .48..0.56 && y in .45..0.55, x to y)
    }
    @Test fun pinchMath() { val b = org.droidhubworld.timeline.ui.mobile.BrushCut(); val wide = b.radius
        val at = androidx.compose.ui.geometry.Offset(.7f, .3f); b.magnify(3f, at); val p = b.inside(at)
        kotlin.test.assertTrue(kotlin.math.abs(p.x - .7f) < .001f && kotlin.math.abs(p.y - .3f) < .001f && kotlin.math.abs(b.radius * 3 - wide) < .0001f)
        b.magnify(1f); kotlin.test.assertEquals(androidx.compose.ui.geometry.Offset.Zero, b.pan) }
}
