package org.droidhubworld.timeline.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.Place
import org.droidhubworld.timeline.model.Stickers
import kotlin.math.roundToInt

/** Chhoti tasveeron ke liye: preview jaisi seedhi. Ghumav sabse paas ke 90° tak (`rotate`, phir palat, phir `turn`: `Place` ka kram). */
internal fun ImageBitmap.faced(rotate: Int, place: String): ImageBitmap {
    val p = Place.parse(place); fun quarter(v: Double) = ((v / 90).roundToInt() % 4 + 4) % 4
    val first = quarter(rotate.toDouble()); val last = quarter(p.turn)
    if (first == 0 && last == 0 && !p.flipX && !p.flipY) return this
    val side = (first + last) % 2 == 1
    val out = ImageBitmap(if (side) height else width, if (side) width else height)
    Canvas(out).apply {
        translate(out.width / 2f, out.height / 2f); rotate(last * 90f); scale(if (p.flipX) -1f else 1f, if (p.flipY) -1f else 1f); rotate(first * 90f); translate(-width / 2f, -height / 2f)
        drawImage(this@faced, Offset.Zero, Paint())
    }
    return out
}

@Composable
internal fun faced(picture: ImageBitmap?, clip: Clip?): ImageBitmap? = remember(picture, clip?.rotate, clip?.place) { if (clip == null) picture else picture?.faced(clip.rotate, clip.place) }

/** Sticker ki sheet nahi palatti (usme kai frame hain). */
@Composable
internal fun faced(picture: ImageBitmap?, over: Overlay): ImageBitmap? = remember(picture, over.place, over.source) { if (Stickers.isSticker(over.source)) picture else picture?.faced(0, over.place) }
