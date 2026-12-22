package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.droidhubworld.timeline.model.CaptionFrame
import org.droidhubworld.timeline.model.CaptionStyle

/** `CaptionAnim` ke "glow" ki chaudai, akshar ke naap me. */
private const val GLOW = 0.45f

/** Parchhai (akshar ke hisse me); CaptionPainter aur rendercaptions.js me bhi yahi. */
const val SHADE = .8f
const val SHADE_FAR = .06f
const val SHADE_BLUR = .24f

/**
 * Caption ek pal par. `size` = font px, `center` = block ke beech ki y (frame ke hisse me).
 * Yahi hisaab phone export (CaptionPainter) aur rendercaptions.js me bhi hai.
 */
@Composable
internal fun CaptionLayer(frame: CaptionFrame?, style: CaptionStyle, modifier: Modifier, size: Float? = null, center: Float = 0.76f) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        if (frame == null) return@Canvas
        val px = size ?: (this.size.width * if (this.size.height >= this.size.width) 0.062f else 0.038f) * style.size.toFloat()
        val base = TextStyle(
            fontSize = px.toSp(), fontWeight = FontWeight.Bold,
            fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal,
            fontFamily = when (style.font) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif },
        )
        val words = frame.words.map { measurer.measure(it, base, maxLines = 1, softWrap = false) }
        val gap = px * 0.28f
        val maxW = this.size.width * 0.86f
        val lines = mutableListOf(mutableListOf<Int>())
        var used = 0f
        words.forEachIndexed { i, w ->
            if (lines.last().isNotEmpty() && used + gap + w.size.width > maxW) { lines.add(mutableListOf()); used = 0f }
            used += (if (lines.last().isEmpty()) 0f else gap) + w.size.width
            lines.last().add(i)
        }
        val lineH = px * 1.4f
        val widths = lines.map { l -> l.sumOf { words[it].size.width } + gap * (l.size - 1) }
        val top = this.size.height * center - lineH * lines.size / 2
        fun round(r: Float) = CornerRadius(r, r)
        val pose = frame.pose
        val shine = if (pose.glow > 0f) base.copy(shadow = Shadow(Color(style.shine).copy(alpha = pose.glow), blurRadius = px * GLOW)) else null
        val middle = Offset(this.size.width / 2, this.size.height * center)
        // halka hona poore caption par ek saath (rekha aur akshar alag-alag jhalke nahi)
        val layered = pose.alpha < 1f
        if (layered) drawContext.canvas.saveLayer(Rect(Offset.Zero, this.size), Paint().apply { alpha = pose.alpha })
        withTransform({ if (!pose.still) { translate(pose.dx * px, pose.dy * px); rotate(pose.turn, middle); scale(pose.scale, pose.scale, middle) } }) {
        style.bg?.let {
            val w = widths.max() + px * 0.7f
            drawRoundRect(Color(it), Offset((this.size.width - w) / 2, top - px * 0.18f), Size(w, lineH * lines.size + px * 0.36f), round(px * 0.25f))
        }
        lines.forEachIndexed { row, line ->
            var x = (this.size.width - widths[row]) / 2
            line.forEach { i ->
                val w = words[i]
                if (i < frame.shown) {
                    val y = top + row * lineH + (lineH - w.size.height) / 2
                    val on = i == frame.active
                    if (on) style.activeBg?.let { drawRoundRect(Color(it), Offset(x - px * 0.14f, top + row * lineH + px * 0.04f), Size(w.size.width + px * 0.28f, lineH - px * 0.08f), round(px * 0.2f)) }
                    shine?.let { drawText(measurer.measure(frame.words[i], it, maxLines = 1, softWrap = false), Color(style.shine), Offset(x, y)) }
                    val dark = if (style.shadow) Shadow(Color.Black.copy(alpha = SHADE), Offset(0f, px * SHADE_FAR), px * SHADE_BLUR * .866f) else null
                    style.outline?.let { drawText(w, Color(it), Offset(x, y), shadow = dark, drawStyle = Stroke(px * 0.16f, join = StrokeJoin.Round)) }
                    drawText(w, Color((if (on) style.active else null) ?: style.color), Offset(x, y), shadow = if (style.outline == null) dark else null, drawStyle = androidx.compose.ui.graphics.drawscope.Fill)
                }
                x += w.size.width + gap
            }
        }
        if (layered) drawContext.canvas.restore()
        }
    }
}
