package org.droidhubworld.timeline.ui.editor

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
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
        onDone = { put(it, false) }, phone = !wide, onDoneAll = { put(it, true) },
        behind = if (wide) null else { at, playing -> Behind(host, on, at, playing) })
}

/** `on` ke bina baaki project, theek us jagah se jahan `on` rakhi hai: kati jagah me wahi dikhe jo final video me dikhega. */
@Composable
private fun Behind(host: TimelineHost, on: PictureTarget, at: Double, playing: Boolean) = BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
    val t = on.timeline
    val clip = t.clips.indexOf(on.clip); val over = t.overlays.indexOf(on.over)
    val rest = remember(t, clip, over) {
        if (over >= 0) t.copy(overlays = t.overlays.filterIndexed { k, _ -> k != over }, voices = emptyList(), music = null)
        else t.copy(clips = t.clips.mapIndexed { k, c -> if (k == clip) c.copy(opacity = 0.0, texts = emptyList(), transition = "") else c }, overlays = emptyList(), voices = emptyList(), music = null, captionStyle = "", fx = emptyList())
    }
    val start = if (over >= 0) on.over!!.start else TimelineModel.starts(t).getOrElse(clip) { 0.0 }
    val w = maxWidth; val h = maxHeight; val shape = w / h
    val (fw, fh) = if (t.format == "16:9") 1920f to 1080f else 1080f to 1920f
    val spot = if (over >= 0) Framing.spot(on.over!!, shape, fw, fh, Keys.value(Keys.parse(on.over!!.keys), at)) else on.clip?.let { Framing.spot(it, shape, fw, fh, Keys.value(Keys.parse(it.keys), at)) } ?: return@BoxWithConstraints
    // poora frame dabbe jitna banao, phir utna bada karke khiskao ki tasveer ki jagah dabbe par aa jaye
    val scale = fw / spot.w
    PreviewPane(host, rest, start + at, Modifier.requiredSize(w, w * (fh / fw)).graphicsLayer {
        scaleX = scale; scaleY = scale
        translationX = (.5f - spot.cx / fw) * size.width * scale; translationY = (.5f - spot.cy / fh) * size.height * scale
    }, playing = playing, muted = true)
}
