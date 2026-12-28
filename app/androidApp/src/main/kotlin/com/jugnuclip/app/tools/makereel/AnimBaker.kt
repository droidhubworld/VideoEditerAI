package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import org.droidhubworld.timeline.model.FxPass
import org.droidhubworld.timeline.preview.fxGlsl
import org.droidhubworld.timeline.preview.fxGroup

/**
 * Overlay ki shader wali animation (Unfold, Light, Smoke...): overlay Canvas par bante hain, isliye tasveer ek chhoti GL parat me shader se guzar kar
 * wapas Bitmap banti hai, paardarshita ke saath. Export ke GL dhaage par hi chalao. Kharch sirf animation ke chalte.
 */
@OptIn(UnstableApi::class)
internal class AnimBaker {
    private var program: GlProgram? = null
    private var out: Bitmap? = null

    /** Nateeja agli baar tak hi sahi (wahi Bitmap dobara likha jata hai). */
    fun bake(picture: Bitmap, pass: FxPass): Bitmap {
        val w = picture.width; val h = picture.height
        val old = IntArray(6)
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, old, 0); GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, old, 1); GLES20.glGetIntegerv(GLES20.GL_CURRENT_PROGRAM, old, 5)
        val blend = GLES20.glIsEnabled(GLES20.GL_BLEND)
        val from = GlUtil.createTexture(picture); val to = GlUtil.createTexture(w, h, false); val fbo = GlUtil.createFboForTexture(to)
        try {
            GLES20.glDisable(GLES20.GL_BLEND)
            GlUtil.focusFramebufferUsingCurrentContext(fbo, w, h); GlUtil.clearFocusedBuffers()
            val p = program ?: GlProgram(VERTEX, fxGlsl(fxGroup(pass.kind), bare = true)).also { program = it }
            p.use()
            p.setSamplerTexIdUniform("uTex", from, 0); p.setFloatUniform("uKind", pass.kind.toFloat()); p.setFloatUniform("uTime", pass.seconds); p.setFloatUniform("uMix", pass.mix)
            p.setFloatsUniform("uSize", floatArrayOf(w.toFloat(), h.toFloat()))
            p.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
            p.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            val bytes = ByteBuffer.allocateDirect(w * h * 4)
            GLES20.glPixelStorei(GLES20.GL_PACK_ALIGNMENT, 1)
            GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, bytes); bytes.rewind()
            GlUtil.checkGlError()
            val image = out?.takeIf { it.width == w && it.height == h } ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { out?.recycle(); out = it }
            image.copyPixelsFromBuffer(bytes)
            return image
        } finally {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, old[0]); GLES20.glViewport(old[1], old[2], old[3], old[4]); GLES20.glUseProgram(old[5])
            if (blend) GLES20.glEnable(GLES20.GL_BLEND)
            runCatching { GlUtil.deleteTexture(from); GlUtil.deleteTexture(to); GlUtil.deleteFbo(fbo) }
        }
    }

    fun release() { runCatching { program?.delete() }; program = null; out?.recycle(); out = null }
}
