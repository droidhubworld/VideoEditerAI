@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.TimelineEditor
import org.droidhubworld.timeline.ui.desktop.DeskLayout
import org.droidhubworld.timeline.ui.desktop.Dock
import org.jetbrains.skia.*
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.assertTrue

/*
 * Desktop editor ko bina window khole chalane ka saancha: asli TimelineEditor, nakli files.
 * Click/drag/key bhejo, `now` me timeline dekho, `save` se tasveer lo -> timeline/build/shots/<naam>.png
 * Design se milane ka tarika: docs/desktop-ui-guide.md
 */

internal class FakeMic : VoiceRecorder {
    var going = false; var thrown = 0
    override suspend fun start(timeline: Timeline): Boolean { going = true; return true }
    override fun stop(): String? { going = false; return "/v/voice-300.wav" }
    override fun discard() { going = false; thrown++ }
    override val inputs = listOf("Built-in Microphone", "Blue Yeti")
    override var input = ""
    override val level get() = if (going) .45f else 0f
}

/** Nakli duniya: files, mic, sandesh; jo app se maanga gaya wo yaad rakhta hai. */
internal class FakeHost : TimelineHost {
    val said = mutableListOf<String>(); val shown = mutableListOf<String>(); val memory = mutableMapOf<String, String>(); val auditioned = mutableListOf<List<Voice>>()
    var picked: List<String>? = listOf("/v/dhol.mp3"); var folder = listOf("/v/voice-100.wav", "/v/voice-200.wav")
    val mic = FakeMic()
    override fun canRemake(how: String) = true
    /** Cover banna: `folds` ho to jo timeline banne gayi wo `folded` me. */
    var folds = false; var folded: Timeline? = null; override val canFold get() = folds
    override suspend fun fold(inner: Timeline, name: String, onProgress: (Int) -> Unit): String? { folded = inner; return "/v/compound/c1/final.mp4" }
    override suspend fun remake(path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? { said += "$how $start $seconds"; return "/v/a_rev_1700000000000.mp4" }
    override val recorder get() = mic
    private val pics = mutableMapOf<String, ByteArray>()
    override fun resolve(timeline: Timeline, source: String): String? = source
    override fun message(text: String) { said += text }
    override suspend fun showInFolder(path: String): Boolean { shown += path; return path != "song.mp3" }
    override suspend fun audioLength(path: String) = if ("dhol" in path) 65.0 else 9.0
    /** Har file ki jagah yahi tasveer (guide ki screens). */
    var photo: ByteArray? = null
    /** Kisi file ki apni tasveer, aur uska kata hua hissa (`person = true` ke saath). */
    val photos = mutableMapOf<String, ByteArray>(); val mattes = mutableMapOf<String, ByteArray>()
    /** Chalta video: is file ka frame samay se. */
    var movie: Pair<String, (Double) -> ByteArray>? = null
    override suspend fun frame(path: String, seconds: Double) = movie?.takeIf { it.first in path }?.second?.invoke(seconds) ?: photos[path.substringAfterLast('/')] ?: photo ?: pics.getOrPut(path) {
        val s = Surface.makeRasterN32Premul(320, 180); val c = s.canvas
        c.clear(if (path.startsWith("a")) 0xFF7FB2D8.toInt() else 0xFFE0A060.toInt())
        for (y in 0 until 180 step 6) c.drawRect(org.jetbrains.skia.Rect.makeXYWH(0f, y.toFloat(), 320f, 6f), Paint().apply { color = 0xFF2A3A2A.toInt(); alpha = y })
        c.drawCircle(160f, 70f, 26f, Paint().apply { color = 0xFFB07850.toInt() }); c.drawRect(org.jetbrains.skia.Rect.makeXYWH(125f, 96f, 70f, 84f), Paint().apply { color = 0xFFC9A27A.toInt() })
        for (i in 0..5) c.drawRect(org.jetbrains.skia.Rect.makeXYWH(i * 58f, 60f + i % 3 * 18, 40f, 90f), Paint().apply { color = listOf(0xAAB03A3A, 0xAA3A6FB0, 0xAAB0963A)[i % 3].toInt() })
        s.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG)!!.bytes
    }
    /** "Phone se" dabane par milne wali clips; null = ye host picker nahi deta. */
    var fromPhone: List<Clip>? = null
    override suspend fun pickClips(timeline: Timeline) = fromPhone
    /** Preview ke liye maange gaye poore frame. */
    val asked = mutableListOf<String>()
    override suspend fun previewFrame(path: String, seconds: Double): ByteArray { asked += path; return frame(path, seconds) }
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
    override suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice>, limiter: Boolean, onSound: suspend (ByteArray) -> Unit) { auditioned += voices; repeat(3) { onSound(ByteArray(4410 * 4)) } }
    override suspend fun pcm(path: String, from: Double, seconds: Double) = ByteArray((8000 * minOf(seconds, 9.0)).toInt() * 2).also { b ->
        for (i in 0 until b.size / 2) { val v = (sin(i * .3) * 14000 * (.3 + .7 * abs(sin(i * PI / 1700)))).toInt(); b[i * 2] = v.toByte(); b[i * 2 + 1] = (v shr 8).toByte() }
    }
    override suspend fun pickFiles(types: Set<String>) = picked
    override suspend fun readText(path: String) = drawings[path]?.decodeToString() ?: "1\n00:00:00,500 --> 00:00:02,000\nनमस्ते दोस्तों, स्वागत है\n\n2\n00:00:02,200 --> 00:00:04,000\nआज हम चलेंगे बिहार\n\n3\n00:59:00,000 --> 00:59:10,000\nbahut door\n"
    override suspend fun recordings() = folder
    override fun blankPicture() = "/p/input/draw/${Ending.FILE}"
    override fun colorPicture(hex: String, format: String) = "/p/input/draw/" + ColorClip.file(hex, format)
    /** Draw tool ki files. */
    val drawings = mutableMapOf<String, ByteArray>()
    override suspend fun saveDrawing(name: String, picture: ByteArray, map: ByteArray, notes: String): String { val path = "/p/input/draw/$name"; drawings[path] = picture; drawings[Drawing.map(path)] = map; drawings[Drawing.notes(path)] = notes.encodeToByteArray(); return path }
    override suspend fun image(path: String) = drawings[path] ?: frame(path, 0.0)
    /** Phone ke gaane; null = ijazat nahi (maangne par `allowed`). */
    var songs: List<PhoneSong>? = emptyList(); var allowed: List<PhoneSong>? = null; val taken = mutableListOf<String>()
    /** Editor ke test: null = ye khata nahi. `spoken` = kya bola; `voiceOk` false = aawaz nahi. */
    var trials: List<EditorTest>? = null; val spoken = mutableListOf<String>(); val marked = mutableListOf<String>(); var voiceOk = true; var online = true; var hushed = 0; var talkMs = 100L
    override val canTest get() = trials != null
    override suspend fun tests() = trials?.takeIf { online }
    override suspend fun testResult(id: String, status: String): Boolean { if (online) marked += "$id $status"; return online }
    override suspend fun say(text: String, hindi: Boolean): Boolean { spoken += text; try { kotlinx.coroutines.delay(talkMs) } catch (e: kotlinx.coroutines.CancellationException) { hushed++; throw e }; return voiceOk }
    /** Text to audio ki aawazein. */
    var talkers = emptyList<org.droidhubworld.timeline.host.Speaker>()
    override suspend fun speakers() = talkers
    /** Extract audio me "Save to phone". */
    var keepsSound = false
    override fun canSaveSound(type: String) = keepsSound
    override suspend fun phoneSongs(ask: Boolean): List<PhoneSong>? { if (ask) songs = allowed; return songs }
    override suspend fun takeSong(song: PhoneSong, keep: Boolean): String? { taken += "${song.name} $keep"; return if (keep) "/p/input/music/${song.name}" else "/cache/${song.name}" }
    override suspend fun sounds() = listOf("Fast Whoosh" to "whoosh", "Soft Click" to "click", "Rising Sweep" to "transition", "Pop" to "pop", "Cinematic Boom" to "impact")
        .mapIndexed { i, (n, k) -> LibrarySound("/app/sounds/$n.wav", k, .4 + i * .5) }
    var makes by androidx.compose.runtime.mutableStateOf(false); val made = mutableListOf<String>(); var found = emptyList<Double>()
    override val canMakeFiles: Boolean get() = makes
    override suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? { made += "$path $effects"; return path.substringBeforeLast('.').substringBefore("_fx") + "_fx${made.size}.m4a" }
    override suspend fun still(path: String, seconds: Double): String? = if (makes) { made += "still $path $seconds"; "/v/a_still_1.jpg" } else null
    val templates = mutableListOf<Triple<String, Timeline, List<Molds.Slot>>>()
    override val canTemplate get() = makes
    override suspend fun saveTemplate(t: Timeline, name: String, slots: List<Molds.Slot>, sound: Boolean): Boolean { templates += Triple(name, t, slots); return true }
    override val canSaveFrame get() = makes
    override suspend fun saveFrame(path: String, seconds: Double): Boolean { made += "photo $path $seconds"; return !path.contains("broken") }
    override suspend fun beatLevels(path: String) = levelsOf(found)
    val light = mutableListOf<String>()
    override val lightCopies get() = true
    override suspend fun lightCopy(path: String, onProgress: (Int) -> Unit): Boolean { light += path; onProgress(40); return true }
    override suspend fun dropLightCopies() { light += "drop" }
    /** Insaan milta hai? null = tool nahi. Mask me wo baayen se daayen chalta hai. */
    var person: Boolean? = null; var matteDelay = 0L; val cuts = mutableListOf<String>()
    override suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? { cuts += "$path $from $seconds"; onProgress(50); return person }
    val followed = mutableListOf<Marked>()
    override suspend fun follow(path: String, from: Double, seconds: Double, marks: List<Marked>, onProgress: (Int) -> Unit): String? { cuts += "$path $from $seconds"; followed.clear(); followed += marks; onProgress(50); return if (person == true) "c0000000${cuts.size}" else null }
    override suspend fun matte(path: String, seconds: Double): ByteArray? = if (person != true) null else mattes.entries.firstOrNull { it.key in path }?.value ?: run {
        if (matteDelay > 0) kotlinx.coroutines.delay(matteDelay)
        val s = Surface.makeRasterN32Premul(320, 180); val x = (60 + seconds * 40).toFloat(); val ink = Paint().apply { color = 0xFFFFFFFF.toInt() }
        s.canvas.clear(0); s.canvas.drawCircle(x, 60f, 24f, ink); s.canvas.drawRect(org.jetbrains.skia.Rect.makeXYWH(x - 40, 84f, 80f, 96f), ink)
        s.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
    }
    override fun recall(key: String) = memory[key]
    override fun keep(key: String, value: String) { memory[key] = value }
    override suspend fun transcribe(parts: List<SpeechPart>, language: String, translate: Boolean, onProgress: (Int) -> Unit) =
        parts.map { listOf(Caption(it.from + .2, it.from + 1.0, "Namaste, doston!"), Caption(it.from + 1.8, it.from + 2.6, "Chalo.")) }
    @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
}

