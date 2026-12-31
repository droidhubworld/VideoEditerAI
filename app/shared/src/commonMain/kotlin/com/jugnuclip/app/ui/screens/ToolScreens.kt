package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.OutlinedTextField
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.*
import com.jugnuclip.app.ui.screens.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.jugnuclip.app.engine.AppProject
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import kotlin.time.Clock

private fun stamp(prefix: String) = "${prefix}_${Clock.System.now().toEpochMilliseconds() / 1000}"

/** Output folder: user ne diya to wahi, warna root/Output/<naam_samay> (server ke root se). */
private suspend fun outDir(engine: Engine, chosen: String, prefix: String): String =
    chosen.ifBlank { engine.listFiles(null).path.trimEnd('/') + "/Output/" + stamp(prefix) }

/** Start button format wali hi line me (phone par) rakhne ke liye: ToolForm yahan button deta hai, FormatChips use apni line me lagata hai. */
private val LocalInlineStart = androidx.compose.runtime.compositionLocalOf<(@Composable () -> Unit)?> { null }

@Composable
private fun ToolForm(
    engine: Engine, title: String, runner: JobRunner, resultLine: String?, outFolder: String?,
    canStart: Boolean, onStart: () -> Unit, icon: String, subtitle: String, onBack: (() -> Unit)?, project: String? = null,
    startInRow: Boolean = false,
    processScreen: Boolean = false, // phone: Start dabate hi progress alag screen par
    fields: @Composable ColumnScope.() -> Unit,
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val inline = startInRow && com.jugnuclip.app.ui.components.isPhone
    val ownScreen = processScreen && com.jugnuclip.app.ui.components.isPhone
    val showProcess = remember { mutableStateOf(false) }
    val start = { showProcess.value = true; onStart() }
    // 3D roop: rangeen peeche, upar ubhra icon + naam, form gradient kinare wale card me, neeche glow Start button, phir process panel
    Screen3D(title, Look3D(icon, subtitle, project, onBack)) {
        Card3D {
            // Kaam chalte waqt saare fields band: na click, na typing, na Tab se focus (halka dhundhla dikhta hai)
            val busy = runner.running
            val focus = androidx.compose.ui.platform.LocalFocusManager.current
            LaunchedEffect(busy) { if (busy) focus.clearFocus() }
            Box {
                Column(
                    Modifier.fillMaxWidth().alpha(if (busy) 0.55f else 1f).focusProperties { canFocus = !busy },
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (inline) CompositionLocalProvider(LocalInlineStart provides {
                        Button3D(enabled = canStart && !runner.running, busy = runner.running, onClick = start, compact = true) {
                            Text(s.start + "  ▶", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }) { fields() } else fields()
                }
                if (busy) Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                })
            }
            if (!inline) Button3D(enabled = canStart && !runner.running, busy = runner.running, onClick = start) {
                Text(s.start + "  ▶", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
        }
        val panel: @Composable () -> Unit = {
            RunPanel(runner, onOpenFolder = outFolder?.let { f -> { scope.launch { runCatching { engine.openFolder(f) } } } }, resultLine = resultLine)
        }
        com.jugnuclip.app.ui.components.RunSection(title, runner, ownScreen, showProcess, panel = panel)
    }
}

@Composable
fun Text2ReelScreen(engine: Engine, project: AppProject? = null, onBack: (() -> Unit)? = null, onRawSaved: (String) -> Unit = {}) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    val pid = project?.id ?: "-"
    val pasteMem = rememberForm("t2r.paste.$pid", "0")
    val paste = pasteMem.value == "1"
    var file by rememberForm("t2r.file.$pid", "")
    var text by rememberForm("t2r.text.$pid", "")
    var raw by rememberForm("t2r.raw.$pid.${project?.raw.orEmpty()}", project?.raw.orEmpty()) // project me chuna hua raw folder default
    var out by remember { mutableStateOf("") }
    com.jugnuclip.app.ui.components.ForgetMissingFile(engine, file) { file = "" }
    var fmt by rememberForm("t2r.fmt.$pid", "9:16")
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navText2Reel, runner, finalOut?.let { "$it/reel.json" }, finalOut,
        canStart = if (paste) text.isNotBlank() else file.isNotBlank(),
        icon = "✍️", subtitle = s.descText2Reel, onBack = onBack, project = project?.name, startInRow = true, processScreen = true,
        onStart = {
            scope.launch {
                runCatching {
                    // Project me ho to text ek hi file `input/text.txt` me (raw videos bhi `input/raw` me): naya text purani file badal deta hai
                    val inProject = project != null && project.path.isNotBlank()
                    val src = if (inProject) {
                        val content = if (paste) text else runCatching { engine.readText(file) }.getOrNull()
                        if (content != null) engine.saveText(content, project!!.path) else if (paste) engine.saveText(text) else file
                    } else if (paste) engine.saveText(text) else file
                    // Project me ho to output hamesha project ka apna folder; warna chuna hua / auto
                    val o = project?.path?.takeIf { it.isNotBlank() } ?: outDir(engine, out, "text"); finalOut = o
                    val args = mutableListOf(src, "--out", o, "--format", fmt)
                    if (raw.isNotBlank()) args += listOf("--raw", raw)
                    // raw folder project ke saath yaad: agle kaam (BestClips) me wahi default
                    if (project != null && raw != project.raw) runCatching { engine.setProjectRaw(project.id, raw) }.onSuccess { onRawSaved(it.raw) }
                    runner.start("text2reel", args)
                }
            }
        }) {
        val phone = com.jugnuclip.app.ui.components.isPhone
        var pickFile by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Chip3D(!paste, { pasteMem.value = "0" }, { Text(s.tabFile) })
            Chip3D(paste, { pasteMem.value = "1" }, { Text(s.tabPaste) })
            // phone: "Choose text file" in tabs ki hi line me daayen
            if (phone && !paste) { Spacer(Modifier.weight(1f)); PillButton(s.chooseTextFile, { pickFile = true }) }
        }
        if (pickFile) PickerDialog(engine, false, setOf("file"), file.ifBlank { null }, { p ->
            file = p; pickFile = false
            scope.launch { runCatching { engine.allowFolder(p.substringBeforeLast('/', p)) } }
        }, { pickFile = false })
        if (paste) OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 160.dp), shape = FieldShape, colors = fieldColors(), label = { Text(s.fieldPasteText) })
        else if (phone) OutlinedTextField(file, { file = it }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(), placeholder = { Text(s.fieldTextFile) })   // label nahi: uska rangeen peeche ka dabba nahi chahiye
        else PathField(engine, s.fieldTextFile, file, { file = it }, folder = false, kinds = setOf("file"))
        if (com.jugnuclip.app.ui.components.isPhone && project != null && project.path.isNotBlank()) RawVideosField(engine, project.path, raw) { raw = it }
        else PathField(engine, if (project != null) s.rawLabelProject else s.fieldRawFolder, raw, { raw = it }, folder = true, optional = true)
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path)
        else if (!com.jugnuclip.app.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        FormatChips(fmt) { fmt = it }
    }
}

