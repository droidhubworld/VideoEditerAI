package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Yojana 4A.1: chuni cheez ke saare tool ek khuli patti me, koi samooh nahi; doosri cheez chunte hi patti shuru se (V11 bindu 11). */
class PhoneShelfTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)),
        overlays = listOf(Overlay("/v/one.jpg", start = 0.0, duration = 1.0), Overlay("/v/two.jpg", start = 1.2, duration = 1.0)))
    private fun Desk.first(name: String = "Delete") = place(name)?.center?.x?.let { it in 52f..130f } == true
    private fun Desk.far() { wheel(200f, 808f, 90f); check("aage khiski", !first()) }
    private fun Desk.has(kind: String, vararg tools: String) {
        check("$kind: sab bahar", tools.all(::shows), tools.filterNot(::shows))
        check("$kind: samooh nahi", listOf("Edit", "Look", "Sound", "Motion").none(::shows))
    }
    /** Har panne ki tasveer; aakhri tool tak pahuncho. */
    private fun Desk.pages(name: String, last: String) { save("v11-4a-$name-1"); var n = 1
        while (place(last)!!.center.x > scene.constraints.maxWidth - 12f && n < 9) { wheel(200f, 808f, 30f); save("v11-4a-$name-${++n}") }
        check("$name: aakhri tool tak", place(last)!!.center.x < scene.constraints.maxWidth - 12f, n) }

    @Test fun clipToClip() = desk(t.copy(overlays = emptyList()), w = 390, h = 844) {
        click(230f, mainY); check("Delete pehle", first())
        for (x in listOf(320f, 230f)) { far(); click(x, mainY); check("doosri clip: shuru se", first()) }
    }
    @Test fun overlayToOverlay() = desk(t, w = 390, h = 844) {
        val one = place("one")!!.center; val two = place("two")!!.center
        click(one.x, one.y); far(); click(two.x, two.y); check("shuru se", first())
    }
    /** Popup se laut kar patti wahin; usi clip par kaam karte hue bhi. */
    @Test fun staysPut() = desk(t, w = 390, h = 844) {
        click(320f, mainY); tool("Duplicate"); check("copy bani", now.clips.size == 3, now.clips.size); check("patti wahin", !first())
        wheel(200f, 808f, -60f); val at = place("Opacity", last = true)!!.center.x; tool("Opacity"); wait(300); check("popup khula", shows("Apply to all")); click(26f, near("Apply to all", -1f)); wait(500)
        check("popup ke baad wahin", place("Opacity", last = true)?.center?.x?.let { kotlin.math.abs(it - at) < 2 } == true, "$at ${place("Opacity", last = true)?.center?.x}")
    }
    @Test fun photo() = desk(Timeline(clips = listOf(Clip("/v/pic.jpg", duration = 5.0))), w = 390, h = 844) {
        click(232f, mainY); wait(300); has("photo", "Delete", "Animation", "Effects", "Mask", "Crop", "Duplicate", "Presets", "Video scopes"); check("aawaz / raftaar nahi", listOf("Speed", "Volume", "Reverse", "Stabilize").none(::shows))
        pages("photo", "Video scopes")
    }
    @Test fun overlayTools() = desk(t, w = 390, h = 844) {
        place("one")!!.center.let { click(it.x, it.y) }; wait(300)
        has("overlay", "Delete", "Transform", "Animation", "Mask", "Opacity", "Keyframe", "Chroma key", "Blend mode", "To main track", "Arrange layers", "Crop", "Replace", "Duplicate", "Reframe", "Video scopes"); pages("overlay", "Video scopes")
    }
    @Test fun small() = desk(t.copy(overlays = emptyList()), w = 360, h = 640) { click(306f, 540f); wait(300); save("v11-4a-small"); check("Delete", shows("Delete")) }
}
