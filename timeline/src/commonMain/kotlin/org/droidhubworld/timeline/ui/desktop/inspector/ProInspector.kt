package org.droidhubworld.timeline.ui.desktop.inspector

import org.droidhubworld.timeline.ui.desktop.library.CheckRow
import org.droidhubworld.timeline.ui.editor.ProJobs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.library.SwitchRow
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.OutlineButton
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

/** Pro tools (D50–D61). */
internal enum class ProTool(val title: Prop) {
    MARKERS(Prop.PRO_MARKERS), DUCKING(Prop.PRO_DUCKING), SCENES(Prop.PRO_SCENES), MIXER(Prop.PRO_MIXER), SCOPES(Prop.PRO_SCOPES),
    TEXT_EDIT(Prop.PRO_TEXT_EDIT), REFRAME(Prop.PRO_REFRAME), BATCH(Prop.PRO_BATCH), PROXY(Prop.PRO_PROXY),
    NESTED(Prop.PRO_NESTED), TRACKING(Prop.PRO_TRACKING), MULTICAM(Prop.PRO_MULTICAM),
}

/** Pro tool ko editor se jo chahiye; desktop ka Inspector aur phone ki sheet dono yahi dete hain. */
internal class ProSeat(
    val host: TimelineHost, val timeline: Timeline, val time: Double, val selected: Int,
    val now: () -> Timeline, val say: (String) -> Unit, val soon: () -> Unit, val seek: (Double) -> Unit,
    /** File save karna (naam, likhawat); null = yahan nahi ho sakta. */
    val save: (suspend (String, String) -> String?)?,
    val overlay: Int = -1, val jobs: ProJobs? = null, val all: Boolean = false,
)

@Composable
internal fun ProBody(tool: ProTool, seat: ProSeat, edits: Edits) = when (tool) {
    ProTool.MARKERS -> MarkerTool(seat, edits)
    ProTool.DUCKING -> Duck(seat, edits)
    ProTool.SCENES -> Scenes(seat, edits)
    ProTool.MIXER -> Mixer(seat, edits)
    ProTool.SCOPES -> Scopes(seat)
    ProTool.TEXT_EDIT -> TextEdit(seat, edits)
    ProTool.TRACKING -> Tracking(seat)
    ProTool.NESTED -> Nested(seat)
    ProTool.MULTICAM -> Cameras(seat, edits)
    ProTool.PROXY -> seat.jobs?.copies?.Rows() ?: Unit
    else -> Unit
}

@Composable
internal fun ProInspector(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val tool = ProTool.entries.getOrNull(DeskLayout.pro - 1)
    val edits = rememberEdits(state, run, "pro")
    val seat = ProSeat(host, state.timeline, state.time, state.selected, run.now, run.say, run.soon, run.tracks.seek, state.project?.save, state.overlay, run.jobs, state.all)
    DeskInspector(s.prop(tool?.title ?: Prop.PRO_TITLE), { DeskLayout.pro = if (tool == null) -1 else 0 }, null, emptyList()) {
        DeskBody {
            when (tool) {
                null -> ProTool.entries.forEachIndexed { i, t ->
                    if (t == ProTool.BATCH && state.project?.onQueue == null) return@forEachIndexed   // tablet par qataar nahi
                    OutlineButton(s.prop(t.title)) { DeskLayout.pro = i + 1 }
                }
                ProTool.REFRAME -> {
                    Note(s.prop(Prop.PRO_REFRAME_NOTE))
                    Cards(listOf("9:16", "1:1", "4:5", "16:9"), 2) { _, r, m -> Pick(r, ExportSettings.parse(state.timeline.export).ratio.ifEmpty { state.timeline.format } == r, m) { run.setRatio(r) } }
                    val at = if (state.selected in state.timeline.clips.indices) state.selected else TimelineModel.sceneAt(state.timeline, state.time)
                    SwitchRow(s.prop(Prop.PRO_FOLLOW_FACE), state.timeline.clips.getOrNull(at)?.let { Follow.of(it).isNotEmpty() } == true) { run.jobs?.follow(at) }
                    Note(s.prop(Prop.FOLLOW_SUB))
                }
                ProTool.BATCH -> state.project?.let { p ->
                    Note(s.prop(Prop.EXP_QUEUE_NOTE))
                    p.onQueue?.let { add -> OutlineButton(s.prop(Prop.EXP_QUEUE), icon = Icon.Plus) { edits.once { it.copy(export = ExportSettings.parse(it.export).encode()) }; add() } }
                    p.queue?.invoke()
                }
                else -> ProBody(tool, seat, edits)
            }
        }
    }
}

