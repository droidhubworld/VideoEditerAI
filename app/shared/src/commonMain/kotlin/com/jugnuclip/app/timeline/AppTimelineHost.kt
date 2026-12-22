package com.jugnuclip.app.timeline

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
class AppTimelineHost(private val engine: Engine, private val folder: String) : TimelineHost {
    override fun resolve(timeline: Timeline, source: String) = clipPath(timeline.toReel(), Scene(video = source))
    override suspend fun frame(path: String, seconds: Double) = engine.thumbnail(path, seconds)
    override suspend fun audioLength(path: String) = runCatching { engine.mediaDuration(path) }.getOrNull()
    override suspend fun beats(path: String) = runCatching { engine.beats(path) }.getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it; emptyList() }
    override suspend fun pcm(path: String, from: Double, seconds: Double) = engine.pcm(path, from, seconds)
    override suspend fun clipsFrom(paths: List<String>) = importClips(engine, paths)
    override fun buzz() = engine.buzz()
    override suspend fun showInFolder(path: String) = engine.revealFile(path)
    override fun message(text: String) = com.jugnuclip.app.showToast(text)
    override fun maxExportHeight() = engine.maxExportHeight()
    override val canMakeFiles get() = engine.canMakeFiles
    override val canReverse get() = engine.canReverse

    override suspend fun exactFrame(path: String, seconds: Double) = engine.frameAt(path, seconds)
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

    override suspend fun reverse(path: String, start: Double, seconds: Double, onProgress: (Int) -> Unit): String? {
        val dest = mediaFolder(folder) ?: return null
        return engine.reverseClip(dest, path, start, seconds, onProgress)
    }

    override suspend fun still(path: String, seconds: Double) = mediaFolder(folder)?.let { engine.still(it, path, seconds) }

    override suspend fun cutoutDownload() = engine.cutoutDownload()
    override suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit) = engine.cutout(path, from, seconds, onProgress)

    override suspend fun matte(path: String, seconds: Double) = engine.matte(path, seconds)

    override suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? {
        val dest = mediaFolder(folder) ?: return null
        return engine.processAudio(dest, path, effects, onProgress)
    }

    /** `captions` tool (desktop: Tools/captions.py, phone: CaptionsTool) chalao aur uski files padho. */
    override suspend fun transcribe(parts: List<SpeechPart>, language: String, translate: Boolean, onProgress: (Int) -> Unit): List<List<Caption>>? {
        // project ke andar (desktop server aur phone dono padh-likh sakte hain); `work` cleanup me hat jata hai
        val out = if (folder.isNotBlank()) "${folder.trimEnd('/')}/work/captions" else engine.inputFolder("captions", clear = true) ?: return null
        val job = engine.startJob("captions", listOf("--out", out, "--lang", language) + (if (translate) listOf("--translate") else emptyList()) +
            parts.flatMap { listOf("--part", it.from.toString(), it.length.toString(), it.path) })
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
        if (engine.job(job.id).status != "done") error(error ?: "captions")
        val segments = Json.parseToJsonElement(engine.readText("$out/c0.json")).jsonObject["segments"]?.jsonArray.orEmpty()
        return Captions.unjoin(segments.map { val o = it.jsonObject; Caption(o["start"]!!.jsonPrimitive.double, o["end"]!!.jsonPrimitive.double, o["text"]!!.jsonPrimitive.content.trim()) }, parts)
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
