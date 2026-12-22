package com.jugnuclip.app.ui.components

import org.droidhubworld.timeline.ui.CloseCircle
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.state.*
import com.jugnuclip.app.ui.screens.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.FileListing
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.hasNativePicker
import com.jugnuclip.app.nativePick

/** Text box + "chuno" button; desktop par system ka chooser, baaki par server ke folders wala dialog. */
@Composable
fun PathField(
    engine: Engine, label: String, value: String, onValue: (String) -> Unit,
    folder: Boolean, kinds: Set<String>? = null, optional: Boolean = false, placeholder: String? = null,
) {
    val s = LocalStrings.current
    var picking by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value, onValue, singleLine = true, modifier = Modifier.weight(1f), shape = FieldShape, colors = fieldColors(),
            label = { Text(if (optional) "$label (${s.optional})" else label) },
            placeholder = placeholder?.let { { Text(it) } },
        )
        PillButton(if (folder) s.chooseFolder else s.chooseFile, { picking = true }, Modifier.widthIn(min = 150.dp))
    }
    val scope = rememberCoroutineScope()
    // Chuni hui cheez (ya file ka folder) ko ऐप ki ijazat: workspace ke bahar ka Output/Raw bhi padha ja sake
    if (picking) PickerDialog(engine, folder, kinds, value.ifBlank { null }, { p ->
        onValue(p); picking = false
        scope.launch { runCatching { engine.allowFolder(if (folder) p else p.substringBeforeLast('/', p)) } }
    }, { picking = false })
}

