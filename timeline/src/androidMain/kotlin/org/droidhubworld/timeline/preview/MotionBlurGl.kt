package org.droidhubworld.timeline.preview

import android.opengl.GLES11Ext
import android.opengl.GLES20
import org.droidhubworld.timeline.model.MotionBlur
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val FLAT = """
attribute vec2 aPos;
uniform mat4 uTex;
varying vec2 vUv;
void main() { gl_Position = vec4(aPos, 0.0, 1.0); vUv = (uTex * vec4(aPos * 0.5 + 0.5, 0.0, 1.0)).xy; }
"""

private const val COPY = """
precision mediump float;
uniform SAMPLER uImage;
varying vec2 vUv;
void main() { gl_FragColor = vec4(texture2D(uImage, vUv).rgb, 1.0); }
"""

// chhoti tasveer: har khaane ka ausat
private const val SMALL = """
precision highp float;
uniform sampler2D uImage;
uniform vec2 uCell;
varying vec2 vUv;
void main() {
  vec3 s = vec3(0.0);
  for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) s += texture2D(uImage, vUv + (vec2(float(x), float(y)) - 1.5) / 4.0 * uCell).rgb;
  gl_FragColor = vec4(s / 16.0, 1.0);
}
"""

private const val CODE = """
vec4 pack(vec2 d) { return vec4(d / 28.0 + 128.0 / 255.0, 0.0, 1.0); }
vec2 unpack(vec4 c) { return (c.rg - 128.0 / 255.0) * 28.0; }
"""

// har khaane ki chaal: pichhli tasveer me sabse milta tukda (pehle door tak mote kadam, phir chauthai pixel tak)
private const val FLOW = """
precision highp float;
uniform sampler2D uImage, uPast;
uniform vec2 uCell;
varying vec2 vUv;
$CODE
vec3 a0, a1, a2, a3, a4, a5, a6, a7, a8;
float off(vec2 at, vec3 mine) { vec3 d = abs(mine - texture2D(uPast, at).rgb); return d.r + d.g + d.b; }
float cost(vec2 d) {
  vec2 p = vUv - d * uCell; vec2 k = uCell * 2.0;
  return off(p, a0) + off(p + vec2(k.x, 0.0), a1) + off(p - vec2(k.x, 0.0), a2) + off(p + vec2(0.0, k.y), a3) + off(p - vec2(0.0, k.y), a4)
    + off(p + k, a5) + off(p - k, a6) + off(p + vec2(k.x, -k.y), a7) + off(p + vec2(-k.x, k.y), a8) + 0.02 * length(d);
}
void main() {
  vec2 k = uCell * 2.0;
  a0 = texture2D(uImage, vUv).rgb; a1 = texture2D(uImage, vUv + vec2(k.x, 0.0)).rgb; a2 = texture2D(uImage, vUv - vec2(k.x, 0.0)).rgb;
  a3 = texture2D(uImage, vUv + vec2(0.0, k.y)).rgb; a4 = texture2D(uImage, vUv - vec2(0.0, k.y)).rgb;
  a5 = texture2D(uImage, vUv + k).rgb; a6 = texture2D(uImage, vUv - k).rgb; a7 = texture2D(uImage, vUv + vec2(k.x, -k.y)).rgb; a8 = texture2D(uImage, vUv + vec2(-k.x, k.y)).rgb;
  float still = cost(vec2(0.0)); float best = still; vec2 d = vec2(0.0);
  for (int y = -6; y <= 6; y++) for (int x = -6; x <= 6; x++) { vec2 t = vec2(float(x), float(y)) * 2.0; float c = cost(t); if (c < best) { best = c; d = t; } }
  float s = 1.0;
  for (int n = 0; n < 3; n++) {
    vec2 mid = d;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 t = mid + vec2(float(x), float(y)) * s; float c = cost(t); if (c < best) { best = c; d = t; } }
    s *= 0.5;
  }
  gl_FragColor = pack(d * smoothstep(0.03, 0.14, still - best));   // farak na ke barabar (saada deewar, shor) = ruka hua
}
"""

