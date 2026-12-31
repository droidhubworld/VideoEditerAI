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
/** `up` = apni line ki rekha (baseline) par aane ke liye itna neeche: dusre font wale akshar ka naap alag hota hai. */
internal class TextBit(val laid: TextLayoutResult, val from: Float, val end: Int, val up: Float, /** Neeche ki rekha: agle tukde tak. */ val span: Float)

/** Text ka naapa hua roop (screen ke pixel me); banane wala `rememberTextShape`. `px` = render ka ek pixel. */
internal class TextShape(val item: TextItem, val look: TextLook, val lines: List<String>, val laid: List<TextLayoutResult>, val fit: Float, val px: Float,
    /** Mudne ya doori wale text ke har line ke tukde (jude akshar saath). */
    val bits: List<List<TextBit>> = emptyList(), /** Har line kitni chaudi (doori samet). */ val widths: List<Float> = laid.map { it.size.width.toFloat() },
    /** Akshar alag-alag bante hain. */ val loose: Boolean = false) {
    /** Likhai ka dikhne wala dabba (sajavat isi se naapti hai). */
    val tall get() = height - line + .8f * size
    /** Har akshar kis shabd me; kul akshar, kul shabd. */
    val wordOf: IntArray by lazy { var w = 0; val o = ArrayList<Int>(); lines.forEachIndexed { i, l -> if (i > 0) w++; bits[i].forEach { b -> if (l.getOrNull(b.end - 1) == ' ') w++; o += w } }; o.toIntArray() }
    val size = item.size * fit * px
    val line = size * look.line.toFloat()
    val width = widths.max()
    val sag = TextRich.sag(look.arc, width)
    val height = line * lines.size + sag
    /** Dabbe ka kinara (Background Box ho to uske saath): baayen-daayen aur upar-neeche. */
    val pad = (look.plate?.pad ?: 0.0).toFloat() * px
    val padY = (look.plate?.high ?: 0.0).toFloat() * px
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
        fun more(i: Int, size: Float) = if (look.gap == 0.0) 0f else (TextRich.steps(lines[i]).size - 1).coerceAtLeast(0) * look.gap.toFloat() * size
        val now = first.indices.maxOf { first[it].size.width + more(it, item.size * px) }
        val fit = if (now > most && now > 0 && !look.free) most / now else 1f
        val plain = if (fit < 1f) lay(item.size * px * fit) else first
        val size = item.size * px * fit
        val own = plain.mapIndexed { i, r -> r.size.width + more(i, size) }
        val full = own.max()
        val laid = if (look.gap != 0.0) plain else plain.mapIndexed { i, r -> val gap = TextRich.stretch(look, lines[i], r.size.width.toFloat(), full); if (gap > 0f) one(lines[i], item.size * px * fit, gap) else r }
        val spread = lines.mapIndexed { i, t -> if (look.gap == 0.0) 0f else TextRich.stretch(look, t, own[i], full) }
        val widths = if (look.gap == 0.0) laid.map { it.size.width.toFloat() } else own.mapIndexed { i, w -> if (spread[i] > 0f) full else w }
        val loose = look.loose || TextRich.spelled(item.anim, look)
        val bits = if (!loose) emptyList() else lines.mapIndexed { i, t ->
            val all = TextRich.pieces(t, look.gap.toFloat() * size, spread[i]) { k -> laid[i].getHorizontalPosition(k, true) }
            all.mapIndexed { k, (from, end, x) -> val r = one(t.substring(from, end), size); TextBit(r, x, end, laid[i].firstBaseline - r.firstBaseline, if (look.arc == 0.0 && k < all.lastIndex) all[k + 1].third - x else r.size.width.toFloat()) }
        }
        TextShape(item, look, lines, laid, fit, px, bits, widths, loose)
    }
}

/** CSS ka dhundhlapan (sigma = aadha) aur Compose ka alag naapte hain. */
private const val SOFT = .866f

