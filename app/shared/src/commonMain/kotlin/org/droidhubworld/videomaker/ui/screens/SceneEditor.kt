package org.droidhubworld.videomaker.ui.screens

import org.droidhubworld.videomaker.ui.components.OutlinedTextField
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.state.*
import org.droidhubworld.videomaker.ui.screens.*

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.Line
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

private val COLORS = listOf("gold", "white", "red")
private val ANIMS = listOf("zin", "zout", "fl", "fr")
private val MOTIONS = listOf("in", "out", "left", "right")

private fun round1(v: Double) = (v * 10).roundToInt() / 10.0
private fun clipPath(reel: Reel, sc: Scene): String? = when {
    sc.video.isBlank() -> null
    sc.video.startsWith("/") -> sc.video
    reel.raw.isNullOrBlank() -> null
    else -> reel.raw.trimEnd('/') + "/" + sc.video
}

private fun <T> List<T>.set(i: Int, v: T) = toMutableList().also { it[i] = v }
private fun <T> List<T>.swap(i: Int, j: Int) = toMutableList().also { val t = it[i]; it[i] = it[j]; it[j] = t }

@Composable
fun SceneEditorScreen(engine: Engine, project: String?, onBack: (() -> Unit)? = null) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val runner = remember(engine) { JobRunner(engine, scope) }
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
        .onSuccess { dirty = false; justSaved = true }.onFailure { error = it.message }.isSuccess

    ScreenScaffold(s.editorTitle, icon = "🎞", subtitle = s.descEditor, onBack = onBack) {
        // Project ke andar se khola ho to uska folder apne aap (path dikhana/chunna nahi)
        if (project.isNullOrBlank()) {
            PathField(engine, s.fieldProject, proj, { proj = it }, folder = true)
            Btn3D(s.load, ::load, enabled = proj.isNotBlank())
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        val r = reel ?: return@ScreenScaffold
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn3D(s.save, { scope.launch { save() } }, enabled = dirty)
            Btn3D(s.saveAndRender, { scope.launch { if (save()) runner.start("makereel", listOf(proj)) } },
                tone = BtnTone.Accent, enabled = !runner.running && r.scenes.isNotEmpty())
            Text(if (dirty) "● ${s.unsaved}" else if (justSaved) "✓ ${s.saved}" else "", style = MaterialTheme.typography.labelMedium)
        }
        RunPanel(runner, onOpenFolder = { scope.launch { runCatching { engine.openFolder(proj) } } }, resultLine = "$proj/final.mp4")
    }
}

@Composable
private fun SceneCard(engine: Engine, reel: Reel, index: Int, sc: Scene, onChange: (Scene) -> Unit, onMove: (Int) -> Unit, onDelete: () -> Unit) {
    val s = LocalStrings.current
    var pickClip by remember { mutableStateOf(false) }
    Surface(
        Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Brand.Violet, spotColor = Brand.Violet),
        shape = RoundedCornerShape(22.dp), color = Color(0xFFFCFBFF), border = BorderStroke(1.5.dp, Color(0xFFD9D0F7)),
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Thumb(engine, clipPath(reel, sc), sc.start)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.sceneN(index + 1), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn3D("⬆ ${s.moveUp}", { onMove(-1) }, tone = BtnTone.Light, small = true)
                        Btn3D("⬇ ${s.moveDown}", { onMove(1) }, tone = BtnTone.Light, small = true)
                        Btn3D("🗑 ${s.remove}", onDelete, tone = BtnTone.Danger, small = true)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎬 " + sc.video.ifBlank { s.noClip }.substringAfterLast('/'), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Btn3D(s.changeClip, { pickClip = true }, tone = BtnTone.Light, small = true)
                }
                if (pickClip) PickerDialog(engine, false, setOf("video", "image"), reel.raw, { p ->
                    val raw = reel.raw?.trimEnd('/')
                    onChange(sc.copy(video = if (raw != null && p.startsWith("$raw/")) p.removePrefix("$raw/") else p)); pickClip = false
                }, { pickClip = false })

                sc.lines.forEachIndexed { li, ln -> LineEditor(ln, { n -> onChange(sc.copy(lines = sc.lines.set(li, n))) }, { onChange(sc.copy(lines = sc.lines.filterIndexed { k, _ -> k != li })) }) }
                Btn3D("＋ ${s.addLine}", { onChange(sc.copy(lines = sc.lines + Line())) }, tone = BtnTone.Light, small = true)

                LabeledSlider(s.speedLabel, sc.speed, 0.5..2.0, "${round1(sc.speed)}x") { onChange(sc.copy(speed = round1(it))) }
                LabeledSlider(s.durationLabel, sc.duration, 1.0..10.0, "${round1(sc.duration)}") { onChange(sc.copy(duration = round1(it))) }
                OutlinedTextField(
                    sc.start.toString().removeSuffix(".0"), { v -> onChange(sc.copy(start = v.toDoubleOrNull() ?: 0.0)) },
                    label = { Text(s.startLabel) }, singleLine = true, shape = FieldShape, colors = fieldColors(), modifier = Modifier.width(260.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.motionLabel)
                    MOTIONS.forEach { m -> Chip3D(sc.motion == m, { onChange(sc.copy(motion = m)) }, { Text(s.motionName(m)) }) }
                }
            }
        }
    }
}

@Composable
private fun LineEditor(ln: Line, onChange: (Line) -> Unit, onDelete: () -> Unit) {
    val s = LocalStrings.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1EBFF)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(ln.text, { onChange(ln.copy(text = it)) }, label = { Text(s.lineText) }, shape = FieldShape, colors = fieldColors(), modifier = Modifier.weight(1f))
            Btn3D("🗑", onDelete, tone = BtnTone.Danger, small = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.colorLabel)
            COLORS.forEach { c -> Chip3D(ln.color == c, { onChange(ln.copy(color = c)) }, { Text(s.colorName(c)) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.animLabel)
            ANIMS.forEach { a -> Chip3D(ln.anim == a, { onChange(ln.copy(anim = a)) }, { Text(s.animName(a)) }) }
        }
        LabeledSlider(s.sizeLabel, ln.size.toDouble(), 60.0..200.0, "${ln.size}") { onChange(ln.copy(size = it.roundToInt())) }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Double, range: ClosedFloatingPointRange<Double>, shown: String, onChange: (Double) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.width(150.dp), style = MaterialTheme.typography.bodyMedium)
        Slider3D(value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()), { onChange(it.toDouble()) },
            range.start.toFloat()..range.endInclusive.toFloat(), Modifier.weight(1f))
        // maan ek chhoti gradient goli me
        Box(Modifier.widthIn(min = 56.dp).background(Brand.Main, RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(shown, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
}

/** Clip ke ek frame ki tasveer (server ka ffmpeg banata hai). */
@Composable
private fun Thumb(engine: Engine, path: String?, seconds: Double) {
    var bmp by remember(path, seconds) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, seconds) {
        bmp = null
        if (path != null) bmp = runCatching { engine.thumbnail(path, seconds).decodeToImageBitmap() }.getOrNull()
    }
    Box(Modifier.size(width = 108.dp, height = 192.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center) {
        bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Text(if (path == null) "🎬" else "⏳")
    }
}
