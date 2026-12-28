package org.droidhubworld.timeline.preview

import android.opengl.GLUtils
import android.graphics.Bitmap
import androidx.media3.exoplayer.ExoPlayer
import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.*
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.view.Surface
import android.view.TextureView
import org.droidhubworld.timeline.model.ChromaKey
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val VERTEX = """
attribute vec2 aPos;
uniform mat4 uTex;
varying vec2 vUv;
varying vec2 vPos;
void main() { vPos = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); vUv = (uTex * vec4(aPos * 0.5 + 0.5, 0.0, 1.0)).xy; }
"""

// `ChromaKey.alpha` wala hi sutra; nikalta rang premultiplied. sim = -1 -> kuch nahi kat'ta
private const val FRAGMENT = """
precision mediump float;
uniform SAMPLER uVideo;
uniform vec3 uKey, uSpill, uInk;
uniform float uSim, uBlend, uNeutral, uHasMatte;
uniform sampler2D uMatte;
varying vec2 vUv;
varying vec2 vPos;
vec2 chroma(vec3 c) { return vec2(dot(c, vec3(-0.148, -0.289, 0.437)), dot(c, vec3(0.437, -0.367, -0.071))); }
void main() {
  vec3 x = texture2D(uVideo, vUv).rgb;
  float d;
  if (uNeutral > 0.5) { vec3 n = x - uKey; d = sqrt(dot(n, n) / 3.0); }
  else { vec2 n = chroma(x) - chroma(uKey); d = sqrt(dot(n, n) / 2.0); }
  float a = clamp((d - uSim) / uBlend, 0.0, 1.0);
  float spillAmount = uSpill.x + uSpill.y + uSpill.z;
  if (spillAmount > 0.0) {
    float dom = dot(x, uSpill) / spillAmount;
    float oth = (x.x + x.y + x.z - dom) / 2.0;
    x = clamp(x - uSpill * max(dom - oth, 0.0), 0.0, 1.0);
  }
  float line = 0.0;
  if (uHasMatte > 0.5) { vec4 m = texture2D(uMatte, vec2(vPos.x, 1.0 - vPos.y)); a *= m.r; line = max(m.a - m.r, 0.0); }   // safedi = cheez, baaki alpha = lakeer
  gl_FragColor = vec4(x * a + uInk * line, a + line);
}
"""

/** Video ki texture sirf yahan. */
private const val OUTER = GLES20.GL_TEXTURE3

/**
 * Video ka chroma key, har Android version par: player `onSurface` wale surface par likhta hai, OpenGL har frame
 * ko key karke is view par banata hai. View ka `setTransform` / `setLayerPaint` pehle jaisa hi chalta hai.
 */
internal class KeyTextureView(context: Context, private val onSurface: (Surface?) -> Unit) : TextureView(context), TextureView.SurfaceTextureListener {
    var key: ChromaKey? = null
        set(value) { if (field != value) { field = value; gl?.post { draw(fresh = false) } } }

    /** Motion blur: key aur mask se pehle, asli tasveer par (export me bhi yahi kram). */
    var blur: org.droidhubworld.timeline.model.MotionBlur? = null
        set(value) { if (field != value) { field = value; gl?.post { draw(fresh = false) } } }

    /** Lakeer ka rang (0xRRGGBB). */
    var ink: Int = 0
        set(value) { if (field != value) { field = value; gl?.post { draw(fresh = false) } } }

    /** Cut out ka is pal wala mask. */
    var matte: Bitmap? = null
        set(value) { if (field !== value) { field = value; gl?.post { draw(fresh = false) } } }

    /** Frame ka apna samay (micro second) -> uska mask; null = `matte` hi. */
    @Volatile var matteAt: ((Long) -> Bitmap?)? = null
    /** Player ke bheje frame: (parde par aane ka samay, video ka samay); GL frame ka apna samay isi se milta hai. */
    private val sent = java.util.concurrent.ConcurrentLinkedDeque<LongArray>()
    fun sending(videoUs: Long, releaseNs: Long) { sent.addLast(longArrayOf(releaseNs, videoUs)); while (sent.size > 32) sent.pollFirst() }
    private var shownUs = -1L   // abhi parde par video ka kaunsa samay

