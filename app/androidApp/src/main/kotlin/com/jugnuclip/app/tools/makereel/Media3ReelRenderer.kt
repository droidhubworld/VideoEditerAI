package com.jugnuclip.app.tools.makereel

import org.droidhubworld.timeline.model.ClipAnim
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Effects
import org.droidhubworld.timeline.model.Captions
import org.droidhubworld.timeline.model.Stickers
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.effect.*
import androidx.media3.transformer.*
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.Transitions
import com.google.common.collect.ImmutableList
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
            item(spec, spec.scenes[i], clips[i], quiet = music != null, before, from = spec.scenes.take(i).sumOf { it.duration }, sheets = sheets)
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
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs((v.from * 1000).toLong()).setEndPositionMs(((v.from + length) * 1000).toLong()).build()).build()
            val said = EditedMediaItem.Builder(media).setRemoveVideo(true).setEffects(Effects(listOf(volume(v.volume.toFloat())), emptyList())).build()
            sequences += EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
                .apply { if (v.start > 0.01) addGap((v.start * 1_000_000).toLong()) }.addItem(said).build()
        }
        exportComposition(context, Composition.Builder(sequences).build(), out, progress)
    }

    private fun item(spec: ReelSpec, s: SpecScene, c: SceneClip, quiet: Boolean, before: Pair<SpecScene, SceneClip>?, from: Double, sheets: Map<String, Bitmap>): EditedMediaItem {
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
                val (z, x, y) = CardAnim.camera(s.motion, (rel / durUs).toFloat().coerceIn(0f, 1f), rel / 1e6f)
                return Matrix().apply { postScale(z, z); postTranslate((z - 1) * (1 - 2 * x), -(z - 1) * (1 - 2 * y)) }
            }
        }
        val card = CardRenderer(w, h, s)
        val text = object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                return card.draw((presentationTimeUs - first).coerceAtLeast(0) / 1e6)
            }
        }
        // crop: poora frame bada karke chuna hissa (preview jaisa ganit)
        val crop = object : MatrixTransformation {
            override fun getMatrix(presentationTimeUs: Long) = Matrix().apply {
                val z = s.zoom.toFloat()
                postScale(z, z); postTranslate((z - 1) * (1 - 2 * s.panX.toFloat()), -(z - 1) * (1 - 2 * s.panY.toFloat()))
            }
        }
        val dim = s.opacity.toFloat()
        val moving = s.animIn.isNotEmpty() || s.animOut.isNotEmpty()
        fun poseAt(seconds: Double) = ClipAnim.pose(s.animIn, s.animOut, seconds, s.duration)
        val slide = object : MatrixTransformation {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long): Matrix {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val p = poseAt((presentationTimeUs - first).coerceAtLeast(0) / 1e6)
                return Matrix().apply { postScale(p.scale, p.scale); postTranslate(2 * p.dx, -2 * p.dy) }
            }
        }
        val fade = object : RgbMatrix {
            private var first = C.TIME_UNSET
            override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val a = poseAt((presentationTimeUs - first).coerceAtLeast(0) / 1e6).alpha
                return floatArrayOf(a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, 1f)
            }
        }
        val video = listOf(
            // ghumav bharne se pehle; Media3 ulti ghadi ginta hai
            *listOfNotNull(if (s.rotate != 0) ScaleAndRotateTransformation.Builder().setRotationDegrees(360f - s.rotate).build() else null).toTypedArray(),
            Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP), camera,
            *listOfNotNull(if (s.zoom != 1.0) crop else null).toTypedArray(),
            *listOfNotNull(if (dim < 1f) colors(floatArrayOf(dim, 0f, 0f, 0f, dim, 0f, 0f, 0f, dim)) else null).toTypedArray(),
            *listOfNotNull(
                Filters.look(s.filter, s.brightness, s.contrast, s.saturation, s.warmth)?.let(::colors),
                // rang-sudhaar se pehle, taaki pichhle frame par bhi wahi lage
                before?.let { transitionOverlay(w, h, s, it.first, it.second) }?.let { OverlayEffect(ImmutableList.of<TextureOverlay>(it)) },
            ).toTypedArray(),
            Contrast(.08f), HslAdjustment.Builder().adjustSaturation(12f).build(),
            // harkat rang ke baad (khali jagah kaali rahe), text se pehle
            *(if (moving) arrayOf(slide, fade) else emptyArray()),
            OverlayEffect(ImmutableList.of<TextureOverlay>(text)),
            // overlay tasveer video ke rang-sudhaar aur text ke baad: sabse upar
            *listOfNotNull(pictureOverlay(spec, from, s.duration, sheets)?.let { OverlayEffect(ImmutableList.of<TextureOverlay>(it)) }).toTypedArray(),
            *listOfNotNull(captionOverlay(spec, from, s.duration)?.let { OverlayEffect(ImmutableList.of<TextureOverlay>(it)) }).toTypedArray(),
        )
        val gain = s.volume.toFloat() * if (quiet) .35f else 1f
        val audio = if (gain != 1f) listOf<AudioProcessor>(volume(gain)) else emptyList()
        val b = EditedMediaItem.Builder(media.build()).setEffects(Effects(audio, video))
        if (c.isImage) b.setFrameRate(30).setDurationUs(durUs.toLong())
        else if (c.speed != 1.0) b.setSpeed(object : SpeedProvider {
            override fun getSpeed(timeUs: Long) = c.speed.toFloat()
            override fun getNextSpeedChangeTimeUs(timeUs: Long) = C.TIME_UNSET
        })
        return b.build()
    }

    /** Is scene ke samay me aane wali overlay tasveerein. */
    private fun pictureOverlay(spec: ReelSpec, from: Double, duration: Double, sheets: Map<String, Bitmap>): BitmapOverlay? {
        val w = spec.width; val h = spec.height
        val here = spec.overlays.filter { it.start < from + duration && it.start + it.duration > from }
            .mapNotNull { o -> (sheets[o.image] ?: loadPicture(File(o.image)))?.let { o to it } }
        if (here.isEmpty()) return null
        val canvasBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        return object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val t = from + (presentationTimeUs - first).coerceAtLeast(0) / 1e6
                canvasBitmap.eraseColor(Color.TRANSPARENT)
                for ((o, picture) in here) {
                    if (t < o.start - 1e-3 || t >= o.start + o.duration - 1e-3) continue
                    val width = o.width * w
                    val height = width * picture.height / picture.width
                    val left = o.x * w - width / 2; val top = o.y * h - height / 2
                    // sticker: sheet ka is pal wala dabba (anupaat sheet jaisa hi)
                    val src = if (!Stickers.isSticker(o.image)) null else Stickers.frameAt(t - o.start).let { n ->
                        val fw = picture.width / Stickers.COLUMNS; val fh = picture.height / Stickers.COLUMNS
                        Rect(n % Stickers.COLUMNS * fw, n / Stickers.COLUMNS * fh, (n % Stickers.COLUMNS + 1) * fw, (n / Stickers.COLUMNS + 1) * fh)
                    }
                    canvas.drawBitmap(picture, src, RectF(left, top, left + width, top + height), paint)
                }
                return canvasBitmap
            }
        }
    }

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

    private fun transitionOverlay(w: Int, h: Int, s: SpecScene, prev: SpecScene, clip: SceneClip): BitmapOverlay? {
        val length = Transitions.seconds(s.transition, s.transitionSeconds, s.duration)
        if (length <= 0.0) return null
        val old = lastFrame(w, h, prev, clip) ?: return null
        val canvasBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        return object : BitmapOverlay() {
            private var first = C.TIME_UNSET
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val p = ((presentationTimeUs - first).coerceAtLeast(0) / 1e6 / length).toFloat()
                canvasBitmap.eraseColor(Color.TRANSPARENT)
                if (p < 1f) {
                    val pose = Transitions.pose(s.transition, p)
                    canvas.save()
                    Transitions.region(pose, w.toFloat(), h.toFloat())?.let { xy ->
                        // region purane frame ke apne naap me hai, isliye khiskav / zoom ke baad kaatna
                        canvas.translate(w * pose.shiftX, h * pose.shiftY)
                        canvas.clipPath(Path().apply { moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); close() })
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

    /** Pichhle scene ka aakhri frame, waise hi kata, zoom aur filter laga hua. */
    private fun lastFrame(w: Int, h: Int, s: SpecScene, c: SceneClip): Bitmap? {
        val source = runCatching {
            if (c.isImage) BitmapFactory.decodeFile(c.file.path)
            else MediaMetadataRetriever().run {
                try {
                    setDataSource(c.file.path)
                    getFrameAtTime(((c.start + s.duration * c.speed - 0.05) * 1_000_000).toLong().coerceAtLeast(0), MediaMetadataRetriever.OPTION_CLOSEST)
                } finally { release() }
            }
        }.getOrNull()?.let { if (s.rotate == 0) it else Bitmap.createBitmap(it, 0, 0, it.width, it.height, Matrix().apply { postRotate(s.rotate.toFloat()) }, true) } ?: return null
        val (z, x, y) = CardAnim.camera(s.motion, 1f, s.duration.toFloat())
        val fill = maxOf(w.toFloat() / source.width, h.toFloat() / source.height)
        val matrix = Matrix().apply {
            postScale(fill, fill)
            postTranslate((w - source.width * fill) / 2f, (h - source.height * fill) / 2f)
            postScale(z, z, w / 2f, h / 2f)
            postTranslate((z - 1) * (1 - 2 * x) * w / 2f, (z - 1) * (1 - 2 * y) * h / 2f)
            val crop = s.zoom.toFloat()
            postScale(crop, crop, w / 2f, h / 2f)
            postTranslate((crop - 1) * (1 - 2 * s.panX.toFloat()) * w / 2f, (crop - 1) * (1 - 2 * s.panY.toFloat()) * h / 2f)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            Filters.look(s.filter, s.brightness, s.contrast, s.saturation, s.warmth)?.let { m ->
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f))
            }
        }
        paint.alpha = (s.opacity * 255).toInt()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).apply { drawColor(Color.BLACK); drawBitmap(source, matrix, paint) } }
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
internal suspend fun exportComposition(context: Context, composition: Composition, out: File, progress: (Float) -> Unit) = withContext(Dispatchers.Main) {
    var transformer: Transformer? = null
    try {
        suspendCancellableCoroutine<Unit> { cont ->
            val t = Transformer.Builder(context).addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (cont.isActive) cont.resume(Unit) }
                override fun onError(composition: Composition, exportResult: ExportResult, e: ExportException) { if (cont.isActive) cont.resumeWithException(e) }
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