/** Project ka tay folder: sirf dikhta hai (badla nahi jata). */
@Composable
private fun ProjectPathNote(label: String, path: String) {
    // phone par path dikhana hi nahi: final video gallery me, baaki data ऐप ke andar
    if (!com.jugnuclip.app.ui.components.isPhone) Text("📁 $label: $path", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
}

@Composable
private fun FormatChips(fmt: String, onChange: (String) -> Unit) {
    val s = LocalStrings.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(s.fieldFormat)
        listOf("9:16", "16:9").forEach { f -> Chip3D(fmt == f, { onChange(f) }, { Text(f) }) }
        LocalInlineStart.current?.let { start -> Box(Modifier.weight(1f)) { start() } }
    }
}

@Composable
fun BestClipsScreen(engine: Engine, project: AppProject? = null, onBack: (() -> Unit)? = null, /** Bani timeline editor me kholna. */ onEdit: ((String) -> Unit)? = null) {
    val s = LocalStrings.current
    var onSong by remember { mutableStateOf(false) }
    if (onSong && onEdit != null) return com.jugnuclip.app.templates.BeatReelScreen(engine, { onSong = false }, onEdit)
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var src by rememberForm("bc.src.${project?.id ?: "-"}.${project?.raw.orEmpty()}", project?.raw.orEmpty()) // project ka raw folder default
    var out by remember { mutableStateOf("") }
    var len by rememberForm("bc.len.${project?.id ?: "-"}", "3")
    var top by rememberForm("bc.top.${project?.id ?: "-"}", "8")
    var finalOut by remember { mutableStateOf<String?>(null) }
    // Phone par bina project: ऐप ke andar apna videos folder aur output folder
    val standalone = com.jugnuclip.app.ui.components.isPhone && (project == null || project.path.isBlank())
    var ownSrc by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(standalone) { if (standalone) ownSrc = engine.inputFolder("bestclips") }
    ToolForm(engine, s.navBestClips, runner, finalOut?.let { "$it/highlight.mp4" }, finalOut, src.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = project?.path?.takeIf { it.isNotBlank() }?.let { "$it/bestclips" }
                    ?: (if (standalone) engine.inputFolder("bestclips-out") else null) ?: outDir(engine, out, "clips")
                finalOut = o
                runner.start("bestclips", listOf(src, "--out", o, "--len", len.ifBlank { "3" }, "--top", top.ifBlank { "8" }, "--yes"))
            }
        }
    }, icon = "⭐", subtitle = s.descBestClips, onBack = onBack, processScreen = true) {
        if (com.jugnuclip.app.ui.components.isPhone && project == null && onEdit != null) com.jugnuclip.app.ui.components.ActionCard("🎶", com.jugnuclip.app.i18n.tr("Reel on a song", "गाने पर reel", "Gaane par reel"),
            com.jugnuclip.app.i18n.tr("Give raw videos and a song. It is cut on the beat with effects, ready to edit", "कच्ची video और गाना दें। Beat पर कटकर, effect के साथ editor में खुलेगी", "Kachchi video aur gaana dein. Beat par katkar, effect ke saath editor me khulegi"), Modifier.fillMaxWidth()) { onSong = true }
        if (com.jugnuclip.app.ui.components.isPhone && project != null && project.path.isNotBlank()) RawVideosField(engine, project.path, src) { src = it }
        else if (standalone) ownSrc?.let { dir ->
            com.jugnuclip.app.ui.components.VideosPicker(engine, dir, src, { src = it }, onClear = { engine.inputFolder("bestclips", clear = true) }, boxed = true)
        }
        else PathField(engine, s.fieldSourceFolder, src, { src = it }, folder = true)
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path + "/bestclips")
        else if (!com.jugnuclip.app.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        if (com.jugnuclip.app.ui.components.isPhone) {
            // phone: dono maan ek jaisi line me, − / + se
            CountRow(s.fieldClipLen, len.toIntOrNull() ?: 3, 1..10) { len = it.toString() }
            CountRow(s.fieldClipCount, top.toIntOrNull() ?: 8, 1..30) { top = it.toString() }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(len, { len = it.filter(Char::isDigit) }, label = { Text(s.fieldClipLen) }, singleLine = true, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(top, { top = it.filter(Char::isDigit) }, label = { Text(s.fieldClipCount) }, singleLine = true, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
        }
        // length x count: highlight video kitna lamba banega
        Text("⏱ " + s.totalVideo.replace("%s", clock((len.toIntOrNull() ?: 3) * (top.toIntOrNull() ?: 8))),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MakeReelScreen(engine: Engine, project: String?, onBack: (() -> Unit)? = null, onEdit: (String) -> Unit = {}) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var proj by remember(project) { mutableStateOf(project ?: "") }
    ToolForm(engine, s.navRender, runner, "$proj/final.mp4", proj, proj.isNotBlank(), onStart = {
        runner.start("makereel", listOf(proj)) // --out nahi: script apne aap isi reel folder me banati hai (proj ko --out bhi dene par wo use input nahi maanti)
    }, icon = "🎬", subtitle = s.descMakeReel, onBack = onBack, processScreen = true) {
        if (project.isNullOrBlank()) PathField(engine, s.fieldProject, proj, { proj = it }, folder = true)
        if (proj.isNotBlank()) OutlinedButton(onClick = { onEdit(proj) }) { Text(s.editScenes) }
    }
}

@Composable
fun AutocutScreen(engine: Engine, project: AppProject? = null, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var video by rememberForm("ac.video.${project?.id ?: "-"}", "")
    var out by remember { mutableStateOf("") }
    var floor by rememberForm("ac.floor.${project?.id ?: "-"}", "0.45")
    var tight by rememberForm("ac.tight.${project?.id ?: "-"}", "0")
    var spoken by rememberForm("ac.lang.${project?.id ?: "-"}", "hi")
    val isAndroid = remember { com.jugnuclip.app.getPlatform().name.startsWith("Android") }   // Python tool me ye option nahi
    var finalOut by remember { mutableStateOf<String?>(null) }
    // phone par nateeja file khud (Play ke liye): <folder>/<video>_cut.mp4
    val autocutResult = if (isAndroid) finalOut?.let { "$it/${video.substringAfterLast('/').substringBeforeLast('.')}_cut.mp4" } else finalOut
    ToolForm(engine, s.navAutocut, runner, autocutResult, finalOut, video.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = project?.path?.takeIf { it.isNotBlank() }?.let { "$it/autocut" } ?: outDir(engine, out, "autocut"); finalOut = o
                runner.start("autocut", listOf(video, "--out", o, "--floor", floor.ifBlank { "0.45" }, "--yes") + (if (isAndroid) listOf("--lang", spoken) + (if (tight == "1") listOf("--tight") else emptyList()) else emptyList()))
            }
        }
    }, icon = "✂️", subtitle = s.descAutocut, onBack = onBack, processScreen = true) {
        val phone = com.jugnuclip.app.ui.components.isPhone
        if (phone) com.jugnuclip.app.ui.components.OneVideoPicker(engine, video) { video = it }
        else PathField(engine, s.fieldVideo, video, { video = it }, folder = false, kinds = setOf("video"))
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path + "/autocut")
        else if (!com.jugnuclip.app.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        if (phone) {
            // 0.05 ke kadam: sau-ve hisson me ginte hain taki 0.4500001 na bane
            val c = ((floor.toFloatOrNull() ?: 0.45f) * 100).toInt().let { (it + 2) / 5 * 5 }.coerceIn(10, 200)
            fun set(v: Int) { floor = "${v / 100}.${(v % 100).toString().padStart(2, '0')}" }
            StepRow(s.fieldSilence, set = ::set, value = c, step = 5, range = 10..200, text = "${c / 100}.${(c % 100).toString().padStart(2, '0')}")
        } else OutlinedTextField(floor, { floor = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(s.fieldSilence) }, singleLine = true)
        if (isAndroid) {
            Text(s.ac.acLang, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("hi" to "हिंदी", "en" to "English", "auto" to s.ac.acLangAuto).forEach { (tag, label) ->
                    com.jugnuclip.app.ui.components.Chip3D(selected = spoken == tag, onClick = { spoken = tag }, label = { Text(label) })
                }
            }
        }
        if (isAndroid) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(tight == "1", { tight = if (it) "1" else "0" })
            Text(s.fieldTight, Modifier.weight(1f))
        }
    }
}

/** Naam baayen, "−  maan  +" daayen. */
@Composable
private fun CountRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) = StepRow(label, value, range, set = onChange)

@Composable
private fun StepRow(label: String, value: Int, range: IntRange, set: (Int) -> Unit, step: Int = 1, text: String = "$value") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        com.jugnuclip.app.ui.components.PillButton("−", { set((value - step).coerceIn(range)) }, enabled = value > range.first)
        Text(text, Modifier.widthIn(min = 36.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        com.jugnuclip.app.ui.components.PillButton("+", { set((value + step).coerceIn(range)) }, enabled = value < range.last)
    }
}

/** 24 -> "24s", 90 -> "1:30". */
private fun clock(sec: Int) = if (sec < 60) "${sec}s" else "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
