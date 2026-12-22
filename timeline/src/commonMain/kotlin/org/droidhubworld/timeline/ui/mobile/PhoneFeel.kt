package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.BeatCache

/** Timeline ka ehsaas: kinare beat / marker par chipken ya nahi, aur halka vibration. App me yaad rehta hai; shuru me dono ON. */
internal object PhoneFeel {
    var snap by mutableStateOf(true)
        private set
    var haptics by mutableStateOf(true)
        private set

    fun load(host: TimelineHost) { snap = host.recall("feel.snap") != "0"; haptics = host.recall("feel.haptics") != "0" }
    fun snap(host: TimelineHost, on: Boolean) { snap = on; host.keep("feel.snap", if (on) "1" else "0") }
    fun haptics(host: TimelineHost, on: Boolean) { haptics = on; host.keep("feel.haptics", if (on) "1" else "0") }
    /** Jin palon par kinara aur cut chipke: beat aur nishaan. Snap band ho to koi nahi. */
    fun stops(host: TimelineHost, timeline: Timeline) = if (snap) BeatCache.all(host, timeline) + timeline.markers else emptyList()
    fun buzz(host: TimelineHost) { if (haptics) host.buzz() }
}
