package org.droidhubworld.timeline.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun textFamily(font: String) = when (font) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; "script" -> FontFamily.Cursive; else -> FontFamily.Default }

/** Text ka naapa hua roop (screen ke pixel me); banane wala `rememberTextShape`. `px` = render ka ek pixel. */
internal class TextShape(val item: TextItem, val look: TextLook, val lines: List<String>, val laid: List<TextLayoutResult>, val fit: Float, val px: Float) {
    val size = item.size * fit * px
    val line = size * TextRich.LINE.toFloat()
    val width = laid.maxOf { it.size.width }.toFloat()
    val height = line * lines.size
    /** Dabbe ka kinara (Background Box ho to uske saath). */
    val pad = (look.plate?.pad ?: 0.0).toFloat() * px
}

/** Frame se chauda ho to poora text chhota (`w` = render ki chaudai 1080 / 1920). */
@Composable
internal fun rememberTextShape(item: TextItem, wide: Double, px: Float): TextShape {
    val measurer = rememberTextMeasurer(16)
    val density = LocalDensity.current
    return remember(item, wide, px, density) {
        val look = item.style
        val lines = (if (look.caps) item.text.uppercase() else item.text).split('\n')
        fun lay(size: Float) = lines.map { t ->
            measurer.measure(t, TextStyle(Color.White, with(density) { size.toSp() }, if (look.bold) FontWeight.Bold else FontWeight.Normal, if (look.italic) FontStyle.Italic else FontStyle.Normal, fontFamily = textFamily(look.font)),
                softWrap = false, maxLines = 1)
        }
        val first = lay(item.size * px)
        val most = (wide - 90).toFloat() * px
        val now = first.maxOf { it.size.width }.toFloat()
        val fit = if (now > most && now > 0) most / now else 1f
        TextShape(item, look, lines, if (fit < 1f) lay(item.size * px * fit) else first, fit, px)
    }
}

/** CSS ka dhundhlapan (sigma = aadha) aur Compose ka alag naapte hain. */
private const val SOFT = .866f

/** `middle` ke chaaron taraf text: dabba, chamak, chhaya, rekha, phir bharav. Harkat ka scale / ghumav bulane wala lagata hai. */
internal fun DrawScope.drawRichText(shape: TextShape, middle: Offset, shown: Float = 1f, since: Float = -1f) {
    val look = shape.look; val px = shape.px; val size = shape.size
    val left = middle.x - shape.width / 2; val top = middle.y - shape.height / 2
    look.plate?.let {
        drawRoundRect(Color(textInk(it.color)).copy(alpha = it.alpha.toFloat()), Offset(left - shape.pad, top - shape.pad), Size(shape.width + 2 * shape.pad, shape.height + 2 * shape.pad), CornerRadius(it.round.toFloat() * px))
    }
    val ink = Color(textInk(shape.item.color))
    val fade = textFade(shape.item.color, look)
    val typed = TextRich.typed(shape.lines, shown)
    val stroke = look.stroke?.let { Stroke(2 * it.width.toFloat() * px, cap = StrokeCap.Round, join = StrokeJoin.Round) }

    fun each(draw: DrawScope.(TextLayoutResult, Offset) -> Unit) = shape.laid.forEachIndexed { i, r ->
        val x = left + (shape.width - r.size.width) * (look.align + 1) / 2f
        val at = Offset(x, top + shape.line * (i + .5f) - r.size.height / 2f)
        val stop = typed[i]
        if (stop < 0) draw(r, at)
        else if (stop > 0) clipRect(-this.size.width, -this.size.height, x + r.getHorizontalPosition(stop, true), 2 * this.size.height) { draw(r, at) }
    }
    /** Ek parat: akshar aur (ho to) neeche ki rekha. */
    fun coat(color: Color, brush: ((Float, Float) -> Brush)?, shadow: Shadow?, outline: Stroke?) = each { r, at ->
        val b = brush?.invoke(r.size.height / 2f - .6f * size, r.size.height / 2f + .6f * size)
        if (b != null) drawText(r, b, at, shadow = shadow, drawStyle = outline ?: Fill) else drawText(r, color, at, shadow = shadow, drawStyle = outline ?: Fill)
        if (look.underline) {
            val grow = (outline?.width ?: 0f) / 2
            val bar = Offset(at.x - grow, at.y + r.firstBaseline + .12f * size - grow); val area = Size(r.size.width + 2 * grow, .06f * size + 2 * grow)
            if (b != null) drawRect(fade!!.last().let { Color(it.second) }, bar, area) else drawRect(color, bar, area)
        }
    }
    look.glow?.let { g -> val c = Color(textInk(g.color)); repeat(2) { coat(c, null, Shadow(c, Offset.Zero, g.size.toFloat() * px * SOFT), stroke) } }
    val shadow = look.shade?.let {
        val a = it.angle * PI / 180
        Shadow(Color(textInk(it.color)).copy(alpha = it.alpha.toFloat()), Offset((cos(a) * it.far).toFloat() * px, (sin(a) * it.far).toFloat() * px), it.blur.toFloat() * px * SOFT)
    }
    if (stroke != null) coat(Color(textInk(look.stroke!!.color)), null, shadow, stroke)
    else if (shadow != null) coat(if (fade != null) Color(fade[fade.size / 2].second) else ink, null, shadow, null)
    coat(ink, fade?.let { f -> { a, b -> Brush.verticalGradient(*f.map { it.first to Color(it.second) }.toTypedArray(), startY = a, endY = b) } }, null, null)
    // sunehre par chamak, `since` = aane ke baad kitne second
    val sweep = (since - .5f) / 1.2f
    if (shape.item.color == "gold" && look.second.isEmpty() && sweep > 0f && sweep < 1f) each { r, at ->
        val w = r.size.width; val c = w * (-1.26f + 3.52f * TextAnim.bezier(.42f, 0f, .58f, 1f, sweep)); val half = w * .31f
        drawText(r, Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(.95f), Color.Transparent), Offset(c - half, 0f), Offset(c + half, 0f)), at)
    }
}
