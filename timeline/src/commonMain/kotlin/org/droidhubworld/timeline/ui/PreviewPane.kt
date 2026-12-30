package org.droidhubworld.timeline.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.preview.bodyEffect
import org.droidhubworld.timeline.preview.passEffect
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
    rememberFrame(host, clip?.takeIf { it.rotate != 0 || it.panX != 0.5 || it.panY != 0.5 || it.zoom < 1 || it.place.isNotEmpty() || it.crop != null || it.follow.isNotEmpty() }?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0)?.let { it.width.toFloat() / it.height }

/** Playhead wale pal ki tasveer + us scene ka text (andaaza; asli animation render me banta hai). */
@Composable
fun PreviewPane(host: TimelineHost, project: Timeline, time: Double, modifier: Modifier = Modifier, live: ImageBitmap? = null,
    playing: Boolean = false, onTime: (Double) -> Unit = {}, onEnd: () -> Unit = {},
    selectedOverlay: Int = -1, onPickOverlay: ((Int) -> Unit)? = null, onChangeOverlay: ((Int, Overlay) -> Unit)? = null,
    muted: Boolean = false,   // record karte waqt: koi aawaz mic me na jaye
) {
    val before = org.droidhubworld.timeline.ui.mobile.Compare.on
    val timeline = remember(project, before) { project.shown().let { if (before) org.droidhubworld.timeline.ui.mobile.Compare.plain(it) else it } }   // Inspector OFF wali clip bina badlav ke
    val i = TimelineModel.sceneAt(timeline, time)
    val sc = timeline.clips.getOrNull(i)
    val local = if (sc == null) 0.0 else (time - TimelineModel.starts(timeline)[i]).coerceIn(0.0, sc.duration)
    LaunchedEffect(i, playing, sc) { if (sc != null) org.droidhubworld.timeline.debug.EditorLog.clipShown(i, sc, time, playing) }
    // Tasveer wali clip: har pal wahi tasveer. Samay badalne se har 0.1s par dobara decode hota tha (bada PNG) aur chalte waqt kabhi dikhta hi nahi tha.
    val photo = sc?.source?.substringAfterLast('.')?.lowercase() in PHOTO_TYPES
    val playClips = if (hasNativePlayer) timeline.clips.map { PlayClip(host.resolve(timeline, it.source), it.start, it.speed, it.duration, if (muted) 0.0 else it.volume, it.fadeIn, it.fadeOut, it.sound, it.curve, it.chroma.isNotEmpty() || MotionBlur.of(it.adjust) != null) } else emptyList()
    val native = playClips.getOrNull(i)?.isVideo() == true
    // chalte waqt (`live`) har pal ka thumbnail na mangao: scene ki shuruaat wala kaafi hai
    val still = rememberFrame(host, sc?.takeIf { !native }?.let { host.resolve(timeline, it.source) }, sc?.let { TimelineModel.sourceTime(it, if (live != null || photo) 0.0 else local) } ?: 0.0, full = true)
    val frame = live ?: still
    val cut = Cutout.on(sc?.chroma)
    val body = Effects.body(sc?.motion.orEmpty())
    val clipPath = sc?.takeIf { cut || body > 0 }?.let { c -> host.resolve(timeline, c.source)?.let { Cutout.source(it, c.chroma) } }
    val person = rememberMatte(host, clipPath, sc?.let { TimelineModel.sourceTime(it, if (live != null) 0.0 else local) } ?: 0.0, cut || body > 0)
    val cutMatte = person.takeIf { cut }
    // transition ke liye pichhli aur abhi wali clip ka aakhri frame (cut se pehle hi taiyar)
    val ends = listOf(i - 1, i).associateWith { k ->
        key(k) {
            timeline.clips.getOrNull(k)?.takeIf { Transitions.seconds(timeline.clips, k + 1) > 0 }?.let { c ->
                rememberFrame(host, host.resolve(timeline, c.source), TimelineModel.sourceTime(c, c.duration - 0.05), exact = true)
            }
        }
    }
    // aur agli clip ka pehla frame: transition uske shuru hone se pehle chalta hai
    val after = timeline.clips.getOrNull(i + 1)
    // agli clip photo ho to uski tasveer (aur mask ki naap wali chhoti) abhi se taiyar: warna kataav par ek jhalak kaali aati thi
    LaunchedEffect(after?.source, after?.start, PreviewQuality.width) {
        val path = after?.takeIf { it.source.substringAfterLast('.').lowercase() in PHOTO_TYPES }?.let { host.resolve(timeline, it.source) } ?: return@LaunchedEffect
        for (full in listOf(true, false)) preloadFrame(host, path, TimelineModel.sourceTime(after, 0.0), full)
    }
    val leave = Transitions.seconds(timeline.clips, i + 1); val lead = Transitions.sides(timeline.clips, i + 1).first
    val coming = key(i + 1) { after?.takeIf { lead > 0 }?.let { c -> rememberFrame(host, host.resolve(timeline, c.source), TimelineModel.sourceTime(c, 0.0), exact = true) } }
    // is clip ka aakhri hissa: yahi clip upar se hat rahi hai
    val leaving = if (sc != null && lead > 0 && coming != null && sc.duration - local < lead) Transitions.pose(after!!.transition, ((lead - (sc.duration - local)) / leave).toFloat(), after.ease) else null
    val length = Transitions.seconds(timeline.clips, i); val (done, rest) = Transitions.sides(timeline.clips, i)
    val shape = rememberShape(host, timeline, sc)
    // Mask: aakar tasveer ke anupaat me, cut out ho to dono milakar
    val source = rememberFrame(host, sc?.takeIf { it.mask.isNotEmpty() }?.let { host.resolve(timeline, it.source) }, sc?.start ?: 0.0)
    val matte = rememberMasked(org.droidhubworld.timeline.ui.mobile.Pen.shown(MaskKeys.now(sc?.mask.orEmpty(), (local * 30).toInt() / 30.0)), source?.let { it.width.toFloat() / it.height }, cutMatte)
    // ruke hue clip ke bilkul shuru par pichhla frame na chhaye
    val changing = local < rest && (playing || local > 0.001)
    val ratio = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
    // Export ka chuna hua aspect ratio: poora frame usi ke andar bina khinche (kaali patti) dikhta hai
    val setting = remember(timeline.export) { ExportSettings.parse(timeline.export) }
    val outer = setting.ratio.takeIf { it.isNotEmpty() }?.split(':')?.let { it[0].toFloat() / it[1].toFloat() } ?: ratio
    // Canvas: clip jahan poori screen na bhare wahan peechhe rang ya usi clip ka dhundhla
    val back = CanvasBack.parse(timeline.canvas)
    val backFrame = rememberFrame(host, sc?.takeIf { back?.blur != null }?.let { host.resolve(timeline, it.source) }, sc?.let { TimelineModel.sourceTime(it, 0.0) } ?: 0.0)
    Box(modifier, contentAlignment = Alignment.Center) {
      Box(Modifier.aspectRatio(outer).background(Color.Black), contentAlignment = Alignment.Center) {
        // desktop ka snapshot / copy frame: sirf video ka frame (chaukhate aur watermark ke bina)
        val shot = if (org.droidhubworld.timeline.ui.desktop.DeskShot.save != null) rememberGraphicsLayer() else null
        SideEffect { if (shot != null) org.droidhubworld.timeline.ui.desktop.DeskShot.layer = shot }
        BoxWithConstraints(Modifier.aspectRatio(ratio).then(if (shot == null) Modifier else Modifier.drawWithContent { shot.record { this@drawWithContent.drawContent() }; drawLayer(shot) }).clipToBounds().background(back?.color?.let { Color(0xFF000000 or it.drop(1).toLong(16)) } ?: Color.Black), contentAlignment = Alignment.Center) {
            // Effects ki patti: bahar sab par (`all`), andar sirf main video par
            FxStack(FxTrack.live(timeline.fx, time, true), time, playing = playing) {
            // dhundhla transition: jaati clip ke ant me aur aati clip ke shuru me, poori main tasveer par
            val joining = if (leaving != null) Transitions.fx(after!!.transition, ((lead - (sc!!.duration - local)) / leave).toFloat(), after.ease) else if (sc != null && changing && length > 0) Transitions.fx(sc.transition, ((done + local) / length).toFloat(), sc.ease) else null
            val levels = remember(timeline.fx) { FxTrack.levels(timeline.fx) }
            /** Overlay ke neeche ka sab: main video (apne effects samet) aur neeche wala text. */
            val floor: @Composable () -> Unit = {
            FxStack(FxTrack.live(timeline.fx, time, false), time, joining, playing) {
            back?.let { BackgroundLayer(host, timeline, it) }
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
            if (leaving != null) Box(Modifier.fillMaxSize().background(Color.Black)) { Still(after!!, coming!!, 0.0, ratio) }
            // parat hamesha rahe (sirf modifier badle), warna video player naya ban jata hai
            Box(Modifier.fillMaxSize().then(if (leaving == null) Modifier else Modifier.oldFrame(leaving).background(Color.Black)), contentAlignment = Alignment.Center) {
            // ruke hue clip ke bilkul shuru par harkat na lagayein (warna parda khali dikhe)
            Framed(sc?.let { Follow.panned(it, local, shape, ratio, 1f) }, sc?.let { Keys.pose(it.animIn, it.animOut, it.keys, local, it.duration, moving = playing || local > 0.001, animSeconds = it.animSeconds) } ?: AnimPose(), shape, rememberLut(host, sc?.lut.orEmpty()), time,
                sc?.let { Effects.camera(it.motion, local / it.duration, local, punch = playing, strength = it.strength) } ?: Triple(1.0, .5, .5),
                sc?.takeIf { playing || local > 0.001 }?.let { Reveal.at(it.animIn, it.animOut, local, it.duration, it.animSeconds) } ?: emptyList(),
                sc?.takeIf { playing || local > 0.001 }?.let { ShaderAnim.at(it.animIn, it.animOut, (local * 30).toInt() / 30.0, it.duration, it.animSeconds)?.within(Framing.box(it, shape, ratio, 1f, Keys.value(Keys.parse(it.keys), local))) },   // collage ke khaane me: usi ke andar
                sc?.let { c -> org.droidhubworld.timeline.model.FxPass.on(c.motion, (local * 30).toInt() / 30.0, c.duration, c.strength, playing = playing)?.within(Framing.box(c, shape, ratio, 1f, Keys.value(Keys.parse(c.keys), local))) }?.let { pass -> { w: Float, h: Float -> passEffect(pass, w, h) } }) {
            // parat hamesha rahe (effect ho ya na ho), warna native player naya ban jata hai
            Box(Modifier.fillMaxSize().graphicsLayer {
                renderEffect = if (body > 0 && person != null) bodyEffect(body, (local * 15).toInt() / 15f, size.width, size.height, sc!!.strength.toFloat(), person) else null
            }, contentAlignment = Alignment.Center) {
            if (hasNativePlayer) NativePlayer(playClips, timeline.music.takeIf { !muted }, time, playing, onTime, onEnd, Modifier.fillMaxSize(), sc?.let { Effects.color(Filters.look(it), it.motion, local, it.strength) },
                if (muted) emptyList() else timeline.voices.filter { !it.muted }.mapNotNull { v -> host.resolve(timeline, v.source)?.let { v.copy(source = it) } }, sc?.let { ChromaKey.parse(it.chroma) }, matte, Cutout.stroke(sc?.chroma)?.rgb ?: 0, sc?.takeIf { !Cutout.isPhoto(it.source) }?.let { MotionBlur.of(it.adjust) })
            if (!native) frame?.let { keyedImage(it, sc?.chroma) }?.let { image -> matte?.let { m -> remember(image, m) { cutImage(image, m, Cutout.stroke(sc?.chroma)?.rgb) } } ?: image }?.let { Image(it, null, Modifier.fillMaxSize().keyed(sc?.chroma), contentScale = ContentScale.Crop, colorFilter = sc?.let { colorOf(Effects.color(Filters.look(it), it.motion, local, it.strength)) }) } ?: run { if (timeline.clips.isNotEmpty()) Text("🎬", fontSize = 34.sp) }   // khali project me editor apna sandesh dikhata hai
            }
            }
            }
            leaving?.let { Shade(it) }
            if (changing) {
                val pose = Transitions.pose(sc!!.transition, ((done + local) / length).toFloat(), sc.ease)
                ends[i - 1]?.let { old ->
                    Box(Modifier.fillMaxSize().oldFrame(pose).background(Color.Black)) {
                        Still(timeline.clips[i - 1], old, timeline.clips[i - 1].duration, ratio)
                    }
                }
                Shade(pose)
            }
            }
            }
            /** Text overlay ke upar (`TextRich.onTop`) ya neeche. */
            val written: @Composable (Boolean) -> Unit = { top -> sc?.let { c -> TextCard(c.texts.filter { TextRich.onTop(it.look) == top }, timeline.format, local, c.duration, animate = playing, modifier = Modifier.fillMaxSize()) }
                timeline.words.forEachIndexed { k, w -> if (w.shows(time) && TextRich.onTop(w.item.look) == top) key("word$k") { WordPose(timeline, k, time - w.start) { TextCard(listOf(w.item), timeline.format, time - w.start, w.duration, animate = playing, modifier = Modifier.fillMaxSize()) } } } }
            val ground: @Composable () -> Unit = { floor(); written(false) }
            if (levels.isEmpty()) ground()
            // bilkul ant par bhi aakhri frame wale overlay dikhein (main clip ka bhi aakhri frame hi dikhta hai)
            OverlayLayer(host, timeline, minOf(time, maxOf(0.0, timeline.totalSeconds - .02)), if (playing) -1 else selectedOverlay, onPickOverlay,
                // OFF wali tasveer khiskao to uske chhupe badlav na khoyen
                onChangeOverlay?.let { change -> { k, o -> change(k, if (o.off) project.overlays[k].copy(x = o.x, y = o.y, width = o.width, place = o.place) else o) } }, Modifier.fillMaxSize(), playing, levels, ground)
            written(true)
            }
            if (timeline.captionStyle.isNotEmpty()) Captions.style(timeline.captionStyle).let { CaptionLayer(Captions.frame(timeline.captions, it, time), it, Modifier.fillMaxSize()) }
        }
        if (org.droidhubworld.timeline.ui.desktop.DeskLayout.safe) org.droidhubworld.timeline.ui.desktop.SafeZone()
        // free plan: export me kone par jaisa nishan aayega, preview me bhi
        if (setting.watermark) BoxWithConstraints(Modifier.fillMaxSize()) {
            Text("JugnuClip", Modifier.align(Alignment.BottomEnd).padding(maxWidth * .02f), color = Color.White.copy(alpha = .8f), fontSize = (maxWidth.value * .045f * .75f).sp, fontWeight = FontWeight.Bold)
        }
      }
    }
}

