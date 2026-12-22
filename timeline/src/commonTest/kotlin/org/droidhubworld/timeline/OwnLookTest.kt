package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class OwnLookTest {
    @Test fun captionColoursSitOnTheStyle() {
        val id = Captions.withOwn("yellow+word+in.pop") { it.copy(size = 1.25, font = "serif", color = "#112233", active = "#FF0000", outline = CaptionOwn.NONE, bg = "#FFFFFF", shadow = true) }
        val look = Captions.style(id)
        assertEquals(listOf(1.25, "serif", 0xFF112233, 0xFFFF0000, null, 0xFFFFFFFF, true, true, "pop"), listOf(look.size, look.font, look.color, look.active, look.outline, look.bg, look.shadow, look.word, look.enter))
        assertEquals(Captions.own(id), CaptionOwn.parse(Captions.own(id).write()))
        // naya style: apne rang hate, chaal aur animation wahi
        assertEquals("box+word+in.pop", Captions.keepMode("box", id))
        assertEquals("yellow", Captions.withOwn(Captions.withOwn("yellow") { it.copy(size = 1.5) }) { CaptionOwn() })
    }

    @Test fun highlightKeepsThePatti() {
        val look = Captions.style(Captions.withOwn("pill") { it.copy(active = "#00FF00") })
        assertEquals(0xFF00FF00, look.activeBg); assertNull(look.active)
    }

    @Test fun fadesBend() {
        assertEquals(.5, Loudness.gain(1.0, 2.0, 0.0, 1.0, 9.0), 1e-9)
        assertEquals(.5, Loudness.gain(1.0, 2.0, 0.0, 1.0, 9.0, 1), 1e-9)
        assertTrue(Loudness.gain(1.0, 2.0, 0.0, .3, 9.0, 1) < .1 && Loudness.gain(1.0, 2.0, 0.0, 1.0, 9.0, 2) > .7)
        for (c in 0..2) { assertEquals(0.0, Loudness.bend(0.0, c), 1e-9); assertEquals(1.0, Loudness.bend(1.0, c), 1e-9) }
    }

    @Test fun soloShutsTheRestAndBack() {
        val t = Timeline(clips = listOf(Clip("a.mp4", volume = .7)), voices = listOf(Voice("m.mp3"), Voice("v.m4a", volume = .5)), shelf = mapOf("m.mp3" to "music"))
        val only = Mix.solo(t, Mix.Track.MUSIC, true)
        assertTrue(Mix.alone(only, Mix.Track.MUSIC)); assertFalse(Mix.alone(t, Mix.Track.MUSIC))
        assertEquals(listOf(0.0, false, true), listOf(only.clips[0].volume, only.voices[0].muted, only.voices[1].muted))
        assertEquals(t, Mix.solo(only, Mix.Track.MUSIC, false))
        // ek se doosri patti par
        assertEquals(.7, Mix.solo(only, Mix.Track.VIDEO, true).clips[0].volume)
    }

    @Test fun originalRatioIsTheNearest() {
        assertEquals(listOf("16:9", "9:16", "4:5", "1:1"), listOf(1920f / 1080, 720f / 1280, .79f, 1.02f).map(ExportSettings::nearest))
    }

    @Test fun platesAndBend() {
        assertEquals(TextPlate("#FFFFFF", 1.0, 40.0, 24.0, "speech"), TextLook.parse(TextLook(plate = TextPlate("#FFFFFF", 1.0, 40.0, 24.0, "speech")).write()).plate)
        assertEquals("", TextLook.parse("x=#FFFFFF:1:40:24:bogus").plate!!.kind)
        val (x, y, turn) = TextRich.bend(TextRich.radius(90.0, 100f), 50f)
        assertEquals(45f, turn, .01f); assertTrue(x in 40f..50f && y > 0f)
        assertEquals(0f, TextRich.sag(0.0, 100f)); assertEquals(y, TextRich.sag(90.0, 100f), .01f)
        assertEquals(0f, TextRich.enter("blur", 1f).blur); assertTrue(TextRich.enter("blur", .1f).blur > 20f)
    }
}
