package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phase 1: timeline ke shortcut, taale, chipakna, media khinchna. */
class TimelineDeskTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 4.0), Clip(source = "b.mp4", duration = 3.0)),
        overlays = listOf(Overlay("logo.png", start = 1.0, duration = 3.0)), voices = listOf(Voice("song.mp3", 0.0, 4.0, total = 6.0)))

    @Test fun keys() = desk(base, DeskOs.MAC, 1100, 740) {
        click(341f, 482f)                                   // ruler: 2.0 s
        press(Key.M); check("M marker 2s", now.markers.size == 1 && kotlin.math.abs(now.markers[0] - 2.0) < 0.05, now.markers)
        press(Key.C); check("C split", now.clips.size == 3, now.clips.map { it.duration })
        press(Key.Z, meta = true); check("cmd Z", now.clips.size == 2, now.clips.size)
        press(Key.Z, shift = true, meta = true); check("cmd shift Z", now.clips.size == 3, now.clips.size)
        press(Key.Z, meta = true)
        press(Key.M); check("M again removes", now.markers.isEmpty(), now.markers)
        press(Key.M)
        click(600f, 588f); press(Key.Delete); check("Del clip", now.clips.size == 1, now.clips.map { it.source })
        press(Key.Z, meta = true)
        // khoj me likhte waqt shortcut nahi
        click(190f, 140f); val before = now
        press(Key.C); press(Key.Delete); press(Key.M); check("typing: no shortcut", now == before, now.markers)
        save("p1-search")
        click(700f, 720f); press(Key.M); check("after click outside", now != before, now.markers)
    }

    @Test fun locks() = desk(base, DeskOs.MAC, 1100, 740) {
        click(178f, 541f); check("overlay lock", now.overlays[0].locked, now.overlays[0].locked)
        drag(376f, 541f, 446f, 541f); check("locked overlay stays", now.overlays[0].start == 1.0, now.overlays[0].start)
        click(178f, 588f); check("video lock", now.videoLocked, now.videoLocked)
        drag(246f, 588f, 506f, 588f); check("locked video order", now.clips[0].source == "a.mp4", now.clips.map { it.source })
        click(341f, 482f); val clips = now.clips
        press(Key.C); check("locked split blocked + message", now.clips == clips && host.said.any { "locked" in it }, host.said)
        click(154f, 588f); check("mute works when locked", now.clips.all { it.volume == 0.0 }, now.clips.map { it.volume })
        save("p1-locked")
        click(178f, 588f); click(178f, 541f); check("unlock", !now.videoLocked && !now.overlays[0].locked, "")
        press(Key.C); check("split after unlock", now.clips.size == 3, now.clips.size)
        click(178f, 702f); drag(346f, 702f, 416f, 702f); check("locked music stays", now.voices[0].locked && now.voices[0].start == 0.0, now.voices[0].start)
    }

    @Test fun snapping() = desk(base.copy(markers = listOf(2.5), overlays = listOf(Overlay("logo.png", start = 1.0, duration = 1.0))), DeskOs.MAC, 1100, 740) {
        drag(316f, 541f, 417f, 541f); check("overlay snaps to marker 2.5", now.overlays[0].start == 2.5, now.overlays[0].start)
        press(Key.Z, meta = true); press(Key.S)
        drag(316f, 541f, 417f, 541f); check("snap off: free", now.overlays[0].start == 2.4, now.overlays[0].start)
    }

    @Test fun media() = desk(base, DeskOs.MAC, 1100, 740) {
        drag(280f, 190f, 480f, 588f); check("tile b dropped between", now.clips.size == 3 && now.clips[1].source == "b.mp4", now.clips.map { it.source + it.duration })
        save("p1-media")
        click(299f, 97f); settle(); save("p1-overlay")
        move(136f, 450f); settle(20); save("p1-tip")
    }

    @Test fun empty() = desk(Timeline(format = "16:9"), DeskOs.MAC, 1100, 740) { save("p1-empty"); press(Key.C); press(Key.M); press(Key.Spacebar); check("empty keys safe", now.clips.isEmpty() && now.markers.isEmpty(), "") }

    @Test fun mouse() = desk(base, DeskOs.MAC, 1100, 740) {
        fun one(v: Double) = TimelineModel.round1(v)
        drag(376f, 541f, 446f, 541f); check("overlay moved +1s", one(now.overlays[0].start) == 2.0 && one(now.overlays[0].duration) == 3.0, now.overlays)
        drag(346f, 702f, 416f, 702f); check("music moved +1s", one(now.voices[0].start) == 1.0, now.voices)
        click(346f, 588f); drag(483f, 588f, 413f, 588f); check("clip a trimmed -1s", one(now.clips[0].duration) == 3.0, now.clips.map { it.duration })
        drag(246f, 588f, 506f, 588f); check("clip a dragged after b", now.clips.map { it.source } == listOf("b.mp4", "a.mp4"), now.clips.map { it.source })
    }
}
