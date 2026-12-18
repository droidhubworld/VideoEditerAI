package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.AdSize
import com.jugnuclip.app.ui.components.AdSlot
import org.droidhubworld.timeline.host.LocalAdSlot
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.jugnuclip.app.ui.state.rememberForm
import androidx.compose.ui.graphics.Color
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.ui.*
import com.jugnuclip.app.timeline.*
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.JobRunner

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
    var creating by remember { mutableStateOf(false) }
    fun set(h: History) { history = h; TimelineDrafts.map[proj] = h }
    fun load() {
        if (proj.isBlank()) return
        scope.launch {
            error = null
            runCatching { engine.allowFolder(proj) }
            val draft = TimelineDrafts.map[proj]?.takeIf { it.dirty }
            runCatching { Reel.parse(engine.readText("$proj/reel.json")).toTimeline() }
                // draft tabhi jab disk wali reel.json wahi ho jis par draft bana tha (kahin aur save hui ho to nayi wali)
                .onSuccess { history = draft?.takeIf { d -> d.saved == it } ?: History(it) }
                .onFailure { history = null; error = "${s.loadFailed}: ${it.message}" }
        }
    }
    LaunchedEffect(project) { if (!project.isNullOrBlank()) load() }
    var autoSave by rememberForm("editor.autosave", "on")
    val saving = remember { Mutex() }
    suspend fun save(): Boolean = saving.withLock {
        val h = history ?: return@withLock false
        runCatching { engine.writeText("$proj/reel.json", h.present.toReel().toJson()) }
            .onSuccess {
                // phone par save karte waqt chuni files project ke andar chali jati hain: disk wali hi aage rakho
                val disk = runCatching { Reel.parse(engine.readText("$proj/reel.json")).toTimeline() }.getOrDefault(h.present)
                // likhte waqt naya badlav ho gaya ho to use na mitao; wo agli baar save hoga
                val now = history ?: h
                set(if (now.present == h.present) now.copy(present = disk, saved = disk) else now.copy(saved = h.present))
            }.onFailure { error = it.message }.isSuccess
    }

    // har badlav ke thodi der baad (ungli chalte waqt bar-bar nahi); likhna beech me na kate, isliye `scope`
    LaunchedEffect(history?.present, autoSave) {
        if (autoSave != "on" || history?.dirty != true) return@LaunchedEffect
        delay(1200)
        scope.launch { error = null; save() }
    }
    val onAutoSave: (Boolean) -> Unit = { autoSave = if (it) "on" else "off" }

    fun export() { scope.launch { if (save()) { showProcess.value = true; runner.start("makereel", listOf(proj)) } } }
    val host = remember(engine, proj) { AppTimelineHost(engine, proj) }

    // phone ka editor: notification patti chhupa kar poori screen (video banate waqt editor nahi dikhta, tab patti wapas)
    val fullScreen = isPhone && history != null && !runner.running
    DisposableEffect(fullScreen) {
        if (fullScreen) SystemBars.hideStatus?.invoke(true)
        onDispose { SystemBars.hideStatus?.invoke(false) }
    }
    CompositionLocalProvider(LocalContentColor provides EditorText, LocalEditorLabels provides editorLabels(s), LocalAdSlot provides { AdSlot(AdSize.Medium) }) {
    Column(Modifier.fillMaxSize().background(EditorBackground).windowInsetsPadding(if (fullScreen) WindowInsets.systemBars.union(WindowInsets.ime) else WindowInsets.safeDrawing)) {
        val canCreate = MultiPick.handler != null && !runner.running
        val newVideo: (() -> Unit)? = if (canCreate) ({ creating = true }) else null
        // phone par editor ki apni upari patti hai; header sirf jab abhi kuch khula nahi
        if (!isPhone || history == null) TimelineHeader(proj.substringAfterLast('/'), history, { scope.launch { save() } }, onBack, onNew = newVideo, autoSave = autoSave == "on", onAutoSave = onAutoSave)
        if (creating) NewTimelineDialog(engine, { creating = false }) { folder, reel ->
            creating = false; error = null
            proj = folder
            set(History(reel.toTimeline()))
        }
        if (project.isNullOrBlank() && history == null) Surface(Modifier.fillMaxWidth().padding(8.dp), shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PathField(engine, s.fieldProject, proj, { proj = it; history = null }, folder = true)
                Btn3D(s.load, ::load, enabled = proj.isNotBlank(), small = true)
            }
        }
        error?.let { Text(it, Modifier.padding(8.dp), color = Color(0xFFF2605A)) }
        RunSection(s.tl.title, runner, ownScreen = true, showProcess) {
            RunPanel(runner, onOpenFolder = { scope.launch { runCatching { engine.openFolder(proj) } } }, resultLine = "$proj/final.mp4")
        }

        val h = history ?: return@Column
        // video banate waqt editor hata do: uske preview wale player video decoder pakde rahte hain, kamzor phone par
        // encoder ko memory nahi milti aur export "Codec exception" se fail ho jata hai
        if (runner.running) return@Column
        TimelineEditor(h, ::set, host, ::export, exportEnabled = !runner.running, modifier = Modifier.weight(1f),
            onBack = onBack.takeIf { isPhone }, // auto save chalu ho to Save button tabhi jab save na ho paya ho
            onSave = if (isPhone && (autoSave != "on" || error != null)) ({ scope.launch { save() } }) else null, onNew = newVideo.takeIf { isPhone },
            autoSave = autoSave == "on", onAutoSave = onAutoSave)
    }
    }
}
