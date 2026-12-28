package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import org.droidhubworld.timeline.model.*

/** Teen nakli "tasveer": aasmaan, sooraj, pahaad. */
private val SCENES = listOf(
    listOf(Color(0xFFFF9A5A), Color(0xFF7A2E5C), Color(0xFFFFE08A), Color(0xFF2B1530)),
    listOf(Color(0xFF6EC6FF), Color(0xFF1E5FA8), Color(0xFFFFFFFF), Color(0xFF0E2F4F)),
    listOf(Color(0xFFB7E36B), Color(0xFF1F7A5A), Color(0xFFFFD166), Color(0xFF0B3B2E)),
)

/** Nakli insaan: sir aur dhad. Background hatne wale roop me sirf yahi bachta hai. */
private fun DrawScope.person(k: Int, alpha: Float = 1f, edge: Boolean = false) {
    val w = size.width; val h = size.height; val c = listOf(Color(0xFFE5394B), Color(0xFFF6C445), Color(0xFF7C5CFF))[k % 3]
    val body = Path().apply { moveTo(w * .22f, h); cubicTo(w * .22f, h * .62f, w * .36f, h * .56f, w * .5f, h * .56f); cubicTo(w * .64f, h * .56f, w * .78f, h * .62f, w * .78f, h); close() }
    if (edge) { drawPath(body, Color.White, alpha, Stroke(w * .035f)); drawCircle(Color.White, w * .165f, Offset(w * .5f, h * .43f), alpha) }
    drawPath(body, c, alpha); drawCircle(Color(0xFFF1C7A3), w * .145f, Offset(w * .5f, h * .43f), alpha)
}

private fun DrawScope.scene(k: Int, alpha: Float = 1f, blend: BlendMode = BlendMode.SrcOver) {
    val c = SCENES[k % SCENES.size]; val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(c[0], c[1])), alpha = alpha, blendMode = blend)
    drawCircle(c[2], w * .17f, Offset(w * (.3f + .2f * k), h * (.3f + .05f * k)), alpha = alpha, blendMode = blend)
    val hill = Path().apply { moveTo(0f, h * .74f); lineTo(w * (.35f + .15f * k), h * .52f); lineTo(w, h * .8f); lineTo(w, h); lineTo(0f, h); close() }
    drawPath(hill, c[3], alpha = alpha, blendMode = blend)
}

private fun DrawScope.shape(m: Mask) = Path().apply {
    m.points(size.width.toDouble(), size.height.toDouble()).forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat()) }
    close()
}

