#version 150
// Montana puddles: screen-space reflections + procedural rain ripples.
uniform sampler2D Sampler0;   // scene colour copy
uniform sampler2D Sampler1;   // scene depth copy
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 ColorModulator;
uniform vec4 PuddleParams;    // x time, y coverage(0..1), z opacity, w ripple strength
uniform vec4 PuddleParams2;   // x fade radius, y reflection strength, z ring brightness, w quality (0 low,1 high)
uniform float PuddleSize;
uniform float ReflectionSteps; // Bounded 9/18/36 steps; -1 quality still disables unavailable-depth SSR.
uniform vec2 PuddleParams3;   // ripple scale, wet-floor strength
uniform vec4 PuddleColor;     // glow tint
uniform vec4 SkyColor;        // fallback reflection colour
in vec2 texCoord0;            // world xz (wrapped)
in vec4 vertexColor;          // rgb = light, a = wetness
in vec3 viewPos;
out vec4 fragColor;

float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
vec2 h22(vec2 p) { float n = h21(p); return vec2(n, h21(p + n)); }
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(h21(i), h21(i + vec2(1, 0)), u.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), u.x), u.y);
}
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += vnoise(p) * a; p = p * 2.03 + 17.1; a *= 0.5; } return s; }

// Concentric rain rings. Returns xy = normal slope, z = ring highlight.
vec3 ripples(vec2 p, float t, float cell, float maxR, int rings, float speed) {
    float pixelWidth = max(fwidth(p.x) + fwidth(p.y), 0.004);
    vec2 id0 = floor(p / cell);
    vec3 acc = vec3(0.0);
    for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec2 id = id0 + vec2(i, j);
        vec2 rnd = h22(id);
        float per = 1.6 + rnd.x * 1.4;
        float ph = t * speed / per + rnd.y * 7.0;
        float cyc = floor(ph);
        float ft = fract(ph);
        vec2 c = (id + 0.15 + 0.7 * h22(id + cyc * 3.17)) * cell;
        vec2 d = p - c;
        float dist = length(d);
        float rad = ft * maxR;
        float life = (1.0 - ft);
        life *= life;
        for (int k = 0; k < 4; k++) {
            if (k >= rings) break;
            float rr = rad - float(k) * maxR * 0.16;
            if (rr <= 0.0) continue;
            float x = dist - rr;
            float w = 1.0 - smoothstep(0.012, 0.012 + pixelWidth, abs(x));
            float amp = life * (1.0 - float(k) * 0.22);
            acc.z += w * amp;
            acc.xy += (dist > 1e-4 ? d / dist : vec2(0.0)) * sin(x * 70.0) * exp(-x * x * 300.0) * amp;
        }
    }
    return acc;
}

float linZ(float d) { float ndc = d * 2.0 - 1.0; return -ProjMat[3][2] / (ndc + ProjMat[2][2]); }

vec2 toUv(vec3 v, out bool ok) {
    vec4 c = ProjMat * vec4(v, 1.0);
    ok = c.w > 0.0;
    vec2 uv = c.xy / max(c.w, 1e-4) * 0.5 + 0.5;
    ok = ok && uv.x > 0.0 && uv.x < 1.0 && uv.y > 0.0 && uv.y < 1.0;
    return uv;
}

vec3 softenedReflection(vec2 uv, bool highQuality, float radiusPx) {
    vec3 center = texture(Sampler0, uv).rgb;
    if (highQuality) {
        // Rough-water blur: 8-tap rotated disc, wider on the wet film than inside puddles.
        vec2 px = radiusPx / vec2(textureSize(Sampler0, 0));
        vec3 acc = center * 0.2;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.785398 + 0.39;
            float rr = (i % 2 == 0) ? 1.0 : 0.55;
            acc += texture(Sampler0, clamp(uv + vec2(cos(a), sin(a)) * px * rr, vec2(0.001), vec2(0.999))).rgb * 0.1;
        }
        return acc;
    }
    return center;
}

