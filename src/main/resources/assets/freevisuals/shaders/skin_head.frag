#version 150
uniform vec4 Rect;
uniform sampler2D Image;
uniform float Radius;
uniform float Opacity;
in vec2 Local;
out vec4 FragColor;
void main(){
 vec2 p=Local/Rect.zw;
 vec4 face=texture(Image,(vec2(8.,8.)+p*8.)/64.);
 vec4 hat=texture(Image,(vec2(40.,8.)+p*8.)/64.);
 float alpha=hat.a+face.a*(1.-hat.a);
 vec3 rgb=(hat.rgb*hat.a+face.rgb*face.a*(1.-hat.a))/max(alpha,.0001);
 vec2 halfSize=Rect.zw*.5;float radius=min(Radius,min(halfSize.x,halfSize.y));
 vec2 q=abs(Local-halfSize)-(halfSize-radius);float d=length(max(q,0.))+min(max(q.x,q.y),0.)-radius;
 float aa=max(.3,fwidth(d)*.6);FragColor=vec4(rgb,alpha*Opacity*(1.-smoothstep(-aa,aa,d)));
}
