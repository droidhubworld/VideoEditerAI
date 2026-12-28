package org.droidhubworld.timeline.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.Drawing
import org.droidhubworld.timeline.model.Ink
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/* Draw tool ki lakeerein: ungli ke neeche aur bani tasveer me yahi ek code. */

private fun Ink.at(i: Int, s: Size) = Offset(points[i * 2] * s.width, points[i * 2 + 1] * s.height)

/** Ungli ke jhatke narm: beech ke bindu se hokar. */
private fun Ink.path(s: Size) = Path().apply {
    val a = at(0, s); moveTo(a.x, a.y)
    for (i in 1 until count) { val p = at(i - 1, s); val q = at(i, s); val m = (p + q) / 2f; quadraticTo(p.x, p.y, m.x, m.y) }
    at(count - 1, s).let { lineTo(it.x, it.y) }
}

/** `step` px ki duri par bindu aur wahan ki disha (degree). */
private fun Ink.along(s: Size, step: Float, visit: (Offset, Float) -> Unit) {
    if (count == 1) return visit(at(0, s), 0f)
    var left = 0f
    for (i in 1 until count) {
        val a = at(i - 1, s); val b = at(i, s); val d = hypot(b.x - a.x, b.y - a.y); if (d <= 0f) continue
        val turn = atan2(b.y - a.y, b.x - a.x) * 180 / PI.toFloat()
        while (left <= d) { visit(a + (b - a) * (left / d), turn); left += step }
        left -= d
    }
}

private fun Path.star(r: Float, points: Int, inner: Float) { for (k in 0 until points * 2) { val a = -PI / 2 + k * PI / points; val q = if (k % 2 == 0) r else r * inner; val x = (cos(a) * q).toFloat(); val y = (sin(a) * q).toFloat(); if (k == 0) moveTo(x, y) else lineTo(x, y) }; close() }

/** Pattern ka ek chitra, beech (0, 0), aadha naap `r`. */
private fun DrawScope.stamp(kind: String, r: Float, ink: Color) {
    when (kind) {
        "heart" -> drawPath(Path().apply { moveTo(0f, r * .9f); cubicTo(-r * 1.5f, -r * .1f, -r * .75f, -r * 1.15f, 0f, -r * .35f); cubicTo(r * .75f, -r * 1.15f, r * 1.5f, -r * .1f, 0f, r * .9f); close() }, ink)
        "flower" -> { for (k in 0 until 6) { val a = k * PI / 3; drawCircle(ink, r * .36f, Offset((cos(a) * r * .55).toFloat(), (sin(a) * r * .55).toFloat())) }; drawCircle(Color.White, r * .24f, Offset.Zero, alpha = ink.alpha) }
        "sparkle" -> drawPath(Path().apply { star(r, 4, .22f) }, ink)
        "arrow" -> drawPath(Path().apply { moveTo(-r * .7f, -r * .75f); lineTo(r * .8f, 0f); lineTo(-r * .7f, r * .75f); lineTo(-r * .25f, 0f); close() }, ink)
        "note" -> { drawOval(ink, Offset(-r * .75f, r * .25f), Size(r * .85f, r * .6f)); drawLine(ink, Offset(r * .05f, r * .5f), Offset(r * .05f, -r * .9f), r * .16f); drawPath(Path().apply { moveTo(0f, -r * .95f); cubicTo(r * .3f, -r * .5f, r * .8f, -r * .55f, r * .65f, 0f); cubicTo(r * .6f, -r * .35f, r * .3f, -r * .35f, 0f, -r * .5f); close() }, ink) }
        "leaf" -> drawPath(Path().apply { moveTo(-r, 0f); quadraticTo(0f, -r * .85f, r, 0f); quadraticTo(0f, r * .85f, -r, 0f); close() }, ink)
        "ring" -> drawCircle(ink, r * .72f, Offset.Zero, style = Stroke(r * .3f))
        else -> drawPath(Path().apply { star(r, 5, .45f) }, ink)
    }
}

