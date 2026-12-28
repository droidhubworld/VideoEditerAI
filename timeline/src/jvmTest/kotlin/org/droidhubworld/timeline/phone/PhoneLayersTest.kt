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
    @Test fun alone() = desk(three.copy(overlays = three.overlays.take(1)), w = 390, h = 844) { place("one")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(400); check("batao", place("To front") == null) }
}