void main() {
    vec2 wp = texCoord0;
    float wet = vertexColor.a;
    if (wet <= 0.003) discard;
    bool waterSurface = PuddleParams3.y < -0.5;

    // Irregular puddle shape (continuous across blocks), grows with wetness.
    vec2 shapePos = wp / max(PuddleSize, 0.5);
    float n = fbm(shapePos * 0.16) * 0.75 + vnoise(shapePos * 0.9) * 0.25;
    float th = mix(0.76, 0.11, PuddleParams.y * wet);
    float mask = waterSurface ? 1.0 : smoothstep(th, th + 0.06, n) * step(0.001, PuddleParams.y);
    float filmStrength = waterSurface ? 0.0 : clamp(PuddleParams3.y, 0.0, 1.0);
    float damp = waterSurface ? 0.0 : max(smoothstep(th - 0.14, th, n) * 0.35 * step(0.001, PuddleParams.y), filmStrength * 0.65);
    // Whole exposed ground stays wet between puddles (roofs are already excluded on the CPU side).
    if (!waterSurface) damp = max(damp, filmStrength * 0.62);
    float dist = length(viewPos);
    float fade = 1.0 - smoothstep(PuddleParams2.x * 0.65, PuddleParams2.x, dist);
    float cover = (waterSurface ? 1.0 : max(max(mask, damp), filmStrength * 0.72)) * fade;
    if (cover <= 0.002) discard;

    float t = PuddleParams.x;
    bool hq = PuddleParams2.w > 0.5;
    bool ssr = PuddleParams2.w >= 0.0;
    vec3 big = PuddleParams.w > 0.001 ? ripples(wp / max(PuddleParams3.x, 0.5), t, 2.2, 1.35, hq ? 4 : 3, 1.0) : vec3(0.0);
    vec3 small = hq && PuddleParams.w > 0.001 ? ripples(wp / max(PuddleParams3.x, 0.5) + 31.7, t * 1.3, 0.7, 0.32, 2, 1.6) : vec3(0.0);
    float rs = PuddleParams.w * wet * mask * (waterSurface ? 0.28 : 1.0);
    vec2 slope = (big.xy * 0.06 + small.xy * 0.035) * rs;
    float ringLight = (big.z + small.z * 0.55) * rs;

    // Normal in view space (ground is +Y in camera-relative world space).
    mat3 nm = mat3(ModelViewMat);
    vec3 N = normalize(nm * normalize(vec3(slope.x, 1.0, slope.y)));
    vec3 V = normalize(viewPos);
    vec3 R = reflect(V, N);

    // Read a pre-pass scene/depth COPY, never the framebuffer currently being drawn.
    // Start above the wet plane and require a front-to-back crossing; this avoids
    // mistaking the ground itself for an immediate reflected hit.
    vec3 refl = SkyColor.rgb;
    float hit = 0.0;
    int steps = int(clamp(ReflectionSteps, 6.0, 36.0));
    float stepLen = 0.10 + dist * 0.004;
    vec3 p = viewPos + N * 0.055 + R * 0.09;
    vec3 prev = p;
    float previousGap = -1.0;
    float travelled = 0.0;
    for (int i = 0; i < 36; i++) {
        if (!ssr || i >= steps || travelled > 48.0) break;
        prev = p;
        p += R * stepLen;
        travelled += stepLen;
        stepLen *= 1.13;
        bool ok;
        vec2 uv = toUv(p, ok);
        if (!ok) break;
        float sd = texture(Sampler1, uv).r;
        if (sd >= 0.99999) { previousGap = -1.0; continue; }
        float sceneZ = linZ(sd);
        float gap = sceneZ - p.z;
        float thickness = clamp(0.10 + abs(sceneZ) * 0.015, 0.12, 0.65);
        if (i > 0 && previousGap <= 0.0 && gap >= 0.0 && gap < thickness + stepLen) {
            vec3 a = prev, b = p;
            for (int k = 0; k < 4; k++) {
                vec3 m = (a + b) * 0.5;
                bool valid; vec2 mu = toUv(m, valid);
                if (!valid) break;
                float md = texture(Sampler1, mu).r;
                if (md < 0.99999 && linZ(md) - m.z >= 0.0) b = m; else a = m;
            }
            bool valid; vec2 hu = toUv(b, valid);
            if (valid) {
                vec2 e = smoothstep(vec2(0.0),vec2(0.07),hu) * smoothstep(vec2(0.0),vec2(0.07),1.0-hu);
                hit = e.x * e.y * (1.0 - smoothstep(24.0,48.0,travelled));
                refl = mix(SkyColor.rgb,softenedReflection(hu,hq,mix(3.0,0.7,mask)),hit);
            }
            break;
        }
        previousGap = gap;
    }

    vec3 light = vertexColor.rgb;
    float fres = 0.20 + 0.80 * pow(1.0 - max(dot(-V, N), 0.0), 4.0);
    vec3 tint = PuddleColor.rgb;
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler0,0));
    vec3 original = texture(Sampler0,screenUv).rgb;
    // Preserve the block texture under the film instead of covering it in a flat dark paint.
    vec3 base = waterSurface ? original * 0.90 : original * mix(0.91,0.68,filmStrength);
    float reflectionCoverage = waterSurface ? 1.0 : clamp(max(mask,filmStrength*0.85),0.0,1.0);
    float reflectionWeight = clamp(fres*PuddleParams2.y*reflectionCoverage*(0.28+0.72*hit),0.0,0.94);
    vec3 col = mix(base,refl,reflectionWeight);
    // Rain-ring highlights inherit the scene/tint so they read as reflections,
    // not unrelated white speckles.
    float lum = dot(refl, vec3(0.299, 0.587, 0.114));
    col += tint * (0.045 + lum * 0.24) * fres * (mask + filmStrength * .18) * 0.34;
    vec3 restrainedReflection = clamp(refl * 0.74, vec3(0.0), vec3(0.68));
    vec3 specularTint = clamp(mix(tint * .62, restrainedReflection, 0.48), vec3(.025), vec3(.72));
    col += specularTint * ringLight * PuddleParams2.z * (0.16 + 0.34 * fres) * mask;

    float a = waterSurface
        ? (0.24 + 0.18 * fres) * PuddleParams.z * fade
        : max(filmStrength * 0.80, mix(damp * 0.65, mix(0.58, 0.88, fres), mask)) * PuddleParams.z * fade * wet;
    a = clamp(a + ringLight * 0.14 * fade * mask, 0.0, 1.0);
    fragColor = vec4(col, a) * ColorModulator;
}
