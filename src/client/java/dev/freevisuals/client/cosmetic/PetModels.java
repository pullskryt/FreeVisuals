package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.render.NativeMesh;
import org.joml.Vector3f;

/** Original rounded cube companions. Front faces -Z; no vanilla head textures or models. */
public final class PetModels {
    public record Model(NativeMesh.Builder body,NativeMesh.Builder face,NativeMesh.Builder ears,NativeMesh.Builder tail){
        public Model(NativeMesh.Builder body,NativeMesh.Builder face){this(body,face,new NativeMesh.Builder(),new NativeMesh.Builder());}
    }
    public static Model make(int type,int color,int accent,int expression){
        if(type>=3&&type<=5)return animal(type,color,accent,expression);
        var body=new NativeMesh.Builder();var face=new NativeMesh.Builder();
        if(type==2){
            int ivory=CosmeticModels.mix(0xFAF5FF,color,.12f);
            rounded(body,new Vector3f(0,.035f,0),new Vector3f(.225f,.205f,.205f),.085f,ivory,true);
            for(int sign:new int[]{-1,1}){rounded(body,new Vector3f(sign*.235f,-.01f,0),new Vector3f(.065f,.055f,.09f),.035f,ivory);
                if(expression==1)stroke(face,sign*.082f-.026f,.052f,sign*.082f+.026f,.052f,.011f,0x40314F);
                else{rounded(face,new Vector3f(sign*.082f,.055f,-.208f),new Vector3f(.028f,.042f,.012f),.015f,0x33283E);rounded(face,new Vector3f(sign*.082f-.009f,.068f,-.223f),new Vector3f(.008f,.012f,.003f),.004f,0xFFFFFF);}
                rounded(face,new Vector3f(sign*.142f,-.025f,-.201f),new Vector3f(.026f,.012f,.004f),.008f,CosmeticModels.mix(accent,0xF9B7D0,.5f));}
            stroke(face,-.027f,-.033f,0,-.052f,.008f,0x40314F);stroke(face,0,-.052f,.027f,-.033f,.008f,0x40314F);return new Model(body,face);
        }
        rounded(body,new Vector3f(),new Vector3f(.225f),.065f,color);
        if(type==0){
            for(int sign:new int[]{-1,1}){
                ear(body,sign,color);triangle(body,new Vector3f(sign*.095f,.227f,-.107f),new Vector3f(sign*.178f,.335f,-.062f),new Vector3f(sign*.205f,.225f,-.078f),0xEFB3CB);
                rounded(body,new Vector3f(sign*.137f,-.215f,-.09f),new Vector3f(.067f,.035f,.07f),.025f,color);
                if(expression==1)stroke(face,sign*.085f-.026f,.029f,sign*.085f+.026f,.029f,.012f,accent);
                else{
                    rounded(face,new Vector3f(sign*.087f,.036f,-.226f),new Vector3f(.027f,.037f,.009f),.012f,0x1B1728);
                    rounded(face,new Vector3f(sign*.087f-.007f,.046f,-.238f),new Vector3f(.009f,.012f,.003f),.004f,0xF8F0FF);
                }
                stroke(face,sign*.09f,-.045f,sign*.17f,-.034f,.005f,0xEBDDF1);stroke(face,sign*.1f,-.065f,sign*.175f,-.077f,.005f,0xEBDDF1);
            }
            triangle(face,new Vector3f(-.017f,-.027f,-.24f),new Vector3f(.017f,-.027f,-.24f),new Vector3f(0,-.046f,-.24f),0xE9A5C5);
            stroke(face,0,-.047f,-.018f,-.065f,.006f,0x4C354F);stroke(face,0,-.047f,.018f,-.065f,.006f,0x4C354F);
            for(int i=0;i<7;i++){float t=i/6f;CosmeticModels.ellipsoid(body,new Vector3f(.14f+.14f*(float)Math.sin(t*2.7f),-.08f+t*.25f,.23f+t*.18f),new Vector3f(.032f),i==6?accent:color,8,10);}
        }else{
            rounded(body,new Vector3f(0,0,-.221f),new Vector3f(.19f,.14f,.018f),.04f,0x141420);
            for(int sign:new int[]{-1,1}){
                rounded(body,new Vector3f(sign*.237f,0,0),new Vector3f(.027f,.082f,.09f),.02f,0x322C49);
                rounded(body,new Vector3f(sign*.264f,0,-.015f),new Vector3f(.005f,.039f,.042f),.004f,accent);
            }
            rounded(body,new Vector3f(0,.275f,0),new Vector3f(.012f,.065f,.012f),.01f,0x645C79);
            CosmeticModels.ellipsoid(body,new Vector3f(0,.34f,0),new Vector3f(.035f),accent,12,16);
            robotFace(face,expression,accent);
        }
        return new Model(body,face);
    }
    /** New IDs are appended, preserving the existing cat/robot/ghost presets. */
    private static Model animal(int type,int color,int accent,int expression){
        var body=new NativeMesh.Builder();var face=new NativeMesh.Builder();var ears=new NativeMesh.Builder();var tail=new NativeMesh.Builder();
        int cream=CosmeticModels.mix(color,0xFFF0D7,.72f),pink=CosmeticModels.mix(accent,0xF5A5BE,.7f),dark=0x302536;
        if(type==3){
            rounded(body,new Vector3f(0,-.045f,.035f),new Vector3f(.18f,.18f,.17f),.085f,color);
            rounded(body,new Vector3f(0,.085f,-.045f),new Vector3f(.205f,.18f,.18f),.08f,color);
            for(int side:new int[]{-1,1}){
                float height=side<0?.225f:.185f,center=side<0?.425f:.385f;
                rounded(ears,new Vector3f(side*.115f,center,-.015f),new Vector3f(.057f,height,.05f),.045f,color);
                rounded(ears,new Vector3f(side*.115f,center,-.064f),new Vector3f(.026f,height-.045f,.009f),.008f,pink);
                rounded(body,new Vector3f(side*.132f,-.218f,-.085f),new Vector3f(.078f,.032f,.09f),.027f,cream);
                rounded(face,new Vector3f(side*.124f,-.001f,-.221f),new Vector3f(.032f,.015f,.009f),.008f,pink);
                eye(face,side*.078f,.081f,-.227f,expression,accent);
                rounded(face,new Vector3f(side*.016f,-.071f,-.241f),new Vector3f(.013f,.024f,.008f),.005f,0xFFFDF6);
            }
            rounded(face,new Vector3f(0,.007f,-.237f),new Vector3f(.023f,.015f,.014f),.009f,pink);
            rounded(face,new Vector3f(0,-.035f,-.232f),new Vector3f(.026f,.008f,.009f),.006f,dark);
            CosmeticModels.ellipsoid(tail,new Vector3f(0,-.08f,.245f),new Vector3f(.083f),cream,10,14);
        }else if(type==4){
            int quill=CosmeticModels.mix(color,0x3F304D,.55f);
            rounded(body,new Vector3f(0,-.023f,.035f),new Vector3f(.225f,.185f,.225f),.12f,quill);
            rounded(body,new Vector3f(0,-.027f,-.15f),new Vector3f(.174f,.145f,.12f),.095f,cream);
            for(int row=0;row<6;row++){
                float latitude=-.23f+row*.29f;int count=18-row;
                for(int i=0;i<count;i++){
                    float angle=(float)(i*Math.PI*2/count+row*.27);var normal=new Vector3f((float)Math.cos(angle)*(float)Math.cos(latitude),(float)Math.sin(latitude),(float)Math.sin(angle)*(float)Math.cos(latitude));
                    if(normal.z<-.4f)continue;
                    var base=new Vector3f(normal.x*.225f,normal.y*.18f-.023f,normal.z*.235f+.035f);
                    spike(body,base,normal,.095f+(i%3)*.01f,.041f,i%4==0?CosmeticModels.mix(quill,accent,.4f):quill);
                }
            }
            for(int side:new int[]{-1,1}){
                rounded(body,new Vector3f(side*.143f,-.218f,-.035f),new Vector3f(.052f,.03f,.075f),.024f,cream);
                rounded(body,new Vector3f(side*.146f,.107f,-.11f),new Vector3f(.044f,.05f,.035f),.03f,cream);
                eye(face,side*.077f,.018f,-.269f,expression,accent);
                rounded(face,new Vector3f(side*.115f,-.057f,-.255f),new Vector3f(.022f,.012f,.008f),.007f,pink);
            }
            rounded(body,new Vector3f(0,-.063f,-.269f),new Vector3f(.071f,.043f,.05f),.035f,cream);
            rounded(face,new Vector3f(0,-.047f,-.321f),new Vector3f(.031f,.022f,.017f),.013f,dark);
        }else{
            int patch=CosmeticModels.mix(color,0x62402F,.6f);
            rounded(body,new Vector3f(0,-.035f,.055f),new Vector3f(.19f,.18f,.21f),.075f,color);
            rounded(body,new Vector3f(0,.084f,-.065f),new Vector3f(.214f,.18f,.18f),.075f,color);
            for(int side:new int[]{-1,1}){
                rounded(ears,new Vector3f(side*.221f,.035f,-.022f),new Vector3f(.065f,.165f,.071f),.055f,patch);
                rounded(body,new Vector3f(side*.13f,-.218f,-.079f),new Vector3f(.07f,.032f,.085f),.026f,cream);
                rounded(face,new Vector3f(side*.083f,.076f,-.242f),new Vector3f(.05f,.058f,.012f),.011f,side<0?patch:color);
                eye(face,side*.083f,.076f,-.258f,expression,accent);
            }
            rounded(body,new Vector3f(0,-.035f,-.25f),new Vector3f(.115f,.07f,.077f),.05f,cream);
            rounded(face,new Vector3f(0,-.007f,-.329f),new Vector3f(.043f,.026f,.018f),.014f,dark);
            rounded(face,new Vector3f(0,-.09f,-.318f),new Vector3f(.022f,.028f,.01f),.009f,pink);
            rounded(body,new Vector3f(0,-.101f,-.05f),new Vector3f(.193f,.02f,.193f),.018f,accent);
            CosmeticModels.ellipsoid(face,new Vector3f(0,-.125f,-.245f),new Vector3f(.025f,.03f,.008f),0xF7D58C,8,12);
            for(int i=0;i<5;i++)CosmeticModels.ellipsoid(tail,new Vector3f(0,-.015f+i*.042f,.23f+i*.027f),new Vector3f(.037f-i*.003f),i==4?cream:patch,8,10);
        }
        return new Model(body,face,ears,tail);
    }
    private static void eye(NativeMesh.Builder face,float x,float y,float z,int expression,int accent){
        if(expression==1){rounded(face,new Vector3f(x,y,z),new Vector3f(.026f,.006f,.009f),.004f,0x302536);return;}
        rounded(face,new Vector3f(x,y,z),new Vector3f(.026f,.034f,.009f),.008f,0x201A28);
        rounded(face,new Vector3f(x,y-.01f,z-.009f),new Vector3f(.017f,.012f,.004f),.003f,CosmeticModels.mix(accent,0x201A28,.45f));
        rounded(face,new Vector3f(x-.007f,y+.013f,z-.013f),new Vector3f(.008f,.01f,.003f),.002f,0xFFFDF6);
    }
    private static void spike(NativeMesh.Builder mesh,Vector3f base,Vector3f direction,float length,float width,int color){
        var tangent=new Vector3f(direction).cross(new Vector3f(0,0,1));if(tangent.lengthSquared()<.001f)tangent.set(1,0,0);tangent.normalize();var across=new Vector3f(direction).cross(tangent).normalize();var tip=new Vector3f(base).fma(length,direction);
        for(int i=0;i<5;i++){float a=(float)(i*Math.PI*2/5),b=(float)((i+1)*Math.PI*2/5);var p=new Vector3f(base).fma((float)Math.cos(a)*width,tangent).fma((float)Math.sin(a)*width,across);var q=new Vector3f(base).fma((float)Math.cos(b)*width,tangent).fma((float)Math.sin(b)*width,across);triangle(mesh,p,q,tip,CosmeticModels.mix(color,0xFFFFFF,i*.035f));}
    }
    public static float collisionHeight(int type){return type==3?.94f:.67f;}
    public static float collisionRadius(int type){return type>=3?.34f:.21f;}
    private static void robotFace(NativeMesh.Builder b,int expression,int color){
        if(expression==1){
            dot(b,-.115f,.039f,color);dot(b,-.115f,-.013f,color);
            three(b,-.054f,color);three(b,.054f,color);
        }else if(expression==0){
            chevron(b,-.105f,1,color);chevron(b,.105f,-1,color);
            stroke(b,-.022f,0,.022f,0,.009f,color);stroke(b,0,-.027f,0,.027f,.009f,color);stroke(b,-.018f,-.018f,.018f,.018f,.008f,color);stroke(b,-.018f,.018f,.018f,-.018f,.008f,color);
        }else if(expression==2){
            for(float x:new float[]{-.095f,.095f}){stroke(b,x-.027f,.014f,x,.047f,.009f,color);stroke(b,x,.047f,x+.027f,.014f,.009f,color);}
            stroke(b,-.023f,-.043f,.023f,-.043f,.008f,color);
        }else if(expression==3){chevron(b,-.105f,1,color);chevron(b,.105f,-1,color);stroke(b,-.026f,-.043f,.026f,-.043f,.008f,color);}
        else{for(float x:new float[]{-.095f,.095f}){stroke(b,x-.02f,-.005f,x-.02f,.039f,.009f,color);stroke(b,x+.02f,-.005f,x+.02f,.039f,.009f,color);stroke(b,x-.02f,.039f,x+.02f,.039f,.009f,color);stroke(b,x-.02f,-.005f,x+.02f,-.005f,.009f,color);}stroke(b,-.018f,-.048f,.018f,-.048f,.008f,color);}
    }
    private static void three(NativeMesh.Builder b,float x,int c){stroke(b,x-.028f,.052f,x+.017f,.052f,.009f,c);stroke(b,x+.017f,.052f,x+.031f,.024f,.009f,c);stroke(b,x+.031f,.024f,x-.008f,.003f,.009f,c);stroke(b,x-.008f,.003f,x+.031f,-.019f,.009f,c);stroke(b,x+.031f,-.019f,x+.017f,-.048f,.009f,c);stroke(b,x+.017f,-.048f,x-.028f,-.048f,.009f,c);}
    private static void chevron(NativeMesh.Builder b,float x,int direction,int c){stroke(b,x-direction*.023f,.04f,x+direction*.023f,0,.01f,c);stroke(b,x+direction*.023f,0,x-direction*.023f,-.04f,.01f,c);}
    private static void dot(NativeMesh.Builder b,float x,float y,int color){rounded(b,new Vector3f(-x,y,-.247f),new Vector3f(.009f,.009f,.002f),.003f,color);}
    private static void stroke(NativeMesh.Builder b,float x,float y,float x2,float y2,float width,int color){x=-x;x2=-x2;float dx=x2-x,dy=y2-y,len=(float)Math.hypot(dx,dy),sx=-dy/len*width/2,sy=dx/len*width/2;b.quad(new Vector3f(x+sx,y+sy,-.248f),new Vector3f(x2+sx,y2+sy,-.248f),new Vector3f(x2-sx,y2-sy,-.248f),new Vector3f(x-sx,y-sy,-.248f),0xFF000000|color);}
    private static void ear(NativeMesh.Builder b,int sign,int color){Vector3f a=new Vector3f(sign*.07f,.19f,-.13f),d=new Vector3f(sign*.215f,.19f,-.1f),tip=new Vector3f(sign*.18f,.355f,-.04f),back=new Vector3f(sign*.16f,.2f,.1f);triangle(b,a,d,tip,color);triangle(b,a,tip,back,color);triangle(b,d,back,tip,color);}
    private static void triangle(NativeMesh.Builder b,Vector3f a,Vector3f d,Vector3f c,int color){int tint=0xFF000000|color;b.triangle(a,d,c,tint,tint,tint);}
    static void rounded(NativeMesh.Builder b,Vector3f center,Vector3f half,float radius,int rgb){rounded(b,center,half,radius,rgb,false);}
    private static void rounded(NativeMesh.Builder b,Vector3f center,Vector3f half,float radius,int rgb,boolean ghost){
        int steps=6;for(int face=0;face<6;face++)for(int y=0;y<steps;y++)for(int x=0;x<steps;x++){
            Vector3f[] p=new Vector3f[4];int[] colors=new int[4];
            for(int i=0;i<4;i++){
                float u=-1+2f*(x+(i==1||i==2?1:0))/steps,v=-1+2f*(y+(i>=2?1:0))/steps;
                Vector3f point=switch(face){case 0->new Vector3f(-half.x,u*half.y,v*half.z);case 1->new Vector3f(half.x,u*half.y,v*half.z);case 2->new Vector3f(u*half.x,-half.y,v*half.z);case 3->new Vector3f(u*half.x,half.y,v*half.z);case 4->new Vector3f(u*half.x,v*half.y,-half.z);default->new Vector3f(u*half.x,v*half.y,half.z);};
                float r=Math.min(radius,Math.min(half.x,Math.min(half.y,half.z))*.95f);Vector3f inner=new Vector3f(Math.clamp(point.x,-half.x+r,half.x-r),Math.clamp(point.y,-half.y+r,half.y-r),Math.clamp(point.z,-half.z+r,half.z-r));
                Vector3f normal=new Vector3f(point).sub(inner).normalize();p[i]=inner.fma(r,normal).add(center);if(ghost&&p[i].y<-.07f){float weight=Math.clamp((-.07f-p[i].y)/.1f,0,1);p[i].y-=weight*(.075f+.025f*(float)Math.cos(Math.atan2(p[i].z,p[i].x)*8));}float shade=.76f+.22f*Math.max(0,normal.dot(new Vector3f(-.35f,.8f,-.5f).normalize()));colors[i]=0xFF000000|(Math.min(255,(int)(((rgb>>16)&255)*shade))<<16)|(Math.min(255,(int)(((rgb>>8)&255)*shade))<<8)|Math.min(255,(int)((rgb&255)*shade));
            }
            b.coloredQuad(p[0],p[1],p[2],p[3],colors[0],colors[1],colors[2],colors[3]);
        }
    }
    private PetModels(){}
}
