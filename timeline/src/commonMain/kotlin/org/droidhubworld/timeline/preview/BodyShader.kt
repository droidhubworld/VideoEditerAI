package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect

/**
 * Body effects (`Effects.BODY`, `uKind` 1..6): insaan ke mask se uske peechhe / charon taraf chamak, nakal, bijli...
 * `FxShader` ki tarah sutra ek jagah: preview (AGSL / SkSL) aur Android export (GLSL); makereel.py me `body_graph` uski ffmpeg wali nakal.
 * `S(uv)` = tasveer, `M(uv)` = mask 0..1 (dono uv 0..1, y upar se); `u` se leti video me bhi naap unchai ke hisaab se.
 */
internal const val BODY_CORE = """
float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
float tri(float v) { return abs(fract(v) - 0.5) * 4.0 - 1.0; }
float halo(vec2 uv, float r) {
  float acc = 0.0; float asp = uSize.x / uSize.y;
  for (int i = 0; i < 20; i++) {
    float a = float(i) * 2.399;
    float d = sqrt((float(i) + 0.5) / 20.0) * r;
    acc += M(uv + vec2(cos(a) * d, sin(a) * d * asp));
  }
  return acc / 20.0;
}
vec4 over(vec4 under, vec3 c, float a) { a = clamp(a, 0.0, 1.0); return vec4(mix(under.rgb, c, a), a + under.a * (1.0 - a)); }
vec4 body(vec2 uv) {
  float k = uKind; float t = uTime; float asp = uSize.x / uSize.y;
  float u = 1.0 / max(asp, 1.0);
  vec4 base = S(uv); float m = M(uv);
  vec4 under = base; vec4 man = base;
  if (k < 1.5) {
    under = over(under, vec3(1.0, 0.78, 0.12), halo(uv, 0.08 * u) * 2.0 * (0.8 + 0.2 * sin(t * 4.0)));
    under = over(under, vec3(1.0), (halo(uv, 0.014 * u) - 0.1) * 5.0);
  } else if (k < 2.5) {
    for (int i = 0; i < 2; i++) {
      float side = (i == 0 ? -0.26 : 0.26) * u;
      vec2 p = vec2((uv.x - 0.5 - side) / 0.9 + 0.5, (uv.y - 1.0) / 0.9 + 1.0);
      if (p.x > 0.0 && p.x < 1.0 && p.y > 0.0) { vec4 c = S(p); under = over(under, c.rgb, M(p) * c.a); }
    }
  } else if (k < 3.5) {
    float h = halo(uv, 0.12 * u); float tick = floor(t * 10.0);
    float q = h + 0.09 * tri(uv.y * 7.0 + hash(vec2(tick, 1.0))) + 0.06 * tri(uv.x * asp * 19.0 + uv.y * 11.0 + hash(vec2(tick, 2.0)));
    under = over(under, vec3(0.2, 0.45, 1.0), h * 1.3);
    under = over(under, vec3(0.85, 0.95, 1.0), 1.4 - abs(q - 0.2) * 30.0);
  } else if (k < 4.5) {
    float scan = 0.72 + 0.28 * step(0.4, fract(uv.y * 70.0 - t * 2.0));
    float flick = 0.9 + 0.1 * hash(vec2(floor(t * 12.0), 3.0));
    float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
    under = vec4(base.rgb * vec3(0.4, 0.45, 0.6), base.a);
    under = over(under, vec3(1.0, 0.2, 0.75), M(uv - vec2(0.014 * u, 0.0)) * 0.7);
    under = over(under, vec3(0.1, 0.85, 1.0), halo(uv, 0.03 * u) * 0.9);
    man = vec4((vec3(0.02, 0.16, 0.24) + luma * vec3(0.35, 0.95, 1.05)) * scan * flick, 1.0) * base.a;
  } else if (k < 5.5) {
    float h = halo(uv, 0.14 * u);
    under = over(under, vec3(1.0, 0.7, 0.9), h * 0.45);
    under = mix(under, man, m); man = under;
    for (int i = 0; i < 2; i++) {
      vec2 g = uv * vec2(asp, 1.0) * (i == 0 ? 12.0 : 20.0) + vec2(0.0, t * (i == 0 ? 0.5 : 0.9));
      vec2 cell = floor(g) + float(i) * 31.0; float pick = hash(cell);
      vec2 f = fract(g) - 0.5 - 0.5 * (vec2(hash(cell + 3.1), hash(cell + 5.7)) - 0.5);
      float star = clamp(1.0 - length(f) * 4.0, 0.0, 1.0) * clamp(1.2 - abs(f.x * f.y) * 900.0, 0.0, 1.0) + clamp(1.0 - length(f) * 12.0, 0.0, 1.0);
      man = over(man, vec3(1.0, 0.95, 0.7), star * 1.6 * abs(sin(t * 2.0 + pick * 20.0)) * step(0.4, pick) * clamp(h * 6.0, 0.0, 1.0));
    }
    under = man;
  } else {
    for (int i = 5; i > 0; i--) {
      float n = float(i);
      vec3 c = i == 5 ? vec3(0.45, 0.2, 1.0) : i == 4 ? vec3(0.1, 0.5, 1.0) : i == 3 ? vec3(0.0, 0.95, 0.9) : i == 2 ? vec3(1.0, 0.85, 0.1) : vec3(1.0, 0.2, 0.6);
      under = over(under, c, M(uv - vec2(0.03 * u * n * sin(t * 1.6), 0.006 * n)) * 0.75);
    }
  }
  return mix(base, mix(under, man, m), uMix);
}
"""

