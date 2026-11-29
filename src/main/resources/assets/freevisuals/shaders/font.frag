#version 150
uniform sampler2D Atlas;
uniform vec4 UV;
uniform vec4 Color;
uniform float Glow;
in vec2 TexCoord;
out vec4 FragColor;
// A glyph must never sample adjacent atlas cells, including its optional glow.
float inkAt(vec2 uv){
    vec2 halfPixel=vec2(.5/1024.0);
    if(any(lessThan(uv,UV.xy+halfPixel))||any(greaterThan(uv,UV.zw-halfPixel)))return 0.0;
    return texture(Atlas,uv).r;
}
void main(){
    vec2 uv=mix(UV.xy,UV.zw,vec2(TexCoord.x,1.0-TexCoord.y));
    float ink=inkAt(uv),halo=0.0;
    if(Glow>.01){for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)halo+=inkAt(uv+vec2(x,y)/1024.0);halo=halo/9.0*Glow*.18;}
    FragColor=vec4(Color.rgb,Color.a*max(ink,halo));
}
