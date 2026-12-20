package org.droidhubworld.timeline.ui

import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.preview.fxEffect
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.ExportSettings
import org.droidhubworld.timeline.preview.keyedCopy
import org.droidhubworld.timeline.preview.keyEffect
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.preview.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.key
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun lineColor(name: String) = when (name) { "gold" -> Color(0xFFFFD35A); "red" -> Color(0xFFFF4D4D); else -> Color.White }

/** Clip ki asli tasveer ka chaudai / unchai; abhi pata na ho to null. */
@Composable
internal fun rememberShape(host: TimelineHost, timeline: Timeline, clip: Clip?): Float? =
    rememberFrame(host, clip?.takeIf { it.rotate != 0 || it.panX != 0.5 || it.panY != 0.5 || it.crop != null }?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0)?.let { it.width.toFloat() / it.height }

/** Playhead wale pal ki tasveer + us scene ka text (andaaza; asli animation render me banta hai). */
@Composable
fun PreviewPane(host: TimelineHost, timeline: Timeline, time: Double, modifier: Modifier = Modifier, live: ImageBitmap? = null,
    playing: Boolean = false, onTime: (Double) -> Unit = {}, onEnd: () -> Unit = {},
    selectedOverlay: Int = -1, onPickOverlay: ((Int) -> Unit)? = null, onChangeOverlay: ((Int, Overlay) -> Unit)? = null,
    muted: Boolean = false,   // record karte waqt: koi aawaz mic me na jaye
) {
    val i = TimelineModel.sceneAt(timeline, time)
    val sc = timeline.clips.getOrNull(i)
    val local = if (sc == null) 0.0 else (time - TimelineModel.starts(timeline)[i]).coerceIn(0.0, sc.duration)
    LaunchedEffect(i, playing, sc) { if (sc != null) org.droidhubworld.timeline.debug.EditorLog.clipShown(i, sc, time, playing) }
    // Tasveer wali clip: har pal wahi tasveer. Samay badalne se har 0.1s par dobara decode hota tha (bada PNG) aur chalte waqt kabhi dikhta hi nahi tha.
    val photo = sc?.source?.substringAfterLast('.')?.lowercase() in PHOTO_TYPES
    val playClips = if (hasNativePlayer) timeline.clips.map { PlayClip(host.resolve(timeline, it.source), it.start, it.speed, it.duration, if (muted) 0.0 else it.volume, it.fadeIn, it.fadeOut, it.curve) } else emptyList()
    val native = playClips.getOrNull(i)?.isVideo() == true
    // chalte waqt (`live`) har pal ka thumbnail na mangao: scene ki shuruaat wala kaafi hai
    val still = rememberFrame(host, sc?.takeIf { !native }?.let { host.resolve(timeline, it.source) }, sc?.let { TimelineModel.sourceTime(it, if (live != null || photo) 0.0 else local) } ?: 0.0, full = true)
    val frame = live ?: still
    val cut = sc?.chroma == Cutout.MODE
    val clipPath = sc?.takeIf { cut }?.let { host.resolve(timeline, it.source) }
    val cutMatte = rememberMatte(host, clipPath, sc?.let { TimelineModel.sourceTime(it, if (live != null) 0.0 else local) } ?: 0.0, cut)
    // transition ke liye pichhli aur abhi wali clip ka aakhri frame (cut se pehle hi taiyar)
    val ends = listOf(i - 1, i).associateWith { k ->
        key(k) {
            timeline.clips.getOrNull(k)?.takeIf { timeline.clips.getOrNull(k + 1)?.let(Transitions::seconds) ?: 0.0 > 0 }?.let { c ->
                rememberFrame(host, host.resolve(timeline, c.source), TimelineModel.sourceTime(c, c.duration - 0.05), exact = true)
            }
        }
    }
    val length = if (i > 0) sc?.let(Transitions::seconds) ?: 0.0 else 0.0
    val shape = rememberShape(host, timeline, sc)
    // Mask: aakar tasveer ke anupaat me, cut out ho to dono milakar
    val source = rememberFrame(host, sc?.takeIf { it.mask.isNotEmpty() }?.let { host.resolve(timeline, it.source) }, sc?.start ?: 0.0)
    val matte = rememberMasked(sc?.mask.orEmpty(), source?.let { it.width.toFloat() / it.height }, cutMatte)
    // ruke hue clip ke bilkul shuru par pichhla frame na chhaye
    val changing = local < length && (playing || local > 0.001)
    val ratio = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
    // Export ka chuna hua aspect ratio: poora frame usi ke andar bina khinche (kaali patti) dikhta hai
    val setting = remember(timeline.export) { ExportSettings.parse(timeline.export) }
    val outer = setting.ratio.takeIf { it.isNotEmpty() }?.split(':')?.let { it[0].toFloat() / it[1].toFloat() } ?: ratio
    // Canvas: clip jahan poori screen na bhare wahan peechhe rang ya usi clip ka dhundhla
    val back = CanvasBack.parse(timeline.canvas)
    val backFrame = rememberFrame(host, sc?.takeIf { back?.blur != null }?.let { host.resolve(timeline, it.source) }, sc?.let { TimelineModel.sourceTime(it, 0.0) } ?: 0.0)
    Box(modifier, contentAlignment = Alignment.Center) {
      Box(Modifier.aspectRatio(outer).background(Color.Black), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(ratio).clipToBounds().background(back?.color?.let { Color(0xFF000000 or it.drop(1).toLong(16)) } ?: Color.Black), contentAlignment = Alignment.Center) {
            back?.image?.let { name -> rememberPicture(host, host.resolve(timeline, name))?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
            if (back?.blur != null) {
                // peechhe wahi clip dhundhla: video ho to chalta hua (native player), warna ek frame
                val path = sc?.let { host.resolve(timeline, it.source) }
                val aspect = backFrame?.let { it.width.toFloat() / it.height }
                // chalte waqt doosra video decoder nahi (har clip badalne par naya player banne se preview atakta tha): sirf dhundhla frame
                if (hasNativePlayer && !playing && path != null && aspect != null && sc.source.substringAfterLast('.').lowercase() !in PHOTO_TYPES) {
                    // aspect ke hisaab se bharkar kaato (cover)
                    val window = if (aspect > ratio) CropRect(w = (ratio / aspect).toDouble(), x = (1 - ratio / aspect) / 2.0) else CropRect(h = (aspect / ratio).toDouble(), y = (1 - aspect / ratio) / 2.0)
                    key(path) {
                        OverlayVideo(path, TimelineModel.sourceTime(sc, local), playing, sc.speed, 0.0, window, .85f, null, Modifier.fillMaxSize(), blur = back.amount * 30f * LocalDensity.current.density)
                    }
                } else backFrame?.let { Image(it, null, Modifier.fillMaxSize().blur((back.amount * 30f).dp), contentScale = ContentScale.Crop, alpha = .85f) }
            }
            // ruke hue clip ke bilkul shuru par harkat na lagayein (warna parda khali dikhe)
            Framed(sc, sc?.let { Keys.pose(it.animIn, it.animOut, it.keys, local, it.duration, moving = playing || local > 0.001) } ?: AnimPose(), shape,
                sc?.let { Effects.camera(it.motion, local / it.duration, local, punch = playing) } ?: Triple(1.0, .5, .5),
                Effects.kind(sc?.motion.orEmpty()).takeIf { it > 0 }?.let { kind -> val tick = (local * 15).toInt() / 15f; { w: Float, h: Float -> fxEffect(kind, tick, w, h) } }) {
            if (hasNativePlayer) NativePlayer(playClips, timeline.music.takeIf { !muted }, time, playing, onTime, onEnd, Modifier.fillMaxSize(), sc?.let { Effects.color(Filters.look(it), it.motion, local) },
                if (muted) emptyList() else timeline.voices.filter { !it.muted }.mapNotNull { v -> host.resolve(timeline, v.source)?.let { v.copy(source = it) } }, sc?.let { ChromaKey.parse(it.chroma) }, matte)
            if (!native) frame?.let { keyedImage(it, sc?.chroma) }?.let { image -> matte?.let { m -> remember(image, m) { cutImage(image, m) } } ?: image }?.let { Image(it, null, Modifier.fillMaxSize().keyed(sc?.chroma), contentScale = ContentScale.Crop, colorFilter = sc?.let { colorOf(Effects.color(Filters.look(it), it.motion, local)) }) } ?: Text("🎬", fontSize = 34.sp)
            }
            if (changing) {
                val pose = Transitions.pose(sc!!.transition, (local / length).toFloat())
                ends[i - 1]?.let { keyedImage(it, timeline.clips[i - 1].chroma) }?.let { old ->
                    Box(Modifier.fillMaxSize().oldFrame(pose).background(Color.Black)) {
                        Framed(timeline.clips[i - 1], shape = old.width.toFloat() / old.height) { Image(old, null, Modifier.fillMaxSize().keyed(timeline.clips[i - 1].chroma), contentScale = ContentScale.Crop, colorFilter = lookColor(timeline.clips[i - 1])) }
                    }
                }
                if (pose.cover > 0f) Box(Modifier.fillMaxSize().background((if (pose.white) Color.White else Color.Black).copy(alpha = pose.cover.coerceIn(0f, 1f))))
            }
            sc?.let { TextCard(it.texts, timeline.format, local, it.duration, animate = playing, modifier = Modifier.fillMaxSize()) }
            OverlayLayer(host, timeline, time, if (playing) -1 else selectedOverlay, onPickOverlay, onChangeOverlay, Modifier.fillMaxSize(), playing)
            if (timeline.captionStyle.isNotEmpty()) Captions.style(timeline.captionStyle).let { CaptionLayer(Captions.frame(timeline.captions, it, time), it, Modifier.fillMaxSize()) }
        }
        // free plan: export me kone par jaisa nishan aayega, preview me bhi
        if (setting.watermark) BoxWithConstraints(Modifier.fillMaxSize()) {
            Text("JugnuClip", Modifier.align(Alignment.BottomEnd).padding(maxWidth * .02f), color = Color.White.copy(alpha = .8f), fontSize = (maxWidth.value * .045f * .75f).sp, fontWeight = FontWeight.Bold)
        }
      }
    }
}

