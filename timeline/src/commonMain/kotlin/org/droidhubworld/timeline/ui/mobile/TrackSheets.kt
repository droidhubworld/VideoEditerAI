package org.droidhubworld.timeline.ui.mobile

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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.diamond
import org.droidhubworld.timeline.ui.mobile.track.voiceName
import kotlin.math.roundToInt

private const val WINDOW = 12.0      // s; Beats sheet me itna samay ek saath dikhta hai
private val PlayheadBlue = Color(0xFF22D3EE)

/** Patti par ek cheez: kab se kab tak. */
private class Block(val from: Double, val to: Double, val on: Boolean = false, val onClick: () -> Unit, val content: @Composable BoxScope.() -> Unit)

/** `from`..`to` samay ki ek patti; `blocks` apne samay par, `ink` unke upar. Khali jagah dabao ya khincho = wahan jao. */
@Composable
private fun Lane(from: Double, to: Double, height: Dp, blocks: List<Block>, modifier: Modifier = Modifier, playhead: Double? = null, ink: Color = Mo.Pick, onSeek: (Double) -> Unit) {
    val seek by rememberUpdatedState(onSeek)
    val range by rememberUpdatedState(from to (to - from).coerceAtLeast(0.01))
    fun at(x: Float, width: Int) = range.first + (x / width).coerceIn(0f, 1f) * range.second
    Box(modifier.height(height).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1A1A20))
        .pointerInput(Unit) { detectTapGestures { seek(at(it.x, size.width)) } }
        .pointerInput(Unit) { detectHorizontalDragGestures { move, _ -> move.consume(); seek(at(move.position.x, size.width)) } }) {
        Layout(content = {
            blocks.forEach { b ->
                val shape = RoundedCornerShape(6.dp)
                Box(Modifier.padding(end = 1.dp).clip(shape).background(PaneFill).border(if (b.on) 2.dp else 0.dp, if (b.on) Mo.Pick else Color.Transparent, shape).clickable(onClick = b.onClick), content = b.content)
            }
        }, modifier = Modifier.fillMaxSize().clipToBounds()) { items, c ->
            fun x(t: Double) = ((t - from) / (to - from).coerceAtLeast(0.01) * c.maxWidth).roundToInt()
            // bahut lambi patti: sirf dikhne wala hissa banao
            val placed = items.mapIndexed { i, m ->
                val a = x(blocks[i].from).coerceIn(-8, c.maxWidth); val b = x(blocks[i].to).coerceIn(a, c.maxWidth + 8)
                a to m.measure(Constraints.fixed((b - a).coerceAtLeast(4), c.maxHeight))
            }
            layout(c.maxWidth, c.maxHeight) { placed.forEach { (a, p) -> p.place(a, 0) } }
        }
        if (playhead != null) Canvas(Modifier.fillMaxSize()) {
            val x = (((playhead - from) / (to - from).coerceAtLeast(0.01)) * size.width).toFloat()
            drawLine(ink, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
        }
    }
}

/** Main video ki clips, apni tasveeron ke saath; `from`..`to` ke bahar wali nahi. */
@Composable
private fun clipBlocks(link: ProLink, from: Double, to: Double): List<Block> {
    val t = link.history.present
    val starts = TimelineModel.starts(t)
    val picked = link.aim?.takeIf { it.first == 0 }?.second
    return t.clips.mapIndexedNotNull { i, c ->
        val a = maxOf(from, starts[i]); val b = minOf(to, starts[i] + c.duration)
        if (b <= a) return@mapIndexedNotNull null
        Block(a, b, i == picked, { link.onClip(i); if (link.time < starts[i] || link.time >= starts[i] + c.duration) link.onSeek(starts[i] + .01) }) {
            val first = TimelineModel.sourceTime(c, a - starts[i])
            FilmStrip(link.host, remember(c.source) { link.host.resolve(t, c.source) }, first, TimelineModel.sourceTime(c, b - starts[i]) - first,
                count = (10 * (b - a) / (to - from).coerceAtLeast(0.01)).roundToInt().coerceIn(1, 10), modifier = Modifier.fillMaxSize())
            Badge(Chapters.clock(c.duration))
        }
    }
}

