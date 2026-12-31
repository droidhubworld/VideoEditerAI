package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.preview.bodyGlsl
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
import androidx.media3.effect.MatrixTransformation

internal const val VERTEX = """
attribute vec4 aFramePosition;
varying vec2 vUv;
void main() { gl_Position = aFramePosition; vUv = aFramePosition.xy * 0.5 + 0.5; }
"""

// sutra preview (`DETAIL_SHADER`) aur `Adjust` wala hi
private const val FRAGMENT = """
precision highp float;
uniform sampler2D uTex;
uniform vec2 uPixel;
uniform float highlights, shadows, sharpen, vignette, softness, glow, grain, retouch, clarity;
uniform float uUnit, uSeed;
varying vec2 vUv;
vec3 at(vec2 d) { return texture2D(uTex, vUv + d * uPixel).rgb; }
float noise(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233)) + uSeed * 1.37) * 43758.5453); }
float skin(vec3 c) {
  float cb = -0.169 * c.r - 0.331 * c.g + 0.5 * c.b; float cr = 0.5 * c.r - 0.419 * c.g - 0.081 * c.b;
  return smoothstep(0.02, 0.06, cr) * (1.0 - smoothstep(0.17, 0.23, cr)) * (1.0 - smoothstep(-0.02, 0.03, cb)) * smoothstep(-0.26, -0.2, cb);
}
void main() {
  vec3 x = texture2D(uTex, vUv).rgb;
  if (retouch > 0.0 || softness > 0.0 || glow > 0.0 || clarity != 0.0) {
    vec3 close = x; vec3 even = x; float weight = 1.0; vec3 wide = x; vec3 lit = max(x - 0.5, 0.0);
    for (int i = 0; i < 16; i++) {
      float a = float(i) * 2.39996; float r = sqrt((float(i) + 0.5) / 16.0);
      vec2 d = vec2(cos(a), sin(a)) * r;
      if (retouch > 0.0) { vec3 s = at(d * 9.0 * uUnit); float w = exp(-dot(s - x, s - x) * 90.0); even += s * w; weight += w; }
      if (softness > 0.0) wide += at(d * 14.0 * softness * uUnit);
      if (clarity != 0.0) close += at(d * 30.0 * uUnit);
      if (glow > 0.0) lit += max(at(d * 36.0 * uUnit) - 0.5, 0.0) + max(at(d * 16.0 * uUnit) - 0.5, 0.0);
    }
    if (retouch > 0.0) x = mix(x, even / weight, skin(x) * retouch);
    if (softness > 0.0) x = mix(x, wide / 17.0, min(1.0, softness * 1.5));
    if (clarity != 0.0) x += clarity * 0.9 * (x - close / 17.0) * 4.0 * x * (1.0 - x);
    if (glow > 0.0) x = 1.0 - (1.0 - x) * (1.0 - clamp(lit / 33.0 * 2.0 * glow, 0.0, 1.0));
  }
  if (sharpen > 0.0) x += sharpen * 0.6 * (4.0 * x - at(vec2(1.5, 0.0)) - at(vec2(-1.5, 0.0)) - at(vec2(0.0, 1.5)) - at(vec2(0.0, -1.5)));
  x = clamp(x, 0.0, 1.0);
  x += shadows * 0.6 * x * (1.0 - x) * (1.0 - x) + highlights * 0.6 * x * x * (1.0 - x);
  vec2 size = 1.0 / uPixel;
  if (grain > 0.0) x += (noise(floor(vUv * size / max(1.0, 1.5 * uUnit))) - 0.5) * grain * 0.28;
  float r = length((vUv - 0.5) * size) / (length(size) * 0.5);
  x *= 1.0 - vignette * 0.75 * clamp((r - 0.45) / 0.55, 0.0, 1.0);
  gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0);
}
"""
/** Wahi, paardarshi tasveer (overlay) par: `AnimBaker.detail`. */
internal val DETAIL_OVER by lazy {
    fun String.swap(a: String, b: String): String { check(a in this) { a }; return replace(a, b) }
    FRAGMENT.swap("vec3 at(vec2 d) { return texture2D(uTex, vUv + d * uPixel).rgb; }", "vec3 own;\nvec3 at(vec2 d) { vec4 q = texture2D(uTex, vUv + d * uPixel); return q.a > 0.02 ? q.rgb / q.a : own; }")
        .swap("  vec3 x = texture2D(uTex, vUv).rgb;", "  vec4 c = texture2D(uTex, vUv); if (c.a <= 0.0) { gl_FragColor = vec4(0.0); return; }\n  vec3 x = c.rgb / c.a; own = x;")
        .swap("gl_FragColor = vec4(clamp(x, 0.0, 1.0), 1.0);", "gl_FragColor = vec4(clamp(x, 0.0, 1.0) * c.a, c.a);") }
