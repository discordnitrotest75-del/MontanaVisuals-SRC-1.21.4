#version 150
uniform mat4 InvViewProj;
uniform vec4 SkyParams; // cyclic phase radians, mode, opacity, configured speed
uniform vec4 SkyTint;
uniform vec4 SkyVisual; // saturation, horizon softness, star intensity, quality
in vec2 uv;
out vec4 fragColor;

float hash3(vec3 p) {
    p = fract(p * vec3(.1031, .1030, .0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float valueNoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash3(i), hash3(i + vec3(1,0,0)), f.x),
            mix(hash3(i + vec3(0,1,0)), hash3(i + vec3(1,1,0)), f.x), f.y),
        mix(mix(hash3(i + vec3(0,0,1)), hash3(i + vec3(1,0,1)), f.x),
            mix(hash3(i + vec3(0,1,1)), hash3(i + vec3(1,1,1)), f.x), f.y), f.z);
}

// One/two/four octaves: continuous cloud flow, no per-frame textures or ray marching.
float skyNoise(vec3 p) {
    float n=0.0,a=.5,total=0.0;
    int octaves=SkyVisual.w<.4?1:(SkyVisual.w<.85?2:4);
    for(int i=0;i<4;++i){if(i>=octaves)break;n+=a*valueNoise3(p);total+=a;p=p*2.02+vec3(13.7,7.3,19.1);a*=.5;}
    return n/max(total,.001);
}

float stars(vec3 d, float t) {
    vec3 q = d * 165.0, cell = floor(q), f = fract(q) - .5;
    float seed = hash3(cell);
    float point = smoothstep(.996, .9993, seed) * exp(-dot(f, f) * 35.0);
    return point * (.78 + .22 * sin(t * 19.0 + seed * 43.0));
}

float cloudCoverage(vec3 d, vec3 flow, float threshold) {
    vec3 curl=sin(d.yzx*3.0+flow.zxy+vec3(0.0,2.1,4.2))*.28;
    float broad = skyNoise(d * 3.6 + flow + curl);
    float detail = skyNoise(d * 8.2 - flow * .72 + curl * .65);
    float field = broad * .74 + detail * .26;
    return smoothstep(threshold, threshold + .20, field);
}

