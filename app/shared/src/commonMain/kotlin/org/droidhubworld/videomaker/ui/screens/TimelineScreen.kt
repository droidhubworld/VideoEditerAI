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
import androidx.compose.ui.graphics.Color
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.videomaker.timeline.*
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.ui.components.*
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
    suspend fun save(): Boolean {
        val h = history ?: return false
        return runCatching { engine.writeText("$proj/reel.json", h.present.toReel().toJson()) }
            .onSuccess {
                // phone par save karte waqt chuni files project ke andar chali jati hain: disk wali hi aage rakho
                val disk = runCatching { Reel.parse(engine.readText("$proj/reel.json")).toTimeline() }.getOrDefault(h.present)
                set(h.copy(present = disk, saved = disk))
            }.onFailure { error = it.message }.isSuccess
    }

    fun export() { scope.launch { if (save()) { showProcess.value = true; runner.start("makereel", listOf(proj)) } } }
    val host = remember(engine, proj) { AppTimelineHost(engine, proj) }

    CompositionLocalProvider(LocalContentColor provides EditorText, LocalEditorLabels provides editorLabels(s)) {
    Column(Modifier.fillMaxSize().background(EditorBackground).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val canCreate = MultiPick.handler != null && !runner.running
        val newVideo: (() -> Unit)? = if (canCreate) ({ creating = true }) else null
        // phone par editor ki apni upari patti hai; header sirf jab abhi kuch khula nahi
        if (!isPhone || history == null) TimelineHeader(proj.substringAfterLast('/'), history, { scope.launch { save() } }, onBack, onNew = newVideo)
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
        TimelineEditor(h, ::set, host, ::export, exportEnabled = !runner.running, modifier = Modifier.weight(1f),
            onBack = onBack.takeIf { isPhone }, onSave = if (isPhone) ({ scope.launch { save() } }) else null, onNew = newVideo.takeIf { isPhone })
    }
    }
}
