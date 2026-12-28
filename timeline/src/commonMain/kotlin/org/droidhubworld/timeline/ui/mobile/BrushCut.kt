package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.Marked
import org.droidhubworld.timeline.model.ObjectCut
import org.droidhubworld.timeline.model.Shot
import org.droidhubworld.timeline.preview.alphaBitmap
import kotlin.math.roundToInt

private val Red = Color(0xFFFF2D55)

/** Brush se chunna: 0 Quick brush (mota rango, kinara khud baithe), 1 Brush, 2 Quick erase, 3 Erase, 4 Object (poori cheez khud pakdo). `marks` = har rangne wale pal ka chuna hissa. */
internal class BrushCut {
    var tool by mutableStateOf(0)
    var size by mutableStateOf(24)   // 1..100
    var marks by mutableStateOf<Map<Int, Marked>>(emptyMap())
    private var past by mutableStateOf<List<Map<Int, Marked>>>(emptyList())
    /** Aakhri baar poori clip par chalane ke baad kuchh badla? */
    var fresh by mutableStateOf(false)
    val canUndo get() = past.isNotEmpty()
    val any get() = marks.values.any { m -> m.on.any { it } }

    fun undo() { val last = past.lastOrNull() ?: return; past = past.dropLast(1); marks = last; fresh = true }
    fun clear() { if (marks.isNotEmpty()) { past = past + listOf(marks); marks = emptyMap() }; fresh = true }

    /** Bada karke rangna: `zoom` guna, `pan` = tasveer ka baayan-upar kona dabbe ke hisse me (0 ya usse kam). */
    var zoom by mutableStateOf(1f); private set
    var pan by mutableStateOf(Offset.Zero); private set
    /** `at` (dabbe me 0..1) ke neeche wala hissa wahin rahe; `move` = ungliyan itni khiski. */
    fun magnify(to: Float, at: Offset = Offset(.5f, .5f), move: Offset = Offset.Zero) {
        val next = to.coerceIn(1f, 6f); val spot = (at - pan) / zoom; val p = at + move - spot * next
        zoom = next; pan = Offset(p.x.coerceIn(1 - next, 0f), p.y.coerceIn(1 - next, 0f))
    }
    /** Dabbe ki jagah -> tasveer ki jagah (0..1). */
    fun inside(p: Offset) = Offset(((p.x - pan.x) / zoom).coerceIn(0f, 1f), ((p.y - pan.y) / zoom).coerceIn(0f, 1f))

    /** Brush ki motai tasveer ki lambi bhuja ka itna hissa (aadha vyas). Parde par utni hi rahti hai, isliye bada karke bareek rang sakte hain. */
    val radius get() = (.006f + size / 100f * .07f) / zoom

    /** `line` = 0..1 me bindu. `before` = is pal ka pehle se bana mask (naya na chuna ho to). */
    fun stroke(index: Int, shot: Shot, line: List<Offset>, before: BooleanArray?, person: BooleanArray? = null) {
        val w = shot.w; val h = shot.h; val r = maxOf(1f, radius * maxOf(w, h))
        val here = painted(w, h, line, r)
        val old = marks[index]?.sized(w, h) ?: before?.takeIf { it.size == w * h }
        val now = when (tool) {
            0 -> ObjectCut.tighten(shot, here, r, person, old).let { new -> if (old == null) new else ObjectCut.smooth(w, h, BooleanArray(w * h) { new[it] || old[it] }) }
            4 -> ObjectCut.grow(shot, here, old, null)
            1 -> BooleanArray(w * h) { here[it] || old?.get(it) == true }
            2 -> { if (old == null) return; val part = ObjectCut.tighten(shot, here, r); ObjectCut.smooth(w, h, BooleanArray(w * h) { old[it] && !part[it] }) }
            else -> { if (old == null) return; BooleanArray(w * h) { old[it] && !here[it] } }
        }
        past = (past + listOf(marks)).takeLast(30); marks = marks + (index to Marked(index, w, h, now)); fresh = true
    }