void main() {
    vec4 nearP = InvViewProj * vec4(uv, -1.0, 1.0);
    vec4 farP = InvViewProj * vec4(uv, 1.0, 1.0);
    vec3 d = normalize(farP.xyz / farP.w - nearP.xyz / nearP.w);
    float t = SkyParams.x;
    int mode = int(SkyParams.y + .5);
    float horizon = pow(1.0 - clamp(abs(d.y), 0.0, 1.0), 3.0);
    vec3 flow=vec3(sin(t),.22*sin(t*2.0),cos(t))*1.35;
    vec3 smokeWarp=sin(d.yzx*2.7+flow.zxy*1.3+vec3(0.0,2.1,4.2))*.27;
    float star = 0.0;
    if (mode < 5) star = stars(d, t) * clamp(SkyVisual.z, 0.0, 1.0);
    vec3 c;

    if (mode == 0) {
        float detail = skyNoise(d * 7.0 - flow * .65 + smokeWarp * .7);
        float cloud = skyNoise(d * 3.4 + flow + smokeWarp);
        float band = exp(-abs(dot(d, normalize(vec3(.28,.92,.27)))) * 5.0);
        vec3 gas = mix(vec3(.07,.12,.24), vec3(.20,.14,.28), detail);
        c = vec3(.018,.030,.065) + band * gas * (.32 + cloud * .8);
        c += star * vec3(.48,.55,.70);
    } else if (mode == 1) {
        float auroraNoise = skyNoise(d * 4.4 + flow);
        float upper = smoothstep(-.04,.18,d.y) * (1.0 - smoothstep(.78,1.0,d.y));
        float wave = sin(d.x * 8.0 + d.z * 5.0 + auroraNoise * 3.0 + t * 5.0);
        float curtain = pow(.5 + .5 * wave, 2.8);
        c = vec3(.015,.031,.060) + upper * curtain
            * mix(vec3(.045,.22,.18), vec3(.15,.12,.25), auroraNoise) * (.55 + auroraNoise * .45);
        c += star * vec3(.28,.35,.43);
    } else if (mode == 2) {
        float detail = skyNoise(d * 5.0 + flow);
        float sun = pow(max(0.0, dot(d, normalize(vec3(.7,.035,.7)))), 500.0);
        float warm = horizon * (.78 + .08 * sin(t * 3.0));
        c = mix(vec3(.095,.14,.24), vec3(.49,.27,.23), warm);
        c += vec3(.38,.22,.13) * sun + vec3(.09,.055,.045) * detail * horizon;
        c += star * vec3(.28,.32,.42);
    } else if (mode == 3) {
        float cloud = skyNoise(d * 3.0 + flow + smokeWarp);
        c = vec3(.012,.021,.047) + vec3(.025,.035,.065) * cloud;
        c += star * vec3(.48,.55,.72);
    } else if (mode == 4) {
        float cloud = skyNoise(d * 3.2 + flow + smokeWarp);
        float detail = skyNoise(d * 7.0 - flow + smokeWarp * .7);
        float gas = smoothstep(.30,.70,cloud * .7 + detail * .4);
        c = vec3(.018,.026,.055) + gas * mix(vec3(.07,.11,.22),vec3(.22,.12,.22),detail);
        c += star * vec3(.46,.50,.65);
    } else if (mode == 5) {
        // Layered peach-pink sunrise clouds with soft horizon haze.
        float cover = cloudCoverage(d, flow, .39);
        float band = smoothstep(-.30,.20,d.y);
        float sunDot = max(dot(d, normalize(vec3(-.48,.12,.87))), 0.0);
        float sunGlow = exp(-(1.0 - sunDot) * 18.0) * (1.0 - smoothstep(.08,.7,d.y));
        vec3 base = mix(vec3(.73,.34,.45), vec3(.27,.43,.72), smoothstep(-.02,.62,d.y));
        base = mix(base, vec3(.96,.55,.48), (1.0 - band) * .55);
        vec3 shadow = vec3(.37,.25,.40);
        vec3 lit = mix(vec3(1.0,.62,.58), vec3(1.0,.86,.72), clamp(sunDot + .25,0.0,1.0));
        c = mix(base, mix(shadow,lit,clamp(.45 + sunDot * .8,0.0,1.0)), cover * .90);
        c += vec3(1.0,.52,.34) * sunGlow * .70;
    } else if (mode == 6) {
        // Bright blue daytime sky; clouds stay broad and soft rather than pixelated.
        float cover = cloudCoverage(d, flow * .55, .51);
        float upper = smoothstep(-.08,.72,d.y);
        float sunDot = max(dot(d, normalize(vec3(.38,.52,.77))), 0.0);
        float sunGlow = exp(-(1.0 - sunDot) * 13.0);
        vec3 base = mix(vec3(.68,.79,.91), vec3(.12,.39,.78), upper);
        vec3 cloud = mix(vec3(.55,.65,.77), vec3(.97,.985,1.0), clamp(.42 + sunDot * .7,0.0,1.0));
        c = mix(base, cloud, cover * .83);
        c += vec3(.28,.37,.50) * sunGlow * .16;
    } else if (mode == 7) {
        // Rose, violet and warm-gold cloud layers for the reference sunset.
        float cover = cloudCoverage(d, flow * .8, .42);
        float sunDot = max(dot(d, normalize(vec3(.62,.08,.78))), 0.0);
        float glow = exp(-(1.0 - sunDot) * 15.0) * (1.0 - smoothstep(.05,.65,d.y));
        vec3 base = mix(vec3(.79,.30,.53), vec3(.31,.31,.61), smoothstep(-.04,.55,d.y));
        vec3 shadow = vec3(.31,.18,.39);
        vec3 lit = mix(vec3(.98,.40,.62), vec3(1.0,.78,.69), clamp(sunDot + .18,0.0,1.0));
        c = mix(base, mix(shadow,lit,clamp(.35 + sunDot,.0,1.0)), cover * .92);
        c += vec3(1.0,.35,.36) * glow * .62;
    } else {
        // New reference palettes use the world-space view ray. Lens bokeh is a separate screen pass.
        float upper=smoothstep(-.04,.75,d.y);
        float broad=skyNoise(d*3.0+flow*.65+smokeWarp);
        float folds=skyNoise(d*7.2-flow*.30+smokeWarp*.65);
        float cover=smoothstep(.30,.73,broad*.80+folds*.20);
        float lowHaze=exp(-abs(d.y-.025)*7.0);
        float light=clamp(dot(d,normalize(vec3(-.62,.08,.78)))*.5+.5,0.0,1.0);
        if(mode==8){
            vec3 base=mix(vec3(.71,.76,.82),vec3(.29,.36,.46),upper);
            vec3 cloud=mix(vec3(.32,.39,.48),vec3(.63,.69,.75),folds*.65+light*.35);
            c=mix(base,cloud,cover*.83);c=mix(c,vec3(.72,.77,.82),lowHaze*.38);
        }else if(mode==9){
            vec3 base=mix(vec3(.87,.77,.56),vec3(.28,.34,.43),upper);
            vec3 cloud=mix(vec3(.36,.38,.41),vec3(.71,.68,.58),light*.65+folds*.35);
            c=mix(base,cloud,cover*.80);c+=vec3(.17,.12,.045)*lowHaze*light;
        }else if(mode==10){
            vec3 base=mix(vec3(.55,.16,.055),vec3(.055,.066,.105),upper);
            vec3 cloud=mix(vec3(.075,.065,.075),vec3(.29,.12,.085),light*.70+folds*.30);
            c=mix(base,cloud,cover*.88);c+=vec3(.20,.052,.012)*lowHaze;
            c+=stars(d,t)*SkyVisual.z*vec3(.25,.27,.32)*(1.0-cover);
        }else{
            float warmSide=smoothstep(-.60,.65,-d.x);
            vec3 low=mix(vec3(.37,.53,.73),vec3(.91,.56,.32),warmSide);
            vec3 base=mix(low,vec3(.19,.28,.43),upper);
            vec3 cloud=mix(vec3(.25,.30,.40),mix(vec3(.57,.66,.77),vec3(.78,.61,.49),warmSide),folds*.6+light*.4);
            c=mix(base,cloud,cover*.76);c+=mix(vec3(.025,.05,.09),vec3(.11,.06,.025),warmSide)*lowHaze;
        }
    }

    c += SkyTint.rgb * .012 * horizon;
    float gray = dot(c, vec3(.2126,.7152,.0722));
    c = mix(vec3(gray), c, clamp(SkyVisual.x,0.0,1.0));
    float horizonFade = mix(1.0, smoothstep(-.10,.16,d.y), clamp(SkyVisual.y,0.0,1.0));
    fragColor = vec4(clamp(c,0.0,.92), clamp(SkyParams.z,0.0,1.0) * horizonFade);
}