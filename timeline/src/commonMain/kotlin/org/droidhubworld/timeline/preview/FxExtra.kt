package org.droidhubworld.timeline.preview

/**
 * Naye effects (`Effects.EXTRA`, `uKind` 120 se isi kram me) aur dhundhle transition (`Transitions.BLUR`, `JOIN_FIRST` se; unme `t` = 0..1 kitna guzra). Apna alag chhota shader, taaki purana bhaari na ho.
 *
 * SUTRA SIRF YAHAN LIKHO: makereel.py ka code isi se banta hai (`python3 scripts/fx_to_python.py`, numba). Isliye likhavat bandhi hui hai:
 * sirf `float`, ek line me ek kaam, `if (..) {` / `} else if (..) {` / `}` apni line par, `for (int i = 0; i < N; i++) {`, aur `? :` ki jagah `pk(shart 0/1, haan, na)`.
 * `R G B(x, y)` = tasveer ka rang (0..1, y upar se); `x y` = jagah; `cx cy` = beech se doori (cx chaudai ke hisaab se); `q` = beech se door; `m` = kitna gehra;
 * `r g b` = nateeja (pehle se asli rang). Jagah hilane wale `m` khud lagayein aur `own = 1.0` karein, baaki par ant me asli tasveer `m` se milti hai.
 */
