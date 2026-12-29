package org.droidhubworld.timeline.debug

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Ending
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.TextItem
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.model.Voice
import kotlin.math.abs
import kotlin.math.round
import kotlin.time.TimeSource

/**
 * DEBUG BUILD ka editor-log (bug dhundhne ke liye). `available` sirf debug build me true hota hai (host lagata hai).
 *
 * - Hamesha (debug me) pichhli ~400 ghatnayen memory me rahti hain, taaki "REC" dabane se PEHLE ka haal bhi mile.
 * - REC dabane par: pehle ki ghatnayen + us waqt ki poori timeline, phir har tap / seek / play / badlav
 *   (kya badla: purana → naya) aur niyam-jaanch ("kya hona chahiye tha" vs "kya hua"). Dobara dabane par file ban jaati hai.
 * - Naya field Clip / Overlay / Voice / Timeline me jode to yahan ki `...Fields` suchi me bhi jodo, warna wo log me nahi dikhega.
 */
object EditorLog {
    var available by mutableStateOf(false)
    var recording by mutableStateOf(false); private set

    /** Host: poora text de kar file banata hai, path lautata hai. */
    var writer: ((text: String, audio: String?) -> String?)? = null
    /** Host: mic se aawaz record shuru / band (band karne par file ka naam; na bani to null). */
    var audioStart: (() -> Unit)? = null
    /** Device ki memory ek line me (RAM, heap, storage); REC shuru aur band par likhi jaati hai. */
    var memInfo: (() -> String)? = null
    private var memAtStart = ""
    var audioStop: (() -> String?)? = null
    /** Host: file ban jaane par (jaise Toast). */
    var onSaved: ((String) -> Unit)? = null
    var deviceInfo: String = ""

    private class E(val at: Long, val kind: String, val text: String)
    private val origin = TimeSource.Monotonic.markNow()
    private fun now() = origin.elapsedNow().inWholeMilliseconds
    private val ring = ArrayDeque<E>()
    private val session = ArrayList<E>()
    private var startedAt = 0L
    private var startSnapshot = ""
    private var lastSeek = -10.0
    private var expect: Triple<String, Long, Timeline?>? = null   // (kaam, kab, tap ke samay timeline)

    private fun add(kind: String, text: String, at: Long = now()) {
        val e = E(at, kind, text)
        ring.addLast(e); if (ring.size > 400) ring.removeFirst()
        if (recording) session.add(e)
    }

    /** Aam ghatna (tap, play, seek, panel...). */
    fun event(kind: String, text: String) {
        if (!available) return
        flushScrub()
        flushExpect(now())
        add(kind, text)
    }

    /** Preview me clip badli (chalte ya ruke hue): us clip par jo bhi laga hai (effect, animation, filter...) uska byora. */
    fun clipShown(i: Int, c: Clip, time: Double, playing: Boolean) {
        if (!available) return
        val plain = mapOf("speed" to 1.0, "volume" to 1.0, "opacity" to 1.0, "zoom" to 1.0, "panX" to 0.5, "panY" to 0.5, "rotate" to 0, "fadeIn" to 0.0, "fadeOut" to 0.0)
        val on = cf(c).filter { (k, v) -> k != "source" && k != "start" && show(v) !in setOf("''", "[]", "{}", "none", "false") && plain[k] != v }
        event("clip", "clip[$i] ${show(c.source)} shown at ${fmt(time)}s (${if (playing) "playing" else "paused"}): " + fields(on))
    }

    /** Neeche ke tool par tap. `key` = split / delete / duplicate ho to uska asar jaancha jaata hai. */
    fun tap(label: String, key: String? = null, current: Timeline? = null) {
        if (!available) return
        event("TAP", "tool \"${label.replace('\n', ' ')}\"")
        expect = key?.let { Triple(it, now(), current) }
    }

