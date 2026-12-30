package com.jugnuclip.app.tools.blueprint

import android.graphics.Bitmap
import android.media.FaceDetector
import android.media.Image
import com.jugnuclip.app.engine.Look
import com.jugnuclip.app.tools.bestclips.walkFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.model.Blueprint
import org.droidhubworld.timeline.model.Blueprint.H
import org.droidhubworld.timeline.model.Blueprint.W
import java.io.File

/** Video / photo ke chhote frame (`Blueprint`) aur chehre. Chehra Android ke apne `FaceDetector` se: kuchh download nahi, par sirf saamne se dikhte chehre. */
object Looker {
    private const val FACE_W = 240

    /** `spans` = file ke (kahan se, kitne second) hisse; `step` = har kitne second ek frame; `facesEvery` 0 = chehre nahi. */
    suspend fun video(file: File, spans: List<Pair<Double, Double>>, step: Double, facesEvery: Double, onProgress: (Int) -> Unit): Look {
        val frames = ArrayList<Blueprint.Frame>(); val faces = ArrayList<Pair<Double, Double>>(); val all = spans.sumOf { it.second }; var done = 0.0
        for ((from, seconds) in spans) { var next = 0; var nextFace = 0; var told = -1
            walkFrames(file, (from * 1e6).toLong(), ((from + seconds) * 1e6).toLong()) { us, img, full, turn -> val t = us / 1e6
                if (t + 1e-4 >= next * step) { val small = shrink(img(), full, turn, W, H); while (t + 1e-4 >= next * step) { frames += Blueprint.Frame(from + next * step, small); next++ } }   // dheemi video: wahi tasveer dobara
                if (facesEvery > 0 && t + 1e-4 >= nextFace * facesEvery) { val i = img(); val tall = tall(i.cropRect.width(), i.cropRect.height(), turn); faces += from + t to face(shrink(i, full, turn, FACE_W, tall), FACE_W, tall); nextFace++ }
                val p = ((done + t) / all * 100).toInt().coerceIn(0, 100); if (p != told) { told = p; onProgress(p) } }
            done += seconds }
        return Look(frames, faces)
    }

    suspend fun photo(file: File): Look = withContext(Dispatchers.Default) {
        val b = com.jugnuclip.app.tools.makereel.loadPicture(file, 720) ?: return@withContext Look(emptyList(), emptyList())
        fun at(w: Int, h: Int) = IntArray(w * h).also { px -> Bitmap.createScaledBitmap(b, w, h, true).copy(Bitmap.Config.ARGB_8888, false).getPixels(px, 0, w, 0, 0, w, h) }
        val tall = tall(b.width, b.height, 0); Look(listOf(Blueprint.Frame(0.0, at(W, H))), listOf(0.0 to face(at(FACE_W, tall), FACE_W, tall)))
    }

    private fun tall(w: Int, h: Int, turn: Int) = (if (turn % 180 == 0) FACE_W.toDouble() * h / w else FACE_W.toDouble() * w / h).toInt().coerceIn(100, 540) / 2 * 2

    /** Sabse bade chehre ki unchai, frame ka hissa (0 = nahi mila). */
    private fun face(px: IntArray, w: Int, h: Int): Double = try {
        val b = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).copy(Bitmap.Config.RGB_565, false); val found = arrayOfNulls<FaceDetector.Face>(4); val n = FaceDetector(w, h, 4).findFaces(b, found)
        // do aankhon ke beech ki doori ka teen guna = thodi se maatha
        (0 until n).mapNotNull { found[it] }.filter { it.confidence() > .45f }.maxOfOrNull { it.eyesDistance() * 3.0 / h }?.coerceAtMost(1.0) ?: 0.0
    } catch (e: Throwable) { 0.0 }   // kisi phone me ye hissa na ho to bina chehre ke

    /** YUV -> `w` x `h` RGB, sahi disha me ghumakar. Har khane se kuchh hi pixel (tez). */
    private fun shrink(img: Image, full: Boolean, turn: Int, w: Int, h: Int): IntArray {
        val ten = if (img.format == 54) 1 else 0; val p = img.planes; val buf = Array(3) { p[it].buffer }; val row = IntArray(3) { p[it].rowStride }; val px = IntArray(3) { p[it].pixelStride }; val c = img.cropRect; val sw = c.width(); val sh = c.height(); val taps = if (w <= W) 6 else 1
        fun at(k: Int, x: Int, y: Int) = buf[k].get(y * row[k] + x * px[k] + ten).toInt() and 255
        return IntArray(w * h) { i -> var ys = 0; var us = 0; var vs = 0
            for (a in 0 until taps) for (b in 0 until taps) { val u = (i % w + (a + .5) / taps) / w; val v = (i / w + (b + .5) / taps) / h
                val (fx, fy) = when (turn) { 90 -> v to 1 - u; 180 -> 1 - u to 1 - v; 270 -> 1 - v to u; else -> u to v }
                val x = (c.left + fx * sw).toInt().coerceIn(c.left, c.right - 1); val y = (c.top + fy * sh).toInt().coerceIn(c.top, c.bottom - 1); ys += at(0, x, y); us += at(1, x / 2, y / 2); vs += at(2, x / 2, y / 2) }
            val n = taps * taps; val y = if (full) ys / n.toFloat() else (ys / n.toFloat() - 16) * 1.164f; val k = if (full) 1f else 1.138f; val cb = (us / n.toFloat() - 128) * k; val cr = (vs / n.toFloat() - 128) * k
            fun b(f: Float) = f.toInt().coerceIn(0, 255)
            -0x1000000 or (b(y + 1.402f * cr) shl 16) or (b(y - .344f * cb - .714f * cr) shl 8) or b(y + 1.772f * cb) }
    }
}
