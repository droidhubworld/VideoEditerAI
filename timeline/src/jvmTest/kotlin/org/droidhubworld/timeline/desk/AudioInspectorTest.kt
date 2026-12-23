package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.BeatCache
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 6: awaaz ka Inspector. */
class AudioInspectorTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 8.0, motion = "none"), Clip(source = "b.mp4", duration = 6.0, motion = "none")),
        voices = listOf(Voice("dhol.mp3", start = 0.0, duration = 12.0, total = 12.0)))
    private fun open(t: Timeline = base, body: Desk.() -> Unit) = desk(t, w = 1500, h = 1000, body = body)
    private val Desk.v get() = now.voices[0]

    @Test fun tabs() = open {
        // music patti par click
        click(350f, AT)
        save("p6-basic")
        DeskLayout.soundTab = 1; wait(500); save("p6-beat")
        DeskLayout.soundTab = 2; settle(); save("p6-clean")
        DeskLayout.soundTab = 3; settle(); save("p6-voice")
    }

    private val Desk.steps get() = history.past.size

    @Test fun basic() = open {
        click(350f, AT)
        drag(1317f, 207f, 1366f, 207f); check("volume", v.volume in 1.4..1.6 && steps == 1, v.volume to steps)
        drag(1221f, 243f, 1260f, 243f); check("fade in", v.fadeIn > .5, v.fadeIn)
        click(1466f, 101f); check("OFF = band", v.muted, v.muted); click(1434f, 101f); check("ON", !v.muted)
        click(1130f, 569f); check("Reset", v.volume == 1.0 && v.fadeIn == 0.0, v)
    }

    @Test fun fadeHandle() = open {
        click(350f, AT)
        drag(203f, 852f, 343f, 852f, "p6-fade"); check("gola: fade in", v.fadeIn in 1.5..2.5, v.fadeIn)
        drag(1039f, 852f, 900f, 852f); check("gola: fade out", v.fadeOut in 1.5..2.5, v.fadeOut); check("patti wahi", v.start == 0.0 && v.duration == 12.0, v)
        save("p6-faded")
    }

    @Test fun processed() = open {
        host.makes = true
        click(350f, AT); DeskLayout.soundTab = 2; settle()
        click(1466f, 201f); wait(300); check("shor", v.effects == "clean" && v.original == "dhol.mp3", v.effects to v.source)
        save("p6-noise"); click(1466f, 321f); wait(300); check("media me asli naam", mediaItems(now, emptyList()).none { "_fx" in it.source }, mediaItems(now, emptyList()).map { it.source }); check("do badlav asli file se", v.effects == "clean,enhance" && host.made.last().startsWith("dhol.mp3 "), host.made)
        DeskLayout.soundTab = 3; settle(); click(1294f, 215f); wait(300); check("awaaz", v.effects == "clean,alien,enhance", v.effects)
        DeskLayout.soundTab = 0; settle(); val before = v.duration; wheel(1300f, 400f, 0f, 900f); save("p6-scrolled")
        drag(1285f, 460f, 1412f, 460f); wait(300); check("raftaar", v.effects.endsWith("tempo:2.0") && v.duration == before / 2, v.effects to v.duration); save("p6-speed")
    }

    @Test fun beats() = open {
        host.found = List(20) { .5 + it * .5 }; BeatCache.forget("dhol.mp3")
        click(350f, AT); DeskLayout.soundTab = 1; wait(500); save("p6-beats")
        check("mili", BeatCache.raw("dhol.mp3").size == 20, BeatCache.raw("dhol.mp3").size)
        click(1297f, 311f); check("mukhya", BeatCache.every == 4, BeatCache.every); save("p6-main")
        click(1294f, 441f); check("beat par kata", now.clips.size > 2 && steps == 1, now.clips.map { it.duration })
        BeatCache.tune(1f); wait(200); save("p6-sensitive")
        check("sensitivity ke baad bhi yaad", BeatCache.raw("dhol.mp3").size == 20 && BeatCache.sensitivity == 1f, BeatCache.raw("dhol.mp3").size)
        BeatCache.tune(0.5f); BeatCache.forget("dhol.mp3")
    }

    /** Volume ke bindu patti par, balance, echo, sur. */
    @Test fun tuned() = open(base.copy(voices = listOf(base.voices[0].copy(sound = "v=1:1,4:0.2,8:1.8;p=-40")), clips = base.clips.mapIndexed { i, c -> if (i == 0) c.copy(sound = "v=1:1,3:0.2") else c })) {
        click(350f, AT); save("p6-tune"); val was = v.sound
        click(1472f, 315f); check("bindu juda", SoundTune.parse(v.sound).points.size == SoundTune.parse(was).points.size + 1, v.sound)
        drag(1317f, 393f, 1366f, 393f)
        DeskLayout.soundTab = 2; settle(); save("p6-tune-clean")
    }
}
private const val AT = 862f
