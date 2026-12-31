package org.droidhubworld.timeline.ui

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.droidhubworld.timeline.ui.editor.PICK_LINE
import org.droidhubworld.timeline.ui.editor.snapGuides
import org.droidhubworld.timeline.model.SpeedCurve
import org.droidhubworld.timeline.model.Loudness
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.preview.keyedCopy
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import org.droidhubworld.timeline.preview.keyEffect
import org.droidhubworld.timeline.model.ChromaKey
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import org.droidhubworld.timeline.preview.part
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.foundation.Canvas
import org.droidhubworld.timeline.preview.hasNativePlayer
import org.droidhubworld.timeline.preview.OverlayVideo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import org.droidhubworld.timeline.ui.editor.Snap
import org.droidhubworld.timeline.ui.editor.snapLines
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** Tasveer frame me kahan (export wala hi hisaab). */
private fun place(o: Overlay, picture: ImageBitmap, frame: Size): Rect {
    val w = (o.width * frame.width).toFloat()
    val cut = o.crop ?: CropRect()
    val h = w * ((picture.height * cut.h) / (picture.width * cut.w)).toFloat()
    val left = (o.x * frame.width).toFloat() - w / 2
    val top = (o.y * frame.height).toFloat() - h / 2
    return Rect(left, top, left + w, top + h)
}

/** Animation lagne ke baad tasveer kahan aur kitni saaf. Bilkul shuru par ruki ho to animation nahi (gayab na dikhe). */
private fun posed(o: Overlay, picture: ImageBitmap, frame: Size, time: Double, playing: Boolean = false): Triple<Rect, Float, Float> {
    val r = place(o, picture, frame)
    val local = time - o.start
    val pose = Keys.pose(o.animIn, o.animOut, o.keys, local, o.duration, moving = playing || local > 0.001, animSeconds = o.animSeconds)
    val w = r.width * pose.scale; val h = r.height * pose.scale
    val left = r.center.x - w / 2 + pose.dx * frame.width; val top = r.center.y - h / 2 + pose.dy * frame.height
    return Triple(Rect(left, top, left + w, top + h), o.opacity.toFloat() * pose.alpha, pose.turn + Place.parse(o.place).turn.toFloat())
}

/** Kaun se guide lage hain: beech (1, 2), poori chaudai (4), kinara frame se bahar (8, 16, 32, 64). */
private fun guides(o: Overlay, box: Rect?, frame: Size): Int {
    var on = 0
    if (o.place.isNotEmpty() && Place.parse(o.place).turn.toDouble() % 90 == 0.0) on = on or 128
    if (o.x == 0.5) on = on or 1
    if (o.y == 0.5) on = on or 2
    if (o.width == 1.0) on = on or 4
    if (box != null) {
        if (box.left < -0.5f) on = on or 8
        if (box.right > frame.width + 0.5f) on = on or 16
        if (box.top < -0.5f) on = on or 32
        if (box.bottom > frame.height + 0.5f) on = on or 64
    }
    return on
}

/** Shader wali animation ka pal (30 fps ke kadam me). */
/** Body effect (`Effects.BODY`) overlay ke dabbe par; `person` = usi dabbe jitna mask. */
private fun bodied(o: Overlay, person: ImageBitmap, time: Double, w: Float, h: Float) =
    org.droidhubworld.timeline.preview.bodyEffect(Effects.body(o.motion), ((time - o.start).coerceAtLeast(0.0) * 15).toInt() / 15f, w, h, o.strength.toFloat(), person)

/** Overlay ke apne effect ka shader (body ya pixel wala, `Effects.kind`) uske dabbe par; na ho to null. */
private fun lit(o: Overlay, person: ImageBitmap?, time: Double, playing: Boolean, w: Float, h: Float) = if (person != null) bodied(o, person, time, w, h)
    else FxPass.on(o.motion, ((time - o.start) * 30).toInt() / 30.0, o.duration, o.strength, clear = true, playing = playing)?.let { org.droidhubworld.timeline.preview.passEffect(it, w, h) }

