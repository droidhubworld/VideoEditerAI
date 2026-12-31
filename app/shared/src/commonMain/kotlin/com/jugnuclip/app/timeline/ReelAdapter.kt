package com.jugnuclip.app.timeline

import kotlinx.serialization.json.intOrNull
import org.droidhubworld.timeline.model.Fx
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.TextBlock
import org.droidhubworld.timeline.model.Voice
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.Caption
import org.droidhubworld.timeline.model.CaptionAnim
import org.droidhubworld.timeline.model.CaptionPose
import org.droidhubworld.timeline.model.CaptionStyle
import org.droidhubworld.timeline.model.Captions
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Overlay
import com.jugnuclip.app.model.soundFields
import org.droidhubworld.timeline.model.TextItem
import org.droidhubworld.timeline.model.Timeline
import com.jugnuclip.app.model.Line
import com.jugnuclip.app.model.Picture
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.model.Scene

/** `Reel.extra` ke wo naam jo `Timeline` me apni jagah rakhte hain. */
/** Rang wali patti ka hisaab, makereel.py ke `look_filter` ke roop me (clip ke `look` jaisa). */
private fun lookOf(f: Fx): JsonObject { val a = FxTrack.tuned(f); val (black, white, gain) = Filters.tone(a)
    return JsonObject(mapOf("matrix" to JsonArray(Filters.grade(f.filter, a).map { JsonPrimitive(it) }), "add" to JsonArray(Filters.shift(f.filter, a).map { JsonPrimitive(it) }), "black" to JsonPrimitive(black), "white" to JsonPrimitive(white), "contrast" to JsonPrimitive(gain))) }

private val OWN = setOf("canvas", "export", "unlinked", "markers", "markerNames", "videoLock", "names", "shelf", "limiter", "hiddenRows", "cams", "fx", "words", "cover", "made")

/** reel.json ↔ editor ka model. Jo editor nahi jaanta (`raw`, anjaan fields) wo `extra` me saath chalta hai. */
internal data class ReelMeta(val raw: String?, val fields: Map<String, JsonElement>)

private fun muteField(v: Double): Map<String, JsonElement> = if (v > 0.0) mapOf("preMute" to JsonPrimitive(v)) else emptyMap()

private fun lockField(on: Boolean): Map<String, JsonElement> = if (on) mapOf("lock" to JsonPrimitive(true)) else emptyMap()

@Suppress("UNCHECKED_CAST")
private fun fields(extra: Any?) = extra as? Map<String, JsonElement> ?: emptyMap()