    private var gl: Handler? = null
    private val main = Handler(Looper.getMainLooper())
    private var surface: Surface? = null
    @Volatile private var wide = 1
    @Volatile private var high = 1
    // sirf GL thread
    private var display = EGL14.EGL_NO_DISPLAY
    private var context2 = EGL14.EGL_NO_CONTEXT
    private var window = EGL14.EGL_NO_SURFACE
    private var input: SurfaceTexture? = null
    private var direct = 0     // seedha video par
    private var flat = 0       // blur ki bani tasveer par
    private var smear: MotionBlurGl? = null
    private var texture = 0
    private var hasFrame = false
    private var mask = 0
    private var masked: Bitmap? = null
    private val matrix = FloatArray(16)
    private val same = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0)
    }

    init { isOpaque = false; surfaceTextureListener = this }

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
        wide = width; high = height
        val thread = HandlerThread("chroma").apply { start() }
        val handler = Handler(thread.looper).also { gl = it }
        handler.post {
            runCatching { open(st) }.onFailure { Log.w("Chroma", "GL", it); return@post }
            val made = SurfaceTexture(texture).also { input = it }
            made.setOnFrameAvailableListener({ draw(fresh = true) }, handler)
            val out = Surface(made)
            main.post { if (gl === handler) { surface = out; onSurface(out) } else out.release() }
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
        wide = width; high = height; gl?.post { draw(fresh = false) }
    }

    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
        val handler = gl ?: return true
        gl = null
        onSurface(null)
        surface?.release(); surface = null
        handler.post { close(); st.release(); handler.looper.quitSafely() }
        return false
    }

    private fun open(st: SurfaceTexture) {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1))
        val configs = arrayOfNulls<EGLConfig>(1)
        EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE), 0, configs, 0, 1, IntArray(1), 0)
        context2 = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        window = EGL14.eglCreateWindowSurface(display, configs[0], st, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, window, window, context2))
        direct = build("#extension GL_OES_EGL_image_external : require\n" + FRAGMENT.replace("SAMPLER", "samplerExternalOES"))
        texture = outerTexture()
    }

    private fun outerTexture(): Int {
        val ids = IntArray(1); GLES20.glGenTextures(1, ids, 0)
        GLES20.glActiveTexture(OUTER)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, ids[0])
        for ((k, v) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE))
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, k, v)
        return ids[0]
    }

    private fun build(fragment: String): Int {
        val program = GLES20.glCreateProgram()
        for ((type, source) in listOf(GLES20.GL_VERTEX_SHADER to VERTEX, GLES20.GL_FRAGMENT_SHADER to fragment)) {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader); GLES20.glAttachShader(program, shader)
        }
        GLES20.glLinkProgram(program)
        val linked = IntArray(1); GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        check(linked[0] != 0) { GLES20.glGetProgramInfoLog(program) }
        return program
    }

    /** Is frame ki blur wali tasveer; blur band ho ya ban na paye to null. */
    private fun smeared(fresh: Boolean, w: Int, h: Int, at: Long): Int? {
        val b = blur ?: return null.also { smear?.forget() }
        return runCatching { (smear ?: MotionBlurGl().also { smear = it }).draw(texture, true, matrix, w, h, at / 1000, fresh, b) }.onFailure { Log.w("Chroma", "motion blur", it) }.getOrNull()
    }

    private fun draw(fresh: Boolean, again: Boolean = false) {
        val video = input ?: return
        if (window == EGL14.EGL_NO_SURFACE) return
        if (fresh) {
            GLES20.glActiveTexture(OUTER)   // apni alag jagah: ek hi jagah par 2D tasveer bhi ho to kuchh driver purana frame hi dikhate rahte hain
            video.updateTexImage(); video.getTransformMatrix(matrix); hasFrame = true
            val at = video.timestamp
            sent.minByOrNull { kotlin.math.abs(it[0] - at) }?.let { shownUs = it[1] }
        }
        if (!hasFrame) return
        val k = key
        // naap badalne ke baad pehla frame abhi purane naap ke buffer par banta hai: usi ka naap lo, phir naye par ek baar aur
        val (bw, bh) = buffer()
        val soft = smeared(fresh, bw, bh, video.timestamp)
        if (soft != null && flat == 0) flat = build(FRAGMENT.replace("SAMPLER", "sampler2D"))
        val program = if (soft != null) flat else direct
        GLES20.glViewport(0, 0, bw, bh)
        GLES20.glUseProgram(program)
        if (soft != null) { GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, soft) }
        else { GLES20.glActiveTexture(OUTER); GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texture) }
        fun at(name: String) = GLES20.glGetUniformLocation(program, name)
        GLES20.glUniform1i(at("uVideo"), if (soft != null) 0 else OUTER - GLES20.GL_TEXTURE0)
        val m = (if (shownUs >= 0) matteAt?.invoke(shownUs) else null) ?: matte
        if (m != null && m !== masked) {
            if (mask == 0) { val ids = IntArray(1); GLES20.glGenTextures(1, ids, 0); mask = ids[0] }
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mask)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, m, 0)
            masked = m
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mask)
        GLES20.glUniform1i(at("uMatte"), 1)
        ink.let { GLES20.glUniform3f(at("uInk"), (it shr 16 and 255) / 255f, (it shr 8 and 255) / 255f, (it and 255) / 255f) }
        GLES20.glUniform1f(at("uHasMatte"), if (m != null) 1f else 0f)
        GLES20.glUniformMatrix4fv(at("uTex"), 1, false, if (soft != null) same else matrix, 0)
        GLES20.glUniform3f(at("uKey"), k?.r ?: 0f, k?.g ?: 0f, k?.b ?: 0f)
        GLES20.glUniform1f(at("uSim"), k?.similarity ?: -1f)
        GLES20.glUniform1f(at("uBlend"), k?.blend ?: 1f)
        GLES20.glUniform1f(at("uNeutral"), if (k?.neutral == true) 1f else 0f)
        k?.spill.let { GLES20.glUniform3f(at("uSpill"), it?.get(0) ?: 0f, it?.get(1) ?: 0f, it?.get(2) ?: 0f) }
        val pos = GLES20.glGetAttribLocation(program, "aPos")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        EGL14.eglSwapBuffers(display, window)
        if (!again && (wide != bw || high != bh)) draw(fresh = false, again = true)
    }

    /** Abhi jis buffer par ban raha hai uska naap (view ke naap se ek frame peechhe ho sakta hai). */
    private fun buffer(): Pair<Int, Int> {
        val v = IntArray(1)
        EGL14.eglQuerySurface(display, window, EGL14.EGL_WIDTH, v, 0); val w = v[0]
        EGL14.eglQuerySurface(display, window, EGL14.EGL_HEIGHT, v, 0)
        return if (w > 0 && v[0] > 0) w to v[0] else wide to high
    }

    private fun close() {
        input?.release(); input = null
        if (display == EGL14.EGL_NO_DISPLAY) return
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        if (window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, window)
        if (context2 != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context2)
        window = EGL14.EGL_NO_SURFACE
        mask = 0; masked = null; smear = null; flat = 0; direct = 0   // context ke saath sab gaya
    }
}

