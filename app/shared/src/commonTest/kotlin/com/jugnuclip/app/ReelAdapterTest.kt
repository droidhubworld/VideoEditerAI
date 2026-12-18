package com.jugnuclip.app

import com.jugnuclip.app.model.Scene
import kotlin.test.assertFalse
import org.droidhubworld.timeline.model.TimelineModel
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.clipFor
import com.jugnuclip.app.timeline.toReel
import com.jugnuclip.app.timeline.toTimeline
import kotlin.test.Test
import kotlin.test.assertEquals

class ReelAdapterTest {
    private val json = """{"format":"16:9","raw":"/v","music":null,"topic":"x","scenes":[
        {"video":"a.mp4","start":1,"speed":2,"motion":"in","duration":4,"bg_hint":"sky","lines":[{"text":"t","color":"gold","anim":"fl","size":90,"search":"s"}]}]}"""

    @Test fun roundTripKeepsEveryField() {
        val reel = Reel.parse(json)
        assertEquals(reel, reel.toTimeline().toReel())
    }

    @Test fun mutedVoiceSurvivesRoundTrip() {
        val t = Reel.parse(json).toTimeline().let { it.copy(voices = listOf(org.droidhubworld.timeline.model.Voice("/v/a.m4a", 0.0, 2.0, 0.8, muted = true), org.droidhubworld.timeline.model.Voice("/v/b.m4a", 2.0, 1.0))) }
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(listOf(true, false), back.voices.map { it.muted })
        assertEquals(0.8, back.voices[0].volume)   // band karne se volume nahi gaya
    }

    @Test fun canvasRoundTripsAndStaysOutOfExtra() {
        val t = Reel.parse(json).toTimeline().copy(canvas = "blur:3")
        val reel = t.toReel()
        assertEquals("blur:3", Reel.parse(reel.toJson()).toTimeline().canvas)
        assertEquals("", Reel.parse(json).toTimeline().canvas)
        assertFalse("canvas" in Reel.parse(t.copy(canvas = "").toReel().toJson()).extra)   // khali = kaala: key hi nahi
        assertEquals(org.droidhubworld.timeline.model.CanvasBack.parse("#2e7d32")?.color, "#2E7D32")
    }

    @Test fun importedClipsBecomeScenes() {
        val clips = listOf(clipFor("/a/x.mp4", 12.34), clipFor("/a/p.JPG", null), clipFor("/a/long.mov", 300.0), clipFor("/a/unknown.mp4", null))
        val reel = TimelineModel.append(Reel().toTimeline(), clips).toReel()
        assertEquals(listOf(12.3, 3.0, 60.0, 5.0), reel.scenes.map { it.duration })
        assertEquals("/a/x.mp4", reel.scenes.first().video)
        assertEquals(reel, Reel.parse(reel.toJson()))
    }

    @Test fun editsKeepUnknownFields() {
        val out = TimelineModel.split(Reel.parse(json).toTimeline(), 2.0).toReel()
        assertEquals("/v", out.raw)
        assertEquals(listOf("sky", "sky"), out.scenes.map { it.extra.getValue("bg_hint").toString().trim('"') })
        assertEquals(setOf("topic"), out.extra.keys)
    }

    @Test fun volumeAndFilterSurviveOnlyWhenSet() {
        val plain = Reel(scenes = listOf(Scene("a.mp4"))).toJson()
        assertFalse("volume" in plain || "filter" in plain)
        val set = Reel(scenes = listOf(Scene("a.mp4", volume = 0.5, filter = "bw", transition = "wipe")))
        val back = Reel.parse(set.toTimeline().toReel().toJson()).scenes[0]
        assertEquals(0.5, back.volume); assertEquals("bw", back.filter); assertEquals("wipe", back.transition)
    }

    @Test fun exportSettingsRoundTripAndStayOutOfExtra() {
        val t = Reel.parse(json).toTimeline().copy(export = "720:30:5:h264:1_1:1")
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals("720:30:5:h264:1_1:1", back.export)
        assertEquals(1, Regex("\"export\"").findAll(t.toReel().toJson()).count())   // extra me dohra nahi
        assertEquals(false, Reel.parse(Reel.parse(json).toTimeline().toReel().toJson()).toTimeline().toReel().toJson().contains("\"export\""))
    }

    @Test fun preMuteVolumeSurvivesRoundTripOutsideExtra() {
        val t = Reel.parse(json).toTimeline()
        val muted = t.copy(clips = t.clips.map { it.copy(volume = 0.0, preMute = 0.6) })
        val text = muted.toReel().toJson()
        assertEquals(listOf(0.6), Reel.parse(text).toTimeline().clips.map { it.preMute }.distinct())
        assertEquals(1, Regex("\"preMute\"").findAll(text).count() / muted.clips.size.coerceAtLeast(1))   // har clip par ek hi baar
    }
}
