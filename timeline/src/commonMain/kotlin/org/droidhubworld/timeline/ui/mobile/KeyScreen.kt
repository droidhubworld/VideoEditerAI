package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import org.droidhubworld.timeline.ui.colorAt
import org.droidhubworld.timeline.ui.dropperIcon
import org.droidhubworld.timeline.ui.dropperMark
import androidx.compose.ui.draw.drawBehind
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import kotlinx.coroutines.async
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import org.droidhubworld.timeline.ui.cutImage
import org.droidhubworld.timeline.ui.rememberMatte
import org.droidhubworld.timeline.model.CutStroke
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.preview.keyedCopy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.preview.OverlayVideo
import org.droidhubworld.timeline.preview.hasNativePlayer
import org.droidhubworld.timeline.preview.keyEffect
import org.droidhubworld.timeline.ui.rememberFrame
import org.droidhubworld.timeline.ui.rememberPicture
import kotlin.math.roundToInt

/**
 * Remove background ka poora parda: Cut out (abhi nahi bana) / Chroma key / None.
 * Chroma key me dropper ko tasveer par khiskakar rang chunte hain. `onDone("")` = hatao.
 */
@Composable
internal fun KeyScreen(
    host: TimelineHost, path: String?, video: Boolean, from: Double, length: Double, speed: Double, initial: String,
    onCancel: () -> Unit, onDone: (String) -> Unit, phone: Boolean = false, onDoneAll: (String) -> Unit = {},
    /** Kate hisse ke peechhe jo asal me dikhega (clip ke `Double` second par, chal raha hai?); null = kaala. */
    behind: (@Composable (Double, Boolean) -> Unit)? = null,
) {
    BlockOutsideDismiss()   // dropper preview par
    RegisterDismiss(onCancel)
    val s = LocalEditorLabels.current
    val start = remember { ChromaKey.parse(initial) }
    var chroma by remember { mutableStateOf(start != null) }
    var cut by remember { mutableStateOf(Cutout.base(initial) == Cutout.MODE) }
    var stroke by remember { mutableStateOf(Cutout.stroke(initial)) }   // kati cheez ki lakeer
    var lining by remember { mutableStateOf(false) }   // Custom me "Stroke" tab
    // brush se chunna (Custom): `mark` = bane hue mask ka nishaan
    var custom by remember { mutableStateOf(Cutout.isCustom(initial)) }
    var mark by remember { mutableStateOf(initial.takeIf(Cutout::isCustom)?.let(Cutout::base).orEmpty()) }
    val brush = remember { BrushCut() }
    var made by remember { mutableStateOf(0) }   // mask ban gaye: dobara padho
    var percent by remember { mutableStateOf(-1) }   // -1 = kaam nahi chal raha
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    var rgb by remember { mutableStateOf(start?.rgb) }
    var intensity by remember { mutableStateOf(start?.intensity ?: 50) }
    var sensitivity by remember { mutableStateOf(start?.sensitivity ?: 30) }
    var reflection by remember { mutableStateOf(start?.reflection ?: 0) }
    var edgeBlur by remember { mutableStateOf(start?.edgeBlur ?: 0) }
    var thickness by remember { mutableStateOf(start?.thickness ?: 0) }
    var panel by remember { mutableStateOf(false) }   // alag Chroma Key parda
    var before by remember { mutableStateOf<List<Any?>>(emptyList()) }   // X par lautne ke liye
    var pin by remember { mutableStateOf(Offset(.2f, .18f)) }
    var pos by remember { mutableStateOf(0.0) }   // file ke andar, `from` se
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        if (pos >= length - 0.05) pos = 0.0
        var last = withFrameNanos { it }
        while (pos < length) { val now = withFrameNanos { it }; pos = minOf(length, pos + (now - last) / 1e9 * speed); last = now }
        playing = false
    }
    val live = video && hasNativePlayer && path != null
    // rang chunne ke liye asli (bina kata) frame
    val frame = if (video) rememberFrame(host, path, if (custom) Cutout.index(path.orEmpty(), from + pos).toDouble() / Cutout.FPS else from + pos, exact = custom, full = true) else rememberPicture(host, path)
    fun pick() {
        val image = frame ?: return
        rgb = image.colorAt((pin.x * image.width).toInt(), (pin.y * image.height).toInt()).toArgb() and 0xffffff
    }
    LaunchedEffect(chroma, frame != null) { if (chroma && rgb == null) pick() }
    val key = rgb?.takeIf { chroma }?.let { ChromaKey(it, intensity, sensitivity, reflection, edgeBlur, thickness) }
    val effect = remember(key) { key?.let(::keyEffect) }
    val shows = cut || custom && mark.isNotEmpty()   // kata hua dikhana
    val source = path?.let { if (custom) Cutout.source(it, Cutout.stroked(mark, stroke)) else if (cut) Cutout.source(it, Cutout.stroked(Cutout.MODE, stroke)) else it }
    val matte = rememberMatte(host, source, from + pos, shows, made)
    LaunchedEffect(custom) { if (!custom) brush.magnify(1f) else if (path != null && video) host.followReady(path, from, length) }
    val painting = custom && (brush.fresh || mark.isEmpty())
    val index = if (path == null) 0 else Cutout.index(path, from + pos)
    val scopeStroke = rememberCoroutineScope()
    // Quick brush ka saathi: is pal ke insaan ka mask (AI Cutout wala model). Sirf tab jab model phone me pehle se ho; chupchaap download nahi.
    var human by remember(path) { mutableStateOf<Pair<Int, ImageBitmap>?>(null) }
    LaunchedEffect(path, index, custom, lining, playing) {
        if (path == null || !custom || lining || playing || human?.first == index) return@LaunchedEffect
        kotlinx.coroutines.delay(350)   // khiskate waqt har pal par nahi
        runCatching {
            if (host.cutoutDownload()) return@LaunchedEffect
            val at = index.toDouble() / Cutout.FPS
            if (host.cutout(path, at, 0.0) {} == true) host.matte(path, at)?.let { bytes -> human = index to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { bytes.decodeToImageBitmap() } }
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
    }
    var strokes by remember { mutableStateOf<Job?>(null) }
    fun stroke(line: List<Offset>) {
        val image = frame ?: return
        playing = false
        val before = strokes
        strokes = scopeStroke.launch {
            before?.join()
            // pehle se bana mask ho to usi me jodo / ghatao
            val old = if (brush.marks[index] == null && mark.isNotEmpty()) source?.let { org.droidhubworld.timeline.ui.MatteStore.near(Cutout.plain(it), from + pos) ?: org.droidhubworld.timeline.ui.MatteStore.near(it, from + pos) } else null
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                val shot = image.shot()
                fun part(m: ImageBitmap): BooleanArray { val all = IntArray(m.width * m.height); m.readPixels(all); return BooleanArray(shot.w * shot.h) { all[(it / shot.w * m.height / shot.h) * m.width + it % shot.w * m.width / shot.w].let { c -> (c ushr 24) > 127 } } }
                brush.stroke(index, shot, line, old?.let(::part), human?.takeIf { it.first == index }?.second?.let(::part))
            }
        }
    }
    /** Peechhe chal raha mask ka kaam: brush rukte hi shuru, taaki Done par intezaar kam ho. Naya brush chala to ye radd. */
    var early by remember { mutableStateOf<EarlyMask?>(null) }
    fun begin(file: String): EarlyMask = EarlyMask(brush.marks).also { e ->
        early?.work?.cancel(); early = e
        e.work = scope.async { host.follow(file, if (Cutout.isPhoto(file)) 0.0 else from, if (Cutout.isPhoto(file)) 0.0 else length, e.marks.values.toList()) { e.percent = it } }
    }
    LaunchedEffect(brush.marks, custom) {
        if (early != null && early?.marks !== brush.marks) { early?.work?.cancel(); early = null }
        if (!custom || !brush.fresh || !brush.any || path == null) return@LaunchedEffect
        kotlinx.coroutines.delay(700); begin(path)
    }
    /** Chuni cheez ko poori clip me; ban jaye to `then`. */
    fun follow(then: () -> Unit) {
        val file = path ?: return
        if (percent >= 0) return
        playing = false
        job = scope.launch {
            strokes?.join()
            if (!brush.any) { host.message(s.prop(Prop.BRUSH_EMPTY)); return@launch }
            percent = 0
            val e = early?.takeIf { it.marks === brush.marks && it.work?.isCancelled != true } ?: begin(file)
            try {
                val show = launch { snapshotFlow { e.percent }.collect { percent = it } }
                val name = try { e.work!!.await() } finally { show.cancel() }
                if (name == null) { early = null; host.message(s.cutFailed) } else { mark = Cutout.custom(name); brush.fresh = false; made++; then() }
            } catch (stop: kotlinx.coroutines.CancellationException) { e.work?.cancel(); early = null; throw stop }
            finally { percent = -1 }
        }
    }
    fun play() { if (painting) follow { playing = true } else playing = !playing }
    var first by remember { mutableStateOf(false) }
    fun cutOut() {
        val file = path ?: return
        if (percent >= 0) return
        playing = false; percent = 0
        job = scope.launch {
            try {
                first = host.cutoutDownload()
                val done = host.cutout(file, if (Cutout.isPhoto(file)) 0.0 else from, if (Cutout.isPhoto(file)) 0.0 else length) { percent = it }
                if (done == false) host.message(s.cutFailed)
                else { cut = true; chroma = false; made++; if (done == null) host.message(s.cutOnExport) }
            } finally { percent = -1 }
        }
    }
    if (percent >= 0) BusyDialog(if (custom) s.prop(Prop.BRUSH_BUSY) else s.cuttingTitle, if (first && !custom) s.cuttingNote else "", percent) { job?.cancel() }
    val ratio = frame?.let { it.width.toFloat() / it.height } ?: (9f / 16)
    var everyClip by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color(0xFF0E0F11)).padding(horizontal = if (phone) 0.dp else 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (phone) 16.dp else 0.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth, maxHeight * ratio); val h = w / ratio
            val current by rememberUpdatedState(::pick)
            Box(Modifier.size(w, h)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.Black).clipToBounds()) {
                    Box(Modifier.fillMaxSize().magnified(brush)) {
                        if ((chroma && key != null || shows && matte != null && !painting) && behind != null) behind(pos / speed, playing)
                        if (painting) frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                        else if (live) OverlayVideo(path!!, from + pos, playing, speed, 1.0, CropRect(), 1f, null, Modifier.fillMaxSize(), key, matte, mattes = source.takeIf { shows }, ink = stroke?.rgb ?: 0)
                        else frame?.let { raw -> remember(raw, key) { key?.let { keyedCopy(raw, it) } ?: raw } }?.let { image -> matte?.let { m -> remember(image, m) { cutImage(image, m, stroke?.rgb) } } ?: image }?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayerEffect(effect), contentScale = ContentScale.FillBounds) }
                    }
                }
                if (custom && !lining) frame?.let { BrushLayer(brush, it, brush.marks[index].takeIf { painting }, ::stroke) }
                if (chroma) Canvas(Modifier.fillMaxSize().pointerInput(frame) {
                    awaitEachGesture {
                        var change = awaitFirstDown()
                        while (change.pressed) {
                            pin = Offset((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                            current()
                            change.consume()
                            change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
                        }
                    }
                }) { dropperMark(Color(0xFF000000 or (rgb ?: 0).toLong()), Offset(pin.x * size.width, pin.y * size.height)) }
            }
        }
        if (video && phone) ClipStrip(host, path, from, length, (pos / length.coerceAtLeast(.1)).toFloat(), "${(pos / speed * 10).roundToInt() / 10.0}s", playing, { play() }) { playing = false; pos = it * length }
        else if (video) {
            Box { Bar((pos / length.coerceAtLeast(.1)).toFloat()) { playing = false; pos = it * length } }
            Canvas(Modifier.size(34.dp).clickable(interactionSource = null, indication = null) { playing = !playing }.padding(8.dp)) {
                if (playing) { drawRect(Color.White, Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)); drawRect(Color.White, Offset(size.width * .68f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)) }
                else drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, Color.White)
            }
        }
        if (phone) ToolSheet(s.removeBackground, onCancel, onDone = {
            val made = if (cut) Cutout.stroked(Cutout.MODE, stroke) else key?.encode() ?: ""
            if (custom) { if (brush.fresh && brush.marks.isNotEmpty()) follow { onDone(Cutout.stroked(mark, stroke)) } else onDone(if (brush.fresh) "" else Cutout.stroked(mark, stroke)) }
            else if (everyClip) onDoneAll(made) else onDone(made)
        }, toggle = s.applyAll, on = everyClip, onToggle = { if (it && (cut || custom)) host.message(s.comingSoon) else everyClip = it }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mode(s.keyNone, !chroma && !cut && !custom, Modifier.weight(1f), { noneIcon() }) { chroma = false; cut = false; custom = false }
                    // Cutout abhi ek-ek clip par: "sab par" hata do
                    Mode(s.prop(Prop.PHONE_AI_CUTOUT), cut, Modifier.weight(1f), { cutIcon() }) { everyClip = false; custom = false; cutOut() }
                    Mode(s.prop(Prop.BRUSH_NAMES).split(',')[0], custom, Modifier.weight(1f), { customIcon() }) { playing = false; everyClip = false; custom = true; cut = false; chroma = false }
                    Mode(s.chromaKey, chroma, Modifier.weight(1f), { dropperIcon() }) { chroma = true; cut = false; custom = false; if (rgb == null) pick() }
                }
                if (chroma) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF26262E)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(50)).background(Color(0xFF000000 or (rgb ?: 0).toLong())).border(1.dp, Color.White, RoundedCornerShape(50)))
                        Text("  ${s.prop(Prop.PHONE_PICKED)}: #${(rgb ?: 0).toString(16).padStart(6, '0').uppercase()}", Modifier.weight(1f), color = Mo.Text, fontSize = 12.sp, maxLines = 1)
                        SheetPill(s.prop(Prop.PHONE_PICKER), { host.message(s.prop(Prop.PHONE_PICK_HINT)); pick() })
                    }
                }
            }
            if (chroma) {
                val names = s.chromaLabels.split(',')
                RulerPick(listOf(
                    RulerValue(s.intensity, intensity, 0, 100) { intensity = it },
                    RulerValue(names.getOrElse(0) { "" }, sensitivity, 0, 100) { sensitivity = it },
                    RulerValue(names.getOrElse(2) { "" }, edgeBlur, 0, 100) { edgeBlur = it },
                    RulerValue(names.getOrElse(3) { "" }, thickness, -10, 10, "") { thickness = it },
                    RulerValue(s.prop(Prop.PHONE_SPILL), reflection, 0, 100) { reflection = it },   // peechhe ke rang ki jhalak hatao
                ))
                PopupTabs(emptyList(), -1, {}, s.reset, { intensity = 50; sensitivity = 30; edgeBlur = 0; thickness = 0; reflection = 0 })
            } else if (cut || custom && lining) {
                StrokePane(stroke) { stroke = it }
                PopupTabs(if (custom) strokeNames().take(2).reversed() else emptyList(), 1, { if (it == 0) lining = false }, s.reset.takeIf { stroke != null }, { stroke = CutStroke(stroke?.kind ?: "solid") })
            } else if (custom) {
                val names = s.prop(Prop.BRUSH_NAMES).split(',')
                BrushTools(brush, names.drop(1))
                RulerPick(listOf(RulerValue(names.getOrElse(5) { "" }, brush.size, 1, 100, "") { brush.size = it }))
                Text(s.prop(if (brush.marks[index]?.on?.any { it } == true) Prop.BRUSH_MORE else Prop.BRUSH_HINT), Modifier.fillMaxWidth().padding(horizontal = 14.dp), color = Mo.Sub, fontSize = 11.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                // Stroke: pehle chuni cheez poori clip me kato, phir uski lakeer
                PopupTabs(strokeNames().take(2).reversed(), 0, { if (it == 1) { if (painting) follow { lining = true } else lining = true } }, s.reset, { mark = ""; brush.clear() }) {
                    // dabane par 1x -> 2x -> 4x -> 1x; do ungli se koi bhi naap aur khiskana
                    SheetPill("🔍 ${(brush.zoom * 10).roundToInt() / 10.0}×".replace(".0×", "×"), { brush.magnify(if (brush.zoom < 1.5f) 2f else if (brush.zoom < 3.5f) 4f else 1f) })
                    if (brush.canUndo) SheetPill("↶", { brush.undo() })
                }
            } else Spacer(Modifier.height(10.dp))
        }
        else if (panel) ChromaPanel(
            intensity, sensitivity, reflection, edgeBlur, thickness, rgb,
            { intensity = it }, { sensitivity = it }, { reflection = it }, { edgeBlur = it }, { thickness = it }, { pick() },
            onCancel = {   // X: Remove background wale parde par wapas, jo badla tha wo laut jaye
                @Suppress("UNCHECKED_CAST") val b = before
                chroma = b[0] as Boolean; rgb = b[1] as Int?; intensity = b[2] as Int; sensitivity = b[3] as Int; reflection = b[4] as Int; edgeBlur = b[5] as Int; thickness = b[6] as Int
                panel = false
            },
            onDone = { onDone(key?.encode() ?: "") },
        ) else {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            CloseCircle(onCancel, Modifier.align(Alignment.CenterStart))
            Text(s.removeBackground.replace('\n', ' '), Modifier.align(Alignment.Center), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Choice(s.cutOut, cut, onClick = { cutOut() }) { cutIcon() }
            Choice(s.chromaKey, chroma, onClick = {
                before = listOf(chroma, rgb, intensity, sensitivity, reflection, edgeBlur, thickness)
                chroma = true; cut = false; panel = true
                if (rgb == null) pick()
            }) { dropperIcon() }
            Choice(s.keyNone, !chroma && !cut, onClick = { chroma = false; cut = false }) { noneIcon() }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.End) {
            Pill(s.keyDone, true) { onDone(if (cut) Cutout.stroked(Cutout.MODE, stroke) else key?.encode() ?: "") }
        }
        }
    }
}

