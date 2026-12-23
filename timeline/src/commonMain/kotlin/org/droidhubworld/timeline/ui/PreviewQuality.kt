package org.droidhubworld.timeline.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.TimelineHost

/** View › Preview quality: preview ke frame kitne chaude banen. Export par koi asar nahi. */
internal object PreviewQuality {
    val WIDTHS = listOf(240, 360, 720)
    private const val KEY = "preview.width"
    var width by mutableStateOf(360)
        private set

    fun load(host: TimelineHost) = use(host, host.recall(KEY)?.toIntOrNull()?.takeIf { it in WIDTHS } ?: 360)

    fun pick(host: TimelineHost, to: Int) { use(host, to); host.keep(KEY, "$to") }

    private fun use(host: TimelineHost, to: Int) { width = to; host.previewWidth = to }
}
