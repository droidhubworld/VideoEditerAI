package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*

/** Popup ke upar wali chhoti timeline ki unchai (dp). */
internal const val MINI = 56f
internal const val MINI_CLIP = 0
internal const val MINI_OVERLAY = 1
internal const val MINI_VOICE = 2
private const val TILES = 7
private const val AROUND = 1.5   // transition me kataav ke dono taraf itne second

/** `at` (`MINI_*`, kaunsa) kab se kab tak; null = poora project. */
internal fun Timeline.miniSpan(at: Pair<Int, Int>?): Pair<Double, Double> = when (at?.first) {
    MINI_VOICE -> voices.getOrNull(at.second)?.let { it.start to it.duration }
    null -> null
    else -> span(at)
} ?: (0.0 to totalSeconds)

/**
 * Popup khula ho tab bhi dikhne wali patti: jis cheez par kaam ho raha hai uski tasveerein (aawaz ki lehar), playhead aur ◆.
 * Khincho ya dabao = wahan jao, ◆ ke paas dabao = theek usi par. Clip / overlay par aage-peeche ke ◆ aur "+ ◆ / − ◆".
 * `cut` = transition ka pal: tab patti kataav ke dono taraf ka hissa dikhati hai.
 * `marked` = ◆ kahan (Mask ka popup: mask ke apne); null = cheez ke keyframe.
 * `onKey` null = is tool me keyframe nahi chalta (button dhundhla, `onLocked` wajah batata hai).
 */
@Composable
internal fun MiniTrack(host: TimelineHost, timeline: Timeline, at: Pair<Int, Int>?, time: () -> Double, onSeek: (Double) -> Unit, onKey: (() -> Unit)?, onLocked: () -> Unit, cut: Double? = null, marked: List<Double>? = null) {
    val (start, length) = if (cut == null) timeline.miniSpan(at) else maxOf(0.0, cut - AROUND).let { it to minOf(timeline.totalSeconds, cut + AROUND) - it }
    val overlay = at?.takeIf { it.first == MINI_OVERLAY }?.let { timeline.overlays.getOrNull(it.second) }
    val clip = at?.takeIf { it.first == MINI_CLIP }?.let { timeline.clips.getOrNull(it.second) }
    val voice = at?.takeIf { it.first == MINI_VOICE }?.let { timeline.voices.getOrNull(it.second) }
    val keys = overlay?.keys ?: clip?.keys.orEmpty()
    val list = remember(keys, marked) { marked?.map { Key(it) } ?: Keys.parse(keys) }
    val seek by rememberUpdatedState(onSeek)
    val span by rememberUpdatedState(start to length)
    val marks by rememberUpdatedState(list)
    // aakhri pal par agli cheez dikhne lagti hai: zara andar
    fun go(local: Double) = seek(span.first + local.coerceIn(0.0, maxOf(0.0, span.second - 0.02)))
    Row(Modifier.fillMaxWidth().height(MINI.dp).background(Mo.Bg).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val keyed = clip != null || overlay != null
        val local = { time() - span.first }
        val here by remember { derivedStateOf { marks.any { abs(it.t - local()) <= Keys.NEAR } } }
        val before by remember { derivedStateOf { marks.lastOrNull { it.t < local() - Keys.NEAR }?.t } }
        val next by remember { derivedStateOf { marks.firstOrNull { it.t > local() + Keys.NEAR }?.t } }
        if (keyed) MiniButton(before != null, { before?.let(::go) }) { arrow(it, true) }
        val shape = RoundedCornerShape(6.dp)
        Box(Modifier.weight(1f).height(44.dp).clip(shape).background(Mo.Surface).border(1.5.dp, if (at != null || cut != null) Mo.Pick else Mo.Dash, shape)) {
            if (voice != null) MiniWave(host, timeline, voice)
            else Row(Modifier.fillMaxSize()) {
                for (i in 0 until TILES) key(i) {
                    val part = length * (i + .5) / TILES
                    val tile = Modifier.weight(1f).fillMaxHeight()
                    if (overlay != null) {
                        val picture = rememberOverlayPicture(host, timeline, overlay.source, if (overlay.isVideo) overlay.sourceAt(start + part) else 0.0)
                        if (picture == null) Spacer(tile) else if (Stickers.isSticker(overlay.source)) StickerImage(picture, 0, tile) else Image(picture, null, tile, contentScale = ContentScale.Crop)
                    } else {
                        val n = if (clip != null) at.second else TimelineModel.sceneAt(timeline, start + part)
                        val c = timeline.clips.getOrNull(n)
                        val inside = if (clip != null) part else start + part - (TimelineModel.starts(timeline).getOrNull(n) ?: 0.0)
                        val picture = rememberFrame(host, c?.let { host.resolve(timeline, it.source) }, c?.let { TimelineModel.sourceTime(it, inside.coerceIn(0.0, it.duration)) } ?: 0.0)
                        if (picture == null) Spacer(tile) else Image(picture, null, tile, contentScale = ContentScale.Crop, colorFilter = filterColor(c?.filter.orEmpty()))
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        val t = (p.x / size.width).coerceIn(0f, 1f) * span.second
                        go(marks.minByOrNull { abs(it.t - t) }?.t?.takeIf { abs(it - t) / span.second.coerceAtLeast(.01) * size.width <= 14.dp.toPx() } ?: t)
                    }
                }
                .pointerInput(Unit) { detectHorizontalDragGestures { move, _ -> move.consume(); go((move.position.x / size.width).coerceIn(0f, 1f).toDouble() * span.second) } }) {
                val now = time() - start
                fun x(t: Double) = (t / length.coerceAtLeast(.01)).toFloat() * size.width
                for (k in list) diamond(Offset(x(k.t).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), size.height - 9.dp.toPx()), if (abs(k.t - now) <= Keys.NEAR) Mo.Pick else Color.White, true)
                if (cut != null) drawLine(Color.White, Offset(x(cut - start), 0f), Offset(x(cut - start), size.height), 3.dp.toPx())
                if (now >= -1e-6 && now <= length + 1e-6) {
                    val at0 = x(now).coerceIn(3.5.dp.toPx(), size.width - 3.5.dp.toPx())   // kinare par peele chaukhate ke peechhe na chhupe
                    drawLine(Mo.Playhead, Offset(at0, 0f), Offset(at0, size.height), 2.5.dp.toPx())
                    drawCircle(Mo.Playhead, 3.5.dp.toPx(), Offset(at0, 3.dp.toPx()))
                }
            }
        }
        if (keyed) {
            MiniButton(next != null, { next?.let(::go) }) { arrow(it, false) }
            MiniButton(onKey != null, onKey ?: onLocked, always = true) { ink ->
                val mid = Offset(size.width * .62f, size.height / 2); diamond(mid, if (here && onKey != null) Mo.Pick else ink, here)
                val w = 3.5.dp.toPx(); val at0 = Offset(size.width * .2f, size.height / 2)
                drawLine(ink, at0 - Offset(w, 0f), at0 + Offset(w, 0f), 1.6.dp.toPx()); if (!here) drawLine(ink, at0 - Offset(0f, w), at0 + Offset(0f, w), 1.6.dp.toPx())
            }
        }
    }
}

