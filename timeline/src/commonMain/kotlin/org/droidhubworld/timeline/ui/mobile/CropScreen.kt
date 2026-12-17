package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.preview.OverlayVideo
import org.droidhubworld.timeline.preview.hasNativePlayer
import org.droidhubworld.timeline.ui.*
import kotlin.math.abs
import kotlin.math.roundToInt

/** Screen par poori tasveer ki jagah aur naap (pixel). */
private class Stage(val left: Double, val top: Double, val w: Double, val h: Double)

private val PICKED = Color(0xFF3DDC97)
private val CARD = Color(0xFF1C1D1F)

/** Neeche ke anupaat: null = asli (poora), 0 = azaad. */
private val SHAPES = listOf<Pair<String, Double?>>("original" to null, "free" to 0.0, "1:1" to 1.0, "4:5" to 0.8, "16:9" to 16.0 / 9, "9:16" to 9.0 / 16, "5:4" to 1.25)

private fun clock(t: Double) = "${(t.toInt() / 60).toString().padStart(2, '0')}:${(t.toInt() % 60).toString().padStart(2, '0')}"

/**
 * Poori screen par Crop: 3x3 jaali wala dabba hamesha screen par fit, peechhe tasveer / video. Kone-kinare khincho
 * (chhodte hi dabba phir fit, video zoom); do ungli se video zoom aur move, ek ungli andar se move. `from`..`from + length` = file ka wo hissa jo timeline par hai.
 */
