package org.droidhubworld.videomaker.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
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
        val items = spec.scenes.zip(clips).map { (s, c) -> item(spec, s, c, quiet = music != null) }
        val main = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_VIDEO)).addItems(items).build()
        val sequences = mutableListOf(main)
        if (music != null) sequences += EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
            .addItem(EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(music))).setRemoveVideo(true).build())
            .setIsLooping(true).build()
        exportComposition(context, Composition.Builder(sequences).build(), out, progress)
    }

    private fun item(spec: ReelSpec, s: SpecScene, c: SceneClip, quiet: Boolean): EditedMediaItem {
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
            Contrast(.08f), HslAdjustment.Builder().adjustSaturation(12f).build(),
            OverlayEffect(ImmutableList.of<TextureOverlay>(text)),
        )
        val audio = if (quiet) listOf<AudioProcessor>(volume(.35f)) else emptyList()
        val b = EditedMediaItem.Builder(media.build()).setEffects(Effects(audio, video))
        if (c.isImage) b.setFrameRate(30).setDurationUs(durUs.toLong())
        else if (c.speed != 1.0) b.setSpeed(object : SpeedProvider {
            override fun getSpeed(timeUs: Long) = c.speed.toFloat()
            override fun getNextSpeedChangeTimeUs(timeUs: Long) = C.TIME_UNSET
        })
        return b.build()
    }

    /** Music saath ho to video ki apni awaaz dheemi. */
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
