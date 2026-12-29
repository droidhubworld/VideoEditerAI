package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Cover: timeline ke shuru ka dabba, pal / photo / text, banana, hatana. */
class PhoneCoverTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none"), Clip("b.mp4", duration = 4.0, motion = "none")), overlays = listOf(Overlay("p.jpg", 4.0, 5.0, width = .4, animIn = "fade")))

    @Test fun pickMoment() = desk(t, w = 390, h = 844) {
        host.folds = true; host.makes = true; check("dabba dikhta hai", shows("Cover")); save("cover-tile"); tap("Cover"); wait(600); save("cover-open"); check("popup", shows("Video frame") && shows("Photo") && shows("Text"))
        val y = near("Video frame", -120f); click(16f + 358f * .7f, place("Drag the strip to pick a moment")!!.top - 62f); wait(400); save("cover-moment"); check("7 second ke paas", shows("0:07.0") || shows("0:06.9"), y)
        check("bante waqt asli timeline wahi", now.clips == t.clips && now.overlays == t.overlays)
        tap("Done"); wait(900); check("bana", now.cover?.image== "/v/a_still_1.jpg", now.cover); check("band", !shows("Video frame")); check("ek undo", history.past.size == 1, history.past.size); check("baaki sab wahi", now.copy(cover = null) == t)
        val part = host.folded!!; check("sahi pal", host.made.last().startsWith("still /v/compound/c1/final.mp4 "), host.made); check("sirf hissa bana", part.totalSeconds < 5.0 && part.voices.isEmpty() && part.cover == null, part.totalSeconds); save("cover-made")
        tap("Cover"); wait(500); tap("Remove cover"); wait(300); check("hata", now.cover == null)
    }
    @Test fun title() = desk(t, w = 390, h = 844) {
        host.folds = true; tap("Cover"); wait(500); tap("Text"); wait(400); tap("Your title"); type("Chhath Puja"); wait(400); save("cover-text"); check("text preview me", now.words.singleOrNull()?.item?.text == "Chhath Puja", now.words)
        val y0 = now.words[0].item.style.y ?: .5; drag(195f, 200f, 195f, 300f); wait(300); save("cover-text-moved"); check("khinch kar neeche", (now.words[0].item.style.y ?: .5) > y0 + .1, now.words[0].item.style.y)
        click(26f, near("Done")); wait(400); check("✕ = sab wapas", now == t, now.words)
    }
    @Test fun part() {
        val long = Timeline(clips = (0 until 4).map { Clip("c$it.mp4", duration = 5.0, transition = if (it > 0) "dissolve" else "") }, overlays = listOf(Overlay("o.mp4", 2.0, 12.0), Overlay("far.jpg", 0.0, 1.0)), words = listOf(TextBlock(TextItem("hi"), 9.0, 4.0)), voices = listOf(Voice("m.mp3", 0.0, 9.0)))
        for (at in listOf(0.0, 1.0, 4.9, 5.0, 10.3, 14.99, 19.99, 25.0)) { val (p, local) = Covers.part(long, at); val real = at.coerceAtMost(19.96)
            assertTrue(local >= 0 && local < p.totalSeconds, "$at $local ${p.totalSeconds}"); assertTrue(p.totalSeconds <= 8.2, "$at ${p.totalSeconds}")
            // us pal par wahi clip, wahi file ka pal
            fun seen(x: Timeline, time: Double) = TimelineModel.sceneAt(x, time).let { i -> x.clips[i].source to TimelineModel.sourceTime(x.clips[i], time - TimelineModel.starts(x)[i]) }
            val a = seen(long, real); val b = seen(p, local); assertEquals(a.first, b.first, "$at"); assertTrue(abs(a.second - b.second) < .02, "$at $a $b")
            assertEquals(long.overlays.filter { it.shows(real) }.map { it.source to real - it.start }.toString().take(8), p.overlays.filter { it.shows(local) }.map { it.source to local - it.start }.toString().take(8)); assertEquals(long.words.any { it.shows(real) }, p.words.any { it.shows(local) }) }
        val c = Cover("", 3.0, "photo.jpg", listOf(TextItem("A"), TextItem("B"))); val d = Covers.dress(long, c, 1.5f)
        assertEquals("photo.jpg", d.overlays.last().source); assertTrue(d.overlays.last().width > 2.6); assertEquals(listOf("A", "B"), d.words.map { it.item.text }); assertEquals(1, Covers.part(d, 3.0).first.overlays.count { it.source == "photo.jpg" })
    }
}
