package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.*
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TILE = 56f
private const val PRELOAD = 2 * TILE   // screen ke bahar itni tasveerein pehle se
private const val SQUARE = 48f
private const val HANDLE = 18f
private const val PITCH = 64f

/** Clip dabakar pakdi gayi: `from` kaunsi, `x` pakadte waqt ungli (dp), `dx` kitni khiski. */
private data class Held(val from: Int, val x: Float, val dx: Float = 0f) {
    fun target(last: Int) = (from + (dx / PITCH).roundToInt()).coerceIn(0, last)
}

/** Screen se chaudi cheez bhi poori chaudai ki bane, shuruaat apni jagah par rahe. */
private fun Modifier.wide(width: Dp) = wrapContentWidth(Alignment.Start, unbounded = true).width(width)

private fun clock(t: Double) = "${t.toInt() / 60}:${(t.toInt() % 60).toString().padStart(2, '0')}"

/**
 * Playhead beech me sthir; ungli se timeline sarakti hai, do ungli se zoom. Patriyan: text, aawaz, video
 * (clips ke beech transition ke gol button, chuni clip par peele kinare, daayen "+"). `dpPerSec` = zoom.
 */
@Composable
internal fun MobileTimeline(
    host: TimelineHost, timeline: Timeline, time: Double, selected: Int, dpPerSec: Float,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onCommit: (Timeline) -> Unit,
    onMoved: (Int) -> Unit, onText: (Int) -> Unit, onSound: () -> Unit, onTransition: (Int) -> Unit, onAdd: () -> Unit, onOverlay: () -> Unit, modifier: Modifier,
) {
    val s = LocalEditorLabels.current
    val density = LocalDensity.current.density
    val now by rememberUpdatedState(time)
    val zoom by rememberUpdatedState(dpPerSec)
    val seek by rememberUpdatedState(onSeek)
    val scale by rememberUpdatedState(onZoom)
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(timeline)
    val moved by rememberUpdatedState(onMoved)
    val commit by rememberUpdatedState(onCommit)
    var held by remember { mutableStateOf<Held?>(null) }
    var trim by remember { mutableStateOf<Pair<Boolean, Float>?>(null) }   // (baayan kinara?, px)
    fun trimmed(r: Timeline, i: Int, t: Pair<Boolean, Float>): Timeline {
        val sec = (t.second / density / zoom).toDouble()
        val c = r.clips.getOrNull(i) ?: return r
        return if (t.first) TimelineModel.trimStart(r, i, sec) else TimelineModel.setDuration(r, i, c.duration + sec)
    }
    val shown = trim?.let { trimmed(timeline, selected, it) } ?: timeline
    // saari timeline ki tasveerein pehle hi bana lo, taaki chalte waqt load hoti na dikhein
    LaunchedEffect(timeline, dpPerSec) {
        var left = 300
        for (c in timeline.clips) {
            val path = host.resolve(timeline, c.source) ?: continue
            val tiles = ceil(c.duration * dpPerSec / TILE).toInt().coerceAtLeast(1)
            for (k in 0 until tiles) {
                if (left-- <= 0) return@LaunchedEffect
                preloadFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * TILE / dpPerSec.toDouble())))
            }
        }
    }
    val starts = TimelineModel.starts(shown)

    BoxWithConstraints(modifier.background(Mo.Bg).clipToBounds()
        .pointerInput(Unit) { detectTapGestures { select(-1) } }   // khali jagah dabao: chunav hatao
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, z, _ ->
                if (z != 1f) scale((zoom * z).coerceIn(20f, 200f))
                if (pan.x != 0f) seek(now - pan.x / density / zoom)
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
                    val t = now + (x - size.width / density / 2) / zoom
                    if (at.y >= size.height - 70f * density && t >= 0 && t < current.totalSeconds) held = Held(TimelineModel.sceneAt(current, t), x)
                },
                onDragEnd = ::drop, onDragCancel = { held = null },
            ) { change, amount -> if (held != null) { change.consume(); held = held?.let { it.copy(dx = it.dx + amount.x / density) } } }
        }) {
        val width = maxWidth.value
        // main video sabse neeche; uske upar aawaz, phir text, phir overlay
        val videoY = maxOf(100f, maxHeight.value - 66f)
        val audioY = videoY - 36f
        val textY = audioY - 30f
        val overlayY = if (shown.clips.any { it.texts.isNotEmpty() }) textY - 30f else textY
        // baayan kinara khinchte waqt daayan kinara (aur aage ki clips) apni jagah rahein
        val held0 = if (trim?.first == true) (timeline.clips.getOrNull(selected)?.duration ?: 0.0) - (shown.clips.getOrNull(selected)?.duration ?: 0.0) else 0.0
        fun x(t: Double) = (width / 2 + (t - time + held0) * dpPerSec).toFloat()

        // samay ki patti
        val step = if (dpPerSec >= 70) 1 else if (dpPerSec >= 35) 2 else 5
        for (t in 0..shown.totalSeconds.toInt() step step) {
            val at = x(t.toDouble())
            if (at in -40f..width) Text(clock(t.toDouble()), Modifier.offset(x = at.dp, y = 7.dp), color = Mo.Dim, fontSize = 11.sp)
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

        // text
        if (drag == null) shown.clips.forEachIndexed { i, c ->
            val left = x(starts[i])
            val w = (c.duration * dpPerSec).toFloat()
            if (left > width || left + w < 0 || c.texts.isEmpty()) return@forEachIndexed
            Box(Modifier.offset(left.dp, textY.dp).wide(w.dp).height(26.dp).padding(end = 1.dp).clip(RoundedCornerShape(5.dp)).background(Mo.Words)
                .clickable { onText(i) }.padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text(c.texts.joinToString(" · ") { it.text }, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (drag == null) {
        // aawaz
        val music = shown.music?.takeIf { it.isNotBlank() }
        Box(Modifier.offset(x(0.0).dp, overlayY.dp).wide(maxOf(150f, (shown.totalSeconds * dpPerSec).toFloat()).dp).height(26.dp).clip(RoundedCornerShape(5.dp))
            .background(Mo.Surface).clickable(onClick = onOverlay).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
            Text("▣ " + s.addOverlay, color = Mo.Dim, fontSize = 12.sp, maxLines = 1)
        }
        Box(Modifier.offset(x(0.0).dp, audioY.dp).wide(maxOf(150f, (shown.totalSeconds * dpPerSec).toFloat()).dp).height(30.dp).clip(RoundedCornerShape(5.dp))
            .background(Mo.Audio).clickable(onClick = onSound).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
            Text("♪ " + (music?.substringAfterLast('/') ?: s.addAudio), color = Mo.AudioText, fontSize = 12.sp, maxLines = 1)
        }

        // video
        shown.clips.forEachIndexed { i, c -> key(i) {
            val left = x(starts[i])
            val w = (c.duration * dpPerSec).toFloat()
            if (left <= width + PRELOAD && left + w >= -PRELOAD) {   // (return@key se compiler galat class banata hai)
            val shape = RoundedCornerShape(5.dp)
            val on = i == selected
            Box(Modifier.offset(left.dp, videoY.dp).wide(w.dp).height(58.dp).padding(end = if (on) 0.dp else 1.dp).clip(if (on) RectangleShape else shape).background(Mo.Surface)
                .clickable { onSelect(i) }) {
                val path = host.resolve(shown, c.source)
                val tiles = ceil(w / TILE).toInt().coerceAtLeast(1)
                val first = (((-left - PRELOAD) / TILE).toInt()).coerceIn(0, tiles - 1)
                val last = (((width + PRELOAD - left) / TILE).toInt()).coerceIn(first, tiles - 1)
                for (k in first..last) key(k) {
                    Box(Modifier.offset((k * TILE).dp).width(TILE.dp).fillMaxHeight()) {
                        rememberFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * TILE / dpPerSec.toDouble())))?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter))
                        }
                    }
                }
                if (on) Box(Modifier.matchParentSize().border(3.dp, Mo.Pick))
                if (on) Text("${TimelineModel.round1(c.duration)}s" + if (c.speed != 1.0) " · ${c.speed}x" else "",
                    Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Color(0xCC000000)).padding(horizontal = 8.dp, vertical = 2.dp), color = Color.White, fontSize = 11.sp)
            }
        } } }
        // do clips ke beech: transition ka button (chuni clip ke dono kinaron par handle hote hain)
        for (i in 1..shown.clips.lastIndex) {
            val at = x(starts[i])
            if (i == selected || i == selected + 1 || at < -20f || at > width + 20f) continue
            val set = shown.clips[i].transition.isNotEmpty()
            Box(Modifier.offset((at - 14f).dp, (videoY + 15f).dp).size(28.dp).clip(CircleShape).background(if (set) Mo.Pick else Color(0xFFC5C7DA))
                .border(2.dp, Mo.Bg, CircleShape).clickable { onTransition(i) }, contentAlignment = Alignment.Center) {
                EdIcon(Icon.Bowtie, 16.dp, Mo.Bg)
            }
        }
        // chuni clip ke peele kinare: jise khincho sirf wahi hile
        shown.clips.getOrNull(selected)?.let { c ->
            listOf(true to x(starts[selected]) - HANDLE, false to x(starts[selected] + c.duration)).forEach { (isLeft, at) ->
                val round = if (isLeft) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp) else RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                key(isLeft) {
                    Box(Modifier.offset(at.dp, videoY.dp).width(HANDLE.dp).height(58.dp).clip(round).background(Mo.Pick)
                        .pointerInput(selected) {
                            detectHorizontalDragGestures(
                                onDragStart = { trim = isLeft to 0f },
                                onDragEnd = {
                                    trim?.let { t ->
                                        val result = trimmed(current, selected, t)
                                        commit(result)
                                        // left trim ke baad bhi nazara wahi rahe
                                        if (t.first) seek(now - ((current.clips.getOrNull(selected)?.duration ?: 0.0) - (result.clips.getOrNull(selected)?.duration ?: 0.0)))
                                    }
                                    trim = null
                                },
                                onDragCancel = { trim = null },
                            ) { change, dx -> change.consume(); trim = trim?.let { it.first to it.second + dx } }
                        }, contentAlignment = Alignment.Center) { Box(Modifier.width(4.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Bg)) }
                }
            }
        }
        Box(Modifier.offset((width - 46).dp, (videoY + 7f).dp).size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).clickable(onClick = onAdd), contentAlignment = Alignment.Center) {
            Text("+", color = Color.Black, fontSize = 26.sp)
        }
        }

        if (drag == null) Box(Modifier.offset((width / 2 - 1).dp, 24.dp).width(2.dp).fillMaxHeight().background(Color.White))
        Text("${clock(time)} / ${clock(shown.totalSeconds)}", Modifier.align(Alignment.TopCenter).padding(top = 2.dp)
            .clip(RoundedCornerShape(14.dp)).background(Mo.Surface).padding(horizontal = 12.dp, vertical = 4.dp), color = Mo.Text, fontSize = 12.sp)
        Box(Modifier.align(Alignment.TopStart).padding(2.dp)) { IconBtn(Icon.Prev, { onSeek(0.0) }, size = 14.dp, tint = Mo.Text) }
        Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) { IconBtn(Icon.Next, { onSeek(shown.totalSeconds) }, size = 14.dp, tint = Mo.Text) }
    }
}
