#version 150
uniform vec4 Rect;
uniform vec2 GuiSize;
uniform float Rotation;
out vec2 Local;
out vec2 TexCoord;
void main() {
    int i=gl_VertexID;
    vec2 p=vec2((i==1||i==4||i==5)?1.0:0.0,(i==2||i==3||i==5)?1.0:0.0);
    Local=p*Rect.zw;
    TexCoord=vec2(p.x,1.0-p.y);
    vec2 relative=Local-Rect.zw*.5;
    float c=cos(Rotation),s=sin(Rotation);
    relative=mat2(c,s,-s,c)*relative;
    vec2 position=(Rect.xy+Rect.zw*.5+relative)/GuiSize;
    gl_Position=vec4(position.x*2.0-1.0,1.0-position.y*2.0,0.0,1.0);
}