    // ungli se scrub karte waqt sainkdon SEEK: 0.6s se kam ke antar wale ek me jod do
    private var scrubFrom = 0.0; private var scrubTo = 0.0; private var scrubN = 0; private var scrubFirst = 0L; private var scrubLast = 0L
    fun seek(to: Double) {
        if (!available) return
        val n = now()
        if (scrubN > 0 && n - scrubLast < 600) { scrubTo = to; scrubN++; scrubLast = n; return }
        flushScrub()
        scrubFrom = to; scrubTo = to; scrubN = 1; scrubFirst = n; scrubLast = n
    }
    private fun flushScrub() {
        if (scrubN == 0) return
        val text = if (scrubN == 1) "playhead → ${fmt(scrubTo)}s"
            else "playhead ${fmt(scrubFrom)}s → ${fmt(scrubTo)}s (finger drag, $scrubN moves, ${fmt((scrubLast - scrubFirst) / 1000.0)}s)"
        scrubN = 0
        add(if (text.contains("finger")) "SCRUB" else "SEEK", text, scrubFirst)
    }

    /** Timeline badli (edit / undo / redo): kya badla aur niyam-jaanch. */
    fun change(before: History, after: History, time: Double, selected: Int) {
        if (!available) return
        flushScrub()
        val kind = when {
            after.past.size == before.past.size - 1 && after.future.size == before.future.size + 1 && after.present == before.past.lastOrNull() -> "UNDO"
            after.future.size == before.future.size - 1 && after.past.size == before.past.size + 1 && after.present == before.future.firstOrNull() -> "REDO"
            else -> "EDIT"
        }
        val lines = diff(before.present, after.present)
        val ctx = "at ${fmt(time)}s, clip #$selected"
        flushExpect(now(), after.present)
        add(kind, if (lines.isEmpty()) "$ctx — no visible change" else "$ctx\n" + lines.joinToString("\n") { "        $it" })
        val had = check(before.present).toSet()
        check(after.present).filter { it !in had }.forEach { add("WARN", "should not happen: $it") }
        expect?.let { (key, _, snap) ->
            val b = snap ?: before.present
            val msg = expectation(key, b, after.present)
            if (msg != null) add("WARN", msg)
            expect = null
        }
    }

    fun start(timeline: Timeline) {
        if (!available || recording) return
        flushScrub()
        memAtStart = runCatching { memInfo?.invoke() }.getOrNull().orEmpty()
        audioStart?.invoke()   // aawaz pehle shuru: log ka "0s" aawaz ke 0s se milta rahe
        startedAt = now(); session.clear(); lastSeek = -10.0
        startSnapshot = describe(timeline).joinToString("\n")
        recording = true
        add("REC", "recording started")
    }

    /** Roko aur file banao. */
    fun stop(timeline: Timeline) {
        if (!recording) return
        flushScrub()
        flushExpect(now())
        add("REC", "recording stopped")
        val endSnapshot = describe(timeline).joinToString("\n")
        val text = build(endSnapshot)
        recording = false; session.clear()
        val audio = audioStop?.invoke()
        val path = writer?.invoke(text, audio)
        if (path != null) onSaved?.invoke(path)
    }

    // ---- file ka text ----
    private fun rel(e: E, from: Long): String { val ms = e.at - from; return (if (ms < 0) "-" else "+") + fmt(abs(ms) / 1000.0) + "s" }
    private fun line(e: E, from: Long) = rel(e, from).padEnd(10) + e.kind.padEnd(6) + e.text
    private fun build(endSnapshot: String): String {
        val before = ring.filter { it.at <= startedAt && session.none { s -> s === it } }
        val during = session.toList()
        val warns = during.filter { it.kind == "WARN" }
        return buildString {
            appendLine("JugnuClip editor log")
            if (deviceInfo.isNotBlank()) appendLine(deviceInfo)
            if (memAtStart.isNotBlank()) appendLine("Memory at REC start: $memAtStart")
            runCatching { memInfo?.invoke() }.getOrNull()?.takeIf { it.isNotBlank() }?.let { appendLine("Memory at REC stop: $it") }
            appendLine("Times: seconds relative to the moment REC was pressed (negative = before).")
            appendLine()
            appendLine("=== 1. BEFORE REC (last ${before.size} events) ===")
            before.forEach { appendLine(line(it, startedAt)) }
            appendLine()
            appendLine("=== 2. TIMELINE WHEN REC WAS PRESSED ===")
            appendLine(startSnapshot)
            appendLine()
            appendLine("=== 3. WHAT HAPPENED (every tap / change, with old → new) ===")
            during.forEach { appendLine(line(it, startedAt)) }
            appendLine()
            appendLine("=== 4. TIMELINE WHEN REC STOPPED ===")
            appendLine(endSnapshot)
            appendLine()
            appendLine("=== 5. SUMMARY ===")
            appendLine("edits: ${during.count { it.kind == "EDIT" }}, undo: ${during.count { it.kind == "UNDO" }}, redo: ${during.count { it.kind == "REDO" }}, taps: ${during.count { it.kind == "TAP" }}")
            if (warns.isEmpty()) appendLine("Problems found automatically: none") else {
                appendLine("Problems found automatically (what should have been vs what happened): ${warns.size}")
                warns.forEach { appendLine("  " + line(it, startedAt)) }
            }
        }
    }

