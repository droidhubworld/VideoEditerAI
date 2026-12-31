package org.droidhubworld.timeline

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.*

/** Har aakaar (1:1, 4:5…) me "Fill" sach me frame bhare; 9:16 aur 16:9 ke ank pehle jaise. */
class FrameSizeTest {
    @Test fun sizes() {
        assertEquals(1080 to 1920, FrameSize.of("9:16")); assertEquals(1920 to 1080, FrameSize.of("16:9")); assertEquals(9f / 16f, FrameSize.ratio("9:16")); assertEquals(16f / 9f, FrameSize.ratio("16:9")); assertEquals(FrameSize.of("9:16"), FrameSize.of("kuchh bhi"))
        assertEquals(1080 to 1080, FrameSize.of("1:1")); assertEquals(1080 to 1350, FrameSize.of("4:5")); assertEquals(1350 to 1080, FrameSize.of("5:4")); assertEquals(1440 to 1080, FrameSize.of("4:3")); assertEquals(2520 to 1080, FrameSize.of("21:9"))
        for (r in ExportSettings.RATIOS.drop(1)) { val (w, h) = FrameSize.of(r); assertTrue(w % 2 == 0 && h % 2 == 0 && minOf(w, h) == 1080, r); assertEquals(w to h, ExportSettings(ratio = r).size(r)); assertEquals(r, ExportSettings(ratio = r).stage("9:16")) }
        assertEquals(1600f to 900f, FrameSize.within("16:9", 1600f)); assertEquals(900f to 1600f, FrameSize.within("9:16", 1600f))
    }
    /** Phone ka Ratio popup: 1:1 aur 4:5 par Fill = kinare tak tasveer, Fit = kinare kaale; purana project (9:16 ke andar 1:1) bhi Fill dabane par bhare. */
    @Test fun phoneFills() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none"))), w = 390, h = 844, photo = ByteArray(0).let { val b = org.jetbrains.skia.Surface.makeRasterN32Premul(90, 160); b.canvas.clear(0xFFEE3322.toInt()); b.makeImageSnapshot().encodeToData()!!.bytes }) {
        fun red(x: Int, y: Int): Boolean { val c = Bitmap.makeFromImage(scene.render(ns)).getColor(x, y); return (c shr 16 and 255) > 180 && (c and 255) < 90 }
        fun card(r: String) { place(r, last = true)!!.center.let { click(it.x, it.y - 34f) }; wait(700) }
        tool("Ratio"); wait(600); card("1:1"); check("aakaar", now.format == "1:1", now.format); check("Fill bhara", red(12, 230) && red(378, 230)); save("fs-fill")
        tap("Fit (whole video)"); wait(600); check("Fit kinare khali", !red(12, 230) && red(195, 230)); tap("Fill (whole screen)"); wait(600); check("wapas bhara", red(12, 230))
        card("4:5"); check("4:5", now.format == "4:5" && red(60, 200), now.format); card("Original"); check("Original = video jaisa", now.format == "9:16", now.format)
    }
    @Test fun oldProject() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), export = ExportSettings(ratio = "1:1").encode()), w = 390, h = 844) {
        tool("Ratio"); wait(600); check("khulne se nahi badla", now.format == "9:16", now.format); tap("Fill (whole screen)"); wait(600); check("Fill se bhara", now.format == "1:1", now.format)
    }
}