internal const val FX_EXTRA = """
float pk(float c, float a, float b) { return c > 0.5 ? a : b; }
float h1(float a, float b) { return fract(a * 0.618034 + b * 0.754878 + 0.13); }
float h2(float a, float b) { return fract(a * 0.569840 + b * 0.381966 + 0.57); }
float h3(float a, float b) { return fract(sin(a * 12.9898 + b * 78.233) * 43758.5453); }
float cl(float v) { return clamp(v, 0.0, 1.0); }
float box(float px, float py, float hw, float hh, float rad) { return cl((rad - length(vec2(max(abs(px) - hw + rad, 0.0), max(abs(py) - hh + rad, 0.0)))) / 0.004 + 0.5); }
float dot1(float px, float py, float rad, float soft) { return cl((rad - length(vec2(px, py))) / soft); }
float heart(float px, float py, float size) { float u = px / size; float v = 0.25 - py / size; float a = u * u + v * v - 1.0; return cl(0.5 - (a * a * a - u * u * v * v * v) * 16.0); }
float spark(float px, float py, float size) { float a = abs(px) / size; float d = abs(py) / size; return cl(1.0 - a) * cl(1.0 - d) * cl(0.05 / (a * d * 8.0 + 0.05)); }
float seg(float px, float py, float ax, float ay, float bx, float by, float w) { float u = bx - ax; float v = by - ay; float s = cl(((px - ax) * u + (py - ay) * v) / (u * u + v * v)); return cl((w - length(vec2(px - ax - u * s, py - ay - v * s))) / (w * 0.7) + 0.5); }
float no(float n, float k) { return step(0.5, abs(n - k)); }
float dig(float px, float py, float n, float w) {
  float a = seg(px, py, 0.0, 0.0, 0.5, 0.0, w) * no(n, 1.0) * no(n, 4.0);
  a = max(a, seg(px, py, 0.5, 0.0, 0.5, 0.5, w) * no(n, 5.0) * no(n, 6.0));
  a = max(a, seg(px, py, 0.5, 0.5, 0.5, 1.0, w) * no(n, 2.0));
  a = max(a, seg(px, py, 0.0, 1.0, 0.5, 1.0, w) * no(n, 1.0) * no(n, 4.0) * no(n, 7.0));
  a = max(a, seg(px, py, 0.0, 0.5, 0.0, 1.0, w) * step(0.5, 1.0 - mod(n, 2.0)) * no(n, 4.0));
  a = max(a, seg(px, py, 0.0, 0.0, 0.0, 0.5, w) * no(n, 1.0) * no(n, 2.0) * no(n, 3.0) * no(n, 7.0));
  return max(a, seg(px, py, 0.0, 0.5, 0.5, 0.5, w) * no(n, 0.0) * no(n, 1.0) * no(n, 7.0));
}
vec3 extra(float x, float y, float k, float t, float asp, float m, float gl1, float tu1, float si1) {
  float r = R(x, y);
  float g = G(x, y);
  float b = B(x, y);
  float br = r;
  float bg = g;
  float bb = b;
  float cx = (x - 0.5) * asp;
  float cy = y - 0.5;
  float q = length(vec2(cx, cy));
  float l = 0.299 * r + 0.587 * g + 0.114 * b;
  float own = 0.0;
  //BODY
  if (k < 120.5) {
    float p = fract(t / 1.6 + 0.0003);
    float e = (1.0 - p) * (1.0 - p);
    float s = (cx + cy) * 0.7071;
    float go = 0.16 * e * m * pk(step(0.0, s), 1.0, -1.0);
    float z = 1.0 / (1.0 + 0.62 * e * m);
    float ux = 0.5 + (x - 0.5) * z + go * z / asp * 0.75;
    float uy = 0.5 + (y - 0.5) * z - go * z * 0.75;
    float w = 0.9 * e * m * exp(-abs(s) * 55.0);
    r = R(ux, uy) + w;
    g = G(ux, uy) + w;
    b = B(ux, uy) + w;
    own = 1.0;
  } else if (k < 121.5) {
    float p = fract(t / 1.5 + 0.0003);
    float n = floor((x + 0.25 * y) * 6.0);
    float e = 1.0 - sm(p * 2.2 - 0.12 * n);
    float uy = fract(y + 0.45 * e * m * pk(step(0.5, mod(n, 2.0)), 1.0, -1.0));
    float w = 0.25 * e * m;
    r = R(x, uy) + w;
    g = G(x, uy) + w;
    b = B(x, uy) + w;
    own = 1.0;
  } else if (k < 122.5) {
    float n = floor(t * 2.0 + 0.001);
    float z = 1.0 / (1.0 + 0.5 * h1(n, 3.0) * m);
    float ux = 0.5 + (x - 0.5) * z + (h2(n, 1.0) - 0.5) * (1.0 - z);
    float uy = 0.5 + (y - 0.5) * z + (h1(n, 7.0) - 0.5) * (1.0 - z);
    float w = 0.45 * beat(t + 0.0005, 2.0, 5.0) * m;
    r = R(ux, uy) + w;
    g = G(ux, uy) + w;
    b = B(ux, uy) + w;
    own = 1.0;
  } else if (k < 123.5) {
    float e = beat(t + 0.0005, 1.5, 1.0);
    float a = abs(cx) + abs(cy);
    float rad = 0.2 + 0.2 * e;
    float on = cl((rad - a) / 0.006);
    float z = 1.0 / (1.0 + 0.45 * on);
    float ux = 0.5 + (x - 0.5) * z;
    float uy = 0.5 + (y - 0.5) * z;
    float w = near1(a - rad, 0.012);
    r = R(ux, uy) * (0.55 + 0.5 * on) + w;
    g = G(ux, uy) * (0.55 + 0.5 * on) + w;
    b = B(ux, uy) * (0.55 + 0.5 * on) + w;
  } else if (k < 124.5) {
    float e = beat(t + 0.0005, 1.5, 1.2) * m;
    float z = 1.0 / (1.0 + 0.35 * e);
    float ux = 0.5 + (x - 0.5) * z;
    float uy = 0.5 + (y - 0.5) * z;
    float w = 0.75 * e * cl(1.0 - q / 0.75);
    r = R(ux, uy) * (1.0 + 0.4 * e) + w;
    g = G(ux, uy) * (1.0 + 0.4 * e) + 0.95 * w;
    b = B(ux, uy) * (1.0 + 0.4 * e) + 0.82 * w;
    own = 1.0;
  } else if (k < 125.5) {
    float e = beat(t + 0.0005, 1.0, 1.1);
    r = 0.4 * r;
    g = 0.4 * g;
    b = 0.4 * b;
    for (int i = 0; i < 4; i++) {
      float n = float(i) + 1.0;
      float z = 1.0 / (1.0 + 0.16 * n * e);
      float w = 0.15 + 0.12 * e;
      r += w * R(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z);
      g += w * G(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z);
      b += w * B(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z);
    }
  } else if (k < 126.5) {
    float sx = cx * 5.0 + cy * 2.0;
    float sy = cy * 5.0 - cx * 1.2;
    float up = step(fract(sx), fract(sy));
    float n = floor(t * 8.0 + 0.001);
    float o = h1(floor(sx) * 3.0 + up * 1.7 + n * 1.31, floor(sy) * 2.0 + n * 2.17);
    float w = step(0.8, o) * (1.0 - fract(t * 8.0 + 0.001));
    r = r + 0.85 * w;
    g = g + 0.9 * w;
    b = b + w;
  } else if (k < 127.5) {
    float s = floor(y * 6.0);
    float n = floor(t * 7.0 + 0.001);
    float on = step(0.52, h2(s * 1.7, n * 1.3));
    float ux = x + 0.05 * on * (h2(s, n) - 0.5) * 2.0;
    float w = 0.5 * on * (1.0 - 0.6 * fract(t * 7.0 + 0.001));
    r = R(ux, y) + w;
    g = G(ux, y) + w;
    b = B(ux, y) + w;
  } else if (k < 128.5) {
    float far = edge(q, 0.16, 0.3) * m;
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 12; i++) {
      float z = 1.0 - 0.016 * float(i) * far;
      r += R(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z) / 12.0;
      g += G(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z) / 12.0;
      b += B(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z) / 12.0;
    }
    float w = 1.0 + 0.18 * m;
    float d = 1.0 - 0.45 * far;
    r = ((r - 0.5) * w + 0.5) * d;
    g = ((g - 0.5) * w + 0.5) * d;
    b = ((b - 0.5) * w + 0.5) * d;
    own = 1.0;
  } else if (k < 129.5) {
    float p = fract(t / 2.0 + 0.0003);
    float n = floor(x * 7.0);
    float e = 1.0 - sm(p * 3.4 - 0.3 * n);
    float uy = fract(y + 0.42 * e * m * pk(step(0.5, mod(n, 2.0)), 1.0, -1.0));
    float d = 1.0 - 0.55 * e * m * sq(abs(2.0 * fract(x * 7.0) - 1.0));
    r = R(x, uy) * d;
    g = G(x, uy) * d;
    b = B(x, uy) * d;
    own = 1.0;
  } else if (k < 130.5) {
    float e = beat(t + 0.0005, 2.0, 1.2) * m;
    float o = sin(t * 27.0) * 0.05 * e;
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 8; i++) {
      float ux = 0.5 + (x - 0.5) * (1.0 - 0.08 * e) + o + (float(i) - 3.5) * 0.012 * e;
      r += R(ux, y) / 8.0;
      g += G(ux, y) / 8.0;
      b += B(ux, y) / 8.0;
    }
    r = r + 0.4 * e;
    g = g + 0.4 * e;
    b = b + 0.4 * e;
    own = 1.0;
  } else if (k < 131.5) {
    float ux = 0.5 + (x - 0.5) * (1.0 - 0.08 * m) + 0.032 * m * sin(y * 15.0 + t * 5.0);
    float uy = 0.5 + (y - 0.5) * (1.0 - 0.06 * m) + 0.022 * m * sin(x * 11.0 - t * 4.0);
    r = R(ux + 0.004 * m, uy);
    g = G(ux, uy);
    b = B(ux - 0.004 * m, uy);
    own = 1.0;
  } else if (k < 132.5) {
    float o = 0.012 + 0.006 * sin(t * 2.0);
    float h = 0.4 * l + 0.3 * (0.299 * R(x - o, y) + 0.587 * G(x - o, y) + 0.114 * B(x - o, y)) + 0.3 * (0.299 * R(x, y + o) + 0.587 * G(x, y + o) + 0.114 * B(x, y + o));
    r = cl(h * 2.6 - 0.45);
    g = cl(h * 2.4 - 1.05) + 0.05;
    b = 0.62 * near1(h - 0.3, 0.28) + cl(h * 5.0 - 4.1);
  } else if (k < 133.5) {
    float ox = 0.035 * cos(t * 0.9);
    float oy = 0.03 * sin(t * 1.1);
    float a = G(x + ox, y + oy);
    float d = G(x - ox, y - oy);
    float w = step(0.982, h1(floor(x * 130.0 * asp) * 1.3, floor(y * 130.0) * 1.7)) * (0.5 + 0.5 * sin(t * 4.0 + 30.0 * h2(floor(x * 130.0 * asp), floor(y * 130.0))));
    r = 0.62 * r + 0.42 * a * a + 0.05 + 0.6 * w;
    g = 0.5 * g + 0.16 * d + 0.6 * w;
    b = 0.62 * b + 0.45 * d + 0.16 + 0.6 * w;
  } else if (k < 134.5) {
    r = cl((l + (r - l) * 2.1 - 0.5) * 1.18 + 0.53);
    g = cl((l + (g - l) * 1.7 - 0.5) * 1.15 + 0.49);
    b = cl((l + (b - l) * 1.9 - 0.5) * 1.12 + 0.48);
  } else if (k < 135.5) {
    float n = floor(t * 14.0 + 0.001);
    float w = 0.92 + 0.12 * h1(n, 2.0);
    float s = 0.0;
    for (int i = 0; i < 3; i++) {
      s += near1(x - h2(float(i) * 1.9, floor(n / 5.0)), 0.0016) * step(0.45, h1(float(i), n * 0.7));
    }
    float v = ((l - 0.5) * 1.35 + 0.5) * w * (1.0 - 0.75 * edge(q, 0.32, 0.3)) + 0.35 * s + 0.1 * (h3(floor(x * 360.0 * asp) + n * 3.1, floor(y * 360.0) * 1.7) - 0.5);
    r = v * 1.02;
    g = v * 0.98;
    b = v * 0.88;
  } else if (k < 136.5) {
    float s = cx * 0.8 + cy * 0.5 + 0.12 * sin(cy * 9.0 + t * 0.8);
    float a = fract(s * 1.1 - t * 0.12);
    float w = 0.55 * sq(near1(a - 0.5, 0.2)) * (0.6 + 0.4 * sin(cx * 13.0 - cy * 7.0 + t));
    float c = (a - 0.3) / 0.4;
    r = r + w * (0.55 + 0.45 * cos(6.2832 * c));
    g = g + w * (0.55 + 0.45 * cos(6.2832 * (c - 0.33)));
    b = b + w * (0.55 + 0.45 * cos(6.2832 * (c - 0.67)));
  } else if (k < 137.5) {
    float s = sq(cl(1.0 - length(vec2(cx - 0.04 * sin(t * 0.4), y - 0.3)) / 0.62));
    r = r * (1.12 - 0.1 * y) + 0.1 + 0.7 * s;
    g = g * (0.86 - 0.1 * y) + 0.04 + 0.4 * s;
    b = b * (0.62 + 0.25 * y) + 0.08 * y + 0.1 * s;
  } else if (k < 138.5) {
    float ox = 1.0 / (480.0 * asp);
    float oy = 1.0 / 480.0;
    float e = abs(G(x + ox, y) - G(x - ox, y)) + abs(G(x, y + oy) - G(x, y - oy));
    float n = floor(t * 8.0 + 0.001);
    float dust = h3(floor(x * 300.0 * asp) + n * 2.3, floor(y * 300.0) * 1.9 + n);
    float v = cl(e * 3.4 - 0.12) * (0.55 + 0.6 * dust) + 0.05 * dust;
    r = 0.1 + v;
    g = 0.13 + v;
    b = 0.12 + v * 0.97;
  } else if (k < 139.5) {
    for (int i = 0; i < 7; i++) {
      float n = float(i);
      float p = fract(t * (0.07 + 0.02 * h1(n, 1.0)) + h2(n, 4.0));
      float bx = cx - (p * 1.3 - 0.65) * asp - 0.05 * sin(t * 1.3 + n);
      float by = y - 0.95 + 0.9 * fract(h1(n, 2.0) + p * 0.35) - 0.03 * sin(t * 2.1 + n * 2.0);
      float size = 0.03 + 0.022 * h2(n, 7.0);
      float flap = 0.35 + 0.65 * abs(sin(t * 7.0 + n * 1.7));
      float u = abs(bx) / (size * flap);
      float v = by / size;
      float w = max(cl((0.9 - length(vec2(u - 1.0, v + 0.35 + 0.45 * (u - 0.4)))) * 7.0), cl((0.6 - length(vec2(u - 0.72, v - 0.62 - 0.2 * (u - 0.7)))) * 7.0));
      float d = 0.35 + 0.65 * cl((1.75 - u) * 3.0) * (0.75 + 0.25 * sin(u * 9.0 + v * 4.0));
      float s = cl((1.0 - length(vec2(bx / (size * 0.13), v * 0.95))) * 3.0);
      float c = h1(n, 9.0);
      r = mix(r, pk(step(0.5, c), 1.0, 0.45) * d, w * 0.92);
      g = mix(g, pk(step(0.5, c), 0.62, 0.75) * d, w * 0.92);
      b = mix(b, pk(step(0.5, c), 0.25, 1.0) * d, w * 0.92);
      r = mix(r, 0.12, s);
      g = mix(g, 0.08, s);
      b = mix(b, 0.07, s);
    }
  } else if (k < 140.5) {
    float p = fract(t / 2.4 + 0.0003);
    float w = 0.0;
    for (int i = 0; i < 3; i++) {
      float s = 0.12 + 0.13 * float(i) + 0.05 * p;
      float a = heart(cx, cy + 0.02, s) - heart(cx, cy + 0.02, s - 0.018 - 0.006 * sin(cy * 40.0 + float(i) * 2.0));
      w = max(w, cl(a) * cl(p * 5.0 - float(i) * 0.9 - (cy + 0.5) * 1.2));
    }
    w = w * cl((1.0 - p) * 6.0);
    r = mix(r, 1.0, 0.92 * w);
    g = mix(g, 0.2 + 0.12 * sin(cy * 60.0), 0.92 * w);
    b = mix(b, 0.42, 0.92 * w);
  } else if (k < 141.5) {
    for (int i = 0; i < 10; i++) {
      float n = float(i);
      float p = fract(t * (0.09 + 0.05 * h1(n, 3.0)) + h2(n, 1.0));
      float bx = cx - (h1(n, 5.0) - 0.5) * asp - 0.03 * sin(t * 1.2 + n * 2.0);
      float by = y - 1.12 + 1.24 * p;
      float size = 0.022 + 0.03 * h2(n, 8.0);
      float a = sin(3.14159 * p);
      float w = a * (0.55 * heart(bx, by, size) + 0.4 * sq(cl(1.0 - length(vec2(bx, by)) / (size * 2.4))));
      r = r + w;
      g = g + w * 0.42;
      b = b + w * 0.6;
    }
  } else if (k < 142.5) {
    for (int i = 0; i < 12; i++) {
      float n = float(i);
      float c = t * 0.9 + h1(n, 2.0);
      float e = floor(c);
      float a = sin(3.14159 * fract(c));
      float w = a * a * spark(cx - (h2(n, e * 1.7) - 0.5) * asp, y - 0.05 - 0.9 * h1(n * 1.3, e * 2.3), 0.05 + 0.05 * h2(n, 5.0));
      r = r + w * 1.3;
      g = g + w * 1.25;
      b = b + w * 1.05;
    }
  } else if (k < 143.5) {
    r = r * 0.8;
    g = g * 0.84;
    b = b * 1.02 + 0.05;
    for (int i = 0; i < 3; i++) {
      float n = float(i);
      float s = 9.0 + 6.0 * n;
      float ux = cx * s + t * (0.12 + 0.08 * n);
      float uy = y * s - t * (0.2 + 0.1 * n);
      float a = floor(ux);
      float d = floor(uy);
      float on = step(0.55, h1(a * 1.9 + n, d * 1.3));
      float w = on * dot1(ux - a - 0.2 - 0.6 * h2(a, d), uy - d - 0.2 - 0.6 * h1(a, d + 4.0), 0.09, 0.07) * (0.55 + 0.45 * sin(t * 3.0 + 20.0 * h2(a, d)));
      r = r + w * 0.85;
      g = g + w * 0.92;
      b = b + w;
    }
  } else if (k < 144.5) {
    for (int i = 0; i < 9; i++) {
      float n = float(i);
      float c = t * 1.4 + h1(n, 6.0);
      float e = floor(c);
      float a = 1.0 - fract(c);
      float bx = cx - (h2(n, e * 1.9) - 0.5) * asp;
      float by = y - 0.05 - 0.9 * h1(n * 1.7, e * 1.1);
      float size = 0.09 * (0.5 + 0.8 * a);
      float w = a * (spark(bx, by, size) + 0.7 * spark((bx + by) * 0.7071, (bx - by) * 0.7071, size * 0.6));
      float h = h1(n, e);
      r = r + w * (0.75 + 0.6 * cos(6.2832 * h));
      g = g + w * (0.75 + 0.6 * cos(6.2832 * (h - 0.33)));
      b = b + w * (0.75 + 0.6 * cos(6.2832 * (h - 0.67)));
    }
  } else if (k < 145.5) {
    for (int i = 0; i < 4; i++) {
      float n = float(i);
      float s = 5.0 + 3.0 * n;
      float ux = cx * s + 0.35 * sin(t * 0.7 + n + y * 4.0);
      float uy = y * s - t * (1.1 + 0.35 * n);
      float a = floor(ux);
      float d = floor(uy);
      float w = step(0.35, h1(a * 1.7 + n, d * 1.1)) * dot1(ux - a - 0.25 - 0.5 * h2(a, d), uy - d - 0.25 - 0.5 * h1(a + 3.0, d), 0.13, 0.08) * (0.9 - 0.12 * n);
      r = mix(r, 1.0, w);
      g = mix(g, 1.0, w);
      b = mix(b, 1.0, w);
    }
  } else if (k < 146.5) {
    float n = floor(t * 5.0 + 0.001);
    float a = 0.07 * (h1(n, 1.0) - 0.5);
    float px = cx - 0.03 * (h2(n, 3.0) - 0.5);
    float py = cy - 0.03 * (h1(n, 5.0) - 0.5);
    float ux = px * cos(a) + py * sin(a);
    float uy = py * cos(a) - px * sin(a);
    float hw = 0.41 * asp;
    float on = box(ux, uy, hw, 0.41, 0.03);
    float rim = box(ux, uy, hw + 0.018, 0.428, 0.045);
    float shade = 0.35 * box(ux - 0.012, uy - 0.016, hw + 0.018, 0.428, 0.045);
    float paper = 0.03 * (h3(floor(cx * 260.0), floor(y * 260.0)) - 0.5);
    r = mix(mix((0.93 + paper) * (1.0 - shade), 1.0, rim), R(0.5 + ux / asp / 0.82, 0.5 + uy / 0.82), on);
    g = mix(mix((0.87 + paper) * (1.0 - shade), 1.0, rim), G(0.5 + ux / asp / 0.82, 0.5 + uy / 0.82), on);
    b = mix(mix((0.76 + paper) * (1.0 - shade), 1.0, rim), B(0.5 + ux / asp / 0.82, 0.5 + uy / 0.82), on);
  } else if (k < 147.5) {
    float p = fract(t / 1.5 + 0.0003);
    float e = (1.0 - p) * (1.0 - p);
    float ring = near1(q - 1.1 * p, 0.1) * e;
    float push = 0.06 * ring;
    float ux = x - push * cx / max(q, 0.02) / asp + 0.012 * e * sin(t * 71.0);
    float uy = y - push * cy / max(q, 0.02) + 0.012 * e * cos(t * 57.0);
    float w = 1.3 * e * cl(1.0 - q / (0.12 + 0.5 * p)) + 0.6 * ring;
    float a = 0.0;
    for (int i = 0; i < 14; i++) {
      float n = float(i);
      float s = 6.2832 * h1(n, 1.0);
      float d = (0.25 + 0.7 * h2(n, 3.0)) * sqrt(p);
      a += dot1(cx - cos(s) * d, cy - sin(s) * d - 0.25 * p * p, 0.016 * (1.1 - p), 0.008);
    }
    a = cl(a) * cl(e * 3.0);
    r = R(ux, uy) + w + a;
    g = G(ux, uy) + 0.62 * w + 0.7 * a;
    b = B(ux, uy) + 0.25 * w + 0.2 * a;
  } else if (k < 148.5) {
    float s = 1.0 - 0.75 * cl((y - 0.72) / 0.28) - 0.3 * cl((0.14 - y) / 0.14);
    float w = min(asp, 1.0);
    float px = cx / w;
    float py = (y - 0.87) / w;
    float p = fract(t / 8.0);
    float line = box(px, py, 0.42, 0.005, 0.004);
    float done = line * step(px, -0.42 + 0.84 * p);
    float knob = dot1(px + 0.42 - 0.84 * p, py, 0.014, 0.004);
    float by = py - 0.08;
    float play = step(0.0, px + 0.022) * cl((0.034 - abs(by) - (px + 0.022) * 0.62) / 0.004);
    float skip = box(abs(px) - 0.165, by, 0.0035, 0.022, 0.002) + step(0.128, abs(px)) * cl((0.024 - abs(by) - (abs(px) - 0.128) * 0.7) / 0.004);
    float w2 = cl(play + skip + knob);
    r = max(r * s, 0.0) * (1.0 - cl(line + w2)) + 0.45 * line * (1.0 - done) + done + w2;
    g = max(g * s, 0.0) * (1.0 - cl(line + w2)) + 0.45 * line * (1.0 - done) + 0.18 * done + w2;
    b = max(b * s, 0.0) * (1.0 - cl(line + w2)) + 0.45 * line * (1.0 - done) + 0.2 * done + w2;
  } else if (k < 149.5) {
    float w = min(asp, 1.0);
    float px = cx / w;
    float py = cy / w;
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 16; i++) {
      float a = float(i) * 2.399;
      float d = sqrt((float(i) + 0.5) / 16.0) * 0.07;
      r += 0.42 * R(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
      g += 0.42 * G(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
      b += 0.42 * B(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
    }
    float card = 0.72 * box(px, py, 0.4, 0.56, 0.05);
    r = mix(r, 0.09, card);
    g = mix(g, 0.09, card);
    b = mix(b, 0.12, card);
    float on = box(px, py + 0.15, 0.34, 0.34, 0.03);
    float z = pk(step(asp, 1.0), 1.0, 1.0 / asp);
    float ux = 0.5 + px / 0.68 * z;
    float uy = 0.5 + (py + 0.15) / 0.68 * w / 1.0;
    r = mix(r, R(ux, uy), on);
    g = mix(g, G(ux, uy), on);
    b = mix(b, B(ux, uy), on);
    float p = fract(t / 10.0);
    float line = box(px, py - 0.3, 0.34, 0.006, 0.005);
    float done = line * step(px, -0.34 + 0.68 * p);
    float name = box(px + 0.19, py - 0.24, 0.15, 0.011, 0.01);
    float by = py - 0.42;
    float disc1 = dot1(px, by, 0.062, 0.004);
    float play = step(0.0, px + 0.018) * cl((0.03 - abs(by) - (px + 0.018) * 0.62) / 0.004);
    float skip = box(abs(px) - 0.2, by, 0.004, 0.024, 0.002) + step(0.16, abs(px)) * cl((0.026 - abs(by) - (abs(px) - 0.16) * 0.7) / 0.004);
    float w2 = cl(done + 0.35 * line + 0.8 * name + disc1 + skip + dot1(px + 0.34 - 0.68 * p, py - 0.3, 0.014, 0.004));
    r = mix(r, 1.0, w2) * (1.0 - 0.9 * play);
    g = mix(g, 1.0, w2) * (1.0 - 0.9 * play);
    b = mix(b, 1.0, w2) * (1.0 - 0.9 * play);
  } else if (k < 150.5) {
    float w = min(asp, 1.0);
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 16; i++) {
      float a = float(i) * 2.399;
      float d = sqrt((float(i) + 0.5) / 16.0) * 0.07;
      r += 0.36 * R(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
      g += 0.36 * G(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
      b += 0.36 * B(x + cos(a) * d, y + sin(a) * d * asp) / 16.0;
    }
    float px = cx / w;
    float py = cy / w;
    float d = length(vec2(px, py));
    float s = t * 1.2;
    float ux = px * cos(s) + py * sin(s);
    float uy = py * cos(s) - px * sin(s);
    float on = dot1(px, py, 0.42, 0.005);
    float groove = 0.9 + 0.1 * sin(d * 260.0);
    float gl = 0.28 * sq(abs(cos(atan(py, px) - 0.8))) * sq(abs(cos(atan(py, px) - 0.8)));
    float hole = dot1(px, py, 0.045, 0.004);
    float hub = dot1(px, py, 0.1, 0.004);
    r = mix(r, mix(R(0.5 + ux * w / asp * 1.15, 0.5 + uy * w * 1.15) * groove + gl, 0.8, 0.75 * hub), on) * (1.0 - 0.95 * hole);
    g = mix(g, mix(G(0.5 + ux * w / asp * 1.15, 0.5 + uy * w * 1.15) * groove + gl, 0.82, 0.75 * hub), on) * (1.0 - 0.95 * hole);
    b = mix(b, mix(B(0.5 + ux * w / asp * 1.15, 0.5 + uy * w * 1.15) * groove + gl, 0.86, 0.75 * hub), on) * (1.0 - 0.95 * hole);
  } else if (k < 151.5) {
    float a = 0.62 + 0.1 * sin(t * 0.7) - 1.3 * max(0.0 - tu1, 0.0) + 0.3 * max(tu1, 0.0);
    float px = (x - 0.5) * 1.12 / (1.0 + si1);
    float z = 1.0 / max(1.0 - a * px, 0.12);
    float ux = 0.5 + (px * z * 1.02 + 0.1) * 0.86;
    float uy = 0.5 + (y - 0.46) * z * 1.18 / (1.0 + si1);
    float on = step(0.0, ux) * step(ux, 1.0) * step(0.0, uy) * step(uy, 1.0) * cl(1.25 - 0.55 * abs(z - 0.9));
    r = R(ux, uy) * on;
    g = G(ux, uy) * on;
    b = B(ux, uy) * on;
    float ed = max(max(0.0 - ux, ux - 1.0), max(0.0 - uy, uy - 1.0));
    float gw = gl1 * (0.9 * exp(-max(ed, 0.0) * 16.0) * step(0.0, ed) + 0.5 * exp(min(ed, 0.0) * 40.0) * step(ed, 0.0));
    r = r + gw;
    g = g + gw * 0.92;
    b = b + gw * 0.78;
  } else if (k < 152.5) {
    float h = 0.68;
    float d = cl((y - h) / (1.0 - h));
    float on = step(h, y);
    float wave = on * (0.006 + 0.03 * d) * sin((y - h) * (150.0 - 70.0 * d) - t * 4.0 + 2.0 * sin(cx * 5.0 + t));
    float ux = x + wave;
    float uy = pk(on, h - (y - h) * 1.7 + wave * 0.6, y);
    float s = 1.0 - on * (0.18 + 0.4 * d);
    float w = 0.1 * on * near1(wave / (0.006 + 0.03 * d) - 1.0, 0.25);
    r = R(ux, uy) * s + w;
    g = G(ux, uy) * s + w * 1.05;
    b = B(ux, uy) * s + w * 1.15 + 0.04 * on;
  } else if (k < 153.5) {
    float p = sm(fract(t / 2.2 + 0.0003) * 1.5);
    float s = x + 0.18 * (y - 0.5);
    float f = 1.15 - 1.3 * p;
    float back = 2.0 * f - s;
    float flap = step(s, f) * step(back, 1.0) * step(0.001, p) * step(p, 0.999);
    float ux = back - 0.18 * (y - 0.5);
    float shade = pk(flap, 0.72 + 0.28 * cl((f - s) * 5.0), 1.0 - 0.45 * step(f, s) * cl(1.0 - (s - f) * 6.0) * step(p, 0.999));
    r = pk(flap, 0.35 + 0.5 * R(ux, y), r) * shade;
    g = pk(flap, 0.35 + 0.5 * G(ux, y), g) * shade;
    b = pk(flap, 0.35 + 0.5 * B(ux, y), b) * shade;
  } else if (k < 154.5) {
    float a = atan(cy, cx);
    float w = (0.55 + 0.45 * sin(t * 3.0)) * cl(1.0 - q / 0.8) * (0.35 + edge(q, 0.05, 0.3) * (0.35 * sin(a * 14.0 + t * 0.8) + 0.3 * sin(a * 23.0 - t * 1.1)));
    float z = 1.7 * max(l - 0.52, 0.0);
    r = r * 0.92 + 0.8 * max(w, 0.0) + z * 0.6;
    g = g * 0.92 + 0.72 * max(w, 0.0) + z * 0.55;
    b = b * 0.95 + 0.55 * max(w, 0.0) + z * 0.5;
  } else if (k < 155.5) {
    float s = min(asp, 1.0) * (1.0 + 0.6 * si1);
    float hw = asp * 0.5 - 0.06 * s;
    float hh = 0.5 - 0.08 * s;
    float ex = hw - abs(cx);
    float ey = hh - abs(cy);
    float th = 0.0042 * s;
    float w = cl(1.6 - abs(ex) / th) * step(0.0 - th, ey) * step(ey, 0.1 * s);
    w = max(w, cl(1.6 - abs(ey) / th) * step(0.0 - th, ex) * step(ex, 0.1 * s));
    float fx1 = 0.12 * s - abs(cx);
    float fy1 = 0.085 * s - abs(cy);
    w = max(w, 0.8 * cl(1.5 - abs(fx1) / th) * step(0.0 - th, fy1) * step(fy1, 0.03 * s));
    w = max(w, 0.8 * cl(1.5 - abs(fy1) / th) * step(0.0 - th, fx1) * step(fx1, 0.03 * s));
    float h = 0.042 * s;
    float ux = (cx + hw - 0.105 * s) / h;
    float uy = (cy + hh - 0.045 * s) / h;
    if (abs(uy - 0.5) < 0.8 && abs(ux - 1.1) < 1.6) {
      w = max(w, max(seg(ux, uy, 0.0, 0.0, 0.0, 1.0, 0.09), max(seg(ux, uy, 0.0, 0.0, 0.5, 0.0, 0.09), seg(ux, uy, 0.0, 0.5, 0.5, 0.5, 0.09))));
      w = max(w, max(seg(ux, uy, 0.5, 0.0, 0.5, 0.5, 0.09), seg(ux, uy, 0.15, 0.5, 0.55, 1.0, 0.09)));
      w = max(w, max(seg(ux, uy, 0.85, 0.0, 0.85, 1.0, 0.09), seg(ux, uy, 0.85, 0.0, 1.35, 0.0, 0.09)));
      w = max(w, max(seg(ux, uy, 0.85, 0.5, 1.25, 0.5, 0.09), seg(ux, uy, 0.85, 1.0, 1.35, 1.0, 0.09)));
      w = max(w, max(seg(ux, uy, 1.7, 0.0, 1.7, 1.0, 0.09), max(seg(ux, uy, 1.7, 0.0, 2.2, 0.0, 0.09), seg(ux, uy, 1.7, 1.0, 2.2, 1.0, 0.09))));
    }
    float bx = (cx - hw + 0.125 * s) / h;
    if (abs(uy - 0.5) < 0.8 && abs(bx - 0.9) < 1.3) {
      w = max(w, max(seg(bx, uy, 0.0, 0.05, 1.7, 0.05, 0.07), seg(bx, uy, 0.0, 0.95, 1.7, 0.95, 0.07)));
      w = max(w, max(seg(bx, uy, 0.0, 0.05, 0.0, 0.95, 0.07), seg(bx, uy, 1.7, 0.05, 1.7, 0.95, 0.07)));
      w = max(w, seg(bx, uy, 1.92, 0.35, 1.92, 0.65, 0.1));
      w = max(w, step(0.2, bx) * step(bx, 1.15) * step(0.25, uy) * step(uy, 0.75));
    }
    float vy = (cy - hh + 0.1 * s) / h;
    float vx = (cx + hw - 0.075 * s) / h;
    if (abs(vy - 0.5) < 0.8 && abs(vx - 1.7) < 2.2) {
      float n = floor(mod(t, 60.0) + 0.001);
      w = max(w, max(dig(vx, vy, 0.0, 0.08), dig(vx - 0.8, vy, mod(floor(t / 60.0), 10.0), 0.08)));
      w = max(w, max(dot1(vx - 1.6, vy - 0.3, 0.1, 0.06), dot1(vx - 1.6, vy - 0.75, 0.1, 0.06)));
      w = max(w, max(dig(vx - 1.9, vy, floor(n / 10.0), 0.08), dig(vx - 2.7, vy, mod(n, 10.0), 0.08)));
    }
    float wx = (cx - hw + 0.135 * s) / h;
    if (abs(vy - 0.5) < 0.8 && abs(wx - 0.7) < 1.1) {
      w = max(w, max(seg(wx, vy, 0.0, 0.0, 0.0, 1.0, 0.09), max(seg(wx, vy, 0.5, 0.0, 0.5, 1.0, 0.09), seg(wx, vy, 0.0, 0.5, 0.5, 0.5, 0.09))));
      w = max(w, max(seg(wx, vy, 0.9, 0.0, 0.9, 1.0, 0.09), max(seg(wx, vy, 0.9, 0.0, 1.2, 0.0, 0.09), seg(wx, vy, 0.9, 1.0, 1.2, 1.0, 0.09))));
      w = max(w, max(seg(wx, vy, 1.2, 0.0, 1.45, 0.3, 0.09), max(seg(wx, vy, 1.45, 0.3, 1.45, 0.7, 0.09), seg(wx, vy, 1.45, 0.7, 1.2, 1.0, 0.09))));
    }
    w = w * 0.94;
    float v = dot1(cx + hw - 0.062 * s, cy + hh - 0.066 * s, 0.018 * s, 0.004 * s) * step(fract(t + 0.001), 0.6);
    r = mix(r * (1.0 - w) + w, 0.96, v);
    g = mix(g * (1.0 - w) + w, 0.1, v);
    b = mix(b * (1.0 - w) + w, 0.12, v);
  } else if (k < 156.5) {
    float w = 0.0;
    for (int i = 0; i < 3; i++) {
      float f = float(i);
      float s = (34.0 - 9.0 * f) / (1.0 + si1);
      float u = cx * s + t * (0.35 + 0.2 * f) + 31.0 * f;
      float v = cy * s + t * (0.55 - 0.15 * f) + 17.0 * f;
      float iu = floor(u);
      float iv = floor(v);
      float ha = h1(iu, iv + 3.0 * f);
      float hb = h2(iu + 7.0, iv);
      float h = fract(ha * hb * 91.7 + ha * 7.3);
      float a = fract(hb * ha * 53.3 + hb * 5.1) * 6.2832;
      float du = fract(u) - 0.3 - 0.4 * h1(iu, iv);
      float dv = fract(v) - 0.3 - 0.4 * h2(iu, iv);
      float e = du * cos(a) + dv * sin(a);
      float d = dv * cos(a) - du * sin(a);
      float z = 1.0 + 3.6 * step(0.985, h);
      float j = 0.5 + 0.5 * sin(t * (3.0 + 5.0 * h1(iv, iu)) + h * 90.0);
      w = max(w, step(0.8, h) * cl(1.35 - length(vec2(e / z, d)) / 0.085) * (0.25 + 0.75 * j * j));
    }
    float s2 = fract(t * 0.23 + 0.1);
    float ly = cy - 0.22 * cx + 0.5 - 1.1 * h1(floor(t * 0.23 + 0.1), 4.0);
    w = max(w, 0.7 * cl(1.0 - abs(ly) / 0.0022) * cl(1.0 - abs(cx - asp * (s2 * 2.0 - 1.0)) / 0.08) * step(0.3, h2(floor(t * 0.23 + 0.1), 2.0)));
    r = r * (1.0 - w) + w;
    g = g * (1.0 - w) + w * 0.97;
    b = b * (1.0 - w) + w * 0.9;
  } else if (k < 160.5) {
    float e = 4.0 * t * (1.0 - t);
    float z = 1.0 / (1.0 + 0.45 * e * e);
    float s = near1(t - 0.5, 0.14);
    float ux = 0.5 + (x - 0.5) * z;
    float uy = 0.5 + (y - 0.5) * z;
    float w = s * (0.55 + 0.9 * exp(-abs(cx) * 30.0) + 0.9 * exp(-abs(cy) * 30.0));
    float d = 1.0 - 0.7 * e * edge(q, 0.25, 0.45);
    r = R(ux, uy) * d + w;
    g = G(ux, uy) * d + w;
    b = B(ux, uy) * d + w;
    own = 1.0;
  } else if (k < 161.5) {
    float e = 4.0 * t * (1.0 - t);
    float ux = x + 0.03 * e * sin(y * 42.0 + t * 30.0 + 3.0 * sin(x * 9.0));
    float uy = y + 0.018 * e * cos(x * 31.0 - t * 24.0);
    float w = e * e * (0.65 + 0.5 * sin(y * 7.0 - t * 9.0 + 2.0 * sin(cx * 6.0)));
    r = R(ux, uy) * (1.0 + 0.4 * e) + 1.05 * w;
    g = G(ux, uy) * (1.0 - 0.05 * e) + 0.48 * w;
    b = B(ux, uy) * (1.0 - 0.4 * e) + 0.1 * w;
    own = 1.0;
  } else if (k < 162.5) {
    float e = 4.0 * t * (1.0 - t);
    float ox = 0.035 * e * sin(t * 75.0);
    float oy = 0.025 * e * cos(t * 61.0);
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 14; i++) {
      float z = 1.0 - 0.026 * e * float(i);
      r += R(0.5 + (x - 0.5) * z + ox, 0.5 + (y - 0.5) * z + oy) / 14.0;
      g += G(0.5 + (x - 0.5) * z, 0.5 + (y - 0.5) * z + oy) / 14.0;
      b += B(0.5 + (x - 0.5) * z - ox, 0.5 + (y - 0.5) * z + oy) / 14.0;
    }
    own = 1.0;
  } else if (k < 164.5) {
    float e = 4.0 * t * (1.0 - t);
    float hot = step(k, 163.5);
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 24; i++) {
      float a = float(i) * 2.399;
      float d = sqrt((float(i) + 0.5) / 24.0) * (0.075 - 0.02 * hot) * e;
      float ur = R(x + cos(a) * d, y + sin(a) * d * asp);
      float ug = G(x + cos(a) * d, y + sin(a) * d * asp);
      float ub = B(x + cos(a) * d, y + sin(a) * d * asp);
      float w = 1.0 + hot * 0.9 * e * max(ur + ug + ub - 1.7, 0.0);
      r += ur * w / 24.0;
      g += ug * w / 24.0;
      b += ub * w / 24.0;
    }
    float w = hot * 0.4 * e * abs(sin(t * 15.0));
    r = r + w;
    g = g + w;
    b = b + w;
    own = 1.0;
  } else {
    float e = sm(4.0 * t * (1.0 - t) * 1.2);
    float z = 1.0 - 0.16 * e;
    float ux = 0.5 + (x - 0.5) / z;
    float uy = 0.5 + (y - 0.5) / z;
    float on = box(cx, cy, 0.5 * asp * z, 0.5 * z, 0.003);
    float v = 0.299 * R(ux, uy) + 0.587 * G(ux, uy) + 0.114 * B(ux, uy);
    float w = 0.9 * near1(t - 0.5, 0.1);
    r = mix(0.96, mix(R(ux, uy), v * 0.72 + 0.17, 0.75 * e), pk(step(0.001, e), on, 1.0)) + w;
    g = mix(0.95, mix(G(ux, uy), v * 0.72 + 0.16, 0.75 * e), pk(step(0.001, e), on, 1.0)) + w;
    b = mix(0.92, mix(B(ux, uy), v * 0.72 + 0.15, 0.75 * e), pk(step(0.001, e), on, 1.0)) + w;
    own = 1.0;
  }
  //END
  float mm = pk(own, 1.0, m);
  return clamp(vec3(mix(br, r, mm), mix(bg, g, mm), mix(bb, b, mm)), 0.0, 1.0);
}
"""

