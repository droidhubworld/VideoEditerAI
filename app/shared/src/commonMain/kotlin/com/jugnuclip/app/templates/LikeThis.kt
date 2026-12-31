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
import org.droidhubworld.timeline.ui.mobile.sameOption
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

private fun sec(v: Double) = "${(v * 10).roundToInt() / 10.0} s"
/** Ek baar me reference ka itna hi hissa. */
private const val MOST = 90.0
/** Tutorial ke kadam itne second tak padho. */
private const val READ = 180.0
/** Isse chhota tukda timeline me nahi. */
private const val SHORTEST = .3
private const val NAME = "Like this"
/** `PhoneSong.id`: file pehle se project me hai (video se nikali awaaz). */
private const val TAKEN = "taken:"

/** Is cheez ko kaise shoot karein: sirf kaam ki do-teen baatein. `long` = sabse lamba hissa jahan ye lagegi. */
internal fun shootTips(n: Casting.Need, long: Double = n.shot.seconds): List<String> = listOfNotNull(
    when (n.shot.person) {
        Person.CLOSE -> tr("Show the face up close", "चेहरा पास से दिखाएँ", "Chehra paas se dikhayein")
        Person.MID -> tr("Show one person from two or three steps away", "एक इंसान को दो-तीन क़दम दूर से दिखाएँ", "Ek insaan ko do-teen kadam door se dikhayein")
        Person.FAR -> tr("Show the whole person, from head to feet", "इंसान को सिर से पाँव तक पूरा दिखाएँ", "Insaan ko sir se paon tak poora dikhayein")
        Person.NONE -> if (n.photo) tr("Take a photo like this picture", "इस तस्वीर जैसी photo लें", "Is tasveer jaisi photo lein") else tr("Shoot something like this picture", "इस तस्वीर जैसा कुछ शूट करें", "Is tasveer jaisa kuchh shoot karein")
    },
    if (n.photo) null else when (n.shot.move) {
        Move.STILL -> tr("Keep the phone still", "फ़ोन हिलाएँ नहीं", "Phone hilayein nahi")
        Move.RIGHT -> tr("Turn the phone slowly from left to right", "फ़ोन धीरे-धीरे बाएँ से दाएँ घुमाएँ", "Phone dheere-dheere baayein se daayein ghumayein")
        Move.LEFT -> tr("Turn the phone slowly from right to left", "फ़ोन धीरे-धीरे दाएँ से बाएँ घुमाएँ", "Phone dheere-dheere daayein se baayein ghumayein")
        Move.UP -> tr("Move the phone slowly upwards", "फ़ोन धीरे-धीरे नीचे से ऊपर ले जाएँ", "Phone dheere-dheere neeche se upar le jayein")
        Move.DOWN -> tr("Move the phone slowly downwards", "फ़ोन धीरे-धीरे ऊपर से नीचे लाएँ", "Phone dheere-dheere upar se neeche layein")
        Move.IN -> tr("Walk slowly closer", "धीरे-धीरे पास जाएँ", "Dheere-dheere paas jayein")
        Move.OUT -> tr("Walk slowly backwards", "धीरे-धीरे पीछे हटें", "Dheere-dheere peechhe hatein")
        Move.SHAKY -> tr("Move along with the action", "साथ-साथ चलते हुए शूट करें", "Saath-saath chalte hue shoot karein")
    },
    if (n.photo) null else { val s = recordFor(long); tr("Record for $s seconds or more", "$s second या ज़्यादा रिकॉर्ड करें", "$s second ya zyada record karein") })

/** Itna record karo ki sabse achha hissa chunne ki jagah bache. */
internal fun recordFor(long: Double) = kotlin.math.ceil(long + 2).toInt()

private fun lightTip(n: Casting.Need) = if (n.shot.light < 60) tr("The reel is dark here: shoot in the evening or in low light.", "Reel यहाँ गहरी है: शाम या कम रोशनी में शूट करें।", "Reel yahan gehri hai: shaam ya kam roshni me shoot karein.")
    else if (n.shot.light > 165) tr("The reel is bright here: shoot in open daylight.", "Reel यहाँ उजली है: दिन की खुली रोशनी में शूट करें।", "Reel yahan ujli hai: din ki khuli roshni me shoot karein.")
    else tr("Light should fall from the front or the side.", "रोशनी सामने या बग़ल से आए, पीछे से नहीं।", "Roshni saamne ya bagal se aaye, peechhe se nahi.")

/** "1 video aur 2 photo". */
private fun things(video: Int, photo: Int) = listOfNotNull(video.takeIf { it > 0 }?.let { tr(if (it == 1) "1 video" else "$it videos", "$it video", "$it video") }, photo.takeIf { it > 0 }?.let { tr(if (it == 1) "1 photo" else "$it photos", "$it photo", "$it photo") }).joinToString(tr(" and ", " और ", " aur "))

/** Jo nahi mila (ya doosre naam se mila), maalik ke log ke liye. */
private class Gap(val kind: String, val name: String, val ours: String, val at: Double)
/** Screen band hone par bhi log pahunch jaye. */
private val reports = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private class Seen(val needs: List<Casting.Need>, /** Har hisse ka drishya number. */ val scenes: List<Int>, val shape: Double, /** Tutorial tha: app ki screens chhod di. */ val lesson: Boolean = false, /** Tutorial ka pehchana roop; null = kataav ke hisaab se. */ val kind: Recipes.Kind? = null, /** Bana hua video app ki screen ke is hisse (player) me dikha. */ val box: CropRect? = null)

