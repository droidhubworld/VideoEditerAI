package com.jugnuclip.app

import com.jugnuclip.app.model.Scene
import kotlin.test.assertFalse
import org.droidhubworld.timeline.model.TimelineModel
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.clipFor
import com.jugnuclip.app.timeline.toReel
import com.jugnuclip.app.timeline.toTimeline
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReelAdapterTest {
    private val json = """{"format":"16:9","raw":"/v","music":null,"topic":"x","scenes":[
        {"video":"a.mp4","start":1,"speed":2,"motion":"in","duration":4,"bg_hint":"sky","lines":[{"text":"t","color":"gold","anim":"fl","size":90,"search":"s"}]}]}"""

    @Test fun roundTripKeepsEveryField() {
        val reel = Reel.parse(json)
        assertEquals(reel, reel.toTimeline().toReel())
    }

    /** Text ka roop, effect kitna, transition ki chaal, preset ka nishaan aur "ek hissa band" file me jaakar waapas. */
    @Test fun partsSurviveRoundTrip() {
        val first = Reel.parse(json).toTimeline()
        val t = first.copy(clips = first.clips.map { c -> c.copy(texts = c.texts.map { it.copy(look = "f=serif;p=0.3:0.2;l=pulse") }, strength = .4, ease = "cubein", transition = "fade", transitionSeconds = 2.5, preset = "preset:retro|0.5", filter = "warm", motion = "vhs", rest = "et", follow = "a.mp4|1.0,0.3,0.4;9.0,0.7,0.4") },
            overlays = listOf(org.droidhubworld.timeline.model.Overlay("/v/o.png", 0.0, 2.0, motion = "vhs", strength = .3, preset = "preset:retro", rest = "e")))
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(t.clips, back.clips); assertEquals(t.overlays, back.overlays.map { it.copy(extra = null) })   // khali extra {} ban jaata hai
    }

    /** Volume ke bindu, balance, sur aur limiter file me jaakar waapas. */
    @Test fun soundSurvivesRoundTrip() {
        val sound = org.droidhubworld.timeline.model.SoundTune(listOf(0.0 to 1.0, 2.0 to 0.3), -40, true).write()
        val first = Reel.parse(json).toTimeline()
        val t = first.copy(limiter = true, clips = first.clips.map { it.copy(sound = sound) }, voices = listOf(org.droidhubworld.timeline.model.Voice("/v/a.m4a", 0.0, 2.0, sound = sound)),
            overlays = listOf(org.droidhubworld.timeline.model.Overlay("/v/o.mp4", 0.0, 2.0, sound = sound)))
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(listOf(sound, sound, sound), listOf(back.clips[0].sound, back.voices[0].sound, back.overlays[0].sound)); assertEquals(true, back.limiter)
    }

    /** Home ke template: style bina caption ke bhi yaad rahe; preset ke neeche clip ki apni setting bhi file me jaye. */
    @Test fun homeTemplatesSurviveRoundTrip() {
        val base = Reel.parse(json).toTimeline().let { t -> t.copy(clips = t.clips.map { it.copy(adjust = mapOf("brightness" to .2)) }, overlays = listOf(org.droidhubworld.timeline.model.Overlay("/v/o.png", under = "x"))) }
        val (captions, cinematic) = com.jugnuclip.app.ui.screens.homeTemplates()
        assertEquals("yellow", Reel.parse(captions.shape(base).toReel().toJson()).toTimeline().captionStyle)
        val back = Reel.parse(cinematic.shape(base).toReel().toJson()).toTimeline()
        val clip = back.clips[0]
        assertEquals("preset:cinematic", clip.preset); assertEquals(.2, clip.adjust["brightness"]); assertEquals(.25, clip.adjust["contrast"])
        assertEquals(mapOf("brightness" to .2), PresetMark.strip(clip).adjust)
        assertEquals("x", back.overlays[0].under)
    }

    /** Phone ka "Step by step" template, aur brush wale mask ka nishaan: file me jaakar wapas aayein. */
    @Test fun stepByStepSurvivesRoundTrip() {
        val base = Reel.parse(json).toTimeline(); val photo = base.clips[0].copy(source = "/v/a.jpg", duration = 3.0, chroma = "cut:c0000000a")
        val back = Reel.parse(com.jugnuclip.app.ui.screens.stepByStep(base.copy(clips = listOf(photo, photo))).toReel().toJson()).toTimeline()
        assertEquals(listOf("stepstrip", "wavestrip"), back.clips.map { it.animIn }); assertEquals(listOf(5.0, 5.0), back.clips.map { it.duration })
        assertEquals(2.5, back.clips[0].animSeconds); assertEquals("cut:c0000000a", back.clips[0].chroma)
    }

    /** Trending edits: jo editor me saja wahi file se wapas khule (tukde, mask, effect, shabd). */
    @Test fun looksSurviveRoundTrip() {
        val pieces = List(3) { org.droidhubworld.timeline.model.Collage.Piece(org.droidhubworld.timeline.model.Clip("/v/$it.jpg", duration = 3.0, motion = "none"), 9f / 16) }
        for (look in org.droidhubworld.timeline.model.Looks.ALL) {
            val t = org.droidhubworld.timeline.model.Looks.build(look.id, pieces, "Shabd"); val back = Reel.parse(t.toReel().toJson()).toTimeline()
            fun o(x: org.droidhubworld.timeline.model.Timeline) = x.overlays.map { listOf(it.source, it.start, it.duration, it.mask, it.filter, it.animIn, it.animSeconds, it.blend, it.keys, it.crop, it.lane) }
            assertEquals(o(t), o(back), look.id); assertEquals(t.fx, back.fx, look.id); assertEquals(t.words.map { it.item.text to it.duration }, back.words.map { it.item.text to it.duration }, look.id)
            assertEquals(t.clips.map { listOf(it.duration, it.mask, it.transition, it.motion, it.adjust) }, back.clips.map { listOf(it.duration, it.mask, it.transition, it.motion, it.adjust) }, look.id)
        }
        assertEquals(org.droidhubworld.timeline.model.Looks.ALL.size, org.droidhubworld.timeline.model.Looks.ALL.map { com.jugnuclip.app.templates.lookName(it.id).name }.distinct().size)
    }

    @Test fun mutedVoiceSurvivesRoundTrip() {
        val t = Reel.parse(json).toTimeline().let { it.copy(voices = listOf(org.droidhubworld.timeline.model.Voice("/v/a.m4a", 0.0, 2.0, 0.8, muted = true), org.droidhubworld.timeline.model.Voice("/v/b.m4a", 2.0, 1.0))) }
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(listOf(true, false), back.voices.map { it.muted })
        assertEquals(0.8, back.voices[0].volume)   // band karne se volume nahi gaya
    }

    @Test fun mediaNamesSurviveRoundTrip() {
        val t = Reel.parse(json).toTimeline().copy(names = mapOf("a.mp4" to "Puja", "/v/b.mp4" to ""), shelf = mapOf("/v/dhol.mp3" to "music"))
        assertEquals(t.shelf, Reel.parse(t.toReel().toJson()).toTimeline().shelf)
        assertEquals(t.names, Reel.parse(t.toReel().toJson()).toTimeline().names)
    }

    @Test fun markersAndLocksSurviveRoundTrip() {
        val t = Reel.parse(json).toTimeline().copy(markers = listOf(1.25, 3.0), videoLocked = true,
            overlays = listOf(org.droidhubworld.timeline.model.Overlay("a.png", locked = true), org.droidhubworld.timeline.model.Overlay("b.png", lane = 1)),
            voices = listOf(org.droidhubworld.timeline.model.Voice("/v/a.m4a", locked = true), org.droidhubworld.timeline.model.Voice("/v/b.m4a", 1.0)))
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(listOf(1.25, 3.0), back.markers)
        assertEquals(true, back.videoLocked)
        assertEquals(listOf(true, false), back.overlays.map { it.locked })
        assertEquals(listOf(true, false), back.voices.map { it.locked })
        assertEquals(setOf("topic"), t.copy(markers = emptyList(), videoLocked = false).toReel().extra.keys)   // khali: key hi nahi
    }

    @Test fun placeGradeAndOffSurviveRoundTrip() {
        val grade = "0.0:0.0,0.5:0.7,1.0:1.0||||1.0|0.1:0.0:0.0;0.0:0.0:0.0;0.0:0.0:0.0"
        val t = Reel.parse(json).toTimeline().let { t ->
            t.copy(clips = t.clips.map { it.copy(place = "0.1,-0.2,30.0,1,0", grade = grade, off = true) },
                overlays = listOf(org.droidhubworld.timeline.model.Overlay("a.png", place = "0.0,0.0,45.0,0,1", off = true)))
        }
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(t.clips.map { listOf(it.place, it.grade, it.off) }, back.clips.map { listOf(it.place, it.grade, it.off) })
        assertEquals(t.overlays.map { it.place to it.off }, back.overlays.map { it.place to it.off })
        assertEquals(setOf("topic"), Reel.parse(json).toTimeline().toReel().extra.keys)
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
        assertEquals(listOf(12.3, 3.0, 300.0, 5.0), reel.scenes.map { it.duration })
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

    @Test fun blendAndCaptionMovesReachTheExport() {
        val t = Timeline(clips = listOf(Clip("a.mp4")), overlays = listOf(Overlay("b.png", blend = "multiply")), captions = listOf(Caption(0.0, 1.0, "hi")), captionStyle = "yellow+word+in.pop+loop.glow")
        val text = t.toReel().toJson()
        val json = Json.parseToJsonElement(text).jsonObject
        assertEquals("multiply", json["overlays"]!!.jsonArray[0].jsonObject["blend"]!!.jsonPrimitive.content)
        val look = json["captions"]!!.jsonObject["look"]!!.jsonObject
        assertEquals(41, look["enter"]!!.jsonArray.size); assertEquals(1.2, look["loopSeconds"]!!.jsonPrimitive.double); assertFalse("exit" in look)
        val back = Reel.parse(text).toTimeline()
        assertEquals("multiply", back.overlays[0].blend); assertEquals(t.captionStyle, back.captionStyle)
    }

    /** Mask ke keyframe file me bachein aur makereel.py ko taiyar mile; bina mask / bina keyframe ke kuchh naya nahi. */
    @Test fun maskKeysReachTheExport() {
        val rest = org.droidhubworld.timeline.model.Mask.start("mirror")
        val open = org.droidhubworld.timeline.model.MaskKeys.run { put(toggle(rest.copy(h = 0.0).write(), 0.0), 2.0, rest.copy(h = 2.0).write()) }
        val t = Reel(scenes = listOf(Scene("a.mp4", duration = 4.0), Scene("b.mp4", duration = 4.0, mask = rest.write()), Scene("c.mp4", duration = 4.0, mask = open))).toTimeline()
        val json = t.toReel().toJson()
        assertEquals(t.clips.map { it.mask }, Reel.parse(json).toTimeline().clips.map { it.mask })
        assertEquals(1, Regex("maskTrack").findAll(json.toString()).count())
    }

    /** Effects ki patti file me bache; khali ho to file me naam bhi nahi. */
    @Test fun fxTrackSurvivesTheFile() {
        val fx = listOf(org.droidhubworld.timeline.model.Fx("vhs", 1.0, 2.5, .6, true), org.droidhubworld.timeline.model.Fx("in", 0.0, 1.0))
        val t = Reel(scenes = listOf(Scene("a.mp4", duration = 4.0))).toTimeline()
        assertEquals(fx, Reel.parse(t.copy(fx = fx).toReel().toJson()).toTimeline().fx); assertFalse("\"fx\"" in t.toReel().toJson())
    }

    /** Text ki apni patti (samay, patti, roop) aur ant ke baad wala kaala hissa file me bache; khali ho to file me naam bhi nahi. */
    @Test fun wordsSurviveTheFile() {
        val t = Reel(scenes = listOf(Scene("a.mp4", duration = 4.0))).toTimeline()
        val item = TextItem("Namaste", "#FFD60A", "pop", 90, look = "p=0.3:0.2;z=1")
        val words = listOf(TextBlock(item, 0.5, 2.0, 0), TextBlock(item.copy(text = "Dosto"), 3.0, 3.5, 1))
        val long = Ending.fit(t.copy(words = words), "/p/${Ending.FILE}")
        val back = Reel.parse(long.toReel().toJson()).toTimeline()
        assertEquals(words, back.words); assertEquals(6.5, back.totalSeconds, 1e-6); assertEquals(1, back.clips.count { Ending.isBlank(it.source) })
        assertFalse("\"words\"" in t.toReel().toJson())
    }

    /** Filter / Adjust ki patti sahejne aur kholne par waisi hi; desktop export ke liye rang ka hisaab saath. */
    @Test fun rangKiPattiBachtiHai() {
        val t = org.droidhubworld.timeline.model.Timeline(clips = listOf(org.droidhubworld.timeline.model.Clip("a.mp4", duration = 6.0)), fx = listOf(org.droidhubworld.timeline.model.Fx("look:f_teal_and_orange", 1.0, 3.0, .6, true, mapOf("contrast" to .2, "warmth" to -.3)), org.droidhubworld.timeline.model.Fx("look:", 0.0, 2.0, adjust = mapOf("brightness" to .1)), org.droidhubworld.timeline.model.Fx("vhs", 0.0, 2.0)))
        val json = t.toReel().toJson(); assertEquals(t.fx, Reel.parse(json).toTimeline().fx); assertTrue("\"look\"" in json && "\"matrix\"" in json)
    }

    @Test
    fun coverStays() {
        val c = org.droidhubworld.timeline.model.Cover("/p/cover.jpg", 3.2, "/p/x.jpg", listOf(TextItem("Puja", "#FFD60A", "pop", 140, look = "x=0.5")), false)
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0)), cover = c); val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(c, back.cover); assertEquals(null, Reel.parse(t.copy(cover = null).toReel().toJson()).toTimeline().cover)
    }

    /** Overlay ke Graphs, pahiye aur Motion blur project file me jayen aur wahi lauten. */
    @Test
    fun overlayGrade() {
        val grade = "0.0:0.0,0.5:0.7,1.0:1.0||||1.0|0.1:0.0:0.0;0.0:0.0:0.0;0.0:0.0:0.0"
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0)), overlays = listOf(org.droidhubworld.timeline.model.Overlay("b.mp4", 0.0, 3.0, grade = grade, adjust = mapOf("motionBlur" to .5, "hue" to .3, "fade" to .2)), org.droidhubworld.timeline.model.Overlay("c.jpg", 0.0, 3.0)))
        val back = Reel.parse(t.toReel().toJson()).toTimeline()
        assertEquals(t.overlays.map { it.grade to it.adjust }, back.overlays.map { it.grade to it.adjust })
    }
}
