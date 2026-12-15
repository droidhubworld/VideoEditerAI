package org.droidhubworld.videomaker.ui.screens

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

@Composable
private fun ToolForm(
    engine: Engine, title: String, runner: JobRunner, resultLine: String?, outFolder: String?,
    canStart: Boolean, onStart: () -> Unit, icon: String, subtitle: String, onBack: (() -> Unit)?, project: String? = null,
    fields: @Composable ColumnScope.() -> Unit,
) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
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
                ) { fields() }
                if (busy) Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                })
            }
            Button3D(enabled = canStart && !runner.running, busy = runner.running, onClick = onStart) {
                Text(s.start + "  ▶", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }
        RunPanel(runner, onOpenFolder = outFolder?.let { f -> { scope.launch { runCatching { engine.openFolder(f) } } } }, resultLine = resultLine)
    }
}

@Composable
fun Text2ReelScreen(engine: Engine, project: AppProject? = null, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var paste by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var raw by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var fmt by remember { mutableStateOf("9:16") }
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navText2Reel, runner, finalOut?.let { "$it/reel.json" }, finalOut,
        canStart = if (paste) text.isNotBlank() else file.isNotBlank(),
        icon = "✍️", subtitle = s.descText2Reel, onBack = onBack, project = project?.name,
        onStart = {
            scope.launch {
                runCatching {
                    val src = if (paste) engine.saveText(text) else file
                    val o = outDir(engine, out, "text"); finalOut = o
                    val args = mutableListOf(src, "--out", o, "--format", fmt)
                    if (raw.isNotBlank()) args += listOf("--raw", raw)
                    runner.start("text2reel", args)
                }
            }
        }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip3D(!paste, { paste = false }, { Text(s.tabFile) })
            Chip3D(paste, { paste = true }, { Text(s.tabPaste) })
        }
        if (paste) OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 160.dp), shape = FieldShape, colors = fieldColors(), label = { Text(s.fieldPasteText) })
        else PathField(engine, s.fieldTextFile, file, { file = it }, folder = false, kinds = setOf("file"))
        PathField(engine, s.fieldRawFolder, raw, { raw = it }, folder = true, optional = true)
        PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)
        FormatChips(fmt) { fmt = it }
    }
}

@Composable
private fun FormatChips(fmt: String, onChange: (String) -> Unit) {
    val s = LocalStrings.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(s.fieldFormat)
        listOf("9:16", "16:9").forEach { f -> Chip3D(fmt == f, { onChange(f) }, { Text(f) }) }
    }
}

@Composable
fun BestClipsScreen(engine: Engine, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var src by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var len by remember { mutableStateOf("3") }
    var top by remember { mutableStateOf("8") }
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navBestClips, runner, finalOut?.let { "$it/highlight.mp4" }, finalOut, src.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = outDir(engine, out, "clips"); finalOut = o
                runner.start("bestclips", listOf(src, "--out", o, "--len", len.ifBlank { "3" }, "--top", top.ifBlank { "8" }, "--yes"))
            }
        }
    }, icon = "⭐", subtitle = s.descBestClips, onBack = onBack) {
        PathField(engine, s.fieldSourceFolder, src, { src = it }, folder = true)
        PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)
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
        PathField(engine, s.fieldProject, proj, { proj = it }, folder = true)
        if (proj.isNotBlank()) OutlinedButton(onClick = { onEdit(proj) }) { Text(s.editScenes) }
    }
}

@Composable
fun AutocutScreen(engine: Engine, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    var video by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("0.45") }
    var finalOut by remember { mutableStateOf<String?>(null) }
    ToolForm(engine, s.navAutocut, runner, finalOut, finalOut, video.isNotBlank(), onStart = {
        scope.launch {
            runCatching {
                val o = outDir(engine, out, "autocut"); finalOut = o
                runner.start("autocut", listOf(video, "--out", o, "--floor", floor.ifBlank { "0.45" }, "--yes"))
            }
        }
    }, icon = "✂️", subtitle = s.descAutocut, onBack = onBack) {
        PathField(engine, s.fieldVideo, video, { video = it }, folder = false, kinds = setOf("video"))
        PathField(engine, s.fieldOutFolder, out, { out = it }, folder = true, optional = true, placeholder = s.fieldAuto)
        OutlinedTextField(floor, { floor = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(s.fieldSilence) }, singleLine = true)
    }
}
