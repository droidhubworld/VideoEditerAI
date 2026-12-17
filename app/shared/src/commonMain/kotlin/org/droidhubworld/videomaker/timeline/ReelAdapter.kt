package org.droidhubworld.videomaker.timeline

import kotlinx.serialization.json.JsonElement
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.TextItem
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.videomaker.model.Line
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene

/** reel.json ↔ editor ka model. Jo editor nahi jaanta (`raw`, anjaan fields) wo `extra` me saath chalta hai. */
internal data class ReelMeta(val raw: String?, val fields: Map<String, JsonElement>)

@Suppress("UNCHECKED_CAST")
private fun fields(extra: Any?) = extra as? Map<String, JsonElement> ?: emptyMap()

fun Reel.toTimeline() = Timeline(format, music, scenes.map { s ->
    Clip(s.video, s.start, s.speed, s.motion, s.duration, s.lines.map { TextItem(it.text, it.color, it.anim, it.size, it.extra) }, s.extra, s.volume, s.filter, s.transition)
}, ReelMeta(raw, extra))

fun Timeline.toReel(): Reel {
    val meta = extra as? ReelMeta
    return Reel(format, meta?.raw, music, clips.map { c ->
        Scene(c.source, c.start, c.speed, c.motion, c.duration, c.texts.map { Line(it.text, it.color, it.anim, it.size, fields(it.extra)) }, fields(c.extra), c.volume, c.filter, c.transition)
    }, meta?.fields ?: emptyMap())
}
