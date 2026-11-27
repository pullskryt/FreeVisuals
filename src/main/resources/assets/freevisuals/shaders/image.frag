#version 150
uniform vec4 Rect;
uniform sampler2D Image;
uniform float Radius;
uniform float Opacity;
in vec2 Local;
out vec4 FragColor;
void main(){
    vec2 halfSize=Rect.zw*.5;
    float r=min(Radius,min(halfSize.x,halfSize.y));
    vec2 q=abs(Local-halfSize)-(halfSize-r);
    float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;
    float aa=max(.3,fwidth(d)*.6);
    vec4 color=texture(Image,Local/Rect.zw);
    FragColor=vec4(color.rgb,color.a*Opacity*(1.0-smoothstep(-aa,aa,d)));
}
