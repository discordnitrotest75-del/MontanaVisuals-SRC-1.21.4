#version 150
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec4 SdfParams; // x = жирность (+ толще), y = свечение (0..1), z = ширина свечения, w = мягкость
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    float d = texture(Sampler0, texCoord0).a;
    float w = max(fwidth(d) * 0.75, 0.004) + SdfParams.w;
    float edge = 0.5 - SdfParams.x;
    float a = smoothstep(edge - w, edge + w, d);
    vec4 c = vertexColor;
    if (SdfParams.y > 0.0) {
        float g = smoothstep(edge - SdfParams.z, edge, d) * SdfParams.y;
        float outA = max(a, g * (1.0 - a));
        fragColor = vec4(c.rgb, c.a * outA) * ColorModulator;
    } else {
        fragColor = vec4(c.rgb, c.a * a) * ColorModulator;
    }
    if (fragColor.a < 0.003) discard;
}
