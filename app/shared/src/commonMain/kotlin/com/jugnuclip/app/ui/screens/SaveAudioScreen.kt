package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.showToast
import com.jugnuclip.app.timeline.MultiPick
import com.jugnuclip.app.ui.components.*
import kotlinx.coroutines.*
import org.droidhubworld.timeline.model.*
import kotlin.math.abs

internal fun saveAudioName() = tr("Save audio from video", "Video से audio निकालें", "Video se audio nikalein")

/** Khichti hui patti ke sire: kam se kam itna hissa. */
internal const val SOUND_LEAST = 1.0
/** Ek sira hilaya: doosre se `SOUND_LEAST` door aur file ke andar. */
internal fun soundEnds(a: Double, b: Double, total: Double, left: Boolean, to: Double): Pair<Double, Double> { val least = minOf(SOUND_LEAST, total)
    return if (left) to.coerceIn(0.0, maxOf(0.0, b - least)) to b else a to to.coerceIn(minOf(total, a + least), total) }

private class Found(val path: String, val name: String, val seconds: Double, val levels: List<Float>)
private fun clock(t: Double) = "${(t / 60).toInt()}:${(t % 60).toInt().toString().padStart(2, '0')}"

/** Smart tools: video chuno, chaho to hissa chuno, suno, aur sirf aawaz phone ke Music me rakho. */
@Composable
internal fun SaveAudioScreen(engine: Engine, onBack: () -> Unit) {
    val scope = rememberCoroutineScope(); val types = remember { listOf("mp3", "aac", "wav").filter(engine::canSaveSound) }
    var got by remember { mutableStateOf<Found?>(null) }; var a by remember { mutableStateOf(0.0) }; var b by remember { mutableStateOf(0.0) }
    var type by remember { mutableStateOf(types.firstOrNull() ?: "wav") }; var name by remember { mutableStateOf("") }; var saved by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<Pair<String, Int>?>(null) }; var job by remember { mutableStateOf<Job?>(null) }
    var ears by remember { mutableStateOf<Job?>(null) }; var stop by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun hush() { ears?.cancel(); ears = null; stop?.invoke(); stop = null }
    // chuni video ki copy bas yahin tak ki hai
    @OptIn(DelicateCoroutinesApi::class) DisposableEffect(Unit) { onDispose { hush(); job?.cancel(); GlobalScope.launch { for (d in listOf(DIR, PART)) runCatching { engine.inputFolder(d, clear = true) } } } }
    fun run(what: String, work: suspend () -> Unit) { if (busy != null) return; hush(); busy = what to -1
        job = scope.launch { try { work() } catch (e: CancellationException) { throw e } catch (e: Exception) { showToast(e.message.orEmpty().ifEmpty { tr("Something went wrong", "कुछ गड़बड़ हुई", "Kuchh gadbad hui") }) } finally { busy = null } } }
    fun pick() = run(tr("Copying the video", "Video ला रहा है", "Video la raha hai")) {
        val dir = engine.inputFolder(DIR, clear = got == null) ?: return@run
        val path = MultiPick.handler?.invoke(dir, false).orEmpty().firstOrNull() ?: return@run
        val long = if (Cutout.isPhoto(path)) null else engine.mediaDuration(path)
        if (long == null || long <= 0) { showToast(tr("Choose a video, not a photo", "Photo नहीं, video चुनें", "Photo nahi, video chunein")); return@run }
        busy = tr("Reading the sound", "आवाज़ पढ़ रहा है", "Aawaz padh raha hai") to -1
        val levels = withContext(Dispatchers.Default) { engine.beatLevels(path) }
        if (levels.isEmpty()) { showToast(tr("This video has no sound", "इस video में आवाज़ नहीं है", "Is video me awaaz nahi hai")); return@run }
        val title = path.substringAfterLast('/').substringBeforeLast('.'); got = Found(path, title, long, levels); a = 0.0; b = long; name = title; saved = false }
    fun listen() { if (stop != null || ears?.isActive == true) return hush(); val g = got ?: return
        ears = scope.launch { val dir = engine.inputFolder(PART, clear = true) ?: return@launch; val f = engine.soundOf(g.path, a, b - a, dir, "part") ?: return@launch; stop = MultiPick.hear?.invoke(f) { stop = null } } }
    fun save() { val g = got ?: return; val what = tr("Saving the audio", "Audio save हो रहा है", "Audio save ho raha hai"); run(what) { busy = what to 0
        if (engine.saveSound(g.path, a, b - a, type, name.ifBlank { g.name }) { busy = what to it }) { saved = true; showToast(tr("Saved in Music / JugnuClip", "Music / JugnuClip में save हुआ", "Music / JugnuClip me save hua")) }
        else showToast(tr("The audio could not be saved", "Audio save नहीं हुआ", "Audio save nahi hua")) } }
    com.jugnuclip.app.SystemBackHandler(enabled = busy != null) { job?.cancel() }

    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { BackPill(tr("Back", "वापस", "Wapas")) { job?.cancel(); onBack() }; Text(saveAudioName(), color = Brand.Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        val w = busy; val g = got
        if (w != null) return@Column Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) { Text(w.first, color = Brand.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(16.dp))
            if (w.second >= 0) { LinearProgressIndicator({ w.second / 100f }, Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field); Spacer(Modifier.height(8.dp)); Text("${w.second}%", color = Brand.Muted, fontSize = 14.sp) } else LinearProgressIndicator(Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field)
            Spacer(Modifier.height(18.dp)); TextButton({ job?.cancel() }) { Text(tr("Stop", "रोकें", "Rokein"), color = Brand.Muted) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Card).clickable(onClick = ::pick).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (g == null) Box(Modifier.size(64.dp).clip(FieldShape).background(Brand.Field), Alignment.Center) { Text("＋", color = Brand.Accent, fontSize = 26.sp) } else com.jugnuclip.app.templates.Still(engine, g.path, minOf(.5, g.seconds / 2), Modifier.size(64.dp).clip(FieldShape))
                Column(Modifier.weight(1f)) { Text(g?.name ?: tr("Choose a video", "Video चुनें", "Video chunein"), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (g == null) tr("Its sound will be saved on your phone", "उसकी आवाज़ phone में save होगी", "Uski aawaz phone me save hogi") else "${clock(g.seconds)} · " + tr("tap to change", "बदलने के लिए छुएँ", "badalne ke liye chhuein"), color = Brand.Muted, fontSize = 13.sp, lineHeight = 18.sp) } }
            if (g != null) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Card).padding(14.dp)) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoundStrip(g, a, b) { x, y -> hush(); a = x; b = y; saved = false }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("${clock(a)} – ${clock(b)}  ·  ${clock(b - a)}", Modifier.weight(1f), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        PillButton(if (stop != null) "■  " + tr("Stop", "रोकें", "Rokein") else "▶  " + tr("Listen", "सुनें", "Sunein"), ::listen) }
                    Text(if (a > 0 || b < g.seconds) tr("Only the yellow part will be saved.", "सिर्फ़ पीला हिस्सा save होगा।", "Sirf peela hissa save hoga.") else tr("The whole sound is chosen. Drag the yellow ends to keep only a part.", "पूरी आवाज़ चुनी हुई है। सिर्फ़ एक हिस्सा रखना हो तो पीले सिरे खींचें।", "Poori aawaz chuni hui hai. Sirf ek hissa rakhna ho to peele sire kheenchein."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 18.sp) } }
                OutlinedTextField(name, { name = it.take(60); saved = false }, Modifier.fillMaxWidth(), label = { Text(tr("File name", "File का नाम", "File ka naam")) }, singleLine = true, shape = FieldShape, colors = fieldColors())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (t in types) { val on = t == type
                    Text(t.uppercase(), Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Brand.Accent else Brand.Field).clickable { type = t; saved = false }.padding(horizontal = 18.dp, vertical = 10.dp), color = if (on) Brand.OnAccent else Brand.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) } }
                Text(when (type) { "mp3" -> tr("Plays everywhere", "हर जगह चलता है", "Har jagah chalta hai"); "aac" -> tr("Small file, best quality (.m4a)", "छोटी file, सबसे अच्छी quality (.m4a)", "Chhoti file, sabse achhi quality (.m4a)"); else -> tr("Large file, for editing", "बड़ी file, editing के लिए", "Badi file, editing ke liye") }, color = Brand.Muted, fontSize = 13.sp)
            } }
        Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { if (saved) Text("✓  " + tr("Saved in Music / JugnuClip", "Music / JugnuClip में save हुआ", "Music / JugnuClip me save hua"), color = Brand.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Button3D(true, false, { if (g == null) pick() else save() }) { Text(if (g == null) tr("Choose a video", "Video चुनें", "Video chunein") else tr("Save audio", "Audio save करें", "Audio save karein"), color = Brand.OnAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold) } }
    }
}