/** Clip ka ghumav, crop aur opacity. 90/270 par andar ka khana ulta (chaudai↔unchai) taki ghumne ke baad frame bhara rahe. */
@Composable
private fun Framed(clip: Clip?, pose: AnimPose = AnimPose(), shape: Float? = null, camera: Triple<Double, Double, Double> = Triple(1.0, .5, .5), fx: ((Float, Float) -> RenderEffect?)? = null, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val turn = clip?.rotate ?: 0
        // ghumane par apne aap bada nahi karte: tasveer 0° wale naap me ghumti hai, khali jagah kaali
        val w = maxWidth; val h = maxHeight
        val (bw, bh) = Framing.media(w.value, h.value, shape?.takeIf { turn != 0 || clip?.panX != 0.5 || clip?.panY != 0.5 } ?: (w / h))
        val zoom = (clip?.zoom ?: 1.0).toFloat()
        val (spareX, spareY) = Framing.spare(w.value, h.value, bw, bh, turn, zoom)
        fun v(id: String) = (clip?.adjust?.get(id) ?: 0.0).toFloat()
        val detail = remember(v("highlights"), v("shadows"), v("sharpen")) { detailEffect(v("highlights"), v("shadows"), v("sharpen")) }
        Box(Modifier.fillMaxSize().graphicsLayer {
            renderEffect = fx?.invoke(size.width, size.height) ?: detail   // pixel effect chuna ho to wahi (detail uske saath nahi)
            val (cz, cx, cy) = camera   // Effects ki harkat (export jaisi)
            scaleX = zoom * pose.scale * cz.toFloat(); scaleY = zoom * pose.scale * cz.toFloat()
            translationX = (0.5f - (clip?.panX ?: 0.5).toFloat()) * spareX.dp.toPx() + pose.dx * size.width + (0.5 - cx).toFloat() * (cz - 1).toFloat() * size.width
            translationY = (0.5f - (clip?.panY ?: 0.5).toFloat()) * spareY.dp.toPx() + pose.dy * size.height + (0.5 - cy).toFloat() * (cz - 1).toFloat() * size.height
            alpha = (clip?.opacity ?: 1.0).toFloat() * pose.alpha
            rotationZ = pose.turn
        }, contentAlignment = Alignment.Center) {
            val cut = clip?.crop
            if (cut == null || shape == null) Box(Modifier.requiredSize(bw.dp, bh.dp).graphicsLayer { rotationZ = turn.toFloat() }, contentAlignment = Alignment.Center, content = content)
            else {
                // kata hissa frame me poora baithe; 90/270 par ghumne ke baad wala naap
                val part = (shape * cut.w / cut.h).toFloat()
                val turned = turn % 180 != 0
                val outer = if (turned) 1f / part else part
                val fitW = if (w / h > outer) h.value * outer else w.value
                val fitH = fitW / outer
                val cw = if (turned) fitH else fitW; val ch = if (turned) fitW else fitH
                val mw = (cw / cut.w).toFloat(); val mh = (ch / cut.h).toFloat()
                Box(Modifier.requiredSize(cw.dp, ch.dp).graphicsLayer { rotationZ = turn.toFloat() }.clipToBounds(), contentAlignment = Alignment.Center) {
                    Box(Modifier.offset(((0.5 - cut.x - cut.w / 2) * mw).toFloat().dp, ((0.5 - cut.y - cut.h / 2) * mh).toFloat().dp).requiredSize(mw.dp, mh.dp),
                        contentAlignment = Alignment.Center, content = content)
                }
            }
        }
        val dark = v("vignette") * Adjust.VIGNETTE_DARK
        if (dark > 0f) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawRect(androidx.compose.ui.graphics.Brush.radialGradient(Adjust.VIGNETTE_FROM to Color.Transparent, 1f to Color.Black.copy(alpha = dark),
                radius = kotlin.math.hypot(size.width, size.height) / 2))
        }
    }
}

/** Pichhle frame par transition ka is pal wala roop. */
internal fun Modifier.oldFrame(pose: TransitionPose) = graphicsLayer {
    alpha = pose.alpha; translationX = pose.shiftX * size.width; translationY = pose.shiftY * size.height; scaleX = pose.scale; scaleY = pose.scale
}.drawWithContent {
    val polygons = Transitions.regions(pose, size.width, size.height)
    if (polygons == null) drawContent() else {
        val path = Path().apply {
            polygons.forEach { xy -> moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); close() }
        }
        clipPath(path) { this@drawWithContent.drawContent() }
    }
}

/** Chroma key laga ho to tasveer par wahi shader. */
@Composable
private fun Modifier.keyed(chroma: String?): Modifier {
    val effect = remember(chroma) { chroma?.let(ChromaKey::parse)?.let(::keyEffect) }
    return if (effect == null) this else graphicsLayer { renderEffect = effect }
}

@Composable
private fun keyedImage(image: ImageBitmap, chroma: String?): ImageBitmap =
    remember(image, chroma) { chroma?.let(ChromaKey::parse)?.let { keyedCopy(image, it) } ?: image }

private val PHOTO_TYPES = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic", "heif", "gif")
