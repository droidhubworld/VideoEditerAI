package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.StartPanel
import kotlin.math.abs
import kotlin.test.*

class PhoneCollageTest {
    private fun piece(k: Int, shape: Float = 16f / 9, seconds: Double = 4.0 + k) = Collage.Piece(Clip("$k.mp4", duration = seconds, motion = "none"), shape)

    /** Har khaancha: khaane ek doosre par nahi chadhte aur poora grid bharte hain. */
    @Test fun plansFill() {
        for (n in 2..Collage.MOST) for (p in 0 until Collage.plans(n)) {
            val c = Collage.cells(n, p); assertEquals(n, c.size, "$n $p"); assertEquals(1.0, c.sumOf { it.w * it.h }, 1e-9)
            for (a in c.indices) for (b in 0 until a) assertTrue(c[a].x + c[a].w <= c[b].x + 1e-9 || c[b].x + c[b].w <= c[a].x + 1e-9 || c[a].y + c[a].h <= c[b].y + 1e-9 || c[b].y + c[b].h <= c[a].y + 1e-9, "$n $p")
        }
    }

    /** Main clip aur overlay dono apne khaane me theek baithte hain, har ginti, aakar aur frame par. */
    @Test fun piecesSitInTheirCells() {
        for (format in listOf("9:16", "16:9")) for (n in 2..Collage.MOST) for (p in 0 until Collage.plans(n)) for (shape in Collage.SHAPES) for (own in listOf(16f / 9, 9f / 16)) {
            val (t, i) = Collage.put(Timeline(format = format), List(n) { piece(it, own) }, p, shape, .01, 0.0)!!
            assertEquals(0, i); assertEquals(n - 1, t.overlays.size); assertEquals(4.0, t.totalSeconds, 1e-6)
            assertEquals(n - 1, TimelineModel.overlayLanes(t.overlays).distinct().size)
            val (w, h) = if (format == "16:9") 1920f to 1080f else 1080f to 1920f
            val spot = Framing.spot(t.clips[0], own, w, h, Key(0.0)); val cut = t.clips[0].crop!!
            val asOverlay = Collage.put(Timeline(format = format), List(n) { piece(it, own) }, p, shape, .01, 0.0)!!.first.overlays[0]
            val cell = Collage.cells(n, p)
            // pehle do khaane ek naap ke hon to main aur overlay ki chaudai barabar
            if (abs(cell[0].w - cell[1].w) < 1e-9 && abs(cell[0].h - cell[1].h) < 1e-9) assertEquals(asOverlay.width, spot.w * cut.w / w, .004, "$format $n $p $shape $own")
        }
    }

    @Test fun intoALongVideo() {
        val t = Timeline(clips = listOf(Clip("x.mp4", duration = 5.0), Clip("y.mp4", duration = 5.0)), overlays = listOf(Overlay("o.png", 6.0, 2.0)))
        val (next, i) = Collage.put(t, List(3) { piece(it) }, 0, "1:1", 0.0, 4.6)!!
        assertEquals(1, i); assertEquals(14.0, next.totalSeconds, 1e-6); assertEquals(listOf(5.0, 5.0), next.overlays.drop(1).map { it.start })
        assertEquals(10.0, next.overlays[0].start, 1e-6)
    }

    @Test fun fromHome() {
        StartPanel.ask(StartPanel.COLLAGE)
        desk(Timeline(clips = List(4) { Clip("$it.mp4", duration = 5.0 + it, motion = "none") }), w = 390, h = 844) {
            wait(500); save("v11-collage"); check("chaar khaane", now.clips.size == 1 && now.overlays.size == 3, now)
            click(110f, near("Layout", -65f)); wait(300); check("doosra khaancha", now.overlays[0].width > .9, now.overlays[0]); save("v11-collage-rows")
            tap("Shape"); tap("1:1"); wait(300); check("naam dabane par bhi", abs(now.overlays[0].y - .43) < .01, now.overlays[0]); save("v11-collage-shape")
            tap("Spacing"); save("v11-collage-gap"); tap("⇄ Swap"); check("adla-badli", now.clips[0].source == "1.mp4", now.clips[0].source)
            tap("Done"); wait(200); check("ek undo", history.past.size == 1 && now.overlays.size == 3, history.past.size); save("v11-collage-done")
        }
    }
}