/** `middle` ke chaaron taraf text: dabba, chamak, chhaya, rekha, phir bharav. Harkat ka scale / ghumav bulane wala lagata hai. */
internal fun DrawScope.drawRichText(shape: TextShape, middle: Offset, shown: Float = 1f, since: Float = -1f, move: TextMove = TextMove(TextPose(1f))) {
    val look = shape.look; val px = shape.px; val size = shape.size
    val left = middle.x - shape.width / 2; val top = middle.y - shape.height / 2
    look.plate?.let {
        val w = shape.width + 2 * shape.pad; val h = shape.height + 2 * shape.padY
        val color = Color(textInk(it.color)); val alpha = it.alpha.toFloat()
        val corner = CornerRadius(minOf(it.round.toFloat() * px, w / 2, h / 2)); val at = Offset(left - shape.pad, top - shape.padY)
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
    if (look.deco.isNotEmpty()) for (f in TextDeco.forms(look.deco, shape.width, shape.tall, size, move.since, move.left)) {
        val path = Path().apply { for (i in f.dots.indices step 2) if (i == 0) moveTo(middle.x + f.dots[0], middle.y + f.dots[1]) else lineTo(middle.x + f.dots[i], middle.y + f.dots[i + 1]); if (!f.open) close() }
        val stops = f.ink.stops.map { it.first to Color(it.second) }.toTypedArray(); val xs = f.dots.filterIndexed { i, _ -> i % 2 == 0 }
        val brush = if (f.ink.flat) SolidColor(Color(f.ink.at(0))) else if (f.ink.kind == 'h') Brush.horizontalGradient(*stops, startX = middle.x + xs.min(), endX = middle.x + xs.max()) else Brush.verticalGradient(*stops, startY = middle.y + f.up, endY = middle.y + f.low)
        drawPath(path, brush, f.alpha, if (f.line > 0) Stroke(f.line, cap = StrokeCap.Butt, join = StrokeJoin.Miter) else Fill)
    }
    val pose = move.ink
    if (pose.alpha <= .004f) return
    if (pose != TextPose(1f, shown = pose.shown)) {
        // sirf likhai hilti hai (sajavat apni jagah): kaat, phir hilao
        val cut = pose.cut; val edge = .35f * size; val x0 = left - edge; val full = shape.width + 2 * edge; val y0 = middle.y - shape.tall / 2 - .14f * size; val high = shape.tall + .32f * size
        val a = if (cut < 0) x0 + full * (1 + cut) else x0; val b = if (cut < 0) x0 + full else x0 + full * cut
        val open = !pose.mask && cut == 1f
        clipRect(if (open) -this.size.width else a, if (pose.mask) y0 else -this.size.height, if (open) 2 * this.size.width else b, if (pose.mask) y0 + high else 2 * this.size.height) {
            if (pose.alpha < 1f) drawContext.canvas.saveLayer(Rect(-this.size.width, -this.size.height, 2 * this.size.width, 2 * this.size.height), Paint().apply { alpha = pose.alpha })
            withTransform({ translate(pose.dx * px, if (pose.mask) pose.skew * high else pose.dy * px); rotate(pose.turn, middle); scale(pose.scale * pose.wide, pose.scale, middle)
                if (pose.skew != 0f && !pose.mask) transform(Matrix().apply { this[1, 0] = kotlin.math.tan(pose.skew * PI / 180).toFloat(); this[3, 0] = -middle.y * this[1, 0] }) }) { drawLetters(shape, middle, shown, since, move.spell) }
            if (pose.alpha < 1f) drawContext.canvas.restore()
        }
        return
    }
    drawLetters(shape, middle, shown, since, move.spell)
}

/** Sirf akshar: chamak, chhaya, rekha, bharav (ya Art ki paratein). */
private fun DrawScope.drawLetters(shape: TextShape, middle: Offset, shown: Float, since: Float, spell: Spell?) {
    val look = shape.look; val px = shape.px; val size = shape.size
    val left = middle.x - shape.width / 2; val top = middle.y - shape.height / 2
    val ink = Color(textInk(shape.item.color))
    val fade = textFade(shape.item.color, look)
    val typed = TextRich.typed(shape.lines, shown)
    val stroke = look.stroke?.let { Stroke(2 * it.width.toFloat() * px, cap = StrokeCap.Round, join = StrokeJoin.Round) }

    var shift = 0f   // glitch ki parchhai
    /** Akshar apni chaal par: `box` = uska dabba. */
    fun DrawScope.step(k: Int, box: Rect, run: DrawScope.() -> Unit) {
        val p = spell?.at(k, shape.wordOf.size, shape.wordOf[k], shape.wordOf.last() + 1) ?: return run()
        if (p.alpha <= .004f || p.scale <= .004f || kotlin.math.abs(p.wide) <= .004f) return
        if (TextRoll.has(spell.loop)) { val x = box.center.x - middle.x
            if (p.alpha < .995f) drawContext.canvas.saveLayer(Rect(-this.size.width, -this.size.height, 2 * this.size.width, 2 * this.size.height), Paint().apply { alpha = p.alpha })
            for ((dx, big) in TextRoll.places(spell.loop, x, shape.width + .6f * size, 540 * px, spell.t)) withTransform({ translate(dx, 0f); scale(big, big, Offset(box.center.x, middle.y)) }) { run() }
            if (p.alpha < .995f) drawContext.canvas.restore()
            return }
        withTransform({ translate(p.dx * size, p.dy * size); rotate(p.turn, box.center); scale(p.scale * p.wide, p.scale, box.center) }) {
            if (p.alpha < .995f) drawContext.canvas.saveLayer(box.inflate(.6f * size), Paint().apply { alpha = p.alpha })
            run()
            if (p.alpha < .995f) drawContext.canvas.restore()
        }
    }
    var letter = 0; var from = 0f   // abhi ka akshar, aur uske apne naap me pankti ka baayan
    fun each(draw: DrawScope.(TextLayoutResult, Offset, Float) -> Unit) { letter = 0; shape.laid.forEachIndexed { i, r ->
        val x = left + (shape.width - shape.widths[i]) * TextRich.side(look.align) + shift
        if (look.arc != 0.0) {
            val radius = TextRich.radius(look.arc, shape.width); val y = top + (if (look.arc < 0) shape.sag else 0f) + shape.line * (i + .5f)
            shape.bits[i].forEach { b ->
                val k = letter++
                if (typed[i] in 0 until b.end) return@forEach
                letter = k; from = -b.from - b.laid.size.width / 2f
                val (dx, dy, turn) = TextRich.bend(radius, x + b.from + b.laid.size.width / 2f - middle.x)
                withTransform({ translate(middle.x + dx, y + dy); rotate(turn, Offset.Zero) }) { step(k, Rect(-b.laid.size.width / 2f, -size / 2, b.laid.size.width / 2f, size / 2)) { draw(b.laid, Offset(-b.laid.size.width / 2f, b.up - r.size.height / 2f), b.span) } }
                letter = k + 1
            }
            return@forEachIndexed
        }
        val at = Offset(x, top + shape.line * (i + .5f) - r.size.height / 2f)
        val stop = typed[i]
        if (shape.loose) return@forEachIndexed shape.bits[i].forEach { b -> if (stop !in 0 until b.end) { from = x; val mid = top + shape.line * (i + .5f); step(letter, Rect(x + b.from, mid - size / 2, x + b.from + b.laid.size.width, mid + size / 2)) { draw(b.laid, Offset(x + b.from, at.y + b.up), b.span) } }; letter++ }
        from = x; letter = i
        if (stop < 0) draw(r, at, r.size.width.toFloat())
        else if (stop > 0) clipRect(-this.size.width, -this.size.height, x + r.getHorizontalPosition(stop, true), 2 * this.size.height) { draw(r, at, r.size.width.toFloat()) }
    } }
    /** Ek parat: akshar aur (ho to) neeche ki rekha. */
    fun coat(color: Color, brush: ((Float, Float) -> Brush)?, shadow: Shadow?, outline: Stroke?) = each { r, at, span ->
        val b = brush?.invoke(r.size.height / 2f - .6f * size, r.size.height / 2f + .6f * size)
        if (b != null) drawText(r, b, at, shadow = shadow, drawStyle = outline ?: Fill) else drawText(r, color, at, shadow = shadow, drawStyle = outline ?: Fill)
        if (look.underline) {
            val grow = (outline?.width ?: 0f) / 2
            val bar = Offset(at.x - grow, at.y + r.firstBaseline + .12f * size - grow); val area = Size(span + 2 * grow, .06f * size + 2 * grow)
            if (b != null) drawRect(fade!!.last().let { Color(it.second) }, bar, area) else drawRect(color, bar, area)
        }
    }
    if (look.art.isNotEmpty()) return drawArt(shape, middle, typed, ::each, { letter }, { from })
    look.glow?.let { g -> val c = Color(textInk(g.color)); repeat(2) { coat(c, null, Shadow(c, Offset.Zero, g.size.toFloat() * px * SOFT), stroke) } }
    if (look.glitch) for ((side, color) in listOf(-1 to TextRich.GLITCH_LEFT, 1 to TextRich.GLITCH_RIGHT)) { shift = side * TextRich.GLITCH * size; coat(Color(textInk(color)), null, null, null) }
    shift = 0f
    val shadow = look.shade?.let {
        val a = it.angle * PI / 180
        Shadow(Color(textInk(it.color)).copy(alpha = it.alpha.toFloat()), Offset((cos(a) * it.far).toFloat() * px, (sin(a) * it.far).toFloat() * px), it.blur.toFloat() * px * SOFT)
    }
    if (stroke != null) {
        // paardarshi rekha: poori ek parat par, warna jude akshar jahan milte hain wahan do baar gehra
        val see = look.stroke!!.alpha.toFloat()
        if (see < 1f) drawContext.canvas.saveLayer(Rect(-this.size.width, -this.size.height, 2 * this.size.width, 2 * this.size.height), Paint().apply { alpha = see })
        coat(Color(textInk(look.stroke.color)), null, shadow, stroke)
        if (see < 1f) drawContext.canvas.restore()
    }
    else if (shadow != null) coat(if (fade != null) Color(fade[fade.size / 2].second) else ink, null, shadow, null)
    coat(ink, fade?.let { f -> { a, b -> Brush.verticalGradient(*f.map { it.first to Color(it.second) }.toTypedArray(), startY = a, endY = b) } }, null, null)
    // sunehre par chamak, `since` = aane ke baad kitne second
    val sweep = (since - .5f) / 1.2f
    if (shape.item.color == "gold" && look.second.isEmpty() && sweep > 0f && sweep < 1f) each { r, at, _ ->
        val w = r.size.width; val c = w * (-1.26f + 3.52f * TextAnim.bezier(.42f, 0f, .58f, 1f, sweep)); val half = w * .31f
        drawText(r, Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(.95f), Color.Transparent), Offset(c - half, 0f), Offset(c + half, 0f)), at)
    }
}

