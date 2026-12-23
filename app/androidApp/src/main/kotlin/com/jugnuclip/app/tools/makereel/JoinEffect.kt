package com.jugnuclip.app.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.GlEffect
import org.droidhubworld.timeline.model.TransitionPose
import org.droidhubworld.timeline.model.Transitions

// `uNew` aur `uMask` ulte hain (bitmap ki pehli kataar upar); `p` upar-baayen se
private const val JOIN = """
precision mediump float;
uniform sampler2D uTex;
uniform sampler2D uNew;
uniform sampler2D uMask;
uniform vec2 uShift;
uniform float uScale;
uniform float uAlpha;
uniform float uCover;
uniform float uWhite;
varying vec2 vUv;
void main() {
  vec2 p = vec2(vUv.x, 1.0 - vUv.y);
  vec2 q = (p - uShift - 0.5) / uScale + 0.5;
  float inside = step(0.0, q.x) * step(q.x, 1.0) * step(0.0, q.y) * step(q.y, 1.0);
  vec3 old = texture2D(uTex, vec2(q.x, 1.0 - q.y)).rgb;
  vec3 c = mix(texture2D(uNew, p).rgb, old, uAlpha * inside * texture2D(uMask, p).a);
  gl_FragColor = vec4(mix(c, vec3(uWhite), uCover), 1.0);
}
"""

/**
 * Transition ka pehla aadha: chalti clip ke aakhri `length / 2` me uske neeche agli clip ka pehla frame (`next`) ubharta hai.
 * Doosra aadha agli clip par `transitionOverlay` karta hai. `next` tabhi banta hai jab zaroorat pade.
 */
@OptIn(UnstableApi::class)
internal class JoinEffect(private val id: String, private val ease: String, private val duration: Double, private val length: Double, private val lead: Double, private val next: () -> Bitmap?) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, JOIN)
        private var first = C.TIME_UNSET
        private var size = Size(2, 2)
        private var pose = TransitionPose()
        private val white = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        private var still: BitmapOverlay? = null
        private val shape by lazy { Bitmap.createBitmap(size.width / 2, size.height / 2, Bitmap.Config.ARGB_8888) }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val mask = object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val parts = Transitions.regions(pose, size.width / 2f, size.height / 2f) ?: return white
                shape.eraseColor(Color.TRANSPARENT)
                Canvas(shape).drawPath(Path().apply { parts.forEach { xy -> moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); close() } }, paint)
                return shape
            }
        }

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            size = Size(inputWidth, inputHeight)
            mask.configure(size)
            return size
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == C.TIME_UNSET) first = presentationTimeUs
                val left = duration - (presentationTimeUs - first).coerceAtLeast(0) / 1e6
                val on = left < lead
                if (on && still == null) still = BitmapOverlay.createStaticBitmapOverlay(next() ?: Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)).also { it.configure(size) }
                pose = if (on) Transitions.pose(id, ((lead - left.coerceAtLeast(0.0)) / length).toFloat(), ease) else TransitionPose()
                val masked = mask.getTextureId(presentationTimeUs)
                val under = still?.getTextureId(presentationTimeUs) ?: masked
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uNew", under, 1)
                program.setSamplerTexIdUniform("uMask", masked, 2)
                program.setFloatsUniform("uShift", floatArrayOf(pose.shiftX, pose.shiftY))
                program.setFloatUniform("uScale", pose.scale)
                program.setFloatUniform("uAlpha", pose.alpha.coerceIn(0f, 1f))
                program.setFloatUniform("uCover", pose.cover.coerceIn(0f, 1f))
                program.setFloatUniform("uWhite", if (pose.white) 1f else 0f)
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
            runCatching { mask.release(); still?.release(); program.delete() }
        }
    }
}
