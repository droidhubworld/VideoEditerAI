package org.droidhubworld.timeline.ui.mobile

import kotlin.math.roundToInt
import kotlin.math.atan2
import org.droidhubworld.timeline.ui.editor.StageTag
import org.droidhubworld.timeline.ui.editor.Snap
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val GUIDE = Color(0xFF5FE0C0)

private fun pathOf(points: List<Offset>) = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/**
 * Preview ke upar: mask ki rekhayein. Khincho = khiskao, do ungli = naap / ghumav, neeche wala gol button = naram kinara, kone wala = ghumav.
 * `media` = tasveer frame par kahan aur kaise ghumi hui hai (frame ka chaudai, unchai dekar). `onStart` = khinchna shuru.
 */
@Composable
internal fun MaskGuide(mask: String, format: String, media: (Float, Float) -> Framing.Spot, onMask: (String) -> Unit, modifier: Modifier = Modifier, onStart: () -> Unit = {}, phone: Boolean = false, keyed: Boolean = false, buzz: () -> Unit = {}) {
    val now = Mask.parse(mask) ?: return
    val latest by rememberUpdatedState(now)
    val change by rememberUpdatedState(onMask)
    val start by rememberUpdatedState(onStart)
    val place by rememberUpdatedState(media)
    val felt by rememberUpdatedState(buzz)
    val ratio = if (format == "16:9") 16f / 9f else 9f / 16f
    var turning by remember { mutableStateOf(false) }
    val least = if (phone) 0.0 else 0.05   // 0 = mask poora band
    // phone par poora preview sunta hai: doosri ungli video ke patle dabbe se bahar ho to bhi naap aur ghumav chale
    Box(modifier.pointerInput(ratio) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val wide = minOf(size.width.toFloat(), size.height * ratio); val tall = wide / ratio
            val corner = Offset((size.width - wide) / 2, (size.height - tall) / 2)
            val touch = down.position - corner
            if (!phone && (touch.x < 0 || touch.y < 0 || touch.x > wide || touch.y > tall)) return@awaitEachGesture
            val spot = place(wide, tall)
            var m = latest
            if (phone && m.pen) {
                // ungli -> tasveer ka pixel; bindu ungli ke saath
                fun dot(p: Offset) = spot.inverse(p.x, p.y).let { (u, v) -> (u * spot.w).toDouble() to (v * spot.h).toDouble() }
                val pw = spot.w.toDouble(); val ph = spot.h.toDouble()
                fun shown(q: Pair<Double, Double>) = spot.point(q.first / spot.w, q.second / spot.h).let { Offset(it.first, it.second) }
                val all = m.nodesAt(pw, ph).map(::shown); val near = 24.dp.toPx()
                var k = all.indices.minByOrNull { (all[it] - touch).getDistance() }?.takeIf { (all[it] - touch).getDistance() < near } ?: -1
                fun unitOf(p: Offset) = dot(p).let { m.nodeOf(it.first, it.second, pw, ph) }
                var fresh = false
                if (Pen.drawing && k == 0 && all.size > 2) { Pen.drawing = false; Pen.pick = -1; felt(); start(); while (true) { val e = awaitPointerEvent(); e.changes.forEach { it.consume() }; if (e.changes.none { it.pressed }) break }; return@awaitEachGesture }
                if (k < 0 && Pen.drawing && all.size < MOST_DOTS) { start(); m = m.with(m.nodes + unitOf(touch), pw, ph, !keyed); k = m.nodes.lastIndex; fresh = true; change(m.write()) }
                else if (k < 0 && !Pen.drawing && all.size in 3 until MOST_DOTS) {
                    // rekha par dabaya: wahin naya bindu
                    val side = all.indices.minByOrNull { away(touch, all[it], all[(it + 1) % all.size]) }!!
                    if (away(touch, all[side], all[(side + 1) % all.size]) < 14.dp.toPx() && listOf(turnAt(m, spot, Size(wide, tall)), handleAt(m, spot)).all { (it - touch).getDistance() > 26.dp.toPx() }) {
                        start(); m = m.with(m.nodes.toMutableList().also { it.add(side + 1, unitOf(touch)) }, pw, ph, !keyed); k = side + 1; fresh = true; change(m.write()) }
                }
                if (k >= 0) {
                    if (fresh) felt()
                    Pen.pick = k; var held = fresh; Pen.holding = held
                    try { while (true) {
                        val event = awaitPointerEvent(); val on = event.changes.firstOrNull { it.pressed } ?: break
                        if (!held && (on.position - down.position).getDistance() > viewConfiguration.touchSlop) { held = true; Pen.holding = true; start() }
                        if (held) { m = m.with(m.nodes.toMutableList().also { it[k] = unitOf(on.position - corner) }, pw, ph, !keyed); change(m.write()) }
                        event.changes.forEach { it.consume() }
                    } } finally { Pen.holding = false }
                    return@awaitEachGesture
                }
            }
            fun angle(p: Offset) = spot.inverse(p.x, p.y).let { (u, v) -> atan2((v - m.y) * spot.h, (u - m.x) * spot.w) * 180 / PI }
            // sabse paas wala button: ghumav, naram kinara, ya (phone) chaudai / unchai ke bindu
            val grab = (listOf(TURN to turnAt(m, spot, Size(wide, tall)), SOFT to handleAt(m, spot)) + if (phone && !m.pen) dots(m, spot).map { (if (it.second) WIDTH else HEIGHT) to it.first } else emptyList())
                .map { it.first to (touch - it.second).getDistance() }.filter { it.second < 26.dp.toPx() }.minByOrNull { it.second }?.first
            val (u0, v0) = spot.inverse(0f, 0f)
            var moved = false
            var loose = m.turn   // ungli ka asli kon; lagta hai chipka hua
            var last = angle(touch)
            var twist = 0f; var twisting = false   // naap badalte waqt galti se na ghume
            var straight = Snap.turn(m.turn).second
            fun turn(by: Double) {
                loose += by
                val (v, on) = Snap.turn(loose)
                if (on && !straight) felt()
                straight = on; turning = true
                m = m.copy(turn = Place.wrap(v))
            }
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
                val pan = event.calculatePan()
                if (!moved) { moved = true; start() }
                // ungli ki chaal tasveer ke apne naap me (tasveer ghumi / palti ho sakti hai)
                val (u, v) = spot.inverse(pan.x, pan.y).let { (u1, v1) -> u1 - u0 to v1 - v0 }
                val at = event.changes.first { it.pressed }.position - corner
                val a = m.turn * PI / 180
                when (grab) {
                    TURN -> { val to = angle(at); turn(Place.wrap(to - last)); last = to }
                    SOFT -> m = m.copy(feather = (m.feather + (v * spot.h * cos(a) - u * spot.w * sin(a)) / (spot.h * .25f)).coerceIn(0.0, 1.0))
                    WIDTH, HEIGHT -> {
                        val (pu, pv) = spot.inverse(at.x, at.y)
                        val dx = (pu - m.x) * spot.w; val dy = (pv - m.y) * spot.h; val side = minOf(spot.w, spot.h)
                        m = if (grab == WIDTH) m.copy(w = (2 * abs(dx * cos(a) + dy * sin(a)) / side).coerceIn(least, 3.0))
                        else m.copy(h = (2 * abs(dy * cos(a) - dx * sin(a)) / side).coerceIn(least, 3.0))
                    }
                    else -> {
                        val zoom = event.calculateZoom(); val by = event.calculateRotation()
                        m = m.copy(x = (m.x + u).coerceIn(0.0, 1.0), y = (m.y + v).coerceIn(0.0, 1.0), w = grown(m.w, zoom).coerceIn(least, 3.0), h = grown(m.h, zoom).coerceIn(least, 3.0))
                        twist += by
                        if (abs(twist) > 6f) twisting = true
                        if (twisting && by != 0f) turn((if (spot.flipX != spot.flipY) -by else by).toDouble())
                    }
                }
                change(m.write())
                event.changes.forEach { it.consume() }
            }
            turning = false
        }
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.aspectRatio(ratio).clipToBounds()) {
            val spot = media(size.width, size.height)
            fun at(x: Double, y: Double) = spot.point(x / spot.w, y / spot.h).let { Offset(it.first, it.second) }
            val ink = if (phone) Mo.Pick else GUIDE
            if (now.pen && phone) {
                val raw = now.nodesAt(spot.w.toDouble(), spot.h.toDouble()).map { at(it.first, it.second) }
                if (Pen.drawing || raw.size < 3) raw.zipWithNext().forEach { (a, b) -> drawLine(ink, a, b, 1.5.dp.toPx()) }
                else drawPath(pathOf(now.points(spot.w.toDouble(), spot.h.toDouble()).map { at(it.first, it.second) }), ink, style = Stroke(1.5.dp.toPx()))
                raw.forEachIndexed { i, c -> val big = i == Pen.pick || Pen.drawing && i == 0 && raw.size > 2
                    drawCircle(if (i == Pen.pick) Color.White else ink, (if (big) 9 else 6).dp.toPx(), c); drawCircle(Color.Black, (if (big) 4 else 2.5f).toFloat().dp.toPx(), c) }
                if (Pen.drawing || raw.size < 3) return@Canvas
            } else drawPath(pathOf(now.points(spot.w.toDouble(), spot.h.toDouble()).map { at(it.first, it.second) }), ink, style = Stroke(1.5.dp.toPx()))
            drawCircle(ink, 8.dp.toPx(), at(now.x * spot.w, now.y * spot.h), style = Stroke(2.dp.toPx()))
            if (phone && !now.pen) for ((dot, _) in dots(now, spot)) { drawCircle(ink, 7.dp.toPx(), dot); drawCircle(Color.Black, 3.dp.toPx(), dot) }
            val handle = handleAt(now, spot)
            drawCircle(Color.White, 12.dp.toPx(), handle)
            val d = 5.dp.toPx()
            listOf(-d * .55f, d * .45f).forEach { dy ->
                val c = handle + Offset(0f, dy)
                drawLine(Color(0xFF33383D), c + Offset(-d, -d * .4f), c + Offset(0f, d * .4f), 2.dp.toPx())
                drawLine(Color(0xFF33383D), c + Offset(0f, d * .4f), c + Offset(d, -d * .4f), 2.dp.toPx())
            }
            val knob = turnAt(now, spot, size); val r = 5.5.dp.toPx(); val dark = Color(0xFF33383D)
            drawCircle(Color.White, 12.dp.toPx(), knob)
            drawArc(dark, -40f, 290f, false, knob - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(2.dp.toPx()))
            val tip = knob + Offset(r * cos(40 * PI / 180).toFloat(), -r * sin(40 * PI / 180).toFloat())
            drawPath(pathOf(listOf(tip + Offset(-r * .75f, 0f), tip + Offset(r * .45f, r * .1f), tip + Offset(r * .3f, -r * .95f))), dark)
        }
        if (turning) StageTag("${now.turn.roundToInt()}°", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
    }
}

