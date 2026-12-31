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
    private val programs = HashMap<Int, GlProgram>()   // har shader (`fxGroup`) ka ek
    private var bodyProgram: GlProgram? = null
    private var matte: Pair<String, Int>? = null   // kaunsi file, uska texture
    private var out: Bitmap? = null

    /** Nateeja agli baar tak hi sahi (wahi Bitmap dobara likha jata hai). */
    fun bake(picture: Bitmap, pass: FxPass): Bitmap = through(picture) { from, w, h ->
        val p = programs.getOrPut(fxGroup(pass.kind)) { GlProgram(VERTEX, fxGlsl(fxGroup(pass.kind), bare = true)) }
        p.use()
        p.setSamplerTexIdUniform("uTex", from, 0); p.put("uKind", pass.code); p.put("uTime", pass.seconds); p.put("uMix", pass.mix)
        p.put("uSize", w.toFloat(), h.toFloat()); p.rows(pass)
        p
    }

    /**
     * Body effect (`Effects.BODY`): `file` = is pal ka insaan ka mask, `cut` = tasveer ka dikhta hissa (mask poori tasveer ka hota hai).
     * Mask na mile to pichhla hi; ek bhi na ho to null.
     */
    fun body(picture: Bitmap, kind: Int, seconds: Float, mix: Float, source: String, file: String, cut: org.droidhubworld.timeline.model.CropRect): Bitmap? {
        if (matte?.first != file) matteBitmap(source, file)?.let { b -> matte?.let { GlUtil.deleteTexture(it.second) }; matte = file to GlUtil.createTexture(b); b.recycle() }
        val mask = matte?.second ?: return null
        return through(picture) { from, w, h ->
            val p = bodyProgram ?: GlProgram(VERTEX, org.droidhubworld.timeline.preview.bodyGlsl(bare = true)).also { bodyProgram = it }
            p.use(); p.setSamplerTexIdUniform("uTex", from, 0); p.setSamplerTexIdUniform("uMatte", mask, 1)
            p.setFloatUniform("uKind", kind.toFloat()); p.setFloatUniform("uTime", seconds); p.setFloatUniform("uMix", mix); p.setFloatsUniform("uSize", floatArrayOf(w.toFloat(), h.toFloat()))
            p.setFloatsUniform("uCrop", floatArrayOf(cut.x.toFloat(), cut.y.toFloat(), cut.w.toFloat(), cut.h.toFloat()))
            p
        }
    }

    private var crisp: GlProgram? = null; private var crispOf: Any? = null
    /** Overlay par Sharpen / Clarity / Highlights / Shadows. `key` wahi ho (rukti tasveer) to pichhla nateeja. */
    fun detail(picture: Bitmap, adjust: Map<String, Double>, unit: Float, key: Any?): Bitmap {
        out?.takeIf { key != null && key == crispOf && it.width == picture.width && it.height == picture.height }?.let { return it }
        crispOf = key
        return through(picture) { from, w, h ->
            val p = crisp ?: GlProgram(VERTEX, DETAIL_OVER).also { crisp = it }
            p.use(); p.setSamplerTexIdUniform("uTex", from, 0); p.setFloatsUniform("uPixel", floatArrayOf(1f / w, 1f / h))
            PARTS.forEach { p.setFloatUniform(it, (adjust[it] ?: 0.0).toFloat()) }; p.setFloatUniform("uUnit", unit); p.setFloatUniform("uSeed", 0f); p
        }
    }

    private var smear: org.droidhubworld.timeline.preview.MotionBlurGl? = null
    private var plain: GlProgram? = null
    private var smeared = -1L
    /** Overlay video ka Motion blur (main clip wala hi engine). `stamp` = file ka frame, `timeUs` = parde ka samay; wahi frame dobara aaye to pichhla nateeja. */
    fun smear(picture: Bitmap, blur: org.droidhubworld.timeline.model.MotionBlur, stamp: Long, timeUs: Long): Bitmap {
        out?.takeIf { stamp == smeared && it.width == picture.width && it.height == picture.height }?.let { return it }
        smeared = stamp
        return through(picture) { from, w, h ->
            val soft = (smear ?: org.droidhubworld.timeline.preview.MotionBlurGl().also { smear = it }).draw(from, false, null, w, h, timeUs, true, blur)
            val p = plain ?: GlProgram(VERTEX, "precision mediump float;\nuniform sampler2D uTex;\nvarying vec2 vUv;\nvoid main() { gl_FragColor = texture2D(uTex, vUv); }\n").also { plain = it }
            p.use(); p.setSamplerTexIdUniform("uTex", soft, 0); p
        }
    }

    private fun through(picture: Bitmap, ready: (Int, Int, Int) -> GlProgram): Bitmap {
        val w = picture.width; val h = picture.height
        val old = IntArray(6)
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, old, 0); GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, old, 1); GLES20.glGetIntegerv(GLES20.GL_CURRENT_PROGRAM, old, 5)
        val blend = GLES20.glIsEnabled(GLES20.GL_BLEND)
        val from = GlUtil.createTexture(picture); val to = GlUtil.createTexture(w, h, false); val fbo = GlUtil.createFboForTexture(to)
        try {
            GLES20.glDisable(GLES20.GL_BLEND)
            GlUtil.focusFramebufferUsingCurrentContext(fbo, w, h); GlUtil.clearFocusedBuffers()
            val p = ready(from, w, h)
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

    fun release() { runCatching { programs.values.forEach { it.delete() }; bodyProgram?.delete(); plain?.delete(); crisp?.delete(); smear?.release(); matte?.let { GlUtil.deleteTexture(it.second) } }; programs.clear(); bodyProgram = null; matte = null; out?.recycle(); out = null }
}
