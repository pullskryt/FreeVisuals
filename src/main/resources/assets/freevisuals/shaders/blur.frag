#version 150
uniform sampler2D Scene;
uniform vec2 Direction;
uniform float Sigma;
in vec2 TexCoord;
out vec4 FragColor;
void main(){
    vec3 c=vec3(0.0);
    float total=0.0;
    for(int i=-24;i<=24;i++){
        float weight=exp(-float(i*i)/(2.0*Sigma*Sigma));
        c+=texture(Scene,clamp(TexCoord+Direction*float(i),.001,.999)).rgb*weight;
        total+=weight;
    }
    FragColor=vec4(c/total,1.0);
}