@Composable
internal fun CropScreen(
    host: TimelineHost, path: String?, video: Boolean, from: Double, length: Double, speed: Double, initial: CropRect?,
    onCancel: () -> Unit, onDone: (CropRect?) -> Unit,
) {
    val s = LocalEditorLabels.current
    var rect by remember { mutableStateOf(initial ?: CropRect()) }
    var picked by remember { mutableStateOf(if (initial == null) "original" else "free") }
    var pos by remember { mutableStateOf(0.0) }   // file ke andar, `from` se
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        if (pos >= length - 0.05) pos = 0.0
        var last = withFrameNanos { it }
        while (pos < length) { val now = withFrameNanos { it }; pos = minOf(length, pos + (now - last) / 1e9 * speed); last = now }
        playing = false
    }
    // tasveer: poori file seedhe (paardarshita aur ghumav ke saath); video: us pal ka frame
    val still = if (video) rememberFrame(host, path, from, full = true) else rememberPicture(host, path)
    val shown = if (video && !hasNativePlayer) rememberFrame(host, path, from + pos, full = true) ?: still else still
    val media = still?.let { it.width.toDouble() / it.height } ?: (9.0 / 16)
    // w/h fraction me (pixel anupaat / tasveer ka anupaat)
    val lock: Double? = SHAPES.first { it.first == picked }.second.let { if (it == null) 1.0 else if (it == 0.0) null else it / media }
    var seen by remember { mutableStateOf(rect) }   // screen is dabbe par fit hai
    var settle by remember { mutableStateOf(0) }    // ungli uthi / anupaat chuna: dabbe par dobara fit
    var touching by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(true) }
    if (touching) hint = false
    LaunchedEffect(settle, touching) {
        if (touching || seen == rect) return@LaunchedEffect
        val start = seen; val t0 = withFrameNanos { it }
        do {
            val t = minOf(1.0, (withFrameNanos { it } - t0) / 2.2e8)
            seen = start.toward(rect, 1 - (1 - t) * (1 - t))
        } while (t < 1.0)
        seen = rect
    }
    val current by rememberUpdatedState(rect)
    val locked by rememberUpdatedState(lock)

    Column(Modifier.fillMaxSize().background(Color(0xFF0E0F11))) {
        Box(Modifier.fillMaxWidth().padding(14.dp)) {
            CornerButton(Modifier.align(Alignment.CenterStart), cross = true, onClick = onCancel)
            Text(s.crop, Modifier.align(Alignment.Center), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            CornerButton(Modifier.align(Alignment.CenterEnd), cross = false) { onDone(rect.takeIf { !it.isFull }) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            val density = LocalDensity.current
            val areaW = constraints.maxWidth.toDouble(); val areaH = constraints.maxHeight.toDouble()
            val pad = with(density) { 18.dp.toPx() }.toDouble()
            // `view` wala dabba area me poora fit; poori tasveer usi naap se peechhe
            fun stage(view: CropRect): Stage {
                val aspect = view.w * media / view.h
                val bw = minOf(areaW - 2 * pad, (areaH - 2 * pad) * aspect); val bh = bw / aspect
                val mw = bw / view.w; val mh = bh / view.h
                return Stage((areaW - bw) / 2 - view.x * mw, (areaH - bh) / 2 - view.y * mh, mw, mh)
            }
            val at = stage(seen)
            val now by rememberUpdatedState(::stage)

            // peechhe tasveer / video: sirf wahi hissa jo screen par aata hai (bahut zoom par bhi halka)
            val left = maxOf(0.0, at.left); val top = maxOf(0.0, at.top)
            val right = minOf(areaW, at.left + at.w); val bottom = minOf(areaH, at.top + at.h)
            if (right > left && bottom > top) {
                val part = CropRect((left - at.left) / at.w, (top - at.top) / at.h, (right - left) / at.w, (bottom - top) / at.h)
                val place = with(density) { Modifier.offset { IntOffset(left.roundToInt(), top.roundToInt()) }.size((right - left).toFloat().toDp(), (bottom - top).toFloat().toDp()) }
                if (video && hasNativePlayer && path != null) OverlayVideo(path, from + pos, playing, speed, 1.0, part, 1f, null, place)
                else shown?.let { picture -> Canvas(place) {
                    drawImage(picture, IntOffset((part.x * picture.width).toInt(), (part.y * picture.height).toInt()),
                        IntSize(maxOf(1, (part.w * picture.width).toInt()), maxOf(1, (part.h * picture.height).toInt())), dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                } }
            }
            Canvas(Modifier.fillMaxSize().pointerInput(media, areaW, areaH) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touching = true
                    val r = current; val first = now(seen)
                    val near = 30.dp.toPx()
                    val l = (first.left + r.x * first.w).toFloat(); val t = (first.top + r.y * first.h).toFloat()
                    val rt = l + (r.w * first.w).toFloat(); val bt = t + (r.h * first.h).toFloat()
                    fun side(v: Float, lo: Float, hi: Float): Int = if (abs(v - lo) <= near && abs(v - lo) <= abs(v - hi)) -1 else if (abs(v - hi) <= near) 1 else 0
                    var hx = if (down.position.y in t - near..bt + near) side(down.position.x, l, rt) else 0
                    var hy = if (down.position.x in l - near..rt + near) side(down.position.y, t, bt) else 0
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val held = event.changes.count { it.pressed }
                            if (held == 0) break
                            val view = now(seen)
                            if (held > 1) {   // do ungli: video bada-chhota aur khiskao, dabba wahi
                                hx = 0; hy = 0
                                val zoom = event.calculateZoom(); val pan = event.calculatePan()
                                val mid = event.calculateCentroid(useCurrent = false)
                                if (mid != Offset.Unspecified && (zoom != 1f || pan != Offset.Zero)) {
                                    rect = current.zoomed(zoom.toDouble(), (mid.x - view.left) / view.w, (mid.y - view.top) / view.h, pan.x / view.w, pan.y / view.h)
                                    seen = rect
                                }
                            } else {
                                val by = event.changes.first { it.pressed }.positionChange()
                                if (by != Offset.Zero) {
                                    if (hx == 0 && hy == 0) {   // andar se: ek ungli se bhi video khisake
                                        rect = current.zoomed(1.0, 0.0, 0.0, by.x / view.w, by.y / view.h); seen = rect
                                    } else {
                                        rect = current.drag(hx, hy, by.x / view.w, by.y / view.h, locked)
                                        // bahar ki taraf khincha aur screen se nikalne laga: saath-saath chhota dikhao
                                        val out = view.left + rect.x * view.w < pad / 2 || view.top + rect.y * view.h < pad / 2 ||
                                            view.left + (rect.x + rect.w) * view.w > areaW - pad / 2 || view.top + (rect.y + rect.h) * view.h > areaH - pad / 2
                                        if (out) seen = rect
                                    }
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } finally { touching = false; settle++ }
                }
            }) {
                val l = (at.left + rect.x * at.w).toFloat(); val t = (at.top + rect.y * at.h).toFloat()
                val bw = (rect.w * at.w).toFloat(); val bh = (rect.h * at.h).toFloat()
                val shade = Color.Black.copy(alpha = if (touching) 0.45f else 0.7f)
                drawRect(shade, Offset.Zero, Size(size.width, maxOf(0f, t)))
                drawRect(shade, Offset(0f, t + bh), Size(size.width, maxOf(0f, size.height - t - bh)))
                drawRect(shade, Offset(0f, t), Size(maxOf(0f, l), bh))
                drawRect(shade, Offset(l + bw, t), Size(maxOf(0f, size.width - l - bw), bh))
                for (k in 1..2) {
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(l + bw * k / 3, t), Offset(l + bw * k / 3, t + bh), 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.6f), Offset(l, t + bh * k / 3), Offset(l + bw, t + bh * k / 3), 1.dp.toPx())
                }
                drawRect(Color.White, Offset(l, t), Size(bw, bh), style = Stroke(1.5.dp.toPx()))
                val arm = minOf(20.dp.toPx(), bw / 3, bh / 3); val thick = 4.dp.toPx()
                fun bar(a: Offset, b: Offset) = drawLine(Color.White, a, b, thick, StrokeCap.Square)
                for (cx in listOf(l, l + bw)) for (cy in listOf(t, t + bh)) {
                    bar(Offset(cx, cy), Offset(cx + if (cx == l) arm else -arm, cy))
                    bar(Offset(cx, cy), Offset(cx, cy + if (cy == t) arm else -arm))
                }
                for (cy in listOf(t, t + bh)) bar(Offset(l + bw / 2 - arm / 2, cy), Offset(l + bw / 2 + arm / 2, cy))
                for (cx in listOf(l, l + bw)) bar(Offset(cx, t + bh / 2 - arm / 2), Offset(cx, t + bh / 2 + arm / 2))
            }
            if (hint) Text(s.moveHint, Modifier.align(Alignment.Center).padding(16.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = .7f)).padding(horizontal = 10.dp, vertical = 8.dp),
                color = Color.White, fontSize = 13.sp)
        }
        if (video) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBtn(if (playing) Icon.Pause else Icon.Play, { playing = !playing }, size = 22.dp, tint = Color.White)
            ThinSlider(pos.toFloat(), { playing = false; pos = it.toDouble() }, 0f..maxOf(0.1f, length.toFloat()), Modifier.weight(1f), color = Color.White)
            Text("${clock(pos / speed)} | ${clock(length / speed)}", color = Mo.Dim, fontSize = 12.sp)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SHAPES.forEach { (id, ratio) ->
                val on = picked == id
                val name = when (id) { "original" -> s.cropOriginal; "free" -> s.cropFree; else -> id }
                Column(Modifier.clickable(interactionSource = null, indication = null) {
                    picked = id
                    if (ratio == null) rect = CropRect() else if (ratio > 0) rect = CropRect.centred(ratio, media)
                    settle++
                }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // card aur andar ka nishan usi anupaat ke
                    val r = (ratio ?: 0.0).let { if (it <= 0) 1.0 else it }.toFloat()
                    val cardW = if (r > 1.3f) 82.dp else 62.dp
                    val cardH = if (r < 0.7f) 82.dp else if (r < 0.9f) 70.dp else 62.dp
                    val shape = RoundedCornerShape(14.dp)
                    Box(Modifier.size(cardW, cardH).clip(shape).background(CARD).border(if (on) 2.dp else 0.dp, if (on) Color.White else Color.Transparent, shape), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(28.dp)) {
                            val iw = if (r >= 1) size.width else size.width * r
                            val ih = if (r >= 1) size.height / r else size.height
                            val at = Offset((size.width - iw) / 2, (size.height - ih) / 2)
                            drawRoundRect(Color(0xFFBFC3C8), at, Size(iw, ih), CornerRadius(5.dp.toPx()), style = Stroke(2.dp.toPx()))
                            // azaad: do kone; 1:1: do khadi lakir aur beech me bindu
                            fun mark(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(Color.White, Offset(size.width * x1, size.height * y1), Offset(size.width * x2, size.height * y2), 2.dp.toPx(), StrokeCap.Round)
                            if (id == "free") { mark(.3f, .3f, .46f, .3f); mark(.3f, .3f, .3f, .46f); mark(.7f, .7f, .54f, .7f); mark(.7f, .7f, .7f, .54f) }
                            if (id == "1:1") { mark(.32f, .34f, .32f, .66f); mark(.68f, .34f, .68f, .66f); mark(.5f, .42f, .5f, .43f); mark(.5f, .58f, .5f, .59f) }
                            if (id == "original") drawLine(Color.White, Offset(size.width * .34f, size.height * .34f), Offset(size.width * .66f, size.height * .66f), 2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                    Text(name, color = if (on) PICKED else Mo.Dim, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        Text("↺  " + s.reset, Modifier.padding(start = 14.dp, bottom = 12.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFF3A3B3E), RoundedCornerShape(10.dp))
            .clickable { rect = CropRect(); picked = "original"; settle++ }.padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun CornerButton(modifier: Modifier, cross: Boolean, onClick: () -> Unit) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(CARD).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(16.dp)) {
            val w = size.width; val line = 2.5.dp.toPx()
            fun l(a: Float, b: Float, c: Float, d: Float) = drawLine(Color.White, Offset(a * w, b * w), Offset(c * w, d * w), line, StrokeCap.Round)
            if (cross) { l(.1f, .1f, .9f, .9f); l(.9f, .1f, .1f, .9f) } else { l(.05f, .55f, .38f, .85f); l(.38f, .85f, .95f, .2f) }
        }
    }
}
