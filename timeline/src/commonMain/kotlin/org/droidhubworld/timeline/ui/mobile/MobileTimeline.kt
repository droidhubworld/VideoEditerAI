package org.droidhubworld.timeline.ui.mobile

import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.Chapters
import org.droidhubworld.timeline.ui.desktop.inspector.Diamond
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.SoundTune
import org.droidhubworld.timeline.model.Stickers
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.Voices
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.model.isVideo
import org.droidhubworld.timeline.ui.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val LEAP = 96f   // itne dp sarakne par hi timeline ki cheezein dobara banti hain
private const val TILE = 56f
private const val SHARE = 6   // itne paas-paas wale khaanon me ek hi frame: 6 = lagbhag 16% frame banane padte hain
private const val PRELOAD = 2 * TILE   // screen ke bahar itni tasveerein pehle se
private const val SQUARE = 48f
private const val HANDLE = 18f
private const val PITCH = 64f
private const val RULER = 26f    // samay ki patti; iske neeche se scroll wala hissa
private const val ROW = 35f      // overlay patti
private const val AUDIO = 32f        // aawaz / text ki patti ki oonchai
private const val AUDIO_STEP = 35f   // ek patti se doosri tak
private const val VIDEO = 50f    // mukhya video patti
private const val HEADS = 76f    // baayen ka sthir khana: patti ka nishan, aankh, awaaz
private const val MAX_ZOOM = 480f   // dp / second: ek frame ~16dp
internal const val FRAME_ZOOM = 120f // isse zyada zoom par ruler frame me
private const val FPS = 30
private const val TOP_GAP = 14f  // sabse upar ki patti aur samay ke pill ke beech
private const val HEAD = 25f     // baayen khane me ek nishan ki chaudai

private data class VoiceEdge(val index: Int, val left: Boolean, val px: Float)
private data class RowDrag(val lane: Int, val py: Float = 0f, val scroll: Float = 0f)   // ≡ se poori patti; py dp me
private data class OverlayDrag(val index: Int, val mode: Int, val px: Float, val py: Float = 0f, val scroll: Float = 0f)
private const val MOVE = 0
private const val LEFT = 1
private const val RIGHT = 2

/** Clip dabakar pakdi gayi: `from` kaunsi, `x` pakadte waqt ungli (dp), `dx` kitni khiski. */
private data class Held(val from: Int, val x: Float, val dx: Float = 0f) {
    fun target(last: Int) = (from + (dx / PITCH).roundToInt()).coerceIn(0, last)
}

/** Screen se chaudi cheez bhi poori chaudai ki bane, shuruaat apni jagah par rahe. */
private fun Modifier.wide(width: Dp) = wrapContentWidth(Alignment.Start, unbounded = true).width(width)

/** Patti ka banne wala hissa: `cut` = baayin taraf kitna chhoda. */
private class Strip(val x: Float, val w: Float, val cut: Float)

private const val WIDEST = 200_000f   // px; Compose 262142 se chaudi cheez par crash karta hai
private const val BESIDE = 400f       // dp; chhoti ki hui patti screen ke bahar itni bani rahe