/** Saje hue akshar: `TextArt` ki paratein neeche se upar. `each` = har akshar / pankti, `letter` = kaunsa akshar, `from` = pankti ka baayan. */
private fun DrawScope.drawArt(shape: TextShape, middle: Offset, typed: List<Int>, each: (DrawScope.(TextLayoutResult, Offset, Float) -> Unit) -> Unit, letter: () -> Int, from: () -> Float) {
    val size = shape.size; val layers = TextArt.parse(shape.look.art); val sway = layers.firstOrNull { it.kind == 'j' }; val flat = shape.look.arc == 0.0
    fun line(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun DrawScope.fill(bits: List<TextArt.Bit>, at: Offset, ink: TextArt.Ink, top: Float, low: Float, mode: BlendMode = BlendMode.SrcOver) {
        val brush = if (ink.flat) SolidColor(Color(ink.at(letter()))) else Brush.verticalGradient(*ink.stops.map { it.first to Color(it.second) }.toTypedArray(), startY = top, endY = low)
        val path = Path(); bits.forEach { b -> if (b.round > 0) path.addOval(Rect(at + Offset(b.dots[0], b.dots[1]), b.round)) else { for (i in b.dots.indices step 2) if (i == 0) path.moveTo(at.x + b.dots[0], at.y + b.dots[1]) else path.lineTo(at.x + b.dots[i], at.y + b.dots[i + 1]); path.close() } }
        drawPath(path, brush, blendMode = mode)
    }
    /** Har akshar, apne jhukav ke saath. */
    fun glyphs(draw: DrawScope.(TextLayoutResult, Offset, Float) -> Unit) = each { r, at, span ->
        if (sway == null) draw(r, at, span) else { val (turn, up) = TextArt.sway(sway, letter()); val c = at + Offset(r.size.width / 2f, r.size.height / 2f); withTransform({ translate(0f, up / 1000 * size); rotate(turn, c) }) { draw(r, at, span) } }
    }
    fun coat(ink: TextArt.Ink, wide: Float, dx: Float = 0f, dy: Float = 0f, blur: Float = 0f, mode: BlendMode = BlendMode.SrcOver) = glyphs { r, at, _ ->
        val style = if (wide > 0f) line(wide * size) else Fill; val move = Offset(dx * size, dy * size)
        if (blur > 0f) return@glyphs Color(ink.at(letter())).let { c -> drawText(r, c, at, shadow = Shadow(c, move, blur * size * SOFT), drawStyle = style) }
        if (ink.flat) return@glyphs drawText(r, Color(ink.at(letter())), at + move, shadow = Shadow.None, drawStyle = style, blendMode = mode)
        val stops = ink.stops.map { it.first to Color(it.second) }.toTypedArray()
        val x = from() - (if (flat) at.x else 0f)
        val brush = if (ink.kind == 'h') Brush.horizontalGradient(*stops, startX = x, endX = x + shape.width) else (r.size.height / 2f).let { m -> Brush.verticalGradient(*stops, startY = m + TextArt.UP * size, endY = m + TextArt.DOWN * size) }
        drawText(r, brush, at + move, shadow = Shadow.None, drawStyle = style, blendMode = mode)
    }
    val all = Rect(-this.size.width, -this.size.height, 2 * this.size.width, 2 * this.size.height)
    val top = middle.y - shape.height / 2; var k = 0
    fun rows(run: (Int, Float, Float) -> Unit) = shape.widths.forEachIndexed { i, w -> if (typed[i] != 0) run(i, middle.x - shape.width / 2 + (shape.width - w) * TextRich.side(shape.look.align), top + shape.line * (i + .5f)) }
    while (k < layers.size) {
        val l = layers[k++]; val w = l.size / 1000
        when (l.kind) {
            's' -> coat(l.ink, 2 * w, l.v(0) / 1000, l.v(1) / 1000, l.v(2) / 1000)
            'o' -> { drawContext.canvas.saveLayer(all, Paint()); coat(l.ink, 2 * w); coat(l.ink, 0f, mode = BlendMode.DstOut); drawContext.canvas.restore() }
            'x' -> { val n = l.v(2, 6f).toInt().coerceIn(1, 24); for (j in n downTo 1) coat(l.ink, 2 * w, l.v(0) / 1000 * j / n, l.v(1) / 1000 * j / n) }
            'b' -> glyphs { r, at, _ -> val h = TextArt.tall(l, size); val c = at + Offset(r.size.width / 2f, r.size.height / 2f); if (r.size.width > .12f * size) fill(listOf(TextArt.tile(l, letter(), r.size.width + 2 * w * size, h)), c, l.ink, c.y - h / 2, c.y + h / 2) }
            'p' -> if (flat) rows { i, _, mid -> val h = TextArt.tall(l, size); val wide = shape.widths[i] + 2 * w * size; val c = Offset(middle.x + (shape.widths[i] - shape.width) * (.5f - TextRich.side(shape.look.align)), mid)
                fill(listOf(TextArt.plate(l, wide, h)), c, l.ink, mid - h / 2, mid + h / 2); val holes = TextArt.holes(l, wide, h); if (holes.isNotEmpty()) fill(holes, c, TextArt.Ink('v', listOf(if (l.ink.colors[0] and 0xFFFFFF > 0x7FFFFF) 0xFF111111 else 0xFFEEEEEE)), mid, mid + 1f) }
            'f' -> {
                val inner = layers.drop(k).takeWhile { it.kind == 'i' || it.kind == 't' }; k += inner.size
                if (inner.isNotEmpty()) drawContext.canvas.saveLayer(all, Paint())
                coat(l.ink, 0f, l.v(0) / 1000, l.v(1) / 1000, l.v(2) / 1000)
                inner.forEach { t -> if (t.kind == 'i') coat(t.ink, 2 * t.size / 1000, mode = BlendMode.SrcAtop) else if (flat) rows { i, x, mid -> fill(TextArt.grain(t, shape.widths[i], size), Offset(x, mid), t.ink, mid + TextArt.UP * size, mid + TextArt.DOWN * size, BlendMode.SrcAtop) } }
                if (inner.isNotEmpty()) drawContext.canvas.restore()
            }
        }
    }
}
