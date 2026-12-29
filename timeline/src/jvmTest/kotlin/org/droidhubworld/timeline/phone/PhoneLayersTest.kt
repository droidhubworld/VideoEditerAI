package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Patti ke "To overlay" / "To main track" aur Arrange layers. */
class PhoneLayersTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)))
    private val three = t.copy(overlays = listOf(Overlay("/v/one.jpg", 0.0, 3.0), Overlay("/v/two.jpg", 0.0, 3.0, x = .6, y = .55, lane = 1)))

    @Test fun thereAndBack() = desk(t, w = 390, h = 844) {
        click(230f, mainY); wait(300); tool("To overlay"); wait(600); save("v11-swap-over")
        check("overlay bana", now.clips.size == 1 && now.overlays.singleOrNull()?.source == "a.mp4", now.clips.size to now.overlays)
        check("overlay chuni", shows("To main track")); check("ek Undo", history.past.size == 1)
        tool("To main track"); wait(600); save("v11-swap-main")
        check("wapas main", now.clips.map { it.source } == listOf("a.mp4", "b.mp4") && now.overlays.isEmpty(), now.clips.map { it.source }); check("clip chuni", shows("To overlay"))
    }
    @Test fun lastClipStays() = desk(t.copy(clips = t.clips.take(1)), w = 390, h = 844) { click(230f, mainY); wait(300); tool("To overlay"); wait(500); check("main khali nahi hota", now.clips.size == 1 && host.said.isNotEmpty(), host.said) }
    @Test fun arrange() { for ((w, h) in listOf(390 to 844, 360 to 640)) desk(three, w = w, h = h) {
        place("one")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(400); save("v11-arrange-$w")
        tap("To front"); check("aage", Layers.shown(now, .5) == listOf(0, 1), now.overlays.map { it.lane }); check("samay wahi", now.overlays.map { it.start } == listOf(0.0, 0.0))
        tap("Backward"); check("peeche", Layers.shown(now, .5) == listOf(1, 0), now.overlays.map { it.lane })
    } }
    /** User ki photo (29 disambar): seedhi jaisi 9 pattiyan, alag samay par shuru. Koi bhi chuno, saari dikhein; qataar khiske; button ke naam poore. */
    @Test fun arrangeShowsAll() = desk(t.copy(clips = t.clips.take(1), overlays = (0 until 9).map { Overlay("p$it.jpg", it * .3, 2.7 - it * .3, width = .4, lane = it) }), w = 423, h = 900) {
        fun tiles() = (1..9).filter { shows("$it") }
        place("p0")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(600); save("v11-arrange-all")
        check("pehli chuni: saari 9", tiles() == (1..9).toList(), tiles()); check("sirf pal wali nahi", Layers.shown(now, .05).size == 1)
        check("chuni samne", place("p0.jpg")!!.center.x in 60f..363f, place("p0.jpg")); for (n in listOf("Forward", "Backward", "To front", "To back")) check("$n poora", place(n)!!.let { it.height >= 11f && it.bottom < 896f }, place(n))
        val was = place("p4.jpg")!!.left; wheel(210f, place("p0.jpg")!!.top - 30f, -16f); wait(200); check("khiski", place("p4.jpg")!!.left > was + 20f, "$was ${place("p4.jpg")}"); save("v11-arrange-swiped")
        tap("To front"); wait(500); check("sabse aage", Layers.all(now).first() == 0, Layers.all(now)); check("samne aayi", place("p0.jpg")!!.center.x in 60f..363f, place("p0.jpg")); check("ab bhi 9", tiles().size == 9)
        tap("Backward"); wait(300); check("ek peeche", Layers.all(now).take(2) == listOf(8, 0), Layers.all(now)); save("v11-arrange-front")
    }
    /** User ka video (21.19.52): Graphs se kaali ki hui layer peeche ho to dhaki rahti hai, "To front" karte hi preview me kaali dikhe. Patti par layer ka number. */
    @Test fun frontShowsInPreview() = desk(t.copy(clips = t.clips.take(1), overlays = listOf(
        Overlay("girl.jpg", 0.0, 3.0, width = .6, lane = 0, place = "0.0,0.0,180.0,0,0", grade = Grade().withCurve(0, listOf(Dot(0.0, 0.0), Dot(1.0, 0.0))).write()),
        Overlay("strip.jpg", 0.0, 3.0, width = .6, lane = 1, animIn = "a_zoompulse", place = "0.0,0.0,180.0,0,0", mask = "rectangle:0.5,0.5,1.2,0.8,0.0,0.0,0"))), w = 390, h = 844) {
        fun middle(): Int { val c = org.jetbrains.skia.Bitmap.makeFromImage(scene.render(ns)).getColor(195, 232); return (c shr 16 and 255) + (c shr 8 and 255) + (c and 255) }
        val before = middle(); check("peeche: dhaki hui", before > 150, before); check("number 1 aur 2", shows("1") && shows("2")); val y1 = place("1")!!.center.y; check("1 = strip", kotlin.math.abs(y1 - place("strip")!!.center.y) < 8f, y1)
        place("girl")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(400); tap("To front"); wait(400); save("v11-front-dark"); check("aage: kaali", middle() < 40, middle())
        tap("Done"); wait(300); save("v11-layer-number"); check("ab 1 = girl", kotlin.math.abs(place("1")!!.center.y - place("girl \u00b7 3.0s")!!.center.y) < 8f, place("1"))
    }
    @Test fun alone() = desk(three.copy(overlays = three.overlays.take(1)), w = 390, h = 844) { place("one")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(400); check("batao", place("To front") == null) }
}
