package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone "More tools": Presets, Curves, Markers, Ducking, Scene cuts, Mixer, Scopes, Edit by text (tasveer build/shots/m12-*.png). */
class PhoneMoreTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), captionStyle = "yellow",
        captions = listOf(Caption(0.5, 2.0, "Hello friends"), Caption(3.0, 5.0, "Welcome to Mumbai")), markers = listOf(2.0),
        voices = listOf(Voice("dhol.mp3", 0.0, 6.0)), shelf = mapOf("dhol.mp3" to "music"))

    /** Main menu ke aakhir ka "More tools". */
    private fun Desk.more() { wheel(300f, 808f, 400f); save("m12-menu"); click(360f, 808f); wait(400) }
    /** Upar ke chips me aage khisko aur `x` par dabao. */
    private fun Desk.chip(x: Float, by: Float = 0f) { if (by > 0) wheel(200f, 531f, by); click(x, 531f); wait(300) }

    @Test fun tour() = desk(t, w = 390, h = 844) {
        more(); click(142f, 600f); save("m12-presets")
        check("preset laga", now.clips[0].preset == "preset:cinematic", now.clips[0])
        chip(119f); save("m12-curves")
        drag(195f, 700f, 195f, 640f); check("curve bana", now.clips[0].grade.isNotEmpty(), now.clips[0].grade)
        chip(207f); save("m12-wheels")
        chip(299f); save("m12-markers")
        chip(330f, 900f); save("m12-text"); chip(230f); save("m12-scopes"); chip(110f); save("m12-mixer")
        click(340f, 484f); check("poori sheet ek Undo", history.past.size == 1, history.past.size)
    }

    @Test fun clipBar() = desk(t, w = 390, h = 844) { click(232f, 743f); wait(400); wheel(300f, 808f, 900f); save("m12-clip-bar") }
}
