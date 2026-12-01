#version 150
// Dynamic Island (idea after Arcanic Visuals, GPLv3): the island and its two satellites melted into one liquid shape by a
// smooth minimum, so they bud off and merge like drops. Black body, hairline rim lit from above, soft shadow, white glow
// on hover and events, and two comets of light that run round the edge when something happens. Units: R2D units, y down.
uniform vec4 ColorModulator;
uniform vec4 Main;   // island centre xy, half size zw
uniform vec4 Left;   // left satellite (z <= 0: none)
uniform vec4 Right;  // right satellite
uniform vec4 Radii;  // x island, y left, z right corner radius; w melt distance
uniform vec4 Fill;   // body colour and opacity
uniform vec4 Glow;   // glow colour, a = strength
uniform vec4 Fx;     // x glow reach, y shadow strength, z shadow blur, w shadow drop
uniform vec4 Sweep;  // x comet head 0..1 round the edge, y comet length, z pixel size in units, w comet strength
in vec2 texCoord0;
out vec4 fragColor;
const float PI = 3.14159265;
float box(vec2 p, vec4 s, float r) {
    vec2 b = max(s.zw, vec2(0.0));
    r = min(r, min(b.x, b.y));
    vec2 q = abs(p - s.xy) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float smin(float a, float b, float k) {
    if (k <= 0.0) return min(a, b);
    float h = max(k - abs(a - b), 0.0) / k;
    return min(a, b) - h * h * k * 0.25;
}
float shape(vec2 p) {
    float d = box(p, Main, Radii.x);
    if (Left.z > 0.05) d = smin(d, box(p, Left, Radii.y), Radii.w);
    if (Right.z > 0.05) d = smin(d, box(p, Right, Radii.z), Radii.w);
    return d;
}
float comet(float behind, float len) {
    if (behind < -0.02) return 0.0;
    if (behind < 0.0) return smoothstep(-0.02, 0.0, behind);
    float t = clamp(1.0 - behind / max(len, 1e-3), 0.0, 1.0);
    return t * t;
}
void main() {
    vec2 p = texCoord0;
    float px = max(Sweep.z, 0.2);
    float d = shape(p);
    vec2 e = vec2(0.5, 0.0);
    vec2 n = vec2(shape(p + e.xy) - shape(p - e.xy), shape(p + e.yx) - shape(p - e.yx));
    n /= max(length(n), 1e-4);
    float inside = smoothstep(px, -px, d);
    float t = clamp((p.y - (Main.y - Main.w)) / max(2.0 * Main.w, 1.0), 0.0, 1.0);
    vec3 body = Fill.rgb + vec3(0.035) * (1.0 - t) * (1.0 - t);
    float ring = clamp(1.0 - abs(d + px * 1.2) / (px * 1.2), 0.0, 1.0);
    float up = max(-n.y, 0.0);
    vec3 light = vec3(1.0) * ring * (0.07 + 0.10 * up + 0.35 * Glow.a);
    light += vec3(1.0) * 0.03 * up * smoothstep(-5.0, -0.4, d) * (1.0 - smoothstep(-0.4, 0.4, d));
    float sweepIn = 0.0, sweepOut = 0.0;
    if (Sweep.w > 0.001) {
        vec2 v = (p - Main.xy) / max(Main.zw, vec2(1.0));
        float ang = atan(v.y, v.x) / (2.0 * PI) + 0.5;
        float c = max(comet(mod(Sweep.x - ang + 1.5, 1.0) - 0.5, Sweep.y), comet(mod(Sweep.x + 0.5 - ang + 1.5, 1.0) - 0.5, Sweep.y));
        sweepIn = Sweep.w * c * exp(-abs(d) / (1.1 * px));
        sweepOut = Sweep.w * c * exp(-max(d, 0.0) / (5.0 * px)) * 0.5 * (1.0 - smoothstep(20.0, 40.0, d));
    }
    light += Glow.rgb * sweepIn;
    float reach = max(Fx.x, 1.0);
    float fade = 1.0 - smoothstep(reach * 2.2, reach * 3.2, d); // reaches zero inside the quad, so no visible box edge
    float glowOut = Glow.a * exp(-max(d, 0.0) / reach) * (1.0 - inside) * fade;
    light += Glow.rgb * Glow.a * 0.25 * exp(min(d, 0.0) / (reach * 0.35)) * inside;
    float ds = shape(p - vec2(0.0, Fx.w));
    float shadow = Fx.y * exp(-max(ds, 0.0) / max(Fx.z, 1.0)) * (1.0 - inside) * fade;
    float aGlow = clamp(glowOut + sweepOut, 0.0, 1.0);
    float aOut = aGlow + shadow * (1.0 - aGlow);
    vec3 cOut = Glow.rgb * aGlow / max(aOut, 1e-4);
    float aIn = Fill.a * inside;
    float a = aIn + aOut * (1.0 - aIn);
    vec3 col = (body * aIn + cOut * aOut * (1.0 - aIn)) / max(a, 1e-4);
    col += light * inside;
    a = max(a, clamp(max(max(light.r, light.g), light.b), 0.0, 1.0) * inside);
    if (a <= 0.002) discard;
    fragColor = vec4(clamp(col, 0.0, 1.0), clamp(a, 0.0, 1.0)) * ColorModulator;
}