/** Ek khula editor. Naap dp = pixel (density 1), isliye tasveer ke coordinate hi click ke coordinate hain. */
internal class Desk(t: Timeline, os: DeskOs, private val w: Int, private val h: Int, /** `big` guna badi tasveer bhi le sakein. */ private val big: Float = 1f, photo: ByteArray? = null, setup: FakeHost.() -> Unit = {}) {
    val host = FakeHost().also { it.photo = photo; it.setup() }; val did = mutableListOf<String>()
    var history by mutableStateOf(History(t))
    /** Editor ne kitni baar badlav bheja (khali badlav bhi). */
    var edits = 0; private set
    val now get() = history.present
    private val fails = mutableListOf<String>()
    init { with(DeskLayout) { reset(); safe = false; frames = true }; DeskSystem.os = os; DeskSystem.version = "1.0.0" }
    private fun note(n: String): () -> Unit = { did += n }
    private val ui = FrameThread()
    val scene = ImageComposeScene((w * big).toInt(), (h * big).toInt(), Density(big), coroutineContext = ui) {
        // app ki tarah: har badlav par shabdon ki soochi nayi; tool ki yaad isse na mite
        history.dirty
        CompositionLocalProvider(LocalEditorLabels provides EditorLabels()) {
            // tang naap = phone: wahan desktop ka project nahi, upar ke button seedhe editor ko milte hain
            if (w < 600) TimelineEditor(history, { edits++; history = it }, host, { did += "export" }, onBack = note("back"), onSave = note("save"), onNew = note("new"), autoSave = true, onAutoSave = {})
            else TimelineEditor(history, { history = it }, host, { did += "export" }, project = DesktopProject("Diwali", note("save"), note("back"), note("new"), true, {}, note("open"), note("saveAs"), note("quit"),
                listOf("Holi" to note("recent Holi"), "Chhath Puja" to note("recent Chhath")), note("autocut"), note("best")))
        }
    }
    var ns = 0L
    /** Poori saaf tasveer (`big` guna). Click aur `place` ke naap hamesha dp me. */
    fun large(): org.jetbrains.skia.Image { settle(6); return scene.render(ns) }

