package org.droidhubworld.timeline.ui.editor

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

/** Preview par chipakne ke nishaan: beech khada, beech aada, zoom 1x, seedha (0/90/180). */
internal object Snap {
    const val X = 1; const val Y = 2; const val SIZE = 4; const val TURN = 8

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
    fun move(dx: Float, dy: Float, zoom: Float, turn: Float, room: (Key) -> Pair<ClosedFloatingPointRange<Double>, ClosedFloatingPointRange<Double>>, buzz: () -> Unit): Key {
        val sized = loose.copy(scale = (loose.scale * zoom).coerceIn(0.35, 3.0), turn = loose.turn + turn)
        val (roomX, roomY) = room(sized)
        loose = sized.copy(x = (loose.x + dx).coerceIn(roomX), y = (loose.y + dy).coerceIn(roomY))
        var on = 0
        fun near(v: Double, to: Double, gap: Double, bit: Int) = if (abs(v - to) < gap) { on = on or bit; to } else v
        val (angle, straight) = Snap.turn(loose.turn)
        if (straight) on = on or Snap.TURN
        held = loose.copy(x = near(loose.x, 0.0, 0.015, Snap.X), y = near(loose.y, 0.0, 0.015, Snap.Y), scale = near(loose.scale, 1.0, 0.025, Snap.SIZE), turn = angle)
        if (felt >= 0 && on and felt.inv() != 0) buzz()
        felt = on; snap = on
        return held
    }
}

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

/**
 * Chuni clip ka peela chaukhata, beech ke nishaan aur chipakne ki rekha; ungli chalte waqt kitna zoom aur ghumav.
 * `frame` false = sirf rekha aur ank (overlay ka apna chaukhata hai). `percent` null = ungli nahi chal rahi.
 */
@Composable
internal fun BoxScope.StageGuide(stage: Float, wide: Boolean, snap: Int, percent: Int?, angle: Int, frame: Boolean = true, content: @Composable BoxScope.() -> Unit = {}) {
    val s = LocalEditorLabels.current
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(stage).drawBehind {
            val ink = Mo.Pick
            if (frame) {
                drawRect(ink, style = Stroke(if (wide) 2.dp.toPx() else 1.5.dp.toPx()))
                if (wide) for (corner in listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)))
                    drawRect(ink, corner - Offset(5.dp.toPx(), 5.dp.toPx()), Size(10.dp.toPx(), 10.dp.toPx()))
                else for (sx in listOf(0f, 1f)) for (sy in listOf(0f, 1f)) {   // phone: mote kone
                    val corner = Offset(size.width * sx, size.height * sy); val arm = 14.dp.toPx(); val thick = 4.dp.toPx()
                    drawLine(ink, corner, corner + Offset(if (sx == 0f) arm else -arm, 0f), thick)
                    drawLine(ink, corner, corner + Offset(0f, if (sy == 0f) arm else -arm), thick)
                }
                val tick = 10.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2; val dim = ink.copy(alpha = .55f)
                drawLine(dim, Offset(cx, 0f), Offset(cx, tick), 1.5f); drawLine(dim, Offset(cx, size.height), Offset(cx, size.height - tick), 1.5f)
                drawLine(dim, Offset(0f, cy), Offset(tick, cy), 1.5f); drawLine(dim, Offset(size.width, cy), Offset(size.width - tick, cy), 1.5f)
            }
            snapLines(snap, ink, if (wide) 1.5f else 1.5.dp.toPx())
        })
        // phone: chhote-bade karte ya ghumate waqt kitna, aur beech par chipka ya nahi
        if (!wide && percent != null) {
            if (snap and (Snap.X or Snap.Y) != 0) StageTag("${s.prop(Prop.PHONE_SNAPPED)} • $percent%", Modifier.align(Alignment.TopCenter).padding(top = 58.dp))
            StageTag("${s.prop(Prop.PHONE_ZOOM)}: $percent%" + if (angle != 0) "  •  $angle°" else "", Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
        }
        content()
    }
}
