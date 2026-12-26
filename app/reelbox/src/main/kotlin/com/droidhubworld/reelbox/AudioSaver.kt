package com.droidhubworld.reelbox

import android.content.ContentValues
import android.content.Context
import android.media.*
import android.os.*
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.Executors

/** Video ki aawaz alag .m4a file me, Download folder me. Aawaz jaisi hai waisi hi rehti hai (dobara encode nahi), isliye kuchh hi second. */
object AudioSaver {
    enum class Answer { SAVED, SILENT, FAILED }

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    fun save(context: Context, s: Saved, done: (Answer) -> Unit) {
        val app = context.applicationContext
        worker.execute {
            val part = File(app.cacheDir, "audio-${s.id}.m4a")
            val answer = try {
                val file = Saver(app).file(s.id) ?: throw IOException("file gone")
                if (!file.use { copyTrack(it, part) }) Answer.SILENT
                else { publish(app, part, s.name.substringBeforeLast('.') + ".m4a"); Answer.SAVED }
            } catch (_: Exception) { Answer.FAILED } finally { part.delete() }
            main.post { done(answer) }
        }
    }

    /** false = video me aawaz hai hi nahi. */
    private fun copyTrack(from: ParcelFileDescriptor, to: File): Boolean {
        val reader = MediaExtractor()
        var writer: MediaMuxer? = null
        try {
            reader.setDataSource(from.fileDescriptor)
            val track = (0 until reader.trackCount).firstOrNull { reader.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return false
            val format = reader.getTrackFormat(track)
            reader.selectTrack(track)
            val out = MediaMuxer(to.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).also { writer = it }
            val outTrack = out.addTrack(format)
            out.start()
            val room = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 0
            val buffer = ByteBuffer.allocate(maxOf(room, 256 * 1024))
            val info = MediaCodec.BufferInfo()
            while (true) {
                val size = reader.readSampleData(buffer, 0)
                if (size < 0) break
                // audio ka har tukda apne aap me poora hota hai
                info.set(0, size, reader.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                out.writeSampleData(outTrack, buffer, info)
                reader.advance()
            }
            out.stop()
            return true
        } finally { reader.release(); runCatching { writer?.release() } }
    }

    private fun publish(c: Context, file: File, name: String) {
        if (Build.VERSION.SDK_INT < 29) {
            // Android 9 aur neeche: video utarte waqt storage ki ijazat mil chuki hoti hai
            @Suppress("DEPRECATION") val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            var to = File(folder, name)
            var n = 1
            while (to.exists()) to = File(folder, "${name.substringBeforeLast('.')} (${n++}).m4a")
            file.copyTo(to)
            MediaScannerConnection.scanFile(c, arrayOf(to.path), arrayOf(TYPE), null)
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS); put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IOException("no place")
        try {
            (c.contentResolver.openOutputStream(uri) ?: throw IOException("no stream")).use { out -> file.inputStream().use { it.copyTo(out) } }
            c.contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) { c.contentResolver.delete(uri, null, null); throw e }
    }

    private const val TYPE = "audio/mp4"
}
