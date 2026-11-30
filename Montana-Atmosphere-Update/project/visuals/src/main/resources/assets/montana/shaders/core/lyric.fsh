#version 150
uniform sampler2D Sampler0;uniform vec4 ColorModulator;uniform vec4 SdfParams;uniform vec4 LyricParams;uniform vec4 LyricReveal;uniform vec4 LyricWord;uniform vec4 LyricRain;uniform vec4 LyricDropColor;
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
  float r=mix(.12,.25,hash(id+81.3));float stretch=mix(1.0,1.6,seed2);
  vec2 dd=vec2(q.x,q.y/stretch);float dist=length(dd);float fw=max(aa*scale,.005);
  float mask=(1.-smoothstep(r-fw,r+fw,dist))*smoothstep(.31,.40,seed);
  float rim=(1.-smoothstep(.015+fw,.055+fw,abs(dist-r*.76)))*mask;
  float spec=(1.-smoothstep(.02+fw,.065+fw,length(dd-vec2(-r*.27,-r*.26))))*mask;
  float tailLength=mix(.35,1.25,seed2);float tailPos=-q.y;
  float wavex=.035*sin(tailPos*7.+seed*18.)+.018*sin(tailPos*15.+seed2*7.);
  float tw=mix(.018,.055,seed)*(.55+.45*clamp(1.-tailPos/tailLength,0.,1.));
  float trail=(1.-smoothstep(tw,tw+fw+.018,abs(q.x-wavex)))*smoothstep(-r*.4,.04,tailPos)*(1.-smoothstep(tailLength*.6,tailLength,tailPos))*step(.65,seed);
  float glint=(1.-smoothstep(.007,.026+fw,abs(q.x-wavex+tw*.42)))*trail;
  accum=max(accum,vec3(max(mask,trail*.55),max(spec,glint*.75),max(rim,trail*.4)));
 }
 return accum;
}
void main(){
 float d=texture(Sampler0,texCoord0).a;float w=max(fwidth(d)*.75,.004)+SdfParams.w;float edge=.5-SdfParams.x;
 float body=smoothstep(edge-w,edge+w,d);float halo=smoothstep(edge-SdfParams.z,edge,d)*SdfParams.y;float alpha=max(body,halo*(1.-body))*vertexColor.a;
 float highlight=0.;
 if(LyricWord.z>0.001&&LyricWord.y>LyricWord.x){highlight=smoothstep(LyricWord.x-.04,LyricWord.x+.02,lyricCoord.x)*(1.-smoothstep(LyricWord.y-.02,LyricWord.y+.04,lyricCoord.x))*clamp(LyricWord.z,0.,1.);float wordGlow=smoothstep(edge-.24,edge,d)*highlight*.72;alpha=max(alpha,wordGlow*vertexColor.a);}
 float time=LyricParams.x;int mode=int(LyricParams.y+.5);float strength=LyricParams.z;vec3 col=vertexColor.rgb;vec2 p=lyricCoord;vec3 fx=col;
 if(mode==1){float h=p.x*2.3+p.y*.7-time*1.4;fx=.55+.45*cos(h+vec3(0.,2.094,4.188));}
 else if(mode==2){float n=.5+.5*sin(p.x*5.+sin(p.y*3.+time)*2.+time);float stars=step(.985,hash(floor(p*24.)+floor(time*1.5)));fx=mix(vec3(.12,.04,.36),vec3(.75,.25,1.),n)+stars*.45;}
 else if(mode==3){float stripe=pow(.5+.5*sin(p.x*6.+p.y*3.-time*2.),8.);fx=col*(.45+stripe*1.35)+vec3(stripe*.22);}
 else if(mode==4){float k=.5+.5*sin(p.y*5.+time*2.+sin(p.x*3.));fx=mix(vec3(.03,.35,.7),vec3(.6,.95,1.),k);}
 if(mode>0)col=mix(col,fx,clamp(strength,0.,1.));
 col=mix(col,vec3(1.),highlight*.75);
 float wet=clamp(LyricParams.w*LyricDropColor.a,0.,1.);
 if(wet>.001){float aa=max(fwidth(p.x),fwidth(p.y));float rt=time*LyricRain.x;
  vec3 large=rainLayer(p,rt,1.8,.22,0.,aa);vec3 small=rainLayer(p,rt,4.,.10,6.4,aa);
  float glass=clamp(max(large.x,small.x*.8),0.,1.);float shine=clamp(max(large.y,small.y*.75),0.,1.);float rim=clamp(max(large.z,small.z*.7),0.,1.);
  vec3 tint=clamp(LyricDropColor.rgb,0.,1.);
  col=mix(col,col*(vec3(.32)+tint*.35)+tint*.08,glass*wet*.58*body);
  col+=wet*(tint*rim*.32+mix(tint,vec3(1.),.55)*shine*.85)*body;
 }
 int reveal=int(LyricReveal.y+.5);float pr=LyricReveal.x;
 if(reveal>0&&reveal!=5){float u=clamp(p.x/max(LyricReveal.z,.01)+.5,0.,1.);float v=clamp(p.y+.5,0.,1.);float threshold=u;
  if(reveal==1)threshold=u+(noise(p*8.)-.5)*.14+(noise(p*22.)-.5)*.045;
  else if(reveal==2)threshold=v+(noise(p*6.)-.5)*.20;
  else if(reveal==4)threshold=v;
  else if(reveal==6)threshold=noise(p*12.);
  else if(reveal==7)threshold=abs(u-.5)*2.;
  else if(reveal==8)threshold=u+.09*sin(p.y*12.+u*8.);
  else if(reveal==9)threshold=noise(p*5.)*.72+u*.28;
  else if(reveal==10)threshold=u+(noise(p*10.)-.5)*.12;
  float coverage=pr<=.001?0.:pr>=.999?1.:1.-smoothstep(pr-.035,pr+.035,threshold);alpha*=coverage;
  if(reveal==10&&pr>.001&&pr<.999){float tip=(1.-smoothstep(.01,.08,abs(threshold-pr)))*coverage;col+=vec3(.55,.32,.65)*tip;}
 }
 fragColor=vec4(col,alpha)*ColorModulator;if(fragColor.a<.003)discard;
}
