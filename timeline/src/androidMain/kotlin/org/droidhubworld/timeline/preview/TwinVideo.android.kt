package org.droidhubworld.timeline.preview

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.MatteFlow
import org.droidhubworld.timeline.ui.MatteStore
import kotlin.math.roundToInt

/** Main player halki file (`PreviewProxies`) chalaye to uska samay clip ke shuru se ginta hai, asli file chalaye to file ka: jo `want` ke paas baithe wahi. */
internal fun fileTime(us: Long, start: Double, want: Double): Long { val moved = us + (start * 1e6).toLong(); return if (kotlin.math.abs(us / 1e6 - want) <= kotlin.math.abs(moved / 1e6 - want)) us else moved }

/**
 * Kata insaan jo neeche ki main clip ka hi, usi pal ka hai: apna player nahi, main player ke parde par dikh raha frame hi kaatkar.
 * Do player kabhi poori tarah saath nahi chalte, isliye hilte video me insaan do baar dikhta tha.
 */
@Composable
internal fun TwinVideo(view: TextureView, at: Double, start: Double, playing: Boolean, window: CropRect, alpha: Float, look: FloatArray?, modifier: Modifier, matte: ImageBitmap?, mattes: String?, ink: Int, /** Kaatna nahi hai: poori tasveer ka aakar. */ uncut: Float? = null) {
    /** (tasveer, video ka samay us); teen baari-baari: parda pichhli ko abhi bana raha ho sakta hai. */
    val stock = remember(view) { arrayOfNulls<Bitmap>(3) }
    var shown by remember(view) { mutableStateOf<Pair<Bitmap, Long>?>(null) }
    val want by rememberUpdatedState(at); val moving by rememberUpdatedState(playing); val shape by rememberUpdatedState(uncut ?: matte?.let { it.width.toFloat() / it.height } ?: (view.width.toFloat() / view.height.coerceAtLeast(1)))
    LaunchedEffect(view) {
        var seen = -1L; var turn = 0; var was = false; var idle = 0
        while (true) {
            withFrameNanos { }
            val now = MainFrame.onScreen(System.nanoTime()) ?: continue; val ns = now[1]; val fresh = ns != seen
            // rukne par ek baar poori saaf tasveer; aur seek ke baad der se aaye frame ke liye thodi-thodi der me
            idle = if (moving) 0 else idle + 1
            if (!view.isAvailable || !(fresh || shown == null || was && !moving || idle in 1..90 && idle % 15 == 0)) continue
            was = moving; seen = ns
            val w = (if (moving) minOf(540, view.width) else minOf(1080, view.width)).coerceAtLeast(2); val h = (w / shape).roundToInt().coerceAtLeast(2)
            val b = stock[turn]?.takeIf { it.width == w && it.height == h } ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { stock[turn] = it }
            // `setPixel`: warna parda isi Bitmap ki pehli tasveer yaad rakhta hai aur insaan jam jata hai
            view.getBitmap(b); b.setPixel(0, 0, b.getPixel(0, 0)); shown = b to fileTime(now[0], start, want); turn = (turn + 1) % stock.size
        }
    }
    val plain = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val tint = remember(look?.toList()) { Paint(Paint.FILTER_BITMAP_FLAG).apply { if (look != null) colorFilter = ColorMatrixColorFilter(matrixOf(look)) } }
    // mask: safedi = cheez, baaki alpha = lakeer. Pehle safedi ko alpha banakar kaato, phir alpha se
    val white = remember { Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN); colorFilter = ColorMatrixColorFilter(floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f)) } }
    val edge = remember { Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) } }
    val first = remember { Paint(Paint.FILTER_BITMAP_FLAG) }; val plus = remember { Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) } }
    val line = remember(ink) { if (ink == 0) null else Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(ink or (0xFF shl 24), PorterDuff.Mode.SRC_IN) } }
    Canvas(modifier.clipToBounds()) {
        val (picture, us) = shown ?: return@Canvas
        val mask = if (uncut != null) null else (mattes?.let { MatteStore.near(it, us / 1e6) } ?: matte)?.asAndroidBitmap() ?: return@Canvas
        val w = size.width / window.w.toFloat(); val h = size.height / window.h.toFloat(); val box = RectF(-window.x.toFloat() * w, -window.y.toFloat() * h, (1 - window.x.toFloat()) * w, (1 - window.y.toFloat()) * h)
        drawIntoCanvas { c -> val n = c.nativeCanvas
            val whole = if (alpha < 1f) n.saveLayerAlpha(0f, 0f, size.width, size.height, (alpha * 255).toInt()) else n.save()
            if (mask == null) { n.drawBitmap(picture, null, box, if (look != null) tint else plain); n.restoreToCount(whole); return@drawIntoCanvas }
            if (line != null) n.drawBitmap(mask, null, box, line)
            n.saveLayer(0f, 0f, size.width, size.height, null)
            n.drawBitmap(picture, null, box, if (look != null) tint else plain)
            val pair = mattes?.let { MatteStore.between(it, us / 1e6) }
            if (pair != null) {   // do mask ke beech: dono is pal ki jagah par, milakar
                fun put(l: MatteFlow.Lay) = RectF(box.left + w * (.5 - .5 * l.size + l.x).toFloat(), box.top + h * (.5 - .5 * l.size + l.y).toFloat(), box.left + w * (.5 + .5 * l.size + l.x).toFloat(), box.top + h * (.5 + .5 * l.size + l.y).toFloat())
                n.saveLayer(0f, 0f, size.width, size.height, edge)
                n.drawBitmap(pair.a.asAndroidBitmap(), null, put(pair.la), first.apply { this.alpha = ((1 - pair.f) * 255).roundToInt() }); n.drawBitmap(pair.b.asAndroidBitmap(), null, put(pair.lb), plus.apply { this.alpha = (pair.f * 255).roundToInt() })
                n.restore()
            } else { n.drawBitmap(mask, null, box, white); n.drawBitmap(mask, null, box, edge) }
            n.restore(); n.restoreToCount(whole) }
    }
}