/** Poori aawaz ki patti; peele sire = kahan se kahan tak. */
@Composable
private fun SoundStrip(f: Found, a: Double, b: Double, onChange: (Double, Double) -> Unit) {
    val now by rememberUpdatedState(a to b); val change by rememberUpdatedState(onChange); val top = remember(f) { f.levels.max().coerceAtLeast(1e-4f) }
    Canvas(Modifier.fillMaxWidth().height(72.dp).clip(FieldShape).background(Brand.Field).pointerInput(f) { awaitEachGesture { val d = awaitFirstDown(); val grip = 16.dp.toPx(); val per = f.seconds / (size.width - 2 * grip)
        fun px(t: Double): Double { return grip + t / per }; val left = abs(d.position.x - (px(now.first) - grip / 2)) < abs(d.position.x - (px(now.second) + grip / 2)); var at = if (left) now.first else now.second
        drag(d.id) { c -> c.consume(); at += (c.position.x - c.previousPosition.x) * per; val (x, y) = soundEnds(now.first, now.second, f.seconds, left, at); change(x, y) } } }) {
        val grip = 16.dp.toPx(); val wide = size.width - 2 * grip; val per = f.seconds / wide; val step = 3.dp.toPx(); val n = (wide / step).toInt(); fun px(t: Double): Float { return grip + (t / per).toFloat() }
        for (i in 0 until n) { val t = i * step * per; val p = (i.toLong() * f.levels.size / n).toInt(); val q = ((i + 1L) * f.levels.size / n).toInt().coerceIn(p + 1, maxOf(p + 1, f.levels.size)); var m = 0f; for (k in p until minOf(q, f.levels.size)) m = maxOf(m, f.levels[k])
            val h = size.height * (.08f + .7f * kotlin.math.sqrt(m / top)); drawRect(if (t in a..b) Brand.Accent else Brand.Muted.copy(alpha = .4f), Offset(grip + i * step, (size.height - h) / 2), Size(step * .6f, h)) }
        val x = px(a); val y = px(b); drawRect(Brand.Accent.copy(alpha = .12f), Offset(x, 0f), Size(y - x, size.height))
        for (l in listOf(x - grip, y)) { drawRoundRect(Brand.Accent, Offset(l, 0f), Size(grip, size.height), CornerRadius(5.dp.toPx())); drawRect(Brand.OnAccent, Offset(l + grip / 2 - 1.dp.toPx(), size.height * .35f), Size(2.dp.toPx(), size.height * .3f)) } }
}
private const val DIR = "save-audio"
private const val PART = "save-audio-part"
