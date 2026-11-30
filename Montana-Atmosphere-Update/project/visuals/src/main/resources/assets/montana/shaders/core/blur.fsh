#version 150
uniform sampler2D Sampler0;
uniform vec2 Direction;
uniform vec4 BlurParams; // x = яркость, y = насыщенность
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main() {
    vec3 c = texture(Sampler0, texCoord0).rgb * 0.2270270270;
    c += texture(Sampler0, texCoord0 + Direction * 1.3846153846).rgb * 0.3162162162;
    c += texture(Sampler0, texCoord0 - Direction * 1.3846153846).rgb * 0.3162162162;
    c += texture(Sampler0, texCoord0 + Direction * 3.2307692308).rgb * 0.0702702703;
    c += texture(Sampler0, texCoord0 - Direction * 3.2307692308).rgb * 0.0702702703;
    float l = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(l), c, BlurParams.y) * BlurParams.x;
    fragColor = vec4(c, 1.0);
}
