package org.droidhubworld.timeline.ui.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.model.Pieces

/** Cut / copy ki cheezein; project badalne par bhi rehti hain, isliye har file ka poora path bhi yaad. */
internal object DeskClipboard {
    private var pieces by mutableStateOf(Pieces())
    private var paths = emptyMap<String, String>()
    val isEmpty get() = pieces.isEmpty

    fun put(taken: Pieces, resolve: (String) -> String?) {
        paths = (taken.clips.map { it.source } + taken.overlays.map { it.source } + taken.voices.map { it.source }).distinct().mapNotNull { s -> resolve(s)?.let { s to it } }.toMap()
        pieces = taken
    }

    /** Isi project ki file ka naam waisa hi; doosre project ki ho to poora path. */
    fun take(resolve: (String) -> String?): Pieces {
        fun here(s: String) = paths[s]?.takeIf { it != resolve(s) } ?: s
        return pieces.copy(clips = pieces.clips.map { it.copy(source = here(it.source)) }, overlays = pieces.overlays.map { it.copy(source = here(it.source)) }, voices = pieces.voices.map { it.copy(source = here(it.source)) })
    }
}