/** Ek lakeer poore frame (`size`) par. Rubber neeche ki lakeerein mitata hai, isliye sab ek alag parat me banao. */
internal fun DrawScope.ink(i: Ink) {
    if (i.count == 0) return
    val w = maxOf(1f, i.size * minOf(size.width, size.height)); val c = inkOf(i.color)
    val round = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val one = i.count == 1; val dot = i.at(0, size)
    /** `wide` guna moti lakeer. */
    fun line(color: Color, wide: Float, alpha: Float = 1f, blend: BlendMode = BlendMode.SrcOver, effect: PathEffect? = null, cap: StrokeCap = StrokeCap.Round) =
        if (one) drawCircle(color, w * wide / 2, dot, alpha, blendMode = blend) else drawPath(i.path(size), color, alpha, Stroke(w * wide, cap = cap, join = StrokeJoin.Round, pathEffect = effect), blendMode = blend)
    if (i.erase) return line(Color.Black, 1f, blend = BlendMode.Clear)
    // aar-paar rang: apni hi lakeer ke upar chadhne par gehra na ho
    val soft = i.alpha < 1f && i.brush != "marker"
    if (soft) drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = i.alpha })
    when (i.brush) {
        "dots" -> i.along(size, w * 1.7f) { p, _ -> drawCircle(c, w / 2, p) }
        "thin" -> line(c, .35f)
        "marker" -> line(c, 1.5f, .5f * i.alpha, cap = StrokeCap.Square)
        "neon" -> { line(c, 2.6f, .16f); line(c, 1.9f, .25f); line(c, 1.35f, .55f); line(Color.White, .6f) }
        "brush" -> if (one) drawCircle(c, w / 2, dot) else i.along(size, maxOf(1f, w * .06f)) { p, turn ->   // chapti nib: disha ke saath moti-patli
            val k = .22f + .78f * abs(sin((turn + 45) * PI / 180)).toFloat(); withTransform({ rotate(-45f, p) }) { drawOval(c, p - Offset(w / 2, w * .13f), Size(w, w * .26f)) }; drawCircle(c, w * .14f * k, p) }
        "dash" -> line(c, .7f, effect = PathEffect.dashPathEffect(floatArrayOf(w * 1.6f, w * 1.7f)))
        "rainbow" -> { var n = 0; i.along(size, maxOf(1f, w * .12f)) { p, _ -> drawCircle(Color.hsv((n++ * 4f) % 360, .85f, 1f), w / 2, p) } }
        "outline" -> { line(c, 1.5f); line(Color.White, .8f) }
        in Drawing.PATTERN -> i.along(size, w * 2.3f) { p, turn -> withTransform({ translate(p.x, p.y); if (i.brush == "arrow" || i.brush == "leaf") rotate(turn, Offset.Zero) }) { stamp(i.brush, w, c) } }
        else -> if (one) drawCircle(c, w / 2, dot) else drawPath(i.path(size), c, style = round)
    }
    if (soft) drawContext.canvas.restore()
}

/** Saari lakeerein, rubber samet. */
internal fun DrawScope.inks(all: List<Ink>) {
    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
    all.forEach { ink(it) }
    drawContext.canvas.restore()
}

/** Lakeer apni chaudai se kitni bahar tak jati hai. */
private fun Ink.reach() = size * when { brush in Drawing.PATTERN -> 1.15f; brush == "neon" -> 1.35f; brush == "marker" -> 1.1f; else -> .8f }

/** Bani drawing: tasveer, kab-bana ka naksha, aur frame me jagah. */
internal class Drawn(val picture: ImageBitmap, val map: ImageBitmap, val box: CropRect)

private fun paint(w: Int, h: Int, draw: DrawScope.() -> Unit) = ImageBitmap(w, h).also { CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(w.toFloat(), h.toFloat()), draw) }

