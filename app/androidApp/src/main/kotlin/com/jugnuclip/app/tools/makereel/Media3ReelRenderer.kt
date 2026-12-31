package com.jugnuclip.app.tools.makereel

import org.droidhubworld.timeline.model.Lut
import org.droidhubworld.timeline.model.Follow
import org.droidhubworld.timeline.model.Framing
import org.droidhubworld.timeline.model.Grade
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.MaskKeys
import org.droidhubworld.timeline.model.Place
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.model.SpeedCurve
import android.graphics.PorterDuffXfermode
import android.graphics.PorterDuff
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.Drawing
import org.droidhubworld.timeline.model.Reveal
import org.droidhubworld.timeline.model.Hsl
import org.droidhubworld.timeline.model.ShaderAnim
import kotlin.math.roundToInt
import org.droidhubworld.timeline.preview.fxGroup
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.ClipAnim
import androidx.media3.transformer.Effects
import org.droidhubworld.timeline.model.Captions
import org.droidhubworld.timeline.model.Stickers
import org.droidhubworld.timeline.model.window
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.Effects as Fx
import org.droidhubworld.timeline.model.isVideo
import org.droidhubworld.timeline.model.Overlay
import android.graphics.Rect
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MimeTypes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.Effect
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.Crop
import androidx.media3.effect.*
import androidx.media3.transformer.*
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.model.SoundTune
import org.droidhubworld.timeline.preview.GainProcessor
import org.droidhubworld.timeline.model.JoinPro
import org.droidhubworld.timeline.model.Transitions
import kotlinx.coroutines.*
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Saare scenes ek hi baar me: crop + zoom + halka rang + text overlay, jodkar (music ho to mila kar) mp4.
 * Media3 Transformer phone ke hardware encoder se chalta hai; main thread par shuru karna padta hai.
 */
