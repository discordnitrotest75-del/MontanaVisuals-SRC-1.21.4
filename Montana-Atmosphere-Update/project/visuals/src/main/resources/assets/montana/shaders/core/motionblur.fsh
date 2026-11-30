#version 150
uniform sampler2D Sampler0; uniform sampler2D Sampler1; uniform float Trail;
in vec2 texCoord0; in vec4 vertexColor; out vec4 fragColor;
void main(){vec3 now=texture(Sampler0,texCoord0).rgb;vec3 previous=texture(Sampler1,texCoord0).rgb;fragColor=vec4(mix(now,previous,clamp(Trail,0.0,0.86)),1.0);}
