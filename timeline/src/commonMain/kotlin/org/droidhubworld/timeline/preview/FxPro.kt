package org.droidhubworld.timeline.preview

/**
 * Premium effects ke hisse (`Pro.RECIPES` inhe jodta hai): HARKAT (tasveer kahan se uthegi) + ROOP (rang, blur, flash) + PARAT (upar kan, roshni, kinara).
 * Har jod ka apna chhota shader banta hai, sirf jab lage. SUTRA SIRF YAHAN: makereel.py ka code isi se (`python3 scripts/fx_to_python.py`), likhavat wahi bandhi hui jo `FxExtra.kt` me.
 *
 * Saanjhe naam: `t` = effect shuru hue kitne second, `left` = ant me kitne bache, `m` = gehrai, `cx cy q` = beech se doori, `asp` = chaudai / oonchai.
 * Harkat: `px py` badlo (beech se, `cx cy` jaise naap me), `vis` = yahan tasveer hai (0..1), `wht` = safed chamak, `bk = 1.0` = khaali jagah me kaale ki jagah dhundhli tasveer. Maan `a1..a4`.
 * `pk` ke andar `pk` mat likho: Skia use galat jodta hai (tasveer gayab); alag pankti me lo.
 * Roop: `ux uy` = tasveer ki jagah, `r g b` badlo, `l` = chamak. Maan `b1..b4`. Parat: `r g b` par jodo. Maan `c1..c4`. Rang ka maan 0..1 (0 lal, .33 hara, .66 neela), ghataav = safed.
 */
internal const val PRO_TOOLS = """
float n1(float a, float b) { float u = fract(a * 0.1031); float v = fract(b * 0.1030); float w = fract(a * 0.0973); float d = u * (v + 3.33) + v * (w + 3.33) + w * (u + 3.33); return fract((u + v + 2.0 * d) * (w + d)); }
float vn(float a, float b) { float i = floor(a); float j = floor(b); float u = sm(a - i); float v = sm(b - j); return mix(mix(n1(i, j), n1(i + 1.0, j), u), mix(n1(i, j + 1.0), n1(i + 1.0, j + 1.0), u), v); }
float fb(float a, float b) { return 0.55 * vn(a, b) + 0.3 * vn(a * 2.1 + 7.0, b * 2.1 + 3.0) + 0.15 * vn(a * 4.3 + 1.0, b * 4.3 + 9.0); }
float mir(float u) { return 1.0 - abs(mod(u, 2.0) - 1.0); }
float hu(float h, float o) { return h < 0.0 ? 1.0 : cl(abs(fract(h + o) * 6.0 - 3.0) - 1.0); }
float inn(float a, float b) { return cl(min(min(a, 1.0 - a), min(b, 1.0 - b)) * 400.0 + 1.0); }
"""

