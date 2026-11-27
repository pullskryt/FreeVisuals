#version 150
uniform sampler2D Scene;
uniform sampler2D History;
uniform float HistoryMix;
uniform float Saturation;
in vec2 TexCoord;
out vec4 FragColor;
void main(){
    vec3 c=texture(Scene,TexCoord).rgb;
    float l=dot(c,vec3(.2126,.7152,.0722));
    c=mix(vec3(l),c,Saturation);
    c=mix(c,texture(History,TexCoord).rgb,HistoryMix);
    FragColor=vec4(c,1.0);
}
