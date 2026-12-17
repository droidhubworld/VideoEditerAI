package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.model.Scene
import kotlin.test.assertFalse
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.timeline.clipFor
import org.droidhubworld.videomaker.timeline.toReel
import org.droidhubworld.videomaker.timeline.toTimeline
import kotlin.test.Test
import kotlin.test.assertEquals

class ReelAdapterTest {
    private val json = """{"format":"16:9","raw":"/v","music":null,"topic":"x","scenes":[
        {"video":"a.mp4","start":1,"speed":2,"motion":"in","duration":4,"bg_hint":"sky","lines":[{"text":"t","color":"gold","anim":"fl","size":90,"search":"s"}]}]}"""

    @Test fun roundTripKeepsEveryField() {
        val reel = Reel.parse(json)
        assertEquals(reel, reel.toTimeline().toReel())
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
}
