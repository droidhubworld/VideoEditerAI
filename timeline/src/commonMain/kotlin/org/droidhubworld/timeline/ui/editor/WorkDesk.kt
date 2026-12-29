package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.model.*

/** Phone ke aawaz / samay wale tool; kram wahi jo `toolNow()` me 11 se aage. */
internal enum class Work { CLEAN, VOICE, EXTRACT, REVERSE, REPLACE, ORDER }
/** Khula tool. `kind`: 0 clip, 1 voiceover, 2 overlay. `base` = khulte waqt ki halat: har badlav usi par, isliye Undo ek hi kadam. */
internal data class ToolJob(val work: Work, val kind: Int, val index: Int, val base: History)

/** Phone: aawaz aur samay ke tools (design M114–M143) ka haal aur kaam; dikhna `PhoneWorkSheet` me. */
internal class WorkDesk(link: DeskLink) : Desk(link) {
    var job by mutableStateOf<ToolJob?>(null)
    var busy by mutableStateOf(-1)   // -1 = koi kaam nahi, warna pratishat
    var busyJob by mutableStateOf<kotlinx.coroutines.Job?>(null)
    var everyOne by mutableStateOf(false)   // "Apply to All"
    var compared by mutableStateOf<History?>(null)   // "Compare": saaf aawaz wali halat, asli sunte waqt
    var soundOff by mutableStateOf(false)   // Extract / Reverse: video ki aawaz band
    var original by mutableStateOf(false)   // Reverse: asli kram dikhana
    var straight by mutableStateOf(false)   // Reverse: aawaz seedhi
    var kept by mutableStateOf(Remake.AUDIO[0])   // Extract: file ka roop
    var pulledFile by mutableStateOf<String?>(null)
    val flipped = mutableMapOf<Int, String>()   // Reverse: clip -> ulti file
    var media by mutableStateOf<String?>(null)   // Replace: chuna hua
    var mediaLength by mutableStateOf(0.0)
    var keepEffects by mutableStateOf(true)
    var keepAudio by mutableStateOf(true)
    var browsing by mutableStateOf(false)
    var library by mutableStateOf<List<String>>(emptyList())
    var arranged by mutableStateOf<Timeline?>(null)   // Rearrange: abhi ka kram
    var order by mutableStateOf<List<Int>>(emptyList())
    /** (source, asli file, laga hua) */
    fun soundOf(t: Timeline, kind: Int, i: Int): Triple<String, String, String>? = when (kind) {
        1 -> t.voices.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
        2 -> t.overlays.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
        else -> t.clips.getOrNull(i)?.let { Triple(it.source, it.original, it.effects) }
    }
    fun withSound(t: Timeline, kind: Int, i: Int, to: String, keep: String, wanted: String): Timeline {
        val was = soundOf(t, kind, i)?.let { AudioFx.parse(it.second, it.third) } ?: return t
        return when (kind) {
            1 -> Voices.retime(t, i, was.tempo, AudioFx.parse(keep, wanted).tempo, to, keep, wanted)
            2 -> t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == i) o.copy(source = to, original = keep, effects = wanted) else o })
            else -> TimelineModel.update(t, i, t.clips[i].copy(source = to, original = keep, effects = wanted))
        }
    }
    fun fxOf(t: Timeline, kind: Int, i: Int) = soundOf(t, kind, i)?.let { AudioFx.parse(it.second, it.third) } ?: AudioFx.Fx()
    fun closeWork(keep: Boolean) {
        busyJob?.cancel(); busy = -1
        job?.let { if (!keep) onHistory(it.base) else compared?.let(::onHistory) }
        compared = null; job = null; browsing = false; arranged = null
    }
    
    /** Aawaz par `change` lagao (`all` = is tarah ki har cheez par); nayi file banne tak progress. */
    fun retune(all: Boolean, change: (AudioFx.Fx) -> AudioFx.Fx) {
        val open = job ?: return
        if (busy >= 0) return
        if (!host.canMakeFiles) return host.message(s.comingSoon)
        compared?.let(::onHistory)
        val start = compared?.present ?: current.present
        compared = null
        val targets = if (!all) listOf(open.index) else when (open.kind) {
            1 -> start.voices.indices.toList()
            2 -> start.overlays.indices.filter { start.overlays[it].isVideo }
            else -> start.clips.indices.filter { video(start.clips[it].source) }
        }
        if (playing) onPlay()
        link.stop()
        busy = 0
        busyJob = link.scope.launch {
            try {
                var t = start
                for ((n, k) in targets.withIndex()) {
                    val (source, was, effects) = soundOf(t, open.kind, k) ?: continue
                    val now = AudioFx.parse(was, effects)
                    val next = change(now)
                    if (next == now) continue
                    val from = was.ifEmpty { source }
                    val wanted = next.write()
                    val to = if (wanted.isEmpty()) from else host.resolve(t, from)?.let { host.processAudio(it, wanted) { p -> busy = (n * 100 + p) / targets.size } }
                    if (to == null) { host.message(s.cleanupFailed); return@launch }
                    t = withSound(t, open.kind, k, to, if (wanted.isEmpty()) "" else from, wanted)
                }
                if (job == open) { onHistory(if (t == open.base.present) open.base else open.base.push(t)); hear(open.kind, open.index) }
            } finally { busy = -1 }
        }
    }
    /** "Apply to All": chuni cheez ki setting sab par; hatane par baaki pehle jaisi. */
    fun spreadSound(all: Boolean) {
        val open = job ?: return
        everyOne = all
        val mine = fxOf(current.present, open.kind, open.index)
        if (all) retune(true) { if (open.work == Work.CLEAN) it.copy(clean = mine.clean, highpass = mine.highpass, enhance = mine.enhance, isolate = mine.isolate) else it.copy(voice = mine.voice, pitch = mine.pitch) }
        else soundOf(current.present, open.kind, open.index)?.let { onHistory(open.base.push(withSound(open.base.present, open.kind, open.index, it.first, it.second, it.third))) }
    }
    fun compare() {
        val open = job ?: return
        val held = compared
        if (held != null) { onHistory(held); compared = null }
        else soundOf(current.present, open.kind, open.index)?.takeIf { it.second.isNotEmpty() }?.let {
            compared = current
            onHistory(open.base.push(withSound(current.present, open.kind, open.index, it.second, "", "")))
        }
        hear(open.kind, open.index)
    }
    /** `base` me video ki aawaz alag voiceover patti par; `off` = video chup. */
    fun pulled(base: Timeline, kind: Int, i: Int, off: Boolean): Timeline = if (kind == 2) {
        val o = base.overlays[i]
        Voices.add(base.copy(overlays = base.overlays.mapIndexed { k, it -> if (k == i && off) o.copy(volume = 0.0) else it }),
            pulledFile?.let { Voice(it, o.start, o.duration, total = o.duration, sound = o.sound) } ?: Voice(o.source, o.start, o.duration, from = o.from, total = maxOf(o.total, o.from + o.duration), original = o.original, effects = o.effects, sound = o.sound))
    } else {
        val c = base.clips[i]
        val muted = if (off) TimelineModel.update(base, i, c.copy(volume = 0.0)) else base
        Voices.add(muted, pulledFile?.let { Voice(it, TimelineModel.starts(base)[i], c.duration, total = c.duration, sound = c.sound) } ?: Voice(c.source, TimelineModel.starts(base)[i], c.duration, from = c.start, total = c.start + c.duration, original = c.original, effects = c.effects, sound = c.sound))
    }
    /** Reverse ki halat dikhao: ulti (ya asli) file aur aawaz. */
    fun showFlip(all: Boolean, asBefore: Boolean, off: Boolean) {
        val open = job ?: return
        everyOne = all; original = asBefore; soundOff = off
        var t = open.base.present
        val targets = if (all && open.kind == 0) flipped.keys.toList() else listOf(open.index)
        for (k in targets) {
            val made = flipped[k].takeUnless { asBefore }
            if (open.kind == 2) t = t.copy(overlays = t.overlays.mapIndexed { j, o ->
                if (j != k) o else (if (made == null) o else o.copy(source = made, from = 0.0, total = o.duration * o.speed, original = "", effects = "")).let { if (off) it.copy(volume = 0.0) else it } })
            else t.clips.getOrNull(k)?.let { c ->
                val next = if (made == null) c else c.copy(source = made, start = 0.0, original = "", effects = "")
                t = TimelineModel.update(t, k, if (off) next.copy(volume = 0.0) else next)
            }
        }
        onHistory(if (t == open.base.present) open.base else open.base.push(t))
    }
    /** Jo ulti file abhi nahi bani, banao, phir dikhao. */
    fun flip(all: Boolean) {
        val open = job ?: return
        if (busy >= 0) return
        val t = open.base.present
        val targets = if (all && open.kind == 0) t.clips.indices.filter { video(t.clips[it].source) } else listOf(open.index)
        val todo = targets.filter { it !in flipped }
        if (todo.isEmpty()) return showFlip(all, false, soundOff)
        busy = 0
        busyJob = link.scope.launch {
            try {
                for ((n, k) in todo.withIndex()) {
                    val source = if (open.kind == 2) t.overlays.getOrNull(k)?.source else t.clips.getOrNull(k)?.source
                    val span = if (open.kind == 2) t.overlays.getOrNull(k)?.let { it.from to it.duration * it.speed } else t.clips.getOrNull(k)?.let { it.start to it.duration * it.speed }
                    val path = source?.let { host.resolve(t, it) }
                    val made = if (path == null || span == null) null else host.remake(path, span.first, span.second, if (straight) Remake.STRAIGHT else Remake.REVERSE) { p -> busy = (n * 100 + p) / todo.size }
                    if (made == null) { host.message(s.reverseFailed); if (flipped.isEmpty()) closeWork(false); return@launch }
                    flipped[k] = made
                }
                if (job == open) showFlip(all, false, soundOff)
            } finally { busy = -1 }
        }
    }
    /** Replace: chuni hui file clip me; "Keep effects" / "Keep audio" ke hisaab se. */
    fun swapMedia(source: String? = media, seconds: Double = mediaLength, effects: Boolean = keepEffects, audio: Boolean = keepAudio) {
        val open = job ?: return
        media = source; mediaLength = seconds; keepEffects = effects; keepAudio = audio
        if (source == null) return
        val t = open.base.present
        val old = t.clips.getOrNull(open.index) ?: return
        val speed = if (effects) old.speed else 1.0
        val room = if (!video(source) || seconds <= 0) old.duration else maxOf(TimelineModel.MIN, TimelineModel.round1(seconds / speed))
        var new = old.copy(source = source, original = "", effects = "", start = 0.0, duration = minOf(old.duration, room))
        if (!effects) Clip().let { plain ->
            new = new.copy(filter = plain.filter, motion = "none", adjust = plain.adjust, grade = plain.grade, transition = plain.transition, mask = plain.mask, opacity = plain.opacity, crop = null, curve = "", speed = 1.0, keys = "")
        }
        // purani aawaz: speed badli ho to alag nahi ho sakti
        val carry = audio && video(old.source) && old.volume > 0 && old.speed == 1.0 && old.curve.isEmpty()
        if (audio && video(old.source) && (old.speed != 1.0 || old.curve.isNotEmpty())) host.message(s.extractSpeed)
        var next = TimelineModel.update(t, open.index, if (carry) new.copy(volume = 0.0) else new)
        if (carry) next = Voices.add(next, Voice(old.source, TimelineModel.starts(t)[open.index], new.duration, from = old.start, total = old.start + old.duration, original = old.original, effects = old.effects))
        onHistory(open.base.push(next))
    }
    /** Rearrange: ek clip ko `from` se `to` par. */
    fun shift(from: Int, to: Int) {
        val open = job ?: return
        val now = arranged ?: open.base.present
        if (from !in order.indices || to !in order.indices || from == to) return
        val next = TimelineModel.move(now, from, to)
        arranged = next; order = order.toMutableList().also { it.add(to, it.removeAt(from)) }
        onHistory(if (next == open.base.present) open.base else open.base.push(next))
    }
    fun sortClips() {
        val open = job ?: return
        val names = open.base.present.clips.map { it.source.substringAfterLast('/').lowercase() }
        var now = arranged ?: open.base.present
        val ids = order.toMutableList()
        for ((to, id) in names.indices.sortedBy { names[it] }.withIndex()) {
            val from = ids.indexOf(id)
            if (from != to) { now = TimelineModel.move(now, from, to); ids.add(to, ids.removeAt(from)) }
        }
        arranged = now; order = ids
        onHistory(if (now == open.base.present) open.base else open.base.push(now))
    }
    fun finishOrder() {
        val open = job ?: return
        val at = order.indexOf(open.index)
        closeWork(true)
        if (at >= 0 && at != selected) onPicked(at)
    }
    fun openWork(work: Work, kind: Int, i: Int) {
        val t = current.present
        if (playing) onPlay()
        val span = when (kind) {
            1 -> t.voices.getOrNull(i)?.let { it.start to it.duration }
            2 -> t.overlays.getOrNull(i)?.let { it.start to it.duration }
            else -> t.clips.getOrNull(i)?.let { TimelineModel.starts(t)[i] to it.duration }
        } ?: return
        if (work != Work.ORDER) enter(time, span.first, span.second)?.let { onSeek(it) }
        everyOne = false; compared = null; original = false; soundOff = false; flipped.clear(); busy = -1; straight = false; kept = Remake.AUDIO[0]; pulledFile = null
        media = null; mediaLength = 0.0; keepEffects = true; keepAudio = true; arranged = null
        val open = ToolJob(work, kind, i, current)
        when (work) {
            Work.CLEAN -> {
                if (!host.canMakeFiles) return host.message(s.comingSoon)
                job = open
                if (fxOf(t, kind, i).clean == null) retune(false) { it.copy(clean = AudioFx.STRENGTH) }
            }
            Work.VOICE -> { if (!host.canMakeFiles) return host.message(s.comingSoon); job = open }
            Work.EXTRACT -> {
                val fast = if (kind == 2) t.overlays[i].let { it.speed != 1.0 || it.curve.isNotEmpty() } else t.clips[i].let { it.speed != 1.0 || it.curve.isNotEmpty() }
                if (kind == 0 && !video(t.clips[i].source)) return videoOnly()
                if (fast) return host.message(s.extractSpeed)
                job = open; soundOff = true
                onHistory(current.push(pulled(t, kind, i, true)))
            }
            Work.REVERSE -> {
                if (!host.canRemake(Remake.REVERSE)) return host.message(s.comingSoon)
                if (kind == 0 && !video(t.clips[i].source)) return videoOnly()
                job = open; flip(false)
            }
            Work.REPLACE -> job = open
            Work.ORDER -> { order = t.clips.indices.toList(); job = open }
        }
    }
    fun hear(kind: Int, i: Int) = link.hear(kind, i)
    /** Extract: `off` = video chup; `type` / `file` = nikali aawaz kis roop me (`null` = asli). */
    fun extracted(off: Boolean = soundOff, type: String = kept, file: String? = pulledFile) {
        val open = job ?: return
        soundOff = off; kept = type; pulledFile = file
        onHistory(open.base.push(pulled(open.base.present, open.kind, open.index, off)))
    }
    fun resetOrder() { val open = job ?: return; arranged = null; order = open.base.present.clips.indices.toList(); onHistory(open.base) }
}
