package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.SpeedCurve
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private val Grid = Color(0x33FFFFFF)

/**
 * Speed ka bada graph (user ki tasveer jaisa): upar 10x, beech 1x, neeche 0.1x. Bindu ungli se khincho, khali jagah dabao to naya.
 * `head` = playhead clip ke samay me kahan (0..1): wahan patli neeli rekha, aur "+" wahin bindu jodta hai.
 */
@Composable
internal fun ColumnScope.PaceGraph(curve: String, onCurve: (String) -> Unit, before: Double, now: Double, head: Double) {
    val s = LocalEditorLabels.current
    val points = remember(curve) { SpeedCurve.points(curve) }
    val latest by rememberUpdatedState(points); val change by rememberUpdatedState(onCurve)
    var picked by remember { mutableStateOf(-1) }
    var held by remember { mutableStateOf(false) }
    val at = SpeedCurve.source(curve, head.coerceIn(0.0, 1.0))   // graph video ke hisse par hai, playhead samay par
    val write = rememberTextMeasurer()
    fun level(v: Double) = (ln(v / SpeedCurve.SLOWEST) / ln(SpeedCurve.FASTEST / SpeedCurve.SLOWEST)).toFloat()
    fun put(list: List<SpeedCurve.Point>) = change(SpeedCurve.custom(list))
    fun add(u: Double, speed: Double): Int {
        val list = latest
        if (list.size >= SpeedCurve.MAX_POINTS) return -1
        val k = list.indexOfFirst { it.u > u }.coerceAtLeast(1)
        put(list.toMutableList().also { it.add(k, SpeedCurve.Point(u, speed)) }); return k
    }
    fun tenth(v: Double) = (v * 10).roundToInt() / 10.0
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(buildAnnotatedString { append("${s.durationShort}: ${tenth(before)}s "); withStyle(SpanStyle(Mo.Pick)) { append("→") }; append(" ${tenth(now)}s") }, Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
        // beech wala bindu chuna ho to hatao, warna playhead par jodo
        if (picked in 1 until points.lastIndex) SheetPill("−  ${s.removePoint}", { put(latest.filterIndexed { i, _ -> i != picked }); picked = -1 })
        else if (points.size < SpeedCurve.MAX_POINTS) SheetPill("＋  ${s.addPoint}", {
            val list = latest
            val u = at.takeIf { list.none { p -> abs(p.u - it) < .03 } } ?: (0 until list.lastIndex).maxBy { list[it + 1].u - list[it].u }.let { (list[it].u + list[it + 1].u) / 2 }
            picked = add(u, SpeedCurve.at(curve, u))
        })
    }
    Text("${s.speedLabel.replace('\n', ' ')}: ${tenth(points.getOrNull(picked)?.speed ?: SpeedCurve.at(curve, at))}x", Modifier.align(Alignment.CenterHorizontally), color = Mo.Text, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
    Canvas(Modifier.fillMaxWidth().weight(1f).padding(vertical = 2.dp).pointerInput(Unit) {
        val side = SIDE.toPx(); val pad = PAD.toPx()
        fun u(x: Float) = ((x - side) / (size.width - 2 * side)).toDouble().coerceIn(0.0, 1.0)
        fun speed(y: Float) = (SpeedCurve.SLOWEST * (SpeedCurve.FASTEST / SpeedCurve.SLOWEST).pow((1 - (y - pad) / (size.height - 2 * pad)).toDouble().coerceIn(0.0, 1.0)) * 10).roundToInt() / 10.0
        awaitEachGesture {
            val down = awaitFirstDown()
            fun far(i: Int) = abs(side + latest[i].u.toFloat() * (size.width - 2 * side) - down.position.x)
            var hold = latest.indices.minByOrNull(::far)?.takeIf { far(it) < 24.dp.toPx() } ?: -1
            if (hold < 0) hold = add(u(down.position.x), speed(down.position.y))
            picked = hold
            if (hold < 0) return@awaitEachGesture
            held = true
            drag(down.id) { touch ->
                touch.consume()
                val list = latest; val old = list.getOrNull(hold) ?: return@drag
                // sire apni jagah; beech wale padosiyon ke beech
                val x = if (hold == 0 || hold == list.lastIndex) old.u else u(touch.position.x).coerceIn(list[hold - 1].u + .02, maxOf(list[hold - 1].u + .02, list[hold + 1].u - .02))
                put(list.toMutableList().also { it[hold] = SpeedCurve.Point(x, speed(touch.position.y)) })
            }
            held = false
        }
    }) {
        val side = SIDE.toPx(); val pad = PAD.toPx(); val w = size.width - 2 * side; val h = size.height - 2 * pad
        fun spot(u: Double, v: Double) = Offset(side + w * u.toFloat(), pad + h * (1 - level(v)))
        drawRect(Grid, Offset(side, pad), Size(w, h), style = Stroke(1.dp.toPx()))
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        for (k in 1..3) drawLine(Grid, Offset(side, pad + h * k / 4), Offset(side + w, pad + h * k / 4), 1.dp.toPx(), pathEffect = if (k == 2) null else dash)
        listOf("10x" to 0f, "1x" to .5f, "0.1x" to 1f).forEach { (name, y) ->
            val text = write.measure(name, TextStyle(Mo.Dim, 9.sp)); drawText(text, topLeft = Offset(side + 4.dp.toPx(), if (y == 1f) pad + h - text.size.height - 1.dp.toPx() else pad + h * y + 1.dp.toPx()))
        }
        drawLine(Mo.Playhead, Offset(side + w * at.toFloat(), pad), Offset(side + w * at.toFloat(), pad + h), 1.5.dp.toPx())
        points.getOrNull(picked)?.let { p -> val x = spot(p.u, p.speed).x; drawLine(Color.White, Offset(x, pad), Offset(x, pad + h), (if (held) 2.dp else 1.dp).toPx()) }
        val path = Path()
        for (i in 0..96) spot(i / 96.0, SpeedCurve.at(curve, i / 96.0)).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) }
        drawPath(path, Mo.Pick, style = Stroke(2.dp.toPx()))
        points.forEachIndexed { i, p ->
            val o = spot(p.u, p.speed); val r = (if (i == picked) 9.dp else 7.dp).toPx()
            drawCircle(if (i == picked) Color.White else Color.Black, r, o); drawCircle(Color.White, r, o, style = Stroke(2.dp.toPx()))
        }
    }
}

private val SIDE = 24.dp   // phone ke kinare se door: wahan se khinchna "peeche jao" ban jata hai
private val PAD = 10.dp
