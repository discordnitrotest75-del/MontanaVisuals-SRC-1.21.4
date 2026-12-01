#version 150
uniform sampler2D Sampler0;
uniform vec4 SceneParams; // time (wraps every 120 s), screen aspect, image aspect, drift strength
uniform vec4 TintParams; // x = auto dark tint 0..1, z = blur 0..1
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;
const float W=6.2831853/120.0; // drift periods divide the 120 s loop, so the wrap is invisible
vec3 tap(vec2 uv){return texture(Sampler0,clamp(uv,vec2(.001),vec2(.999))).rgb;}
void main(){
 vec2 uv=texCoord0;float screen=max(.01,SceneParams.y),image=max(.01,SceneParams.z),t=SceneParams.x,amount=SceneParams.w;
 if(screen>image)uv.y=(uv.y-.5)*image/screen+.5;else uv.x=(uv.x-.5)*screen/image+.5;
 uv=(uv-.5)*(1.0-.07*amount*(.75+.25*sin(t*W*2.0)))+.5;
 uv+=amount*vec2(sin(t*W)*.018,cos(t*W*3.0)*.008);
 vec3 c=tap(uv);
 float blur=TintParams.z;
 if(blur>.01){
  // 12-tap golden-angle disc; the radius grows with the setting, about 1 % of the image at full strength
  float r=blur*.012;vec3 s=c;
  for(int i=1;i<=12;i++){float a=float(i)*2.39996,d=sqrt(float(i)/12.0)*r;s+=tap(uv+vec2(cos(a),sin(a)*screen)*d);}
  c=s/13.0;
 }
 if(TintParams.x>0.0){float l=dot(c,vec3(.299,.587,.114));
  c=mix(c,vec3(l),.30*TintParams.x);c*=mix(1.0,.58,smoothstep(.22,.85,l)*TintParams.x);}
 fragColor=vec4(c,1)*vertexColor;
}
