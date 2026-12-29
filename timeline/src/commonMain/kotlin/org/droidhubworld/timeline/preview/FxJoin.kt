package org.droidhubworld.timeline.preview

/**
 * Naye transitions ke hisse (`JoinPro.RECIPES` inhe jodta hai). Do kadam:
 *  1. PARDA (`JOIN_FIELDS` + `joinCore`): jaati clip kahan tak dikhe, kis aakar me, kinara kaisa. Sirf jaati clip ki parat par chalta hai, neeche aati clip.
 *  2. CHAAL (`JOIN_MOVES`, ya `FxPro.kt` ki harkat / roop / parat): dono milkar bani poori tasveer par; beech (p = .5) me sabse zyada, siron par shoonya.
 * SUTRA SIRF YAHAN: makereel.py ka code isi se (`python3 scripts/fx_to_python.py`), likhavat wahi bandhi hui jo `FxPro.kt` me.
 *
 * Field: `p` (0..1 kitna guzra), `x y` (0..1), `cx cy q` beech se doori (unchai = 1), `asp`, maan `a1..a4`; nateeja `d`: jaati clip wahan jahan d > 0. p = 0 par poori, p = 1 par bilkul nahi.
 */
internal const val JOIN_FIELDS = """
== cut
d = 0.5 - p;
== line
float u = cx * cos(a1) + cy * sin(a1);
float v = -cx * sin(a1) + cy * cos(a1);
float far = 0.5 * (asp * abs(cos(a1)) + abs(sin(a1))) + abs(a2) + a4;
float w = a2 * pk(step(0.0, a3), 0.65 * sin(v * a3 * 6.2832 + p * 5.0) + 0.35 * sin(v * a3 * 13.3 + 2.0 - p * 7.0), abs(fract(v * abs(a3)) - 0.5) * 4.0 - 1.0);
d = u + w + a4 * (fb(v * 7.0 + 3.0, u * 3.0 + 5.0) - 0.5) * 2.0 - mix(-far, far, p);
== split
float u = cx * cos(a1) + cy * sin(a1);
float v = -cx * sin(a1) + cy * cos(a1);
float far = 0.5 * (asp * abs(cos(a1)) + abs(sin(a1))) + abs(a2);
float w = a2 * pk(step(0.0, a4), sin(v * a4 * 6.2832 + p * 4.0) * 0.5 - 0.5, (fb(v * 7.0 + 3.0, sign1(u) * 4.0 + 9.0) - 1.0));
d = pk(step(0.5, a3), (1.0 - p) * far + w * step(p, 0.98) - abs(u) + 0.004, abs(u) - p * far - w * 0.999);
== shape
float ro = a3 * (p - 0.5) * 2.0;
float u = cx * cos(ro) - cy * sin(ro);
float v = cx * sin(ro) + cy * cos(ro);
float k = gauge(u, v, a1) * (1.0 + a4 * (fb(u * 6.0 + 4.0, v * 6.0 + 7.0) - 0.5));
float far = 0.5 * length(vec2(asp, 1.0)) * wide(a1) * (1.0 + 0.5 * a4) + 0.01;
d = pk(step(0.5, a2), (1.0 - p) * far - k, k - p * far);
== tiles
float n = a1;
float gx = cx * n + 0.5 * pk(step(2.5, a2) * step(a2, 3.5), mod(floor(cy * n * 1.1547 + 100.5), 2.0), 0.0);
float gy = cy * n * pk(step(2.5, a2) * step(a2, 3.5), 1.1547, 1.0);
float ix = floor(gx + 0.5);
float iy = floor(gy + 0.5);
float u = gx - ix;
float v = gy - iy;
float k = pk(step(1.5, a3) * step(a3, 2.5), length(vec2(ix, iy)) / n / (0.5 * length(vec2(asp, 1.0))), n1(ix + 60.0, iy + 60.0));
k = pk(step(0.5, a3) * step(a3, 1.5), ix / n / asp + 0.5, k);
k = pk(step(3.5, a3), (ix / n / asp + iy / n + 1.0) * 0.5, k);
k = pk(step(a3, 0.5), 0.0, cl(k));
float e = cl(p * (1.0 + a4) - k * a4);
d = length(vec2(u, v)) - e * 0.72;
if (a2 < 0.5) {
  d = max(abs(u), abs(v)) - e * 0.51;
} else if (a2 > 2.5) {
  d = ngon(u, v / 1.1547, 6.0, 0.0) - e * 0.64;
} else if (a2 > 1.5) {
  d = abs(u) + abs(v) - e * 1.02;
}
d = d / n;
== blinds
float u = cx * cos(a1) + cy * sin(a1);
float far = 0.5 * (asp * abs(cos(a1)) + abs(sin(a1)));
float i = floor((u + far) / (2.0 * far) * a2);
float f = fract((u + far) / (2.0 * far) * a2);
float e = cl(p * (1.0 + a3) - i / a2 * a3);
d = pk(step(0.5, a4), abs(f - 0.5) - 0.505 * e, f - 1.01 * e) / a2 * 2.0 * far;
== strips
float u = cx * cos(a1) + cy * sin(a1);
float v = -cx * sin(a1) + cy * cos(a1);
float far = 0.5 * (asp * abs(cos(a1)) + abs(sin(a1)));
float lon = 0.5 * (asp * abs(sin(a1)) + abs(cos(a1)));
float i = floor((u + far) / (2.0 * far) * a2);
float k = pk(step(1.5, a3), n1(i + 21.0, 5.0), i / a2);
float e = cl(p * (1.0 + a4) - k * a4);
d = v * pk(step(0.5, a3) * step(a3, 2.5) * mod(i, 2.0), -1.0, 1.0) - mix(-lon - 0.01, lon + 0.01, e);
== clock
float ox = -0.5 * asp * step(1.5, a4);
float oy = 0.5 * step(0.5, a4);
float u = (cx - ox) * sign1(a3 + 0.001);
float v = cy - oy + 0.0001;
float sw = 1.0 - 0.5 * step(0.5, a4) - 0.25 * step(1.5, a4);
float an = fract((atan(v, u) / 6.2832 + 0.5 + a2) * a1) / sw;
d = (an - p * 1.002) * max(length(vec2(u, v)), 0.02) * 6.2832 * sw / a1;
== spiral
float an = atan(cy, cx) / 6.2832 + 0.5;
float far = 0.5 * length(vec2(asp, 1.0));
float k = (floor(q / far * a1 - an) + 1.0 + an) / (a1 + 1.0);
d = (k - p * 1.01) * 0.6;
== noise
float n = cl((fb(cx * a1 + 3.0, cy * a1 + 8.0) - 0.18) * 1.6);
float u = (cx * cos(a3) + cy * sin(a3)) / (asp * abs(cos(a3)) + abs(sin(a3))) + 0.5;
float w = q / (0.5 * length(vec2(asp, 1.0)));
d = (n + a2 * u + a4 * pk(step(0.0, a4), w, w - 1.0)) / (1.0 + a2 + abs(a4)) - p * 1.03 + 0.005;
d = d * 0.5;
== cells
float ix = floor(cx * a1 + 0.5);
float iy = floor(cy * a1 / max(a4, 0.1) + 0.5);
float u = (ix / a1 * cos(a3) + iy / a1 * max(a4, 0.1) * sin(a3)) / (asp * abs(cos(a3)) + abs(sin(a3))) + 0.5;
d = ((n1(ix + 70.0, iy + 70.0) + a2 * cl(u)) / (1.0 + a2) - p * 1.01 + 0.004) * 0.2;
== shards
float gx = cx * a1 * 0.8;
float gy = cy * a1;
float up = step(1.0, fract(gx + 40.0) + fract(gy + 40.0));
float k = n1(floor(gx + 40.0) + 37.0 * up, floor(gy + 40.0));
d = ((k + a2 * q) / (1.0 + a2 * 1.02) - p * 1.01 + 0.004) * 0.2;
== brush
float u = cx * cos(a1) + cy * sin(a1);
float v = -cx * sin(a1) + cy * cos(a1);
float far = 0.5 * (asp * abs(cos(a1)) + abs(sin(a1)));
float lon = 0.5 * (asp * abs(sin(a1)) + abs(cos(a1)));
float s = (u + far) / (2.0 * far) * a2 + a3 * (fb(v * 3.0 + 2.0, 4.0) - 0.5) * 0.7;
float i = min(max(floor(s), 0.0), a2 - 1.0);
float e = cl(p * a2 * 0.75 + p * 0.25 - i * 0.75);
float rim = a3 * (fb(s * 26.0, i * 7.0 + 2.0) * 0.8 + vn(s * 70.0, v * 2.0 + i) * 0.35);
d = v * pk(mod(i, 2.0), -1.0, 1.0) + rim - mix(-lon - 0.01, lon + a3 * 1.2 + 0.01, e);
== drops
float s = 1.0;
for (int i = 0; i < 16; i++) {
  float k = float(i) + a2 * 31.0;
  float ex = (n1(k, 1.0) - 0.5) * asp * 1.05;
  float ey = (n1(k, 2.0) - 0.5) * 1.05;
  float e = cl((p * 1.5 - n1(k, 3.0) * 0.5));
  float u = cx - ex;
  float v = cy - ey;
  s = min(s, gauge(u, v, a4) * (1.0 + a3 * (vn(u * 9.0 + k, v * 9.0) - 0.5)) - e * e * a1 * (0.6 + 0.6 * n1(k, 4.0)));
}
d = min(s, 1.02 - p) - max(0.0, p - 0.85) * 6.0;
== rays
float an = (atan(cy, cx) / 6.2832 + 0.5) * a1;
float k = n1(floor(an) + 11.0, 4.0);
float far = 0.5 * length(vec2(asp, 1.0));
float s = q * (0.55 + a2 * k) + abs(fract(an) - 0.5) * a3 * q;
d = s - p * far * (0.56 + a2 + 0.5 * a3);
== bars
float n = floor(p * a3);
float k = n1(floor(y * a1 + 0.3 * sin(n)), n * a4 + 3.0);
d = ((k + a2 * y) / (1.0 + a2) - p * 1.01 + 0.004) * 0.3;
== melt
float k = vn(cx * a1 + 9.0, 3.0) * 0.7 + vn(cx * a1 * 2.7 + 2.0, 6.0) * 0.3;
d = pk(step(0.5, a3), 1.0 - y, y) - p * (1.05 + a2) + k * a2 + 0.01;
== plaid
float u = abs(fract(cx * a1 + 0.5) - 0.5);
float v = abs(fract(cy * a1 + 0.5) - 0.5);
d = (pk(step(0.5, a2), min(u, v), max(u, v)) - p * 0.505) / a1;
== arcs
float an = atan(cy, cx) / 6.2832 + 0.5;
float far = 0.5 * length(vec2(asp, 1.0));
float i = floor(q / far * a1);
float e = cl(p * (1.0 + a2) - i / a1 * a2);
d = (pk(mod(i, 2.0), an, 1.0 - an) - e * 1.002) * max(q, 0.02) * 6.2832;
"""