/** Ruke hue bilkul shuru par animation nahi (warna cheez dikhti hi nahi); chalte waqt pehle frame se. */
private fun shaded(o: Overlay, time: Double, playing: Boolean) = (time - o.start).let { if (playing && it >= 0 || it > 0.001) org.droidhubworld.timeline.model.ShaderAnim.at(o.animIn, o.animOut, (it * 30).toInt() / 30.0, o.duration, o.animSeconds) else null }
private fun opened(o: Overlay, time: Double, playing: Boolean) = (time - o.start).let { if (playing && it >= 0 || it > 0.001) Reveal.at(o.animIn, o.animOut, it, o.duration, o.animSeconds) else emptyList() }

/** Kata overlay `o` is pal neeche ki main clip ka hi, theek usi frame ka ho (insaan ke peechhe text jaise roop) to us clip ka `start`. */
internal fun twinStart(t: Timeline, o: Overlay, time: Double): Double? {
    if (!Cutout.on(o.chroma) && o.chroma.isNotEmpty() || o.volume > 0 || o.blend.isNotEmpty() || o.grade.isNotEmpty() || o.curve.isNotEmpty() || o.mask.isNotEmpty() || Hsl.lut(o.adjust) != null || MotionBlur.of(o.adjust) != null) return null
    val i = TimelineModel.sceneAt(t, time); val c = t.clips.getOrNull(i) ?: return null
    if (c.source != o.source || c.speed != o.speed || c.curve.isNotEmpty() || c.chroma.isNotEmpty() || MotionBlur.of(c.adjust) != null) return null
    return kotlin.math.abs(TimelineModel.sourceTime(c, time - TimelineModel.starts(t)[i]) - o.sourceAt(time)).let { if (it < .02) c.start else null }
}

/** Native player par chalta video overlay. */
@Composable
private fun MovingOverlay(o: Overlay, path: String, picture: ImageBitmap, frame: Size, time: Double, playing: Boolean, matte: ImageBitmap?, person: ImageBitmap? = null) {
    val (r, alpha, turn) = posed(o, picture, frame, time, playing)
    val open = opened(o, time, playing); val shader = shaded(o, time, playing)
    with(LocalDensity.current) {
        OverlayVideo(path, o.sourceAt(time), playing,
            // curve ho to is pal ki speed (thode-thode kadam me)
            if (o.curve.isEmpty()) o.speed else (SpeedCurve.speedAt(o.curve, (time - o.start) / o.duration) * 10).roundToInt() / 10.0, Loudness.gain(o.volume, o.fadeIn, o.fadeOut, time - o.start, o.duration) * SoundTune.parse(o.sound).level(time - o.start), o.window(time), alpha, Effects.color(Filters.look(o.filter, o.adjust), o.motion, time - o.start, o.strength),
            Modifier.offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }.size(r.width.toDp(), r.height.toDp()).graphicsLayer { rotationZ = turn; val set = Place.parse(o.place); if (set.flipX) scaleX = -1f; if (set.flipY) scaleY = -1f }.graphicsLayer { renderEffect = shader?.let { org.droidhubworld.timeline.preview.passEffect(it, size.width, size.height) } }.then(if (person == null && Effects.kind(o.motion) == 0) Modifier else Modifier.clipToBounds().graphicsLayer { renderEffect = lit(o, person, time, playing, size.width, size.height) }).then(if (open.isEmpty()) Modifier else Modifier.reveal { open }), ChromaKey.parse(o.chroma), matte, blend = o.blend, mattes = Cutout.source(path, o.chroma).takeIf { Cutout.on(o.chroma) && o.mask.isEmpty() }, ink = Cutout.stroke(o.chroma)?.rgb ?: 0, smear = MotionBlur.of(o.adjust), table = remember(o.grade) { o.grade.takeIf { it.isNotEmpty() }?.let { Grade.parse(it).table(256) } }, cube = remember(o.adjust) { Hsl.lut(o.adjust) })
    }
}

