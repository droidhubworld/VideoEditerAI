package org.droidhubworld.timeline.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Mude text ka ek tukda: line me kahan se shuru, kis index tak. */
internal class TextBit(val laid: TextLayoutResult, val from: Float, val end: Int)

/** Text ka naapa hua roop (screen ke pixel me); banane wala `rememberTextShape`. `px` = render ka ek pixel. */
internal class TextShape(val item: TextItem, val look: TextLook, val lines: List<String>, val laid: List<TextLayoutResult>, val fit: Float, val px: Float,
    /** Mudne wale text ke har line ke tukde (jude akshar saath). */
    val bits: List<List<TextBit>> = emptyList()) {
    val size = item.size * fit * px
    val line = size * TextRich.LINE.toFloat()
    val width = laid.maxOf { it.size.width }.toFloat()
    val sag = TextRich.sag(look.arc, width)
    val height = line * lines.size + sag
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
        val lines = TextRich.lines(item.text, look)
        // `gap` > 0 = justify: sirf khali jagahein chaudi (akshar judne wale akshar waise hi rahte hain)
        fun one(t: String, size: Float, gap: Float = 0f) = measurer.measure(
            buildAnnotatedString { append(t); if (gap > 0f) t.forEachIndexed { i, c -> if (c == ' ') addStyle(SpanStyle(letterSpacing = with(density) { gap.toSp() }), i, i + 1) } },
            TextStyle(Color.White, with(density) { size.toSp() }, if (look.bold) FontWeight.Bold else FontWeight.Normal, if (look.italic) FontStyle.Italic else FontStyle.Normal, fontFamily = textFamily(look.font)),
            softWrap = false, maxLines = 1)
        fun lay(size: Float) = lines.map { one(it, size) }
        val first = lay(item.size * px)
        val most = (wide - 90).toFloat() * px
        val now = first.maxOf { it.size.width }.toFloat()
        val fit = if (now > most && now > 0) most / now else 1f
        val plain = if (fit < 1f) lay(item.size * px * fit) else first
        val full = plain.maxOf { it.size.width }.toFloat()
        val laid = plain.mapIndexed { i, r -> val gap = TextRich.stretch(look, lines[i], r.size.width.toFloat(), full); if (gap > 0f) one(lines[i], item.size * px * fit, gap) else r }
        val bits = if (look.arc == 0.0) emptyList() else lines.mapIndexed { i, t ->
            var from = 0
            TextRich.steps(t).map { end -> TextBit(one(t.substring(from, end), item.size * px * fit), laid[i].getHorizontalPosition(from, true), end).also { from = end } }
        }
        TextShape(item, look, lines, laid, fit, px, bits)
    }
}

/** CSS ka dhundhlapan (sigma = aadha) aur Compose ka alag naapte hain. */
private const val SOFT = .866f

/** `middle` ke chaaron taraf text: dabba, chamak, chhaya, rekha, phir bharav. Harkat ka scale / ghumav bulane wala lagata hai. */
internal fun DrawScope.drawRichText(shape: TextShape, middle: Offset, shown: Float = 1f, since: Float = -1f) {
    val look = shape.look; val px = shape.px; val size = shape.size
    val left = middle.x - shape.width / 2; val top = middle.y - shape.height / 2
    look.plate?.let {
        val w = shape.width + 2 * shape.pad; val h = shape.height + 2 * shape.pad
        val color = Color(textInk(it.color)); val alpha = it.alpha.toFloat()
        val corner = CornerRadius(minOf(it.round.toFloat() * px, w / 2, h / 2)); val at = Offset(left - shape.pad, top - shape.pad)
        val dots = PlateShape.dots(it.kind, w / px, h / px)
        if (it.kind == "neon") {
            drawRoundRect(color.copy(alpha = alpha * .25f), at, Size(w, h), corner)
            PlateShape.NEON.forEach { (thick, seen) -> drawRoundRect(color.copy(alpha = seen), at, Size(w, h), corner, Stroke(thick * px)) }
        } else if (dots.isEmpty()) drawRoundRect(color.copy(alpha = alpha), at, Size(w, h), corner)
        else drawPath(Path().apply {
            if (it.kind == "speech") addRoundRect(RoundRect(Rect(at, Size(w, h)), corner))
            dots.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(middle.x + x * px, middle.y + y * px) else lineTo(middle.x + x * px, middle.y + y * px) }
            close()
        }, color.copy(alpha = alpha))
    }
    val ink = Color(textInk(shape.item.color))
    val fade = textFade(shape.item.color, look)
    val typed = TextRich.typed(shape.lines, shown)
    val stroke = look.stroke?.let { Stroke(2 * it.width.toFloat() * px, cap = StrokeCap.Round, join = StrokeJoin.Round) }

    var shift = 0f   // glitch ki parchhai
    fun each(draw: DrawScope.(TextLayoutResult, Offset) -> Unit) = shape.laid.forEachIndexed { i, r ->
        val x = left + (shape.width - r.size.width) * TextRich.side(look.align) + shift
        if (look.arc != 0.0) {
            val radius = TextRich.radius(look.arc, shape.width); val y = top + (if (look.arc < 0) shape.sag else 0f) + shape.line * (i + .5f)
            shape.bits[i].forEach { b ->
                if (typed[i] in 0 until b.end) return@forEach
                val (dx, dy, turn) = TextRich.bend(radius, x + b.from + b.laid.size.width / 2f - middle.x)
                withTransform({ translate(middle.x + dx, y + dy); rotate(turn, Offset.Zero) }) { draw(b.laid, Offset(-b.laid.size.width / 2f, -b.laid.size.height / 2f)) }
            }
            return@forEachIndexed
        }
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
    if (look.glitch) for ((side, color) in listOf(-1 to TextRich.GLITCH_LEFT, 1 to TextRich.GLITCH_RIGHT)) { shift = side * TextRich.GLITCH * size; coat(Color(textInk(color)), null, null, null) }
    shift = 0f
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