/** Transition me clip ka ruka hua frame (`at` = clip ka pal: 0 ya aakhir), apne keyframe ki jagah par. */
@Composable
private fun Still(clip: Clip, raw: ImageBitmap, at: Double, frame: Float) {
    val image = keyedImage(raw, clip.chroma)
    val shape = image.width.toFloat() / image.height
    Framed(Follow.panned(clip, at, shape, frame, 1f), Keys.pose("", "", clip.keys, at, clip.duration), shape) {
        Image(image, null, Modifier.fillMaxSize().keyed(clip.chroma), contentScale = ContentScale.Crop, colorFilter = lookColor(clip))
    }
}

/** Transition ka kaala / safed parda. */
@Composable
private fun Shade(pose: TransitionPose) {
    if (pose.cover > 0f) Box(Modifier.fillMaxSize().background((if (pose.white) Color.White else Color.Black).copy(alpha = pose.cover.coerceIn(0f, 1f))))
}

/**
 * Clip ka ghumav, crop, zoom, jagah aur opacity. Do parat, export ke kram me: andar tasveer frame me baithti hai (crop, `rotate`, `place`, zoom, pan),
 * bahar us poore frame par harkat (Effects ka camera, animation, keyframe). Sabse bahar, bina hile, opacity aur pixel wale asar: ye parat ko frame par
 * kaat dete hain, isliye harkat ke saath hon to zoom ka bahar wala hissa kho jata hai (kaali patti).
 */
