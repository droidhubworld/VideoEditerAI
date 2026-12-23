package org.droidhubworld.timeline.model

import kotlin.math.roundToInt

/** Timeline ko FCPXML 1.9 me (Final Cut Pro, DaVinci Resolve kholte hain): clips, cut, raftaar, awaaz, upar ki pattiyan. Look, effect, text nahi jaate. */
object Fcpxml {
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    /** `path` = asli file; null ho to wo tukda khali jagah. */
    fun write(t: Timeline, name: String, path: (String) -> String?): String {
        val s = ExportSettings.parse(t.export); val fps = s.fps
        fun time(v: Double) = "${(v * fps).roundToInt()}/${fps}s"
        val (w, h) = if (t.format == "16:9") 1920 to 1080 else 1080 to 1920
        val files = (t.clips.map { it.source } + t.overlays.map { it.source } + t.voices.map { it.source }).distinct().mapNotNull { src -> path(src)?.let { src to it } }
        val ids = files.mapIndexed { i, f -> f.first to "r${i + 2}" }.toMap()
        val sounds = t.voices.map { it.source }.toSet()
        fun url(p: String) = "file://" + p.encodeToByteArray().joinToString("") { b -> val c = b.toInt() and 255; if (c.toChar() in 'a'..'z' || c.toChar() in 'A'..'Z' || c.toChar() in '0'..'9' || c.toChar() in "/-_.~") c.toChar().toString() else "%" + c.toString(16).uppercase().padStart(2, '0') }
        fun clip(source: String, offset: Double, from: Double, seconds: Double, speed: Double, lane: Int, inside: String = ""): String {
            val id = ids[source] ?: return if (lane == 0) "<gap offset=\"${time(offset)}\" name=\"Gap\" start=\"0s\" duration=\"${time(seconds)}\">$inside</gap>\n" else ""
            // raftaar: time map ke hisaab se file ka samay
            val map = if (speed == 1.0) "" else "<timeMap><timept time=\"0s\" value=\"0s\" interp=\"smooth2\"/><timept time=\"${time((from + seconds * speed) / speed)}\" value=\"${time(from + seconds * speed)}\" interp=\"smooth2\"/></timeMap>"
            return "<asset-clip ref=\"$id\" ${if (lane != 0) "lane=\"$lane\" " else ""}offset=\"${time(offset)}\" name=\"${esc(source.substringAfterLast('/'))}\" start=\"${time(from / speed)}\" duration=\"${time(seconds)}\">$map$inside</asset-clip>\n"
        }
        val starts = TimelineModel.starts(t)
        val spine = t.clips.mapIndexed { i, c ->
            val at = starts[i]; val here = c.start / c.speed
            // upar ki cheez usi clip me latakti hai jispar shuru hoti hai; samay us clip ki apni ghadi me
            fun mine(start: Double) = start >= at - 1e-6 && (start < at + c.duration - 1e-6 || i == t.clips.lastIndex)
            val over = t.overlays.filter { !it.hidden && mine(it.start) }.joinToString("") { clip(it.source, here + it.start - at, it.from, it.duration, it.speed, it.lane + 1) } +
                t.voices.filter { !it.muted && mine(it.start) }.joinToString("") { clip(it.source, here + it.start - at, it.from, it.duration, 1.0, -it.lane - 1) }
            clip(c.source, at, c.start, c.duration, c.speed, 0, over)
        }.joinToString("")
        val total = time(t.totalSeconds)
        return """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE fcpxml>
<fcpxml version="1.9">
<resources>
<format id="r1" name="FFVideoFormatRateUndefined" frameDuration="1/${fps}s" width="$w" height="$h"/>
""" + files.joinToString("") { (src, p) -> "<asset id=\"${ids[src]}\" name=\"${esc(p.substringAfterLast('/'))}\" start=\"0s\" duration=\"36000s\" ${if (src in sounds) "" else "hasVideo=\"1\" format=\"r1\" "}hasAudio=\"1\"><media-rep kind=\"original-media\" src=\"${url(p)}\"/></asset>\n" } +
            """</resources>
<library><event name="${esc(name)}"><project name="${esc(name)}"><sequence format="r1" duration="$total"><spine>
$spine</spine></sequence></project></event></library>
</fcpxml>
"""
    }
}
