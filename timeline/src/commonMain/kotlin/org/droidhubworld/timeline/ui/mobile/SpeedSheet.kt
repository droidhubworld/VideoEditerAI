package org.droidhubworld.timeline.ui.mobile

import kotlin.math.abs
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.preview.PanelBackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.SpeedCurve
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private val BACK = Color(0xFF191D20)
private val TILE = Color(0xFF262B2F)
private val LINE = Color(0xFF5FC9A8)

/**
 * Speed: Normal (0.1x–5x scale) ya Curve (bane-banaye + apni). `seconds` -> `now` = lambai pehle aur ab.
 * Badlav turant; ✕ wapas, ✓ rakho.
 */
@Composable
internal fun SpeedSheet(
    speed: Double, curve: String, seconds: Double, now: Double, all: Boolean, onAll: (Boolean) -> Unit,
    onSpeed: (Double) -> Unit, onCurve: (String) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(if (curve.isEmpty()) 0 else 1) }
    var editing by remember { mutableStateOf(false) }   // Customize: cards chhipe, editor poori jagah par
    val custom = SpeedCurve.id(curve) == "custom"
    val drawing = editing && tab == 1 && custom
    PanelBackHandler(drawing) { editing = false }
    Column(Modifier.fillMaxWidth().background(BACK).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            if (drawing) Canvas(Modifier.size(36.dp).clickable(interactionSource = null, indication = null) { editing = false }.padding(10.dp)) {
                val w = size.width; val h = size.height; val line = 2.dp.toPx()
                drawLine(Color.White, Offset(0f, h / 2), Offset(w, h / 2), line)
                drawLine(Color.White, Offset(0f, h / 2), Offset(w * .45f, h * .08f), line)
                drawLine(Color.White, Offset(0f, h / 2), Offset(w * .45f, h * .92f), line)
            }
            listOf(s.speedNormal, s.speedCurve).forEachIndexed { i, name ->
                Box(Modifier.weight(1f).padding(horizontal = 4.dp).clip(RoundedCornerShape(10.dp)).background(if (tab == i) TILE else Color.Transparent)
                    .clickable(interactionSource = null, indication = null) { tab = i; editing = false }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(name, color = if (tab == i) Color.White else Color(0xFF9AA0A5), fontSize = 14.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
                }
            }
            SheetMark(false, Modifier, onDone)
        }
        if (tab == 0) {
            Spacer(Modifier.height(12.dp))
            // dasve hisse me: 1..50
            Ruler((speed * 10).roundToInt().coerceIn(1, 50), 1, 50, 7.5f, { "${it / 10.0}x".replace(".0x", "x") }, { it % 10 == 0 || it == 1 }) { onSpeed(it / 10.0) }
        } else if (drawing) {
            Spacer(Modifier.height(8.dp))
            CurveEditor(curve, onCurve)
        } else {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(s.keyNone, curve.isEmpty(), { onCurve("") }) {
                    drawCircle(Color(0xFF7D8388), size.minDimension * .18f, style = Stroke(2.dp.toPx()))
                    drawLine(Color(0xFF7D8388), center + Offset(-size.width * .12f, -size.width * .12f), center + Offset(size.width * .12f, size.width * .12f), 2.dp.toPx())
                }
                Tile(s.customize, custom, {
                    if (!custom) onCurve(SpeedCurve.custom(SpeedCurve.points(curve)))
                    editing = true
                }) {
                    listOf(.28f to .66f, .5f to .35f, .72f to .58f).forEach { (y, x) ->
                        drawLine(LINE, Offset(size.width * .2f, size.height * y), Offset(size.width * .8f, size.height * y), 2.dp.toPx())
                        drawCircle(LINE, 3.dp.toPx(), Offset(size.width * x, size.height * y))
                    }
                }
                SpeedCurve.PRESETS.keys.forEachIndexed { i, id ->
                    Tile(s.curveNames.getOrElse(i) { id }, curve.substringBefore('@') == id, { onCurve(id) }) { graph(id) }
                }
            }
        }
        Text("${s.durationShort}: ${TimelineModel.round1(seconds)}s  →  ${TimelineModel.round1(now)}s", Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Color(0xFFB4BABF), fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        val shape = RoundedCornerShape(10.dp)
        Row(Modifier.padding(bottom = 10.dp).clip(shape).border(1.dp, Color(0xFF454B50), shape).clickable(interactionSource = null, indication = null) { onAll(!all) }
            .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(Modifier.size(16.dp)) {
                drawRoundRect(Color.White, cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                if (all) drawRoundRect(Color.White, Offset(size.width * .22f, size.height * .22f), Size(size.width * .56f, size.height * .56f), CornerRadius(2.dp.toPx()))
            }
            Text(s.applyAll, color = Color.White, fontSize = 12.sp, maxLines = 1)
        }
    }
}


/** Speed ki oonchai (0 = sabse dheema), log scale par: 1x beech ke aas-paas. */
private fun height(speed: Double) = (ln(speed / SpeedCurve.SLOWEST) / ln(SpeedCurve.FASTEST / SpeedCurve.SLOWEST)).toFloat()

/** Curve ka chhota chitra (Speed ke Preset). */
@Composable
internal fun CurvePicture(curve: String, ink: Color, modifier: Modifier) = Canvas(modifier) { graph(curve, ink) }

