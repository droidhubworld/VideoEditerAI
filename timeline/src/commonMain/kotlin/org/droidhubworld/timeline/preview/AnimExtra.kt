package org.droidhubworld.timeline.preview

/**
 * Shader wali khulne wali animation (`ShaderAnim`, `uKind` `ANIM_FIRST` se `ShaderAnim.kind` ke kram me): main video aur overlay dono par. Likhavat ke niyam `FxExtra.kt` wale hi; badlo to `python3 scripts/fx_to_python.py`.
 * `p` = kitna khula (0 = shuru, 1 = asli tasveer), `o` = 1 - p, `n` = 24 fps ka ginti wala samay, `c` = dhakaav (0 = peechhe ka dikhe), `ax ay` = tasveer ki paardarshita kahan se (jagah hile to wahi jagah do: sticker aur kati cheez ka kinara saath hile). In me p badhta hai, Out me ghatta.
 */
internal const val ANIM_EXTRA = """
float cloud(float a, float b) { return cl(0.5 + 0.2 * sin(a * 5.3 + 1.9 * sin(b * 4.1 + 1.0)) + 0.2 * sin(b * 6.7 + 1.7 * sin(a * 4.9 + 2.0)) + 0.1 * sin((a + b) * 13.0 + 2.0 * sin(a * 9.0))); }
float inside(float ux, float uy) { return step(0.0, ux) * step(ux, 1.0) * step(0.0, uy) * step(uy, 1.0); }
vec4 anim(float x, float y, float k, float t, float asp, float p) {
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
  float o = 1.0 - p;
  float e = o * o;
  float n = floor(t * 24.0 + 0.001);
  float c = 1.0;
  float ax = x;
  float ay = y;
  //BODY
  if (k < 200.5) {
    float w = max(cos(o * 1.5708), 0.01);
    float z = 1.0 + 0.7 * o;
    float d = 1.0 / (w - 0.45 * o * (x - 0.5) * 2.0 * w);
    float ux = 0.5 + (x - 0.5) * d / z;
    float uy = 0.5 + (y - 0.5) * (1.0 - 0.35 * o * (x - 0.5) * 2.0) / z;
    c = inside(ux, uy) * step(0.02, p);
    r = R(ux, uy) * (1.0 - 0.55 * o);
    g = G(ux, uy) * (1.0 - 0.55 * o);
    b = B(ux, uy) * (1.0 - 0.55 * o);
    ax = ux;
    ay = uy;
  } else if (k < 201.5) {
    float s = cl((y - 1.45 * o + 0.3 + 0.12 * cloud(x * 2.0, 3.0)) / 0.3);
    c = pk(step(0.999, p), 1.0, s * s);
    r = r * (1.0 - 0.4 * o);
    g = g * (1.0 - 0.35 * o);
    b = b * (1.0 - 0.2 * o);
  } else if (k < 202.5) {
    r = 0.0;
    g = 0.0;
    b = 0.0;
    float d = 0.07 * o;
    for (int i = 0; i < 12; i++) {
      float a = float(i) * 2.399 + 6.2832 * o * h3(floor(x * 320.0 * asp), floor(y * 320.0) + n);
      float s = sqrt((float(i) + 0.5) / 12.0) * d;
      r += R(x + cos(a) * s, y + sin(a) * s * asp) / 12.0;
      g += G(x + cos(a) * s, y + sin(a) * s * asp) / 12.0;
      b += B(x + cos(a) * s, y + sin(a) * s * asp) / 12.0;
    }
    c = cl(p * 1.25) * cl(p * 1.25);
  } else if (k < 203.5) {
    float w = 1.5 * near1(o - 0.5, 0.5);
    r = r + w;
    g = g + w;
    b = b + w;
    c = cl(p * 2.4);
  } else if (k < 204.5) {
    float h = 0.62 * sm(p) * (1.0 - 0.55 * o * sq(2.0 * x - 1.0));
    c = cl((h - abs(cy)) / 0.025);
    float d = 1.0 - 0.6 * o * cl(1.0 - (h - abs(cy)) * 6.0);
    r = r * d;
    g = g * d;
    b = b * d;
  } else if (k < 205.5) {
    float w = step(0.5, h1(n, 3.0)) * min(1.0, o * 4.0) * 0.85;
    float d = 0.035 * o;
    r = R(x + d, y) + w;
    g = G(x, y) + w;
    b = B(x - d, y) + w;
    c = cl(p * 3.0);
  } else if (k < 206.5) {
    float w = max(p, 0.02);
    float v = cy / w;
    float ux = 0.5 + (x - 0.5) * (1.0 + 0.7 * o * abs(v) * 2.0);
    c = inside(ux, 0.5 + v) * step(0.03, p);
    float d = 1.0 - o * pk(step(0.0, v), 0.65, 0.2) * (0.4 + 1.2 * abs(v));
    r = R(ux, 0.5 + v) * d;
    g = G(ux, 0.5 + v) * d;
    b = B(ux, 0.5 + v) * d;
    ax = ux;
    ay = 0.5 + v;
  } else if (k < 207.5) {
    float s = cl((1.3 * p - q * 0.95) / 0.4) * pk(step(0.4, o), 1.0 - 0.35 * step(0.6, h1(n, 5.0)), 1.0);
    c = pk(step(0.999, p), 1.0, s);
    r = r * (1.0 - 0.1 * o);
    g = g * (1.0 - 0.25 * o);
    b = b * (1.0 - 0.5 * o);
  } else if (k < 208.5) {
    float a = 0.16 * e;
    float ux = x + a * sin(y * 17.0 + t * 9.0 + 2.0 * sin(x * 7.0));
    float uy = y + a * asp * cos(x * 15.0 - t * 8.0 + 2.0 * sin(y * 6.0));
    r = R(ux + 0.1 * a, uy);
    g = G(ux, uy);
    b = B(ux - 0.1 * a, uy);
    c = cl(p * 2.2);
    ax = ux;
    ay = uy;
  } else if (k < 209.5) {
    float s = floor(y * 22.0);
    float on = step(0.6, h2(s * 1.3, n)) * min(1.0, o * 5.0);
    float ux = x + 0.22 * on * (h1(s, n * 1.7) - 0.5);
    float v = 0.299 * R(ux, y) + 0.587 * G(ux, y) + 0.114 * B(ux, y);
    float w = min(1.0, o * 2.0);
    r = mix(R(ux, y), v * 1.35 + 0.08, w);
    g = mix(G(ux, y), v * 0.12, w);
    b = mix(B(ux, y), v * 0.14, w);
    c = cl(p * 4.0) * (1.0 - 0.85 * step(0.72, h1(n, 9.0)) * min(1.0, o * 3.0));
    ax = ux;
  } else if (k < 210.5) {
    float w = sm(o * 1.15);
    r = mix(mix(r, l, w), 1.0, w);
    g = mix(mix(g, l, w), 1.0, w);
    b = mix(mix(b, l, w), 1.0, w);
    c = cl(p * 7.0);
  } else if (k < 211.5) {
    float j = cl((floor(p * 7.0) + sm(fract(p * 7.0) * 3.0)) / 7.0 + 0.05 * (h1(n, 1.0) - 0.5) * step(0.01, p) * step(p, 0.98));
    float s = fract(y * 9.0);
    c = pk(step(0.985, p), 1.0, step(s, j));
    float d = 1.0 - 0.5 * o * near1(s - j, 0.18);
    r = r * d;
    g = g * d;
    b = b * d;
  } else if (k < 212.5) {
    float a = 0.08 * o;
    float ux = 0.5 + (x - 0.5) * (1.0 - 1.6 * a) + a * sin(t * 83.0);
    float uy = 0.5 + (y - 0.5) * (1.0 - 1.6 * a) + a * cos(t * 67.0) * 0.6;
    float w = 1.2 * o * sq(1.0 - fract(t * 9.0));
    r = R(ux, uy) + w;
    g = G(ux, uy) + w;
    b = B(ux, uy) + w;
    c = cl(p * 3.0);
    ax = ux;
    ay = uy;
  } else if (k < 213.5) {
    c = 0.0;
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 5; i++) {
      float s = 0.03 + sm(p) * 0.97 + (4.0 - float(i)) * 0.3 * o * p * 2.0;
      float ux = 0.5 + (x - 0.5) / s;
      float uy = 0.5 + (y - 0.5) / s;
      float on = inside(ux, uy);
      float d = 1.0 - 0.21 * (4.0 - float(i)) * min(1.0, o * 6.0);
      r = pk(on, R(ux, uy) * d, r);
      g = pk(on, G(ux, uy) * d, g);
      b = pk(on, B(ux, uy) * d, b);
      c = max(c, on);
      ax = pk(on, ux, ax);
      ay = pk(on, uy, ay);
    }
  } else if (k < 214.5) {
    float s = min(5.0, floor(x * 6.0));
    float a = 1.0 - sm(p * 1.7 - 0.14 * s);
    float uy = y + a * pk(step(0.5, mod(s, 2.0)), 1.05, -1.05);
    c = step(0.0, uy) * step(uy, 1.0);
    float d = 1.0 - 0.5 * min(1.0, a * 4.0) * sq(abs(2.0 * fract(x * 6.0) - 1.0));
    r = R(x, uy) * d;
    g = G(x, uy) * d;
    b = B(x, uy) * d;
    ay = uy;
  } else if (k < 215.5) {
    float s = 0.6 * cloud(cx * 2.4 + t * 0.25, y * 2.4 + t * 0.5) + 0.4 * y;
    float a = cl((1.5 * p - s) / 0.28);
    float w = near1(a - 0.45, 0.45) * min(1.0, o * 5.0);
    c = a;
    r = r * (0.35 + 0.65 * a) + 0.42 * w;
    g = g * (0.35 + 0.65 * a) + 0.12 * w;
    b = b * (0.35 + 0.65 * a) + 0.62 * w;
    c = max(c, 0.75 * w);
  } else if (k < 216.5) {
    float s = cloud(cx * 2.0 - t * 0.3, y * 2.2 + t * 0.35);
    float w = cl((1.5 * o - s * 0.9) / 0.4);
    float v = 0.72 + 0.26 * s;
    float d = cl(p * 1.3);
    r = mix(mix(l, r, d), v, w);
    g = mix(mix(l, g, d), v, w);
    b = mix(mix(l, b, d), v * 1.02, w);
    c = cl(p * 4.0);
  } else if (k < 217.5) {
    float s = cloud(cx * 2.6 + 4.0, cy * 2.6 - t * 0.4);
    float a = cl((1.75 * p - q * 0.95 - 0.5 * s) / 0.35);
    float d = 0.1 * o * (1.0 - a);
    float ux = x + d * cx / max(q, 0.05);
    float uy = y + d * cy / max(q, 0.05) - 0.04 * o * s;
    float w = 0.3 * near1(a - 0.5, 0.5) * min(1.0, o * 4.0);
    r = R(ux, uy) + w;
    g = G(ux, uy) + w;
    b = B(ux, uy) + w;
    c = max(a, step(0.999, p));
    ax = ux;
    ay = uy;
  } else if (k < 218.5) {
    float w = heart(cx, cy + 0.02, 0.02 + 0.5 * p * p + 0.12 * p);
    for (int i = 0; i < 6; i++) {
      float a = 1.0472 * float(i) + 0.8 * o;
      float d = 0.06 + 0.74 * p;
      float ux = cx - cos(a) * d;
      float uy = cy - sin(a) * d;
      w = max(w, heart(ux * sin(a) - uy * cos(a), ux * cos(a) * -1.0 - uy * sin(a), 0.02 + 0.27 * p));
    }
    c = max(w, cl((p - 0.86) * 8.0));
    float s = 0.55 * near1(w - 0.5, 0.5) * min(1.0, o * 5.0);
    r = r + s;
    g = g + 0.35 * s;
    b = b + 0.5 * s;
  } else if (k < 219.5) {
    float w = max(1.0 - exp(-3.2 * p) * cos(10.0 * p) * o, 0.01);
    float ux = 0.5 + (x - 0.5) / w;
    float s = fract(ux * 4.0);
    float f = min(1.0, abs(1.0 - w) * 2.5);
    float uy = 0.5 + (y - 0.5) * (1.0 + 0.07 * f * (abs(2.0 * s - 1.0) - 0.5));
    c = inside(ux, uy) * step(0.004, p);
    float d = 1.0 - 0.45 * f * pk(step(0.5, fract(ux * 2.0)), s, 1.0 - s);
    r = R(ux, uy) * d;
    g = G(ux, uy) * d;
    b = B(ux, uy) * d;
    ax = ux;
    ay = uy;
  } else if (k < 220.5) {
    float w = min(1.0, o * 1.4);
    r = mix(r, l * 0.55 + 0.45, 0.6 * w);
    g = mix(g, l * 0.5 + 0.34, 0.6 * w);
    b = mix(b, l * 0.5 + 0.4, 0.6 * w);
    c = cl(p * 2.0);
    for (int i = 0; i < 16; i++) {
      float m = float(i);
      float s = fract(h1(m, 2.0) + t * (0.28 + 0.2 * h2(m, 3.0)));
      float ux = cx - (h2(m, 6.0) - 0.5) * asp * 1.2 - 0.08 * sin(t * 2.0 + m) - 0.18 * (s - 0.5);
      float uy = y - 1.2 * s + 0.1;
      float a = t * 2.2 + m * 1.3;
      float vx = ux * cos(a) + uy * sin(a);
      float vy = (uy * cos(a) - ux * sin(a)) * (1.5 + 0.7 * sin(t * 3.0 + m));
      float size = 0.02 + 0.016 * h1(m, 8.0);
      float d = cl((1.0 - length(vec2(vx, vy)) / size) * 5.0) * min(1.0, o * 5.0);
      r = mix(r, 1.0, d * 0.95);
      g = mix(g, 0.68 + 0.14 * h1(m, 4.0), d * 0.95);
      b = mix(b, 0.79, d * 0.95);
      c = max(c, d);
    }
  } else if (k < 222.5) {
    float s = step(k, 221.5);
    float m = pk(s, x, y);
    float w = pk(s, y, x);
    m = 0.5 + (m - 0.5) / (1.0 - 0.97 * e);
    float f = fract(m * 2.0);
    w = 0.5 + (w - 0.5) * (1.0 + 0.3 * e * abs(f * 2.0 - 1.0));
    float d = 1.0 - 0.55 * e * step(0.5, f);
    ax = pk(s, m, w);
    ay = pk(s, w, m);
    c = inside(ax, ay);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 223.5) {
    float m = (x + y) / 2.0;
    float f = min(p, o) * 0.6 + 0.0001;
    float ux = x + 2.0 * (p - m);
    float uy = y + 2.0 * (p - m);
    c = step(m, p);
    float on = c * step(p - f, m) * step(ux, 0.9999) * step(uy, 0.9999);
    ax = pk(on, ux, x);
    ay = pk(on, uy, y);
    float d = pk(on, 0.55 + 0.35 * (p - m) / f, 1.0);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 224.5) {
    ax = 0.5 + (x - 0.5) / max(1.0 - e, 0.02) + 0.05 * o * sin(y * 11.0 + t * 9.0);
    ay = 0.5 + (y - 0.5) / max(1.0 - e, 0.02) + 0.05 * o * cos(x * 9.0 + t * 8.0);
    float d = 1.0 - 0.3 * o * (0.5 + 0.5 * sin(x * 14.0 + y * 8.0 + t * 9.0));
    c = inside(ax, ay);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 225.5) {
    float s = min(2.0, floor(x * 3.0));
    float w = sin(cl(p * 1.6 - s * 0.3) * 1.5707963);
    float m = 0.5 + (x * 3.0 - s - 0.5) / max(w, 0.01);
    ax = (s + m) / 3.0;
    ay = 0.5 + (y - 0.5) * (1.0 + 0.5 * (1.0 - w) * (m - 0.5));
    c = step(0.0, m) * step(m, 1.0) * inside(ax, ay);
    float d = 0.45 + 0.55 * w;
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 226.5) {
    float a = e * 1.5707963;
    float s = cos(a) - (x - 0.5) * 0.9 * sin(a);
    float w = ((x - 0.5) * (1.0 + 0.45 * (1.0 - cos(a))) - 0.5 * sin(a)) / max(s, 0.02);
    ax = w + 0.5;
    ay = (y - 0.5) * (1.0 + 0.45 * (1.0 - cos(a)) + 0.9 * w * sin(a)) + 0.5;
    c = step(0.02, s) * inside(ax, ay);
    float d = 1.0 - 0.6 * sin(a);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 227.5) {
    float a = 1.5 * e * abs(cos(p * 8.0));
    float s = cos(a) - 0.6 * y * sin(a);
    ay = y / max(s, 0.02);
    ax = (x - 0.5) * (1.0 + 0.6 * ay * sin(a)) + 0.5;
    c = step(0.02, s) * inside(ax, ay);
    float d = 1.0 - 0.5 * sin(a);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 228.5) {
    float a = sm(p * 2.0);
    float s = sm(p * 2.0 - 1.0);
    ax = pk(step(0.5, x), 0.5 + (x - 0.5) / max(a, 0.001), x);
    ay = pk(step(0.5, y), 0.5 + (y - 0.5) / max(s, 0.001), y);
    c = min(1.0, p * 8.0) * inside(ax, ay);
    float d = pk(step(0.5, x), 0.5 + 0.5 * a, 1.0) * pk(step(0.5, y), 0.5 + 0.5 * s, 1.0);
    r = R(ax, ay) * d;
    g = G(ax, ay) * d;
    b = B(ax, ay) * d;
  } else if (k < 229.5) {
    ax = 0.5 + (x - 0.5) / (1.0 + 0.15 * o) + 0.08 * o * (h1(n, 3.0) - 0.5);
    ay = 0.5 + (y - 0.5) / (1.0 + 0.15 * o) + 0.08 * o * (h2(n, 3.0) - 0.5);
    float w = e * (0.4 + 0.6 * h1(n, 3.0));
    r = R(ax, ay) + w;
    g = G(ax, ay) + w;
    b = B(ax, ay) + w;
    c = min(1.0, p * 6.0);
  } else if (k < 230.5) {
    float s = floor(y * 36.0);
    float m = p * 1.15 + 0.09 * (h1(s, n) - 0.5) + 0.03 * (h2(s, n) - 0.5);
    float on = 1.0 - step(m, x);
    float w = 1.5 * exp(-abs(x - m) * 38.0) * min(1.0, o * 8.0) * min(1.0, p * 8.0);
    c = max(on, min(1.0, w));
    r = (r * on + 0.45 * w) / max(c, 0.001);
    g = (g * on + 0.82 * w) / max(c, 0.001);
    b = (b * on + w) / max(c, 0.001);
  } else if (k < 231.5) {
    float d = 0.07 * e;
    float w = 1.0 - 0.7 * o * h1(n, 3.0);
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 16; i++) {
      float a = float(i) * 2.399963;
      float s = d * sqrt((float(i) + 0.5) / 16.0);
      r += R(x + cos(a) * s, y + sin(a) * s * asp) * w / 16.0;
      g += G(x + cos(a) * s, y + sin(a) * s * asp) * w / 16.0;
      b += B(x + cos(a) * s, y + sin(a) * s * asp) * w / 16.0;
    }
    c = min(1.0, p * 4.0);
  } else if (k < 232.5) {
    float w = min(1.0, o * 1.6);
    float d = (1.0 - 2.0 * o * q * q) * (1.0 - 0.25 * o * h1(n, 3.0));
    r = mix(r, l * 1.08 + 0.05, w) * d;
    g = mix(g, l * 0.92 + 0.02, w) * d;
    b = mix(b, l * 0.68, w) * d;
    c = min(1.0, p * 1.5);
  } else if (k < 233.5) {
    ax = 0.5 + (x - 0.5) / (1.0 + 0.1 * e);
    ay = 0.5 + (y - 0.5) / (1.0 + 0.1 * e);
    float w = cl(2.2 * o - 2.4 * q * p);
    r = mix(R(ax, ay), 1.0, w);
    g = mix(G(ax, ay), 0.97, w);
    b = mix(B(ax, ay), 0.88, w);
  } else if (k < 234.5) {
    float s = x + 0.25 * (y - 0.5) - (1.6 * p - 0.3);
    float w = 1.4 * min(1.0, o * 2.0) * exp(-s * s * 14.0);
    r = r * mix(1.0, 1.1, o) + w;
    g = g * mix(1.0, 0.75, o) + 0.5 * w;
    b = b * mix(1.0, 0.55, o) + 0.18 * w;
    c = min(1.0, p * 4.0);
  } else if (k < 235.5) {
    float ux = 0.5 + (x - 0.5) / (1.0 + 0.12 * e);
    float uy = 0.5 + (y - 0.5) / (1.0 + 0.12 * e);
    float d = 0.09 * e;
    r = 0.0;
    g = 0.0;
    b = 0.0;
    for (int i = 0; i < 16; i++) {
      float a = float(i) * 2.399963;
      float s = d * sqrt((float(i) + 0.5) / 16.0);
      r += R(ux + cos(a) * s, uy + sin(a) * s * asp) / 16.0;
      g += G(ux + cos(a) * s, uy + sin(a) * s * asp) / 16.0;
      b += B(ux + cos(a) * s, uy + sin(a) * s * asp) / 16.0;
    }
    c = max(cl((p * 2.6 - 2.0 * q) * 3.0), step(0.999, p));
  } else {
    float s = floor(x * 6.0);
    float m = floor(y * 10.0);
    float a = cl(p * 1.8 - 0.8 * h1(s, m));
    float w = (1.0 - a) * (1.0 - a) * 0.6;
    ax = x + w * (h2(s, m) - 0.5);
    ay = y + w * (h1(m + 5.0, s + 5.0) - 0.5);
    r = R(ax, ay);
    g = G(ax, ay);
    b = B(ax, ay);
    c = min(1.0, a * 3.0);
  }
  //END
  float done = step(0.9995, p);
  float a = A(pk(done, x, ax), pk(done, y, ay));
  c = cl(mix(c, 1.0, done));
  return vec4(clamp(mix(r, br, done), 0.0, a) * c, clamp(mix(g, bg, done), 0.0, a) * c, clamp(mix(b, bb, done), 0.0, a) * c, a * c);
}
"""
const val ANIM_FIRST = 200
