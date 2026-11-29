package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.render.NativeMesh;
import org.joml.Vector3f;
import java.util.function.DoubleFunction;

/** Original parametric meshes: curved feathers, woven cloth and sculpted head ornaments. */
public final class CosmeticModels {
    public record Model(NativeMesh.Builder surface,NativeMesh.Builder light){}
    private static Model model(){return new Model(new NativeMesh.Builder(),new NativeMesh.Builder());}
    public static Model wing(int style,int primary,int secondary){
        if(style==3)return prismWing(primary,secondary);if(style==4)return lunarWing(primary,secondary);
        Model m=model();int count=style==0?11:style==1?7:9;
        for(int i=0;i<count;i++){
            float f=i/(float)(count-1),rootX=.12f+f*1.05f,rootY=.03f+f*.48f,tipX=.42f+f*1.35f,tipY=-.94f+f*1.46f;
            if(style==1){rootX=.12f+f*.8f;tipX=.55f+f*1.25f;tipY=-.98f+f*1.54f;}
            if(style==2){tipX+=.13f*(float)Math.sin(f*Math.PI);tipY-=.12f;}
            Vector3f a=new Vector3f(rootX,rootY,.02f),b=new Vector3f(rootX+.2f,rootY-.05f,.16f),c=new Vector3f(tipX-.15f,tipY+.15f,.15f),d=new Vector3f(tipX,tipY,.035f);
            DoubleFunction<Vector3f> path=t->bezier(a,b,c,d,(float)t);
            int base=style==0?mix(secondary,primary,.18f+f*.18f):style==1?mix(primary,secondary,f*.55f):mix(0x111322,primary,.1f+f*.12f);
            leaf(m.surface,path,style==1?.16f:style==2?.095f:.085f,base,style==0?secondary:primary,style==1?205:255);
            tube(m.surface,path,style==0?.008f:.011f,mix(primary,secondary,.35f),primary,20,6,false);
            if(i%2==0)tube(m.light,path,.007f,primary,mix(primary,secondary,.55f),20,6,true);
        }
        Vector3f a=new Vector3f(.05f,0,0),b=new Vector3f(.4f,.45f,.06f),c=new Vector3f(1.3f,.78f,.06f),d=new Vector3f(1.78f,.51f,.04f);
        tube(m.surface,t->bezier(a,b,c,d,(float)t),style==1?.023f:.018f,mix(primary,secondary,.6f),primary,40,10,false);
        tube(m.light,t->bezier(a,b,c,d,(float)t),.009f,primary,secondary,40,6,true);
        // A teardrop clasp, rather than a voxel hinge.
        ellipsoid(m.surface,new Vector3f(.12f,-.05f,.02f),new Vector3f(.055f,.1f,.07f),mix(primary,secondary,.7f),12,16);
        return m;
    }
    public static Model headpiece(int style,int color,int accent){
        Model m=model();
        if(style==0){
            ring(m.surface,new Vector3f(0,.77f,0),.365f,.022f,color,64,10,.18f);
            ring(m.surface,new Vector3f(0,.77f,0),.425f,.007f,mix(color,accent,.65f),64,6,.18f);
            ring(m.light,new Vector3f(0,.77f,0),.365f,.031f,accent,64,8,.18f);
            for(int i=0;i<5;i++){double a=i*Math.PI*2/5;ellipsoid(m.surface,new Vector3f((float)Math.cos(a)*.425f,.77f+(float)Math.sin(a)*.425f*.18f,(float)Math.sin(a)*.425f),new Vector3f(.024f,.045f,.024f),mix(color,accent,i/5f),8,10);}
        }else if(style==1){
            for(int sign:new int[]{-1,1}){
                Vector3f a=new Vector3f(sign*.22f,.29f,.015f),b=new Vector3f(sign*.53f,.54f,.15f),c=new Vector3f(sign*.5f,.98f,.2f),d=new Vector3f(sign*.27f,1.18f,.04f);
                DoubleFunction<Vector3f> path=t->bezier(a,b,c,d,(float)t);
                taperedTube(m.surface,path,.09f,mix(0xF4EEF9,color,.3f),accent,48,12);
                for(int i=1;i<=3;i++){float t=i*.16f;Vector3f p=path.apply((double)t);Vector3f tangent=path.apply(Math.min(1,t+.01)).sub(path.apply(Math.max(0,t-.01))).normalize();collar(m.surface,p,tangent,.095f*(float)Math.pow(1-t,.72),.011f,color);}
                tube(m.light,t->path.apply(t*.68),.008f,accent,color,24,6,true);
            }
        }else if(style==3){
            ring(m.surface,new Vector3f(0,.50f,0),.28f,.018f,color,64,8,0);
            DoubleFunction<Vector3f> crescent=t->{double a=.65+t*(Math.PI*2-1.3);return new Vector3f((float)Math.cos(a)*.18f,.86f+(float)Math.sin(a)*.18f,-.30f);};
            leaf(m.surface,crescent,.07f,color,accent,255);tube(m.light,crescent,.008f,accent,accent,40,6,true);
            for(int sign:new int[]{-1,1}){Vector3f center=new Vector3f(sign*.24f,.65f,-.21f);crystal(m.surface,center,new Vector3f(0,1,0),.14f,.027f,color,accent);}
        }else if(style==4){
            // The player head is x/z ±.25 and y 0.. .5 in this bone space.
            // The default mounting offset is +.10: compensate it here so both bases meet the top face.
            ring(m.surface,new Vector3f(0,.395f,0),.238f,.010f,color,64,8,0);
            for(int sign:new int[]{-1,1}){Vector3f a=new Vector3f(sign*.065f,.395f,-.13f),b=new Vector3f(sign*.24f,.395f,-.10f),c=new Vector3f(sign*.185f,.74f,-.035f),back=new Vector3f(sign*.17f,.405f,.10f);
                m.surface.triangle(a,b,c,0xFF000000|color,0xFF000000|mix(color,accent,.35f),0xFF000000|mix(color,0xFFFFFF,.35f));m.surface.triangle(a,c,back,0xFF000000|color,0xFF000000|color,0xFF000000|mix(color,0x000000,.25f));m.surface.triangle(b,back,c,0xFF000000|color,0xFF000000|color,0xFF000000|color);
                m.surface.triangle(new Vector3f(sign*.105f,.43f,-.135f),new Vector3f(sign*.215f,.43f,-.115f),new Vector3f(sign*.18f,.66f,-.065f),0xFF000000|mix(accent,0xFFFFFF,.2f),0xFF000000|accent,0xFF000000|mix(accent,0xFFFFFF,.5f));
                tube(m.light,t->new Vector3f(a).lerp(c,(float)t),.005f,accent,accent,20,5,true);
            }
        }else{
            ring(m.surface,new Vector3f(0,.51f,0),.286f,.022f,color,64,10,0);
            for(int i=0;i<9;i++){
                float a=(float)(i*Math.PI*2/9),x=(float)Math.cos(a),z=(float)Math.sin(a),height=.14f+.16f*(i%2==0?1:.3f);
                Vector3f p=new Vector3f(x*.28f,.51f,z*.28f),q=new Vector3f(x*.31f,.51f+height,z*.31f);
                leaf(m.surface,t->new Vector3f(p).lerp(q,(float)t).add(0,0,(float)Math.sin(t*Math.PI)*.025f),.035f,color,accent,255);
                ellipsoid(m.surface,new Vector3f(x*.288f,.52f,z*.288f),new Vector3f(.022f,.033f,.022f),accent,8,10);
            }
            ring(m.light,new Vector3f(0,.51f,0),.29f,.008f,accent,64,6,0);
        }
        return m;
    }
    public static void mantle(Model m,int style,int color,int trim,float time,float movement,float length){mantle(m,style,color,trim,time,movement,length,null,new CosmeticWind.Frame(0,0,0));}
    public static void mantle(Model m,int style,int color,int trim,float time,float movement,float length,MantleCollision collision,CosmeticWind.Frame wind){
        m.surface.clear();m.light.clear();int panels=style==1?3:1;
        for(int panel=0;panel<panels;panel++){
            final int part=panel;DoubleFunction<Vector3f> left=t->cloth(style,part,-1,(float)t,time,movement,length,collision,wind),right=t->cloth(style,part,1,(float)t,time,movement,length,collision,wind);
            for(int v=0;v<24;v++)for(int u=0;u<14;u++){
                float t=v/24f,t2=(v+1)/24f,q=u/7f-1,q2=(u+1)/7f-1;
                Vector3f a=cloth(style,part,q,t,time,movement,length,collision,wind),b=cloth(style,part,q2,t,time,movement,length,collision,wind),c=cloth(style,part,q2,t2,time,movement,length,collision,wind),d=cloth(style,part,q,t2,time,movement,length,collision,wind);
                int ca=clothColor(color,trim,q,t,time),cb=clothColor(color,trim,q2,t,time),cc=clothColor(color,trim,q2,t2,time),cd=clothColor(color,trim,q,t2,time);m.surface.coloredQuad(a,b,c,d,ca,cb,cc,cd);
            }
            tube(m.surface,left,.011f,trim,trim,28,6,false);tube(m.surface,right,.011f,trim,trim,28,6,false);
            tube(m.light,left,.006f,trim,trim,28,5,true);tube(m.light,right,.006f,trim,trim,28,5,true);
            DoubleFunction<Vector3f> hem=t->cloth(style,part,(float)(t*2-1),1,time,movement,length,collision,wind);tube(m.surface,hem,.013f,trim,trim,28,6,false);
        }
        if(style==2){DoubleFunction<Vector3f> insignia=t->{double a=t*Math.PI*2;float u=(float)Math.sin(a)*.33f,v=.31f+(float)Math.cos(a)*.13f;Vector3f p=cloth(2,0,u,v,time,movement,length,collision,wind);p.z+=.018f;return p;};tube(m.light,insignia,.008f,trim,0xF4E6FF,48,6,true);}
        // Woven feather insignia on the back: separate curved threads, no cape texture.
        if(style==0)for(int sign:new int[]{-1,1})for(int i=0;i<4;i++){final int k=i;DoubleFunction<Vector3f> seam=t->{Vector3f p=cloth(0,0,sign*(float)t*(.42f-k*.065f),.2f+k*.075f+(float)t*.17f,time,movement,length,collision,wind);p.z+=.012f;return p;};tube(m.light,seam,.006f,trim,mix(trim,0xFFFFFF,.45f),12,5,true);}
    }
    public static Model hat(float radius,float height,int color,boolean outline){
        Model m=model();Vector3f top=new Vector3f(0,.54f+height,0);
        for(int i=0;i<96;i++){double a=i*Math.PI*2/96,b=(i+1)*Math.PI*2/96;Vector3f p=new Vector3f((float)Math.cos(a)*radius,.54f,(float)Math.sin(a)*radius),q=new Vector3f((float)Math.cos(b)*radius,.54f,(float)Math.sin(b)*radius);Vector3f n=new Vector3f(p.x,height>0?radius*radius/height:1,p.z).normalize();m.surface.triangle(top,p,q,shade(mix(color,0xFFFFFF,.17f),new Vector3f(0,1,0),255),shade(color,n,255),shade(color,new Vector3f(q.x,n.y,q.z).normalize(),255));}
        if(outline)ring(m.surface,new Vector3f(0,.54f,0),radius,.009f,mix(color,0xFFFFFF,.35f),96,6,0);
        return m;
    }
    private static Model prismWing(int primary,int secondary){Model m=model();for(int i=0;i<11;i++){float f=i/10f;Vector3f root=new Vector3f(.12f+f*.85f,.02f+f*.49f,.04f),tip=new Vector3f(.55f+f*1.38f,-.95f+f*1.57f,.07f);Vector3f axis=new Vector3f(tip).sub(root);crystal(m.surface,new Vector3f(root).lerp(tip,.55f),axis,axis.length()*.6f,.045f+f*.014f,mix(primary,secondary,f*.65f),secondary);tube(m.light,t->new Vector3f(root).lerp(tip,(float)t),.006f,primary,secondary,14,5,true);}tube(m.surface,t->bezier(new Vector3f(),new Vector3f(.3f,.4f,0),new Vector3f(1.25f,.8f,.02f),new Vector3f(1.9f,.6f,0),(float)t),.021f,primary,secondary,40,8,false);return m;}
    private static Model lunarWing(int primary,int secondary){Model m=model();DoubleFunction<Vector3f> upper=t->bezier(new Vector3f(.08f,0,0),new Vector3f(.42f,.72f,.12f),new Vector3f(1.5f,1.16f,.08f),new Vector3f(1.85f,.48f,0),(float)t);DoubleFunction<Vector3f> lower=t->bezier(new Vector3f(.08f,-.08f,0),new Vector3f(.6f,-.28f,.1f),new Vector3f(1.4f,-.55f,.03f),new Vector3f(1.03f,-1.28f,0),(float)t);leaf(m.surface,upper,.43f,primary,secondary,255);leaf(m.surface,lower,.32f,mix(primary,secondary,.3f),secondary,255);tube(m.light,upper,.009f,secondary,primary,32,6,true);tube(m.light,lower,.008f,secondary,primary,32,6,true);ellipsoid(m.surface,new Vector3f(1.02f,.58f,.13f),new Vector3f(.11f,.16f,.04f),mix(primary,0x191321,.7f),12,16);ellipsoid(m.light,new Vector3f(1.02f,.58f,.175f),new Vector3f(.045f,.07f,.015f),secondary,8,12);return m;}
    private static void crystal(NativeMesh.Builder mesh,Vector3f center,Vector3f axis,float half,float width,int primary,int secondary){Vector3f direction=new Vector3f(axis).normalize(),side=new Vector3f(direction).cross(Math.abs(direction.y)<.9f?new Vector3f(0,1,0):new Vector3f(1,0,0)).normalize(),up=new Vector3f(direction).cross(side).normalize(),tip=new Vector3f(center).fma(half,direction),root=new Vector3f(center).fma(-half,direction);for(int i=0;i<4;i++){double a=i*Math.PI/2,b=(i+1)*Math.PI/2;Vector3f p=new Vector3f(center).fma((float)Math.cos(a)*width,side).fma((float)Math.sin(a)*width,up),q=new Vector3f(center).fma((float)Math.cos(b)*width,side).fma((float)Math.sin(b)*width,up);int c=0xFF000000|mix(primary,secondary,i/4f);mesh.triangle(tip,p,q,0xFF000000|secondary,c,c);mesh.triangle(root,q,p,0xFF000000|primary,c,c);}}
    private static Vector3f cloth(int style,int panel,float u,float v,float time,float movement,float length,MantleCollision collision,CosmeticWind.Frame wind){float center=style!=1?0:(panel-1)*.31f,width=style!=1?.43f:.135f;float x=center+u*width*(1+v*.28f);float y=-.09f-v*1.29f*length;if(style==0)y+=.075f*(float)Math.cos(u*Math.PI*3)*v*v*v*v;else if(style==1)y+=Math.abs(u)*.12f*v*v;else y+=.23f*Math.abs(u)*(float)Math.pow(v,8);float z=.205f+(.12f+movement*.24f)*v*v+.035f*(float)Math.sin(time*2.4+v*4.2+u*3+panel)*v;x+=.026f*(float)Math.sin(time*1.7+v*3.5)*v*v;z+=wind.back()*v*v+wind.lift()*v;x+=wind.side()*v*v;y+=wind.back()*.15f*v*v;Vector3f point=new Vector3f(x,y,z);return collision==null?point:collision.push(point);}
    private static int clothColor(int color,int trim,float u,float v,float time){float sheen=.72f+.14f*(float)Math.cos(u*9+v*2-time*.35);int base=mix(color,trim,.035f+.075f*(float)Math.pow(Math.abs(u),7));return shade(base,new Vector3f(u*.35f,.15f,1).normalize(),255,sheen);}
    private static void leaf(NativeMesh.Builder out,DoubleFunction<Vector3f> path,float width,int base,int tip,int alpha){int along=24,across=6;for(int i=0;i<along;i++)for(int j=0;j<across;j++){float t=i/(float)along,t2=(i+1)/(float)along,v=j*2f/across-1,v2=(j+1)*2f/across-1;out.coloredQuad(leafPoint(path,t,v,width),leafPoint(path,t,v2,width),leafPoint(path,t2,v2,width),leafPoint(path,t2,v,width),leafColor(base,tip,t,v,alpha),leafColor(base,tip,t,v2,alpha),leafColor(base,tip,t2,v2,alpha),leafColor(base,tip,t2,v,alpha));}}
    private static Vector3f leafPoint(DoubleFunction<Vector3f> path,float t,float v,float width){Vector3f p=path.apply((double)t),tangent=path.apply(Math.min(1,t+.005)).sub(path.apply(Math.max(0,t-.005)));Vector3f side=new Vector3f(-tangent.y,tangent.x,0);if(side.lengthSquared()<1e-7)side.set(1,0,0);else side.normalize();float envelope=(float)Math.pow(Math.max(0,Math.sin(t*Math.PI)),.72);return p.fma(v*width*envelope,side).add(0,0,.035f*(1-v*v)*envelope);}
    private static int leafColor(int base,int tip,float t,float v,int alpha){return shade(mix(base,tip,t*.65f),new Vector3f(v*.65f,.12f,1).normalize(),alpha);}
    private static void taperedTube(NativeMesh.Builder out,DoubleFunction<Vector3f> path,float radius,int base,int tip,int along,int around){tubeMesh(out,path,t->radius*(float)Math.pow(1-t,.72),base,tip,along,around,false);}
    private static void tube(NativeMesh.Builder out,DoubleFunction<Vector3f> path,float radius,int base,int tip,int along,int around,boolean light){tubeMesh(out,path,t->radius,base,tip,along,around,light);}
    private static void tubeMesh(NativeMesh.Builder out,DoubleFunction<Vector3f> path,java.util.function.DoubleUnaryOperator radius,int base,int tip,int along,int around,boolean light){
        for(int i=0;i<along;i++)for(int j=0;j<around;j++){float t=i/(float)along,t2=(i+1)/(float)along;double a=j*Math.PI*2/around,b=(j+1)*Math.PI*2/around;Vector3f[] p=new Vector3f[4],n=new Vector3f[4];float[] ts={t,t,t2,t2};double[] as={a,b,b,a};int[] colors=new int[4];for(int k=0;k<4;k++){Vector3f tangent=path.apply(Math.min(1,ts[k]+.003)).sub(path.apply(Math.max(0,ts[k]-.003))).normalize();Vector3f axis=Math.abs(tangent.y)<.9?new Vector3f(0,1,0):new Vector3f(1,0,0),side=new Vector3f(tangent).cross(axis).normalize(),up=new Vector3f(tangent).cross(side).normalize();n[k]=side.mul((float)Math.cos(as[k])).fma((float)Math.sin(as[k]),up);p[k]=path.apply((double)ts[k]).fma((float)radius.applyAsDouble(ts[k]),n[k]);int rgb=mix(base,tip,ts[k]);colors[k]=light?0xB8000000|rgb:shade(rgb,n[k],255);}out.coloredQuad(p[0],p[1],p[2],p[3],colors[0],colors[1],colors[2],colors[3]);}
    }
    private static void collar(NativeMesh.Builder out,Vector3f center,Vector3f tangent,float radius,float thickness,int color){Vector3f side=new Vector3f(tangent).cross(new Vector3f(1,0,0)).normalize(),up=new Vector3f(tangent).cross(side).normalize();tube(out,t->new Vector3f(center).fma((float)Math.cos(t*Math.PI*2)*radius,side).fma((float)Math.sin(t*Math.PI*2)*radius,up),thickness,color,color,32,6,false);}
    private static void ring(NativeMesh.Builder out,Vector3f center,float radius,float thickness,int color,int steps,int sides,float tilt){tube(out,t->new Vector3f(center).add((float)Math.cos(t*Math.PI*2)*radius,(float)Math.sin(t*Math.PI*2)*radius*tilt,(float)Math.sin(t*Math.PI*2)*radius),thickness,color,color,steps,sides,false);}
    public static void ellipsoid(NativeMesh.Builder out,Vector3f center,Vector3f size,int color,int rows,int columns){for(int i=0;i<rows;i++)for(int j=0;j<columns;j++){Vector3f[] p=new Vector3f[4];int[] colors=new int[4];double[] as={j*Math.PI*2/columns,(j+1)*Math.PI*2/columns,(j+1)*Math.PI*2/columns,j*Math.PI*2/columns},bs={i*Math.PI/rows,i*Math.PI/rows,(i+1)*Math.PI/rows,(i+1)*Math.PI/rows};for(int k=0;k<4;k++){Vector3f n=new Vector3f((float)(Math.cos(as[k])*Math.sin(bs[k])),(float)Math.cos(bs[k]),(float)(Math.sin(as[k])*Math.sin(bs[k])));p[k]=new Vector3f(n).mul(size).add(center);colors[k]=shade(color,n,255);}out.coloredQuad(p[0],p[1],p[2],p[3],colors[0],colors[1],colors[2],colors[3]);}}
    private static Vector3f bezier(Vector3f a,Vector3f b,Vector3f c,Vector3f d,float t){float q=1-t;return new Vector3f(a).mul(q*q*q).fma(3*q*q*t,b).fma(3*q*t*t,c).fma(t*t*t,d);}
    public static int mix(int a,int b,float t){t=Math.clamp(t,0,1);int result=0;for(int s:new int[]{16,8,0})result|=Math.round(((a>>s)&255)*(1-t)+((b>>s)&255)*t)<<s;return result;}
    private static int shade(int rgb,Vector3f normal,int alpha){return shade(rgb,normal,alpha,1);}
    private static int shade(int rgb,Vector3f normal,int alpha,float extra){float diffuse=.48f+.52f*Math.max(0,normal.dot(new Vector3f(-.35f,.65f,1).normalize())),spec=(float)Math.pow(Math.max(0,normal.dot(new Vector3f(.2f,.35f,1).normalize())),26)*.28f;int out=alpha<<24;for(int s:new int[]{16,8,0})out|=Math.clamp(Math.round((((rgb>>s)&255)*diffuse+255*spec)*extra),0,255)<<s;return out;}
    public static Model empty(){return model();}
    private CosmeticModels(){}
}
