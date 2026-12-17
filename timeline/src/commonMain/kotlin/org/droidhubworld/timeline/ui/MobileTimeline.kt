package org.droidhubworld.timeline.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import kotlin.math.ceil

private const val TILE = 56f

/** Screen se chaudi cheez bhi poori chaudai ki bane, shuruaat apni jagah par rahe. */
private fun Modifier.wide(width: Dp) = wrapContentWidth(Alignment.Start, unbounded = true).width(width)

/**
 * Playhead beech me sthir; ungli se timeline sarakti hai, do ungli se zoom. Chuni clip ke kinare khinch kar lambai badlo.
 * `dpPerSec` = zoom.
 */
@Composable
internal fun MobileTimeline(
    host: TimelineHost, timeline: Timeline, time: Double, selected: Int, dpPerSec: Float,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onCommit: (Timeline) -> Unit,
) {
    val density = LocalDensity.current.density
    val now by rememberUpdatedState(time)
    val zoom by rememberUpdatedState(dpPerSec)
    val seek by rememberUpdatedState(onSeek)
    val scale by rememberUpdatedState(onZoom)
    val current by rememberUpdatedState(timeline)
    var trim by remember { mutableStateOf<Pair<Boolean, Float>?>(null) }   // (baayan kinara?, px)
    fun trimmed(r: Timeline, i: Int, t: Pair<Boolean, Float>): Timeline {
        val sec = (t.second / density / zoom).toDouble()
        val c = r.clips.getOrNull(i) ?: return r
        return if (t.first) TimelineModel.trimStart(r, i, sec) else TimelineModel.setDuration(r, i, c.duration + sec)
    }
    val shown = trim?.let { trimmed(timeline, selected, it) } ?: timeline
    val starts = TimelineModel.starts(shown)

    BoxWithConstraints(Modifier.fillMaxWidth().height(176.dp).background(Ed.Deep).clipToBounds()
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, z, _ ->
                if (z != 1f) scale((zoom * z).coerceIn(20f, 200f))
                if (pan.x != 0f) seek(now - pan.x / density / zoom)
            }
        }) {
        val width = maxWidth.value
        fun x(t: Double) = (width / 2 + (t - time) * dpPerSec).toFloat()
        val step = if (dpPerSec >= 70) 1 else if (dpPerSec >= 35) 2 else 5
        for (t in 0..shown.totalSeconds.toInt() step step) {
            val at = x(t.toDouble())
            if (at in -40f..width) Text(timecode(t.toDouble()).substring(3, 8), Modifier.offset(x = at.dp, y = 4.dp), color = Ed.Dim, fontSize = 10.sp)
        }
        shown.clips.forEachIndexed { i, c ->
            val left = x(starts[i])
            val w = (c.duration * dpPerSec).toFloat()
            if (left > width || left + w < 0) return@forEachIndexed
            val shape = RoundedCornerShape(4.dp)
            if (c.texts.isNotEmpty()) Box(Modifier.offset(left.dp, 24.dp).wide(w.dp).height(28.dp).padding(end = 1.dp).clip(shape).background(Color(0xFF6C4AD8))
                .clickable { onSelect(i) }.padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text(c.texts.joinToString(" · ") { it.text }, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.offset(left.dp, 58.dp).wide(w.dp).height(64.dp).padding(end = 1.dp).clip(shape).background(Ed.Clip)
                .border(if (i == selected) 2.dp else 0.dp, if (i == selected) Ed.Accent else Color.Transparent, shape).clickable { onSelect(i) }) {
                val path = host.resolve(shown, c.source)
                val tiles = ceil(w / TILE).toInt().coerceAtLeast(1)
                val first = ((-left / TILE).toInt()).coerceIn(0, tiles - 1)
                val last = (((width - left) / TILE).toInt()).coerceIn(first, tiles - 1)
                for (k in first..last) key(k) {
                    Box(Modifier.offset((k * TILE).dp).width(TILE.dp).fillMaxHeight()) {
                        rememberFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * TILE / dpPerSec.toDouble())))?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
                Text("${TimelineModel.round1(c.duration)}s" + if (c.speed != 1.0) " · ${c.speed}x" else "",
                    Modifier.background(Color(0x99000000)).padding(horizontal = 4.dp), color = Color.White, fontSize = 10.sp)
            }
        }
        // chuni clip ke kinare: haath clip par nahi, in par ho to lambai badle
        shown.clips.getOrNull(selected)?.let { c ->
            listOf(true to x(starts[selected]) - 22f, false to x(starts[selected] + c.duration)).forEach { (isLeft, at) ->
                Box(Modifier.offset(at.dp, 58.dp).width(22.dp).height(64.dp).clip(RoundedCornerShape(4.dp)).background(Ed.Accent)
                    .pointerInput(isLeft, selected) {
                        detectHorizontalDragGestures(
                            onDragStart = { trim = isLeft to 0f },
                            onDragEnd = { trim?.let { onCommit(trimmed(current, selected, it)) }; trim = null },
                            onDragCancel = { trim = null },
                        ) { change, dx -> change.consume(); trim = trim?.let { it.first to it.second + dx } }
                    }, contentAlignment = Alignment.Center) { Box(Modifier.width(3.dp).height(24.dp).background(Ed.Deep)) }
            }
        }
        timeline.music?.takeIf { it.isNotBlank() }?.let { m ->
            Box(Modifier.offset(x(0.0).dp, 130.dp).wide((shown.totalSeconds * dpPerSec).toFloat().dp).height(28.dp).clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1F6A5C)).padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text("♪ " + m.substringAfterLast('/'), color = Color.White, fontSize = 11.sp, maxLines = 1)
            }
        }
        Box(Modifier.offset((width / 2 - 1).dp).width(2.dp).fillMaxHeight().background(Ed.Head))
    }
}
