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
import org.droidhubworld.timeline.preview.fxGlsl

private const val FX_VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vUv;
void main() { gl_Position = aFramePosition; vUv = aFramePosition.xy * 0.5 + 0.5; }
"""

/** Pixel effect (blur, fisheye, VHS...): sutra preview wala `FxShader` hi, taaki dono ek jaise dikhein. */
@OptIn(UnstableApi::class)
internal class PixelEffect(private val kind: Int, private val strength: Float) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(FX_VERTEX, fxGlsl())
        private var width = 1
        private var height = 1

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth; height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setFloatUniform("uKind", kind.toFloat())
                program.setFloatUniform("uMix", strength)
                program.setFloatUniform("uTime", presentationTimeUs / 1_000_000f)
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
        fun of(motion: String, strength: Double): PixelEffect? = Effects.kind(motion).takeIf { it > 0 }?.let { PixelEffect(it, strength.toFloat()) }
    }
}