/** `== naam` ke neeche uska sutra. */
internal const val PRO_MOVES = """
== none
== shake
float n = floor(t * a2 + 0.001);
float f = t * a2;
float st = step(0.5, a4);
float e = m * pk(step(1.5, a4), beat(t + 0.0005, 1.5, 1.2), 1.0);
float ox = pk(st, n1(n, 1.0) * 2.0 - 1.0, sin(f * 1.7) * 0.6 + sin(f * 2.9 + 1.3) * 0.4);
float oy = pk(st, n1(n, 2.0) * 2.0 - 1.0, cos(f * 1.3 + 0.4) * 0.6 + sin(f * 3.1 + 2.0) * 0.4);
float ro = a3 * e * pk(st, n1(n, 3.0) * 2.0 - 1.0, sin(f * 1.1 + 0.7));
float z = 1.0 - min(0.45, (a1 * 2.0 + abs(a3) * 0.6) * m);
px = (cx * cos(ro) - cy * sin(ro)) * z + ox * a1 * e;
py = (cx * sin(ro) + cy * cos(ro)) * z + oy * a1 * e;
== zoom
float p = fract(t / a2 + 0.0003);
float e = 0.5 - 0.5 * cos(p * 6.2832);
if (a3 > 2.5) {
  e = sm(p * 6.0) * (1.0 - sm(p * 6.0 - 4.6));
} else if (a3 > 1.5) {
  e = (1.0 - p) * (1.0 - p);
} else if (a3 > 0.5) {
  e = sm(p);
}
e = pk(step(0.0, a1), e, 1.0 - e);
float z = 1.0 / (1.0 + abs(a1) * e * m);
px = cx * z;
py = (cy - a4) * z + a4;
== path
float n = floor(t / a2 + 0.001);
float e = sm(fract(t / a2 + 0.001) * a3);
float fx = mix(n1(n, 5.0), n1(n + 1.0, 5.0), e) - 0.5;
float fy = mix(n1(n, 8.0), n1(n + 1.0, 8.0), e) - 0.5;
float z = 1.0 / (1.0 + a1 * m * (1.0 - a4 + a4 * mix(n1(n, 9.0), n1(n + 1.0, 9.0), e)));
px = cx * z + fx * (1.0 - z) * asp;
py = cy * z + fy * (1.0 - z);
== slide
float e = (1.0 - sm(fract(t / a3 + 0.0003) * a4)) * m;
px = (mir(x + a1 * e) - 0.5) * asp;
py = mir(y + a2 * e) - 0.5;
== swing
float p = fract(t / a2 + 0.0003);
float ro = a1 * m * sin(p * 6.2832);
if (a4 > 1.5) {
  ro = a1 * p * 6.2832;
} else if (a4 > 0.5) {
  ro = a1 * m * exp(-p * 5.0) * cos(p * 16.0);
}
float z = 1.0 / (1.0 + a3 * m);
px = (cx * cos(ro) - cy * sin(ro)) * z;
py = (cx * sin(ro) + cy * cos(ro)) * z;
== flip
float p = fract(t / a2 + 0.0003);
float th = pk(step(0.5, a4), p * 6.2832, 1.5 * (1.0 - sm(p * 2.2)));
float s = pk(step(0.5, a1), cy, cx) / a3;
float o = pk(step(0.5, a1), cx, cy) / a3;
float d = cos(th) - s * sin(th) * 0.55;
float u = s / pk(step(0.0, d), max(d, 0.02), min(d, -0.02));
float k = 1.0 + u * sin(th) * 0.55;
float v = o * k;
u = u * pk(step(0.0, cos(th)), 1.0, -1.0);
px = pk(step(0.5, a1), v, u);
py = pk(step(0.5, a1), u, v);
vis = inn(0.5 + px / asp, 0.5 + py) * step(0.05, k);
wht = 0.5 * near1(abs(cos(th)) - 0.1, 0.25) * vis;
bk = 1.0;
== tilt
float ya = a1 * m * pk(step(0.01, a4), cos(t * 6.2832 / max(a4, 0.01)), 1.0);
float pa = a2 * m * pk(step(0.01, a4), sin(t * 6.2832 / max(a4, 0.01) + 0.6), 1.0);
float k = 1.0 + cx * ya + cy * pa;
px = cx / a3 / max(k, 0.2);
py = cy / a3 / max(k, 0.2);
vis = inn(0.5 + px / asp, 0.5 + py);
bk = 1.0;
== open
float e = pk(step(0.5, a3), sm(left / a2), sm(t / a2));
float d = cx * cos(a4) + cy * sin(a4);
float far = 0.5 * (asp * abs(cos(a4)) + abs(sin(a4))) + 0.01;
float rad = 0.5 * length(vec2(asp, 1.0)) + 0.01;
if (a1 < 0.5) {
  vis = cl((e * far - abs(d)) / 0.004);
} else if (a1 < 1.5) {
  vis = cl((e * rad - q) / 0.004);
} else if (a1 < 2.5) {
  float w = a4 + (1.0 - e) * 2.6;
  vis = cl((e * rad - abs(cx * sin(w) + cy * cos(w))) / 0.004);
} else if (a1 < 3.5) {
  vis = heart(cx, cy, max(e * e * 2.4, 0.001));
} else if (a1 < 4.5) {
  vis = step(fract(d * 7.0 + 0.5), e) * step(0.001, e);
} else if (a1 < 5.5) {
  px = cx + (1.0 - e) * asp * 1.05 * pk(step(1.0, mod(floor(y * 6.0), 2.0)), 1.0, -1.0);
  vis = inn(0.5 + px / asp, 0.5);
} else if (a1 < 6.5) {
  vis = cl((e * (0.5 * asp + 0.51) - abs(cx) - abs(cy)) / 0.004);
} else if (a1 < 7.5) {
  vis = cl(((e * 2.0 - 1.0) * far * 1.02 - d) / 0.01);
} else if (a1 < 8.5) {
  float n = e * 1.2 - 0.02 - cl((fb(cx * 4.0 + 3.0, cy * 4.0 + 8.0) - 0.22) * 1.8) * 0.85 - q * 0.22;
  vis = cl(n / 0.03);
  wht = near1(n, 0.05) * step(0.001, e) * step(e, 0.999);
} else if (a1 < 9.5) {
  vis = step(max(abs(x - 0.5), abs(y - 0.5)), e * 0.51);
} else if (a1 < 10.5) {
  vis = step(n1(floor(cx * 26.0) + 40.0, floor(cy * 26.0) + 40.0), e * 1.001 - 0.0005);
} else if (a1 < 11.5) {
  px = cx / max(e, 0.01);
  py = cy / max(e, 0.01);
  vis = inn(0.5 + px / asp, 0.5 + py);
} else if (a1 < 12.5) {
  float w = (1.0 - e) * 5.0 * exp(-q * 2.0);
  px = cx * cos(w) - cy * sin(w);
  py = cx * sin(w) + cy * cos(w);
  vis = cl((e * rad - q) / 0.01);
  wht = near1(q - e * rad, 0.06) * step(0.001, e) * step(e, 0.999);
} else if (a1 < 13.5) {
  float w = 0.05 + 0.32 * (y + 0.12) + e * e * asp;
  vis = mix(0.06, 1.0, cl((w - abs(cx)) / 0.03)) * mix(cl(1.5 - y * 0.8), 1.0, e);
} else if (a1 < 14.5) {
  float n = floor(x * 5.0);
  float k = sm(e * 2.0 - n * 0.2);
  py = cy + (1.0 - k) * 1.05 * pk(step(1.0, mod(n, 2.0)), 1.0, -1.0);
  vis = inn(0.5, 0.5 + py);
} else if (a1 < 15.5) {
  float w = cl(t / a2);
  py = cy + 1.08 * abs(cos(w * 7.854)) * (1.0 - w) * (1.0 - w);
  vis = inn(0.5, 0.5 + py);
} else if (a1 < 16.5) {
  vis = cl((e * 1.15 - 0.05 - vn(cx * 6.0 + 9.0, cy * 6.0 + 9.0)) / 0.02);
} else if (a1 < 17.5) {
  vis = cl((e * 1.24 - 0.12 + 0.12 * abs(fract(y * 9.0) * 2.0 - 1.0) - x) / 0.004);
} else if (a1 < 18.5) {
  float k = cx / (asp * 0.62);
  vis = cl((e * 1.1 * sqrt(max(1.0 - k * k, 0.0)) - abs(cy) + 0.02 * step(0.999, e)) / 0.02);
} else if (a1 < 19.5) {
  float k = sm(e * 2.0 - 1.0);
  px = cx / max(sm(e * 2.0), 0.01);
  py = cy / max(k, 0.012);
  vis = inn(0.5 + px / asp, 0.5 + py) * step(0.001, e);
  wht = 0.9 * (1.0 - k) * vis;
} else if (a1 < 20.5) {
  float n = floor(x * 2.0) + 2.0 * floor(y * 2.0);
  float k = sm(e * 2.4 - n * 0.45);
  px = cx + (1.0 - k) * 0.55 * asp * pk(step(0.5, x), 1.0, -1.0);
  vis = inn(0.5 + px / asp, 0.5) * step(0.01, k);
} else if (a1 < 21.5) {
  vis = cl((e * 0.76 - length(vec2(fract(cx * 8.0) - 0.5, fract(cy * 8.0) - 0.5))) / 0.02);
} else {
  float k = 1.0 + 2.4 * (1.0 - e);
  px = cx * k;
  py = fract(cy * k + 0.5 + (1.0 - e) * 2.0) - 0.5;
  vis = inn(0.5 + px / asp, 0.5);
}
== strips
float d = cx * cos(a4) + cy * sin(a4);
float n = floor(d * a1 + 0.5);
float e = (1.0 - sm(fract(t / a3 + 0.0003) * 2.2 - 0.12 * abs(n))) * m;
float o = a2 * e * (n1(n + 20.0, 4.0) * 2.0 - 1.0);
px = (mir(x + o * -sin(a4) / asp) - 0.5) * asp;
py = mir(y + o * cos(a4)) - 0.5;
wht = 0.25 * e * step(0.6, n1(n + 9.0, 2.0));
== wave
float d = pk(step(0.5, a4), cx, cy);
float o = a1 * m * sin(d * a2 + t * a3) + a1 * 0.4 * m * sin(d * a2 * 2.3 - t * a3 * 1.4);
float z = 1.0 - 1.5 * a1 * m;
px = cx * z + pk(step(0.5, a4), 0.0, o);
py = cy * z + pk(step(0.5, a4), o, 0.0);
== fish
float e = a1 * m * pk(step(0.01, a2), 0.5 - 0.5 * cos(t * 6.2832 / max(a2, 0.01)), 1.0);
float k = (1.0 + e * q * q * 3.0) / (1.0 + e * 1.1);
px = cx * k;
py = cy * k;
== swirl
float w = a1 * m * pk(step(0.01, a3), sin(t * 6.2832 / max(a3, 0.01)), 1.0) * sm(1.0 - q / a2);
px = cx * cos(w) - cy * sin(w);
py = cx * sin(w) + cy * cos(w);
== ring
float p = fract(t / a2 + 0.0003);
float o = a1 * m * near1(q - p * 0.95, a3) * (1.0 - p) * 2.0 * cl(q * 6.0);
px = cx - cx / max(q, 0.001) * o;
py = cy - cy / max(q, 0.001) * o;
wht = o * 1.6;
== mosaic
float k = a1 * pk(step(0.01, a2), 1.0 + 5.0 * fract(t / max(a2, 0.01)), 1.0);
px = (floor(cx * k) + 0.5) / k;
py = (floor(cy * k) + 0.5) / k;
== glitch
float n = floor(t * a3 + 0.001);
float j = floor(y * a1 * (0.6 + 0.8 * n1(n, 4.0)));
float on = step(1.0 - a4, n1(j + 3.0, n + 11.0)) * step(0.35, n1(n, 21.0));
px = (mir(x + a2 * on * m * (n1(j, n) * 2.0 - 1.0)) - 0.5) * asp;
wht = 0.12 * on * step(0.7, n1(j + 8.0, n));
== tear
float n = floor(t * a2 + 0.001);
float on = step(0.45, n1(n, 6.0));
float o = a1 * m * on * (vn(y * 9.0, n * 3.7) - 0.5) * 2.0 + a1 * 0.5 * m * on * (vn(y * 60.0, n) - 0.5);
px = (mir(x + o) - 0.5) * asp;
py = mir(y + 0.25 * a1 * m * on * n1(n, 3.0)) - 0.5;
== grid
float e = pk(step(0.01, a2), sm(fract(t / max(a2, 0.01)) * 3.0), 1.0);
float k = mix(1.0, a1, e);
float gx = 0.5 + cx / asp * k;
float gy = 0.5 + cy * k;
float n = floor(gx);
gy = gy + a4 * sin(t * 1.5) * (mod(n, 2.0) * 2.0 - 1.0) * e;
px = (fract(gx) - 0.5) * asp * (1.0 + a3 * e);
py = (fract(gy) - 0.5) * (1.0 + a3 * e);
vis = inn(0.5 + px / asp, 0.5 + py);
== mirror
if (a1 < 0.5) {
  px = -abs(cx);
} else if (a1 < 1.5) {
  py = -abs(cy);
} else if (a1 < 2.5) {
  px = abs(cx);
  py = abs(cy);
} else {
  float an = atan(cy, cx) + t * a2;
  float se = 6.2832 / a1;
  float w = abs(mod(an, se) - se * 0.5);
  px = cos(w) * q * 0.9;
  py = sin(w) * q * 0.9;
}
== frame
float ro = a3 * pk(step(0.01, a4), sin(t * 6.2832 / max(a4, 0.01)), 1.0);
float e = a1 * pk(step(0.01, a4), 1.0 + 0.04 * sin(t * 4.0 / max(a4, 0.01) + 1.0), 1.0);
float fx = (cx * cos(ro) - cy * sin(ro)) / e;
float fy = (cx * sin(ro) + cy * cos(ro)) / e;
px = fx;
py = fy;
vis = inn(0.5 + px / asp, 0.5 + py);
bk = 1.0;
if (a2 < 1.5) {
  wht = box(fx, fy, 0.5 * asp + 0.025, 0.525, 0.004) * (1.0 - vis);
} else if (a2 < 2.5) {
  wht = box(fx, fy - 0.04, 0.5 * asp + 0.03, 0.57, 0.004) * (1.0 - vis) * 0.95;
} else if (a2 < 3.5) {
  wht = -box(fx, fy, 0.5 * asp + 0.05, 0.55, 0.03) * (1.0 - vis);
} else if (a2 < 4.5) {
  vis = box(fx, fy, 0.5 * asp, 0.5, 0.06);
  bk = 0.0;
} else if (a2 > 5.5) {
  vis = box(fx, fy, 0.5 * asp, 0.5, 0.03);
} else {
  wht = (box(fx, fy, 0.5 * asp + 0.05, 0.55, 0.004) - box(fx, fy, 0.5 * asp + 0.035, 0.535, 0.004)) * (1.0 - vis);
}
== echo
float p = fract(t / a3 + 0.0003);
float ro = a2 * sin(p * 6.2832);
float s = 1.0;
float hit = 0.0;
bk = 1.0;
vis = 0.0;
for (int i = 0; i < 6; i++) {
  s = max(0.05, 1.0 - a1 * float(i) * sm(p * 3.0) * (1.0 - sm(p * 4.0 - 3.0)));
  float ex = (cx + float(i) * 0.02 * sin(ro)) / s;
  float ey = cy / s / (1.0 + ex * ro * 0.6);
  float on = inn(0.5 + ex / asp, 0.5 + ey);
  px = pk(on, ex, px);
  py = pk(on, ey, py);
  hit = pk(on, near1(max(abs(ex) - 0.5 * asp, abs(ey) - 0.5), 0.012) * step(0.02, 1.0 - s + 0.021 * step(0.5, float(i))), hit);
  vis = max(vis, on);
}
wht = hit * step(0.05, p) * step(p, 0.95);
== arc
float u = cx / a3 * (1.0 + 0.0 * a4);
float k = 1.0 - a1 + a1 * 4.0 * cx * cx / asp / asp;
px = (fract(u / asp / 1.06 + 0.5 + t * a2) - 0.5) * asp * 1.06;
py = cy / a3 / max(k, 0.2);
vis = inn(0.5 + px / asp, 0.5 + py);
== shatter
float p = fract(t / a2 + 0.0003);
float gx = floor(cx * a1 + 0.12 * sin(cy * a1 * 1.7));
float gy = floor(cy * a1 + 0.12 * sin(cx * a1 * 1.3 + 1.0));
float e = p * p * m;
float k = n1(gx + 50.0, gy + 50.0);
px = cx - (gx / a1) * e * 1.6 - (k - 0.5) * e * 0.8;
py = cy - (gy / a1) * e * 1.6 - (n1(gy + 50.0, gx + 71.0) - 0.9) * e * 0.8;
vis = step(e * 1.15, k + 0.12) * inn(0.5 + px / asp, 0.5 + py);
wht = 0.35 * near1(p - 0.08, 0.08) * k;
"""