/**
 * Player ka view: chroma wala GL se, warna seedha TextureView.
 * Player parda milne ke baad hi taiyar hota hai: pehle taiyar ho to decoder khaali parde par khulta hai, phir parda badalna padta hai,
 * aur kuchh decoder (emulator) us badlav ke baad kaali tasveer hi dete rehte hain. Parda baad me badle (chroma laga) to decoder naya.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun videoView(context: Context, player: ExoPlayer, keyable: Boolean, onFrame: (Long, Long) -> Unit = { _, _ -> }): TextureView {
    // player ek hi sunne wala rakhta hai: `onFrame` (video ka samay us, parde par aane ka samay ns) yahin se
    player.setVideoFrameMetadataListener { videoUs, releaseNs, _, _ -> onFrame(videoUs, releaseNs) }
    if (!keyable) return TextureView(context).also { view ->
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onSurfaceSizeChanged(width: Int, height: Int) { if (width > 0 && height > 0) { player.removeListener(this); player.restart() } }
        })
        player.setVideoTextureView(view)
    }
    val view = KeyTextureView(context) { surface ->
        if (surface == null) player.clearVideoSurface() else { player.setVideoSurface(surface); player.restart() }
    }
    player.setVideoFrameMetadataListener { videoUs, releaseNs, _, _ -> view.sending(videoUs, releaseNs); onFrame(videoUs, releaseNs) }
    return view
}

/** Naye parde par naya decoder; jagah aur chalna wahi. */
private fun ExoPlayer.restart() {
    if (playbackState != androidx.media3.common.Player.STATE_IDLE) stop()
    prepare()
}