private fun DrawScope.graph(curve: String, ink: Color = LINE) {
    listOf(.25f, .5f, .75f).forEach { drawLine(Color(0x22FFFFFF), Offset(0f, size.height * it), Offset(size.width, size.height * it), 1.dp.toPx()) }
    val path = Path()
    for (i in 0..48) {
        val u = i / 48.0
        val x = size.width * u.toFloat(); val y = size.height * (.9f - .8f * height(SpeedCurve.at(curve, u)))
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, ink, style = Stroke(2.dp.toPx()))
}

@Composable
private fun Tile(name: String, picked: Boolean, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.width(58.dp).clickable(interactionSource = null, indication = null, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(58.dp).then(if (picked) Modifier.border(2.dp, Color.White, shape) else Modifier).padding(3.dp).clip(RoundedCornerShape(9.dp)).background(TILE)) {
            Canvas(Modifier.fillMaxSize().padding(2.dp), draw)
        }
        Text(name, Modifier.padding(top = 4.dp), color = if (picked) LINE else Color(0xFF9AA0A5), fontSize = 10.sp, maxLines = 1)
    }
}

/** Apni curve: bindu khincho; khali jagah dabao ya "+" se naya bindu, chune hue ko "−" se hatao. */
@Composable
internal fun CurveEditor(curve: String, onCurve: (String) -> Unit, ink: Color = LINE, back: Color = TILE, high: androidx.compose.ui.unit.Dp = 150.dp) {
    val s = LocalEditorLabels.current
    val points = remember(curve) { SpeedCurve.points(curve) }
    val latest by rememberUpdatedState(points)
    val change by rememberUpdatedState(onCurve)
    var picked by remember { mutableStateOf(-1) }
    fun speedOf(y: Float, high: Float): Double {
        val level = ((.9f - y / high) / .8f).coerceIn(0f, 1f)
        return (SpeedCurve.SLOWEST * (SpeedCurve.FASTEST / SpeedCurve.SLOWEST).pow(level.toDouble()) * 10).roundToInt() / 10.0
    }
    fun put(list: List<SpeedCurve.Point>) = change(SpeedCurve.custom(list))
    /** `u` par naya bindu; uska number. */
    fun add(u: Double, speed: Double): Int {
        val list = latest
        if (list.size >= SpeedCurve.MAX_POINTS) return -1
        val at = list.indexOfFirst { it.u > u }.coerceAtLeast(1)
        put(list.toMutableList().also { it.add(at, SpeedCurve.Point(u, speed)) })
        return at
    }
    Canvas(Modifier.fillMaxWidth().height(high).clip(RoundedCornerShape(10.dp)).background(back).padding(horizontal = 12.dp).pointerInput(Unit) {
        fun near(at: Offset) = latest.indices.minByOrNull { abs(latest[it].u.toFloat() * size.width - at.x) }
            ?.takeIf { abs(latest[it].u.toFloat() * size.width - at.x) < 18.dp.toPx() } ?: -1
        awaitEachGesture {
            val down = awaitFirstDown()
            val u = (down.position.x / size.width).toDouble().coerceIn(0.0, 1.0)
            var held = near(down.position)
            // khali jagah: naya bindu jahan ungli lagi
            if (held < 0) held = add(u, speedOf(down.position.y, size.height.toFloat()))
            picked = held
            if (held < 0) return@awaitEachGesture
            drag(down.id) { touch ->
                touch.consume()
                val list = latest
                if (held !in list.indices) return@drag
                val old = list[held]
                // sire apni jagah; beech wale padosiyon ke beech
                val x = if (held == 0 || held == list.lastIndex) old.u
                    else (touch.position.x / size.width).toDouble().coerceIn(list[held - 1].u + .02, maxOf(list[held - 1].u + .02, list[held + 1].u - .02))
                put(list.toMutableList().also { it[held] = SpeedCurve.Point(x, speedOf(touch.position.y, size.height.toFloat())) })
            }
        }
    }) {
        graph(curve, ink)
        points.forEachIndexed { i, p ->
            val at = Offset(size.width * p.u.toFloat(), size.height * (.9f - .8f * height(p.speed)))
            drawCircle(if (i == picked) Color.White else back, 6.dp.toPx(), at); drawCircle(Color.White, 6.dp.toPx(), at, style = Stroke(2.dp.toPx()))
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val removable = picked > 0 && picked < points.lastIndex
        Small("+ ${s.addPoint}", points.size < SpeedCurve.MAX_POINTS) {
            // sabse chaude khali hisse ke beech me
            val i = (0 until latest.lastIndex).maxByOrNull { latest[it + 1].u - latest[it].u } ?: return@Small
            val u = (latest[i].u + latest[i + 1].u) / 2
            picked = add(u, SpeedCurve.at(curve, u))
        }
        Small("− ${s.removePoint}", removable) { put(latest.filterIndexed { i, _ -> i != picked }); picked = -1 }
        Spacer(Modifier.weight(1f))
        points.getOrNull(picked)?.let { Text("${it.speed}x", color = Color.White, fontSize = 12.sp) }
    }
}

@Composable
private fun Small(name: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(Modifier.clip(shape).border(1.dp, Color(0xFF454B50), shape).clickable(interactionSource = null, indication = null, enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(name, color = if (enabled) Color.White else Color(0xFF5F656A), fontSize = 12.sp, maxLines = 1)
    }
}