@Composable
private fun Framed(clip: Clip?, pose: AnimPose = AnimPose(), shape: Float? = null, lut: org.droidhubworld.timeline.model.Lut? = null, time: Double = 0.0, camera: Triple<Double, Double, Double> = Triple(1.0, .5, .5), reveal: List<Pair<String, Float>> = emptyList(), opening: FxPass? = null, fx: ((Float, Float) -> RenderEffect?)? = null, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val rotate = clip?.rotate ?: 0
        val place = remember(clip?.place) { Place.parse(clip?.place.orEmpty()) }
        // ghumane par apne aap bada nahi karte: tasveer 0° wale naap me ghumti hai, khali jagah kaali
        val w = maxWidth; val h = maxHeight
        val zoom = (clip?.zoom ?: 1.0).toFloat()
        val placed = clip?.place?.isNotEmpty() == true
        val (bw, bh) = Framing.media(w.value, h.value, shape?.takeIf { rotate != 0 || clip?.panX != 0.5 || clip?.panY != 0.5 || zoom < 1 || placed } ?: (w / h))
        val (spareX, spareY) = Framing.spare(w.value, h.value, bw, bh, rotate + place.turn, zoom)
        val moveX = (0.5f - (clip?.panX ?: 0.5).toFloat()) * spareX + place.x.toFloat() * w.value
        val moveY = (0.5f - (clip?.panY ?: 0.5).toFloat()) * spareY + place.y.toFloat() * h.value
        val lit = remember(clip?.adjust) { Adjust.lit(clip?.adjust.orEmpty()) }; val hsl = remember(clip?.adjust) { clip?.adjust?.let(Hsl::lut) }
        fun v(id: String) = (lit[id] ?: 0.0).toFloat()
        // daane har frame naye (12 baar second me), par ruke hue video me sthir
        val extra = Detail.of(::v)
        val seed = if (extra.grain > 0f) (time * 12).toInt() % 997 / 1f else 0f
        val table = remember(clip?.grade) { clip?.grade?.takeIf { it.isNotEmpty() }?.let { Grade.parse(it).table(256) } }
        val unit = with(LocalDensity.current) { minOf(w, h).toPx() } / 1080f
        val colors = remember(table, lut, hsl) { val base = table?.let { gradeEffect(it, null) }.let { b -> hsl?.let { lutEffect(it, b) } ?: b }; lut?.let { lutEffect(it, base) } ?: base }
        val detail = remember(extra, seed, unit, colors) { detailEffect(extra, unit, seed, colors) ?: colors }
        val set = Modifier.graphicsLayer {
            scaleX = if (place.flipX) -zoom else zoom; scaleY = if (place.flipY) -zoom else zoom
            translationX = moveX.dp.toPx(); translationY = moveY.dp.toPx()
            rotationZ = place.spin(rotate).toFloat()
        }
        Box(Modifier.fillMaxSize().then(if (reveal.isEmpty()) Modifier else Modifier.reveal { reveal }).graphicsLayer { renderEffect = opening?.let { passEffect(it, size.width, size.height) } }.graphicsLayer {
            val pixels = fx?.invoke(size.width, size.height)   // pixel effect chuna ho to wahi (detail uske saath nahi)
            renderEffect = if (pixels == null) detail else { val base = (table?.let { gradeEffect(it, pixels) } ?: pixels).let { b -> hsl?.let { lutEffect(it, b) } ?: b }; lut?.let { lutEffect(it, base) } ?: base }
            alpha = (clip?.opacity ?: 1.0).toFloat() * pose.alpha
        }.graphicsLayer {
            // pehle camera (Effects), phir uske upar animation / keyframe
            val (cz, cx, cy) = camera
            val scale = pose.scale * cz.toFloat()
            scaleX = scale; scaleY = scale
            val x = (0.5 - cx).toFloat() * (cz - 1).toFloat() * size.width * pose.scale; val y = (0.5 - cy).toFloat() * (cz - 1).toFloat() * size.height * pose.scale
            val a = pose.turn * (kotlin.math.PI / 180).toFloat(); val cos = kotlin.math.cos(a); val sin = kotlin.math.sin(a)
            translationX = x * cos - y * sin + pose.dx * size.width; translationY = x * sin + y * cos + pose.dy * size.height
            rotationZ = pose.turn
        }, contentAlignment = Alignment.Center) {
            // Dhancha har clip me ek sa rahe (crop ho ya na ho): badla to `content` (native video player) naya ban jata hai,
            // aur chalte waqt naya player apni list hi nahi leta: preview cut par ruk jata tha
            val cut = clip?.crop?.takeIf { shape != null }
            // kata hissa frame me poora baithe (`rotate` ke baad wale naap se)
            val (cw, ch) = if (cut == null) bw to bh else Framing.fit(w.value, h.value, (shape!! * cut.w / cut.h).toFloat(), rotate.toDouble())
            val inner = if (cut == null) Modifier.fillMaxSize() else {
                val mw = (cw / cut.w).toFloat(); val mh = (ch / cut.h).toFloat()
                Modifier.offset(((0.5 - cut.x - cut.w / 2) * mw).toFloat().dp, ((0.5 - cut.y - cut.h / 2) * mh).toFloat().dp).requiredSize(mw.dp, mh.dp)
            }
            Box(Modifier.requiredSize(cw.dp, ch.dp).then(set).then(if (cut == null) Modifier else Modifier.clipToBounds()), contentAlignment = Alignment.Center) {
                Box(inner, contentAlignment = Alignment.Center, content = content)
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
internal fun Modifier.oldFrame(pose: TransitionPose) = oldFrame { pose }
internal fun Modifier.oldFrame(now: () -> TransitionPose) = graphicsLayer {
    val pose = now()
    // shader wala parda; purane Android par na bane to seedha kataav
    renderEffect = pose.veil?.let { passEffect(it, size.width, size.height).also { fx -> if (fx == null && it.seconds > .5f) { alpha = 0f; return@graphicsLayer } } }
    alpha = pose.alpha; translationX = pose.shiftX * size.width; translationY = pose.shiftY * size.height; scaleX = pose.scale; scaleY = pose.scale
}.drawWithContent {
    val polygons = Transitions.regions(now(), size.width, size.height)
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
