package com.jugnuclip.app.templates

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.showToast
import com.jugnuclip.app.timeline.*
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.screens.BackPill
import com.jugnuclip.app.ui.screens.freeName
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.BeatReel.Style
import kotlin.math.abs
import kotlin.math.roundToInt

private const val NAME = "Beat reel"

/** Pichhli baar ka saaman (app khuli rahe tab tak): "ek aur mel" ke liye dobara chunna aur dekhna na pade. */
private object Last {
    var project: AppProject? = null; var mine: List<Clip> = emptyList(); var seen: Map<String, Casting.Media> = emptyMap()
    var song: Song? = null; var span: Pair<Double, Double> = 0.0 to 0.0; var style: Style? = null; var seed = 0; var format = "9:16"; var made = false
    fun clear() { project = null; mine = emptyList(); seen = emptyMap(); song = null; span = 0.0 to 0.0; style = null; seed = 0; format = "9:16"; made = false }
}
private class Song(val file: String, val name: String, val seconds: Double, val levels: List<Float>) { val beats = Beats.find(levels) }

private fun styleName(s: Style?) = when (s) {
    null -> tr("App chooses", "App चुने", "App chune"); Style.FAST -> tr("Fast", "तेज़", "Tez"); Style.CINEMATIC -> tr("Cinematic", "Cinematic", "Cinematic"); Style.WEDDING -> tr("Wedding", "शादी", "Shaadi")
    Style.TRAVEL -> tr("Travel", "सफ़र", "Safar"); Style.PLAIN -> tr("Simple", "सादा", "Saada") }
private fun styleHint(s: Style?) = when (s) {
    null -> tr("Picked from the speed of the song", "गाने की रफ़्तार देखकर", "Gaane ki raftaar dekhkar"); Style.FAST -> tr("Quick cuts, flashes and zooms on strong beats", "जल्दी-जल्दी कटाव, ज़ोर वाली beat पर flash और zoom", "Jaldi-jaldi kataav, zor wali beat par flash aur zoom")
    Style.CINEMATIC -> tr("Long shots, film colours, soft joins", "लंबे shot, film जैसा रंग, नरम जोड़", "Lambe shot, film jaisa rang, naram jod"); Style.WEDDING -> tr("Warm glow, slow joins, a little sparkle", "गर्म चमक, धीमे जोड़, हल्की झिलमिल", "Garam chamak, dheeme jod, halki jhilmil")
    Style.TRAVEL -> tr("Bright colours and moving joins", "खिले रंग और चलते हुए जोड़", "Khile rang aur chalte hue jod"); Style.PLAIN -> tr("Cuts on the beat, no effects", "सिर्फ़ beat पर कटाव, कोई effect नहीं", "Sirf beat par kataav, koi effect nahi") }
private fun clock(t: Double) = "${(t / 60).toInt()}:${(t % 60).toInt().toString().padStart(2, '0')}"

