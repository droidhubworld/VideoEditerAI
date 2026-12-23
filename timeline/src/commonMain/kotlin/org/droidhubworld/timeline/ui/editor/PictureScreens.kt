package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.Composable
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.*

/** Poore parde wale tool (Crop, Remove background) ka nishana: chuni clip ya overlay ek hi roop me. */
internal class PictureTarget(val timeline: Timeline, val at: Pair<Int, Int>) {
    val clip = if (at.first == 0) timeline.clips.getOrNull(at.second) else null
    val over = if (at.first == 1) timeline.overlays.getOrNull(at.second) else null
    val found get() = clip != null || over != null
    val source get() = clip?.source ?: over!!.source
    val speed get() = clip?.speed ?: over!!.speed
    val from get() = clip?.start ?: over!!.from
    val seconds get() = (clip?.duration ?: over!!.duration) * speed

    /** Isi cheez (ya `all` = isi kism ki har cheez) par badlav; sticker chhod sakte hain. */
    fun change(now: Timeline, all: Boolean, stickers: Boolean = true, clip: (Clip) -> Clip, over: (Overlay) -> Overlay) =
        if (at.first == 0) now.copy(clips = now.clips.mapIndexed { i, c -> if (all || i == at.second) clip(c) else c })
        else now.copy(overlays = now.overlays.mapIndexed { i, o -> if ((all || i == at.second) && (stickers || !Stickers.isSticker(o.source))) over(o) else o })
}

/** Crop ka poora parda. `now` = abhi ki timeline; kuchh na badla ho to Undo me kadam nahi. */
@Composable
internal fun CropStage(host: TimelineHost, on: PictureTarget, wide: Boolean, now: () -> Timeline, edit: (Timeline) -> Unit, close: () -> Unit) {
    val clip = on.clip
    val crop = if (clip != null) clip.crop else on.over!!.crop
    // purana chutki wala zoom / khiskav ab is dabbe me hi aa gaya
    fun put(rect: CropRect?, zoom: Double, all: Boolean) = edit(on.change(now(), all, clip = { it.copy(crop = rect, zoom = zoom, panX = 0.5, panY = 0.5) }, over = { it.copy(crop = rect, zoom = 1.0, panX = 0.5, panY = 0.5) }))
    CropScreen(host, host.resolve(on.timeline, on.source), video(on.source) && !Stickers.isSticker(on.source), on.from, on.seconds, on.speed, crop, onCancel = close,
        onDone = { rect -> if (rect != crop) put(rect, 1.0, false); close() },
        phone = if (wide) null else PhoneCrop(fill = clip?.crop != null && clip.zoom > 1.001, canFill = clip != null, turn = clip?.rotate ?: 0, format = on.timeline.format) { rect, times, all ->
            val zoom = times ?: clip?.zoom ?: 1.0
            if (all || rect != crop || clip != null && zoom != clip.zoom) put(rect, zoom, all)
            close()
        })
}

/** Remove background ka poora parda. */
@Composable
internal fun KeyStage(host: TimelineHost, on: PictureTarget, wide: Boolean, now: () -> Timeline, edit: (Timeline) -> Unit, close: () -> Unit) {
    fun put(chroma: String, all: Boolean) {
        val next = on.change(now(), all, stickers = false, clip = { it.copy(chroma = chroma) }, over = { it.copy(chroma = chroma) })
        if (next != now()) edit(next)
        close()
    }
    KeyScreen(host, host.resolve(on.timeline, on.source), video(on.source), on.from, on.seconds, on.speed, on.clip?.chroma ?: on.over!!.chroma, onCancel = close,
        onDone = { put(it, false) }, phone = !wide, onDoneAll = { put(it, true) })
}
