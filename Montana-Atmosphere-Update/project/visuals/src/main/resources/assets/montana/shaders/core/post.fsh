#version 150
uniform sampler2D Sampler0;
uniform vec4 PostA; // bloom vignette saturation contrast
uniform vec4 PostB; // warmth grain sharpen time
uniform vec2 TexelSize;
in vec2 texCoord0;in vec4 vertexColor;out vec4 fragColor;
float rnd(vec2 p){return fract(sin(dot(p,vec2(12.9898,78.233)))*43758.5453);}
void main(){
 vec2 uv=texCoord0;vec3 c=texture(Sampler0,uv).rgb;
 vec3 around=vec3(0.);vec3 bloom=vec3(0.);
 for(int i=0;i<8;i++){float a=6.2831853*float(i)/8.;vec2 v=vec2(cos(a),sin(a))*TexelSize;around+=texture(Sampler0,uv+v).rgb;vec3 s=texture(Sampler0,uv+v*5.).rgb;bloom+=max(s-vec3(.72),vec3(0.));}
 around/=8.;bloom/=8.;c+=(c-around)*PostB.z;c+=bloom*PostA.x;
 float l=dot(c,vec3(.2126,.7152,.0722));c=mix(vec3(l),c,PostA.z);c=(c-.5)*PostA.w+.5;
 c+=vec3(.08,.015,-.08)*PostB.x;float vig=smoothstep(.22,.78,length(uv-.5));c*=1.-vig*PostA.y*.8;
 c+=(rnd(gl_FragCoord.xy+PostB.w)-.5)*PostB.y*.08;fragColor=vec4(clamp(c,0.,1.),1.);
}
