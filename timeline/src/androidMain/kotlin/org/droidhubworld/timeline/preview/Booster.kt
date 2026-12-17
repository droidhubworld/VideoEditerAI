package org.droidhubworld.timeline.preview

import android.media.audiofx.LoudnessEnhancer
import kotlin.math.log10

/** Player ki aawaz 100% se upar nahi jati; upar ka hissa `LoudnessEnhancer` se. */
internal class Booster(private val session: () -> Int, private val volume: (Float) -> Unit) {
    private var louder: LoudnessEnhancer? = null

    fun set(gain: Float) {
        volume(gain.coerceIn(0f, 1f))
        runCatching {
            if (gain > 1.001f) (louder ?: LoudnessEnhancer(session()).also { louder = it }).apply { setTargetGain((2000 * log10(gain)).toInt()); enabled = true }
            else louder?.enabled = false
        }
    }

    fun release() { runCatching { louder?.release() }; louder = null }
}