/** Is chunav (`marks`) ka peechhe banta mask. */
private class EarlyMask(val marks: Map<Int, org.droidhubworld.timeline.model.Marked>) {
    var work: kotlinx.coroutines.Deferred<String?>? = null
    var percent by mutableStateOf(0)
}

/** Upar teen me se ek (None / Cutout / Chroma Key). */
@Composable
private fun Mode(name: String, on: Boolean, modifier: Modifier, icon: DrawScope.() -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(if (on) Mo.Pick.copy(alpha = .14f) else Color(0xFF26262E)).border(1.5.dp, if (on) Mo.Pick else Color.Transparent, shape)
        .clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.size(20.dp), icon)
        Text(name, color = if (on) Mo.Pick else Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

/** Chroma Key ka alag parda: dropper + 5 patti; X = Remove background par wapas, ✓ = lagao. */
@Composable
private fun ChromaPanel(
    intensity: Int, sensitivity: Int, reflection: Int, edgeBlur: Int, thickness: Int, rgb: Int?,
    onIntensity: (Int) -> Unit, onSensitivity: (Int) -> Unit, onReflection: (Int) -> Unit, onEdgeBlur: (Int) -> Unit, onThickness: (Int) -> Unit,
    onPick: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val names = s.chromaLabels.split(',')
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            Text(s.chromaKey, Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            SheetMark(false, Modifier, onDone)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(14.dp)
            Box(Modifier.size(56.dp).clip(shape).background(Color(0xFF2B2E31)).border(2.dp, Color(0xFF5FE0C0), shape)
                .clickable(interactionSource = null, indication = null, onClick = onPick), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(26.dp)) { dropperIcon() }
                if (rgb != null) Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFF000000 or rgb.toLong())).border(1.dp, Color.White, RoundedCornerShape(50)))
            }
        }
        Row2(s.intensity, "$intensity", intensity / 100f) { onIntensity((it * 100).roundToInt()) }
        Row2(names.getOrElse(0) { "Sensitivity" }, "$sensitivity", sensitivity / 100f) { onSensitivity((it * 100).roundToInt()) }
        Row2(names.getOrElse(1) { "Reflection" }, "$reflection", reflection / 100f) { onReflection((it * 100).roundToInt()) }
        Row2(names.getOrElse(2) { "Edge Blur" }, "$edgeBlur", edgeBlur / 100f) { onEdgeBlur((it * 100).roundToInt()) }
        Row2(names.getOrElse(3) { "Edge Thickness" }, "$thickness", (thickness + 10) / 20f) { onThickness((it * 20).roundToInt() - 10) }
        Text(names.getOrElse(4) { "" }, Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), color = Color(0xFF6B7075), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun Row2(label: String, shown: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFB5BABE), fontSize = 13.sp); Text(shown, color = Color(0xFFB5BABE), fontSize = 13.sp)
        }
        Bar(value, onChange)
    }
}

