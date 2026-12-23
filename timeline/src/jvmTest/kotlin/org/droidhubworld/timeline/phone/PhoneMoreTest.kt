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
    private fun Desk.chip(x: Float, by: Float = 0f) { if (by != 0f) wheel(200f, 531f, by); click(x, 531f); wait(300) }

    @Test fun tour() = desk(t, w = 390, h = 844) {
        more(); click(142f, 600f); save("m12-presets")
        check("preset laga", now.clips[0].preset == "preset:cinematic", now.clips[0])
        chip(119f); save("m12-curves")
        drag(195f, 700f, 195f, 640f); check("curve bana", now.clips[0].grade.isNotEmpty(), now.clips[0].grade)
        chip(207f); save("m12-wheels")
        chip(299f); save("m12-markers")
        chip(336f, 900f); save("m12-multicam"); chip(232f); save("m12-compound"); chip(126f); save("m12-text"); chip(30f); save("m12-scopes"); chip(70f, -11f); save("m12-mixer")
        click(340f, 484f); check("poori sheet ek Undo", history.past.size == 1, history.past.size)
    }

    /** Clip ka har tool apne samooh me; ‹ se wapas, chunav badla to phir samooh. */
    @Test fun clipGroups() = desk(t, w = 390, h = 844) {
        click(232f, 743f); wait(400); save("m12-clip-bar")
        val want = mapOf(
            "Edit" to listOf("Speed", "Crop", "Rotate", "Replace", "Duplicate", "Titles", "Reverse", "Rearrange", "Freeze frame", "Copy", "Paste"),
            "Look" to listOf("Filters", "Adjust", "Effects", "Transitions", "Presets", "Face retouch", "Remove background", "Opacity", "Mask"),
            "Sound" to listOf("Volume", "Audio cleanup", "Voice effects", "Extract audio"),
            "Motion" to listOf("Animation", "Keyframe", "Stabilize", "Motion blur"),
            "Pro" to listOf("Color curves", "Markers", "Scene cuts", "Reframe"),
        )
        check("bahar", listOf("Split", "Delete").all(::shows) && want.keys.all(::shows))
        for ((group, tools) in want) {
            tap(group); save("m12-group-${group.lowercase()}")
            check(group, tools.all(::shows) && !shows("Delete"), tools.filterNot(::shows))
            // testing guide ke naqshe ke liye chhupe tool bhi dikhein; `BOX` lines se docs/testing/source/map-mobile.txt ke dabbe
            fun boxes(page: String) = tools.forEach { n -> place(n)!!.takeIf { it.center.x in 72f..378f }?.let { println("BOX m12-group-${group.lowercase()}$page | $n | ${it.center.x.toInt()}") } }
            boxes(""); var page = 1
            while (place(tools.last())!!.center.x > 378f && page < 5) { wheel(200f, 808f, 27f); save("m12-group-${group.lowercase()}${++page}"); boxes("$page") }
            check("$group: aakhri tool tak", place(tools.last())!!.center.x < 378f)
            click(30f, 808f); check("$group se wapas", shows("Delete"))
        }
        tap("Look"); click(300f, 580f); wait(200); click(232f, 743f); wait(200)
        check("samooh", shows("Delete"))
    }
}
