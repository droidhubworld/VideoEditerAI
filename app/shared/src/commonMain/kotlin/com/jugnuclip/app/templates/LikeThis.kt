package com.jugnuclip.app.templates

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.showToast
import com.jugnuclip.app.timeline.*
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.components.OutlinedTextField
import com.jugnuclip.app.ui.screens.BackPill
import com.jugnuclip.app.ui.screens.DarkWindow
import com.jugnuclip.app.ui.screens.freeName
import kotlinx.coroutines.*
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.droidhubworld.timeline.host.PhoneSong
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.Blueprint.Join
import org.droidhubworld.timeline.model.Blueprint.Move
import org.droidhubworld.timeline.model.Blueprint.Person
import org.droidhubworld.timeline.ui.mobile.findIdeas
import org.droidhubworld.timeline.ui.mobile.ideaName
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

private fun sec(v: Double) = "${(v * 10).roundToInt() / 10.0} s"
/** Ek baar me reference ka itna hi hissa. */
private const val MOST = 90.0
/** Isse chhota tukda timeline me nahi. */
private const val SHORTEST = .3
private const val NAME = "Like this"

/** Is hisse ko kaise shoot karein; ek line me ek baat. */
internal fun shootTips(n: Casting.Need): List<String> = listOfNotNull(
    when (n.shot.person) {
        Person.CLOSE -> tr("Close-up: the face fills the screen", "पास से: चेहरा पर्दा भर दे", "Paas se: chehra parda bhar de")
        Person.MID -> tr("Waist up: stand about two steps away", "कमर से ऊपर: दो क़दम दूर से", "Kamar se upar: do kadam door se")
        Person.FAR -> tr("Whole body: step back, leave space above the head", "पूरा शरीर: दूर से, सिर के ऊपर जगह छोड़ें", "Poora shareer: door se, sir ke upar jagah chhodein")
        Person.NONE -> tr("Match what the picture shows", "तस्वीर में जो है, वैसी ही जगह या चीज़", "Tasveer me jo hai, waisi hi jagah ya cheez")
    },
    if (n.photo) tr("Hold the phone upright and steady", "फ़ोन सीधा और स्थिर पकड़ें", "Phone seedha aur sthir pakdein") else when (n.shot.move) {
        Move.STILL -> tr("Keep the phone still; let the subject move", "फ़ोन स्थिर रखें, सामने वाला हिले", "Phone sthir rakhein, saamne wala hile")
        Move.RIGHT -> tr("Turn slowly from left to right", "धीरे-धीरे बाएँ से दाएँ घुमाएँ", "Dheere-dheere baayein se daayein ghumayein")
        Move.LEFT -> tr("Turn slowly from right to left", "धीरे-धीरे दाएँ से बाएँ घुमाएँ", "Dheere-dheere daayein se baayein ghumayein")
        Move.UP -> tr("Tilt slowly from bottom to top", "धीरे-धीरे नीचे से ऊपर ले जाएँ", "Dheere-dheere neeche se upar le jayein")
        Move.DOWN -> tr("Tilt slowly from top to bottom", "धीरे-धीरे ऊपर से नीचे लाएँ", "Dheere-dheere upar se neeche layein")
        Move.IN -> tr("Walk slowly towards the subject", "धीरे-धीरे पास जाएँ", "Dheere-dheere paas jayein")
        Move.OUT -> tr("Walk slowly backwards", "धीरे-धीरे पीछे हटें", "Dheere-dheere peechhe hatein")
        Move.SHAKY -> tr("Move with the action; some shake is fine", "साथ-साथ चलते हुए; थोड़ा हिलना ठीक है", "Saath-saath chalte hue; thoda hilna theek hai")
    },
    if (n.shot.light < 60) tr("Dark look: evening or low light", "गहरा रूप: शाम या कम रोशनी में", "Gehra roop: shaam ya kam roshni me") else if (n.shot.light > 165) tr("Bright look: open daylight", "उजला रूप: खुली दिन की रोशनी में", "Ujla roop: khuli din ki roshni me") else tr("Light from the front or side, not behind", "रोशनी सामने या बग़ल से, पीछे से नहीं", "Roshni saamne ya bagal se, peechhe se nahi"),
    if (n.shot.seconds < .8) tr("A flash of a moment: show one clear thing", "पल भर का हिस्सा: एक ही चीज़ साफ़ दिखाएँ", "Pal bhar ka hissa: ek hi cheez saaf dikhayein") else null,
    if (n.photo) null else tr("Record ${sec(n.shot.seconds + 2)} or more; the best part is chosen", "${sec(n.shot.seconds + 2)} या ज़्यादा रिकॉर्ड करें, सबसे अच्छा हिस्सा app चुनेगा", "${sec(n.shot.seconds + 2)} ya zyada record karein, sabse achha hissa app chunega"))

