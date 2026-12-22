package org.droidhubworld.timeline.ui.desktop.inspector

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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.OutlineButton
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

/** Pro tools (D50–D61): pehle saat chalte hain, baaki "Coming soon". */
internal enum class ProTool(val title: Prop, val ready: Boolean = true) {
    MARKERS(Prop.PRO_MARKERS), DUCKING(Prop.PRO_DUCKING), SCENES(Prop.PRO_SCENES), MIXER(Prop.PRO_MIXER), SCOPES(Prop.PRO_SCOPES),
    TEXT_EDIT(Prop.PRO_TEXT_EDIT), REFRAME(Prop.PRO_REFRAME), BATCH(Prop.PRO_BATCH, false), PROXY(Prop.PRO_PROXY, false),
    NESTED(Prop.PRO_NESTED, false), TRACKING(Prop.PRO_TRACKING, false), MULTICAM(Prop.PRO_MULTICAM, false),
}

@Composable
internal fun ProInspector(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val tool = ProTool.entries.getOrNull(DeskLayout.pro - 1)
    val edits = rememberEdits(state, run, "pro")
    DeskInspector(s.prop(tool?.title ?: Prop.PRO_TITLE), { DeskLayout.pro = if (tool == null) -1 else 0 }, null, emptyList()) {
        DeskBody {
            when (tool) {
                null -> ProTool.entries.forEachIndexed { i, t ->
                    if (t.ready) OutlineButton(s.prop(t.title)) { DeskLayout.pro = i + 1 } else SoonRow(s.prop(t.title), run.soon)
                }
                ProTool.MARKERS -> MarkerTool(host, state, run, edits)
                ProTool.DUCKING -> Duck(state, run, edits)
                ProTool.SCENES -> Scenes(host, state, run, edits)
                ProTool.MIXER -> Mixer(state, run, edits)
                ProTool.SCOPES -> Scopes(host, state)
                ProTool.TEXT_EDIT -> TextEdit(state, run, edits)
                ProTool.REFRAME -> {
                    Note(s.prop(Prop.PRO_REFRAME_NOTE))
                    Cards(listOf("9:16", "1:1", "4:5", "16:9"), 2) { _, r, m -> Pick(r, ExportSettings.parse(state.timeline.export).ratio.ifEmpty { state.timeline.format } == r, m) { run.setRatio(r) } }
                    SoonRow(s.prop(Prop.PRO_FOLLOW_FACE), run.soon)
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun MarkerTool(host: TimelineHost, state: DeskState, run: DeskCommands, edits: Edits) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    OutlineButton(s.prop(Prop.PRO_ADD_MARK), icon = Icon.Flag) { edits.once { Markers.toggle(it, state.time, 0.05) } }
    OutlineButton(s.prop(Prop.PRO_BEAT_MARKS), icon = Icon.Wave) {
        val voice = run.now().voices.firstOrNull { Ducking.isMusic(run.now(), it) } ?: run.now().voices.firstOrNull()
        val path = voice?.let { host.resolve(run.now(), it.source) }
        if (voice == null || path == null) run.say(s.prop(Prop.PRO_NO_MUSIC))
        else if (!busy) {
            busy = true
            scope.launch {
                val beats = host.beats(path).map { voice.start + it - voice.from }.filter { it >= voice.start && it <= voice.start + voice.duration }
                if (beats.isEmpty()) run.say(s.prop(Prop.PRO_NOTHING)) else edits.once { Chapters.onBeats(it, beats, 4) }
                busy = false
            }
        }
    }
    OutlineButton(s.prop(Prop.PRO_CHAPTERS), icon = Icon.Download) {
        val save = state.project?.save
        if (save == null) run.soon() else scope.launch {
            val path = save("chapters.txt", Chapters.text(run.now()) { "${s.prop(Prop.PRO_PART)} $it" })
            run.say(if (path == null) s.prop(Prop.SNAP_FAILED) else "${s.prop(Prop.SNAP_SAVED)}: $path")
        }
    }
    timeline.markers.forEachIndexed { i, at ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(timecode(at, false), Modifier.clip(BOX).clickable { run.tracks.seek(at) }.padding(3.dp), color = Ed.Accent, fontSize = 11.sp)
            DarkInput(timeline.markerNames[Chapters.key(at)].orEmpty(), { name -> edits.type { t -> t.copy(markerNames = t.markerNames + (Chapters.key(at) to name)) } },
                Modifier.weight(1f), hint = "${s.prop(Prop.PRO_PART)} ${i + 1}")
            IconBtn(Icon.Trash, { edits.once { t -> t.copy(markers = t.markers - at, markerNames = t.markerNames - Chapters.key(at)) } }, size = 12.dp, tint = Ed.Dim)
        }
    }
}

@Composable
private fun Duck(state: DeskState, run: DeskCommands, edits: Edits) {
    val s = LocalEditorLabels.current
    var level by remember { mutableStateOf(30) }
    Note(s.prop(Prop.PRO_DUCK_NOTE))
    Head(s.prop(Prop.PRO_DUCK_LEVEL))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(10, 20, 30, 50).forEach { v -> Pick("$v%", level == v, Modifier.weight(1f)) { level = v } } }
    OutlineButton(s.prop(Prop.PRO_APPLY), icon = Icon.Sparkle) {
        val now = run.now()
        val next = Ducking.apply(now, level / 100.0)
        if (next === now) run.say(s.prop(Prop.PRO_DUCK_NEEDS)) else { edits.once { next }; run.say(s.prop(Prop.PRO_DONE)) }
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
private fun Scenes(host: TimelineHost, state: DeskState, run: DeskCommands, edits: Edits) {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    var sensitivity by remember { mutableStateOf(0.5f) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var found by remember { mutableStateOf<List<Double>?>(null) }   // timeline ke second
    val index = state.selected.takeIf { it in state.timeline.clips.indices } ?: TimelineModel.sceneAt(state.timeline, state.time)
    val clip = state.timeline.clips.getOrNull(index)
    LaunchedEffect(clip) { found = null }
    Note(s.prop(Prop.PRO_SCENE_NOTE))
    Head(s.prop(Prop.PRO_SENSITIVITY))
    ThinSlider(sensitivity, { sensitivity = it }, 0f..1f, Modifier.fillMaxWidth(), color = Ed.Accent)
    if (progress != null) Note("${s.prop(Prop.PRO_LOOKING)} $progress%")
    else OutlineButton(s.prop(Prop.PRO_SCAN), icon = Icon.Search) {
        val path = clip?.let { host.resolve(run.now(), it.source) }
        if (clip == null || path == null) return@OutlineButton run.say(s.emptyHint)
        scope.launch {
            progress = 0
            val start = TimelineModel.starts(run.now())[index]
            val cuts = mutableListOf<Double>()
            var last: FloatArray? = null
            var local = 0.0
            while (local < clip.duration) {
                val now = runCatching {
                    val bytes = host.frame(path, TimelineModel.sourceTime(clip, local))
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
            cuts.forEach { at -> Text(timecode(at, false), Modifier.clip(BOX).clickable { run.tracks.seek(at) }.padding(3.dp), color = Ed.Accent, fontSize = 11.sp) }
            OutlineButton(s.prop(Prop.PRO_CUT_HERE), icon = Icon.Scissors) { edits.once { t -> cuts.fold(t) { now, at -> TimelineModel.split(now, at) } }; found = null }
        }
    }
}

@Composable
private fun Mixer(state: DeskState, run: DeskCommands, edits: Edits) {
    val s = LocalEditorLabels.current
    val names = listOf(Prop.PRO_TRACK_VIDEO, Prop.PRO_TRACK_VOICE, Prop.PRO_TRACK_MUSIC, Prop.PRO_TRACK_SFX, Prop.PRO_TRACK_OVERLAY)
    Mix.Track.entries.forEach { track ->
        if (Mix.used(state.timeline, track)) SlideRow(s.prop(names[track.ordinal]), Mix.volume(state.timeline, track) * 100, 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent) { v -> { t -> Mix.set(t, track, v / 100) } }
    }
    for (name in listOf(Prop.PRO_SOLO, Prop.PRO_PAN, Prop.PRO_LIMITER, Prop.PRO_METERS)) SoonRow(s.prop(name), run.soon)
}

/** Preview ke frame ka histogram aur RGB waveform. */
@Composable
private fun Scopes(host: TimelineHost, state: DeskState) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    if (timeline.clips.isEmpty()) return Note(s.emptyHint)
    val i = TimelineModel.sceneAt(timeline, state.time)
    val clip = timeline.clips[i]
    val source = rememberFrame(host, host.resolve(timeline, clip.source), TimelineModel.sourceTime(clip, state.time - TimelineModel.starts(timeline)[i]))
    var grid by remember { mutableStateOf<Pair<Int, IntArray>?>(null) }   // chaudai, pixel
    LaunchedEffect(state.time, timeline, source) {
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
    SoonRow(s.prop(Prop.PRO_VECTORSCOPE), {})
}

/** Transcript se kaat: line hatao = video ka wahi hissa bhi hata. */
@Composable
private fun TextEdit(state: DeskState, run: DeskCommands, edits: Edits) {
    val s = LocalEditorLabels.current
    val lines = state.timeline.captions
    Note(s.prop(if (lines.isEmpty()) Prop.PRO_NEED_CAPTIONS else Prop.PRO_TEXT_NOTE))
    lines.forEach { line ->
        Row(Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).clickable { run.tracks.seek(line.start) }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${timecode(line.start, false)} – ${timecode(line.end, false)}", color = Ed.Dim, fontSize = 10.sp)
                Text(line.text, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Tip(s.prop(Prop.PRO_CUT_LINE)) { IconBtn(Icon.Scissors, {
                val now = run.now()
                val next = Ripple.cut(now, line.start, line.end)
                if (next === now) run.say(s.prop(Prop.PRO_CANT_CUT)) else edits.once { next }
            }, size = 14.dp) }
        }
    }
    SoonRow(s.prop(Prop.PRO_FILLERS), run.soon)
}