/** Tasveer, sticker, ya (jahan native player nahi) video ka is pal ka frame. Apni Canvas me, taaki neeche-upar ka kram patti jaisa rahe. */
@Composable
private fun StillOverlay(o: Overlay, picture: ImageBitmap, time: Double, map: ImageBitmap? = null, playing: Boolean = false, person: ImageBitmap? = null) {
    val effect = remember(o.chroma) { ChromaKey.parse(o.chroma)?.let(::keyEffect) }
    val layer = if (effect == null) null else rememberGraphicsLayer()
    val shaken = if (o.animIn in org.droidhubworld.timeline.model.ShaderAnim.IDS || o.animOut in org.droidhubworld.timeline.model.ShaderAnim.IDS) rememberGraphicsLayer() else null
    val glowing = if (person != null || Effects.kind(o.motion) > 0) rememberGraphicsLayer() else null
    // Graphs / pahiye: tasveer apni parat me (rang ka matrix lag chuka), us par table; baaki sab uske upar
    val tone = remember(o.grade, o.adjust) { val base = o.grade.takeIf { it.isNotEmpty() }?.let { org.droidhubworld.timeline.preview.gradeEffect(Grade.parse(it).table(256), null) }
        Hsl.lut(o.adjust)?.let { org.droidhubworld.timeline.preview.lutEffect(it, base) } ?: base }
    val sharp = remember(o.adjust) { org.droidhubworld.timeline.model.Adjust.overDetail(o.adjust) }; val soft = remember(o.adjust) { arrayOfNulls<Any>(2) }
    fun DrawScope.detail() = if (sharp.isEmpty()) null else (size.minDimension / 1080f).let { unit -> if (soft[0] != unit) { soft[0] = unit; soft[1] = org.droidhubworld.timeline.preview.overDetail(o.adjust, unit) }; soft[1] as androidx.compose.ui.graphics.RenderEffect? }
    val toned = if (tone != null) rememberGraphicsLayer() else null; val crisp = if (sharp.isNotEmpty()) rememberGraphicsLayer() else null
    var fine: androidx.compose.ui.graphics.RenderEffect? = null
    fun DrawScope.art(sticker: Boolean, n: Int, x: Int, y: Int, w: Int, h: Int, alpha: Float, window: CropRect, color: ColorFilter?, blend: BlendMode = BlendMode.SrcOver) {
        if (crisp != null && w > 0 && h > 0) {   // rang ke baad bareeki, apni parat me
            crisp.record(IntSize(w, h)) { if (toned == null) drawPicture(picture, sticker, n, 0, 0, w, h, 1f, window, color) else { toned.record(IntSize(w, h)) { drawPicture(picture, sticker, n, 0, 0, w, h, 1f, window, color) }; toned.renderEffect = tone; toned.topLeft = IntOffset.Zero; toned.alpha = 1f; toned.blendMode = BlendMode.SrcOver; drawLayer(toned) } }
            crisp.renderEffect = fine; crisp.topLeft = IntOffset(x, y); crisp.alpha = alpha; crisp.blendMode = blend; return drawLayer(crisp) }
        if (toned == null || w <= 0 || h <= 0) return drawPicture(picture, sticker, n, x, y, w, h, alpha, window, color, blend)
        toned.record(IntSize(w, h)) { drawPicture(picture, sticker, n, 0, 0, w, h, 1f, window, color) }
        toned.renderEffect = tone; toned.topLeft = IntOffset(x, y); toned.alpha = alpha; toned.blendMode = blend; drawLayer(toned)
    }
    Canvas(Modifier.fillMaxSize()) {
        val (box, alpha, turn) = posed(o, picture, size, time, playing)
        fine = detail(); val set = Place.parse(o.place)
        val sticker = Stickers.isSticker(o.source); val n = Stickers.frameAt(time - o.start)
        val color = colorOf(Effects.color(Filters.look(o.filter, o.adjust), o.motion, time - o.start, o.strength))
        val x = box.left.roundToInt(); val y = box.top.roundToInt(); val w = box.width.roundToInt(); val h = box.height.roundToInt()
        withTransform({ rotate(turn, box.center); if (set.flipX || set.flipY) scale(if (set.flipX) -1f else 1f, if (set.flipY) -1f else 1f, box.center) }) {
            val open = opened(o, time, playing)
            val steps = if (map == null || !playing && time - o.start <= 0.001) emptyList() else Drawing.at(o.animIn, o.animOut, time - o.start, o.duration, o.animSeconds)
            if (steps.isNotEmpty()) {
                // haath se bani cheez: jis kram me bani usi me
                drawContext.canvas.saveLayer(box, androidx.compose.ui.graphics.Paint().apply { blendMode = blendOf(o.blend); this.alpha = alpha })
                art(false, 0, x, y, w, h, 1f, o.window(time), color)
                orderMask(map!!, steps, Drawing.isInside(o.source), x, y, w, h)
                drawContext.canvas.restore()
            } else if (glowing != null && w > 0 && h > 0) {
                // effect: tasveer apne dabbe jitni parat me, us par shader (body = insaan ke mask wala); khulne / shader wali animation uske upar
                glowing.record(IntSize(w, h)) { art(sticker, n, 0, 0, w, h, 1f, o.window(time), color) }
                glowing.renderEffect = lit(o, person, time, playing, w.toFloat(), h.toFloat())
                drawContext.canvas.saveLayer(box, androidx.compose.ui.graphics.Paint().apply { blendMode = blendOf(o.blend); this.alpha = alpha })
                val anim = if (shaken == null) null else shaded(o, time, playing)
                clipRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()) { translate(x.toFloat(), y.toFloat()) {
                    if (anim == null) drawLayer(glowing) else {
                        shaken!!.record(IntSize(w, h)) { clipRect { drawLayer(glowing) } }; shaken.topLeft = IntOffset.Zero; shaken.alpha = 1f; shaken.blendMode = androidx.compose.ui.graphics.BlendMode.SrcOver
                        shaken.renderEffect = org.droidhubworld.timeline.preview.passEffect(anim, w.toFloat(), h.toFloat()); drawLayer(shaken) } } }
                if (open.isNotEmpty()) drawImage(revealMask(open), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                drawContext.canvas.restore()
            } else if (shaken != null && w > 0 && h > 0 && shaded(o, time, playing) != null) {
                // apni parat me theek apne naap par: shader ko 0..1 tasveer ka hi mile (rang kaat `picture` me pehle se)
                shaken.record(IntSize(w, h)) { art(sticker, n, 0, 0, w, h, 1f, o.window(time), color) }
                shaken.topLeft = IntOffset(x, y); shaken.alpha = alpha; shaken.blendMode = blendOf(o.blend)
                shaken.renderEffect = org.droidhubworld.timeline.preview.passEffect(shaded(o, time, playing)!!, w.toFloat(), h.toFloat())
                clipRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()) { drawLayer(shaken) }
            } else if (open.isNotEmpty()) {
                // khulne wali animation: tasveer apni parat me, phir utna hi hissa jitna khula hai
                drawContext.canvas.saveLayer(box, androidx.compose.ui.graphics.Paint().apply { blendMode = blendOf(o.blend) })
                if (layer == null) art(sticker, n, x, y, w, h, alpha, o.window(time), color)
                else { layer.record(IntSize(size.width.toInt(), size.height.toInt())) { art(sticker, n, x, y, w, h, alpha, o.window(time), color) }; layer.renderEffect = effect; layer.blendMode = androidx.compose.ui.graphics.BlendMode.SrcOver; drawLayer(layer) }
                drawImage(revealMask(open), dstOffset = IntOffset(x, y), dstSize = IntSize(w, h), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                drawContext.canvas.restore()
            } else if (layer == null) art(sticker, n, x, y, w, h, alpha, o.window(time), color, blendOf(o.blend))
            else {
                layer.record(IntSize(size.width.toInt(), size.height.toInt())) { art(sticker, n, x, y, w, h, alpha, o.window(time), color) }
                layer.renderEffect = effect
                layer.blendMode = blendOf(o.blend)
                drawLayer(layer)
            }
        }
    }
}

