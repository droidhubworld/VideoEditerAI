package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.*

private const val STYLES = 16

/** "Soon" tiles ki chalti jhalak. Yeh sirf tile ke liye hai, video par lagne wali animation abhi bani nahi. */
@Composable
internal fun SoonThumb(picture: ImageBitmap, index: Int, tab: Int, seconds: State<Float>) {
    Canvas(Modifier.fillMaxSize().clipToBounds()) {
        val t = seconds.value   // 0..2
        // p: 0 = gayab, 1 = poori tasveer
        val p = when (tab) {
            0 -> t.coerceAtMost(1f)
            1 -> (2f - t).coerceAtMost(1f)
            else -> .5f - .5f * cos(t * PI.toFloat())
        }
        draw(picture, index % STYLES, index / STYLES, p)
    }
}

private fun DrawScope.photo(picture: ImageBitmap, dx: Float = 0f, dy: Float = 0f, alpha: Float = 1f) {
    val side = min(picture.width, picture.height)
    drawImage(picture, IntOffset((picture.width - side) / 2, (picture.height - side) / 2), IntSize(side, side),
        IntOffset(dx.roundToInt(), dy.roundToInt()), IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha)
}

private fun DrawScope.part(picture: ImageBitmap, area: Rect, dx: Float = 0f, dy: Float = 0f) =
    clipRect(area.left + dx, area.top + dy, area.right + dx, area.bottom + dy) { photo(picture, dx, dy) }

private fun DrawScope.inside(picture: ImageBitmap, build: Path.() -> Unit) = clipPath(Path().apply(build)) { photo(picture) }

private fun DrawScope.draw(picture: ImageBitmap, style: Int, turn: Int, p: Float) {
    val w = size.width; val h = size.height; val off = 1f - p
    val sign = if (turn % 2 == 0) 1f else -1f
    val upright = turn / 2 % 2 == 1   // teesre-chauthe chakkar me disha khadi
    when (style) {
        0 -> {   // wipe
            val cut = if (upright) Rect(0f, if (sign > 0) 0f else h * off, w, if (sign > 0) h * p else h)
            else Rect(if (sign > 0) 0f else w * off, 0f, if (sign > 0) w * p else w, h)
            part(picture, cut)
        }
        1 -> for (i in 0..4) part(picture, if (upright) Rect(0f, h * i / 5, w, h * (i + p) / 5) else Rect(w * i / 5, 0f, w * (i + p) / 5, h))   // blinds
        2 -> inside(picture) { val r = p * w * .72f; addOval(Rect(w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r)) }
        3 -> inside(picture) {   // tirchha
            val e = p * 2 * w
            if (sign > 0) { moveTo(0f, 0f); lineTo(e, 0f); lineTo(0f, e) } else { moveTo(w, h); lineTo(w - e, h); lineTo(w, h - e) }
            close()
        }
        4 -> {   // darwaze
            val shift = off * w / 2 * if (sign > 0) 1 else -1
            if (upright) { part(picture, Rect(0f, 0f, w, h / 2), dy = -shift); part(picture, Rect(0f, h / 2, w, h), dy = shift) }
            else { part(picture, Rect(0f, 0f, w / 2, h), dx = -shift); part(picture, Rect(w / 2, 0f, w, h), dx = shift) }
        }
        5 -> for (i in 0 until 16) if ((i * 7 + turn * 3) % 16 < p * 16) part(picture, Rect(w * (i % 4) / 4, h * (i / 4) / 4, w * (i % 4 + 1) / 4, h * (i / 4 + 1) / 4))
        6 -> { photo(picture); drawRect(if (sign > 0) Color.White else Color.Black, alpha = off) }
        7 -> for (i in 0..4) {   // motion blur
            val d = sign * off * w * (.25f + i * .14f)
            photo(picture, if (upright) 0f else d, if (upright) d else 0f, if (i == 0) 1f else .4f)
        }
        8 -> scale(if (upright) 1f else max(.02f, p), if (upright) max(.02f, p) else 1f) { photo(picture) }   // palatna
        9 -> {   // chamak ke kan
            photo(picture, alpha = p)
            for (i in 0..24) {
                val x = ((i * 37 + turn * 11) % 97) / 97f * w; val y = (((i * 53) % 89) / 89f * h + off * h * sign + h) % h
                drawCircle(Color.White, w * .025f * (1 + i % 3), Offset(x, y), alpha = off)
            }
        }
        10 -> {   // neon ghera
            photo(picture, alpha = p)
            val colour = listOf(Color(0xFF4DA8FF), Color(0xFFFF4DD2), Color(0xFFFFC24D), Color(0xFF7CFF6B))[turn % 4]
            rotate(p * 360f * sign) { for (i in 0..5) drawArc(colour, i * 60f, 34f, false, Offset(w * .14f, h * .14f), androidx.compose.ui.geometry.Size(w * .72f, h * .72f), off, Stroke(w * .06f)) }
        }
        11 -> for (i in 0..7) part(picture, Rect(0f, h * i / 8, w, h * (i + 1) / 8), dx = sign * off * w * ((i * 5 % 7) - 3) / 4)   // glitch
        12 -> inside(picture) {   // heera / dil
            val r = p * w
            if (turn % 2 == 0) { moveTo(w / 2, h / 2 - r); lineTo(w / 2 + r, h / 2); lineTo(w / 2, h / 2 + r); lineTo(w / 2 - r, h / 2); close() }
            else {
                moveTo(w / 2, h / 2 + r * .8f)
                cubicTo(w / 2 - r * 1.3f, h / 2, w / 2 - r * .6f, h / 2 - r, w / 2, h / 2 - r * .35f)
                cubicTo(w / 2 + r * .6f, h / 2 - r, w / 2 + r * 1.3f, h / 2, w / 2, h / 2 + r * .8f); close()
            }
        }
        13 -> for (i in 0..3) {   // chaar tukde kono se
            val left = i % 2 == 0; val top = i / 2 == 0
            part(picture, Rect(if (left) 0f else w / 2, if (top) 0f else h / 2, if (left) w / 2 else w, if (top) h / 2 else h),
                dx = off * w * .6f * (if (left) -1 else 1), dy = off * h * .6f * (if (top) -1 else 1) * sign)
        }
        14 -> for (i in 0..3) scale(1f + off * sign.coerceAtLeast(-.35f) * (i + 1) * .25f) { photo(picture, alpha = if (i == 0) p else .3f) }   // zoom blur
        else -> rotate(off * 180f * sign) { scale(max(.05f, p)) { photo(picture) } }   // ghoomkar
    }
}