fun Reel.toTimeline() = Timeline(format, music, scenes.map { s ->
    Clip(s.video, s.start, s.speed, s.motion, s.duration, s.lines.map { TextItem(it.text, it.color, it.anim, it.size, it.extra, it.look) }, s.extra - "preMute", s.volume, s.filter, s.transition, s.transitionSeconds, s.rotate, s.opacity, s.zoom, s.panX, s.panY, s.adjust, s.animIn, s.animOut, s.original, s.effects, CropRect.from(s.crop), s.chroma, s.fadeIn, s.fadeOut, s.curve, mask = s.mask, keys = s.keys, preMute = (s.extra["preMute"] as? JsonPrimitive)?.doubleOrNull ?: 0.0, place = s.place, grade = s.grade, off = s.off, strength = s.strength, ease = s.ease, preset = s.preset, rest = s.rest, sound = s.sound, animSeconds = s.animSeconds, transitionAt = s.transitionAt, lut = s.lut, remade = s.remade, follow = s.follow, under = s.under)
}, ReelMeta(raw, extra - OWN), overlays.map { Overlay(it.image, it.start, it.duration, it.x, it.y, it.width, it.extra - "preMute" - "lock", it.lane, it.hidden, it.opacity, it.filter, it.adjust, it.animIn, it.animOut, it.zoom, it.panX, it.panY, it.motion, it.from, it.total, it.speed, it.volume, it.original, it.effects, CropRect.from(it.crop), it.chroma, it.fadeIn, it.fadeOut, it.curve, mask = it.mask, keys = it.keys, preMute = (it.extra["preMute"] as? JsonPrimitive)?.doubleOrNull ?: 0.0, locked = "lock" in it.extra, place = it.place, off = it.off, strength = it.strength, preset = it.preset, rest = it.rest, blend = it.blend, sound = it.sound, animSeconds = it.animSeconds, remade = it.remade, under = it.under, grade = it.grade) },
    captions.lines(), captions?.get("style")?.jsonPrimitive?.contentOrNull ?: "",
    voices.orEmpty().map {
        val o = it.jsonObject
        Voice(o["audio"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["duration"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["volume"]?.jsonPrimitive?.doubleOrNull ?: 1.0,
            o["from"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["total"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["original"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["effects"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            lane = o["lane"]?.jsonPrimitive?.intOrNull ?: 0, fadeIn = o["fadeIn"]?.jsonPrimitive?.doubleOrNull ?: 0.0, fadeOut = o["fadeOut"]?.jsonPrimitive?.doubleOrNull ?: 0.0, fade = o["fade"]?.jsonPrimitive?.intOrNull ?: 0, muted = o["mute"]?.jsonPrimitive?.booleanOrNull == true, locked = o["lock"] != null, sound = o["sound"]?.jsonPrimitive?.contentOrNull.orEmpty(), beats = o["beats"]?.jsonPrimitive?.contentOrNull.orEmpty())
    }, canvas = (extra["canvas"] as? JsonPrimitive)?.contentOrNull.orEmpty(), export = (extra["export"] as? JsonPrimitive)?.contentOrNull.orEmpty(), linked = extra["unlinked"] == null,
    markers = (extra["markers"] as? JsonPrimitive)?.contentOrNull.orEmpty().split(',').mapNotNull { it.toDoubleOrNull() },
    videoLocked = extra["videoLock"] != null, limiter = extra["limiter"] != null, made = (extra["made"] as? JsonPrimitive)?.contentOrNull.orEmpty(), hiddenRows = (extra["hiddenRows"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
    markerNames = (extra["markerNames"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }.toMap(),
    names = (extra["names"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }.toMap(),
    fx = (extra["fx"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.mapNotNull { o ->
        fun num(k: String, d: Double) = (o[k] as? JsonPrimitive)?.doubleOrNull ?: d
        (o["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { FxTrack.known(it) }?.let { Fx(it, num("start", 0.0), num("duration", 3.0), num("strength", 1.0).coerceIn(0.0, 1.0), (o["all"] as? JsonPrimitive)?.booleanOrNull == true,
            (o["adjust"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.doubleOrNull?.takeIf { k in FxTrack.TUNES || k in org.droidhubworld.timeline.model.FxTune.KEYS }?.let { k to it } }.toMap(), num("level", 0.0).toInt().coerceAtLeast(0), (o["keys"] as? JsonPrimitive)?.contentOrNull.orEmpty()) }
    },
    words = (extra["words"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map { o ->
        fun num(k: String, d: Double) = (o[k] as? JsonPrimitive)?.doubleOrNull ?: d
        fun str(k: String, d: String) = (o[k] as? JsonPrimitive)?.contentOrNull ?: d
        TextBlock(TextItem(str("text", ""), str("color", "white"), str("anim", "zin"), num("size", 110.0).toInt(), look = str("look", "")), num("start", 0.0), num("duration", 3.0), num("lane", 0.0).toInt(), str("group", ""), str("keys", ""), str("mask", ""), str("blend", ""))
    },
    cover = (extra["cover"] as? JsonObject)?.let { o ->
        fun str(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
        org.droidhubworld.timeline.model.Cover(str("image"), (o["at"] as? JsonPrimitive)?.doubleOrNull ?: 0.0, str("photo"), (o["words"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.map { w ->
            fun of(k: String, d: String) = (w[k] as? JsonPrimitive)?.contentOrNull ?: d
            TextItem(of("text", ""), of("color", "white"), of("anim", "zin"), of("size", "110").toDoubleOrNull()?.toInt() ?: 110, look = of("look", "")) }, str("show") != "0")
    }?.takeIf { it.image.isNotEmpty() },
    cams = (extra["cams"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.doubleOrNull?.let { k to it } }.toMap(),
    shelf = (extra["shelf"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }.toMap())

/** Text ke keyframe aur mask: app ke apne (`keys`, `mask`) aur renderer ke liye bane-banaye (`keyTrack`, `maskShape`, `maskTrack`, `pivot`); na hon to kuchh nahi. */
private fun poseOf(t: Timeline, at: Int): Map<String, kotlinx.serialization.json.JsonElement> {
    val w = t.words[at]; if (w.keys.isEmpty() && w.mask.isEmpty()) return emptyMap()
    val (x, y) = org.droidhubworld.timeline.model.Words.pivot(t, at)
    return mapOf("pivot" to JsonArray(listOf(JsonPrimitive(x), JsonPrimitive(y)))) + com.jugnuclip.app.model.motionFields(w.mask, w.keys, w.duration)
}

fun Timeline.toReel(): Reel {
    val meta = extra as? ReelMeta
    return Reel(format, meta?.raw, music, clips.map { c ->
        Scene(c.source, c.start, c.speed, c.motion, c.duration, c.texts.map { Line(it.text, it.color, it.anim, it.size, fields(it.extra), it.look) }, fields(c.extra) + muteField(c.preMute), c.volume, c.filter, c.transition, c.transitionSeconds, c.rotate, c.opacity, c.zoom, c.panX, c.panY, c.adjust, c.animIn, c.animOut, c.original, c.effects, c.crop?.list().orEmpty(), c.chroma, c.fadeIn, c.fadeOut, c.curve, c.mask, c.keys, c.place, c.grade, c.off, c.strength, c.ease, c.preset, c.rest, c.sound, c.animSeconds, c.transitionAt, c.lut, c.remade, c.follow, c.under)
    }, (meta?.fields ?: emptyMap()) - OWN + (if (linked) emptyMap() else mapOf("unlinked" to JsonPrimitive("1"))) +
        (if (markers.isEmpty()) emptyMap() else mapOf("markers" to JsonPrimitive(markers.joinToString(",")))) + (if (videoLocked) mapOf("videoLock" to JsonPrimitive("1")) else emptyMap()) + (if (made.isNotEmpty()) mapOf("made" to JsonPrimitive(made)) else emptyMap()) + (if (limiter) mapOf("limiter" to JsonPrimitive("1")) else emptyMap()) + (if (hiddenRows.isEmpty()) emptyMap() else mapOf("hiddenRows" to JsonPrimitive(hiddenRows))) +
        (if (fx.isEmpty()) emptyMap() else mapOf("fx" to JsonArray(fx.map { f -> JsonObject(mapOf("id" to JsonPrimitive(f.id), "start" to JsonPrimitive(f.start), "duration" to JsonPrimitive(f.duration), "strength" to JsonPrimitive(f.strength), "all" to JsonPrimitive(f.all)) + (if (f.all || f.level <= 0) emptyMap() else mapOf("level" to JsonPrimitive(f.level))) + (if (!f.isLook) (if (f.adjust.isEmpty()) emptyMap() else mapOf("adjust" to JsonObject(f.adjust.mapValues { JsonPrimitive(it.value) }))) else mapOf("adjust" to JsonObject(f.adjust.mapValues { JsonPrimitive(it.value) }), "look" to lookOf(f))) + (if (f.keys.isEmpty()) emptyMap() else mapOf("keys" to JsonPrimitive(f.keys)))) }))) +
        (cover?.let { c -> mapOf("cover" to JsonObject(mapOf("image" to JsonPrimitive(c.image), "at" to JsonPrimitive(c.at), "photo" to JsonPrimitive(c.photo), "show" to JsonPrimitive(if (c.show) "1" else "0"),
            "words" to JsonArray(c.words.map { w -> JsonObject(mapOf("text" to JsonPrimitive(w.text), "color" to JsonPrimitive(w.color), "anim" to JsonPrimitive(w.anim), "size" to JsonPrimitive(w.size), "look" to JsonPrimitive(w.look))) })))) } ?: emptyMap()) +
        (if (words.isEmpty()) emptyMap() else mapOf("words" to JsonArray(words.mapIndexed { at, w -> JsonObject(mapOf("text" to JsonPrimitive(w.item.text), "color" to JsonPrimitive(w.item.color), "anim" to JsonPrimitive(w.item.anim), "size" to JsonPrimitive(w.item.size), "look" to JsonPrimitive(w.item.look), "start" to JsonPrimitive(w.start), "duration" to JsonPrimitive(w.duration), "lane" to JsonPrimitive(w.lane)) + (if (w.group.isEmpty()) emptyMap() else mapOf("group" to JsonPrimitive(w.group))) + (if (w.blend.isEmpty()) emptyMap() else mapOf("blend" to JsonPrimitive(w.blend))) + poseOf(this, at)) }))) +
        (if (cams.isEmpty()) emptyMap() else mapOf("cams" to JsonObject(cams.mapValues { JsonPrimitive(it.value) }))) +
        (if (shelf.isEmpty()) emptyMap() else mapOf("shelf" to JsonObject(shelf.mapValues { JsonPrimitive(it.value) }))) +
        (if (markerNames.isEmpty()) emptyMap() else mapOf("markerNames" to JsonObject(markerNames.mapValues { JsonPrimitive(it.value) }))) +
        (if (names.isEmpty()) emptyMap() else mapOf("names" to JsonObject(names.mapValues { JsonPrimitive(it.value) }))) + (if (canvas.isNotEmpty()) mapOf("canvas" to JsonPrimitive(canvas)) else emptyMap()) + (if (export.isNotEmpty()) mapOf("export" to JsonPrimitive(export)) else emptyMap()), overlays.map { Picture(it.source, it.start, it.duration, it.x, it.y, it.width, fields(it.extra) + muteField(it.preMute) + lockField(it.locked), it.lane, it.hidden, it.opacity, it.filter, it.adjust, it.animIn, it.animOut, it.zoom, it.panX, it.panY, it.motion, it.from, it.total, it.speed, it.volume, it.original, it.effects, it.crop?.list().orEmpty(), it.chroma, it.fadeIn, it.fadeOut, it.curve, it.mask, it.keys, it.place, it.off, it.strength, it.preset, it.rest, it.blend, it.sound, it.animSeconds, it.remade, it.under, it.grade) }, voices = JsonArray(voices.map { JsonObject(mapOf("audio" to JsonPrimitive(it.source), "start" to JsonPrimitive(it.start), "duration" to JsonPrimitive(it.duration), "volume" to JsonPrimitive(it.volume)) + (if (it.from > 0) mapOf("from" to JsonPrimitive(it.from)) else emptyMap()) + (if (it.total > 0) mapOf("total" to JsonPrimitive(it.total)) else emptyMap()) + (if (it.original.isNotEmpty()) mapOf("original" to JsonPrimitive(it.original)) else emptyMap()) + (if (it.effects.isNotEmpty()) mapOf("effects" to JsonPrimitive(it.effects)) else emptyMap()) + (if (it.lane > 0) mapOf("lane" to JsonPrimitive(it.lane)) else emptyMap()) + (if (it.fadeIn > 0) mapOf("fadeIn" to JsonPrimitive(it.fadeIn)) else emptyMap()) + (if (it.muted) mapOf("mute" to JsonPrimitive(true)) else emptyMap()) + lockField(it.locked) + soundFields(it.sound) + (if (it.beats.isNotEmpty()) mapOf("beats" to JsonPrimitive(it.beats)) else emptyMap()) + (if (it.fade > 0) mapOf("fade" to JsonPrimitive(it.fade)) else emptyMap()) + (if (it.fadeOut > 0) mapOf("fadeOut" to JsonPrimitive(it.fadeOut)) else emptyMap())) }).takeIf { voices.isNotEmpty() }, captions = captionsJson())
}

private fun JsonObject?.lines(): List<Caption> = (this?.get("lines") as? JsonArray).orEmpty().map {
    val o = it.jsonObject
    Caption(o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["end"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["text"]?.jsonPrimitive?.contentOrNull ?: "")
}

/** `CaptionAnim` ki tables: makereel.py inhe hi padhta hai. */
private fun CaptionStyle.motion(): Map<String, JsonElement> {
    fun rows(at: (Double) -> CaptionPose) = JsonArray(CaptionAnim.table(at).map { row -> JsonArray(row.map { JsonPrimitive(it) }) })
    return listOfNotNull(
        "enter".takeIf { enter.isNotEmpty() }?.let { it to rows { p -> CaptionAnim.enter(enter, p) } }, "enterSeconds".takeIf { enter.isNotEmpty() }?.let { it to JsonPrimitive(CaptionAnim.inSeconds(enter)) },
        "exit".takeIf { exit.isNotEmpty() }?.let { it to rows { p -> CaptionAnim.exit(exit, p) } }, "exitSeconds".takeIf { exit.isNotEmpty() }?.let { it to JsonPrimitive(CaptionAnim.OUT_SECONDS) },
        "loop".takeIf { loop.isNotEmpty() }?.let { it to rows { p -> CaptionAnim.loop(loop, p) } }, "loopSeconds".takeIf { loop.isNotEmpty() }?.let { it to JsonPrimitive(CaptionAnim.loopSeconds(loop)) },
    ).toMap()
}

/** `look` = style ki poori jaankari, taaki desktop ka renderer alag table na rakhe. */
private fun Timeline.captionsJson(): JsonObject? {
    if (captionStyle.isEmpty()) return null   // lines abhi na hon to bhi style yaad rahe (Home ka template)
    val s = Captions.style(captionStyle)
    fun color(v: Long?) = v?.let { JsonPrimitive("#" + (it and 0xFFFFFF).toString(16).padStart(6, '0') + (it ushr 24).toString(16).padStart(2, '0')) } ?: JsonNull
    return JsonObject(mapOf(
        "style" to JsonPrimitive(captionStyle),
        "look" to JsonObject(mapOf("word" to JsonPrimitive(s.word), "color" to color(s.color), "active" to color(s.active), "activeBg" to color(s.activeBg),
            "bg" to color(s.bg), "outline" to color(s.outline), "font" to JsonPrimitive(s.font), "italic" to JsonPrimitive(s.italic),
            "upper" to JsonPrimitive(s.upper), "typing" to JsonPrimitive(s.typing)) + (if (s.size != 1.0) mapOf("size" to JsonPrimitive(s.size)) else emptyMap()) + (if (s.shadow) mapOf("shadow" to JsonPrimitive(true)) else emptyMap()) + s.motion()),
        "lines" to JsonArray(captions.map { JsonObject(mapOf("start" to JsonPrimitive(it.start), "end" to JsonPrimitive(it.end), "text" to JsonPrimitive(it.text))) }),
    ))
}
