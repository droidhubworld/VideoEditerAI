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
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.GlEffect
import org.droidhubworld.timeline.model.Blend

// `uTop` premultiplied hai aur ulta (bitmap ki pehli kataar upar)
private const val BLEND = """
precision mediump float;
uniform sampler2D uTex;
uniform sampler2D uTop;
uniform int uMode;
varying vec2 vUv;
void main() {
  vec3 d = texture2D(uTex, vUv).rgb;
  vec4 t = texture2D(uTop, vec2(vUv.x, 1.0 - vUv.y));
  vec3 s = t.a > 0.0 ? clamp(t.rgb / t.a, 0.0, 1.0) : vec3(0.0);
  vec3 m = s;
  if (uMode == 1) m = mix(2.0 * d * s, 1.0 - 2.0 * (1.0 - d) * (1.0 - s), step(0.5, d));
  else if (uMode == 2) m = d + s - d * s;
  else if (uMode == 3) m = d * s;
  else if (uMode == 4) m = max(d, s);
  else if (uMode == 5) m = min(d, s);
  else if (uMode == 6) m = mix(2.0 * d * s, 1.0 - 2.0 * (1.0 - d) * (1.0 - s), step(0.5, s));
  gl_FragColor = vec4(mix(d, m, t.a), 1.0);
}
"""

/** Media3 ka apna `OverlayEffect` mat lagana: wo Android ki bitmap (premultiplied) ko alpha se dobara guna karta hai, har aadhi paardarshi cheez gehri ho jati hai.
 * `blend` khali = seedha upar.
 * `overlay` ki tasveer (video ke naap ki) neeche ke frame se `Blend` ke hisaab se milti hai; preview wala hi sutra. */
@OptIn(UnstableApi::class)
internal class BlendEffect(private val overlay: BitmapOverlay, private val blend: String) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, BLEND)

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val size = Size(inputWidth, inputHeight)
            overlay.configure(size)
            return size
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val top = overlay.getTextureId(presentationTimeUs)   // `use` se pehle: overlay ki animation apna shader chala sakti hai
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uTop", top, 1)
                program.setIntUniform("uMode", Blend.IDS.indexOf(blend))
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
            runCatching { overlay.release(); program.delete() }
        }
    }
}
