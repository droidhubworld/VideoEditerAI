package org.droidhubworld.timeline.ui.editor

import org.droidhubworld.timeline.model.Framing
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.Key
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.glass
import kotlin.math.abs
import kotlin.math.round

/** Preview par chipakne ke nishaan: beech khada, beech aada, zoom 1x, seedha (0/90/180), aur frame ke chaar kinare. */
internal object Snap {
    const val X = 1; const val Y = 2; const val SIZE = 4; const val TURN = 8
    const val LEFT = 16; const val RIGHT = 32; const val TOP = 64; const val BOTTOM = 128
    /** Kitni paas aane par chipke, frame ki chaudai ka hissa. */
    const val GAP = .024f

    /** Ek disha: cheez ka beech `mid`, aadhi lambai `half` (null = tedhi, sirf beech chipke), frame `long`. Lautata hai kitna khiskao, aur kaun se nishaan (`on` = beech, shuru, ant). */
    fun axis(mid: Float, half: Float?, long: Float, gap: Float, on: Triple<Int, Int, Int>): Pair<Float, Int> {
        val ways = listOf(long / 2 - mid to on.first) + if (half == null) emptyList() else listOf(half - mid to on.second, long - half - mid to on.third)
        val by = ways.map { it.first }.filter { abs(it) < gap }.minByOrNull { abs(it) } ?: return 0f to 0
        return by to ways.filter { abs(it.first - by) < long * .0008f }.fold(0) { a, w -> a or w.second }
    }

    /** Dono disha: `w` x `h` ki cheez `turn` degree par, beech (`x`, `y`), frame `size`. Lautata hai (dx, dy) aur nishaan. */
    fun box(x: Float, y: Float, w: Float, h: Float, turn: Double, size: Size, gap: Float = size.width * GAP): Pair<Offset, Int> {
        val flat = turn % 180 == 0.0; val side = turn % 90 == 0.0
        val (dx, a) = axis(x, if (flat) w / 2 else if (side) h / 2 else null, size.width, gap, Triple(X, LEFT, RIGHT))
        val (dy, b) = axis(y, if (flat) h / 2 else if (side) w / 2 else null, size.height, gap, Triple(Y, TOP, BOTTOM))
        return Offset(dx, dy) to (a or b)
    }

    /** Seedhe kone ke paas ho to wahi; doosra = chipka ya nahi. */
    fun turn(v: Double): Pair<Double, Boolean> { val straight = round(v / 90) * 90; return if (abs(v - straight) < 3) straight to true else v to false }
}

/** Keyframe wali cheez ko ungli se badalna: `loose` = ungli ka asli hisaab, lautta hai chipka hua. */
internal class KeyHold {
    var snap by mutableStateOf(0); private set
    var active by mutableStateOf(false); private set
    var held by mutableStateOf(Key(0.0)); private set
    private var loose = Key(0.0)
    private var felt = -1

    fun start(key: Key) { loose = key; held = key; felt = -1; active = true }
    fun end() { active = false; snap = 0 }

    /** `room`: us naap aur ghumav par `x`, `y` kahan tak ja sakte hain. `buzz`: naye nishaan par chipka. */
    fun move(dx: Float, dy: Float, zoom: Float, turn: Float, room: (Key) -> Pair<ClosedFloatingPointRange<Double>, ClosedFloatingPointRange<Double>>, frame: Size?, at: (Key) -> Framing.Spot, buzz: () -> Unit): Key {
        val sized = loose.copy(scale = (loose.scale * zoom).coerceIn(0.35, 3.0), turn = loose.turn + turn)
        val (roomX, roomY) = room(sized)
        loose = sized.copy(x = (loose.x + dx).coerceIn(roomX), y = (loose.y + dy).coerceIn(roomY))
        var on = 0
        fun near(v: Double, to: Double, gap: Double, bit: Int) = if (abs(v - to) < gap) { on = on or bit; to } else v
        val (angle, straight) = Snap.turn(loose.turn)
        if (straight) on = on or Snap.TURN
        val sizedNow = loose.copy(scale = near(loose.scale, 1.0, 0.025, Snap.SIZE), turn = angle)
        // frame ke beech aur kinaron par; warna apni asli jagah (0) ke paas chupchaap
        val spot = at(sizedNow); val (by, marks) = if (frame == null) Offset.Zero to ((if (abs(loose.x) < .015) Snap.X else 0) or (if (abs(loose.y) < .015) Snap.Y else 0)) else Snap.box(spot.cx, spot.cy, spot.w, spot.h, round(spot.turn.toDouble() * 100) / 100, frame)
        on = on or marks
        fun own(v: Double, moved: Float, long: Float, bits: Int) = if (frame != null && marks and bits != 0) v + moved / long else if (abs(v) < .015) 0.0 else v
        held = sizedNow.copy(x = own(loose.x, by.x, frame?.width ?: 1f, Snap.X or Snap.LEFT or Snap.RIGHT), y = own(loose.y, by.y, frame?.height ?: 1f, Snap.Y or Snap.TOP or Snap.BOTTOM))
        if (felt >= 0 && on and felt.inv() != 0) buzz()
        felt = on; snap = on
        return held
    }
}