/** Apne hi dayre me: samay badalne par sirf yahi dobara banta hai. */
@Composable
internal fun TimeLabel(time: () -> Double, total: Double, frames: Boolean, modifier: Modifier, tight: Boolean = false) {
    val now by rememberUpdatedState(time)
    val shown by remember(frames) { derivedStateOf { if (frames) (now() * FPS + 1e-6).toLong() else (now()).toLong() } }
    fun part(t: Double) = androidx.compose.ui.text.buildAnnotatedString {
        append(Chapters.clock(t))
        if (frames) withStyle(androidx.compose.ui.text.SpanStyle(fontSize = 10.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = Mo.Dim)) { append(" ${((t * FPS + 1e-6).toLong() % FPS)} f") }
    }
    val text = androidx.compose.ui.text.buildAnnotatedString {
        append(part(shown.toDouble().let { if (frames) it / FPS else it })); append(" / "); append(part(total))
    }
    Text(text, modifier.clip(RoundedCornerShape(12.dp)).background(Mo.Surface).padding(horizontal = if (tight) 6.dp else 10.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
}

/**
 * Playhead beech me sthir; ungli se timeline sarakti hai, do ungli se zoom. Patriyan: text, aawaz, video
 * (clips ke beech transition ke gol button, chuni clip par peele kinare, daayen "+"). `dpPerSec` = zoom.
 */
@Composable
internal fun MobileTimeline(
    host: TimelineHost, timeline: Timeline, time: () -> Double, selected: Int, dpPerSec: Float,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onCommit: (Timeline) -> Unit,
    onMoved: (Int) -> Unit, onText: (Int) -> Unit, onSound: () -> Unit, onTransition: (Int) -> Unit, onAdd: () -> Unit, onOverlay: () -> Unit, overlay: Int, onPickOverlay: (Int) -> Unit, onCaption: (Int) -> Unit, onVoice: (Int) -> Unit, onMoveVoice: (Int, Double) -> Unit, modifier: Modifier,
    voicePick: Int = -1, onTrimVoice: (Int, Voice) -> Unit = { _, _ -> }, playing: Boolean = false,
) {
    val s = LocalEditorLabels.current
    val density = LocalDensity.current.density
    val clockOf by rememberUpdatedState(time)   // composition me mat padho: scroll ke har kadam par sab dobara banta tha
    val zoom by rememberUpdatedState(dpPerSec)
    val seek by rememberUpdatedState(onSeek)
    val scale by rememberUpdatedState(onZoom)
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(timeline)
    val moved by rememberUpdatedState(onMoved)
    val commit by rememberUpdatedState(onCommit)
    val flinger = rememberCoroutineScope()
    val fling = remember { arrayOfNulls<Job>(1) }   // tez swipe ke baad ki chaal
    LaunchedEffect(playing) { if (playing) fling[0]?.cancel() }
    var bar by remember { mutableStateOf<OverlayDrag?>(null) }
    var vscroll by remember { mutableStateOf(0f) }   // dp; 0 = neeche (aawaz) dikhe, badhao to upar ki pattiyan
    var vmax by remember { mutableStateOf(0f) }
    var rowDrag by remember { mutableStateOf<RowDrag?>(null) }
    val chosenOverlay by rememberUpdatedState(overlay)
    val pickOverlay by rememberUpdatedState(onPickOverlay)
    var held by remember { mutableStateOf<Held?>(null) }
    var trim by remember { mutableStateOf<Pair<Boolean, Float>?>(null) }   // (baayan kinara?, px)
    // trim ka kinara beat dot ke paas ho to wahin tikta hai (aur phone hilta hai)
    remember(host) { PhoneFeel.load(host) }
    fun beatNear(at: Double) = PhoneFeel.stops(host, timeline).minByOrNull { kotlin.math.abs(it - at) }?.takeIf { kotlin.math.abs(it - at) * zoom <= 8 }
    fun trimmed(r: Timeline, i: Int, t: Pair<Boolean, Float>): Timeline {
        var sec = (t.second / density / zoom).toDouble()
        val c = r.clips.getOrNull(i) ?: return r
        val end = TimelineModel.starts(r)[i] + c.duration   // baayan kinara khincho to bhi yahi seema khisakti hai
        beatNear(if (t.first) end - sec else end + sec)?.let { sec = if (t.first) end - it else it - end }
        return if (t.first) TimelineModel.trimStart(r, i, sec) else TimelineModel.setDuration(r, i, c.duration + sec)
    }
    val shown = trim?.let { trimmed(timeline, selected, it) } ?: timeline
    // saari timeline ki tasveerein pehle hi bana lo, taaki chalte waqt load hoti na dikhein
    LaunchedEffect(timeline, dpPerSec) {
        var left = 300
        for (c in timeline.clips) {
            val path = host.resolve(timeline, c.source) ?: continue
            val tiles = ceil(c.duration * dpPerSec / TILE).toInt().coerceAtLeast(1)
            for (k in 0 until tiles step SHARE) {
                if (left-- <= 0) return@LaunchedEffect
                preloadFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * TILE / dpPerSec.toDouble())))
            }
        }
    }
    val starts = TimelineModel.starts(shown)

    BoxWithConstraints(modifier.background(Mo.Bg).clipToBounds()
        .pointerInput(Unit) { detectTapGestures { select(-1); pickOverlay(-1) } }   // khali jagah dabao: chunav hatao
        // ek ungli: pehle jis disha me chale wahi (aade = samay, khade = pattiyan); do ungli = zoom
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                fling[0]?.cancel()   // ungli lagte hi chaal ruke
                val speed = VelocityTracker().apply { addPointerInputChange(down) }
                var fingers = 1
                var released = false
                var axis = 0
                var far = Offset.Zero
                while (true) {
                    val event = awaitPointerEvent()
                    fingers = maxOf(fingers, event.changes.count { it.pressed })
                    event.changes.firstOrNull { it.id == down.id }?.let { speed.addPointerInputChange(it) }
                    if (event.changes.any { it.isConsumed }) break
                    if (event.changes.none { it.pressed }) { released = true; break }
                    val z = event.calculateZoom()
                    if (z != 1f) scale((zoom * z).coerceIn((size.width / density * .9f / current.totalSeconds.toFloat().coerceAtLeast(1f)).coerceIn(2f, 20f), MAX_ZOOM))   // lambi video poori screen me aa sake
                    var pan = event.calculatePan()
                    if (axis == 0) {
                        far += pan
                        if (far.getDistance() <= viewConfiguration.touchSlop) continue
                        axis = if (kotlin.math.abs(far.x) >= kotlin.math.abs(far.y)) 1 else 2
                        pan = far
                    }
                    if (axis == 1) seek(clockOf() - pan.x / density / zoom) else vscroll = (vscroll + pan.y / density).coerceIn(0f, vmax)
                    event.changes.forEach { it.consume() }
                }
                // tez chhoda: timeline apni raftaar se aage sarakti rahe aur dheere ruke
                val vx = if (released && axis == 1 && fingers == 1) speed.calculateVelocity().x else 0f
                if (abs(vx) > 300f * density) fling[0] = flinger.launch {
                    var at = clockOf()
                    var gone = 0f
                    AnimationState(0f, vx).animateDecay(exponentialDecay()) {
                        // kisi aur ne samay badla (Prev / Next) to chaal chhod do
                        if (abs(clockOf() - at) > 0.05) { cancelAnimation(); return@animateDecay }
                        val next = (at - (value - gone) / density / zoom).coerceIn(0.0, current.totalSeconds)
                        gone = value
                        if (next == at) cancelAnimation() else { at = next; seek(next) }
                    }
                }
            }
        }
        // video patti par dabakar rakho: clips chhote chaukor ban jati hain, khinch kar kram badlo
        // (transform se baad me likha hai, isliye khinchte waqt timeline nahi sarakti)
        .pointerInput(Unit) {
            fun drop() {
                held?.let { h ->
                    val to = h.target(current.clips.lastIndex)
                    if (to != h.from) commit(TimelineModel.move(current, h.from, to))
                    moved(to)
                }
                held = null
            }
            detectDragGesturesAfterLongPress(
                onDragStart = { at ->
                    val x = at.x / density
                    val t = clockOf() + (x - size.width / density / 2) / zoom
                    if (at.y >= size.height - (VIDEO + 12f) * density && at.x > HEADS * density && t >= 0 && t < current.totalSeconds) held = Held(TimelineModel.sceneAt(current, t), x)
                },
                onDragEnd = ::drop, onDragCancel = { held = null },
            ) { change, amount -> if (held != null) { change.consume(); held = held?.let { it.copy(dx = it.dx + amount.x / density) } } }
        }) {
        val width = maxWidth.value
        // main video sabse neeche; uske upar aawaz, phir text, phir overlay
        val videoY = maxOf(100f, maxHeight.value - VIDEO - 4f)
        // baayan kinara khinchte waqt daayan kinara (aur aage ki clips) apni jagah rahein
        val held0 = if (trim?.first == true) (timeline.clips.getOrNull(selected)?.duration ?: 0.0) - (shown.clips.getOrNull(selected)?.duration ?: 0.0) else 0.0
        // cheezein `anchor` wale samay par ek baar lagti hain; beech ki chaal sirf khiskane (`shift`) se, bina dobara banaye
        val anchor by remember(dpPerSec) { derivedStateOf { floor(clockOf() * dpPerSec / LEAP) * LEAP / dpPerSec } }
        val shift = Modifier.offset { IntOffset(((anchor - clockOf()) * dpPerSec).toFloat().dp.roundToPx(), 0) }
        fun x(t: Double) = (width / 2 + (t - anchor + held0) * dpPerSec).toFloat()

        /** Aam patti jaisi ki taisi; bahut lambi ka sirf screen ke aas-paas wala hissa. */
        fun strip(left: Float, w: Float): Strip {
            if (w * density <= WIDEST) return Strip(left, w, 0f)
            val a = (-left - BESIDE).coerceIn(0f, w - 1f)
            val b = (width - left + BESIDE).coerceIn(a + 1f, w)
            return Strip(left + a, b - a, a)
        }

        // samay ki patti
        val step = if (dpPerSec >= 70) 1 else if (dpPerSec >= 35) 2 else listOf(5, 10, 15, 30, 60, 120, 300).firstOrNull { it * dpPerSec >= 60f } ?: 600
        Box(shift.fillMaxSize()) {
            if (dpPerSec >= FRAME_ZOOM) {
                // frame tak: har frame ki chhoti rekha, kuch frames par "N f", poore second par samay
                val every = listOf(1, 2, 3, 6, 10, 15, 30).first { it * dpPerSec / FPS >= 46f }
                val last = (shown.totalSeconds * FPS).toInt()
                val from = maxOf(0, ((anchor - width / 2 / dpPerSec - 1) * FPS).toInt())
                val to = minOf(last, ((anchor + (width + LEAP) / dpPerSec) * FPS).toInt() + 2)
                for (f in from..to) {
                    val at = x(f.toDouble() / FPS)
                    val label = f % every == 0
                    if (dpPerSec / FPS >= 7f || label) Box(Modifier.offset(at.dp, (if (label) 18f else 22f).dp).width(1.dp).height((if (label) 6f else 3f).dp).background(Mo.Dim))
                    if (label) {
                        val inFrame = f % FPS
                        if (inFrame == 0) Text(Chapters.clock((f / FPS).toDouble()), Modifier.offset(x = at.dp + 3.dp, y = 7.dp), color = Mo.Dim, fontSize = 11.sp)
                        else Text("$inFrame f", Modifier.offset(x = at.dp + 3.dp, y = 7.dp), color = Mo.Dim, fontSize = 10.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    }
                }
            } else for (t in 0..shown.totalSeconds.toInt() step step) {
                val at = x(t.toDouble())
                if (at in -40f..width + LEAP) Text(Chapters.clock(t.toDouble()), Modifier.offset(x = at.dp, y = 7.dp), color = Mo.Dim, fontSize = 11.sp)
                val mid = at + step * dpPerSec / 2
                if (mid in -10f..width + LEAP) Box(Modifier.offset((mid + 9f).dp, 14.dp).size(2.dp).clip(CircleShape).background(Mo.Dim))
            }
            // apne lagaye nishaan
            shown.markers.forEach { m -> val at = x(m); if (at in -10f..width + LEAP) Diamond(true, Modifier.offset((at - 4.5f).dp, 21.dp), 9.dp, Mo.Pick) }
        }

        val drag = held
        if (drag != null) {
            val to = drag.target(shown.clips.lastIndex)
            val order = shown.clips.indices.toMutableList().also { it.add(to, it.removeAt(drag.from)) }
            order.forEachIndexed { slot, i ->
                val c = shown.clips[i]
                val mine = i == drag.from
                val left = drag.x - SQUARE / 2 + if (mine) drag.dx else (slot - drag.from) * PITCH
                key(i) {
                    Box(Modifier.offset(left.dp, if (mine) (videoY - 4f).dp else (videoY + 5f).dp).size(SQUARE.dp).clip(RoundedCornerShape(8.dp)).background(Mo.Surface)
                        .border(if (mine) 2.dp else 0.dp, if (mine) Mo.Pick else Color.Transparent, RoundedCornerShape(8.dp))) {
                        rememberFrame(host, host.resolve(shown, c.source), c.start)?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter))
                        }
                    }
                }
            }
        }

        if (drag == null) {
        // ---- video ke upar ka hissa: aawaz, text, overlay pattiyan; khada scroll ----
        val music = shown.music?.takeIf { it.isNotBlank() }
        val words = shown.clips.any { it.texts.isNotEmpty() }
        val region = maxOf(40f, videoY - 4f - RULER)
        val said = shown.captionStyle.isNotEmpty() && shown.captions.isNotEmpty()
        // voiceover (mic) aur baaki awaaz alag pattiyan
        val spoken = shown.voices.indices.filter { isTake(shown.voices[it].source) }
        val others = shown.voices.indices.filter { it !in spoken }
        val spokenRows = Voices.rows(spoken.map { shown.voices[it] })
        val otherRows = Voices.rows(others.map { shown.voices[it] })
        val takes = (spokenRows.maxOrNull() ?: -1) + 1
        val voiceRows = takes + (otherRows.maxOrNull() ?: -1) + 1
        val voiceRow = IntArray(shown.voices.size).also { rows -> spoken.forEachIndexed { k, i -> rows[i] = spokenRows[k] }; others.forEachIndexed { k, i -> rows[i] = takes + otherRows[k] } }
        // "Add audio" wali jagah sirf tab jab koi sound na ho (ya purani ek music ho); ye sound pattiyon ke upar
        val addRow = music != null || others.isEmpty()
        val below = AUDIO_STEP * (voiceRows + if (addRow) 1 else 0)
        val base = below - 1f   // overlay pattiyon ke neeche kitni jagah
        fun voiceTop(row: Int) = AUDIO_STEP * row + AUDIO + 1f
        val addTop = voiceTop(voiceRows)
        val wordRow = words || shown.clips.isNotEmpty() && !said   // text na ho to "Add text" wali patti
        var held by remember { mutableStateOf<Pair<Int, Float>?>(null) }   // khisakti voiceover: (kaun, kitne px)   // overlay pattiyon ke neeche kitni jagah
        var vedge by remember { mutableStateOf<VoiceEdge?>(null) }   // voiceover ka khinchta kinara
        val lanes = TimelineModel.overlayLanes(timeline.overlays)
        val count = (lanes.maxOrNull() ?: -1) + 1
        val textBase = base + ROW * (maxOf(1, count) + if (bar != null) 1 else 0)
        fun textTop(row: Int) = textBase + AUDIO_STEP * (row + 1)
        val content = textTop((if (wordRow) 1 else 0) + (if (said) 1 else 0) - 1) + TOP_GAP
        vmax = maxOf(0f, content - region)
        val scrolled = vscroll.coerceIn(0f, vmax)
        fun yOf(fromBottom: Float) = region - fromBottom + scrolled   // neeche se duri -> hisse ke andar y

        // ungli chalte waqt ka nateeja (wahi jo chhodne par banega) aur hari lakeer ka samay
        fun dragged(r: Timeline, compact: Boolean): Pair<Timeline, Double?> {
            val d = bar ?: return r to null
            val o = r.overlays.getOrNull(d.index) ?: return r to null
            val own = TimelineModel.overlayLanes(r.overlays)
            val sec = (d.px / density / zoom).toDouble()
            val points = listOf(0.0, clockOf(), r.totalSeconds) + TimelineModel.starts(r) +
                r.overlays.filterIndexed { k, _ -> k != d.index }.flatMap { listOf(it.start, it.start + it.duration) }
            fun near(t: Double) = points.takeIf { PhoneFeel.snap }?.minByOrNull { kotlin.math.abs(it - t) }?.takeIf { kotlin.math.abs(it - t) * zoom <= 8 }
            val end = o.start + o.duration
            var edge: Double   // jo kinara hil raha hai
            val next = when (d.mode) {
                MOVE -> {
                    val free = o.start + sec
                    val head = near(free)
                    val tail = if (head == null) near(free + o.duration) else null
                    val start = (head ?: tail?.let { it - o.duration } ?: free).coerceIn(0.0, maxOf(0.0, r.totalSeconds - o.duration))
                    edge = if (tail != null || head == null && d.px > 0) start + o.duration else start
                    val up = ((d.py / density - (scrolled - d.scroll)) / ROW).roundToInt()
                    o.copy(start = start, lane = (own[d.index] - up).coerceIn(0, (own.maxOrNull() ?: 0) + 1))
                }
                LEFT -> {
                    val first = if (o.isVideo) maxOf(0.0, o.start - o.from / o.speed) else 0.0   // file ke shuru se pehle nahi
                    val start = (beatNear(o.start + sec) ?: near(o.start + sec) ?: (o.start + sec)).coerceIn(first, maxOf(first, end - TimelineModel.MIN)); edge = start
                    o.copy(start = start, duration = end - start, lane = own[d.index], from = if (o.isVideo) maxOf(0.0, o.from + (start - o.start) * o.speed) else o.from, keys = Keys.shift(o.keys, start - o.start), sound = SoundTune.shift(o.sound, start - o.start))
                }
                else -> { val last = if (o.isVideo && o.total > 0) o.start + (o.total - o.from) / o.speed else Double.MAX_VALUE; val stop = maxOf(o.start + TimelineModel.MIN, minOf(last, r.totalSeconds, beatNear(end + sec) ?: near(end + sec) ?: (end + sec))); edge = stop; o.copy(duration = stop - o.start, lane = own[d.index]) }
            }
            return TimelineModel.placeOverlay(r, d.index, next, compact) to edge
        }
        fun finish() {
            bar?.let { commit(dragged(current, true).first) }
            bar = null
        }
        // patti: chuni ho to seedha khincho; baaki ko dabakar rakho, fir khincho
        fun Modifier.moves(i: Int) = pointerInput(i) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val start = if (chosenOverlay == i) awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                else awaitLongPressOrCancellation(down.id)
                if (start == null) return@awaitEachGesture
                pickOverlay(i)
                bar = OverlayDrag(i, MOVE, 0f, scroll = vscroll.coerceIn(0f, vmax))
                val done = drag(start.id) { change -> val by = change.positionChange(); change.consume(); bar = bar?.let { it.copy(px = it.px + by.x, py = it.py + by.y) } }
                if (done) finish() else bar = null
            }
        }
        fun Modifier.resizes(i: Int, mode: Int) = pointerInput(i, mode) {
            detectHorizontalDragGestures(
                onDragStart = { bar = OverlayDrag(i, mode, 0f) }, onDragEnd = ::finish, onDragCancel = { bar = null },
            ) { change, dx -> change.consume(); bar = bar?.let { it.copy(px = it.px + dx) } }
        }
        val (live, edge) = dragged(shown, false)
        fun voiceTrim(i: Int, left: Boolean, px: Float): Voice? {
            var by = px / density / dpPerSec.toDouble()
            val v = shown.voices.getOrNull(i) ?: return null
            val at = (if (left) v.start else v.start + v.duration) + by
            beatNear(at)?.let { by += it - at }
            return if (left) Voices.trimStart(shown, i, by) else Voices.trimEnd(shown, i, by)
        }
        // khinchta kinara abhi kis beat par hai (naya beat = ek halka vibration)
        val pulled = vedge?.let { e -> voiceTrim(e.index, e.left, e.px)?.let { if (e.left) it.start else it.start + it.duration } }
            ?: trim?.let { starts.getOrNull(selected)?.plus(shown.clips.getOrNull(selected)?.duration ?: 0.0) }
            ?: edge.takeIf { bar != null && bar?.mode != MOVE }
        val onBeat = pulled?.let { at -> beatNear(at)?.takeIf { kotlin.math.abs(it - at) < 0.06 } }
        LaunchedEffect(onBeat) { if (onBeat != null) PhoneFeel.buzz(host) }
        val liveLanes = TimelineModel.overlayLanes(live.overlays)
        // patti khinchte waqt (aage wale nishan se) sab apni nayi jagah par sarakte hain
        val row = rowDrag
        // uthai patti kitni hili (dp, neeche = +), scroll ko jodkar, sire ki pattiyon tak seemit
        fun lift(d: RowDrag) = (d.py - (vscroll.coerceIn(0f, vmax) - d.scroll)).coerceIn(-ROW * maxOf(0, count - 1 - d.lane), ROW * d.lane)
        fun target(d: RowDrag) = (d.lane - (lift(d) / ROW).roundToInt()).coerceIn(0, maxOf(0, count - 1))
        val moving = row?.lane
        val rise = row?.let(::lift) ?: 0f
        val order = (0 until count).toMutableList().also { if (row != null && row.lane in it.indices) it.add(target(row), it.removeAt(row.lane)) }
        fun slot(lane: Int) = order.indexOf(lane).takeIf { it >= 0 } ?: lane

        // naya overlay chuno to uski patti saamne aa jaye
        LaunchedEffect(overlay, timeline.overlays.size) {
            val lane = lanes.getOrNull(overlay) ?: return@LaunchedEffect
            val top = base + ROW * (lane + 1)
            if (top - vscroll > region - TOP_GAP) vscroll = top - region + TOP_GAP else if (top - ROW < vscroll) vscroll = maxOf(0f, top - ROW)
        }
        // khinchte waqt upar / neeche kinare ke paas pahuncho to khud scroll ho
        val dragging by rememberUpdatedState(bar)
        val startTop by rememberUpdatedState(bar?.takeIf { it.mode == MOVE }?.let { d -> lanes.getOrNull(d.index)?.let { region - (base + ROW * (it + 1)) + d.scroll } })
        LaunchedEffect(bar?.index, bar?.mode) {
            while (dragging?.mode == MOVE) {
                withFrameNanos { }
                val top = (startTop ?: break) + (dragging?.py ?: break) / density
                val moved = (dragging?.py ?: break) / density   // jis taraf le ja rahe ho usi taraf scroll
                if (top < 4f && moved < -8f) vscroll = minOf(vmax, vscroll + 3f) else if (top + ROW > region - 4f && moved > 8f) vscroll = maxOf(0f, vscroll - 3f)
            }
        }

        // patti uthakar kinare tak le jao to khud scroll ho
        val rowNow by rememberUpdatedState(row)
        val regionNow by rememberUpdatedState(region)
        val maxNow by rememberUpdatedState(vmax)
        LaunchedEffect(row?.lane) {
            while (true) {
                val d = rowNow ?: break
                withFrameNanos { }
                val top = regionNow - (base + ROW * (d.lane + 1)) + d.scroll + d.py
                if (top < 4f && d.py < -8f) vscroll = minOf(maxNow, vscroll + 3f) else if (top + ROW > regionNow - 4f && d.py > 8f) vscroll = maxOf(0f, vscroll - 3f)
            }
        }

        Box(Modifier.offset(y = RULER.dp).fillMaxWidth().height(region.dp).clipToBounds()) { Box(shift.fillMaxSize()) {
            // aawaz (sabse neeche), uske upar text
            val whole = strip(x(0.0), maxOf(150f, (shown.totalSeconds * dpPerSec).toFloat()))
            if (addRow) TrackBlock(Modifier.offset(whole.x.dp, yOf(addTop).dp).wide(whole.w.dp).height(AUDIO.dp).clickable(onClick = onSound), if (music != null) Mo.SoundFill else Mo.Audio, if (music != null) Mo.SoundLine else Color.Transparent) {
                EdIcon(Icon.Note, 13.dp, if (music != null) Color.White else Mo.AudioText)
                Text(music?.substringAfterLast('/') ?: s.addAudio, color = if (music != null) Color.White else Mo.AudioText, fontSize = 11.sp, maxLines = 1)
            }
            if (wordRow && !words) TrackBlock(Modifier.offset(whole.x.dp, yOf(textTop(0)).dp).wide(whole.w.dp).height(AUDIO.dp).clickable { onText(maxOf(0, selected)) }, Mo.Surface, Color.Transparent) {
                EdIcon(Icon.Letter, 13.dp, Mo.Dim)
                Text(LocalEditorLabels.current.prop(Prop.PHONE_ADD_TEXT), color = Mo.Dim, fontSize = 11.sp, maxLines = 1)
            }
            shown.clips.forEachIndexed { i, c ->
                val left = x(starts[i])
                val w = (c.duration * dpPerSec).toFloat()
                if (left > width + LEAP || left + w < 0 || c.texts.isEmpty()) return@forEachIndexed
                val part = strip(left, w)
                TrackBlock(Modifier.offset(part.x.dp, yOf(textTop(0)).dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).clickable { onText(i) }, Mo.TextFill, Mo.TextLine) {
                    EdIcon(Icon.Letter, 13.dp, Color.White)
                    Text(c.texts.joinToString(" · ") { it.text }, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (said) shown.captions.forEachIndexed { i, c ->
                val left = x(c.start)
                val w = ((c.end - c.start) * dpPerSec).toFloat()
                if (left > width + LEAP || left + w < 0) return@forEachIndexed
                val part = strip(left, w)
                TrackBlock(Modifier.offset(part.x.dp, yOf(textTop(if (wordRow) 1 else 0)).dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).clickable { onCaption(i) }, Mo.TextFill, Mo.TextLine) {
                    EdIcon(Icon.Captions, 13.dp, Mo.Pick)
                    Text(c.text, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // voiceover: dabao = chuno (neeche menu), der tak dabakar khiskao, chuni patti ke peele kinare khinch kar chhota-bada
            shown.voices.forEachIndexed { i, saved ->
                val pull = vedge?.takeIf { it.index == i }
                val v = pull?.let { voiceTrim(i, it.left, it.px) } ?: saved
                val moved = held?.takeIf { it.first == i }?.second ?: 0f
                val left = x(v.start) + moved / density
                val w = (v.duration * dpPerSec).toFloat()
                if (pull == null && moved == 0f && (left > width + LEAP || left + w < 0)) return@forEachIndexed
                val picked = i == voicePick
                val rowY = voiceTop(voiceRow[i])
                val part = strip(left, w)
                key(i) {
                    val song = BeatCache.path(host, timeline, saved.source)
                    LaunchedEffect(song) { if (song != null) BeatCache.load(host, song) }
                    val file = host.resolve(shown, saved.source)
                    LaunchedEffect(file, saved.from, saved.duration) { if (file != null) WaveCache.load(host, file, saved.from, saved.from + saved.duration) }
                    val take = isTake(v.source)
                    Box(Modifier.offset(part.x.dp, yOf(rowY).dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).alpha(if (v.muted) .45f else 1f).clip(RoundedCornerShape(7.dp)).background(if (take) Mo.VoiceFill else Mo.SoundFill)
                        .border(if (picked) 2.dp else 1.dp, if (picked) Mo.Pick else if (take) Mo.VoiceLine else Mo.SoundLine, RoundedCornerShape(7.dp))
                        .pointerInput(i, saved, dpPerSec) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { held = i to 0f }, onDragCancel = { held = null },
                                onDragEnd = {
                                    val px = held?.second ?: 0f; held = null
                                    onMoveVoice(i, (saved.start + px / density / dpPerSec).coerceIn(0.0, maxOf(0.0, shown.totalSeconds - 0.3)))
                                },
                            ) { change, by -> change.consume(); held = i to ((held?.second ?: 0f) + by.x) }
                        }.clickable { onVoice(i) }, contentAlignment = Alignment.CenterStart) {
                        // asli lehar; jahan file se lehar na mile wahan sajavati lakeerein
                        val real = file != null && !WaveCache.missing(file)
                        val heard = if (real) WaveCache.reader(file!!) else null
                        val ink = (if (take) Mo.VoiceWave else Mo.SoundWave).copy(alpha = .55f)
                        Canvas(Modifier.fillMaxSize()) {
                            var k = (v.from * 40).toInt() + (part.cut / 3).toInt(); var at = (2 - part.cut % 3).dp.toPx()
                            val second = dpPerSec.dp.toPx(); val cut = part.cut.dp.toPx(); val mid = size.height / 2
                            val from = at; val step = 3.dp.toPx()
                            while (at < size.width) {
                                val half = if (heard != null) maxOf(.5.dp.toPx(), heard(v.from + (at + cut) / second.toDouble(), v.from + (at + cut + step) / second.toDouble()) * (mid - 4.dp.toPx()))
                                    else (1 + (k * 7 + k * k * 3) % 6).dp.toPx()
                                drawLine(ink, Offset(at, mid - half), Offset(at, mid + half), 1.5.dp.toPx())
                                at += step; k++
                            }
                            // beat ke nishan: yahin cut karein
                            for (b in BeatCache.of(song)) if (b >= v.from && b <= v.from + v.duration)
                                drawCircle(Mo.Pick, 2.dp.toPx(), Offset(((b - v.from) * dpPerSec - part.cut).toFloat().dp.toPx(), size.height - 3.5.dp.toPx()))
                        }
                        VolumeLine(v.sound, dpPerSec, v.duration, part.cut)
                        Row(Modifier.padding(start = if (picked) 16.dp else 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            EdIcon(if (v.muted) Icon.Mute else if (take) Icon.Mic else Icon.Note, 13.dp, Color.White)
                            Text(v.source.substringAfterLast('/').let { name -> if (name.substringAfterLast('.').lowercase() in setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp")) "♪ ${s.extractedAudio}" else if (name.startsWith("voice-")) s.voiceover else name.substringBeforeLast('.').replace(Regex("^\\d{13}-"), "") }, color = Color.White, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    if (picked) for (onLeft in listOf(true, false)) Box(Modifier.offset((if (onLeft) left - 4f else left + w - 12f).dp, yOf(rowY).dp).width(16.dp).height(AUDIO.dp)
                        .pointerInput(i, saved, dpPerSec, onLeft) {
                            detectHorizontalDragGestures(
                                onDragStart = { vedge = VoiceEdge(i, onLeft, 0f) }, onDragCancel = { vedge = null },
                                onDragEnd = {
                                    val px = vedge?.px ?: 0f; vedge = null
                                    voiceTrim(i, onLeft, px)?.let { onTrimVoice(i, it) }
                                },
                            ) { change, dx -> change.consume(); vedge = vedge?.let { it.copy(px = it.px + dx) } }
                        }, contentAlignment = if (onLeft) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.width(10.dp).height(AUDIO.dp).clip(RoundedCornerShape(4.dp)).background(Mo.Pick), contentAlignment = Alignment.Center) { Box(Modifier.width(2.dp).height(16.dp).background(Color(0xFF5A4300))) }
                    }
                }
            }
            if (shown.overlays.isEmpty()) TrackBlock(Modifier.offset(whole.x.dp, yOf(base + ROW).dp).wide(whole.w.dp).height(AUDIO.dp).clickable(onClick = onOverlay), Mo.Surface, Color.Transparent) {
                EdIcon(Icon.Pip, 13.dp, Mo.Dim)
                Text(s.addOverlay, color = Mo.Dim, fontSize = 11.sp, maxLines = 1)
            }

            // har overlay patti ki halki peeth
            for (lane in 0 until count) key("lane" + lanes.indexOf(lane)) {
                val held = moving == lane
                val from by animateFloatAsState(if (held) base + ROW * (lane + 1) - rise else base + ROW * (slot(lane) + 1), if (held) snap() else tween(180))
                Box(Modifier.zIndex(if (held) 1f else 0f).offset(0.dp, yOf(from).dp).wide((width + LEAP).dp).height((ROW - 2f).dp).background(if (held) Color(0xFF3A3A3A) else Color(0x0DFFFFFF)))
            }

            // khinchte waqt: yahan giregi
            bar?.takeIf { it.mode == MOVE }?.let { d -> live.overlays.getOrNull(d.index)?.let { o ->
                val part = strip(x(o.start), (o.duration * dpPerSec).toFloat())
                Box(Modifier.offset(part.x.dp, yOf(base + ROW * (liveLanes[d.index] + 1)).dp).wide(part.w.dp).height((ROW - 2f).dp)
                    .clip(RoundedCornerShape(6.dp)).background(Color(0x55FBC02D)))
            } }

            // chuni wali sabse upar rahe
            live.overlays.indices.sortedBy { if (it == overlay) 1 else 0 }.forEach { i -> key("overlay$i") {
                val on = i == overlay
                val o = live.overlays[i]
                val d = bar?.takeIf { it.index == i }
                val floating = d?.mode == MOVE
                val left = x(o.start)
                val w = (o.duration * dpPerSec).toFloat()
                // uthai hui patti ungli ke saath chalti hai; baaki (aur chhodne par) naram sarak kar jagah par
                val held = moving != null && lanes.getOrNull(i) == moving
                val goal = when {
                    floating -> base + ROW * ((lanes.getOrNull(i) ?: 0) + 1) - (d!!.py / density - (scrolled - d.scroll))
                    held -> base + ROW * (moving!! + 1) - rise
                    else -> base + ROW * (slot(liveLanes[i]) + 1)
                }
                val from by animateFloatAsState(goal, if (floating || held) snap() else tween(180))
                val top = yOf(from)
                val z = if (held || floating) 2f else 0f
                val tall = (ROW - 2f).dp
                val picture = rememberOverlayPicture(host, shown, o.source, o.from)
                val part = strip(left, w)
                Box(Modifier.zIndex(z).offset(part.x.dp, top.dp).wide(part.w.dp).height(tall).alpha(if (o.hidden) .4f else 1f)
                    .clip(if (on) RectangleShape else RoundedCornerShape(7.dp)).background(Mo.OverFill).border(1.dp, Mo.OverLine, if (on) RectangleShape else RoundedCornerShape(7.dp))
                    .clickable { pickOverlay(if (chosenOverlay == i) -1 else i) }.moves(i)) {
                    // shuru me ek chhoti tasveer, phir naam
                    Row(Modifier.fillMaxSize().padding(start = if (on) 5.dp else 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        val thumb = Modifier.size((ROW - 7f).dp).clip(RoundedCornerShape(5.dp))
                        if (picture != null) {
                            if (Stickers.isSticker(o.source)) StickerImage(picture, 0, thumb) else Image(picture, null, thumb, contentScale = ContentScale.Crop)
                        }
                        Text((if (Stickers.isSticker(o.source)) s.sticker else o.source.substringAfterLast('/').substringBeforeLast('.')) + if (on) " · ${TimelineModel.round1(o.duration)}s" else "",
                            color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (on) Box(Modifier.matchParentSize().border(3.dp, Mo.Pick))
                    VolumeLine(o.sound, dpPerSec, o.duration, part.cut)
                    if (on) KeyMarks(o.keys, dpPerSec, o.start, time, part.cut)
                }
                // video clip jaise hi kinare
                if (on) listOf(LEFT to left - HANDLE, RIGHT to left + w).forEach { (mode, at) ->
                    val round = if (mode == LEFT) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp) else RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                    key(mode) {
                        Box(Modifier.zIndex(z).offset(at.dp, top.dp).width(HANDLE.dp).height(tall).clip(round).background(Mo.Pick).resizes(i, mode), contentAlignment = Alignment.Center) {
                            Box(Modifier.width(4.dp).height(tall / 2).clip(RoundedCornerShape(2.dp)).background(Mo.Bg))
                        }
                    }
                }
            } }
        }
        // baayen sthir khana: har patti ka nishan, aankh, awaaz
        val later = LocalSoon.current
        Box(Modifier.width(HEADS.dp).fillMaxHeight().background(Mo.Bg))
        if (wordRow) TrackHead(yOf(textTop(0)), AUDIO, Icon.Letter, eye = false to later)
        if (said) TrackHead(yOf(textTop(if (wordRow) 1 else 0)), AUDIO, Icon.Captions, eye = false to later)
        if (count == 0) TrackHead(yOf(base + ROW), AUDIO, Icon.Pip, eye = false to later)
        for (lane in 0 until count) key("head" + lanes.indexOf(lane)) {
            val held = moving == lane
            val y = yOf(if (held) base + ROW * (lane + 1) - rise else base + ROW * (slot(lane) + 1))
            val off = timeline.overlays.indices.any { lanes[it] == lane && timeline.overlays[it].hidden }
            val sounded = current.overlays.indices.filter { lanes.getOrNull(it) == lane && current.overlays[it].isVideo }
            val quiet = sounded.all { current.overlays[it].volume <= 0.0 }
            // do se zyada patti ho to nishan pakad kar kram badlo
            val grip = if (count < 2) null else Modifier.pointerInput(lane, count) {
                detectVerticalDragGestures(
                    onDragStart = { rowDrag = RowDrag(lane, scroll = vscroll.coerceIn(0f, vmax)) },
                    onDragEnd = { rowDrag?.let { commit(TimelineModel.moveLane(current, it.lane, target(it))) }; rowDrag = null },
                    onDragCancel = { rowDrag = null },
                ) { change, dy -> change.consume(); rowDrag = rowDrag?.let { it.copy(py = it.py + dy / density) } }
            }
            TrackHead(y, AUDIO, if (grip != null) Icon.Grip else Icon.Pip, grip,
                eye = off to { commit(TimelineModel.setLaneHidden(current, lane, !off)) },
                sound = if (sounded.isEmpty()) null else quiet to {
                    commit(current.copy(overlays = current.overlays.mapIndexed { k, o -> if (k !in sounded) o else if (quiet) o.copy(volume = o.preMute.takeIf { it > 0.0 } ?: 1.0, preMute = 0.0) else o.copy(volume = 0.0, preMute = o.volume) }))
                })
        }
        for (row in 0 until voiceRows) {
            val ids = shown.voices.indices.filter { voiceRow[it] == row }
            if (ids.isEmpty()) continue
            val quiet = ids.all { shown.voices[it].muted }
            TrackHead(yOf(voiceTop(row)), AUDIO, if (row < takes) Icon.Mic else Icon.Note,
                sound = quiet to { commit(current.copy(voices = current.voices.mapIndexed { k, v -> if (k in ids) v.copy(muted = !quiet) else v })) })
        }
        if (addRow) TrackHead(yOf(addTop), AUDIO, Icon.Note)
        }
        // hari lakeer: khinchte waqt hamesha, hilte kinare par (kisi kinare ke paas ho to wahin chipki)
        if (edge != null) Box(shift.offset((x(edge) - 1f).dp, 22.dp).width(2.dp).fillMaxHeight().background(Color(0xFFB6D936)))

        // video
        Box(shift.fillMaxSize()) {
        shown.clips.forEachIndexed { i, c -> key(i) {
            val left = x(starts[i])
            val w = (c.duration * dpPerSec).toFloat()
            if (left <= width + LEAP + PRELOAD && left + w >= -PRELOAD) {   // (return@key se compiler galat class banata hai)
            val shape = RoundedCornerShape(5.dp)
            val on = i == selected
            val part = strip(left, w)
            Box(Modifier.offset(part.x.dp, videoY.dp).wide(part.w.dp).height(VIDEO.dp).padding(end = if (on) 0.dp else 1.dp).clip(if (on) RectangleShape else shape).background(Mo.Surface)
                .clickable { onSelect(i) }) {
                val path = host.resolve(shown, c.source)
                val tiles = ceil(w / TILE).toInt().coerceAtLeast(1)
                val first = (((-left - PRELOAD) / TILE).toInt()).coerceIn(0, tiles - 1)
                val last = (((width + PRELOAD - left) / TILE).toInt()).coerceIn(first, tiles - 1)
                for (k in first..last) key(k) {
                    Box(Modifier.offset((k * TILE - part.cut).dp).width(TILE.dp).fillMaxHeight()) {
                        rememberFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, (k - k % SHARE) * TILE / dpPerSec.toDouble())))?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter))
                        }
                    }
                }
                if (on) Box(Modifier.matchParentSize().border(3.dp, Mo.Pick))
                VolumeLine(c.sound, dpPerSec, c.duration, part.cut)
                if (on) KeyMarks(c.keys, dpPerSec, starts[i], time, part.cut)
                if (on) Text("${TimelineModel.round1(c.duration)}s" + if (c.curve.isNotEmpty()) " · ∿ ${TimelineModel.round1(c.speed)}x" else if (c.speed != 1.0) " · ${c.speed}x" else "",
                    Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Color(0xCC000000)).padding(horizontal = 8.dp, vertical = 2.dp), color = Color.White, fontSize = 11.sp)
            }
        } } }
        // do clips ke beech: transition ka button (chuni clip ke dono kinaron par handle hote hain)
        for (i in 1..shown.clips.lastIndex) {
            val at = x(starts[i])
            if (i == selected || i == selected + 1 || at < -20f || at > width + LEAP + 20f) continue
            val set = shown.clips[i].transition.isNotEmpty()
            Box(Modifier.offset((at - 14f).dp, (videoY + VIDEO / 2 - 14f).dp).size(28.dp).clip(CircleShape).background(if (set) Mo.Pick else Color(0xFFC5C7DA))
                .border(2.dp, Mo.Bg, CircleShape).clickable { onTransition(i) }, contentAlignment = Alignment.Center) {
                EdIcon(Icon.Bowtie, 16.dp, Mo.Bg)
            }
        }
        // chuni clip ke peele kinare: jise khincho sirf wahi hile
        shown.clips.getOrNull(selected)?.let { c ->
            listOf(true to x(starts[selected]) - HANDLE, false to x(starts[selected] + c.duration)).forEach { (isLeft, at) ->
                val round = if (isLeft) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp) else RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                key(isLeft) {
                    Box(Modifier.offset(at.dp, videoY.dp).width(HANDLE.dp).height(VIDEO.dp).clip(round).background(Mo.Pick)
                        .pointerInput(selected) {
                            detectHorizontalDragGestures(
                                // drag ke beech playhead nahi hilta (timeline khisakne se handle ungli ke neeche se hat jata tha); drag khatam hone par hi
                                onDragStart = { trim = isLeft to 0f },
                                onDragEnd = {
                                    trim?.let { t ->
                                        val result = trimmed(current, selected, t)
                                        commit(result)
                                        // chhantne ke baad playhead usi kinare par (nayi clip ka shuru / ant)
                                        result.clips.getOrNull(selected)?.let { c ->
                                            val st = TimelineModel.starts(result)[selected]
                                            seek(if (t.first) st else (st + c.duration - 0.01).coerceAtLeast(st))
                                        }
                                    }
                                    trim = null
                                },
                                onDragCancel = { trim = null },
                            ) { change, dx -> change.consume(); trim = trim?.let { it.first to it.second + dx } }
                        }, contentAlignment = Alignment.Center) { Text(if (isLeft) "‹" else "›", color = Mo.Bg, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
                }
            }
        }
        }
        // video patti ka sthir khana
        val later = LocalSoon.current
        Box(Modifier.offset(y = videoY.dp).width(HEADS.dp).height(VIDEO.dp).background(Mo.Bg))
        val videos = shown.clips.filter { it.source.substringAfterLast('.').lowercase() !in PHOTO_EXT }
        val silent = videos.all { it.volume <= 0.0 }
        TrackHead(videoY, VIDEO, Icon.Film, eye = false to later, sound = if (videos.isEmpty()) null else silent to {
            commit(current.copy(clips = current.clips.map { c -> if (c.source.substringAfterLast('.').lowercase() in PHOTO_EXT) c else if (silent) c.copy(volume = c.preMute.takeIf { it > 0.0 } ?: 1.0, preMute = 0.0) else c.copy(volume = 0.0, preMute = c.volume) }))
        })
        // "+ Add": video ke ant ke saath; ant parde ke bahar ho to daayen kinare par
        val total = shown.totalSeconds
        val empty = shown.clips.isEmpty()
        Column(Modifier.offset {
            val end = (width / 2 + (total - clockOf()) * dpPerSec).toFloat() + HANDLE + 6f
            IntOffset((if (empty) width - 48f else minOf(end, width - 48f)).dp.roundToPx(), videoY.dp.roundToPx())
        }.width(44.dp).height(VIDEO.dp).clip(RoundedCornerShape(10.dp)).background(Mo.Surface).border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(10.dp)).clickable(onClick = onAdd),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            EdIcon(Icon.Plus, 18.dp, Color.White)
            Text(LocalEditorLabels.current.prop(Prop.PHONE_ADD), color = Mo.Dim, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
        }
        }

        // samay ki patti ke neeche halki rekha; pill aur ruler iske upar hi rahte hain
        Box(Modifier.offset(y = (RULER - 1f).dp).fillMaxWidth().height(1.dp).background(Mo.Dim.copy(alpha = .35f)))
        if (drag == null) {
            Box(Modifier.offset((width / 2 - 1).dp, 22.dp).width(2.dp).fillMaxHeight().background(Mo.Playhead))
            Canvas(Modifier.offset((width / 2 - 5).dp, 13.dp).size(10.dp, 13.dp)) {
                drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height * .6f); lineTo(size.width / 2, size.height); lineTo(0f, size.height * .6f); close() }, Mo.Playhead)
            }
        }
        // khali project: playhead par bada peela "+"
        if (shown.clips.isEmpty()) Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).clickable(onClick = onAdd), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Mo.Pick.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Mo.Surface).border(2.dp, Mo.Pick, CircleShape), contentAlignment = Alignment.Center) { EdIcon(Icon.Plus, 20.dp, Mo.Pick) }
            }
            Text(LocalEditorLabels.current.prop(Prop.PHONE_ADD_MEDIA), color = Mo.Pick, fontSize = 11.sp, lineHeight = 14.sp)
        }
        Box(Modifier.align(Alignment.TopStart).padding(2.dp)) { IconBtn(Icon.Prev, { onSeek(0.0) }, size = 14.dp, tint = Mo.Text) }
        Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) { IconBtn(Icon.Next, { onSeek(shown.totalSeconds) }, size = 14.dp, tint = Mo.Text) }
    }
}

