package com.jugnuclip.app

import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** Effect ke apne slider, keyframe, Hard light, chamak wala stroke aur overlay ki bareeki: project sahejkar dobara kholne par wahi. */
class FxSavedTest {
    @Test fun survivesSaving() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 9.0)), overlays = listOf(Overlay("p.jpg", 0.0, 2.0, blend = "hardlight", adjust = mapOf("sharpen" to 1.0, "clarity" to .8), chroma = Cutout.stroked(Cutout.MODE, CutStroke("glow", 0x35E6FF, 60, 90)))),
            fx = listOf(Fx("wall3d", 1.0, 3.0, adjust = mapOf(FxTune.GLOW to 1.0, FxTune.SPEED to -.3), keys = "0.0,0.0;2.0,1.0"), Fx("look:golden", 0.0, 3.0, adjust = mapOf("contrast" to .2), keys = "1.0,0.5"), Fx("astral", 4.0, 2.0)))
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(t.fx, back.fx); assertEquals(t.overlays.map { Triple(it.adjust, it.blend, it.chroma) }, back.overlays.map { Triple(it.adjust, it.blend, it.chroma) })
    }
    /** Mac ka export `look` padhta hai: overlay ki bareeki usme pahunche. */
    @Test fun overlayDetailReachesTheMac() { val json = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0)), overlays = listOf(Overlay("p.jpg", adjust = mapOf("sharpen" to 1.0)))).toReel().toJson(); assertTrue(Regex("\"look\": *\\{[^}]*\"sharpen\": *1").containsMatchIn(json), json) }
    /** "Gaane par reel" ka nishaan aur na lagi hui video: dobara kholne par bhi Replace me milein; aam project me nahi. */
    @Test fun beatReelIsRemembered() { val t = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0)), made = BeatReel.MADE, shelf = mapOf("b.mp4" to "media")); val back = Reel.parse(t.toReel().toJson()).toTimeline(); assertEquals("beat", back.made); assertEquals("media", back.shelf["b.mp4"])
        assertEquals("", Reel.parse(Timeline(clips = listOf(Clip("a.mp4", duration = 3.0))).toReel().toJson()).toTimeline().made) }
}
