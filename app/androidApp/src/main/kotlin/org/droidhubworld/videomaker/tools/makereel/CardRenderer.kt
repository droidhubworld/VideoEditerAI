package org.droidhubworld.videomaker.tools.makereel

import android.graphics.*

/** Ek scene ke text card ko kisi bhi pal par bitmap par banata hai (card.html ka Android roop). */
class CardRenderer(private val width: Int, private val height: Int, private val scene: SpecScene) {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(argb(.6f), argb(.3f), argb(0f)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
    }

    private fun argb(a: Float) = Color.argb((a * 255).toInt(), 0, 0, 0)

    fun draw(seconds: Double): Bitmap {
        bitmap.eraseColor(Color.TRANSPARENT)
        val dur = scene.duration.toFloat(); val t = seconds.toFloat().coerceIn(0f, dur)
        if (scene.lines.isEmpty()) return bitmap

        scrimPaint.alpha = (CardAnim.scrim(t, dur) * 255).toInt()
        canvas.save(); canvas.translate(width / 2f, height / 2f); canvas.scale(width * .9f, height * .3f)
        canvas.drawCircle(0f, 0f, 1f, scrimPaint); canvas.restore()

        val out = CardAnim.exit(t, dur)
        val heights = scene.lines.map { if (it.rule) 41f else it.size * 1.28f }
        var top = (height - heights.sum()) / 2f
        canvas.save(); canvas.scale(out.scale, out.scale, width / 2f, height / 2f)
        scene.lines.forEachIndexed { k, line ->
            val h = heights[k]
            val delay = CardAnim.delay(k, scene.lines.size, scene.duration)
            if (line.rule) drawRule(t - delay, top + h / 2f, out.alpha)
            else drawLine(line, t, delay, top + h / 2f, out)
            top += h
        }
        canvas.restore()
        return bitmap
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
