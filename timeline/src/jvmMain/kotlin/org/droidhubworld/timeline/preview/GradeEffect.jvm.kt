package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.skiaImageFilter
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ImageFilter

internal actual fun gradeEffect(table: List<FloatArray>, under: RenderEffect?): RenderEffect? = runCatching {
    val (r, g, b) = table.map { t -> ByteArray(256) { (t[it * (t.size - 1) / 255] * 255 + .5f).toInt().toByte() } }
    ImageFilter.makeColorFilter(ColorFilter.makeTableARGB(null, r, g, b), under?.skiaImageFilter, null).asComposeRenderEffect()
}.getOrNull()
