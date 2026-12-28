package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.cutImage
import org.droidhubworld.timeline.ui.strokedMatte
import org.droidhubworld.timeline.preview.alphaBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import java.io.File
import kotlin.math.hypot
import kotlin.test.*

/** Kati cheez ki lakeer (Stroke): hisaab, sahejna, popup. */
class PhoneStrokeTest {
    private val w = 216; private val h = 384
    /** Sir aur dhad: gol + dabba, neeche tasveer ke kinare tak. */
    private val body = IntArray(w * h) { val x = it % w; val y = it / w; if (hypot(x - 108f, y - 120f) < 42 || x in 60..156 && y >= 175) 255 else 0 }

    @Test fun chromaCarriesTheStroke() {
        val st = CutStroke("offset", 0x2D8CFF, 40, 80); val c = Cutout.stroked("cut:c0000000a", st)
        assertEquals("cut:c0000000a#st:offset,2d8cff,40,80", c); assertEquals(st, Cutout.stroke(c)); assertTrue(Cutout.on(c) && Cutout.isCustom(c)); assertNull(ChromaKey.parse(c))
        assertEquals("cut:c0000000a", Cutout.base(c)); assertEquals("cut", Cutout.stroked("cut#st:solid,ffffff,35,100", null)); assertEquals("", Cutout.stroked("", st))
        val src = Cutout.source("/a/p.jpg", c); assertEquals("/a/.cutout8/p.jpg@c0000000a/00000.png", Cutout.file(src, 3.0)); assertEquals(st, Cutout.stroke(src)); assertTrue(Cutout.isPhoto(src))
        assertEquals("/a/p.mp4", Cutout.source("/a/p.mp4", "cut")); assertNull(CutStroke.parse("solid,zz,1,2"))
    }
    @Test fun eachKindDrawsWhereItShould() {
        fun at(k: String, x: Int, y: Int) = CutStroke(k, size = 50).line(body, w, h)[y * w + x]
        for (k in listOf("solid", "straight")) { assertTrue(at(k, 108, 76) > 200, k); assertTrue(at(k, 108, 62) < 20, k) }
        assertTrue(at("offset", 108, 76) < 60 && at("offset", 108, 67) > 150); assertTrue(at("dotted", 108, 76) < 40)
        val dots = CutStroke("dotted", size = 50).line(body, w, h); assertTrue((0 until w * h).count { dots[it] > 200 } in 200..4000)
        assertTrue(CutStroke("solid", size = 50, opacity = 50).line(body, w, h).max() in 126..129)
    }
    /** Milaan ke frame: `scripts/fx_compare.py stroke`. */
    @Test fun frames() = desk(Timeline(clips = listOf(Clip("x.mp4", duration = 2.0))), w = 390, h = 844) {
        val dir = File("build/shots/stroke").apply { mkdirs() }; val mask = alphaBitmap(w, h, body)
        fun keep(n: String, i: androidx.compose.ui.graphics.ImageBitmap) = File(dir, "$n.png").writeBytes(org.jetbrains.skia.Image.makeFromBitmap(i.asSkiaBitmap()).encodeToData()!!.bytes)
        keep("mask", mask)
        val photo = alphaBitmap(w, h, IntArray(w * h) { 255 }).let { white -> androidx.compose.ui.graphics.ImageBitmap(w, h).also { o -> androidx.compose.ui.graphics.Canvas(o).drawImage(white, androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.graphics.Paint().apply { colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color(0xFF8A4B2D)) }) } }
        for (k in CutStroke.KINDS) for (size in listOf(20, 70)) keep("$k-$size", cutImage(photo, strokedMatte(mask, CutStroke(k, 0x2D8CFF, size, 90)), 0x2D8CFF))
    }
    private val base = Timeline(clips = listOf(Clip("x.mp4", duration = 6.0)), overlays = listOf(Overlay("p.mp4", 0.0, 6.0, total = 9.0, chroma = "cut")))
    @Test fun pickOnCutout() = desk(base, w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(900)
        check("kism dikhein", listOf("Straight", "Solid", "Offset", "Dotted").all { shows(it) }); tap("Solid"); wait(900); save("stroke-solid")
        check("Size aur Opacity", shows("Size") && shows("Opacity")); tap("Dotted"); wait(900); save("stroke-dotted")
        tap("Done"); wait(900); check("sahej", now.overlays[0].chroma == "cut#st:dotted,ffffff,35,100", now.overlays[0].chroma); save("stroke-editor")
        tool("Remove background"); wait(600); tap("None", last = true); wait(200); tap("Done"); wait(300); check("hataya", now.overlays[0].chroma == "cut", now.overlays[0].chroma)
    }
    @Test fun pickOnCustom() = desk(base.copy(overlays = base.overlays.map { it.copy(chroma = "") }), w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(400); tap("Custom"); wait(500)
        drag(180f, 190f, 215f, 300f); wait(900); tap("Stroke"); wait(1500); tap("Offset"); wait(600); save("stroke-custom"); tap("Done"); wait(600)
        check("sahej", now.overlays[0].chroma.let { Cutout.isCustom(it) && Cutout.stroke(it)?.kind == "offset" }, now.overlays[0].chroma)
    }
}
