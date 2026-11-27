package dev.freevisuals.client.render;

import com.mojang.blaze3d.opengl.GlTexture;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.effects.ModelImpact;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static org.lwjgl.opengl.GL33.*;

/** Real player skin on six articulated 3D cuboids, in a transparent depth target. */
public final class MiniModel {
    private static final NativeMesh mesh=new NativeMesh();
    private static final NativeMesh.Builder body=new NativeMesh.Builder(),marker=new NativeMesh.Builder();
    private static int framebuffer,texture,depth;
    private static long lastFrame;
    private static float phase,speed,yaw,headYaw,headPitch;
    private static java.util.UUID playerId;
    public static final float WIDTH=142,HEIGHT=228;
    public static void draw(GlassRenderer r,float x,float y){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;if(s.enabled("modelBackground"))r.panel(x,y,WIDTH,HEIGHT,22,0);if(s.enabled("modelTitle"))r.text("MINI MODEL",x+13,y+11,9,0xFF000000|s.accent());
        if(c.player==null){if(s.enabled("modelCaption"))r.centeredText("Войди в мир",x+10,y+73,WIDTH-20,70,11,0xFFDDC7EF);return;}
        int skin;if(c.getTextureManager().getTexture(c.player.getSkin().body().texturePath()).getTexture() instanceof GlTexture tex)skin=tex.glId();else return;
        var impact=ModelImpact.current();float hit=impact==null?0:1-Math.clamp((System.nanoTime()-impact.born())/(float)(s.value("modelHitDuration")*1_000_000),0,1);if(!s.enabled("modelShowHit"))hit=0;
        boolean slim=c.player.getSkin().model()==PlayerModelType.SLIM;
        long now=System.nanoTime();float dt=lastFrame==0?0:Math.min(.05f,(now-lastFrame)/1e9f);lastFrame=now;
        if(!c.player.getUUID().equals(playerId)){playerId=c.player.getUUID();phase=speed=headYaw=headPitch=0;yaw=(float)s.value("modelYaw");}
        float partial=c.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float bodyYaw=net.minecraft.util.Mth.rotLerp(partial,c.player.yBodyRotO,c.player.yBodyRot);
        float lookYaw=net.minecraft.util.Mth.rotLerp(partial,c.player.yRotO,c.player.getYRot());
        speed=Motion.approach(speed,(float)c.player.getDeltaMovement().horizontalDistance(),13,dt);phase+=dt*(6+Math.min(8,speed*25));
        float swing=(float)Math.sin(phase)*Math.min(28,speed*115);
        yaw=Motion.angle(yaw,(float)s.value("modelYaw"),12,dt);headYaw=Motion.angle(headYaw,Math.clamp(net.minecraft.util.Mth.wrapDegrees(lookYaw-bodyYaw),-55,55),14,dt);headPitch=Motion.approach(headPitch,Math.clamp(net.minecraft.util.Mth.lerp(partial,c.player.xRotO,c.player.getXRot()),-45,45),14,dt);
        Matrix4f head=new Matrix4f().translate(0,24,0).rotateY((float)Math.toRadians(-headYaw)).rotateX((float)Math.toRadians(headPitch)).translate(0,-24,0);
        try(var state=new GlassRenderer.State()){
            initialize();glBindFramebuffer(GL_FRAMEBUFFER,framebuffer);glViewport(0,0,256,384);glDisable(GL_SCISSOR_TEST);glDisable(GL_FRAMEBUFFER_SRGB);glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);glColorMask(true,true,true,true);glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,0});glClearBufferfv(GL_DEPTH,0,new float[]{1});
            Matrix4f projection=new Matrix4f().ortho(-13,13,35,-3,-100,100).rotateY((float)Math.toRadians(yaw));body.clear();
            int tint=s.integer("modelHitColor");
            cube(body,head,-4,24,-4,8,8,8,0,0,shade(impact,ModelImpact.Part.HEAD,hit,tint));
            cube(body,new Matrix4f(),-4,12,-2,8,12,4,16,16,shade(impact,ModelImpact.Part.BODY,hit,tint));
            float arm=slim?3:4;
            cube(body,new Matrix4f().translate(-6,24,0).rotateX((float)Math.toRadians(swing)),-arm/2,-12,-2,arm,12,4,40,16,shade(impact,ModelImpact.Part.RIGHT_ARM,hit,tint));
            cube(body,new Matrix4f().translate(6,24,0).rotateX((float)Math.toRadians(-swing)),-arm/2,-12,-2,arm,12,4,32,48,shade(impact,ModelImpact.Part.LEFT_ARM,hit,tint));
            cube(body,new Matrix4f().translate(-2,12,0).rotateX((float)Math.toRadians(-swing)),-2,-12,-2,4,12,4,0,16,shade(impact,ModelImpact.Part.RIGHT_LEG,hit,tint));
            cube(body,new Matrix4f().translate(2,12,0).rotateX((float)Math.toRadians(swing)),-2,-12,-2,4,12,4,16,48,shade(impact,ModelImpact.Part.LEFT_LEG,hit,tint));
            expandedCube(body,head,-4,24,-4,8,8,8,32,0,.25f,shade(impact,ModelImpact.Part.HEAD,hit,tint));
            expandedCube(body,new Matrix4f(),-4,12,-2,8,12,4,16,32,.2f,shade(impact,ModelImpact.Part.BODY,hit,tint));
            expandedCube(body,new Matrix4f().translate(-6,24,0).rotateX((float)Math.toRadians(swing)),-arm/2,-12,-2,arm,12,4,40,32,.2f,shade(impact,ModelImpact.Part.RIGHT_ARM,hit,tint));
            expandedCube(body,new Matrix4f().translate(6,24,0).rotateX((float)Math.toRadians(-swing)),-arm/2,-12,-2,arm,12,4,48,48,.2f,shade(impact,ModelImpact.Part.LEFT_ARM,hit,tint));
            expandedCube(body,new Matrix4f().translate(-2,12,0).rotateX((float)Math.toRadians(-swing)),-2,-12,-2,4,12,4,0,32,.2f,shade(impact,ModelImpact.Part.RIGHT_LEG,hit,tint));
            expandedCube(body,new Matrix4f().translate(2,12,0).rotateX((float)Math.toRadians(swing)),-2,-12,-2,4,12,4,0,48,.2f,shade(impact,ModelImpact.Part.LEFT_LEG,hit,tint));
            mesh.draw(body,projection,skin);
            if(hit>0&&impact!=null&&s.enabled("modelHitMarker")){marker.clear();Vector3f center=new Vector3f(impact.x(),impact.y(),impact.z());if(impact.part()==ModelImpact.Part.HEAD)head.transformPosition(center);float size=.25f;int color=((int)(hit*255)<<24)|tint;marker.quad(new Vector3f(center).add(-size,-size,0),new Vector3f(center).add(size,-size,0),new Vector3f(center).add(size,size,0),new Vector3f(center).add(-size,size,0),color);glDisable(GL_DEPTH_TEST);mesh.draw(marker,projection,0);}
        }
        // The target uses a top-left projection so its texture has the same UV convention as GUI images.
        r.imageTexture(texture,x+10,y+28,WIDTH-20,178,0);
        if(s.enabled("modelCaption"))r.centeredText(r.fit(dev.freevisuals.client.StreamerMode.displayName(c.player.getName().getString()),WIDTH-20,9),x+10,y+206,WIDTH-20,12,9,0xDDDDC6ED);
        if(s.enabled("modelPartCaption")&&hit>0&&impact!=null)r.centeredText(r.fit(impact.part().title,WIDTH-20,8),x+10,y+(s.enabled("modelCaption")?219:207),WIDTH-20,10,8,0xFF000000|s.integer("modelHitColor"));
    }
    private static int shade(ModelImpact.Impact impact,ModelImpact.Part part,float fade,int rgb){if(impact==null||impact.part()!=part||fade<=0)return 0xFFFFFFFF;int color=0xFF000000;float t=.75f*fade;for(int shift:new int[]{16,8,0})color|=(int)(255*(1-t)+((rgb>>shift)&255)*t)<<shift;return color;}
    private static void initialize(){if(framebuffer!=0)return;framebuffer=glGenFramebuffers();glBindFramebuffer(GL_FRAMEBUFFER,framebuffer);texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,256,384,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);depth=glGenTextures();glBindTexture(GL_TEXTURE_2D,depth);glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT32F,256,384,0,GL_DEPTH_COMPONENT,GL_FLOAT,0L);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,texture,0);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);glDrawBuffer(GL_COLOR_ATTACHMENT0);if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Mini model target incomplete");}
    public static void cube(NativeMesh.Builder out,Matrix4f transform,float x,float y,float z,float w,float h,float d,int u,int v,int color){
        Vector3f a=p(transform,x,y,z),b=p(transform,x+w,y,z),c=p(transform,x+w,y+h,z),dd=p(transform,x,y+h,z),e=p(transform,x,y,z+d),f=p(transform,x+w,y,z+d),g=p(transform,x+w,y+h,z+d),hh=p(transform,x,y+h,z+d);
        face(out,e,f,g,hh,u+d,v+d,w,h,color,1);face(out,b,a,dd,c,u+d+w+d,v+d,w,h,color,.72f);face(out,a,e,hh,dd,u,v+d,d,h,color,.8f);face(out,f,b,c,g,u+d+w,v+d,d,h,color,.88f);face(out,hh,g,c,dd,u+d,v,w,d,color,1);face(out,a,b,f,e,u+d+w,v,w,d,color,.65f);
    }
    private static Vector3f p(Matrix4f m,float x,float y,float z){return m.transformPosition(new Vector3f(x,y,z));}
    private static void expandedCube(NativeMesh.Builder out,Matrix4f transform,float x,float y,float z,float w,float h,float d,int u,int v,float inflate,int color){float cx=x+w/2,cy=y+h/2,cz=z+d/2;cube(out,new Matrix4f(transform).translate(cx,cy,cz).scale(1+2*inflate/w,1+2*inflate/h,1+2*inflate/d).translate(-cx,-cy,-cz),x,y,z,w,h,d,u,v,color);}
    private static void face(NativeMesh.Builder out,Vector3f a,Vector3f b,Vector3f c,Vector3f d,float u,float v,float w,float h,int color,float light){int shaded=color&0xFF000000;for(int shift:new int[]{16,8,0})shaded|=(int)(((color>>shift)&255)*light)<<shift;out.quad(a,b,c,d,u/64,v/64,(u+w)/64,(v+h)/64,shaded);}
    private MiniModel(){}
}
