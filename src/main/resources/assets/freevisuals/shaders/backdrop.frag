#version 150
uniform float Time;
uniform vec3 Accent;
uniform vec2 Resolution;
in vec2 TexCoord;
out vec4 FragColor;
void main(){
    vec2 uv=TexCoord;float t=Time*.08;
    vec2 p=(uv-.5)*vec2(Resolution.x/Resolution.y,1.);
    vec3 c=vec3(.022,.024,.038);
    float a=exp(-length(p-vec2(sin(t)*.55,cos(t*.7)*.3))*2.4);
    float b=exp(-length(p-vec2(cos(t*.6)*.8,-.35+sin(t*.9)*.3))*3.);
    c+=Accent*(a*.23+b*.11);
    float ribbon=sin(p.x*2.1+p.y*3.2+t+sin(p.y*3.-t))*.5+.5;
    c+=Accent*.035*pow(ribbon,12.);
    c*=.78+.22*(1.-smoothstep(.15,1.1,length(p)));
    FragColor=vec4(c,1.);
}