private fun ImageBitmap.part(box: CropRect): ImageBitmap { val x = (box.x * width).toInt().coerceIn(0, width - 1); val y = (box.y * height).toInt().coerceIn(0, height - 1); val w = (box.w * width).toInt().coerceIn(1, width - x); val h = (box.h * height).toInt().coerceIn(1, height - y)
    return ImageBitmap(w, h).also { out -> androidx.compose.ui.graphics.Canvas(out).drawImageRect(this, androidx.compose.ui.unit.IntOffset(x, y), androidx.compose.ui.unit.IntSize(w, h), dstSize = androidx.compose.ui.unit.IntSize(w, h), paint = androidx.compose.ui.graphics.Paint()) } }

@Composable
internal fun Still(engine: Engine, path: String, at: Double, modifier: Modifier, /** Tasveer ka sirf ye hissa. */ box: CropRect? = null) {
    val image by produceState<ImageBitmap?>(null, path, at) { value = runCatching { val b = engine.frameAt(path, at); withContext(Dispatchers.Default) { b.decodeToImageBitmap() } }.getOrNull() }
    Box(modifier.background(Color.Black)) { image?.let { Image(if (box == null) it else remember(it, box) { it.part(box) }, null, Modifier.fillMaxSize(), contentScale = if (box == null) ContentScale.Crop else ContentScale.Fit) } }
}

