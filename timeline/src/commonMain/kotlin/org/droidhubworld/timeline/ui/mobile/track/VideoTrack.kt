package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo

private const val TILE = 56f
private const val SHARE = 6   // itne paas-paas wale khaanon me ek hi frame: 6 = lagbhag 16% frame banane padte hain
private const val PRELOAD = 2 * TILE   // screen ke bahar itni tasveerein pehle se
private const val SQUARE = 48f

/** Saari timeline ki tasveerein pehle hi bana lo, taaki chalte waqt load hoti na dikhein. */
@Composable
internal fun PreloadTiles(host: TimelineHost, timeline: Timeline, pps: Float) = LaunchedEffect(timeline, pps) {
    var left = 300
    for (c in timeline.clips) {
        val path = host.resolve(timeline, c.source) ?: continue
        val tiles = ceil(c.duration * pps / TILE).toInt().coerceAtLeast(1)
        for (k in 0 until tiles step SHARE) {
            if (left-- <= 0) return@LaunchedEffect
            preloadFrame(host, path, TimelineModel.sourceTime(c, minOf(c.duration, k * TILE / pps.toDouble())))
        }
    }
}

/** Mukhya video patti: clips, unke beech transition ke gol button, aur chuni clip ke peele kinare. */
@Composable
internal fun VideoTrack(desk: TrackDesk, geo: TrackGeo, shown: Timeline, starts: List<Double>, selected: Int, videoY: Float, time: () -> Double) {
    Box(geo.shift.fillMaxSize()) {
        shown.clips.forEachIndexed { i, c ->
            val left = geo.x(starts[i])
            val w = geo.wide(c.duration)
            if (left <= geo.width + LEAP + PRELOAD && left + w >= -PRELOAD) key(i) { ClipBlock(desk, geo, shown, c, i, starts[i], left, w, i == selected, videoY, time) }
        }
        // cover ka dabba: pehli clip se itna baayen ki uska kinara (handle) khula rahe
        val door = geo.x(0.0) - HANDLE - 50f
        if (shown.clips.isNotEmpty() && door > -60f) org.droidhubworld.timeline.ui.mobile.CoverTile(desk.host, shown, Modifier.offset(door.dp, videoY.dp).size(44.dp, VIDEO.dp)) { desk.calls.cover() }
        // do clips ke beech: transition ka button (chuni clip ke dono kinaron par handle hote hain)
        for (i in 1..shown.clips.lastIndex) {
            val at = geo.x(starts[i])
            if (i == selected || i == selected + 1 || at < -20f || at > geo.width + LEAP + 20f) continue
            Box(Modifier.offset((at - 14f).dp, (videoY + VIDEO / 2 - 14f).dp).size(28.dp).clip(CircleShape).background(if (shown.clips[i].transition.isNotEmpty()) Mo.Pick else Color(0xFFC5C7DA))
                .border(2.dp, Mo.Bg, CircleShape).clickable { desk.calls.transition(i) }, contentAlignment = Alignment.Center) { EdIcon(Icon.Bowtie, 16.dp, Mo.Bg) }
        }
        shown.clips.getOrNull(selected)?.let { c ->
            listOf(true to geo.x(starts[selected]) - HANDLE, false to geo.x(starts[selected] + c.duration)).forEach { (isLeft, at) -> key(isLeft) { TrimEdge(desk, selected, isLeft, at, geo.wide(c.duration), videoY) } }
        }
    }
}

@Composable
private fun ClipBlock(desk: TrackDesk, geo: TrackGeo, shown: Timeline, c: Clip, i: Int, start: Double, left: Float, w: Float, on: Boolean, videoY: Float, time: () -> Double) {
    val part = geo.strip(left, w)
    Box(Modifier.offset(part.x.dp, videoY.dp).wide(part.w.dp).height(VIDEO.dp).padding(end = if (on) 0.dp else 1.dp).clip(if (on) RectangleShape else RoundedCornerShape(5.dp)).background(Mo.Surface)
        .clickable { desk.calls.select(i) }) {
        val path = desk.host.resolve(shown, c.source)
        val tiles = ceil(w / TILE).toInt().coerceAtLeast(1)
        val first = (((-left - PRELOAD) / TILE).toInt()).coerceIn(0, tiles - 1)
        val last = (((geo.width + PRELOAD - left) / TILE).toInt()).coerceIn(first, tiles - 1)
        for (k in first..last) key(k) {
            Box(Modifier.offset((k * TILE - part.cut).dp).width(TILE.dp).fillMaxHeight()) {
                faced(rememberFrame(desk.host, path, TimelineModel.sourceTime(c, minOf(c.duration, (k - k % SHARE) * TILE / geo.pps.toDouble()))), c)?.let {
                    Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter))
                }
            }
        }
        if (on) Box(Modifier.matchParentSize().border(PICK_EDGE, Mo.Pick))
        else if (org.droidhubworld.timeline.model.ColorClip.isColor(c.source)) Box(Modifier.matchParentSize().border(1.dp, Color(0x55FFFFFF)))   // kaali clip khali jagah jaisi na lage
        VolumeLine(c.sound, geo.pps, c.duration, part.cut)
        if (on) KeyMarks(marksOf(c.keys, c.mask, c.sound), geo.pps, start, time, part.cut, desk.calls.graph)
        if (on) Text("${TimelineModel.round1(c.duration)}s" + if (c.curve.isNotEmpty()) " · ∿ ${TimelineModel.round1(c.speed)}x" else if (c.speed != 1.0) " · ${c.speed}x" else "",
            Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Color(0xCC000000)).padding(horizontal = 8.dp, vertical = 2.dp), color = Color.White, fontSize = 11.sp)
    }
}

