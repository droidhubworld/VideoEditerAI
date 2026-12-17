package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.host.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

private const val THUMB_SIDE = 280

/**
 * Video ke frame yaad (ffmpeg / retriever baar-baar na chale). Timeline ki chhoti tasveerein chhoti karke rakhi
 * jati hain (poore size ki sainkdon tasveerein phone ko atka deti hain); preview wali thodi si, poore size ki.
 */
private object FrameCache {
    private val small = LinkedHashMap<String, ImageBitmap>()
    private val big = LinkedHashMap<String, ImageBitmap>()
    private val slots = Semaphore(2)   // ek saath zyada decoder kholne se video atakti hai

    fun key(path: String, t: Double, exact: Boolean, full: Boolean) = "$path@$t${if (exact) "x" else ""}${if (full) "f" else ""}"
    fun peek(key: String) = small[key] ?: big[key]

    suspend fun load(host: TimelineHost, path: String, t: Double, exact: Boolean, full: Boolean): ImageBitmap? {
        val key = key(path, t, exact, full)
        peek(key)?.let { return it }
        return slots.withPermit {
            peek(key) ?: runCatching {
                val bytes = if (exact) host.exactFrame(path, t) else host.frame(path, t)
                withContext(Dispatchers.Default) { bytes.decodeToImageBitmap().let { if (full) it else shrink(it) } }
            }.getOrNull()?.also {
                val map = if (full) big else small
                val keep = if (full) 24 else 400
                map[key] = it
                while (map.size > keep) map.remove(map.keys.first())
            }
        }
    }

    private fun shrink(b: ImageBitmap): ImageBitmap {
        val k = THUMB_SIDE.toFloat() / maxOf(b.width, b.height)
        if (k >= 1f) return b
        val size = IntSize((b.width * k).roundToInt().coerceAtLeast(1), (b.height * k).roundToInt().coerceAtLeast(1))
        val out = ImageBitmap(size.width, size.height)
        Canvas(out).drawImageRect(b, IntOffset.Zero, IntSize(b.width, b.height), IntOffset.Zero, size, Paint().apply { filterQuality = FilterQuality.Medium })
        return out
    }
}

private fun rounded(seconds: Double, exact: Boolean) = if (exact) (seconds * 30).roundToInt() / 30.0 else (seconds * 2).roundToInt() / 2.0

/** Dikhne se pehle hi tasveer bana kar rakh lo. */
internal suspend fun preloadFrame(host: TimelineHost, path: String, seconds: Double) {
    FrameCache.load(host, path, rounded(seconds, false), exact = false, full = false)
}

/**
 * `path` ka `seconds` wala frame. Yaad ho to usi pal milta hai (khali dabba nahi jhapakta); naya aane tak pichhla dikhta
 * rahta hai. `full` = preview ke liye poore size ka.
 */
@Composable
internal fun rememberFrame(host: TimelineHost, path: String?, seconds: Double, exact: Boolean = false, full: Boolean = exact): ImageBitmap? {
    val t = rounded(seconds, exact)
    val ready = path?.let { FrameCache.peek(FrameCache.key(it, t, exact, full)) }
    var shown by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    if (ready != null) SideEffect { shown = ready }
    LaunchedEffect(path, t) {
        if (path == null) { shown = null; return@LaunchedEffect }
        if (ready != null) return@LaunchedEffect
        if (shown != null) delay(120)   // tezi se scrub: beech ke frame mat banao
        FrameCache.load(host, path, t, exact, full)?.let { shown = it }
    }
    return ready ?: shown
}