    private fun frame() { ui.run(); scene.render(ns) }
    fun settle(n: Int = 10) = repeat(n) { frame(); ns += 60_000_000L; Thread.sleep(4) }
    /** Asli samay guzarne do (ginti, record ki lambai). */
    fun wait(ms: Int) { val end = System.nanoTime() + ms * 1_000_000L; while (System.nanoTime() < end) { frame(); ns += 16_000_000L; Thread.sleep(12) } }
    private fun event(type: PointerEventType, x: Float, y: Float, down: Boolean = false, right: Boolean = false, ctrl: Boolean = false) {
        scene.sendPointerEvent(type, position = Offset(x * big, y * big), scrollDelta = Offset.Zero, timeMillis = ns / 1_000_000, type = PointerType.Mouse, buttons = PointerButtons(isPrimaryPressed = down && !right, isSecondaryPressed = down && right),
            keyboardModifiers = PointerKeyboardModifiers(isCtrlPressed = ctrl), button = if (type == PointerEventType.Move) null else if (right) PointerButton.Secondary else PointerButton.Primary)
        ns += 30_000_000L; frame()
    }
    /** Tutorial video: khud ki chaal se ungli; tasveer `tick` se. */
    fun finger(type: PointerEventType, x: Float, y: Float, down: Boolean = type == PointerEventType.Press) = scene.sendPointerEvent(type, position = Offset(x * big, y * big), timeMillis = ns / 1_000_000, type = PointerType.Mouse, buttons = PointerButtons(isPrimaryPressed = down), button = if (type == PointerEventType.Move) null else PointerButton.Primary)
    fun tick(): org.jetbrains.skia.Image { ui.run(); val i = scene.render(ns); ns += 33_333_333L; Thread.sleep(2); return i }
    fun move(x: Float, y: Float) { event(PointerEventType.Move, x, y); settle(4) }
    fun click(x: Float, y: Float, right: Boolean = false, ctrl: Boolean = false) { move(x, y); event(PointerEventType.Press, x, y, true, right, ctrl); event(PointerEventType.Release, x, y, false, right, ctrl); settle() }
    /** Der tak dabana. */
    fun hold(x: Float, y: Float) { move(x, y); event(PointerEventType.Press, x, y, true); wait(900); event(PointerEventType.Release, x, y); settle() }
    fun twice(x: Float, y: Float) { move(x, y); repeat(2) { event(PointerEventType.Press, x, y, true); event(PointerEventType.Release, x, y) }; settle() }
    /** (x, y) se (toX, toY) tak; `shot` = beech raaste ki tasveer. */
    fun drag(x: Float, y: Float, toX: Float, toY: Float, shot: String? = null) {
        move(x, y); event(PointerEventType.Press, x, y, true)
        for (k in 1..10) event(PointerEventType.Move, x + (toX - x) * k / 10, y + (toY - y) * k / 10, true)
        if (shot != null) save(shot)
        event(PointerEventType.Release, toX, toY); settle()
    }
    /** Aadi patti ko pahiye se khiskao; `by` > 0 = aage ke tool. */
    fun wheel(x: Float, y: Float, by: Float, down: Float = 0f) {
        move(x, y)
        repeat(10) { scene.sendPointerEvent(PointerEventType.Scroll, position = Offset(x * big, y * big), scrollDelta = Offset(by / 10, down / 10), timeMillis = ns / 1_000_000, type = PointerType.Mouse); ns += 30_000_000L; frame() }
        settle(30)
    }
    /** `text` wali cheez kahan bani hai (nayi line = space); parde ke bahar ho tab bhi. */
    fun place(text: String, last: Boolean = false): Rect? {
        fun walk(n: SemanticsNode): SemanticsNode? = (if (last) n.children.asReversed() else n.children).firstNotNullOfOrNull(::walk)
            ?: n.takeIf { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text.replace('\n', ' ') == text } == true }
        val node = scene.semanticsOwners.toList().asReversed().firstNotNullOfOrNull { walk(it.unmergedRootSemanticsNode) } ?: return null
        return node.positionInRoot.let { Rect(it / big, Size(node.size.width / big, node.size.height / big)) }
    }
    /** Popup ki khisakti qataar se dabba: na dikhe to qataar aage khiskao. */
    fun tile(name: String) {
        fun at() = place(name, last = true)?.takeIf { it.center.x in 12f..w - 12f && it.center.y < h - 38f && it.height > 6f }
        // qataar (baayen-daayen) lambe kadam se, khadi grid chhote kadam se
        val grid = popupTop()?.let { h - it > 300f } == true
        for (k in 0..14) { if (at() != null) break; if (grid) wheel(200f, near("Done", 115f), 0f, 2f) else wheel(200f, near("Done", 115f), 16f) }
        val r = at() ?: error("'$name' qataar me nahi"); click(r.center.x, r.center.y - 30)
    }
    /** Chhote popup ka ruler `by` ank aage: dabane par utna hi khiskata hai (7 dp = 1). `one` = popup me ek hi maan (upar naam ki qataar nahi). */
    /** Adjust: beech wale icon `name` ke neeche ka ruler 0 se `v` tak (ek baar me 25). */
    fun slide(name: String, v: Int) { var left = v; val y = place(name)!!.bottom + 46f; while (left != 0) { val k = left.coerceIn(-25, 25); click(195f + k * 7f, y); left -= k } }
    fun ruler(by: Int, one: Boolean = false) {
        var left = by; val y = near("Done", if (one) 68f else 90f)
        while (left != 0) { val k = left.coerceIn(-25, 25); click(195f + k * 7f, y); left -= k }
    }
    /** Popup ke andar ki unchai naam se: `text` wali line se `by` neeche. Popup upar-neeche khiske to bhi sahi jagah. */
    fun near(text: String, by: Float = 0f, last: Boolean = false): Float {
        fun at() = (place(text, last) ?: error("'$text' popup me nahi")).center.y + by
        // popup chhota hai: cheez neeche chhupi ho to panna khiskao (sabse neeche ki pakki patti khisakti nahi, wahin rahti hai)
        val done = place("Done")?.center?.y ?: return at()
        val top = popupTop()
        if (top != null) {
            // "Done" ab popup ke sabse neeche hai; `near("Done", 90f)` = pehle ki tarah saaman ki unchai (tab naam ki patti upar thi)
            if (done - top < 60f) {   // timeline wala popup: Done upar, uske neeche saaman
                if (text == "Done") return if (by > 20f) top + by - 10.5f + 37f else if (by < -20f) popupBottom()!! - 18f + by + 37f else done + by
                val floor = popupBottom()!! - 60f
                for (k in 0..14) { val was = at(); if (was in done + 27f..floor) break; wheel(200f, (done + floor) / 2, 0f, if (was > floor) 4f else -4f); if (at() == was) break }
                return at()
            }
            if (text == "Done") return if (by > 20f) top + by - 10.5f else done + by
            for (k in 0..14) { val was = at(); if (was in top + 8f..done - 79f) break; wheel(200f, (top + done) / 2, 0f, if (was > done - 79f) 4f else -4f); if (at() == was) break }
            return at()
        }
        val floor = h - 60f
        for (k in 0..14) { val was = at(); if (was in done - 20f..floor) break; wheel(200f, done + 110f, 0f, if (was > floor) 4f else -4f); if (at() == was) break }
        return at()
    }
    /** Khule popup (`ToolSheet`) ka upar ka kinara; band ho to null. */
    fun popupTop(): Float? = popupBox()?.top
    fun popupBottom(): Float? = popupBox()?.bottom
    private fun popupBox(): Rect? {
        fun walk(n: SemanticsNode): SemanticsNode? = n.children.firstNotNullOfOrNull(::walk) ?: n.takeIf { it.config.getOrNull(SemanticsProperties.PaneTitle) != null }
        return scene.semanticsOwners.toList().asReversed().firstNotNullOfOrNull { walk(it.unmergedRootSemanticsNode) }?.let { Rect(it.positionInRoot / big, Size(it.size.width / big, it.size.height / big)) }
    }
    /** Phone: main video ki patti ka beech. */
    val mainY: Float get() {
        fun walk(n: SemanticsNode): SemanticsNode? = n.children.firstNotNullOfOrNull(::walk) ?: n.takeIf { it.config.getOrNull(org.droidhubworld.timeline.ui.mobile.track.MainTrack) != null }
        return scene.semanticsOwners.toList().firstNotNullOf { walk(it.unmergedRootSemanticsNode) }.positionInRoot.y / big + 25f
    }
    fun shows(text: String) = place(text) != null
    /** Screen par likhe saare naam, kram se. */
    fun names(): List<String> { val l = mutableListOf<String>(); fun walk(n: SemanticsNode) { n.config.getOrNull(SemanticsProperties.Text)?.forEach { l += it.text }; n.children.forEach(::walk) }; scene.semanticsOwners.toList().forEach { walk(it.unmergedRootSemanticsNode) }; return l }
    /** Yahi likha kitni jagah hai. */
    fun count(text: String): Int { fun walk(n: SemanticsNode): Int = n.children.sumOf(::walk) + if (n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true) 1 else 0
        return scene.semanticsOwners.toList().sumOf { walk(it.unmergedRootSemanticsNode) } }
    /** Sirf icon wala button, uske bolne wale naam se. */
    fun press(name: String) {
        fun walk(n: SemanticsNode): Rect? = if (n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(name) == true) n.boundsInRoot else n.children.firstNotNullOfOrNull(::walk)
        val r = scene.semanticsOwners.toList().firstNotNullOfOrNull { walk(it.unmergedRootSemanticsNode) } ?: error("'$name' button nahi"); click(r.center.x / big, r.center.y / big); wait(200)
    }
    /** Likhe hue naam par dabao; aadi patti me chhupa ho to pehle khiskao. */
    fun tap(text: String, last: Boolean = false) {
        var at = place(text, last) ?: error("'$text' screen par nahi")
        // neeche ki patti ke baayen 50 dp par band karne ka button hai
        fun hidden() = at.center.x > w - 12 || at.center.x < 12 || at.center.y > h - 70 && at.center.x < 60
        repeat(4) { if (hidden()) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(text, last)!! } }
        click(at.center.x, at.center.y); wait(200)
    }
    /** Phone: chuni cheez ki patti ka tool (zaroorat ho to patti khiska kar). */
    fun tool(name: String) {
        var at = place(name, last = true)?.takeIf { it.center.y > h - 70 } ?: error("'$name' patti me nahi")
        repeat(4) { if (at.center.x !in 60f..w - 12f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }
        click(at.center.x, at.center.y); wait(200)
    }
    fun press(k: Key, ctrl: Boolean = false, meta: Boolean = false, shift: Boolean = false, alt: Boolean = false) {
        for (type in listOf(KeyEventType.KeyDown, KeyEventType.KeyUp)) scene.sendKeyEvent(KeyEvent(k, type, codePoint = 0, isShiftPressed = shift, isMetaPressed = meta, isCtrlPressed = ctrl, isAltPressed = alt))
        settle(6)
    }
    private val awt = javax.swing.JPanel()
    fun type(text: String) {
        for (c in text) scene.sendKeyEvent(KeyEvent(Key.Unknown, KeyEventType.Unknown, codePoint = c.code, nativeEvent = java.awt.event.KeyEvent(awt, java.awt.event.KeyEvent.KEY_TYPED, 0, 0, java.awt.event.KeyEvent.VK_UNDEFINED, c)))
        settle(6)
    }
    fun open(d: Dock, tab: Int = 0) { DeskLayout.open(d, tab); settle(20) }
    fun save(name: String) { settle(4); shot(scene, ns, name) }

    fun check(name: String, ok: Boolean, seen: Any? = "") { println("RESULT ${if (ok) "ok  " else "FAIL"} $name :: $seen"); if (!ok) fails += "$name :: $seen" }
    fun close() { scene.close(); assertTrue(fails.isEmpty(), fails.joinToString("\n")) }
}

/** Editor kholo, kaam karo, band karke galtiyan batao. */
internal fun desk(t: Timeline, os: DeskOs = DeskOs.WINDOWS, w: Int = 1280, h: Int = 800, big: Float = 1f, photo: ByteArray? = null, setup: FakeHost.() -> Unit = {}, body: Desk.() -> Unit) = onUi { Desk(t, os, w, h, big, photo, setup).run { settle(20); try { body() } catch (e: Throwable) { runCatching { scene.close() }; throw e }; close() } }

/** Aisi bass patti jisme `Beats.find` ko theek isi samay beat milein. */
internal fun levelsOf(beats: List<Double>): List<Float> =
    MutableList(((beats.maxOrNull() ?: 0.0) * 100).toInt() + 100) { 0f }.also { levels -> beats.forEach { levels[Math.round(it * 100).toInt()] = 0.5f } }