    private fun painted(w: Int, h: Int, line: List<Offset>, r: Float): BooleanArray {
        val out = BooleanArray(w * h)
        fun dot(cx: Float, cy: Float) {
            for (y in (cy - r).toInt().coerceAtLeast(0)..(cy + r).toInt().coerceAtMost(h - 1)) for (x in (cx - r).toInt().coerceAtLeast(0)..(cx + r).toInt().coerceAtMost(w - 1)) {
                val dx = x + .5f - cx; val dy = y + .5f - cy; if (dx * dx + dy * dy <= r * r) out[y * w + x] = true }
        }
        line.forEachIndexed { i, b ->
            val a = line[maxOf(0, i - 1)]; val steps = (maxOf(kotlin.math.abs(b.x - a.x) * w, kotlin.math.abs(b.y - a.y) * h) / (r * .5f)).toInt() + 1
            for (k in 1..steps) { val t = k.toFloat() / steps; dot((a.x + (b.x - a.x) * t) * w, (a.y + (b.y - a.y) * t) * h) }
        }
        return out
    }
}

/** Tasveer ka chhota roop, jis par hisaab hota hai. */
internal fun ImageBitmap.shot(): Shot {
    val all = IntArray(width * height); readPixels(all)
    return Shot(width, height, all).small(ObjectCut.SIDE)
}

/** Preview ke upar: laal = chuna hua. Ungli ke neeche kya hai wo kone ke bade gole me dikhta hai. */
@Composable
internal fun BrushLayer(brush: BrushCut, image: ImageBitmap, on: Marked?, onStroke: (List<Offset>) -> Unit) {
    var line by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val red = remember(on) { on?.let { m -> ObjectCut.veil(m).let { alphaBitmap(m.w, m.h, it) } } }
    val done by rememberUpdatedState(onStroke)
    val erase = brush.tool == 2 || brush.tool == 3
    Canvas(Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
        awaitEachGesture {
            fun part(p: Offset) = Offset(p.x / size.width, p.y / size.height)
            var change = awaitFirstDown(); line = emptyList(); var two = false
            while (change.pressed || two) {
                if (!two) line = line + brush.inside(part(change.position))
                change.consume()
                val event = awaitPointerEvent(); val down = event.changes.filter { it.pressed }
                if (down.size >= 2) {   // do ungli: bada-chhota aur khiskana; adhoori lakeer chhodo
                    two = true; line = emptyList()
                    val (a, b) = down
                    val was = (a.previousPosition - b.previousPosition).getDistance(); val now = (a.position - b.position).getDistance()
                    val from = part((a.previousPosition + b.previousPosition) / 2f); val to = part((a.position + b.position) / 2f)
                    if (was > 1f) brush.magnify(brush.zoom * now / was, from, to - from)
                    event.changes.forEach { it.consume() }
                } else if (two) { event.changes.forEach { it.consume() }; if (down.isEmpty()) break }
                if (!two) change = event.changes.firstOrNull { it.id == change.id } ?: break
            }
            val drawn = line; line = emptyList()
            if (drawn.isNotEmpty()) done(drawn)
        }
    }) {
        // tasveer ke naap me (bina zoom): chuna hua hissa aur abhi khinch rahi lakeer
        fun DrawScope.paint() {
            red?.let { drawImage(it, dstSize = IntSize(size.width.toInt(), size.height.toInt()), alpha = .5f, colorFilter = ColorFilter.tint(Red), filterQuality = FilterQuality.Low) }
            if (line.isEmpty()) return
            val wide = brush.radius * maxOf(size.width, size.height) * 2; val color = (if (erase) Color.White else Red).copy(alpha = .55f)
            val path = Path().apply { line.forEachIndexed { i, p -> if (i == 0) moveTo(p.x * size.width, p.y * size.height) else lineTo(p.x * size.width, p.y * size.height) } }
            if (line.size == 1) drawCircle(color, wide / 2, Offset(line[0].x * size.width, line[0].y * size.height))
            else drawPath(path, color, style = Stroke(wide, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val zoom = brush.zoom; val pan = Offset(brush.pan.x * size.width, brush.pan.y * size.height)
        withTransform({ translate(pan.x, pan.y); scale(zoom, zoom, Offset.Zero) }) { paint() }
        val at = line.lastOrNull() ?: return@Canvas
        val spot = Offset(at.x * size.width, at.y * size.height); val here = spot * zoom + pan; val r = brush.radius * maxOf(size.width, size.height)
        drawCircle(Color.White, r * zoom, here, style = Stroke(1.5.dp.toPx()))
        // bada karke dikhane wala dabba: tasveer, chuna hua hissa aur lakeer
        val side = minOf(156.dp.toPx(), size.width * .5f, size.height * .46f); val gap = 8.dp.toPx()
        // ungli upar ho to neeche-baayen, neeche ho to upar-baayen: kabhi ungli ke neeche nahi aata
        val corner = Offset(gap, if (here.y < size.height / 2) size.height - side - gap else gap)
        val big = (zoom * 2.2f).coerceAtMost(maxOf(zoom * 1.15f, side * .3f / r)); val seen = side / big
        val from = Offset((spot.x - seen / 2).coerceIn(0f, maxOf(0f, size.width - seen)), (spot.y - seen / 2).coerceIn(0f, maxOf(0f, size.height - seen)))
        val frame = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(corner.x, corner.y, corner.x + side, corner.y + side, androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))) }
        clipPath(frame) {
            withTransform({ translate(corner.x - from.x * big, corner.y - from.y * big); scale(big, big, Offset.Zero) }) {
                drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
                paint()
                drawCircle(Color.White, r, spot, style = Stroke(1.5.dp.toPx() / big))
            }
        }
        drawPath(frame, Color.White, style = Stroke(2.dp.toPx()))
    }
}

