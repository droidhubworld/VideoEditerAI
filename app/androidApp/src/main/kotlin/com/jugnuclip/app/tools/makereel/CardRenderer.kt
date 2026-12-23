package com.jugnuclip.app.tools.makereel

import android.graphics.*
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Ek scene ke text card ko kisi bhi pal par bitmap par banata hai (card.html ka Android roop). */
class CardRenderer(private val width: Int, private val height: Int, private val scene: SpecScene) {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(argb(.6f), argb(.3f), argb(0f)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
    }

    // desktop ke Text Inspector wale text (`TextLook`)
    private val looks = scene.lines.map { TextLook.parse(it.look) }
    private val middles = TextRich.middles(scene.lines.mapIndexed { k, l -> TextRich.height(if (l.rule) "" else l.text, l.size) to looks[k].takeIf { it.placed }?.y }, height.toDouble())
    private val shapes = scene.lines.mapIndexed { k, l -> if (!l.rule && textIsRich(l.text, l.color, l.anim, l.look)) Shape(l, looks[k]) else null }
    private val dark = scene.lines.indices.any { !scene.lines[it].rule && !looks[it].placed }

    private fun argb(a: Float) = Color.argb((a * 255).toInt(), 0, 0, 0)

    fun draw(seconds: Double): Bitmap {
        bitmap.eraseColor(Color.TRANSPARENT)
        val dur = scene.duration.toFloat(); val t = seconds.toFloat().coerceIn(0f, dur)
        if (scene.lines.isEmpty()) return bitmap

        if (dark) {
            scrimPaint.alpha = (CardAnim.scrim(t, dur) * 255).toInt()
            canvas.save(); canvas.translate(width / 2f, height / 2f); canvas.scale(width * .9f, height * .3f)
            canvas.drawCircle(0f, 0f, 1f, scrimPaint); canvas.restore()
        }

        val out = CardAnim.exit(t, dur)
        val heights = scene.lines.mapIndexed { k, l -> if (looks[k].placed && !l.rule) 0f else TextRich.height(if (l.rule) "" else l.text, l.size).toFloat() }
        var top = (height - heights.sum()) / 2f
        canvas.save(); canvas.scale(out.scale, out.scale, width / 2f, height / 2f)
        scene.lines.forEachIndexed { k, line ->
            val h = heights[k]
            val delay = CardAnim.delay(k, scene.lines.size, scene.duration)
            if (shapes[k] != null) Unit
            else if (line.rule) drawRule(t - delay, top + h / 2f, out.alpha)
            else drawLine(line, t, delay, top + h / 2f, out)
            top += h
        }
        canvas.restore()
        shapes.forEachIndexed { k, shape -> shape?.draw(t, CardAnim.delay(k, scene.lines.size, scene.duration), dur, middles[k].toFloat() * height) }
        return bitmap
    }

    /** `ui/TextPaint.kt` (preview) ka Android roop: dabba, chamak, chhaya, rekha, bharav. */
    private inner class Shape(private val line: SpecLine, private val look: TextLook) {
        private val lines = TextRich.lines(line.text, look)
        private val ink = textInk(line.color).toInt()
        private val fade = textFade(line.color, look)
        private val pen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = org.droidhubworld.timeline.ui.typefaceOf(look.font, look.bold, look.italic)
            textSize = line.size.toFloat(); strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
        }
        private val widths: List<Float>
        private val gaps: List<Float>   // justify: har khali jagah me itna aur
        init {
            val most = width - 90f; val now = lines.maxOf { pen.measureText(it) }
            if (now > most) pen.textSize = line.size * most / now
            val own = lines.map { pen.measureText(it) }; val full = own.max()
            gaps = lines.mapIndexed { i, s -> TextRich.stretch(look, s, own[i], full) }
            widths = own.mapIndexed { i, w -> if (gaps[i] > 0f) full else w }
        }
        private val size = pen.textSize
        private val row = size * TextRich.LINE.toFloat()
        private val wide = widths.max()
        private val lift = -(pen.ascent() + pen.descent()) / 2f

        private fun tint(color: String, alpha: Double) = (textInk(color).toInt() and 0xFFFFFF) or ((alpha.coerceIn(0.0, 1.0) * 255).toInt() shl 24)
        /** CSS ka dhundhlapan -> Paint ki trijya. */
        private fun soft(blur: Double) = maxOf(.01f, (blur * .866).toFloat())

