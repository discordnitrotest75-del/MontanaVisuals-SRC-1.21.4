#version 150
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec2 ScreenSize;
uniform vec2 RectSize;
uniform vec4 Radius;   // br, tr, bl, tl  (в пикселях буфера)
uniform vec4 Params;   // x = мягкость (тень/свечение), y = толщина обводки (0 = заливка), z = сглаживание, w = внутренняя тень
uniform vec4 Glass;    // x = сила стекла (0 = выкл), y = преломление, z = блик кромки, w = яркость фона
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

float sdRoundBox(vec2 p, vec2 b, vec4 r) {
    r.xy = (p.x > 0.0) ? r.xy : r.zw;
    r.x = (p.y > 0.0) ? r.x : r.y;
    vec2 q = abs(p) - b + r.x;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
}

void main() {
    vec2 halfSize = RectSize * 0.5;
    vec2 p = texCoord0 - halfSize;
    float d = sdRoundBox(p, halfSize, Radius);
    float aa = max(Params.z, 0.6);
    float a;
    if (Params.x > 0.0) {
        // мягкая тень / свечение
        a = 1.0 - smoothstep(-Params.x * 0.5, Params.x, d);
        a = a * a;
    } else if (Params.y > 0.0) {
        float w = Params.y;
        a = 1.0 - smoothstep(-aa, aa, abs(d + w * 0.5) - w * 0.5);
    } else {
        a = 1.0 - smoothstep(-aa, aa, d);
    }
    vec4 col = vertexColor;
    if (Glass.x > 0.0) {
        // Liquid Glass: размытый фон с преломлением у краёв и светлой кромкой
        vec2 grad = vec2(dFdx(d), dFdy(d));
        vec2 n = length(grad) > 0.0001 ? normalize(grad) : vec2(0.0);
        float edge = 1.0 - smoothstep(0.0, min(halfSize.x, halfSize.y) * 0.55 + 6.0, -d);
        vec2 uv = gl_FragCoord.xy / ScreenSize;
        vec2 off = n * edge * edge * Glass.y / ScreenSize;
        vec3 bg = texture(Sampler0, uv - off).rgb;
        vec3 bgr = texture(Sampler0, uv - off * 1.35).rgb;
        bg = vec3(bgr.r, bg.g, mix(bg.b, bgr.b, 0.5));
        bg *= Glass.w;
        float rim = pow(1.0 - clamp(-d / 2.2, 0.0, 1.0), 2.0);
        float light = 0.55 + 0.45 * dot(n, normalize(vec2(-0.6, -1.0)));
        float sheen = (1.0 - smoothstep(0.0, halfSize.y * 1.2, p.y + halfSize.y)) * 0.10;
        vec3 c = mix(bg, col.rgb, col.a) + vec3(rim * light * Glass.z + sheen);
        fragColor = vec4(c, a) * ColorModulator;
        return;
    }
    if (Params.w > 0.0) {
        float inner = 1.0 - smoothstep(0.0, Params.w, -d);
        col.rgb = mix(col.rgb, col.rgb * 0.55, inner * 0.6);
    }
    fragColor = vec4(col.rgb, col.a * a) * ColorModulator;
    if (fragColor.a < 0.002) discard;
}