/** Chuni clip ka kinara: jise khincho sirf wahi hile. Playhead drag khatam hone par hi hilta hai (warna handle ungli ke neeche se hat jata tha). */
@Composable
private fun TrimEdge(desk: TrackDesk, selected: Int, isLeft: Boolean, at: Float, room: Float, videoY: Float) {
    PullEdge(isLeft, at, videoY.dp, HANDLE, VIDEO.dp, room, selected, start = { desk.trim = isLeft to 0f }, move = { dx -> desk.trim = desk.trim?.let { it.first to it.second + dx } },
        end = {
            desk.trim?.let { t ->
                val result = desk.trimmed(desk.timeline, selected, t)
                desk.calls.commit(result)
                // chhantne ke baad playhead usi kinare par (nayi clip ka shuru / ant)
                result.clips.getOrNull(selected)?.let { c ->
                    val st = TimelineModel.starts(result)[selected]
                    desk.calls.seek(if (t.first) st else (st + c.duration - 0.01).coerceAtLeast(st))
                }
            }
            desk.trim = null
        }, cancel = { desk.trim = null }) { held -> EdgeGrip(isLeft, held) { Text(if (isLeft) "‹" else "›", color = Mo.Bg, fontSize = 18.sp, fontWeight = FontWeight.Bold) } }
}

/** Dabakar pakdi: clips chhote chaukor ban jati hain, khinch kar kram badlo. */
@Composable
internal fun LiftedClips(host: TimelineHost, shown: Timeline, drag: Held, videoY: Float) {
    val to = drag.target(shown.clips.lastIndex)
    val order = shown.clips.indices.toMutableList().also { it.add(to, it.removeAt(drag.from)) }
    order.forEachIndexed { slot, i ->
        val c = shown.clips[i]
        val mine = i == drag.from
        val left = drag.x - SQUARE / 2 + if (mine) drag.dx else (slot - drag.from) * PITCH
        val shape = RoundedCornerShape(8.dp)
        key(i) {
            Box(Modifier.offset(left.dp, if (mine) (videoY - 4f).dp else (videoY + 5f).dp).size(SQUARE.dp).clip(shape).background(Mo.Surface).border(if (mine) 2.dp else 0.dp, if (mine) Mo.Pick else Color.Transparent, shape)) {
                faced(rememberFrame(host, host.resolve(shown, c.source), c.start), c)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(c.filter)) }
            }
        }
    }
}

/** "+ Add": video ke ant ke saath; ant parde ke bahar ho to daayen kinare par. */
@Composable
internal fun AddClip(desk: TrackDesk, geo: TrackGeo, shown: Timeline, videoY: Float) {
    val shape = RoundedCornerShape(10.dp)
    val edge = geo.width - 48f
    Column(Modifier.offset {
        val end = geo.width / 2 + geo.wide(shown.totalSeconds - desk.clock()) + HANDLE + 6f
        IntOffset((if (shown.clips.isEmpty()) edge else minOf(end, edge)).dp.roundToPx(), videoY.dp.roundToPx())
    }.width(44.dp).height(VIDEO.dp).clip(shape).background(Mo.Surface).border(1.dp, Color.White.copy(alpha = .12f), shape).clickable { desk.calls.add() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        EdIcon(Icon.Plus, 18.dp, Color.White)
        Text(LocalEditorLabels.current.prop(Prop.PHONE_ADD), color = Mo.Dim, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
    }
}

/** Khali project: playhead par bada peela "+". */
@Composable
internal fun BoxScope.FirstClip(onAdd: () -> Unit) = Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).clickable(onClick = onAdd), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(46.dp).clip(CircleShape).background(Mo.Pick.copy(alpha = .22f)), contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Mo.Surface).border(2.dp, Mo.Pick, CircleShape), contentAlignment = Alignment.Center) { EdIcon(Icon.Plus, 20.dp, Mo.Pick) }
    }
    Text(LocalEditorLabels.current.prop(Prop.PHONE_ADD_MEDIA), color = Mo.Pick, fontSize = 11.sp, lineHeight = 14.sp)
}
