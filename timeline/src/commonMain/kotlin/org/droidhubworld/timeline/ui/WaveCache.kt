package org.droidhubworld.timeline.ui

import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.CancellationException
import org.droidhubworld.timeline.host.TimelineHost
import kotlin.math.abs

/** Aawaz ki asli lehar: file ek-ek minute ke tukdon me, har second `RATE` bindu. Ek tukda ek hi baar nikalta hai. */
internal object WaveCache {
    private const val RATE = 50
    private const val PCM = 8000
    private val parts = mutableStateMapOf<String, Map<Int, ByteArray>>()
    private val none = mutableStateMapOf<String, Boolean>()   // host lehar nahi deta (web / phone)
    private val running = HashSet<String>()

    fun missing(path: String) = path in none

    /** `from`..`to` second wale tukde mangwao (jo pehle se hain wo chhodo). */
    suspend fun load(host: TimelineHost, path: String, from: Double, to: Double) {
        for (minute in (from / 60).toInt()..(to / 60).toInt()) {
            val key = "$path#$minute"
            if (path in none || parts[path]?.containsKey(minute) == true || !running.add(key)) continue
            try {
                val pcm = try { host.pcm(path, minute * 60.0, 60.0) } catch (e: CancellationException) { throw e } catch (_: Exception) { ByteArray(0) }
                if (pcm == null) none[path] = true else parts[path] = parts[path].orEmpty() + (minute to peaks(pcm))
            } finally { running.remove(key) }
        }
    }

    private fun peaks(pcm: ByteArray): ByteArray {
        val size = PCM / RATE
        return ByteArray(pcm.size / 2 / size) { k ->
            var top = 0
            for (i in k * size until (k + 1) * size) top = maxOf(top, abs((pcm[i * 2 + 1].toInt() shl 8) or (pcm[i * 2].toInt() and 0xFF)))
            (top shr 8).coerceAtMost(127).toByte()
        }
    }

    /** Ek file padhne wala: `a`..`b` second ki sabse oonchi aawaz, 0..1 (abhi na aayi ho to 0). */
    fun reader(path: String): (Double, Double) -> Float {
        val mine = parts[path].orEmpty()
        return { a, b ->
            val first = (a * RATE).toInt().coerceAtLeast(0)
            val last = maxOf(first, (b * RATE).toInt())
            val step = maxOf(1, (last - first) / 24)   // bahut chhote zoom par har bindu nahi
            var top = 0
            var i = first
            while (i <= last) { mine[i / (60 * RATE)]?.getOrNull(i % (60 * RATE))?.let { top = maxOf(top, it.toInt()) }; i += step }
            top / 127f
        }
    }
}
