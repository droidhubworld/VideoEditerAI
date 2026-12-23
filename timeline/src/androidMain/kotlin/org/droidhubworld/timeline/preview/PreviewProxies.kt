package org.droidhubworld.timeline.preview

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.coroutines.resume

/** Project hat raha ho: uski videos ki bani preview cache bhi hatao. */
fun forgetPreviewCache(context: Context, videos: List<String>) = PreviewProxies.forget(context, videos)

/**
 * File me sach me chalne wali video hai? Kuch phone / emulator ka encoder bina ek bhi frame diye khatam ho jata hai
 * aur ffmpeg phir bhi 0 lautata hai: tab file me sirf aawaz hoti hai aur preview kaala dikhta hai.
 */
fun hasVideo(file: File): Boolean = runCatching {
    val ex = MediaExtractor()
    try {
        ex.setDataSource(file.path)
        val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }
        track != null && run { ex.selectTrack(track); ex.sampleTime >= 0 }
    } finally { ex.release() }
}.getOrDefault(false)

/**
 * Preview ke liye har clip ki halki (720p H.264) kati hui file, cache me. Sirf chalane ke liye:
 * final video hamesha asli file se banta hai.
 */
@OptIn(UnstableApi::class)
internal object PreviewProxies {
    private const val TAG = "TimelinePlayer"
    private const val LONGEST = 180.0   // second; isse lambi clip asli file se hi chalti hai (har trim par minute aur sau-sau MB na lagein)
    private fun dir(context: Context) = File(context.cacheDir, "timeline-preview").apply { mkdirs() }

    fun file(context: Context, c: PlayClip): File {
        val src = File(c.path!!)
        val id = "${if (ffmpeg(context) != null) "ff4" else "m4"}|${c.path}|${src.length()}|${src.lastModified()}|${c.start}|${c.duration * c.speed}"
        val name = MessageDigest.getInstance("MD5").digest(id.toByteArray()).joinToString("") { "%02x".format(it) }
        // aage video ki pehchaan: project hatane par uski files mil jayein
        return File(dir(context), "${owner(c.path)}-$name.mp4")
    }

    private fun owner(path: String) = MessageDigest.getInstance("MD5").digest(path.toByteArray()).joinToString("") { "%02x".format(it) }.take(12)

    /** In videos ki halki files hatao (bina pehchaan wali purani files bhi: cache hai). */
    fun forget(context: Context, paths: List<String>) {
        val owners = paths.map(::owner).toSet()
        dir(context).listFiles()?.filter { '-' !in it.name || it.name.substringBefore('-') in owners }?.forEach { it.delete() }
    }

    /** App ke saath aaya ffmpeg (`jniLibs/.../libffmpeg.so`); na ho to Media3 Transformer se kaam chalta hai. */
    private fun ffmpeg(context: Context) = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").takeIf { it.canExecute() }

    /** Desktop jaisa: kato, chhota karo, aur frames ko barabar 30 fps par lao. */
    private suspend fun runFfmpeg(exe: File, c: PlayClip, out: File): Boolean = withContext(Dispatchers.IO) {
        val process = ProcessBuilder(
            exe.path, "-y", "-nostdin", "-v", "error",
            "-ss", c.start.toString(), "-t", (c.duration * c.speed).toString(), "-i", c.path!!,
            "-vf", "scale=w='if(gt(iw,ih),-2,720)':h='if(gt(iw,ih),720,-2)',fps=30,format=yuv420p",
            // output bhi utni hi lambi: ek frame fazool bane to cut par playhead ek frame ruk jata hai
            "-t", (c.duration * c.speed).toString(),
            "-c:v", "h264_mediacodec", "-b:v", "4M", "-g", "30",
            // aawaz video se der se shuru ho to aage khamoshi bharo: player aawaz ki ghadi par chalta hai,
            // warna cut par aage kood kar video ke shuru ke frame chhod deta hai
            "-af", "aresample=async=1:first_pts=0", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", "-f", "mp4", out.path,
        ).redirectErrorStream(true).start()
        val log = StringBuilder()
        val reader = thread { runCatching { process.inputStream.bufferedReader().forEachLine { if (log.length < 2000) log.appendLine(it) } } }
        try {
            while (!process.waitFor(100, TimeUnit.MILLISECONDS)) ensureActive()
            reader.join(500)
            if (process.exitValue() != 0) Log.w(TAG, "ffmpeg ${process.exitValue()}: $log")
            process.exitValue() == 0
        } finally {
            if (process.isAlive) { process.destroyForcibly(); out.delete() }
        }
    }

    /** 3 din se purani files hatao. */
    fun clean(context: Context) {
        val old = System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000L
        dir(context).listFiles()?.filter { it.lastModified() < old || it.name.endsWith(".part") }?.forEach { it.delete() }
    }

    /** true = file ban gayi (ya pehle se thi). Jagah kam ho to nahi banati. Cancel ho sakti hai. */
    suspend fun make(context: Context, c: PlayClip): Boolean = withContext(Dispatchers.Main) {
        if (c.duration * c.speed > LONGEST) return@withContext false
        val out = file(context, c)
        if (out.isFile) return@withContext true
        if (context.cacheDir.usableSpace < 500L * 1024 * 1024) return@withContext false
        val part = File(out.path + ".part")
        val began = System.currentTimeMillis()
        fun finish(ok: Boolean): Boolean {
            if (!ok || !hasVideo(part)) { part.delete(); return false }
            Log.d(TAG, "preview file ${System.currentTimeMillis() - began} ms, ${part.length() / 1024} KB")
            return part.renameTo(out) || run { part.delete(); false }
        }
        // ffmpeg na chale to neeche Media3 wala raasta
        ffmpeg(context)?.let { if (runFfmpeg(it, c, part) && finish(true)) return@withContext true }
        val item = MediaItem.Builder().setUri(Uri.fromFile(File(c.path!!))).setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder().setStartPositionMs((c.start * 1000).toLong())
                .setEndPositionMs(((c.start + c.duration * c.speed) * 1000).toLong()).build()
        ).build()
        val edited = EditedMediaItem.Builder(item)
            .setEffects(Effects(emptyList(), listOf(Presentation.createForShortSide(720)))).build()
        val ok = suspendCancellableCoroutine { done ->
            val transformer = Transformer.Builder(context).setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, result: ExportResult) { done.resume(true) }
                    override fun onError(composition: Composition, result: ExportResult, e: ExportException) {
                        Log.w(TAG, "preview file nahi bani", e); done.resume(false)
                    }
                }).build()
            done.invokeOnCancellation { android.os.Handler(context.mainLooper).post { transformer.cancel(); part.delete() } }
            transformer.start(edited, part.path)
        }
        finish(ok)
    }
}
