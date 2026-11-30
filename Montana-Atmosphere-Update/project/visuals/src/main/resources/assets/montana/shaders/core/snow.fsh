#version 150
uniform vec4 ColorModulator;
uniform vec4 SnowMaterial; // wet, ice, glint intensity, time
uniform vec4 SnowOrigin; // camera position modulo 4096 for stationary grain
uniform vec4 SnowLight; // direction, daylight
in vec3 relativePos;
in vec4 vertexColor;
out vec4 fragColor;
float hash(vec3 p){return fract(sin(dot(p,vec3(127.1,311.7,74.7)))*43758.5453);}
void main(){
 if(vertexColor.a<0.004)discard;
 vec3 dx=dFdx(relativePos),dy=dFdy(relativePos),N=normalize(cross(dx,dy));
 if(N.y<0.0)N=-N;
 vec3 V=normalize(-relativePos+vec3(0.00001));
 vec3 L=normalize(SnowLight.xyz),H=normalize(V+L);
 float wet=SnowMaterial.x,ice=SnowMaterial.y;
 float f=pow(1.0-clamp(dot(N,V),0.0,1.0),5.0);
 float spec=pow(max(dot(N,H),0.0),mix(22.0,110.0,max(wet,ice)));
 float grain=hash(floor((relativePos+SnowOrigin.xyz)*44.0));
 float twinkle=pow(max(0.0,sin(grain*62.0+SnowMaterial.w*.8)),20.0)*step(.994,grain);
 float daylight=clamp(SnowLight.w,0.0,1.0);
 vec3 rgb=vertexColor.rgb;
 rgb=mix(rgb,rgb*vec3(.86,.94,1.03),ice*.25);
 rgb+=vec3(.82,.91,1.0)*(spec*(wet*.30+ice*.40)+f*(wet*.07+ice*.13))*daylight;
 rgb+=vec3(1.0)*twinkle*SnowMaterial.z*.25*daylight;
 fragColor=vec4(clamp(rgb,0.0,1.0),vertexColor.a)*ColorModulator;
}
