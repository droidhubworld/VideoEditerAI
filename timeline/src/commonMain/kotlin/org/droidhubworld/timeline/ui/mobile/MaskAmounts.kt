package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.*
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.MaskKeys
import kotlin.math.roundToInt

/** Mask ke wo maan jo main clip aur overlay dono ki sheet me ek se hain. */

/** Kone kitne gol; sirf kone wale aakar par. */
@Composable
internal fun MaskCorner(mask: Mask, onMask: (Mask) -> Unit) {
    if (mask.shape !in Mask.CORNERS) return
    SheetAmount(LocalEditorLabels.current.prop(Prop.MASK_ROUND), "${(mask.round * 100).roundToInt()}%", mask.round.toFloat(), { onMask(mask.copy(round = (it * 100).roundToInt() / 100.0)) })
}

/** Slider ka sabse bada naap (chutki se isse bada bhi ho sakta hai). */
private const val MOST = 2.0

/** Naap 0% (poora band) se; aur jahan maayne rakhe wahan alag chaudai. */
@Composable
internal fun MaskSize(mask: Mask, onMask: (Mask) -> Unit) {
    if (mask.shape == "line") return
    val s = LocalEditorLabels.current
    val strip = mask.shape == "mirror"
    fun part(v: Float) = (v * MOST * 100).roundToInt() / 100.0
    SheetAmount(s.prop(Prop.SIZE), "${(mask.h * 100).roundToInt()}%", (mask.h / MOST).toFloat().coerceIn(0f, 1f), { v ->
        val h = part(v)
        // chaudai ka anupaat wahi; 0 se wapas khule to barabar
        onMask(if (strip) mask.copy(h = h) else mask.copy(h = h, w = if (mask.h < .01) h else (mask.w * h / mask.h).coerceAtMost(3.0)))
    })
    if (!strip) SheetAmount(s.prop(Prop.MASK_WIDTH), "${(mask.w * 100).roundToInt()}%", (mask.w / MOST).toFloat().coerceIn(0f, 1f), { onMask(mask.copy(w = part(it))) })
}

/** Do ◆ ke beech ho to mask kis chaal se badle (Graphs). `mask` = keyframe samet poora. */
@Composable
internal fun MaskEase(mask: String, local: Double, onMask: (String) -> Unit) {
    val at = MaskKeys.between(mask, local)
    if (at >= 0) EaseTiles(MaskKeys.easeAt(mask, at)) { onMask(MaskKeys.ease(mask, at, it)) }
}

/** Ruler wala ek maan: naam, abhi kitna (poora ank), seema, naya mask. */
private class Amount(val name: String, val value: Int, val low: Int, val top: Int, val unit: String, val set: (Int) -> Mask)

/** Ek waqt me ek maan: upar se chuno, neeche ruler khiskao. Jo is aakar par nahi lagta wo dikhta hi nahi. */
@Composable
internal fun MaskRulers(mask: Mask, onMask: (Mask) -> Unit) {
    val s = LocalEditorLabels.current
    val strip = mask.shape == "mirror"
    fun pc(v: Double) = (v * 100).roundToInt()
    val list = listOfNotNull(
        if (mask.shape == "line") null else Amount(s.prop(Prop.SIZE), pc(mask.h), 0, 300, "%") { v -> val h = v / 100.0
            if (strip) mask.copy(h = h) else mask.copy(h = h, w = if (mask.h < .01) h else (mask.w * h / mask.h).coerceAtMost(3.0)) },   // chaudai ka anupaat wahi; 0 se wapas khule to barabar
        if (mask.shape == "line" || strip) null else Amount(s.prop(Prop.MASK_WIDTH), pc(mask.w), 0, 300, "%") { mask.copy(w = it / 100.0) },
        Amount(s.prop(Prop.PHONE_FEATHER), pc(mask.feather), 0, 100, "%") { mask.copy(feather = it / 100.0) },
        if (mask.shape !in Mask.CORNERS) null else Amount(s.prop(Prop.MASK_ROUND), pc(mask.round), 0, 100, "%") { mask.copy(round = it / 100.0) },
        Amount(s.prop(Prop.LY_ROTATION), mask.turn.roundToInt(), -180, 180, "°") { mask.copy(turn = it.toDouble()) },
        Amount("X", pc(mask.x - .5), -50, 50, "%") { mask.copy(x = .5 + it / 100.0) },
        Amount("Y", pc(mask.y - .5), -50, 50, "%") { mask.copy(y = .5 + it / 100.0) },
    )
    var picked by remember { mutableStateOf("") }
    val now = list.firstOrNull { it.name == picked } ?: list[0]
    SheetChips(list.map { it.name }, list.indexOf(now)) { picked = list[it].name }
    key(now.name) { Ruler(now.value, now.low, now.top, 7f, { "$it${now.unit}" }, { it % 10 == 0 }) { onMask(now.set(it)) } }
}
