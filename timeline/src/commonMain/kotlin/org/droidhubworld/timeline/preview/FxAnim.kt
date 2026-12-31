package org.droidhubworld.timeline.preview

/**
 * User ki animation recording (29 disambar, 16.42 / 16.43) wali khulne ki animations: har ek apna alag chhota shader (`== naam`), isliye jo lagi ho sirf wahi banti hai.
 * Likhavat aur maan `AnimExtra.kt` jaise (`p` = kitna khula, `o` = 1 - p, `e` = o * o, `n` = 24 fps ginti, `c` = dhakaav, `ax ay` = paardarshita kahan se), aur `FxPro.kt` / `FxJoin.kt` ke saanjhe sutra bhi.
 * p = 1 par theek asli tasveer. Badlo to `python3 scripts/fx_to_python.py`. Naye ant me jodo, naam `AnimPro.RECIPES` me.
 */
internal const val ANIM_PRO = """
== heartrise
float s = 0.12 + 0.03 * sin(p * 14.0) + 1.7 * sq(cl((p - 0.45) / 0.5));
float w = heart(cx, cy - 0.62 * (1.0 - sm(p * 2.4)) + 0.02, s);
c = max(w, cl((p - 0.94) * 20.0));
== glitterwipe
float m = p * 1.6 - 0.3;
float d = x - m + 0.14 * (fb(y * 5.0, 3.0) - 0.5);
float on = cl(0.0 - d / 0.1);
float w = step(0.5, n1(floor(x * 95.0 * asp), floor(y * 95.0))) * cl(1.7 - 3.6 * length(vec2(fract(x * 95.0 * asp) - 0.5, fract(y * 95.0) - 0.5))) * near1(d - 0.03, 0.2) * (0.55 + 0.45 * n1(floor(x * 95.0 * asp) + n, floor(y * 95.0)));
c = max(on, w);
r = (r * on * (1.0 - w) + w) / max(c, 0.001);
g = (g * on * (1.0 - w) + w) / max(c, 0.001);
b = (b * on * (1.0 - w) + w) / max(c, 0.001);
== sandwipe
float m = p * 1.6 - 0.3;
float d = x - m + 0.18 * (fb(y * 4.0, 8.0) - 0.5);
float on = cl(0.0 - d / 0.16);
float w = step(0.6, n1(floor(x * 120.0 * asp), floor(y * 120.0) + floor(n / 3.0))) * near1(d - 0.02, 0.24);
float v = 0.24 + 0.3 * n1(floor(y * 120.0), floor(x * 120.0 * asp));
c = max(on, w);
r = (r * on * (1.0 - w) + v * w) / max(c, 0.001);
g = (g * on * (1.0 - w) + v * 0.92 * w) / max(c, 0.001);
b = (b * on * (1.0 - w) + v * 0.6 * w) / max(c, 0.001);
== neonrays
float a = atan(cy, cx) / 6.2832 * 28.0;
float s = floor(a);
float m = 0.12 + 0.62 * fract(n1(s + 40.0, 2.0) + t * 0.8);
float w = 0.0;
w = cl(1.0 - abs(fract(a) - 0.5) * 5.0) * near1(q - m, 0.13) * min(1.0, o * 2.2) * 1.4;
float s2 = near1(q - 0.6 + 0.1 * n1(n, 4.0), 0.3) * step(0.62, n1(floor(a * 2.3) + 90.0, floor(q * 9.0) + n)) * o * 0.7;
w = cl(w + s2);
float on = cl(p * 1.5) * cl(p * 1.5);
c = max(on, w);
r = (r * on + 0.86 * w) / max(c, 0.001);
g = (g * on + 0.36 * w) / max(c, 0.001);
b = (b * on + w) / max(c, 0.001);
== origami
float s = 0.07 + 0.93 * sm(p);
float a = 1.2 * e;
float dx = cx - 0.34 * asp * e;
float u = (dx * cos(a) + cy * sin(a)) / s;
float v = (cy * cos(a) - dx * sin(a)) / s;
u = u / (1.0 - 0.45 * o);
float f = abs(fract(u / asp * 3.0 + 0.5) - 0.5) * 2.0;
v = v * (1.0 + 0.7 * o * (f - 0.5)) + 0.16 * o * (f - 0.5);
ax = 0.5 + u / asp;
ay = 0.5 + v;
c = inside(ax, ay) * step(0.02, p);
float d = 1.0 - 0.55 * min(1.0, o * 2.0) * step(0.5, fract(u / asp * 3.0 + 0.5));
r = R(ax, ay) * d;
g = G(ax, ay) * d;
b = B(ax, ay) * d;
== cardslide
float k2 = sm((p - 0.6) / 0.4);
float z = mix(2.3, 1.0, k2);
float m = 0.09 * (1.0 - k2);
float u = 0.5 + (x - 0.5) * z + 5.0 * sq(1.0 - cl(p / 0.75));
float v = 0.5 + (y - 0.5) * z + 0.1 * (1.0 - k2) * (fract(u) - 0.5);
float d = 0.03 * (1.0 - cl(p / 0.75));
ax = (fract(u * 0.9999) - 0.5) / (1.0 - 2.0 * m) + 0.5;
ay = (v - 0.5) / (1.0 - 2.0 * m) + 0.5;
c = inside(ax, ay) * cl(p * 6.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 6; i++) {
  float s = (float(i) - 2.5) * d;
  r += R(ax + s, ay) / 6.0;
  g += G(ax + s, ay) / 6.0;
  b += B(ax + s, ay) / 6.0;
}
== photowall
float k2 = 1.0 - sm(p);
float z = 1.0 + 2.4 * k2;
float a = 0.4 * k2;
float u = (cx * cos(a) - cy * sin(a)) * z * (1.0 + 0.9 * k2 * q * q);
float v = (cx * sin(a) + cy * cos(a)) * z * (1.0 + 0.9 * k2 * q * q);
u = u / asp + 0.5;
v = v + 0.5 + 0.5 * k2 * mod(floor(u), 2.0) + 0.6 * k2 * p;
float m = 0.05 * min(1.0, k2 * 6.0);
ax = (fract(u * 0.9999) - 0.5) / (1.0 - 2.0 * m) + 0.5;
ay = (fract(v * 0.9999) - 0.5) / (1.0 - 2.0 * m) + 0.5;
c = inside(ax, ay) * cl((0.5 + 1.6 * p - q) * 40.0) * cl(p * 6.0);
r = R(ax, ay);
g = G(ax, ay);
b = B(ax, ay);
== swipecards
float s = mix(0.62, 1.0, sm((p - 0.7) / 0.3));
float dx = 0.75 * sin(p * 9.4248) * sq(o);
float d = 0.13 * abs(cos(p * 9.4248)) * o;
ax = 0.5 + (x - 0.5 - dx) / s;
ay = 0.5 + (y - 0.5) / s;
r = 0.0;
g = 0.0;
b = 0.0;
float on = 0.0;
for (int i = 0; i < 10; i++) {
  float u = ax + (float(i) - 4.5) * d / 4.5;
  float w = inside(u, ay);
  r += R(u, ay) * w / 10.0;
  g += G(u, ay) * w / 10.0;
  b += B(u, ay) * w / 10.0;
  on += w / 10.0;
}
float v = 0.5 + (x - 0.5 + dx * 1.3) / (s * 0.8);
float m = inside(v, 0.5 + (y - 0.5) / (s * 0.8)) * 0.22 * min(1.0, o * 4.0);
c = max(on, m) * cl(p * 6.0);
r = (r + R(v, 0.5 + (y - 0.5) / (s * 0.8)) * m * (1.0 - on)) / max(max(on, m), 0.001);
g = (g + G(v, 0.5 + (y - 0.5) / (s * 0.8)) * m * (1.0 - on)) / max(max(on, m), 0.001);
b = (b + B(v, 0.5 + (y - 0.5) / (s * 0.8)) * m * (1.0 - on)) / max(max(on, m), 0.001);
== tumblecards
float k2 = 1.0 - sm(p);
float a = 0.75 * k2;
float z = 1.0 + 0.7 * min(1.0, k2 * 3.0);
float u = (cx * cos(a) + cy * sin(a)) * z / asp + 0.5 + 3.2 * k2 * k2;
float v = (cy * cos(a) - cx * sin(a)) * z + 0.5;
float m = 0.06 * min(1.0, k2 * 5.0);
ax = (fract(u * 0.9999) - 0.5) / (1.0 - 2.0 * m) + 0.5;
ay = (v - 0.5) / (1.0 - 2.0 * m) + 0.5;
c = inside(ax, ay) * cl(p * 5.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 6; i++) {
  float s = (float(i) - 2.5) * 0.04 * k2;
  r += R(ax + s, ay) / 6.0;
  g += G(ax + s, ay) / 6.0;
  b += B(ax + s, ay) / 6.0;
}
== photostack
c = 0.0;
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 4; i++) {
  float k2 = float(i);
  float last = step(2.5, k2);
  float s = pk(last, mix(0.42, 1.0, sm((p - 0.62) / 0.36)), 0.34 + 0.05 * k2);
  float px = pk(last, 0.5, 0.26 + 0.24 * k2);
  float py = pk(last, 0.5, 0.44 + 0.1 * mod(k2, 2.0));
  float u = 0.5 + (x - px) / s;
  float v = 0.5 + (y - py) / s;
  float m = 0.07 * pk(last, 1.0 - sm((p - 0.62) / 0.3), 1.0);
  float on = step(0.02 + k2 * 0.15, p) * step(0.0 - m, u) * step(u, 1.0 + m) * step(0.0 - m * asp, v) * step(v, 1.0 + m * asp * 2.2);
  float w = 1.0 - inside(u, v);
  r = pk(on, mix(R(u, v), 0.96, w), r);
  g = pk(on, mix(G(u, v), 0.96, w), g);
  b = pk(on, mix(B(u, v), 0.94, w), b);
  c = max(c, on);
}
ax = 0.5;
ay = 0.5;
== tornpaper
float d = q + 0.2 * (fb(cx * 6.0 + 7.0, cy * 6.0 + 9.0) - 0.5) + 0.03 * (n1(floor(cx * 60.0) + 90.0, floor(cy * 60.0) + 90.0) - 0.5);
float m = 1.25 * p * p + 0.05;
c = step(d, m);
float w = step(m - 0.028, d);
r = mix(r, 0.97, w);
g = mix(g, 0.97, w);
b = mix(b, 0.95, w);
== tornhalves
float m = 0.62 * asp * e;
float s = pk(step(0.0, cx), 1.0, 0.0 - 1.0);
ax = x - s * m / asp;
float u = (ax - 0.5) * asp + 0.09 * (fb(4.0, y * 6.0 + 2.0) - 0.5) + 0.02 * (vn(y * 40.0, 3.0) - 0.5);
c = max(step(0.0, u * s) * inside(ax, y), step(e, 0.002));
float w = step(abs(u), 0.02) * step(0.002, e);
r = mix(R(ax, y), 0.97, w);
g = mix(G(ax, y), 0.97, w);
b = mix(B(ax, y), 0.95, w);
== boltsplit
float k2 = cl((p - 0.42) / 0.58);
float s = pk(step(0.5, x), 1.0, 0.0 - 1.0);
float m = 0.2 * sq(1.0 - k2) * step(0.42, p);
float j = 0.02 * sin(t * 70.0) * (1.0 - k2) * step(0.42, p);
ax = x + s * m + j;
ay = y + 0.4 * m * s;
float d = 0.05 * (1.0 - cl(p * 1.6));
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 12; i++) {
  float a = float(i) * 2.399;
  float u = d * sqrt((float(i) + 0.5) / 12.0);
  r += R(ax + cos(a) * u, ay + sin(a) * u * asp) / 12.0;
  g += G(ax + cos(a) * u, ay + sin(a) * u * asp) / 12.0;
  b += B(ax + cos(a) * u, ay + sin(a) * u * asp) / 12.0;
}
float w = exp(0.0 - abs(cx + 0.09 * (vn(y * 8.0, n) - 0.5)) * 55.0) * near1(p - 0.32, 0.2) * 1.6;
float f = 0.8 * near1(p - 0.45, 0.12);
r = r + w + f;
g = g + 0.55 * w + f;
b = b + 0.25 * w + f;
c = cl(p * 6.0);
== dotsquare
float s = 0.012 + 0.95 * sq(cl(p / 0.62)) * cl(p / 0.62);
float a = 2.6 * (1.0 - cl(p / 0.62));
float u = cx * cos(a) + cy * sin(a);
float v = cy * cos(a) - cx * sin(a);
float k2 = cl((p - 0.58) / 0.42);
c = max(step(max(abs(u), abs(v)), s), step(0.6, p));
float d = 0.05 * (1.0 - k2);
ax = x + d * sin(y * 16.0 + t * 12.0);
ay = y + d * cos(x * 14.0 + t * 10.0);
float w = 1.0 - sm(k2 * 2.2);
r = mix(R(ax, ay), 1.0, w);
g = mix(G(ax, ay), 1.0, w);
b = mix(B(ax, ay), 1.0, w);
== tripanel
float s = min(2.0, floor(x * 3.0));
float m = cl(p * 2.1 - 0.5 * s);
float d = 0.24 * sq(1.0 - m);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 14; i++) {
  float v = mir(y + (float(i) - 6.5) / 6.5 * d + d);
  r += R(x, v) / 14.0;
  g += G(x, v) / 14.0;
  b += B(x, v) / 14.0;
}
float w = 0.9 * near1(m - 0.25, 0.25);
r = r + w;
g = g + w;
b = b + w;
c = cl(m * 9.0);
== brightdrop
float d = 0.2 * e;
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 16; i++) {
  float v = mir(y - 0.5 * e + (float(i) - 7.5) / 7.5 * d);
  r += R(x, v) / 16.0;
  g += G(x, v) / 16.0;
  b += B(x, v) / 16.0;
}
float w = 1.0 + 1.1 * o;
r = r * w + 0.12 * o;
g = g * w + 0.14 * o;
b = b * w + 0.2 * o;
c = cl(p * 6.0);
== diamondhaze
float d = 0.06 * e;
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 14; i++) {
  float a = float(i) * 2.399;
  float s = d * sqrt((float(i) + 0.5) / 14.0);
  r += R(x + cos(a) * s, y + sin(a) * s * asp) / 14.0;
  g += G(x + cos(a) * s, y + sin(a) * s * asp) / 14.0;
  b += B(x + cos(a) * s, y + sin(a) * s * asp) / 14.0;
}
float m = 0.62 * o;
r = mix(r, 0.93, m);
g = mix(g, 0.88, m);
b = mix(b, 0.86, m);
float w = 0.0;
for (int i = 0; i < 12; i++) {
  float k2 = float(i);
  float u = abs(cx - (n1(k2, 1.0) - 0.5) * asp - 0.05 * p);
  float v = abs(cy - (n1(k2, 2.0) - 0.5) + 0.12 * p);
  w += cl((1.0 - (u * 1.5 + v) / (0.03 + 0.05 * n1(k2, 3.0))) * 4.0) * (0.4 + 0.6 * n1(k2, floor(n / 3.0)));
}
w = cl(w) * min(1.0, o * 1.8) * 0.85;
r = mix(r, 1.0, w);
g = mix(g, 0.97, w);
b = mix(b, 0.86, w);
c = cl(p * 4.0);
== dooropen
c = cl((0.5 * sm(p) - abs(x - 0.5)) * 300.0 + 0.5);
float d = 1.0 - 0.45 * min(1.0, o * 3.0) * cl(1.0 - (0.5 * sm(p) - abs(x - 0.5)) * 9.0);
r = r * d;
g = g * d;
b = b * d;
== electricring
float a = atan(cy, cx);
float m = 0.06 + 0.2 * abs(sin(p * 8.0));
float d = q - m + 0.07 * (fb(cos(a) * 2.5 + 12.0, sin(a) * 2.5 + 7.0 + n * 3.0) - 0.5) + 0.05 * (vn(cos(a) * 8.0 + 40.0, sin(a) * 8.0 + 20.0 + n * 5.0) - 0.5);
float w = exp(0.0 - abs(d) * 32.0) * step(0.32, vn(cos(a) * 4.0 + 30.0, sin(a) * 4.0 + 10.0 + n * 2.0)) * step(p, 0.56) * cl(p * 9.0) * 1.5;
float on = step(0.56, p);
float f = on * (1.0 - sm((p - 0.56) / 0.44));
w = cl(w);
c = max(on, w);
r = pk(on, mix(r, 1.0, f), 0.45 + 0.55 * sq(w));
g = pk(on, mix(g, 1.0, f), 0.75 + 0.25 * w);
b = pk(on, mix(b, 1.0, f), 1.0);
== diagroll
float a = 0.42 * e * cos(p * 9.0);
float u = cx * cos(a) + cy * sin(a);
float v = cy * cos(a) - cx * sin(a);
float z = 1.0 - 0.35 * o;
ax = mir(0.5 + u * z / asp + 0.62 * e * cos(p * 7.0));
ay = mir(0.5 + v * z + 0.5 * e * cos(p * 7.0));
r = R(ax, ay);
g = G(ax, ay);
b = B(ax, ay);
c = cl(p * 7.0);
== speedlines
float s = floor(y * 80.0);
float m = n1(s, floor(n / 2.0));
float u = fract(x * (0.7 + m) + t * (3.0 + 5.0 * m) + n1(s, 7.0));
float w = step(0.55, m) * near1(u - 0.5, 0.2 + 0.3 * m) * (0.5 + 0.5 * m) * cl(p * 5.0) * cl((1.0 - p) * 2.4);
float on = step(0.54, p);
float f = 1.0 - sm((p - 0.54) / 0.24);
float v = mix(1.0, 0.0, on);
c = max(on, w);
r = pk(on, mix(r, 1.0, max(f, w * 0.8)), 1.0);
g = pk(on, mix(g, 1.0, max(f, w * 0.8)), 1.0);
b = pk(on, mix(b, 1.0, max(f, w * 0.8)), 1.0);
== goldswirl
float a = atan(cy, cx) / 6.2832;
float m = fract(a - p * 2.1 + q * 0.7);
float gx = floor((cx + 0.05 * sin(t * 3.0 + cy * 9.0)) * 75.0);
float gy = floor((cy + 0.05 * cos(t * 3.0 + cx * 9.0)) * 75.0);
float k2 = n1(gx + 200.0, gy + 200.0);
float w = step(0.45, k2) * cl(1.7 - 3.4 * length(vec2(fract((cx + 0.05 * sin(t * 3.0 + cy * 9.0)) * 75.0) - 0.5, fract((cy + 0.05 * cos(t * 3.0 + cx * 9.0)) * 75.0) - 0.5))) * (0.35 + 0.65 * n1(gx + n, gy + 90.0)) * near1(q - 0.36 - 0.1 * p, 0.3) * cl(p * 2.6 - m) * cl(o * 1.9);
w = cl(w * 1.5 + near1(m - 0.04, 0.05) * near1(q - 0.36, 0.09) * step(p, 0.5));
float on = sm((p - 0.38) / 0.4 + 0.5 * (0.5 - q));
on = max(on, step(0.97, p));
c = max(on, w);
r = (r * on * (1.0 - w) + w) / max(c, 0.001);
g = (g * on * (1.0 - w) + 0.86 * w) / max(c, 0.001);
b = (b * on * (1.0 - w) + 0.62 * w) / max(c, 0.001);
== pinkswirl
float m2 = length(vec2(cx * 1.25, cy * 0.85));
float a = atan(cy, cx) / 6.2832;
float m = fract(0.0 - a - p * 2.4);
float gx = floor((cx + 0.03 * sin(t * 5.0 + cy * 12.0)) * 85.0);
float gy = floor((cy + 0.03 * cos(t * 5.0 + cx * 12.0)) * 85.0);
float s = 0.08 + 0.55 * p;
float w = step(0.35, n1(gx + 150.0, gy + 250.0)) * cl(1.7 - 3.4 * length(vec2(fract((cx + 0.03 * sin(t * 5.0 + cy * 12.0)) * 85.0) - 0.5, fract((cy + 0.03 * cos(t * 5.0 + cx * 12.0)) * 85.0) - 0.5))) * (0.3 + 0.7 * n1(gx + n, gy + 60.0)) * near1(m2 - s * 0.7, s * 0.6 + 0.06) * cl(o * 1.8) * cl(p * 8.0);
w = cl(w * 1.4 + near1(m, 0.08) * near1(m2 - s * 0.8, 0.05) * step(p, 0.6));
float on = max(sm((p - 0.42) / 0.36 + 0.5 * (0.4 - q)), step(0.97, p));
c = max(on, w);
r = (r * on * (1.0 - w) + w) / max(c, 0.001);
g = (g * on * (1.0 - w) + (0.55 + 0.3 * w) * w) / max(c, 0.001);
b = (b * on * (1.0 - w) + (0.78 + 0.15 * w) * w) / max(c, 0.001);
== neonring
float a = atan(cy, cx);
float d = q - 0.16 - 0.75 * p + 0.07 * (fb(cos(a) * 1.8 + 9.0, sin(a) * 1.8 + 6.0 + t * 2.0) - 0.5);
float w = cl(exp(0.0 - abs(d) * 16.0) * 1.7) * min(1.0, o * 2.4);
float on = max(cl(0.0 - d * 12.0) * cl(p * 5.0), step(0.98, p));
float f = 0.7 * o;
c = max(on, w);
r = (mix(r, 1.0, f) * on * (1.0 - w) + w) / max(c, 0.001);
g = (mix(g, 0.95, f) * on * (1.0 - w) + 0.96 * w) / max(c, 0.001);
b = (mix(b, 0.6, f) * on * (1.0 - w) + 0.42 * w) / max(c, 0.001);
== filmwheel
float k2 = 1.0 - sm((p - 0.55) / 0.45);
float h = cx / asp * 2.0;
float z = 1.0 + 1.9 * k2;
float u = 0.5 + (x - 0.5) * z * (1.0 - 0.18 * k2 * h * h) + 2.2 * sq(1.0 - cl(p / 0.8));
float v = 0.5 + cy * z * (1.0 - 0.3 * k2 * h * h) * (1.0 - 0.28 * k2);
float m = 0.05 * min(1.0, k2 * 4.0);
ax = (fract(u * 0.9999) - 0.5) / (1.0 - 2.0 * m) + 0.5;
ay = (v - 0.5) / (1.0 - 2.0 * m) + 0.5;
float on = inside(ax, ay);
c = step(0.0, v) * step(v, 1.0) * cl(p * 5.0);
float d = on * (1.0 - 0.45 * k2 * h * h);
r = R(ax, ay) * d;
g = G(ax, ay) * d;
b = B(ax, ay) * d;
ax = 0.5;
ay = 0.5;
== burnedge
float d = 0.75 * fb(cx * 4.0 + 6.0, cy * 4.0 + 3.0) + 0.25 * x;
float a = p * 1.2 - 0.05 - d;
float w = near1(a, 0.055) * min(1.0, o * 6.0);
c = max(step(0.0, a), w);
r = mix(r, 0.9, w);
g = mix(g, 0.9, w);
b = mix(b, 0.92, w);
== spincard
float k2 = sm(p);
float a = 9.4248 * (1.0 - k2);
float w = cos(a);
float s = mix(0.4, 1.0, sm((p - 0.62) / 0.38));
float v = sin(a) * 0.5;
float u = (x - 0.5) / s;
float d = max(abs(w), 0.03) * pk(step(0.0, w), 1.0, 0.0 - 1.0);
float f = 1.0 / max(0.2, 1.0 - u * v / d * 0.7);
ax = 0.5 + u / d * f;
ay = 0.5 + (y - 0.5) / s * f;
c = inside(ax, ay) * cl(p * 8.0);
float m = 1.0 - sm((p - 0.3) / 0.4);
r = mix(R(ax, ay), 1.0, m);
g = mix(G(ax, ay), 1.0, m);
b = mix(B(ax, ay), 1.0, m);
== moonflash
float m = 0.05 + 1.0 * sq(cl(p / 0.5));
float d = m - q;
float w = near1(d, 0.09) * step(p, 0.55);
float f = 1.0 - sm((p - 0.15) / 0.85);
c = max(step(0.0, d), 0.75 * w);
r = mix(r, 0.62 + 0.45 * l, f);
g = mix(g, 0.74 + 0.4 * l, f);
b = mix(b, 1.0, f);
r = mix(r, 0.3, w * step(d, 0.0));
g = mix(g, 0.3, w * step(d, 0.0));
b = mix(b, 1.0, w * step(d, 0.0));
== mosaicpop
float s = floor(4.0 + 44.0 * p * p);
float gx = floor(x * s * asp);
float gy = floor(y * s);
float on = step(0.92 - p * 0.95, 1.0 - n1(gx + 20.0, gy + s));
float u = (gx + 0.5) / (s * asp);
float v = (gy + 0.5) / s;
float k2 = step(0.55, p) * step(n1(gx + 5.0, gy + 9.0), (p - 0.55) * 2.4);
ax = pk(k2, x, min(u, 0.999));
ay = pk(k2, y, v);
r = R(ax, ay);
g = G(ax, ay);
b = B(ax, ay);
c = cl(p * 8.0) * max(on, step(0.15, p));
== zoompulse
float m = 0.42 * o * abs(sin(p * 9.4248 + 1.2));
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 16; i++) {
  float s = 1.0 - m * float(i) / 15.0;
  r += R(0.5 + (x - 0.5) * s, 0.5 + (y - 0.5) * s) / 16.0;
  g += G(0.5 + (x - 0.5) * s, 0.5 + (y - 0.5) * s) / 16.0;
  b += B(0.5 + (x - 0.5) * s, 0.5 + (y - 0.5) * s) / 16.0;
}
float w = 1.0 + 0.5 * m;
r = r * w;
g = g * w;
b = b * w;
c = cl(p * 6.0);
== jumpzoom
float k2 = min(2.0, floor(p * 3.0));
float m = cl(fract(p * 3.0) * 3.0);
float s = 0.42 + 0.29 * k2 + 0.0;
float z = pk(step(2.5, p * 3.0), 1.0, mix(s, min(1.0, s + 0.29), sm(fract(p * 3.0) * 3.0 - 2.0)));
float d = 0.22 * (1.0 - m) * step(0.01, o);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 14; i++) {
  float a = z * (1.0 - d * float(i) / 13.0);
  r += R(0.5 + (x - 0.5) * a, 0.5 + (y - 0.5) * a) / 14.0;
  g += G(0.5 + (x - 0.5) * a, 0.5 + (y - 0.5) * a) / 14.0;
  b += B(0.5 + (x - 0.5) * a, 0.5 + (y - 0.5) * a) / 14.0;
}
c = cl(p * 8.0);
== rollblur
float a = 0.6 * e;
float u = cx * cos(a) + cy * sin(a);
float v = cy * cos(a) - cx * sin(a);
float d = 0.22 * o * min(1.0, p * 8.0 + 0.3);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 16; i++) {
  float s = mir(0.5 + v + 2.0 * e + (float(i) - 7.5) / 7.5 * d);
  r += R(mir(0.5 + u / asp), s) / 16.0;
  g += G(mir(0.5 + u / asp), s) / 16.0;
  b += B(mir(0.5 + u / asp), s) / 16.0;
}
float w = 0.35 * o * o;
r = r + w;
g = g + w;
b = b + w;
c = cl(p * 6.0);
== marbleflow
float u = x;
float v = y;
for (int i = 0; i < 5; i++) {
  float s = 2.0 + 2.6 * float(i);
  u += 0.34 * e / (1.0 + float(i)) * sin(v * s * 2.2 + t * 1.2 + float(i) * 1.7);
  v += 0.34 * e / (1.0 + float(i)) * cos(u * s * 2.2 - t * 1.1 + float(i) * 2.3);
}
ax = mir(u);
ay = mir(v);
float w = 1.0 + 0.9 * o;
r = 0.5 + (R(ax, ay) - 0.5) * w;
g = 0.5 + (G(ax, ay) - 0.5) * w;
b = 0.5 + (B(ax, ay) - 0.5) * w;
c = cl(p * 7.0);
== shardjoin
float gx = step(0.5, x);
float gy = step(0.5, y);
float s = 1.0 - 0.45 * sm(o * 1.3);
float px = 0.5 + (gx - 0.5) * 0.5 * s + (gx - 0.5) * 0.12 * o;
float py = 0.5 + (gy - 0.5) * 0.5 * s + (gy - 0.5) * 0.1 * o;
float a = 0.5 * o * (n1(gx + 3.0, gy + 5.0) - 0.5);
float u = (x - px) * asp;
float v = y - py;
float m = 1.0 + 0.9 * o * (n1(gx + 7.0, gy + 2.0) - 0.5) * v * 4.0;
ax = 0.25 + 0.5 * gx + (u * cos(a) + v * sin(a)) / asp / s * m;
ay = 0.25 + 0.5 * gy + (v * cos(a) - u * sin(a)) / s;
c = step(0.5 * gx, ax) * step(ax, 0.5 + 0.5 * gx) * step(0.5 * gy, ay) * step(ay, 0.5 + 0.5 * gy) * cl(p * 5.0);
float d = 1.0 - 0.3 * o * n1(gx + 1.0, gy + 8.0);
r = R(ax, ay) * d;
g = G(ax, ay) * d;
b = B(ax, ay) * d;
== starflash
float a = 0.5 + 0.9 * o;
float u = cx * cos(a) + cy * sin(a);
float v = cy * cos(a) - cx * sin(a);
float d = 0.05 + 3.6 * p * p - gauge(u, v, 11.0);
float w = cl(1.0 - d * 1.4) * min(1.0, o * 2.6);
float m = near1(min(d, 0.0), 0.28) * min(1.0, o * 3.0) * 0.8;
c = max(step(0.0, d), m);
r = pk(step(0.0, d), mix(r, 1.0, w), 1.0);
g = pk(step(0.0, d), mix(g, 1.0, w), 1.0);
b = pk(step(0.0, d), mix(b, 1.0, w), 1.0);
== tvwarm
float h = 0.012 + 0.16 * near1(p - 0.3, 0.3);
float m = sm((p - 0.45) / 0.55);
float d = abs(cy + 0.03 * h * cx);
float w = cl((h - d) / 0.012) * step(p, 0.62) * cl(p * 9.0);
float v = cl((sq(2.0 * x - 1.0) + sq(2.0 * y - 1.0) - 1.15) * 2.0) * (1.0 - m);
w = max(w, v * 0.9);
float s = 0.9 + 0.1 * sin(y * 900.0);
r = mix(r * (0.12 + 0.88 * m) * mix(s, 1.0, m), 0.96, w);
g = mix(g * (0.12 + 0.88 * m) * mix(s, 1.0, m), 0.97, w);
b = mix(b * (0.12 + 0.88 * m) * mix(s, 1.0, m), 0.98, w);
c = cl(p * 6.0);
== confetticrush
float s = 1.0 + 1.5 * o;
float u = cx / s * 30.0;
float v = (cy - 0.25 * e) / s * 30.0;
float gx = floor(u);
float gy = floor(v);
float a = 6.0 * o * (n1(gx + 50.0, gy + 50.0) - 0.5);
float fx = fract(u) - 0.5;
float fy = fract(v) - 0.5;
float m = (1.0 - 0.85 * o * (0.4 + 0.6 * n1(gx + 80.0, gy + 20.0))) * 0.5 + 0.004;
float hx = fx * cos(a) + fy * sin(a);
float hy = fy * cos(a) - fx * sin(a);
float on = step(max(abs(hx), abs(hy) * (1.0 + o * n1(gx + 9.0, gy + 60.0))), m);
ax = 0.5 + (gx + 0.5 + hx * 0.5 / m) / 30.0 / asp;
ay = 0.5 + (gy + 0.5 + hy * 0.5 / m) / 30.0;
c = on * inside(ax, ay) * cl(p * 4.0);
r = R(ax, ay);
g = G(ax, ay);
b = B(ax, ay);
== filmtiles
float gx = step(0.5, x);
float gy = step(0.5, y);
float k2 = pk(gy, pk(gx, 3.0, 0.0), pk(gx, 1.0, 2.0));
float m = cl(p * 2.4 - 0.32 * k2);
float s = 0.03 * (1.0 - sm((p - 0.6) / 0.3));
ax = x + s * (gx * 2.0 - 1.0);
ay = y - s * (gx * 2.0 - 1.0) * 0.6;
c = step(0.02, m) * cl(m * 8.0);
float w = 1.0 - sm((p - 0.62) / 0.36);
float v = 0.299 * R(ax, ay) + 0.587 * G(ax, ay) + 0.114 * B(ax, ay);
v = cl((v - 0.5) * 1.3 + 0.55);
r = mix(R(ax, ay), v, w);
g = mix(G(ax, ay), v, w);
b = mix(B(ax, ay), v, w);
== pageroll
float m = 1.12 * p;
float d = m - x + 0.05 * (y - 0.5) * o;
float s = 0.085 * min(1.0, o * 6.0) + 0.0001;
float a = cl(d / s);
c = step(0.0, d) * step(0.001, p);
float on = step(d, s);
ax = pk(on, cl(m + s * (1.6 - 1.2 * a)), x);
float w = pk(on, 0.55 + 0.6 * sin(a * 3.1416), 1.0 - 0.35 * cl(1.0 - (d - s) / 0.08) * min(1.0, o * 6.0));
r = mix(R(ax, y), 0.8, on * 0.35) * w;
g = mix(G(ax, y), 0.78, on * 0.35) * w;
b = mix(B(ax, y), 0.74, on * 0.35) * w;
ax = pk(on, 0.5, ax);
ay = pk(on, 0.5, y);
== lightband
float m = 1.15 - 1.3 * p;
float d = y - m;
float a = 0.14 * o * step(d, 0.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 10; i++) {
  float v = mir(y + (float(i) - 4.5) / 4.5 * a);
  r += R(x, v) / 10.0;
  g += G(x, v) / 10.0;
  b += B(x, v) / 10.0;
}
float w = cl(exp(0.0 - abs(d) * 24.0) * 1.6) * min(1.0, o * 5.0) * min(1.0, p * 8.0);
float s = pk(step(0.0, d), 1.0, 0.35 + 0.65 * p);
c = max(pk(step(0.0, d), 1.0, cl(p * 1.4)), w);
r = mix(r * s, 1.0, w);
g = mix(g * s, 1.0, w);
b = mix(b * s, 0.98, w);
== furburn
float d = y + 0.24 * (fb(x * 5.0 + 3.0, 7.0 + t * 0.4) - 0.5) + 0.12 * (vn(x * 90.0, y * 14.0) - 0.5);
float a = d - (1.25 - 1.5 * p);
float w = cl(1.0 - a / 0.2) * step(0.0, a) * min(1.0, o * 6.0);
c = step(0.0, a);
r = mix(r, 1.0, w);
g = mix(g, 0.97, w * w);
b = mix(b, 0.85, w * w);
== zigzag
float s = abs(fract(y * 5.0) - 0.5) * 4.0 - 1.0;
ax = mir(x + 0.16 * o * s * cos(p * 12.0));
ay = y;
r = R(ax + 0.02 * o, ay);
g = G(ax, ay);
b = B(ax - 0.02 * o, ay);
c = cl(p * 6.0);
== slashsplit
float m = (cx * 0.7071 + cy * 0.7071) + 0.0001;
float s = pk(step(0.0, m), 1.0, 0.0 - 1.0);
float d = 0.95 * e * s;
ax = x + d * 0.7071 / asp;
ay = y - d * 0.7071;
c = inside(ax, ay) * cl(p * 7.0);
float w = near1(m, 0.03) * o * 1.4;
r = R(ax, ay) + w;
g = G(ax, ay) + w;
b = B(ax, ay) + w;
== cloudpuff
float w = 0.0;
for (int i = 0; i < 9; i++) {
  float k2 = float(i);
  float u = cx - (n1(k2, 11.0) - 0.5) * asp * 0.9;
  float v = cy - 0.62 + 0.95 * p * (0.6 + 0.4 * n1(k2, 12.0));
  w = max(w, cl((0.02 + 0.95 * p * (0.7 + 0.3 * n1(k2, 13.0)) - length(vec2(u, v))) * 60.0));
}
c = max(w, step(0.985, p)) * step(0.005, p);
== cardrain
float d = 0.05 * min(1.0, o * 2.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 10; i++) {
  float a = float(i) * 2.399;
  float s = d * sqrt((float(i) + 0.5) / 10.0);
  r += R(x + cos(a) * s, y + sin(a) * s * asp) / 10.0;
  g += G(x + cos(a) * s, y + sin(a) * s * asp) / 10.0;
  b += B(x + cos(a) * s, y + sin(a) * s * asp) / 10.0;
}
c = cl(p * 2.2);
for (int i = 0; i < 6; i++) {
  float k2 = float(i);
  float a = (n1(k2, 21.0) - 0.5) * 1.3 * o;
  float px = (mod(k2, 2.0) - 0.5) * asp * 0.56;
  float py = (floor(k2 / 2.0) - 1.0) * 0.34 - 1.5 * sq(1.0 - cl(p * 1.7 - 0.1 * k2)) + 1.6 * sq(cl((p - 0.6) / 0.4));
  float u = ((cx - px) * cos(a) + (cy - py) * sin(a)) / 0.3 / asp + 0.5;
  float v = ((cy - py) * cos(a) - (cx - px) * sin(a)) / 0.3 + 0.5;
  float on = inside(u, v);
  r = pk(on, R(u, v), r);
  g = pk(on, G(u, v), g);
  b = pk(on, B(u, v), b);
  c = max(c, on);
}
ax = 0.5;
ay = 0.5;
== stripglitch
float s = floor(y * 7.0);
float k2 = 1.0 - sm((p - 0.55) / 0.45);
float d = 0.3 * k2 * (n1(s + 3.0, floor(n / 4.0)) - 0.5);
float z = 1.0 + 0.7 * k2;
ax = 0.5 + (x - 0.5 + d) * z;
ay = 0.5 + (y - 0.5) * z;
c = inside(ax, ay) * step(0.18 * k2, n1(s + 8.0, floor(n / 3.0) + 2.0)) * cl(p * 5.0);
float w = 0.8 * k2 * step(0.8, n1(floor(n / 2.0), 6.0));
r = R(ax + 0.02 * k2, ay) + w;
g = G(ax, ay) + w;
b = B(ax - 0.02 * k2, ay) + w;
== crossshake
float d = 0.2 * e;
float k2 = 0.06 * o * sin(p * 28.0);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 14; i++) {
  float s = (float(i) - 6.5) / 6.5 * d;
  r += R(mir(x + k2 + s), mir(y - k2 + s * 0.8)) / 14.0;
  g += G(mir(x + k2 + s), mir(y - k2 + s * 0.8)) / 14.0;
  b += B(mir(x + k2 + s), mir(y - k2 + s * 0.8)) / 14.0;
}
float w = cl((0.35 - p) / 0.3) * 0.9;
r = r + w;
g = g + w;
b = b + w;
c = cl(p * 8.0);
== windydrop
float k2 = sm((p - 0.06) / 0.8);
float s = 0.05 + 0.95 * k2 * k2;
float a = 3.2 * (1.0 - k2);
float z = max(abs(cos(9.0 * (1.0 - k2))), 0.05);
float px = cx - 0.2 * asp * sin(6.0 * (1.0 - k2)) * (1.0 - k2);
float py = cy + 0.45 * (1.0 - k2);
ax = 0.5 + (px * cos(a) + py * sin(a)) / (s * z) / asp;
ay = 0.5 + (py * cos(a) - px * sin(a)) / s;
c = inside(ax, ay) * step(0.06, p);
float w = 1.0 - sm((p - 0.45) / 0.35);
r = mix(R(ax, ay), 1.0, w);
g = mix(G(ax, ay), 1.0, w);
b = mix(B(ax, ay), 1.0, w);
== dustsettle
float d = 0.6 * n1(floor(x * 170.0 * asp), floor(y * 170.0)) + 0.4 * fb(cx * 5.0 + 9.0, cy * 5.0 + 4.0) + 0.12 * cl(1.0 - q * 1.6);
float a = p * 1.3 - 0.03 - d;
c = step(0.0, a) * step(0.001, p);
float w = near1(a, 0.12) * 0.35;
r = r + w;
g = g + w;
b = b + w;
== rotaryopen
float k2 = sm(p / 0.6);
float a = 1.5708 * k2;
float u = cx * cos(a) + cy * sin(a);
float s = 0.015 * cl(p * 8.0) + 0.05 * k2 + 1.3 * sq(cl((p - 0.5) / 0.5));
c = cl((s - abs(u)) / 0.004) * step(0.001, p);
== turnslit
float a = 1.1 * sm(p);
float u = cx * cos(a) - cy * sin(a);
c = cl((0.01 + 0.13 * p + 1.4 * p * p * p - abs(u)) / 0.004) * step(0.001, p);
== chalkrub
float u = (1.05 - x) * asp;
float v = 1.05 - y;
float s = length(vec2(u, v));
float a = atan(v, u) / 1.5708;
float d = 0.55 * a + 0.45 * cl(1.0 - s / 0.9) + 0.12 * (vn(s * 60.0, a * 6.0) - 0.5) + 0.06 * (n1(floor(x * 220.0 * asp), floor(y * 220.0)) - 0.5);
c = cl((p * 1.3 - 0.1 - d) / 0.04);
== windowlight
float gx = floor(x * 2.0);
float gy = floor(y * 3.0);
float k2 = cl((p - 0.6 * n1(gx + 4.0, gy + 7.0)) / 0.25);
float d = max(abs(fract(x * 2.0) - 0.5), abs(fract(y * 3.0) - 0.5)) * 2.0;
float w = k2 * (1.0 - step(0.9, d) * min(1.0, o * 5.0));
r = r * w;
g = g * w;
b = b * w;
c = cl(p * 8.0);
== splicein
float s = floor(y * 4.0 * 0.9999);
float k2 = 1.0 - sm((p - 0.12 * s) / 0.6);
ax = x + (1.0 - 2.0 * mod(s, 2.0)) * k2 * 1.05;
c = inside(ax, y) * step(0.001, p);
r = R(ax, y);
g = G(ax, y);
b = B(ax, y);
== rectopen
float d = max(abs(x - 0.5), abs(y - 0.5)) - 0.5 * sm(p);
c = step(d, 0.0) * step(0.001, p);
float w = step(0.0 - 0.014, d) * min(1.0, o * 8.0);
r = mix(r, 1.0, w);
g = mix(g, 1.0, w);
b = mix(b, 1.0, w);
== scenecuts
float s = floor(p * 6.0);
float k2 = step(5.0, s);
float z = mix(1.6 + 1.4 * n1(s + 2.0, 3.0), 1.0, k2);
ax = 0.5 + (n1(s + 6.0, 5.0) - 0.5) * (1.0 - 1.0 / z) + (x - 0.5) / z;
ay = 0.5 + (n1(s + 9.0, 8.0) - 0.5) * (1.0 - 1.0 / z) + (y - 0.5) / z;
c = max(k2, step(0.2, fract(p * 6.0)));
r = R(ax, ay);
g = G(ax, ay);
b = B(ax, ay);
== sootreveal
float a = p * 1.75 - 0.2 - fb(cx * 5.0 + 2.0, cy * 5.0 + 4.0) - 0.4 * q;
float k2 = cl((p - 0.6) / 0.38);
float w = near1(a, 0.12) * (1.0 - k2);
c = cl(a / 0.06) * max(k2, step(0.3 * (1.0 - k2), n1(floor(x * 200.0 * asp), floor(y * 200.0))));
r = mix(l * 1.5, r, k2) + 0.35 * w;
g = mix(l * 1.5, g, k2) + 0.35 * w;
b = mix(l * 1.5, b, k2) + 0.35 * w;
== backlight
float k2 = sm((p - 0.35) / 0.65);
float w = near1(length(vec2(cx - 0.2 * asp, cy + 0.55)), 0.95) * cl(p * 3.0) * o * 0.8;
r = mix(l * 0.3 * cl(p * 2.0), r, k2) + w;
g = mix(l * 0.3 * cl(p * 2.0), g, k2) + w * 0.95;
b = mix(l * 0.3 * cl(p * 2.0), b, k2) + w * 0.85;
c = cl(p * 8.0);
== negflash
float m = sm((p - 0.2) / 0.16);
float k2 = sm((p - 0.62) / 0.3);
float v = mix(cl((l - 0.45) * 2.2 + 0.25), cl((0.75 - l) * 1.6 + 0.5), m);
r = mix(v, r, k2) * cl(p / 0.2);
g = mix(v * 0.98, g, k2) * cl(p / 0.2);
b = mix(v * 0.92, b, k2) * cl(p / 0.2);
c = cl(p * 10.0);
== filmburn
float k2 = sm((p - 0.25) / 0.6);
float d = fb(x * 2.0 - p * 6.0, y * 1.5 + 2.0);
float w = cl(1.0 - p / 0.25);
r = mix(mix(1.0 - 0.55 * d, r, k2), 1.0, w);
g = mix(mix(cl(0.75 - 1.2 * d), g, k2), 0.95, w);
b = mix(mix(cl(0.45 - 0.9 * d), b, k2), 0.85, w);
c = cl(p * 10.0);
== bandslide
float s = floor(y * 3.0 * 0.9999);
float k2 = 1.0 - cl((p - 0.22 * s) / 0.5);
float d = 0.35 * k2 * k2;
ax = x + (1.0 - 2.0 * mod(s, 2.0)) * k2 * k2 * k2;
c = inside(ax, y) * step(0.001, p);
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 12; i++) {
  float u = mir(ax + (float(i) - 5.5) / 5.5 * d);
  r += R(u, y) / 12.0;
  g += G(u, y) / 12.0;
  b += B(u, y) / 12.0;
}
== sliceslide
float s = floor(x * 5.0 * 0.9999);
float k2 = cl((p - 0.15 * s) / 0.25);
float on = step(0.001, k2);
float w = 1.0 - k2;
r = mix(r * 0.18, mix(r, 1.0, w), on);
g = mix(g * 0.18, mix(g, 1.0, w), on);
b = mix(b * 0.18, mix(b, 1.0, w), on);
c = cl(p * 8.0);
== whitesplit
float m = 0.62 * sm(p);
float d = abs(x - 0.5);
float w = step(m - 0.07, d);
c = step(d, m) * step(0.001, p);
r = mix(r, 1.0, w);
g = mix(g, 1.0, w);
b = mix(b, 1.0, w);
== noisewipe
float on = step(0.4, p);
float k2 = sm((p - 0.45) / 0.55);
float z = 0.72 + 0.28 * k2;
float u = 0.5 + (x - 0.5) / z;
float v = 0.5 + (y - 0.5) / z;
float s = floor(y * 14.0);
float w = n1(s + 2.0, floor(n / 2.0) + 3.0);
c = pk(on, inside(u, v) * step(u, 1.2 * cl((p - 0.4) / 0.25)), step(0.55, n1(s + 9.0, floor(n / 2.0) + 5.0)) * step(0.02, p));
ax = pk(on, u, 0.5);
ay = pk(on, v, 0.5);
r = pk(on, R(ax, ay), w);
g = pk(on, G(ax, ay), w * 0.95);
b = pk(on, B(ax, ay), w);
== blackhole
float s = 0.03 + 1.25 * sq(cl((p - 0.12) / 0.75));
float d = q - s;
float k2 = sm((p - 0.5) / 0.35);
float w = sq(near1(max(d, 0.0), 0.3)) * min(1.0, o * 3.0) * cl(p * 6.0);
float v = near1(cy, 0.03) * near1(p - 0.48, 0.2);
float on = step(d, 0.0);
r = pk(on, r * k2, w) + v;
g = pk(on, g * k2, w * 0.97) + v;
b = pk(on, b * k2, w * 0.92) + v;
c = cl(p * 10.0);
== zigzagslice
float s = floor(x * 3.0 * 0.9999);
float v = pk(mod(s, 2.0), 1.0 - y, y);
float d = cl(p * 3.0 - s) * 1.25 - v;
c = step(0.0, d) * step(0.001, cl(p * 3.0 - s));
float w = near1(d, 0.24);
r = mix(r, 1.0, w);
g = mix(g, 1.0, w);
b = mix(b, 1.0, w);
== mysteryshow
float k2 = sm((p - 0.55) / 0.45);
float a = 0.26 * (1.0 - k2);
float s = 0.7 + 0.3 * k2;
float u = 0.5 + (cx * cos(a) + cy * sin(a)) / s / asp;
float v = 0.5 + (cy * cos(a) - cx * sin(a)) / s;
float d = 0.42 - max(abs(u - 0.5), abs(v - 0.5)) + 0.22 * (vn(u * 9.0 + 3.0, v * 40.0) - 0.5);
float on = cl(d / 0.02) * cl(p * 4.0 - 0.3);
float w = 0.82 - 0.14 * fb(cx * 9.0, cy * 9.0);
float m = 0.299 * R(cl(u), cl(v)) + 0.587 * G(cl(u), cl(v)) + 0.114 * B(cl(u), cl(v));
m = mix(w, cl((m - 0.5) * 1.5 + 0.42), on);
r = mix(m, R(cl(u), cl(v)), k2);
g = mix(m, G(cl(u), cl(v)), k2);
b = mix(m * 0.97, B(cl(u), cl(v)), k2);
c = cl(p * 7.0);
== patchwork
float gx = floor(x * 4.0);
float gy = floor(y * 5.0);
float k2 = cl((p - 0.6 * n1(gx + 3.0, gy + 11.0)) / 0.35);
float w = 0.92 * (1.0 - step(0.55, k2));
float v = 0.7 + 0.3 * n1(gx + 8.0, gy + 2.0);
c = step(0.01, k2);
r = mix(r, v, w);
g = mix(g, v, w);
b = mix(b, v, w);
== ghostlayers
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 4; i++) {
  float s = 1.0 + 0.3 * o * float(i);
  float u = 0.5 + (x - 0.5) / s + 0.07 * o * (float(i) - 1.5);
  float v = 0.5 + (y - 0.5) / s - 0.04 * o * (float(i) - 1.5);
  r += R(mir(u), mir(v)) / 4.0;
  g += G(mir(u), mir(v)) / 4.0;
  b += B(mir(u), mir(v)) / 4.0;
}
c = cl(p * 3.0);
== whitefade
float w = sm(cl(o * 1.25));
r = mix(r, 1.0, w);
g = mix(g, 1.0, w);
b = mix(b, 1.0, w);
c = cl(p * 6.0);
== bwscrub
float s = floor(y * 6.0 * 0.9999);
float d = s / 6.0 * 0.7 + 0.3 * pk(mod(s, 2.0), 1.0 - x, x) + 0.05 * (vn(x * 50.0, y * 30.0) - 0.5);
c = cl((p * 1.6 - 0.05 - d) / 0.02);
float k2 = sm((p - 0.62) / 0.36);
r = mix(l * 1.1, r, k2);
g = mix(l * 1.1, g, k2);
b = mix(l * 1.1, b, k2);
== speedslide
float d = 0.45 * e;
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 16; i++) {
  float u = mir(x - 1.8 * e + (float(i) - 7.5) / 7.5 * d);
  r += R(u, y) / 16.0;
  g += G(u, y) / 16.0;
  b += B(u, y) / 16.0;
}
c = cl(p * 6.0);
== rectangleout
float u = 1.0 - sm(p / 0.4);
float k2 = sm((p - 0.84) / 0.16);
float gx = x + 1.15 * u;
float bx = x - 1.15 * u;
float hw = mix(0.41, 0.53, k2);
float hh = mix(0.21, 0.53, k2);
float yc = mix(0.45, 0.5, k2);
float d = 0.3 * u * (1.0 - u);
float v = 0.0;
float w = 0.0;
float w2 = 0.0;
r = 0.0;
g = 0.0;
b = 0.0;
for (int i = 0; i < 8; i++) {
  float s = (float(i) / 7.0 - 0.5) * d;
  float i1 = inside(gx + s, y);
  float i2 = step(abs(bx + s - 0.5), hw) * inside(bx + s, y);
  v += (0.299 * R(gx + s, y) + 0.587 * G(gx + s, y) + 0.114 * B(gx + s, y)) * i1 / 8.0;
  w2 += i1 / 8.0;
  r += R(bx + s, y) * i2 / 8.0;
  g += G(bx + s, y) * i2 / 8.0;
  b += B(bx + s, y) * i2 / 8.0;
  w += i2 / 8.0;
}
float in1 = step(abs(y - yc), hh);
float sh = max(abs(bx - 0.5) - hw, abs(y - yc) - hh);
v = v * 0.82 * (1.0 - 0.6 * cl(1.0 - sh / 0.03) * (1.0 - k2));
w = w * in1;
float f = 0.85 * near1(p - 0.89, 0.07);
r = mix(v, r * in1 / max(w, 0.001), w) + f;
g = mix(v, g * in1 / max(w, 0.001), w) + f;
b = mix(v, b * in1 / max(w, 0.001), w) + f;
c = max(w2, w) * step(0.001, p);
ax = pk(step(0.5, w), bx, clamp(gx, 0.0, 1.0));
== annular
float z = sm(p / 0.86);
float sp = 5.2 * (1.0 - z);
float rad = mix(0.3, 1.25, z * z) * max(asp, 0.7);
float gp = mix(0.84, 1.02, cl(z * 1.6 - 0.5));
c = 0.0;
for (int i = 0; i < 2; i++) {
  float f = float(i) * 2.0 - 1.0;
  float v = clamp(cx / rad, -0.999, 0.999);
  float s = 1.0 + 0.36 * f * sqrt(1.0 - v * v);
  v = clamp(cx / (rad * s), -0.999, 0.999);
  s = 1.0 + 0.36 * f * sqrt(1.0 - v * v);
  v = clamp(cx / (rad * s), -0.999, 0.999);
  float cs = sqrt(1.0 - v * v);
  float a = (atan(v, f * cs) + sp) / 6.2832;
  float hh = 0.16 * s * mix(1.0, 3.4, z * z);
  float yc = 0.11 * f * cs * (1.0 - z);
  float on = step(abs(cx), rad * s * 0.998) * step(abs(cy - yc), hh) * step(fract(a * 28.0), gp);
  c = max(c, on * step(abs(fract(a + 0.5) - 0.5), mix(0.2, 0.55, z)));
}
c = max(c * cl(p * 12.0), sm((p - 0.84) / 0.16));
"""

