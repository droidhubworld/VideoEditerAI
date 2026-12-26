package com.droidhubworld.reelbox

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.LruCache
import com.droidhubworld.reelbox.post.PhoneWeb
import java.util.concurrent.Executors

/** Chhoti tasveer aur (video ho to) lambai. Tasveer na bane to `picture` null. */
class Shot(val picture: Bitmap?, val seconds: Int?)

/** Tasveerein peeche banti hain aur yaad rehti hain, taaki soochi khiskane par atke nahi. */
object Shots {
    private const val SIDE = 360
    private val main = Handler(Looper.getMainLooper())
    private val workers = Executors.newFixedThreadPool(2)
    private val ready = LruCache<String, Shot>(80)
    private val waiting = HashMap<String, MutableList<(Shot) -> Unit>>()

    /** Main thread se. Yaad ho to turant, warna ban kar `show`. */
    fun get(key: String, make: () -> Shot?, show: (Shot) -> Unit) {
        ready.get(key)?.let { return show(it) }
        waiting[key]?.let { it += show; return }
        waiting[key] = mutableListOf(show)
        workers.execute {
            val shot = runCatching(make).getOrNull() ?: Shot(null, null)
            main.post { ready.put(key, shot); waiting.remove(key)?.forEach { it(shot) } }
        }
    }

    fun ofFile(saver: Saver, s: Saved, show: (Shot) -> Unit) = get("file ${s.id}", { saver.file(s.id)?.use { if (s.photo) Shot(photo(it, SIDE), null) else video(it) } }, show)
    fun ofWeb(url: String, show: (Shot) -> Unit) = get(url, { PhoneWeb.picture(url).let { b -> Shot(small(SIDE) { o -> BitmapFactory.decodeByteArray(b, 0, b.size, o) }, null) } }, show)

    /** `side` ke aas-paas naap ki photo (poori photo memory me nahi). */
    fun photo(file: ParcelFileDescriptor, side: Int): Bitmap? = small(side) { o ->
        android.system.Os.lseek(file.fileDescriptor, 0, android.system.OsConstants.SEEK_SET)
        BitmapFactory.decodeFileDescriptor(file.fileDescriptor, null, o)
    }

    private fun small(side: Int, read: (BitmapFactory.Options) -> Bitmap?): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read(o)
        var step = 1
        while (minOf(o.outWidth, o.outHeight) / (step * 2) >= side) step *= 2
        return read(BitmapFactory.Options().apply { inSampleSize = step })
    }

    private fun video(file: ParcelFileDescriptor): Shot {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(file.fileDescriptor)
            fun number(key: Int) = r.extractMetadata(key)?.toIntOrNull()
            val ms = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val at = minOf(1000, (ms ?: 0) / 2) * 1000L   // pehla frame aksar kaala hota hai
            val near = MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            var w = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: 0
            var h = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: 0
            if ((number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) ?: 0) % 180 != 0) { val t = w; w = h; h = t }
            val shrink = if (minOf(w, h) > SIDE) SIDE.toFloat() / minOf(w, h) else 1f
            val picture = if (Build.VERSION.SDK_INT >= 27 && w > 0 && h > 0) r.getScaledFrameAtTime(at, near, (w * shrink).toInt(), (h * shrink).toInt()) else r.getFrameAtTime(at, near)
            return Shot(picture, ms?.let { (it + 500) / 1000 })
        } finally { r.release() }
    }
}
