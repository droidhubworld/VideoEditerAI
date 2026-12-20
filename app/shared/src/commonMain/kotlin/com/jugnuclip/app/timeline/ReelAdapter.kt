package com.jugnuclip.app.timeline

import kotlinx.serialization.json.intOrNull
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.Voice
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.Caption
import org.droidhubworld.timeline.model.Captions
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.TextItem
import org.droidhubworld.timeline.model.Timeline
import com.jugnuclip.app.model.Line
import com.jugnuclip.app.model.Picture
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.model.Scene

/** reel.json ↔ editor ka model. Jo editor nahi jaanta (`raw`, anjaan fields) wo `extra` me saath chalta hai. */
internal data class ReelMeta(val raw: String?, val fields: Map<String, JsonElement>)

private fun muteField(v: Double): Map<String, JsonElement> = if (v > 0.0) mapOf("preMute" to JsonPrimitive(v)) else emptyMap()

@Suppress("UNCHECKED_CAST")
private fun fields(extra: Any?) = extra as? Map<String, JsonElement> ?: emptyMap()

fun Reel.toTimeline() = Timeline(format, music, scenes.map { s ->
    Clip(s.video, s.start, s.speed, s.motion, s.duration, s.lines.map { TextItem(it.text, it.color, it.anim, it.size, it.extra) }, s.extra - "preMute", s.volume, s.filter, s.transition, s.transitionSeconds, s.rotate, s.opacity, s.zoom, s.panX, s.panY, s.adjust, s.animIn, s.animOut, s.original, s.effects, CropRect.from(s.crop), s.chroma, s.fadeIn, s.fadeOut, s.curve, mask = s.mask, keys = s.keys, preMute = (s.extra["preMute"] as? JsonPrimitive)?.doubleOrNull ?: 0.0)
}, ReelMeta(raw, extra - "canvas" - "export" - "unlinked"), overlays.map { Overlay(it.image, it.start, it.duration, it.x, it.y, it.width, it.extra - "preMute", it.lane, it.hidden, it.opacity, it.filter, it.adjust, it.animIn, it.animOut, it.zoom, it.panX, it.panY, it.motion, it.from, it.total, it.speed, it.volume, it.original, it.effects, CropRect.from(it.crop), it.chroma, it.fadeIn, it.fadeOut, it.curve, mask = it.mask, keys = it.keys, preMute = (it.extra["preMute"] as? JsonPrimitive)?.doubleOrNull ?: 0.0) },
    captions.lines(), captions?.get("style")?.jsonPrimitive?.contentOrNull ?: "",
    voices.orEmpty().map {
        val o = it.jsonObject
        Voice(o["audio"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["duration"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["volume"]?.jsonPrimitive?.doubleOrNull ?: 1.0,
            o["from"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["total"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["original"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["effects"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            lane = o["lane"]?.jsonPrimitive?.intOrNull ?: 0, fadeIn = o["fadeIn"]?.jsonPrimitive?.doubleOrNull ?: 0.0, fadeOut = o["fadeOut"]?.jsonPrimitive?.doubleOrNull ?: 0.0, muted = o["mute"]?.jsonPrimitive?.booleanOrNull == true)
    }, canvas = (extra["canvas"] as? JsonPrimitive)?.contentOrNull.orEmpty(), export = (extra["export"] as? JsonPrimitive)?.contentOrNull.orEmpty(), linked = extra["unlinked"] == null)

fun Timeline.toReel(): Reel {
    val meta = extra as? ReelMeta
    return Reel(format, meta?.raw, music, clips.map { c ->
        Scene(c.source, c.start, c.speed, c.motion, c.duration, c.texts.map { Line(it.text, it.color, it.anim, it.size, fields(it.extra)) }, fields(c.extra) + muteField(c.preMute), c.volume, c.filter, c.transition, c.transitionSeconds, c.rotate, c.opacity, c.zoom, c.panX, c.panY, c.adjust, c.animIn, c.animOut, c.original, c.effects, c.crop?.list().orEmpty(), c.chroma, c.fadeIn, c.fadeOut, c.curve, c.mask, c.keys)
    }, (meta?.fields ?: emptyMap()) - "canvas" - "export" - "unlinked" + (if (linked) emptyMap() else mapOf("unlinked" to JsonPrimitive("1"))) + (if (canvas.isNotEmpty()) mapOf("canvas" to JsonPrimitive(canvas)) else emptyMap()) + (if (export.isNotEmpty()) mapOf("export" to JsonPrimitive(export)) else emptyMap()), overlays.map { Picture(it.source, it.start, it.duration, it.x, it.y, it.width, fields(it.extra) + muteField(it.preMute), it.lane, it.hidden, it.opacity, it.filter, it.adjust, it.animIn, it.animOut, it.zoom, it.panX, it.panY, it.motion, it.from, it.total, it.speed, it.volume, it.original, it.effects, it.crop?.list().orEmpty(), it.chroma, it.fadeIn, it.fadeOut, it.curve, it.mask, it.keys) }, voices = JsonArray(voices.map { JsonObject(mapOf("audio" to JsonPrimitive(it.source), "start" to JsonPrimitive(it.start), "duration" to JsonPrimitive(it.duration), "volume" to JsonPrimitive(it.volume)) + (if (it.from > 0) mapOf("from" to JsonPrimitive(it.from)) else emptyMap()) + (if (it.total > 0) mapOf("total" to JsonPrimitive(it.total)) else emptyMap()) + (if (it.original.isNotEmpty()) mapOf("original" to JsonPrimitive(it.original)) else emptyMap()) + (if (it.effects.isNotEmpty()) mapOf("effects" to JsonPrimitive(it.effects)) else emptyMap()) + (if (it.lane > 0) mapOf("lane" to JsonPrimitive(it.lane)) else emptyMap()) + (if (it.fadeIn > 0) mapOf("fadeIn" to JsonPrimitive(it.fadeIn)) else emptyMap()) + (if (it.muted) mapOf("mute" to JsonPrimitive(true)) else emptyMap()) + (if (it.fadeOut > 0) mapOf("fadeOut" to JsonPrimitive(it.fadeOut)) else emptyMap())) }).takeIf { voices.isNotEmpty() }, captions = captionsJson())
}

private fun JsonObject?.lines(): List<Caption> = (this?.get("lines") as? JsonArray).orEmpty().map {
    val o = it.jsonObject
    Caption(o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["end"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["text"]?.jsonPrimitive?.contentOrNull ?: "")
}

/** `look` = style ki poori jaankari, taaki desktop ka renderer alag table na rakhe. */
private fun Timeline.captionsJson(): JsonObject? {
    if (captionStyle.isEmpty() || captions.isEmpty()) return null
    val s = Captions.style(captionStyle)
    fun color(v: Long?) = v?.let { JsonPrimitive("#" + (it and 0xFFFFFF).toString(16).padStart(6, '0') + (it ushr 24).toString(16).padStart(2, '0')) } ?: JsonNull
    return JsonObject(mapOf(
        "style" to JsonPrimitive(captionStyle),
        "look" to JsonObject(mapOf("word" to JsonPrimitive(s.word), "color" to color(s.color), "active" to color(s.active), "activeBg" to color(s.activeBg),
            "bg" to color(s.bg), "outline" to color(s.outline), "font" to JsonPrimitive(s.font), "italic" to JsonPrimitive(s.italic),
            "upper" to JsonPrimitive(s.upper), "typing" to JsonPrimitive(s.typing))),
        "lines" to JsonArray(captions.map { JsonObject(mapOf("start" to JsonPrimitive(it.start), "end" to JsonPrimitive(it.end), "text" to JsonPrimitive(it.text))) }),
    ))
}