/** Pen mask: abhi bindu rakhe ja rahe hain (aakar khula) ya band; chuna hua bindu. Popup aur preview dono isi ko dekhte hain. */
internal class PenState { var drawing by mutableStateOf(false); var pick by mutableStateOf(-1); var holding by mutableStateOf(false)
    /** Bindu rakhte ya khiskate waqt poori tasveer dikhe, warna bahar kaala rehta aur agla bindu kahan rakhein pata nahi chalta. */
    fun shown(mask: String) = if ((drawing || holding) && mask.startsWith(Mask.PEN)) "" else mask }
internal val Pen = PenState()

/** Phone ke khinchne wale bindu: (jagah, chaudai wala?). "line" ka naap nahi hota; "mirror" ki sirf unchai. */
/** Chutki se naap; 0 par band mask bhi phir khul sake. */
private fun grown(size: Double, zoom: Float) = (if (zoom > 1f) maxOf(size, .02) else size) * zoom

private fun dots(m: Mask, spot: Framing.Spot): List<Pair<Offset, Boolean>> {
    if (m.shape == "line") return emptyList()
    val side = minOf(spot.w, spot.h)
    val a = m.turn * PI / 180
    fun at(dx: Double, dy: Double) = spot.point(m.x + (dx * cos(a) - dy * sin(a)) / spot.w, m.y + (dx * sin(a) + dy * cos(a)) / spot.h).let { Offset(it.first, it.second) }
    val half = m.h * side / 2; val wide = m.w * side / 2
    val tall = listOf(at(0.0, -half) to false, at(0.0, half) to false)
    return if (m.shape == "mirror") tall else tall + listOf(at(-wide, 0.0) to true, at(wide, 0.0) to true)
}

