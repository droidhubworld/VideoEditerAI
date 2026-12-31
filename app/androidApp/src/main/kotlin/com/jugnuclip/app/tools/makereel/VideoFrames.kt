package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Video overlay ke frame, export ke waqt ek-ek karke. Pehle `SequentialDecoder` (ek hi decoder);
 * wo na khule ya beech me fail ho (10 bit, anjaan codec) to `MediaMetadataRetriever` (dheema, par chalta hai).
 */
internal class VideoFrames private constructor(private val file: File, private val side: Int, private val wide: Int) {
    private var decoder: SequentialDecoder? = null
    private var slow: MediaMetadataRetriever? = null
    private var gaveUp = false
    private var last: Bitmap? = null
    /** Abhi wale frame ka file me samay (us); badle to hi naya frame. */
    var at = -1L; private set
    private var count = 0
    private var spentMs = 0L

    fun at(seconds: Double): Bitmap? {
        // frame ka samay microsecond me kata hota hai (33333): bina is chhoot ke har doosra-teesra frame ek peechhe rah jata tha, aur main video ke upar rakha kata insaan dohra dikhta tha
        val us = (seconds * 30 + .1).toLong() * 1_000_000 / 30
        if (us == at) return last
        at = us
        val began = System.nanoTime()
        val got = fast(us) ?: retrieve(us)
        if (got != null) last = got
        count++; spentMs += (System.nanoTime() - began) / 1_000_000
        return last
    }

    private fun fast(us: Long): Bitmap? {
        if (gaveUp) return null
        return try {
            // pehli zaroorat par hi khulta hai (jitne overlay abhi dikh rahe, utne hi decoder)
            val d = decoder ?: SequentialDecoder.open(file, side, wide)?.also { decoder = it }
            if (d == null) { gaveUp = true; null } else d.at(us)
        } catch (e: Exception) {
            Log.w(TAG, "decoder fail, retriever par", e)
            gaveUp = true; decoder?.close(); decoder = null
            null
        }
    }

    private fun retrieve(us: Long): Bitmap? = runCatching {
        val r = slow ?: MediaMetadataRetriever().apply { setDataSource(file.path) }.also { slow = it }
        if (Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, side, side)
        else r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
    }.getOrNull()

    fun close() {
        if (count > 0) "overlay frames=$count avg=${spentMs / count} ms ${if (gaveUp) "retriever" else "sequential"} ${last?.width}x${last?.height} ${file.name}".let {
            Log.i(TAG, it); com.jugnuclip.app.jobs.JobLog.sink(it)
        }
        decoder?.close(); decoder = null
        runCatching { slow?.release() }; slow = null
    }

    companion object {
        private const val TAG = "VideoFrames"
        /** `side` = lambi bhuja ki seema; `wide` = dikhne wale (ghumaye hue) frame ki zaroori chaudai. */
        fun open(file: File, side: Int, wide: Int): VideoFrames? = if (file.isFile) VideoFrames(file, side, wide) else null
    }
}