// akela galat khaana padosiyon jaisa
private const val CALM = """
precision highp float;
uniform sampler2D uImage;
uniform vec2 uCell;
varying vec2 vUv;
$CODE
vec2 near(int i) { float f = float(i); return unpack(texture2D(uImage, vUv + vec2(mod(f, 3.0) - 1.0, floor(f / 3.0) - 1.0) * uCell)); }
void main() {
  vec2 pick = vec2(0.0); float least = 1e9;
  for (int i = 0; i < 9; i++) {
    vec2 a = near(i); float sum = 0.0;
    for (int j = 0; j < 9; j++) sum += distance(a, near(j));
    if (sum < least) { least = sum; pick = a; }
  }
  gl_FragColor = pack(pick);
}
"""

private const val SMEAR = """
precision highp float;
uniform sampler2D uImage, uFlow, uSharp;
uniform vec2 uStep, uSpan;
uniform float uBlend;
varying vec2 vUv;
$CODE
void main() {
  vec2 v = unpack(texture2D(uFlow, vUv)); v *= smoothstep(0.1, 0.35, length(v)); v *= uStep;
  vec3 s = vec3(0.0);
  for (int i = 0; i < 17; i++) s += texture2D(uImage, vUv - v * mix(uSpan.x, uSpan.y, float(i) / 16.0)).rgb;
  gl_FragColor = vec4(mix(s / 17.0, texture2D(uSharp, vUv).rgb, uBlend), 1.0);
}
"""

// khaanon ke beech ki lakeer na dikhe
private const val EVEN = """
precision highp float;
uniform sampler2D uImage;
uniform vec2 uCell;
varying vec2 vUv;
$CODE
void main() {
  vec2 s = vec2(0.0);
  for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) s += unpack(texture2D(uImage, vUv + (vec2(float(x), float(y)) - 1.5) * uCell * 0.75));
  gl_FragColor = pack(s / 16.0);
}
"""

/**
 * Motion blur ek hi jagah: preview (`KeyTextureView`) aur export dono isi se. Pichhle frame se chaal nikalti hai, phir har pixel apni chaal par phailta hai.
 * Sab kuch us GL thread par jisne banaya.
 */
