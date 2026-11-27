#version 150
uniform vec4 Rect;
uniform float Radius;
uniform float Border;
uniform vec4 Color;
in vec2 Local;
out vec4 FragColor;
void main(){
    vec2 halfSize=Rect.zw*.5;
    float r=min(Radius,min(halfSize.x,halfSize.y));
    vec2 q=abs(Local-halfSize)-(halfSize-r);
    float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;
    float aa=max(.3,fwidth(d)*.6);
    float a=1.0-smoothstep(-aa,aa,d);
    if(Border>0.0)a*=smoothstep(-Border-aa,-Border+aa,d);
    FragColor=vec4(Color.rgb,Color.a*a);
}
