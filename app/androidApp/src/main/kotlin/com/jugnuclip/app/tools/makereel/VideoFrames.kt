package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import java.io.File

/** Video overlay ke frame, export ke waqt ek-ek karke. Pichhla frame yaad rahta hai (usi pal dobara na nikle). */
internal class VideoFrames private constructor(private val source: MediaMetadataRetriever, private val side: Int) {
    private var last: Bitmap? = null
    private var at = -1L

    fun at(seconds: Double): Bitmap? {
        val us = (seconds * 30).toLong() * 1_000_000 / 30
        if (us == at) return last
        at = us
        val got = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 27) source.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST, side, side)
            else source.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST)
        }.getOrNull()
        if (got != null) last = got
        return last
    }

    fun close() { runCatching { source.release() } }

    companion object {
        fun open(file: File, side: Int): VideoFrames? = runCatching { VideoFrames(MediaMetadataRetriever().apply { setDataSource(file.path) }, side) }.getOrNull()
    }
}
