package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.tan

/**
 * Clip ke text ka card, export jaisa: har line apne animation se aati hai, gold par chamak, aakhir me sab bada
 * hokar gayab, peeche halka andhera. `animate = false` (ruka hua) par poora text tika hua dikhta hai taaki edit ho sake.
 */
@Composable
internal fun TextCard(texts: List<TextItem>, format: String, time: Double, duration: Double, animate: Boolean, modifier: Modifier = Modifier) {
    if (texts.isEmpty()) return
    val t = time.toFloat()
    val dur = duration.toFloat()
    val exit = if (animate) TextAnim.exit(t, dur) else TextPose(1f)
    val scrim = if (animate) TextAnim.scrim(t, dur) else 1f
    val measurer = rememberTextMeasurer()
    val dark = TextRich.scrim(texts)
    BoxWithConstraints(modifier.drawBehind {
        if (dark)
        withTransform({ translate(size.width / 2, size.height / 2); scale(size.width * .9f, size.height * .3f, Offset.Zero) }) {
            drawCircle(Brush.radialGradient(0f to Color.Black.copy(.6f), .6f to Color.Black.copy(.3f), 1f to Color.Transparent,
                center = Offset.Zero, radius = 1f), 1f, Offset.Zero, alpha = scrim)
        }
    }, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val wide = org.droidhubworld.timeline.model.FrameSize.floats(format).first   // render ka size
        val unit = maxWidth / wide                          // render ka 1 px
        val px = with(density) { unit.toPx() }
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = exit.alpha; scaleX = exit.scale; scaleY = exit.scale },
            horizontalAlignment = Alignment.CenterHorizontally) {
            texts.forEachIndexed { k, line ->
                // Text Inspector wala roop neeche alag se banta hai; kataar me ho to sirf uski jagah
                if (line.rich) {
                    if (!line.style.placed) Spacer(Modifier.height(unit * TextRich.height(line.text, line.size).toFloat()))
                    return@forEachIndexed
                }
                val delay = TextAnim.delay(k, texts.size, duration)
                if (line.text.isEmpty()) {   // sunehri line
                    val grown = if (animate) ((t - delay) / .8f).coerceIn(0f, 1f) else 1f
                    Box(Modifier.height(unit * 41), contentAlignment = Alignment.Center) {
                        Box(Modifier.width(unit * 620 * grown).height(unit * 5)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFF5C24B), Color.Transparent))))
                    }
                    return@forEachIndexed
                }
                val pose = if (animate) TextAnim.entry(line.anim, t, delay) else TextPose(1f)
                val base = TextStyle(fontSize = with(density) { (unit * line.size).toSp() }, fontWeight = FontWeight.Bold)
                // ek hi line; frame se chaudi ho to chhoti karo
                val measured = measurer.measure(line.text, base, softWrap = false, maxLines = 1).size.width
                val max = (wide - 90f) * px
                val fit = if (measured > max && measured > 0) max / measured else 1f
                val style = base.copy(fontSize = base.fontSize * fit,
                    shadow = Shadow(Color.Black.copy(.8f), Offset(0f, 6f * px), blurRadius = 18f * px))
                val width = measured * fit
                val blur = pose.blur + exit.blur
                val lean = tan(pose.skew * PI / 180).toFloat()
                Box(Modifier.height(unit * line.size * 1.28f).wrapContentSize(unbounded = true)
                    .graphicsLayer { alpha = pose.alpha; scaleX = pose.scale; scaleY = pose.scale; translationX = pose.dx * px }
                    .then(if (blur > .5f) Modifier.blur(unit * blur, BlurredEdgeTreatment.Unbounded) else Modifier)
                    .drawWithContent {
                        if (lean == 0f) drawContent() else drawIntoCanvas { c ->
                            c.save(); c.translate(size.width / 2, size.height / 2); c.skew(lean, 0f); c.translate(-size.width / 2, -size.height / 2)
                            drawContent(); c.restore()
                        }
                    }) {
                    val words = when (line.color) {
                        "gold" -> style.copy(brush = Brush.verticalGradient(0f to Color(0xFFFFF6D0), .45f to Color(0xFFF5C24B), 1f to Color(0xFFB47A17)))
                        else -> style.copy(color = lineColor(line.color))
                    }
                    Text(line.text, style = words, maxLines = 1, softWrap = false)
                    // chamak jo baayen se daayen nikalti hai
                    val sweep = (t - delay - .5f) / 1.2f
                    if (animate && line.color == "gold" && sweep > 0f && sweep < 1f) {
                        val c = width * (-1.26f + 3.52f * TextAnim.bezier(.42f, 0f, .58f, 1f, sweep))
                        val half = width * .31f
                        Text(line.text, maxLines = 1, softWrap = false, style = base.copy(fontSize = style.fontSize,
                            brush = Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(.95f), Color.Transparent),
                                start = Offset(c - half, 0f), end = Offset(c + half, 0f))))
                    }
                }
            }
        }
        val middles = remember(texts, format) { TextRich.middles(texts, format) }
        texts.forEachIndexed { k, item ->
            if (!item.rich) return@forEachIndexed
            val look = remember(item.look) { item.style }
            val delay = TextAnim.delay(k, texts.size, duration)
            val move = if (animate) TextRich.move(item.anim, look, t, delay, dur) else TextMove(TextPose(if (look.from > 0 && t < look.from - .02 || look.till > 0 && t > look.till + .02) 0f else 1f))   // ruka hua: poora text
            val pose = move.all
            if (pose.alpha <= .004f) return@forEachIndexed
            val shape = rememberTextShape(item, wide.toDouble(), px)
            Canvas(Modifier.matchParentSize().graphicsLayer { alpha = pose.alpha * look.opacity.toFloat() }.then(if (pose.blur > .5f) Modifier.blur(unit * pose.blur, BlurredEdgeTreatment.Unbounded) else Modifier)) {
                val middle = Offset((look.x ?: .5).toFloat() * size.width - look.hold * shape.width / 2 + pose.dx * px, middles[k].toFloat() * size.height + pose.dy * px)
                withTransform({
                    rotate(look.turn.toFloat() + pose.turn, middle); scale(pose.scale * pose.wide, pose.scale, middle)
                    if (pose.skew != 0f) transform(Matrix().apply { this[1, 0] = tan(pose.skew * PI / 180).toFloat(); this[3, 0] = -middle.y * this[1, 0] })
                }) { drawRichText(shape, middle, move.ink.shown, if (animate) t - maxOf(delay, look.from.toFloat()) else -1f, move) }
            }
        }
    }
}
