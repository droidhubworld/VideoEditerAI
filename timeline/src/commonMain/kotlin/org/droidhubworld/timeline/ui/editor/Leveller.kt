package org.droidhubworld.timeline.ui.editor

import androidx.compose.ui.graphics.toPixelMap
import kotlinx.coroutines.CancellationException
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.AutoLevel
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

/** Is pal ki tasveer seedhi karne wala `Clip.rotate`; na mile to sandesh aur null. */
internal suspend fun levelled(host: TimelineHost, path: String?, at: Double, s: EditorLabels): Int? {
    val turn = try {
        val picture = path?.let { host.frame(it, at).decodeToImageBitmap() } ?: return null
        val map = picture.toPixelMap(); val step = maxOf(1, maxOf(map.width, map.height) / 320)
        val w = map.width / step; val h = map.height / step
        AutoLevel.turn(FloatArray(w * h) { i -> map[i % w * step, i / w * step].let { c -> .299f * c.red + .587f * c.green + .114f * c.blue } }, w, h)
    } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    host.message(s.prop(if (turn == null) Prop.LEVEL_NONE else Prop.LEVEL_DONE))
    return turn?.roundToInt()
}
