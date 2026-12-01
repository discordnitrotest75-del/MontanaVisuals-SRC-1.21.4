#version 150
uniform sampler2D Sampler0;
uniform vec4 SceneParams; // time, screen aspect, image aspect, animation strength
uniform vec4 TintParams; // x = auto dark tint 0..1 (custom images), y = extra dim
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
void main(){
 vec2 uv=texCoord0;float screen=max(.01,SceneParams.y),image=max(.01,SceneParams.z),t=SceneParams.x,amount=SceneParams.w;
 if(screen>image)uv.y=(uv.y-.5)*image/screen+.5;else uv.x=(uv.x-.5)*screen/image+.5;
 uv=(uv-.5)*(.94+.06*(1.0-amount))+.5;
 uv+=amount*vec2(sin(t*.06)*.015,cos(t*.045)*.009);
 vec3 c=texture(Sampler0,clamp(uv,vec2(.001),vec2(.999))).rgb;
 if(TintParams.x>0.0){float l=dot(c,vec3(.299,.587,.114));
  c=mix(c,vec3(l)*vec3(.92,.95,1.0),.30*TintParams.x);c*=mix(1.0,.58,smoothstep(.22,.85,l)*TintParams.x);}
 c*=1.0-TintParams.y;
 fragColor=vec4(c,1)*vertexColor;
}
