package org.droidhubworld.timeline.ui.mobile.track

import org.droidhubworld.timeline.ui.desktop.MediaLength
import androidx.compose.runtime.*
import kotlin.math.abs
import kotlin.math.roundToInt
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

internal const val PITCH = 64f
internal const val MOVE = 0
internal const val LEFT = 1
internal const val RIGHT = 2

internal data class VoiceEdge(val index: Int, val left: Boolean, val px: Float)
internal data class RowDrag(val lane: Int, val py: Float = 0f, val scroll: Float = 0f)   // ≡ se poori patti; py dp me
internal data class OverlayDrag(val index: Int, val mode: Int, val px: Float, val py: Float = 0f, val scroll: Float = 0f)

/** Clip dabakar pakdi gayi: `from` kaunsi, `x` pakadte waqt ungli (dp), `dx` kitni khiski. */
internal data class Held(val from: Int, val x: Float, val dx: Float = 0f) {
    fun target(last: Int) = (from + (dx / PITCH).roundToInt()).coerceIn(0, last)
}

/** Timeline editor ko kya batati hai. */
internal class TrackCalls(
    val zoom: (Float) -> Unit, val seek: (Double) -> Unit, val select: (Int) -> Unit, val commit: (Timeline) -> Unit, val moved: (Int) -> Unit,
    val text: (Int) -> Unit, val sound: () -> Unit, val transition: (Int) -> Unit, val add: () -> Unit, val overlay: () -> Unit, val pickOverlay: (Int) -> Unit,
    val caption: (Int) -> Unit, val voice: (Int) -> Unit, val moveVoice: (Int, Double) -> Unit, val trimVoice: (Int, Voice) -> Unit,
    /** (kaunsa, dabaya?): dabakar khinchne par false. */ val fx: (Int, Boolean) -> Unit = { _, _ -> },
    /** Apni patti wala text. */
    val word: (Int) -> Unit = {}, val cover: () -> Unit = {}, val graph: (Double) -> Unit = {},
)

/** Hamesha wahi `TrackCalls`, andar naya kaam: taaki poori timeline har badlav par bekaar me dobara na bane. */
@Composable
internal fun rememberCalls(fresh: TrackCalls): TrackCalls {
    val now by rememberUpdatedState(fresh)
    return remember {
        TrackCalls({ now.zoom(it) }, { now.seek(it) }, { now.select(it) }, { now.commit(it) }, { now.moved(it) }, { now.text(it) }, { now.sound() }, { now.transition(it) }, { now.add() }, { now.overlay() },
            { now.pickOverlay(it) }, { now.caption(it) }, { now.voice(it) }, { i, at -> now.moveVoice(i, at) }, { i, v -> now.trimVoice(i, v) }, { i, tap -> now.fx(i, tap) }, { now.word(it) }, cover = { now.cover() }, graph = { now.graph(it) })
    }
}

/**
 * Phone ki timeline ka haal: kya khinch raha hai, kitna scroll. Ungli ka hisaab (kinara kahan tikega, patti kahan giregi) bhi yahin;
 * dikhna alag-alag chhoti files me, taaki ek bada function phone ko dheema na kare.
 */
@Stable
internal class TrackDesk(val host: TimelineHost, val density: Float, first: Timeline, calls: TrackCalls, clock: () -> Double, zoom: Float, overlay: Int) {
    // har recomposition me taaza; ungli ke lambe kaam (drag) bhi yahin se abhi ka haal padhte hain
    var timeline by mutableStateOf(first)
    var calls by mutableStateOf(calls)
    var clock by mutableStateOf(clock)
    var zoom by mutableStateOf(zoom)
    var overlay by mutableStateOf(overlay)

    var bar by mutableStateOf<OverlayDrag?>(null)   // khinchti overlay patti
    var rowDrag by mutableStateOf<RowDrag?>(null)
    var held by mutableStateOf<Held?>(null)   // dabakar uthai main clip
    var trim by mutableStateOf<Pair<Boolean, Float>?>(null)   // main clip ka kinara: (baayan?, px)
    var voiceMove by mutableStateOf<Pair<Int, Float>?>(null)   // khisakti voiceover: (kaun, kitne px)
    var voiceEdge by mutableStateOf<VoiceEdge?>(null)
    var wordPick by mutableStateOf(-1)   // chuna text
    /** Chune text ki patti (samooh me sabse pehla). */
    fun wordLead(t: Timeline) = if (wordPick !in t.words.indices) -1 else Words.mates(t, wordPick).first()
    var down = false   // text mode: pattiyan upar se neeche ginti hain
    var wordDrag by mutableStateOf<OverlayDrag?>(null)
    var fxPick by mutableStateOf(-1)   // chuna effect
    var fxDrag by mutableStateOf<OverlayDrag?>(null)   // khinchta effect: (kaunsa, MOVE / LEFT / RIGHT, px)
    var videoY = 0f   // main video ki patti kahan hai (dp)
    var vscroll by mutableStateOf(0f)   // dp; 0 = neeche (aawaz) dikhe, badhao to upar ki pattiyan
    var vmax by mutableStateOf(0f)
    val scrolled get() = vscroll.coerceIn(0f, vmax)

