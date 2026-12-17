package org.droidhubworld.timeline.preview

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.time.TimeSource

private const val FPS = 24
private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic")

/**
 * `from` second se timeline chalao. `onFrame(samay, tasveer)`: tasveer null = thehri hui tasveer hi dikhao (photo / frame na mile).
 * Agla scene pehle se mangaya jata hai taki cut par rukna kam ho.
 */
internal suspend fun playReel(host: TimelineHost, timeline: Timeline, from: Double, muted: Boolean = false, onFrame: (Double, ImageBitmap?) -> Unit) = coroutineScope {
    if (timeline.clips.isEmpty()) return@coroutineScope
    val starts = TimelineModel.starts(timeline)
    fun open(i: Int, local: Double): ReceiveChannel<ByteArray>? {
        val sc = timeline.clips.getOrNull(i) ?: return null
        val path = host.resolve(timeline, sc.source)?.takeIf { it.substringAfterLast('.').lowercase() !in PHOTOS } ?: return null
        return produce(capacity = FPS) {
            try {
                host.previewFrames(path, TimelineModel.sourceTime(sc, local), sc.duration - local, sc.speed) { send(it) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { /* frame na mile to thehri tasveer */ }
        }
    }
    val out = if (muted) null else PreviewSound.create?.invoke()
    var i = TimelineModel.sceneAt(timeline, from)
    var local = (from - (starts.getOrNull(i) ?: 0.0)).coerceAtLeast(0.0)
    var current = open(i, local)
    // chalne se pehle: poori aawaz aur pehli tasveer taiyar, taki dono saath shuru hon
    val sound = if (out == null) null else try {
        val clips = timeline.clips.map { PreviewClip(host.resolve(timeline, it.source).orEmpty(), it.start, it.speed, it.duration, it.volume) }
        val voices = timeline.voices.mapNotNull { v -> host.resolve(timeline, v.source)?.let { v.copy(source = it) } }
        host.previewAudio(clips, timeline.music, from, voices)
    } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    var bytes = current?.receiveCatching()?.getOrNull()
    var received = if (bytes == null) 0 else 1
    try {
        sound?.let { out?.play(it) }
        val mark = TimeSource.Monotonic.markNow()   // aawaz aur tasveer ki ek hi ghadi
        while (i < timeline.clips.size) {
            val length = timeline.clips[i].duration
            val next = open(i + 1, 0.0)
            var picture: ImageBitmap? = null
            var decoded: ByteArray? = null
            var k = 0
            while (local + k.toDouble() / FPS < length) {
                val at = starts[i] + local + k.toDouble() / FPS
                val wait = ((at - from) * 1000).toLong() - mark.elapsedNow().inWholeMilliseconds
                if (wait > 0) delay(wait)
                while (received <= k) { bytes = current?.tryReceive()?.getOrNull() ?: break; received++ }
                if (wait > -100) {   // bahut peeche ho to tasveer chhodo, aawaz ke saath raho
                    val b = bytes
                    if (b != null && b !== decoded) { runCatching { b.decodeToImageBitmap() }.getOrNull()?.let { picture = it }; decoded = b }
                    onFrame(at, picture)
                }
                k++
            }
            current?.cancel()
            current = next
            bytes = null
            received = 0
            local = 0.0
            i++
        }
    } finally {
        out?.stop()
    }
}
