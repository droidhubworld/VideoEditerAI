package com.jugnuclip.app.cutout

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.Log
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.tools.makereel.SequentialDecoder
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.Marked
import org.droidhubworld.timeline.model.ObjectCut
import org.droidhubworld.timeline.model.Shot
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.CancellationException
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.max
import kotlin.math.roundToInt

private const val FULL = 384   // mask ki lambi bhuja (CutoutMaker jaisi)

/**
 * Brush se chuni cheez ke mask. Frame ek hi baar decode hokar do kachchi file me jate hain: chhote rangeen (khoj ke liye)
 * aur bade ki ujaas (naram kinare ke liye). `prepare` screen khulte hi chalta hai, isliye Done par sirf hisaab bachta hai.
 */
class ObjectMasks(private val paths: AppPaths) {
    private class Frames(val key: String, val grey: File, val small: File, val w: Int, val h: Int, val sw: Int, val sh: Int, val count: Int)

    private companion object {
        val lock = ReentrantLock()
        @Volatile var ready: Frames? = null
        @Volatile var part = 0f   // abhi taiyar ho rahe frame ka kitna hissa
    }

    private fun range(source: File, from: Double, seconds: Double) = Cutout.index(source.path, maxOf(0.0, from - 1))..Cutout.index(source.path, from + seconds + 1)   // clip thodi khinche to bhi mask rahe

    fun prepare(source: File, from: Double, seconds: Double, isStopped: () -> Boolean) {
        if (!Cutout.isPhoto(source.path)) frames(source, range(source, from, seconds), isStopped) {}
    }

    /** Naya nishaan (`Cutout.custom`). Ruke ya bigde to adhoora folder hat jata hai. */
    fun make(source: File, from: Double, seconds: Double, marks: List<Marked>, isStopped: () -> Boolean, onProgress: (Int) -> Unit): String {
        val name = Cutout.newMark(); val t0 = System.nanoTime(); var done = false
        val folder = File(Cutout.folder(Cutout.source(source.path, Cutout.custom(name)))).apply { mkdirs() }
        try {
            if (Cutout.isPhoto(source.path)) {
                val full = photo(source); val small = full.small(ObjectCut.SIDE)
                save(ObjectCut.soft(full, marks.last().sized(small.w, small.h), small.w, small.h), full.w, full.h, File(folder, Cutout.name(0)))
            } else {
                val span = range(source, from, seconds); val f = frames(source, span, isStopped) { onProgress((it * 40).toInt()) }
                val t1 = System.nanoTime()
                follow(f, span.first, marks, folder, isStopped) { onProgress(40 + (it * 60).toInt()) }
                val last = File(folder, Cutout.name(span.first + f.count - 1))
                for (k in span.first + f.count..span.last) last.copyTo(File(folder, Cutout.name(k)), true)   // video pehle khatam
                Log.d("ObjectMasks", "${f.count} frame: taiyari ${(t1 - t0) / 1_000_000} ms, mask ${(System.nanoTime() - t1) / 1_000_000} ms")
            }
            done = true; onProgress(100)
            return name
        } finally { if (!done) folder.deleteRecursively() }
    }

    private fun follow(f: Frames, first: Int, marks: List<Marked>, folder: File, isStopped: () -> Boolean, onProgress: (Float) -> Unit) {
        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val walkers = Executors.newFixedThreadPool((cores / 2).coerceIn(1, 3)); val savers = Executors.newFixedThreadPool((cores / 2).coerceIn(1, 4)); val room = Semaphore(12)
        val broken = java.util.concurrent.atomic.AtomicReference<Throwable>(); val finished = AtomicInteger()
        try {
            RandomAccessFile(f.small, "r").use { a -> RandomAccessFile(f.grey, "r").use { b ->
                val small = a.channel; val grey = b.channel
                fun shot(k: Int): Shot {
                    if (isStopped()) throw CancellationException(); broken.get()?.let { throw it }
                    val raw = read(small, k, f.sw * f.sh * 3)
                    return Shot(f.sw, f.sh, IntArray(f.sw * f.sh) { i -> (raw[i * 3].toInt() and 255 shl 16) or (raw[i * 3 + 1].toInt() and 255 shl 8) or (raw[i * 3 + 2].toInt() and 255) })
                }
                val ways = ObjectCut.walks(f.count, marks.map { Marked((it.index - first).coerceIn(0, f.count - 1), it.w, it.h, it.on) })
                val jobs = ways.map { way -> walkers.submit(Callable {
                    ObjectCut.walk(way, ::shot) { k, s, on ->
                        while (!room.tryAcquire(200, TimeUnit.MILLISECONDS)) if (isStopped()) throw CancellationException()
                        savers.execute {
                            try { save(ObjectCut.soft(read(grey, k, f.w * f.h), f.w, f.h, on, s.w, s.h), f.w, f.h, File(folder, Cutout.name(first + k))); onProgress(finished.incrementAndGet() / f.count.toFloat()) }
                            catch (e: Throwable) { broken.compareAndSet(null, e) } finally { room.release() }
                        }
                    }
                }) }
                try { jobs.forEach { it.get() } } catch (e: ExecutionException) { throw e.cause ?: e }
                savers.shutdown(); while (!savers.awaitTermination(200, TimeUnit.MILLISECONDS)) if (isStopped()) throw CancellationException()
                broken.get()?.let { throw it }
            } }
        } finally { walkers.shutdownNow(); savers.shutdownNow(); walkers.awaitTermination(2, TimeUnit.SECONDS); savers.awaitTermination(2, TimeUnit.SECONDS) }
    }