@Composable
private fun BoxScope.Badge(text: String) = Text(text, Modifier.align(Alignment.TopStart).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x99000000)).padding(horizontal = 4.dp),
    color = Color.White, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1)

/* ------------------------------------------------------------------------------------------------- Multi-track & PiP */

/** Phone ka Multi-track (design M159, M160): text, har PiP patti aur main video ek saath; chuni layer ki opacity. */
@Composable
internal fun PhoneTracksSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val t = link.history.present
    val total = t.totalSeconds
    val rows = s.prop(Prop.TK_ROWS).split(',')
    val aim = link.aim
    ToolSheet(s.prop(Prop.TK_TITLE), { now.cancel(desk) }, { desk.close() }, extra = { PaneChip("＋ " + s.prop(Prop.TK_ADD), true, Modifier.widthIn(min = 86.dp)) { now.addLayer() } }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            if (aim == null) PaneHead(s.prop(Prop.TK_NONE))
            else {
                // blend sirf upar rakhi cheez par: mukhya clip ke neeche kuch nahi hota
                if (aim.first == 1) SheetChips(s.prop(Prop.LY_BLENDS).split(','), maxOf(0, Blend.IDS.indexOf(t.overlays[aim.second].blend))) { i ->
                    val at = now.history.present
                    now.step(desk, at.copy(overlays = at.overlays.mapIndexed { k, o -> if (k == aim.second) o.copy(blend = Blend.IDS[i]) else o }))
                }
                val local = t.span(aim)?.let { (from, length) -> (link.time - from).coerceIn(0.0, length) } ?: 0.0
                val (keys, plain) = if (aim.first == 1) t.overlays[aim.second].let { it.keys to it.opacity } else t.clips[aim.second].let { it.keys to it.opacity }
                val value = plain * Keys.value(Keys.parse(keys), local).alpha
                Row(Modifier.fillMaxWidth().padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { PaneAmount(s.opacity, value, 0.0..1.0, "${(value * 100).roundToInt()}%") { v -> now.commit(desk, now.history.present.withOpacity(aim, (v * 100).roundToInt() / 100.0, local)) } }
                    SheetPill("↺ " + s.reset, { now.step(desk, now.history.present.withOpacity(aim, 1.0, local)) })
                }
            }
            val starts = TimelineModel.starts(t)
            val words = t.clips.mapIndexedNotNull { i, c -> if (c.texts.isEmpty()) null else Block(starts[i], starts[i] + c.duration, false, { now.onSeek(starts[i] + .01) }) {
                Text(c.texts.joinToString(" · ") { it.text }, Modifier.fillMaxSize().background(Color(0xFF4F46C8)).padding(horizontal = 6.dp, vertical = 8.dp), color = Color.White, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } }
            if (words.isNotEmpty()) Track("T1", rows[0], Icon.Letter, false) { Lane(0.0, total, 34.dp, words, it, link.time) { x -> now.onSeek(x) } }
            val lanes = TimelineModel.overlayLanes(t.overlays)
            lanes.distinct().sortedDescending().forEachIndexed { k, lane ->
                val here = t.overlays.indices.filter { lanes[it] == lane }
                Track("V${lanes.distinct().size + 1 - k}", rows[1], Icon.Pip, aim?.first == 1 && aim.second in here) { m ->
                    Lane(0.0, total, 34.dp, here.map { i ->
                        val o = t.overlays[i]
                        Block(o.start, minOf(total, o.start + o.duration), aim == (1 to i), { now.onOverlay(i); if (now.time < o.start || now.time >= o.start + o.duration) now.onSeek(o.start + .01) }) {
                            key(o.source) { rememberOverlayPicture(link.host, t, o.source)?.let { if (Stickers.isSticker(o.source)) StickerImage(it, 0, Modifier.size(34.dp).padding(3.dp)) else Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) } }
                            if (!Stickers.isSticker(o.source)) Badge(Chapters.clock(o.duration))
                        }
                    }, m, link.time) { x -> now.onSeek(x) }
                }
            }
            Track("V1", rows[2], Icon.Film, aim?.first == 0) { m -> Lane(0.0, total, 34.dp, clipBlocks(link, 0.0, total), m, link.time) { x -> now.onSeek(x) } }
        }
    }
}

