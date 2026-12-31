package org.droidhubworld.timeline.ui

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import org.droidhubworld.timeline.model.CutStroke
import org.droidhubworld.timeline.model.Blueprint
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.MatteFlow
import org.droidhubworld.timeline.preview.alphaBitmap
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Cut out ke pade hue mask (video ke har 1/8 second ka ek). GL thread bhi yahin se padhta hai, isliye soochi har baar nayi banti hai. */
internal object MatteStore {
    private const val KEEP = 36   // mask 448x768: itne me ~50 MB
    /** Mask abhi-abhi bane: jo pehle nahi mile the unhe dobara dhoondho. */
    var made by mutableStateOf(0)
    @kotlin.concurrent.Volatile private var all: Map<String, ImageBitmap> = emptyMap()

    private fun key(path: String, index: Int) = path + "|" + index
    fun has(path: String, index: Int) = key(path, index) in all
    fun get(path: String, index: Int) = all[key(path, index)]
    /** `seconds` ka mask; wo na aaya ho to zyada se zyada chauthai second door wala. */
    fun near(path: String, seconds: Double): ImageBitmap? {
        val i = Cutout.index(path, seconds); val now = all
        for (d in listOf(0, -1, 1, -2, 2)) now[key(path, maxOf(0, i + d))]?.let { return it }
        return null
    }
    fun put(path: String, index: Int, image: ImageBitmap) { all = LinkedHashMap(all).also { it[key(path, index)] = image; while (it.size > KEEP) it.remove(it.keys.first()) } }
    /** Do padosi mask ke beech ki chaal: "path|pehla number"; null = naapa par bharose ka nahi. */
    @kotlin.concurrent.Volatile private var flows: Map<String, Blueprint.Shift?> = emptyMap()
    private fun small(m: ImageBitmap): Blueprint.Frame { val px = IntArray(m.width * m.height); m.readPixels(px); return MatteFlow.small { x, y -> px[y * m.height / Blueprint.H * m.width + x * m.width / Blueprint.W] ushr 24 } }
    /** Naya mask aaya: pichhle aur agle ke saath chaal naap lo (background par). */
    fun flow(path: String, index: Int) { if (Cutout.stroke(path) != null || Cutout.isPhoto(path)) return
        for (i in listOf(index - 1, index)) { val k = key(path, i); val a = get(path, i); val b = get(path, i + 1); if (a == null || b == null || k in flows) continue
            val m = runCatching { MatteFlow.move(small(a), small(b)) }.getOrNull(); flows = LinkedHashMap(flows).also { it[k] = m; while (it.size > KEEP) it.remove(it.keys.first()) } } }
    /** Is pal ke do mask, har ek kahan rakhna, aur doosre ka hissa; abhi na ho to null (tab `near`). */
    class Pair2(val a: ImageBitmap, val b: ImageBitmap, val la: MatteFlow.Lay, val lb: MatteFlow.Lay, val f: Float)
    fun between(path: String, seconds: Double): Pair2? { val (i, j, f) = MatteFlow.at(seconds); val m = flows[key(path, i)] ?: return null; val (la, lb) = MatteFlow.lay(m, f); return Pair2(get(path, i) ?: return null, get(path, j) ?: return null, la, lb, f.toFloat()) }
    /** Mask dobara bane: purane bhoolo. */
    fun forget(path: String) { val file = Cutout.plain(path); flows = flows.filterKeys { Cutout.plain(it.substringBeforeLast('|')) != file }; all = all.filterKeys { Cutout.plain(it.substringBeforeLast('|')) != file } }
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
    var shown by remember(Cutout.plain(path)) { mutableStateOf<ImageBitmap?>(null) }   // lakeer badalte waqt purani dikhti rahe
    val at by rememberUpdatedState(Cutout.index(path, seconds))
    var loaded by remember(path) { mutableStateOf(0) }
    LaunchedEffect(path, version, MatteStore.made) {
        if (version > 0) MatteStore.forget(path)
        val missing = HashSet<Int>()   // jo file hai hi nahi
        var last = -1
        while (true) {
            val i = at
            if (i != last) { missing.clear(); last = i }
            val next = (i..(if (Cutout.isPhoto(path)) i else i + AHEAD)).firstOrNull { it !in missing && !MatteStore.has(path, it) }
            if (next == null) { snapshotFlow { at }.first { it != i }; continue }
            val plain = Cutout.plain(path); val stroke = Cutout.stroke(path)
            val image = runCatching { (MatteStore.get(plain, next) ?: host.matte(plain, next.toDouble() / Cutout.FPS)?.let { bytes -> withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } })
                ?.let { raw -> if (stroke == null) raw else { if (next == i) MatteStore.put(plain, next, raw); withContext(Dispatchers.Default) { strokedMatte(raw, stroke) } } } }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
            if (image == null) missing += next else { MatteStore.put(path, next, image); withContext(Dispatchers.Default) { MatteStore.flow(path, next) }; loaded++ }
        }
    }
    loaded   // naya mask aate hi dobara dekho
    return MatteStore.near(path, seconds)?.also { shown = it } ?: shown
}

