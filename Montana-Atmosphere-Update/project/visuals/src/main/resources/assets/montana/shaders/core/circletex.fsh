#version 150
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec4 CircleParams; // x glow size, y glow strength, z alpha
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    vec4 c = texture(Sampler0, texCoord0);
    vec3 glowCol = vec3(0.0);
    float glowA = 0.0;
    if (CircleParams.y > 0.001) {
        float rad = 0.012 + CircleParams.x * 0.06;
        float wsum = 0.0;
        for (int ring = 1; ring <= 3; ring++) {
            float r = rad * float(ring) / 3.0;
            for (int i = 0; i < 12; i++) {
                float a = 6.2831853 * float(i) / 12.0 + float(ring) * 0.4;
                vec4 s = texture(Sampler0, texCoord0 + vec2(cos(a), sin(a)) * r);
                float w = 1.0 / float(ring);
                glowCol += s.rgb * s.a * w;
                glowA += s.a * w;
                wsum += w;
            }
        }
        glowCol = glowA > 0.0001 ? glowCol / glowA : vec3(0.0);
        glowA = glowA / wsum * CircleParams.y * 1.6;
    }
    vec3 rgb = mix(glowCol, c.rgb, c.a);
    rgb = mix(rgb, vec3(1.0), c.a * c.a * 0.25 * CircleParams.y);
    float a = clamp(c.a + glowA * (1.0 - c.a), 0.0, 1.0) * CircleParams.z;
    fragColor = vec4(rgb, a) * vertexColor * ColorModulator;
    if (fragColor.a < 0.003) discard;
}
