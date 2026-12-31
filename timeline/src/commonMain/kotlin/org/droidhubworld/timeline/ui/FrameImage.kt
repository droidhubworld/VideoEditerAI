package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.model.CanvasBack
import org.droidhubworld.timeline.model.textureBytes
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.Stickers
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.ExportSettings
import org.droidhubworld.timeline.model.isVideo
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.droidhubworld.timeline.host.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorFilter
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
internal object FrameCache {
    private val small = LinkedHashMap<String, ImageBitmap>()
    private val big = LinkedHashMap<String, ImageBitmap>()
    private val slots = Semaphore(2)   // ek saath zyada decoder kholne se video atakti hai

    fun key(path: String, t: Double, exact: Boolean, full: Boolean) = "$path@$t${if (exact) "x" else ""}${if (full) "f${PreviewQuality.width}" else ""}"
    fun peek(key: String) = small[key] ?: big[key]

    suspend fun load(host: TimelineHost, path: String, t: Double, exact: Boolean, full: Boolean): ImageBitmap? {
        val key = key(path, t, exact, full)
        peek(key)?.let { return it }
        return slots.withPermit {
            peek(key) ?: runCatching {
                val bytes = if (exact) host.exactFrame(path, t) else if (full) host.previewFrame(path, t) else host.frame(path, t)
                withContext(Dispatchers.Default) { bytes.decodeToImageBitmap().let { if (full) it else shrink(it) } }
            }.getOrNull()?.also {
                val map = if (full) big else small
                val keep = if (full) 24 else 400
                map[key] = it
                while (map.size > keep) map.remove(map.keys.first())
            }
        }
    }

    private val pictures = LinkedHashMap<String, ImageBitmap>()
    fun picture(path: String) = pictures[path]
    suspend fun loadPicture(host: TimelineHost, path: String): ImageBitmap? = pictures[path]
        ?: runCatching { val bytes = when { Stickers.isSticker(path) -> Stickers.bytes(path); path.startsWith("tex:") -> CanvasBack.textureBytes(path.drop(4)); else -> host.image(path) }; withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } }.getOrNull()
            ?.also { pictures[path] = it; while (pictures.size > 20) pictures.remove(pictures.keys.first()) }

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

/** `Blend.IDS` -> Compose; anjaan = seedha upar. */
internal fun blendOf(id: String) = when (id) {
    "overlay" -> BlendMode.Overlay; "screen" -> BlendMode.Screen; "multiply" -> BlendMode.Multiply
    "lighten" -> BlendMode.Lighten; "darken" -> BlendMode.Darken; "hardlight" -> BlendMode.Hardlight; else -> BlendMode.SrcOver
}

/** Video / photo ki chaudai / unchai; na khule to null. */
internal suspend fun frameShape(host: TimelineHost, path: String, seconds: Double): Float? =
    FrameCache.load(host, path, rounded(seconds, false), exact = false, full = false)?.let { it.width.toFloat() / it.height }

/** Chuna hua ratio; "Original" ho to pehle video ke sabse paas wala. */
internal suspend fun ratioFor(host: TimelineHost, t: Timeline, ratio: String): String? =
    if (ratio != ExportSettings.ORIGINAL) ratio else t.clips.firstOrNull()?.let { c -> host.resolve(t, c.source)?.let { frameShape(host, it, c.start) } }?.let(ExportSettings::nearest)

/** Dikhne se pehle hi tasveer bana kar rakh lo. */
internal suspend fun preloadFrame(host: TimelineHost, path: String, seconds: Double, full: Boolean = false) {
    FrameCache.load(host, path, rounded(seconds, false), exact = false, full = full)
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
    LaunchedEffect(path, t, if (full) PreviewQuality.width else 0) {
        if (path == null) { shown = null; return@LaunchedEffect }
        if (ready != null) return@LaunchedEffect
        if (shown != null) delay(120)   // tezi se scrub: beech ke frame mat banao
        FrameCache.load(host, path, t, exact, full)?.let { shown = it }
    }
    return ready ?: shown
}

/** Overlay ki poori tasveer (paardarshita ke saath). */
@Composable
internal fun rememberPicture(host: TimelineHost, path: String?): ImageBitmap? {
    var shown by remember(path) { mutableStateOf(path?.let(FrameCache::picture)) }
    LaunchedEffect(path) { if (path != null && shown == null) shown = FrameCache.loadPicture(host, path) }
    return shown
}

/** Overlay ki tasveer: sticker library ke andar se, baaki host ki file. */
@Composable
internal fun rememberOverlayPicture(host: TimelineHost, timeline: Timeline, source: String, at: Double = 0.0): ImageBitmap? {
    val path = if (Stickers.isSticker(source)) source else host.resolve(timeline, source)
    return if (Overlay(source).isVideo) rememberFrame(host, path, at, full = true) else rememberPicture(host, path)
}

/** Sticker ho to sheet ka `frame` wala dabba, warna poori tasveer. */
internal fun DrawScope.drawPicture(picture: ImageBitmap, sticker: Boolean, frame: Int, left: Int, top: Int, width: Int, height: Int, alpha: Float = 1f,
    window: CropRect = CropRect(), color: ColorFilter? = null, blend: BlendMode = BlendMode.SrcOver) {
    val w = if (sticker) picture.width / Stickers.COLUMNS else picture.width
    val h = if (sticker) picture.height / Stickers.COLUMNS else picture.height
    val src = if (sticker) IntOffset(frame % Stickers.COLUMNS * w, frame / Stickers.COLUMNS * h) else IntOffset.Zero
    val cw = (w * window.w).toInt().coerceAtLeast(1); val ch = (h * window.h).toInt().coerceAtLeast(1)
    val cut = IntOffset(src.x + (w * window.x).toInt(), src.y + (h * window.y).toInt())
    drawImage(picture, srcOffset = cut, srcSize = IntSize(cw, ch), dstOffset = IntOffset(left, top), dstSize = IntSize(width.coerceAtLeast(1), height.coerceAtLeast(1)), alpha = alpha, colorFilter = color, blendMode = blend)
}
