package org.droidhubworld.videomaker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.editor.*
import org.droidhubworld.videomaker.ui.state.JobRunner

/** Bina save ke badlav (aur undo) screen badalne par bhi rahen; ऐप band hone tak. */
private object TimelineDrafts { val map = mutableMapOf<String, History>() }

/** reel.json ka timeline editor (gehra theme). Upar baayen library, daayen preview, beech me toolbar, neeche tracks; tang screen par ek ke neeche ek. */
@Composable
fun TimelineScreen(engine: Engine, project: String?, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    val showProcess = remember { mutableStateOf(false) }
    var proj by remember(project) { mutableStateOf(project.orEmpty()) }
    var history by remember(project) { mutableStateOf<History?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var time by remember { mutableStateOf(0.0) }
    var selected by remember { mutableStateOf(0) }
    var zoom by remember { mutableStateOf(70f) }

    fun set(h: History) { history = h; TimelineDrafts.map[proj] = h }
    fun load() {
        if (proj.isBlank()) return
        scope.launch {
            error = null
            runCatching { engine.allowFolder(proj) }
            val draft = TimelineDrafts.map[proj]?.takeIf { it.dirty }
            runCatching { Reel.parse(engine.readText("$proj/reel.json")) }
                // draft tabhi jab disk wali reel.json wahi ho jis par draft bana tha (kahin aur save hui ho to nayi wali)
                .onSuccess { history = draft?.takeIf { d -> d.saved == it } ?: History(it) }
                .onFailure { history = null; error = "${s.loadFailed}: ${it.message}" }
        }
    }
    LaunchedEffect(project) { if (!project.isNullOrBlank()) load() }
    fun edit(r: Reel) { history?.let { set(it.push(r)) } }
    suspend fun save(): Boolean {
        val h = history ?: return false
        return runCatching { engine.writeText("$proj/reel.json", h.present.toJson()) }
            .onSuccess { set(h.copy(saved = h.present)) }.onFailure { error = it.message }.isSuccess
    }

    var playing by remember { mutableStateOf(false) }
    var live by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(history?.present) { if (!playing) live = null }   // undo / badlav: purani tasveer hatao
    // Play: bina aawaz. Chalte waqt badlav ho to wahin se dobara shuru.
    LaunchedEffect(playing, history?.present) {
        val reel = history?.present
        if (!playing || reel == null) return@LaunchedEffect
        playReel(engine, reel, time) { t, picture -> time = t; selected = TimelineModel.sceneAt(reel, t); live = picture }
        time = reel.totalSeconds
        playing = false
    }
    fun export() { scope.launch { if (save()) { showProcess.value = true; runner.start("makereel", listOf(proj)) } } }

    CompositionLocalProvider(LocalContentColor provides Ed.Text) {
    Column(Modifier.fillMaxSize().background(Ed.Bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().background(Ed.Deep).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) IconBtn(Icon.Back, onBack)
            Text(s.tl.title + (if (proj.isNotBlank()) "  ·  " + proj.substringAfterLast('/') else ""), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            history?.let { h ->
                Text(if (h.dirty) "● ${s.unsaved}" else "✓ ${s.saved}", color = Ed.Dim, style = MaterialTheme.typography.labelMedium)
                DarkButton(s.save, { scope.launch { save() } }, enabled = h.dirty)
            }
        }
        if (project.isNullOrBlank()) Surface(Modifier.fillMaxWidth().padding(8.dp), shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PathField(engine, s.fieldProject, proj, { proj = it; history = null }, folder = true)
                Btn3D(s.load, ::load, enabled = proj.isNotBlank(), small = true)
            }
        }
        error?.let { Text(it, Modifier.padding(8.dp), color = Ed.Head) }
        RunSection(s.tl.title, runner, ownScreen = true, showProcess) {
            RunPanel(runner, onOpenFolder = { scope.launch { runCatching { engine.openFolder(proj) } } }, resultLine = "$proj/final.mp4")
        }

        val h = history ?: return@Column
        val reel = h.present
        val total = reel.totalSeconds
        val at = time.coerceIn(0.0, total)
        val sel = selected.coerceIn(0, maxOf(0, reel.scenes.lastIndex))
        val canExport = !runner.running && reel.scenes.isNotEmpty()
        fun seek(t: Double) { playing = false; live = null; time = t.coerceIn(0.0, total); selected = TimelineModel.sceneAt(reel, time) }
        fun select(i: Int) {
            playing = false; live = null
            selected = i
            val start = TimelineModel.starts(reel).getOrNull(i) ?: return
            if (at < start || at >= start + reel.scenes[i].duration) time = start
        }

        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val wide = maxWidth >= 900.dp
            val view = maxWidth - 128.dp
            val toolbar: @Composable () -> Unit = {
                EditorToolbar(
                    left = listOf(
                        ToolAction(Icon.Undo, h.past.isNotEmpty()) { set(h.undo()) },
                        ToolAction(Icon.Redo, h.future.isNotEmpty()) { set(h.redo()) },
                        ToolAction(Icon.Trash, reel.scenes.size > 1) { edit(TimelineModel.delete(reel, sel)) },
                        ToolAction(Icon.Cut, TimelineModel.canSplit(reel, at)) { edit(TimelineModel.split(reel, at)) },
                        ToolAction(Icon.Copy, reel.scenes.isNotEmpty()) { edit(TimelineModel.duplicate(reel, sel)) },
                        ToolAction(Icon.Plus, true) { edit(reel.copy(scenes = reel.scenes + Scene())); selected = reel.scenes.size; time = total },
                        ToolAction(Icon.Crop), ToolAction(Icon.Speed), ToolAction(Icon.Color), ToolAction(Icon.Screen), ToolAction(Icon.Sliders),
                    ),
                    render = ToolAction(Icon.Render, canExport) { export() },
                    onFit = { if (total > 0) zoom = ((view.value - 40f) / total.toFloat()).coerceIn(20f, 200f) },
                    zoom = zoom, onZoom = { zoom = it },
                )
            }
            val library: @Composable (Modifier) -> Unit = { m -> LibraryPanel(engine, reel, sel, ::edit, canExport, ::export, m) }
            val player: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                    PreviewPane(engine, reel, at, Modifier.fillMaxWidth().weight(1f), live)
                    PlayerBar(at, total, playing, ::seek) { if (!playing && at >= total) time = 0.0; playing = !playing }
                }
            }
            val timeline: @Composable (Modifier) -> Unit = { m ->
                TimelineView(engine, reel, at, sel, zoom, onSeek = ::seek, onSelect = ::select, onCommit = ::edit, modifier = m)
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
        }
    }
    }
}