/** Tasveer ko `brush` ke zoom ke saath dikhata hai. */
internal fun Modifier.magnified(brush: BrushCut) = graphicsLayer {
    transformOrigin = TransformOrigin(0f, 0f); scaleX = brush.zoom; scaleY = brush.zoom
    translationX = brush.pan.x * size.width; translationY = brush.pan.y * size.height
}

/** Paanch auzaar. `names` = Quick brush, Brush, Quick erase, Erase, (Size), Object. */
@Composable
internal fun BrushTools(brush: BrushCut, names: List<String>) = Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    listOf(0, 1, 4, 2, 3).forEach { i ->
        val name = names.getOrElse(if (i == 4) 5 else i) { "" }
        val on = brush.tool == i; val color = if (on) Mo.Pick else Color.White; val shape = RoundedCornerShape(12.dp)
        Row(Modifier.weight(1f).clip(shape).background(if (on) Mo.Pick.copy(alpha = .14f) else Color(0xFF26262E)).border(1.5.dp, if (on) Mo.Pick else Color.Transparent, shape)
            .clickable { brush.tool = i }.padding(horizontal = 2.dp, vertical = 7.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.size(18.dp)) { if (i == 4) objectIcon(color) else if (i < 2) brushIcon(color, i == 0) else eraserIcon(color, i == 2) }
                Text(name, color = color, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

private fun DrawScope.quickMark(color: Color) = drawArc(color, 150f, 200f, false, Offset(0f, 0f), Size(size.width * .8f, size.height * .8f), style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))))
private fun DrawScope.brushIcon(color: Color, quick: Boolean) {
    if (quick) quickMark(color)
    drawLine(color, Offset(size.width * .95f, size.height * .1f), Offset(size.width * .5f, size.height * .6f), 2.4.dp.toPx(), StrokeCap.Round)
    drawCircle(color, size.width * .15f, Offset(size.width * .38f, size.height * .76f))
    drawLine(color, Offset(size.width * .34f, size.height * .86f), Offset(size.width * .14f, size.height * .94f), 2.dp.toPx(), StrokeCap.Round)
}
private fun DrawScope.objectIcon(color: Color) {
    drawCircle(color, size.width * .2f, Offset(size.width / 2, size.height / 2))
    drawRoundRect(color, Offset.Zero, size, androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))))
}
private fun DrawScope.eraserIcon(color: Color, quick: Boolean) {
    if (quick) quickMark(color)
    rotate(-45f, Offset(size.width * .55f, size.height * .55f)) {
        drawRoundRect(color, Offset(size.width * .2f, size.height * .36f), Size(size.width * .7f, size.height * .38f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(1.8.dp.toPx()))
        drawLine(color, Offset(size.width * .45f, size.height * .36f), Offset(size.width * .45f, size.height * .74f), 1.8.dp.toPx())
    }
}
