package org.droidhubworld.timeline.ui

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.preview.alphaBitmap
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Cut out ke pade hue mask (video ke har 1/8 second ka ek). GL thread bhi yahin se padhta hai, isliye soochi har baar nayi banti hai. */
internal object MatteStore {
    private const val KEEP = 60
    @kotlin.concurrent.Volatile private var all: Map<String, ImageBitmap> = emptyMap()

    fun has(path: String, index: Int) = Cutout.folder(path) + "/" + Cutout.name(index) in all
    /** `seconds` ka mask; wo na aaya ho to zyada se zyada chauthai second door wala. */
    fun near(path: String, seconds: Double): ImageBitmap? {
        val i = Cutout.index(path, seconds); val now = all; val folder = Cutout.folder(path) + "/"
        for (d in listOf(0, -1, 1, -2, 2)) now[folder + Cutout.name(maxOf(0, i + d))]?.let { return it }
        return null
    }
    fun put(path: String, index: Int, image: ImageBitmap) { all = LinkedHashMap(all).also { it[Cutout.folder(path) + "/" + Cutout.name(index)] = image; while (it.size > KEEP) it.remove(it.keys.first()) } }
    /** Mask dobara bane: purane bhoolo. */
    fun forget(path: String) { val folder = Cutout.folder(path) + "/"; all = all.filterKeys { !it.startsWith(folder) } }
}

/** Playhead se itne mask aage tak pehle se padh lo (1.5 second). */
private const val AHEAD = 12

/**
 * Cut out ka is pal wala mask; naya aane tak pichhla dikhta hai. null = `on` nahi ya mask bana hi nahi.
 * Padhne wala ek hi, bina ruke: pehle har naye pal par adhoora kaam radd ho jata tha, to dheeme phone par chalte video me mask kabhi badalta hi nahi tha.
 */
@Composable
internal fun rememberMatte(host: TimelineHost, path: String?, seconds: Double, on: Boolean, version: Int = 0): ImageBitmap? {
    if (!on || path == null) return null
    var shown by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    val at by rememberUpdatedState(Cutout.index(path, seconds))
    var loaded by remember(path) { mutableStateOf(0) }
    LaunchedEffect(path, version) {
        if (version > 0) MatteStore.forget(path)
        val missing = HashSet<Int>()   // jo file hai hi nahi
        var last = -1
        while (true) {
            val i = at
            if (i != last) { missing.clear(); last = i }
            val next = (i..(if (Cutout.isPhoto(path)) i else i + AHEAD)).firstOrNull { it !in missing && !MatteStore.has(path, it) }
            if (next == null) { snapshotFlow { at }.first { it != i }; continue }
            val image = runCatching { host.matte(path, next.toDouble() / Cutout.FPS)?.let { bytes -> withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } } }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
            if (image == null) missing += next else { MatteStore.put(path, next, image); loaded++ }
        }
    }
    loaded   // naya mask aate hi dobara dekho
    return MatteStore.near(path, seconds)?.also { shown = it } ?: shown
}

/** Tasveer me sirf mask wala hissa. */
internal fun cutImage(image: ImageBitmap, matte: ImageBitmap): ImageBitmap {
    val out = ImageBitmap(image.width, image.height, ImageBitmapConfig.Argb8888, true)
    val canvas = Canvas(out)
    canvas.drawImage(image, androidx.compose.ui.geometry.Offset.Zero, Paint())
    canvas.drawImageRect(matte, IntOffset.Zero, IntSize(matte.width, matte.height), IntOffset.Zero, IntSize(image.width, image.height),
        Paint().apply { blendMode = BlendMode.DstIn; filterQuality = FilterQuality.Low })
    return out
}

private val shapes = LinkedHashMap<String, ImageBitmap>()

/** Mask ka aakar (`Mask.alphas`), cut out ka mask ho to usme se. `ratio` = tasveer chaudai / unchai. */
@Composable
internal fun rememberMasked(mask: String, ratio: Float?, cut: ImageBitmap?): ImageBitmap? {
    if (mask.isEmpty() || ratio == null) return cut
    return remember(mask, ratio, cut) {
        val shape = shapes[mask + ratio] ?: Mask.parse(mask)?.let { m ->
            val w = if (ratio >= 1f) 256 else (256 * ratio).toInt().coerceAtLeast(16)
            val h = if (ratio >= 1f) (256 / ratio).toInt().coerceAtLeast(16) else 256
            alphaBitmap(w, h, m.alphas(w, h))
        }?.also { shapes[mask + ratio] = it; while (shapes.size > 40) shapes.remove(shapes.keys.first()) }
        when {
            shape == null -> cut
            cut == null -> shape
            else -> cutImage(shape, cut)
        }
    }
}
