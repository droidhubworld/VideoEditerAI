package com.jugnuclip.app.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.media3.common.Effect
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.Effects
import androidx.media3.transformer.VideoEncoderSettings
import org.droidhubworld.timeline.model.ExportSettings

/** Export sheet ki chuni settings Media3 par: aakar, frame rate, bitrate, watermark. */
@UnstableApi
internal object ExportFinish {
    fun encoders(context: Context, s: ExportSettings) = DefaultEncoderFactory.Builder(context)
        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(s.bitrate * 1_000_000).build())
        .setEnableFallback(true).build()

    /** Poori composition ke baad lagne wale effects (aakar badalna, fps ghatana, watermark). */
    fun effects(s: ExportSettings, format: String, baseW: Int, baseH: Int, limiter: Boolean = false, cover: Bitmap? = null): Effects {
        val (w, h) = s.size(format)
        val list = mutableListOf<Effect>()
        if (w != baseW || h != baseH) list += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT)
        if (s.fps < 30) list += FrameDropEffect.createDefaultFrameDropEffect(s.fps.toFloat())
        if (cover != null) {   // sirf pehle `Covers.SECONDS`: baaki video aur aawaz apni jagah
            val top = Bitmap.createScaledBitmap(cover, w, h, true); val none by lazy { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }
            list += BlendEffect(object : BitmapOverlay() { override fun getBitmap(presentationTimeUs: Long) = if (presentationTimeUs < (org.droidhubworld.timeline.model.Covers.SECONDS * 1_000_000).toLong() - 1000) top else none }, "")
        }
        if (s.watermark) list += BlendEffect(BitmapOverlay.createStaticBitmapOverlay(mark(w).let { m ->   // neeche-daayen kona
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(m, w * .97f - m.width, h * .98f - m.height, null) } }), "")
        return Effects(if (limiter) listOf<AudioProcessor>(org.droidhubworld.timeline.preview.LimiterProcessor()) else emptyList(), list)
    }

    /** Kone ka chhota "JugnuClip" nishan; chaudai = video ka ~22%. */
    private fun mark(width: Int): Bitmap {
        val text = "JugnuClip"
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt(); isFakeBoldText = true; textSize = width * .045f; setShadowLayer(width * .004f, 0f, width * .002f, 0x99000000.toInt())
        }
        val pad = (width * .01f).toInt()
        val bw = paint.measureText(text).toInt() + 2 * pad; val bh = (paint.textSize * 1.4f).toInt() + 2 * pad
        return Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).also { Canvas(it).drawText(text, pad.toFloat(), pad + paint.textSize, paint) }
    }
}