/**
 * Mask + lakeer ek hi tasveer me: alpha = cheez ya lakeer, safedi (premultiplied) = sirf cheez. Isliye `rang = tasveer * safedi + lakeer ka rang * (alpha - safedi)`;
 * bina lakeer wale mask me dono barabar hote hain aur yahi sutra chalta hai.
 */
internal fun strokedMatte(raw: ImageBitmap, stroke: CutStroke): ImageBitmap {
    val w = raw.width; val h = raw.height; val px = IntArray(w * h); raw.readPixels(px)
    val line = alphaBitmap(w, h, stroke.line(IntArray(px.size) { px[it] ushr 24 }, w, h))
    val out = ImageBitmap(w, h, ImageBitmapConfig.Argb8888, true); val canvas = Canvas(out)
    canvas.drawImage(line, androidx.compose.ui.geometry.Offset.Zero, Paint().apply { colorFilter = ColorFilter.tint(Color.Black) })
    canvas.drawImage(raw, androidx.compose.ui.geometry.Offset.Zero, Paint())
    return out
}

/** Tasveer me sirf mask wala hissa; `ink` = lakeer ka rang (`strokedMatte` ke saath). */
internal fun cutImage(image: ImageBitmap, matte: ImageBitmap, ink: Int? = null): ImageBitmap {
    if (ink != null) {
        val all = androidx.compose.ui.geometry.Rect(0f, 0f, image.width.toFloat(), image.height.toFloat())
        // pehle tasveer ka utna hissa jitna lakeer nahi (safedi), phir uske neeche lakeer ka rang, phir poora aakar
        fun fit(canvas: Canvas, paint: Paint) = canvas.drawImageRect(matte, IntOffset.Zero, IntSize(matte.width, matte.height), IntOffset.Zero, IntSize(image.width, image.height), paint.apply { blendMode = BlendMode.DstIn; filterQuality = FilterQuality.Low })
        val part = ImageBitmap(image.width, image.height, ImageBitmapConfig.Argb8888, true)
        Canvas(part).let { c -> c.drawImage(image, androidx.compose.ui.geometry.Offset.Zero, Paint())
            fit(c, Paint().apply { colorFilter = ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 0f, 0f))) }) }
        return ImageBitmap(image.width, image.height, ImageBitmapConfig.Argb8888, true).also { out -> Canvas(out).let { c ->
            c.drawRect(all, Paint().apply { color = Color(0xFF000000 or ink.toLong()) }); c.drawImage(part, androidx.compose.ui.geometry.Offset.Zero, Paint()); fit(c, Paint()) } }
    }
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
internal fun rememberMasked(mask: String, ratio: Float?, cut: ImageBitmap?, /** Sticker ki sheet: har khaane par wahi mask (`Stickers.COLUMNS`). */ tiles: Int = 1): ImageBitmap? {
    if (mask.isEmpty() || ratio == null) return cut
    return remember(mask, ratio, cut, tiles) {
        val shape = shapes[mask + ratio + "x$tiles"] ?: Mask.parse(mask)?.let { m ->
            val w = if (ratio >= 1f) 256 else (256 * ratio).toInt().coerceAtLeast(16)
            val h = if (ratio >= 1f) (256 / ratio).toInt().coerceAtLeast(16) else 256
            if (tiles == 1) alphaBitmap(w, h, m.alphas(w, h))
            else { val a = w / 2; val b = h / 2; val one = m.alphas(a, b); alphaBitmap(a * tiles, b * tiles, IntArray(a * tiles * b * tiles) { one[(it / (a * tiles)) % b * a + it % (a * tiles) % a] }) }
        }?.also { shapes[mask + ratio + "x$tiles"] = it; while (shapes.size > 40) shapes.remove(shapes.keys.first()) }
        when {
            shape == null -> cut
            cut == null -> shape
            else -> cutImage(cut, shape)   // is kram me: lakeer ki jankari (safedi) bachi rahe
        }
    }
}