@Composable
fun PickerDialog(engine: Engine, folderMode: Boolean, kinds: Set<String>?, start: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    // Desktop par system ka apna chooser (Finder jaisa); baaki jagah neeche ka ऐप-dialog
    if (hasNativePicker) {
        val title = if (folderMode) s.chooseFolder else s.chooseFile
        LaunchedEffect(Unit) {
            val r = nativePick(folderMode, kinds, start, title)
            if (r != null) onPick(r) else onDismiss()
        }
        return
    }
    var path by remember { mutableStateOf<String?>(null) }
    var listing by remember { mutableStateOf<FileListing?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(path) {
        err = null
        listing = runCatching { engine.listFiles(path ?: start) }
            .recoverCatching { engine.listFiles(null) }
            .onFailure { err = it.message }.getOrNull()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CloseCircle(onDismiss); Text(listing?.path ?: s.connecting, style = MaterialTheme.typography.titleSmall) } },
        text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                LazyColumn {
                    listing?.parent?.let { p -> item { Text("⬆ ${s.up}", Modifier.fillMaxWidth().clickable { path = p }.padding(10.dp)) } }
                    items(listing?.items.orEmpty().filter { it.kind == "dir" || !folderMode && (kinds == null || it.kind in kinds) }) { f ->
                        val icon = when (f.kind) { "dir" -> "📁"; "video" -> "🎬"; "image" -> "🖼"; else -> "📄" }
                        Text("$icon  ${f.name}", Modifier.fillMaxWidth().clickable {
                            if (f.kind == "dir") path = f.path else onPick(f.path)
                        }.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = { if (folderMode) Button(onClick = { listing?.path?.let(onPick) }, enabled = listing != null) { Text(s.selectThis) } },
    )
}

/** Chalte hue kaam ka status: 3D card (gradient kinara), status goli, rangeen progress, kaale log-dabbe me log, Roko/Folder buttons. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun RunPanel(runner: JobRunner, onOpenFolder: (() -> Unit)?, resultLine: String? = null, compact: Boolean = false) {
    val s = LocalStrings.current
    if (runner.status == "idle") return
    // Phone par folder nahi khulta: bani hui video ho to "Play" (poori screen ka player)
    val playable = if (isPhone) resultLine?.takeIf { it.endsWith(".mp4") } else null
    var playing by remember { mutableStateOf(false) }
    if (playing && playable != null) PlayerScreen(playable) { playing = false }
    val (statusText, badge) = when (runner.status) {
        "running" -> s.statusRunning to ("⏳" to Brand.Main)
        "done" -> s.statusDone to ("✅" to androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1FC8A4), Color(0xFF2F9E5B))))
        "stopped" -> s.statusStopped to ("⏹" to androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF8A84A8), Color(0xFF625B80))))
        else -> s.statusFailed to ("⚠️" to androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFE5384F), Brand.Orange)))
    }
    Surface(
        Modifier.widthIn(max = 760.dp).fillMaxWidth().shadow(20.dp, RoundedCornerShape(26.dp), ambientColor = Brand.Violet, spotColor = Brand.Violet),
        shape = RoundedCornerShape(26.dp), color = Color.White,
        border = BorderStroke(2.dp, androidx.compose.ui.graphics.Brush.linearGradient(listOf(Brand.Cyan, Brand.Magenta, Brand.Amber))),
    ) {
      Box {
        FancyBackground(Modifier.matchParentSize()) {}
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(52.dp).shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Brand.Magenta, spotColor = Brand.Magenta)
                        .graphicsLayer { rotationX = 10f; rotationY = -12f; cameraDistance = 14f * density }.background(badge.second, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(badge.first, fontSize = 24.sp) }
                Column(Modifier.weight(1f)) {
                    Text(statusText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
                        color = if (runner.status == "failed") Color(0xFFE5384F) else Brand.Ink)
                    if (runner.running && !compact) ElapsedLine(runner)
                }
                if (runner.running) PillButton(s.stop, { com.jugnuclip.app.ui.state.RunGuard.leave {} }, danger = true)
                else if (runner.status == "stopped") PillButton(s.job.resume, runner::resume, filled = true)
                else if (runner.status == "done" && playable != null) PillButton(s.play, { playing = true }, filled = true)
                else if (runner.status == "done" && onOpenFolder != null && !isPhone) PillButton(s.openFolder, onOpenFolder, filled = true)
            }
            runner.step?.let { Text(s.stepOf(it.step, it.of) + "  ·  " + it.text, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted) }
            val p = runner.progress
            // kaam poora ho gaya to patti / percentage ki zaroorat nahi
            if (p != null && runner.status != "done") {
val pct = (p.fraction * 100f).coerceIn(0f, 100f).toInt()
                // Download ki raftaar: server "MB" ki progress bhejta hai; do namoonon ke beech ka antar / samay, halka smooth kiya hua
                val isDownload = p.label == "MB"
                var sample by remember(runner.jobId) { mutableStateOf<Pair<Int, kotlin.time.TimeMark>?>(null) }
                var speed by remember(runner.jobId) { mutableStateOf(0.0) }
                LaunchedEffect(p.done, runner.jobId) {
                    if (!isDownload) return@LaunchedEffect
                    val prev = sample
                    if (prev == null) sample = p.done to kotlin.time.TimeSource.Monotonic.markNow()
                    else {
                        val dt = prev.second.elapsedNow().inWholeMilliseconds / 1000.0
                        if (dt >= 0.5 && p.done >= prev.first) {
                            val inst = (p.done - prev.first) / dt
                            speed = if (speed == 0.0) inst else speed * 0.6 + inst * 0.4
                            sample = p.done to kotlin.time.TimeSource.Monotonic.markNow()
                        }
                    }
                }
                if (compact) Text("$pct%", style = androidx.compose.ui.text.TextStyle(brush = Brand.Main, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold))
                if (compact) GradientBar(p.fraction, runner.running)
                if (compact) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { RunChips(p, runner, isDownload, speed, s) }
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { GradientBar(p.fraction, runner.running) }
                    // percentage ki gradient goli
                    Box(Modifier.widthIn(min = 64.dp).shadow(6.dp, RoundedCornerShape(99.dp), ambientColor = Brand.Magenta, spotColor = Brand.Magenta).background(Brand.Main, RoundedCornerShape(99.dp)).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text("$pct%", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                    }
                    // download ki raftaar (sirf download ke dauran)
                    if (isDownload && runner.running && speed > 0.0) Box(
                        Modifier.border(BorderStroke(1.5.dp, Color(0xFFBFEBDD)), RoundedCornerShape(99.dp)).background(Color(0xFFEAFBF5), RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("⬇ " + fmtSpeed(speed), color = Color(0xFF127A5A), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                    // bacha hua samay percentage ke bagal me (halki safed goli)
                    if (p.etaSeconds > 0 && runner.running) Box(
                        Modifier.border(BorderStroke(1.5.dp, Color(0xFFD9D0F7)), RoundedCornerShape(99.dp)).background(Color.White, RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("⏱ " + s.timeLeft(fmtEta(p.etaSeconds)), color = Brand.Violet, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                }
                Text(if (compact) "${p.done} / ${p.total} ${p.label}" else "${p.label}  ${p.done}/${p.total}",
                    style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
            } else if (runner.running) GradientBar(null, true)
            runner.spinning?.let { Text("⏳ $it", style = MaterialTheme.typography.bodySmall, color = Brand.Muted) }
            if (runner.status == "done" && resultLine != null && !isPhone) Text("✅ ${s.resultReady}: $resultLine", color = Color(0xFF1D7A46), fontWeight = FontWeight.SemiBold)
            if (runner.status == "failed") runner.error?.let { Text(friendlyError(it, s), color = Color(0xFFE5384F)) }
            if (runner.log.isNotEmpty() && !compact) {
                Text(s.logTitle, style = MaterialTheme.typography.labelLarge, color = Brand.Muted)
                val state = rememberLazyListState()
                LaunchedEffect(runner.log.size) { if (runner.log.isNotEmpty()) state.scrollToItem(runner.log.size - 1) }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp).background(Color(0xFF1B1535), RoundedCornerShape(16.dp)).padding(12.dp), state = state) {
                    items(runner.log.toList()) { Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFDCD6FF)) }
                }
            }
        }
      }
    }
}

/**
 * Gol, gradient progress bar jo chalte kaam me "jeeti-jaagti" dikhti hai: bhari patti par tirchhi pattiyan aage badhti hain,
 * ek chamak ki lehar baar-baar guzarti hai, aur patti ke aage ka sira dhadakti roshni se chamakta hai.
 * fraction null = pata nahi kitna hua (chalta hua dhabba). animated = false (kaam khatam) to sab ruk jata hai.
 */
@Composable
private fun GradientBar(fraction: Float?, animated: Boolean) {
    val shape = RoundedCornerShape(99.dp)
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "bar")
    val stripe by t.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.LinearEasing)), label = "stripe")
    val shine by t.animateFloat(-0.35f, 1.35f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1900, delayMillis = 300, easing = androidx.compose.animation.core.FastOutSlowInEasing)), label = "shine")
    val pulse by t.animateFloat(0.45f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "pulse")
    val slide by t.animateFloat(-0.4f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300, easing = androidx.compose.animation.core.LinearEasing)), label = "slide")
    val shown by androidx.compose.animation.core.animateFloatAsState((fraction ?: 0f).coerceIn(0f, 1f), label = "frac")
    // clip: chalta hua dhabba patri ke bahar kabhi na jaye
    BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp).clip(shape)) {
        val track = Modifier.matchParentSize().background(Color(0xFFE4DDFB), shape)
        Box(track)
        val fillW = if (fraction != null) maxWidth * shown else maxWidth * 0.4f
        val fillX = if (fraction != null) 0.dp else maxWidth * slide
        Box(Modifier.offset(x = fillX).fillMaxHeight().width(fillW).clip(shape).background(Brand.Main)) {
            // ooper ki chamak
            Box(Modifier.align(Alignment.TopCenter).padding(horizontal = 6.dp, vertical = 3.dp).fillMaxWidth().height(5.dp).background(Color.White.copy(alpha = 0.35f), shape))
            if (animated) {
                androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                    // tirchhi pattiyan: har 28px par, stripe se khisakti hui
                    val gap = 28.dp.toPx(); val shift = stripe * gap
                    var x = -gap * 2 + shift
                    while (x < size.width + gap) {
                        drawLine(Color.White.copy(alpha = 0.20f), androidx.compose.ui.geometry.Offset(x, size.height), androidx.compose.ui.geometry.Offset(x + size.height, 0f), strokeWidth = 9.dp.toPx())
                        x += gap
                    }
                    // chamak ki lehar
                    val bandW = size.width * 0.28f; val sx = shine * size.width
                    drawRect(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent), startX = sx - bandW, endX = sx + bandW),
                    )
                }
                // aage ke sire ki dhadakti roshni
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).size(12.dp).graphicsLayer { alpha = pulse; scaleX = 0.8f + pulse * 0.5f; scaleY = scaleX }
                    .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.White, Color.Transparent)), androidx.compose.foundation.shape.CircleShape))
            }
        }
    }
}