/** Preview par chuni cheez ka chaukhata: patla, sab jagah ek jaisa. */
internal val PICK_LINE = 1.dp

/** Preview par chhota ank: kitna zoom, kitna ghumav. */
@Composable
internal fun StageTag(text: String, modifier: Modifier) =
    Text(text, modifier.glass(RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp), color = Color.White, fontSize = 11.sp)

/** Beech ki khadi / aadi rekha, jab cheez wahan chipki ho. */
internal fun DrawScope.snapLines(snap: Int, ink: Color, width: Float) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
    if (snap and Snap.X != 0) drawLine(ink, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), width, pathEffect = dash)
    if (snap and Snap.Y != 0) drawLine(ink, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), width, pathEffect = dash)
}

/** Sujhaav ki rekhaon ka rang: peele chaukhate se alag dikhe. */
internal val GuideInk = Color(0xFF8FE9FF)

/** Phone ke sujhaav (user ki recording 16.49.32 jaise): beech par = frame ke kinaron par chhote nishaan; kinara mile = us poore kinare par rekha. `frame` = video ka dabba. */
internal fun DrawScope.snapGuides(snap: Int, frame: Rect = Rect(Offset.Zero, size)) {
    val tick = 14.dp.toPx(); val thin = 1.5.dp.toPx(); val bold = 2.dp.toPx(); val c = frame.center
    fun line(a: Offset, b: Offset, wide: Float) = drawLine(GuideInk, a, b, wide)
    if (snap and Snap.X != 0) { line(Offset(c.x, frame.top), Offset(c.x, frame.top + tick), thin); line(Offset(c.x, frame.bottom - tick), Offset(c.x, frame.bottom), thin) }
    if (snap and Snap.Y != 0) { line(Offset(frame.left, c.y), Offset(frame.left + tick, c.y), thin); line(Offset(frame.right - tick, c.y), Offset(frame.right, c.y), thin) }
    if (snap and Snap.LEFT != 0) line(Offset(frame.left + bold / 2, frame.top), Offset(frame.left + bold / 2, frame.bottom), bold)
    if (snap and Snap.RIGHT != 0) line(Offset(frame.right - bold / 2, frame.top), Offset(frame.right - bold / 2, frame.bottom), bold)
    if (snap and Snap.TOP != 0) line(Offset(frame.left, frame.top + bold / 2), Offset(frame.right, frame.top + bold / 2), bold)
    if (snap and Snap.BOTTOM != 0) line(Offset(frame.left, frame.bottom - bold / 2), Offset(frame.right, frame.bottom - bold / 2), bold)
}

/**
 * Chuni clip ka peela chaukhata, beech ke nishaan aur chipakne ki rekha; ungli chalte waqt kitna zoom aur ghumav.
 * `box` (phone) = clip abhi kahan baithi hai, frame ki unchai 1 maan kar: patla chaukhata usi ke charon taraf.
 * `frame` false = sirf rekha aur ank (overlay ka apna chaukhata hai). `percent` null = ungli nahi chal rahi.
 */
@Composable
internal fun BoxScope.StageGuide(stage: Float, wide: Boolean, snap: Int, percent: Int?, angle: Int, frame: Boolean = true, box: Framing.Spot? = null, content: @Composable BoxScope.() -> Unit = {}) {
    val s = LocalEditorLabels.current
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(stage).drawBehind {
            val ink = Mo.Pick
            if (!wide) {
                if (frame) { val k = size.height; val b = box ?: Framing.Spot(stage / 2, .5f, stage, 1f)
                    rotate(b.turn, Offset(b.cx * k, b.cy * k)) { drawRect(ink, Offset((b.cx - b.w / 2) * k, (b.cy - b.h / 2) * k), Size(b.w * k, b.h * k), style = Stroke(PICK_LINE.toPx())) } }
                return@drawBehind snapGuides(snap)
            }
            if (frame) {
                drawRect(ink, style = Stroke(2.dp.toPx()))
                for (corner in listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)))
                    drawRect(ink, corner - Offset(5.dp.toPx(), 5.dp.toPx()), Size(10.dp.toPx(), 10.dp.toPx()))
                val tick = 10.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2; val dim = ink.copy(alpha = .55f)
                drawLine(dim, Offset(cx, 0f), Offset(cx, tick), 1.5f); drawLine(dim, Offset(cx, size.height), Offset(cx, size.height - tick), 1.5f)
                drawLine(dim, Offset(0f, cy), Offset(tick, cy), 1.5f); drawLine(dim, Offset(size.width, cy), Offset(size.width - tick, cy), 1.5f)
            }
            snapLines(snap, ink, 1.5f)
        })
        // phone: chhote-bade karte ya ghumate waqt kitna, aur beech par chipka ya nahi
        if (!wide && percent != null) {
            if (snap and (Snap.X or Snap.Y) != 0) StageTag("${s.prop(Prop.PHONE_SNAPPED)} • $percent%", Modifier.align(Alignment.TopCenter).padding(top = 58.dp))
            StageTag("${s.prop(Prop.PHONE_ZOOM)}: $percent%" + if (angle != 0) "  •  $angle°" else "", Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
        }
        content()
    }
}