class Media3ReelRenderer(private val context: Context) : ReelRenderer {
    override suspend fun render(spec: ReelSpec, clips: List<SceneClip>, music: File?, out: File, progress: (Float) -> Unit) {
        out.delete()
        // sticker ki sheet library ke andar se, ek hi baar
        val sheets = spec.overlays.map { it.image }.filter(Stickers::isSticker).distinct()
            .associateWith { name -> Stickers.bytes(name).let { BitmapFactory.decodeByteArray(it, 0, it.size) } }
        val items = spec.scenes.indices.map { i ->
            val before = if (i > 0) spec.scenes[i - 1] to clips[i - 1] else null
            item(spec, spec.scenes[i], clips[i], quiet = music != null, before, spec.scenes.getOrNull(i + 1)?.let { it to clips[i + 1] }, from = spec.scenes.take(i).sumOf { it.duration }, sheets = sheets)
        }
        val main = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_VIDEO)).addItems(items).build()
        val sequences = mutableListOf(main)
        if (music != null) sequences += EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
            .addItem(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(music))).setRemoveVideo(true)
                .apply { if (spec.voices.isNotEmpty()) setEffects(Effects(listOf(volume(0.35f)), emptyList())) }.build())
            .setIsLooping(true).build()
        // voiceover: har record ki apni patti, pehle utni khamoshi
        val total = spec.scenes.sumOf { it.duration }
        for (v in spec.voices) {
            val length = minOf(v.duration, total - v.start)
            if (length < 0.1) continue
            val media = MediaItem.Builder().setUri(Uri.fromFile(File(v.source)))
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs((v.from * 1000).toLong()).setEndPositionMs(((v.from + if (v.curve.isEmpty()) length * v.speed else SpeedCurve.source(v.curve, length / v.duration) * v.duration * v.speed) * 1000).toLong()).build()).build()
            val said = EditedMediaItem.Builder(media).setRemoveVideo(true).setEffects(Effects(listOf(GainProcessor(v.volume, v.fadeIn, v.fadeOut, length, v.fade, v.sound)), emptyList()))
                .apply { if (v.curve.isNotEmpty()) setSpeed(pitched(curveSpeed(v.curve, v.duration * v.speed), v.sound)) else if (v.speed != 1.0) setSpeed(pitched(object : SpeedProvider {
                    override fun getSpeed(timeUs: Long) = v.speed.toFloat()
                    override fun getNextSpeedChangeTimeUs(timeUs: Long) = C.TIME_UNSET
                }, v.sound)) }.build()
            sequences += EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
                .apply { if (v.start > 0.01) addGap((v.start * 1_000_000).toLong()) }.addItem(said).build()
        }
        exportComposition(context, Composition.Builder(sequences).setEffects(ExportFinish.effects(spec.export, spec.format, spec.width, spec.height, spec.limiter, if (spec.coverFirst && spec.cover.isNotEmpty()) loadPicture(File(spec.cover), 2160) else null)).build(), out, progress, spec.export)
    }

    private fun item(spec: ReelSpec, s: SpecScene, c: SceneClip, quiet: Boolean, before: Pair<SpecScene, SceneClip>?, after: Pair<SpecScene, SceneClip>?, from: Double, sheets: Map<String, Bitmap>): EditedMediaItem {
        val media = MediaItem.Builder().setUri(Uri.fromFile(c.file))
        if (c.isImage) media.setImageDurationMs((s.duration * 1000).toLong())
        else media.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs((c.start * 1000).toLong()).setEndPositionMs(((c.start + s.duration * c.speed) * 1000).toLong()).build())

        val w = spec.width; val h = spec.height; val durUs = s.duration * 1_000_000.0
        val camera = object : MatrixTransformation {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long): Matrix {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val rel = (presentationTimeUs - first).coerceAtLeast(0)
                val (z, x, y) = CardAnim.camera(s.motion, (rel / durUs).toFloat().coerceIn(0f, 1f), rel / 1e6f, s.strength)
                return Matrix().apply { postScale(z, z); postTranslate((z - 1) * (1 - 2 * x), -(z - 1) * (1 - 2 * y)) }
            }
        }
        fun writtenLayer(lines: List<SpecLine>, words: List<SpecWord>): BlendEffect {
            val card = CardRenderer(w, h, s.copy(lines = lines))
            if (words.isNotEmpty()) {
                // apni patti wale text: har ek ka apna samay; clip badalne par bhi harkat beech se hi chalti rahe
                val cards = words.map { it to lazy { CardRenderer(w, h, s.copy(lines = listOf(it.line), duration = it.duration)) } }
                val sheet = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val canvas = Canvas(sheet)
                return BlendEffect(object : BitmapOverlay() {
                    private var first = C.TIME_UNSET
                    override fun getBitmap(presentationTimeUs: Long): Bitmap {
                        if (first == C.TIME_UNSET) first = presentationTimeUs
                        val local = (presentationTimeUs - first).coerceAtLeast(0) / 1e6
                        sheet.eraseColor(Color.TRANSPARENT)
                        if (lines.isNotEmpty()) canvas.drawBitmap(card.draw(local), 0f, 0f, null)
                        for ((word, one) in cards) (from + local - word.start).let { t -> if (t > -1e-3 && t < word.duration - 1e-3) canvas.written(one.value.draw(t.coerceAtLeast(0.0)), word, t.coerceAtLeast(0.0)) }
                        return sheet
                    }
                }, words[0].blend)
            }
            return BlendEffect(object : BitmapOverlay() {
                private var first = C.TIME_UNSET
                override fun getBitmap(presentationTimeUs: Long): Bitmap {
                    if (first == C.TIME_UNSET) first = presentationTimeUs
                    return card.draw((presentationTimeUs - first).coerceAtLeast(0) / 1e6)
                }
            }, "")
        }
        /** Text overlay ke upar (`TextRich.onTop`) ya neeche; us taraf kuchh na ho to null. */
        fun written(top: Boolean): List<BlendEffect> {
            val lines = s.lines.filter { org.droidhubworld.timeline.model.TextRich.onTop(it.look) == top }
            val words = spec.words.filter { org.droidhubworld.timeline.model.TextRich.onTop(it.line.look) == top && it.start < from + s.duration && it.start + it.duration > from }
            // ek jaise blend wale lagataar text ek hi parat me; clip ke apne text sabse pehle, seedhe upar
            val groups = ArrayList<MutableList<SpecWord>>(); if (lines.isNotEmpty()) groups += mutableListOf<SpecWord>()
            for (w in words) if (groups.isNotEmpty() && w.blend.isEmpty() && groups.last().all { it.blend.isEmpty() }) groups.last() += w else groups += mutableListOf(w)
            return groups.mapIndexed { k, group -> writtenLayer(if (k == 0) lines else emptyList(), group) }
        }
        // crop: poora frame bada karke chuna hissa (preview jaisa ganit)
        val crop = object : MatrixTransformation {
            override fun getMatrix(presentationTimeUs: Long) = Matrix().apply {
                val z = s.zoom.toFloat()
                postScale(z, z); postTranslate((z - 1) * (1 - 2 * s.panX.toFloat()), -(z - 1) * (1 - 2 * s.panY.toFloat()))
            }
        }
        val dim = s.opacity.toFloat()
        // ghumav ya khiskav ho to poori tasveer par ek hi baar (pehle bharkar kaatne se kinare kho jate)
        // Inspector ki azaad jagah (`place`) crop ke saath bhi
        val place = Place.parse(s.place)
        val free = s.place.isNotEmpty()
        val placed = free || s.follows || s.crop == null && (s.rotate != 0 || s.panX != 0.5 || s.panY != 0.5 || s.zoom < 1)
        val back = org.droidhubworld.timeline.model.CanvasBack.parse(spec.canvas)   // Canvas: kinaron par rang / dhundhla (None = purana kaala)
        // Crop screen ka dabba: pehle kato, ghumao, phir poora frame me bithao (kinare kaale)
        val part = listOfNotNull(s.crop?.let { c -> Crop((2 * c.x - 1).toFloat(), (2 * (c.x + c.w) - 1).toFloat().coerceAtMost(1f), (1 - 2 * (c.y + c.h)).toFloat().coerceAtLeast(-1f), (1 - 2 * c.y).toFloat()) })
        fun turned() = Turned(s.rotate, w, h, s.zoom.toFloat(), s.panX.toFloat(), s.panY.toFloat(), fit = s.crop != null, place,
            if (s.follows) { local, shape -> followPan(s, c, local, shape, w, h) } else null)
        val moving = s.animIn.isNotEmpty() || s.animOut.isNotEmpty() || s.keys.isNotEmpty()
        fun poseAt(seconds: Double) = Keys.pose(s.animIn, s.animOut, s.keys, seconds, s.duration, animSeconds = s.animSeconds)
        val slide = object : MatrixTransformation {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long): Matrix {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val p = poseAt((presentationTimeUs - first).coerceAtLeast(0) / 1e6)
                // NDC chaukor hai: ghumane se pehle pixel ke anupaat me lao
                return Matrix().apply { postScale(w / 2f, h / 2f); postRotate(-p.turn); postScale(p.scale * 2f / w, p.scale * 2f / h); postTranslate(2 * p.dx, -2 * p.dy) }
            }
        }
        // Zoom, Effects ka camera aur keyframe ek hi chaal me: Media3 har chaal ke baad frame ke bahar ka hissa kaat deta hai,
        // alag-alag hon to zoom se bahar gaya hissa khiskane par wapas nahi aata (kaali patti)
        val moves = listOfNotNull(camera, crop.takeIf { !placed && s.zoom != 1.0 }, slide.takeIf { moving })
        val framed: List<Effect> = part + when {
            back != null && (s.crop != null || placed) -> listOf(CanvasFrame(Moved(if (s.crop != null && !free) Turned(s.rotate, w, h, 1f, 0.5f, 0.5f, fit = true) else turned(), moves), back))
            s.crop != null && !free -> listOfNotNull(
                if (s.rotate != 0) ScaleAndRotateTransformation.Builder().setRotationDegrees(-s.rotate.toFloat()).build() else null,
                Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT), Moved(null, moves),
            )
            placed -> listOf(Moved(turned(), moves))
            // seedhi clip khiske to khali jagah me kaala nahi, background
            back != null && moving -> listOf(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP), CanvasFrame(Moved(null, moves), back))
            else -> listOf(Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP), Moved(null, moves))
        }
        val fade = object : RgbMatrix {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val a = poseAt((presentationTimeUs - first).coerceAtLeast(0) / 1e6).alpha
                return floatArrayOf(a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, 1f)
            }
        }
        // Curves / Wheels kaale ko bhi utha sakte hain: rang pehle, taaki khali kinare aur kata hissa kaala hi rahe
        val graded = if (s.grade.isEmpty()) emptyList() else listOfNotNull(tint(s), gradeLut(s.grade))
        // collage ka khaana / chhoti clip: animation usi ke andar, poore frame par nahi (preview jaisa)
        val shape by lazy { if (s.crop == null && s.place.isEmpty() && s.zoom >= 1) null else sourceShape(c) }
        val still = org.droidhubworld.timeline.model.Clip(rotate = s.rotate, zoom = s.zoom, panX = s.panX, panY = s.panY, crop = s.crop, place = s.place); val stops = Keys.parse(s.keys)
        fun room(local: Double) = org.droidhubworld.timeline.model.Framing.box(still, shape, w.toFloat(), h.toFloat(), Keys.value(stops, local))
        val video = listOf(
            *listOfNotNull(if (c.isImage) null else org.droidhubworld.timeline.model.MotionBlur.of(s.adjust)?.let(::MotionBlurEffect)).toTypedArray(),
            *listOfNotNull(ChromaKey.parse(s.chroma)?.let(::ChromaEffect)).toTypedArray(),   // asli rang par, sabse pehle
            *graded.toTypedArray(),
            *listOfNotNull(if (Cutout.on(s.chroma)) MatteEffect(Cutout.source(c.file.path, s.chroma)) { local -> c.source(local, s.duration) } else null,
                Fx.body(s.motion).takeIf { it > 0 }?.let { kind -> bodyExport(kind, s.strength.toFloat(), Cutout.source(c.file.path, s.chroma)) { local -> c.source(local, s.duration) } }).toTypedArray(),
            *listOfNotNull(Mask.parse(s.mask)?.let { rest -> ShapeEffect { t -> MaskKeys.at(s.mask, t) ?: rest } }).toTypedArray(),   // cut out ki tarah, asli tasveer par
            *framed.toTypedArray(),
            *listOfNotNull(if (dim < 1f) colors(floatArrayOf(dim, 0f, 0f, 0f, dim, 0f, 0f, 0f, dim)) else null).toTypedArray(),
            *listOfNotNull(
                if (graded.isEmpty()) tint(s) else null,
            ).toTypedArray(),
            *(if (moving) arrayOf(fade) else emptyArray()),
            *(if (s.animIn in Reveal.IDS || s.animOut in Reveal.IDS) arrayOf(ShapeEffect({ now, _, _ -> revealBitmap(now) }, { t -> Reveal.at(s.animIn, s.animOut, t, s.duration, s.animSeconds) }, back?.let { b -> { backdrop(b, w, h, s, c) } })) else emptyArray()),
            *listOfNotNull(
                // LUT aur effects se pehle, taaki dono taraf ke ruke frame par bhi wahi lage
                before?.takeIf { JoinPro.of(s.transition)?.plain == false }?.let { (prev, clip) ->
                    val length = Transitions.seconds(s.transition, s.transitionSeconds, minOf(s.duration, prev.duration), s.transitionAt); val (done, rest) = Transitions.sides(s.transitionAt, length)
                    if (rest > 0) VeilEffect(s.transition, s.ease, false, { t -> (done + t) / length }) { still(w, h, prev, clip, end = true) } else null
                },
                before?.takeIf { JoinPro.of(s.transition)?.plain != false }?.let { transitionOverlay(w, h, s, it.first, it.second) }?.let { BlendEffect(it, "") },
                after?.let { (next, clip) ->
                    val length = Transitions.seconds(next.transition, next.transitionSeconds, minOf(next.duration, s.duration), next.transitionAt)
                    val lead = Transitions.sides(next.transitionAt, length).first
                    if (lead > 0 && JoinPro.of(next.transition)?.plain == false) VeilEffect(next.transition, next.ease, true, { t -> (lead - (s.duration - t)) / length }) { still(w, h, next, clip, end = false) }
                    else if (lead > 0) JoinEffect(next.transition, next.ease, s.duration, length, lead) { still(w, h, next, clip, end = false) } else null
                },
            ).toTypedArray(),
            *joinFx(s, before?.first, after?.first).toTypedArray(),   // dhundhla transition, dono taraf
            *listOfNotNull(Hsl.lut(s.adjust)?.let(::cube), if (s.lut.isEmpty()) null else cubeLut(s.lut), detail(s.adjust)).toTypedArray(),
            *listOfNotNull(PixelEffect.of(s.motion, s.strength, s.duration, ::room)).toTypedArray(),   // pixel effect (blur, fisheye, VHS...)
// aane aur jaane ki animation alag shader ki ho sakti hai: har shader ka apna kadam
            *listOf(s.animIn, s.animOut).filter { it in ShaderAnim.IDS }.map { fxGroup(ShaderAnim.kind(it)) }.distinct().map { group ->
                PixelEffect(group, back?.let { b -> { backdrop(b, w, h, s, c) } }) { _, local -> ShaderAnim.at(s.animIn, s.animOut, local, s.duration, s.animSeconds)?.takeIf { fxGroup(it.kind) == group }?.within(room(local)) } }.toTypedArray(),
            *PixelEffect.track(spec.fx, all = false, from, s.duration).toTypedArray(),   // Effects ki patti: sirf main video
            *written(top = false).toTypedArray(),
            // overlay tasveer video ke effects ke baad, text unke bhi upar
            *pictureEffects(spec, from, s.duration, sheets).toTypedArray(),
            *written(top = true).toTypedArray(),
            *PixelEffect.track(spec.fx, all = true, from, s.duration).toTypedArray(),   // ... sab layer par
            *listOfNotNull(captionOverlay(spec, from, s.duration)?.let { BlendEffect(it, "") }).toTypedArray(),
        )
        val gain = s.volume * if (quiet) .35 else 1.0
        val audio = if (gain != 1.0 || s.fadeIn > 0 || s.fadeOut > 0 || s.sound.isNotEmpty()) listOf<AudioProcessor>(GainProcessor(gain, s.fadeIn, s.fadeOut, s.duration, sound = s.sound)) else emptyList()
        val b = EditedMediaItem.Builder(media.build()).setEffects(Effects(audio, video))
        if (c.isImage) b.setFrameRate(30).setDurationUs(durUs.toLong())
        else if (SpeedCurve.exists(c.curve)) b.setSpeed(pitched(curveSpeed(c.curve, s.duration * c.speed), s.sound))
        else if (c.speed != 1.0) b.setSpeed(pitched(object : SpeedProvider {
            override fun getSpeed(timeUs: Long) = c.speed.toFloat()
            override fun getNextSpeedChangeTimeUs(timeUs: Long) = C.TIME_UNSET
        }, s.sound))
        return b.build()
    }

    /** Video ke (bina speed wale) samay ke hisaab se har tukde ki speed. */
    /** Tez / dheemi clip me aawaz ka sur wahi rahe, `tape` ho to speed ke saath badle (preview aur desktop jaisa). */
    private fun pitched(speed: SpeedProvider, sound: String) = androidx.media3.common.SpeedParameters(speed, !SoundTune.parse(sound).tape)

    private fun curveSpeed(curve: String, span: Double) = object : SpeedProvider {
        private val speeds = SpeedCurve.speeds(curve)
        private val partUs = maxOf(1L, (span * 1_000_000 / speeds.size).toLong())
        private fun part(timeUs: Long) = (maxOf(0L, timeUs) / partUs).toInt().coerceAtMost(speeds.lastIndex)
        override fun getSpeed(timeUs: Long) = speeds[part(timeUs)].toFloat()
        override fun getNextSpeedChangeTimeUs(timeUs: Long) = part(timeUs).let { if (it == speeds.lastIndex) C.TIME_UNSET else (it + 1) * partUs }
    }

    /** Curves aur Wheels: har channel ki apni table, isliye chhota ghan kaafi hai. */
    private fun gradeLut(grade: String): SingleColorLut {
        val n = 33
        val (r, g, b) = Grade.parse(grade).table(n)
        fun v(t: FloatArray, i: Int) = (t[i] * 255 + .5f).toInt()
        return SingleColorLut.createFromCube(Array(n) { x -> Array(n) { y -> IntArray(n) { z -> Color.rgb(v(r, x), v(g, y), v(b, z)) } } })
    }

    /** `.cube` file; kharab / gayab ho to kuchh nahi (preview bhi yahi karta hai). */
    private fun cubeLut(lut: String): SingleColorLut? {
        val it = runCatching { Lut.parse(File(Lut.path(lut)).readText()) }.getOrNull()?.mixed(Lut.amount(lut)) ?: return null
        return cube(it)
    }
    private fun cube(it: Lut): SingleColorLut {
        val n = it.size
        fun v(r: Int, g: Int, b: Int, k: Int) = (it.table[(b * n * n + g * n + r) * 3 + k] * 255 + .5f).toInt()
        return SingleColorLut.createFromCube(Array(n) { r -> Array(n) { g -> IntArray(n) { b -> Color.rgb(v(r, g, b, 0), v(r, g, b, 1), v(r, g, b, 2)) } } })
    }

    private fun detail(adjust: Map<String, Double>) = if (DetailEffect.needed(adjust)) DetailEffect(adjust) else null

    /** Overlay patti ke kram me: lagataar seedhi wali ek parde par, `Blend` wali har ek alag (apne neeche ke sab se milti hai). */
    private fun pictureEffects(spec: ReelSpec, from: Double, duration: Double, sheets: Map<String, Bitmap>): List<Effect> {
        val levels = FxTrack.levels(spec.fx); val out = ArrayList<Effect>()
        // `levels` ki har seema par: us se neeche ke sab par effect, phir uske upar wali overlay (preview jaisa)
        for (at in 0..levels.size) {
            if (at > 0) out += PixelEffect.track(spec.fx, all = false, from, duration, levels[at - 1])
            val groups = mutableListOf<MutableList<SpecPicture>>()
            for (o in spec.overlays) if (levels.count { it <= o.lane } == at) { if (o.blend.isEmpty() && groups.lastOrNull()?.last()?.blend == "") groups.last() += o else groups += mutableListOf(o) }
            groups.mapNotNullTo(out) { group -> pictureOverlay(spec, group, from, duration, sheets)?.let { BlendEffect(it, group[0].blend) } }
        }
        return out
    }

    /** Is scene ke samay me aane wali overlay tasveerein. */
    private fun pictureOverlay(spec: ReelSpec, overlays: List<SpecPicture>, from: Double, duration: Double, sheets: Map<String, Bitmap>): BitmapOverlay? {
        val w = spec.width; val h = spec.height
        val here = overlays.filter { it.start < from + duration && it.start + it.duration > from }
            .mapNotNull { o ->
                if (Overlay(o.image).isVideo) VideoFrames.open(File(o.image), maxOf(w, h), widest(o, w))?.let { Picked(o, null, it) }
                else (sheets[o.image] ?: loadPicture(File(o.image)))?.let { still -> Picked(o, ChromaKey.parse(o.chroma)?.let { keyed(still, it) } ?: if (Cutout.on(o.chroma)) cut(still, Cutout.source(o.image, o.chroma), 0.0) else still, null) }
            }
        if (here.isEmpty()) return null
        val canvasBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        val maps = HashMap<String, Bitmap?>()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        return object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            private val baker = AnimBaker(); private val pixels = AnimBaker()   // khulne wali animation; overlay ka apna pixel effect
            private val blurs = HashMap<Int, AnimBaker>(); private val toners = HashMap<Int, Toner>()   // overlay video ka Motion blur; Graphs / pahiye
            private val crisps = HashMap<Int, AnimBaker>(); private val sharpOn = HashMap<Int, Bitmap>()   // Sharpen, Clarity...
            private val people = HashMap<Int, AnimBaker>()   // body effect: har overlay ka apna mask
            private var plain: Bitmap? = null
            private var scratch: Bitmap? = null
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val t = from + (presentationTimeUs - first).coerceAtLeast(0) / 1e6
                canvasBitmap.eraseColor(Color.TRANSPARENT)
                for ((at, one) in here.withIndex()) {
                    val (o, still, video) = one
                    if (t < o.start - 1e-3 || t >= o.start + o.duration - 1e-3) continue
                    val raw = still ?: video?.at(sourceSecond(o, t))?.let { sharp -> org.droidhubworld.timeline.model.MotionBlur.of(o.adjust)?.let { b -> blurs.getOrPut(at) { AnimBaker() }.smear(sharp, b, video.at, presentationTimeUs) } ?: sharp }?.let { frame -> ChromaKey.parse(o.chroma)?.let { keyed(frame, it) } ?: if (Cutout.on(o.chroma)) cut(frame, Cutout.source(o.image, o.chroma), sourceSecond(o, t)) else frame } ?: continue
                    // sticker ki sheet: har khaane par wahi mask
                    val picture = MaskKeys.at(o.mask, t - o.start)?.let { shaped(raw, it, if (Stickers.isSticker(o.image)) Stickers.COLUMNS else 1) } ?: raw
                    // crop + Effects (preview wala hi ganit)
                    val window = Overlay(o.image, o.start, o.duration, zoom = o.zoom, panX = o.panX, panY = o.panY, motion = o.motion, crop = o.crop, strength = o.strength).window(t)
                    val cut = o.crop ?: CropRect()
                    val pose = Keys.pose(o.animIn, o.animOut, o.keys, t - o.start, o.duration, animSeconds = o.animSeconds)
                    val width = o.width * w * pose.scale
                    val height = width * (picture.height * cut.h).toFloat() / (picture.width * cut.w).toFloat()
                    val left = o.x * w - width / 2 + pose.dx * w; val top = o.y * h - height / 2 + pose.dy * h
                    // sticker: sheet ka is pal wala dabba (anupaat sheet jaisa hi); phir crop wala hissa
                    val sticker = Stickers.isSticker(o.image)
                    val fw = if (sticker) picture.width / Stickers.COLUMNS else picture.width
                    val fh = if (sticker) picture.height / Stickers.COLUMNS else picture.height
                    val n = if (sticker) Stickers.frameAt(t - o.start) else 0
                    val cw = (fw * window.w).toInt().coerceAtLeast(1); val ch = (fh * window.h).toInt().coerceAtLeast(1)
                    val x = n % Stickers.COLUMNS * fw + (fw * window.x).toInt()
                    val y = n / Stickers.COLUMNS * fh + (fh * window.y).toInt()
                    paint.alpha = (o.opacity * pose.alpha * 255).toInt()
                    paint.colorFilter = Fx.color(Filters.look(o.filter, o.adjust), o.motion, t - o.start, o.strength)?.let { m ->
                        ColorMatrixColorFilter(floatArrayOf(m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f))
                    }
                    var art = picture; var area = Rect(x, y, x + cw, y + ch)
                    if (o.grade.isNotEmpty() || Hsl.lut(o.adjust) != null) {   // rang ke matrix ke baad, effect aur mask ke kinaron se pehle
                        art = toners.getOrPut(at) { Toner(o.grade, o.adjust) }.tone(art, area, paint, if (still != null && !sticker && o.motion.isEmpty()) picture to Rect(area) else null)
                        area = Rect(0, 0, art.width, art.height); paint.colorFilter = null
                    }
                    val sharp = org.droidhubworld.timeline.model.Adjust.overDetail(o.adjust)
                    if (sharp.isNotEmpty() && width >= 2 && height >= 2) {   // dikhne wale naap par: phailav preview jaisa rahe
                        val bw = width.roundToInt().coerceAtMost(2 * w); val bh = height.roundToInt().coerceAtMost(2 * h); val key = if (still != null && !sticker) listOf(picture, Rect(area), bw, bh, o.adjust, o.filter) else null
                        val flat = sharpOn[at]?.takeIf { it.width == bw && it.height == bh } ?: Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also { sharpOn.put(at, it)?.recycle() }
                        flat.eraseColor(Color.TRANSPARENT); val faded = paint.alpha; paint.alpha = 255
                        Canvas(flat).drawBitmap(art, area, RectF(0f, 0f, bw.toFloat(), bh.toFloat()), paint); paint.alpha = faded
                        art = crisps.getOrPut(at) { AnimBaker() }.detail(flat, sharp, minOf(w, h) / 1080f, key); area = Rect(0, 0, bw, bh); paint.colorFilter = null
                    }
                    val body = org.droidhubworld.timeline.model.Effects.body(o.motion)
                    val lit = org.droidhubworld.timeline.model.FxPass.on(o.motion, t - o.start, o.duration, o.strength, clear = true)
                    if ((lit != null || body > 0 && !sticker && !Drawing.isDrawing(o.image)) && width >= 2 && height >= 2) {   // dikhne wala hissa apne naap par, shader se (body = insaan ke mask wala)
                        val bw = width.roundToInt().coerceAtMost(2 * w); val bh = height.roundToInt().coerceAtMost(2 * h)
                        val flat = plain?.takeIf { it.width == bw && it.height == bh } ?: Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also { plain?.recycle(); plain = it }
                        flat.eraseColor(Color.TRANSPARENT); val faded = paint.alpha; paint.alpha = 255
                        Canvas(flat).drawBitmap(art, area, RectF(0f, 0f, bw.toFloat(), bh.toFloat()), paint); paint.alpha = faded
                        if (lit != null) { art = pixels.bake(flat, lit); area = Rect(0, 0, bw, bh); paint.colorFilter = null }
                        else { val source = Cutout.source(o.image, if (Cutout.on(o.chroma)) Cutout.base(o.chroma) else Cutout.MODE)
                        people.getOrPut(at) { AnimBaker() }.body(flat, body, (t - o.start).coerceAtLeast(0.0).toFloat(), o.strength.toFloat(), source, Cutout.file(source, if (video == null) 0.0 else sourceSecond(o, t)), window)
                            ?.let { art = it; area = Rect(0, 0, bw, bh); paint.colorFilter = null } }
                    }
                    canvas.save()
                    val set = Place.parse(o.place)
                    val cx = (left + width / 2).toFloat(); val cy = (top + height / 2).toFloat()
                    canvas.rotate(pose.turn + set.turn.toFloat(), cx, cy)
                    if (set.flipX || set.flipY) canvas.scale(if (set.flipX) -1f else 1f, if (set.flipY) -1f else 1f, cx, cy)
                    val box = RectF(left, top, left + width, top + height)
                    val steps = if (Drawing.isDrawing(o.image)) Drawing.at(o.animIn, o.animOut, t - o.start, o.duration, o.animSeconds) else emptyList()
                    val order = if (steps.isEmpty()) null else maps.getOrPut(o.image) { loadPicture(File(Drawing.map(o.image))) }
                    if (order != null) {   // haath se bani: jis kram me bani usi me (preview ka `orderMask`)
                        val whole = canvas.saveLayerAlpha(box, paint.alpha); paint.alpha = 255
                        canvas.drawBitmap(art, area, box, paint)
                        val inside = Drawing.isInside(o.image)
                        for (step in steps) canvas.drawBitmap(order, null, box, Paint(Paint.FILTER_BITMAP_FLAG).apply {
                            colorFilter = ColorMatrixColorFilter(floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, if (inside) -step.slope else step.slope, 0f, 0f, 0f, (if (inside) 1 - step.base else step.base) * 255))
                            if (!inside) xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                        })
                        canvas.restoreToCount(whole); canvas.restore()
                        continue
                    }
                    val shader = ShaderAnim.at(o.animIn, o.animOut, t - o.start, o.duration, o.animSeconds)
                    if (shader != null && width >= 2 && height >= 2) {   // tasveer apne dikhne wale naap par, shader se guzar kar, phir apni jagah
                        val bw = width.roundToInt().coerceAtMost(2 * w); val bh = height.roundToInt().coerceAtMost(2 * h)
                        val small = scratch?.takeIf { it.width == bw && it.height == bh } ?: Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also { scratch?.recycle(); scratch = it }
                        small.eraseColor(Color.TRANSPARENT); val faded = paint.alpha; paint.alpha = 255
                        Canvas(small).drawBitmap(art, area, RectF(0f, 0f, bw.toFloat(), bh.toFloat()), paint)
                        canvas.drawBitmap(baker.bake(small, shader), null, box, Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = faded }); canvas.restore()
                        continue
                    }
                    val open = Reveal.at(o.animIn, o.animOut, t - o.start, o.duration, o.animSeconds)
                    val layer = if (open.isEmpty()) -1 else canvas.saveLayer(box, null)
                    canvas.drawBitmap(art, area, box, paint)
                    if (layer >= 0) { revealBitmap(open).let { m -> canvas.drawBitmap(m, null, box, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }); m.recycle() }; canvas.restoreToCount(layer) }
                    canvas.restore()
                }
                return canvasBitmap
            }
            override fun release() { super.release(); here.forEach { it.video?.close() }; baker.release(); pixels.release(); people.values.forEach { it.release() }; blurs.values.forEach { it.release() }; toners.values.forEach { it.release() }; plain?.recycle(); plain = null; scratch?.recycle(); scratch = null }
        }
    }

    /** Overlay ki tasveer ka rang kaat kar (preview wala hi sutra). */
    private fun keyed(source: Bitmap, key: ChromaKey): Bitmap {
        val w = source.width; val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) pixels[i] = key.apply(pixels[i])
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private val shapes = HashMap<String, Bitmap>()

    /** `Reveal` ka is pal wala mask. */
    @Suppress("UNCHECKED_CAST")
    private fun revealBitmap(now: Any): Bitmap = Reveal.alphas(now as List<Pair<String, Float>>).let { a ->
        Bitmap.createBitmap(IntArray(a.size) { (a[it] shl 24) or 0xFFFFFF }, Reveal.SIDE, Reveal.SIDE, Bitmap.Config.ARGB_8888) }

    /** `Transitions.BLUR`: aati clip ke shuru aur jaati clip ke ant me poori tasveer par asar; koi na ho to null. */
    private fun joinFx(s: SpecScene, before: SpecScene?, after: SpecScene?): List<PixelEffect> {
        /** `next` ka transition; `at` = is clip ka second -> kitna guzra. */
        fun side(next: SpecScene, other: SpecScene, opening: Boolean): PixelEffect? {
            val length = Transitions.seconds(next.transition, next.transitionSeconds, minOf(next.duration, other.duration), next.transitionAt); val lead = Transitions.sides(next.transitionAt, length).first
            val still = Transitions.fx(next.transition, 0f) ?: Transitions.fx(next.transition, .5f) ?: return null   // is transition me kuchh nahi
            if (length <= 0 || (if (opening) length - lead else lead) <= 0) return null
            val rest = org.droidhubworld.timeline.model.FxPass(still.kind, 0f, if (next.transition.startsWith("j_")) 0f else still.mix, still.more)
            return PixelEffect(org.droidhubworld.timeline.preview.fxGroup(still.kind)) { _, t ->
                val p = if (opening) (lead + t) / length else (lead - (s.duration - t)) / length
                (if (if (opening) t < length - lead else t > s.duration - lead) Transitions.fx(next.transition, p.toFloat(), next.ease) else null) ?: rest.takeIf { next.transition.startsWith("j_") }
            }
        }
        return listOfNotNull(before?.let { side(s, it, true) }, after?.let { side(it, s, false) })
    }

    /** Canvas ka background akela (clip ke bina): khulne wali animation me jahan clip abhi nahi. Dhundhla ho to clip ka hi pehla frame dhundhla, preview jaisa. */
    private fun backdrop(back: org.droidhubworld.timeline.model.CanvasBack, w: Int, h: Int, s: SpecScene, c: SceneClip): Bitmap? {
        fun cover(from: Bitmap, ww: Int, hh: Int, dim: Float = 1f) = Bitmap.createBitmap(ww, hh, Bitmap.Config.ARGB_8888).also { out ->
            val k = maxOf(ww / from.width.toFloat(), hh / from.height.toFloat()); val fw = from.width * k; val fh = from.height * k
            Canvas(out).apply { drawColor(Color.BLACK); drawBitmap(from, null, RectF((ww - fw) / 2, (hh - fh) / 2, (ww + fw) / 2, (hh + fh) / 2), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (dim * 255).toInt() }) } }
        back.color?.let { hex -> return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.parseColor(hex)) } }
        back.image?.let { f -> return loadPicture(File(f))?.let { cover(it, w / 2, h / 2) } }
        if (back.blur == null) return null
        // aadha-aadha karke chhota, phir dugna-dugna karke bada: ek chhalaang me karne par chaukor dabbe dikhte the
        val small = maxOf(4, (w / (4 + 40 * back.amount)).toInt())
        var now = still(w, h, s.copy(motion = "none", animIn = "", animOut = "", keys = ""), c, end = false) ?: return null
        fun to(ww: Int, dim: Float = 1f) { val old = now; now = cover(old, ww, maxOf(1, ww * h / w), dim); old.recycle() }
        while (now.width / 2 > small) to(now.width / 2)
        to(small, .85f)
        while (now.width * 2 < w / 2) to(now.width * 2)
        to(w / 2)
        return now
    }

    /** Apni patti wale text ki tasveer, uske mask aur keyframe ke saath (preview ka `WordPose`). */
    private fun Canvas.written(card: Bitmap, word: SpecWord, at: Double) {
        if (word.keys.isEmpty() && word.mask.isEmpty()) return drawBitmap(card, 0f, 0f, null)
        val w = card.width.toFloat(); val h = card.height.toFloat(); val k = Keys.value(Keys.parse(word.keys), at)
        val x = (word.pivot.first * w).toFloat(); val y = (word.pivot.second * h).toFloat()
        val all = save()
        translate((k.x * w).toFloat(), (k.y * h).toFloat()); rotate(k.turn.toFloat(), x, y); scale(k.scale.toFloat(), k.scale.toFloat(), x, y)
        val mask = org.droidhubworld.timeline.model.MaskKeys.at(word.mask, at) ?: Mask.parse(word.mask)
        if (mask == null) drawBitmap(card, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (k.alpha.coerceIn(0.0, 1.0) * 255).roundToInt() })
        else {
            saveLayerAlpha(null, (k.alpha.coerceIn(0.0, 1.0) * 255).roundToInt()); drawBitmap(card, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            val (sw, sh) = shapeSize(card.width, card.height); if (shapes.size > 24) { shapes.values.forEach { it.recycle() }; shapes.clear() }
            val shape = shapes.getOrPut("${mask.write()}:$sw:$sh") { shapeBitmap(mask, sw, sh) }
            saveLayer(null, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }); if (mask.reverse) drawColor(Color.WHITE)
            val box = RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
            drawBitmap(shape, null, box, Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) })
        }
        restoreToCount(all)
    }

    /** Mask ke aakar ke bahar paardarshi. */
    private fun shaped(frame: Bitmap, mask: Mask, tiles: Int = 1): Bitmap {
        val (w, h) = shapeSize(frame.width / tiles, frame.height / tiles)
        if (shapes.size > 24) { shapes.values.forEach { it.recycle() }; shapes.clear() }   // keyframe wale mask me har frame ka alag aakar
        val shape = shapes.getOrPut("${mask.write()}:$w:$h") { shapeBitmap(mask, w, h) }
        val out = frame.copy(Bitmap.Config.ARGB_8888, true).apply { setHasAlpha(true) }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }; val a = out.width / tiles; val b = out.height / tiles
        for (i in 0 until tiles * tiles) { val x = i % tiles * a; val y = i / tiles * b; Canvas(out).apply { clipRect(x, y, x + a, y + b); drawBitmap(shape, null, Rect(x, y, x + a, y + b), paint) } }
        return out
    }

    private var lastMatte: Pair<String, Bitmap>? = null   // mask 8 fps par badalta hai, frame 30 par

    private val near = object : LinkedHashMap<String, Bitmap?>() { override fun removeEldestEntry(e: Map.Entry<String, Bitmap?>) = size > 6 }
    private val flows = object : LinkedHashMap<String, org.droidhubworld.timeline.model.Blueprint.Shift?>() { override fun removeEldestEntry(e: Map.Entry<String, org.droidhubworld.timeline.model.Blueprint.Shift?>) = size > 6 }
    /** Is pal ka mask, do bane mask ke beech ki chaal se (`MatteFlow`, preview jaisa); lakeer, tasveer ya bharose ka na ho to null. */
    private fun between(source: String, seconds: Double): Bitmap? {
        if (Cutout.stroke(source) != null || Cutout.isPhoto(source)) return null
        val (i, j, f) = org.droidhubworld.timeline.model.MatteFlow.at(seconds); val folder = Cutout.folder(source)
        fun load(k: Int) = "$folder/${Cutout.name(k)}".let { path -> near.getOrPut(path) { matteBitmap(source, path) } }
        val a = load(i) ?: return null; val b = load(j) ?: return null
        fun small(x: Bitmap) = org.droidhubworld.timeline.model.MatteFlow.small { u, v -> x.getPixel(u * x.width / org.droidhubworld.timeline.model.Blueprint.W, v * x.height / org.droidhubworld.timeline.model.Blueprint.H) ushr 24 }
        val m = flows.getOrPut("$folder|$i") { org.droidhubworld.timeline.model.MatteFlow.move(small(a), small(b)) } ?: return null
        val (la, lb) = org.droidhubworld.timeline.model.MatteFlow.lay(m, f); val out = Bitmap.createBitmap(a.width, a.height, Bitmap.Config.ARGB_8888); val c = Canvas(out)
        fun put(l: org.droidhubworld.timeline.model.MatteFlow.Lay) = android.graphics.RectF((a.width * (.5 - .5 * l.size + l.x)).toFloat(), (a.height * (.5 - .5 * l.size + l.y)).toFloat(), (a.width * (.5 + .5 * l.size + l.x)).toFloat(), (a.height * (.5 + .5 * l.size + l.y)).toFloat())
        c.drawBitmap(a, null, put(la), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = Math.round((1 - f) * 255).toInt() }); c.drawBitmap(b, null, put(lb), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = Math.round(f * 255).toInt(); xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) })
        return out
    }

    /** Cut out: mask ke bahar paardarshi; lakeer ho to uske saath (preview ka `cutImage`). */
    private fun cut(frame: Bitmap, source: String, seconds: Double): Bitmap {
        val file = Cutout.file(source, seconds); val key = "$source|$file"
        val mask = between(source, seconds) ?: lastMatte?.takeIf { it.first == key }?.second ?: matteBitmap(source, file)?.also { lastMatte = key to it } ?: return frame
        val all = Rect(0, 0, frame.width, frame.height)
        fun inside() = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        val out = frame.copy(Bitmap.Config.ARGB_8888, true).apply { setHasAlpha(true) }
        val ink = Cutout.stroke(source)?.rgb
        if (ink != null) {   // tasveer ka utna hissa jitna lakeer nahi, neeche lakeer ka rang
            Canvas(out).drawBitmap(mask, null, all, inside().apply { colorFilter = ColorMatrixColorFilter(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 0f, 0f)) })
            Canvas(out).drawColor(ink or (0xFF shl 24), PorterDuff.Mode.DST_OVER)
        }
        Canvas(out).drawBitmap(mask, null, all, inside())
        return out
    }

    /**
     * Video overlay ka poora frame zyada se zyada kitne pixel chauda chahiye (animation / keyframe / crop / zoom me
     * sabse bade pal par). Isse bada frame padhna sirf samay kharab karta hai.
     */
    private fun widest(o: SpecPicture, w: Int): Int {
        val look = Overlay(o.image, o.start, o.duration, zoom = o.zoom, panX = o.panX, panY = o.panY, motion = o.motion, crop = o.crop, strength = o.strength)
        return (0..(o.duration * 30).toInt()).maxOf { k ->
            val t = o.start + k / 30.0
            val scale = Keys.pose(o.animIn, o.animOut, o.keys, k / 30.0, o.duration, animSeconds = o.animSeconds).scale
            kotlin.math.ceil(o.width * w * scale / look.window(t).w).toInt()
        }.coerceAtLeast(2)
    }

    /** Video overlay: samay `t` par file ka kaun sa second. */
    private fun sourceSecond(o: SpecPicture, t: Double) = o.from + if (o.curve.isEmpty()) (t - o.start) * o.speed
        else SpeedCurve.source(o.curve, (t - o.start) / o.duration) * o.duration * o.speed

    private data class Picked(val overlay: SpecPicture, val still: Bitmap?, val video: VideoFrames?)

    private fun captionOverlay(spec: ReelSpec, from: Double, duration: Double): BitmapOverlay? {
        if (spec.captionStyle.isEmpty() || spec.captions.none { it.start < from + duration && it.end > from }) return null
        val style = Captions.style(spec.captionStyle)
        val painter = CaptionPainter(spec.width, spec.height, style)
        val canvasBitmap = Bitmap.createBitmap(spec.width, spec.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        return object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                canvasBitmap.eraseColor(Color.TRANSPARENT)
                Captions.frame(spec.captions, style, from + (presentationTimeUs - first).coerceAtLeast(0) / 1e6)?.let { painter.draw(canvas, it) }
                return canvasBitmap
            }
        }
    }

    /** Source ki dikhne wali chaudai / unchai (ghumav lagakar); na pata chale to null. */
    private fun sourceShape(c: SceneClip): Float? = runCatching {
        if (c.isImage) loadPicture(c.file, 200)?.let { b -> (b.width.toFloat() / b.height).also { b.recycle() } }
        else MediaMetadataRetriever().run { try { setDataSource(c.file.path)
            fun n(k: Int) = extractMetadata(k)?.toIntOrNull() ?: 0
            val a = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH); val b = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            if (a <= 0 || b <= 0) null else if (n(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0) b / a.toFloat() else a / b.toFloat() } finally { release() } }
    }.getOrNull()

    private fun transitionOverlay(w: Int, h: Int, s: SpecScene, prev: SpecScene, clip: SceneClip): BitmapOverlay? {
        val length = Transitions.seconds(s.transition, s.transitionSeconds, minOf(s.duration, prev.duration), s.transitionAt)
        val (done, rest) = Transitions.sides(s.transitionAt, length)
        if (rest <= 0.0) return null
        // tasveerein zaroorat par hi: bahut transition hon to saari ek saath memory na bharen
        val old by lazy { still(w, h, prev, clip, end = true) }
        val canvasBitmap by lazy { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
        val canvas by lazy { Canvas(canvasBitmap) }
        val empty = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        return object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val p = ((done + (presentationTimeUs - first).coerceAtLeast(0) / 1e6) / length).toFloat()   // pehla hissa pichhli clip me ho chuka
                val old = if (p < 1f) old else null
                if (old == null) return empty
                canvasBitmap.eraseColor(Color.TRANSPARENT)
                if (p < 1f) {
                    val pose = Transitions.pose(s.transition, p, s.ease)
                    canvas.save()
                    Transitions.regions(pose, w.toFloat(), h.toFloat())?.let { polygons ->
                        // region purane frame ke apne naap me hai, isliye khiskav / zoom ke baad kaatna
                        canvas.translate(w * pose.shiftX, h * pose.shiftY)
                        canvas.clipPath(Path().apply { polygons.forEach { xy -> moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); close() } })
                        canvas.translate(-w * pose.shiftX, -h * pose.shiftY)
                    }
                    canvas.translate(w * pose.shiftX, h * pose.shiftY)
                    canvas.scale(pose.scale, pose.scale, w / 2f, h / 2f)
                    paint.alpha = (pose.alpha.coerceIn(0f, 1f) * 255).toInt()
                    canvas.drawBitmap(old, 0f, 0f, paint)
                    canvas.restore()
                    if (pose.cover > 0f) {
                        val shade = if (pose.white) 255 else 0
                        canvas.drawColor(Color.argb((pose.cover.coerceIn(0f, 1f) * 255).toInt(), shade, shade, shade))
                    }
                }
                return canvasBitmap
            }
        }
    }

    /** Scene ke `local` second par video ka second. */
    private fun SceneClip.source(local: Double, duration: Double) = start + if (curve.isEmpty()) local * speed else SpeedCurve.source(curve, local / duration) * duration * speed

    private fun followPan(s: SpecScene, c: SceneClip, local: Double, shape: Float, w: Int, h: Int) = Follow.pan(Follow.at(s.follow, c.source(local, s.duration)), shape, w.toFloat(), h.toFloat(), s.zoom)

    /** Scene ka pehla ya aakhri (`end`) frame, waise hi kata, zoom, filter aur keyframe laga hua. */
    private fun still(w: Int, h: Int, s: SpecScene, c: SceneClip, end: Boolean): Bitmap? {
        val source = runCatching {
            if (c.isImage) BitmapFactory.decodeFile(c.file.path)
            else MediaMetadataRetriever().run {
                try {
                    setDataSource(c.file.path)
                    getFrameAtTime(((c.start + if (end) s.duration * c.speed - 0.05 else 0.0) * 1_000_000).toLong().coerceAtLeast(0), MediaMetadataRetriever.OPTION_CLOSEST)
                } finally { release() }
            }
        }.getOrNull()?.let { full ->
            val c2 = s.crop ?: return@let full
            val x = (full.width * c2.x).toInt(); val y = (full.height * c2.y).toInt()
            Bitmap.createBitmap(full, x, y, (full.width * c2.w).toInt().coerceIn(1, full.width - x), (full.height * c2.h).toInt().coerceIn(1, full.height - y))
        } ?: return null
        val (z, x, y) = CardAnim.camera(s.motion, if (end) 1f else 0f, if (end) s.duration.toFloat() else 0f, s.strength)
        val pose = Keys.pose("", "", s.keys, if (end) s.duration else 0.0, s.duration)
        val place = Place.parse(s.place)
        val fill = if (s.crop == null) Turned.scale(source.width, source.height, w, h)
        else Framing.fit(w.toFloat(), h.toFloat(), source.width.toFloat() / source.height, s.rotate.toDouble()).second / source.height
        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(fill, fill)
            postScale(if (place.flipX) -1f else 1f, if (place.flipY) -1f else 1f)
            postRotate(place.spin(s.rotate).toFloat())
            postTranslate(w / 2f, h / 2f)
            val crop = s.zoom.toFloat()
            postScale(crop, crop, w / 2f, h / 2f)
            val (px, py) = if (s.follows) followPan(s, c, if (end) s.duration else 0.0, source.width.toFloat() / source.height, w, h) else s.panX to s.panY
            val (dx, dy) = Turned.shift(source.width, source.height, w, h, s.rotate, crop, px.toFloat(), py.toFloat(), place)
            postTranslate(dx, dy)
            postScale(z, z, w / 2f, h / 2f)
            postTranslate((z - 1) * (1 - 2 * x) * w / 2f, (z - 1) * (1 - 2 * y) * h / 2f)
            postScale(pose.scale, pose.scale, w / 2f, h / 2f); postRotate(pose.turn, w / 2f, h / 2f); postTranslate(pose.dx * w, pose.dy * h)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            Fx.color(Filters.look(s.filter, s.adjust), s.motion, if (end) s.duration else 0.0, s.strength)?.let { m ->
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f))
            }
        }
        paint.alpha = (s.opacity * pose.alpha * 255).toInt()
        if (s.grade.isEmpty()) return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).apply { drawColor(Color.BLACK); drawBitmap(source, matrix, paint) } }
        val picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(source, matrix, paint) }
        val (r, g, b) = Grade.parse(s.grade).table(256).map { t -> IntArray(256) { (t[it] * 255 + .5f).toInt() } }
        val row = IntArray(w)
        for (line in 0 until h) {
            picture.getPixels(row, 0, w, 0, line, w, 1)
            for (i in row.indices) row[i].let { p -> if (p ushr 24 != 0) row[i] = Color.argb(p ushr 24, r[p shr 16 and 255], g[p shr 8 and 255], b[p and 255]) }
            picture.setPixels(row, 0, w, 0, line, w, 1)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).apply { drawColor(Color.BLACK); drawBitmap(picture, 0f, 0f, null) } }
    }

    /** Filter + Adjust, aur rang wale Effects (Flashes samay ke saath badalta hai). */
    private fun tint(s: SpecScene): RgbMatrix? {
        val base = Filters.look(s.filter, s.adjust)
        if (s.motion !in Fx.COLOR) return base?.let(::colors)
        return object : RgbMatrix {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val m = Fx.color(base, s.motion, (presentationTimeUs - first).coerceAtLeast(0) / 1e6, s.strength)
                    ?: floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
                return colors(m).getMatrix(presentationTimeUs, useHdr)
            }
        }
    }

    /** 3x3 filter -> Media3 ki 4x4 (column-major) matrix. */
    private fun colors(m: FloatArray) = RgbMatrix { _, _ ->
        floatArrayOf(m[0], m[3], m[6], 0f, m[1], m[4], m[7], 0f, m[2], m[5], m[8], 0f, m.getOrElse(9) { 0f }, m.getOrElse(10) { 0f }, m.getOrElse(11) { 0f }, 1f)
    }

    /** Clip ki aawaz (aur music saath ho to dheemi). */
    private fun volume(gain: Float) = ChannelMixingAudioProcessor().apply {
        for (ch in 1..2) putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(ch, ch).scaleBy(gain))
    }
}

