package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.deskUi
import com.jugnuclip.app.ui.state.exportArgs
import com.jugnuclip.app.ui.state.ExportQueue
import com.jugnuclip.app.ui.components.AdSize
import com.jugnuclip.app.ui.components.AdSlot
import org.droidhubworld.timeline.host.LocalAdSlot
import org.droidhubworld.timeline.host.DesktopProject
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.jugnuclip.app.ui.state.QuitGuard
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.nativePick
import com.jugnuclip.app.showToast

/** Bina save ke badlav (aur undo) screen badalne par bhi rahen; ऐप band hone tak. */
private object TimelineDrafts { val map = mutableMapOf<String, History>() }

/** reel.json ka timeline editor (gehra theme). Upar baayen library, daayen preview, beech me toolbar, neeche tracks; tang screen par ek ke neeche ek. */
@Composable
fun TimelineScreen(
    engine: Engine, project: String?, onBack: (() -> Unit)? = null,
    /** Desktop ke menu: doosra project kholna, aur Autocut / Best Clips par jana. */
    onOpenProject: ((String) -> Unit)? = null, onAutocut: (() -> Unit)? = null, onBestClips: (() -> Unit)? = null,
    /** Auzaar lage hain? Nahi to download poochh kar false (captions; desktop par export bhi). */
    toolsGate: suspend () -> Boolean = { true },
) {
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
        val folder = proj   // likhte waqt naya project khul jaye to uska kuchh na badle
        runCatching { engine.writeText("$folder/reel.json", h.present.toReel().toJson()) }
            .onSuccess {
                // phone par save karte waqt chuni files project ke andar chali jati hain: disk wali hi aage rakho
                val disk = runCatching { Reel.parse(engine.readText("$folder/reel.json")).toTimeline() }.getOrDefault(h.present)
                // likhte waqt naya badlav ho gaya ho to use na mitao; wo agli baar save hoga
                val now = (if (proj == folder) history else TimelineDrafts.map[folder]) ?: h
                val next = if (now.present == h.present) now.copy(present = disk, saved = disk) else now.copy(saved = h.present)
                if (proj == folder) set(next) else TimelineDrafts.map[folder] = next
            }.onFailure { error = it.message }.isSuccess
    }

    // har badlav ke thodi der baad (ungli chalte waqt bar-bar nahi); likhna beech me na kate, isliye `scope`
    LaunchedEffect(history?.present, autoSave) {
        if (autoSave != "on" || history?.dirty != true) return@LaunchedEffect
        delay(1200)
        scope.launch { error = null; save() }
    }
    val onAutoSave: (Boolean) -> Unit = { autoSave = if (it) "on" else "off" }

    // ---- desktop ka File menu ----
    var recent by rememberForm("desktop.recent", "")
    var mine by remember { mutableStateOf<Map<String, String>>(emptyMap()) }   // project ka folder -> user ka diya naam
    if (deskUi) LaunchedEffect(proj, history != null) {
        if (proj.isNotBlank() && history == null) return@LaunchedEffect
        if (proj.isNotBlank()) recent = (listOf(proj) + recent.lines()).filter { it.isNotBlank() }.distinct().take(12).joinToString("\n")
        mine = runCatching { engine.myProjects().associate { it.path.trimEnd('/') to it.name } }.getOrDefault(emptyMap())
    }
    fun nameOf(path: String) = mine[path.trimEnd('/')] ?: path.substringAfterLast('/')   // tablet par folder ka naam id hota hai
    /** Doosre project par jane se pehle (auto save chalu ho to) aakhri badlav likh do. */
    fun openProject(path: String) {
        scope.launch {
            runCatching { engine.allowFolder(path) }
            if (runCatching { engine.readText("$path/reel.json") }.isFailure) {
                recent = recent.lines().filter { it != path }.joinToString("\n")
                showToast(tr("No JugnuClip project in this folder", "इस फ़ोल्डर में कोई JugnuClip प्रोजेक्ट नहीं है", "Is folder me koi JugnuClip project nahi hai")); return@launch
            }
            if (autoSave == "on" && history?.dirty == true) save()
            onOpenProject?.invoke(path)
        }
    }
    var savingAs by remember { mutableStateOf(false) }
    if (savingAs) SaveAsDialog(engine, { history?.present?.toReel()?.toJson() }, { savingAs = false }) { folder -> savingAs = false; openProject(folder) }
    var quitting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val quit: ((() -> Unit) -> Unit) = { go ->
        if (history?.dirty != true) go()
        else if (autoSave == "on") scope.launch { if (save()) go() else quitting = go }
        else quitting = go
    }
    if (!isPhone) DisposableEffect(quit) { QuitGuard.ask = quit; onDispose { if (QuitGuard.ask === quit) QuitGuard.ask = null } }
    quitting?.let { go ->
        AppDialog(tr("Save changes?", "बदलाव सहेजें?", "Badlav save karein?"), "💾", tr("Save", "सहेजें", "Save karo"),
            onConfirm = { scope.launch { if (save()) { quitting = null; go() } } }, onDismiss = { quitting = null },
            message = error ?: tr("This project has changes that are not saved yet.", "इस प्रोजेक्ट के कुछ बदलाव अभी सहेजे नहीं गए हैं।", "Is project ke kuchh badlav abhi save nahi hue hain.")) {
            TextButton({ quitting = null; go() }) { Text(tr("Quit without saving", "बिना सहेजे बंद करें", "Bina save kiye band karo"), color = Brand.Bad) }
        }
    }

    fun export() { scope.launch { if (save() && (isPhone || toolsGate())) { showProcess.value = true; runner.start("makereel", exportArgs(proj)) } } }
    val host = remember(engine, proj) { AppTimelineHost(engine, proj, toolsGate) }

    // phone ka editor: notification patti chhupa kar poori screen (video banate waqt editor nahi dikhta, tab patti wapas)
    val fullScreen = isPhone && history != null && !runner.running
    DisposableEffect(fullScreen) {
        if (fullScreen) SystemBars.hideStatus?.invoke(true)
        onDispose { SystemBars.hideStatus?.invoke(false) }
    }
    CompositionLocalProvider(LocalContentColor provides EditorText, LocalEditorLabels provides remember(s) { editorLabels(s) }, LocalAdSlot provides { AdSlot(AdSize.Medium) }) {
    // full screen me status bar ki jagah kabhi na gino: swipe par wo thodi der dikhti hai aur poori screen hilti thi
    Column(Modifier.fillMaxSize().background(EditorBackground).windowInsetsPadding(if (fullScreen) WindowInsets.navigationBars.union(WindowInsets.ime) else WindowInsets.safeDrawing)) {
        val canCreate = MultiPick.handler != null && !runner.running
        val newVideo: (() -> Unit)? = if (canCreate) ({ creating = true }) else null
        // phone par editor ki apni upari patti hai; header sirf jab abhi kuch khula nahi
        // desktop par editor khula ho to header editor ke andar (design wali patti)
        if (history == null || deskUi && runner.running) TimelineHeader(nameOf(proj), history, { scope.launch { save() } }, onBack, onNew = newVideo, autoSave = autoSave == "on", onAutoSave = onAutoSave)
        if (creating) NewTimelineDialog(engine, { creating = false }) { folder, reel ->
            creating = false; error = null
            if (!isPhone && onOpenProject != null) return@NewTimelineDialog openProject(folder)
            proj = folder
            set(History(reel.toTimeline()))
        }
        if (project.isNullOrBlank() && history == null) EditorStart(newVideo, recent.lines().filter { it.isNotBlank() }.take(8).map { nameOf(it) to { openProject(it) } }) {
            PathField(engine, s.fieldProject, proj, { proj = it; history = null }, folder = true)
            Btn3D(s.load, ::load, enabled = proj.isNotBlank(), small = true)
        }
        error?.let { Text(it, Modifier.padding(8.dp), color = Brand.Bad) }
        val openResult: () -> Unit = { scope.launch { runCatching { engine.openFolder(proj) } } }
        var helping by remember { mutableStateOf<org.droidhubworld.timeline.host.AppHelp?>(null) }
        helping?.let { HelpDialog(it, engine) { helping = null } }
        var uploading by remember(proj) { mutableStateOf(false) }
        val session = com.jugnuclip.app.ui.state.LocalSession.current
        val upload: () -> Unit = { session.need { scope.launch { if (runCatching { engine.mediaDuration("$proj/final.mp4") }.getOrNull() != null) uploading = true
            else showToast(tr("Export the video first", "पहले वीडियो export करें", "Pehle video export karein")) } } }
        if (uploading) UploadDialog(engine, "$proj/final.mp4", nameOf(proj), history?.present?.totalSeconds, history?.present?.format != "16:9") { uploading = false }
        val panel: @Composable () -> Unit = {
            RunPanel(runner, onOpenFolder = openResult, resultLine = "$proj/final.mp4")
            if (!deskUi && runner.status == "done") PillButton(tr("Upload to YouTube, Instagram, Facebook", "YouTube, Instagram, Facebook पर डालें", "YouTube, Instagram, Facebook par daalein"), { upload() }, filled = true)
        }
        if (!deskUi) RunSection(s.tl.title, runner, ownScreen = true, showProcess, keepButton = false, panel = panel)
        else if (runner.status != "idle") {
            // desktop: chhota gehra dialog; "Details" se log wala poora panel
            var details by remember { mutableStateOf(false) }
            if (runner.running) PillButton(s.job.viewProgress, { showProcess.value = true }, filled = true)
            if (showProcess.value && details) ProcessScreen(s.tl.title, { details = false }, panel)
            else if (showProcess.value) DeskProgressDialog(runner, "$proj/final.mp4", openResult, upload, { details = true }, { showProcess.value = false })
        }

        // khuli timeline ki jo file apni jagah par nahi: dhoondho ya chhodo
        var missing by remember(proj) { mutableStateOf<List<String>>(emptyList()) }
        if (!isPhone) LaunchedEffect(proj, history != null) {
            missing = history?.present?.let { missingMedia(engine, host, it) }.orEmpty()
        }
        if (missing.isNotEmpty()) MissingMediaDialog(missing, onLocate = { old ->
            scope.launch {
                val picked = nativePick(false, null, proj, tr("Find the file", "फ़ाइल ढूँढें", "File dhoondhein")) ?: return@launch
                runCatching { engine.allowFolder(picked.substringBeforeLast('/')) }
                val h = history ?: return@launch
                val (next, rest) = relink(engine, host, h.present, missing, old, picked)
                set(h.push(next)); missing = rest
            }
        }, onSkip = { missing = emptyList() })

        val h = history ?: return@Column
        // video banate waqt editor hata do: uske preview wale player video decoder pakde rahte hain, kamzor phone par
        // encoder ko memory nahi milti aur export "Codec exception" se fail ho jata hai
        if (runner.running) return@Column
        key(proj) { TimelineEditor(h, { set(it.after(history)) }, host, ::export, exportEnabled = !runner.running, modifier = Modifier.weight(1f),
            onBack = onBack.takeIf { !deskUi }, // auto save chalu ho to Save button tabhi jab save na ho paya ho
            onSave = if (!deskUi && (autoSave != "on" || error != null)) ({ scope.launch { save() } }) else null, onNew = newVideo.takeIf { !deskUi },
            autoSave = autoSave == "on", onAutoSave = onAutoSave,
            project = if (!deskUi) null else DesktopProject(touch = isPhone, name = nameOf(proj),
                onSave = { scope.launch { error = null; if (save()) showToast(s.saved) } }, onBack = onBack, onNew = newVideo, autoSave = autoSave == "on", onAutoSave = onAutoSave,
                // tablet par sab app ke andar rahta hai: folder chunna, window band karna, qataar nahi
                onOpen = if (isPhone || onOpenProject == null) null else ({ scope.launch { nativePick(true, null, proj, tr("Open project", "प्रोजेक्ट खोलें", "Project kholo"))?.let(::openProject) } }),
                onSaveAs = if (isPhone || onOpenProject == null) null else ({ savingAs = true }), onQuit = if (isPhone) null else QuitGuard::quit,
                recent = (recent.lines() + mine.keys).filter { it.isNotBlank() && it != proj }.distinct().take(10).map { p -> nameOf(p) to { openProject(p) } },
                onAutocut = onAutocut, onBestClips = onBestClips, folder = proj, settings = { DeskAppSettings(engine) },
                pickFolder = if (isPhone) null else ({ nativePick(true, null, proj, tr("Where to put the video", "वीडियो कहाँ रखनी है", "Video kahan rakhni hai"))?.also { runCatching { engine.allowFolder(it) } } }),
                onQueue = if (isPhone) null else ({ scope.launch { if (save()) showToast(if (ExportQueue.add(engine, proj)) tr("Added to the export queue", "एक्सपोर्ट की कतार में जोड़ा", "Export queue me joda") else tr("Already in the queue", "पहले से कतार में है", "Pehle se queue me hai")) } }),
                queue = if (isPhone) null else ({ ExportQueueList() }), upload = upload, help = { helping = it },
                save = if (isPhone) null else ({ name, text -> val path = "$proj/$name"; runCatching { engine.writeText(path, text) }.map { path }.getOrNull() }))) }
    }
    }
}

/** Bina project ke editor: naya video, haal ke project, ya folder kholna (khali kaali screen ki jagah). */
@Composable
private fun EditorStart(onNew: (() -> Unit)?, recent: List<Pair<String, () -> Unit>>, folder: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp).widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        onNew?.let { ActionCard("+", tr("New video", "नया वीडियो", "Naya video"), LocalStrings.current.tl.homeQuickHint, Modifier.fillMaxWidth(), strong = true, onClick = it) }
        if (recent.isNotEmpty()) Text(tr("Recent projects", "हाल के प्रोजेक्ट", "Haal ke project"), fontWeight = FontWeight.Bold)
        recent.forEach { (name, open) -> ActionCard("🎬", name, "", Modifier.fillMaxWidth(), onClick = open) }
        Text(tr("Open a project folder", "प्रोजेक्ट का फ़ोल्डर खोलें", "Project ka folder kholein"), fontWeight = FontWeight.Bold)
        folder()
    }
