package org.droidhubworld.timeline.ui.editor

import kotlinx.coroutines.CoroutineScope
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.model.Timeline

/** Alag tools ("desk") ko editor se jo chahiye; har lambda hamesha abhi ka haal deta hai, isliye ek hi baar banta hai. */
internal class DeskLink(
    val host: TimelineHost, val scope: CoroutineScope, private val labels: () -> EditorLabels,
    val history: () -> History, val onHistory: (History) -> Unit, val time: () -> Double, val selected: () -> Int,
    val playing: () -> Boolean, val play: () -> Unit, val seek: (Double) -> Unit, val pick: (Int) -> Unit,
    /** Cheez ko shuru se sunao / dikhao: (0 clip, 1 voiceover, 2 overlay), kaunsi. */
    val hear: (Int, Int) -> Unit, val stop: () -> Unit,
) {
    val s get() = labels()
}

/** Tool ki sheet ka dimaag: chhote naam, taaki kaam padhne me saaf rahe. */
internal abstract class Desk(protected val link: DeskLink) {
    protected val host get() = link.host
    protected val s get() = link.s
    protected val current get() = link.history()
    protected val timeline: Timeline get() = link.history().present
    protected val time get() = link.time()
    protected val selected get() = link.selected()
    protected val playing get() = link.playing()
    protected fun onHistory(h: History) = link.onHistory(h)
    protected fun onPlay() = link.play()
    protected fun onSeek(t: Double) = link.seek(t)
    protected fun onPicked(i: Int) = link.pick(i)
    protected fun videoOnly() = link.host.message(link.s.onlyVideo)
}

internal val PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")
internal fun video(source: String) = source.substringAfterLast('.').lowercase() !in PHOTOS