/** Aakar ki naap: `gauge` = is bindu se guzarta aakar kitna bada; `wide` = sabse lambe kone ko kitna bada chahiye. */
internal const val JOIN_TOOLS = """
float sign1(float v) { return v < 0.0 ? -1.0 : 1.0; }
float ngon(float u, float v, float n, float o) { float a = atan(v, u) + o; float s = 6.2832 / n; return length(vec2(u, v)) * cos(a - s * floor(a / s + 0.5)); }
float starr(float u, float v, float n, float deep) { float a = (atan(v, u) + 1.5708) / 6.2832 * n; float h = abs(fract(a + 0.5) - 0.5) * 6.2832 / n; float f = 3.14159 / n; return length(vec2(u, v)) * (cos(h) * deep * sin(f) + sin(h) * (1.0 - deep * cos(f))) / (deep * sin(f)); }
float heartr(float u, float v) { float q = length(vec2(u, v)) + 0.0001; float k = -v / q * pow(abs(u) / q + 0.0001, 0.6667); float r = sqrt(1.0 + k); r = sqrt(max(0.2, 1.0 + k * pow(r, 1.6667))); r = sqrt(max(0.2, 1.0 + k * pow(r, 1.6667))); r = sqrt(max(0.2, 1.0 + k * pow(r, 1.6667))); return q / r; }
float gauge(float u, float v, float k) {
  if (k < 0.5) return length(vec2(u, v));
  if (k < 1.5) return abs(u) + abs(v);
  if (k < 2.5) return max(abs(u), abs(v));
  if (k < 3.5) return heartr(u, v - 0.0);
  if (k < 4.5) return starr(u, v, 5.0, 0.45);
  if (k < 5.5) return ngon(u, v, 6.0, 0.0);
  if (k < 6.5) return ngon(u, v, 3.0, 1.5708);
  if (k < 7.5) return min(max(abs(u), abs(v) * 3.0), max(abs(v), abs(u) * 3.0));
  if (k < 8.5) return length(vec2(u, v)) / (0.78 + 0.22 * cos(atan(v, u) * 5.0));
  if (k < 9.5) return ngon(u, v, 5.0, 1.5708);
  if (k < 10.5) return starr(u, v, 12.0, 0.75);
  if (k < 11.5) return starr(u, v, 4.0, 0.2);
  if (k < 12.5) return ngon(u, v, 8.0, 0.3927);
  return length(vec2(u, v * 1.9));
}
float wide(float k) {
  if (k < 0.5) return 1.0;
  if (k < 1.5) return 1.42;
  if (k < 2.5) return 1.0;
  if (k < 3.5) return 1.6;
  if (k < 4.5) return 2.3;
  if (k < 6.5) return 1.0;
  if (k < 7.5) return 2.2;
  if (k < 8.5) return 1.9;
  if (k < 9.5) return 1.0;
  if (k < 10.5) return 1.4;
  if (k < 11.5) return 5.2;
  if (k < 12.5) return 1.0;
  return 1.9;
}
float inkc(float h, float o, float k) { return h < -1.5 ? 0.0 : (h < -0.5 ? 1.0 : mix(1.0, hu(h, o), k)); }
"""

