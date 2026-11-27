package dev.freevisuals.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.*;

/** Clips real GUI quads into shards, retaining every attribute required by their original pipeline. */
public final class HudGuiElement implements GuiElementRenderState {
    private final GuiElementRenderState source;private final ScreenRectangle box;
    private final float alpha,t;private final boolean closing;
    public HudGuiElement(GuiElementRenderState source,ScreenRectangle bounds,HudVisibility motion,long now){this.source=source;box=bounds;alpha=motion.alpha(now);t=motion.progress(now);closing=motion.closing();}
    public RenderPipeline pipeline(){return source.pipeline();}
    public TextureSetup textureSetup(){return source.textureSetup();}
    public ScreenRectangle bounds(){return source.bounds();}
    public ScreenRectangle scissorArea(){return alpha>=.999f&&!closing?source.scissorArea():null;}
    @Override public void buildVertices(VertexConsumer output){
        if(alpha>=.999f&&!closing){source.buildVertices(output);return;}
        var collector=new Collector();source.buildVertices(collector);collector.finish();
        boolean premult=pipeline()!=null&&pipeline()==RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
        for(var quad:collector.quads){
            List<V> polygon=quad;var clip=source.scissorArea();
            if(clip!=null){polygon=clip(polygon,clip.left(),clip.top(),clip.right(),clip.top(),1);polygon=clip(polygon,clip.right(),clip.top(),clip.right(),clip.bottom(),1);polygon=clip(polygon,clip.right(),clip.bottom(),clip.left(),clip.bottom(),1);polygon=clip(polygon,clip.left(),clip.bottom(),clip.left(),clip.top(),1);}
            if(polygon.size()<3)continue;
            if(!closing){emit(output,polygon,0,0,0,premult);continue;}
            for(int row=0;row<3;row++)for(int col=0;col<6;col++)for(int half=0;half<2;half++){
                float ax=box.left()+col*box.width()/6f,ay=box.top()+row*box.height()/3f,bx=ax+box.width()/6f,by=ay+box.height()/3f;
                float cx=half==0?bx:ax,cy=half==0?ay:by,sign=half==0?-1:1;
                var shard=clip(polygon,ax,ay,bx,by,sign);shard=clip(shard,bx,by,cx,cy,sign);shard=clip(shard,cx,cy,ax,ay,sign);
                if(shard.size()<3)continue;
                float side=(col-2.5f)/2.5f,seed=(row*6+col)*2+half;
                float dx=side*t*(24+seed%7*5),dy=t*t*85-t*(15+seed%5*6),angle=side*t*(.25f+seed%4*.17f);
                emitShard(output,shard,(ax+bx+cx)/3,(ay+by+cy)/3,dx,dy,angle,premult);
            }
        }
    }
    private void emit(VertexConsumer out,List<V> polygon,float dx,float dy,float angle,boolean premult){emitShard(out,polygon,box.left()+box.width()/2f,box.top()+box.height()/2f,dx,dy,angle,premult);}
    private void emitShard(VertexConsumer out,List<V> polygon,float cx,float cy,float dx,float dy,float angle,boolean premult){for(int i=1;i+1<polygon.size();i++){vertex(out,polygon.getFirst(),cx,cy,dx,dy,angle,premult);vertex(out,polygon.get(i),cx,cy,dx,dy,angle,premult);vertex(out,polygon.get(i+1),cx,cy,dx,dy,angle,premult);vertex(out,polygon.get(i+1),cx,cy,dx,dy,angle,premult);}}
    private void vertex(VertexConsumer out,V v,float cx,float cy,float dx,float dy,float angle,boolean premult){
        float x=v.x,y=v.y;if(closing){float a=x-cx,b=y-cy,c=(float)Math.cos(angle),s=(float)Math.sin(angle);x=cx+a*c-b*s+dx;y=cy+a*s+b*c+dy;}else{float scale=.96f+.04f*alpha;x=cx+(x-cx)*scale;y=cy+(y-cy)*scale+(1-alpha)*8;}
        // Text uses UV2 even in the GUI. Omitting it crashes BufferBuilder on the next vertex.
        // Setters for attributes absent from a pipeline's format are native no-ops.
        float rgb=premult?alpha:1;out.addVertex(x,y,v.z).setUv(v.u,v.v)
            .setColor(Math.round(v.r*rgb),Math.round(v.g*rgb),Math.round(v.b*rgb),Math.round(v.a*alpha))
            .setUv1(v.overlayU,v.overlayV).setUv2(v.lightU,v.lightV)
            .setNormal(v.nx,v.ny,v.nz).setLineWidth(v.width);
    }
    private record V(float x,float y,float z,float u,float v,float r,float g,float b,float a,
                     int overlayU,int overlayV,int lightU,int lightV,float nx,float ny,float nz,float width){
        V mix(V q,float t){return new V(x+(q.x-x)*t,y+(q.y-y)*t,z+(q.z-z)*t,u+(q.u-u)*t,v+(q.v-v)*t,
            r+(q.r-r)*t,g+(q.g-g)*t,b+(q.b-b)*t,a+(q.a-a)*t,
            Math.round(overlayU+(q.overlayU-overlayU)*t),Math.round(overlayV+(q.overlayV-overlayV)*t),
            Math.round(lightU+(q.lightU-lightU)*t),Math.round(lightV+(q.lightV-lightV)*t),
            nx+(q.nx-nx)*t,ny+(q.ny-ny)*t,nz+(q.nz-nz)*t,width+(q.width-width)*t);}
    }
    private static List<V> clip(List<V> input,float ax,float ay,float bx,float by,float sign){
        if(input.isEmpty())return input;List<V> out=new ArrayList<>();V previous=input.getLast();float pd=((bx-ax)*(previous.y-ay)-(by-ay)*(previous.x-ax))*sign;
        for(V v:input){float d=((bx-ax)*(v.y-ay)-(by-ay)*(v.x-ax))*sign;if((d>=0)!=(pd>=0))out.add(previous.mix(v,pd/(pd-d)));if(d>=0)out.add(v);previous=v;pd=d;}return out;
    }
    private static final class Collector implements VertexConsumer {
        final List<List<V>> quads=new ArrayList<>();private final List<V> quad=new ArrayList<>(4);
        private float x,y,z,u,v,nx,ny,nz=1,width=1;
        private int r=255,g=255,b=255,a=255,overlayU,overlayV,lightU,lightV;private boolean pending;
        void finish(){if(pending){quad.add(new V(x,y,z,u,v,r,g,b,a,overlayU,overlayV,lightU,lightV,nx,ny,nz,width));pending=false;if(quad.size()==4){quads.add(List.copyOf(quad));quad.clear();}}}
        public VertexConsumer addVertex(float x,float y,float z){finish();this.x=x;this.y=y;this.z=z;u=v=nx=ny=0;nz=width=1;overlayU=overlayV=lightU=lightV=0;r=g=b=a=255;pending=true;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){this.r=r;this.g=g;this.b=b;this.a=a;return this;}
        public VertexConsumer setColor(int c){return setColor((c>>16)&255,(c>>8)&255,c&255,c>>>24);}
        public VertexConsumer setUv(float u,float v){this.u=u;this.v=v;return this;}
        public VertexConsumer setUv1(int x,int y){overlayU=x;overlayV=y;return this;}
        public VertexConsumer setUv2(int x,int y){lightU=x;lightV=y;return this;}
        public VertexConsumer setNormal(float x,float y,float z){nx=x;ny=y;nz=z;return this;}
        public VertexConsumer setLineWidth(float width){this.width=width;return this;}
    }
}
