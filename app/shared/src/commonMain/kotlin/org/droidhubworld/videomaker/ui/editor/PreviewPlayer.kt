package org.droidhubworld.videomaker.ui.editor

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.produce
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.engine.PreviewClip
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.ui.screens.clipPath
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.time.TimeSource

private const val FPS = 24
private val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic")

/**
 * `from` second se reel chalao. `onFrame(samay, tasveer)`: tasveer null = thehri hui tasveer hi dikhao (photo / frame na mile).
 * Agla scene pehle se mangaya jata hai taki cut par rukna kam ho.
 */
internal suspend fun playReel(engine: Engine, reel: Reel, from: Double, onFrame: (Double, ImageBitmap?) -> Unit) = coroutineScope {
    val starts = TimelineModel.starts(reel)
    fun open(i: Int, local: Double): ReceiveChannel<ByteArray>? {
        val sc = reel.scenes.getOrNull(i) ?: return null
        val path = clipPath(reel, sc)?.takeIf { it.substringAfterLast('.').lowercase() !in PHOTOS } ?: return null
        return produce(capacity = FPS) {
            try {
                engine.previewFrames(path, TimelineModel.sourceTime(sc, local), sc.duration - local, sc.speed) { send(it) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { /* frame na mile to thehri tasveer */ }
        }
    }
    val out = PreviewSound.create?.invoke()
    var i = TimelineModel.sceneAt(reel, from)
    var local = (from - (starts.getOrNull(i) ?: 0.0)).coerceAtLeast(0.0)
    var current = open(i, local)
    // chalne se pehle: poori aawaz aur pehli tasveer taiyar, taki dono saath shuru hon
    val sound = if (out == null) null else try {
        val clips = reel.scenes.map { PreviewClip(clipPath(reel, it).orEmpty(), it.start, it.speed, it.duration) }
        engine.previewAudio(clips, reel.music, from)
    } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    var bytes = current?.receiveCatching()?.getOrNull()
    var received = if (bytes == null) 0 else 1
    try {
        sound?.let { out?.play(it) }
        val mark = TimeSource.Monotonic.markNow()   // aawaz aur tasveer ki ek hi ghadi
        while (i < reel.scenes.size) {
            val length = reel.scenes[i].duration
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
