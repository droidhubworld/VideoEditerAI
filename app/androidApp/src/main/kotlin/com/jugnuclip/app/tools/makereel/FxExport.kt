package com.jugnuclip.app.tools.makereel

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import org.droidhubworld.timeline.model.Effects
import org.droidhubworld.timeline.model.Fx
import org.droidhubworld.timeline.model.FxPass
import org.droidhubworld.timeline.model.FxTrack
import org.droidhubworld.timeline.preview.fxGlsl

private const val FX_VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vUv;
void main() { gl_Position = aFramePosition; vUv = aFramePosition.xy * 0.5 + 0.5; }
"""

/** Pixel effect (blur, fisheye, VHS...): sutra preview wala `FxShader` hi, taaki dono ek jaise dikhein. */
@OptIn(UnstableApi::class)
internal class PixelEffect(private val at: (Long, Double) -> FxPass?) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(FX_VERTEX, fxGlsl())
        private var width = 1
        private var height = 1
        private var first = Long.MIN_VALUE

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth; height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == Long.MIN_VALUE) first = presentationTimeUs
                val pass = at(presentationTimeUs, (presentationTimeUs - first).coerceAtLeast(0) / 1e6) ?: SAME
                val m = pass.more
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setFloatUniform("uKind", pass.kind.toFloat())
                program.setFloatUniform("uMix", pass.mix)
                program.setFloatUniform("uTime", pass.seconds)
                program.setFloatsUniform("uRow0", floatArrayOf(m[0], m[1], m[2])); program.setFloatsUniform("uRow1", floatArrayOf(m[3], m[4], m[5])); program.setFloatsUniform("uRow2", floatArrayOf(m[6], m[7], m[8]))
                program.setFloatsUniform("uAdd", if (pass.kind == FxPass.CAMERA) floatArrayOf(m[0], m[1], m[2]) else floatArrayOf(m[9], m[10], m[11]))
                program.setFloatsUniform("uSize", floatArrayOf(width.toFloat(), height.toFloat()))
                program.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
                program.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GlUtil.checkGlError()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        override fun release() {
            super.release()
            runCatching { program.delete() }
        }
    }

    companion object {
        /** Scene ke effect id se; pixel effect na ho to null. */
        fun of(motion: String, strength: Double): PixelEffect? = Effects.kind(motion).takeIf { it > 0 }?.let { kind -> PixelEffect { us, _ -> FxPass(kind, us / 1_000_000f, strength.toFloat()) } }

        /** Effects ki patti: `from` = is scene ka shuru (timeline ka second); scene ke samay me aane wale, lagne ke kram me. */
        fun track(list: List<Fx>, all: Boolean, from: Double, duration: Double): List<PixelEffect> =
            list.filter { it.all == all && it.id in FxTrack.IDS && it.start < from + duration && it.start + it.duration > from }
                .map { f -> PixelEffect { _, local -> (from + local).let { t -> if (f.shows(t)) FxPass.of(f, t) else null } } }

        /** Kuchh na badalne wala pal. */
        private val SAME = FxPass(FxPass.COLOR, 0f, 1f, floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f))
    }
}
