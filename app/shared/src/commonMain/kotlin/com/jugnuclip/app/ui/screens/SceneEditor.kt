package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.OutlinedTextField
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.*
import com.jugnuclip.app.ui.screens.*

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.model.Line
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.model.Scene
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

internal val COLORS = listOf("gold", "white", "red")
internal val ANIMS = listOf("zin", "zout", "fl", "fr")
internal val MOTIONS = listOf("in", "out", "left", "right")

private fun round1(v: Double) = (v * 10).roundToInt() / 10.0
internal fun clipPath(reel: Reel, sc: Scene): String? = when {
    sc.video.isBlank() -> null
    sc.video.startsWith("/") -> sc.video
    reel.raw.isNullOrBlank() -> null
    else -> reel.raw.trimEnd('/') + "/" + sc.video
}

private fun <T> List<T>.set(i: Int, v: T) = toMutableList().also { it[i] = v }
private fun <T> List<T>.swap(i: Int, j: Int) = toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneEditorScreen(engine: Engine, project: String?, onBack: (() -> Unit)? = null, onTimeline: ((String) -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
    val showProcess = remember { mutableStateOf(false) }
    var proj by remember(project) { mutableStateOf(project ?: "") }
    var reel by remember { mutableStateOf<Reel?>(null) }
    var dirty by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var justSaved by remember { mutableStateOf(false) }
    var pickMusic by remember { mutableStateOf(false) }

    fun load() {
        if (proj.isBlank()) return
        scope.launch {
            error = null
            runCatching { engine.allowFolder(proj) } // typed/paste kiya folder ho to bhi ijazat
            runCatching { Reel.parse(engine.readText("$proj/reel.json")) }
                .onSuccess { reel = it; dirty = false; justSaved = false }
                .onFailure { reel = null; error = "${s.loadFailed}: ${it.message}" }
        }
    }
    LaunchedEffect(project) { if (!project.isNullOrBlank()) load() }

    fun edit(f: (Reel) -> Reel) { reel = reel?.let(f); dirty = true; justSaved = false }
    suspend fun save(): Boolean = runCatching { engine.writeText("$proj/reel.json", reel!!.toJson()) }
        .onSuccess {
            dirty = false; justSaved = true
            // phone par chune video project me khisak jate hain: naye path dobara padho
            runCatching { Reel.parse(engine.readText("$proj/reel.json")) }.onSuccess { reel = it }
        }.onFailure { error = it.message }.isSuccess

    ScreenScaffold(s.editorTitle, icon = "🎞", subtitle = s.descEditor, onBack = onBack) {
        // Project ke andar se khola ho to uska folder apne aap (path dikhana/chunna nahi)
        if (project.isNullOrBlank()) {
            PathField(engine, s.fieldProject, proj, { proj = it }, folder = true)
            Btn3D(s.load, ::load, enabled = proj.isNotBlank())
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        // project ka data aane tak (khali screen ki jagah) chakra
        if (reel == null && error == null && !project.isNullOrBlank()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator()
                Text(tr("Loading…", "लोड हो रहा है…", "Load ho raha hai…"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val r = reel ?: return@ScreenScaffold
        // Isi reel.json ki timeline (bina save ke badlav pehle save)
        if (onTimeline != null) TimelineCard(s.tl.title, s.tl.desc) { scope.launch { if (!dirty || save()) onTimeline(proj) } }
        // --- header: summary, format, music
        val total = r.totalSeconds
        Text("${s.sceneCount(r.scenes.size)}  ·  ${s.totalLen(round1(total).toString())}  ·  " +
            if (total <= 60) "✅ ${s.fitsReel}" else "⚠️ ${s.tooLong}", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.fieldFormat)
            listOf("9:16", "16:9").forEach { f -> Chip3D(r.format == f, { edit { it.copy(format = f) } }, { Text(f) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🎵 ${s.musicLabel}: ${r.music?.substringAfterLast('/') ?: s.noMusic}", Modifier.weight(1f))
            Btn3D(s.chooseFile, { pickMusic = true }, tone = BtnTone.Light, small = true)
            if (r.music != null) Btn3D(s.remove, { edit { it.copy(music = null) } }, tone = BtnTone.Danger, small = true)
        }
        if (pickMusic) PickerDialog(engine, false, setOf("audio"), r.music, { p -> edit { it.copy(music = p) }; pickMusic = false }, { pickMusic = false })

        // --- scenes
        // Bade screen par 2 kaam saath-saath (do kolam), chhote par ek ke neeche ek
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = if (maxWidth >= 1000.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                r.scenes.indices.chunked(cols).forEach { rowIdx ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                        rowIdx.forEach { i ->
                            val sc = r.scenes[i]
                            Box(Modifier.weight(1f)) {
                                SceneCard(
                                    engine, r, i, sc,
                                    onChange = { n -> edit { it.copy(scenes = it.scenes.set(i, n)) } },
                                    onMove = { d -> if (i + d in r.scenes.indices) edit { it.copy(scenes = it.scenes.swap(i, i + d)) } },
                                    onDelete = { edit { it.copy(scenes = it.scenes.filterIndexed { k, _ -> k != i }) } },
                                )
                            }
                        }
                        if (rowIdx.size < cols) repeat(cols - rowIdx.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Btn3D("＋ ${s.addScene}", { edit { it.copy(scenes = it.scenes + Scene(lines = listOf(Line()))) } }, tone = BtnTone.Light)

        // --- save / render
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Btn3D(s.save, { scope.launch { save() } }, enabled = dirty)
            Btn3D(s.saveAndRender, { scope.launch { if (save()) { showProcess.value = true; runner.start("makereel", listOf(proj)) } } },
                tone = BtnTone.Accent, enabled = !runner.running && r.scenes.isNotEmpty())
            Text(if (dirty) "● ${s.unsaved}" else if (justSaved) "✓ ${s.saved}" else "", style = MaterialTheme.typography.labelMedium)
        }
        com.jugnuclip.app.ui.components.RunSection(s.editorTitle, runner, isPhone, showProcess) {
            RunPanel(runner, onOpenFolder = { scope.launch { runCatching { engine.openFolder(proj) } } }, resultLine = "$proj/final.mp4")
        }
    }
}

@Composable
private fun SceneCard(engine: Engine, reel: Reel, index: Int, sc: Scene, onChange: (Scene) -> Unit, onMove: (Int) -> Unit, onDelete: () -> Unit) {
    val s = LocalStrings.current
    val phone = isPhone
    var pickClip by remember { mutableStateOf(false) }
    if (pickClip) PickerDialog(engine, false, setOf("video", "image"), reel.raw, { p ->
        val raw = reel.raw?.trimEnd('/')
        onChange(sc.copy(video = if (raw != null && p.startsWith("$raw/")) p.removePrefix("$raw/") else p)); pickClip = false
    }, { pickClip = false })

    // Upar/neeche/hatao: phone par sirf nishaan (jagah kam), desktop par naam ke saath
    val moveButtons: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn3D(if (phone) "⬆" else "⬆ ${s.moveUp}", { onMove(-1) }, tone = BtnTone.Light, small = true)
            Btn3D(if (phone) "⬇" else "⬇ ${s.moveDown}", { onMove(1) }, tone = BtnTone.Light, small = true)
            Btn3D(if (phone) "🗑" else "🗑 ${s.remove}", onDelete, tone = BtnTone.Danger, small = true)
        }
    }
    val title: @Composable (Modifier) -> Unit = { m -> Text(s.sceneN(index + 1), style = MaterialTheme.typography.titleMedium, modifier = m, maxLines = 1) }
    val clipName: @Composable (Modifier) -> Unit = { m ->
        Text("🎬 " + sc.video.ifBlank { s.noClip }.substringAfterLast('/'), m, style = MaterialTheme.typography.bodyMedium,
            maxLines = if (phone) 2 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
    }
    val changeClip: @Composable () -> Unit = { Btn3D(s.changeClip, { pickClip = true }, tone = BtnTone.Light, small = true) }

    val controls: @Composable ColumnScope.() -> Unit = {
        sc.lines.forEachIndexed { li, ln -> LineEditor(ln, { n -> onChange(sc.copy(lines = sc.lines.set(li, n))) }, { onChange(sc.copy(lines = sc.lines.filterIndexed { k, _ -> k != li })) }) }
        Btn3D("＋ ${s.addLine}", { onChange(sc.copy(lines = sc.lines + Line())) }, tone = BtnTone.Light, small = true)

        LabeledSlider(s.speedLabel, sc.speed, 0.5..2.0, "${round1(sc.speed)}x") { onChange(sc.copy(speed = round1(it), curve = "")) }
        LabeledSlider(s.durationLabel, sc.duration, 1.0..10.0, "${round1(sc.duration)}") { onChange(sc.copy(duration = round1(it))) }
        OutlinedTextField(
            sc.start.toString().removeSuffix(".0"), { v -> onChange(sc.copy(start = v.toDoubleOrNull() ?: 0.0)) },
            label = { Text(s.startLabel) }, singleLine = true, shape = FieldShape, colors = fieldColors(),
            modifier = if (phone) Modifier.fillMaxWidth() else Modifier.width(260.dp),
        )
        ChoiceRow(s.motionLabel) { MOTIONS.forEach { m -> Chip3D(sc.motion == m, { onChange(sc.copy(motion = m)) }, { Text(s.motionName(m)) }) } }
    }

    Surface(
        Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Brand.Violet, spotColor = Brand.Violet),
        shape = RoundedCornerShape(22.dp), color = Color(0xFFFCFBFF), border = BorderStroke(1.5.dp, Color(0xFFD9D0F7)),
    ) {
        if (phone) Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // phone: upar naam + button, phir tasveer ke saath clip, phir saare control poori chaudai me
            Row(verticalAlignment = Alignment.CenterVertically) { title(Modifier.weight(1f)); moveButtons() }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Thumb(engine, clipPath(reel, sc), sc.start, width = 84.dp, height = 150.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { clipName(Modifier.fillMaxWidth()); changeClip() }
            }
            controls()
        } else Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Thumb(engine, clipPath(reel, sc), sc.start)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { title(Modifier.weight(1f)); moveButtons() }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { clipName(Modifier.weight(1f)); changeClip() }
                controls()
            }
        }
    }
}

/** Naam + chips: phone par naam upar aur chips agli line me lipat-te hain (dabte nahi), desktop par ek line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChoiceRow(label: String, chips: @Composable () -> Unit) {
    val flow: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) { chips() }
    }
    if (isPhone) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(label, style = MaterialTheme.typography.bodyMedium); flow() }
    else Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Text(label); flow() }
}

@Composable
internal fun LineEditor(ln: Line, onChange: (Line) -> Unit, onDelete: () -> Unit) {
    val s = LocalStrings.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1EBFF)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(ln.text, { onChange(ln.copy(text = it)) }, label = { Text(s.lineText) }, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
            Btn3D("🗑", onDelete, tone = BtnTone.Danger, small = true)
        }
        ChoiceRow(s.colorLabel) { COLORS.forEach { c -> Chip3D(ln.color == c, { onChange(ln.copy(color = c)) }, { Text(s.colorName(c)) }) } }
        ChoiceRow(s.animLabel) { ANIMS.forEach { a -> Chip3D(ln.anim == a, { onChange(ln.copy(anim = a)) }, { Text(s.animName(a)) }) } }
        LabeledSlider(s.sizeLabel, ln.size.toDouble(), 60.0..200.0, "${ln.size}") { onChange(ln.copy(size = it.roundToInt())) }
    }
}

@Composable
internal fun LabeledSlider(label: String, value: Double, range: ClosedFloatingPointRange<Double>, shown: String, onChange: (Double) -> Unit) {
    val slider: @Composable (Modifier) -> Unit = { m ->
        Slider3D(value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()), { onChange(it.toDouble()) },
            range.start.toFloat()..range.endInclusive.toFloat(), m)
    }
    // maan ek chhoti gradient goli me
    val pill: @Composable () -> Unit = {
        Box(Modifier.widthIn(min = 56.dp).background(Brand.Main, RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(shown, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
    if (isPhone) Column {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium); pill() }
        slider(Modifier.fillMaxWidth())
    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.width(150.dp), style = MaterialTheme.typography.bodyMedium)
        slider(Modifier.weight(1f))
        pill()
    }
}

/** Clip ke ek frame ki tasveer (server ka ffmpeg banata hai). */
@Composable
private fun Thumb(engine: Engine, path: String?, seconds: Double, width: Dp = 108.dp, height: Dp = 192.dp) {
    var bmp by remember(path, seconds) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, seconds) {
        bmp = null
        if (path != null) bmp = runCatching { engine.thumbnail(path, seconds).decodeToImageBitmap() }.getOrNull()
    }
    Box(Modifier.size(width = width, height = height).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Text(if (path == null) "🎬" else "⏳")
    }
}

@Composable
private fun TimelineCard(title: String, desc: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = Color(0xFF17212A), shadowElevation = 8.dp) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("🎚", style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(desc, color = Color(0xFF9FB2BD), style = MaterialTheme.typography.bodyMedium)
            }
            Text("→", color = Color(0xFF55E3C6), style = MaterialTheme.typography.headlineSmall)
        }
    }
}