/** Jo nahi mila (ya doosre naam se mila), maalik ke log ke liye. */
private class Gap(val kind: String, val name: String, val ours: String, val at: Double)
/** Screen band hone par bhi log pahunch jaye. */
private val reports = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private class Seen(val needs: List<Casting.Need>, /** Har hisse ka drishya number. */ val scenes: List<Int>, val shape: Double)

@Composable
private fun Still(engine: Engine, path: String, at: Double, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, path, at) { value = runCatching { val b = engine.frameAt(path, at); withContext(Dispatchers.Default) { b.decodeToImageBitmap() } }.getOrNull() }
    Box(modifier.background(Color.Black)) { image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
}

/** Home → "Video dekhkar banao": reference reel → kya chahiye aur kaise shoot karein → utni cheezein aur gaana → bana hua project editor me. */
@Composable
internal fun LikeThis(engine: Engine, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scope = rememberCoroutineScope(); val labels = editorLabels(LocalStrings.current)
    var project by remember { mutableStateOf<AppProject?>(null) }; var ref by remember { mutableStateOf<String?>(null) }; var length by remember { mutableStateOf(0.0) }; var span by remember { mutableStateOf(0f..0f) }
    var seen by remember { mutableStateOf<Seen?>(null) }; var needs by remember { mutableStateOf<List<Casting.Need>>(emptyList()) }; var filling by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf<List<Clip>>(emptyList()) }; var song by remember { mutableStateOf<PhoneSong?>(null) }; var songs by remember { mutableStateOf(false) }
    var gaps by remember { mutableStateOf<List<Gap>>(emptyList()) }; var took by remember { mutableStateOf(0L) }; var sent by remember { mutableStateOf(false) }; var naming by remember { mutableStateOf(-1) }
    var busy by remember { mutableStateOf<Pair<String, Int>?>(null) }; var job by remember { mutableStateOf<Job?>(null) }
    fun run(what: String, work: suspend () -> Unit) { if (busy != null) return; busy = what to -1
        job = scope.launch { try { work() } catch (e: CancellationException) { throw e } catch (e: Exception) { showToast(e.message.orEmpty().ifEmpty { tr("Something went wrong", "कुछ गड़बड़ हुई", "Kuchh gadbad hui") }) } finally { busy = null } } }
    fun leave() { job?.cancel(); scope.launch { withContext(NonCancellable) { project?.let { runCatching { engine.deleteProject(it.id, false) } } }; onBack() } }
    var leftMidway: () -> Unit = {}
    fun back() { when { busy != null -> { job?.cancel(); busy = null }; filling -> filling = false; seen != null -> { leftMidway(); seen = null; needs = emptyList() }; else -> leave() } }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = ::back)

    fun pickReference() = run(tr("Copying the video", "Video ला रहा है", "Video la raha hai")) {
        // pichhli baar beech me band hua to wahi khali project (reel abhi bani nahi)
        val all = engine.myProjects(); val left = all.firstOrNull { it.name.startsWith(NAME) && runCatching { engine.readText("${it.path}/reel.json") }.isFailure }
        val p = project ?: (left ?: engine.createProject(freeName(NAME, all.map { it.name }), NAME)).also { project = it }
        engine.dropReference(p.path.trimEnd('/') + "/input/ref"); ref = null; seen = null
        val path = MultiPick.handler?.invoke(p.path.trimEnd('/') + "/input/ref", false).orEmpty().firstOrNull() ?: return@run
        val long = if (Cutout.isPhoto(path)) null else engine.mediaDuration(path); if (long == null || long < 1) { showToast(tr("Choose a video, not a photo", "Photo नहीं, video चुनें", "Photo nahi, video chunein")); return@run }
        ref = path; length = long; span = 0f..minOf(long, MOST).toFloat(); seen = null
    }
    fun look() = run(tr("Watching the video", "Video देख रहा है", "Video dekh raha hai")) {
        val path = ref ?: return@run; val from = span.start.toDouble(); val long = (span.endInclusive - span.start).toDouble(); val what = busy!!.first
        val began = kotlin.time.TimeSource.Monotonic.markNow(); gaps = emptyList()
        val look = engine.look(path, listOf(from to long), 1.0 / Blueprint.FPS, .5) { p -> busy = what to p }
        val list = withContext(Dispatchers.Default) { Blueprint.read(look.frames, SHORTEST).map { s -> s.copy(start = s.start + from, person = Blueprint.person(look.faces.filter { it.first >= s.start + from - .1 && it.first < s.end + from + .1 }.maxOfOrNull { it.second } ?: 0.0)) } }
        if (list.isEmpty()) { showToast(tr("No shots found in this part", "इस हिस्से में कुछ नहीं मिला", "Is hisse me kuchh nahi mila")); return@run }
        val scenes = Casting.scenes(list.map { s -> look.frames.minByOrNull { kotlin.math.abs(it.t - s.middle) } }); val shape = runCatching { engine.frameAt(path, from).decodeToImageBitmap().let { it.width.toDouble() / it.height } }.getOrDefault(9 / 16.0)
        sent = false; took = began.elapsedNow().inWholeMilliseconds; needs = list.map { Casting.Need(it) }; seen = Seen(needs, scenes, shape)
    }
    /** (video, photo) kitni alag-alag cheezein chahiye. */
    val want = seen?.scenes.orEmpty().let { sc -> val first = needs.indices.groupBy { sc.getOrElse(it) { -1 - it } }.values.map { l -> l.any { !needs[it].photo } }; first.count { it } to first.count { !it } }
    val have = mine.count { !Cutout.isPhoto(it.source) } to mine.count { Cutout.isPhoto(it.source) }
    /** Maalik ke log me: sirf ank aur option ke naam. */
    fun report(made: Boolean, timing: Casting.Timing? = null) { val list = needs; val extra = gaps; if (list.isEmpty() || sent) return; sent = true; val en = org.droidhubworld.timeline.host.EditorLabels()
        fun num(v: Double) = JsonPrimitive((v * 100).roundToInt() / 100.0)
        val unknown = list.flatMap { n -> listOfNotNull(if (n.shot.join == Join.OTHER) "transition" else null, if (n.shot.recolour) "colour change inside a shot" else null, if (n.shot.flashes > 3) "many flashes" else null).map { Gap("unknown", it, "", n.shot.start) } }
        val body = buildJsonObject { put("ms", JsonPrimitive(took)); put("seconds", num(list.sumOf { it.shot.seconds })); put("made", JsonPrimitive(made)); put("cuts", JsonPrimitive(timing?.cuts ?: 0)); put("onBeat", JsonPrimitive(timing?.onBeat ?: 0))
            put("shots", JsonArray(list.map { n -> buildJsonObject { put("at", num(n.shot.start)); put("len", num(n.shot.seconds)); put("photo", JsonPrimitive(n.photo)); put("move", JsonPrimitive(n.shot.move.name)); put("join", JsonPrimitive(n.shot.join.name)); put("person", JsonPrimitive(n.shot.person.name)); put("ideas", JsonArray(n.ideas.map { JsonPrimitive(en.ideaName(it).second.replace('\n', ' ')) })) } }))
            put("gaps", JsonArray((unknown + extra).map { g -> buildJsonObject { put("kind", JsonPrimitive(g.kind)); put("name", JsonPrimitive(g.name)); put("ours", JsonPrimitive(g.ours)); put("at", num(g.at)) } })) }
        reports.launch { runCatching { engine.lookReport(body) } } }
    fun make() = run(tr("Choosing your best shots", "आपके सबसे अच्छे हिस्से चुन रहा है", "Aapke sabse achhe hisse chun raha hai")) {
        val p = project ?: return@run; val what = busy!!.first; val media = ArrayList<Casting.Media>()
        mine.forEachIndexed { i, c -> fun part(x: Int) { busy = what to (i * 100 + x) / mine.size }; part(0); val photo = Cutout.isPhoto(c.source); val long = if (photo) 0.0 else engine.mediaDuration(c.source) ?: c.duration
            val l = runCatching { engine.look(c.source, if (photo) emptyList() else Casting.spans(long), Casting.STEP, 1.5, ::part) }.getOrElse { if (it is CancellationException) throw it; null }
            if (l != null && l.frames.isNotEmpty()) media += Casting.Media(c.source, long, l.frames, l.faces) }
        if (media.isEmpty()) { showToast(tr("These files could not be read", "ये files पढ़ी नहीं जा सकीं", "Ye files padhi nahi ja sakin")); return@run }
        val tune = song?.let { s -> MultiPick.takeSong?.invoke(s, p.path.trimEnd('/') + "/input/music")?.let { it to (engine.mediaDuration(it) ?: s.seconds) } }
        busy = tr("Placing it on the timeline", "Timeline पर लगा रहा है", "Timeline par laga raha hai") to -1
        val beats = tune?.let { runCatching { withContext(Dispatchers.Default) { Beats.find(engine.beatLevels(it.first)) } }.getOrElse { e -> if (e is CancellationException) throw e; emptyList() } }.orEmpty()
        val (t, timing) = withContext(Dispatchers.Default) { val picks = Casting.choose(needs, media, seen?.scenes ?: needs.indices.toList()); val timing = Casting.onBeats(needs.map { it.shot.seconds }, beats, tune?.second ?: 0.0); Casting.build(needs, picks, timing, Casting.format(seen?.shape ?: .56), tune) to timing }
        engine.writeText("${p.path}/reel.json", t.toReel().toJson()); engine.dropReference(p.path.trimEnd('/') + "/input/ref"); report(true, timing)
        if (tune != null) showToast(if (timing.onBeat > 0) tr("${timing.onBeat} of ${timing.cuts} cuts are on the beat", "${timing.cuts} में से ${timing.onBeat} कटाव beat पर हैं", "${timing.cuts} me se ${timing.onBeat} kataav beat par hain") else tr("No clear beat, so the song plays in the background", "साफ़ beat नहीं मिली, गाना पीछे चलेगा", "Saaf beat nahi mili, gaana peechhe chalega"))
        onOpen(p.path)
    }

    // ek baar chalane par ek hi log: bani to `make` me, warna screen chhodte waqt
    leftMidway = { report(false) }
    val leaving by rememberUpdatedState { report(false) }; DisposableEffect(Unit) { onDispose { leaving() } }
    if (naming in needs.indices) NameDialog(labels, { naming = -1 }, onNone = { q -> gaps = gaps + Gap("missing", q, "", needs[naming].shot.start); naming = -1; showToast(tr("Noted. It is not in the app yet.", "लिख लिया। यह अभी app में नहीं है।", "Likh liya. Ye abhi app me nahi hai.")) }) { q, idea ->
        val name = org.droidhubworld.timeline.host.EditorLabels().ideaName(idea).second.replace('\n', ' '); if (!name.contains(q, true)) gaps = gaps + Gap("alias", q, name, needs[naming].shot.start)
        needs = needs.toMutableList().also { l -> l[naming] = l[naming].let { n -> n.copy(ideas = n.ideas.filter { it.kind != idea.kind && !(it.kind in LOOKS && idea.kind in LOOKS) } + idea) } }; naming = -1 }
    if (songs) return SongList({ songs = false }) { song = it; songs = false }
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), ::back)
            Text(if (filling) tr("Your photos and videos", "आपकी photo और video", "Aapki photo aur video") else if (seen != null) tr("What you need", "क्या चाहिए", "Kya chahiye") else tr("Make one like this", "Video देखकर वैसा बनाओ", "Video dekhkar waisa banao"), color = Brand.Ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        }
        val b = busy
        when {
            b != null -> Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(b.first, color = Brand.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(16.dp))
                if (b.second >= 0) { LinearProgressIndicator({ b.second / 100f }, Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field); Spacer(Modifier.height(8.dp)); Text("${b.second}%", color = Brand.Muted, fontSize = 14.sp) } else LinearProgressIndicator(Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field)
                Spacer(Modifier.height(18.dp)); TextButton({ job?.cancel(); busy = null }) { Text(tr("Stop", "रोकें", "Rokein"), color = Brand.Muted) }
            }
            filling -> Fill(engine, want, have, mine, { mine = it }, song, { song = null }, { songs = true }, needs.size, Modifier.weight(1f), onAdd = { run(tr("Copying your files", "आपकी files ला रहा है", "Aapki files la raha hai")) { val p = project ?: return@run; mine = (mine + importClips(engine, MultiPick.handler?.invoke(mediaFolder(p.path), false).orEmpty())).distinctBy { it.source } } }, onMake = ::make)
            seen != null -> {
                val list = listOfNotNull(want.first.takeIf { it > 0 }?.let { "$it video" }, want.second.takeIf { it > 0 }?.let { "$it photo" }).joinToString(" + "); val long = sec(needs.sumOf { it.shot.seconds })
                Text(tr("${needs.size} shots, $long. You need: $list", "${needs.size} हिस्से, $long। चाहिए: $list", "${needs.size} hisse, $long. Chahiye: $list"), color = Brand.Accent, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(needs) { i, n -> val again = seen!!.scenes.let { sc -> sc.indexOf(sc[i]).takeIf { it < i } }
                        ShotCard(engine, ref!!, i, n, again, labels, { naming = i }) { needs = needs.toMutableList().also { l -> l[i] = it } } }
                    item { Text(tr("Text styles, stickers and special effects in the video are not recognised. Add those in the editor.", "Video के text, sticker और ख़ास effect पहचाने नहीं जाते। उन्हें editor में जोड़ें।", "Video ke text, sticker aur khaas effect pehchane nahi jate. Unhe editor me jodein."), Modifier.padding(vertical = 8.dp), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp) }
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, { filling = true }) { Text(tr("Create video", "Video बनाएँ", "Video banayein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
            ref != null -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { for (at in listOf(span.start, span.endInclusive - .2f)) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Still(engine, ref!!, (at * 2).roundToInt() / 2.0, Modifier.fillMaxWidth().aspectRatio(.62f).clip(FieldShape)); Text(sec(at.toDouble().coerceAtLeast(0.0)), Modifier.padding(top = 6.dp), color = Brand.Muted, fontSize = 13.sp) } }
                    Text(tr("Which part should it copy?", "कौन सा हिस्सा देखना है?", "Kaun sa hissa dekhna hai?"), color = Brand.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    RangeSlider(span, { r -> var a = r.start; var z = r.endInclusive; if (z - a > MOST) if (a != span.start) z = a + MOST.toFloat() else a = z - MOST.toFloat(); if (z - a >= 1f) span = a..z }, valueRange = 0f..length.toFloat(), colors = SliderDefaults.colors(thumbColor = Brand.Accent, activeTrackColor = Brand.Accent, inactiveTrackColor = Brand.Field))
                    Text("${sec(span.start.toDouble())} – ${sec(span.endInclusive.toDouble())}", color = Brand.Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("Is it a tutorial? Choose only the part that shows the finished video, not the app screen.", "Tutorial है? तो सिर्फ़ वह हिस्सा चुनें जहाँ बना हुआ video दिखता है, app की screen नहीं।", "Tutorial hai? To sirf wo hissa chunein jahan bana hua video dikhta hai, app ki screen nahi."), color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp)
                    PillButton(tr("Choose another video", "दूसरा video चुनें", "Doosra video chunein"), ::pickReference)
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, ::look) { Text(tr("See what it needs", "देखें क्या चाहिए", "Dekhein kya chahiye"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
            else -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    listOf(tr("Choose a reel you like", "अपनी पसंद की reel चुनें", "Apni pasand ki reel chunein") to tr("Any finished video saved on this phone.", "इस phone में रखा कोई भी बना हुआ video।", "Is phone me rakha koi bhi bana hua video."),
                        tr("See what to shoot", "देखें क्या शूट करना है", "Dekhein kya shoot karna hai") to tr("Every shot with its length, camera move and tips.", "हर हिस्से की लंबाई, camera की चाल और tips।", "Har hisse ki lambai, camera ki chaal aur tips."),
                        tr("Give your photos, videos and a song", "अपनी photo, video और गाना दें", "Apni photo, video aur gaana dein") to tr("Give extra if you like: the best moments are chosen, and cuts follow the beat.", "ज़्यादा भी दे सकते हैं: सबसे अच्छे पल चुने जाएँगे और कटाव beat पर बैठेंगे।", "Zyada bhi de sakte hain: sabse achhe pal chune jayenge aur kataav beat par baithenge."),
                        tr("It opens in the editor", "Editor में बना हुआ खुलेगा", "Editor me bana hua khulega") to tr("Change anything before you export.", "Export से पहले कुछ भी बदलें।", "Export se pehle kuchh bhi badlein.")).forEachIndexed { i, (a, c) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Box(Modifier.size(34.dp).clip(RoundedCornerShape(99.dp)).background(Brand.Accent), Alignment.Center) { Text("${i + 1}", color = Brand.OnAccent, fontWeight = FontWeight.Bold) }
                            Column(Modifier.weight(1f)) { Text(a, color = Brand.Ink, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold); Text(c, color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp) } } }
                    Text(tr("Your videos stay on this phone. The song and pictures of the reel are not copied into your video.", "आपके video इसी phone पर रहते हैं। उस reel का गाना और तस्वीरें आपके video में नहीं आतीं।", "Aapke video isi phone par rehte hain. Us reel ka gaana aur tasveerein aapke video me nahi aatin."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, ::pickReference) { Text(tr("Choose the reel", "Reel चुनें", "Reel chunein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
        }
    }
}

/** Ek hissa: tasveer, lambai, photo ya video, shoot kaise, aur app ka kaun sa option lagega (dabakar hatao). */
@Composable
private fun ShotCard(engine: Engine, ref: String, i: Int, n: Casting.Need, again: Int?, labels: org.droidhubworld.timeline.host.EditorLabels, onName: () -> Unit, onChange: (Casting.Need) -> Unit) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Card).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(92.dp).aspectRatio(.6f).clip(FieldShape)) { Still(engine, ref, n.shot.middle, Modifier.fillMaxSize()); Text("${i + 1}", Modifier.align(Alignment.TopStart).padding(5.dp).clip(FieldShape).background(Color(0xCC000000)).padding(horizontal = 8.dp, vertical = 1.dp), color = Color.White, fontSize = 13.sp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((photo, name) in listOf(false to tr("Video", "Video", "Video"), true to tr("Photo", "Photo", "Photo"))) { val on = n.photo == photo
                    Text(name, Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Brand.Accent else Brand.Field).clickable { if (!on) onChange(n.copy(photo = photo, ideas = Ideas.of(n.shot.copy(photo = photo)))) }.padding(horizontal = 12.dp, vertical = 7.dp), color = if (on) Brand.OnAccent else Brand.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.weight(1f)); Text(sec(n.shot.seconds), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (again != null) Text(tr("Same scene as shot ${again + 1}: nothing new to shoot", "हिस्सा ${again + 1} वाला ही दृश्य: अलग से शूट नहीं करना", "Hissa ${again + 1} wala hi drishya: alag se shoot nahi karna"), color = Brand.Good, fontSize = 13.sp, lineHeight = 19.sp)
            else for (tip in shootTips(n)) Text("•  $tip", color = Brand.Ink, fontSize = 13.5.sp, lineHeight = 19.sp)
            if (n.shot.join == Join.OTHER && again == null) Text(tr("A special transition starts this shot. Its name is not clear; add one below.", "यह हिस्सा किसी ख़ास transition से शुरू होता है। नाम साफ़ नहीं, नीचे से जोड़ें।", "Ye hissa kisi khaas transition se shuru hota hai. Naam saaf nahi, neeche se jodein."), color = Brand.AccentDeep, fontSize = 13.sp, lineHeight = 19.sp)
            val all = (remember(n.shot, n.photo) { Ideas.of(n.shot.copy(photo = n.photo)) } + n.ideas).distinct()
            @OptIn(ExperimentalLayoutApi::class) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { for (x in all) { val on = x in n.ideas; val (place, name) = labels.ideaName(x)
                Text((if (on) "✓ " else "＋ ") + "$place: ${name.replace('\n', ' ')}", Modifier.clip(FieldShape).border(1.dp, if (on) Brand.Accent else Brand.Line, FieldShape).clickable { onChange(n.copy(ideas = if (on) n.ideas - x else n.ideas + x)) }.padding(horizontal = 10.dp, vertical = 7.dp), color = if (on) Brand.Accent else Brand.Muted, fontSize = 12.5.sp) }
                Text("＋ " + tr("Effect or animation", "Effect या animation", "Effect ya animation"), Modifier.clip(FieldShape).background(Brand.Field).clickable(onClick = onName).padding(horizontal = 10.dp, vertical = 7.dp), color = Brand.Ink, fontSize = 12.5.sp) }
        }
    }

private val LOOKS = setOf(Ideas.Kind.MOTION, Ideas.Kind.EFFECT)   // clip par inme se ek hi

/** Reference me jo effect / animation dikhe uska naam (kisi bhi app ka) likho: apna milta-julta option; na mile to maalik ke log me. */
@Composable
private fun NameDialog(labels: org.droidhubworld.timeline.host.EditorLabels, onClose: () -> Unit, onNone: (String) -> Unit, onPick: (String, Ideas.Idea) -> Unit) {
    var q by remember { mutableStateOf("") }; val found by produceState<List<Ideas.Idea>?>(null, q) { value = null; delay(250); value = withContext(Dispatchers.Default) { labels.findIdeas(q) } }
    DarkWindow(tr("Effect or animation", "Effect या animation", "Effect ya animation"), onClose) {
        Text(tr("Write the name you saw, even from another app.", "जो नाम दिखा वही लिखें, किसी और app का भी चलेगा।", "Jo naam dikha wahi likhein, kisi aur app ka bhi chalega."), color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp)
        OutlinedTextField(q, { q = it.take(40) }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(), placeholder = { Text("glitch, whip, zoom…") })
        Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { for (x in found.orEmpty()) { val (place, name) = labels.ideaName(x)
            Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Field).clickable { onPick(q.trim(), x) }.padding(12.dp)) { Text(name.replace('\n', ' '), Modifier.weight(1f), color = Brand.Ink, fontSize = 15.sp); Text(place, color = Brand.Muted, fontSize = 13.sp) } } }
        if (q.trim().length > 1 && found?.isEmpty() == true) { Text(tr("Nothing by that name in the app.", "इस नाम का कुछ app में नहीं मिला।", "Is naam ka kuchh app me nahi mila."), color = Brand.Ink, fontSize = 14.sp); PillButton(tr("Note it as missing", "इसे \"नहीं है\" में लिखें", "Ise \"nahi hai\" me likhein"), { onNone(q.trim()) }, filled = true) }
    }
}

/** Ginti poori hone par hi "Editor me kholein". */
@Composable
private fun Fill(engine: Engine, want: Pair<Int, Int>, have: Pair<Int, Int>, mine: List<Clip>, onMine: (List<Clip>) -> Unit, song: PhoneSong?, onNoSong: () -> Unit, onSong: () -> Unit, shots: Int, modifier: Modifier, onAdd: () -> Unit, onMake: () -> Unit) {
    val ready = have.first >= want.first && have.second >= want.second && mine.isNotEmpty()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for ((name, h, w) in listOf(Triple("Video", have.first, want.first), Triple("Photo", have.second, want.second))) if (w > 0 || h > 0) { val ok = h >= w
            Column(Modifier.weight(1f).clip(FieldShape).background(Brand.Card).padding(14.dp)) { Text(if (w == 0) "$h" else "$h / $w" + if (ok) "  ✓" else "", color = if (ok) Brand.Good else Brand.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(if (w == 0) tr("$name, extra", "$name, अतिरिक्त", "$name, extra") else name, color = Brand.Muted, fontSize = 14.sp) } } }
        Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Card).clickable(onClick = onSong).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text("🎵", fontSize = 20.sp)
            Column(Modifier.weight(1f)) { Text(song?.name ?: tr("Add a song", "गाना जोड़ें", "Gaana jodein"), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr("Any song works. If it has a clear beat, the cuts land on it.", "कोई भी गाना चलेगा। Beat साफ़ हो तो कटाव उसी पर बैठेंगे।", "Koi bhi gaana chalega. Beat saaf ho to kataav usi par baithenge."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp) }
            if (song != null) Text("✕", Modifier.clip(FieldShape).clickable(onClick = onNoSong).padding(10.dp), color = Brand.Muted) }
        @OptIn(ExperimentalLayoutApi::class) Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(84.dp, 112.dp).clip(FieldShape).background(Brand.Field).clickable(onClick = onAdd), Alignment.Center) { Text("＋", color = Brand.Accent, fontSize = 30.sp) }
                for (c in mine) Box(Modifier.size(84.dp, 112.dp).clip(FieldShape)) { Still(engine, c.source, 0.5.takeIf { !Cutout.isPhoto(c.source) } ?: 0.0, Modifier.fillMaxSize())
                    if (!Cutout.isPhoto(c.source)) Text(sec(c.duration), Modifier.align(Alignment.BottomStart).padding(4.dp).clip(FieldShape).background(Color(0xCC000000)).padding(horizontal = 6.dp), color = Color.White, fontSize = 11.sp)
                    Text("✕", Modifier.align(Alignment.TopEnd).clip(FieldShape).background(Color(0xCC000000)).clickable { onMine(mine - c) }.padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 13.sp) } }
            Text(tr("Give extra if you like. The best moments that fit each of the $shots shots are chosen.", "ज़्यादा भी दे सकते हैं। $shots हिस्सों में से हर एक के लिए सबसे सही पल चुना जाएगा।", "Zyada bhi de sakte hain. $shots hisson me se har ek ke liye sabse sahi pal chuna jayega."), color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp)
        }
        val left = listOfNotNull((want.first - have.first).takeIf { it > 0 }?.let { "$it video" }, (want.second - have.second).takeIf { it > 0 }?.let { "$it photo" }).joinToString(" + ")
        Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, { if (ready) onMake() else onAdd() }) { Text(if (ready) tr("Open in editor", "Editor में खोलें", "Editor me kholein") else tr("Add $left", "$left और चुनें", "$left aur chunein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
    }
}

/** Phone ke gaane; pehli baar ijazat maangi jati hai. */
@Composable
private fun SongList(onBack: () -> Unit, onPick: (PhoneSong) -> Unit) {
    var all by remember { mutableStateOf<List<PhoneSong>?>(null) }; var asked by remember { mutableStateOf(false) }; var find by remember { mutableStateOf("") }; val scope = rememberCoroutineScope(); var playing by remember { mutableStateOf<String?>(null) }; var stop by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(Unit) { all = MultiPick.songs?.invoke(true); asked = true }; DisposableEffect(Unit) { onDispose { stop?.invoke() } }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { BackPill(tr("Back", "वापस", "Wapas"), onBack); Text(tr("Choose a song", "गाना चुनें", "Gaana chunein"), color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        val list = all
        if (list == null) { if (asked) { Text(tr("Allow access to music on this phone to choose a song.", "गाना चुनने के लिए phone के music की इजाज़त दें।", "Gaana chunne ke liye phone ke music ki ijazat dein."), color = Brand.Muted, fontSize = 15.sp, lineHeight = 22.sp); PillButton(tr("Allow", "इजाज़त दें", "Ijazat dein"), { scope.launch { all = MultiPick.songs?.invoke(true) } }, filled = true) } }
        else if (list.isEmpty()) Text(tr("No songs found on this phone. You can add music later in the editor.", "इस phone में कोई गाना नहीं मिला। बाद में editor में भी जोड़ सकते हैं।", "Is phone me koi gaana nahi mila. Baad me editor me bhi jod sakte hain."), color = Brand.Muted, fontSize = 15.sp, lineHeight = 22.sp)
        else {
            if (list.size > 8) OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(), placeholder = { Text(tr("Search", "खोजें", "Khojein")) })
            LazyColumn(Modifier.weight(1f)) { items(list.filter { it.name.contains(find.trim(), true) }, key = { it.id }) { x ->
                Row(Modifier.fillMaxWidth().clickable { stop?.invoke(); onPick(x) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val on = playing == x.id
                    Text(if (on) "❚❚" else "▶", Modifier.size(42.dp).clip(RoundedCornerShape(99.dp)).background(Brand.Field).clickable { stop?.invoke(); stop = null; if (on) playing = null else { playing = x.id; stop = MultiPick.hear?.invoke(x.id) { playing = null } } }.wrapContentSize(), color = Brand.Accent, fontSize = 13.sp)
                    Column(Modifier.weight(1f)) { Text(x.name, color = Brand.Ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${(x.seconds / 60).toInt()}:${(x.seconds % 60).toInt().toString().padStart(2, '0')}", color = Brand.Muted, fontSize = 13.sp) } } } }
        }
    }
}