    private fun read(channel: FileChannel, k: Int, size: Int): ByteArray {
        val b = ByteBuffer.allocate(size); var at = k.toLong() * size
        while (b.hasRemaining()) { val n = channel.read(b, at); if (n < 0) error("frame $k"); at += n }
        return b.array()
    }

    /** Frame taiyar karo; ho chuke hon to wahi. Koi doosra (screen khulne wala kaam) bana raha ho to uska intezaar. */
    private fun frames(source: File, span: IntRange, isStopped: () -> Boolean, onProgress: (Float) -> Unit): Frames {
        val key = "${source.path}|${source.lastModified()}|${source.length()}|$span"
        while (!lock.tryLock(150, TimeUnit.MILLISECONDS)) { if (isStopped()) throw CancellationException(); onProgress(part) }
        try {
            ready?.takeIf { it.key == key && it.grey.isFile && it.small.isFile }?.let { return it }
            ready = null; part = 0f
            val home = File(paths.work, "brush").apply { deleteRecursively(); mkdirs() }
            val count = span.last - span.first + 1; val grey = File(home, "grey.raw"); val small = File(home, "small.raw")
            val meta = MediaMetadataRetriever()
            try {
                meta.setDataSource(source.path)
                fun num(k: Int) = meta.extractMetadata(k)?.toIntOrNull() ?: 0
                val turned = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0
                val a = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH); val b = num(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                val vw = (if (turned) b else a).coerceAtLeast(2); val vh = (if (turned) a else b).coerceAtLeast(2)
                fun fit(v: Int, side: Int) = max(1, (v * minOf(1.0, side.toDouble() / max(vw, vh)) / 2).roundToInt()) * 2
                val w = fit(vw, FULL); val h = fit(vh, FULL); val sw = fit(vw, ObjectCut.SIDE); val sh = fit(vh, ObjectCut.SIDE)
                val t0 = System.nanoTime()
                // 0 = phone ka chip, 1 = software decoder, 2 = ek-ek frame
                val way = (0..2).first { pull(source, meta, span, it, w, h, sw, sh, grey, small, isStopped) { p -> part = p; onProgress(p) } }
                Log.d("ObjectMasks", "$count frame nikale ${(System.nanoTime() - t0) / 1_000_000} ms (raasta $way)")
                val got = minOf(grey.length() / (w * h), small.length() / (sw * sh * 3)).toInt().coerceAtMost(count)
                if (got <= 0) error("video ka frame padha nahi gaya")
                return Frames(key, grey, small, w, h, sw, sh, got).also { ready = it }
            } finally { runCatching { meta.release() } }
        } finally { lock.unlock() }
    }

    /** Android ke apne decoder se, aage ki taraf ek hi baar ; wo na chale to ek-ek frame `MediaMetadataRetriever` se. */
    private fun pull(source: File, meta: MediaMetadataRetriever, span: IntRange, way: Int, w: Int, h: Int, sw: Int, sh: Int, grey: File, small: File, isStopped: () -> Boolean, onProgress: (Float) -> Unit): Boolean {
        val decoder = if (way < 2) SequentialDecoder.open(source, FULL, FULL, soft = way == 1) ?: return false else null
        try {
            grey.outputStream().buffered(1 shl 18).use { a -> small.outputStream().buffered(1 shl 18).use { b ->
                val big = IntArray(w * h); val lit = ByteArray(w * h); val rgb = ByteArray(sw * sh * 3); var last: Bitmap? = null
                for ((n, k) in span.withIndex()) {
                    if (isStopped()) throw CancellationException()
                    val us = k * 1_000_000L / Cutout.FPS
                    val frame = (if (decoder != null) decoder.at(us) else meta.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)) ?: break
                    if (frame !== last) {   // video khatam ho to decoder aakhri frame hi deta hai: dobara hisaab nahi
                        last = frame
                        (if (frame.width == w && frame.height == h) frame else Bitmap.createScaledBitmap(frame, w, h, true)).getPixels(big, 0, w, 0, 0, w, h)
                        for (i in big.indices) { val c = big[i]; lit[i] = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29 shr 8).toByte() }
                        val little = Shot(w, h, big).sized(sw, sh).rgb
                        for (i in little.indices) { val c = little[i]; rgb[i * 3] = (c shr 16).toByte(); rgb[i * 3 + 1] = (c shr 8).toByte(); rgb[i * 3 + 2] = c.toByte() }
                    }
                    a.write(lit); b.write(rgb); onProgress((n + 1f) / (span.last - span.first + 1))
                }
            } }
            return grey.length() > 0
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { if (way == 2) throw e; Log.w("ObjectMasks", "decoder $way: $e"); return false }
        finally { decoder?.close() }
    }

    private fun photo(file: File): Shot {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1; while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= FULL) sample *= 2
        val b = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }) ?: error("tasveer padhi nahi gayi")
        return Shot(b.width, b.height, IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) })
    }

    private fun save(alpha: ByteArray, w: Int, h: Int, file: File) {
        val b = Bitmap.createBitmap(IntArray(alpha.size) { (alpha[it].toInt() and 255 shl 24) or 0xFFFFFF }, w, h, Bitmap.Config.ARGB_8888)
        val part = File(file.path + ".part"); part.outputStream().buffered().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; b.recycle(); part.renameTo(file)
    }
}
