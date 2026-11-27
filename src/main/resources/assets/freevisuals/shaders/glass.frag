#version 150
uniform sampler2D Scene;
uniform sampler2D Blurred;
uniform vec2 Resolution;
uniform vec4 Rect;
uniform float Radius;
uniform float Opacity;
uniform float Refraction;
uniform float Emphasis;
uniform vec3 Accent;
in vec2 Local;
out vec4 FragColor;
void main(){
    vec2 h=Rect.zw*.5;
    float r=min(Radius,min(h.x,h.y));
    vec2 p=Local-h;
    vec2 q=abs(p)-(h-r);
    float d=length(max(q,0.0))+min(max(q.x,q.y),0.0)-r;
    float aa=max(.4,fwidth(d)*.6);
    float coverage=1.0-smoothstep(-aa,aa,d);
    if(coverage<.001)discard;
    vec2 corner=max(q,0.0);
    vec2 n=length(corner)>.001?normalize(corner)*sign(p):(q.x>q.y?vec2(sign(p.x),0.0):vec2(0.0,sign(p.y)));
    vec2 normal=vec2(n.x,-n.y);
    float rim=1.0-smoothstep(0.0,13.0,-d);
    vec2 uv=gl_FragCoord.xy/Resolution;
    vec2 refracted=uv-normal*rim*rim*Refraction*3.5/Resolution;
    vec3 b=texture(Blurred,clamp(refracted,.001,.999)).rgb;
    vec3 color=b;
    vec2 fringe=rim*Refraction*.3/Resolution;
    color.r=mix(color.r,texture(Blurred,refracted+normal*fringe).r,.45);
    color.b=mix(color.b,texture(Blurred,refracted-normal*fringe).b,.45);
    float edge=exp(-abs(d+.65)*1.8);
    float topLight=.35+.65*max(0.0,dot(n,normalize(vec2(-.5,-1.0))));
    color+=vec3(.004+edge*topLight*.14);
    color+=Accent*Emphasis*(.025+edge*.14);
    FragColor=vec4(color,coverage*Opacity);
}