    // ---- "kya hona chahiye tha" ----
    private fun items(t: Timeline) = t.clips.count { !Ending.isBlank(it.source) } + t.overlays.size + t.voices.size   // khali ant apne aap aata-jata hai
    private fun expectation(key: String, b: Timeline, a: Timeline): String? = when (key) {
        "split" -> if (items(a) != items(b) + 1 || (a.clips.size != b.clips.size && abs(a.totalSeconds - b.totalSeconds) > 0.2))
            "EXPECTED after Split: one more piece and the same total length. ACTUAL: pieces ${items(b)} → ${items(a)}, length ${fmt(b.totalSeconds)}s → ${fmt(a.totalSeconds)}s" else null
        "delete" -> if (items(a) != items(b) - 1)
            "EXPECTED after Delete: one piece fewer. ACTUAL: pieces ${items(b)} → ${items(a)}" else null
        "duplicate" -> if (items(a) != items(b) + 1)
            "EXPECTED after Duplicate: one more piece. ACTUAL: pieces ${items(b)} → ${items(a)}" else null
        else -> null
    }

    /** Tap ke baad ~1.5s me koi badlav nahi aaya to batao (jis tap se badlav hona hi tha). */
    private fun flushExpect(at: Long, changed: Timeline? = null) {
        val (key, t0, _) = expect ?: return
        if (changed == null && at - t0 > 1500) { add("WARN", "EXPECTED a change after tapping \"$key\" but the timeline did not change"); expect = null }
    }

    // ---- niyam-jaanch ----
    fun check(t: Timeline): List<String> {
        val out = ArrayList<String>()
        val total = t.totalSeconds
        val e = 1e-6
        t.clips.forEachIndexed { i, c ->
            val n = "clip[$i]"
            if (c.duration < TimelineModel.MIN - e && !Ending.isBlank(c.source)) out += "$n duration ${fmt(c.duration)}s is below ${TimelineModel.MIN}s"
            if (c.speed < 0.3 - 1e-3 || c.speed > 4.0 + 1e-3) out += "$n speed ${fmt(c.speed)} is outside 0.3 … 4"
            if (c.volume < -e || c.volume > 1 + e) out += "$n volume ${fmt(c.volume)} is outside 0 … 1"
            if (c.opacity < -e || c.opacity > 1 + e) out += "$n opacity ${fmt(c.opacity)} is outside 0 … 1"
            if (c.start < -e) out += "$n start ${fmt(c.start)}s is negative"
            if (c.zoom < 1 - 1e-3) out += "$n zoom ${fmt(c.zoom)} is below 1"
            if (c.panX < -e || c.panX > 1 + e || c.panY < -e || c.panY > 1 + e) out += "$n pan (${fmt(c.panX)}, ${fmt(c.panY)}) is outside 0 … 1"
            if (c.source.isBlank()) out += "$n has no video / photo chosen"
            if (c.fadeIn + c.fadeOut > c.duration + 1e-3) out += "$n fade in + out (${fmt(c.fadeIn + c.fadeOut)}s) is longer than the clip (${fmt(c.duration)}s)"
            if (i > 0 && c.transition.isNotBlank() && c.transitionSeconds > minOf(c.duration, t.clips[i - 1].duration) + 1e-3)
                out += "$n transition ${fmt(c.transitionSeconds)}s is longer than the shorter neighbouring clip"
        }
        t.overlays.forEachIndexed { i, o ->
            val n = "overlay[$i]"
            if (o.start < -e) out += "$n starts at a negative time (${fmt(o.start)}s)"
            if (o.duration <= 0) out += "$n has zero or negative length"
            if (o.start + o.duration > total + 0.05) out += "$n ends at ${fmt(o.start + o.duration)}s, after the video ends (${fmt(total)}s)"
            if (o.width <= 0) out += "$n has zero width"
            if (o.opacity < -e || o.opacity > 1 + e) out += "$n opacity ${fmt(o.opacity)} is outside 0 … 1"
        }
        t.voices.forEachIndexed { i, v ->
            val n = "voice[$i]"
            if (v.start < -e) out += "$n starts at a negative time (${fmt(v.start)}s)"
            if (v.duration <= 0) out += "$n has zero or negative length"
            if (v.start + v.duration > total + 0.1) out += "$n ends at ${fmt(v.start + v.duration)}s, after the video ends (${fmt(total)}s)"
            if (v.total > 0 && v.from + v.duration > v.total + 0.05) out += "$n uses ${fmt(v.from + v.duration)}s of a ${fmt(v.total)}s recording"
        }
        return out
    }

