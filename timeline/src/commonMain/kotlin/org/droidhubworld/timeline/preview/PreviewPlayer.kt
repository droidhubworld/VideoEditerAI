package org.droidhubworld.timeline.preview

import org.droidhubworld.timeline.model.SpeedCurve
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
                var at = 0.0   // curve ho to barabar speed wale tukde ek ke baad ek
                for ((from, speed, length) in SpeedCurve.pieces(sc.start, sc.speed, sc.duration, sc.curve)) {
                    val skip = maxOf(0.0, local - at); at += length
                    if (skip < length - 0.01) host.previewFrames(path, from + skip * speed, length - skip, speed) { send(it) }
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { /* frame na mile to thehri tasveer */ }
        }
    }
    val out = if (muted) null else PreviewSound.create?.invoke()
    var i = TimelineModel.sceneAt(timeline, from)
    var local = (from - (starts.getOrNull(i) ?: 0.0)).coerceAtLeast(0.0)
    var current = open(i, local)
    // chalne se pehle: aawaz ka pehla tukda aur pehli tasveer taiyar, taki dono saath shuru hon; baaki aawaz chalte-chalte
    val ready = CompletableDeferred<Unit>()
    val sound = if (out == null) null else launch { try {
        val clips = timeline.clips.flatMap { c ->
            val pieces = SpeedCurve.pieces(c.start, c.speed, c.duration, c.curve)
            var begin = 0.0
            pieces.mapIndexed { n, (start, speed, length) -> PreviewClip(host.resolve(timeline, c.source).orEmpty(), start, speed, length, c.volume,
                if (n == 0) c.fadeIn else 0.0, if (n == pieces.lastIndex) c.fadeOut else 0.0,
                if (pieces.size == 1) c.sound else SoundTune.slice(c.sound, begin, begin + length)).also { begin += length } }
        }
        val voices = timeline.voices.filter { !it.muted }.mapNotNull { v -> host.resolve(timeline, v.source)?.let { v.copy(source = it) } }
        host.previewAudio(clips, timeline.music, from, voices, timeline.limiter) { out.feed(it); ready.complete(Unit) }
    } catch (e: CancellationException) { throw e } catch (e: Exception) { /* bina aawaz chalao */ } finally { ready.complete(Unit) } }
    var bytes = current?.receiveCatching()?.getOrNull()
    var received = if (bytes == null) 0 else 1
    try {
        if (sound != null) ready.await()
        out?.start()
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
        sound?.cancel()
        out?.stop()
    }
}
