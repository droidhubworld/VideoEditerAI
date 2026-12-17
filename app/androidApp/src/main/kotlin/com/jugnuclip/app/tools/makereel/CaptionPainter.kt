package com.jugnuclip.app.tools.makereel

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import org.droidhubworld.timeline.model.CaptionFrame
import org.droidhubworld.timeline.model.CaptionStyle

/** Caption ko frame par banao; hisaab preview ke CaptionLayer jaisa. */
class CaptionPainter(private val w: Int, private val h: Int, private val look: CaptionStyle) {
    private val px = w * if (h >= w) 0.062f else 0.038f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = px
        val face = when (look.font) { "serif" -> Typeface.SERIF; "mono" -> Typeface.MONOSPACE; else -> Typeface.SANS_SERIF }
        typeface = Typeface.create(face, if (look.italic) Typeface.BOLD_ITALIC else Typeface.BOLD)
        strokeJoin = Paint.Join.ROUND
        strokeWidth = px * 0.16f
    }

    fun draw(canvas: Canvas, frame: CaptionFrame) {
        val widths = frame.words.map { paint.measureText(it) }
        val gap = px * 0.28f
        val lines = mutableListOf(mutableListOf<Int>())
        var used = 0f
        widths.forEachIndexed { i, width ->
            if (lines.last().isNotEmpty() && used + gap + width > w * 0.86f) { lines.add(mutableListOf()); used = 0f }
            used += (if (lines.last().isEmpty()) 0f else gap) + width
            lines.last().add(i)
        }
        val lineH = px * 1.4f
        val rows = lines.map { l -> l.map { widths[it] }.sum() + gap * (l.size - 1) }
        val top = h * 0.76f - lineH * lines.size / 2
        fun box(color: Long, left: Float, t: Float, width: Float, height: Float, r: Float) {
            paint.style = Paint.Style.FILL; paint.color = color.toInt()
            canvas.drawRoundRect(left, t, left + width, t + height, r, r, paint)
        }
        look.bg?.let { val width = rows.max() + px * 0.7f; box(it, (w - width) / 2, top - px * 0.18f, width, lineH * lines.size + px * 0.36f, px * 0.25f) }
        val metrics = paint.fontMetrics
        lines.forEachIndexed { row, line ->
            var x = (w - rows[row]) / 2
            line.forEach { i ->
                if (i < frame.shown) {
                    val on = i == frame.active
                    if (on) look.activeBg?.let { box(it, x - px * 0.14f, top + row * lineH + px * 0.04f, widths[i] + px * 0.28f, lineH - px * 0.08f, px * 0.2f) }
                    val baseline = top + row * lineH + lineH / 2 - (metrics.ascent + metrics.descent) / 2
                    look.outline?.let { paint.style = Paint.Style.STROKE; paint.color = it.toInt(); canvas.drawText(frame.words[i], x, baseline, paint) }
                    paint.style = Paint.Style.FILL; paint.color = ((if (on) look.active else null) ?: look.color).toInt()
                    canvas.drawText(frame.words[i], x, baseline, paint)
                }
                x += widths[i] + gap
            }
        }
    }
}
