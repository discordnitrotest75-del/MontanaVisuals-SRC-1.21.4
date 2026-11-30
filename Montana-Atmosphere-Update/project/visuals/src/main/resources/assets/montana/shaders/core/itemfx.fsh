#version 150
#moj_import <montana:patterns.glsl>
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec2 ScreenSize;
uniform vec4 FxParams; // x = сила, y = режим (0 оверлей, 1 только свечение кромки), z = масштаб по экрану
in vec2 texCoord0;
in vec4 vertexColor;
in vec3 viewPos;
in vec3 normal;
out vec4 fragColor;
void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    if (tex.a < 0.1) discard;
    vec2 suv = gl_FragCoord.xy / ScreenSize.y * 4.0 * FxParams.z;
    vec4 pc = mv_pattern(suv, Pattern.x);
    float lum = dot(tex.rgb, vec3(0.299, 0.587, 0.114));
    float fres = pow(1.0 - abs(dot(normalize(-viewPos), normal)), 2.0);
    vec3 col = pc.rgb * Pattern.w * (0.55 + lum * 0.9) + pc.rgb * fres * 0.6;
    float a = clamp(pc.a, 0.0, 1.0) * FxParams.x;
    fragColor = vec4(col, a) * ColorModulator;
    if (fragColor.a < 0.004) discard;
}