internal const val PRO_LOOKS = """
== none
== blur
float e = b1 * pk(step(0.01, b2), 0.5 + 0.5 * cos(t * 6.2832 / max(b2, 0.01)), 1.0) * pk(step(0.5, b4), sm(q * 2.4 - 0.35), 1.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 24; i++) {
  float a = float(i) * 2.39996;
  float d = sqrt((float(i) + 0.5) / 24.0) * e;
  r += R(ux + cos(a) * d / asp, uy + sin(a) * d) / 24.0;
  g += G(ux + cos(a) * d / asp, uy + sin(a) * d) / 24.0;
  b += B(ux + cos(a) * d / asp, uy + sin(a) * d) / 24.0;
}
float n = (n1(floor(x * 270.0), floor(y * 480.0) + floor(t * 24.0) * 3.0) - 0.5) * b3;
r = r + n;
g = g + n;
b = b + n;
== dir
float p = pk(step(0.01, b3), 1.0 - sm(fract(t / max(b3, 0.01) + 0.0003) * 2.2), 1.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 28; i++) {
  float d = ((float(i) + 0.5) / 28.0 - 0.5) * b1 * p;
  r += R(ux + cos(b2) * d / asp, uy + sin(b2) * d) / 28.0;
  g += G(ux + cos(b2) * d / asp, uy + sin(b2) * d) / 28.0;
  b += B(ux + cos(b2) * d / asp, uy + sin(b2) * d) / 28.0;
}
r = r * (1.0 + b4 * p) + 0.35 * b4 * p;
g = g * (1.0 + b4 * p) + 0.35 * b4 * p;
b = b * (1.0 + b4 * p) + 0.35 * b4 * p;
== radial
float p = pk(step(0.01, b2), 1.0 - sm(fract(t / max(b2, 0.01) + 0.0003) * 2.0), 1.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 16; i++) {
  float d = (float(i) / 16.0) * b1 * p;
  float w = d * b4;
  float z = 1.0 - d * (1.0 - step(0.5, b4));
  float dx = (ux - 0.5) * asp;
  float dy = uy - 0.5;
  r += R(0.5 + (dx * cos(w) - dy * sin(w)) * z / asp, 0.5 + (dx * sin(w) + dy * cos(w)) * z) / 16.0;
  g += G(0.5 + (dx * cos(w) - dy * sin(w)) * z / asp, 0.5 + (dx * sin(w) + dy * cos(w)) * z) / 16.0;
  b += B(0.5 + (dx * cos(w) - dy * sin(w)) * z / asp, 0.5 + (dx * sin(w) + dy * cos(w)) * z) / 16.0;
}
r = r * (1.0 + b3 * p) + 0.4 * b3 * p;
g = g * (1.0 + b3 * p) + 0.4 * b3 * p;
b = b * (1.0 + b3 * p) + 0.4 * b3 * p;
== rgb
float n = floor(t * b2 + 0.001);
float e = b1;
if (b4 > 1.5) {
  e = b1 * (n1(n, 3.0) * 2.0 - 1.0) * step(0.4, n1(n, 12.0));
} else if (b4 > 0.5) {
  e = b1 * beat(t + 0.0005, b2, 1.2);
}
r = R(ux - cos(b3) * e, uy - sin(b3) * e);
b = B(ux + cos(b3) * e, uy + sin(b3) * e);
== ghost
float e = pk(step(0.01, b3), 1.0 - sm(fract(t / max(b3, 0.01) + 0.0003) * 1.6), 1.0);
r = 0.4 * r;
g = 0.4 * g;
b = 0.4 * b;
for (int i = 0; i < 4; i++) {
  float n = (float(i) + 1.0) * e;
  float z = 1.0 - b4 * n;
  r += 0.15 * R(0.5 + (ux - 0.5) * z - b1 * n, 0.5 + (uy - 0.5) * z - b2 * n);
  g += 0.15 * G(0.5 + (ux - 0.5) * z - b1 * n, 0.5 + (uy - 0.5) * z - b2 * n);
  b += 0.15 * B(0.5 + (ux - 0.5) * z - b1 * n, 0.5 + (uy - 0.5) * z - b2 * n);
}
== flash
float e = beat(t + 0.0005, 1.0 / b1, b2);
if (b3 < 0.0) {
  r = r * (1.0 + b3 * e);
  g = g * (1.0 + b3 * e);
  b = b * (1.0 + b3 * e);
} else {
  r = r * (1.0 + b3 * e) + b3 * e * 0.7 * hu(b4, 0.0);
  g = g * (1.0 + b3 * e) + b3 * e * 0.7 * hu(b4, 0.6667);
  b = b * (1.0 + b3 * e) + b3 * e * 0.7 * hu(b4, 0.3333);
}
== neg
float on = step(fract(t / b1 + 0.0003), b2);
float v = (1.0 - l) * (1.0 - b4 * step(0.0, b3)) + 0.04;
float k = pk(step(0.0, b3), 0.8, b4);
r = mix(r, mix(1.0 - r, v * (0.5 + 0.7 * hu(b3, 0.0)), k), on);
g = mix(g, mix(1.0 - g, v * (0.5 + 0.7 * hu(b3, 0.6667)), k), on);
b = mix(b, mix(1.0 - b, v * (0.5 + 0.7 * hu(b3, 0.3333)), k), on);
== tone
r = (mix(l, r, b2) - 0.5) * b1 + 0.5 + b4 + b3;
g = (mix(l, g, b2) - 0.5) * b1 + 0.5 + b4 + b3 * 0.35;
b = (mix(l, b, b2) - 0.5) * b1 + 0.5 + b4 - b3;
== duo
float h = fract(b1 + floor(t * b2 + 0.001) * 0.27);
float v = cl((l - 0.5) * b4 + 0.5);
r = mix(r, v * (0.25 + 0.95 * hu(h, 0.0)) + v * v * 0.25, b3);
g = mix(g, v * (0.25 + 0.95 * hu(h, 0.6667)) + v * v * 0.25, b3);
b = mix(b, v * (0.25 + 0.95 * hu(h, 0.3333)) + v * v * 0.25, b3);
== bw
float n = n1(floor(x * 300.0), floor(y * 530.0) + floor(t * 20.0) * 7.0) - 0.5;
float v = (l - 0.5) * b1 + 0.5 + b4 + b2 * n + b3 * (n1(floor(t * 10.0), 3.0) - 0.5);
r = v;
g = v;
b = v;
== sharp
float e = 0.0022;
float n = (n1(floor(x * 300.0), floor(y * 530.0) + floor(t * 20.0) * 7.0) - 0.5) * b2;
r = r + b1 * (4.0 * r - R(ux - e / asp, uy) - R(ux + e / asp, uy) - R(ux, uy - e) - R(ux, uy + e)) + n;
g = g + b1 * (4.0 * g - G(ux - e / asp, uy) - G(ux + e / asp, uy) - G(ux, uy - e) - G(ux, uy + e)) + n;
b = b + b1 * (4.0 * b - B(ux - e / asp, uy) - B(ux + e / asp, uy) - B(ux, uy - e) - B(ux, uy + e)) + n;
== glow
float sr = 0.0;
float sg = 0.0;
float sb = 0.0;
for (int i = 0; i < 20; i++) {
  float a = float(i) * 2.39996;
  float d = sqrt((float(i) + 0.5) / 20.0) * 0.07;
  float ar = R(ux + cos(a) * d / asp, uy + sin(a) * d);
  float ag = G(ux + cos(a) * d / asp, uy + sin(a) * d);
  float ab = B(ux + cos(a) * d / asp, uy + sin(a) * d);
  float w = cl((max(max(ar, ag), ab) - b1) * 3.0) / 20.0;
  sr += ar * w;
  sg += ag * w;
  sb += ab * w;
}
float e = b2 * pk(step(0.01, b3), 0.55 + 0.45 * sin(t * 6.2832 / max(b3, 0.01)), 1.0);
r = r + sr * e * hu(b4, 0.0);
g = g + sg * e * hu(b4, 0.6667);
b = b + sb * e * hu(b4, 0.3333);
== edge
float e = 0.0035;
float gx = R(ux + e / asp, uy) + G(ux + e / asp, uy) + B(ux + e / asp, uy) - R(ux - e / asp, uy) - G(ux - e / asp, uy) - B(ux - e / asp, uy);
float gy = R(ux, uy + e) + G(ux, uy + e) + B(ux, uy + e) - R(ux, uy - e) - G(ux, uy - e) - B(ux, uy - e);
float w = cl((length(vec2(gx, gy)) - 0.5) * 1.3) * b1 * pk(step(0.01, b2), beat(t + 0.0005, 1.0 / max(b2, 0.01), 1.2), 1.0);
r = r * (1.0 - b4) + w * hu(b3, 0.0);
g = g * (1.0 - b4) + w * hu(b3, 0.6667);
b = b * (1.0 - b4) + w * hu(b3, 0.3333);
== vhs
float j = floor(t * 12.0 + 0.001);
float o = 0.004 * b2 * (vn(y * 40.0, j) - 0.5);
float n = (n1(floor(x * 160.0) + j * 3.0, floor(y * 280.0) + j * 5.0) - 0.5) * 0.22 * b2;
float s = 1.0 - b3 * (0.5 + 0.5 * sin(y * 900.0));
r = (R(ux - b1 + o, uy) * (1.0 - b4) + b4 * 0.55 + n) * s;
g = (G(ux + o, uy) * (1.0 - b4) + b4 * 0.5 + n) * s;
b = (B(ux + b1 + o, uy) * (1.0 - b4) + b4 * 0.55 + n) * s;
== film
float j = floor(t * 12.0 + 0.001);
float v = 1.0 + b3 * (n1(j, 4.0) - 0.5);
float s = b2 * near1(x - n1(floor(j / 3.0), 7.0), 0.002) * step(0.35, n1(j, 9.0)) + b2 * step(0.9985, n1(floor(x * 150.0) + j, floor(y * 260.0) - j));
float w = b4 * cl(1.2 - length(vec2(x - n1(floor(t * 2.0), 2.0), y - 0.2)) * 1.6) * (0.5 + 0.5 * sin(t * 9.0));
r = mix(r, l * 1.05 + 0.08, b1) * v + s + w;
g = mix(g, l * 0.92 + 0.04, b1) * v + s + w * 0.5;
b = mix(b, l * 0.68, b1) * v + s + w * 0.12;
== heat
float o = b1 * (vn(x * 9.0, y * 12.0 + t * b2) - 0.5);
float d = b1 * (vn(x * 14.0 + 5.0, y * 9.0 + t * b2 * 1.3) - 0.5) * 0.6;
r = R(ux + o, uy + d);
g = G(ux + o, uy + d);
b = B(ux + o, uy + d);
== soft
float sr = 0.0;
float sg = 0.0;
float sb = 0.0;
float sw = 0.0;
for (int i = 0; i < 20; i++) {
  float a = float(i) * 2.39996;
  float d = sqrt((float(i) + 0.5) / 20.0) * 0.014;
  float ar = R(ux + cos(a) * d / asp, uy + sin(a) * d);
  float ag = G(ux + cos(a) * d / asp, uy + sin(a) * d);
  float ab = B(ux + cos(a) * d / asp, uy + sin(a) * d);
  float w = cl(1.0 - (abs(ar - r) + abs(ag - g) + abs(ab - b)) * 3.0) + 0.001;
  sr += ar * w;
  sg += ag * w;
  sb += ab * w;
  sw += w;
}
r = mix(r, sr / sw, b1) * (1.0 + b2);
g = mix(g, sg / sw, b1) * (1.0 + b2);
b = mix(b, sb / sw, b1) * (1.0 + b2);
== spectrum
float h = fract(l * b3 + t * b1 + b2);
r = mix(r, hu(h, 0.0), b4);
g = mix(g, hu(h, 0.6667), b4);
b = mix(b, hu(h, 0.3333), b4);
== swap
float n = mod(floor(t * b1 + 0.001), 3.0);
float o = R(ux - b2, uy);
float k = B(ux + b2, uy);
if (n < 0.5) {
  r = g;
  g = k;
  b = o;
} else if (n < 1.5) {
  r = k;
  b = g;
  g = o;
} else {
  r = o;
  b = k;
}
== compare
float p = 0.5 - 0.5 * cos(t * 6.2832 / b1);
float on = step(x, p);
r = mix(r, (mix(l, r, b2) - 0.5) * 1.12 + 0.52, on) + near1(x - p, 0.004);
g = mix(g, (mix(l, g, b2) - 0.5) * 1.12 + 0.52, on) + near1(x - p, 0.004);
b = mix(b, (mix(l, b, b2) - 0.5) * 1.12 + 0.52, on) + near1(x - p, 0.004);
"""

