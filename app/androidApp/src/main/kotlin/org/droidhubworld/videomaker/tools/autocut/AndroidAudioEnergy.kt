package org.droidhubworld.videomaker.tools.autocut

import android.media.MediaMetadataRetriever
import java.io.File
import kotlin.math.sqrt

/** Video ki awaaz ki taakat (RMS) har `windowSec` ki. Poora PCM yaad me nahi rakhta. */
class AndroidAudioEnergy : AudioEnergy {
    override suspend fun windows(video: File, windowSec: Double): DoubleArray? {
        val out = ArrayList<Double>(); var n = 0; var sum = 0.0
        val has = AudioDecoder.decode(video) { mono, count, rate ->
            val perWin = (rate * windowSec).toInt().coerceAtLeast(1)
            for (k in 0 until count) {
                val m = mono[k].toDouble(); sum += m * m; n++
                if (n >= perWin) { out += sqrt(sum / n); sum = 0.0; n = 0 }
            }
        }
        if (!has) return null
        if (n > 0) out += sqrt(sum / n)
        return out.toDoubleArray()
    }

    companion object {
        fun durationSeconds(f: File): Double {
            val r = MediaMetadataRetriever()
            return try { r.setDataSource(f.path); (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000.0 } finally { r.release() }
        }
    }
}
