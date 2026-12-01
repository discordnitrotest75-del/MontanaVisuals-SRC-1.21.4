#version 150
uniform vec4 FogParams; // x = loop clock 0..LOOP s, y = screen aspect, z = detail 0..1, w = extra dim
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
const float LOOP = 120.0;
float hash(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);
 return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p,int octaves){float v=0.0,a=0.5;mat2 r=mat2(.8,.6,-.6,.8);
 for(int i=0;i<4;i++){if(i>=octaves)break;v+=a*noise(p);p=r*p*2.03;a*=0.5;}return v;}
void main(){
 vec2 uv=texCoord0;vec2 p=vec2((uv.x-0.5)*FogParams.y,uv.y-0.5);
 // Every moving term is a whole number of turns per LOOP, so the clock wrap is invisible.
 float ph=6.2831853*FogParams.x/LOOP;vec2 orbit=vec2(cos(ph),sin(ph));
 int oct=FogParams.z>0.5?4:3;
 vec3 col=mix(vec3(.062,.066,.078),vec3(.016,.017,.022),smoothstep(-0.1,1.0,uv.y));
 float f1=fbm(p*1.5+orbit*1.4,oct),f2=fbm(p*2.9+vec2(orbit.y,-orbit.x)*0.9+vec2(5.2,1.3),oct);
 float fog=smoothstep(0.38,0.95,f1*0.62+f2*0.48);
 col+=vec3(.095,.100,.118)*fog;
 for(int i=0;i<3;i++){float k=float(i);
  vec2 c=vec2(0.62*sin(ph*(1.0+k)+k*2.1),0.30*cos(ph*(2.0-k*0.5)*2.0+k*1.7)*0.9);
  vec2 d=(p-c)*vec2(0.8,1.15);
  col+=vec3(.140,.150,.180)*exp(-dot(d,d)*(5.0+k*2.0))*(0.55+0.45*fog);
 }
 col*=1.0-0.5*smoothstep(0.35,1.05,length(p*vec2(0.75,1.25)));
 col*=1.0-FogParams.w;
 col+=(hash(gl_FragCoord.xy)-0.5)/255.0;
 fragColor=vec4(col,1.0)*vertexColor;
}
