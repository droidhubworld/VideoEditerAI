package org.droidhubworld.timeline.ui

import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import org.droidhubworld.timeline.preview.hasNativePlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.playReel
import org.droidhubworld.timeline.ui.editor.EditorArgs
import org.droidhubworld.timeline.ui.editor.EditorCore

/** Upar ki patti: wapsi, naam, save ki halat. `history` null = abhi kuch khula nahi. */
@Composable
fun TimelineHeader(
    name: String, history: History?, onSave: () -> Unit, onBack: (() -> Unit)? = null, onNew: (() -> Unit)? = null,
    autoSave: Boolean = false, onAutoSave: ((Boolean) -> Unit)? = null,
) {
    val s = LocalEditorLabels.current
    CompositionLocalProvider(LocalContentColor provides Ed.Text) {
        Row(Modifier.fillMaxWidth().background(Ed.Deep).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) IconBtn(Icon.Back, onBack)
            Text(s.title + (if (name.isNotBlank()) "  ·  $name" else ""), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            if (onNew != null) DarkButton("＋ ${s.newProject}", onNew)
            if (history != null && onAutoSave != null) Row(Modifier.clickable { onAutoSave(!autoSave) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Checkbox(autoSave, null, Modifier.size(18.dp))
                Text(s.autoSave, color = Ed.Dim, style = MaterialTheme.typography.labelMedium)
            }
            history?.let { h ->
                Text(if (h.dirty) "● ${s.unsaved}" else "✓ ${s.saved}", color = Ed.Dim, style = MaterialTheme.typography.labelMedium)
                DarkButton(s.save, onSave, enabled = h.dirty)
            }
        }
    }
}

/** Editor ka rang (host ke apne hisson ke liye). */
val EditorBackground get() = Ed.Bg
val EditorText get() = Ed.Text

/**
 * Poora editor: library, preview, toolbar, tracks. Chaudi screen: library baayen, preview daayen; tang: ek ke neeche ek.
 * Badlav `onHistory` se bahar jate hain; save aur export host karta hai.
 */
@Composable
fun TimelineEditor(
    history: History, onHistoryRaw: (History) -> Unit, host: TimelineHost,
    onExport: () -> Unit, exportEnabled: Boolean = true, modifier: Modifier = Modifier,
    /** Phone layout ki upari patti ke liye (host apna `TimelineHeader` tab na dikhaye). */
    onBack: (() -> Unit)? = null, onSave: (() -> Unit)? = null, onNew: (() -> Unit)? = null,
    autoSave: Boolean = false, onAutoSave: ((Boolean) -> Unit)? = null,
    /** Desktop: host apni header patti na dikhaye; naya layout khud dikhata hai (tang window me purani wali). */
    project: DesktopProject? = null,
) {
    var time by remember { mutableStateOf(0.0) }
    var selected by remember { mutableStateOf(0) }
    // debug build: har badlav ka log (release me `EditorLog.available` false: kuchh nahi hota)
    val latestHistory by androidx.compose.runtime.rememberUpdatedState(history)   // gesture purana closure pakde to bhi "pehle" ka sahi haal
    val onForce: (History) -> Unit = { raw -> val n = org.droidhubworld.timeline.ui.mobile.MediaAsk.merged(raw.present).let { if (it === raw.present) raw else raw.copy(present = it) }; org.droidhubworld.timeline.debug.EditorLog.change(latestHistory, n, time, selected); onHistoryRaw(n) }   // taale ko nahi dekhta (undo / redo, patti ke button)
    val labels = org.droidhubworld.timeline.host.LocalEditorLabels.current
    var deskOpen by remember { mutableStateOf(false) }
    var told by remember { mutableStateOf(kotlin.time.TimeSource.Monotonic.markNow() - kotlin.time.Duration.parse("10s")) }
    // desktop: tala lagi patti ko koi raasta (timeline, inspector, preview, menu) na badle
    val onHistory: (History) -> Unit = { n ->
        val before = latestHistory.present
        val kept = if (deskOpen) org.droidhubworld.timeline.model.Locks.keep(before, n.present) else n.present
        if (kept != n.present && told.elapsedNow().inWholeMilliseconds > 1500) { told = kotlin.time.TimeSource.Monotonic.markNow(); host.message(labels.deskNotes.substringBefore('|')) }
        if (kept == n.present) onForce(n) else if (kept != before) onForce(n.copy(present = kept))
    }
    var picked by remember { mutableStateOf(-1) }   // phone: sirf tap se chuni clip (-1 = koi nahi)
    var zoom by remember { mutableStateOf(70f) }
    fun edit(r: Timeline) = onHistory(history.push(r))
    var playing by remember { mutableStateOf(false) }
    var voiceOpen by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var voiceLine by remember { mutableStateOf(-1) }
    val prompter = remember { org.droidhubworld.timeline.ui.mobile.Teleprompter() }
    var live by remember { mutableStateOf<ImageBitmap?>(null) }
    var overlayPick by remember { mutableStateOf(-1) }   // phone: chuni overlay tasveer
    LaunchedEffect(history.present) { if (!playing) live = null }   // undo / badlav: purani tasveer hatao
    // Play: bina aawaz. Chalte waqt badlav ho to wahin se dobara shuru.
    val fence = remember { arrayOfNulls<Double>(1) }   // popup ka loop: `EditorArgs.onFence`
    var round by remember { mutableStateOf(0) }   // loop: har chakkar par player dobara
    LaunchedEffect(playing, history.present, round, org.droidhubworld.timeline.ui.desktop.DeskLayout.mute) {
        if (!playing || hasNativePlayer) return@LaunchedEffect   // native player apni ghadi khud chalata hai
        val timeline = history.present
        val desk = org.droidhubworld.timeline.ui.desktop.DeskLayout
        // I / O nishaan aur loop: aakhir par pahuncho to shuru se
        val end = desk.markOut?.takeIf { desk.loop && it > time }
        playReel(host, timeline, time, muted = recording || desk.mute) { t, picture ->
            val stop = fence[0]
            if (end != null && t >= end) { time = desk.markIn ?: 0.0; round++ } else if (stop != null && t >= stop) time = stop else { time = t; selected = TimelineModel.sceneAt(timeline, t); live = picture }
        }
        if (desk.loop && timeline.totalSeconds > 0) { time = desk.markIn ?: 0.0; round++ }
        else { time = timeline.totalSeconds; playing = false }
    }
    val h = history
    CompositionLocalProvider(LocalContentColor provides Ed.Text, org.droidhubworld.timeline.ui.mobile.LocalSoon provides { host.message(labels.comingSoon) }) {
    Column(modifier.fillMaxWidth().background(Ed.Bg)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val headerFits = maxWidth >= 600.dp && maxHeight >= 500.dp   // neeche ke `desktop` wali hi shart: warna khade tablet par do pattiyan
        Column(Modifier.fillMaxSize()) {
        if (project != null && !headerFits) TimelineHeader(project.name, h, project.onSave, project.onBack, project.onNew, project.autoSave, project.onAutoSave)
        val timeline = h.present
        val total = timeline.totalSeconds
        val at = time.coerceIn(0.0, total)
        val sel = selected.coerceIn(0, maxOf(0, timeline.clips.lastIndex))
        val canExport = exportEnabled && timeline.clips.isNotEmpty()
        fun seek(t: Double) { org.droidhubworld.timeline.debug.EditorLog.seek(t.coerceIn(0.0, total)); playing = false; live = null; time = t.coerceIn(0.0, total); selected = TimelineModel.sceneAt(timeline, time) }
        fun select(i: Int) {
            org.droidhubworld.timeline.debug.EditorLog.event("SELECT", "clip #$i")
            playing = false; live = null
            selected = i
            val start = TimelineModel.starts(timeline).getOrNull(i) ?: return
            if (at < start || at >= start + timeline.clips[i].duration) time = start
        }

        fun togglePlay() { org.droidhubworld.timeline.debug.EditorLog.event(if (playing) "PAUSE" else "PLAY", "at ${(kotlin.math.round(at * 1000) / 1000.0)}s"); if (!playing && at >= total) time = 0.0; playing = !playing }
        val preview: @Composable (Modifier) -> Unit = { m ->
            PreviewPane(host, timeline, at, m, live, playing, muted = recording || org.droidhubworld.timeline.ui.desktop.DeskLayout.mute,
                onTime = { t -> time = fence[0]?.let { minOf(t, it) } ?: t; selected = TimelineModel.sceneAt(timeline, time) }, onEnd = { playing = false },
                selectedOverlay = overlayPick, onPickOverlay = { overlayPick = it; if (it >= 0) picked = -1 },
                onChangeOverlay = { i, o -> edit(TimelineModel.setOverlay(timeline, i, o)) })
        }

        Box(Modifier.fillMaxWidth().weight(1f)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // chaudi aur oonchi screen: desktop layout (wahi tools); tang: phone layout; beech (tablet) purana
            // desktop wala project ho (tablet khada pakda ho to bhi): wahi layout, chhota karke
            val desktop = (maxWidth >= 900.dp || project != null && maxWidth >= 600.dp) && maxHeight >= 500.dp
            val shrink = if (desktop && maxWidth < 960.dp && project != null) maxWidth / 960.dp else 1f
            SideEffect { deskOpen = desktop }
            if (maxWidth < 600.dp || desktop) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalPhoneLook provides !desktop, LocalDensity provides if (shrink == 1f) density else Density(density.density * shrink, density.fontScale)) { EditorCore(EditorArgs(host, h, onHistory, at, picked.takeIf { it in timeline.clips.indices } ?: -1, zoom, playing, canExport, preview,
                    onZoom = { zoom = it }, onSeek = ::seek, onPicked = { picked = it },
                    onSelect = { i -> overlayPick = -1; picked = if (i == picked) -1 else i; if (picked >= 0) { if (desktop) select(picked) else { playing = false; live = null } } }, onPlay = ::togglePlay, onExport = onExport,
                    onBack = onBack, onSave = onSave, onNew = onNew, autoSave = autoSave, onAutoSave = onAutoSave,
                    overlay = overlayPick, onOverlay = { overlayPick = it; if (it >= 0) picked = -1 },
                    onVoiceover = { picked = -1; overlayPick = -1; voiceOpen = true }, onVoice = { voiceLine = it },
                    voice = voiceOpen, onCloseVoice = { voiceOpen = false; prompter.editing = false; prompter.settings = false }, onRecording = { recording = it }, prompter = prompter,
                    wide = desktop, project = project, onForce = onForce, onFence = { fence[0] = it })) }
                return@BoxWithConstraints
            }
            val wide = maxWidth >= 900.dp
            val view = maxWidth - 128.dp
            val toolbar: @Composable () -> Unit = {
                EditorToolbar(
                    left = listOf(
                        ToolAction(Icon.Undo, h.past.isNotEmpty()) { onHistory(h.undo()) },
                        ToolAction(Icon.Redo, h.future.isNotEmpty()) { onHistory(h.redo()) },
                        ToolAction(Icon.Trash, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, sel)) },
                        ToolAction(Icon.Cut, TimelineModel.canSplit(timeline, at)) { edit(TimelineModel.split(timeline, at)) },
                        ToolAction(Icon.Copy, timeline.clips.isNotEmpty()) { edit(TimelineModel.duplicate(timeline, sel)) },
                        ToolAction(Icon.Plus, true) { edit(timeline.copy(clips = timeline.clips + Clip())); selected = timeline.clips.size; time = total },
                        ToolAction(Icon.Crop), ToolAction(Icon.Speed), ToolAction(Icon.Color), ToolAction(Icon.Screen), ToolAction(Icon.Sliders),
                    ),
                    render = ToolAction(Icon.Render, canExport) { org.droidhubworld.timeline.debug.EditorLog.event("EXPORT", "tapped, settings=${timeline.export}, ${timeline.clips.size} clip(s), ${timeline.overlays.size} overlay(s)"); onExport() },
                    onFit = { if (total > 0) zoom = ((view.value - 40f) / total.toFloat()).coerceIn(20f, 200f) },
                    zoom = zoom, onZoom = { zoom = it },
                )
            }
            val library: @Composable (Modifier) -> Unit = { m -> LibraryPanel(host, timeline, sel, ::edit, canExport, onExport, m, onVoiceover = { voiceOpen = true }, onVoice = { voiceLine = it }) }
            val player: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    preview(Modifier.fillMaxWidth().weight(1f))
                    PlayerBar(at, total, playing, ::seek, ::togglePlay)
                }
            }
            val timeline: @Composable (Modifier) -> Unit = { m ->
                TimelineView(host, timeline, at, sel, zoom, onSeek = ::seek, onSelect = ::select, onCommit = ::edit, modifier = m)
            }
            Column(Modifier.fillMaxSize()) {
                if (wide) Row(Modifier.fillMaxWidth().weight(1.15f)) {
                    library(Modifier.weight(1.2f).fillMaxHeight())
                    Box(Modifier.width(2.dp).fillMaxHeight().background(Ed.Line))
                    player(Modifier.weight(1f).fillMaxHeight())
                } else player(Modifier.fillMaxWidth().weight(1f))
                Box(Modifier.fillMaxWidth().height(2.dp).background(Ed.Line))
                toolbar()
                timeline(Modifier.fillMaxWidth().weight(1f))
                if (!wide) library(Modifier.fillMaxWidth().weight(1f))
            }
            if (voiceOpen) VoicePanel(host, h.present, at, playing, ::togglePlay, ::seek, { recording = it }, ::edit, { voiceOpen = false })   // desktop
        }
        if (voiceLine >= 0) VoiceEdit(timeline, voiceLine, at, ::edit) { voiceLine = -1 }
        }
        }
        }
    }
    }
}
