package org.droidhubworld.timeline.phone

import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.StartPanel
import kotlin.math.abs
import kotlin.test.*

class PhoneLooksTest {
    private fun photos(n: Int, shape: Float = 9f / 16) = List(n) { Collage.Piece(Clip("$it.jpg", duration = 3.0, motion = "in"), shape) }
    private fun videos(n: Int, seconds: Double = 8.0) = List(n) { Collage.Piece(Clip("$it.mp4", start = 1.0, duration = seconds), 16f / 9) }

    /** Tukde kataav par theek khatm hote hain aur wahi tasveer dikhate hain jo agli clip hai; koi overlay video ke baahar nahi. */
    @Test fun piecesEndAtTheCut() {
        for (look in Looks.ALL.filter { !it.person || it.id == "cutin" }) for (p in listOf(photos(4), photos(3, 16f / 9), videos(4), videos(3, 2.0), photos(1), videos(1))) {
            val t = Looks.build(look.id, p, "Shabd"); val starts = TimelineModel.starts(t)
            assertEquals(p.size, t.clips.size, look.id); assertTrue(t.clips.all { it.duration >= TimelineModel.MIN }, look.id)
            for (o in t.overlays) {
                val k = t.clips.indexOfFirst { it.source == o.source }
                assertEquals(starts[k], o.start + o.duration, .003, look.id); assertTrue(o.start >= starts[k - 1] - .002 && o.volume == 0.0, look.id)
                // video: tukda jahan rukta hai main clip wahin se chalti hai
                if (!Cutout.isPhoto(o.source) && o.from > 0) assertEquals(t.clips[k].start, o.from + o.duration, .01, look.id)
            }
            assertTrue(t.fx.all { it.id in FxTrack.IDS && it.start >= 0 && it.start < t.totalSeconds }, look.id)
            assertTrue(t.clips.all { it.transition in Transitions.IDS + Transitions.MORE }, look.id); if (look.id != "write") assertEquals(listOf("Shabd"), t.words.map { it.item.text }); assertTrue(TextLook.parse(t.words[0].item.look).placed, look.id)
        }
    }

    /** Overlay aur main clip ek hi jagah: warna kataav par tasveer kood jayegi. */
    @Test fun noJumpAtTheCut() {
        for (shape in listOf(9f / 16, 16f / 9, 1f)) for (id in listOf("shards", "bands", "bars")) {
            val t = Looks.build(id, photos(2, shape)); val a = Framing.spot(t.overlays[0], shape, 1080f, 1920f); val b = Framing.spot(t.clips[1], shape, 1080f, 1920f)
            for ((x, y) in listOf(a.cx to b.cx, a.cy to b.cy, a.w to b.w, a.h to b.h)) assertTrue(abs(x - y) < 2f, "$id $shape $a $b")
        }
    }

    /** Tukde frame me usi jagah, tasveer chaudi ho ya khadi (mask poori tasveer par ginta hai). */
    @Test fun piecesSitOnTheFrame() {
        for (id in listOf("strips", "bands", "blocks", "bride", "bars")) {
            fun corners(shape: Float) = Looks.build(id, photos(2, shape)).overlays.flatMap { o -> val s = Framing.spot(o, shape, 1080f, 1920f)
                MaskKeys.at(o.mask, .5)!!.points(shape.toDouble(), 1.0).map { (x, y) -> s.point(x / shape, y) } }
            val straight = corners(9f / 16)
            for (shape in listOf(16f / 9, 1f)) corners(shape).zip(straight).forEach { (a, b) -> if (id != "bars") assertTrue(abs(a.first - b.first) < 3f, "$id $shape $a $b"); assertTrue(abs(a.second - b.second) < 3f, "$id $shape $a $b") }
        }
    }

    /** Video ke tukde kam: har ek alag decoder hai. */
    @Test fun fewDecoders() { for (look in Looks.ALL) { val t = Looks.build(look.id, videos(3)); val most = (0..(t.totalSeconds * 10).toInt()).maxOf { s -> t.overlays.count { it.shows(s / 10.0) } }; assertTrue(most <= 4, "${look.id} $most") } }

    @Test fun whiteIsWhite() { val m = Filters.look(Filters.WHITE)!!; assertTrue(m.toList().isNotEmpty()); assertFalse(Filters.WHITE in Filters.ALL) }

    /** Gallery ke card: har roop paanch pal par (dekhne ke liye; khali card na ho). */
    @Test fun cards() {
        val scene = androidx.compose.ui.ImageComposeScene(24 * 100, 7 * 126, androidx.compose.ui.unit.Density(1f)) {
            androidx.compose.foundation.layout.Row { for (l in Looks.ALL) androidx.compose.foundation.layout.Column { for (at in listOf(.3, .7, 1.2, 1.7, 2.3, 3.2, 4.6))
                org.droidhubworld.timeline.ui.LookArt(l.id, if (l.id == "bars") "Cinematic" else if (l.id in setOf("behind", "hero", "lyrics", "wordbehind")) "Love/Life/Smile" else "", androidx.compose.ui.Modifier.size(100.dp, 126.dp).padding(2.dp), at) } }
        }
        val out = java.io.File("build/shots").also { it.mkdirs() }
        out.resolve("look-cards.png").writeBytes(scene.render().encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes); scene.close()
    }

