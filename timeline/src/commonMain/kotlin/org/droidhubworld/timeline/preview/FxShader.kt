package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.FxPass

/**
 * Pixel wale effects (blur, fisheye, VHS...): ek hi shader, `uKind` (1..19 `Effects.SPATIAL`, 22.. `Effects.MORE`) se chunta hai.
 * Sutra yahin ek jagah: preview (AGSL / SkSL) aur Android export (GLSL) isi se banate hain; makereel.py me ffmpeg wali nakal.
 * Likhavat GLSL jaisi; `S(uv)` = tasveer (uv 0..1, y upar se), `uSize` = pixel me naap, `uTime` = second.
 */
internal const val FX_CORE = """
float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
float sm(float s) { s = clamp(s, 0.0, 1.0); return s * s * (3.0 - 2.0 * s); }
vec3 blur(vec2 uv, float r) {
  vec3 acc = vec3(0.0);
  float asp = uSize.x / uSize.y;
  for (int i = 0; i < 12; i++) {
    float a = float(i) * 2.399;
    float d = sqrt((float(i) + 0.5) / 12.0) * r;
    acc += S(uv + vec2(cos(a) * d, sin(a) * d * asp)).rgb;
  }
  return acc / 12.0;
}
float sq(float v) { return v * v; }
// `n` baar second me: har beat par 1 se tezi se 0 (`fast` = kitni jaldi)
float beat(float t, float n, float fast) { return sq(1.0 - min(1.0, fract(t * n) * fast)); }
vec2 turned(vec2 d, float a) { return vec2(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)); }
vec4 fx(vec2 uv) {
  float k = uKind; float t = uTime;
  float asp = uSize.x / uSize.y;
  vec2 c = vec2(0.5, 0.5);
  vec4 base = S(uv);
  vec3 col = base.rgb;
  vec2 d = (uv - c) * vec2(asp, 1.0);
  float r = length(d);
  float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
  if (k < 1.5) {
    col = blur(uv, 0.012);
  } else if (k < 2.5) {
    vec3 b = blur(uv, 0.03);
    col = base.rgb + max(b - 0.35, 0.0) * 1.4;
  } else if (k < 3.5) {
    float m = clamp((r - 0.25) / 0.5, 0.0, 1.0);
    col = mix(base.rgb, blur(uv, 0.03), m);
  } else if (k < 4.5) {
    float f = mix(1.0, 0.65 + 0.5 * sm(r / 0.75), uMix);
    col = S(c + (uv - c) * f).rgb;
  } else if (k < 5.5) {
    vec2 u2 = uv + uMix * vec2(0.01 * sin(uv.y * 35.0 + t * 2.0), 0.01 * cos(uv.x * 35.0 + t * 2.0));
    col = S(u2).rgb * mix(vec3(1.0), vec3(0.97, 1.0, 1.04), uMix);
  } else if (k < 6.5) {
    vec2 off = (uv - c) * 0.03 * uMix;
    col = vec3(S(uv + off).r, base.g, S(uv - off).b);
  } else if (k < 7.5) {
    col = S(vec2(0.5 - abs(uv.x - 0.5), uv.y)).rgb;
  } else if (k < 8.5) {
    float w = 0.03 * sin(t * 3.0);
    col = 0.6 * base.rgb + 0.25 * S(uv + vec2(w, 0.0)).rgb + 0.15 * S(uv - vec2(w * 1.8, 0.01)).rgb;
  } else if (k < 9.5) {
    if (uv.y < 0.07 || uv.y > 0.93) col = vec3(0.0);
    col *= 1.0 - 0.03 * hash(vec2(floor(t * 12.0), 1.0));
  } else if (k < 10.5) {
    float e = 0.9 + 0.02 * sin(uv.x * 40.0) + 0.015 * sin(uv.x * 113.0 + 1.7) + 0.008 * sin(uv.x * 271.0);
    col = base.rgb * (1.0 - 0.25 * sm((uv.y - e + 0.025) / 0.025));
    if (uv.y > e) col = vec3(0.95, 0.93, 0.88);
  } else if (k < 11.5) {
    float ridge = abs(sin(uv.x * asp * 14.0 + sin(uv.y * 9.0) * 2.5) * sin(uv.y * 17.0 + sin(uv.x * asp * 8.0) * 2.0));
    col = base.rgb * (0.72 + 0.5 * ridge);
  } else if (k < 12.5) {
    vec2 cells = uSize / (min(uSize.x, uSize.y) / 9.0);
    vec2 cell = floor(uv * cells);
    col = S((cell + 0.5) / cells).rgb;
    vec2 f = fract(uv * cells);
    col *= mix(0.4, 1.0, step(0.04, f.x) * step(0.04, f.y));
  } else if (k < 13.5) {
    vec2 c0 = vec2(0.5, 0.45);
    float dist = length((uv - c0) * vec2(asp, 1.0));
    if (dist < 0.25) { col = S(c0 + (uv - c0) * mix(1.0, 0.55, uMix)).rgb * mix(1.0, 1.05, uMix); if (dist > 0.242) col = mix(col, vec3(0.95, 0.95, 0.95), uMix); }
  } else if (k < 14.5) {
    float a = (1.0 - sm(r / 0.8)) * 3.0 * sin(t * 1.2) * uMix;
    vec2 p = d;
    vec2 q = vec2(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a));
    col = S(c + vec2(q.x / asp, q.y)).rgb;
  } else if (k < 15.5) {
    float dx = uv.x - 0.5;
    float amount = (0.35 + 0.25 * sin(t * 2.0)) * uMix;
    col = S(vec2(0.5 + dx * (1.0 - amount * (1.0 - sm(abs(dx) / 0.5))), uv.y)).rgb;
  } else if (k < 16.5) {
    float u = luma;
    vec3 a0 = vec3(0.0, 0.0, 0.3); vec3 a1 = vec3(0.5, 0.0, 0.6); vec3 a2 = vec3(0.9, 0.1, 0.1); vec3 a3 = vec3(1.0, 0.9, 0.1); vec3 a4 = vec3(1.0, 1.0, 1.0);
    if (u < 0.25) col = mix(a0, a1, u / 0.25);
    else if (u < 0.5) col = mix(a1, a2, (u - 0.25) / 0.25);
    else if (u < 0.75) col = mix(a2, a3, (u - 0.5) / 0.25);
    else col = mix(a3, a4, (u - 0.75) / 0.25);
  } else if (k < 17.5) {
    float o = 0.002;
    col = vec3(S(uv + vec2(o, 0.0)).r, base.g, S(uv - vec2(o, 0.0)).b);
    col *= 0.86 + 0.14 * sin(uv.y * uSize.y * 3.14159);
    col *= 1.0 - 0.5 * clamp((r - 0.4) / 0.5, 0.0, 1.0);
    col += (hash(uv * uSize + t) - 0.5) * 0.05;
  } else if (k < 18.5) {
    float near = clamp(1.0 - abs(uv.y - fract(t * 0.15)) / 0.03, 0.0, 1.0);
    float shift = 0.04 * near + 0.002 * sin(uv.y * 200.0 + t * 20.0);
    vec2 u2 = vec2(uv.x + shift, uv.y);
    col = vec3(S(u2 + vec2(0.004, 0.0)).r, S(u2).g, S(u2 - vec2(0.004, 0.0)).b);
    col = mix(vec3(dot(col, vec3(0.299, 0.587, 0.114))), col, 0.85);
    col += (hash(vec2(uv.y * uSize.y, t)) - 0.5) * 0.05;
  } else if (k > 32.5) {
    vec2 p = turned(d, 0.03 * sin(t * 1.6) * uMix) * (1.0 - 0.07 * uMix);
    col = S(c + vec2(p.x / asp, p.y) + vec2(0.012 * sin(t * 1.1), 0.0) * uMix).rgb;
  } else if (k > 31.5) {
    vec2 off = vec2(0.006 + 0.02 * beat(t, 2.0, 2.0), 0.0) * uMix;
    col = vec3(S(uv + off).r, base.g, S(uv - off).b);
  } else if (k > 30.5) {
    col = S(c + (uv - c) / (1.0 + 0.28 * beat(t, 2.0, 1.3) * uMix)).rgb;
  } else if (k > 29.5) {
    vec2 p = turned(d, 0.045 * sin(t * 9.0) * uMix) * (1.0 - 0.09 * uMix);
    col = S(c + vec2(p.x / asp, p.y)).rgb * (1.0 - 0.14 * uMix * step(0.5, fract(t * 8.0)));
  } else if (k > 28.5) {
    float w = 0.014 * sin(r * 42.0 - t * 9.0) * uMix / max(r, 0.02);
    col = S(uv + vec2(d.x / asp, d.y) * w).rgb;
  } else if (k > 27.5) {
    float e = beat(t, 1.0, 1.0) * uMix;
    vec2 off = vec2(sin(t * 70.0), cos(t * 53.0)) * 0.03 * e;
    vec2 q = c + (uv - c) * (1.0 - 0.06 * uMix);
    col = 0.62 * S(q + off).rgb + 0.38 * S(c + (uv - c) * (1.0 - 0.06 * uMix - 0.12 * e) - off).rgb;
  } else if (k > 26.5) {
    float n = floor(t * 12.0 + 0.001);
    vec2 off = vec2(sin(n * 7.13) * 0.5 + sin(n * 3.7 + 1.0) * 0.5, cos(n * 5.31) * 0.5 + sin(n * 2.9 + 2.0) * 0.5) * 0.022 * uMix;
    col = S(c + (uv - c) * (1.0 - 0.05 * uMix) + off).rgb;
  } else if (k > 25.5) {
    col = mix(base.rgb, vec3(1.0), 0.85 * (1.0 - step(0.35, fract(t * 6.0 + 0.001))));
  } else if (k > 24.5) {
    col = base.rgb * (1.0 - 0.8 * (0.5 - 0.5 * cos(t * 5.0)));
  } else if (k > 23.5) {
    float v = beat(t + 0.0005, 4.0, 1.6);
    col = mod(floor(t * 4.0 + 0.002), 2.0) < 0.5 ? mix(base.rgb, vec3(1.0), 0.85 * v) : base.rgb * (1.0 - 0.92 * v);
  } else if (k > 22.5) {
    col = mix(base.rgb, vec3(1.0), 0.95 * beat(t + 0.0005, 1.0, 3.0));
  } else if (k > 21.5) {
    col = base.rgb * (1.0 - 0.95 * beat(t + 0.0005, 2.0, 2.2));
  } else if (k > 20.5) {
    col = S(uv / uAdd.x + (1.0 - 1.0 / uAdd.x) * uAdd.yz).rgb;
  } else if (k > 19.5) {
    col = vec3(dot(uRow0, base.rgb), dot(uRow1, base.rgb), dot(uRow2, base.rgb)) + uAdd;
  } else {
    float o = 0.012 * uMix;
    col = vec3(S(uv - vec2(o, 0.0)).r, S(uv + vec2(o, 0.0)).g, S(uv + vec2(o, 0.0)).b);
  }
  // jo jagah hilate hain wo upar hi halke hue; baaki asli tasveer me milte hain
  bool bends = (k > 3.5 && k < 6.5) || (k > 12.5 && k < 15.5) || (k > 18.5 && k < 21.5) || k > 26.5;
  if (!bends) col = mix(base.rgb, col, uMix);
  return vec4(clamp(col, 0.0, 1.0), base.a);
}
"""

