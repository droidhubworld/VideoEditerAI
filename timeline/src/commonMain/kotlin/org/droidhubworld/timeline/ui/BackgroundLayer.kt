package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import org.droidhubworld.timeline.model.textInk
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.CanvasBack
import org.droidhubworld.timeline.model.Gradient
import org.droidhubworld.timeline.model.Timeline
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Gradient ka brush (hisaab makereel.py aur Android jaisa). */
internal fun gradientBrush(g: Gradient, size: Size): Brush {
    val colors = listOf(colorOfHex(g.from), colorOfHex(g.to))
    val center = Offset(size.width / 2, size.height / 2)
    if (g.radial) return Brush.radialGradient(colors, center, (hypot(size.width, size.height) / 2).coerceAtLeast(1f))
    val turn = g.angle * kotlin.math.PI / 180
    val d = Offset(cos(turn).toFloat(), sin(turn).toFloat())
    val half = (abs(size.width * d.x) + abs(size.height * d.y)) / 2
    return Brush.linearGradient(colors, center - d * half, center + d * half)
}

/** Text ka rang ("gold" jaise naam bhi). */
internal fun inkOf(ink: String) = Color(textInk(ink))
internal fun colorOfHex(hex: String) = Color(0xFF000000 or hex.drop(1).toLong(16))

/** Gradient, texture aur apni tasveer wala background (rang aur dhundhla `PreviewPane` khud banata hai). */
@Composable
internal fun BackgroundLayer(host: TimelineHost, timeline: Timeline, back: CanvasBack) {
    back.gradient?.let { g -> Canvas(Modifier.fillMaxSize()) { drawRect(gradientBrush(g, size)) } }
    val path = back.texture?.let { CanvasBack.texture(it) } ?: back.image?.let { host.resolve(timeline, it) }
    val picture = rememberPicture(host, path) ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val radius = minOf(maxWidth, maxHeight) * CanvasBack.MAX_IMAGE_BLUR * (back.imageBlur / 100f)
        val b = back.brightness / 100f
        val light = if (back.brightness == 100) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(b, b, b, 1f) })
        Image(picture, null, Modifier.fillMaxSize().then(if (back.imageBlur > 0) Modifier.blur(radius) else Modifier),
            contentScale = if (back.fit) ContentScale.Fit else ContentScale.Crop, colorFilter = light)
    }
}