/** Best Clips → "Gaane par reel": raw video, gaana (shuru aur ant khud chuno), style → beat par kati hui timeline editor me. */
@Composable
internal fun BeatReelScreen(engine: Engine, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var project by remember { mutableStateOf(Last.project) }; var mine by remember { mutableStateOf(Last.mine) }; var song by remember { mutableStateOf(Last.song) }
    var a by remember { mutableStateOf(Last.span.first) }; var b by remember { mutableStateOf(Last.span.second) }; var style by remember { mutableStateOf(Last.style) }; var format by remember { mutableStateOf(Last.format) }
    var songs by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf<Pair<String, Int>?>(null) }; var job by remember { mutableStateOf<Job?>(null) }; var stop by remember { mutableStateOf<(() -> Unit)?>(null) }
    var heard by remember { mutableStateOf(0) }
    fun hush() { stop?.invoke(); stop = null }   // `ears` (taiyar ho raha hissa) alag
    DisposableEffect(Unit) { onDispose { stop?.invoke(); if (project != null) { Last.project = project; Last.mine = mine; Last.song = song; Last.span = a to b; Last.style = style; Last.format = format } } }
    fun run(what: String, work: suspend () -> Unit) { if (busy != null) return; hush(); busy = what to -1
        job = scope.launch { try { work() } catch (e: CancellationException) { throw e } catch (e: Exception) { showToast(e.message.orEmpty().ifEmpty { tr("Something went wrong", "कुछ गड़बड़ हुई", "Kuchh gadbad hui") }) } finally { busy = null } } }
    /** Bina reel bane chhoda: khali project na bache. */
    fun leave() { job?.cancel(); hush(); val p = project; if (p != null && !Last.made) { project = null; Last.clear(); scope.launch { withContext(NonCancellable) { runCatching { engine.deleteProject(p.id, false) } }; onBack() } } else onBack() }
    com.jugnuclip.app.SystemBackHandler(enabled = !songs) { if (busy != null) { job?.cancel(); busy = null } else leave() }
    suspend fun home(): AppProject { project?.let { old -> if (runCatching { engine.myProjects() }.getOrDefault(emptyList()).any { it.id == old.id }) return old; Last.clear(); mine = emptyList(); song = null }
        return engine.createProject(freeName(NAME, engine.myProjects().map { it.name }), NAME).also { project = it } }
    fun addMedia() = run(tr("Copying your files", "आपकी files ला रहा है", "Aapki files la raha hai")) { val p = home(); mine = (mine + importClips(engine, MultiPick.handler?.invoke(mediaFolder(p.path), false).orEmpty())).distinctBy { it.source } }
    suspend fun hold(file: String, name: String, seconds: Double) { busy = tr("Finding the beat", "Beat ढूँढ रहा है", "Beat dhoondh raha hai") to -1
        val s = withContext(Dispatchers.Default) { Song(file, name, seconds, engine.beatLevels(file)) }; if (seconds < BeatReel.LEAST) { showToast(tr("This sound is too short", "यह आवाज़ बहुत छोटी है", "Ye awaaz bahut chhoti hai")); return }
        song = s; val (x, y) = withContext(Dispatchers.Default) { BeatReel.loudest(s.levels, seconds) }; a = x; b = y; heard++ }
    fun fromVideo() { songs = false; run(tr("Taking the sound", "आवाज़ निकाल रहा है", "Awaaz nikal raha hai")) { val p = home(); val dir = p.path.trimEnd('/')
        val path = MultiPick.handler?.invoke("$dir/input/ref", false).orEmpty().firstOrNull() ?: return@run; val long = if (Cutout.isPhoto(path)) null else engine.mediaDuration(path); if (long == null) { showToast(tr("Choose a video, not a photo", "Photo नहीं, video चुनें", "Photo nahi, video chunein")); return@run }
        val title = path.substringAfterLast('/').substringBeforeLast('.'); val file = engine.soundOf(path, 0.0, long, "$dir/input/music", title); engine.dropReference("$dir/input/ref")
        if (file == null) showToast(tr("This video has no sound", "इस video में आवाज़ नहीं है", "Is video me awaaz nahi hai")) else hold(file, title, engine.mediaDuration(file) ?: long) } }
    fun make(seed: Int) = run(tr("Watching your videos", "आपकी video देख रहा है", "Aapki video dekh raha hai")) {
        val p = project ?: return@run; val s = song ?: return@run; val what = busy!!.first; val seen = Last.seen.filterKeys { k -> mine.any { it.source == k } }.toMutableMap()
        mine.forEachIndexed { i, c -> if (c.source !in seen) { fun part(x: Int) { busy = what to (i * 100 + x) / mine.size }; part(0); val photo = Cutout.isPhoto(c.source); val long = if (photo) 0.0 else engine.mediaDuration(c.source) ?: c.duration
            val l = runCatching { engine.look(c.source, if (photo) emptyList() else BeatReel.spans(long), Casting.STEP, 1.5, ::part) }.getOrElse { if (it is CancellationException) throw it; null }; if (l != null && l.frames.isNotEmpty()) seen[c.source] = Casting.Media(c.source, long, l.frames, l.faces) } }
        val media = mine.mapNotNull { seen[it.source] }; Last.seen = seen; media.forEach { Watched.keep(it.source, it) }; if (media.isEmpty()) { showToast(tr("These files could not be read", "ये files पढ़ी नहीं जा सकीं", "Ye files padhi nahi ja sakin")); return@run }
        busy = tr("Cutting on the beat", "Beat पर काट रहा है", "Beat par kaat raha hai") to -1
        val (t, found) = withContext(Dispatchers.Default) { val found = BeatReel.beats(s.levels, a, b); val how = style ?: BeatReel.suggest(found); val pieces = BeatReel.pieces(found, a, b, how); val needs = BeatReel.needs(pieces, media.count { !it.photo }, media.count { it.photo })
            BeatReel.build(pieces, BeatReel.apart(Casting.choose(needs, media)), found, a, how, seed, format, s.file to s.seconds, mine.map { it.source }) to found }
        engine.writeText("${p.path}/reel.json", t.toReel().toJson()); Last.seed = seed; Last.made = true
        showToast(if (found.clear) tr("${t.clips.size} shots cut on the beat", "${t.clips.size} हिस्से beat पर कटे", "${t.clips.size} hisse beat par kate") else tr("No clear beat in this part, so the shots are of equal length", "इस हिस्से में साफ़ beat नहीं मिली, इसलिए बराबर लंबाई के हिस्से बने", "Is hisse me saaf beat nahi mili, isliye barabar lambai ke hisse bane"))
        onOpen(p.path)
    }
    /** Chuna hua hissa bajao: gaana chunte hi, aur sira chhodte hi (`heard` badalne par). Screen wahi rehti hai. */
    var ears by remember { mutableStateOf<Job?>(null) }
    fun play() { val s = song ?: return; hush(); ears?.cancel(); ears = scope.launch { val p = project ?: return@launch; val dir = "${p.path.trimEnd('/')}/input/ref"; engine.dropReference(dir)
        val f = runCatching { engine.soundOf(s.file, a, b - a, dir, "part") }.getOrElse { if (it is CancellationException) throw it; null } ?: return@launch; if (busy == null && !songs) stop = MultiPick.hear?.invoke(f) { stop = null } } }
    fun listen() { if (stop != null) { ears?.cancel(); hush() } else play() }
    LaunchedEffect(heard) { if (heard > 0) { delay(120); snapshotFlow { busy }.first { it == null }; play() } }

    if (songs) return SongList({ songs = false }, null, ::fromVideo) { x -> songs = false; run(tr("Copying the song", "गाना ला रहा है", "Gaana la raha hai")) { val p = home(); val f = MultiPick.takeSong?.invoke(x, "${p.path.trimEnd('/')}/input/music") ?: return@run; hold(f, x.name, engine.mediaDuration(f) ?: x.seconds) } }
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { BackPill(tr("Back", "वापस", "Wapas"), ::leave); Text(tr("Reel on a song", "गाने पर reel", "Gaane par reel"), color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        val w = busy
        if (w != null) { Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) { Text(w.first, color = Brand.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(16.dp))
            if (w.second >= 0) { LinearProgressIndicator({ w.second / 100f }, Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field); Spacer(Modifier.height(8.dp)); Text("${w.second}%", color = Brand.Muted, fontSize = 14.sp) } else LinearProgressIndicator(Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field)
            Spacer(Modifier.height(18.dp)); TextButton({ job?.cancel(); busy = null }) { Text(tr("Stop", "रोकें", "Rokein"), color = Brand.Muted) } }; return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(1, tr("Your videos and photos", "आपकी video और photo", "Aapki video aur photo")) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(72.dp, 96.dp).clip(FieldShape).background(Brand.Field).clickable(onClick = ::addMedia), Alignment.Center) { Text("＋", color = Brand.Accent, fontSize = 28.sp) }
                    for (c in mine) Box(Modifier.size(72.dp, 96.dp).clip(FieldShape)) { Still(engine, c.source, 0.5.takeIf { !Cutout.isPhoto(c.source) } ?: 0.0, Modifier.fillMaxSize())
                        Text("✕", Modifier.align(Alignment.TopEnd).clip(FieldShape).background(Color(0xCC000000)).clickable { mine = mine - c }.padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 13.sp) } }
                if (mine.isEmpty()) Text(tr("Raw videos are fine. The best moments are chosen for you.", "कच्ची video भी चलेगी। सबसे अच्छे पल app चुनेगा।", "Kachchi video bhi chalegi. Sabse achhe pal app chunega."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp) }
            Card(2, tr("Song", "गाना", "Gaana")) { val s = song
                Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Field).clickable { hush(); songs = true }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text("🎵", fontSize = 20.sp)
                    Text(s?.name ?: tr("Choose a song or sound", "गाना या आवाज़ चुनें", "Gaana ya awaaz chunein"), Modifier.weight(1f), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(if (s == null) "›" else tr("Change", "बदलें", "Badlein"), color = Brand.Accent, fontSize = if (s == null) 20.sp else 14.sp) }
                if (s != null) SongPart(s, a, b, stop != null, ::listen, { heard++ }) { x, y -> hush(); a = x; b = y } }
            Card(3, tr("Style", "Style", "Style")) {
                @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { for (x in listOf(null) + Style.entries) Pick(styleName(x), style == x) { style = x } }
                Text(styleHint(style), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Text(tr("Shape", "आकार", "Aakaar"), color = Brand.Ink, fontSize = 14.sp); for (f in listOf("9:16", "1:1", "16:9")) Pick(f, format == f) { format = f } } }
        }
        val missing = if (mine.isEmpty()) tr("Add your videos", "अपनी video जोड़ें", "Apni video jodein") else if (song == null) tr("Choose a song", "गाना चुनें", "Gaana chunein") else null
        Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button3D(true, false, { if (mine.isEmpty()) addMedia() else if (song == null) songs = true else make(if (Last.made) Last.seed + 1 else 0) }) { Text(missing ?: if (Last.made) tr("Make another mix", "दूसरा मेल बनाएँ", "Doosra mel banayein") else tr("Make my reel", "Reel बनाएँ", "Reel banayein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            if (Last.made && missing == null) { Text(tr("Changes you made to the last mix will be replaced.", "पिछले मेल में आपके किए बदलाव हट जाएँगे।", "Pichhle mel me aapke kiye badlaav hat jayenge."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
                TextButton({ hush(); Last.clear(); project = null; mine = emptyList(); song = null; style = null; format = "9:16" }) { Text(tr("Start a new reel", "नई reel शुरू करें", "Nayi reel shuru karein"), color = Brand.Accent) } } }
    }
}

