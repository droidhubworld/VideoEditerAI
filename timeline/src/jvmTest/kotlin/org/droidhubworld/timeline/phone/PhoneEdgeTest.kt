package org.droidhubworld.timeline.phone

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.faced
import kotlin.math.abs
import kotlin.test.*

/** User ka log (29 disambar 22:19): photo ki pattiyan video ke jod se 0.1 second pehle ruk jati thin. */
class PhoneEdgeTest {
    // jod 2.2 par; doosri patti 2.1 par shuru (wahi purani uljhan)
    private val strips = Timeline(clips = listOf(Clip("a.mp4", duration = 2.2, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")),
        overlays = listOf(Overlay("one.jpg", 0.0, 1.6, width = .5), Overlay("two.jpg", 2.1, 1.0, width = .5, lane = 1)))

    @Test fun jointFirst() = desk(strips, w = 390, h = 844) {
        place("one")!!.center.let { click(it.x, it.y) }; wait(300); save("edge-before")
        fun end() = now.overlays[0].let { it.start + it.duration }
        // ungli 2.13 par: 2.1 (doosri patti ka shuru) zyada paas hai, phir bhi jod 2.2 jeete
        val y = place("one \u00b7 1.6s")!!.center.y; val x = 195f + 71f * 1.6f + 9f; drag(x, y, x + 71f * .53f, y); wait(300); save("edge-after"); check("jod par, 2.1 par nahi", abs(end() - 2.2) < 1e-6, end())
        // jod se door ho to doosri patti ka kinara abhi bhi chipakta hai
        val z = 195f + 71f * 2.2f + 9f; drag(z, y, z - 71f * .17f, y); wait(300); check("door ho to 2.1 / aas-paas", end() < 2.15, end())
        // aadhe second se chhota
        val e = 195f + 71f * end().toFloat() + 9f; drag(e, y, e - 71f * 1.85f, y); wait(300); save("edge-short"); check("0.5 se chhota", end() < .45 && end() >= .1 - 1e-9, end())
    }

    /** Ghumi hui clip aur overlay: timeline ki jhalak preview jaisi seedhi. */
    @Test fun look() = desk(strips.copy(clips = strips.clips.mapIndexed { i, c -> if (i == 0) c.copy(rotate = -180) else c }, overlays = strips.overlays.map { it.copy(place = "0.0,0.0,180.0,0,0") }), w = 390, h = 844) {
        wait(500); save("edge-turned"); place("one")!!.center.let { click(it.x, it.y) }; wait(300); tool("Filters"); wait(700); save("edge-turned-filters") }

    @Test fun shortStrip() {
        val r = strips.copy(overlays = strips.overlays.take(1).map { it.copy(start = 2.0, duration = 1.0) })
        val cut = TimelineModel.placeOverlay(r, 0, r.overlays[0].copy(duration = .2)); assertEquals(.2, cut.overlays[0].duration); assertEquals(.1, TimelineModel.placeOverlay(r, 0, r.overlays[0].copy(duration = .02)).overlays[0].duration)
        assertTrue(TimelineModel.canSplitOverlay(r, 0, 2.2)); assertFalse(TimelineModel.canSplitOverlay(r, 0, 2.05))
        // jod 3.283 (speed wali clip): kinara theek wahin
        val odd = r.copy(clips = listOf(r.clips[0].copy(duration = 3.283), r.clips[1])); val o = TimelineModel.placeOverlay(odd, 0, r.overlays[0].copy(duration = 1.283)).overlays[0]; assertEquals(3.283, o.start + o.duration, 1e-9)
    }

    @Test fun upright() {
        val p = ImageBitmap(4, 2); Canvas(p).drawRect(0f, 0f, 1f, 1f, Paint().apply { color = Color.Red })   // baayan-upar laal
        fun red(b: ImageBitmap) = b.toPixelMap().let { m -> (0 until b.width).flatMap { x -> (0 until b.height).map { y -> x to y } }.single { (x, y) -> m[x, y].red > .5f } }
        assertSame(p, p.faced(0, "")); assertEquals(3 to 1, red(p.faced(-180, ""))); assertEquals(3 to 1, red(p.faced(0, "0.0,0.0,180.0,0,0"))); assertEquals(3 to 0, red(p.faced(0, "0.0,0.0,0.0,1,0")))
        val side = p.faced(90, ""); assertEquals(2 to 4, side.width to side.height); assertEquals(1 to 0, red(side)); assertEquals(0 to 0, red(p.faced(90, "0.0,0.0,0.0,1,0")))
    }
}