/** Har screen ka ek jaisa 3D dhancha: rangeen peeche, ubhra icon + gradient naam (aur "wapas"), andar gradient kinare wala card. */
@Composable
fun ScreenScaffold(title: String, icon: String = "✨", subtitle: String = "", onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Screen3D(title, Look3D(icon, subtitle, null, onBack)) { Card3D(content) }
}

/** MB/s ko saaf likho: 0.8 MB/s, 12.4 MB/s, 120 MB/s. */
internal fun fmtSpeed(mbPerSec: Double): String {
    val v = if (mbPerSec >= 100) mbPerSec.toInt().toString() else ((mbPerSec * 10).toInt() / 10.0).toString()
    return "$v MB/s"
}

/** Chalte kaam me: kitna samay beeta (har second badhta, "ruka to nahi" ka saboot), aur bahut der koi badlav na ho to chetavani. */
@Composable
private fun ElapsedLine(runner: JobRunner) {
    val s = LocalStrings.current
    val start = runner.startedAt
    var secs by remember { mutableStateOf(0L) }
    var lastChange by remember { mutableStateOf(kotlin.time.TimeSource.Monotonic.markNow()) }
    LaunchedEffect(Unit) { while (true) { secs = start.elapsedNow().inWholeSeconds; kotlinx.coroutines.delay(1000) } }
    LaunchedEffect(runner.log.size, runner.progress?.done, runner.step?.step) { lastChange = kotlin.time.TimeSource.Monotonic.markNow() }
    val idle = lastChange.elapsedNow().inWholeSeconds
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("⏲ ${s.elapsedLabel}: ${clock(secs)}", style = MaterialTheme.typography.labelLarge, color = Brand.Violet, fontWeight = FontWeight.Bold)
        if (idle >= 60) Text(s.stalledWarn.replace("%s", idle.toString()), style = MaterialTheme.typography.bodySmall, color = Color(0xFFB3261E))
    }
}

