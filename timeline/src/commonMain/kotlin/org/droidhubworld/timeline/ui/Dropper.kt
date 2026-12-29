package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.ui.desktop.inspector.hexOf

/** Tasveer ke us pixel ka rang (bina paardarshita). Kinare ke bahar = sabse paas wala. */
internal fun ImageBitmap.colorAt(x: Int, y: Int): Color {
    val one = IntArray(1)
    readPixels(one, x.coerceIn(0, width - 1), y.coerceIn(0, height - 1), 1, 1)
    return Color(one[0] or 0xFF000000.toInt())
}

/** Rang ek 3x3 + 3 matrix (`Filters.look`) se guzra hua; null = wahi. */
internal fun Color.through(m: FloatArray?): Color {
    if (m == null) return this
    val out = FloatArray(3) { i -> (m[i * 3] * red + m[i * 3 + 1] * green + m[i * 3 + 2] * blue + m[9 + i]).coerceIn(0f, 1f) }
    return Color(out[0], out[1], out[2])
}

/**
 * Poore app ka ek hi dropper nishaan: peela gola, safed gola aur nishaana. Andar se aar-paar dikhta hai;
 * dono golon ke beech, chaar lakeer aur beech ka bindu = chuna hua rang.
 */
internal fun DrawScope.dropperMark(color: Color, at: Offset) {
    val r = 40.dp.toPx(); val inner = r - 9.dp.toPx(); val dot = 7.dp.toPx()
    drawCircle(color, (r + inner) / 2, at, style = Stroke(r - inner))
    drawCircle(Ed.Accent, r, at, style = Stroke(3.dp.toPx()))
    drawCircle(Color.White, inner, at, style = Stroke(2.dp.toPx()))
    // lakeer ka rang neeche ki tasveer jaisa hi hota hai, isliye safed patla kinara
    for ((width, ink) in listOf(4.dp to Color.White, 2.5.dp to color)) for ((x, y) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f))
        drawLine(ink, at + Offset(x, y) * (dot + 4.dp.toPx()), at + Offset(x, y) * (inner - 1.dp.toPx()), width.toPx())
    drawCircle(color, dot, at)
    drawCircle(Color.White, dot, at, style = Stroke(2.dp.toPx()))
}

/**
 * Preview par rang chunna. `hover` (desktop) = mouse ke saath chalta hai, click par `onPick`.
 * Phone = ungli kahin bhi rakhkar khincho, nishaan apni jagah se sarakta hai aur har kadam par `onPick`.
 */
@Composable
internal fun Dropper(frame: ImageBitmap?, hint: String, hover: Boolean, onPick: (String) -> Unit, modifier: Modifier = Modifier,
    /** Aar-paar: neeche ka preview (text, filter, sab) dikhta rahe, sirf nishaan upar. Nishaan ungli ke neeche, chhune par hi. */ clear: Boolean = false,
    /** Preview ki jagah -> tasveer ka pixel, jab clip poore frame me seedhi na baithi ho. */ where: ((Offset, IntSize) -> Offset?)? = null, /** Parde par dikhta rang (filter ke baad). */ shown: (Color) -> Color = { it }) {
    var box by remember { mutableStateOf(IntSize(1, 1)) }
    var at by remember { mutableStateOf<Offset?>(null) }
    val image by rememberUpdatedState(frame)
    val done by rememberUpdatedState(onPick)
    fun fit() = image?.let { minOf(box.width.toFloat() / it.width, box.height.toFloat() / it.height) } ?: 1f
    /** Screen ki jagah -> tasveer ka pixel (Fit: beech me); tasveer ke bahar = null. */
    fun pixel(p: Offset): Offset? {
        val b = image ?: return null
        if (where != null) return where(p, box)?.takeIf { it.x >= 0 && it.x < b.width && it.y >= 0 && it.y < b.height }
        val x = (p.x - (box.width - b.width * fit()) / 2) / fit(); val y = (p.y - (box.height - b.height * fit()) / 2) / fit()
        return Offset(x, y).takeIf { x >= 0 && x < b.width && y >= 0 && y < b.height }
    }
    fun pick(p: Offset) { pixel(p)?.let { done(hexOf(shown(image!!.colorAt(it.x.toInt(), it.y.toInt())))) } }
    // phone: shuru me nishaan beech me, us jagah ka rang pehle hi chun lo
    if (!hover && !clear) LaunchedEffect(frame != null, box) { if (at == null && frame != null && box.width > 1) Offset(box.width / 2f, box.height / 2f).let { at = it; pick(it) } }
    Box(modifier.background(if (clear) Color.Transparent else Color(0xFF0E0F11)).clipToBounds().onSizeChanged { box = it }.pointerInput(hover) {
        if (hover) awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val p = event.changes.firstOrNull()?.position ?: continue
                at = if (event.type == PointerEventType.Exit) null else p
                if (event.type == PointerEventType.Press) { event.changes.forEach { it.consume() }; pick(p) }
            }
        } else awaitEachGesture {
            val down = awaitFirstDown(); if (clear) { down.consume(); at = down.position; pick(down.position) }
            do {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.size == 1) {
                    val next = (at ?: Offset(box.width / 2f, box.height / 2f)) + pressed[0].positionChange()
                    Offset(next.x.coerceIn(0f, box.width.toFloat()), next.y.coerceIn(0f, box.height.toFloat())).let { at = it; pick(it) }
                }
                pressed.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }, contentAlignment = Alignment.Center) {
        if (frame != null && !clear) Image(frame, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        val p = at; val px = p?.let(::pixel)
        if (p != null && px != null && frame != null) Canvas(Modifier.fillMaxSize()) { dropperMark(shown(frame.colorAt(px.x.toInt(), px.y.toInt())), p) }
        if (hint.isNotEmpty()) Text(hint, Modifier.align(Alignment.TopCenter).padding(top = 10.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xCC1B1D20)).padding(horizontal = 12.dp, vertical = 6.dp), color = Ed.Text, fontSize = 11.sp)
    }
}

/** Dropper ka chinh (jahan rang uthane ka button ho wahan bhi yahi). */
internal fun DrawScope.dropperIcon() {
    fun line(a: Float, b: Float, c: Float, d: Float) = drawLine(Color.White, Offset(a * size.width, b * size.height), Offset(c * size.width, d * size.height), 2.dp.toPx(), StrokeCap.Round)
    line(.12f, .88f, .2f, .68f); line(.2f, .68f, .56f, .32f); line(.32f, .8f, .68f, .44f); line(.12f, .88f, .32f, .8f)
    line(.48f, .24f, .76f, .52f)
    drawCircle(Color.White, size.width * .16f, Offset(size.width * .76f, size.height * .24f))
}
