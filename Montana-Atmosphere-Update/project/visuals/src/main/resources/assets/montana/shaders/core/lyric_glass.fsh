#version 150
uniform vec4 ColorModulator;uniform vec4 GlassParams;uniform vec4 GlassBounds;
in vec2 texCoord0;in vec4 vertexColor;in vec3 viewPos;in vec2 lyricCoord;out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
// Rain attached to the text plane. Whole cells travel down together: no per-cell
// wrapping or camera-space swimming. Neighbouring cells keep long trails continuous.
vec3 rainLayer(vec2 p,float t,float scale,float speed,float offset,float aa){
 vec2 g=p*scale-vec2(0.,t*speed)+vec2(offset,offset*.37);vec2 base=floor(g);vec3 accum=vec3(0.);
 for(int iy=-1;iy<=1;iy++)for(int ix=-1;ix<=1;ix++){
  vec2 id=base+vec2(float(ix),float(iy));float seed=hash(id+offset),seed2=hash(id+13.71+offset);
  vec2 center=id+vec2(.2+.6*seed,.18+.64*seed2);vec2 q=g-center;
  float r=mix(.07,.20,hash(id+81.3));float stretch=mix(1.0,1.6,seed2);
  vec2 dd=vec2(q.x,q.y/stretch);float dist=length(dd);float fw=max(aa*scale,.005);
  float mask=(1.-smoothstep(r-fw,r+fw,dist))*smoothstep(.14,.24,seed);
  float rim=(1.-smoothstep(.015+fw,.055+fw,abs(dist-r*.76)))*mask;
  float spec=(1.-smoothstep(.02+fw,.065+fw,length(dd-vec2(-r*.27,-r*.26))))*mask;
  float tailLength=mix(.35,1.25,seed2);float tailPos=-q.y;
  float wavex=.035*sin(tailPos*7.+seed*18.)+.018*sin(tailPos*15.+seed2*7.);
  float tw=mix(.018,.055,seed)*(.55+.45*clamp(1.-tailPos/tailLength,0.,1.));
  float trail=(1.-smoothstep(tw,tw+fw+.018,abs(q.x-wavex)))*smoothstep(-r*.4,.04,tailPos)*(1.-smoothstep(tailLength*.6,tailLength,tailPos))*step(.43,seed);
  float glint=(1.-smoothstep(.007,.026+fw,abs(q.x-wavex+tw*.42)))*trail;
  accum=max(accum,vec3(max(mask,trail*.55),max(spec,glint*.75),max(rim,trail*.4)));
 }
 return accum;
}
void main(){
 vec2 p=lyricCoord;float aa=max(fwidth(p.x),fwidth(p.y));float t=GlassParams.x*GlassParams.y;
 vec3 large=rainLayer(p,t,2.7,.30,0.,aa),small=rainLayer(p,t,7.5,.15,6.4,aa);
 float glass=max(large.x,small.x*.75),spec=max(large.y,small.y*.8),rim=max(large.z,small.z*.75);
 float wet=clamp(GlassParams.z,0.,1.);float alpha=clamp((glass*.19+rim*.27+spec*.62)*wet,0.,.82);
 float edgeX=1.-smoothstep(GlassBounds.x*.86,GlassBounds.x,abs(p.x));
 float edgeY=1.-smoothstep(GlassBounds.y*.66,GlassBounds.y,abs(p.y));
 alpha*=edgeX*edgeY;
 vec3 c=mix(vec3(.08,.18,.28),vec3(.32,.65,.86),clamp(rim*.9,0.,1.));c=mix(c,vec3(.85,.97,1.),clamp(spec,0.,1.));
 fragColor=vec4(c,alpha)*ColorModulator*vertexColor;if(fragColor.a<.003)discard;
}