/** Composition ko mp4 me likho (main thread par), progress ke saath; cancel par adhoori file hatti hai. */
internal suspend fun exportComposition(context: Context, composition: Composition, out: File, progress: (Float) -> Unit, settings: org.droidhubworld.timeline.model.ExportSettings? = null) = withContext(Dispatchers.Main) {
    var transformer: Transformer? = null
    try {
        suspendCancellableCoroutine<Unit> { cont ->
            // chuni settings: format + bitrate (na mile to H.264, jo har phone par chalta hai)
            val t = Transformer.Builder(context).setVideoMimeType(if (settings?.codec == "h265") MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264)
                .apply { if (settings != null) setEncoderFactory(ExportFinish.encoders(context, settings)) }.addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (cont.isActive) cont.resume(Unit) }
                override fun onError(composition: Composition, exportResult: ExportResult, e: ExportException) { android.util.Log.e("JugnuExport", "export ruka", e); if (cont.isActive) cont.resumeWithException(e) }
            }).build()
            transformer = t
            t.start(composition, out.path)
            val holder = ProgressHolder(); val h = Handler(Looper.getMainLooper())
            val poll = object : Runnable {
                override fun run() {
                    if (!cont.isActive) return
                    if (t.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) progress(holder.progress / 100f)
                    h.postDelayed(this, 500)
                }
            }
            h.post(poll)
            cont.invokeOnCancellation { h.post { t.cancel() }; h.removeCallbacks(poll) }
        }
    } catch (e: CancellationException) { transformer?.cancel(); out.delete(); throw e }
}