@Composable
private fun MarkerTool(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    val timeline = seat.timeline
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    OutlineButton(s.prop(Prop.PRO_ADD_MARK), icon = Icon.Flag) { edits.once { Markers.toggle(it, seat.time, 0.05) } }
    OutlineButton(s.prop(Prop.PRO_BEAT_MARKS), icon = Icon.Wave) {
        val voice = seat.now().voices.firstOrNull { Ducking.isMusic(seat.now(), it) } ?: seat.now().voices.firstOrNull()
        val path = voice?.let { seat.host.resolve(seat.now(), it.source) }
        if (voice == null || path == null) seat.say(s.prop(Prop.PRO_NO_MUSIC))
        else if (!busy) {
            busy = true
            scope.launch {
                val beats = BeatCache.now(seat.host, path, voice).map { voice.start + it - voice.from }.filter { it >= voice.start && it <= voice.start + voice.duration }
                if (beats.isEmpty()) seat.say(s.prop(Prop.PRO_NOTHING)) else edits.once { Chapters.onBeats(it, beats, 4) }
                busy = false
            }
        }
    }
    val clipboard = LocalClipboardManager.current
    val save = seat.save
    OutlineButton(s.prop(if (save == null) Prop.MO_CHAPTERS else Prop.PRO_CHAPTERS), icon = if (save == null) Icon.Copy else Icon.Download) {
        if (save == null) {
            clipboard.setText(AnnotatedString(Chapters.text(seat.now()) { "${s.prop(Prop.PRO_PART)} $it" }))
            seat.say(s.prop(Prop.COPIED))
        } else scope.launch {
            val path = save("chapters.txt", Chapters.text(seat.now()) { "${s.prop(Prop.PRO_PART)} $it" })
            seat.say(if (path == null) s.prop(Prop.SNAP_FAILED) else "${s.prop(Prop.SNAP_SAVED)}: $path")
        }
    }
    timeline.markers.forEachIndexed { i, at ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(timecode(at, false), Modifier.clip(BOX).clickable { seat.seek(at) }.padding(3.dp), color = Ed.Accent, fontSize = 11.sp)
            DarkInput(timeline.markerNames[Chapters.key(at)].orEmpty(), { name -> edits.type { t -> t.copy(markerNames = t.markerNames + (Chapters.key(at) to name)) } },
                Modifier.weight(1f), hint = "${s.prop(Prop.PRO_PART)} ${i + 1}")
            IconBtn(Icon.Trash, { edits.once { t -> t.copy(markers = t.markers - at, markerNames = t.markerNames - Chapters.key(at)) } }, size = 12.dp, tint = Ed.Dim)
        }
    }
}

@Composable
private fun Duck(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    var level by remember { mutableStateOf(30) }
    Note(s.prop(Prop.PRO_DUCK_NOTE))
    Head(s.prop(Prop.PRO_DUCK_LEVEL))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(10, 20, 30, 50).forEach { v -> Pick("$v%", level == v, Modifier.weight(1f)) { level = v } } }
    OutlineButton(s.prop(Prop.PRO_APPLY), icon = Icon.Sparkle) {
        val now = seat.now()
        val next = Ducking.apply(now, level / 100.0)
        if (next === now) seat.say(s.prop(Prop.PRO_DUCK_NEEDS)) else { edits.once { next }; seat.say(s.prop(Prop.PRO_DONE)) }
    }
    OutlineButton(s.remove, icon = Icon.Undo) { edits.once { Ducking.restore(it) } }
}

private fun pixels(image: ImageBitmap): IntArray {
    val map = image.toPixelMap()
    val step = maxOf(1, maxOf(map.width, map.height) / 64)
    val out = IntArray(((map.width + step - 1) / step) * ((map.height + step - 1) / step))
    var n = 0
    for (y in 0 until map.height step step) for (x in 0 until map.width step step) {
        val c = map[x, y]
        out[n++] = ((c.red * 255).toInt() shl 16) or ((c.green * 255).toInt() shl 8) or (c.blue * 255).toInt()
    }
    return out.copyOf(n)
}

