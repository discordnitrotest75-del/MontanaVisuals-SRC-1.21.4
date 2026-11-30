#version 150
uniform vec4 ColorModulator;
uniform vec4 GhostParams; // x = яркость кромки, y = степень френеля, z = заливка, w = полосы
uniform float Time;
in vec2 texCoord0;
in vec4 vertexColor;
in vec3 viewPos;
in vec3 normal;
out vec4 fragColor;
void main() {
    float fres = pow(1.0 - abs(dot(normalize(-viewPos), normalize(normal))), GhostParams.y);
    float lines = 1.0;
    if (GhostParams.w > 0.0) lines = 0.75 + 0.25 * sin(gl_FragCoord.y * 0.35 + Time * 6.0);
    float a = clamp(GhostParams.z + fres * GhostParams.x, 0.0, 1.0) * lines;
    vec3 col = mix(vertexColor.rgb, vec3(1.0), fres * 0.35);
    fragColor = vec4(col, a * vertexColor.a) * ColorModulator;
    if (fragColor.a < 0.004) discard;
}