/** Ek patti: baayen naam, daayen `lane`. */
@Composable
private fun Track(code: String, name: String, icon: Icon, on: Boolean, lane: @Composable (Modifier) -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp).clip(shape).border(if (on) 1.5.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(74.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EdIcon(icon, 16.dp, if (on) Mo.Pick else Mo.Sub)
            Column {
                Text(code, color = Mo.Text, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(name, color = Mo.Sub, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        lane(Modifier.weight(1f))
    }
}

/* ------------------------------------------------------------------------------------------------- Timeline & Beats */

/** Phone ka Timeline aur Beats (design M162, M163): gaane ke beat (apne aap, aur haath se jode / hataye), nishaan, snap, vibration. */
@Composable
internal fun PhoneBeatSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.BEAT_HAND).split(',')
    val now by rememberUpdatedState(link)
    val host = link.host
    val t = link.history.present
    val songs = t.voices.mapNotNull { BeatCache.path(host, t, it.source) }.distinct()
    LaunchedEffect(songs) { songs.forEach { BeatCache.load(host, it) } }
    val beats = BeatCache.all(host, t).sorted()
    val total = t.totalSeconds
    // playhead beech me rahe, par dono sire ke bahar khali na dikhe
    val from = (link.time - WINDOW / 2).coerceIn(0.0, maxOf(0.0, total - WINDOW)); val to = from + minOf(WINDOW, total)
    val marked = t.markers.any { kotlin.math.abs(it - link.time) <= NEAR_MARK }
    /** Badlaav kis aawaz par: playhead ke neeche ka gaana, na ho to recording; kuch na ho to sabse paas wala. */
    fun aimed(t: Timeline, time: Double): Int {
        fun rank(v: Voice) = if (time in v.start..v.start + v.duration) 0.0 else minOf(kotlin.math.abs(v.start - time), kotlin.math.abs(v.start + v.duration - time)) + 1
        return t.voices.indices.filter { !t.voices[it].muted }.minWithOrNull(compareBy({ rank(t.voices[it]) }, { BeatCache.path(host, t, t.voices[it].source) == null })) ?: -1
    }
    val k = aimed(t, link.time)
    val voice = t.voices.getOrNull(k)
    val hand = HandBeats.parse(voice?.beats.orEmpty())
    val song = voice?.let { BeatCache.path(host, t, it.source) }
    /** Playhead par is aawaz ka beat (file ka second), null = koi nahi. */
    fun here(t: Timeline, v: Voice, time: Double) = BeatCache.of(BeatCache.path(host, t, v.source), v).minByOrNull { kotlin.math.abs(it - (v.from + time - v.start)) }?.takeIf { kotlin.math.abs(it - (v.from + time - v.start)) <= NEAR_BEAT }
    fun change(step: Boolean = true, edit: (HandBeats) -> HandBeats) {
        val at = now.history.present; val i = aimed(at, now.time).takeIf { it >= 0 } ?: return host.message(s.prop(Prop.BT_NEED))
        val next = at.copy(voices = at.voices.mapIndexed { n, v -> if (n == i) v.copy(beats = edit(HandBeats.parse(v.beats)).write()) else v })
        if (step) now.step(desk, next) else now.commit(desk, next)
    }
    fun toggle() {
        val at = now.history.present; val v = at.voices.getOrNull(aimed(at, now.time)) ?: return host.message(s.prop(Prop.BT_NEED))
        if (now.time < v.start || now.time > v.start + v.duration) return host.message(names[6])
        val near = here(at, v, now.time)
        change { if (near == null) it.add(v.from + now.time - v.start) else it.remove(near) }
        PhoneFeel.buzz(host)
    }
    val on = voice != null && here(t, voice, link.time) != null
    ToolSheet(s.prop(Prop.BT_TITLE), { now.cancel(desk) }, { desk.close() }, toggle = s.prop(Prop.BT_SNAP), on = PhoneFeel.snap, onToggle = { PhoneFeel.snap(host, it) }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
            val wide = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)
            Text(listOfNotNull(voice?.let { voiceName(it, s) } ?: s.prop(Prop.BT_TRACK), Beats.perMinute(beats)?.let { "$it BPM" }).joinToString(" · "), Modifier.padding(horizontal = 14.dp), color = Mo.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(wide) {
                Lane(from, to, 42.dp, emptyList(), Modifier.fillMaxWidth(), link.time, PlayheadBlue) { x -> now.onSeek(x) }
                // gaane ki lehar, usi samay par
                if (voice != null) voice.let { v ->
                    val a = maxOf(from, v.start); val b = minOf(to, v.start + v.duration); val span = (to - from).coerceAtLeast(.01)
                    if (b > a) Row(Modifier.matchParentSize()) {
                        val before = ((a - from) / span).toFloat(); val part = ((b - a) / span).toFloat(); val after = 1f - before - part
                        if (before > .001f) Spacer(Modifier.weight(before))
                        Wave(host, host.resolve(t, v.source), v.from + a - v.start, b - a, Mo.SoundWave.copy(alpha = .45f), Modifier.weight(part).fillMaxHeight().padding(bottom = 8.dp))
                        if (after > .001f) Spacer(Modifier.weight(after))
                    }
                }
                Canvas(Modifier.matchParentSize()) {
                    fun x(at: Double) = ((at - from) / (to - from).coerceAtLeast(.01) * size.width).toFloat()
                    beats.forEach { if (it in from..to) drawCircle(if (kotlin.math.abs(it - link.time) <= NEAR_BEAT) Color.White else Mo.Pick, (if (kotlin.math.abs(it - link.time) <= NEAR_BEAT) 4 else 3).dp.toPx(), Offset(x(it), size.height - 6.dp.toPx())) }
                    t.markers.forEach { if (it in from..to) diamond(Offset(x(it), 8.dp.toPx()), 5.dp.toPx(), true, PlayheadBlue) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PaneYellow(if (on) "− " + names[1] else "＋ " + names[0]) { toggle() }
                SheetPill(names[2], { change { it.copy(auto = !it.auto) } }, on = song != null && hand.auto)
                Spacer(Modifier.weight(1f))
                if (voice?.beats?.isNotEmpty() == true) SheetPill("↺", { change { HandBeats() } })
            }
            val sense = hand.sense ?: BeatCache.sensitivity
            SheetAmount(names[3] + " → " + names[4], "${(sense * 100).roundToInt()}%", sense, { x -> change(false) { it.copy(sense = x) } }, enabled = song != null && hand.auto)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SheetPill("♪ " + s.prop(Prop.BT_AUTO), { if (beats.isEmpty()) host.message(s.prop(Prop.BT_NEED)) else now.step(desk, Chapters.onBeats(now.history.present, beats, 1)) })
                SheetPill((if (marked) "− " else "＋ ") + s.prop(if (marked) Prop.BT_UNMARK else Prop.BT_MARK), { now.step(desk, Markers.toggle(now.history.present, now.time, NEAR_MARK)); PhoneFeel.buzz(host) })
                SheetPill(s.prop(Prop.BT_HAPTIC), { PhoneFeel.haptics(host, !PhoneFeel.haptics); PhoneFeel.buzz(host) }, on = PhoneFeel.haptics)
                SheetPill("↺ " + s.prop(Prop.BT_CLEAR), { now.step(desk, now.history.present.copy(markers = emptyList(), markerNames = emptyMap())) })
            }
            PaneHead(s.prop(Prop.BT_NOTE))
        }
    }
}

private const val NEAR_BEAT = 0.08   // playhead itne second paas ho to wahi beat (hatane ke liye)
private const val NEAR_MARK = 0.12