    // ---- poori timeline ka text ----
    fun describe(t: Timeline): List<String> {
        val out = ArrayList<String>()
        out += "timeline: " + fields(tf(t))
        out += "total length ${fmt(t.totalSeconds)}s, ${t.clips.size} clip(s), ${t.overlays.size} overlay(s), ${t.voices.size} voice(s), ${t.captions.size} caption(s)"
        t.clips.forEachIndexed { i, c -> out += "clip[$i]: " + fields(cf(c)) }
        t.overlays.forEachIndexed { i, o -> out += "overlay[$i]: " + fields(of(o)) }
        t.voices.forEachIndexed { i, v -> out += "voice[$i]: " + fields(vf(v)) }
        check(t).forEach { out += "  ⚠ $it" }
        return out
    }
    private fun fields(f: List<Pair<String, Any?>>) = f.joinToString(", ") { "${it.first}=${show(it.second)}" }

    // ---- kya badla ----
    fun diff(a: Timeline, b: Timeline): List<String> {
        val out = ArrayList<String>()
        compare(out, "timeline", tf(a), tf(b))
        if (a.captions != b.captions) out += "captions: ${a.captions.size} → ${b.captions.size} (content changed)"
        list(out, "clip", a.clips, b.clips, ::cf)
        list(out, "overlay", a.overlays, b.overlays, ::of)
        list(out, "voice", a.voices, b.voices, ::vf)
        if (a.totalSeconds != b.totalSeconds) out += "total length ${fmt(a.totalSeconds)}s → ${fmt(b.totalSeconds)}s"
        return out
    }
    private fun compare(out: MutableList<String>, label: String, a: List<Pair<String, Any?>>, b: List<Pair<String, Any?>>) {
        val ch = a.indices.filter { a[it].second != b[it].second }.map { "${a[it].first} ${show(a[it].second)} → ${show(b[it].second)}" }
        if (ch.isNotEmpty()) out += "$label: " + ch.joinToString("; ")
    }
    private fun <T> list(out: MutableList<String>, name: String, a: List<T>, b: List<T>, f: (T) -> List<Pair<String, Any?>>) {
        if (a == b) return
        if (abs(a.size - b.size) == 1) {
            val small = if (a.size < b.size) a else b; val big = if (a.size < b.size) b else a
            var p = 0; while (p < small.size && small[p] == big[p]) p++
            if (big.drop(p + 1) == small.drop(p)) {
                out += "$name[$p] ${if (a.size < b.size) "ADDED" else "REMOVED"}: " + fields(f(big[p]))
                return
            }
            // jaise split: pehla tukda chhota hua + naya tukda juda. Peeche se milaan: naya tukda wahi jo bacha
            var s = 0; while (s < small.size && small[small.size - 1 - s] == big[big.size - 1 - s]) s++
            val p2 = big.size - 1 - s
            if (p2 >= 0 && p2 <= small.size) {
                for (i in 0 until minOf(p2, small.size - s)) if (small[i] != big[i]) compare(out, "$name[$i]", f(if (a.size < b.size) a[i] else big[i]), f(if (a.size < b.size) big[i] else small[i]))
                out += "$name[$p2] ${if (a.size < b.size) "ADDED" else "REMOVED"}: " + fields(f(big[p2]))
                return
            }
        }
        for (i in 0 until minOf(a.size, b.size)) if (a[i] != b[i]) compare(out, "$name[$i]", f(a[i]), f(b[i]))
        for (i in a.size until b.size) out += "$name[$i] ADDED: " + fields(f(b[i]))
        for (i in b.size until a.size) out += "$name[$i] REMOVED: " + fields(f(a[i]))
    }