        fun draw(t: Float, delay: Float, dur: Float, middle: Float) {
            val p = TextRich.pose(line.anim, look, t, delay, dur)
            val alpha = p.alpha * look.opacity.toFloat()
            if (alpha <= .004f) return
            // poora text ek parat par: opacity chhaya, rekha aur bharav par ek saath lage
            canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (alpha * 255).toInt())
            canvas.translate((look.x ?: .5).toFloat() * width + p.dx, middle + p.dy)
            canvas.rotate(look.turn.toFloat() + p.turn); canvas.scale(p.scale, p.scale); canvas.skew(tan(p.skew * PI / 180).toFloat(), 0f)
            pen.maskFilter = if (p.blur > .5f) BlurMaskFilter(p.blur, BlurMaskFilter.Blur.NORMAL) else null
            paint(p.shown, t - maxOf(delay, look.from.toFloat()))
            canvas.restore()
        }

        private fun paint(shown: Float, since: Float) {
            val sag = TextRich.sag(look.arc, wide)
            val left = -wide / 2; val top = -(row * lines.size + sag) / 2
            look.plate?.let {
                val d = it.pad.toFloat()
                val box = RectF(left - d, top - d, left + wide + d, -top + d); val round = minOf(it.round.toFloat(), box.width() / 2, box.height() / 2)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint(it.color, it.alpha) }
                val dots = PlateShape.dots(it.kind, box.width(), box.height())
                if (it.kind == "neon") {
                    fill.color = tint(it.color, it.alpha * .25); canvas.drawRoundRect(box, round, round, fill)
                    fill.style = Paint.Style.STROKE
                    PlateShape.NEON.forEach { (thick, seen) -> fill.strokeWidth = thick; fill.color = tint(it.color, seen.toDouble()); canvas.drawRoundRect(box, round, round, fill) }
                } else if (dots.isEmpty()) canvas.drawRoundRect(box, round, round, fill)
                else canvas.drawPath(Path().apply {
                    if (it.kind == "speech") addRoundRect(box, round, round, Path.Direction.CW)
                    dots.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
                    close()
                }, fill)
            }
            val typed = TextRich.typed(lines, shown)
            var shift = 0f   // glitch ki parchhai
            // justify me shabd alag-alag bante hain (`Paint.setWordSpacing` Android 10 se pehle nahi)
            fun put(s: String, x: Float, y: Float, gap: Float) {
                if (gap <= 0f) { canvas.drawText(s, x, y, pen); return }
                var from = 0
                s.split(' ').forEachIndexed { k, word -> if (word.isNotEmpty()) canvas.drawText(word, x + pen.measureText(s, 0, from) + gap * k, y, pen); from += word.length + 1 }
            }
            // draw: matn, baayan x, beech ka y, chaudai, justify ki jagah
            fun each(draw: (String, Float, Float, Float, Float) -> Unit) = lines.forEachIndexed { i, s ->
                val x = left + (wide - widths[i]) * TextRich.side(look.align) + shift
                if (look.arc != 0.0) {
                    val radius = TextRich.radius(look.arc, wide); val y = top + (if (look.arc < 0) sag else 0f) + row * (i + .5f)
                    var from = 0
                    for (end in TextRich.steps(s)) {
                        if (typed[i] in 0 until end) break
                        val bit = s.substring(from, end); val w = pen.measureText(bit)
                        val (dx, dy, turn) = TextRich.bend(radius, x + pen.measureText(s, 0, from) + w / 2)
                        canvas.save(); canvas.translate(dx, y + dy); canvas.rotate(turn); draw(bit, -w / 2, 0f, w, 0f); canvas.restore()
                        from = end
                    }
                    return@forEachIndexed
                }
                val mid = top + row * (i + .5f)
                val stop = typed[i]
                if (stop < 0) draw(s, x, mid, widths[i], gaps[i])
                else if (stop > 0) { canvas.save(); canvas.clipRect(-9999f, -9999f, x + pen.measureText(s, 0, stop) + gaps[i] * s.take(stop).count { it == ' ' }, 9999f); draw(s, x, mid, widths[i], gaps[i]); canvas.restore() }
            }
            val edge = look.stroke?.let { 2 * it.width.toFloat() } ?: 0f
            fun coat(color: Int, brush: List<Pair<Float, Long>>?, outline: Boolean) = each { s, x, mid, w, gap ->
                pen.color = color; pen.style = if (outline) Paint.Style.STROKE else Paint.Style.FILL; pen.strokeWidth = edge
                pen.shader = brush?.let { b -> LinearGradient(0f, mid - .6f * size, 0f, mid + .6f * size, b.map { it.second.toInt() }.toIntArray(), b.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP) }
                put(s, x, mid + lift, gap)
                if (look.underline) {
                    val grow = if (outline) edge / 2 else 0f
                    pen.shader = null; pen.style = Paint.Style.FILL; if (brush != null) pen.color = brush.last().second.toInt()
                    val y = mid + lift + .12f * size
                    canvas.drawRect(x - grow, y - grow, x + w + grow, y + .06f * size + grow, pen)
                }
            }
            look.glow?.let { g -> repeat(2) { pen.setShadowLayer(soft(g.size), 0f, 0f, tint(g.color, 1.0)); coat(tint(g.color, 1.0), null, edge > 0) } }
            if (look.glitch) for ((side, color) in listOf(-1 to TextRich.GLITCH_LEFT, 1 to TextRich.GLITCH_RIGHT)) { shift = side * TextRich.GLITCH * size; pen.clearShadowLayer(); coat(tint(color, 1.0), null, false) }
            shift = 0f
            val shade = look.shade
            if (shade != null) { val a = shade.angle * PI / 180; pen.setShadowLayer(soft(shade.blur), (cos(a) * shade.far).toFloat(), (sin(a) * shade.far).toFloat(), tint(shade.color, shade.alpha)) } else pen.clearShadowLayer()
            if (edge > 0) coat(tint(look.stroke!!.color, 1.0), null, true) else if (shade != null) coat(fade?.let { it[it.size / 2].second.toInt() } ?: ink, null, false)
            pen.clearShadowLayer()
            coat(ink, fade, false)
            val sweep = (since - .5f) / 1.2f
            if (line.color == "gold" && look.second.isEmpty() && sweep > 0f && sweep < 1f) each { s, x, mid, w, gap ->
                val c = x + w * (-1.26f + 3.52f * CardAnim.bezier(.42f, 0f, .58f, 1f, sweep)); val half = w * .31f
                pen.shader = LinearGradient(c - half, 0f, c + half, 0f, intArrayOf(0x00FFFFFF, 0xF2FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP)
                put(s, x, mid + lift, gap)
            }
            pen.shader = null
        }
    }

    private fun drawRule(since: Float, y: Float, alpha: Float) {
        val w = 620f * (since / .8f).coerceIn(0f, 1f)
        if (w <= 0f || alpha <= 0f) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(width / 2f - w / 2, 0f, width / 2f + w / 2, 0f,
                intArrayOf(0x00F5C24B, 0xFFF5C24B.toInt(), 0x00F5C24B), null, Shader.TileMode.CLAMP)
            this.alpha = (alpha * 255).toInt()
        }
        canvas.drawRect(width / 2f - w / 2, y - 2.5f, width / 2f + w / 2, y + 2.5f, p)
    }

    private fun drawLine(line: SpecLine, t: Float, delay: Float, midY: Float, out: Pose) {
        val pose = CardAnim.entry(line.anim, t, delay)
        val alpha = pose.alpha * out.alpha
        if (alpha <= .004f) return
        paint.textSize = line.size.toFloat()
        var textW = paint.measureText(line.text)
        val max = width - 90f
        if (textW > max) { paint.textSize = line.size * max / textW; textW = max }   // frame se bahar na jaye
        val base = midY - (paint.ascent() + paint.descent()) / 2f
        val blur = pose.blur + out.blur
        paint.maskFilter = if (blur > .5f) BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) else null

        canvas.save()
        canvas.translate(width / 2f + pose.dx, midY)
        canvas.scale(pose.scale, pose.scale)
        canvas.skew(Math.tan(Math.toRadians(pose.skew.toDouble())).toFloat(), 0f)
        canvas.translate(-width / 2f, -midY)

        paint.shader = if (line.color == "gold") LinearGradient(0f, midY - paint.textSize * .6f, 0f, midY + paint.textSize * .6f,
            intArrayOf(0xFFFFF6D0.toInt(), 0xFFF5C24B.toInt(), 0xFFB47A17.toInt()), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP) else null
        paint.color = if (line.color == "red") 0xFFFF4433.toInt() else Color.WHITE
        paint.alpha = (alpha * 255).toInt()
        paint.setShadowLayer(18f, 0f, 6f, argb(.8f * alpha))
        canvas.drawText(line.text, width / 2f, base, paint)
        paint.clearShadowLayer()

        if (line.color == "gold") {   // chamak jo baayen se daayen nikalti hai
            val s = (t - delay - .5f) / 1.2f
            if (s > 0f && s < 1f) {
                val left = width / 2f - textW / 2f
                val c = left + textW * (-1.26f + 3.52f * CardAnim.bezier(.42f, 0f, .58f, 1f, s))
                val half = textW * .31f
                paint.shader = LinearGradient(c - half, midY + half * .18f, c + half, midY - half * .18f,
                    intArrayOf(0x00FFFFFF, 0xF2FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP)
                canvas.drawText(line.text, width / 2f, base, paint)
            }
        }
        canvas.restore()
        paint.shader = null; paint.maskFilter = null
    }
}