private const val MOST_DOTS = 60
/** Bindu se rekha (a..b) ki doori. */
private fun away(p: Offset, a: Offset, b: Offset): Float { val d = b - a; val k = (((p - a).x * d.x + (p - a).y * d.y) / maxOf(1f, d.getDistanceSquared())).coerceIn(0f, 1f); return (p - a - d * k).getDistance() }

private const val TURN = 1; private const val SOFT = 2; private const val WIDTH = 3; private const val HEIGHT = 4

/** Ghumane wala button: aakar ke upar-daayen kone ke bahar (ghumav ke saath), par hamesha frame ke andar. */
private fun Density.turnAt(m: Mask, spot: Framing.Spot, frame: Size): Offset {
    val side = minOf(spot.w, spot.h); val gap = 18.dp.toPx(); val edge = 20.dp.toPx()
    val dx = minOf(m.w, 1.2) * side / 2 + gap; val dy = -((if (m.shape == "line") 0.0 else m.h * side / 2) + gap)
    val a = m.turn * PI / 180
    val (x, y) = spot.point(m.x + (dx * cos(a) - dy * sin(a)) / spot.w, m.y + (dx * sin(a) + dy * cos(a)) / spot.h)
    return Offset(x.coerceIn(edge, maxOf(edge, frame.width - edge)), y.coerceIn(edge, maxOf(edge, frame.height - edge)))
}