private val ANIM_PART by lazy { ANIM_PRO.split("\n== ").drop(1).associate { it.substringBefore('\n').trim() to it.substringAfter('\n') } }
internal val ANIM_PARTS get() = ANIM_PART.keys
/** Ek animation ka poora shader; maan aur ant `AnimExtra.kt` wale `anim()` ke hi. */
internal fun animCore(id: String): String = HELP + FX_EXTRA.substringBefore("vec3 extra(") + PRO_TOOLS + JOIN_TOOLS + ANIM_EXTRA.lines().filter { it.startsWith("float cloud(") || it.startsWith("float inside(") }.joinToString("\n") + """
vec4 anim(float x, float y, float t, float asp, float p) {
  float r = R(x, y); float g = G(x, y); float b = B(x, y); float br = r; float bg = g; float bb = b;
  float cx = (x - 0.5) * asp; float cy = y - 0.5; float q = length(vec2(cx, cy)); float l = 0.299 * r + 0.587 * g + 0.114 * b;
  float o = 1.0 - p; float e = o * o; float n = floor(t * 24.0 + 0.001); float c = 1.0; float ax = x; float ay = y;
  { ${ANIM_PART.getValue(id)} }
  float done = step(0.9995, p);
  float al = A(pk(done, x, ax), pk(done, y, ay));
  c = cl(mix(c, 1.0, done));
  return vec4(clamp(mix(r, br, done), 0.0, al) * c, clamp(mix(g, bg, done), 0.0, al) * c, clamp(mix(b, bb, done), 0.0, al) * c, al * c);
}
vec4 fx(vec2 uv) { return anim(uv.x, uv.y, uTime, uSize.x / uSize.y, uMix); }
"""
