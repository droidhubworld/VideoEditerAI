package org.droidhubworld.timeline.ui.desktop

import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.inspector.soundName
import androidx.compose.ui.graphics.Path
import org.droidhubworld.timeline.ui.desktop.inspector.presetName
import org.droidhubworld.timeline.ui.desktop.inspector.transitionName
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import org.droidhubworld.timeline.ui.mobile.track.KeyMarks
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Desktop timeline ke kaam (phone wale hi; sirf dikhne aur chhoone ka tareeka alag). */
internal class DeskTrackActions(
    val zoom: (Float) -> Unit, val seek: (Double) -> Unit, val select: (Int) -> Unit, val commit: (Timeline) -> Unit, val moved: (Int) -> Unit,
    val pickOverlay: (Int) -> Unit, val pickVoice: (Int) -> Unit, val moveVoice: (Int, Double) -> Unit, val trimVoice: (Int, Voice) -> Unit,
    /** Clip `i` ka `line` wala text / effect / uske shuru ka jod / preset chuno. */
    val text: (Int, Int) -> Unit, val preset: (Int) -> Unit, val caption: (Int) -> Unit, val transition: (Int) -> Unit, val add: () -> Unit, val addOverlay: () -> Unit, val soon: () -> Unit,
    /** Patti ke sar wale button (aankh, awaaz, tala): tala lagi patti par bhi chalte hain. */
    val flag: (Timeline) -> Unit, val effects: (Int) -> Unit, val addVoice: () -> Unit, val addSound: () -> Unit, val clear: () -> Unit,
)

private const val HEADS = 184
internal const val DESK_HEADS = HEADS + 1
private const val PAD = 10f        // samay 0 se pehle thodi jagah (baayen handle ke liye)
private const val TILE = 96f         // tasveer aane se pehle thumbnail ki chaudai
private val STEPS = listOf(1, 2, 5, 10, 15, 30, 60, 120, 300, 600, 1800, 3600)
internal const val DESK_ZOOM_MAX = 200f

/** Sabse chhota zoom: poori timeline khidki me aa jaye (chhoti timeline par 20). */
internal fun deskZoomMin(total: Double, view: Float) = if (total <= 0) 20f else ((view - 90f) / total.toFloat()).coerceIn(0.02f, 20f)
private val RULER = 26.dp
private val PHOTO = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
private val AUDIO_BACK = Color(0xFF2A2E38)
private val OVERLAY_BACK = Color(0xFF3B3560)
private val EFFECT_BACK = Color(0xFF1F5A57)
private const val EMPTY = 28   // khali patti

private class Trim(val left: Boolean, val px: Float)
private class Move(val index: Int, val px: Float, val py: Float = 0f)
private class Edge(val index: Int, val left: Boolean, val px: Float)

/** Mouse se abhi kya khinch raha hai (null = kuchh nahi). */
@Stable
private class DeskPull {
    var trim by mutableStateOf<Trim?>(null)
    var clipMove by mutableStateOf<Move?>(null)
    var overMove by mutableStateOf<Move?>(null)
    var overEdge by mutableStateOf<Edge?>(null)
    var voiceMove by mutableStateOf<Move?>(null)
    var voiceEdge by mutableStateOf<Edge?>(null)
    var voiceFade by mutableStateOf<Triple<Int, Boolean, Double>?>(null)   // fade ka gola khinch rahe: patti, shuru wala?, second
    var textMove by mutableStateOf<Pair<Int, Float>?>(null)   // chuna hua text: -1 baayan kinara, 0 poora, 1 daayan; pixel
    var laneMove by mutableStateOf<Move?>(null)
}

/** Kisi cheez ka sirf utna hissa jo khidki ke aas-paas hai: `x`, `w` dp me; `skip` = shuru ka kitna dp chhoda. */
private class Span(val x: Float, val w: Float, val skip: Float)

/**
 * Baayen patti ke naam (tike hue), daayen samay. Upar se: overlay, text, captions, video, awaaz, music.
 * Do ungli / wheel = aage-peechhe; Cmd ya Ctrl + wheel = zoom; ruler khincho = playhead.
 * `time` lambda hai aur sirf offset me padha jata hai, isliye chalte waqt kuch dobara nahi banta.
 */
