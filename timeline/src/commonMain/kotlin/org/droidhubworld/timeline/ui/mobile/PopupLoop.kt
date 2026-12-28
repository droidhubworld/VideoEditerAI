package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.model.*

/** Popup kis kism ki cheez par chal raha hai. */
internal const val MINI_CLIP = 0
internal const val MINI_OVERLAY = 1
internal const val MINI_VOICE = 2
internal const val MINI_WORD = 3

/** `at` (`MINI_*`, kaunsa) kab se kab tak; null = poora project. */
internal fun Timeline.miniSpan(at: Pair<Int, Int>?): Pair<Double, Double> = when (at?.first) {
    MINI_VOICE -> voices.getOrNull(at.second)?.let { it.start to it.duration }
    MINI_WORD -> words.getOrNull(at.second)?.let { it.start to it.duration }
    null -> null
    else -> span(at)
} ?: (0.0 to totalSeconds)

/** Popup me ▶: sirf ek hissa baar-baar (chuni clip, ya transition ke aas-paas). User roke ya kahin aur jaye to band. */
@Stable
internal class LoopPlay(private val scope: CoroutineScope, private val seek: (Double) -> Unit, private val play: () -> Unit, private val playing: () -> Boolean,
                        /** Der se aaya frame agli clip na dikha de: hisse ke ant par rok. */
                        private val fence: (Double?) -> Unit = {}) {
    var on by mutableStateOf(false)
        private set
    private var job: Job? = null

    fun stop() { if (on) fence(null); on = false; job?.cancel() }
    fun start(part: Pair<Double, Double>, time: Double) {
        on = true; fence(part.second - .001)
        if (time < part.first - 1e-6 || time >= part.second - .05) again(part) else play()
    }
    /** Samay ya chalna badla: hissa poora hua (ya project ka ant aa gaya) to phir shuru se. */
    fun tick(part: Pair<Double, Double>?, time: Double, going: Boolean) {
        if (!on || job?.isActive == true) return
        if (part == null) { stop(); return }
        fence(part.second - .001)   // loop ke beech clip chhoti-badi hui ho to
        if (time >= part.second - .03 || !going) again(part)
    }
    private fun again(part: Pair<Double, Double>) {
        job?.cancel()
        job = scope.launch { seek(part.first); delay(60); if (on && !playing()) play() }
    }
}