class MotionBlurGl {
    private class Sheet(val texture: Int, val frame: Int, val w: Int, val h: Int)
    private val programs = HashMap<String, Int>()
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }
    private val same = FloatArray(16).also { android.opengl.Matrix.setIdentityM(it, 0) }
    private var wide = 0; private var high = 0
    private var full = emptyList<Sheet>()   // asli, aur do kaam ki
    private var small = emptyList<Sheet>()  // abhi, pichhli
    private var flow = emptyList<Sheet>()
    private var last = Long.MIN_VALUE
    private var moving = false   // chaal pata hai?
    private var pace = 1f

    /** Nayi clip / kood: pichhla frame bhoolo. */
    fun forget() { last = Long.MIN_VALUE; moving = false }

    /**
     * `texture` (`outer` = video ki external texture, `matrix` uska) -> blur wali 2D texture (seedhi, `w` x `h`). `timeUs` = parde ka samay.
     * `fresh` = naya frame; false = wahi frame, bas setting badli. Framebuffer aur viewport jaise the waise hi lautte hain.
     */
    fun draw(texture: Int, outer: Boolean, matrix: FloatArray?, w: Int, h: Int, timeUs: Long, fresh: Boolean, blur: MotionBlur): Int {
        val was = IntArray(1); GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, was, 0)
        val port = IntArray(4); GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, port, 0)
        val mixed = GLES20.glIsEnabled(GLES20.GL_BLEND); if (mixed) GLES20.glDisable(GLES20.GL_BLEND)
        val resized = w != wide || h != high
        if (resized) size(w, h)
        pass(if (outer) "outer" else "copy", full[0], matrix ?: same) { image(if (outer) 3 else 0, "uImage", texture, outer) }
        if (fresh || resized) {
            val gap = timeUs - last
            small = small.reversed()
            pass("small", small[0]) { image(0, "uImage", full[0].texture); two("uCell", 1f / small[0].w, 1f / small[0].h) }
            moving = !resized && last != Long.MIN_VALUE && gap in 4_000..150_000
            last = timeUs
            if (moving) {
                pace = (33_333f / gap).coerceIn(.25f, 4f)
                pass("flow", flow[0]) { image(0, "uImage", small[0].texture); image(1, "uPast", small[1].texture); two("uCell", 1f / small[0].w, 1f / small[0].h) }
                pass("calm", flow[1]) { image(0, "uImage", flow[0].texture); two("uCell", 1f / flow[0].w, 1f / flow[0].h) }
                pass("even", flow[2]) { image(0, "uImage", flow[1].texture); two("uCell", 1f / flow[0].w, 1f / flow[0].h) }
            }
        }
        var out = full[0]
        if (moving) repeat(blur.times) { n ->
            val from = out; out = full[1 + n % 2]
            pass("smear", out) {
                image(0, "uImage", from.texture); image(1, "uFlow", flow[2].texture); image(2, "uSharp", full[0].texture)
                val reach = blur.amount * MotionBlur.REACH * pace
                two("uStep", reach / small[0].w, reach / small[0].h)
                two("uSpan", if (blur.side > 0) 0f else if (blur.side < 0) -1f else -.5f, if (blur.side > 0) 1f else if (blur.side < 0) 0f else .5f)
                GLES20.glUniform1f(GLES20.glGetUniformLocation(it, "uBlend"), if (n == blur.times - 1) blur.blend else 0f)
            }
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, was[0]); GLES20.glViewport(port[0], port[1], port[2], port[3])
        if (mixed) GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        return out.texture
    }

    private class Bind(val program: Int)
    private fun Bind.image(unit: Int, name: String, texture: Int, outer: Boolean = false) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(if (outer) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, texture)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, name), unit)
    }
    private fun Bind.two(name: String, x: Float, y: Float) = GLES20.glUniform2f(GLES20.glGetUniformLocation(program, name), x, y)

    private fun pass(name: String, to: Sheet, matrix: FloatArray = same, set: Bind.(Int) -> Unit) {
        val p = programs.getOrPut(name) { build(when (name) {
            "outer" -> "#extension GL_OES_EGL_image_external : require\n" + COPY.replace("SAMPLER", "samplerExternalOES")
            "copy" -> COPY.replace("SAMPLER", "sampler2D"); "small" -> SMALL; "flow" -> FLOW; "calm" -> CALM; "even" -> EVEN; else -> SMEAR
        }) }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, to.frame); GLES20.glViewport(0, 0, to.w, to.h)
        GLES20.glUseProgram(p)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(p, "uTex"), 1, false, matrix, 0)
        Bind(p).set(p)
        val pos = GLES20.glGetAttribLocation(p, "aPos")
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glEnableVertexAttribArray(pos); GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(pos)
    }

    private fun size(w: Int, h: Int) {
        drop()
        wide = w; high = h
        // chhota kinara 96: chaal poore frame ke hisaab se, isliye preview aur export me ek jaisi
        val sw = if (w <= h) SHORT else SHORT * w / h; val sh = if (w <= h) SHORT * h / w else SHORT
        full = List(3) { sheet(w, h) }; small = List(2) { sheet(sw, sh) }; flow = List(3) { sheet(sw / 2, sh / 2) }
    }

    private fun sheet(w: Int, h: Int): Sheet {
        val id = IntArray(1); GLES20.glGenTextures(1, id, 0); val texture = id[0]
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        for ((k, v) in listOf(GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE))
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, v)
        GLES20.glGenFramebuffers(1, id, 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, id[0])
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, texture, 0)
        return Sheet(texture, id[0], w, h)
    }

    private fun build(fragment: String): Int {
        val p = GLES20.glCreateProgram()
        for ((type, source) in listOf(GLES20.GL_VERTEX_SHADER to FLAT, GLES20.GL_FRAGMENT_SHADER to fragment)) {
            val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, source); GLES20.glCompileShader(s); GLES20.glAttachShader(p, s)
            val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0); check(ok[0] != 0) { GLES20.glGetShaderInfoLog(s) }
        }
        GLES20.glLinkProgram(p)
        val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { GLES20.glGetProgramInfoLog(p) }
        return p
    }

    private fun drop() {
        val all = full + small + flow
        if (all.isNotEmpty()) { GLES20.glDeleteFramebuffers(all.size, all.map { it.frame }.toIntArray(), 0); GLES20.glDeleteTextures(all.size, all.map { it.texture }.toIntArray(), 0) }
        full = emptyList(); small = emptyList(); flow = emptyList(); moving = false
    }

    fun release() { drop(); programs.values.forEach { GLES20.glDeleteProgram(it) }; programs.clear(); wide = 0; high = 0; forget() }

    private companion object { const val SHORT = 96 }
}
