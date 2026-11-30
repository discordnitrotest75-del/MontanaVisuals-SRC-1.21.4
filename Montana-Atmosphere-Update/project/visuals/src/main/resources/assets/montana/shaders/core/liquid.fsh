#version 150
uniform sampler2D Sampler0;
uniform vec4 LiquidParams;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main(){
 vec2 uv=texCoord0;float source=2000.0/1125.0;float screen=LiquidParams.y;
 if(screen>source)uv.y=(uv.y-.5)*source/screen+.5;else uv.x=(uv.x-.5)*screen/source+.5;
 // Continuous, low-frequency refraction makes the chrome folds flow slowly.
 // Keep enough overscan so warped coordinates never reveal a texture edge.
 float t=LiquidParams.x*.16;uv=(uv-.5)*.945+.5;
 vec2 p=uv-.5;
 vec2 flow=vec2(sin(p.y*5.2+t)+.45*sin(p.x*6.3-p.y*3.0-t*.62),cos(p.x*4.4-t*.78)+.4*sin(p.y*7.0+p.x*2.0+t*.46));
 float vignette=1.-smoothstep(.28,.72,length(p));
 uv+=flow*(.006+.004*vignette);uv=clamp(uv,vec2(.002),vec2(.998));
 fragColor=texture(Sampler0,uv);
}