internal val PARTS = listOf("highlights", "shadows", "sharpen", "vignette", "softness", "glow", "grain", "retouch", "clarity")

/** Jo color matrix se nahi hote (`Adjust.DETAIL`, motion blur chhodkar). */
@OptIn(UnstableApi::class)
internal class DetailEffect(raw: Map<String, Double>) : GlEffect {
    private val adjust = org.droidhubworld.timeline.model.Adjust.lit(raw)
    companion object { fun needed(adjust: Map<String, Double>) = PARTS.any { (org.droidhubworld.timeline.model.Adjust.lit(adjust)[it] ?: 0.0) != 0.0 } }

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
                PARTS.forEach { program.setFloatUniform(it, (adjust[it] ?: 0.0).toFloat()) }
                program.setFloatUniform("uUnit", minOf(width, height) / 1080f)
                program.setFloatUniform("uSeed", (presentationTimeUs / 40_000 % 997).toFloat())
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

private const val PLAIN = """
precision mediump float;
uniform sampler2D uTex;
varying vec2 vUv;
void main() { gl_FragColor = texture2D(uTex, vUv); }
"""

/** Motion blur, preview wale hi engine se (`MotionBlurGl`): clip ki asli tasveer par, sabse pehle. */
@OptIn(UnstableApi::class)
internal class MotionBlurEffect(private val blur: org.droidhubworld.timeline.model.MotionBlur) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, PLAIN)
        private val engine = org.droidhubworld.timeline.preview.MotionBlurGl()
        private var size = Size(1, 1)

        override fun configure(inputWidth: Int, inputHeight: Int) = Size(inputWidth, inputHeight).also { size = it }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val soft = engine.draw(inputTexId, false, null, size.width, size.height, presentationTimeUs, true, blur)
                program.use()
                program.setSamplerTexIdUniform("uTex", soft, 0)
                program.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
                program.bindAttributesAndUniforms()
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GlUtil.checkGlError()
            } catch (e: Exception) {
                throw VideoFrameProcessingException(e, presentationTimeUs)
            }
        }

        override fun flush() { super.flush(); engine.forget() }
        override fun release() { super.release(); runCatching { engine.release(); program.delete() } }
    }
}

