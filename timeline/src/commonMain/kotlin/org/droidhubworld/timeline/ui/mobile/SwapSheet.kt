package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

private fun stamp(t: Double) = "${(t / 60).toInt()}:${(t % 60).toInt().toString().padStart(2, '0')}"

/**
 * Clip badlo: pehle di hui video / photo me se (achhe pal, ya poori video ki patti par hissa khiskakar), ya gallery se nayi. Lambai, transition, effect wahi.
 * `onShow` = badli hui clip chala kar dikhao.
 */
@Composable
internal fun SwapSheet(host: TimelineHost, base: History, index: Int, now: Timeline, onHistory: (History) -> Unit, onShow: () -> Unit, onClose: () -> Unit) {
    val s = LocalEditorLabels.current; val names = s.prop(Prop.SWAP_NAMES).split(','); val scope = rememberCoroutineScope()
    val clip = now.clips.getOrNull(index) ?: return; val was = base.present.clips.getOrNull(index) ?: return
    var added by remember { mutableStateOf(emptyList<String>()) }; val media = remember(now.shelf, added) { (added + projectMedia(base.present)).distinct() }
    val path = host.resolve(now, clip.source); val photo = Cutout.isPhoto(clip.source)
    val length by produceState(0.0, clip.source) { value = if (photo) 0.0 else host.clipsOf(now, listOf(clip.source)).firstOrNull()?.duration ?: 0.0 }
    fun put(source: String, from: Double, long: Double) { onHistory(base.push(Swap.put(base.present, index, source, from, long))); onShow() }
    fun take(source: String) { if (source == clip.source) return; scope.launch { val long = if (Cutout.isPhoto(source)) 0.0 else host.clipsOf(now, listOf(source)).firstOrNull()?.duration ?: return@launch
        // nayi video khulte hi uska sabse achha pal, agar pehle se dekhi hui ho; warna shuru se
        put(source, if (source == was.source) was.start else 0.0, long) } }
    // achhe pal: is reel me lage hisse chhodkar
    var part by remember(clip.source) { mutableStateOf(-1) }
    val moments by produceState<List<Double>?>(null, clip.source) { value = null; value = if (photo || path == null) emptyList() else host.moments(path, was.duration * was.speed, Swap.used(base.present, clip.source, index)) { part = it } }
    ToolSheet(s.replace, { onHistory(base); onClose() }, onClose) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.size(48.dp, 54.dp).clip(RoundedCornerShape(10.dp)).background(PaneFill).clickable { scope.launch { host.pickClips(now)?.firstOrNull()?.let { c -> MediaAsk.keep(listOf(c.source)); added = listOf(c.source) + added; put(c.source, 0.0, if (Cutout.isPhoto(c.source)) 0.0 else c.duration) } } }, Arrangement.Center, Alignment.CenterHorizontally) {
                    Text("＋", color = Mo.Pick, fontSize = 17.sp, lineHeight = 19.sp); Text(names[1], color = Mo.Text, fontSize = 9.sp, maxLines = 1) }
                for (m in media) { val on = m == clip.source; val shape = RoundedCornerShape(10.dp)
                    Box(Modifier.size(48.dp, 54.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable { take(m) }) {
                        rememberFrame(host, host.resolve(now, m), 0.5.takeIf { !Cutout.isPhoto(m) } ?: 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
            }
            if (!photo && length > 0) {
                Text(names[2], Modifier.padding(horizontal = 14.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                val list = moments
                if (list == null) Row(Modifier.height(54.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CircularProgressIndicator(Modifier.size(20.dp), color = Mo.Pick, strokeWidth = 2.dp); Text(names[3] + if (part > 0) " $part%" else "", color = Mo.Sub, fontSize = 12.sp) }
                else if (list.isEmpty()) Text(names[4], Modifier.padding(horizontal = 14.dp), color = Mo.Sub, fontSize = 12.sp, lineHeight = 17.sp)
                else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in list) { val on = kotlin.math.abs(t - clip.start) < .06; val shape = RoundedCornerShape(10.dp)
                        Box(Modifier.size(44.dp, 54.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable { put(clip.source, t, length) }) {
                            rememberFrame(host, path, t + was.duration * was.speed / 2)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            Text(stamp(t), Modifier.align(Alignment.BottomStart).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xB0000000)).padding(horizontal = 4.dp), color = Color.White, fontSize = 9.sp) } } }
                Text(names[5], Modifier.padding(horizontal = 14.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                PartStrip(host, path, length, clip.start, clip.duration * clip.speed) { t, done -> onHistory(base.push(Swap.put(base.present, index, clip.source, t, length))); if (done) onShow() }
            }
        }
    }
}

/** Poori video ki patti; peela dabba = clip me aane wala hissa, ungli se khiskao. */
@Composable
private fun PartStrip(host: TimelineHost, path: String?, length: Double, from: Double, seconds: Double, onMove: (Double, Boolean) -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(46.dp)) {
    val start by rememberUpdatedState(from); val move by rememberUpdatedState(onMove); val wide = maxWidth.value; val n = (wide / 38).roundToInt().coerceIn(4, 14); val box = (seconds / length * wide).toFloat().coerceIn(14f, wide); val room = (length - seconds).coerceAtLeast(0.0)
    Row(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(PaneFill)) { for (i in 0 until n) Box(Modifier.weight(1f).fillMaxHeight()) { rememberFrame(host, path, length * (i + .5) / n)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
    val at = if (room <= 0) 0f else ((from / room) * (wide - box)).toFloat().coerceIn(0f, wide - box)
    Box(Modifier.fillMaxSize().pointerInput(path, length) { awaitEachGesture { val d = awaitFirstDown(); if (room <= 0) return@awaitEachGesture; val per = room / ((wide - box).coerceAtLeast(1f) * density); var t = start; val x = at * density
        if (d.position.x !in x - 12 * density..x + (box + 12) * density) { t = ((d.position.x - box * density / 2) * per).coerceIn(0.0, room); move(t, false) }
        drag(d.id) { c -> c.consume(); t = (t + (c.position.x - c.previousPosition.x) * per).coerceIn(0.0, room); move(t, false) }; move(t, true) } }) {
        Box(Modifier.offset(x = at.dp).width(box.dp).fillMaxHeight().background(Mo.Pick.copy(alpha = .18f), RoundedCornerShape(6.dp)).border(2.5.dp, Mo.Pick, RoundedCornerShape(6.dp))) }
}