/** `wide` x `high` = render ka frame. `inside` = ulta roop (poora frame). Kuchh na bana ho to null. */
internal fun drawn(all: List<Ink>, wide: Int, high: Int, inside: Boolean): Drawn? {
    val real = all.filter { !it.erase && it.count > 0 }
    if (real.isEmpty()) return null
    val short = minOf(wide, high).toFloat()
    var x0 = 1f; var y0 = 1f; var x1 = 0f; var y1 = 0f
    for (i in real) { val rx = i.reach() * short / wide; val ry = i.reach() * short / high
        for (k in 0 until i.count) { val x = i.points[k * 2]; val y = i.points[k * 2 + 1]; x0 = minOf(x0, x - rx); x1 = maxOf(x1, x + rx); y0 = minOf(y0, y - ry); y1 = maxOf(y1, y + ry) } }
    val left = if (inside) 0 else (x0.coerceIn(0f, 1f) * wide).toInt(); val top = if (inside) 0 else (y0.coerceIn(0f, 1f) * high).toInt()
    val w = if (inside) wide else (ceil(x1.coerceIn(0f, 1f) * wide).toInt() - left).coerceAtLeast(2); val h = if (inside) high else (ceil(y1.coerceIn(0f, 1f) * high).toInt() - top).coerceAtLeast(2)
    val frame = Size(wide.toFloat(), high.toFloat())
    fun DrawScope.whole(k: Float, draw: DrawScope.() -> Unit) = withTransform({ scale(k, k, Offset.Zero); translate(-left.toFloat(), -top.toFloat()) }) { CanvasDrawScope().draw(this, layoutDirection, drawContext.canvas, frame, draw) }
    val picture = paint(w, h) {
        if (!inside) whole(1f) { inks(all) }
        else { drawRect(Color.Black); drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { blendMode = BlendMode.DstOut }); whole(1f) { inks(all) }; drawContext.canvas.restore() }
    }
    // naksha chhota: sirf aage badhta kinara isse banta hai
    val k = minOf(1f, 480f / maxOf(w, h)); val mw = (w * k).toInt().coerceAtLeast(2); val mh = (h * k).toInt().coerceAtLeast(2)
    val total = real.sumOf { it.length(frame.width, frame.height).toDouble() }.toFloat()
    class Bit(val a: Offset, val b: Offset, val time: Float, val wide: Float)
    val bits = ArrayList<Bit>(); var gone = 0f
    for (i in real) {
        val r = i.reach() * 2 * short; var here = 0f; val step = maxOf(2f, short / 200)
        if (i.count == 1) bits += Bit(i.at(0, frame), i.at(0, frame), gone / total, r)
        for (n in 1 until i.count) { val a = i.at(n - 1, frame); val b = i.at(n, frame); val d = hypot(b.x - a.x, b.y - a.y); val cuts = ceil(d / step).toInt().coerceAtLeast(1)
            for (c in 0 until cuts) bits += Bit(a + (b - a) * (c / cuts.toFloat()), a + (b - a) * ((c + 1) / cuts.toFloat()), (gone + here + d * c / cuts) / total, r)
            here += d }
        gone += i.length(frame.width, frame.height)
    }
    val map = paint(mw, mh) {
        drawRect(Color.White)
        // pehle phailav (kinare ke bahar bhi samay pata rahe), phir asli chaudai; ulte kram me taaki jahan do lakeerein milein wahan pehle wali jeete
        whole(k) { for (grow in listOf(1.7f, 1f)) for (n in bits.indices.reversed()) { val b = bits[n]; val g = b.time.coerceIn(0f, 1f) * .98f; val c = Color(g, g, g)
            if (b.a == b.b) drawCircle(c, b.wide * grow / 2, b.a) else drawLine(c, b.a, b.b, b.wide * grow, StrokeCap.Round) } }
    }
    return Drawn(picture, map, CropRect(left / wide.toDouble(), top / high.toDouble(), w / wide.toDouble(), h / high.toDouble()))
}

/** Bani tasveer (`picture` ki jagah `box`) me se is pal tak bana hissa: naksha rang-matrix se alpha ban jata hai. */
internal fun DrawScope.orderMask(map: ImageBitmap, steps: List<Drawing.Step>, inside: Boolean, left: Int, top: Int, w: Int, h: Int) {
    for (s in steps) {
        // inside: jo abhi nahi bana wahan kaala; warna sirf bana hissa raho
        val slope = if (inside) -s.slope else s.slope; val base = (if (inside) 1 - s.base else s.base) * 255
        val m = ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, slope, 0f, 0f, 0f, base))
        drawImage(map, IntOffset.Zero, IntSize(map.width, map.height), IntOffset(left, top), IntSize(w, h), colorFilter = ColorFilter.colorMatrix(m), blendMode = if (inside) BlendMode.SrcOver else BlendMode.DstIn, filterQuality = FilterQuality.Low)
    }
}
