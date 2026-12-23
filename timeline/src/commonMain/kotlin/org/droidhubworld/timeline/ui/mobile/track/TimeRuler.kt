package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.Chapters
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.desktop.inspector.Diamond
import org.droidhubworld.timeline.ui.mobile.Mo

/** Apne hi dayre me: samay badalne par sirf yahi dobara banta hai. */
@Composable
internal fun TimeLabel(time: () -> Double, total: Double, frames: Boolean, modifier: Modifier, tight: Boolean = false) {
    val now by rememberUpdatedState(time)
    val shown by remember(frames) { derivedStateOf { if (frames) (now() * FPS + 1e-6).toLong() else (now()).toLong() } }
    fun part(t: Double) = buildAnnotatedString {
        append(Chapters.clock(t))
        if (frames) withStyle(SpanStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic, color = Mo.Dim)) { append(" ${((t * FPS + 1e-6).toLong() % FPS)} f") }
    }
    val text = buildAnnotatedString { append(part(shown.toDouble().let { if (frames) it / FPS else it })); append(" / "); append(part(total)) }
    Text(text, modifier.clip(RoundedCornerShape(12.dp)).background(Mo.Surface).padding(horizontal = if (tight) 6.dp else 10.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false, fontWeight = FontWeight.Medium)
}

/** Samay ki patti: door se second, paas se frame; apne lagaye nishaan bhi yahin. */
@Composable
internal fun TimeRuler(geo: TrackGeo, total: Double, markers: List<Double>) = Box(geo.shift.fillMaxSize()) {
    val width = geo.width
    val pps = geo.pps
    if (pps >= FRAME_ZOOM) {
        // frame tak: har frame ki chhoti rekha, kuch frames par "N f", poore second par samay
        val every = listOf(1, 2, 3, 6, 10, 15, 30).first { it * pps / FPS >= 46f }
        val from = maxOf(0, ((geo.anchor - width / 2 / pps - 1) * FPS).toInt())
        val to = minOf((total * FPS).toInt(), ((geo.anchor + (width + LEAP) / pps) * FPS).toInt() + 2)
        for (f in from..to) {
            val at = geo.x(f.toDouble() / FPS)
            val label = f % every == 0
            if (pps / FPS >= 7f || label) Box(Modifier.offset(at.dp, (if (label) 18f else 22f).dp).width(1.dp).height((if (label) 6f else 3f).dp).background(Mo.Dim))
            if (label) {
                val inFrame = f % FPS
                if (inFrame == 0) Text(Chapters.clock((f / FPS).toDouble()), Modifier.offset(x = at.dp + 3.dp, y = 7.dp), color = Mo.Dim, fontSize = 11.sp)
                else Text("$inFrame f", Modifier.offset(x = at.dp + 3.dp, y = 7.dp), color = Mo.Dim, fontSize = 10.sp, fontStyle = FontStyle.Italic)
            }
        }
    } else {
        val step = if (pps >= 70) 1 else if (pps >= 35) 2 else listOf(5, 10, 15, 30, 60, 120, 300).firstOrNull { it * pps >= 60f } ?: 600
        for (t in 0..total.toInt() step step) {
            val at = geo.x(t.toDouble())
            if (at in -40f..width + LEAP) Text(Chapters.clock(t.toDouble()), Modifier.offset(x = at.dp, y = 7.dp), color = Mo.Dim, fontSize = 11.sp)
            val mid = at + step * pps / 2
            if (mid in -10f..width + LEAP) Box(Modifier.offset((mid + 9f).dp, 14.dp).size(2.dp).clip(CircleShape).background(Mo.Dim))
        }
    }
    markers.forEach { m -> val at = geo.x(m); if (at in -10f..width + LEAP) Diamond(true, Modifier.offset((at - 4.5f).dp, 21.dp), 9.dp, Mo.Pick) }
}

/** Beech ki sthir rekha aur uska sir. */
@Composable
internal fun PlayheadMark(width: Float) {
    Box(Modifier.offset((width / 2 - 1).dp, 22.dp).width(2.dp).fillMaxHeight().background(Mo.Playhead))
    Canvas(Modifier.offset((width / 2 - 5).dp, 13.dp).size(10.dp, 13.dp)) {
        drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height * .6f); lineTo(size.width / 2, size.height); lineTo(0f, size.height * .6f); close() }, Mo.Playhead)
    }
}
