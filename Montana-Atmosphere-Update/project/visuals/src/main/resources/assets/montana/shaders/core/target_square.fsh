#version 150
uniform vec4 ColorModulator;
uniform vec4 SquareParams;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
float lineDistance(vec2 p,vec2 a,vec2 b){vec2 d=b-a;return length(p-a-d*clamp(dot(p-a,d)/dot(d,d),0.,1.));}
void main(){
 float c=cos(SquareParams.x),s=sin(SquareParams.x);
 vec2 p=mat2(c,-s,s,c)*texCoord0;
 // Each V occupies one corner of a rotated square; all ends are rounded.
 vec2 q=vec2(max(abs(p.x),abs(p.y)),min(abs(p.x),abs(p.y)));
 float d=lineDistance(q,vec2(.62,0.),vec2(.38,.24));
 d=min(d,lineDistance(q,vec2(.62,0.),vec2(.38,-.24)));
 float width=.038*clamp(SquareParams.y,.2,3.0);
 float aa=max(fwidth(d),.0025);
 float core=1.-smoothstep(width-aa,width+aa,d);
 float halo=exp(-max(0.,d-width)*20.)*.42;
 float alpha=clamp(core+halo*(1.-core),0.,1.)*vertexColor.a;
 vec3 rgb=mix(vertexColor.rgb,vec3(1.),core*.2);
 fragColor=vec4(rgb,alpha)*ColorModulator;
 if(fragColor.a<.003)discard;
}
