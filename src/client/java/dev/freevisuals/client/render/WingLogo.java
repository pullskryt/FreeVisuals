package dev.freevisuals.client.render;

import org.joml.Vector3f;

/** Continuous antialiased feather ribbons: one mesh, no seams between tiny line segments. */
public final class WingLogo {
    private static final NativeMesh MESH=new NativeMesh();
    private static final NativeMesh.Builder GEOMETRY=new NativeMesh.Builder();
    public static void draw(GlassRenderer r,float cx,float cy,float size,float feathers,float flap,int color){
        GEOMETRY.clear();float scale=size/100,spread=1-.26f*flap,aa=.75f*r.pixelUnit();
        for(int side:new int[]{-1,1})for(int i=0;i<9;i++){
            float k=i/8f,rx=side*(3+k*5),ry=17-k*4,tx=side*(47-k*22)*spread,ty=-25+k*31;
            float alpha=(color>>>24)*(i<3?1:feathers)*r.opacity();int ink=(color&0xFFFFFF)|((int)alpha<<24),clear=color&0xFFFFFF;
            for(int j=0;j<20;j++){
                float a=j/20f,b=(j+1)/20f;Vector3f[] p=section(cx,cy,scale,rx,ry,tx,ty,a,feathers,aa),q=section(cx,cy,scale,rx,ry,tx,ty,b,feathers,aa);
                GEOMETRY.coloredQuad(p[0],q[0],q[1],p[1],clear,clear,ink,ink);
                GEOMETRY.coloredQuad(p[1],q[1],q[2],p[2],ink,ink,ink,ink);
                GEOMETRY.coloredQuad(p[2],q[2],q[3],p[3],ink,ink,clear,clear);
            }
        }
        if(dev.freevisuals.client.Edition.LEGIT)GEOMETRY.line(new Vector3f(cx-size*.43f,cy+size*.25f,0),new Vector3f(cx+size*.43f,cy-size*.32f,0),Math.max(1.4f,size*.035f),((int)((color>>>24)*r.opacity())<<24)|(color&0xFFFFFF));
        MESH.draw(GEOMETRY,r.guiMatrix(),0);
    }
    private static Vector3f[] section(float cx,float cy,float scale,float rx,float ry,float tx,float ty,float t,float feathers,float aa){
        float x=cx+(rx+(tx-rx)*t)*scale,y=cy+(ry+(ty-ry)*t-7*feathers*(float)Math.sin(t*Math.PI))*scale;
        float dx=tx-rx,dy=ty-ry-7*feathers*(float)Math.PI*(float)Math.cos(t*Math.PI),length=(float)Math.hypot(dx,dy),nx=-dy/length,ny=dx/length;
        float width=(.4f+feathers*1.35f*(float)Math.pow(Math.max(0,Math.sin(t*Math.PI)),.7))*scale,inner=Math.max(0,width-aa*.5f),outer=width+aa*.5f;
        return new Vector3f[]{new Vector3f(x+nx*outer,y+ny*outer,0),new Vector3f(x+nx*inner,y+ny*inner,0),new Vector3f(x-nx*inner,y-ny*inner,0),new Vector3f(x-nx*outer,y-ny*outer,0)};
    }
    private WingLogo(){}
}
