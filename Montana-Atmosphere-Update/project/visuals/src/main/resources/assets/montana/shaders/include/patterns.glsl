// Процедурные узоры Montana Visuals. Pattern.x = тип, Pattern.y = масштаб, Pattern.z = скорость, Pattern.w = яркость
uniform float Time;
uniform vec4 Pattern;
uniform vec4 PatColor1;
uniform vec4 PatColor2;
uniform vec4 PatExtra;

float mv_hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
vec2 mv_hash2(vec2 p) { float n = mv_hash(p); return vec2(n, mv_hash(p + n)); }
float mv_noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(mv_hash(i), mv_hash(i + vec2(1, 0)), u.x), mix(mv_hash(i + vec2(0, 1)), mv_hash(i + vec2(1, 1)), u.x), u.y);
}
float mv_fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) { v += a * mv_noise(p); p = p * 2.03 + vec2(1.7, 9.2); a *= 0.5; }
    return v;
}
vec3 mv_voronoi(vec2 p) {
    vec2 n = floor(p), f = fract(p);
    float md = 8.0, md2 = 8.0; vec2 mr = vec2(0);
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 g = vec2(i, j);
        vec2 o = mv_hash2(n + g);
        o = 0.5 + 0.5 * sin(Time * Pattern.z * 0.8 + 6.2831 * o);
        vec2 r = g + o - f;
        float d = dot(r, r);
        if (d < md) { md2 = md; md = d; mr = r; } else if (d < md2) { md2 = d; }
    }
    return vec3(sqrt(md), sqrt(md2), 0.0);
}
float mv_hex(vec2 p) {
    p *= vec2(1.0, 1.1547);
    vec2 a = mod(p, vec2(1.0, 1.732)) - vec2(0.5, 0.866);
    vec2 b = mod(p + vec2(0.5, 0.866), vec2(1.0, 1.732)) - vec2(0.5, 0.866);
    vec2 g = dot(a, a) < dot(b, b) ? a : b;
    vec2 q = abs(g);
    return max(q.x * 0.866 + q.y * 0.5, q.y) ;
}

