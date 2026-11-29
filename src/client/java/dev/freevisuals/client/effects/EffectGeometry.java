package dev.freevisuals.client.effects;
import dev.freevisuals.client.render.NativeMesh;
import org.joml.Vector3f;
/** Shared geometry for world effects and the local preview. */
public final class EffectGeometry {
 public static void draw(NativeMesh.Builder out,WorldEffects.Effect e,Vector3f center,Vector3f right,Vector3f up,double t,float size,int tint){double age=t*e.life();
                switch(e.kind()){
                    case TOTEM->{ring(out,center,right,up,size,.035f,tint,56,false);ring(out,center,new Vector3f(1,0,0),new Vector3f(0,0,1),size*.8f,.028f,tint,56,false);shards(out,e,center,right,up,(float)t,size,tint,22);}
                    case JUMP->{ring(out,center,new Vector3f(1,0,0),new Vector3f(0,0,1),size,.026f,tint,e.style()==2?24:64,e.style()==2);if(e.style()==1)ring(out,new Vector3f(center).add(0,.035f,0),new Vector3f(1,0,0),new Vector3f(0,0,1),size*.73f,.018f,tint,64,false);}
                    case PARTICLE->{center.y+=(float)age*.18f;float a=(float)Math.sin(Math.PI*t);star(out,center,right,up,(float)e.size(),a,tint);}
                    case HIT->{if(e.style()==0)ring(out,center,right,up,size*.55f,.024f,tint,40,false);else if(e.style()==1){for(int i=0;i<4;i++){float a=(float)(Math.PI/4+i*Math.PI/2);Vector3f direction=new Vector3f(right).mul((float)Math.cos(a)).fma((float)Math.sin(a),up);out.line(new Vector3f(center).fma(size*.15f,direction),new Vector3f(center).fma(size*.7f,direction),.025f,tint);}}else shards(out,e,center,right,up,(float)t,size,tint,12);}
                    case KILL->{if(e.style()==0)wings(out,center,right,up,size,tint);else if(e.style()==1){ring(out,center,right,up,size,.04f,tint,64,false);ring(out,center,new Vector3f(1,0,0),new Vector3f(0,0,1),size*.75f,.025f,tint,64,false);}else if(e.style()==2)shards(out,e,center,right,up,(float)t,size,tint,24);}
                }
 }
    public static void ring(NativeMesh.Builder out,Vector3f center,Vector3f right,Vector3f up,float radius,float width,int tint,int segments,boolean dashed){for(int i=0;i<segments;i++){if(dashed&&i%2!=0)continue;double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;Vector3f outerA=new Vector3f(center).fma((float)Math.cos(a)*(radius+width),right).fma((float)Math.sin(a)*(radius+width),up),outerB=new Vector3f(center).fma((float)Math.cos(b)*(radius+width),right).fma((float)Math.sin(b)*(radius+width),up),innerA=new Vector3f(center).fma((float)Math.cos(a)*(radius-width),right).fma((float)Math.sin(a)*(radius-width),up),innerB=new Vector3f(center).fma((float)Math.cos(b)*(radius-width),right).fma((float)Math.sin(b)*(radius-width),up);out.quad(innerA,outerA,outerB,innerB,tint);}}
    public static void star(NativeMesh.Builder out,Vector3f center,Vector3f right,Vector3f up,float size,float fade,int tint){out.line(new Vector3f(center).fma(-size,up),new Vector3f(center).fma(size,up),size*.45f,(tint&0xFFFFFF)|((int)(((tint>>>24)&255)*fade)<<24));out.line(new Vector3f(center).fma(-size,right),new Vector3f(center).fma(size,right),size*.45f,tint);}
    private static void wings(NativeMesh.Builder out,Vector3f center,Vector3f right,Vector3f up,float size,int tint){for(int side:new int[]{-1,1})for(int i=0;i<6;i++){Vector3f root=new Vector3f(center).fma(-i*.07f*size,up).fma(side*.08f*size,right),tip=new Vector3f(center).fma(side*(1.05f-i*.12f)*size,right).fma((.65f-i*.14f)*size,up);out.line(root,tip,.034f,tint);out.line(tip,new Vector3f(tip).fma(-side*.18f*size,right).fma(-.23f*size,up),.024f,tint);}}
    private static void shards(NativeMesh.Builder out,WorldEffects.Effect e,Vector3f center,Vector3f right,Vector3f up,float t,float size,int tint,int count){for(int i=0;i<count;i++){double a=i*Math.PI*2/count+(e.seed()&255)*.01;Vector3f direction=new Vector3f(right).mul((float)Math.cos(a)).fma((float)Math.sin(a),up);Vector3f p=new Vector3f(center).fma(size*(.2f+t*.6f),direction);out.line(p,new Vector3f(p).fma(.13f*size,direction),.025f,tint);}}
 private EffectGeometry(){}
}
