#version 150
in vec3 Position;in vec2 UV0;in vec4 Color;
uniform mat4 ModelViewMat;uniform mat4 ProjMat;
uniform vec4 LyricOrigin;uniform vec4 LyricRight;uniform vec4 LyricUp;
out vec2 texCoord0;out vec4 vertexColor;out vec3 viewPos;out vec2 lyricCoord;
void main(){vec4 vp=ModelViewMat*vec4(Position,1.0);gl_Position=ProjMat*vp;viewPos=vp.xyz;texCoord0=UV0;vertexColor=Color;vec3 p=Position-LyricOrigin.xyz;lyricCoord=vec2(dot(p,LyricRight.xyz),-dot(p,LyricUp.xyz))*LyricOrigin.w;}