    /** Insaan wale: koi overlay video se baahar nahi, kata hua main ke theek upar, ek patti par do cheez ek saath nahi, file se lambi nahi. */
    @Test fun people() {
        for (look in Looks.ALL.filter { it.person && it.id != "cutin" }) for (p in listOf(photos(4), photos(2, 16f / 9), photos(1), videos(3), videos(2, 1.5), photos(6))) {
            val t = Looks.build(look.id, p, "Ek/Do/Teen"); val total = t.totalSeconds; val name = "${look.id} ${p.size}"
            assertTrue(t.clips.isNotEmpty() && t.clips.all { it.duration >= TimelineModel.MIN }, name); assertTrue(t.overlays.any { Cutout.on(it.chroma) }, name)
            for (o in t.overlays) { assertTrue(o.start >= 0 && o.start + o.duration <= total + .003 && o.duration > .1, "$name $o"); if (!Cutout.isPhoto(o.source)) assertTrue(o.duration <= p[0].clip.duration + .003, "$name lambi") }
            for ((lane, l) in t.overlays.groupBy { it.lane }) l.sortedBy { it.start }.zipWithNext { a, b -> assertTrue(a.start + a.duration <= b.start + .003, "$name patti $lane") }
            assertTrue(t.words.all { it.start + it.duration <= total + .003 }, name); assertTrue(t.fx.all { it.id in FxTrack.IDS }, name)
            // poore frame wala kata hua: us pal ki main tasveer par theek baitha
            for (o in t.overlays.filter { Cutout.on(it.chroma) && it.width == 1.0 && it.x == .5 && it.y == .5 }) { val c = t.clips[TimelineModel.sceneAt(t, o.start + .01)]; if (c.source != o.source) continue
                val shape = p.first { it.clip.source == o.source }.shape; val a = Framing.spot(o, shape, 1080f, 1920f); val b = Framing.spot(c, shape, 1080f, 1920f); assertTrue(abs(a.cx - b.cx) < 2 && abs(a.w - b.w) < 2 && abs(a.h - b.h) < 2, "$name $a $b") }
        }
    }

    /** "Apna naam likhein": Draw khula, "andar video" chalu. */
    @Test fun writeOpensDraw() { StartPanel.ask(StartPanel.LOOK + "write|"); desk(Timeline(clips = List(2) { Clip("$it.jpg", duration = 3.0, motion = "none") }), w = 390, h = 844) {
        wait(600); save("look-write"); check("Draw khula", shows("Basic") && shows("Pattern")); check("clips wahi", now.clips.size == 2 && now.overlays.isEmpty(), now) } }

    /** Lamba shabd kinare se na kate. */
    @Test fun longWordsFit() { for (id in listOf("behind", "hero", "lyrics", "wordbehind")) for (w in Looks.build(id, photos(3), "Always/Zindagi/Congratulations").words) {
        val l = TextLook.parse(w.item.look); val half = w.item.text.length * w.item.size * .44 / 1080 / 2; assertTrue(l.x!! - half >= 0 && l.x!! + half <= 1 && w.item.size >= 60, "$id ${w.item.text} ${w.item.size} ${l.x}") } }

    /** Kataav par kaali jhalak nahi: agli photo abhi se taiyar, uske baad wali abhi nahi. */
    @Test fun nextPhotoIsReady() = desk(Timeline(clips = List(3) { Clip("ready$it.jpg", duration = 3.0, motion = "none") }), w = 390, h = 844) {
        wait(500); check("agli taiyar", "ready1.jpg" in host.asked && "ready2.jpg" !in host.asked, host.asked.toList())
    }

    /** Home se: editor khulte hi saja hua, Undo par saadi clips. */
    @Test fun fromHome() {
        for (id in listOf("shards", "strips", "bars")) {
            StartPanel.ask(StartPanel.LOOK + id + "|" + if (id == "bars") "Cinematic" else "")
            desk(Timeline(clips = List(3) { Clip("$it.jpg", duration = 3.0, motion = "none") }), w = 390, h = 844) {
                wait(500); check("$id saja", now.overlays.isNotEmpty() && now.clips.size == 3, now.overlays.size); check("$id shabd", now.words.size == if (id == "bars") 1 else 0, now.words); save("look-$id")
                check("$id ek undo", history.past.size == 1, history.past.size)
            }
        }
    }
}