/** SkSL / AGSL: `vec` -> `float`. */
internal fun fxSksl(): String = """
uniform shader content;
uniform float uKind; uniform float uTime; uniform float uMix; uniform float2 uSize;
uniform float3 uRow0; uniform float3 uRow1; uniform float3 uRow2; uniform float3 uAdd;
float4 S(float2 uv) { return float4(content.eval(clamp(uv, 0.0, 1.0) * uSize)); }
""" + FX_CORE.replace("vec2", "float2").replace("vec3", "float3").replace("vec4", "float4") + """
half4 main(float2 p) { return half4(fx(p / uSize)); }
"""

/** GLSL ES 2.0 (Media3): texture ka y neeche se, isliye ultaya. */
fun fxGlsl(): String = """
precision highp float;
uniform sampler2D uTex;
uniform float uKind; uniform float uTime; uniform float uMix; uniform vec2 uSize;
uniform vec3 uRow0; uniform vec3 uRow1; uniform vec3 uRow2; uniform vec3 uAdd;
varying vec2 vUv;
vec4 S(vec2 uv) { uv = clamp(uv, 0.0, 1.0); return texture2D(uTex, vec2(uv.x, 1.0 - uv.y)); }
""" + FX_CORE + """
void main() { gl_FragColor = fx(vec2(vUv.x, 1.0 - vUv.y)); }
"""

/** Preview me pixel effect; null = is platform / Android version par nahi dikhta (export me lagta hai). */
internal fun fxEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float = 1f): RenderEffect? = passEffect(FxPass(kind, seconds, strength), width, height)

internal expect fun passEffect(pass: FxPass, width: Float, height: Float): RenderEffect?
