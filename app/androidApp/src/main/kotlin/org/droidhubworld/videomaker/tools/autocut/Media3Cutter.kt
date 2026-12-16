package org.droidhubworld.videomaker.tools.autocut

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.transformer.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Chune hue tukde (keep) jodkar nayi mp4 banata hai: Media3 Transformer, phone ke hardware encoder se.
 * Har tukda sahi frame par kata jaata hai (keyframe par atakta nahi), isliye chuppi pooree tarah hat jaati hai.
 * Transformer ko Looper wale thread (main) par chalana padta hai.
 */
class Media3Cutter(private val context: Context) : VideoCutter {
    override suspend fun cut(src: File, keep: List<Pair<Double, Double>>, out: File, progress: (Float) -> Unit) {
        require(keep.isNotEmpty()) { "kuch bachta hi nahi" }
        out.delete()
        val items = keep.map { (a, b) ->
            val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs((a * 1000).toLong()).setEndPositionMs((b * 1000).toLong()).build()
            EditedMediaItem.Builder(MediaItem.Builder().setUri(Uri.fromFile(src)).setClippingConfiguration(clip).build())
                .setEffects(Effects(listOf(SegmentFade(b - a)), emptyList()))     // har jod par 0.05s ka fade
                .build()
        }
        val composition = Composition.Builder(EditedMediaItemSequence.Builder(*items.toTypedArray()).build()).build()
        withContext(Dispatchers.Main) {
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
    }
}