internal const val PRO_OVERS = """
== none
== dots
float w = 0.0;
float hh = 0.0;
for (int i = 0; i < 3; i++) {
  float k = float(i);
  float sc = c1 * (1.0 + 0.55 * k);
  float gx = cx * sc + 0.35 * sin(t * 0.8 + k * 2.0 + cy * 3.0);
  float gy = cy * sc - t * c2 * (1.0 + 0.3 * k);
  float ix = floor(gx) + k * 37.0 + 60.0;
  float iy = floor(gy) + 90.0;
  float d = length(vec2(fract(gx) - 0.2 - 0.6 * n1(ix, iy), fract(gy) - 0.2 - 0.6 * n1(iy, ix + 5.0)));
  float s = c3 * (0.35 + 0.65 * n1(ix + 3.0, iy + 8.0));
  float v = cl((s - d) / (s * 0.7)) * step(0.3, n1(ix + 11.0, iy)) * (0.45 + 0.55 * sin(t * (2.0 + 3.0 * n1(ix, iy + 2.0)) + ix) * step(0.0, c4) + 0.55 * step(c4, -0.001));
  v = max(v, 0.0) + 0.35 * cl(1.0 - d / (s * 2.2)) * cl(1.0 - d / (s * 2.2)) * step(0.3, n1(ix + 11.0, iy));
  w += v * 1.25;
  hh = pk(step(0.03, v), n1(ix + 5.0, iy + 17.0), hh);
}
hh = pk(step(1.5, c4), hh, c4);
r = r + w * hu(hh, 0.0);
g = g + w * hu(hh, 0.6667);
b = b + w * hu(hh, 0.3333);
== gleam
float w = 0.0;
for (int i = 0; i < 2; i++) {
  float k = float(i);
  float sc = c1 * (1.0 + 0.7 * k);
  float gx = cx * sc + 9.0;
  float gy = cy * sc + 9.0 + t * 0.1 * k;
  float ix = floor(gx) + k * 41.0;
  float iy = floor(gy) + k * 17.0;
  float tw = sin(t * c2 * (0.6 + n1(ix, iy)) + 6.2832 * n1(iy, ix));
  w += spark(fract(gx) - 0.25 - 0.5 * n1(ix + 2.0, iy), fract(gy) - 0.25 - 0.5 * n1(ix, iy + 4.0), c3 * 1.9 * (0.4 + 0.6 * n1(ix + 7.0, iy))) * (0.25 + 1.5 * max(tw, 0.0)) * step(0.4, n1(ix + 1.0, iy + 1.0));
}
r = r + w * (0.35 + 0.8 * hu(c4, 0.0));
g = g + w * (0.35 + 0.8 * hu(c4, 0.6667));
b = b + w * (0.35 + 0.8 * hu(c4, 0.3333));
== petals
float w = 0.0;
float sh = 0.0;
for (int i = 0; i < 2; i++) {
  float k = float(i);
  float sc = c1 * (1.0 + 0.6 * k);
  float gx = cx * sc - t * 0.35 * c3 + 0.3 * sin(t + k + cy * 4.0);
  float gy = cy * sc - t * c3;
  float ix = floor(gx) + 80.0 + k * 31.0;
  float iy = floor(gy) + 300.0;
  float a = t * (1.0 + 2.0 * n1(ix, iy)) + 6.2832 * n1(iy, ix);
  float dx = fract(gx) - 0.3 - 0.4 * n1(ix + 2.0, iy);
  float dy = fract(gy) - 0.3 - 0.4 * n1(ix, iy + 6.0);
  float ex = (dx * cos(a) - dy * sin(a)) / c4;
  float ey = (dx * sin(a) + dy * cos(a)) / c4 / (0.35 + 0.3 * abs(sin(a * 1.3)));
  float v = cl((1.0 - length(vec2(ex, ey))) * 5.0) * step(0.45, n1(ix + 9.0, iy + 1.0));
  w = max(w, v);
  sh = pk(step(0.01, v), 0.75 + 0.35 * ex, sh);
}
r = mix(r, sh * (0.18 + 0.85 * hu(c2, 0.0)), w);
g = mix(g, sh * (0.12 + 0.75 * hu(c2, 0.6667)), w);
b = mix(b, sh * (0.18 + 0.75 * hu(c2, 0.3333)), w);
== hearts
float w = 0.0;
for (int i = 0; i < 2; i++) {
  float k = float(i);
  float sc = c1 * (1.0 + 0.7 * k);
  float gx = cx * sc + 0.2 * sin(t * 1.5 + k * 3.0);
  float gy = cy * sc + t * c3;
  float ix = floor(gx) + 40.0 + k * 23.0;
  float iy = floor(gy) + 40.0;
  float s = 0.1 + 0.16 * n1(ix + 4.0, iy);
  float dx = fract(gx) - 0.35 - 0.3 * n1(ix, iy);
  float dy = fract(gy) - 0.35 - 0.3 * n1(iy, ix);
  w += (heart(dx, dy, s) - c4 * heart(dx, dy, s * 0.72)) * step(0.4, n1(ix + 8.0, iy + 3.0));
}
r = r + w * (0.2 + 0.8 * hu(c2, 0.0));
g = g + w * (0.2 + 0.7 * hu(c2, 0.6667));
b = b + w * (0.2 + 0.7 * hu(c2, 0.3333));
== smoke
float v = fb(cx * 3.0 + t * 0.12 * c3, cy * 3.0 + t * c3) * 0.6 + fb(cx * 6.0 - t * 0.2 * c3, cy * 5.0 + t * 1.6 * c3) * 0.4;
float w = cl((v - 0.32) * 2.6) * cl((y - 1.0 + c1) / max(c1, 0.01) * 1.3) * c2;
r = mix(r, 0.92 * (0.35 + 0.65 * hu(c4, 0.0)), w);
g = mix(g, 0.94 * (0.35 + 0.65 * hu(c4, 0.6667)), w);
b = mix(b, 0.97 * (0.35 + 0.65 * hu(c4, 0.3333)), w);
== rays
float a = atan(cx - c3 * asp, cy + 0.8);
float v = (0.5 + 0.5 * sin(a * 21.0 + t * c4)) * (0.5 + 0.5 * sin(a * 37.0 - t * c4 * 1.3 + 2.0)) + 0.25;
float w = v * c2 * cl(1.15 - y) + c2 * 0.4 * step(0.985, n1(floor(cx * 60.0) + 90.0, floor(cy * 60.0 - t * 3.0) + 900.0));
r = r + w * (0.15 + 0.85 * hu(c1, 0.0));
g = g + w * (0.15 + 0.85 * hu(c1, 0.6667));
b = b + w * (0.15 + 0.85 * hu(c1, 0.3333));
== leak
float d = length(vec2(cx - asp * 0.6 * sin(t * c3), cy - 0.5 * cos(t * c3 * 0.7 + 1.0)));
float o = length(vec2(cx + asp * 0.6 * sin(t * c3 * 0.8 + 1.0), cy + 0.5 * cos(t * c3 * 0.5)));
float w = exp(-d * d * 5.0) * c2;
float v = exp(-o * o * 6.0) * c2 * 0.8;
r = 1.0 - (1.0 - cl(r)) * (1.0 - cl(w * hu(c1, 0.0) + v * hu(c4, 0.0)));
g = 1.0 - (1.0 - cl(g)) * (1.0 - cl(w * hu(c1, 0.6667) + v * hu(c4, 0.6667)));
b = 1.0 - (1.0 - cl(b)) * (1.0 - cl(w * hu(c1, 0.3333) + v * hu(c4, 0.3333)));
== neon
float d = min(min(x, 1.0 - x) * asp, min(y, 1.0 - y));
float a = atan(cy, cx);
float f = 0.5 + 0.5 * sin(a * 2.0 - t * c4);
float v = 0.45 + 0.9 * vn(cx * 9.0 + t * 2.0, cy * 9.0 - t * 3.0);
float w = (exp(-d / c3) * 0.8 + exp(-abs(d - c3 * 0.6) / c3 * 6.0) * 0.7) * v * (0.3 + 0.9 * max(f, 1.0 - f));
r = r + w * mix(hu(c1, 0.0), hu(c2, 0.0), f) + w * w * 0.25;
g = g + w * mix(hu(c1, 0.6667), hu(c2, 0.6667), f) + w * w * 0.25;
b = b + w * mix(hu(c1, 0.3333), hu(c2, 0.3333), f) + w * w * 0.25;
== burst
float p = fract(t / c1 + 0.0003);
float k = 9.0 - 5.0 * p;
float v = fb(cx * k + 9.0, cy * k + 9.0 + p * 2.0);
float s = fb(cx * k * 2.7 + 4.0, cy * k * 2.7 + 30.0 - p * 5.0);
float w = c3 * cl((v * 0.65 + s * 0.5 - 0.3) * 2.2) * (near1(q - p * 0.75 + (v - 0.5) * c4 * 0.5, 0.3) * (1.15 - p) + 0.4 * step(q, p * 0.75) * (1.0 - p));
float z = 1.0 - 0.45 * cl(w * 1.3);
r = r * z + w * hu(c2, 0.0) * 1.15 + w * w * 0.45;
g = g * z + w * hu(c2, 0.6667) * 1.15 + w * w * 0.3;
b = b * z + w * hu(c2, 0.3333) * 1.15 + w * w * 0.14;
== lines
float n = floor(t * 12.0 + 0.001);
float a = (atan(cy, cx) / 6.2832 + 0.5) * c1;
float v = n1(floor(a), n);
float w = cl((v - 0.55) * 5.0) * near1(fract(a) - 0.5, 0.5) * edge(q, c3 + 0.18 * n1(floor(a), n + 5.0), 0.12) * c2;
r = mix(r, c4, w);
g = mix(g, c4, w);
b = mix(b, c4, w);
== curtain
float n = floor(t * c3 + 0.001);
float v = vn(x * c1, n * 5.0) * 0.6 + vn(x * c1 * 3.7, n * 9.0) * 0.4;
float w = cl((v - 0.5) * 5.0) * c2 * step(0.45, n1(n, 7.0));
r = mix(r, 0.3 + 0.75 * hu(c4, 0.0), w);
g = mix(g, 0.3 + 0.75 * hu(c4, 0.6667), w);
b = mix(b, 0.3 + 0.75 * hu(c4, 0.3333), w);
== bars
float n = floor(t * c3 + 0.001);
float j = floor(y * c1);
float o = n1(j + 5.0, n + 2.0);
float w = step(1.0 - c2, n1(j, n + 9.0)) * step(o - 0.1, x) * step(x, o + 0.12 + 0.35 * n1(j + 9.0, n)) * step(0.4, n1(n, 31.0));
float h = pk(step(0.0, c4), fract(c4 + 0.4 * n1(j, n + 3.0)), -1.0);
r = mix(r, 0.1 + 0.95 * hu(h, 0.0), w);
g = mix(g, 0.1 + 0.95 * hu(h, 0.6667), w);
b = mix(b, 0.1 + 0.95 * hu(h, 0.3333), w);
== scan
float d = cx * cos(c2) + cy * sin(c2);
float far = 0.5 * (asp * abs(cos(c2)) + abs(sin(c2)));
float p = abs(d - (fract(t / c3 + 0.0003) * 2.6 - 1.3) * far);
float w = exp(-p / c4) * 0.7;
float v = exp(-p / c4 * 7.0);
r = r + w * hu(c1, 0.0) + v;
g = g + w * hu(c1, 0.6667) + v;
b = b + w * hu(c1, 0.3333) + v;
== bolt
float n = floor(t * c2 + 0.001);
float w = 0.0;
for (int i = 0; i < 2; i++) {
  float k = float(i) * 13.0 + n;
  float o = (n1(k, 3.0) - 0.5) * asp + (vn(y * 5.0 + k * 3.0, k) - 0.5) * 0.4 + (vn(y * 22.0, k + 4.0) - 0.5) * 0.09;
  w += (exp(-abs(cx - o) * 110.0) + 0.3 * exp(-abs(cx - o) * 13.0)) * step(0.45, n1(k, 8.0));
}
w = w * c3 * (1.0 - 0.7 * fract(t * c2 + 0.001));
r = r + w * (0.45 + 0.6 * hu(c1, 0.0)) + 0.06 * w;
g = g + w * (0.45 + 0.6 * hu(c1, 0.6667)) + 0.06 * w;
b = b + w * (0.45 + 0.6 * hu(c1, 0.3333)) + 0.1 * w;
== fireworks
for (int i = 0; i < 3; i++) {
  float k = float(i);
  float f = t / c1 + k * 0.37;
  float n = floor(f) * 3.0 + k;
  float p = fract(f);
  float dx = cx - (n1(n, 1.0) - 0.5) * asp * 0.8;
  float dy = cy + 0.05 + 0.3 * n1(n, 2.0) - 0.05 * p * p;
  float d = length(vec2(dx, dy));
  float o = (1.0 - (1.0 - p) * (1.0 - p)) * 0.34 * c3;
  float ry = (atan(dy, dx) / 6.2832 + 0.5) * 26.0;
  float w = near1(fract(ry) - 0.5, 0.3) * step(d, o + 0.01) * exp((d - o) * 9.0) * (1.0 - p) * (0.75 + 0.25 * sin(d * 200.0)) * 2.2;
  float h = fract(c2 + 0.31 * n);
  r = r + w * (0.3 + 0.8 * hu(h, 0.0));
  g = g + w * (0.3 + 0.8 * hu(h, 0.6667));
  b = b + w * (0.3 + 0.8 * hu(h, 0.3333));
}
== halo
float ix = floor(cx * 60.0) + 90.0;
float iy = floor(cy * 60.0) + 90.0;
float d = length(vec2(fract(cx * 60.0) - 0.25 - 0.5 * n1(ix + 3.0, iy), fract(cy * 60.0) - 0.25 - 0.5 * n1(ix, iy + 3.0)));
float a = atan(cy, cx);
float w = step(1.0 - c3, n1(ix, iy)) * cl((0.16 + 0.26 * n1(ix + 8.0, iy) - d) * 5.0) * 1.6 * exp(-abs(q - c2) * 9.0) * (0.5 + 0.5 * sin(t * 5.0 + 40.0 * n1(iy, ix))) * (0.55 + 0.6 * sin(a - t * c4));
r = r + max(w, 0.0) * (0.35 + 1.1 * hu(c1, 0.0));
g = g + max(w, 0.0) * (0.35 + 1.1 * hu(c1, 0.6667));
b = b + max(w, 0.0) * (0.35 + 1.1 * hu(c1, 0.3333));
== heartdust
float ix = floor(cx * 42.0) + 90.0;
float iy = floor(cy * 42.0) + 90.0;
float d = length(vec2(fract(cx * 42.0) - 0.25 - 0.5 * n1(ix + 3.0, iy), fract(cy * 42.0) - 0.25 - 0.5 * n1(ix, iy + 3.0)));
float k = c2 * (1.0 + 0.05 * sin(t * 5.0));
float on = heart(cx, cy, k * 1.18) - 0.9 * heart(cx, cy, k * 0.8) + 0.06;
float w = step(0.45, n1(ix, iy)) * cl((0.14 + 0.24 * n1(ix + 8.0, iy) - d) * 5.0) * 1.7 * on * c3 * (0.5 + 0.5 * sin(t * 4.0 + 50.0 * n1(iy, ix)));
r = r + w * (0.3 + 0.8 * hu(c1, 0.0));
g = g + w * (0.3 + 0.8 * hu(c1, 0.6667));
b = b + w * (0.3 + 0.8 * hu(c1, 0.3333));
== flare
float p = fract(t / c2 + 0.0003);
float o = (p - 0.5) * asp * 0.9 * c4;
float e = sin(p * 3.1416);
float d = length(vec2(cx - o, cy));
float w = (exp(-abs(cy) * 70.0) * exp(-abs(cx - o) * 2.4) + 0.6 * exp(-d * 11.0) + 0.35 * near1(d - 0.22 * (0.5 + p), 0.02)) * c3 * e;
r = r + w * (0.45 + 0.75 * hu(c1, 0.0));
g = g + w * (0.45 + 0.75 * hu(c1, 0.6667));
b = b + w * (0.45 + 0.75 * hu(c1, 0.3333));
== swords
float n = floor(t * c2 + 0.001);
float p = fract(t * c2 + 0.001);
for (int i = 0; i < 3; i++) {
  float k = float(i) * 7.0 + n;
  float a = n1(k, 1.0) * 3.1416;
  float d = abs(cx * cos(a) + cy * sin(a) - (n1(k, 2.0) - 0.5) * 0.7);
  float s = -cx * sin(a) + cy * cos(a);
  float w = exp(-d / (0.0015 + 0.007 * cl(0.6 - abs(s - p + 0.5)))) * cl(1.0 - abs(s - p * 1.8 + 0.9) * 1.6) * c3;
  r = r + w * (0.5 + 0.6 * hu(c1, 0.0));
  g = g + w * (0.5 + 0.6 * hu(c1, 0.6667));
  b = b + w * (0.5 + 0.6 * hu(c1, 0.3333));
}
r = r + c4 * hu(c1, 0.0) * beat(t + 0.0005, c2, 2.0);
g = g + c4 * hu(c1, 0.6667) * beat(t + 0.0005, c2, 2.0);
b = b + c4 * hu(c1, 0.3333) * beat(t + 0.0005, c2, 2.0);
== dark
float bar = step(y, c1) + step(1.0 - c1, y);
float w = (1.0 - c2 * sm(q * 1.7 - 0.25)) * (1.0 - cl(bar)) * (1.0 - c4 * beat(t + 0.0005, 1.0, 1.0));
r = r * w + c3 * hu(0.0, 0.0) * w;
g = g * w;
b = b * w;
== slab
float n = floor(t / c2 + 0.0003);
float p = fract(t / c2 + 0.0003);
float d = cx * cos(c1) + cy * sin(c1);
float far = 0.5 * (asp * abs(cos(c1)) + abs(sin(c1)));
float w = cl((c3 - abs(d - (n1(n, 4.0) * 1.4 - 0.7) * far)) / 0.004) * (1.0 - sm(p * 2.6)) * 0.92;
r = mix(r, 0.35 + 0.65 * hu(c4, 0.0), w);
g = mix(g, 0.35 + 0.65 * hu(c4, 0.6667), w);
b = mix(b, 0.35 + 0.65 * hu(c4, 0.3333), w);
== orbs
float a = (atan(cy, cx) / 6.2832 + 0.5) * c2;
float n = floor(a);
float d = length(vec2((fract(a) - 0.5) * q * 6.2832 / c2, (q - 0.24) * 0.8));
float w = (exp(-d * 26.0) * 1.3 + exp(-d * 9.0) * 0.4) * c3 * (0.45 + 0.55 * sin(t * c4 * 3.0 + n * 2.4)) * cl(q * 9.0 - 0.7);
r = r + max(w, 0.0) * (0.25 + 0.75 * hu(c1, 0.0));
g = g + max(w, 0.0) * (0.25 + 0.75 * hu(c1, 0.6667));
b = b + max(w, 0.0) * (0.25 + 0.75 * hu(c1, 0.3333));
== grille
float w = 1.0 - c2 * (0.5 + 0.5 * sin(x * c1 * 6.2832 + t * c3));
r = r * w;
g = g * w;
b = b * w;
== finder
float ex = min(x, 1.0 - x) * asp;
float ey = min(y, 1.0 - y);
float w = step(0.04, ex) * step(0.04, ey) * step(ex, 0.14) * step(ey, 0.14) * step(min(ex, ey), 0.046);
w = max(w, c1 * step(length(vec2(abs(cx) + abs(cy), 0.0)), 0.035) * step(min(abs(cx), abs(cy)), 0.002));
float d = length(vec2((x - 0.13 / asp * 1.0) * asp, y - 0.075));
float on = cl((0.014 - d) * 300.0) * step(0.5, fract(t));
float bt = box((1.0 - x) * asp - 0.105, y - 0.075, 0.03, 0.013, 0.003) - box((1.0 - x) * asp - 0.105, y - 0.075, 0.026, 0.009, 0.002) * step(0.35 - c2 * 0.35, fract(((1.0 - x) * asp - 0.079) / 0.052));
r = mix(mix(r, 1.0, 0.9 * cl(w + bt)), 1.0, on);
g = mix(mix(g, 1.0, 0.9 * cl(w + bt)), 0.1, on);
b = mix(mix(b, 1.0, 0.9 * cl(w + bt)), 0.1, on);
"""

