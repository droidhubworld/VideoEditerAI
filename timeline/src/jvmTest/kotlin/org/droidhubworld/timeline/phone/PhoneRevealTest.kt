package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.animationName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Khulne wali animation (Step by step, Eye open...). */
class PhoneRevealTest {
    @Test fun closedThenOpen() = Reveal.IDS.forEach { id ->
        val t = listOf(0f, .5f, 1f).map { p -> Reveal.alphas(listOf(id to p)).average() / 255 }
        assertTrue(t[0] < .02 && t[1] in .15..0.9 && t[2] > .995, "$id $t")
        assertEquals(AnimPose(), ClipAnim.pose(id, id, .1, 5.0), id)
    }
    @Test fun namesInOrder() { val s = EditorLabels(); assertEquals("Step by step", animationName(s, "stepstrip")); assertEquals("Door open", animationName(s, "dooropen")); assertEquals("Swirl", animationName(s, ClipAnim.COMBO.last())) }
    @Test fun fullyOpenInTheMiddle() { assertTrue(Reveal.at("stepstrip", "eyeopen", 2.0, 5.0, 1.0).isEmpty()); assertEquals(1, Reveal.at("stepstrip", "eyeopen", 4.5, 5.0, 1.0).size) }
    @Test fun pickAndSee() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0)), overlays = listOf(Overlay("p.jpg", 0.0, 6.0, width = .5, animIn = "eyeopen", animSeconds = 3.0))), w = 390, h = 844) {
        click(320f, mainY); wait(200); tool("Animation"); wait(500); save("reveal-tiles")
        repeat(2) { wheel(200f, near("Done", 70f), 16f) }; wait(300); save("reveal-tiles"); tap("Step by step"); wait(300)
        check("pehli baar 1.5 second", now.clips[0].animSeconds == 1.5, now.clips[0].animSeconds)
        tap("Duration"); wait(300); save("reveal-time"); tap("Done"); wait(300)
        check("laga", now.clips[0].animIn == "stepstrip", now.clips[0].animIn)
    }
    @Test fun draw() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, animIn = "stepstrip", animSeconds = 3.0)), overlays = listOf(Overlay("p.jpg", 0.0, 6.0, width = .5, animIn = "eyeopen", animSeconds = 3.0))), w = 390, h = 844) {
        click(25f, 498f); wait(1500); save("reveal-play")
    }

    /** Naye transition ke frame `build/shots/joins/<id>-<p>.png` (purana neela, naya narangi): `scripts/fx_compare.py joins`. */
    @Test fun joinFrames() {
        val dir = java.io.File("build/shots/joins").apply { mkdirs() }; val w = 270f; val h = 480f
        for (id in Transitions.MORE) for (p in listOf(.2f, .45f, .6f, .8f)) {
            val pose = Transitions.pose(id, p); val s = org.jetbrains.skia.Surface.makeRasterN32Premul(270, 480); val c = s.canvas; c.clear(0xFFE08030.toInt())
            c.save(); Transitions.regions(pose, w, h)?.let { parts -> c.clipPath(org.jetbrains.skia.PathBuilder().apply { parts.forEach { xy -> moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); closePath() } }.detach()) }
            c.translate(pose.shiftX * w + w / 2, pose.shiftY * h + h / 2); c.scale(pose.scale, pose.scale)
            c.drawRect(org.jetbrains.skia.Rect.makeLTRB(-w / 2, -h / 2, w / 2, h / 2), org.jetbrains.skia.Paint().apply { color = 0x3050B0; alpha = (pose.alpha.coerceIn(0f, 1f) * 255).toInt() }); c.restore()
            if (pose.cover > 0) c.drawRect(org.jetbrains.skia.Rect.makeWH(w, h), org.jetbrains.skia.Paint().apply { color = 0xFFFFFF; alpha = (pose.cover * 255).toInt() })
            java.io.File(dir, "$id-$p.png").writeBytes(s.makeImageSnapshot().encodeToData()!!.bytes)
        }
    }
}