/**
 * Kinara: `b1` narmi, `b2` patti / parat ki chaudai, `b3` rang (0..1; -1 safed, -2 kaala), `b4` kism: 0 kuchh nahi, 1 thos patti, 2 chamak, 3 kaagaz, 4 palatta panna, 5 rang ki paratein, 6 aag, 7 chhaya.
 * `b3` = 10: tiranga. Paratein (5): `c1` kitni, `c2` rang ka kadam, `c3` kitna gaadha (0 safed .. 1), `c4` kitna ujla. Baaki me `c1` = jaati tasveer kitni dhundhli / gehri nahi hoti (khaali chhodo).
 */
internal const val JOIN_EDGE = """
float n = pk(step(4.5, b4) * step(b4, 5.5), c1, 0.0);
float pp = p * (1.0 + n * b2);
float s = max(b1, 0.0015);
float ext = 0.5 * s + b2 * (step(0.5, b4) * step(b4, 1.5) + step(2.5, b4) * step(b4, 4.5) + step(6.5, b4)) * (1.0 + 0.6 * step(2.5, b4) * step(b4, 3.5));
float d = field(x, y, asp, cl(pp), a1, a2, a3, a4) + 0.5 * s * (1.0 - cl(pp)) - ext * cl(pp);
float en = cl(p * 12.0) * cl((1.0 - p) * 12.0);
float r = R(x, y);
float g = G(x, y);
float b = B(x, y);
float o = cl(d / s + 0.5);
float al = o;
float w = 0.0;
if (b4 > 6.5) {
  w = step(d, 0.0) * cl(1.0 + d / b2) * 0.55 * en;
  r = r * o;
  g = g * o;
  b = b * o;
  al = max(o, w);
} else if (b4 > 5.5) {
  w = cl(1.0 - abs(d + 0.3 * b2) / b2) * en;
  float k = max(cl((d - 0.2 * b2) / b2), 1.0 - en);
  r = mix(0.05, r, k) * o + w * 1.0;
  g = mix(0.02, g, k) * o + w * w * 0.62;
  b = mix(0.01, b, k) * o + w * w * w * 0.25;
  al = max(o, w);
} else if (b4 > 4.5) {
  al = 1.0 - (1.0 - o) * step(n, 0.5);
  for (int i = 0; i < 4; i++) {
    float k = float(i);
    float e = pp - (k + 1.0) * b2;
    float f = pk(step(e, 0.0), 1.0, cl(field(x, y, asp, cl(e), a1, a2, a3, a4) / s + 0.5));
    float on = step(k + 0.5, n) * (1.0 - o);
    float hk = b3 + k * c2;
    if (b3 > 9.0) {
      hk = 0.08 + 0.14 * k;
      if (k > 0.5 && k < 1.5) {
        hk = -1.0;
      }
    }
    r = mix(r, c4 * inkc(hk, 0.0, c3), on);
    g = mix(g, c4 * inkc(hk, 0.6667, c3), on);
    b = mix(b, c4 * inkc(hk, 0.3333, c3), on);
    al = pk(step(k + 0.5, n), f, al);
    o = pk(step(k + 0.5, n), f, o);
  }
  r = r * al;
  g = g * al;
  b = b * al;
} else if (b4 > 3.5) {
  w = cl((d + b2) / b2) * step(d, 0.0);
  float k = 0.62 + 0.38 * sin(w * 3.1416);
  r = r * o * (0.75 + 0.25 * cl(d / b2)) + k * step(0.001, w) * (1.0 - o);
  g = g * o * (0.75 + 0.25 * cl(d / b2)) + k * step(0.001, w) * (1.0 - o);
  b = b * o * (0.75 + 0.25 * cl(d / b2)) + k * step(0.001, w) * (1.0 - o);
  al = max(o, step(0.001, w));
} else if (b4 > 2.5) {
  float k = b2 * (0.4 + 1.2 * vn(x * asp * 40.0 + 7.0, y * 40.0 + 2.0));
  w = cl((d + k) / s) * (1.0 - o);
  float z = 0.35 * cl(1.0 + (d + k) / 0.03) * (1.0 - w) * (1.0 - o);
  float t = 0.9 + 0.1 * n1(floor(x * 300.0), floor(y * 500.0));
  r = r * o + w * t;
  g = g * o + w * t;
  b = b * o + w * t * 0.97;
  al = max(o, max(w, z));
} else if (b4 > 1.5) {
  w = exp(-abs(d) / max(b2, 0.001) * 2.2) * en;
  r = r * o + w * (0.35 + 0.75 * inkc(b3, 0.0, 1.0)) * step(-1.5, b3);
  g = g * o + w * (0.35 + 0.75 * inkc(b3, 0.6667, 1.0)) * step(-1.5, b3);
  b = b * o + w * (0.35 + 0.75 * inkc(b3, 0.3333, 1.0)) * step(-1.5, b3);
  al = max(o, w);
} else if (b4 > 0.5) {
  w = cl((d + b2) / s + 0.5);
  r = mix(inkc(b3, 0.0, 0.8), r, o) * max(w, o);
  g = mix(inkc(b3, 0.6667, 0.8), g, o) * max(w, o);
  b = mix(inkc(b3, 0.3333, 0.8), b, o) * max(w, o);
  al = max(w, o);
} else {
  r = r * o;
  g = g * o;
  b = b * o;
}
if (p <= 0.0) {
  r = R(x, y);
  g = G(x, y);
  b = B(x, y);
  al = 1.0;
}
if (p >= 1.0) {
  r = 0.0;
  g = 0.0;
  b = 0.0;
  al = 0.0;
}
"""

