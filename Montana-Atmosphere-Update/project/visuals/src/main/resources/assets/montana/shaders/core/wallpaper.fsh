#version 150
uniform sampler2D Sampler0;
uniform vec4 LiquidParams;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
vec3 frame(float i,vec2 uv) {
 i=mod(i,64.0); vec2 cell=vec2(mod(i,8.0),floor(i/8.0));
 return texture(Sampler0,(cell+uv)/8.0).rgb;
}
vec3 blendFrame(float i,vec2 uv){return mix(frame(floor(i),uv),frame(floor(i)+1.0,uv),fract(i));}
void main(){
 vec2 uv=texCoord0;float screen=LiquidParams.y;float aspect=16.0/9.0;
 if(screen>aspect)uv.y=(uv.y-.5)*aspect/screen+.5;else uv.x=(uv.x-.5)*screen/aspect+.5;
 uv=clamp(uv,vec2(.5/384.0,.5/216.0),vec2(1.0-.5/384.0,1.0-.5/216.0));
 float f=mod(max(LiquidParams.x,0.0)*12.8,56.0)+8.0;
 vec3 c=blendFrame(f,uv);
 if(f>56.0)c=mix(c,blendFrame(f-56.0,uv),smoothstep(56.0,64.0,f));
 c=mix(c,c*vec3(.72,.64,1.08)+vec3(.01,.005,.02),.65);
 fragColor=vec4(c,1.0)*vertexColor;
}