/** `== naam` wale tukde. */
internal fun parts(text: String): Map<String, String> = text.split("\n== ").drop(1).associate { it.substringBefore("\n").trim() to it.substringAfter("\n", "").trim() }
internal val PRO_MOVE by lazy { parts(PRO_MOVES) }
internal val PRO_LOOK by lazy { parts(PRO_LOOKS) }
internal val PRO_OVER by lazy { parts(PRO_OVERS) }

/** Khaali jagah ka dhundhla background (`bk`); jo harkat use na kare us par ye likha hi nahi jata. */
internal const val PRO_BACK = """
float kr = 0.0;
float kg = 0.0;
float kb = 0.0;
for (int i = 0; i < 12; i++) {
  float a = float(i) * 2.39996;
  float d = sqrt((float(i) + 0.5) / 12.0) * 0.09;
  kr += R(0.5 + cx / asp * 0.7 + cos(a) * d, 0.5 + cy * 0.7 + sin(a) * d) / 12.0;
  kg += G(0.5 + cx / asp * 0.7 + cos(a) * d, 0.5 + cy * 0.7 + sin(a) * d) / 12.0;
  kb += B(0.5 + cx / asp * 0.7 + cos(a) * d, 0.5 + cy * 0.7 + sin(a) * d) / 12.0;
}
r = mix(kr * 0.42 * bk * (1.0 - clear), r, vis);
g = mix(kg * 0.42 * bk * (1.0 - clear), g, vis);
b = mix(kb * 0.42 * bk * (1.0 - clear), b, vis);
"""