@Composable
private fun Card(n: Int, title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text("$n", Modifier.size(26.dp).clip(RoundedCornerShape(99.dp)).background(Brand.Accent).wrapContentSize(), color = Brand.OnAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(title, color = Brand.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    content() }
@Composable
private fun Pick(name: String, on: Boolean, onClick: () -> Unit) = Text(name, Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Brand.Accent else Brand.Field).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp), color = if (on) Brand.OnAccent else Brand.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

/** Ek hi patti: poora gaana, uspar chuna hua hissa. Peele sire = shuru aur ant (paas ki beat par baithte hain), beech se pakdo to poora hissa khiske; ‹ › se ek-ek beat. */
@Composable
private fun SongPart(s: Song, a: Double, b: Double, playing: Boolean, onListen: () -> Unit, /** Ungli uth gayi: naya hissa tay. */ onSettle: () -> Unit, onChange: (Double, Double) -> Unit) {
    val now by rememberUpdatedState(a to b); val change by rememberUpdatedState(onChange); val settle by rememberUpdatedState(onSettle); val peak = remember(s) { s.levels.maxOrNull()?.coerceAtLeast(1e-4f) ?: 1f }
    fun snap(t: Double) = BeatReel.snap(s.beats, t.coerceIn(0.0, s.seconds))
    fun put(x: Double, y: Double, moved: Int) { val top = minOf(s.seconds, BeatReel.MOST); var p = x.coerceIn(0.0, s.seconds); var q = y.coerceIn(0.0, s.seconds); if (q - p < BeatReel.LEAST) if (moved == 0) p = maxOf(0.0, q - BeatReel.LEAST) else q = minOf(s.seconds, p + BeatReel.LEAST); if (q - p > top) if (moved == 0) p = q - top else q = p + top; change(p, q) }
    fun step(end: Int, by: Int) { val t = if (end == 0) a else b; val to = (if (by < 0) s.beats.lastOrNull { it < t - .05 } else s.beats.firstOrNull { it > t + .05 }) ?: if (by < 0) 0.0 else s.seconds; if (end == 0) put(to, b, 0) else put(a, to, 1); settle() }
    fun loud(from: Double, to: Double): Float { val i = (from / Beats.HOP).toInt().coerceIn(0, s.levels.size); val j = (to / Beats.HOP).toInt().coerceIn(i, s.levels.size); var m = 0f; for (k in i until j) if (s.levels[k] > m) m = s.levels[k]; return kotlin.math.sqrt(m / peak) }
    // dono taraf sire ki jagah: sire hisse ke bahar bante hain, taaki lambe gaane ka chhota hissa bhi dikhe
    Canvas(Modifier.fillMaxWidth().height(76.dp).clip(FieldShape).background(Brand.Field).pointerInput(s) { awaitEachGesture { val d = awaitFirstDown(); val grip = GRIP.dp.toPx(); val wide = size.width - 2 * grip; val per = s.seconds / wide; fun px(t: Double): Float { return grip + (t / per).toFloat() }
        val (p0, q0) = now; val x = d.position.x; val left = abs(x - (px(p0) - grip / 2)); val right = abs(x - (px(q0) + grip / 2)); val inside = x > px(p0) + 6.dp.toPx() && x < px(q0) - 6.dp.toPx()
        val hold = if (inside && minOf(left, right) > grip) 2 else if (minOf(left, right) < 30.dp.toPx()) (if (left < right) 0 else 1) else 2; val long = q0 - p0; var at = if (hold == 1) q0 else p0
        if (hold == 2 && !inside) { at = ((x - grip) * per - long / 2).coerceIn(0.0, s.seconds - long); change(at, at + long) }   // khali jagah dabayi: hissa wahan
        drag(d.id) { c -> c.consume(); at += (c.position.x - c.previousPosition.x) * per
            when (hold) { 0 -> put(snap(at), now.second, 0); 1 -> put(now.first, snap(at), 1); else -> { at = at.coerceIn(0.0, s.seconds - long); change(at, at + long) } } }
        if (hold == 2) { val y = snap(at).coerceAtMost(maxOf(0.0, s.seconds - BeatReel.LEAST)); put(y, snap(y + long), 1) }; settle() } }) {
        val grip = GRIP.dp.toPx(); val wide = size.width - 2 * grip; val per = s.seconds / wide; fun px(t: Double): Float { return grip + (t / per).toFloat() }; val step = 3.dp.toPx(); val n = (wide / step).toInt()
        for (i in 0 until n) { val t = i * step * per; val h = size.height * (.08f + .7f * loud(t, t + step * per)); drawRect(if (t in a..b) Brand.Accent else Brand.Muted.copy(alpha = .4f), Offset(grip + i * step, (size.height - h) / 2), Size(step * .6f, h)) }
        val x = px(a); val y = px(b); drawRect(Brand.Accent.copy(alpha = .14f), Offset(x, 0f), Size(y - x, size.height))
        for (left in listOf(x - grip, y)) { drawRoundRect(Brand.Accent, Offset(left, 0f), Size(grip, size.height), CornerRadius(5.dp.toPx())); drawRect(Brand.OnAccent, Offset(left + grip / 2 - 1.dp.toPx(), size.height * .35f), Size(2.dp.toPx(), size.height * .3f)) } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Stepper(clock(a), { step(0, -1) }, { step(0, 1) }); Text(tr("${(b - a).roundToInt()} s", "${(b - a).roundToInt()} s", "${(b - a).roundToInt()} s"), Modifier.weight(1f).wrapContentWidth(), color = Brand.Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold); Stepper(clock(b), { step(1, -1) }, { step(1, 1) }) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (s.seconds > 20) for (n in listOf(15, 30, 60)) if (n < s.seconds) Pick("$n s", abs(b - a - n) < 1.0) { val x = a.coerceAtMost(maxOf(0.0, s.seconds - n)); put(x, snap(x + n), 1); settle() }
        Spacer(Modifier.weight(1f)); PillButton(if (playing) "■  " + tr("Stop", "रोकें", "Rokein") else "▶  " + tr("Listen", "सुनें", "Sunein"), onListen) }
    Text(tr("Drag the two yellow ends to set the start and the end. Hold the middle to move the whole part.", "दोनों पीले सिरे खींचकर शुरू और अंत चुनें। बीच से पकड़कर पूरा हिस्सा खिसकाएँ।", "Dono peele sire kheenchkar shuru aur ant chunein. Beech se pakadkar poora hissa khiskayein."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
}
private const val GRIP = 16
/** ‹ 0:32 › : ek beat peechhe / aage. */
@Composable
private fun Stepper(text: String, onLess: () -> Unit, onMore: () -> Unit) = Row(Modifier.clip(RoundedCornerShape(99.dp)).background(Brand.Field), verticalAlignment = Alignment.CenterVertically) {
    Text("‹", Modifier.clickable(onClick = onLess).padding(horizontal = 14.dp, vertical = 8.dp), color = Brand.Accent, fontSize = 18.sp); Text(text, color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text("›", Modifier.clickable(onClick = onMore).padding(horizontal = 14.dp, vertical = 8.dp), color = Brand.Accent, fontSize = 18.sp) }
