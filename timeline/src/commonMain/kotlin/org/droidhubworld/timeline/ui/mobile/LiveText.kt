package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.withTransform
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.drawRichText
import org.droidhubworld.timeline.ui.rememberTextShape
import kotlin.math.PI
import kotlin.math.tan

/** Chhoti jhalkiyon ki ghadi (second): 25 kadam har second kaafi hain, har frame dobara banana phone par bhaari hai. `hold` = abhi ruko (soochi khisak rahi hai). */
@Composable
internal fun liveClock(hold: () -> Boolean = { false }): State<Float> {
    val out = remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { var last = withFrameMillis { it }; var gone = 0L; while (true) withFrameMillis { now -> if (!hold()) gone += now - last; last = now; val t = gone / 40 / 25f; if (t != out.value) out.value = t } }
    return out
}

/** Kai pankti ka text khane me samaya hua, apni harkat ke saath: aata hai, thoda rukta hai, phir se. `ready` = sab aa chuka (second); `still` = ruka hua. */
@Composable
internal fun LiveText(rows: List<TextTemplate.Row>, clock: State<Float>, ready: Float, modifier: Modifier = Modifier, length: Float = 60f, rest: Float = 1.6f) = BoxWithConstraints(modifier.clipToBounds()) {
    val px = constraints.maxWidth / 1080f
    val shapes = rows.map { rememberTextShape(it.item, 1080.0, px) }
    val loops = rows.any { it.item.style.loop.isNotEmpty() }
    val round = ready + rest
    // aa chukne ke baad jo nahi hilta wo dobara nahi banta
    val time by remember(round, loops) { derivedStateOf { (clock.value % round).let { if (loops) it else minOf(it, if (length < 60f) length else ready + .05f) } } }
    /** Sab panktiyon (sajavat samet) ka ghera. */
    val area = remember(shapes) {
        shapes.mapIndexed { k, s ->
            val x = rows[k].dx.toFloat() * px - s.look.hold * s.width / 2; val y = rows[k].dy.toFloat() * px
            var r = Rect(x - s.width / 2 - s.pad, y - s.tall / 2 - s.padY, x + s.width / 2 + s.pad, y + s.tall / 2 + s.padY)
            for (f in TextDeco.forms(s.look.deco, s.width, s.tall, s.size, 1e3f, 1e6f)) for (i in f.dots.indices step 2) { val a = x + f.dots[i]; val b = y + f.dots[i + 1]; r = Rect(minOf(r.left, a), minOf(r.top, b), maxOf(r.right, a), maxOf(r.bottom, b)) }
            r
        }.reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val zoom = minOf(size.width * .88f / area.width, size.height * .8f / area.height)
        withTransform({ translate(size.width / 2, size.height / 2); scale(zoom, zoom, Offset.Zero); translate(-area.center.x, -area.center.y) }) {
            shapes.forEachIndexed { k, s ->
                val look = s.look
                val move = TextRich.move(rows[k].item.anim, look, time, 0f, length); val pose = move.all
                if (pose.alpha <= .004f) return@forEachIndexed
                val mid = Offset(rows[k].dx.toFloat() * px - look.hold * s.width / 2 + pose.dx * px, rows[k].dy.toFloat() * px + pose.dy * px)
                val fade = pose.alpha < .995f
                if (fade) drawContext.canvas.saveLayer(area.inflate(area.maxDimension), Paint().apply { alpha = pose.alpha })
                withTransform({ rotate(look.turn.toFloat() + pose.turn, mid); scale(pose.scale * pose.wide, pose.scale, mid)
                    if (pose.skew != 0f) transform(Matrix().apply { this[1, 0] = tan(pose.skew * PI / 180).toFloat(); this[3, 0] = -mid.y * this[1, 0] }) }) { drawRichText(s, mid, move.ink.shown, -1f, move) }
                if (fade) drawContext.canvas.restore()
            }
        }
    }
}
