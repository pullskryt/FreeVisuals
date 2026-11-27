package dev.freevisuals.client.render;

import org.joml.Vector3f;

/** Bounded camera-relative 3D geometry; no scene access or through-wall pass. */
public final class TargetEspGeometry {
    public record Parameters(int style,int crystals,int color,float size,float opacity,float speed,int threads) {}
    private static int tint(int rgb,float alpha){return (Math.clamp(Math.round(alpha*255),0,255)<<24)|(rgb&0xFFFFFF);}
    private static Vector3f point(Vector3f center,double a,float radius,float vertical){return new Vector3f(center).add((float)Math.cos(a)*radius,vertical,(float)Math.sin(a)*radius);}
    public static void build(NativeMesh.Builder glow,NativeMesh.Builder core,Vector3f center,Vector3f right,Vector3f up,Vector3f away,float width,float height,double seconds,Parameters p){
        float size=Math.clamp(p.size(),.4f,2.2f),alpha=Math.clamp(p.opacity(),0,1);
        double time=seconds*Math.clamp(p.speed(),.1f,3);
        float radius=Math.max(.38f,width*.85f)*size,half=height*.55f*size;
        if(p.style()==0){
            int count=Math.clamp(p.threads(),8,32);
            for(int strand=0;strand<count;strand++){
                double phase=strand*2.3999632297,timeShift=time*(strand%2==0?.44:-.34);
                for(int k=0;k<22;k++){
                    double u=k/22.0,v=(k+1)/22.0;
                    double a=phase+timeShift+u*2.6,b=phase+timeShift+v*2.6;
                    float y0=(float)Math.sin(u*Math.PI*2+phase)*half,y1=(float)Math.sin(v*Math.PI*2+phase)*half;
                    float r0=radius*(.65f+.35f*(float)Math.cos(y0/half*1.1)),r1=radius*(.65f+.35f*(float)Math.cos(y1/half*1.1));
                    Vector3f from=point(center,a,r0,y0),to=point(center,b,r1,y1);
                    float fade=(float)Math.sin(Math.PI*u)*(.35f+.65f*(float)Math.pow(.5+.5*Math.sin(time+phase+u*4),2));
                    glow.line(from,to,.022f*size,tint(p.color(),alpha*fade*.07f));
                    glow.line(from,to,.0055f*size,tint(p.color(),alpha*fade*.56f));
                }
            }
        }else if(p.style()==1){
            int count=p.crystals()==0?6:16;float jewel=(p.crystals()==0?.18f:.075f)*size;
            for(int i=0;i<count;i++){
                double a=time*.65+i*Math.PI*2/count;
                Vector3f pos=point(center,a,radius*1.2f,(float)Math.sin(a*1.7+i)*half*.82f);
                diamond(glow,pos,jewel,(float)(time*1.4+i),p.color(),alpha);
            }
        }else{
            // The disc is placed behind the model; scene depth lets the player occlude it.
            Vector3f behind=new Vector3f(center).fma(width*.75f+.16f,away);
            float r=Math.max(radius*1.25f,half*.9f);
            for(int i=0;i<96;i++){
                double a=i*Math.PI*2/96,b=(i+1)*Math.PI*2/96;
                Vector3f edgeA=new Vector3f(behind).fma((float)Math.cos(a)*r*.84f,right).fma((float)Math.sin(a)*r*.84f,up);
                Vector3f edgeB=new Vector3f(behind).fma((float)Math.cos(b)*r*.84f,right).fma((float)Math.sin(b)*r*.84f,up);
                core.triangle(behind,edgeA,edgeB,tint(0x030208,alpha*.98f),tint(0x030208,alpha*.98f),tint(0x030208,alpha*.98f));
            }
            for(int band=0;band<4;band++)for(int i=0;i<96;i++){
                double a=i*Math.PI*2/96,b=(i+1)*Math.PI*2/96;
                float rad=r*(.87f+band*.028f),flicker=(float)(.55+.45*Math.sin(a*3-time*1.5+band));
                Vector3f a0=new Vector3f(behind).fma((float)Math.cos(a)*rad,right).fma((float)Math.sin(a)*rad,up),b0=new Vector3f(behind).fma((float)Math.cos(b)*rad,right).fma((float)Math.sin(b)*rad,up);
                glow.line(a0,b0,band==0?.021f*size:.014f*size,tint(band==0?0xE4CEFF:p.color(),alpha*flicker*(band==0?.8f:.26f)));
            }
            Vector3f tiltedUp=new Vector3f(up).mul(.24f).fma(.65f,away);
            for(int band=0;band<3;band++)for(int i=0;i<112;i++){
                double a=i*Math.PI*2/112+time*(band%2==0?.7:-.5),b=a+Math.PI*2/112;
                float rad=r*(1.28f+band*.07f),arc=(float)(.2+.8*Math.pow(.5+.5*Math.sin(a*4-time),2));
                Vector3f a0=new Vector3f(behind).fma((float)Math.cos(a)*rad,right).fma((float)Math.sin(a)*rad,tiltedUp),b0=new Vector3f(behind).fma((float)Math.cos(b)*rad,right).fma((float)Math.sin(b)*rad,tiltedUp);
                glow.line(a0,b0,.015f*size,tint(p.color(),alpha*arc*(band==0?.65f:.25f)));
            }
        }
    }
    private static void diamond(NativeMesh.Builder mesh,Vector3f center,float size,float spin,int rgb,float alpha){
        Vector3f top=new Vector3f(center).add(0,size*1.5f,0),bottom=new Vector3f(center).add(0,-size*1.5f,0);
        Vector3f[] rim=new Vector3f[4];for(int i=0;i<4;i++)rim[i]=point(center,spin+i*Math.PI/2,size,0);
        for(int i=0;i<4;i++){
            Vector3f a=rim[i],b=rim[(i+1)%4];int shade=tint(rgb,alpha*(i%2==0?.55f:.85f));
            mesh.triangle(top,a,b,tint(0xF2E5FF,alpha*.8f),shade,shade);
            mesh.triangle(bottom,b,a,tint(rgb,alpha*.35f),shade,shade);
            for(Vector3f tip:new Vector3f[]{top,bottom}){mesh.line(tip,a,.026f,tint(rgb,alpha*.12f));mesh.line(tip,a,.005f,tint(0xF2DDFF,alpha*.9f));}
        }
    }
    private TargetEspGeometry(){}
}