    // ---- field suchiyan (naya field jodo to yahan bhi) ----
    private fun tf(t: Timeline) = listOf("format" to t.format, "music" to t.music, "canvas" to t.canvas, "captionStyle" to t.captionStyle, "export" to t.export, "limiter" to t.limiter, "hiddenRows" to t.hiddenRows)
    private fun cf(c: Clip) = listOf(
        "source" to c.source, "start" to c.start, "duration" to c.duration, "speed" to c.speed, "motion" to c.motion, "texts" to c.texts, "volume" to c.volume,
        "filter" to c.filter, "transition" to c.transition, "transitionSeconds" to c.transitionSeconds, "rotate" to c.rotate, "opacity" to c.opacity,
        "zoom" to c.zoom, "panX" to c.panX, "panY" to c.panY, "adjust" to c.adjust, "animIn" to c.animIn, "animOut" to c.animOut, "original" to c.original,
        "effects" to c.effects, "crop" to c.crop, "chroma" to c.chroma, "fadeIn" to c.fadeIn, "fadeOut" to c.fadeOut, "curve" to c.curve, "mask" to c.mask,
        "keys" to c.keys, "preMute" to c.preMute, "place" to c.place, "grade" to c.grade, "off" to c.off, "strength" to c.strength, "ease" to c.ease, "preset" to c.preset, "rest" to c.rest, "sound" to c.sound, "animSeconds" to c.animSeconds, "transitionAt" to c.transitionAt, "lut" to c.lut, "follow" to c.follow, "remade" to c.remade,
    )
    private fun of(o: Overlay) = listOf(
        "source" to o.source, "start" to o.start, "duration" to o.duration, "x" to o.x, "y" to o.y, "width" to o.width, "lane" to o.lane, "hidden" to o.hidden,
        "opacity" to o.opacity, "filter" to o.filter, "adjust" to o.adjust, "animIn" to o.animIn, "animOut" to o.animOut, "zoom" to o.zoom, "panX" to o.panX,
        "panY" to o.panY, "motion" to o.motion, "from" to o.from, "total" to o.total, "speed" to o.speed, "volume" to o.volume, "original" to o.original,
        "effects" to o.effects, "crop" to o.crop, "chroma" to o.chroma, "fadeIn" to o.fadeIn, "fadeOut" to o.fadeOut, "curve" to o.curve, "mask" to o.mask,
        "keys" to o.keys, "preMute" to o.preMute, "place" to o.place, "off" to o.off, "strength" to o.strength, "preset" to o.preset, "rest" to o.rest, "sound" to o.sound, "animSeconds" to o.animSeconds, "remade" to o.remade,
    )
    private fun vf(v: Voice) = listOf(
        "source" to v.source, "start" to v.start, "duration" to v.duration, "volume" to v.volume, "from" to v.from, "total" to v.total, "original" to v.original,
        "effects" to v.effects, "speed" to v.speed, "lane" to v.lane, "fadeIn" to v.fadeIn, "fadeOut" to v.fadeOut, "curve" to v.curve, "muted" to v.muted, "sound" to v.sound,
    )

    private fun fmt(d: Double): String = (round(d * 1000) / 1000.0).toString()
    private fun show(x: Any?): String = when (x) {
        null -> "none"
        is Double -> fmt(x)
        is String -> if (x.isEmpty()) "''" else if (x.contains('/')) x.substringAfterLast('/') else "\"$x\""
        is List<*> -> if (x.isEmpty()) "[]" else x.joinToString(" | ", "[", "]") { if (it is TextItem) "\"${it.text}\"(${it.color},${it.anim},${it.size})" else show(it) }
        is Map<*, *> -> if (x.isEmpty()) "{}" else x.entries.joinToString(", ", "{", "}") { "${it.key}=${show(it.value)}" }
        else -> x.toString().take(90)
    }
}