// chroma key: kata hissa kaala (clip ke peechhe kuch nahi); sutra `ChromaKey.alpha` wala
private const val CHROMA = """
precision mediump float;
uniform sampler2D uTex;
uniform vec3 uKey, uSpill;
uniform float uSim, uBlend, uNeutral;
varying vec2 vUv;
vec2 chroma(vec3 c) { return vec2(dot(c, vec3(-0.148, -0.289, 0.437)), dot(c, vec3(0.437, -0.367, -0.071))); }
void main() {
  vec3 x = texture2D(uTex, vUv).rgb;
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
  gl_FragColor = vec4(x * a, 1.0);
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
                program.setFloatsUniform("uSpill", key.spill)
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
uniform vec3 uInk;
void main() { vec4 m = texture2D(uMatte, vec2(vUv.x, 1.0 - vUv.y)); gl_FragColor = vec4(texture2D(uTex, vUv).rgb * m.r + uInk * max(m.a - m.r, 0.0), 1.0); }   // preview ka `strokedMatte`
"""
// wahi, par mask ke bahar `uBack` ki tasveer (`ShapeEffect`)
private const val MATTE_BACK = """
precision mediump float;
uniform sampler2D uTex;
uniform sampler2D uMatte;
varying vec2 vUv;
uniform vec3 uInk;
uniform sampler2D uBack;
uniform float uHasBack;
void main() { vec2 p = vec2(vUv.x, 1.0 - vUv.y); vec4 m = texture2D(uMatte, p); gl_FragColor = vec4(texture2D(uTex, vUv).rgb * m.r + uInk * max(m.a - m.r, 0.0) + texture2D(uBack, p).rgb * (1.0 - m.a) * uHasBack, 1.0); }   // preview ka `strokedMatte`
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

/** Clip par aakar wala mask (cut out wala hi shader). `at` = clip ke is second ka mask; na badle to ek hi tasveer. */
@OptIn(UnstableApi::class)
/** `back` = jahan mask khali ho wahan kya dikhe (Canvas ka background); null = kaala. */
internal class ShapeEffect(private val draw: (Any, Int, Int) -> Bitmap, private val at: (Double) -> Any, private val back: (() -> Bitmap?)? = null) : GlEffect {
    constructor(at: (Double) -> Mask) : this({ mask, w, h -> shapeBitmap(mask as Mask, w, h) }, at)

    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, MATTE_BACK)
        private var texture = 0
        private var under = 0
        private var hasUnder = false
        private var width = 1
        private var height = 1
        private var first = Long.MIN_VALUE
        private var drawn: Any? = null

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth; height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == Long.MIN_VALUE) first = presentationTimeUs
                val mask = at((presentationTimeUs - first).coerceAtLeast(0) / 1e6)
                if (mask != drawn) {
                    val (w, h) = shapeSize(width, height)
                    val bitmap = draw(mask, w, h)
                    if (texture != 0) GlUtil.deleteTexture(texture)
                    texture = GlUtil.createTexture(bitmap); drawn = mask
                    bitmap.recycle()
                }
                if (under == 0) {
                    val picture = runCatching { back?.invoke() }.getOrNull(); hasUnder = picture != null
                    under = GlUtil.createTexture(picture ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)); picture?.recycle()
                }
                program.use()
                program.setSamplerTexIdUniform("uBack", under, 2)
                program.setFloatUniform("uHasBack", if (hasUnder) 1f else 0f)
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uMatte", texture, 1)
                program.setFloatsUniform("uInk", floatArrayOf(0f, 0f, 0f))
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
            runCatching { if (texture != 0) GlUtil.deleteTexture(texture); if (under != 0) GlUtil.deleteTexture(under); program.delete() }
        }
    }
}

private fun inkOf(source: String) = (Cutout.stroke(source)?.rgb ?: 0).let { floatArrayOf((it shr 16 and 255) / 255f, (it shr 8 and 255) / 255f, (it and 255) / 255f) }

/** `Cutout.source` ka ek mask, lakeer ho to uske saath (timeline ka `strokedMatte`: alpha = cheez ya lakeer, safedi = cheez). */
internal fun matteBitmap(source: String, file: String): Bitmap? {
    val raw = BitmapFactory.decodeFile(file) ?: return null; val stroke = Cutout.stroke(source) ?: return raw
    val w = raw.width; val h = raw.height; val px = IntArray(w * h).also { raw.getPixels(it, 0, w, 0, 0, w, h) }
    val line = stroke.line(IntArray(px.size) { px[it] ushr 24 }, w, h)
    val out = Bitmap.createBitmap(IntArray(px.size) { line[it] shl 24 }, w, h, Bitmap.Config.ARGB_8888).copy(Bitmap.Config.ARGB_8888, true)
    android.graphics.Canvas(out).drawBitmap(raw, 0f, 0f, null); raw.recycle()
    return out
}

/** `source` ke mask; `at` = clip ke andar ke samay par video ka second. `shader` ko aur kuchh chahiye to `more` (clip ka second, chaudai, unchai). */
@OptIn(UnstableApi::class)
internal class MatteEffect(private val source: String, private val shader: String = MATTE, private val more: GlProgram.(Float, Int, Int) -> Unit = { _, _, _ -> }, private val at: (Double) -> Double) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, shader)
        private var first = Long.MIN_VALUE
        private var loaded = ""
        private var texture = 0

        private var width = 1
        private var height = 1

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            width = inputWidth; height = inputHeight
            return Size(inputWidth, inputHeight)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                if (first == Long.MIN_VALUE) first = presentationTimeUs
                val local = (presentationTimeUs - first) / 1e6
                load(Cutout.file(source, at(local)))
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setSamplerTexIdUniform("uMatte", texture, 1)
                if (shader == MATTE) program.setFloatsUniform("uInk", inkOf(source))
                program.more(local.toFloat(), width, height)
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
            val bitmap = matteBitmap(source, file) ?: return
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

/** Body effect (`Effects.BODY`): sutra preview wala hi. */
@OptIn(UnstableApi::class)
internal fun bodyExport(kind: Int, strength: Float, source: String, at: (Double) -> Double) = MatteEffect(source, bodyGlsl(), { seconds, w, h ->
    setFloatUniform("uKind", kind.toFloat()); setFloatUniform("uTime", seconds); setFloatUniform("uMix", strength); setFloatsUniform("uSize", floatArrayOf(w.toFloat(), h.toFloat()))
}, at)

private const val CANVAS = """
precision mediump float;
uniform sampler2D uTex;
uniform sampler2D uBg;
uniform vec3 uRow0, uRow1, uColor;
uniform vec2 uCover, uBgCover;
uniform float uBlur, uHasBg;
varying vec2 vUv;
void main() {
  vec2 p = vUv * 2.0 - 1.0;
  vec3 h = vec3(p, 1.0);
  vec2 q = vec2(dot(uRow0, h), dot(uRow1, h));
  if (abs(q.x) <= 1.0 && abs(q.y) <= 1.0) { gl_FragColor = vec4(texture2D(uTex, q * 0.5 + 0.5).rgb, 1.0); return; }
  if (uHasBg > 0.5) { vec2 b = p * uBgCover * 0.5 + 0.5; gl_FragColor = vec4(texture2D(uBg, vec2(b.x, 1.0 - b.y)).rgb, 1.0); return; }
  if (uBlur <= 0.0) { gl_FragColor = vec4(uColor, 1.0); return; }
  vec2 c = p * uCover * 0.5 + 0.5;
  vec3 s = vec3(0.0);
  for (int i = 0; i < 12; i++) {
    float a = float(i) * 0.5236;
    vec2 d = vec2(cos(a), sin(a));
    s += texture2D(uTex, clamp(c + d * uBlur, 0.0, 1.0)).rgb + texture2D(uTex, clamp(c + d * uBlur * 0.5, 0.0, 1.0)).rgb;
  }
  gl_FragColor = vec4(s / 24.0 * 0.9, 1.0);
}
"""

/**
 * Canvas: `frame` (Turned) clip ko frame me bithata hai; jahan clip nahi pahunchti wahan rang ya usi clip ka dhundhla.
 * `Turned` ka matrix ulta karke har pixel ko tasveer me dhoondhte hain (ghumav / zoom / fit sab ek jaise).
 */
@OptIn(UnstableApi::class)
internal class CanvasFrame(private val frame: MatrixTransformation, private val back: org.droidhubworld.timeline.model.CanvasBack) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(VERTEX, CANVAS)
        private var cover = floatArrayOf(1f, 1f)
        private var bgCover = floatArrayOf(1f, 1f)
        private var bgTexture = 0
        private val bgSize = back.image?.let { f -> android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true; android.graphics.BitmapFactory.decodeFile(f, this) } }

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val out = frame.configure(inputWidth, inputHeight)
            if (bgSize != null && bgSize.outWidth > 0 && bgTexture == 0) {
                // bahut badi tasveer ko chhota karke (memory)
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(bgSize.outWidth, bgSize.outHeight) / 2048) }
                android.graphics.BitmapFactory.decodeFile(back.image, opts)?.let { bmp -> bgTexture = GlUtil.createTexture(bmp); bmp.recycle() }
                val ia = bgSize.outWidth.toFloat() / bgSize.outHeight; val oa = out.width.toFloat() / out.height
                bgCover = if (oa > ia) floatArrayOf(1f, ia / oa) else floatArrayOf(oa / ia, 1f)
            }
            val inAspect = inputWidth.toFloat() / inputHeight; val outAspect = out.width.toFloat() / out.height
            cover = if (outAspect > inAspect) floatArrayOf(1f, inAspect / outAspect) else floatArrayOf(outAspect / inAspect, 1f)
            return out
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            try {
                val inverse = android.graphics.Matrix()
                val m = frame.getMatrix(presentationTimeUs)
                if (!m.invert(inverse)) inverse.setTranslate(9f, 9f)   // naap 0: tasveer dikhti hi nahi, sirf peechhe ka parda
                val v = FloatArray(9).also { inverse.getValues(it) }
                val rgb = back.color?.let { Integer.parseInt(it.drop(1), 16) } ?: 0
                program.use()
                program.setSamplerTexIdUniform("uTex", inputTexId, 0)
                program.setFloatsUniform("uRow0", floatArrayOf(v[android.graphics.Matrix.MSCALE_X], v[android.graphics.Matrix.MSKEW_X], v[android.graphics.Matrix.MTRANS_X]))
                program.setFloatsUniform("uRow1", floatArrayOf(v[android.graphics.Matrix.MSKEW_Y], v[android.graphics.Matrix.MSCALE_Y], v[android.graphics.Matrix.MTRANS_Y]))
                program.setFloatsUniform("uColor", floatArrayOf((rgb shr 16 and 255) / 255f, (rgb shr 8 and 255) / 255f, (rgb and 255) / 255f))
                program.setFloatsUniform("uCover", cover)
                program.setFloatUniform("uBlur", back.amount * 0.06f)
                program.setFloatUniform("uHasBg", if (bgTexture != 0) 1f else 0f)
                program.setFloatsUniform("uBgCover", bgCover)
                program.setSamplerTexIdUniform("uBg", if (bgTexture != 0) bgTexture else inputTexId, 1)   // khali sampler par Media3 export rok deta hai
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
            runCatching { if (bgTexture != 0) GlUtil.deleteTexture(bgTexture); program.delete() }
        }
    }
}
