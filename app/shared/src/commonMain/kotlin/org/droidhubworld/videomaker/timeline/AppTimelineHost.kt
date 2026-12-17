package org.droidhubworld.videomaker.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.MediaKind
import org.droidhubworld.timeline.host.PreviewClip
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.model.Scene
import org.droidhubworld.videomaker.ui.components.PickerDialog
import org.droidhubworld.videomaker.ui.screens.clipPath

/** Editor library ko is app ka engine aur file chooser dena. */
class AppTimelineHost(private val engine: Engine, private val folder: String) : TimelineHost {
    override fun resolve(timeline: Timeline, source: String) = clipPath(timeline.toReel(), Scene(video = source))
    override suspend fun frame(path: String, seconds: Double) = engine.thumbnail(path, seconds)
    override fun message(text: String) = org.droidhubworld.videomaker.showToast(text)

    override suspend fun exactFrame(path: String, seconds: Double) = engine.frameAt(path, seconds)
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) =
        engine.previewFrames(path, from, seconds, speed, onFrame)
    override suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double) = engine.previewAudio(clips, music, from)

    override suspend fun mediaLibrary(timeline: Timeline): List<String> {
        val raw = timeline.toReel().raw ?: return emptyList()
        return engine.listFiles(raw).items.filter { it.kind == "video" }.map { it.name }
    }

    override suspend fun pickClips(timeline: Timeline) = MultiPick.handler?.let { importClips(engine, it(mediaFolder(folder))) }

    @Composable
    override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {
        val reel = timeline.toReel()
        val scope = rememberCoroutineScope()
        // chuni file ke folder ko ijazat, warna preview use padh nahi paata
        fun allowThen(p: String) { scope.launch { runCatching { engine.allowFolder(p.substringBeforeLast('/')) }; onPick(p) } }
        if (kind == MediaKind.MUSIC) PickerDialog(engine, false, setOf("audio"), reel.music, ::allowThen, onClose)
        else PickerDialog(engine, false, setOf("video", "image"), reel.raw, { p ->
            val raw = reel.raw?.trimEnd('/')
            onPick(if (raw != null && p.startsWith("$raw/")) p.removePrefix("$raw/") else p)
        }, onClose)
    }
}