/** Keyframe ke heere (patti ke andar). */
@Composable
internal fun BoxScope.KeyMarks(keys: String, dpPerSec: Float, origin: Double, time: () -> Double, cut: Float = 0f) {
    if (keys.isEmpty()) return
    remember(keys) { Keys.parse(keys) }.forEach { key ->
        // playhead isi keyframe par ho to peela
        val here by remember { derivedStateOf { kotlin.math.abs(time() - (origin + key.t)) <= Keys.NEAR } }
        if (key.t >= -0.01) Box(Modifier.align(Alignment.BottomStart).offset(((key.t * dpPerSec).toFloat() - cut).dp - (if (here) 7.9f else 7.5f).dp, (-3).dp).size((if (here) 15.75f else 15f).dp).rotate(45f).background(if (here) Mo.Pick else Color.White).border(1.dp, Color.Black))
    }
}

/** Ek patti ka rangeen tukda: nishan aur naam. */
@Composable
private fun TrackBlock(modifier: Modifier, fill: Color, line: Color, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Row(modifier.clip(shape).background(fill).border(1.dp, line, shape).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

/**
 * Baayen sthir khane ki ek patti: [type] [aankh] [awaaz]. `eye`: (band hai?, dabane par), `sound`: (chup hai?, dabane par).
 * `grip`: type wale nishan ko pakadne ka kaam.
 */
@Composable
private fun TrackHead(y: Float, height: Float, type: Icon, grip: Modifier? = null, eye: Pair<Boolean, () -> Unit>? = null, sound: Pair<Boolean, () -> Unit>? = null) {
    Row(Modifier.offset(y = y.dp).width((HEADS - 4f).dp).height(height.dp).clip(RoundedCornerShape(7.dp)).background(Mo.Surface), verticalAlignment = Alignment.CenterVertically) {
        Box((grip ?: Modifier).width(HEAD.dp).fillMaxHeight(), contentAlignment = Alignment.Center) { EdIcon(type, 16.dp, Mo.Dim) }
        if (eye != null) Box(Modifier.width(HEAD.dp).fillMaxHeight().clickable(onClick = eye.second), contentAlignment = Alignment.Center) {
            EdIcon(if (eye.first) Icon.EyeOff else Icon.Eye, 16.dp, if (eye.first) Mo.Dim else Mo.Text)
        }
        if (sound != null) Box(Modifier.width(HEAD.dp).fillMaxHeight().clickable(onClick = sound.second), contentAlignment = Alignment.Center) {
            EdIcon(if (sound.first) Icon.Mute else Icon.Speaker, 16.dp, if (sound.first) Mo.Dim else Mo.Text)
        }
    }
}


private val PHOTO_EXT = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
