package org.droidhubworld.timeline.ui.editor

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.Ed
import org.droidhubworld.timeline.ui.desktop.MediaType
import org.droidhubworld.timeline.ui.desktop.library.SwitchRow
import org.droidhubworld.timeline.ui.desktop.mediaType

/** "Smooth playback copies": chalu ho to timeline ki badi videos ki halki copy ek-ek karke peechhe banti hain. */
internal class PlaybackCopies(private val host: TimelineHost, private val scope: CoroutineScope) {
    var on by mutableStateOf(host.lightCopies && host.recall(KEY) == "1"); private set
    private var ready by mutableStateOf(emptySet<String>())
    private var wanted by mutableStateOf(emptySet<String>())
    private var percent by mutableStateOf(-1)
    private val failed = mutableSetOf<String>()

    fun set(value: Boolean) {
        on = value; host.keep(KEY, if (value) "1" else "")
        if (!value) { ready = emptySet(); failed.clear(); scope.launch { host.dropLightCopies() } }
    }

    /** Editor me ek baar. */
    @Composable
    fun Keep(timeline: Timeline) {
        val videos = remember(timeline.clips) { timeline.clips.map { it.source }.distinct().filter { mediaType(it) == MediaType.VIDEO }.mapNotNull { host.resolve(timeline, it) }.toSet() }
        LaunchedEffect(on, videos) {
            wanted = videos
            if (!on) return@LaunchedEffect
            delay(1500)   // import / trim ke beech nahi
            try {
                for (path in videos) if (path !in ready && path !in failed) { percent = 0; if (host.lightCopy(path) { percent = it }) ready += path else failed += path }
            } finally { percent = -1 }
        }
    }

    /** Settings aur Pro tools dono me yahi. */
    @Composable
    fun Rows() {
        val s = LocalEditorLabels.current
        if (host.lightCopies) SwitchRow(s.prop(Prop.SET_PROXY), on, Modifier.fillMaxWidth(), onChange = ::set)
        Text(s.prop(if (host.lightCopies) Prop.COPY_NOTE else Prop.COPY_AUTO), color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp)
        if (on && wanted.isNotEmpty()) Text("${ready.count { it in wanted }} / ${wanted.size} ${s.prop(Prop.COPY_READY)}" + if (percent >= 0) " · $percent%" else "", color = Ed.Accent, fontSize = 11.sp)
    }

    private companion object { const val KEY = "lightCopies" }
}
