#version 150
uniform sampler2D Sampler0;
uniform vec4 HandParams; // time, style, glow, mix
uniform vec2 TexelSize;
uniform vec4 HandColor;
in vec2 texCoord0;in vec4 vertexColor;out vec4 fragColor;
float h(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
void main(){
 vec4 src=texture(Sampler0,texCoord0);float nearA=0.,wide=0.;
 for(int i=0;i<12;i++){float ang=6.2831853*float(i)/12.;vec2 v=vec2(cos(ang),sin(ang))*TexelSize;nearA=max(nearA,texture(Sampler0,texCoord0+v*2.).a);wide=max(wide,texture(Sampler0,texCoord0+v*7.).a);}
 float edge=max(0.,nearA-src.a),glow=max(0.,wide-src.a)*.28*HandParams.z;vec3 rgb=src.rgb;
 int mode=int(HandParams.y+.5);
 if(mode==1){float z=.5+.5*sin(texCoord0.y*35.+texCoord0.x*18.+HandParams.x*1.4);rgb=mix(rgb,HandColor.rgb*(.4+.8*z),HandParams.w);}
 if(mode==2){vec2 p=texCoord0*vec2(220.,130.);float star=step(.993,h(floor(p)))*exp(-length(fract(p)-.5)*7.);vec3 neb=HandColor.rgb*(.3+.3*sin(texCoord0.x*19.+texCoord0.y*12.+HandParams.x));rgb=mix(rgb,neb+star,HandParams.w);}
 if(mode==3){float lines=pow(.5+.5*sin(texCoord0.y*95.-HandParams.x*2.),8.);rgb=mix(rgb,HandColor.rgb*(.25+lines),HandParams.w);}
 float a=max(src.a,max(edge,glow));if(a<.003)discard;
 rgb=mix(HandColor.rgb,rgb,src.a);if(src.a<.01)rgb=HandColor.rgb;fragColor=vec4(rgb,max(src.a,edge*.9+glow));
}
