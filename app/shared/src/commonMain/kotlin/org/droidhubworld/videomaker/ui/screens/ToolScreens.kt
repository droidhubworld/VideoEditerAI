package org.droidhubworld.videomaker.ui.screens

import org.droidhubworld.videomaker.ui.components.OutlinedTextField
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.*
import org.droidhubworld.videomaker.ui.screens.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.droidhubworld.videomaker.engine.AppProject
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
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
    fields: @Composable ColumnScope.() -> Unit,
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val inline = startInRow && org.droidhubworld.videomaker.ui.components.isPhone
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
                        Button3D(enabled = canStart && !runner.running, busy = runner.running, onClick = onStart, compact = true) {
                            Text(s.start + "  ▶", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                    }) { fields() } else fields()
                }
                if (busy) Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                })
            }
            if (!inline) Button3D(enabled = canStart && !runner.running, busy = runner.running, onClick = onStart) {
                Text(s.start + "  ▶", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        RunPanel(runner, onOpenFolder = outFolder?.let { f -> { scope.launch { runCatching { engine.openFolder(f) } } } }, resultLine = resultLine)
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
    var fmt by rememberForm("t2r.fmt.$pid", "9:16")
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navText2Reel, runner, finalOut?.let { "$it/reel.json" }, finalOut,
        canStart = if (paste) text.isNotBlank() else file.isNotBlank(),
        icon = "✍️", subtitle = s.descText2Reel, onBack = onBack, project = project?.name, startInRow = true,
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
        val phone = org.droidhubworld.videomaker.ui.components.isPhone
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
        if (org.droidhubworld.videomaker.ui.components.isPhone && project != null && project.path.isNotBlank()) RawVideosField(engine, project.path, raw) { raw = it }
        else PathField(engine, if (project != null) s.rawLabelProject else s.fieldRawFolder, raw, { raw = it }, folder = true, optional = true)
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path)
        else if (!org.droidhubworld.videomaker.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        FormatChips(fmt) { fmt = it }
    }
}

/** Project ka tay folder: sirf dikhta hai (badla nahi jata). */
@Composable
private fun ProjectPathNote(label: String, path: String) {
    // phone par path dikhana hi nahi: final video gallery me, baaki data ऐप ke andar
    if (!org.droidhubworld.videomaker.ui.components.isPhone) Text("📁 $label: $path", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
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
fun BestClipsScreen(engine: Engine, project: AppProject? = null, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var src by rememberForm("bc.src.${project?.id ?: "-"}.${project?.raw.orEmpty()}", project?.raw.orEmpty()) // project ka raw folder default
    var out by remember { mutableStateOf("") }
    var len by rememberForm("bc.len.${project?.id ?: "-"}", "3")
    var top by rememberForm("bc.top.${project?.id ?: "-"}", "8")
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navBestClips, runner, finalOut?.let { "$it/highlight.mp4" }, finalOut, src.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = project?.path?.takeIf { it.isNotBlank() }?.let { "$it/bestclips" } ?: outDir(engine, out, "clips"); finalOut = o
                runner.start("bestclips", listOf(src, "--out", o, "--len", len.ifBlank { "3" }, "--top", top.ifBlank { "8" }, "--yes"))
            }
        }
    }, icon = "⭐", subtitle = s.descBestClips, onBack = onBack) {
        if (org.droidhubworld.videomaker.ui.components.isPhone && project != null && project.path.isNotBlank()) RawVideosField(engine, project.path, src) { src = it }
        else PathField(engine, s.fieldSourceFolder, src, { src = it }, folder = true)
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path + "/bestclips")
        else if (!org.droidhubworld.videomaker.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(len, { len = it.filter(Char::isDigit) }, label = { Text(s.fieldClipLen) }, singleLine = true, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(top, { top = it.filter(Char::isDigit) }, label = { Text(s.fieldClipCount) }, singleLine = true, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
        }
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
    }, icon = "🎬", subtitle = s.descMakeReel, onBack = onBack) {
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
    val isAndroid = remember { org.droidhubworld.videomaker.getPlatform().name.startsWith("Android") }   // Python tool me ye option nahi
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navAutocut, runner, finalOut, finalOut, video.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = project?.path?.takeIf { it.isNotBlank() }?.let { "$it/autocut" } ?: outDir(engine, out, "autocut"); finalOut = o
                runner.start("autocut", listOf(video, "--out", o, "--floor", floor.ifBlank { "0.45" }, "--yes") + (if (isAndroid && tight == "1") listOf("--tight") else emptyList()))
            }
        }
    }, icon = "✂️", subtitle = s.descAutocut, onBack = onBack) {
        PathField(engine, s.fieldVideo, video, { video = it }, folder = false, kinds = setOf("video"))
        if (project != null && project.path.isNotBlank()) ProjectPathNote(s.projOutFixed, project.path + "/autocut")
        else if (!org.droidhubworld.videomaker.ui.components.isPhone) PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)   // phone: output apne aap (gallery / ऐप ke andar)
        OutlinedTextField(floor, { floor = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(s.fieldSilence) }, singleLine = true)
        if (isAndroid) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(tight == "1", { tight = if (it) "1" else "0" })
            Text(s.fieldTight, Modifier.weight(1f))
        }
    }
}
