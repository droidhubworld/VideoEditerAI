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
    private fun Desk.chip(x: Float, by: Float = 0f) { if (by != 0f) wheel(200f, near("Color wheels", -2f), by); click(x, near("Color wheels", -2f)); wait(300) }

    @Test fun tour() = desk(t, w = 390, h = 844) {
        more(); near("Cinematic Vlog").let { y -> click(place("Cinematic Vlog")!!.center.x, y - 30f) }; save("m12-presets")
        check("preset laga", now.clips[0].preset == "preset:cinematic", now.clips[0])
        chip(119f); save("m12-curves")
        drag(195f, near("Done", 180f), 195f, near("Done", 150f)); check("curve bana", now.clips[0].grade.isNotEmpty(), now.clips[0].grade)
        chip(207f); save("m12-wheels")
        chip(299f); save("m12-markers")
        chip(336f, 900f); save("m12-multicam"); chip(232f); save("m12-compound"); chip(126f); save("m12-text"); check("aam soochi me Video scopes nahi", listOf(false, true).none { place("Video scopes", last = it)?.center?.y?.let { y -> y < 700f } == true })
        chip(30f); save("m12-mixer")
        click(340f, near("Done", -3f)); check("poori sheet ek Undo", history.past.size == 1, history.past.size)
    }

    /** Clip ka har tool khuli patti me, isi kram me. `BOX` lines se docs/testing/source/map-mobile.txt ke dabbe. */
    @Test fun clipBar() = desk(t, w = 390, h = 844) {
        click(232f, mainY); wait(400); save("m12-clip-bar")
        val tools = listOf("Delete", "Speed", "Volume", "Animation", "Effects", "Filters", "Adjust", "Mask", "Opacity", "Keyframe", "Transitions",
            "To overlay", "Crop", "Rotate", "Replace", "Remove background", "Titles", "Reverse", "Duplicate", "Freeze frame", "Copy", "Paste", "Rearrange",
            "Audio cleanup", "Voice effects", "Extract audio", "Presets", "Face retouch", "Motion blur", "Stabilize", "Color curves", "Markers", "Scene cuts", "Reframe", "Video scopes")
        check("sab bahar", tools.all(::shows), tools.filterNot(::shows))
        val xs = tools.mapNotNull { place(it, last = true)?.center?.x }; check("kram", xs == xs.sorted(), xs)
        var page = 1
        while (true) {
            save("m12-bar$page"); tools.forEach { n -> place(n, last = true)!!.takeIf { it.center.x in 72f..378f }?.let { println("BOX m12-bar$page | $n | ${it.center.x.toInt()}") } }
            if (place(tools.last())!!.center.x < 378f || page == 9) break
            wheel(200f, 808f, 29f); page++
        }
        check("aakhri tool tak", place(tools.last())!!.center.x < 378f, page)
    }

    /** V11 bindu 8: Video scopes sirf Pro samooh se. */
    @Test fun scopesInPro() = desk(t, w = 390, h = 844) {
        click(232f, mainY); wait(400); tool("Video scopes"); wait(400); save("m12-scopes")
        check("khula", shows("More tools") && shows("Histogram"))
    }
}
