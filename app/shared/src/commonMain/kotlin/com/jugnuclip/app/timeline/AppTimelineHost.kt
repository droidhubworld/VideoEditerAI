package com.jugnuclip.app.timeline

import org.droidhubworld.timeline.model.Compound
import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.host.VoiceRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.Caption
import org.droidhubworld.timeline.model.Captions
import org.droidhubworld.timeline.model.SpeechPart
import com.jugnuclip.app.model.EngineEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.MediaKind
import org.droidhubworld.timeline.host.PreviewClip
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.model.Scene
import com.jugnuclip.app.ui.components.PickerDialog
import com.jugnuclip.app.ui.screens.clipPath
import com.jugnuclip.app.ui.state.FormMemory

/** Editor library ko is app ka engine aur file chooser dena. */
class AppTimelineHost(private val engine: Engine, private val folder: String, private val toolsGate: suspend () -> Boolean = { true }) : TimelineHost {
    override fun resolve(timeline: Timeline, source: String) = clipPath(timeline.toReel(), Scene(video = source))
    override suspend fun frame(path: String, seconds: Double) = engine.thumbnail(path, seconds)
    override suspend fun phoneSongs(ask: Boolean) = MultiPick.songs.let { if (it == null) emptyList() else it(ask) }
    override suspend fun takeSong(song: org.droidhubworld.timeline.host.PhoneSong, keep: Boolean) =
        MultiPick.takeSong?.invoke(song, if (keep) folder.takeIf { it.isNotBlank() }?.let { it.trimEnd('/') + "/input/music" } else null)?.also { p -> runCatching { engine.allowFolder(p.substringBeforeLast('/')) } }
    override fun blankPicture() = folder.takeIf { it.isNotBlank() }?.let { it.trimEnd('/') + "/input/draw/" + org.droidhubworld.timeline.model.Ending.FILE }?.takeIf { MultiPick.blank?.invoke(it) == true }
    override fun colorPicture(hex: String, format: String): String? {
        val rgb = hex.removePrefix("#").toIntOrNull(16) ?: return null; val (w, h) = org.droidhubworld.timeline.model.FrameSize.of(format)
        return folder.takeIf { it.isNotBlank() }?.let { it.trimEnd('/') + "/input/draw/" + org.droidhubworld.timeline.model.ColorClip.file(hex, format) }
            ?.takeIf { MultiPick.paint?.invoke(it, rgb, w, h) == true }
    }
    override fun hear(path: String, onEnd: () -> Unit) = MultiPick.hear?.invoke(path, onEnd)
    override suspend fun saveDrawing(name: String, picture: ByteArray, map: ByteArray, notes: String): String? {
        val write = MultiPick.write ?: return null; val path = (folder.takeIf { it.isNotBlank() } ?: return null).trimEnd('/') + "/input/draw/" + name
        return path.takeIf { write(org.droidhubworld.timeline.model.Drawing.map(path), map) && write(org.droidhubworld.timeline.model.Drawing.notes(path), notes.encodeToByteArray()) && write(path, picture) }
    }
    override suspend fun audioLength(path: String) = runCatching { engine.mediaDuration(path) }.getOrNull()
    override suspend fun beatLevels(path: String) = runCatching { engine.beatLevels(path) }.getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it; emptyList() }
    override suspend fun pcm(path: String, from: Double, seconds: Double) = engine.pcm(path, from, seconds)
    override suspend fun clipsFrom(paths: List<String>) = importClips(engine, paths)
    override fun buzz() = engine.buzz()
    override suspend fun showInFolder(path: String) = engine.revealFile(path)
    override fun message(text: String) = com.jugnuclip.app.showToast(text)
    override fun maxExportHeight() = engine.maxExportHeight()
    override val canMakeFiles get() = engine.canMakeFiles
    override fun canRemake(how: String) = engine.canRemake(how)

    override suspend fun exactFrame(path: String, seconds: Double) = engine.frameAt(path, seconds)
    override suspend fun previewFrame(path: String, seconds: Double) = engine.previewFrame(path, seconds)
    override var previewWidth: Int
        get() = engine.previewWidth
        set(value) { engine.previewWidth = value }
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) =
        engine.previewFrames(path, from, seconds, speed, onFrame)
    override suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice>, limiter: Boolean, onSound: suspend (ByteArray) -> Unit) = engine.previewAudio(clips, music, from, voices, limiter, onSound)

    override suspend fun mediaLibrary(timeline: Timeline): List<String> {
        val raw = timeline.toReel().raw ?: return emptyList()
        return engine.listFiles(raw).items.filter { it.kind == "video" }.map { it.name }
    }

    override suspend fun pickClips(timeline: Timeline) = MultiPick.handler?.let { handler ->
        // GIF ko video banakar (phone par) taaki chalta hua overlay bane; na bane to tasveer hi rehti hai
        importClips(engine, handler(mediaFolder(folder), false).map { p ->
            if (p.lowercase().endsWith(".gif")) mediaFolder(folder)?.let { d -> runCatching { engine.gifToVideo(d, p) }.getOrNull() } ?: p else p
        })
    }

    override suspend fun clipsOf(timeline: Timeline, sources: List<String>) = sources.map { s -> clipFor(s, resolve(timeline, s)?.let { runCatching { engine.mediaDuration(it) }.getOrNull() }) }

    override suspend fun remake(path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? {
        val dest = mediaFolder(folder) ?: return null
        return engine.remake(dest, path, start, seconds, how, onProgress)
    }

    override val lightCopies get() = engine.lightCopies
    override suspend fun lightCopy(path: String, onProgress: (Int) -> Unit) = runCatching { engine.lightCopy(path, onProgress) }.getOrDefault(false)
    override suspend fun dropLightCopies() { runCatching { engine.dropLightCopies() } }

    override suspend fun still(path: String, seconds: Double) = mediaFolder(folder)?.let { engine.still(it, path, seconds) }
    override val canTemplate get() = engine.canTemplate
    override suspend fun saveTemplate(t: Timeline, name: String, slots: List<org.droidhubworld.timeline.model.Molds.Slot>, sound: Boolean): Boolean {
        val named = org.droidhubworld.timeline.model.Molds.rename(t, slots.withIndex().associate { (i, x) -> x.source to org.droidhubworld.timeline.model.Molds.name(i, x.video) })
        return engine.saveTemplate(folder, name, named.toReel().toJson(), t.totalSeconds, slots.map { x -> x.copy(source = resolve(t, x.source) ?: x.source) })
    }
    override val canSaveFrame get() = engine.canSaveFrame
    override fun canSaveSound(type: String) = engine.canSaveSound(type)
    override suspend fun saveSound(path: String, from: Double, seconds: Double, type: String, onProgress: (Int) -> Unit) = engine.saveSound(path, from, seconds, type, path.substringAfterLast('/').substringBeforeLast('.') + "_audio", onProgress)
    override suspend fun saveFrame(path: String, seconds: Double) = engine.saveFrame(path, seconds)

    override suspend fun cutoutDownload() = engine.cutoutDownload()
    override suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit) = engine.cutout(path, from, seconds, onProgress)

    override suspend fun followReady(path: String, from: Double, seconds: Double) = engine.followReady(path, from, seconds)
    override suspend fun follow(path: String, from: Double, seconds: Double, marks: List<org.droidhubworld.timeline.model.Marked>, onProgress: (Int) -> Unit) = engine.follow(path, from, seconds, marks, onProgress)
    override suspend fun matte(path: String, seconds: Double) = engine.matte(path, seconds)

    override suspend fun moments(path: String, seconds: Double, taken: List<ClosedFloatingPointRange<Double>>, onProgress: (Int) -> Unit): List<Double> = try {
        val m = Watched.of(path) ?: run { val long = engine.mediaDuration(path) ?: return emptyList(); val l = engine.look(path, org.droidhubworld.timeline.model.BeatReel.spans(long), org.droidhubworld.timeline.model.Casting.STEP, 1.5, onProgress); org.droidhubworld.timeline.model.Casting.Media(path, long, l.frames, l.faces).also { Watched.keep(path, it) } }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { org.droidhubworld.timeline.model.Casting.best(m, seconds, taken = taken) }
    } catch (e: Exception) { if (e is CancellationException) throw e; emptyList() }
    override val canTest get() = engine.canTest
    override suspend fun tests() = engine.tests()
    override suspend fun testResult(id: String, status: String) = engine.testResult(id, status)
    override suspend fun say(text: String, hindi: Boolean) = engine.say(text, hindi)
    override suspend fun speakers() = runCatching { engine.speakers() }.getOrElse { if (it is CancellationException) throw it; emptyList() }
    override suspend fun speak(text: String, speaker: String, rate: Double) = mediaFolder(folder)?.let { engine.speak(it, text, speaker, rate) }
    override suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? {
        val dest = mediaFolder(folder) ?: return null
        return engine.processAudio(dest, path, effects, onProgress)
    }

    /** `captions` tool (desktop: Tools/captions.py, phone: CaptionsTool) chalao aur uski files padho. */
    override suspend fun transcribe(parts: List<SpeechPart>, language: String, translate: Boolean, onProgress: (Int) -> Unit): List<List<Caption>>? {
        // project ke andar (desktop server aur phone dono padh-likh sakte hain); `work` cleanup me hat jata hai
        val out = if (folder.isNotBlank()) "${folder.trimEnd('/')}/work/captions" else engine.inputFolder("captions", clear = true) ?: return null
        run("captions", listOf("--out", out, "--lang", language) + (if (translate) listOf("--translate") else emptyList()) +
            parts.flatMap { listOf("--part", it.from.toString(), it.length.toString(), it.path) }, onProgress)
        val segments = Json.parseToJsonElement(engine.readText("$out/c0.json")).jsonObject["segments"]?.jsonArray.orEmpty()
        return Captions.unjoin(segments.map { val o = it.jsonObject; Caption(o["start"]!!.jsonPrimitive.double, o["end"]!!.jsonPrimitive.double, o["text"]!!.jsonPrimitive.content.trim()) }, parts)
    }

    override val canFold get() = folder.isNotBlank()
    override suspend fun fold(inner: Timeline, name: String, onProgress: (Int) -> Unit): String? {
        if (!canFold) return null
        val dir = "${folder.trimEnd('/')}/${Compound.FOLDER}/${name.ifEmpty { "c" + inner.toReel().toJson().hashCode().toUInt().toString(16) }}"
        // apna folder alag hai: adhoore naam poore pate me
        fun full(source: String) = resolve(inner, source) ?: source
        val whole = inner.copy(clips = inner.clips.map { it.copy(source = full(it.source)) }, overlays = inner.overlays.map { it.copy(source = full(it.source)) })
        engine.writeText("$dir/reel.json", whole.toReel().toJson())
        run("makereel", listOf(dir), onProgress)
        return "$dir/final.mp4"
    }
    override suspend fun unfold(source: String) = readText(source.substringBeforeLast('/') + "/reel.json")?.let { runCatching { com.jugnuclip.app.model.Reel.parse(it).toTimeline() }.getOrNull() }

    /** Kaam chalao aur khatam hone tak ruko; rad karne par wo bhi rukta hai. */
    private suspend fun run(script: String, args: List<String>, onProgress: (Int) -> Unit) {
        // phone ka export apna hai; baaki sabko utre hue auzaar chahiye. Nahi hain to download poochha gaya, ye kaam chup-chaap ruke
        if ((script == "captions" || !com.jugnuclip.app.ui.components.isPhone) && !toolsGate()) throw CancellationException("tools")
        val job = engine.startJob(script, args)
        var error: String? = null
        try {
            engine.events(job.id).collect { e ->
                if (e is EngineEvent.Progress) onProgress((e.fraction * 100).toInt())
                if (e is EngineEvent.Error) error = e.text
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { runCatching { engine.stop(job.id) } }
            throw e
        }
        if (engine.job(job.id).status != "done") error(error ?: script)
    }

    override val recorder: VoiceRecorder? get() = VoiceCapture.mic?.let { mic ->
        object : VoiceRecorder {
            override suspend fun start(timeline: Timeline): Boolean {
                val dir = if (folder.isNotBlank()) "${folder.trimEnd('/')}/input/voice" else engine.inputFolder("voice", clear = false) ?: return false
                return mic.start(dir)
            }
            override fun stop() = mic.stop()
            override fun discard() = mic.discard()
            override val inputs get() = mic.inputs
            override var input by mic::input
            override val level get() = mic.level
        }
    }

    override suspend fun recordings(): List<String> {
        val dir = if (folder.isNotBlank()) "${folder.trimEnd('/')}/input/voice" else return emptyList()
        // abhi kuchh record na hua ho to folder hi nahi hota
        return runCatching { engine.listFiles(dir).items.filter { it.kind == "audio" }.map { it.path }.sorted() }.getOrElse { if (it is CancellationException) throw it; emptyList() }
    }

    override suspend fun sounds() = runCatching { engine.sounds() }.getOrElse { if (it is CancellationException) throw it; emptyList() }

    override suspend fun pickFiles(types: Set<String>): List<String>? = MultiPick.files?.invoke(types)?.also { picked ->
        picked.map { it.substringBeforeLast('/') }.distinct().forEach { runCatching { engine.allowFolder(it) } }
    }

    override suspend fun readText(path: String) = runCatching { engine.readText(path) }.getOrElse { if (it is CancellationException) throw it; null }

    override fun recall(key: String) = FormMemory.map["editor.$key"]
    override fun keep(key: String, value: String) { FormMemory.map["editor.$key"] = value; FormMemory.requestSave() }

    override suspend fun image(path: String) = engine.imageBytes(path)

    override suspend fun pickImages(timeline: Timeline): List<String>? {
        val handler = MultiPick.handler ?: return null
        val picked = handler(mediaFolder(folder), true).filter { it.substringAfterLast('.').lowercase() in PHOTOS }
        picked.map { it.substringBeforeLast('/') }.distinct().forEach { runCatching { engine.allowFolder(it) } }
        return picked
    }

    @Composable
    override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {
        val reel = timeline.toReel()
        val scope = rememberCoroutineScope()
        // chuni file ke folder ko ijazat, warna preview use padh nahi paata
        fun allowThen(p: String) { scope.launch { runCatching { engine.allowFolder(p.substringBeforeLast('/')) }; onPick(p) } }
        if (kind == MediaKind.MUSIC) PickerDialog(engine, false, setOf("audio"), reel.music, ::allowThen, onClose)
        else PickerDialog(engine, false, if (kind == MediaKind.IMAGE) setOf("image") else setOf("video", "image"), reel.raw, { p ->
            val raw = reel.raw?.trimEnd('/')
            onPick(if (raw != null && p.startsWith("$raw/")) p.removePrefix("$raw/") else p)
        }, onClose)
    }
}
