#version 150
uniform vec4 ColorModulator;
uniform vec4 GlowParams; // x = core size, y = falloff, z = core whiteness, w = 1 -> ribbon
in vec2 texCoord0;
in vec4 vertexColor;
in vec3 viewPos;
out vec4 fragColor;

// Signed distance to a five-point star (iq), r = outer radius, rf = inner ratio
float sdStar5(vec2 p, float r, float rf) {
    const vec2 k1 = vec2(0.809016994375, -0.587785252292);
    const vec2 k2 = vec2(-k1.x, k1.y);
    p.x = abs(p.x);
    p -= 2.0 * max(dot(k1, p), 0.0) * k1;
    p -= 2.0 * max(dot(k2, p), 0.0) * k2;
    p.x = abs(p.x);
    p.y -= r;
    vec2 ba = rf * vec2(-k1.y, k1.x) - vec2(0, 1);
    float h = clamp(dot(p, ba) / dot(ba, ba), 0.0, r);
    return length(p - ba * h) * sign(p.y * ba.x - p.x * ba.y);
}
float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }

void main() {
    vec2 uv = texCoord0;
    vec3 base = vertexColor.rgb;
    float a;
    vec3 rgb;
    if (GlowParams.w > 0.5 || (uv.x > 4.0 && uv.x < 6.0)) {
        // ribbon: soft across its width only
        float d = abs(uv.y);
        if (d >= 1.0) discard;
        float glow = pow(1.0 - d, GlowParams.y);
        float core = 1.0 - smoothstep(0.0, GlowParams.x, d);
        rgb = mix(base, vec3(1.0), core * GlowParams.z);
        a = vertexColor.a * clamp(glow * 0.85 + core * 0.45, 0.0, 1.0);
    } else {
        float kind = floor(uv.x / 10.0 + 0.5);
        uv.x -= kind * 10.0;
        if (kind < 0.5) {
            float d = length(uv);
            if (d >= 1.0) discard;
            float glow = pow(1.0 - d, GlowParams.y);
            float core = 1.0 - smoothstep(0.0, GlowParams.x, d);
            rgb = mix(base, vec3(1.0), core * GlowParams.z);
            a = vertexColor.a * clamp(glow * 0.85 + core * 0.45, 0.0, 1.0);
        } else if (kind < 1.5) {
            // filled glowing five-point star with a soft halo
            float s = sdStar5(uv * vec2(1.0, -1.0), 0.62, 0.48);
            float aa=max(fwidth(s),0.012);
            float body = 1.0 - smoothstep(-aa, aa, s);
            float outer = 1.0-smoothstep(.65,1.0,length(uv));
            float halo = exp(-max(s, 0.0) * 6.5) * 0.42 * outer;
            float inner = 1.0 - smoothstep(-0.24, 0.0, s);
            rgb = mix(base, vec3(1.0), inner * 0.45 * GlowParams.z + body * 0.1);
            a = vertexColor.a * clamp(body * 0.85 + halo * (1.0 - body), 0.0, 1.0);
        } else if (kind < 2.5) {
            // galaxy disc: logarithmic spiral arms, dust and twinkling stars
            float r = length(uv);
            if (r >= 1.0) discard;
            float ang = atan(uv.y, uv.x);
            float arms = 0.5 + 0.5 * cos(2.0 * (ang - log(r + 0.03) * 2.6));
            arms = pow(arms, 2.2);
            float fall = pow(1.0 - r, 1.6);
            float coreG = exp(-r * 9.0);
            vec2 g = floor(uv * 34.0);
            float st = step(0.93, hash(g)) * (1.0 - smoothstep(0.0, 0.5, length(fract(uv * 34.0) - 0.5)));
            vec3 armCol = mix(base, vec3(0.55, 0.35, 1.0) * base * 1.4 + base * 0.3, 0.35);
            rgb = armCol * (0.35 + arms) + vec3(1.0) * (coreG * 1.4 + st * 0.9);
            a = vertexColor.a * clamp(fall * (0.25 + arms * 0.85) + coreG + st * fall, 0.0, 1.0);
        } else if (kind > 4.5) {
            vec2 q=abs(uv); float d=abs(max(q.x,q.y)-0.61);
            float aa=max(fwidth(d),0.008);
            float core=1.0-smoothstep(.012,.022+aa,d);
            float halo=exp(-d*15.0)*(1.0-smoothstep(.84,1.0,max(q.x,q.y)));
            rgb=mix(base,vec3(1.0),core*.35);
            a=vertexColor.a*clamp(core*.8+halo*.35,0.0,1.0);
        } else if (kind > 3.5) {
            vec2 hp=vec2(uv.x, -uv.y)*1.45; hp.y += 0.17;
            float q=hp.x*hp.x+hp.y*hp.y-0.55;
            float shape=q*q*q-hp.x*hp.x*hp.y*hp.y*hp.y;
            float aa=max(fwidth(shape),0.015);
            float body=1.0-smoothstep(-aa,aa,shape);
            float halo=exp(-max(shape,0.0)*8.0)*0.22*(1.0-smoothstep(.65,1.0,length(uv)));
            rgb=mix(base,vec3(1.0),body*0.15);
            a=vertexColor.a*clamp(body*.9+halo*(1.0-body),0.0,1.0);
        } else {
            // soft rounded hexagon outline
            vec2 p = abs(uv);
            float hex = max(dot(p, vec2(0.8660254, 0.5)), p.y);
            float d = abs(hex - 0.78);
            float glow = exp(-d * 18.0);
            float core = 1.0 - smoothstep(0.0, 0.035, d);
            if (hex > 1.0) discard;
            rgb = mix(base, vec3(1.0), core * 0.6);
            a = vertexColor.a * clamp(glow * 0.8 + core * 0.5 + (hex < 0.78 ? 0.10 * (hex / 0.78) : 0.0), 0.0, 1.0) * (1.0-smoothstep(.90,1.0,hex));
        }
    }
    fragColor = vec4(rgb, a) * ColorModulator;
    if (fragColor.a < 0.003) discard;
}
