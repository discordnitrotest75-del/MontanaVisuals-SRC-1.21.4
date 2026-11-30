#version 150
#moj_import <montana:patterns.glsl>
uniform vec4 ColorModulator;
uniform vec4 EdgeParams; // x = свечение граней (0..1), y = бегущий свет (0/1), z = ширина грани, w = волна
in vec2 texCoord0;
in vec4 vertexColor;
in vec3 viewPos;
out vec4 fragColor;
void main() {
    // texCoord0: xy = координаты на грани 0..1, vertexColor.a = общая прозрачность
    vec2 uv = texCoord0;
    vec4 pc = mv_pattern(uv * 2.0 - 1.0, Pattern.x);
    vec3 col = pc.rgb * Pattern.w;
    float a = clamp(pc.a, 0.0, 1.0);
    if (EdgeParams.x > 0.0) {
        vec2 e2 = min(uv, 1.0 - uv);
        float e = min(e2.x, e2.y);
        float edge = 1.0 - smoothstep(0.0, EdgeParams.z, e);
        float run = 1.0;
        if (EdgeParams.y > 0.5) {
            float per = (uv.y < e2.x + 0.001) ? uv.x : (uv.x > 1.0 - e2.y - 0.001 ? 1.0 + uv.y : (uv.y > 1.0 - e2.x ? 3.0 - uv.x : 4.0 - uv.y));
            float ph = fract(per * 0.25 - Time * 0.5);
            run = 0.25 + 1.5 * pow(smoothstep(0.0, 0.25, ph) * (1.0 - smoothstep(0.25, 0.5, ph)), 1.5);
        }
        col += PatColor1.rgb * edge * EdgeParams.x * run * 1.5;
        a = max(a, edge * EdgeParams.x * run);
    }
    if (EdgeParams.w > 0.0) {
        float w = 0.5 + 0.5 * sin(Time * 3.0 - (uv.x + uv.y) * 5.0);
        a *= 0.55 + 0.45 * w;
        col *= 0.8 + 0.4 * w;
    }
    fragColor = vec4(col * vertexColor.rgb, a * vertexColor.a) * ColorModulator;
    if (fragColor.a < 0.004) discard;
}