@Composable
internal fun DeskTimeline(
    host: TimelineHost, timeline: Timeline, time: () -> Double, selected: Int, overlay: Int, voicePick: Int, pps: Float,
    act: DeskTrackActions, modifier: Modifier, snap: Boolean = true, beats: Boolean = true, drag: MediaDrag = remember { MediaDrag() },
    /** "Select all": sab par peela ghera. */
    all: Boolean = false,
    part: Picked? = null,
    /** Right-click: poori window me jagah; true = kisi cheez par (wo chun li gayi), false = khali jagah. */
    onMenu: (Offset, Boolean) -> Unit = { _, _ -> },
) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val tools = s.deskTools.split(',')
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(timeline)
    val actions by rememberUpdatedState(act)
    val zoom by rememberUpdatedState(pps)
    val clock by rememberUpdatedState(time)
    var from by remember { mutableStateOf(0.0) }        // baayen kinare par kaunsa second
    var view by remember { mutableStateOf(800f) }       // samay wale hisse ki chaudai (dp)
    val pull = remember { DeskPull() }   // abhi kya khinch raha hai

    val sticky by rememberUpdatedState(snap)
    val dots by rememberUpdatedState(snap && beats)
    fun beatNear(at: Double) = if (!dots) null else BeatCache.all(host, current).minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }
    fun sec(px: Float) = (px / density / zoom).toDouble()
    // right-click: cheez chuno; playhead pehle se uske andar ho to wahin rahe, warna jahan dabaya
    val every by rememberUpdatedState(all)
    val menu by rememberUpdatedState(onMenu)
    fun menuOn(start: Double, length: Double, clicked: Double, window: Offset, pick: () -> Unit) {
        val stay = clock().takeIf { it >= start && it < start + length } ?: clicked
        if (!every) { pick(); actions.seek(stay.coerceIn(0.0, current.totalSeconds)) }
        menu(window, true)
    }
    fun menuOff(x: Float, window: Offset) { actions.clear(); actions.seek((from + (x / density - PAD) / zoom).coerceIn(0.0, current.totalSeconds)); menu(window, false) }
    fun maxFrom() = maxOf(0.0, current.totalSeconds - (view - 90f) / zoom)
    fun pan(dp: Float) { from = (from + dp / zoom).coerceIn(0.0, maxFrom()) }
    LaunchedEffect(pps, timeline.totalSeconds, view) { from = from.coerceIn(0.0, maxFrom()) }
    // playhead bahar jane lage to timeline saath chale (haath se sarkana waisa hi rahe)
    LaunchedEffect(Unit) {
        snapshotFlow { clock() }.collect { t ->
            val x = (t - from) * zoom
            if (x < 0 || x > view - 60f) from = (t - (if (x < 0) view * 0.2f else view * 0.1f) / zoom).coerceIn(0.0, maxFrom())
        }
    }

    // ---- khinchte waqt ka haal (chhodne par yahi banta hai) ----
    fun markNear(r: Timeline, at: Double) = if (!sticky) null else r.markers.minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }
    current.clips.getOrNull(selected)?.source?.let { host.resolve(current, it) }?.let { path -> LaunchedEffect(path) { if (path.substringAfterLast('.').lowercase() !in PHOTO) MediaLength.load(host, path) } }
    fun trimmed(r: Timeline, t: Trim): Timeline {
        val c = r.clips.getOrNull(selected) ?: return r
        var by = sec(t.px)
        val end = TimelineModel.starts(r)[selected] + c.duration
        val edge = if (t.left) end - by else end + by
        (beatNear(edge) ?: markNear(r, edge))?.let { by = if (t.left) end - it else it - end }
        val whole = MediaLength.of(host.resolve(r, c.source))   // 0 = photo, ya abhi pata nahi
        if (!t.left && by > 0 && whole > 0) by = minOf(by, maxOf(0.0, (whole - c.start) / c.speed - c.duration))
        return if (t.left) TimelineModel.trimStart(r, selected, by) else TimelineModel.setDuration(r, selected, c.duration + by)
    }
    fun near(r: Timeline, at: Double, except: Int): Double? {
        if (!sticky) return null
        val points = listOf(0.0, clock(), r.totalSeconds) + r.markers + TimelineModel.starts(r) + r.overlays.filterIndexed { k, _ -> k != except }.flatMap { listOf(it.start, it.start + it.duration) }
        return points.minByOrNull { abs(it - at) }?.takeIf { abs(it - at) * zoom <= 8 }
    }
    fun overlayMoved(r: Timeline, m: Move, lanes: List<Int>): Timeline {
        val o = r.overlays.getOrNull(m.index) ?: return r
        val free = o.start + sec(m.px)
        val start = (near(r, free, m.index) ?: near(r, free + o.duration, m.index)?.let { it - o.duration } ?: free).coerceIn(0.0, maxOf(0.0, r.totalSeconds - o.duration))
        val up = (-m.py / density / LANE).roundToInt()   // upar wali patti ka number bada
        return TimelineModel.placeOverlay(r, m.index, o.copy(start = start, lane = (lanes[m.index] + up).coerceIn(0, (lanes.maxOrNull() ?: 0) + 1)), false)
    }
    fun overlayResized(r: Timeline, e: Edge, lanes: List<Int>): Timeline {
        val o = r.overlays.getOrNull(e.index) ?: return r
        val by = sec(e.px)
        val end = o.start + o.duration
        val next = if (e.left) {
            val first = if (o.isVideo) maxOf(0.0, o.start - o.from / o.speed) else 0.0
            val start = (beatNear(o.start + by) ?: near(r, o.start + by, e.index) ?: (o.start + by)).coerceIn(first, maxOf(first, end - TimelineModel.MIN))
            o.copy(start = start, duration = end - start, lane = lanes[e.index], from = if (o.isVideo) maxOf(0.0, o.from + (start - o.start) * o.speed) else o.from, keys = Keys.shift(o.keys, start - o.start), mask = MaskKeys.shift(o.mask, start - o.start), sound = SoundTune.shift(o.sound, start - o.start))
        } else {
            val last = if (o.isVideo && o.total > 0) o.start + (o.total - o.from) / o.speed else Double.MAX_VALUE
            val stop = maxOf(o.start + TimelineModel.MIN, minOf(last, r.totalSeconds, beatNear(end + by) ?: near(r, end + by, e.index) ?: (end + by)))
            o.copy(duration = stop - o.start, lane = lanes[e.index])
        }
        return TimelineModel.placeOverlay(r, e.index, next, false)
    }
    /** Khinchi hui awaaz kahan rukegi: shuru ya ant kisi kinare / nishaan ke paas ho to usi par. */
    fun voiceStart(r: Timeline, v: Voice, px: Float): Double {
        val free = v.start + sec(px)
        return (near(r, free, -1) ?: near(r, free + v.duration, -1)?.let { it - v.duration } ?: free).coerceIn(0.0, maxOf(0.0, r.totalSeconds - 0.3))
    }
    fun voiceTrimmed(r: Timeline, e: Edge): Voice? {
        val v = r.voices.getOrNull(e.index) ?: return null
        var by = sec(e.px)
        val at = (if (e.left) v.start else v.start + v.duration) + by
        (beatNear(at) ?: markNear(r, at))?.let { by += it - at }
        return if (e.left) Voices.trimStart(r, e.index, by) else Voices.trimEnd(r, e.index, by)
    }

    /** Chuna hua text clip ke andar khiska / chhota hua. */
    fun textMoved(r: Timeline, m: Pair<Int, Float>): Timeline {
        val at = part ?: return r
        val c = r.clips.getOrNull(at.clip) ?: return r
        val look = c.texts.getOrNull(at.line)?.style ?: return r
        val first = TimelineModel.starts(r)[at.clip]
        val a = look.from; val b = if (look.till > 0) minOf(look.till, c.duration) else c.duration
        val by = sec(m.second)
        fun snapTo(t: Double) = (beatNear(first + t) ?: near(r, first + t, -1))?.let { it - first } ?: t
        val (from, till) = when (m.first) {
            -1 -> snapTo(a + by).coerceIn(0.0, maxOf(0.0, b - .3)) to b
            1 -> a to snapTo(b + by).coerceIn(minOf(c.duration, a + .3), c.duration)
            else -> snapTo(a + by).coerceIn(0.0, maxOf(0.0, c.duration - (b - a))).let { it to it + (b - a) }
        }
        return TimelineModel.update(r, at.clip, c.copy(texts = c.texts.mapIndexed { k, t -> if (k == at.line) t.styled { it.copy(from = from, till = if (till >= c.duration - .02) 0.0 else till) } else t }))
    }

    val lanes = TimelineModel.overlayLanes(timeline.overlays)
    val shown = pull.trim?.let { trimmed(timeline, it) }
        ?: pull.textMove?.let { textMoved(timeline, it) }
        ?: pull.overMove?.let { overlayMoved(timeline, it, lanes) }
        ?: pull.overEdge?.let { overlayResized(timeline, it, lanes) }
        ?: timeline
    val shownLanes = TimelineModel.overlayLanes(shown.overlays)
    val laneCount = maxOf((shownLanes.maxOrNull() ?: -1) + 1, 1)
    val starts = TimelineModel.starts(shown)
    // har tarah ki awaaz apni pattiyon par: video se nikali, record ki hui, gaane
    fun rows(kind: Sound) = shown.voices.indices.filter { Locks.sound(shown.voices[it]) == kind }.groupBy { shown.voices[it].lane }.entries.sortedBy { it.key }.map { it.value }
    val words = shown.clips.maxOfOrNull { it.texts.size } ?: 0
    val said = shown.captionStyle.isNotEmpty() && shown.captions.isNotEmpty()
    val music = shown.music?.takeIf { it.isNotBlank() }
    // sirf itne second ke aas-paas ki cheezein banao (bade project par bhi halka rahe)
    val page by remember(pps) { derivedStateOf { floor(from * zoom / 400f).toInt() } }
    val lowSec = (page - 1) * 400f / pps
    val highSec = (page + 1) * 400f / pps + view / pps + 1

    fun left(t: Double) = (PAD + t * pps).toFloat()
    fun wide(seconds: Double) = (seconds * pps).toFloat().coerceAtLeast(2f)
    val shift = Modifier.offset { IntOffset((-from * pps).toFloat().dp.roundToPx(), 0) }
    // baayen se shuru, khidki se chauda: `requiredWidth` lambi timeline ko beech me rakh deta tha aur sab baayen khisak jata tha
    val content = Modifier.fillMaxHeight().wrapContentWidth(Alignment.Start, unbounded = true).width((view + 2400f).dp).then(shift)

    /** Ghanton lambi clip poori chaudai me nahi banti (Compose ki seema): sirf dikhne wala hissa. */
    fun span(start: Double, duration: Double): Span {
        val a = start.coerceIn(lowSec.toDouble(), highSec.toDouble())
        val b = (start + duration).coerceIn(lowSec.toDouble(), highSec.toDouble())
        return Span(left(a), wide(b - a), ((a - start) * pps).toFloat().coerceAtLeast(0f))
    }

    /** Naam hamesha dikhne wale baayen kinare par rahe, chahe cheez ka shuru bahar ho. */
    fun stick(part: Span) = Modifier.offset { IntOffset(((from * pps).toFloat() - part.x + 2f).coerceIn(0f, maxOf(0f, part.w - 60f)).dp.roundToPx(), 0) }

    /** Ek patti: baayen naam aur button, daayen uska samay wala hissa. */
    @Composable
    fun track(height: Int, icon: Icon, name: String, head: Modifier = Modifier, locked: Boolean = false, buttons: @Composable RowScope.() -> Unit = {}, body: @Composable BoxScope.() -> Unit) {
        Row(Modifier.fillMaxWidth().height(height.dp)) {
            Row(Modifier.width(HEADS.dp).fillMaxHeight().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).fillMaxHeight().then(head), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EdIcon(icon, 15.dp, Ed.Dim)
                    Text(name, color = Ed.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                buttons()
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Ed.Line))
            Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()
                .pointerInput(Unit) { detectTapGestures { p ->   // khali jagah: chunav hatao aur wahin jao
                    actions.select(-1); actions.pickOverlay(-1)
                    actions.seek((from + (p.x / density - PAD) / zoom).coerceIn(0.0, current.totalSeconds))
                } }.rightClick(deep = false) { at, window -> menuOff(at.x, window) }) {
                Box(content, content = body)
                // tala: tirchhi lakeerein, aur neeche ki cheezein mouse se nahi pakdi jaati (click = sirf playhead)
                if (locked) Canvas(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { p -> actions.seek((from + (p.x / density - PAD) / zoom).coerceIn(0.0, current.totalSeconds)) } }.rightClick { at, window -> menuOff(at.x, window) }) {
                    drawRect(Color(0x55000000))
                    val gap = 10.dp.toPx()
                    var x = -size.height
                    while (x < size.width) { drawLine(Color(0x22FFFFFF), Offset(x, size.height), Offset(x + size.height, 0f), 1.dp.toPx()); x += gap }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line.copy(alpha = 0.6f)))
    }

    /** Peele kinare: khinch kar chhota / bada. */
    @Composable
    fun handle(x: Float, onLeft: Boolean, key: Any, onStart: () -> Unit, onBy: (Float) -> Unit, onEnd: (Boolean) -> Unit) {
        val edge = if (DeskLayout.touch) 20f else 9f   // ungli ke liye chauda
        val start by rememberUpdatedState(onStart); val by by rememberUpdatedState(onBy); val end by rememberUpdatedState(onEnd)
        Box(Modifier.zIndex(3f).offset(x = (if (onLeft) x - edge else x).dp).width(edge.dp).fillMaxHeight().padding(vertical = 2.dp)
            .clip(if (onLeft) RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp) else RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
            .background(Ed.Accent).pointerHoverIcon(PointerIcon.Hand).pointerInput(key) {
                detectHorizontalDragGestures(onDragStart = { start() }, onDragEnd = { end(true) }, onDragCancel = { end(false) }) { change, dx -> change.consume(); by(dx) }
            }, contentAlignment = Alignment.Center) { Box(Modifier.width(2.dp).height(12.dp).background(Color(0xFF5A4300))) }
    }

    /** Ek awaaz patti: khincho, kinare se chhota / bada, asli lehar aur beat ke dot. */
    @Composable
    fun soundTrack(icon: Icon, name: String, ids: List<Int>) {
        val quiet = ids.all { shown.voices[it].muted }
        val shut = ids.any { shown.voices[it].locked }
        fun set(change: (Voice) -> Voice) = actions.flag(current.copy(voices = current.voices.mapIndexed { k, v -> if (k in ids) change(v) else v }))
        track(AUDIO, icon, name, locked = shut, buttons = {
            HeadGap()
            HeadButton(if (quiet) Icon.Mute else Icon.Speaker, quiet) { set { it.copy(muted = !quiet) } }
            LockButton(shut) { actions.clear(); set { it.copy(locked = !shut) } }
        }) {
            ids.forEach { i -> key(i) {
                val saved = shown.voices[i]
                val v = (pull.voiceEdge?.takeIf { it.index == i }?.let { voiceTrimmed(shown, it) } ?: saved).let { o ->
                    pull.voiceFade?.takeIf { it.first == i }?.let { f -> if (f.second) o.copy(fadeIn = f.third) else o.copy(fadeOut = f.third) } ?: o
                }
                val on = all || i == voicePick
                val by = pull.voiceMove?.takeIf { it.index == i }?.let { ((voiceStart(shown, saved, it.px) - saved.start) * pps).toFloat() } ?: 0f
                val part = span(v.start, v.duration)
                val x = left(v.start) + by
                val w = wide(v.duration)
                val song = BeatCache.path(host, timeline, saved.source)
                LaunchedEffect(song) { if (song != null) BeatCache.load(host, song) }
                val shape = RoundedCornerShape(6.dp)
                Box(Modifier.offset(x = (part.x + by).dp).width(part.w.dp).fillMaxHeight().padding(vertical = 2.dp, horizontal = 0.5.dp).alpha(if (v.muted) .45f else 1f).clip(shape).background(AUDIO_BACK)
                    .border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else Color(0x33FFFFFF), shape).pointerHoverIcon(PointerIcon.Hand)
                    .rightClick { at, window -> menuOn(v.start, v.duration, v.start + (at.x / density + part.skip) / pps, window) { actions.pickVoice(i) } }
                    .pointerInput(i) { detectTapGestures { if (voicePick != i) actions.pickVoice(i) } }
                    .pointerInput(i, saved, pps) {
                        detectHorizontalDragGestures(
                            onDragStart = { pull.voiceMove = Move(i, 0f) }, onDragCancel = { pull.voiceMove = null },
                            onDragEnd = { val px = pull.voiceMove?.px ?: 0f; pull.voiceMove = null; actions.moveVoice(i, voiceStart(current, saved, px)) },
                        ) { change, dx -> change.consume(); pull.voiceMove = pull.voiceMove?.let { Move(i, it.px + dx) } }
                    }) {
                    if (beats) {
                        Waveform(host, host.resolve(shown, v.source), part.skip, part.w, pps, v.duration, v.volume.toFloat()) { v.from + it }
                        Canvas(Modifier.fillMaxSize()) {
                            var last = -100.0   // dot aapas me na milein: bahut chhote zoom par kuchh chhodo
                            for (b in BeatCache.of(song, saved)) if (b >= v.from && b <= v.from + v.duration && (b - last) * pps >= 7) {
                                last = b
                                drawCircle(BEAT_COLORS[DeskLayout.dot], 2.5.dp.toPx(), Offset((((b - v.from) * pps).toFloat() - part.skip).dp.toPx(), size.height - 4.dp.toPx()))
                            }
                        }
                    }
                    // fade: aawaz kahan se uthti aur kahan girti hai
                    if (v.fadeIn > 0 || v.fadeOut > 0) Canvas(Modifier.fillMaxSize()) {
                        val end = ((v.duration * pps).toFloat() - part.skip).dp.toPx(); val begin = (-part.skip).dp.toPx()
                        fun wedge(at: Float, to: Float) = Path().apply { moveTo(at, 0f); lineTo(to, 0f); lineTo(at, size.height); close() }
                        if (v.fadeIn > 0) { val x = begin + (v.fadeIn * pps).toFloat().dp.toPx(); drawPath(wedge(begin, x), Color(0x88000000)); drawLine(Ed.Accent, Offset(begin, size.height), Offset(x, 0f), 1.5.dp.toPx()) }
                        if (v.fadeOut > 0) { val x = end - (v.fadeOut * pps).toFloat().dp.toPx(); drawPath(wedge(end, x), Color(0x88000000)); drawLine(Ed.Accent, Offset(x, 0f), Offset(end, size.height), 1.5.dp.toPx()) }
                    }
                    VolumeLine(v.sound, pps, v.duration, part.skip)
                    Text(soundName(shown, v, s),
                        stick(part).padding(start = 6.dp, top = 1.dp), color = Color.White, fontSize = 10.sp, maxLines = 1)
                }
                // fade ke gole: upar ke kone se andar khincho
                if (i == voicePick && !shut && wide(v.duration) > 40f) for (start in listOf(true, false)) key(start) {
                    val now = if (start) v.fadeIn else v.fadeOut
                    val most = minOf(Loudness.MAX_FADE, v.duration / 2)
                    val at = x + (if (start) wide(now.coerceAtMost(most)) else w - wide(now.coerceAtMost(most)))
                    val live by rememberUpdatedState(now)
                    Box(Modifier.zIndex(4f).offset(x = (at - 6f).dp).padding(top = 2.dp).size(12.dp).clip(CircleShape).background(Ed.Accent).border(2.dp, Ed.Deep, CircleShape).pointerHoverIcon(PointerIcon.Hand).pointerInput(i, start, pps) {
                        var from = 0.0; var moved = 0f
                        fun value() = TimelineModel.round1((from + (if (start) moved else -moved) / density / pps).coerceIn(0.0, most))
                        fun put() = current.copy(voices = current.voices.mapIndexed { k, o -> if (k != i) o else if (start) o.copy(fadeIn = value()) else o.copy(fadeOut = value()) })
                        detectHorizontalDragGestures(onDragStart = { from = live; moved = 0f; pull.voiceFade = null }, onDragEnd = { pull.voiceFade?.let { actions.commit(put()) }; pull.voiceFade = null }, onDragCancel = { pull.voiceFade = null }) { change, dx ->
                            change.consume(); moved += dx; pull.voiceFade = Triple(i, start, value())
                        }
                    })
                }
                if (i == voicePick && !shut) for (onLeft in listOf(true, false)) handle(if (onLeft) x else x + w, onLeft, listOf(i, onLeft, saved, pps),
                    onStart = { pull.voiceEdge = Edge(i, onLeft, 0f) }, onBy = { dx -> pull.voiceEdge = pull.voiceEdge?.let { Edge(i, onLeft, it.px + dx) } },
                    onEnd = { keep -> pull.voiceEdge?.takeIf { keep }?.let { e -> voiceTrimmed(current, e)?.let { actions.trimVoice(i, it) } }; pull.voiceEdge = null })
            } }
        }
    }

    Box(modifier.background(Ed.Bg).clipToBounds().onGloballyPositioned { box ->
        drag.area = box.boundsInRoot()
        drag.second = { x -> (from + ((x - drag.area.left) / density - DESK_HEADS - PAD) / zoom).coerceIn(0.0, current.totalSeconds) }
    }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type != PointerEventType.Scroll) continue
                val d = event.changes.firstOrNull()?.scrollDelta ?: continue
                when {
                    event.keyboardModifiers.isMetaPressed || event.keyboardModifiers.isCtrlPressed -> actions.zoom((zoom * (1f - d.y * 0.04f)).coerceIn(deskZoomMin(current.totalSeconds, view), DESK_ZOOM_MAX))
                    abs(d.x) > abs(d.y) -> pan(d.x * 24f)
                    event.keyboardModifiers.isShiftPressed -> pan(d.y * 24f)
                    else -> continue   // khada scroll: pattiyan
                }
                event.changes.forEach { it.consume() }
            }
        }
    }.touchPan({ pan(it) }) { actions.zoom((zoom * it).coerceIn(deskZoomMin(current.totalSeconds, view), DESK_ZOOM_MAX)) }) {
        Column(Modifier.fillMaxSize()) {
            // samay ki patti
            Row(Modifier.fillMaxWidth().height(RULER)) {
                Box(Modifier.width(HEADS.dp).fillMaxHeight().padding(start = 10.dp), contentAlignment = Alignment.CenterStart) { Now { clock() } }
                Box(Modifier.width(1.dp).fillMaxHeight().background(Ed.Line))
                Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()
                    .pointerInput(Unit) { detectTapGestures(onPress = { p -> actions.seek((from + (p.x / density - PAD) / zoom).coerceIn(0.0, current.totalSeconds)) }) }
                    .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); actions.seek((from + (change.position.x / density - PAD) / zoom).coerceIn(0.0, current.totalSeconds)) } }) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        SideEffect { view = maxWidth.value }
                        // ruler par click / khinchne wale upar; nishaan ke jhande sirf dikhte hain
                        Box(content) {
                            val step = STEPS.firstOrNull { it * pps >= 76f } ?: STEPS.last()
                            var t = floor(maxOf(0f, lowSec) / step).toInt() * step
                            while (t <= highSec) {
                                Text(timecode(t.toDouble(), frames = false), Modifier.offset(x = (left(t.toDouble()) + 4f).dp, y = 3.dp), color = Ed.Dim, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1)
                                for (k in 0..4) Box(Modifier.offset(x = left(t + step * k / 5.0).dp, y = if (k == 0) 6.dp else 20.dp).width(1.dp).height(if (k == 0) 20.dp else 6.dp).background(Ed.Dim.copy(alpha = if (k == 0) 0.6f else 0.35f)))
                                t += step
                            }
                            shown.markers.forEach { m -> if (m <= shown.totalSeconds && m in lowSec.toDouble()..highSec.toDouble()) MarkerFlag(left(m), m, time) }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))

            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                // effects: har clip par laga effect / filter
                track(EMPTY, Icon.Sparkle, s.effects.replace('\n', ' ')) {
                    shown.clips.forEachIndexed { i, c ->
                        val on = listOfNotNull(
                            c.motion.takeIf { it.isNotEmpty() && it != "none" }?.let { s.effectName(it) },
                            s.presetName(c.preset, c.filter).ifEmpty { null },
                        )
                        val lit = part != null && part.clip == i && (part.part == Part.EFFECT || part.part == Part.PRESET)
                        if (on.isNotEmpty() && starts[i] <= highSec && starts[i] + c.duration >= lowSec) {
                            val area = span(starts[i], c.duration)
                            Box(Modifier.offset(x = area.x.dp).width(area.w.dp).fillMaxHeight().padding(vertical = 3.dp, horizontal = 1.dp).clip(RoundedCornerShape(5.dp)).background(if (lit) Ed.Accent else EFFECT_BACK).alpha(if (c.motion != "none" && c.motion.isNotEmpty() && Rest.EFFECT in c.rest) .45f else 1f)
                                .pointerHoverIcon(PointerIcon.Hand).clickable { actions.effects(i) }, contentAlignment = Alignment.CenterStart) {
                                Text(on.joinToString(" · "), stick(area).padding(horizontal = 6.dp), color = if (lit) Ed.Deep else Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                // overlay pattiyan (upar wali video par bhi upar)
                if (shown.overlays.isEmpty()) track(EMPTY, Icon.Film, tools[DESK_BROLL], buttons = { HeadButton(Icon.Plus, false, actions.addOverlay) }) {}
                else for (lane in laneCount - 1 downTo 0) {
                    val inLane = shown.overlays.indices.filter { shownLanes[it] == lane }
                    val off = inLane.any { shown.overlays[it].hidden }
                    val shut = inLane.any { shown.overlays[it].locked }
                    val sounded = inLane.filter { shown.overlays[it].isVideo }
                    val name = if (sounded.isNotEmpty()) tools[DESK_BROLL] else if (inLane.isNotEmpty() && inLane.all { Stickers.isSticker(shown.overlays[it].source) }) s.sticker else s.overlay
                    track(LANE, if (sounded.isNotEmpty()) Icon.Film else if (name == s.sticker) Icon.Sticker else Icon.Pip, if (laneCount > 1) "$name ${lane + 1}" else name, locked = shut,
                        // naam pakad kar upar / neeche khincho: patti ka kram
                        head = Modifier.pointerInput(lane, laneCount) {
                            detectVerticalDragGestures(
                                onDragStart = { pull.laneMove = Move(lane, 0f) },
                                onDragEnd = { pull.laneMove?.let { actions.commit(TimelineModel.moveLane(current, it.index, (it.index - (it.py / density / LANE).roundToInt()).coerceIn(0, laneCount - 1))) }; pull.laneMove = null },
                                onDragCancel = { pull.laneMove = null },
                            ) { change, dy -> change.consume(); pull.laneMove = pull.laneMove?.let { Move(it.index, 0f, it.py + dy) } }
                        },
                        buttons = {
                            HeadButton(if (off) Icon.EyeOff else Icon.Eye, off) { actions.flag(TimelineModel.setLaneHidden(current, lane, !off)) }
                            if (sounded.isEmpty()) HeadGap() else {
                                val quiet = sounded.all { shown.overlays[it].volume <= 0.0 }
                                HeadButton(if (quiet) Icon.Mute else Icon.Speaker, quiet) {
                                    actions.flag(current.copy(overlays = current.overlays.mapIndexed { k, o -> if (k in sounded) o.hush(!quiet) else o }))
                                }
                            }
                            LockButton(shut) { actions.clear(); actions.flag(current.copy(overlays = current.overlays.mapIndexed { k, o -> if (k in inLane) o.copy(locked = !shut) else o })) }
                        }) {
                        inLane.forEach { i -> key(i) {
                            val o = shown.overlays[i]
                            val on = all || i == overlay
                            val x = left(o.start)
                            val w = wide(o.duration)
                            val part = span(o.start, o.duration)
                            val shape = RoundedCornerShape(6.dp)
                            val picture = rememberOverlayPicture(host, shown, o.source, o.from)
                            val lift = pull.overMove?.takeIf { it.index == i }
                            Box(Modifier.offset(x = part.x.dp).width(part.w.dp).fillMaxHeight().padding(vertical = 2.dp).alpha(if (o.hidden) .4f else 1f).clip(shape).background(OVERLAY_BACK)
                                .border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else Color(0x33FFFFFF), shape)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .rightClick { at, window -> menuOn(o.start, o.duration, o.start + (at.x / density + part.skip) / pps, window) { actions.pickOverlay(i) } }
                                .pointerInput(i) { detectTapGestures { if (overlay != i) actions.pickOverlay(i) } }
                                .pointerInput(i, timeline.overlays, pps) {
                                    detectDragGestures(
                                        onDragStart = { actions.pickOverlay(i); pull.overMove = Move(i, 0f) },
                                        onDragEnd = { pull.overMove?.let { actions.commit(overlayMoved(current, it, TimelineModel.overlayLanes(current.overlays)).let { r -> r.overlays.getOrNull(it.index)?.let { n2 -> TimelineModel.placeOverlay(r, it.index, n2, true) } ?: r }) }; pull.overMove = null },
                                        onDragCancel = { pull.overMove = null },
                                    ) { change, by -> change.consume(); pull.overMove = pull.overMove?.let { Move(i, it.px + by.x, it.py + by.y) } }
                                }) {
                                Row(Modifier.fillMaxSize().then(stick(part)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    if (picture != null) Image(picture, null, Modifier.width(34.dp).fillMaxHeight(), contentScale = ContentScale.Crop)
                                    Text(shown.names[o.source]?.ifEmpty { null } ?: o.source.substringAfterLast('/').removePrefix(Stickers.PREFIX), Modifier.padding(start = if (picture == null) 6.dp else 0.dp), color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                VolumeLine(o.sound, pps, o.duration, part.skip)
                                if (on && lift == null) Box(Modifier.matchParentSize().offset(x = -part.skip.dp)) { KeyMarks(o.keys, pps, o.start, time) }
                            }
                            if (i == overlay) for (onLeft in listOf(true, false)) handle(if (onLeft) x else x + w, onLeft, listOf(i, onLeft, timeline.overlays, pps),
                                onStart = { pull.overEdge = Edge(i, onLeft, 0f) }, onBy = { dx -> pull.overEdge = pull.overEdge?.let { Edge(i, onLeft, it.px + dx) } },
                                onEnd = { keep -> pull.overEdge?.takeIf { keep }?.let { e -> actions.commit(overlayResized(current, e, TimelineModel.overlayLanes(current.overlays))) }; pull.overEdge = null })
                        } }
                    }
                }
                // har text apni patti par: chuna hua peela, kinare khinchne se uska samay
                for (line in 0 until words) track(28, Icon.Letter, if (words > 1) "${n[2]} ${line + 1}" else n[2], buttons = { if (line == 0) RowEye(shown, Rows.TEXT) { actions.flag(current.toggleRow(Rows.TEXT)) } }) {
                    shown.clips.forEachIndexed { i, c ->
                        val t = c.texts.getOrNull(line)?.takeIf { it.text.isNotEmpty() || part == Picked(Part.TEXT, i, line = line) } ?: return@forEachIndexed
                        val look = remember(t.look) { t.style }
                        val end = if (look.till > 0) minOf(look.till, c.duration) else c.duration
                        val from = starts[i] + minOf(look.from, end)
                        val length = starts[i] + end - from
                        if (from > highSec || from + length < lowSec) return@forEachIndexed
                        val area = span(from, length)
                        val lit = part == Picked(Part.TEXT, i, line = line)
                        val drag = if (!lit) Modifier else Modifier.pointerInput(part, timeline.clips, pps) {
                            detectHorizontalDragGestures(onDragStart = { pull.textMove = 0 to 0f }, onDragCancel = { pull.textMove = null }, onDragEnd = { pull.textMove?.let { actions.commit(textMoved(current, it)) }; pull.textMove = null }) { change, dx -> change.consume(); pull.textMove = pull.textMove?.let { it.first to it.second + dx } }
                        }
                        Box(Modifier.offset(x = area.x.dp).width(area.w.dp).fillMaxHeight().padding(vertical = 2.dp, horizontal = 1.dp).clip(RoundedCornerShape(5.dp)).background(if (lit || all) Ed.Accent else Color(0xFF6C4AD8))
                            .pointerHoverIcon(PointerIcon.Hand).then(drag).clickable { actions.text(i, line) }.padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                            Text(t.text.replace('\n', ' '), stick(area), color = if (lit || all) Ed.Deep else Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (lit) for (onLeft in listOf(true, false)) handle(if (onLeft) left(from) else left(from) + wide(length), onLeft, listOf(part, onLeft, timeline.clips, pps),
                            onStart = { pull.textMove = (if (onLeft) -1 else 1) to 0f }, onBy = { dx -> pull.textMove = pull.textMove?.let { it.first to it.second + dx } },
                            onEnd = { keep -> pull.textMove?.takeIf { keep }?.let { actions.commit(textMoved(current, it)) }; pull.textMove = null })
                    }
                }
                if (said) track(28, Icon.Captions, s.captions, buttons = { RowEye(shown, Rows.CAPTIONS) { actions.flag(current.toggleRow(Rows.CAPTIONS)) } }) {
                    shown.captions.forEachIndexed { i, c -> if (c.end >= lowSec && c.start <= highSec) Box(Modifier.offset(x = left(c.start).dp).width(wide(c.end - c.start).dp).fillMaxHeight().padding(vertical = 2.dp, horizontal = 1.dp)
                        .clip(RoundedCornerShape(5.dp)).background(Color(0xFF2E6FB7)).pointerHoverIcon(PointerIcon.Hand).clickable { actions.caption(i) }.padding(horizontal = 5.dp), contentAlignment = Alignment.CenterStart) {
                        Text(c.text, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } }
                }
                // mukhya video
                val videos = shown.clips.filter { it.source.substringAfterLast('.').lowercase() !in PHOTO }
                val quietVideo = videos.isNotEmpty() && videos.all { it.volume <= 0.0 }
                fun muteVideo() {
                    actions.flag(current.copy(clips = current.clips.map { c -> if (c.source.substringAfterLast('.').lowercase() in PHOTO) c else c.hush(!quietVideo) }))
                }
                fun lockVideo() { actions.clear(); actions.flag(current.copy(videoLocked = !current.videoLocked)) }
                track(VIDEO, Icon.Film, "${s.video} 1", locked = shown.videoLocked, buttons = {
                    RowEye(shown, Rows.VIDEO) { actions.flag(current.toggleRow(Rows.VIDEO)) }
                    if (videos.isEmpty()) HeadGap() else HeadButton(if (quietVideo) Icon.Mute else Icon.Speaker, quietVideo, ::muteVideo)
                    LockButton(shown.videoLocked, ::lockVideo)
                }) {
                    shown.clips.forEachIndexed { i, c -> key(i) {
                        val area = span(starts[i], c.duration)
                        val on = all || i == selected
                        val move = pull.clipMove?.takeIf { it.index == i }
                        if (move != null || starts[i] <= highSec && starts[i] + c.duration >= lowSec) {
                            val shape = RoundedCornerShape(6.dp)
                            // click: playhead wahin jahan dabaya (clip ke shuru me nahi koodta)
                            val clicked by rememberUpdatedState { px: Float -> starts[i] + ((px / density + area.skip) / pps).toDouble().coerceIn(0.0, maxOf(0.0, c.duration - 0.05)) }
                            Box(Modifier.zIndex(if (move != null) 2f else 0f).offset(x = (area.x + (move?.px ?: 0f) / density).dp).width(area.w.dp).fillMaxHeight().padding(vertical = 2.dp, horizontal = 0.5.dp)
                                .clip(shape).background(Ed.Clip).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else Color(0x33FFFFFF), shape).pointerHoverIcon(PointerIcon.Hand)
                                .rightClick { at, window -> menuOn(starts[i], c.duration, clicked(at.x), window) { if (i != selected) actions.select(i) } }
                                .pointerInput(i) { detectTapGestures { p -> val at = clicked(p.x); actions.select(i); actions.seek(at) } }
                                .pointerInput(i, timeline.clips.size, pps) {
                                    // khincho = kram badlo
                                    detectHorizontalDragGestures(
                                        onDragStart = { pull.clipMove = Move(i, 0f) },
                                        onDragEnd = { pull.clipMove?.let { m -> val to = TimelineModel.dropIndex(current, m.index, sec(m.px)); if (to != m.index) { actions.commit(TimelineModel.move(current, m.index, to)); actions.moved(to) } }; pull.clipMove = null },
                                        onDragCancel = { pull.clipMove = null },
                                    ) { change, dx -> change.consume(); pull.clipMove = pull.clipMove?.let { Move(i, it.px + dx) } }
                                }) {
                                val path = host.resolve(shown, c.source)
                                // pehla frame: patti ki chaudai isi ke aakaar se; baaki aane tak yahi dikhta hai (khali neela nahi)
                                val look = rememberFrame(host, path, TimelineModel.sourceTime(c, 0.0))
                                val tile = look?.let { (VIDEO - 4f) * it.width / it.height }?.coerceIn(36f, 120f) ?: TILE
                                val first = floor(area.skip / tile).toInt()
                                val last = maxOf(first, ceil((area.skip + area.w) / tile).toInt() - 1)
                                for (k in first..last) key(k) {
                                    val frame = rememberFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * tile / pps.toDouble()))) ?: look
                                    if (frame != null) Image(frame, null, Modifier.offset(x = (k * tile - area.skip).dp).width(tile.dp).fillMaxHeight(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter))
                                }
                                if (area.w >= 40f) Text(shown.nameOf(c.source).ifBlank { "${i + 1}" } + " · ${TimelineModel.round1(c.duration)}s" + if (c.speed != 1.0) " · ${c.speed}x" else "",
                                    stick(area).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xAA000000)).padding(horizontal = 5.dp), color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val tag = s.presetName(c.preset, c.filter)
                                if (tag.isNotEmpty() && area.w >= 90f) {
                                    val lit = part == Picked(Part.PRESET, i)
                                    Row(Modifier.align(Alignment.BottomStart).then(stick(area)).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(if (lit) Ed.Accent else Color(0xCC1F5A57)).clickable { actions.preset(i) }.padding(horizontal = 5.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        EdIcon(Icon.Palette, 9.dp, if (lit) Ed.Deep else Color.White)
                                        Text(tag, color = if (lit) Ed.Deep else Color.White, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                VolumeLine(c.sound, pps, c.duration, area.skip)
                                if (on) Box(Modifier.matchParentSize().offset(x = -area.skip.dp)) { KeyMarks(c.keys, pps, starts[i], time) }
                                // effect / title / preset isi clip par girega
                                if (drag.card?.aim == Aim.CLIP && drag.target(current) == i) Box(Modifier.matchParentSize().background(Ed.Accent.copy(alpha = .28f)).border(3.dp, Ed.Accent, shape))
                            }
                        }
                    } }
                    // do clips ke beech transition; chuni clip par kinare
                    for (i in 1..shown.clips.lastIndex) if (i != selected && i != selected + 1 && pull.clipMove == null && minOf(wide(shown.clips[i - 1].duration), wide(shown.clips[i].duration)) >= 40f && starts[i] in lowSec.toDouble()..highSec.toDouble()) {
                        val set = shown.clips[i].transition.isNotEmpty()
                        if (part == Picked(Part.TRANSITION, i)) {
                            // chuna hua: poora samay gherta peela dabba, naam ke saath
                            val c = shown.clips[i]
                            val long = maxOf(26f, wide(Transitions.seconds(shown.clips, i)))   // kataav ke dono taraf
                            val shape = RoundedCornerShape(6.dp)
                            Row(Modifier.zIndex(1f).offset(x = (left(starts[i]) - long / 2).dp).align(Alignment.CenterStart).widthIn(min = long.dp).height(34.dp).clip(shape).background(Ed.Accent).border(1.dp, Ed.Deep, shape).padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                EdIcon(Icon.Bowtie, 13.dp, Ed.Deep)
                                if (set) Column {
                                    Text(s.transitionName(c.transition), color = Ed.Deep, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${TimelineModel.round1(c.transitionSeconds)}s", color = Ed.Deep, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
                                }
                            }
                        } else
                        Box(Modifier.zIndex(1f).offset(x = (left(starts[i]) - 11f).dp).align(Alignment.CenterStart).size(22.dp).clip(RoundedCornerShape(6.dp)).background(if (set) Ed.Accent else Color(0xFFC5C7DA))
                            .pointerHoverIcon(PointerIcon.Hand).clickable { actions.transition(i) }, contentAlignment = Alignment.Center) { EdIcon(Icon.Bowtie, 13.dp, Ed.Deep) }
                    }
                    shown.clips.getOrNull(selected)?.let { c ->
                        for (onLeft in listOf(true, false)) handle(left(starts[selected] + if (onLeft) 0.0 else c.duration), onLeft, listOf(selected, onLeft, timeline.clips, pps),
                            onStart = { pull.trim = Trim(onLeft, 0f) }, onBy = { dx -> pull.trim = pull.trim?.let { Trim(it.left, it.px + dx) } },
                            onEnd = { keep ->
                                pull.trim?.takeIf { keep }?.let { t ->
                                    val result = trimmed(current, t)
                                    actions.commit(result)
                                    result.clips.getOrNull(selected)?.let { done ->
                                        val at = TimelineModel.starts(result)[selected]
                                        actions.seek(if (t.left) at else (at + done.duration - 0.01).coerceAtLeast(at))
                                    }
                                }
                                pull.trim = null
                            })
                    }
                    Box(Modifier.offset(x = (left(shown.totalSeconds) + 12f).dp).align(Alignment.CenterStart).size(30.dp).clip(RoundedCornerShape(8.dp)).background(Ed.Field)
                        .border(1.dp, Ed.Line, RoundedCornerShape(8.dp)).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = actions.add), contentAlignment = Alignment.Center) { Text("+", color = Ed.Text, fontSize = 18.sp) }
                }
                // videon ki apni awaaz (kaatna / khiskana upar video ke saath hi hota hai)
                track(if (videos.isEmpty()) EMPTY else AUDIO, Icon.Music, "${n[1]} 1", locked = shown.videoLocked, buttons = {
                    HeadGap()
                    if (videos.isEmpty()) HeadGap() else HeadButton(if (quietVideo) Icon.Mute else Icon.Speaker, quietVideo, ::muteVideo)
                    LockButton(shown.videoLocked, ::lockVideo)
                }) {
                    shown.clips.forEachIndexed { i, c -> if (c.source.isNotBlank() && c.source.substringAfterLast('.').lowercase() !in PHOTO && starts[i] <= highSec && starts[i] + c.duration >= lowSec) key(i) {
                        val part = span(starts[i], c.duration)
                        val shape = RoundedCornerShape(6.dp)
                        Box(Modifier.offset(x = part.x.dp).width(part.w.dp).fillMaxHeight().padding(vertical = 2.dp, horizontal = 0.5.dp).alpha(if (c.volume <= 0.0) .45f else 1f).clip(shape).background(AUDIO_BACK)
                            .border(1.dp, if (all || i == selected) Ed.Accent.copy(alpha = 0.6f) else Color(0x33FFFFFF), shape).pointerHoverIcon(PointerIcon.Hand)
                            .rightClick { at, window -> menuOn(starts[i], c.duration, starts[i] + (at.x / density + part.skip) / pps, window) { if (i != selected) actions.select(i) } }
                            .pointerInput(i) { detectTapGestures { p -> val at = starts[i] + ((p.x / density + part.skip) / zoom).toDouble().coerceIn(0.0, maxOf(0.0, c.duration - 0.05)); actions.select(i); actions.seek(at) } }) {
                            if (beats) Waveform(host, host.resolve(shown, c.source), part.skip, part.w, pps, c.duration, if (c.volume <= 0.0) c.preMute.toFloat().takeIf { it > 0f } ?: 1f else c.volume.toFloat()) { TimelineModel.sourceTime(c, it) }
                        }
                    } }
                }
                rows(Sound.AUDIO).forEachIndexed { k, ids -> soundTrack(Icon.Music, "${n[1]} ${k + 2}", ids) }
                val takes = rows(Sound.VOICE)
                if (takes.isEmpty()) track(EMPTY, Icon.Mic, s.voiceover, buttons = { HeadButton(Icon.Plus, false, actions.addVoice) }) {}
                else takes.forEachIndexed { k, ids -> soundTrack(Icon.Mic, if (k == 0) s.voiceover else "${s.voiceover} ${k + 1}", ids) }
                val songs = rows(Sound.MUSIC)
                val songName = tools[DESK_MUSIC]
                if (music != null) track(AUDIO, Icon.Music, "$songName 1") {
                    val part = span(0.0, shown.totalSeconds)
                    Box(Modifier.offset(x = part.x.dp).width(part.w.dp).fillMaxHeight().padding(vertical = 2.dp).clip(RoundedCornerShape(6.dp)).background(AUDIO_BACK).pointerHoverIcon(PointerIcon.Hand).clickable(onClick = actions.addSound)) {
                        if (beats) Waveform(host, host.resolve(shown, music), part.skip, part.w, pps, shown.totalSeconds, 1f) { it }
                        Text("♪ " + music.substringAfterLast('/'), stick(part).padding(start = 6.dp, top = 1.dp), color = Color.White, fontSize = 10.sp, maxLines = 1)
                    }
                }
                if (songs.isEmpty() && music == null) track(EMPTY, Icon.Music, "$songName 1", buttons = { HeadButton(Icon.Plus, false, actions.addSound) }) {}
                songs.forEachIndexed { k, ids -> soundTrack(Icon.Music, "$songName ${k + if (music != null) 2 else 1}", ids) }
            }
        }
        if (timeline.clips.isEmpty()) {
            val notes = s.deskNotes.split('|')
            Text(notes[if (FileDrop.modifier != null) 6 else 7], Modifier.padding(start = DESK_HEADS.dp, top = RULER).align(Alignment.Center).clip(RoundedCornerShape(8.dp)).background(Ed.Field).border(1.dp, Ed.Line, RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand).clickable(onClick = actions.add).padding(horizontal = 18.dp, vertical = 10.dp), color = Ed.Text, fontSize = 12.sp, maxLines = 1)
        }
        // media khinch kar laate waqt: kahan lagegi
        val aim = drag.card?.aim
        if (drag.over && aim != Aim.CLIP && (aim != Aim.CUT || drag.target(current) > 0)) Box(Modifier.padding(start = DESK_HEADS.dp).fillMaxSize().clipToBounds()) {
            Box(Modifier.offset { IntOffset((PAD + ((if (aim == Aim.CUT) TimelineModel.starts(current).getOrElse(drag.target(current)) { 0.0 } else dropSecond(current, drag.item, drag.second(drag.at.x))) - from) * zoom - 1).toFloat().dp.roundToPx(), 0) }.padding(top = RULER).width(3.dp).fillMaxHeight().background(Ed.Accent))
        }
        // playhead: cyan rekha, upar nishaan
        Box(Modifier.padding(start = DESK_HEADS.dp).fillMaxSize().clipToBounds()) {
            Box(Modifier.offset { IntOffset((PAD + (clock() - from) * zoom - 6).toFloat().dp.roundToPx(), 0) }.width(12.dp).fillMaxHeight()) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(12.dp).clip(CircleShape).background(Ed.Head))
                Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp).width(2.dp).fillMaxHeight().background(Ed.Head))
            }
        }
    }
}

private const val LANE = 34
private const val VIDEO = 58
private const val AUDIO = 36

/** Abhi ka samay; alag composable taaki chalte waqt sirf yahi dobara bane. */
@Composable
private fun Now(time: () -> Double) = Text(timecode(time()), color = Ed.Text, fontSize = 12.sp, maxLines = 1)

@Composable
private fun HeadButton(icon: Icon, dim: Boolean, onClick: () -> Unit) =
    Box(Modifier.width(24.dp).height(26.dp).clip(RoundedCornerShape(5.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { EdIcon(icon, 14.dp, if (dim) Ed.Dim else Ed.Text) }

/** Poori patti ki aankh (`Timeline.hiddenRows`). */
@Composable
private fun RowEye(t: Timeline, row: String, onClick: () -> Unit) = (row in t.hiddenRows).let { off -> HeadButton(if (off) Icon.EyeOff else Icon.Eye, off, onClick) }

/** Jo button is patti par nahi hota uski jagah, taaki sab ek seedh me rahein. */
@Composable
private fun HeadGap() = Spacer(Modifier.width(24.dp))

@Composable
private fun LockButton(on: Boolean, onClick: () -> Unit) =
    Box(Modifier.width(24.dp).height(26.dp).clip(RoundedCornerShape(5.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        EdIcon(if (on) Icon.Lock else Icon.Unlock, 14.dp, if (on) Ed.Accent else Ed.Dim)
    }

/** Ruler par nishaan; playhead us par ho to samay bhi. */
@Composable
private fun MarkerFlag(x: Float, at: Double, time: () -> Double) {
    val here by remember(at) { derivedStateOf { abs(time() - at) < 0.02 } }
    Row(Modifier.zIndex(1f).offset(x = x.dp, y = 2.dp).height(15.dp).clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)).background(Ed.Accent).padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        EdIcon(Icon.Flag, 9.dp, Ed.Deep)
        if (here) Text(timecode(at), color = Ed.Deep, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
    }
}

/** Tablet: khali jagah khinch kar timeline khiskao (`onPan` dp me), do ungli se zoom. Mouse par kuchh nahi. */
@Composable
private fun Modifier.touchPan(onPan: (Float) -> Unit, onZoom: (Float) -> Unit): Modifier {
    val pan by rememberUpdatedState(onPan); val zoom by rememberUpdatedState(onZoom)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Touch) return@awaitEachGesture
            val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over -> change.consume(); pan(-over / density) } ?: return@awaitEachGesture
            horizontalDrag(first.id) { pan(-(it.position.x - it.previousPosition.x) / density); it.consume() }
        }
    }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (e.changes.count { it.pressed && it.type == PointerType.Touch } < 2) continue
                val by = e.calculateZoom(); if (by != 1f) zoom(by)
                e.changes.forEach { it.consume() }
            }
        }
    }
}
