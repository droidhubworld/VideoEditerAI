package org.droidhubworld.videomaker.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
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
        val items = spec.scenes.indices.map { i ->
            val before = if (i > 0) spec.scenes[i - 1] to clips[i - 1] else null
            item(spec, spec.scenes[i], clips[i], quiet = music != null, before)
        }
        val main = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_VIDEO)).addItems(items).build()
        val sequences = mutableListOf(main)
        if (music != null) sequences += EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
            .addItem(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(music))).setRemoveVideo(true).build())
            .setIsLooping(true).build()
        exportComposition(context, Composition.Builder(sequences).build(), out, progress)
    }

    private fun item(spec: ReelSpec, s: SpecScene, c: SceneClip, quiet: Boolean, before: Pair<SpecScene, SceneClip>?): EditedMediaItem {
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
        val video = listOf(
            Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP), camera,
            *listOfNotNull(
                Filters.matrix(s.filter)?.let(::colors),
                // rang-sudhaar se pehle, taaki pichhle frame par bhi wahi lage
                before?.let { transitionOverlay(w, h, s, it.first, it.second) }?.let { OverlayEffect(ImmutableList.of<TextureOverlay>(it)) },
            ).toTypedArray(),
            Contrast(.08f), HslAdjustment.Builder().adjustSaturation(12f).build(),
            OverlayEffect(ImmutableList.of<TextureOverlay>(text)),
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

    private fun transitionOverlay(w: Int, h: Int, s: SpecScene, prev: SpecScene, clip: SceneClip): BitmapOverlay? {
        val length = if (s.transition in Transitions.IDS && s.transition.isNotEmpty()) minOf(Transitions.SECONDS, s.duration / 2) else 0.0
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
                    canvas.clipRect(0f, 0f, w * pose.visible, h.toFloat())
                    canvas.translate(w * pose.shiftX, 0f)
                    canvas.scale(pose.scale, pose.scale, w / 2f, h / 2f)
                    paint.alpha = (pose.alpha.coerceIn(0f, 1f) * 255).toInt()
                    canvas.drawBitmap(old, 0f, 0f, paint)
                    canvas.restore()
                    if (pose.black > 0f) canvas.drawColor(Color.argb((pose.black.coerceIn(0f, 1f) * 255).toInt(), 0, 0, 0))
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
        }.getOrNull() ?: return null
        val (z, x, y) = CardAnim.camera(s.motion, 1f, s.duration.toFloat())
        val fill = maxOf(w.toFloat() / source.width, h.toFloat() / source.height)
        val matrix = Matrix().apply {
            postScale(fill, fill)
            postTranslate((w - source.width * fill) / 2f, (h - source.height * fill) / 2f)
            postScale(z, z, w / 2f, h / 2f)
            postTranslate((z - 1) * (1 - 2 * x) * w / 2f, (z - 1) * (1 - 2 * y) * h / 2f)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            Filters.matrix(s.filter)?.let { m ->
                colorFilter = ColorMatrixColorFilter(floatArrayOf(
                    m[0], m[1], m[2], 0f, 0f, m[3], m[4], m[5], 0f, 0f, m[6], m[7], m[8], 0f, 0f, 0f, 0f, 0f, 1f, 0f))
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(source, matrix, paint) }
    }

    /** 3x3 filter -> Media3 ki 4x4 (column-major) matrix. */
    private fun colors(m: FloatArray) = RgbMatrix { _, _ ->
        floatArrayOf(m[0], m[3], m[6], 0f, m[1], m[4], m[7], 0f, m[2], m[5], m[8], 0f, 0f, 0f, 0f, 1f)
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