    // trim ka kinara beat dot ke paas ho to wahin tikta hai (aur phone hilta hai)
    fun beatNear(at: Double) = PhoneFeel.stops(host, timeline).minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }

    /** Main clips ke jod (aur ant). Hilta kinara inke paas ho to beat aur doosri pattiyon se pehle yahin tike: warna 0.1 second ki khali jagah reh jati thi. */
    private fun joint(r: Timeline, at: Double) = (TimelineModel.starts(r) + r.totalSeconds).takeIf { PhoneFeel.snap }?.minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }
    /** Jod, warna beat / nishaan ya `points` me jo sabse paas. */
    private fun stick(r: Timeline, at: Double, points: List<Double>) = joint(r, at) ?: listOfNotNull(beatNear(at), points.takeIf { PhoneFeel.snap }?.minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }).minByOrNull { abs(it - at) }

    /** Video file kitni lambi; 0 = photo, rang wali clip, ya abhi pata nahi. */
    private fun fileLength(t: Timeline, source: String) = if (Cutout.isPhoto(source)) 0.0 else MediaLength.of(host.resolve(t, source))

    fun trimmed(r: Timeline, i: Int, t: Pair<Boolean, Float>): Timeline {
        var sec = (t.second / density / zoom).toDouble()
        val c = r.clips.getOrNull(i) ?: return r
        val end = TimelineModel.starts(r)[i] + c.duration   // baayan kinara khincho to bhi yahi seema khisakti hai
        beatNear(if (t.first) end - sec else end + sec)?.let { sec = if (t.first) end - it else it - end }
        return if (t.first) TimelineModel.trimStart(r, i, sec) else TimelineModel.setDuration(r, i, c.duration + sec, fileLength(r, c.source))
    }

    fun voiceTrim(shown: Timeline, i: Int, left: Boolean, px: Float): Voice? {
        var by = px / density / zoom.toDouble()
        val v = shown.voices.getOrNull(i) ?: return null
        val at = (if (left) v.start else v.start + v.duration) + by
        stick(shown, at, emptyList())?.let { by += it - at }
        return if (left) Voices.trimStart(shown, i, by) else Voices.trimEnd(shown, i, by, MediaLength.of(host.resolve(shown, v.source)))
    }

    /** Ungli chalte waqt ka nateeja (wahi jo chhodne par banega) aur hari lakeer ka samay. */
    fun dragged(r: Timeline, compact: Boolean): Pair<Timeline, Double?> {
        val d = bar ?: return r to null
        val o = r.overlays.getOrNull(d.index) ?: return r to null
        val own = TimelineModel.overlayLanes(r.overlays)
        val sec = (d.px / density / zoom).toDouble()
        val points = listOf(0.0, clock(), r.totalSeconds) + TimelineModel.starts(r) +
            r.overlays.filterIndexed { k, _ -> k != d.index }.flatMap { listOf(it.start, it.start + it.duration) }
        fun near(t: Double) = points.takeIf { PhoneFeel.snap }?.minByOrNull { abs(it - t) }?.takeIf { abs(it - t) * zoom <= 8 }
        fun edgeAt(t: Double) = stick(r, t, points)
        val end = o.start + o.duration
        val edge: Double   // jo kinara hil raha hai
        val next = when (d.mode) {
            MOVE -> {
                val free = o.start + sec
                // jod par jo sira pahunche wahi; koi na pahunche to pehle jaisa
                val ends = joint(r, free + o.duration); val head = if (joint(r, free) == null && ends != null) null else near(free)
                val tail = if (head == null) ends ?: near(free + o.duration) else null
                val start = (head ?: tail?.let { it - o.duration } ?: free).coerceIn(0.0, reach(r) - TimelineModel.OVER_MIN)
                edge = if (tail != null || head == null && d.px > 0) start + o.duration else start
                val up = ((d.py / density - (scrolled - d.scroll)) / ROW).roundToInt()
                o.copy(start = start, lane = (own[d.index] - up).coerceIn(0, (own.maxOrNull() ?: 0) + 1))
            }
            LEFT -> {
                val first = if (o.isVideo) maxOf(0.0, o.start - o.from / o.speed) else 0.0   // file ke shuru se pehle nahi
                val start = (edgeAt(o.start + sec) ?: (o.start + sec)).coerceIn(first, maxOf(first, end - TimelineModel.OVER_MIN)); edge = start
                o.copy(start = start, duration = end - start, lane = own[d.index], from = if (o.isVideo) maxOf(0.0, o.from + (start - o.start) * o.speed) else o.from,
                    keys = Keys.shift(o.keys, start - o.start), mask = MaskKeys.shift(o.mask, start - o.start), sound = SoundTune.shift(o.sound, start - o.start))
            }
            else -> {
                val whole = if (!o.isVideo) 0.0 else if (o.total > 0) o.total else fileLength(r, o.source)
                val last = if (whole > 0) o.start + (whole - o.from) / o.speed else Double.MAX_VALUE
                val stop = maxOf(o.start + TimelineModel.OVER_MIN, minOf(last, reach(r), edgeAt(end + sec) ?: (end + sec))); edge = stop
                o.copy(duration = stop - o.start, lane = own[d.index])
            }
        }
        return TimelineModel.placeOverlay(r, d.index, next, compact, room = Ending.ROOM) to edge
    }
    /** Overlay aur text main video ke ant se itna aage tak khinch sakte hain. */
    private fun reach(r: Timeline) = Ending.real(r) + Ending.ROOM

    /** Ungli chalte waqt text kahan, aur hilta kinara. */
    fun wordDragged(r: Timeline): Pair<Timeline, Double?> {
        val d = wordDrag ?: return r to null
        val w = r.words.getOrNull(d.index) ?: return r to null
        val sec = (d.px / density / zoom).toDouble()
        val points = listOf(0.0, clock(), r.totalSeconds) + TimelineModel.starts(r) + Words.mates(r, d.index).toSet().let { m -> r.words.filterIndexed { k, _ -> k !in m } }.flatMap { listOf(it.start, it.end) }
        fun near(t: Double) = stick(r, t, points)
        if (d.mode == MOVE) {
            val head = near(w.start + sec); val tail = if (head == null) near(w.end + sec) else null
            val up = -((d.py / density - (scrolled - d.scroll)) / AUDIO_STEP).roundToInt() * if (down) -1 else 1
            val next = Words.move(r, d.index, (head ?: tail?.minus(w.duration) ?: (w.start + sec)).coerceAtMost(reach(r) - TimelineModel.MIN), up); val at = next.words[d.index]
            return next to if (tail != null || head == null && d.px > 0) at.end else at.start
        }
        val left = d.mode == LEFT; val to = (if (left) w.start else w.end) + sec
        val next = Words.trim(r, d.index, left, (near(to) ?: to).coerceAtMost(reach(r))); val at = next.words[d.index]
        return next to if (left) at.start else at.end
    }
    fun finishWord() { if (wordDrag != null) calls.commit(Words.settle(wordDragged(timeline).first)); wordDrag = null }

    /** Ungli chalte waqt effect kahan, aur hilta kinara. */
    fun fxDragged(r: Timeline): Pair<Timeline, Double?> {
        val d = fxDrag ?: return r to null
        val f = r.fx.getOrNull(d.index) ?: return r to null
        val sec = (d.px / density / zoom).toDouble(); val end = f.start + f.duration
        val points = listOf(0.0, clock(), r.totalSeconds) + TimelineModel.starts(r)
        fun near(t: Double) = stick(r, t, points)
        if (d.mode == MOVE) {
            val head = near(f.start + sec); val tail = if (head == null) near(end + sec) else null
            val next = FxTrack.move(r, d.index, head ?: tail?.minus(f.duration) ?: (f.start + sec)); val at = next.fx[d.index]
            return next to if (tail != null || head == null && d.px > 0) at.start + at.duration else at.start
        }
        val left = d.mode == LEFT; val to = (if (left) f.start else end) + sec
        val next = FxTrack.trim(r, d.index, left, near(to) ?: to); val at = next.fx[d.index]
        return next to if (left) at.start else at.start + at.duration
    }
    fun finishFx() { if (fxDrag != null) calls.commit(fxDragged(timeline).first); fxDrag = null }

    fun finishBar() {
        bar?.let { calls.commit(dragged(timeline, true).first) }
        bar = null
    }

    /** Dabakar uthai clip chhodi: nayi jagah par. */
    fun drop() {
        held?.let { h ->
            val to = h.target(timeline.clips.lastIndex)
            if (to != h.from) calls.commit(TimelineModel.move(timeline, h.from, to))
            calls.moved(to)
        }
        held = null
    }

    /** Uthai patti kitni hili (dp, neeche = +), scroll ko jodkar, sire ki pattiyon tak seemit. */
    fun lift(d: RowDrag, count: Int) = (d.py - (scrolled - d.scroll)).coerceIn(-ROW * maxOf(0, count - 1 - d.lane), ROW * d.lane)
    fun target(d: RowDrag, count: Int) = (d.lane - (lift(d, count) / ROW).roundToInt()).coerceIn(0, maxOf(0, count - 1))
}