/** `uCover` = mask ka dikhta hissa (tasveer frame bharne ke liye kati ho to). */
internal fun bodySksl(): String = ("""
uniform shader content; uniform shader matte;
uniform float uKind; uniform float uTime; uniform float uMix; uniform float2 uSize; uniform float2 uCover; uniform float2 uMatte;
float4 S(float2 uv) { return float4(content.eval(clamp(uv, 0.0, 1.0) * uSize)); }
float M(float2 uv) { return float(matte.eval((0.5 + (clamp(uv, 0.0, 1.0) - 0.5) * uCover) * uMatte).a); }
""" + BODY_CORE.replace("vec2", "float2").replace("vec3", "float3").replace("vec4", "float4") + """
half4 main(float2 p) {
  if (p.x < 0.0 || p.y < 0.0 || p.x > uSize.x || p.y > uSize.y) return content.eval(p);
  return half4(body(p / uSize));
}
""").replace("for (int i = 5; i > 0; i--)", "for (int i = 5; i > 0; --i)")

/** GLSL ES 2.0 (Media3); mask ki tasveer ka y upar se. `bare` = Bitmap par (overlay): dono upar se, nateeja paardarshi; `uCrop` = mask ka kata hissa. */
fun bodyGlsl(bare: Boolean = false): String = """
precision highp float;
uniform sampler2D uTex; uniform sampler2D uMatte;
uniform float uKind; uniform float uTime; uniform float uMix; uniform vec2 uSize;
varying vec2 vUv;
""" + (if (bare) """uniform vec4 uCrop;
vec4 S(vec2 uv) { return texture2D(uTex, clamp(uv, 0.0, 1.0)); }
float M(vec2 uv) { return texture2D(uMatte, uCrop.xy + clamp(uv, 0.0, 1.0) * uCrop.zw).a; }
""" else """vec4 S(vec2 uv) { uv = clamp(uv, 0.0, 1.0); return texture2D(uTex, vec2(uv.x, 1.0 - uv.y)); }
float M(vec2 uv) { return texture2D(uMatte, clamp(uv, 0.0, 1.0)).a; }
""") + BODY_CORE + if (bare) "void main() { gl_FragColor = body(vUv); }" else "void main() { gl_FragColor = vec4(body(vec2(vUv.x, 1.0 - vUv.y)).rgb, 1.0); }"

/** Preview me body effect; null = is platform / Android version par nahi dikhta (export me lagta hai). */
internal expect fun bodyEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float, matte: ImageBitmap): RenderEffect?

/** Frame bharne ke liye kati tasveer me mask ka dikhta hissa. */
internal fun matteCover(matte: ImageBitmap, width: Float, height: Float): Pair<Float, Float> {
    val whole = matte.width.toFloat() / matte.height; val box = width / height
    return if (whole > box) box / whole to 1f else 1f to whole / box
}

/** Overlay ke kate hisse jitna mask (body effect overlay ke dikhne wale dabbe par chalta hai). */
internal fun ImageBitmap.part(cut: org.droidhubworld.timeline.model.CropRect): ImageBitmap {
    if (cut.isFull) return this
    val x = (width * cut.x).toInt().coerceIn(0, width - 1); val y = (height * cut.y).toInt().coerceIn(0, height - 1)
    val w = (width * cut.w).toInt().coerceIn(1, width - x); val h = (height * cut.h).toInt().coerceIn(1, height - y)
    return ImageBitmap(w, h).also { out -> androidx.compose.ui.graphics.Canvas(out).drawImageRect(this, androidx.compose.ui.unit.IntOffset(x, y), androidx.compose.ui.unit.IntSize(w, h), androidx.compose.ui.unit.IntOffset.Zero, androidx.compose.ui.unit.IntSize(w, h), androidx.compose.ui.graphics.Paint()) }
}
