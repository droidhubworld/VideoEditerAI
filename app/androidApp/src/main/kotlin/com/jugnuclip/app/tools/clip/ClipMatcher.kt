package com.jugnuclip.app.tools.clip

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.tools.bestclips.Pick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.sqrt

/** Text2Reel ko chahiye: cards ke text se milte pal chunna. `null` = abhi nahi ho sakta (model utra nahi / chala nahi). */
interface ClipSearch {
    fun ready(): Boolean
    suspend fun match(queries: List<String>, topic: String?, candidates: List<Pick>, clipLen: Double, onProgress: (Int, Int) -> Unit = { _, _ -> }): List<ClipChoice?>?
}

/** clipmatch.py ka phone roop: har pal ki ek tasveer, text se mel (cosine), fir ClipAssign. Sab phone par, bina internet. */
class ClipMatcher(private val paths: AppPaths, private val cloudUrl: String) : ClipSearch {
    override fun ready() = ClipModels.isReady(paths, cloudUrl)

    private fun file(name: String) = ClipModels.specs(cloudUrl).first { it.name == name }.let { ClipModels.file(paths, it) }

    override suspend fun match(queries: List<String>, topic: String?, candidates: List<Pick>, clipLen: Double, onProgress: (Int, Int) -> Unit): List<ClipChoice?>? = withContext(Dispatchers.Default) {
        if (!ready() || queries.isEmpty() || candidates.isEmpty()) return@withContext null
        val env = OrtEnvironment.getEnvironment()
        val tokenizer = ClipTokenizer(file(ClipModels.TOKENIZER).readBytes())
        // pehle text (bada model), fir band karke tasveer: kam RAM wale phone par ek hi samay ek model
        val texts = queries + listOfNotNull(topic?.takeIf { it.isNotBlank() })
        val tv = embedTexts(env, tokenizer, texts)
        val topicVec = if (texts.size > queries.size) tv.last() else null
        val cardVec = queries.indices.map { i ->
            if (topicVec == null) tv[i] else normalise(FloatArray(tv[i].size) { 0.7f * tv[i][it] + 0.3f * topicVec[it] })
        }
        currentCoroutineContext().ensureActive()
        val iv = embedImages(env, candidates, clipLen, onProgress) ?: return@withContext null
        val sim = Array(queries.size) { i -> DoubleArray(candidates.size) { j -> dot(cardVec[i], iv[j]).toDouble() } }
        ClipAssign.assign(sim, DoubleArray(candidates.size) { candidates[it].score }, candidates.map { it.video }, DoubleArray(candidates.size) { candidates[it].start })
    }

    private fun options() = OrtSession.SessionOptions().apply { setIntraOpNumThreads(4) }

    private suspend fun embedTexts(env: OrtEnvironment, tok: ClipTokenizer, texts: List<String>): List<FloatArray> {
        options().use { o -> env.createSession(file(ClipModels.TEXT).path, o).use { session ->
            return texts.map { t ->
                currentCoroutineContext().ensureActive()
                val ids = tok.encode(t).map { it.toLong() }.toLongArray()
                OnnxTensor.createTensor(env, LongBuffer.wrap(ids), longArrayOf(1, ids.size.toLong())).use { input ->
                    session.run(mapOf("ids" to input)).use { out -> normalise((out[0].value as Array<FloatArray>)[0]) }
                }
            }
        } }
    }

    private suspend fun embedImages(env: OrtEnvironment, candidates: List<Pick>, clipLen: Double, onProgress: (Int, Int) -> Unit): List<FloatArray>? {
        val retr = HashMap<String, MediaMetadataRetriever>()
        try {
            options().use { o -> env.createSession(file(ClipModels.IMAGE).path, o).use { session ->
                val out = ArrayList<FloatArray>()
                candidates.forEachIndexed { k, c ->
                    currentCoroutineContext().ensureActive()
                    val r = retr.getOrPut(c.video) { MediaMetadataRetriever().apply { setDataSource(c.video) } }
                    val frame = r.getFrameAtTime(((c.start + clipLen / 2) * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: return null
                    val pixels = ClipImage.pixels(frame); frame.recycle()
                    OnnxTensor.createTensor(env, FloatBuffer.wrap(pixels), longArrayOf(1, 3, ClipImage.SIDE.toLong(), ClipImage.SIDE.toLong())).use { input ->
                        session.run(mapOf("pixels" to input)).use { res -> out += normalise((res[0].value as Array<FloatArray>)[0]) }
                    }
                    onProgress(k + 1, candidates.size)
                }
                return out
            } }
        } finally { retr.values.forEach { runCatching { it.release() } } }
    }

    private fun dot(a: FloatArray, b: FloatArray): Float { var s = 0f; for (i in a.indices) s += a[i] * b[i]; return s }
    private fun normalise(v: FloatArray): FloatArray { var s = 0f; for (x in v) s += x * x; val n = sqrt(s).takeIf { it > 0f } ?: 1f; return FloatArray(v.size) { v[it] / n } }
}

/** CLIP ki tasveer taiyari: chhoti bhuja 224 (smooth), beech se 224x224, RGB, CLIP ke mean/std se. Layout [3][224][224]. */
object ClipImage {
    const val SIDE = 224
    private val MEAN = floatArrayOf(0.48145466f, 0.4578275f, 0.40821073f)
    private val STD = floatArrayOf(0.26862954f, 0.26130258f, 0.27577711f)

    fun pixels(src: Bitmap): FloatArray {
        val scale = SIDE.toFloat() / minOf(src.width, src.height)
        val w = maxOf(SIDE, Math.round(src.width * scale)); val h = maxOf(SIDE, Math.round(src.height * scale))
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        val x0 = (w - SIDE) / 2; val y0 = (h - SIDE) / 2
        val px = IntArray(SIDE * SIDE); scaled.getPixels(px, 0, SIDE, x0, y0, SIDE, SIDE)
        if (scaled !== src) scaled.recycle()
        val out = FloatArray(3 * SIDE * SIDE); val plane = SIDE * SIDE
        for (i in px.indices) {
            val c = px[i]
            out[i] = (((c shr 16) and 0xff) / 255f - MEAN[0]) / STD[0]
            out[plane + i] = (((c shr 8) and 0xff) / 255f - MEAN[1]) / STD[1]
            out[2 * plane + i] = ((c and 0xff) / 255f - MEAN[2]) / STD[2]
        }
        return out
    }
}