/** Neeche ka sab, phir overlay ki pattiyan; `levels` ki har seema par us se neeche ke sab par effect. */
@Composable
private fun Pile(levels: List<Int>, at: Int, timeline: Timeline, time: Double, playing: Boolean, ground: @Composable () -> Unit, row: @Composable (IntRange) -> Unit) {
    if (levels.isEmpty()) return row(Int.MIN_VALUE..Int.MAX_VALUE)
    if (at == 0) ground() else FxStack(FxTrack.live(timeline.fx, time, false, levels[at - 1]), time, playing = playing) {
        // `FxStack` ki parat beech se jamati hai, video overlay apni jagah baayen-upar se ginta hai
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) { Pile(levels, at - 1, timeline, time, playing, ground, row) }
    }
    row((if (at == 0) Int.MIN_VALUE else levels[at - 1])..(if (at == levels.size) Int.MAX_VALUE else levels[at] - 1))
}

/**
 * Is pal ki overlay tasveerein. Dabao = chuno; chuni tasveer ko ungli se khiskao, do ungli se chhota-bada karo.
 * `onChange` null = sirf dikhana.
 */
@Composable
internal fun OverlayLayer(
    host: TimelineHost, timeline: Timeline, time: Double, selected: Int,
    onPick: ((Int) -> Unit)?, onChange: ((Int, Overlay) -> Unit)?, modifier: Modifier = Modifier, playing: Boolean = false,
    /** Effects jo overlay ke beech lagte hain (`FxTrack.levels`); ho to `ground` (neeche ka sab) bhi yahin banta hai, taaki effect us par bhi aaye. */
    levels: List<Int> = emptyList(), ground: @Composable () -> Unit = {},
) {
    val phone = LocalPhoneLook.current; var snapped by remember { mutableStateOf(0) }   // abhi kahan chipka (`Snap`)
    var moving by remember { mutableStateOf<Overlay?>(null) }   // ungli chalte waqt wala roop
    val mattes = remember { mutableMapOf<Int, ImageBitmap>() }; val people = remember { mutableMapOf<Int, ImageBitmap>() }   // body effect ke mask, dikhne wale hisse jitne
    val shown = timeline.overlays.mapIndexed { i, o ->
        val now = if (i == selected) moving ?: o else o
        // video: native player ho to yahan sirf naap (pehla frame); warna is pal ka frame
        val raw = rememberOverlayPicture(host, timeline, o.source, if (hasNativePlayer) o.from else o.sourceAt(time))
        val cut = Cutout.on(now.chroma)
        val path = if (cut) host.resolve(timeline, o.source)?.let { Cutout.source(it, now.chroma) } else null
        // video native player par chalta hai to mask wahan lagta hai, yahan sirf naap
        val matte = key(i) {
            val cutMatte = rememberMatte(host, path, if (now.isVideo) now.sourceAt(time) else 0.0, cut)
            rememberMasked(org.droidhubworld.timeline.ui.mobile.Pen.shown(MaskKeys.now(now.mask, ((time - now.start) * 30).toInt() / 30.0)), raw?.let { it.width.toFloat() / it.height }, cutMatte, if (Stickers.isSticker(now.source)) Stickers.COLUMNS else 1)
        }
        if (matte != null) mattes[i] = matte else mattes.remove(i)
        val person = key("body", i) {
            val whole = rememberMatte(host, if (Effects.body(now.motion) == 0) null else host.resolve(timeline, o.source)?.let { Cutout.source(it, if (cut) Cutout.base(now.chroma) else Cutout.MODE) }, if (now.isVideo) now.sourceAt(time) else 0.0, Effects.body(now.motion) > 0)
            val seen = now.window(now.start); remember(whole, seen) { whole?.part(seen) }
        }
        if (person != null) people[i] = person else people.remove(i)
        Triple(i, now, remember(raw, now.chroma, matte) { raw?.let { image ->
            val cutOut = if (matte != null && !(hasNativePlayer && now.isVideo)) cutImage(image, matte, Cutout.stroke(now.chroma)?.rgb) else image
            ChromaKey.parse(now.chroma)?.let { keyedCopy(cutOut, it) } ?: cutOut
        } })
    }.filter { !it.second.hidden && it.second.shows(time) && it.third != null }.sortedBy { it.second.lane }
    val latest by rememberUpdatedState(shown)
    val now by rememberUpdatedState(time)
    val chosen by rememberUpdatedState(selected)
    val pick by rememberUpdatedState(onPick)
    val change by rememberUpdatedState(onChange)

    BoxWithConstraints(modifier) {
    val full = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
    // patti ke kram me ek ke upar ek: native player wale video bhi, tasveerein bhi
    val row: @Composable (IntRange) -> Unit = { lanes -> shown.forEach { (i, o, picture) ->
        if (o.lane in lanes) key(i) {
            if (hasNativePlayer && o.isVideo) host.resolve(timeline, o.source)?.let { path -> key(path) { CompositionLocalProvider(org.droidhubworld.timeline.preview.LocalTwin provides twinStart(timeline, o, time),
                org.droidhubworld.timeline.preview.LocalTwinShape provides (if (Cutout.on(o.chroma)) null else picture!!.let { it.width.toFloat() / it.height }),
                org.droidhubworld.timeline.preview.LocalOverDetail provides remember(o.adjust, full) { org.droidhubworld.timeline.preview.overDetail(o.adjust, full.minDimension / 1080f) }) { MovingOverlay(o, path, picture!!, full, time, playing, mattes[i], people[i]) } } }
            else StillOverlay(o, picture!!, time, if (Drawing.isDrawing(o.source)) rememberOverlayPicture(host, timeline, Drawing.map(o.source)) else null, playing, people[i])
        }
    } }
    Pile(levels, levels.size, timeline, time, playing, ground, row)
    Canvas(if (onChange == null) Modifier.fillMaxSize() else Modifier.fillMaxSize().pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val frame = Size(size.width.toFloat(), size.height.toFloat())
            var travelled = 0f
            var overlay = latest.firstOrNull { it.first == chosen }?.second
            var moved = false
            var twist = 0f; var twisting = false
            var angle = overlay?.let { Place.parse(it.place).turn.toDouble() } ?: 0.0
            var raw = overlay   // ungli ka asli hisaab; `overlay` = guide par tika hua
            val picture = latest.firstOrNull { it.first == chosen }?.third
            fun flags(o: Overlay) = guides(o, picture?.let { place(o, it, frame) }, frame)
            var felt = overlay?.let(::flags) ?: 0
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
                val pan = event.calculatePan()
                val zoom = event.calculateZoom()
                val turn = event.calculateRotation()
                travelled += pan.getDistance(); twist += turn
                if (!twisting && kotlin.math.abs(twist) > 6f) twisting = true   // zoom karte waqt galti se na ghume
                val o = raw
                if (o != null && (moved || travelled > viewConfiguration.touchSlop || zoom != 1f || twisting)) {
                    moved = true
                    val sized = o.copy(width = (o.width * zoom).coerceIn(0.08, 2.0))
                    val box = picture?.let { place(sized, it, frame) }
                    val (roomX, roomY) = if (box == null) (0.0..1.0) to (0.0..1.0) else Framing.reach(box.width, box.height, angle, frame.width, frame.height)
                    val next = sized.copy(x = (o.x + pan.x / frame.width).coerceIn(roomX), y = (o.y + pan.y / frame.height).coerceIn(roomY))
                    raw = next
                    if (twisting) angle += turn
                    val fixed = next.copy(width = if (next.width in 0.97..1.03) 1.0 else next.width,
                        place = if (!twisting) next.place else Place.parse(next.place).copy(turn = Place.wrap(kotlin.math.round(Snap.turn(angle).first))).write())
                    // beech, ya frame ke kinare se kinara
                    val (by, marks) = if (!phone) Offset.Zero to ((if (kotlin.math.abs(fixed.x - .5) < .015) Snap.X else 0) or (if (kotlin.math.abs(fixed.y - .5) < .015) Snap.Y else 0))   // desktop: sirf beech
                        else picture?.let { place(fixed, it, frame) }?.let { b -> Snap.box(b.center.x, b.center.y, b.width, b.height, Place.parse(fixed.place).turn.toDouble(), frame) } ?: (Offset.Zero to 0)
                    val held = fixed.copy(x = if (marks and Snap.X != 0) .5 else fixed.x + by.x / frame.width, y = if (marks and Snap.Y != 0) .5 else fixed.y + by.y / frame.height)
                    snapped = marks
                    overlay = held
                    moving = held
                    // beech / poori chaudai par tika, ya kinara preview se bahar gaya: halka vibration
                    val on = flags(held) or (marks shl 8)
                    if (on and felt.inv() != 0) org.droidhubworld.timeline.ui.mobile.PhoneFeel.buzz(host)
                    felt = on
                    event.changes.forEach { it.consume() }
                }
            }
            if (moved) overlay?.let { change?.invoke(chosen, it) }
            else if (travelled <= viewConfiguration.touchSlop) {
                pick?.invoke(latest.lastOrNull { posed(it.second, it.third!!, frame, now).first.contains(down.position) }?.first ?: -1)
            }
            moving = null; snapped = 0
        }
    }) {
        shown.forEach { (i, o, picture) ->
            if (i == selected) posed(o, picture!!, size, time).let { (b, _, turn) -> rotate(turn, b.center) { drawRect(Color(0xFFFBC02D), Offset(b.left, b.top), Size(b.width, b.height), style = Stroke((if (phone) PICK_LINE else 2.dp).toPx())) } }
            if (i == selected && moving != null) { if (phone) snapGuides(snapped) else snapLines(snapped, Color(0xFFFBC02D), 1.5.dp.toPx()) }
        }
    }
    }
}
