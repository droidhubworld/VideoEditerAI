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
vec3 gray3(float l) { return vec3(l, l, l); }
float edge(float r, float a, float w) { return clamp((r - a) / w, 0.0, 1.0); }
// Purani film aur noise (uKind 34..45): rang -> `m` se guna (kinare, jhilmil) -> `a` jod (daane, kharonch). Daane 640 kataaron ki jaali me, taaki har naap par ek se.
vec3 film(vec2 uv, float k, float t, float asp) {
  vec2 cells = vec2(floor(640.0 * asp), 640.0);
  vec2 cell = floor(uv * cells);
  vec2 q = (cell + 0.5) / cells;
  float n = floor(t * 12.0 + 0.001);
  float s = floor(t * 24.0 + 0.001) * 3.17;
  float g = hash(cell + vec2(s, s * 1.3)) - 0.5;
  float r = length((uv - 0.5) * vec2(asp, 1.0));
  vec3 b = S(uv).rgb;
  float l = dot(b, vec3(0.299, 0.587, 0.114));
  float j = floor(t * 3.0 + 0.001);
  float marks = abs(q.x - 0.5 - 0.42 * sin(j * 7.3 + 1.0)) < 0.002 ? 0.3 * (0.6 + 0.4 * sin(q.y * 9.0 + j)) : 0.0;
  vec2 p1 = q - vec2(0.5 + 0.45 * sin(n * 3.1), 0.5 + 0.45 * sin(n * 5.7 + 2.0));
  vec2 p2 = q - vec2(0.5 + 0.45 * sin(n * 4.3 + 1.0), 0.5 + 0.45 * sin(n * 2.9));
  if (abs(p1.x) < 0.006 && abs(p1.y) < 0.004) marks -= 0.5;
  if (abs(p2.x) < 0.005 && abs(p2.y) < 0.004) marks += 0.45;
  vec3 col = b; float m = 1.0; vec3 a = vec3(0.0, 0.0, 0.0);
  if (k < 34.5) {
    col = gray3(l * 1.25 - 0.1); m = (1.0 - 0.6 * edge(r, 0.2, 0.42)) * (1.0 - 0.16 * (0.5 + 0.5 * sin(n * 5.1))); a = gray3(0.2 * g + marks);
  } else if (k < 35.5) {
    col = blur(uv, 0.012) * 0.86 + vec3(0.13, 0.10, 0.07); a = gray3(0.3 * edge(r, 0.25, 0.4) + 0.05 * g);
  } else if (k < 36.5) {
    col = b * vec3(1.06, 0.98, 0.8) + vec3(0.03, 0.02, 0.02); m = 1.0 - 0.34 * (0.5 + 0.5 * sin(n * 4.7) * sin(n * 2.1 + 1.0)); a = gray3(0.1 * g);
  } else if (k < 37.5) {
    col = 0.2 * b + 0.8 * l * vec3(1.07, 0.86, 0.55) + vec3(0.03, 0.02, 0.0); m = (1.0 - 0.75 * edge(r, 0.18, 0.4)) * (1.0 - 0.08 * (0.5 + 0.5 * sin(n * 6.3))); a = gray3(0.13 * g + marks);
  } else if (k < 38.5) {
    col = gray3(l * 1.5 - 0.27); m = 1.0 - 0.5 * edge(r, 0.25, 0.4); a = gray3(0.34 * g);
  } else if (k < 39.5) {
    float v = beat(t + 0.0005, 2.0, 1.2);
    col = gray3(l * 1.2 - 0.1); a = gray3((0.06 + 0.42 * v) * g + 0.16 * v);
  } else if (k < 40.5) {
    float row = hash(vec2(cell.y, s)) - 0.5;
    float wide = hash(vec2(floor(cell.x / 16.0) + s, cell.y)) - 0.3;
    float band = clamp(1.0 - abs(q.y - fract(t * 0.35)) / 0.05, 0.0, 1.0);
    col = vec3(S(uv + vec2(0.003, 0.0)).r, b.g, S(uv - vec2(0.003, 0.0)).b);
    a = gray3(0.1 * row + 0.1 * g + 0.75 * band * wide);
  } else if (k < 41.5) {
    a = 0.4 * vec3(g, hash(cell + vec2(s + 11.0, s)) - 0.5, hash(cell + vec2(s, s + 23.0)) - 0.5);
  } else if (k < 42.5) {
    col = b * vec3(0.8, 0.9, 0.88) + vec3(0.1, 0.09, 0.12); a = gray3(0.26 * (hash(floor(cell / 2.0) + vec2(s, s * 1.3)) - 0.5));
  } else if (k < 43.5) {
    float glow = sq(clamp(1.0 - length(vec2((q.x - 1.02 + 0.25 * sin(t * 0.9)) * 0.8, q.y - 0.35 - 0.3 * sin(t * 0.7))) / 0.62, 0.0, 1.0));
    a = glow * vec3(1.1, 0.5, 0.14) + 0.18 * g;
  } else if (k < 44.5) {
    col = b * 1.15 - 0.2; m = 1.0 - 0.7 * edge(r, 0.15, 0.4); a = gray3(0.22 * g);
  } else {
    // frame atak kar upar-neeche kudta hai: do frame ke beech kaali lakeer
    float turn = mod(n, 10.0);
    float y = uv.y + uMix * ((turn < 0.5 ? 0.16 : turn < 1.5 ? 0.07 : 0.0) + 0.006 * (1.0 + sin(n * 3.7)));
    y = fract(y * 0.99999);
    col = S(vec2(uv.x, y)).rgb * (y < 0.012 ? 1.0 - uMix : 1.0);
    m = 1.0 - uMix * 0.12 * (0.5 + 0.5 * sin(n * 5.1)); a = gray3(uMix * (0.08 * g + marks));
  }
  return col * m + a;
}
float L(vec2 uv) { return dot(S(uv).rgb, vec3(0.299, 0.587, 0.114)); }
float rnd(float v) { return fract(sin(v) * 43.7); }
// Black & white (uKind 46..55). `e` = rekhayein: 1/640 unchai ke fasle par ujale ka farq.
vec3 mono(vec2 uv, float k, float t, float asp) {
  float l = L(uv);
  vec2 o = vec2(1.0 / (640.0 * asp), 1.0 / 640.0);
  float n = floor(t * 12.0 + 0.001);
  float r = length((uv - 0.5) * vec2(asp, 1.0));
  if (k < 46.5) return gray3((l - 0.5) * 1.4 + 0.5);
  if (k < 49.5) {
    float e = abs(L(uv + vec2(o.x, 0.0)) - L(uv - vec2(o.x, 0.0))) + abs(L(uv + vec2(0.0, o.y)) - L(uv - vec2(0.0, o.y)));
    if (k < 47.5) {
      float d = length(fract(uv * vec2(asp, 1.0) * 160.0) - 0.5);
      return gray3(clamp((d - 0.72 * (1.0 - l) + 0.08) * 8.0, 0.0, 1.0) - 1.6 * e);
    }
    if (k < 48.5) {
      float x = uv.x * asp + uv.y;
      return gray3(1.0 - (l < 0.4 ? 0.3 : 0.0) * (fract(x * 137.0) < 0.3 ? 1.0 : 0.0) - (l < 0.2 ? 0.35 : 0.0) - 3.0 * e);
    }
    return gray3(0.16 * l + 3.0 * e * (0.75 + 0.25 * sin(t * 20.0)));
  }
  if (k < 50.5) {
    float c = clamp((l - 0.5) * 1.3 + 0.5, 0.0, 1.0);
    return gray3(fract(t * 3.0 + 0.001) < 0.17 ? 1.0 - c : c);
  }
  if (k < 51.5) {
    vec2 cells = vec2(floor(640.0 * asp), 640.0);
    vec2 cell = floor(uv * cells);
    float s = floor(t * 24.0 + 0.001) * 3.17;
    float band = clamp(1.0 - abs((cell.y + 0.5) / 640.0 - fract(t * 0.35)) / 0.05, 0.0, 1.0);
    float c = dot(vec3(S(uv + vec2(0.0083, 0.0)).r, S(uv).g, S(uv - vec2(0.0083, 0.0)).b), vec3(0.299, 0.587, 0.114));
    return gray3(c * 1.15 - 0.05 + 0.14 * (hash(vec2(cell.y, s)) - 0.5) + 0.1 * (hash(cell + vec2(s, s * 1.3)) - 0.5) + 0.75 * band * (hash(vec2(floor(cell.x / 16.0) + s, cell.y)) - 0.3));
  }
  if (k < 52.5) {
    float row = floor(uv.y * 24.0); float m = floor(t * 8.0 + 0.001);
    float go = fract(t * 1.5 + 0.001) < 0.5 && rnd(row * 1.7 + m * 2.3) > 0.6 ? 0.3 * (rnd(row * 2.9 + m * 1.1 + 5.0) - 0.5) : 0.0;
    return gray3((L(vec2(uv.x + go, uv.y)) - 0.5) * 1.3 + 0.5);
  }
  if (k < 53.5) {
    float c = dot(blur(uv, 0.012), vec3(0.299, 0.587, 0.114)) + 0.07 * sin((uv.x * asp * 0.6 + uv.y) * 260.0 + 6.0 * sin(uv.y * 21.0));
    return gray3((floor(clamp(c, 0.0, 1.0) * 5.0 + 0.5) / 5.0 - 0.5) * 1.15 + 0.5);
  }
  if (k < 54.5) {
    vec2 w = vec2(0.09 * cos(t * 1.3), 0.035 * sin(t * 1.7));
    return gray3((0.5 * l + 0.3 * L(uv + w) + 0.2 * L(uv - w * 1.7) - 0.5) * 1.6 + 0.5);
  }
  vec2 b = abs(uv - 0.5) * vec2(asp, 1.0) - vec2(0.5 * asp - 0.09, 0.41);
  float away = length(max(b, vec2(0.0, 0.0))) - 0.05;
  vec2 cells = vec2(floor(640.0 * asp), 640.0);
  float s = floor(t * 24.0 + 0.001) * 3.17;
  return gray3((l * 1.2 - 0.05) * (1.0 - clamp(away / 0.02, 0.0, 1.0)) * (1.0 - 0.4 * edge(r, 0.15, 0.4)) * (1.0 - 0.14 * (0.5 + 0.5 * sin(n * 5.1))) + 0.14 * (hash(floor(uv * cells) + vec2(s, s * 1.3)) - 0.5));
}
// Do rekhaon ke beech ka ujala: 0 door, 1 paas
float near1(float d, float w) { return clamp(1.0 - abs(d) / w, 0.0, 1.0); }
float disc(vec2 p, float rad) { return clamp((rad - length(p)) / 0.012, 0.0, 1.0); }
float fog(vec2 q, float t) { return 0.5 + 0.5 * sin(q.x * 5.0 + t * 0.5 + 1.5 * sin(q.y * 7.0 - t * 0.3)) * sin(q.y * 6.0 - t * 0.4 + 1.2 * sin(q.x * 4.0)); }
// Blur (56..62), roshni (63..73), dhundh (74..76). `g` = jodne wali roshni.
vec3 glow(vec2 uv, float k, float t, float asp) {
  vec2 c = vec2(0.5, 0.5);
  vec2 d = (uv - c) * vec2(asp, 1.0);
  float r = length(d);
  vec3 b = S(uv).rgb;
  vec3 g = vec3(0.0, 0.0, 0.0);
  if (k < 56.5) {
    vec3 s = blur(uv, 0.012); float l = dot(s, vec3(0.299, 0.587, 0.114));
    return (0.35 * s + gray3(0.65 * l)) * 1.35 - 0.08 + 0.9 * max(l - 0.55, 0.0);
  }
  if (k < 57.5) return mix(b, blur(uv, 0.03), edge(r, 0.18, 0.2)) + 0.3 * near1(r - 0.3, 0.1) * vec3(1.0, 0.9, 0.75);
  if (k < 61.5 && (k < 58.5 || k > 59.5)) {
    // ghumav (galaxy) ya zoom ke solah kadam ka ausat
    for (int i = 0; i < 16; i++) {
      vec2 p = k > 59.5 && k < 60.5 ? turned(d, 0.018 * float(i) - 0.135) * 0.93 : d * pow(0.99, float(i));
      g += S(c + vec2(p.x / asp, p.y)).rgb;
    }
    g /= 16.0;
    if (k < 58.5) return g;
    if (k < 60.5) return g * vec3(0.92, 0.86, 1.12) + vec3(0.02, 0.0, 0.06);
    return mix(b, g, beat(t + 0.0005, 2.0, 1.3));
  }
  if (k < 59.5) {
    for (int i = 0; i < 16; i++) g += S(uv + vec2(0.005 * (float(i) - 7.5), 0.0)).rgb;
    return g / 16.0;
  }
  if (k < 62.5) return mix(b, blur(uv, 0.03) * 0.9 + 0.06, edge(length(d - vec2(0.06 * sin(t * 0.8), 0.05 * cos(t * 0.6))), 0.16, 0.24));
  if (k < 63.5) {
    float a1 = sq(clamp(1.0 - length(vec2((uv.x - 0.05 - 0.2 * sin(t * 0.8)) * 0.8, uv.y - 0.85 + 0.1 * cos(t * 0.6))) / 0.75, 0.0, 1.0));
    float a2 = sq(clamp(1.0 - length(vec2((uv.x - 0.95) * 0.8, uv.y - 0.15 - 0.1 * sin(t * 0.7))) / 0.5, 0.0, 1.0));
    return b + a1 * vec3(1.1, 0.42, 0.1) + a2 * vec3(0.5, 0.16, 0.26);
  }
  if (k < 65.5) {
    vec2 p = k < 64.5 ? (uv - vec2(0.12, -0.08)) * vec2(asp, 1.0) : (uv - vec2(0.95, -0.1)) * vec2(asp, 1.0);
    float a = atan(p.y, p.x); float far = clamp(1.0 - length(p) / 1.25, 0.0, 1.0);
    if (k < 64.5) return b * 0.9 + 0.75 * far * max(0.0, 0.35 + 0.5 * sin(a * 21.0 + 2.0 * sin(t * 0.5)) + 0.25 * sin(a * 47.0 - t * 0.7)) * vec3(1.0, 0.92, 0.72);
    return b * 0.94 + 0.7 * far * max(0.0, sin(a * 43.0 + t * 0.6) * sin(a * 19.0 - t * 0.4)) * vec3(0.95, 0.97, 1.0);
  }
  if (k < 66.5) {
    float w = sq(near1(uv.x + 0.5 - 2.0 * fract(t / 1.6 + 0.0003), 0.5));
    return b * (0.5 + 0.9 * w) + 0.6 * w;
  }
  if (k < 67.5) return b + 0.95 * sq(near1(uv.x + 0.6 * uv.y + 0.3 - 2.2 * fract(t / 1.4 + 0.0003), 0.2));
  if (k < 68.5) return b + 0.6 * (0.5 - 0.5 * cos(t * 4.0)) * clamp(1.0 - r / 0.7, 0.0, 1.0) * vec3(1.0, 0.94, 0.8);
  if (k < 69.5) return b * 0.85 + 0.95 * sq(clamp(1.0 - length(vec2((uv.x - 0.5) * asp, uv.y - 0.1)) / 0.62, 0.0, 1.0)) * vec3(1.0, 0.96, 0.88);
  if (k < 70.5) {
    vec2 s = vec2(0.76 + 0.05 * sin(t * 0.6), 0.17 + 0.02 * cos(t * 0.5));
    vec2 p = (uv - s) * vec2(asp, 1.0); vec2 m = (c - s) * vec2(asp, 1.0);
    g = 1.15 * sq(clamp(1.0 - length(p) / 0.36, 0.0, 1.0)) * vec3(1.0, 0.85, 0.55) + 0.5 * near1(uv.y - s.y, 0.025) * near1(uv.x - s.x, 0.7) * vec3(1.0, 0.9, 0.8);
    g += 0.17 * disc(p - m * 1.4, 0.045) * vec3(0.5, 1.0, 0.7) + 0.13 * disc(p - m * 1.9, 0.08) * vec3(1.0, 0.6, 0.4) + 0.2 * disc(p - m * 2.35, 0.03) * vec3(0.6, 0.7, 1.0);
    return b + g;
  }
  if (k < 71.5) return b * vec3(1.1, 1.04, 0.84) + vec3(0.04, 0.03, 0.0) + 1.5 * max(blur(uv, 0.03) - 0.4, 0.0) * vec3(1.05, 0.95, 0.65);
  if (k < 72.5) {
    for (int i = 0; i < 7; i++) {
      float n = float(i); float x = fract(0.31 + n * 0.137 + t * (0.03 + 0.012 * mod(n, 3.0)));
      float a = 0.34 * sin(3.14159 * x) * (0.65 + 0.35 * sin(t * 1.5 + n * 1.9));
      vec2 p = (uv - vec2(x, 0.12 + 0.76 * fract(n * 0.41 + 0.2) + 0.02 * sin(t * 0.8 + n))) * vec2(asp, 1.0);
      g += a * disc(p, 0.045 + 0.022 * mod(n, 4.0)) * (mod(n, 2.0) < 0.5 ? vec3(1.0, 0.82, 0.5) : vec3(1.0, 0.55, 0.7));
    }
    return b + g;
  }
  if (k < 73.5) {
    vec2 o = vec2(1.0 / (640.0 * asp), 1.0 / 640.0);
    float e = abs(L(uv + vec2(o.x, 0.0)) - L(uv - vec2(o.x, 0.0))) + abs(L(uv + vec2(0.0, o.y)) - L(uv - vec2(0.0, o.y)));
    return b * 0.8 + min(2.6 * e, 1.0) * (0.75 + 0.25 * sin(t * 6.0)) * vec3(0.25, 0.8, 1.0);
  }
  if (k < 74.5) return (0.25 * b + gray3(0.75 * dot(b, vec3(0.299, 0.587, 0.114)))) * 0.78 + 0.42 * fog(uv, t) * edge(r, 0.08, 0.45);
  if (k < 75.5) return b + 0.8 * fog(uv, t) * clamp(abs(uv.y - 0.45) * 2.4 - 0.25, 0.0, 1.0) * vec3(1.0, 0.94, 0.98);
  return mix(b, vec3(1.0, 1.0, 1.0), edge(r, 0.55 - 0.75 * (0.5 - 0.5 * cos(t * 2.6)), 0.4));
}
vec4 fx(vec2 uv) {
  float k = uKind; float t = uTime;
  float asp = uSize.x / uSize.y;
  vec2 c = vec2(0.5, 0.5);
  vec4 base = S(uv);
  vec3 col = base.rgb;
  vec2 d = (uv - c) * vec2(asp, 1.0);
  float r = length(d);
  float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
  if (k > 55.5) {
    col = glow(uv, k, t, asp);
  } else if (k > 45.5) {
    col = mono(uv, k, t, asp);
  } else if (k > 33.5) {
    col = film(uv, k, t, asp);
  } else if (k < 1.5) {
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
  bool bends = (k > 3.5 && k < 6.5) || (k > 12.5 && k < 15.5) || (k > 18.5 && k < 21.5) || (k > 26.5 && k < 33.5) || (k > 44.5 && k < 45.5);
  if (!bends) col = mix(base.rgb, col, uMix);
  return vec4(clamp(col, 0.0, 1.0), base.a);
}
"""

/** SkSL / AGSL: `vec` -> `float`. `uAt` se `uSize` = asar ka dabba (pixel): uske bahar tasveer jaisi ki taisi, warna Android par kinare ka rang poore parde par khinch jata tha. `S` aadha pixel andar rukta hai: theek kinare par bahar ka khaali (kaala) rang mil jata tha. */
internal fun fxSksl(group: Int = 0): String = """
uniform shader content;
uniform float uKind; uniform float uTime; uniform float uMix; uniform float2 uSize; uniform float2 uAt;
uniform float3 uRow0; uniform float3 uRow1; uniform float3 uRow2; uniform float3 uAdd;
float4 S(float2 uv) { return float4(content.eval(clamp(uv * uSize, float2(0.5), uSize - 0.5) + uAt)); }
""" + fxCore(group).replace("vec2", "float2").replace("vec3", "float3").replace("vec4", "float4") + """
half4 main(float2 p) {
  float2 q = (p - uAt) / uSize;
  if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) return content.eval(p);
  float4 c = fx(q);
  return half4(min(c.rgb, c.a), c.a);
}
"""

/**
 * GLSL ES 2.0. `bare` = Bitmap par (overlay ki animation): texture upar se hi, aur nateeja paardarshita ke saath.
 * Warna Media3 ka frame: texture ka y neeche se; animation me jahan khula nahi wahan `uBack` (Canvas ka background; `uHasBack` 0 = kaala).
 */
fun fxGlsl(group: Int = 0, bare: Boolean = false): String = """
precision highp float;
uniform sampler2D uTex;
uniform float uKind; uniform float uTime; uniform float uMix; uniform vec2 uSize;
uniform vec3 uRow0; uniform vec3 uRow1; uniform vec3 uRow2; uniform vec3 uAdd;
varying vec2 vUv;
""" + (if (!bare) """uniform vec4 uBox;
vec4 S(vec2 uv) { uv = uBox.xy + clamp(uv, 0.5 / uSize, 1.0 - 0.5 / uSize) * uBox.zw; return texture2D(uTex, vec2(uv.x, 1.0 - uv.y)); }
""" else """vec4 S(vec2 uv) { uv = clamp(uv, 0.0, 1.0); return texture2D(uTex, uv); }
""") + """""" + fxCore(group) + if (bare) """
void main() { vec4 c = fx(vUv); gl_FragColor = vec4(min(c.rgb, vec3(c.a)), c.a); }
""" else if (opens(group)) """
uniform sampler2D uBack;
uniform float uHasBack;
void main() { vec2 p = vec2(vUv.x, 1.0 - vUv.y); vec2 q = (p - uBox.xy) / uBox.zw;
  if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) { gl_FragColor = vec4(texture2D(uTex, vUv).rgb, 1.0); return; }
  vec4 c = fx(q); gl_FragColor = vec4(c.rgb + texture2D(uBack, p).rgb * (1.0 - c.a) * uHasBack, 1.0); }
