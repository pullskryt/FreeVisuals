package dev.freevisuals.client.effects;

import com.mojang.blaze3d.opengl.GlTexture;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import java.util.*;
import static org.lwjgl.opengl.GL33.*;

public final class WorldEffects {
    public enum Kind { HIT,KILL,JUMP,PARTICLE,TOTEM }
    public record Effect(Kind kind,Vec3 center,long born,double life,double size,int style,int seed){}
    private record Trail(Vec3 point,long born){}
    private static final List<Effect> effects=new ArrayList<>();
    private static final Deque<Trail> trail=new ArrayDeque<>();
    private static final Random random=new Random();
    private static final NativeMesh mesh=new NativeMesh();
    private static final NativeMesh.Builder geometry=new NativeMesh.Builder();
    private static Object level;private static boolean grounded;private static Vec3 lastPosition;private static double particleBudget;
    private static int fbo;
    private static final RenderPassGuard PET_PASS=new RenderPassGuard(error->FreeVisualsClient.LOG.error("Pet pass disabled after an error; other cosmetics remain active. Toggle the pet or Live Pet to retry.",error));
    private static boolean petMode;
    public static void reset(){KillOverlay.reset();DeathFragments.reset();effects.clear();trail.clear();lastPosition=null;grounded=false;particleBudget=0;CombatEffects.reset();WorldMusicText.reset();dev.freevisuals.client.cosmetic.Pets.reset();PET_PASS.reset();}
    public static void spawn(Kind kind,Vec3 position,double life,double size,int style){if(effects.size()>=192)effects.removeFirst();effects.add(new Effect(kind,position,System.nanoTime(),life,size,style,random.nextInt()));}
    public static void hit(Entity target){var s=FreeVisualsClient.CONFIG;if(s.enabled("hitEffects"))spawn(Kind.HIT,target.position().add(0,target.getBbHeight()*.56,0),s.value("hitEffectLife")/1000,s.value("hitEffectSize")/100,s.integer("hitEffectStyle"));}
    public static void kill(Entity target){var s=FreeVisualsClient.CONFIG;if(s.enabled("killEffects")){if(s.integer("killEffectStyle")==3)DeathFragments.spawn(target);if(s.integer("killEffectStyle")==4)KillOverlay.trigger();}if(s.enabled("killEffects"))spawn(Kind.KILL,target.position().add(0,target.getBbHeight()*.5,0),s.value("killEffectLife")/1000,s.value("killEffectSize")/100,s.integer("killEffectStyle"));}
    public static void tick(Minecraft c){
        if(c.level!=level){level=c.level;reset();}if(c.player==null||c.level==null)return;var s=FreeVisualsClient.CONFIG;long now=System.nanoTime();Vec3 p=c.player.position();
        if(lastPosition!=null&&p.distanceToSqr(lastPosition)>64){trail.clear();grounded=c.player.onGround();}
        if(s.enabled("jumpCircles")&&grounded&&!c.player.onGround()&&c.player.getDeltaMovement().y>.05)spawn(Kind.JUMP,new Vec3(p.x,lastPosition==null?p.y+.025:lastPosition.y+.025,p.z),s.value("jumpLife")/1000,s.value("jumpSize")/100,s.integer("jumpStyle"));grounded=c.player.onGround();
        if(s.enabled("trails")&&lastPosition!=null&&p.distanceToSqr(lastPosition)>.0007){trail.addLast(new Trail(p.add(0,.08,0),now));while(trail.size()>80)trail.removeFirst();}else if(!s.enabled("trails"))trail.clear();
        while(!trail.isEmpty()&&(now-trail.getFirst().born)/1e6>s.value("trailLife"))trail.removeFirst();lastPosition=p;
        effects.removeIf(e->(now-e.born)/1e9>=e.life||!enabled(e.kind,s));
        if(s.enabled("worldParticles")){particleBudget+=s.value("particleDensity")/20;int count=(int)particleBudget;particleBudget-=count;for(int i=0;i<count;i++){double r=s.value("particleRadius"),a=random.nextDouble()*Math.PI*2,d=Math.sqrt(random.nextDouble())*r;spawn(Kind.PARTICLE,p.add(Math.cos(a)*d,.1+random.nextDouble()*4,Math.sin(a)*d),2+random.nextDouble()*2,.025+random.nextDouble()*.035,0);}}
        CombatEffects.tick();
    }
    private static boolean enabled(Kind kind,dev.freevisuals.client.config.Settings s){return kind==Kind.HIT&&s.enabled("projectileImpact")||s.enabled(switch(kind){case TOTEM->"totemEffect";case HIT->"hitEffects";case KILL->"killEffects";case JUMP->"jumpCircles";case PARTICLE->"worldParticles";});}
    public static void render(Matrix4fc projection,Matrix4fc view){
        var c=Minecraft.getInstance();var settings=FreeVisualsClient.CONFIG;
        boolean live=settings.enabled("livePet");if(!settings.enabled("cosmeticPet")||petMode!=live){PET_PASS.reset();dev.freevisuals.client.cosmetic.Pets.reset();petMode=live;}
        boolean targetEsp=TargetEsp.prepare(c),lyrics=WorldMusicText.prepare(c),pet=PET_PASS.prepare(()->dev.freevisuals.client.cosmetic.Pets.prepare(c)),cosmetics=dev.freevisuals.client.cosmetic.AvatarAttachments.any();boolean roomMarks=FreeVisualsClient.ROOMS!=null&&(!FreeVisualsClient.ROOMS.marks().isEmpty()||!FreeVisualsClient.ROOMS.visibleWaypoints().isEmpty());if(!Trajectories.enabled()&&!DeathFragments.active()&&effects.isEmpty()&&trail.size()<2&&!cosmetics&&!lyrics&&!pet&&!targetEsp&&!roomMarks)return;if(c.level==null)return;var target=c.getMainRenderTarget();if(!(target.getColorTexture() instanceof GlTexture color)||!(target.getDepthTexture() instanceof GlTexture depth))return;
        try(var saved=new GlassRenderer.State()){
            if(fbo==0)fbo=glGenFramebuffers();glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,color.glId(),0);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth.glId(),0);glDrawBuffer(GL_COLOR_ATTACHMENT0);glViewport(0,0,target.width,target.height);
            if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)return;
            glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);glDisable(GL_CULL_FACE);glDisable(GL_SCISSOR_TEST);glDisable(GL_FRAMEBUFFER_SRGB);glEnable(GL_BLEND);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
            Vec3 camera=c.gameRenderer.getMainCamera().position();var rotation=c.gameRenderer.getMainCamera().rotation();Vector3f right=new Vector3f(1,0,0).rotate(rotation),up=new Vector3f(0,1,0).rotate(rotation);long now=System.nanoTime();int rgb=FreeVisualsClient.CONFIG.accent();geometry.clear();
            for(Effect e:effects){double age=(now-e.born)/1e9,t=age/e.life;if(t<0||t>=1||e.center.distanceToSqr(camera)>4096)continue;Vector3f center=relative(e.center,camera);float fade=(float)Math.pow(1-t,1.5),size=(float)(e.size*(.3+.8*t));int tint=((int)(fade*210)<<24)|rgb;
                switch(e.kind){
                    case TOTEM->{ring(center,right,up,size,.035f,tint,56,false);ring(center,new Vector3f(1,0,0),new Vector3f(0,0,1),size*.8f,.028f,tint,56,false);shards(e,center,right,up,(float)t,size,tint,22);}
                    case JUMP->{ring(center,new Vector3f(1,0,0),new Vector3f(0,0,1),size,.026f,tint,e.style==2?24:64,e.style==2);if(e.style==1)ring(new Vector3f(center).add(0,.035f,0),new Vector3f(1,0,0),new Vector3f(0,0,1),size*.73f,.018f,tint,64,false);}
                    case PARTICLE->{center.y+=(float)age*.18f;float a=(float)Math.sin(Math.PI*t);star(center,right,up,(float)e.size,a,tint);}
                    case HIT->{if(e.style==0)ring(center,right,up,size*.55f,.024f,tint,40,false);else if(e.style==1){for(int i=0;i<4;i++){float a=(float)(Math.PI/4+i*Math.PI/2);Vector3f direction=new Vector3f(right).mul((float)Math.cos(a)).fma((float)Math.sin(a),up);geometry.line(new Vector3f(center).fma(size*.15f,direction),new Vector3f(center).fma(size*.7f,direction),.025f,tint);}}else shards(e,center,right,up,(float)t,size,tint,12);}
                    case KILL->{if(e.style==0)wings(center,right,up,size,tint);else if(e.style==1){ring(center,right,up,size,.04f,tint,64,false);ring(center,new Vector3f(1,0,0),new Vector3f(0,0,1),size*.75f,.025f,tint,64,false);}else if(e.style==2)shards(e,center,right,up,(float)t,size,tint,24);}
                }
            }
            if(trail.size()>1){Trail previous=null;for(Trail point:trail){if(previous!=null){float t=Math.clamp((now-point.born)/(float)(FreeVisualsClient.CONFIG.value("trailLife")*1e6),0,1);int tint=((int)((1-t)*150)<<24)|rgb;geometry.line(relative(previous.point,camera),relative(point.point,camera),(float)FreeVisualsClient.CONFIG.value("trailWidth")/100,tint);}previous=point;}}
            if(roomMarks)for(var mark:FreeVisualsClient.ROOMS.marks()){
                if(!mark.world().equals(c.level.dimension().identifier().toString()))continue;
                Vec3 point=new Vec3(mark.x(),mark.y()+.1,mark.z());if(point.distanceToSqr(camera)>262144)continue;
                Vector3f base=relative(point,camera);float pulse=.3f+.04f*(float)Math.sin(now/3e8);int tint=0xDD000000|rgb;
                geometry.line(base,new Vector3f(base).add(0,2,0),.035f,tint);
                ring(new Vector3f(base).add(0,2.3f,0),right,up,pulse,.025f,tint,4,false);
                ring(base,new Vector3f(1,0,0),new Vector3f(0,0,1),.45f,.025f,tint,32,false);
            }
            mesh.draw(geometry,new Matrix4f(projection).mul(view),0);
            if(roomMarks){geometry.clear();for(var point:FreeVisualsClient.ROOMS.visibleWaypoints()){
                if(!point.world().equals(c.level.dimension().identifier().toString()))continue;
                Vector3f direction=relative(new Vec3(point.x(),point.y()+1,point.z()),camera);float distance=direction.length();if(distance<1)continue;if(distance>128)direction.mul(128/distance);float size=Math.max(.65f,direction.length()*.025f);int tint=0xD9000000|rgb;
                ring(direction,right,up,size,.08f*size,tint,4,false);ring(direction,right,up,size*1.3f,.022f*size,tint,32,false);
                geometry.line(new Vector3f(direction).fma(-size*2.3f,up),new Vector3f(direction).fma(-size*1.4f,up),.06f*size,tint);
            }glDisable(GL_DEPTH_TEST);mesh.draw(geometry,new Matrix4f(projection).mul(view),0);glEnable(GL_DEPTH_TEST);}
            if(Trajectories.enabled())Trajectories.render(projection,view);
            DeathFragments.render(projection,view);
            if(roomMarks)RoomMarkerLabels.render(projection,view);
            if(cosmetics)dev.freevisuals.client.cosmetic.Cosmetics.render(projection,view);
            if(pet)try(var petState=new GlassRenderer.State()){PET_PASS.render(()->dev.freevisuals.client.cosmetic.Pets.render(projection,view));}
            if(lyrics)WorldMusicText.render(projection,view);
            if(targetEsp)TargetEsp.render(projection,view);
        }
    }
    private static Vector3f relative(Vec3 a,Vec3 camera){return new Vector3f((float)(a.x-camera.x),(float)(a.y-camera.y),(float)(a.z-camera.z));}
    private static void ring(Vector3f center,Vector3f right,Vector3f up,float radius,float width,int tint,int segments,boolean dashed){for(int i=0;i<segments;i++){if(dashed&&i%2!=0)continue;double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;Vector3f outerA=new Vector3f(center).fma((float)Math.cos(a)*(radius+width),right).fma((float)Math.sin(a)*(radius+width),up),outerB=new Vector3f(center).fma((float)Math.cos(b)*(radius+width),right).fma((float)Math.sin(b)*(radius+width),up),innerA=new Vector3f(center).fma((float)Math.cos(a)*(radius-width),right).fma((float)Math.sin(a)*(radius-width),up),innerB=new Vector3f(center).fma((float)Math.cos(b)*(radius-width),right).fma((float)Math.sin(b)*(radius-width),up);geometry.quad(innerA,outerA,outerB,innerB,tint);}}
    private static void star(Vector3f center,Vector3f right,Vector3f up,float size,float fade,int tint){geometry.line(new Vector3f(center).fma(-size,up),new Vector3f(center).fma(size,up),size*.45f,(tint&0xFFFFFF)|((int)(((tint>>>24)&255)*fade)<<24));geometry.line(new Vector3f(center).fma(-size,right),new Vector3f(center).fma(size,right),size*.45f,tint);}
    private static void wings(Vector3f center,Vector3f right,Vector3f up,float size,int tint){for(int side:new int[]{-1,1})for(int i=0;i<6;i++){Vector3f root=new Vector3f(center).fma(-i*.07f*size,up).fma(side*.08f*size,right),tip=new Vector3f(center).fma(side*(1.05f-i*.12f)*size,right).fma((.65f-i*.14f)*size,up);geometry.line(root,tip,.034f,tint);geometry.line(tip,new Vector3f(tip).fma(-side*.18f*size,right).fma(-.23f*size,up),.024f,tint);}}
    private static void shards(Effect e,Vector3f center,Vector3f right,Vector3f up,float t,float size,int tint,int count){for(int i=0;i<count;i++){double a=i*Math.PI*2/count+(e.seed&255)*.01;Vector3f direction=new Vector3f(right).mul((float)Math.cos(a)).fma((float)Math.sin(a),up);Vector3f p=new Vector3f(center).fma(size*(.2f+t*.6f),direction);geometry.line(p,new Vector3f(p).fma(.13f*size,direction),.025f,tint);}}
    private WorldEffects(){}
}