// Возвращает цвет (rgb) и коэффициент (a) узора в точке uv.
vec4 mv_pattern(vec2 uv, float type) {
    float t = Time * Pattern.z;
    vec2 p = uv * Pattern.y;
    vec3 c1 = PatColor1.rgb, c2 = PatColor2.rgb;
    int k = int(type + 0.5);
    if (k == 1) { // космос
        float neb = mv_fbm(p * 1.3 + vec2(t * 0.05, t * 0.03));
        float neb2 = mv_fbm(p * 2.1 - vec2(t * 0.04, 0.0) + 7.0);
        vec3 col = mix(c1 * 0.25, c2 * 0.9, smoothstep(0.35, 0.85, neb)) + c1 * pow(neb2, 3.0) * 0.8;
        vec2 sp = p * 7.0; vec2 cell = floor(sp); vec2 f = fract(sp) - 0.5;
        vec2 h = mv_hash2(cell);
        float star = 0.0;
        if (h.x > 0.82) { float tw = 0.5 + 0.5 * sin(t * 3.0 + h.y * 30.0); star = (1.0 - smoothstep(0.0, 0.08, length(f - (h - 0.5) * 0.6))) * tw; }
        col += vec3(star) * 1.4;
        return vec4(col, 0.55 + neb * 0.45 + star);
    }
    if (k == 2) { // паутина
        vec3 v = mv_voronoi(p * 1.6);
        float e = 1.0 - smoothstep(0.0, 0.08, v.y - v.x);
        float glow = 1.0 - smoothstep(0.0, 0.35, v.y - v.x);
        return vec4(mix(c1, c2, v.x) * (e * 1.2 + glow * 0.35), e * 0.9 + glow * 0.3 + 0.08);
    }
    if (k == 3) { // волны
        float w = sin(p.x * 3.0 + t * 2.0 + sin(p.y * 2.0 + t) * 1.5) * 0.5 + 0.5;
        float b = smoothstep(0.75, 1.0, w);
        return vec4(mix(c1, c2, w) * (0.5 + b), 0.35 + w * 0.4 + b * 0.4);
    }
    if (k == 4) { // сетка
        vec2 g = abs(fract(p * 2.0 - vec2(0.0, t * 0.25)) - 0.5);
        float l = 1.0 - smoothstep(0.0, 0.06, min(g.x, g.y));
        float pulse = 0.5 + 0.5 * sin(t * 2.0 - length(uv) * 4.0);
        return vec4(mix(c1, c2, pulse) * (l * 1.3 + 0.15), l * 0.9 + 0.12);
    }
    if (k == 5) { // соты
        float h = mv_hex(p * 2.0);
        float e = smoothstep(0.38, 0.5, h);
        vec2 id = floor(p * 2.0);
        float fl = 0.5 + 0.5 * sin(t * 2.0 + mv_hash(id) * 6.28);
        return vec4(mix(c1, c2, fl) * (e * 1.3 + fl * 0.25), e * 0.85 + fl * 0.2 + 0.05);
    }
    if (k == 6) { // северное сияние
        float n = mv_fbm(vec2(p.x * 0.8 + t * 0.15, t * 0.1));
        float band = exp(-pow((p.y * 0.6 - n * 1.5 + 0.2) * 3.0, 2.0));
        float band2 = exp(-pow((p.y * 0.6 - n * 1.1 - 0.3) * 4.0, 2.0));
        vec3 col = c1 * band * 1.3 + c2 * band2 * 1.1;
        return vec4(col + c1 * 0.08, band * 0.8 + band2 * 0.6 + 0.1);
    }
    if (k == 7) { // плазма
        float v = sin(p.x * 2.0 + t) + sin(p.y * 2.0 + t * 1.3) + sin((p.x + p.y) * 1.5 + t * 0.7) + sin(length(p) * 3.0 - t * 1.6);
        v = v * 0.25 + 0.5;
        return vec4(mix(c1, c2, v) * (0.6 + 0.6 * v), 0.45 + v * 0.45);
    }
    if (k == 8) { // сканлайн
        float s = fract(uv.y * 1.0 - t * 0.4);
        float line = smoothstep(0.92, 1.0, s) + 0.0;
        float stripes = 0.5 + 0.5 * sin(uv.y * Pattern.y * 40.0);
        return vec4(mix(c1, c2, s) * (0.35 + stripes * 0.2 + line * 1.5), 0.25 + stripes * 0.15 + line * 0.8);
    }
    if (k == 9) { // галактика
        vec2 q = p - 0.0;
        float r = length(q); float a = atan(q.y, q.x);
        float arms = sin(a * 3.0 - log(r + 0.05) * 4.0 + t * 1.5) * 0.5 + 0.5;
        float n = mv_fbm(q * 2.0 + t * 0.1);
        float core = exp(-r * 2.5);
        vec3 col = mix(c1, c2, arms) * (arms * 0.8 + n * 0.5) + vec3(core);
        return vec4(col, 0.4 + arms * 0.4 + core);
    }
    if (k == 10) { // огонь
        vec2 q = vec2(p.x, p.y + t * 1.5);
        float n = mv_fbm(q * 1.5) * (1.2 - fract(uv.y));
        vec3 col = mix(c1, c2, n) * (n * 1.8);
        return vec4(col, n * 1.2);
    }
    if (k == 11) { // матрица
        vec2 g = vec2(floor(p.x * 6.0), p.y * 6.0);
        float speed = 1.0 + mv_hash(vec2(g.x, 1.0)) * 2.0;
        float y = fract(g.y * 0.08 + t * speed * 0.3 + mv_hash(vec2(g.x, 3.0)));
        float cell = step(0.5, mv_hash(floor(vec2(g.x, g.y + t * 4.0))));
        float trail = pow(y, 6.0);
        return vec4(mix(c1, c2, trail) * (cell * trail * 1.6 + 0.05), cell * trail + 0.06);
    }
    if (k == 12) { // мрамор
        float n = mv_fbm(p * 1.2 + vec2(t * 0.05));
        float v = sin(p.x * 3.0 + n * 8.0) * 0.5 + 0.5;
        return vec4(mix(c1, c2, pow(v, 2.0)), 1.0);
    }
    if (k == 13) { // допплер / металл
        float n = mv_fbm(p * 1.5 + vec2(t * 0.08, -t * 0.05));
        vec3 col = mix(c1, c2, smoothstep(0.3, 0.75, n)) * (0.7 + 0.6 * n);
        return vec4(col, 1.0);
    }
    if (k == 14) { // тигровые полосы
        float n = mv_fbm(p * 1.5 + vec2(t * .12, 0.0));
        float v = smoothstep(0.45, 0.55, sin(p.x * 6.0 + n * 6.0) * 0.5 + 0.5);
        return vec4(mix(c1, c2, v), 1.0);
    }
    if (k == 15) { // фейд (градиент по диагонали)
        float v = clamp((uv.x + uv.y) * 0.5 * Pattern.y * 0.5 + 0.5 + 0.15 * sin(t), 0.0, 1.0);
        vec3 c3 = PatExtra.rgb;
        vec3 col = v < 0.5 ? mix(c1, c2, v * 2.0) : mix(c2, c3, v * 2.0 - 1.0);
        return vec4(col, 1.0);
    }
    if (k == 16) { // карбон
        vec2 g = fract(p * 6.0); vec2 id = floor(p * 6.0);
        float chk = mod(id.x + id.y, 2.0);
        float v = chk > 0.5 ? g.x : g.y;
        float fibre = 0.80 + 0.20 * sin((chk > 0.5 ? g.y : g.x) * 31.4159);
        return vec4(mix(c1 * 0.32, c2 * 0.88, 0.15 + 0.70 * v) * fibre, 1.0);
    }
    if (k == 17) { // радуга
        float h = fract(uv.x * 0.3 * Pattern.y + uv.y * 0.15 * Pattern.y + t * 0.25);
        vec3 col = clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
        return vec4(col, 0.85);
    }
    if (k == 18) { // кристалл / блики
        vec3 v = mv_voronoi(p * 2.5);
        float facet = v.x;
        float spark = pow(1.0 - facet, 8.0) * (0.5 + 0.5 * sin(t * 4.0 + v.y * 20.0));
        return vec4(mix(c1, c2, facet) * (0.7 + facet * 0.5) + vec3(spark), 0.6 + spark);
    }
    // 0: градиент
    float g = clamp(uv.y * 0.5 + 0.5 + 0.2 * sin(t + uv.x * 2.0), 0.0, 1.0);
    return vec4(mix(c1, c2, g), 1.0);
}