/** Chuni (ya playhead wali) video me shot badalne ki jagah dhoondh kar wahan kaato. */
@Composable
private fun Scenes(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    var sensitivity by remember { mutableStateOf(0.5f) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var found by remember { mutableStateOf<List<Double>?>(null) }   // timeline ke second
    val index = seat.selected.takeIf { it in seat.timeline.clips.indices } ?: TimelineModel.sceneAt(seat.timeline, seat.time)
    val clip = seat.timeline.clips.getOrNull(index)
    LaunchedEffect(clip) { found = null }
    Note(s.prop(Prop.PRO_SCENE_NOTE))
    Head(s.prop(Prop.PRO_SENSITIVITY))
    ThinSlider(sensitivity, { sensitivity = it }, 0f..1f, Modifier.fillMaxWidth(), color = Ed.Accent)
    if (progress != null) Note("${s.prop(Prop.PRO_LOOKING)} $progress%")
    else OutlineButton(s.prop(Prop.PRO_SCAN), icon = Icon.Search) {
        val path = clip?.let { seat.host.resolve(seat.now(), it.source) }
        if (clip == null || path == null) return@OutlineButton seat.say(s.emptyHint)
        scope.launch {
            progress = 0
            val start = TimelineModel.starts(seat.now())[index]
            val cuts = mutableListOf<Double>()
            var last: FloatArray? = null
            var local = 0.0
            while (local < clip.duration) {
                val now = runCatching {
                    val bytes = seat.host.frame(path, TimelineModel.sourceTime(clip, local))
                    withContext(Dispatchers.Default) { SceneCuts.histogram(pixels(bytes.decodeToImageBitmap())) }
                }.getOrNull()
                val before = last
                if (now != null && before != null && SceneCuts.difference(before, now) > SceneCuts.threshold(sensitivity) && local >= 0.5 && clip.duration - local >= 0.5 &&
                    (cuts.isEmpty() || start + local - cuts.last() >= 1.0)) cuts += TimelineModel.round1(start + local)
                if (now != null) last = now
                local += 0.5
                progress = (local / clip.duration * 100).toInt().coerceAtMost(100)
                delay(1)
            }
            found = cuts
            progress = null
        }
    }
    found?.let { cuts ->
        if (cuts.isEmpty()) Note(s.prop(Prop.PRO_NOTHING))
        else {
            Head("${s.prop(Prop.PRO_FOUND)}: ${cuts.size}")
            cuts.forEach { at -> Text(timecode(at, false), Modifier.clip(BOX).clickable { seat.seek(at) }.padding(3.dp), color = Ed.Accent, fontSize = 11.sp) }
            OutlineButton(s.prop(Prop.PRO_CUT_HERE), icon = Icon.Scissors) { edits.once { t -> cuts.fold(t) { now, at -> TimelineModel.split(now, at) } }; found = null }
        }
    }
}

@Composable
private fun Mixer(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    val names = listOf(Prop.PRO_TRACK_VIDEO, Prop.PRO_TRACK_VOICE, Prop.PRO_TRACK_MUSIC, Prop.PRO_TRACK_SFX, Prop.PRO_TRACK_OVERLAY)
    Mix.Track.entries.forEach { track ->
        if (Mix.used(seat.timeline, track)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { SlideRow(s.prop(names[track.ordinal]), Mix.volume(seat.timeline, track) * 100, 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent) { v -> { t -> Mix.set(t, track, v / 100) } } }
            val alone = Mix.alone(seat.timeline, track)
            Pick(s.prop(Prop.PRO_SOLO), alone) { edits.once { t -> Mix.solo(t, track, !alone) } }
        }
    }
    val used = Mix.Track.entries.filter { Mix.used(seat.timeline, it) }
    if (used.isEmpty()) return
    Head(s.prop(Prop.PRO_PAN))
    used.forEach { track -> SlideRow(s.prop(names[track.ordinal]), Mix.pan(seat.timeline, track).toDouble(), -100.0..100.0, edits, rest = 0.0, color = Ed.Accent) { v -> { t -> Mix.setPan(t, track, v.toInt()) } } }
    Head(s.prop(Prop.PRO_METERS))
    SoundMeters(seat.host, seat.timeline, seat.time, names.map { s.prop(it) }, s.prop(Prop.TN_ALL), Ed.Text, Ed.Dim)
    Note(s.prop(Prop.TN_METER))
    SwitchRow(s.prop(Prop.PRO_LIMITER), seat.timeline.limiter) { on -> edits.once { it.copy(limiter = on) } }
    Note(s.prop(Prop.TN_LIMIT))
}

/** Preview ke frame ka histogram aur RGB waveform. */
@Composable
private fun Scopes(seat: ProSeat) {
    val s = LocalEditorLabels.current
    val timeline = seat.timeline
    if (timeline.clips.isEmpty()) return Note(s.emptyHint)
    val i = TimelineModel.sceneAt(timeline, seat.time)
    val clip = timeline.clips[i]
    val source = rememberFrame(seat.host, seat.host.resolve(timeline, clip.source), TimelineModel.sourceTime(clip, seat.time - TimelineModel.starts(timeline)[i]))
    var grid by remember { mutableStateOf<Pair<Int, IntArray>?>(null) }   // chaudai, pixel
    LaunchedEffect(seat.time, timeline, source) {
        delay(150)   // chalte waqt har frame nahi
        val image = DeskShot.layer?.let { runCatching { it.toImageBitmap() }.getOrNull() } ?: source ?: return@LaunchedEffect
        grid = withContext(Dispatchers.Default) {
            val map = image.toPixelMap()
            val w = 120; val h = 68
            w to IntArray(w * h) { k ->
                val c = map[(k % w) * map.width / w, (k / w) * map.height / h]
                ((c.red * 255).toInt() shl 16) or ((c.green * 255).toInt() shl 8) or (c.blue * 255).toInt()
            }
        }
    }
    val colors = listOf(Color(0xFFFF453A), Color(0xFF32D74B), Color(0xFF3B9DFF))
    Head(s.prop(Prop.PRO_HISTOGRAM))
    Canvas(Modifier.fillMaxWidth().height(110.dp).background(Color.Black)) {
        val data = grid?.second ?: return@Canvas
        val bins = Array(3) { IntArray(64) }
        for (p in data) for (c in 0..2) bins[c][(p shr (16 - 8 * c) and 255) / 4]++
        val top = bins.maxOf { it.max() }.coerceAtLeast(1)
        val w = size.width / 64
        for (c in 0..2) for (k in 0..63) { val h = size.height * bins[c][k] / top; drawRect(colors[c], Offset(k * w, size.height - h), Size(w, h), alpha = 0.7f, blendMode = BlendMode.Plus) }
    }
    Head(s.prop(Prop.PRO_WAVEFORM))
    Canvas(Modifier.fillMaxWidth().height(130.dp).background(Color.Black)) {
        val (width, data) = grid ?: return@Canvas
        val dot = Size((size.width / width / 3).coerceAtLeast(1f), 1.5f)
        for (k in data.indices) for (c in 0..2) {
            val v = data[k] shr (16 - 8 * c) and 255
            drawRect(colors[c], Offset((k % width) * size.width / width + c * dot.width, size.height * (1 - v / 255f)), dot, alpha = 0.55f)
        }
    }
    Head(s.prop(Prop.PRO_VECTORSCOPE))
    Canvas(Modifier.fillMaxWidth().height(150.dp).background(Color.Black)) {
        val r = size.minDimension / 2 - 4.dp.toPx()
        val at = Offset(size.width / 2, size.height / 2)
        drawCircle(Color(0x55FFFFFF), r, at, style = Stroke(1f)); drawCircle(Color(0x22FFFFFF), r / 2, at, style = Stroke(1f))
        drawLine(Color(0x22FFFFFF), Offset(at.x - r, at.y), Offset(at.x + r, at.y)); drawLine(Color(0x22FFFFFF), Offset(at.x, at.y - r), Offset(at.x, at.y + r))
        // chehre ke rang isi lakeer ke paas rehte hain
        drawLine(Color(0x99FFB48A), at, at + Offset(-.545f, -.839f) * r)
        for (p in grid?.second ?: return@Canvas) {
            val (x, y) = Chroma.of(p)
            drawRect(Color(0xFF000000 or p.toLong()), at + Offset(x, -y) * (2 * r), Size(2.dp.toPx(), 2.dp.toPx()), alpha = .8f)
        }
    }
}

/** Transcript se kaat: line hatao = video ka wahi hissa bhi hata. */
@Composable
private fun TextEdit(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    val lines = seat.timeline.captions
    Note(s.prop(if (lines.isEmpty()) Prop.PRO_NEED_CAPTIONS else Prop.PRO_TEXT_NOTE))
    lines.forEach { line ->
        Row(Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).clickable { seat.seek(line.start) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${timecode(line.start, false)} – ${timecode(line.end, false)}", color = Ed.Dim, fontSize = 10.sp)
                Text(line.text, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Tip(s.prop(Prop.PRO_CUT_LINE)) { IconBtn(Icon.Scissors, {
                val now = seat.now()
                val next = Ripple.cut(now, line.start, line.end)
                if (next === now) seat.say(s.prop(Prop.PRO_CANT_CUT)) else edits.once { next }
            }, size = 14.dp) }
        }
    }
    val hits = remember(lines) { Fillers.find(lines) }
    OutlineButton(s.prop(Prop.PRO_FILLERS) + if (hits.isEmpty()) "" else " (${hits.size})", icon = Icon.Scissors) { seat.jobs?.fillers(hits) }
    if (hits.isEmpty()) return
    Note(s.prop(Prop.FILL_NOTE))
    hits.forEach { h ->
        Row(Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).clickable { seat.seek(maxOf(0.0, h.from - .3)) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(timecode(h.from, false), color = Ed.Dim, fontSize = 10.sp)
            Text(h.word, Modifier.weight(1f), color = Ed.Text, fontSize = 12.sp)
            Tip(s.prop(Prop.PRO_FILLERS)) { IconBtn(Icon.Scissors, { seat.jobs?.fillers(listOf(h)) }, size = 14.dp) }
        }
    }
}

@Composable
private fun Tracking(seat: ProSeat) {
    val s = LocalEditorLabels.current
    var resize by remember { mutableStateOf(true) }
    Note(s.prop(Prop.TRACK_NOTE))
    CheckRow(s.prop(Prop.TRACK_SIZE), resize, Ed.Accent) { resize = !resize }
    OutlineButton(s.prop(Prop.TRACK_START), icon = Icon.Keyframe) { seat.jobs?.track(seat.overlay, seat.time, resize) }
}

@Composable
private fun Nested(seat: ProSeat) {
    val s = LocalEditorLabels.current
    val t = seat.timeline
    // I / O nishaan ke beech ki clips; na hon to sab chuni hui, warna jo chuni hai
    val a = DeskLayout.markIn; val b = DeskLayout.markOut
    val range = if (a != null && b != null) { val st = TimelineModel.starts(t); val hit = t.clips.indices.filter { st[it] < b - .05 && st[it] + t.clips[it].duration > a + .05 }; if (hit.isEmpty()) IntRange.EMPTY else hit.first()..hit.last() }
        else if (seat.all) t.clips.indices else if (seat.selected in t.clips.indices) seat.selected..seat.selected else IntRange.EMPTY
    val open = range.first == range.last && t.clips.getOrNull(range.first)?.let { Compound.isOne(it.source) } == true
    Note(s.prop(Prop.COMP_NOTE))
    if (!range.isEmpty()) Note("${range.last - range.first + 1} × ${s.prop(Prop.COMP_CLIPS)}")
    OutlineButton(s.prop(if (open) Prop.COMP_OPEN else Prop.COMP_MAKE), icon = Icon.Elements) { seat.jobs?.fold(range) }
}

@Composable
private fun Cameras(seat: ProSeat, edits: Edits) {
    val s = LocalEditorLabels.current
    val t = seat.timeline
    val cams = t.cams.keys.toList()
    Note(s.prop(if (cams.isEmpty()) Prop.CAM_NOTE else Prop.CAM_CUT))
    if (cams.isEmpty()) OutlineButton(s.prop(Prop.CAM_SYNC), icon = Icon.Wave) { seat.jobs?.cameras() }
    else {
        val now = Multicam.camera(t, seat.time)
        Cards(cams, 2) { n, source, m -> Pick("${s.prop(Prop.CAM_NAME)} ${n + 1}", source == now, m) { edits.once { Multicam.cut(it, seat.time, source) } } }
        OutlineButton(s.prop(Prop.CAM_AGAIN), icon = Icon.Undo) { edits.once { it.copy(cams = emptyMap()) } }
    }
}
