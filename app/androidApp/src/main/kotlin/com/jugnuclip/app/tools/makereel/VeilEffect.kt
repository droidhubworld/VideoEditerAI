package com.jugnuclip.app.tools.makereel

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import org.droidhubworld.timeline.model.JoinPro
import org.droidhubworld.timeline.model.Transitions
import org.droidhubworld.timeline.preview.fxGroup
import org.droidhubworld.timeline.preview.veilGlsl

/**
 * Naye transitions (`JoinPro`) ka parda: jaati clip upar se hatti hai, sutra preview wala hi (`FxJoin.kt`).
 * `leaving` = chalti tasveer jaati clip hai aur `other` aati clip ka pehla frame; warna ulta (`other` = jaati clip ka aakhri frame). `at` = is clip ka second -> kitna guzra.
 */
@OptIn(UnstableApi::class)
internal class VeilEffect(private val id: String, private val ease: String, private val leaving: Boolean, private val at: (Double) -> Double, private val other: () -> Bitmap?) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, veilGlsl(fxGroup(JoinPro.pose(id, .5f)!!.veil!!.kind)))
        private var first = Long.MIN_VALUE
        private var width = 1; private var height = 1
        private var still = 0

        override fun configure(inputWidth: Int, inputHeight: Int): Size { width = inputWidth; height = inputHeight; return Size(inputWidth, inputHeight) }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == Long.MIN_VALUE) first = presentationTimeUs
                val p = at((presentationTimeUs - first).coerceAtLeast(0) / 1e6).toFloat()
                val on = p > 0f && p < 1f
                if (on && still == 0) { val picture = other() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); still = GlUtil.createTexture(picture); picture.recycle() }
                val pass = (if (on) Transitions.pose(id, p, ease).veil else null)
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uOther", if (still != 0) still else inputTexId, 1)
                // 0 = sirf chalti tasveer (transition abhi nahi ya ho chuka)
                program.setFloatUniform("uOn", if (pass != null) 1f else 0f); program.setFloatUniform("uLeaving", if (leaving) 1f else 0f)
                val m = pass ?: JoinPro.pose(id, .5f)!!.veil!!
                program.put("uTime", m.seconds); program.rows(m); program.put("uSize", width.toFloat(), height.toFloat())
                program.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
                program.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GlUtil.checkGlError()
            } catch (e: GlUtil.GlException) { throw VideoFrameProcessingException(e, presentationTimeUs) }
        }

        override fun release() { super.release(); runCatching { if (still != 0) GlUtil.deleteTexture(still); program.delete() } }
    }
}