/** Patli patti, gol button (0..1). */
@Composable
internal fun Bar(value: Float, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    Canvas(Modifier.fillMaxWidth().height(32.dp).pointerInput(Unit) {
        awaitEachGesture {
            var touch = awaitFirstDown()
            val knob = 9.dp.toPx()
            while (touch.pressed) {
                change(((touch.position.x - knob) / (size.width - 2 * knob)).coerceIn(0f, 1f))
                touch.consume()
                touch = awaitPointerEvent().changes.firstOrNull { it.id == touch.id } ?: break
            }
        }
    }) {
        val knob = 9.dp.toPx(); val y = size.height / 2
        val x = knob + (size.width - 2 * knob) * value.coerceIn(0f, 1f)
        drawLine(Color(0xFF45474B), Offset(knob, y), Offset(size.width - knob, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(knob, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White, knob, Offset(x, y))
    }
}

private fun Modifier.graphicsLayerEffect(effect: RenderEffect?) = graphicsLayer { renderEffect = effect }

@Composable
private fun Choice(name: String, on: Boolean, onClick: () -> Unit, icon: DrawScope.() -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(12.dp)
        Box(Modifier.size(68.dp).clip(shape).background(Color(0xFF3A3C40)).then(if (on) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(24.dp), icon)
        }
        Text(name, color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Pill(name: String, light: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (light) Color.White else Color(0xFF222326)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(name, color = if (light) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

private fun DrawScope.line(a: Float, b: Float, c: Float, d: Float) =
    drawLine(Color.White, Offset(a * size.width, b * size.height), Offset(c * size.width, d * size.height), 2.dp.toPx(), StrokeCap.Round)

private fun DrawScope.cutIcon() {
    line(0f, 0f, .25f, 0f); line(0f, 0f, 0f, .25f); line(1f, 0f, .75f, 0f); line(1f, 0f, 1f, .25f)
    line(0f, 1f, .25f, 1f); line(0f, 1f, 0f, .75f); line(1f, 1f, .75f, 1f); line(1f, 1f, 1f, .75f)
    drawCircle(Color.White, size.width * .14f, Offset(size.width / 2, size.height * .34f), style = Stroke(2.dp.toPx()))
    drawArc(Color.White, 180f, 180f, false, Offset(size.width * .24f, size.height * .58f), androidx.compose.ui.geometry.Size(size.width * .52f, size.height * .4f), style = Stroke(2.dp.toPx()))
}

private fun DrawScope.customIcon() {
    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
    drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Size(size.width * .82f, size.height * .82f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(1.8.dp.toPx(), pathEffect = dash))
    line(.98f, .3f, .55f, .8f); drawCircle(Color.White, size.width * .12f, Offset(size.width * .46f, size.height * .9f))
}

private fun DrawScope.noneIcon() {
    drawCircle(Color.White, size.width * .46f, style = Stroke(2.dp.toPx()))
    line(.18f, .34f, .82f, .66f)
}
