package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.ceil

private val RULER = 40.dp
private val TEXT_H = 44.dp
private val FILM_H = 84.dp
private val WAVE_H = 52.dp
private val MUSIC_H = 56.dp
private val LABEL_W = 128.dp

private enum class Grab { Move, Left, Right }

private fun timeLabel(t: Int) = "${(t / 60).toString().padStart(2, '0')}:${(t % 60).toString().padStart(2, '0')}"

/**
 * Tracks: Text, Video, Sound, Music. Ruler / khali jagah par click ya kheencho = playhead. Video clip: beech se kheencho = kram,
 * kinare se = trim. Kheenchte waqt `onPreview`, chhodne par ek hi `onCommit` (ek undo kadam).
 */
@Composable
fun TimelineView(
    host: TimelineHost, timeline: Timeline, time: Double, selected: Int, pxPerSec: Float,
    onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onCommit: (Timeline) -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var drag by remember { mutableStateOf<Triple<Int, Grab, Float>?>(null) }   // scene, kahan se, ab tak px
    val current by rememberUpdatedState(timeline)
    val secPx = with(density) { pxPerSec.dp.toPx() }

    fun applied(r: Timeline, d: Triple<Int, Grab, Float>): Timeline {
        val sec = (d.third / secPx).toDouble()
        return when (d.second) {
            Grab.Right -> r.clips.getOrNull(d.first)?.let { TimelineModel.setDuration(r, d.first, it.duration + sec) } ?: r
            Grab.Left -> TimelineModel.trimStart(r, d.first, sec)
            Grab.Move -> TimelineModel.move(r, d.first, TimelineModel.dropIndex(r, d.first, sec))
        }
    }
    // trim kheenchte waqt naya roop dikhao; kram badalte waqt clip sirf ungli ke saath chalti hai
    val shown = drag?.takeIf { it.second != Grab.Move }?.let { applied(timeline, it) } ?: timeline
    val total = shown.totalSeconds
    val starts = TimelineModel.starts(shown)
    fun x(sec: Double): Dp = (sec * pxPerSec).toFloat().dp
    val width = x(total) + 240.dp
    val height = RULER + TEXT_H + FILM_H + WAVE_H + MUSIC_H

    val videoY = RULER + TEXT_H
    val musicY = videoY + FILM_H + WAVE_H

    Column(modifier.background(Ed.Deep)) {
        Row(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // har track ka naam ki jagah nishaan (lock / aankh abhi kaam nahi karte)
            Column(Modifier.width(LABEL_W)) {
                Row(Modifier.height(RULER).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBtn(Icon.AddTrack, enabled = false); IconBtn(Icon.Link, enabled = false)
                }
                @Composable fun head(icon: Icon, n: Int, h: Dp, last: Icon) {
                    Row(Modifier.fillMaxWidth().height(h).border(0.5.dp, Ed.Line).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        EdIcon(icon, 17.dp); Text(" $n", color = Ed.Text, fontSize = 13.sp, modifier = Modifier.padding(end = 6.dp))
                        IconBtn(Icon.Lock, enabled = false, size = 16.dp); IconBtn(last, enabled = false, size = 16.dp)
                    }
                }
                head(Icon.Titles, 1, TEXT_H, Icon.Eye)
                head(Icon.Folder, 1, FILM_H + WAVE_H, Icon.Eye)
                head(Icon.Music, 1, MUSIC_H, Icon.Volume)
            }
            Box(Modifier.weight(1f).horizontalScroll(scroll)) {
                Box(Modifier.width(width).height(height)
                    .pointerInput(secPx) { detectTapGestures { onSeek((it.x / secPx).toDouble().coerceIn(0.0, current.totalSeconds)) } }) {
                    // ruler + laal patti
                    val step = if (pxPerSec >= 70) 1.0 else if (pxPerSec >= 30) 2.5 else 5.0
                    Box(Modifier.fillMaxWidth().height(RULER).pointerInput(secPx) {
                        detectHorizontalDragGestures { change, _ -> change.consume(); onSeek((change.position.x / secPx).toDouble().coerceIn(0.0, current.totalSeconds)) }
                    }) {
                        var t = 0.0
                        while (t <= total + step) {
                            Column(Modifier.offset(x = x(t), y = 8.dp)) {
                                Text(timecode(t), color = Ed.Dim, fontSize = 11.sp)
                                Box(Modifier.width(1.dp).height(8.dp).background(Ed.Dim))
                            }
                            t += step
                        }
                    }
                    Box(Modifier.offset(y = RULER - 2.dp).width(x(total)).height(2.dp).background(Ed.Head))
                    shown.clips.forEachIndexed { i, sc ->
                        val moving = drag?.takeIf { it.first == i && it.second == Grab.Move }
                        val shift = moving?.let { with(density) { it.third.toDp() } } ?: 0.dp
                        val w = x(sc.duration)
                        val shape = RoundedCornerShape(3.dp)
                        val border = if (i == selected) BorderStroke(2.dp, Ed.Accent) else BorderStroke(1.dp, Color(0x33FFFFFF))
                        // text
                        Box(Modifier.offset(x = x(starts[i]), y = RULER + 4.dp).width(w).height(TEXT_H - 8.dp)
                            .clip(shape).background(Color(0xFF6D4BD8)).border(border, shape).clickable { onSelect(i) }.padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart) {
                            Text(sc.texts.joinToString(" · ") { it.text }, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        // video
                        fun Modifier.grab(kind: Grab) = pointerInput(i, kind, secPx) {
                            detectHorizontalDragGestures(
                                onDragStart = { drag = Triple(i, kind, 0f); onSelect(i) },
                                onDragEnd = { drag?.let { onCommit(applied(current, it)); if (it.second == Grab.Move) onSelect(TimelineModel.dropIndex(current, it.first, (it.third / secPx).toDouble())) }; drag = null },
                                onDragCancel = { drag = null },
                            ) { change, amount -> change.consume(); drag = drag?.let { it.copy(third = it.third + amount) } }
                        }
                        Box(Modifier.zIndex(if (moving != null) 1f else 0f).offset(x = x(starts[i]) + shift, y = videoY)
                            .width(w).height(FILM_H).clip(shape).background(Ed.Clip).border(border, shape)
                            .clickable { onSelect(i); onSeek(starts[i]) }.grab(Grab.Move)) {
                            val tile = 110.dp
                            val tiles = ceil(w / tile).toInt().coerceIn(1, 12)
                            val path = host.resolve(shown, sc.source)
                            Row(Modifier.fillMaxSize()) {
                                repeat(tiles) { k ->
                                    val frame = rememberFrame(host, path, TimelineModel.sourceTime(sc, sc.duration * k / tiles))
                                    Box(Modifier.weight(1f).fillMaxHeight()) { frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                                }
                            }
                            Text((if (i > 0 && sc.transition.isNotEmpty()) "⇄ " else "") + "${sc.source.substringAfterLast('/').ifBlank { "${i + 1}" }} · ${TimelineModel.round1(sc.duration)}s" + if (sc.speed != 1.0) " · ${sc.speed}x" else "",
                                Modifier.background(Color(0xAA000000), RoundedCornerShape(bottomEnd = 8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                                color = Color.White, fontSize = 11.sp, maxLines = 1)
                            Box(Modifier.align(Alignment.CenterStart).width(8.dp).fillMaxHeight().background(if (i == selected) Ed.Accent.copy(alpha = 0.7f) else Color(0x33FFFFFF)).grab(Grab.Left))
                            Box(Modifier.align(Alignment.CenterEnd).width(8.dp).fillMaxHeight().background(if (i == selected) Ed.Accent.copy(alpha = 0.7f) else Color(0x33FFFFFF)).grab(Grab.Right))
                        }
                        // clip ki apni aawaz (asli waveform abhi nahi: isliye sirf beech ki rekha, banavati lehar nahi)
                        Box(Modifier.offset(x = x(starts[i]), y = videoY + FILM_H).width(w).height(WAVE_H).background(Ed.Wave)
                            .border(if (i == selected) BorderStroke(1.dp, Ed.Accent) else BorderStroke(1.dp, Ed.Line)), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4E8FC4)))
                        }
                    }
                    timeline.music?.takeIf { it.isNotBlank() }?.let { m ->
                        Box(Modifier.offset(y = musicY + 4.dp).width(x(total)).height(MUSIC_H - 8.dp)
                            .clip(RoundedCornerShape(3.dp)).background(Color(0xFF1F6A5C)).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                            Text("♪ " + m.substringAfterLast('/'), color = Color.White, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    // playhead: laal rekha, upar nishaan, video par kainchi (dabao = kaato)
                    val at = time.coerceIn(0.0, total)
                    Box(Modifier.zIndex(2f).offset(x = x(at) - 1.dp).width(2.dp).height(height).background(Ed.Head))
                    Box(Modifier.zIndex(2f).offset(x = x(at) - 8.dp).size(16.dp, 14.dp).background(Ed.Head, RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)))
                    Box(Modifier.zIndex(3f).offset(x = x(at) - 14.dp, y = videoY + FILM_H - 30.dp).size(28.dp).clip(RoundedCornerShape(14.dp))
                        .background(Ed.Head).clickable(enabled = TimelineModel.canSplit(current, at)) { onCommit(TimelineModel.split(current, at)) },
                        contentAlignment = Alignment.Center) { EdIcon(Icon.Cut, 16.dp, Color.White) }
                }
            }
        }
        if (scroll.maxValue > 0 && scroll.maxValue < Int.MAX_VALUE) ThinSlider(
            scroll.value.toFloat(), { scope.launch { scroll.scrollTo(it.toInt()) } }, 0f..scroll.maxValue.toFloat(),
            Modifier.fillMaxWidth().padding(start = LABEL_W, end = 12.dp))
    }
}