/** `Looks` ka roop chhoti nakli tasveeron par: `t` second par. Wahi project banta hai jo asli tasveeron se, isliye card jhooth nahi bolta. */
private fun DrawScope.frame(p: Timeline, look: Looks.Look, t: Double) {
    fun number(source: String) = source.substringBefore('.').toInt()
    /** Shabd ki jagah safed patti: padhne layak akshar itne chhote card me nahi aate. */
    fun DrawScope.words(under: Boolean) = p.words.filter { it.shows(t) && TextLook.parse(it.item.look).under == under }.forEach { b ->
        val l = TextLook.parse(b.item.look); val hue = if (b.item.color.startsWith("#")) Color(0xFF000000 or b.item.color.drop(1).toLong(16)) else Color.White
        val w = size.width * (b.item.size * b.item.text.length * .4f / 1080).coerceIn(.2f, .92f); val h = size.height * b.item.size * .55f / 1920
        val come = ((t - b.start) / .3).toFloat().coerceIn(0f, 1f)
        drawRoundRect(hue, Offset(size.width * (l.x ?: .5).toFloat() - w / 2, size.height * (l.y ?: .5).toFloat() - h / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(4f), alpha = come) }
    val at = TimelineModel.sceneAt(p, t); val clip = p.clips[at]; val local = t - TimelineModel.starts(p)[at]
    val beat = p.fx.filter { it.shows(t) }.map { it to ((t - it.start) / it.duration).toFloat() }
    val bump = 1f + beat.filter { it.first.id == "zoombeat" }.maxOfOrNull { .12f * (1 - it.second) }.let { it ?: 0f } +
        when (clip.motion) { "in" -> .1f * (local / clip.duration).toFloat(); "out" -> .1f * (1 - local / clip.duration).toFloat(); else -> 0f }
    drawRect(Color.Black)
    clipRect {
        withTransform({ scale(bump, bump) }) {
            val m = MaskKeys.at(clip.mask, local)
            val who = number(clip.source); val grey = clip.filter == "bw"
            fun DrawScope.main() { scene(who); if (look.person) person(who); if (grey) drawRect(Color.Gray, blendMode = BlendMode.Saturation) }
            if (m == null) main() else clipPath(shape(m)) { main() }
            words(true)
            p.overlays.filter { it.shows(t) }.forEach { o ->
                val inside = t - o.start; val pose = ClipAnim.pose(o.animIn, o.animOut, inside, o.duration, o.animSeconds); val key = Keys.value(Keys.parse(o.keys), inside)
                val soon = if (o.animIn == "flashout") (1 - inside / o.animSeconds).toFloat().coerceIn(0f, 1f) else 0f
                val alpha = (pose.alpha * key.alpha).toFloat().coerceIn(0f, 1f); val big = pose.scale * key.scale.toFloat()
                fun DrawScope.paint() { if (o.filter == Filters.WHITE) drawRect(Color.White, alpha = alpha) else if (o.filter == Filters.RIBBON) drawRect(Color(0xFFE31C2B), alpha = alpha)
                    else if (Cutout.on(o.chroma)) person(number(o.source), alpha * o.opacity.toFloat(), Cutout.stroke(o.chroma) != null)
                    else { scene(number(o.source), alpha, if (o.blend == "screen") BlendMode.Screen else BlendMode.SrcOver); if (look.person) person(number(o.source), alpha) }
                    if (soon > 0) drawRect(Color.White, alpha = soon) }
                withTransform({ translate((pose.dx + key.x.toFloat() + o.x.toFloat() - .5f) * size.width, (pose.dy + key.y.toFloat() + o.y.toFloat() - .5f) * size.height); scale(big * o.width.toFloat(), big * o.width.toFloat()) }) {
                    val mask = MaskKeys.at(o.mask, inside)
                    if (mask == null) paint() else clipPath(shape(mask)) { paint() }
                }
            }
        }
        if (p.fx.any { it.id == "sunflare" }) drawRect(Brush.radialGradient(listOf(Color(0xCCFFE2A0), Color.Transparent), Offset(size.width * .85f, size.height * .1f), size.height * .7f))
        beat.filter { it.first.id == "whiteflash" }.forEach { drawRect(Color.White, alpha = .75f * (1 - it.second)) }
        if (look.id == "wall") drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA1B4F8A)), size.height * .7f, size.height), Offset(0f, size.height * .7f), Size(size.width, size.height * .3f))
        if (look.id == "write") {   // likhai banti hui, phir andar se video
            val s = Path().apply { moveTo(size.width * .15f, size.height * .55f); cubicTo(size.width * .3f, size.height * .2f, size.width * .38f, size.height * .85f, size.width * .52f, size.height * .45f); cubicTo(size.width * .62f, size.height * .25f, size.width * .7f, size.height * .8f, size.width * .86f, size.height * .4f) }
            val part = (t / 1.5).toFloat().coerceIn(0f, 1f); val gone = ((t - 2.0) / .5).toFloat().coerceIn(0f, 1f); val all = PathMeasure().apply { setPath(s, false) }; val seen = Path().also { all.getSegment(0f, all.length * part, it, true) }
            drawIntoCanvas { c -> c.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), Paint()); drawRect(Color.Black, alpha = 1f - gone); drawPath(seen, Color.Black, style = Stroke(size.width * .11f, cap = StrokeCap.Round), blendMode = BlendMode.Clear); c.restore() }
        }
        words(false)
    }
}

/** Card ki chalti tasveer; `still` = isi second par ruki hui (test). */
@Composable
fun LookArt(id: String, title: String, modifier: Modifier, still: Double? = null) {
    val look = remember(id) { Looks.ALL.first { it.id == id } }
    val project = remember(id, title) { Looks.build(id, List(3) { Collage.Piece(Clip("$it.jpg", motion = "none"), 9f / 16) }, title) }
    val now = remember { mutableFloatStateOf(still?.toFloat() ?: 0f) }
    if (still == null) LaunchedEffect(project) {
        val from = withFrameNanos { it }; val long = project.totalSeconds
        // teesvi second me 30 baar kaafi: ek saath kai card chalte hain
        while (true) withFrameNanos { n -> val t = (((n - from) / 1e9) % long).toFloat(); if (kotlin.math.abs(t - now.floatValue) > .03f) now.floatValue = t }
    }
    Canvas(modifier) { frame(project, look, now.floatValue.toDouble().coerceAtMost(project.totalSeconds - .01)) }
}