/** Home → "Video dekhkar banao": reference reel → kya chahiye aur kaise shoot karein → utni cheezein aur gaana → bana hua project editor me. */
@Composable
internal fun LikeThis(engine: Engine, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scope = rememberCoroutineScope(); val labels = editorLabels(LocalStrings.current)
    var project by remember { mutableStateOf<AppProject?>(null) }; var ref by remember { mutableStateOf<String?>(null) }; var length by remember { mutableStateOf(0.0) }; var span by remember { mutableStateOf(0f..0f) }
    var seen by remember { mutableStateOf<Seen?>(null) }; var needs by remember { mutableStateOf<List<Casting.Need>>(emptyList()) }; var filling by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf<List<Clip>>(emptyList()) }; var song by remember { mutableStateOf<PhoneSong?>(null) }; var songs by remember { mutableStateOf(false) }
    var gaps by remember { mutableStateOf<List<Gap>>(emptyList()) }; var took by remember { mutableStateOf(0L) }; var sent by remember { mutableStateOf(false) }; var naming by remember { mutableStateOf(-1) }
    /** Tutorial me bana hua video nahi mila: hissa user khud chunega. */
    var byHand by remember { mutableStateOf(false) }; var refused by remember { mutableStateOf(0f..0f) }
    /** Tutorial me lage option; null = shabd padhe nahi ja sake. */
    var steps by remember { mutableStateOf<List<TutorialSteps.Step>?>(emptyList()) }; var tutorial by remember { mutableStateOf(false) }; var words by remember { mutableStateOf("") }
    /** Tutorial ki screen me player ki jagah. */
    var area by remember { mutableStateOf<CropRect?>(null) }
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
        engine.dropReference(p.path.trimEnd('/') + "/input/ref"); ref = null; seen = null; byHand = false; tutorial = false; steps = emptyList(); area = null
        val path = MultiPick.handler?.invoke(p.path.trimEnd('/') + "/input/ref", false).orEmpty().firstOrNull() ?: return@run
        val long = if (Cutout.isPhoto(path)) null else engine.mediaDuration(path); if (long == null || long < 1) { showToast(tr("Choose a video, not a photo", "Photo नहीं, video चुनें", "Photo nahi, video chunein")); return@run }
        ref = path; length = long; span = 0f..minOf(long, MOST).toFloat(); seen = null
    }
    fun look() = run(tr("Watching the video", "Video देख रहा है", "Video dekh raha hai")) {
        val path = ref ?: return@run; val from = span.start.toDouble(); val long = (span.endInclusive - span.start).toDouble(); val what = busy!!.first
        val began = kotlin.time.TimeSource.Monotonic.markNow(); gaps = emptyList()
        val look = engine.look(path, listOf(from to long), 1.0 / Blueprint.FPS, .5) { p -> busy = what to p }
        // tutorial ho to app ki screens nahi, sirf bana hua video dekho
        val lesson = if (byHand) Blueprint.Lesson(false) else withContext(Dispatchers.Default) { Blueprint.lesson(look.frames) }; val made = lesson.made
        // user ne sirf bana hua hissa chuna ho to bhi poore video se pata karo ki tutorial hai (mote taur par, har aadhe second)
        val end = minOf(length, READ); val rest = listOf(0.0 to from, from + long to end - from - long).filter { it.second > 1 }
        val lessonHere = lesson.yes || rest.sumOf { it.second } > 3 && run { val checking = tr("Checking the rest of the video", "बाक़ी video देख रहा है", "Baaki video dekh raha hai"); busy = checking to 0
            val more = engine.look(path, rest, .5, 0.0) { p -> busy = checking to p }.frames
            withContext(Dispatchers.Default) { val app = more.count(Blueprint::screen) * .5 + look.frames.count(Blueprint::screen) / Blueprint.FPS.toDouble(); app >= Blueprint.LESSON * (more.size * .5 + look.frames.size / Blueprint.FPS.toDouble()) } }
        if (!lessonHere) { tutorial = false; steps = emptyList() }
        if (lessonHere) { tutorial = true; val reading = tr("Reading the steps", "क़दम पढ़ रहा है", "Kadam padh raha hai"); busy = reading to 0
            val screens = runCatching { engine.readScreens(path, 0.0, end, onReader = { p -> busy = tr("Getting the text reader (only once)", "Text reader उतर रहा है (सिर्फ़ एक बार)", "Text reader utar raha hai (sirf ek baar)") to p }) { p -> busy = reading to p } }.getOrElse { if (it is CancellationException) throw it; null }
            words = screens?.let(TutorialSteps::typed).orEmpty()
            val stage = screens?.let(TutorialSteps::stage); if (stage != null) withContext(Dispatchers.Default) { Blueprint.player(look.frames, stage.start, stage.endInclusive) }?.let { area = it }
            steps = screens?.let { withContext(Dispatchers.Default) { TutorialSteps.read(it) { name -> labels.sameOption(name) } } } }
        // poora video app ki screen ho: shuru me player me chala hua hissa hi bana hua video hai
        val opening = if (lesson.yes && made == null && from < 1) area?.let { b -> withContext(Dispatchers.Default) { Blueprint.opening(look.frames, b) } } else null
        val kind = if (lessonHere) steps?.let(Recipes::of) else null
        if (kind != null) {
            // roop pata hai: cheezein roop se tay hoti hain, tutorial ke kataav se nahi
            val shown = (made ?: opening)?.let { look.frames.subList(it.first, it.last + 1) }; val seconds = (shown?.let { it.last().t - it.first().t } ?: if (lesson.yes) 5.0 else long).coerceIn(4.0, if (opening != null) 8.0 else 12.0); val at = shown?.let { it.first().t } ?: from
            if (shown != null) span = at.toFloat()..shown.last().t.toFloat()
            fun shot(k: Int, who: Person) = Casting.Need(Blueprint.Shot(at + k * .5, seconds, !kind.video, Move.STILL, Join.CUT, 120.0, .3, person = who))
            sent = false; took = began.elapsedNow().inWholeMilliseconds; needs = List(kind.people) { shot(it, Person.MID) } + List(kind.more) { shot(kind.people + it, Person.NONE) }
            seen = Seen(needs, needs.indices.toList(), 9 / 16.0, true, kind, if (opening != null) area else null); return@run
        }
        if (lesson.yes && made == null && opening == null) { byHand = true; refused = span; return@run }
        val raw = (made ?: opening)?.let { look.frames.subList(it.first, it.last + 1) } ?: look.frames
        val onApp = opening != null || byHand && raw.count(Blueprint::screen) >= raw.size * Blueprint.LESSON; val box = if (onApp) area else null
        val frames = if (box == null) raw else withContext(Dispatchers.Default) { raw.map { Blueprint.inside(it, box) } }; val base = frames.firstOrNull()?.t ?: from
        if (made != null || opening != null) span = base.toFloat()..frames.last().t.toFloat()
        // app ki screen hai par player nahi mila: uske kataav user ke kaam ke nahi, ek hi cheez maango
        val list = withContext(Dispatchers.Default) { (if (onApp && box == null) listOf(Blueprint.Shot(0.0, long.coerceIn(3.0, 12.0), false, Move.STILL, Join.CUT, 120.0, .3)) else Blueprint.read(frames, SHORTEST)).map { s -> s.copy(start = s.start + base, person = Blueprint.person(look.faces.filter { it.first >= s.start + base - .1 && it.first < s.end + base + .1 }.maxOfOrNull { it.second }?.let { v -> v / (box?.h ?: 1.0) } ?: 0.0)) } }
        if (list.isEmpty()) { showToast(tr("No shots found in this part", "इस हिस्से में कुछ नहीं मिला", "Is hisse me kuchh nahi mila")); return@run }
        val scenes = Casting.scenes(list.map { s -> frames.minByOrNull { kotlin.math.abs(it.t - s.middle) } }); val shape = runCatching { engine.frameAt(path, base).decodeToImageBitmap().let { it.width.toDouble() * (box?.w ?: 1.0) / (it.height * (box?.h ?: 1.0)) } }.getOrDefault(9 / 16.0)
        sent = false; took = began.elapsedNow().inWholeMilliseconds; needs = list.map { Casting.Need(it) }; seen = Seen(needs, scenes, shape, made != null || opening != null, box = box)
    }
    /** (video, photo) kitni alag-alag cheezein chahiye. */
    val want = seen?.scenes.orEmpty().let { sc -> val first = needs.indices.groupBy { sc.getOrElse(it) { -1 - it } }.values.map { l -> l.any { !needs[it].photo } }; first.count { it } to first.count { !it } }
    val have = mine.count { !Cutout.isPhoto(it.source) } to mine.count { Cutout.isPhoto(it.source) }
    /** Maalik ke log me: sirf ank aur option ke naam. */
    fun report(made: Boolean, timing: Casting.Timing? = null) { val list = needs; val extra = gaps; if (list.isEmpty() || sent) return; sent = true; val en = org.droidhubworld.timeline.host.EditorLabels()
        fun num(v: Double) = JsonPrimitive((v * 100).roundToInt() / 100.0)
        val done = steps.orEmpty(); val named = done.filter { it.searched }.mapNotNull { x -> if (x.have == TutorialSteps.Have.NO) Gap("missing", x.theirs, "", x.at) else if (TutorialSteps.like(x.theirs, x.ours.substringAfterLast("→ ")) < .9) Gap("alias", x.theirs, x.ours, x.at) else null }
        val unknown = list.flatMap { n -> listOfNotNull(if (n.shot.join == Join.OTHER) "transition" else null, if (n.shot.recolour) "colour change inside a shot" else null, if (n.shot.flashes > 3) "many flashes" else null).map { Gap("unknown", it, "", n.shot.start) } }
        val body = buildJsonObject { put("ms", JsonPrimitive(took)); put("seconds", num(list.sumOf { it.shot.seconds })); put("made", JsonPrimitive(made)); put("lesson", JsonPrimitive(tutorial)); put("steps", JsonArray(done.map { x -> buildJsonObject { put("name", JsonPrimitive(x.theirs)); put("ours", JsonPrimitive(x.ours)); put("have", JsonPrimitive(x.have.name)); put("at", num(x.at)) } })); put("cuts", JsonPrimitive(timing?.cuts ?: 0)); put("onBeat", JsonPrimitive(timing?.onBeat ?: 0))
            put("shots", JsonArray(list.map { n -> buildJsonObject { put("at", num(n.shot.start)); put("len", num(n.shot.seconds)); put("photo", JsonPrimitive(n.photo)); put("move", JsonPrimitive(n.shot.move.name)); put("join", JsonPrimitive(n.shot.join.name)); put("person", JsonPrimitive(n.shot.person.name)); put("ideas", JsonArray(n.ideas.map { JsonPrimitive(en.ideaName(it).second.replace('\n', ' ')) })) } }))
            put("gaps", JsonArray((unknown + named + extra).map { g -> buildJsonObject { put("kind", JsonPrimitive(g.kind)); put("name", JsonPrimitive(g.name)); put("ours", JsonPrimitive(g.ours)); put("at", num(g.at)) } })) }
        reports.launch { runCatching { engine.lookReport(body) } } }
    /** Video ki awaaz ko gaane ki jagah: isi reel ki, ya kisi aur video ki. */
    fun soundFrom(reel: Boolean) { songs = false; run(tr("Taking the sound", "आवाज़ निकाल रहा है", "Awaaz nikal raha hai")) {
        val p = project ?: return@run; val home = p.path.trimEnd('/')
        val path = (if (reel) ref else MultiPick.handler?.invoke("$home/input/ref", false).orEmpty().firstOrNull()) ?: return@run
        val long = if (Cutout.isPhoto(path)) null else engine.mediaDuration(path); if (long == null) { showToast(tr("Choose a video, not a photo", "Photo नहीं, video चुनें", "Photo nahi, video chunein")); return@run }
        val title = if (reel) tr("Sound of the reel", "Reel की आवाज़", "Reel ki awaaz") else path.substringAfterLast('/').substringBeforeLast('.')
        val file = engine.soundOf(path, if (reel) span.start.toDouble() else 0.0, if (reel) (span.endInclusive - span.start).toDouble() else long, "$home/input/music", title)
        if (file == null) showToast(tr("This video has no sound", "इस video में आवाज़ नहीं है", "Is video me awaaz nahi hai")) else song = PhoneSong(TAKEN + file, title, engine.mediaDuration(file) ?: long)
    } }
    fun make() = run(tr("Choosing your best shots", "आपके सबसे अच्छे हिस्से चुन रहा है", "Aapke sabse achhe hisse chun raha hai")) {
        val p = project ?: return@run; val what = busy!!.first; val media = ArrayList<Casting.Media>()
        mine.forEachIndexed { i, c -> fun part(x: Int) { busy = what to (i * 100 + x) / mine.size }; part(0); val photo = Cutout.isPhoto(c.source); val long = if (photo) 0.0 else engine.mediaDuration(c.source) ?: c.duration
            val l = runCatching { engine.look(c.source, if (photo) emptyList() else Casting.spans(long), Casting.STEP, 1.5, ::part) }.getOrElse { if (it is CancellationException) throw it; null }
            if (l != null && l.frames.isNotEmpty()) media += Casting.Media(c.source, long, l.frames, l.faces) }
        if (media.isEmpty()) { showToast(tr("These files could not be read", "ये files पढ़ी नहीं जा सकीं", "Ye files padhi nahi ja sakin")); return@run }
        val tune = song?.let { s -> (if (s.id.startsWith(TAKEN)) s.id.removePrefix(TAKEN) else MultiPick.takeSong?.invoke(s, p.path.trimEnd('/') + "/input/music"))?.let { it to (engine.mediaDuration(it) ?: s.seconds) } }
        busy = tr("Placing it on the timeline", "Timeline पर लगा रहा है", "Timeline par laga raha hai") to -1
        val beats = tune?.let { runCatching { withContext(Dispatchers.Default) { Beats.find(engine.beatLevels(it.first)) } }.getOrElse { e -> if (e is CancellationException) throw e; emptyList() } }.orEmpty()
        val kind = seen?.kind
        if (kind != null) {
            // jisme chehra sabse bada wo insaan wali jagah; baaki apne kram me
            val order = media.sortedByDescending { m -> m.faces.maxOfOrNull { it.second } ?: 0.0 }.let { l -> if (kind.people > 0) l.take(kind.people) + media.filter { it !in l.take(kind.people) } else media }
            val t = withContext(Dispatchers.Default) { val list = order.take(maxOf(needs.size, if (kind == Recipes.Kind.WALL || kind == Recipes.Kind.STRIPS) 8 else needs.size)); val each = list.mapIndexed { i, _ -> needs[minOf(i, needs.lastIndex)] }
                val picks = list.mapIndexed { i, m -> Casting.choose(listOf(each[i]), listOf(m))[0] }
                Casting.build(each.map { it.copy(ideas = emptyList()) }, picks, Casting.onBeats(each.map { it.shot.seconds }, emptyList(), 0.0), "9:16", tune) }
            engine.writeText("${p.path}/reel.json", t.toReel().toJson()); engine.dropReference(p.path.trimEnd('/') + "/input/ref"); report(true)
            org.droidhubworld.timeline.ui.StartPanel.let { it.ask(it.LOOK + RECIPE + kind.name + "|" + words.replace('|', ' ') + "|" + needs[0].shot.seconds) }
            onOpen(p.path); return@run
        }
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
    if (songs) return SongList({ songs = false }, { soundFrom(true) }, { soundFrom(false) }) { song = it; songs = false }
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), ::back)
            Text(if (filling) tr("Your photos and videos", "आपकी photo और video", "Aapki photo aur video") else if (seen != null) tr("What to shoot", "क्या शूट करना है", "Kya shoot karna hai") else tr("Make one like this", "Video देखकर वैसा बनाओ", "Video dekhkar waisa banao"), color = Brand.Ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        }
        val b = busy
        when {
            b != null -> Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(b.first, color = Brand.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(16.dp))
                if (b.second >= 0) { LinearProgressIndicator({ b.second / 100f }, Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field); Spacer(Modifier.height(8.dp)); Text("${b.second}%", color = Brand.Muted, fontSize = 14.sp) } else LinearProgressIndicator(Modifier.fillMaxWidth(.7f), color = Brand.Accent, trackColor = Brand.Field)
                Spacer(Modifier.height(18.dp)); TextButton({ job?.cancel(); busy = null }) { Text(tr("Stop", "रोकें", "Rokein"), color = Brand.Muted) }
            }
            filling -> Fill(engine, want, have, mine, { mine = it }, song, { song = null }, { songs = true }, Modifier.weight(1f), onAdd = { run(tr("Copying your files", "आपकी files ला रहा है", "Aapki files la raha hai")) { val p = project ?: return@run; mine = (mine + importClips(engine, MultiPick.handler?.invoke(mediaFolder(p.path), false).orEmpty())).distinctBy { it.source } } }, onMake = ::make)
            seen != null -> {
                val now = seen!!; val groups = needs.indices.groupBy { now.scenes.getOrElse(it) { -1 - it } }.values.toList(); val list = things(want.first, want.second)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text(tr("You need $list", "आपको $list चाहिए", "Aapko $list chahiye"), color = Brand.Accent, fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold)
                        val total = if (now.kind != null) null else sec(needs.sumOf { it.shot.seconds })
                        Text(tr("Shoot now, or choose from your gallery.", "अभी शूट करें या gallery से चुनें।", "Abhi shoot karein ya gallery se chunein.") + if (total == null) "" else " " + tr("Your video will be $total long.", "आपका video $total का बनेगा।", "Aapka video $total ka banega."), Modifier.padding(top = 4.dp), color = Brand.Ink, fontSize = 15.sp, lineHeight = 22.sp) }
                    if (now.kind == Recipes.Kind.ROLL) item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(tr("Text behind the person", "इंसान के पीछे चलने वाला text", "Insaan ke peechhe chalne wala text"), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(words, { words = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(), placeholder = { Text(tr("Your text", "आपका text", "Aapka text")) }) } }
                    if (now.lesson && now.kind == null) item { Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Card).padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("This is a tutorial. Only the finished video in it was used (${sec(span.start.toDouble())} – ${sec(span.endInclusive.toDouble())}).", "यह tutorial है। इसमें से सिर्फ़ बना हुआ video लिया (${sec(span.start.toDouble())} – ${sec(span.endInclusive.toDouble())})।", "Ye tutorial hai. Isme se sirf bana hua video liya (${sec(span.start.toDouble())} – ${sec(span.endInclusive.toDouble())})."), Modifier.weight(1f), color = Brand.Ink, fontSize = 14.sp, lineHeight = 20.sp)
                        TextButton(::back) { Text(tr("Change", "बदलें", "Badlein"), color = Brand.Accent) } } }
                    itemsIndexed(groups) { k, g -> val photo = g.none { !needs[it].photo }; val number = groups.take(k + 1).count { x -> x.none { !needs[it].photo } == photo }
                        NeedCard(engine, ref!!, now.box, number, g, needs, labels, { naming = it }, if (now.kind == null) null else kindTips(now.kind, g[0] < now.kind.people, photo)) { i, n -> needs = needs.toMutableList().also { l -> l[i] = n } } }
                    if (tutorial) item { StepList(steps, ::look) }
                    if (now.kind == null) item { Text(tr("Text, stickers and special effects of the reel are not copied. Add them in the editor.", "Reel का text, sticker और ख़ास effect अपने आप नहीं आते। उन्हें editor में जोड़ें।", "Reel ka text, sticker aur khaas effect apne aap nahi aate. Unhe editor me jodein."), Modifier.padding(vertical = 8.dp), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp) }
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, { filling = true }) { Text(tr("Choose my $list", "मेरे $list चुनें", "Mere $list chunein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
            ref != null -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (byHand) Text(tr("This is an editing tutorial, and the finished video was not found in it. Slide to the part where the finished video plays, or choose another video.", "यह editing का tutorial है, और बना हुआ video इसमें अपने आप नहीं मिला। पट्टी खिसकाकर वह हिस्सा चुनें जहाँ बना हुआ video चलता है, या दूसरा video चुनें।", "Ye editing ka tutorial hai, aur bana hua video isme apne aap nahi mila. Patti khiskakar wo hissa chunein jahan bana hua video chalta hai, ya doosra video chunein."), Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Accent).padding(14.dp), color = Brand.OnAccent, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { for (at in listOf(span.start, span.endInclusive - .2f)) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Still(engine, ref!!, (at * 2).roundToInt() / 2.0, Modifier.fillMaxWidth().aspectRatio(.62f).clip(FieldShape)); Text(sec(at.toDouble().coerceAtLeast(0.0)), Modifier.padding(top = 6.dp), color = Brand.Muted, fontSize = 13.sp) } }
                    Text(tr("Which part should it copy?", "कौन सा हिस्सा देखना है?", "Kaun sa hissa dekhna hai?"), color = Brand.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    RangeSlider(span, { r -> var a = r.start; var z = r.endInclusive; if (z - a > MOST) if (a != span.start) z = a + MOST.toFloat() else a = z - MOST.toFloat(); if (z - a >= 1f) span = a..z },
                        // kinare se door: warna daayan sira kheenchne par phone ka Back chal jata hai
                        modifier = Modifier.padding(horizontal = 30.dp), valueRange = 0f..length.toFloat(), colors = SliderDefaults.colors(thumbColor = Brand.Accent, activeTrackColor = Brand.Accent, inactiveTrackColor = Brand.Field))
                    Text("${sec(span.start.toDouble())} – ${sec(span.endInclusive.toDouble())}", color = Brand.Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (!byHand) Text(tr("A tutorial works too: the app screens in it are skipped.", "Tutorial भी चलेगा: उसमें दिखी app की screens अपने आप छूट जाएँगी।", "Tutorial bhi chalega: usme dikhi app ki screens apne aap chhoot jayengi."), color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp)
                    if (byHand) StepList(steps, ::look)
                    PillButton(tr("Choose another video", "दूसरा video चुनें", "Doosra video chunein"), ::pickReference)
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, { if (byHand && span == refused) showToast(tr("First slide the yellow bar to the finished video", "पहले पीली पट्टी को बने हुए video पर खिसकाएँ", "Pehle peeli patti ko bane hue video par khiskayein")) else look() }) { Text(tr("See what it needs", "देखें क्या चाहिए", "Dekhein kya chahiye"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
            else -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    listOf(tr("Choose a reel you like", "अपनी पसंद की reel चुनें", "Apni pasand ki reel chunein") to tr("Any finished video saved on this phone.", "इस phone में रखा कोई भी बना हुआ video।", "Is phone me rakha koi bhi bana hua video."),
                        tr("See what to shoot", "देखें क्या शूट करना है", "Dekhein kya shoot karna hai") to tr("Every shot with its length, camera move and tips.", "हर हिस्से की लंबाई, camera की चाल और tips।", "Har hisse ki lambai, camera ki chaal aur tips."),
                        tr("Give your photos, videos and a song", "अपनी photo, video और गाना दें", "Apni photo, video aur gaana dein") to tr("Give extra if you like: the best moments are chosen, and cuts follow the beat.", "ज़्यादा भी दे सकते हैं: सबसे अच्छे पल चुने जाएँगे और कटाव beat पर बैठेंगे।", "Zyada bhi de sakte hain: sabse achhe pal chune jayenge aur kataav beat par baithenge."),
                        tr("It opens in the editor", "Editor में बना हुआ खुलेगा", "Editor me bana hua khulega") to tr("Change anything before you export.", "Export से पहले कुछ भी बदलें।", "Export se pehle kuchh bhi badlein.")).forEachIndexed { i, (a, c) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Box(Modifier.size(34.dp).clip(RoundedCornerShape(99.dp)).background(Brand.Accent), Alignment.Center) { Text("${i + 1}", color = Brand.OnAccent, fontWeight = FontWeight.Bold) }
                            Column(Modifier.weight(1f)) { Text(a, color = Brand.Ink, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold); Text(c, color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp) } } }
                    Text(tr("Your videos stay on this phone. The pictures of the reel are never copied into your video.", "आपके video इसी phone पर रहते हैं। उस reel की तस्वीरें आपके video में कभी नहीं आतीं।", "Aapke video isi phone par rehte hain. Us reel ki tasveerein aapke video me kabhi nahi aatin."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
                }
                Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, ::pickReference) { Text(tr("Choose the reel", "Reel चुनें", "Reel chunein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
            }
        }
    }
}

/** Ek cheez jo user ko deni hai: badi tasveer aur do-teen seedhi baatein. Wahi drishya reel me kai baar ho to bhi ek hi card. Baareekiyan "Aur dekhein" me. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeedCard(engine: Engine, ref: String, box: CropRect?, number: Int, group: List<Int>, needs: List<Casting.Need>, labels: org.droidhubworld.timeline.host.EditorLabels, onName: (Int) -> Unit, tips: List<String>?, onChange: (Int, Casting.Need) -> Unit) {
    val main = group.maxBy { needs[it].shot.seconds }; val n = needs[main]; val photo = group.none { !needs[it].photo }; var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Card).padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Still(engine, ref, n.shot.middle, Modifier.width(118.dp).aspectRatio(.6f).clip(FieldShape), box)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text((if (photo) "📷  Photo " else "🎥  Video ") + number, color = Brand.Ink, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                (tips ?: shootTips(n.copy(photo = photo))).forEach { tip -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text("✓", color = Brand.Good, fontSize = 15.sp, lineHeight = 22.sp); Text(tip, color = Brand.Ink, fontSize = 15.sp, lineHeight = 22.sp) } }
                if (group.size > 1) Text(tr("Used ${group.size} times in the video", "Video में ${group.size} बार लगेगा", "Video me ${group.size} baar lagega"), color = Brand.Good, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
        Text(if (open) tr("Show less", "कम दिखाएँ", "Kam dikhayein") + "  ⌃" else tr("More options", "और देखें", "Aur dekhein") + "  ⌄", Modifier.clip(FieldShape).clickable { open = !open }.padding(horizontal = 8.dp, vertical = 12.dp), color = Brand.Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (open) Column(Modifier.padding(horizontal = 4.dp).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(lightTip(n), color = Brand.Ink, fontSize = 14.sp, lineHeight = 20.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(tr("I will give a", "मैं दूँगा", "Main dunga"), color = Brand.Muted, fontSize = 14.sp)
                for (p in listOf(false, true)) { val on = photo == p; Text(if (p) "Photo" else "Video", Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Brand.Accent else Brand.Field).clickable { if (!on) for (i in group) { val x = needs[i]; if (x.photo != p) onChange(i, x.copy(photo = p, ideas = Ideas.of(x.shot.copy(photo = p)))) } }.padding(horizontal = 14.dp, vertical = 8.dp), color = if (on) Brand.OnAccent else Brand.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) } }
            for (i in group) { val x = needs[i]; val all = (remember(x.shot, x.photo) { Ideas.of(x.shot.copy(photo = x.photo)) } + x.ideas).distinct()
                Text(tr("Effects from ${sec(x.shot.start)} (${sec(x.shot.seconds)} long)", "${sec(x.shot.start)} से ${sec(x.shot.seconds)} के हिस्से पर effect", "${sec(x.shot.start)} se ${sec(x.shot.seconds)} ke hisse par effect"), color = Brand.Muted, fontSize = 13.sp)
                if (x.shot.join == Join.OTHER) Text(tr("A special transition starts here, but its name is not clear.", "यहाँ कोई ख़ास transition है, पर नाम साफ़ नहीं।", "Yahan koi khaas transition hai, par naam saaf nahi."), color = Brand.Ink, fontSize = 13.sp, lineHeight = 19.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { for (y in all) { val on = y in x.ideas; val (place, name) = labels.ideaName(y)
                    Text((if (on) "✓ " else "＋ ") + "$place: ${name.replace('\n', ' ')}", Modifier.clip(FieldShape).border(1.dp, if (on) Brand.Accent else Brand.Line, FieldShape).clickable { onChange(i, x.copy(ideas = if (on) x.ideas - y else x.ideas + y)) }.padding(horizontal = 10.dp, vertical = 8.dp), color = if (on) Brand.Accent else Brand.Muted, fontSize = 13.sp) }
                    Text("＋ " + tr("Effect or animation", "Effect या animation", "Effect ya animation"), Modifier.clip(FieldShape).background(Brand.Field).clickable { onName(i) }.padding(horizontal = 10.dp, vertical = 8.dp), color = Brand.Ink, fontSize = 13.sp) } }
        }
    }
}

/** Pehchane roop me is jagah kaisi cheez chahiye. */
private fun kindTips(kind: Recipes.Kind, person: Boolean, photo: Boolean): List<String> = if (person) listOfNotNull(tr("One person, clearly visible from the background", "एक इंसान, जो पीछे से साफ़ अलग दिखे", "Ek insaan, jo peechhe se saaf alag dikhe"),
        if (kind == Recipes.Kind.ROLL) tr("Leave empty space on both sides for the text", "Text के लिए दोनों ओर ख़ाली जगह छोड़ें", "Text ke liye dono or khaali jagah chhodein") else null, if (photo) null else tr("Keep the phone still and record for 7 seconds or more", "फ़ोन हिलाएँ नहीं, 7 second या ज़्यादा रिकॉर्ड करें", "Phone hilayein nahi, 7 second ya zyada record karein"))
    else listOf(if (photo) tr("Any photo you like", "अपनी पसंद की कोई भी photo", "Apni pasand ki koi bhi photo") else tr("Any video of 5 seconds or more", "5 second या ज़्यादा का कोई भी video", "5 second ya zyada ka koi bhi video"), if (kind == Recipes.Kind.GRADE) tr("Shot in good light, with no filter", "अच्छी रोशनी में, बिना filter का", "Achhi roshni me, bina filter ka") else tr("Bright and clear", "उजली और साफ़", "Ujli aur saaf"))

/** Tutorial me kya-kya laga, aur hamare app me kahan hai. */
@Composable
private fun StepList(steps: List<TutorialSteps.Step>?, onAgain: () -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(tr("What was used to edit it", "इसे बनाने में क्या लगा", "Ise banane me kya laga"), color = Brand.Ink, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
    if (steps == null) { Text(tr("The steps could not be read yet: the text reader did not arrive. Check the internet and try again.", "क़दम अभी पढ़े नहीं जा सके: text reader नहीं उतरा। Internet देखें और दोबारा करें।", "Kadam abhi padhe nahi ja sake: text reader nahi utra. Internet dekhein aur dobara karein."), color = Brand.Ink, fontSize = 14.sp, lineHeight = 21.sp)
        PillButton(tr("Try again", "दोबारा करें", "Dobara karein"), onAgain) }
    else if (steps.isEmpty()) Text(tr("No known option names were seen in this video.", "इस video में किसी जाने-पहचाने option का नाम नहीं दिखा।", "Is video me kisi jaane-pehchane option ka naam nahi dikha."), color = Brand.Ink, fontSize = 14.sp, lineHeight = 21.sp)
    else for (x in steps) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(when (x.have) { TutorialSteps.Have.YES -> "✅"; TutorialSteps.Have.PART -> "🟠"; TutorialSteps.Have.NO -> "❌" }, fontSize = 16.sp, lineHeight = 22.sp)
        Column(Modifier.weight(1f)) { Text(x.theirs, color = Brand.Ink, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(when (x.have) { TutorialSteps.Have.YES -> tr("In this app: ${x.ours}", "हमारे app में: ${x.ours}", "Hamare app me: ${x.ours}"); TutorialSteps.Have.PART -> tr("Partly, in: ${x.ours}", "थोड़ा है: ${x.ours}", "Thoda hai: ${x.ours}"); TutorialSteps.Have.NO -> tr("Not in this app yet", "हमारे app में अभी नहीं है", "Hamare app me abhi nahi hai") }, color = Brand.Muted, fontSize = 13.5.sp, lineHeight = 20.sp) }
        Text(sec(x.at), color = Brand.Muted, fontSize = 13.sp, lineHeight = 22.sp) }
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
private fun Fill(engine: Engine, want: Pair<Int, Int>, have: Pair<Int, Int>, mine: List<Clip>, onMine: (List<Clip>) -> Unit, song: PhoneSong?, onNoSong: () -> Unit, onSong: () -> Unit, modifier: Modifier, onAdd: () -> Unit, onMake: () -> Unit) {
    val ready = have.first >= want.first && have.second >= want.second && mine.isNotEmpty()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { for ((name, h, w) in listOf(Triple("Video", have.first, want.first), Triple("Photo", have.second, want.second))) if (w > 0 || h > 0) { val ok = h >= w
            Column(Modifier.weight(1f).clip(FieldShape).background(Brand.Card).padding(14.dp)) { Text(if (w == 0) "$h" else "$h / $w" + if (ok) "  ✓" else "", color = if (ok) Brand.Good else Brand.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(if (w == 0) tr("$name, extra", "$name, अतिरिक्त", "$name, extra") else name, color = Brand.Muted, fontSize = 14.sp) } } }
        Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Card).clickable(onClick = onSong).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text("🎵", fontSize = 20.sp)
            Column(Modifier.weight(1f)) { Text(song?.name ?: tr("Add a song or sound", "गाना या आवाज़ जोड़ें", "Gaana ya awaaz jodein"), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr("From this phone, this reel, or any video", "Phone से, इसी reel से, या किसी भी video से", "Phone se, isi reel se, ya kisi bhi video se"), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp) }
            if (song != null) Text("✕", Modifier.clip(FieldShape).clickable(onClick = onNoSong).padding(10.dp), color = Brand.Muted) }
        @OptIn(ExperimentalLayoutApi::class) Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(84.dp, 112.dp).clip(FieldShape).background(Brand.Field).clickable(onClick = onAdd), Alignment.Center) { Text("＋", color = Brand.Accent, fontSize = 30.sp) }
                for (c in mine) Box(Modifier.size(84.dp, 112.dp).clip(FieldShape)) { Still(engine, c.source, 0.5.takeIf { !Cutout.isPhoto(c.source) } ?: 0.0, Modifier.fillMaxSize())
                    if (!Cutout.isPhoto(c.source)) Text(sec(c.duration), Modifier.align(Alignment.BottomStart).padding(4.dp).clip(FieldShape).background(Color(0xCC000000)).padding(horizontal = 6.dp), color = Color.White, fontSize = 11.sp)
                    Text("✕", Modifier.align(Alignment.TopEnd).clip(FieldShape).background(Color(0xCC000000)).clickable { onMine(mine - c) }.padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 13.sp) } }
            Text(tr("You can give more than this. The best moments are chosen for you.", "इससे ज़्यादा भी दे सकते हैं। सबसे अच्छे पल app चुनेगा।", "Isse zyada bhi de sakte hain. Sabse achhe pal app chunega."), color = Brand.Muted, fontSize = 14.sp, lineHeight = 21.sp)
        }
        val left = listOfNotNull((want.first - have.first).takeIf { it > 0 }?.let { "$it video" }, (want.second - have.second).takeIf { it > 0 }?.let { "$it photo" }).joinToString(" + ")
        Box(Modifier.padding(bottom = 12.dp)) { Button3D(true, false, { if (ready) onMake() else onAdd() }) { Text(if (ready) tr("Open in editor", "Editor में खोलें", "Editor me kholein") else tr("Add $left", "$left और चुनें", "$left aur chunein"), fontSize = 17.sp, fontWeight = FontWeight.Bold) } }
    }
}

/** Phone ke gaane; pehli baar ijazat maangi jati hai. */
@Composable
internal fun SongList(onBack: () -> Unit, /** null = koi reference reel nahi. */ onReel: (() -> Unit)?, onVideo: () -> Unit, onPick: (PhoneSong) -> Unit) {
    var all by remember { mutableStateOf<List<PhoneSong>?>(null) }; var asked by remember { mutableStateOf(false) }; var find by remember { mutableStateOf("") }; val scope = rememberCoroutineScope(); var playing by remember { mutableStateOf<String?>(null) }; var stop by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(Unit) { all = MultiPick.songs?.invoke(false); asked = true }   // ijazat sirf "Allow" dabane par: reel ki awaaz ke liye nahi chahiye
   ; DisposableEffect(Unit) { onDispose { stop?.invoke() } }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { BackPill(tr("Back", "वापस", "Wapas"), onBack); Text(tr("Choose a sound", "आवाज़ या गाना चुनें", "Awaaz ya gaana chunein"), color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        for ((icon, what, go) in listOfNotNull(if (onReel == null) null else Triple("🎞️", tr("Use the sound of this reel", "इसी reel की आवाज़ लें", "Isi reel ki awaaz lein"), onReel), Triple("📹", tr("Take the sound from another video", "किसी और video से आवाज़ लें", "Kisi aur video se awaaz lein"), onVideo)))
            Row(Modifier.fillMaxWidth().clip(FieldShape).background(Brand.Card).clickable { stop?.invoke(); go() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text(icon, fontSize = 20.sp); Text(what, Modifier.weight(1f), color = Brand.Ink, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold); Text("›", color = Brand.Muted, fontSize = 20.sp) }
        Text(tr("Someone else's song can be muted by Instagram or YouTube.", "किसी और का गाना हो तो Instagram या YouTube उसे बंद कर सकते हैं।", "Kisi aur ka gaana ho to Instagram ya YouTube use band kar sakte hain."), color = Brand.Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Text(tr("Songs on this phone", "इस phone के गाने", "Is phone ke gaane"), color = Brand.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