/** Poori tasveer ki chaal: `t` = 0..1 kitna guzra; `sw` = kataav tak badhta, uske baad ulti taraf se lautta (kataav chhup jata hai); `w` = |sw|. */
internal const val JOIN_MOVES = """
== jroll
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float z = 1.0 / (1.0 + a2 * w);
float ox = a3 * asp;
float ro = sw * a1;
px = ((cx - ox) * cos(ro) - (cy - a4) * sin(ro)) * z + ox;
py = ((cx - ox) * sin(ro) + (cy - a4) * cos(ro)) * z + a4;
px = (mir(px / asp + 0.5) - 0.5) * asp;
py = mir(py + 0.5) - 0.5;
== jslide
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float z = 1.0 / (1.0 + a3 * w);
px = (mir(cx * z / asp + 0.5 + sw * a1) - 0.5) * asp;
py = mir(cy * z + 0.5 + sw * a2) - 0.5;
px = px + a4 * w * sin(t * 60.0) * 0.05;
== jzoom
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float z = exp(-a1 * pk(step(0.5, a2), w, sw));
px = (mir(((cx - a3 * asp) * z + a3 * asp) / asp + 0.5) - 0.5) * asp;
py = mir((cy - a4) * z + a4 + 0.5) - 0.5;
== jswirl
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float ro = sw * a1 * exp(-q * a2);
float z = 1.0 / (1.0 + a3 * w);
px = (mir((cx * cos(ro) - cy * sin(ro)) * z / asp + 0.5) - 0.5) * asp;
py = mir((cx * sin(ro) + cy * cos(ro)) * z + 0.5) - 0.5;
== jorb
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float k = 1.0 + a1 * w * (q * q * 3.0 - a2);
float ro = sw * a3;
px = (mir((cx * cos(ro) - cy * sin(ro)) * k / asp + 0.5 + sw * a4) - 0.5) * asp;
py = mir((cx * sin(ro) + cy * cos(ro)) * k + 0.5) - 0.5;
== jstretch
float w = exp(-abs(t - 0.5) * 7.0) - 0.0302;
float sw = pk(step(t, 0.5), w, -w);
float u = pk(step(0.5, a3), cy, cx / asp) + 0.5;
float e = pk(step(0.0, sw * a2), u, 1.0 - u);
e = pk(step(0.0, sw * a2), pow(e, 1.0 + a1 * w), 1.0 - pow(e, 1.0 + a1 * w));
px = pk(step(0.5, a3), cx, (e - 0.5) * asp);
py = pk(step(0.5, a3), e - 0.5, cy);
== jflip
float w = pk(step(t, 0.5), sm(t * 2.0), sm(2.0 - t * 2.0));
float th = pk(step(t, 0.5), w, -w) * 1.5708 * a2;
float s = pk(step(0.5, a1), cy, cx);
float o = pk(step(0.5, a1), cx, cy);
float zo = 1.0 + a3 * w;
float dd = cos(th) - s * zo * sin(th) * 0.7;
float u = s * zo / max(dd, 0.02);
float v = o * zo * (1.0 + u * sin(th) * 0.7);
px = pk(step(0.5, a1), v, u);
py = pk(step(0.5, a1), u, v);
vis = inn(0.5 + px / asp, 0.5 + py) * step(0.02, dd);
bk = 1.0;
== jshake
float w = exp(-abs(t - 0.5) * 6.0) - 0.0498;
float n = floor(t * a2 + 0.001);
float z = 1.0 / (1.0 + a3 * w);
px = (mir(cx * z / asp + 0.5 + (n1(n, 1.0) - 0.5) * 2.0 * a1 * w) - 0.5) * asp;
py = mir(cy * z + 0.5 + (n1(n, 2.0) - 0.5) * 2.0 * a1 * w * pk(step(0.5, a4), 0.0, 1.0)) - 0.5;
== jwave
float w = exp(-abs(t - 0.5) * 6.0) - 0.0498;
px = (mir(cx / asp + 0.5 + a1 * w * sin(cy * a2 + t * a3)) - 0.5) * asp;
py = mir(cy + 0.5 + a4 * w * sin(cx * a2 + t * a3 + 1.0)) - 0.5;
== jliquid
float w = exp(-abs(t - 0.5) * 6.0) - 0.0498;
float u = fb(cx * a2 + 3.0 + t * a3, cy * a2 + 9.0) - 0.5;
float v = fb(cx * a2 + 20.0, cy * a2 + 4.0 - t * a3) - 0.5;
px = (mir(cx / asp + 0.5 + u * a1 * w) - 0.5) * asp;
py = mir(cy + 0.5 + v * a1 * w + a4 * w * u) - 0.5;
== jring
float w = sm(1.0 - abs(t - 0.5) * 2.0);
float k = t * a2 * length(vec2(asp, 1.0)) * 0.6;
float e = a1 * w * near1(q - k, 0.16 + a3) * sin((q - k) * 40.0);
px = cx + cx / max(q, 0.01) * e;
py = cy + cy / max(q, 0.01) * e;
== jpixel
float w = exp(-abs(t - 0.5) * 7.0) - 0.0302;
float z = max(a1 * w, 0.0008);
px = (floor(cx / z) + 0.5) * z;
py = (floor(cy / z) + 0.5) * z;
px = pk(step(0.004, z), px, cx);
py = pk(step(0.004, z), py, cy);
== jblocks
float w = exp(-abs(t - 0.5) * 6.0) - 0.0498;
float n = floor(t * a3 + 0.001);
float k = n1(floor(y * a1) + 5.0, n);
float j = n1(floor(y * a1 * 0.37) + floor(x * 5.0) * a4 + 9.0, n + 3.0);
px = (mir(cx / asp + 0.5 + (k - 0.5) * 2.0 * a2 * w * step(0.45, j)) - 0.5) * asp;
== jstrips
float w = exp(-abs(t - 0.5) * 8.0) - 0.0183;
float sw = pk(step(t, 0.5), w, -w);
float u = cx * cos(a3) + cy * sin(a3);
float i = floor((u + 1.0) * a1 * 0.5);
float e = sw * a2 * pk(mod(i, 2.0), 1.0, -1.0) * mix(1.0, 0.5 + n1(i, 7.0), a4);
px = (mir((cx - sin(a3) * e) / asp + 0.5) - 0.5) * asp;
py = mir(cy + cos(a3) * e + 0.5) - 0.5;
== jgrid
float w = sm(1.0 - abs(t - 0.5) * 2.0);
float n = 1.0 + floor(w * a1 + 0.001);
float ro = a2 * w * pk(step(t, 0.5), 1.0, -1.0);
float u = cx * cos(ro) - cy * sin(ro);
float v = cx * sin(ro) + cy * cos(ro);
px = (fract(u / asp * n + 0.5) - 0.5) * asp;
py = fract(v * n + 0.5) - 0.5;
== jkal
float w = exp(-abs(t - 0.5) * 7.0) - 0.0302;
float an = atan(cy, cx) + t * a2;
float se = 6.2832 / a1;
float u = abs(mod(an, se) - se * 0.5);
px = mix(cx, cos(u) * q, sm(w * 2.2));
py = mix(cy, sin(u) * q, sm(w * 2.2));
== jfold
float w = sm(1.0 - abs(t - 0.5) * 2.0);
float u = cx / asp + 0.5;
float f = fract(u * a1);
float e = pk(mod(floor(u * a1), 2.0), f, 1.0 - f);
py = cy * (1.0 + (e - 0.5) * a2 * w);
wht = (e - 0.5) * 0.35 * w;
vis = inn(u, 0.5 + py);
== jcam
float w = exp(-abs(t - 0.5) * 6.0) - 0.0498;
float n = floor(t * 9.0);
float z = 1.0 / (1.0 + a1 * w + a2 * w * n1(n, 3.0));
px = cx * z + (n1(n, 4.0) - 0.5) * a3 * w;
py = cy * z + (n1(n, 5.0) - 0.5) * a3 * w;
== jblink
float h = pk(step(t, 0.5), sm(1.0 - t * 2.0), sm(t * 2.0 - 1.0));
float u = cx / asp * 0.5625;
vis = cl((h * a1 * (1.0 - u * u * a2) - abs(cy)) / 0.02 + 0.5);
"""