@Composable
private fun MiniButton(on: Boolean, onClick: () -> Unit, always: Boolean = false, draw: DrawScope.(Color) -> Unit) {
    val ink = if (on) Mo.Text else Mo.Dim.copy(alpha = .5f)
    Canvas(Modifier.size(32.dp, 44.dp).clip(RoundedCornerShape(8.dp)).background(Mo.Surface).clickable(enabled = on || always, onClick = onClick)) { draw(ink) }
}

private fun DrawScope.diamond(at: Offset, ink: Color, full: Boolean) {
    val r = 5.5.dp.toPx()
    val path = Path().apply { moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close() }
    if (full) { drawPath(path, ink); drawPath(path, Color.Black, style = Stroke(1.dp.toPx())) } else drawPath(path, ink, style = Stroke(1.6.dp.toPx()))
}

/** "◀◆" / "◆▶": pichhla ya agla keyframe. */
private fun DrawScope.arrow(ink: Color, back: Boolean) {
    val y = size.height / 2; val d = 4.dp.toPx(); val tip = size.width * if (back) .2f else .8f; val away = if (back) d else -d
    drawLine(ink, Offset(tip, y), Offset(tip + away, y - d), 1.8.dp.toPx()); drawLine(ink, Offset(tip, y), Offset(tip + away, y + d), 1.8.dp.toPx())
    diamond(Offset(size.width * if (back) .62f else .38f, y), ink, false)
}

@Composable
private fun MiniWave(host: TimelineHost, timeline: Timeline, v: Voice) {
    val file = host.resolve(timeline, v.source)
    LaunchedEffect(file, v.from, v.duration) { if (file != null) WaveCache.load(host, file, v.from, v.from + v.duration) }
    val heard = if (file != null && !WaveCache.missing(file)) WaveCache.reader(file) else null
    Canvas(Modifier.fillMaxSize().background(Mo.VoiceFill)) {
        val step = 3.dp.toPx(); val mid = size.height / 2; val each = v.duration * step / size.width
        var x = step / 2; var t = v.from
        while (x < size.width) {
            val half = maxOf(1.dp.toPx(), (heard?.invoke(t, t + each) ?: .3f) * (mid - 4.dp.toPx()))
            drawLine(Mo.VoiceWave, Offset(x, mid - half), Offset(x, mid + half), 1.5.dp.toPx()); x += step; t += each
        }
    }
}

/** Popup me ▶: sirf ek hissa baar-baar (chuni clip, ya transition ke aas-paas). User roke ya kahin aur jaye to band. */
@Stable
internal class LoopPlay(private val scope: CoroutineScope, private val seek: (Double) -> Unit, private val play: () -> Unit, private val playing: () -> Boolean,
                        /** Der se aaya frame agli clip na dikha de: hisse ke ant par rok. */
                        private val fence: (Double?) -> Unit = {}) {
    var on by mutableStateOf(false)
        private set
    private var job: Job? = null

    fun stop() { if (on) fence(null); on = false; job?.cancel() }
    fun start(part: Pair<Double, Double>, time: Double) {
        on = true; fence(part.second - .001)
        if (time < part.first - 1e-6 || time >= part.second - .05) again(part) else play()
    }
    /** Samay ya chalna badla: hissa poora hua (ya project ka ant aa gaya) to phir shuru se. */
    fun tick(part: Pair<Double, Double>?, time: Double, going: Boolean) {
        if (!on || job?.isActive == true) return
        if (part == null) { stop(); return }
        fence(part.second - .001)   // loop ke beech clip chhoti-badi hui ho to
        if (time >= part.second - .03 || !going) again(part)
    }
    private fun again(part: Pair<Double, Double>) {
        job?.cancel()
        job = scope.launch { seek(part.first); delay(60); if (on && !playing()) play() }
    }
}