/** Ek jod ka poora shader. Kram makereel.py ke `_pro_engine` me bhi yahi. */
internal fun proCore(move: String, look: String, over: String): String {
    val go = PRO_MOVE[move] ?: JOIN_MOVE.getValue(move)
    return HELP + FX_EXTRA.substringBefore("vec3 extra(") + PRO_TOOLS + (if (look in JOIN_LOOK) JOIN_TOOLS else "") + """
vec4 pro(float x, float y, float t, float left, float clear, float asp, float m, float a1, float a2, float a3, float a4, float b1, float b2, float b3, float b4, float c1, float c2, float c3, float c4) {
  float cx = (x - 0.5) * asp; float cy = y - 0.5; float q = length(vec2(cx, cy)); float px = cx; float py = cy; float vis = 1.0; float wht = 0.0; float bk = 0.0;
  { $go }
  float ux = 0.5 + px / asp; float uy = 0.5 + py;
  float r = R(ux, uy); float g = G(ux, uy); float b = B(ux, uy); float br = r; float bg = g; float bb = b; float l = 0.299 * r + 0.587 * g + 0.114 * b;
  { ${PRO_LOOK[look] ?: JOIN_LOOK.getValue(look)} }
  r = mix(br, r, m); g = mix(bg, g, m); b = mix(bb, b, m);
  { ${if ("bk = 1.0" in go) PRO_BACK else "r = r * vis; g = g * vis; b = b * vis;"} }
  float al = mix(A(x, y), cl(A(ux, uy) * vis + abs(wht) * (1.0 - vis)), clear); float top = mix(1.0, al, clear);
  r = cl(r + wht); g = cl(g + wht); b = cl(b + wht); br = r; bg = g; bb = b;
  { ${PRO_OVER.getValue(over)} }
  return vec4(clamp(vec3(mix(br, r, m), mix(bg, g, m), mix(bb, b, m)), 0.0, top), al);
}
vec4 fx(vec2 uv) { float clear = step(500.0, uKind); return pro(uv.x, uv.y, uTime, uKind - 1000.0 * clear, clear, uSize.x / uSize.y, uMix, uRow0.x, uRow0.y, uRow0.z, uRow1.x, uRow1.y, uRow1.z, uRow2.x, uRow2.y, uRow2.z, uAdd.x, uAdd.y, uAdd.z); }
"""
}