/** Beech me sabse zyada (`m`): rang ka parda. `b1` kitna, `b2` rang (0..1, -1 safed, -2 kaala). */
internal const val JOIN_LOOKS = """
== cover
r = mix(r, inkc(b2, 0.0, b3), b1);
g = mix(g, inkc(b2, 0.6667, b3), b1);
b = mix(b, inkc(b2, 0.3333, b3), b1);
== dimm
r = r * (1.0 - b1);
g = g * (1.0 - b1);
b = b * (1.0 - b1);
== burnt
float e = fb(cx * 2.0 + 4.0, cy * 2.0 + t * 3.0) * 1.6 * b1;
r = r + e * 1.1;
g = g + e * 0.55;
b = b + e * 0.2;
== hyper
r = (r - 0.5) * (1.0 + b1) + 0.5;
g = (g - 0.5) * (1.0 + b1) + 0.5;
b = (b - 0.5) * (1.0 + b1) + 0.5;
float n = 0.299 * r + 0.587 * g + 0.114 * b;
r = mix(n, r, b2);
g = mix(n, g, b2);
b = mix(n, b, b2);
"""

internal val JOIN_FIELD by lazy { parts(JOIN_FIELDS) }
internal val JOIN_MOVE by lazy { parts(JOIN_MOVES) }
internal val JOIN_LOOK by lazy { parts(JOIN_LOOKS) }

/** Jaati clip ki parat ka shader: nateeja paardarshi (rang alpha se guna kiya hua). `uTime` = kitna guzra (0..1). */
internal fun joinCore(field: String): String = HELP + FX_EXTRA.substringBefore("vec3 extra(") + PRO_TOOLS + JOIN_TOOLS + """
float field(float x, float y, float asp, float p, float a1, float a2, float a3, float a4) {
  float cx = (x - 0.5) * asp; float cy = y - 0.5; float q = length(vec2(cx, cy)); float d = 0.0;
  { ${JOIN_FIELD.getValue(field)} }
  return d;
}
vec4 veil(float x, float y, float p, float asp, float a1, float a2, float a3, float a4, float b1, float b2, float b3, float b4, float c1, float c2, float c3, float c4) {
  $JOIN_EDGE
  return vec4(cl(r), cl(g), cl(b), al);
}
vec4 fx(vec2 uv) { return veil(uv.x, uv.y, uTime, uSize.x / uSize.y, uRow0.x, uRow0.y, uRow0.z, uRow1.x, uRow1.y, uRow1.z, uRow2.x, uRow2.y, uRow2.z, uAdd.x, uAdd.y, uAdd.z); }
"""