/** File ya jagah ka naap: 1.2 GB, 340 MB, 3.4 MB. Poore app me yahi ek. */
internal fun sizeText(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "${bytes / 100_000_000 / 10.0} GB"
    bytes >= 10_000_000 -> "${bytes / 1_000_000} MB"
    else -> "${bytes / 100_000 / 10.0} MB"
}

private fun clock(total: Long): String {
    val h = total / 3600; val m = (total % 3600) / 60; val sec = total % 60
    fun two(n: Long) = n.toString().padStart(2, '0')
    return if (h > 0) "$h:${two(m)}:${two(sec)}" else "${two(m)}:${two(sec)}"
}

/** Phone ke chhote card ki goliyan: raftaar aur bacha samay (wahi rang jo badi screen par). */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun RunChips(p: com.jugnuclip.app.model.EngineEvent.Progress, runner: JobRunner, isDownload: Boolean, speed: Double, s: com.jugnuclip.app.i18n.Strings) {
    if (isDownload && runner.running && speed > 0.0) Box(
        Modifier.border(BorderStroke(1.5.dp, Color(0xFFBFEBDD)), RoundedCornerShape(99.dp)).background(Color(0xFFEAFBF5), RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
    ) { Text("⬇ " + fmtSpeed(speed), color = Color(0xFF127A5A), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
    if (p.etaSeconds > 0 && runner.running) Box(
        Modifier.border(BorderStroke(1.5.dp, Color(0xFFD9D0F7)), RoundedCornerShape(99.dp)).background(Color.White, RoundedCornerShape(99.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
    ) { Text("⏱ " + s.timeLeft(fmtEta(p.etaSeconds)), color = Brand.Violet, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}
