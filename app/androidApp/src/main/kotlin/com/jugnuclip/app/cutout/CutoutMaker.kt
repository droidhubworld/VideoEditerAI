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
import com.jugnuclip.app.tools.makereel.SequentialDecoder
import com.jugnuclip.app.whisper.ModelDownloader
import com.jugnuclip.app.whisper.ModelSpec
import com.jugnuclip.app.whisper.WhisperModels
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.MatteEdge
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

/** Is naam ki khali file: folder ke mask kase hue kinare (`MatteEdge`) wale hain. `Tools/cutout.py` me bhi yahi. */
private const val EDGE = "edge2"

/** Cut out ke mask banata hai (`Cutout` wali jagah par). Jo mask pehle se hain unhe chhod deta hai. */
/** Bundled ffmpeg (native lib folder se); `MainActivity` set karta hai. */
object Ffmpeg { @Volatile var file: File? = null }

class CutoutMaker(private val paths: AppPaths, private val cloudUrl: String) {
    private val downloader = ModelDownloader()

    /** `onProgress` 0..100. Roka gaya to CancellationException. */
    fun make(source: File, from: Double, seconds: Double, isStopped: () -> Boolean, onProgress: (Int) -> Unit) {
        val photo = Cutout.isPhoto(source.path)
        val folder = File(Cutout.folder(source.path)).apply { mkdirs() }
        // purane tareeke ke mask (dhundhla kinara): ek baar naye banao
        File(folder, EDGE).let { mark -> if (!mark.isFile) { folder.listFiles { f -> f.extension == "png" }.orEmpty().forEach { it.delete() }; mark.writeText("") } }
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
        // video: ek hi decoder aage ki taraf (har frame alag nikalna dheema tha); na chale to purana tarika
        var decoder = if (photo) null else SequentialDecoder.open(source, MatteEdge.SIDE, MatteEdge.SIDE)
        val frames = if (photo) null else MediaMetadataRetriever().apply { setDataSource(source.path) }
        var soft = false
        fun shot(us: Long): Bitmap? {
            while (true) {
                val d = decoder ?: return frame(frames!!, us)
                runCatching { d.at(us) }.onSuccess { return it ?: frame(frames!!, us) }
                d.close(); decoder = if (soft) null else SequentialDecoder.open(source, MatteEdge.SIDE, MatteEdge.SIDE, soft = true); soft = true   // chip wala atka: software decoder
            }
        }
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(4)
                env.createSession(model.path, options).use { session ->
                    need.forEachIndexed { n, index ->
                        if (isStopped()) throw CancellationException()
                        val frame = if (photo) picture(source) else shot(index * 1_000_000L / Cutout.FPS)
                        if (frame != null) save(mask(env, session, frame), File(folder, Cutout.name(index)))
                        else if (photo) error("tasveer padhi nahi gayi")
                        onProgress(base + (n + 1) * (100 - base) / need.size)
                    }
                }
            }
        } finally {
            decoder?.close()
            frames?.release()
        }
    }

    private fun picture(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MatteEdge.SIDE) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 })
    }

    private fun frame(source: MediaMetadataRetriever, us: Long): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 27) source.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, MatteEdge.SIDE, MatteEdge.SIDE)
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
                val alpha = FloatArray(w * h) { out.get(it).coerceIn(0f, 1f) }
                // kinara asli tasveer ki rekhaon se kaso, dugne naap par
                val bw = w * 2; val bh = h * 2; val big = IntArray(bw * bh).also { Bitmap.createScaledBitmap(frame, bw, bh, true).getPixels(it, 0, bw, 0, 0, bw, bh) }
                val tight = MatteEdge.refine(pixels, alpha, w, h, big, bw, bh); for (i in tight.indices) tight[i] = (tight[i] shl 24) or 0xFFFFFF
                return Bitmap.createBitmap(tight, bw, bh, Bitmap.Config.ARGB_8888)
            }
        }
    }

    private fun save(mask: Bitmap, file: File) {
        val part = File(file.path + ".part")
        part.outputStream().use { mask.compress(Bitmap.CompressFormat.PNG, 100, it) }
        part.renameTo(file)
    }
}
