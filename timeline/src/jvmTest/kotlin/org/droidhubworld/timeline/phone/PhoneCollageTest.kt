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

    /** Taiyar grid: 30, sab alag, khaane ek doosre par nahi aur poora grid bharte hain. */
    @Test fun gridsFill() {
        assertEquals(30, Collage.GRIDS.size); assertEquals(30, Collage.GRIDS.distinct().size); assertEquals((2..9).toSet(), Collage.GRIDS.map { it.size }.toSet())
        for ((i, c) in Collage.GRIDS.withIndex()) { assertEquals(1.0, c.sumOf { it.w * it.h }, 1e-6, "$i")
            for (a in c.indices) for (b in 0 until a) assertTrue(c[a].x + c[a].w <= c[b].x + 1e-6 || c[b].x + c[b].w <= c[a].x + 1e-6 || c[a].y + c[a].h <= c[b].y + 1e-6 || c[b].y + c[b].h <= c[a].y + 1e-6, "$i") }
    }

    /** Khali block chhod kar bhi: bhare hue apne hi block me, pehla bhara main par. */
    @Test fun someBlocksEmpty() {
        val grid = Collage.GRIDS.first { it.size == 5 }; val boxes = Collage.boxes("9:16", grid, "", .01)
        val (t, i) = Collage.put(Timeline(), listOf(null, piece(1), null, null, piece(4)), grid, "", .01, 0.0)!!
        assertEquals("1.mp4", t.clips[i].source); assertEquals(listOf("4.mp4"), t.overlays.map { it.source }); assertEquals(boxes[4].x + boxes[4].w / 2, t.overlays[0].x, 1e-6)
        assertNull(Collage.put(Timeline(), List(5) { null }, grid, "", .01, 0.0))
    }

    /** Chooser ka jawab: 2 bhare the, teesra dabaya; pehle do wahin, naye khali me; ek badla to usi ki jagah. */
    @Test fun answerGoesToBlocks() {
        fun go(had: List<String?>, size: Int, tapped: Int, vararg answer: String) = Collage.settle(had, size, tapped, answer.toList()) { a, b -> a == b }
        assertEquals(listOf("a", "b", "c", "d", "e"), go(listOf("a", "b", null, null, null), 5, 2, "a", "b", "c", "d", "e"))
        assertEquals(listOf("a", null, null, "c"), go(listOf("a", null, null, null), 4, 3, "a", "c"))   // dabaya hua block pehle
        assertEquals(listOf("x", "b", null), go(listOf("a", "b", null), 3, 0, "x", "b"))                // "a" ki jagah "x"
        assertEquals(listOf("a", null, "z"), go(listOf("a", "b", "z"), 2, 1, "a"))                     // grid ke baahar bacha hua waisa hi
    }

    private val album = List(6) { Clip("n$it.jpg", duration = 3.0, motion = "none") }

    /** Template -> khali grid -> block dabao -> phone se kai ek saath -> phir pehle se chune hue. */
    @Test fun templateThenBlocks() = desk(Timeline(clips = listOf(Clip("a.jpg", duration = 5.0, motion = "none"))), w = 390, h = 844) {
        host.fromPhone = album.take(2); tool("Collage"); wait(400); save("collage-templates"); check("template dikhe", shows("Templates") && shows("6+")); check("abhi kuchh nahi bana", now.clips.size == 1 && now.overlays.isEmpty(), now)
        tap("5"); wait(200); click(43f, near("6+", 60f)); wait(400); save("collage-empty"); check("paanch khali block", count("＋") == 5, count("＋"))
        tap("＋"); wait(500); save("collage-chooser"); check("poora parda chooser", shows("Choose photos and videos") && shows("Used in this project")); check("ginti", shows("0 / 5"))
        tap("＋  From phone"); wait(500); check("do aaye aur chune", shows("2 / 5")); save("collage-picked"); tap("Done", last = true); wait(600)
        check("do block bhare", pieces() == listOf("n0.jpg", "n1.jpg"), pieces()); check("teen khali", count("＋") == 3, count("＋")); save("collage-two")
        host.fromPhone = album.drop(2).take(4); tap("＋"); wait(500); check("pehle do chune hue", shows("2 / 5")); tap("＋  From phone"); wait(500); check("had paanch", shows("5 / 5") && host.said.isNotEmpty()); tap("Done", last = true); wait(600)
        check("paancho bhare", pieces().size == 5, pieces()); check("khali koi nahi", count("＋") == 0, count("＋")); save("collage-full")
        tap("Shape"); tap("1:1"); wait(300); save("collage-square"); tap("Done"); wait(300); check("ek undo", history.past.size == 1, history.past.size); check("purani clip rahi", now.clips.any { it.source == "a.jpg" }, now.clips.map { it.source })
    }

    /** Khali project me Collage se hi shuru: project me media nahi, isliye seedha phone ka picker. */
    @Test fun fromNothing() = desk(Timeline(), w = 390, h = 844) {
        host.fromPhone = album; tool("Collage"); wait(400); click(43f, near("6+", 60f)); wait(400); save("collage-nothing"); check("do block, upar kuchh nahi", count("＋") == 2 && !shows("Add a video or photo here"), count("＋"))
        click(195f, 120f); wait(700); check("do hi lagi", now.clips.size == 1 && now.overlays.size == 1, now); save("collage-nothing-full"); tap("Done"); wait(300); check("bana raha", now.clips.size == 1 && now.overlays.size == 1, now)
    }

    /** Chooser Cancel aur Collage ✕: timeline jaisi thi. */
    @Test fun cancelKeeps() { val t = Timeline(clips = listOf(Clip("a.jpg", duration = 5.0, motion = "none"))); desk(t, w = 390, h = 844) {
        tool("Collage"); wait(400); click(43f, near("6+", 60f)); wait(400); tap("＋"); wait(400); tap("Cancel"); wait(300); check("kuchh nahi", now.clips == t.clips, now.clips); click(26f, near("Done")); wait(300); check("✕", now == t, now) } }

    /** Home se: chuni hui cheezein usi ginti ke grid me. */
    @Test fun fromHome() {
        StartPanel.ask(StartPanel.COLLAGE)
        desk(Timeline(clips = List(4) { Clip("$it.mp4", duration = 5.0 + it, motion = "none") }), w = 390, h = 844) {
            wait(500); save("v11-collage"); check("chaar khaane", now.clips.size == 1 && now.overlays.size == 3, now)
            tap("Shape"); tap("1:1"); wait(300); check("naam dabane par bhi", abs(now.overlays[0].y - .36) < .02, now.overlays[0]); save("v11-collage-shape")
            tap("Spacing"); save("v11-collage-gap"); tap("⇄ Swap"); check("adla-badli", now.clips[0].source == "1.mp4", now.clips[0].source)
            tap("Done"); wait(200); check("ek undo", history.past.size == 1 && now.overlays.size == 3, history.past.size); save("v11-collage-done")
        }
    }

    /** Clip jodna: project ki media wahi se, phone khole bina. */
    @Test fun projectMediaInEveryPicker() = desk(Timeline(clips = listOf(Clip("a.jpg", duration = 3.0, motion = "none"), Clip("b.mp4", duration = 4.0)), overlays = listOf(Overlay("sticker:fire", 0.0, 2.0), Overlay("o.png", 0.0, 2.0))), w = 390, h = 844) {
        tap("Add"); wait(500); save("chooser-add"); check("chooser khula", shows("Used in this project")); check("sticker nahi, teen cheezein", org.droidhubworld.timeline.ui.mobile.usedMedia(now) == listOf("a.jpg", "b.mp4", "o.png"))
        click(70f, near("Used in this project") + 60f); wait(200); check("ek chuna", shows("1")); tap("Done", last = true); wait(500); check("jud gaya", now.clips.size == 3 && now.clips.last().source == "a.jpg", now.clips.map { it.source })
    }

    /** Kaali, safed aur apne rang ki clip: ＋ Add se main track par, aam clip ki tarah. */
    @Test fun colorClips() = desk(Timeline(clips = listOf(Clip("a.jpg", duration = 3.0, motion = "none"))), w = 390, h = 844) {
        tap("Add"); wait(500); check("rang ke dabbe", shows("Black") && shows("White") && shows("＋ Your colour")); save("chooser-colour")
        val black = place("Black")!!.center; click(black.x, black.y - 34f); wait(200); val white = place("White")!!.center; click(white.x, white.y - 34f); wait(200); tap("＋ Your colour"); wait(300); save("chooser-mix")
        tap("Add", last = true); wait(300); save("chooser-colour-picked"); tap("Done", last = true); wait(600)
        val made = now.clips.drop(1).map { ColorClip.hex(it.source) }; check("teen clip, isi kram me", made.size == 3 && made[0] == "#000000" && made[1] == "#FFFFFF" && made[2] != null, now.clips.map { it.source })
        check("3 second, ek undo", now.clips.drop(1).all { it.duration == 3.0 } && history.past.size == 1, now.clips); check("photo jaisi hi", now.clips[1].source.endsWith("-916.png"), now.clips[1].source)
        check("project ki media me nahi", org.droidhubworld.timeline.ui.mobile.usedMedia(now) == listOf("a.jpg")); save("chooser-colour-done")
        kotlin.test.assertEquals("color-1A2B3C-169.png", ColorClip.file("#1a2b3c", "16:9")); kotlin.test.assertEquals("#1A2B3C", ColorClip.hex("/x/color-1A2B3C-169.png")); assertNull(ColorClip.hex("color.png"))
    }

    /** Pehle block (main clip) ki animation usi block me: `Framing.box` theek wahi jagah de jahan block hai. */
    @Test fun animationStaysInTheBlock() {
        for (grid in Collage.GRIDS) for (shape in listOf(16f / 9, 9f / 16, 1f)) {
            val (t, i) = Collage.put(Timeline(), List(grid.size) { piece(it, shape) }, grid, "", .01, 0.0)!!; val want = Collage.boxes("9:16", grid, "", .01)[0]; val box = Framing.box(t.clips[i], shape, 1080f, 1920f)!!
            for ((a, b) in listOf(want.x to box.x, want.y to box.y, want.w to box.w, want.h to box.h)) assertEquals(a, b, .012, "$grid $shape")
        }
        assertNull(Framing.box(Clip("a.jpg"), 1f, 1080f, 1920f)); assertNull(Framing.box(Clip("a.jpg", rotate = 90, zoom = .5), 1f, 1080f, 1920f))
    }

    /** Chooser khula chhod kar project band: agla project saaf khule. */
    @Test fun closedWithTheProject() { val t = Timeline(clips = listOf(Clip("a.jpg", duration = 3.0, motion = "none")))
        desk(t, w = 390, h = 844) { tap("Add"); wait(400); check("khula", shows("Used in this project")) }
        desk(t, w = 390, h = 844) { wait(300); check("agle me nahi", !shows("Used in this project")) } }

    private fun org.droidhubworld.timeline.desk.Desk.pieces() = (now.clips.filter { it.source.startsWith("n") }.map { it.source } + now.overlays.map { it.source })
}