/** Phone ki dono sheet (clip, overlay) me mask ka ghumav; seedhe kon par chipakta hai. */
@Composable
internal fun MaskTurn(turn: Double, enabled: Boolean, onTurn: (Double) -> Unit) =
    SheetAmount(LocalEditorLabels.current.prop(Prop.LY_ROTATION), "${turn.roundToInt()}°", ((turn + 180) / 360).toFloat(), { onTurn(Snap.turn((it * 360.0 - 180).roundToInt().toDouble()).first) }, enabled)

/** Naram kinare wala button: aakar ke neeche (ghumav ke saath). */
private fun handleAt(m: Mask, spot: Framing.Spot): Offset {
    val half = if (m.shape == "line") 0f else (m.h * minOf(spot.w, spot.h) / 2).toFloat()
    val d = half + 70f + (m.feather * spot.h * .08f).toFloat()
    val a = m.turn * PI / 180
    return spot.point(m.x - d * sin(a) / spot.w, m.y + d * cos(a) / spot.h).let { Offset(it.first, it.second) }
}

/** Keyframe wali tasveer ko preview par khinchne / chutki se badalne ke liye (badlav isi pal ke keyframe me). */
@Composable
internal fun KeyDrag(format: String, onStart: () -> Unit, onDrag: (dx: Float, dy: Float, zoom: Float, turn: Float) -> Unit, modifier: Modifier = Modifier, onEnd: () -> Unit = {}) {
    val end by rememberUpdatedState(onEnd)
    val start by rememberUpdatedState(onStart)
    val move by rememberUpdatedState(onDrag)
    val ratio by rememberUpdatedState(if (format == "16:9") 16f / 9f else 9f / 16f)
    // poora preview sunta hai (sirf video ka patla dabba nahi): ek ungli bahar pade to bhi zoom chale
    Box(modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            var moved = false
            var travelled = 0f
            var twist = 0f   // zoom karte waqt galti se na ghume: thoda ghumne ke baad hi
            var twisting = false
            val w = minOf(size.width.toFloat(), size.height * ratio); val h = w / ratio
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
                val pan = event.calculatePan(); val zoom = event.calculateZoom(); val turn = event.calculateRotation()
                travelled += pan.getDistance(); twist += turn
                if (!twisting && kotlin.math.abs(twist) > 6f) twisting = true
                if (!moved && travelled <= viewConfiguration.touchSlop && zoom == 1f && !twisting) continue
                if (!moved) { moved = true; start() }
                move(pan.x / w, pan.y / h, zoom, if (twisting) turn else 0f)
                event.changes.forEach { it.consume() }
            }
            end()
        }
    })
}
