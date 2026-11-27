#version 150
uniform sampler2D Atlas;
uniform vec4 UV;
uniform vec4 Color;
uniform float Glow;
in vec2 TexCoord;
out vec4 FragColor;
void main(){
    vec2 uv=mix(UV.xy,UV.zw,vec2(TexCoord.x,1.0-TexCoord.y));
    float a=texture(Atlas,uv).r;
    float halo=0.0;
    if(Glow>.01){for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)halo+=texture(Atlas,uv+vec2(x,y)/1024.0).r;halo=halo/9.0*Glow*.18;}
    float shadow=texture(Atlas,uv-vec2(0.0,1.0)/1024.0).r*.32;
    float ink=max(a,halo);
    float alpha=ink+shadow*(1.0-ink);
    FragColor=vec4(Color.rgb*ink/max(alpha,.0001),Color.a*alpha);
}
