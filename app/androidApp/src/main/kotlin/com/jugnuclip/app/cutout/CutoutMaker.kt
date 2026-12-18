package com.jugnuclip.app.cutout

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.os.Build
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.whisper.ModelDownloader
import com.jugnuclip.app.whisper.ModelSpec
import com.jugnuclip.app.whisper.WhisperModels
import org.droidhubworld.timeline.model.Cutout
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CancellationException
import kotlin.math.roundToInt

/** Model (MODNet, Apache 2.0): asli source Hugging Face, hamari backup baad me; sha256 pakka. */
fun cutoutModel(cloudUrl: String) = ModelSpec(
    "modnet.onnx", 25_888_640, "07c308cf0fc7e6e8b2065a12ed7fc07e1de8febb7dc7839d7b7f15dd66584df9",
    listOf("https://huggingface.co/Xenova/modnet/resolve/main/onnx/model.onnx") +
        if (cloudUrl.isNotBlank()) listOf("${cloudUrl.trimEnd('/')}/v1/tools/models/android/modnet.onnx") else emptyList())

private const val SIDE = 384   // lambi bhuja (512 se ~1.8 guna tez; kinare thode kam saaf)

/** Cut out ke mask banata hai (`Cutout` wali jagah par). Jo mask pehle se hain unhe chhod deta hai. */
/** Bundled ffmpeg (native lib folder se); `MainActivity` set karta hai. */
object Ffmpeg { @Volatile var file: File? = null }

class CutoutMaker(private val paths: AppPaths, private val cloudUrl: String) {
    private val downloader = ModelDownloader()

    /** `onProgress` 0..100. Roka gaya to CancellationException. */
    fun make(source: File, from: Double, seconds: Double, isStopped: () -> Boolean, onProgress: (Int) -> Unit) {
        val photo = Cutout.isPhoto(source.path)
        val folder = File(Cutout.folder(source.path)).apply { mkdirs() }
        val range = Cutout.index(source.path, from)..Cutout.index(source.path, from + seconds)
        val need = range.filter { !File(folder, Cutout.name(it)).isFile }
        if (need.isEmpty()) return onProgress(100)
        val spec = cutoutModel(cloudUrl)
        val model = File(File(paths.models, "cutout").apply { mkdirs() }, spec.name)
        var base = 0
        if (!model.isFile || model.length() != spec.sizeBytes) {
            downloader.download(spec, model, isStopped) { done, total -> onProgress((done * 30 / maxOf(1, total)).toInt()) }
            base = 30
        }
        val env = OrtEnvironment.getEnvironment()
        // video: sab frame ek hi ffmpeg se (har frame alag nikalna dheema tha); na chale to purana tarika
        val temp = File(folder, ".frames")
        val ready = !photo && extract(source, need.first(), need.last(), temp, isStopped)
        val frames = if (photo || ready) null else MediaMetadataRetriever().apply { setDataSource(source.path) }
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(4)
                env.createSession(model.path, options).use { session ->
                    need.forEachIndexed { n, index ->
                        if (isStopped()) throw CancellationException()
                        val frame = if (photo) picture(source) else if (ready) BitmapFactory.decodeFile(File(temp, "${index - need.first() + 1}.png").path) else frame(frames!!, index * 1_000_000L / Cutout.FPS)
                        if (frame != null) save(mask(env, session, frame), File(folder, Cutout.name(index)))
                        else if (photo) error("tasveer padhi nahi gayi")
                        onProgress(base + (n + 1) * (100 - base) / need.size)
                    }
                }
            }
        } finally {
            frames?.release()
            temp.deleteRecursively()
        }
    }

    /** `first..last` mask-ginti ke frame `temp/1.png, 2.png ...` me (SIDE par chhote kiye hue). true = sab ban gaye. */
    private fun extract(source: File, first: Int, last: Int, temp: File, isStopped: () -> Boolean): Boolean {
        val ffmpeg = Ffmpeg.file?.takeIf { it.canExecute() } ?: return false
        temp.deleteRecursively(); temp.mkdirs()
        val count = last - first + 1
        val scale = "scale='if(gt(iw,ih),$SIDE,-2)':'if(gt(iw,ih),-2,$SIDE)'"
        val process = ProcessBuilder(ffmpeg.path, "-y", "-nostdin", "-v", "error", "-ss", "%.4f".format(first.toDouble() / Cutout.FPS), "-i", source.path,
            "-an", "-vf", "fps=${Cutout.FPS},$scale", "-frames:v", "$count", "-start_number", "1", File(temp, "%d.png").path)
            .redirectErrorStream(true).start()
        return try {
            val drain = Thread { runCatching { process.inputStream.readBytes() } }.apply { start() }
            while (!process.waitFor(100, java.util.concurrent.TimeUnit.MILLISECONDS)) if (isStopped()) throw CancellationException()
            drain.join(500)
            process.exitValue() == 0 && File(temp, "1.png").isFile
        } finally { if (process.isAlive) process.destroyForcibly() }
    }

    private fun picture(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SIDE) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 })
    }

    private fun frame(source: MediaMetadataRetriever, us: Long): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 27) source.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, SIDE, SIDE)
        else source.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
    }.getOrNull()

    /** Model ka jawab: safed tasveer jiska alpha = aadmi hone ki sambhavna. */
    private fun mask(env: OrtEnvironment, session: OrtSession, frame: Bitmap): Bitmap {
        val k = SIDE.toFloat() / maxOf(frame.width, frame.height)
        fun fit(v: Int) = maxOf(1, (v * k / 32).roundToInt()) * 32
        val w = fit(frame.width); val h = fit(frame.height)
        val small = Bitmap.createScaledBitmap(frame, w, h, true)
        val pixels = IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
        val input = ByteBuffer.allocateDirect(3 * w * h * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        for (shift in intArrayOf(16, 8, 0)) for (p in pixels) input.put((p shr shift and 255) / 127.5f - 1f)
        input.rewind()
        OnnxTensor.createTensor(env, input, longArrayOf(1, 3, h.toLong(), w.toLong())).use { tensor ->
            session.run(mapOf("input" to tensor)).use { result ->
                val out = (result[0] as OnnxTensor).floatBuffer
                for (i in 0 until w * h) pixels[i] = Color.argb((out.get(i).coerceIn(0f, 1f) * 255).toInt(), 255, 255, 255)
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun save(mask: Bitmap, file: File) {
        val part = File(file.path + ".part")
        part.outputStream().use { mask.compress(Bitmap.CompressFormat.PNG, 100, it) }
        part.renameTo(file)
    }
}
