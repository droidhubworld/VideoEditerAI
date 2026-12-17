package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.Cutout
import android.graphics.BitmapFactory
import org.droidhubworld.timeline.model.ChromaKey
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

private const val VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vUv;
void main() { gl_Position = aFramePosition; vUv = aFramePosition.xy * 0.5 + 0.5; }
"""

// sutra preview (`DetailEffect.android.kt`) aur `Adjust` wala hi
private const val FRAGMENT = """
precision mediump float;
uniform sampler2D uTex;
uniform vec2 uPixel;
uniform float uHighlights, uShadows, uSharpen, uVignette;
varying vec2 vUv;
void main() {
  vec3 x = texture2D(uTex, vUv).rgb;
  if (uSharpen > 0.0) x += uSharpen * 0.6 * (4.0 * x - texture2D(uTex, vUv + vec2(1.5 * uPixel.x, 0.0)).rgb - texture2D(uTex, vUv - vec2(1.5 * uPixel.x, 0.0)).rgb
      - texture2D(uTex, vUv + vec2(0.0, 1.5 * uPixel.y)).rgb - texture2D(uTex, vUv - vec2(0.0, 1.5 * uPixel.y)).rgb);
  x = clamp(x, 0.0, 1.0);
  x += uShadows * 0.6 * x * (1.0 - x) * (1.0 - x) + uHighlights * 0.6 * x * x * (1.0 - x);
  vec2 size = 1.0 / uPixel;
  float r = length((vUv - 0.5) * size) / (length(size) * 0.5);
  x *= 1.0 - uVignette * 0.75 * clamp((r - 0.45) / 0.55, 0.0, 1.0);
  gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0);
}
"""

/** Highlights, shadows, sharpen, vignette: jo color matrix se nahi hote. */
@OptIn(UnstableApi::class)
internal class DetailEffect(private val highlights: Float, private val shadows: Float, private val sharpen: Float, private val vignette: Float) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, FRAGMENT)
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
                program.setFloatsUniform("uPixel", floatArrayOf(1f / width, 1f / height))
                program.setFloatUniform("uHighlights", highlights)
                program.setFloatUniform("uShadows", shadows)
                program.setFloatUniform("uSharpen", sharpen)
                program.setFloatUniform("uVignette", vignette)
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
}

// chroma key: kata hissa kaala (clip ke peechhe kuch nahi); sutra `ChromaKey.alpha` wala
private const val CHROMA = """
precision mediump float;
uniform sampler2D uTex;
uniform vec3 uKey;
uniform float uSim, uBlend, uNeutral;
varying vec2 vUv;
vec2 chroma(vec3 c) { return vec2(dot(c, vec3(-0.148, -0.289, 0.437)), dot(c, vec3(0.437, -0.367, -0.071))); }
void main() {
  vec3 x = texture2D(uTex, vUv).rgb;
  float d;
  if (uNeutral > 0.5) { vec3 n = x - uKey; d = sqrt(dot(n, n) / 3.0); }
  else { vec2 n = chroma(x) - chroma(uKey); d = sqrt(dot(n, n) / 2.0); }
  gl_FragColor = vec4(x * clamp((d - uSim) / uBlend, 0.0, 1.0), 1.0);
}
"""

@OptIn(UnstableApi::class)
internal class ChromaEffect(private val key: ChromaKey) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, CHROMA)

        override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setFloatsUniform("uKey", floatArrayOf(key.r, key.g, key.b))
                program.setFloatUniform("uSim", key.similarity)
                program.setFloatUniform("uBlend", key.blend)
                program.setFloatUniform("uNeutral", if (key.neutral) 1f else 0f)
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
}

// Cut out: is pal ke mask ke bahar kaala (sirf scene clip; overlay `Media3ReelRenderer` me pixel se)
private const val MATTE = """
precision mediump float;
uniform sampler2D uTex;
uniform sampler2D uMatte;
varying vec2 vUv;
void main() { gl_FragColor = vec4(texture2D(uTex, vUv).rgb * texture2D(uMatte, vec2(vUv.x, 1.0 - vUv.y)).a, 1.0); }
"""

/** Mask ka aakar; lambi bhuja 512 tak. */
internal fun shapeSize(width: Int, height: Int): Pair<Int, Int> {
    val k = minOf(1f, 512f / maxOf(width, height))
    return (width * k).toInt().coerceAtLeast(1) to (height * k).toInt().coerceAtLeast(1)
}

internal fun shapeBitmap(mask: Mask, width: Int, height: Int): Bitmap {
    val alpha = mask.alphas(width, height)
    return Bitmap.createBitmap(IntArray(alpha.size) { (alpha[it] shl 24) or 0xFFFFFF }, width, height, Bitmap.Config.ARGB_8888)
}

/** Clip par aakar wala mask (cut out wala hi shader, ek hi tasveer). */
@OptIn(UnstableApi::class)
internal class ShapeEffect(private val mask: Mask) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, MATTE)
        private var texture = 0
        private var width = 1
        private var height = 1

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth; height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (texture == 0) {
                    val (w, h) = shapeSize(width, height)
                    val bitmap = shapeBitmap(mask, w, h)
                    texture = GlUtil.createTexture(bitmap)
                    bitmap.recycle()
                }
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uMatte", texture, 1)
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
            runCatching { if (texture != 0) GlUtil.deleteTexture(texture); program.delete() }
        }
    }
}

/** `source` ke mask; `at` = clip ke andar ke samay par video ka second. */
@OptIn(UnstableApi::class)
internal class MatteEffect(private val source: String, private val at: (Double) -> Double) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, MATTE)
        private var first = Long.MIN_VALUE
        private var loaded = ""
        private var texture = 0

        override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == Long.MIN_VALUE) first = presentationTimeUs
                load(Cutout.file(source, at((presentationTimeUs - first) / 1e6)))
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uMatte", texture, 1)
                program.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
                program.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GlUtil.checkGlError()
            } catch (e: GlUtil.GlException) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        /** Mask na mile to pichhla hi (aakhri pal ek frame aage ho sakta hai). */
        private fun load(file: String) {
            if (file == loaded) return
            val bitmap = BitmapFactory.decodeFile(file) ?: return
            if (texture != 0) GlUtil.deleteTexture(texture)
            texture = GlUtil.createTexture(bitmap)
            bitmap.recycle()
            loaded = file
        }

        override fun release() {
            super.release()
            runCatching { if (texture != 0) GlUtil.deleteTexture(texture); program.delete() }
        }
    }
}