/** `FX_CORE` ke chhote saanjhe sutra (hash .. edge) aur `near1`, tasveer ke rang, phir `FX_EXTRA` ke saanjhe sutra. */
internal val HELP by lazy {
    FX_CORE.substringBefore("// Purani film") + FX_CORE.lines().first { it.startsWith("float near1(") } +
        "\nfloat A(float x, float y) { return S(vec2(x, y)).a; }\nfloat R(float x, float y) { return S(vec2(x, y)).r; }\nfloat G(float x, float y) { return S(vec2(x, y)).g; }\nfloat B(float x, float y) { return S(vec2(x, y)).b; }\n"
}
/** Skia ek ke andar ek itni `else if` nahi padh pata ("exceeded max parse depth"): bahar wali lambi kadi ko seedhi `if` me kholo. */
private fun flat(text: String): String {
    var last = ""
    return text.lines().joinToString("\n") { line ->
        // Regex nahi: Android ka regex `}` ko alag padhta hai
        val now = line.takeIf { it.startsWith("  if (k < ") || it.startsWith("  } else if (k < ") }?.substringAfter("(k < ")?.substringBefore(")")
        when {
            now != null -> (if (last.isEmpty()) line else "  }\n  if (k >= $last && k < $now) {").also { last = now }
            line == "  } else {" && last.isNotEmpty() -> "  }\n  if (k >= $last) {"
            else -> line
        }
    }
}
private val EXTRA_CORE by lazy { HELP + flat(FX_EXTRA) + "vec4 fx(vec2 uv) { return vec4(extra(uv.x, uv.y, uKind, uTime, uSize.x / uSize.y, uMix, uRow0.x, uRow0.y, uRow0.z), S(uv).a); }\n" }
private val ANIM_CORE by lazy { HELP + FX_EXTRA.substringBefore("vec3 extra(") + flat(ANIM_EXTRA) + "vec4 fx(vec2 uv) { return anim(uv.x, uv.y, uKind, uTime, uSize.x / uSize.y, uMix); }\n" }
/** `kind` kis shader ka: 2 = `ANIM_EXTRA`, 1 = `FX_EXTRA`, 0 = purana. */
fun fxGroup(kind: Int) = if (kind in ANIM_PRO_FIRST until JOINT_FIRST) ANIM_GROUPS + kind - ANIM_PRO_FIRST else if (kind >= JOINT_FIRST) JOINT_GROUPS + JOINT_SHADERS[kind - JOINT_FIRST] else if (kind >= VEIL_FIRST) VEIL_GROUPS + VEIL_SHADERS[kind - VEIL_FIRST] else if (kind >= PRO_FIRST) FX_GROUPS + PRO_SHADERS.getValue(kind - PRO_FIRST) else if (kind >= ANIM_FIRST) 2 else if (kind >= EXTRA_FIRST) 1 else 0
const val FX_GROUPS = 3
/** Khulne wali animation ka shader? (wo paardarshi jagah chhodta hai, isliye export me neeche background chahiye) */
fun opens(group: Int) = group == 2 || group >= ANIM_GROUPS
/** Us shader ka "kuchh nahi badla" wala pal. */
fun openRest(group: Int) = org.droidhubworld.timeline.model.FxPass(if (group == 2) ANIM_FIRST else ANIM_PRO_FIRST + group - ANIM_GROUPS, 0f, 1f)
internal fun fxCore(group: Int) = when { group >= ANIM_GROUPS -> animCore(org.droidhubworld.timeline.model.AnimPro.LIST[group - ANIM_GROUPS].shader); group >= JOINT_GROUPS -> JOINT_SETS[group - JOINT_GROUPS].let { (a, b, c) -> proCore(a, b, c) }; group >= VEIL_GROUPS -> joinCore(VEIL_SETS[group - VEIL_GROUPS]); group >= FX_GROUPS -> PRO_SETS[group - FX_GROUPS].let { (a, b, c) -> proCore(a, b, c) }; group == 2 -> ANIM_CORE; group == 1 -> EXTRA_CORE; else -> FX_CORE }
/** Premium (`Pro.LIST`) yahan se; harkat + roop + parat ke har jod ka ek shader, `FX_GROUPS` ke baad. */
const val PRO_FIRST = 1000
/** Naye transitions (`JoinPro.LIST`): jaati clip ka parda, aur poori tasveer ki chaal. */
const val VEIL_FIRST = 4000
const val JOINT_FIRST = 6000
/** `AnimPro.LIST`: har ek ka apna shader. */
const val ANIM_PRO_FIRST = 5000
private const val ANIM_GROUPS = 5000
private const val VEIL_GROUPS = 2000
private const val JOINT_GROUPS = 3000
private val VEIL_SETS by lazy { org.droidhubworld.timeline.model.JoinPro.LIST.map { it.field }.distinct() }
private val VEIL_SHADERS by lazy { org.droidhubworld.timeline.model.JoinPro.LIST.map { VEIL_SETS.indexOf(it.field) } }
private val JOINT_SETS by lazy { org.droidhubworld.timeline.model.JoinPro.LIST.map { Triple(it.move, it.look, it.over) }.distinct() }
private val JOINT_SHADERS by lazy { org.droidhubworld.timeline.model.JoinPro.LIST.map { JOINT_SETS.indexOf(Triple(it.move, it.look, it.over)) } }
private val PRO_SETS by lazy { org.droidhubworld.timeline.model.Pro.LIST.map { Triple(it.move, it.look, it.over) }.distinct() }
private val PRO_SHADERS by lazy { org.droidhubworld.timeline.model.Pro.LIST.mapIndexed { i, r -> i to PRO_SETS.indexOf(Triple(r.move, r.look, r.over)) }.toMap() }
const val EXTRA_FIRST = 120
const val JOIN_FIRST = 160