""" else """
void main() { vec2 q = (vec2(vUv.x, 1.0 - vUv.y) - uBox.xy) / uBox.zw;
  if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) gl_FragColor = texture2D(uTex, vUv); else gl_FragColor = fx(q); }
"""

/** Phone export me naye transition ka parda: `uTex` = chalti tasveer (y neeche se), `uOther` = doosri clip ka ruka frame (bitmap, y upar se). `uLeaving` = chalti wali jaati clip hai. */
fun veilGlsl(group: Int): String = """
precision highp float;
uniform sampler2D uTex; uniform sampler2D uOther; uniform float uLeaving; uniform float uOn;
uniform float uKind; uniform float uTime; uniform float uMix; uniform vec2 uSize;
uniform vec3 uRow0; uniform vec3 uRow1; uniform vec3 uRow2; uniform vec3 uAdd;
varying vec2 vUv;
vec4 S(vec2 uv) { uv = clamp(uv, 0.5 / uSize, 1.0 - 0.5 / uSize); return uLeaving > 0.5 ? texture2D(uTex, vec2(uv.x, 1.0 - uv.y)) : texture2D(uOther, uv); }
""" + fxCore(group) + """
void main() {
  vec3 now = texture2D(uTex, vUv).rgb;
  if (uOn < 0.5) { gl_FragColor = vec4(now, 1.0); return; }
  vec2 p = vec2(vUv.x, 1.0 - vUv.y);
  vec4 v = fx(p);
  vec3 under = uLeaving > 0.5 ? texture2D(uOther, p).rgb : now;
  gl_FragColor = vec4(min(v.rgb, vec3(v.a)) + under * (1.0 - v.a), 1.0);
}
"""

/** Preview me pixel effect; null = is platform / Android version par nahi dikhta (export me lagta hai). */
internal fun fxEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float = 1f, left: Float = 99f): RenderEffect? =
    passEffect(org.droidhubworld.timeline.model.Pro.of(kind)?.let { FxPass(kind, seconds, strength, it.values, left = left) } ?: FxPass(kind, seconds, strength), width, height)

internal expect fun passEffect(pass: FxPass, width: Float, height: Float): RenderEffect?
