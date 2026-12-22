package com.jugnuclip.app.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.media3.common.Effect
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.effect.Presentation
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.Effects
import androidx.media3.transformer.VideoEncoderSettings
import com.google.common.collect.ImmutableList
import org.droidhubworld.timeline.model.ExportSettings

/** Export sheet ki chuni settings Media3 par: aakar, frame rate, bitrate, watermark. */
@UnstableApi
internal object ExportFinish {
    fun encoders(context: Context, s: ExportSettings) = DefaultEncoderFactory.Builder(context)
        .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(s.bitrate * 1_000_000).build())
        .setEnableFallback(true).build()

    /** Poori composition ke baad lagne wale effects (aakar badalna, fps ghatana, watermark). */
    fun effects(s: ExportSettings, format: String, baseW: Int, baseH: Int, limiter: Boolean = false): Effects {
        val (w, h) = s.size(format)
        val list = mutableListOf<Effect>()
        if (w != baseW || h != baseH) list += Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT)
        if (s.fps < 30) list += FrameDropEffect.createDefaultFrameDropEffect(s.fps.toFloat())
        if (s.watermark) list += OverlayEffect(ImmutableList.of<TextureOverlay>(BitmapOverlay.createStaticBitmapOverlay(mark(w),
            StaticOverlaySettings.Builder().setOverlayFrameAnchor(1f, -1f).setBackgroundFrameAnchor(.94f, -.96f).build())))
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
