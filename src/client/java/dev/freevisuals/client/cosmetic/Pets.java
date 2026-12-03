package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.NativeMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import java.util.*;
import static org.lwjgl.opengl.GL33.*;

public final class Pets {
    private static final PetFollower FOLLOWER=new PetFollower();
    private static final PetWalker WALKER=new PetWalker();
    private static final Random RANDOM=new Random();
    private static long soundAt,stepAt;
    private static boolean wasLive;
    private static final Map<Integer,PetModels.Model> models=new HashMap<>();
    private static final PetRenderer RENDERER=new PetRenderer();
    private static Vec3 position;private static int type,color,accent,signature;private static long started;private static double yaw;private static long lastTime;
    public static void reset(){FOLLOWER.reset();WALKER.reset();position=null;started=lastTime=soundAt=stepAt=0;}
    public static boolean prepare(Minecraft c){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("cosmeticPet")||c.level==null||c.player==null){reset();return false;}
        long now=System.nanoTime();if(started==0)started=now;float partial=c.getDeltaTracker().getGameTimeDeltaPartialTick(false),look=Mth.rotLerp(partial,c.player.yRotO,c.player.getYRot());double a=Math.toRadians(look),side=s.integer("petSide")==0?1:-1,distance=s.value("petDistance")/100;
        Vec3 target=c.player.getPosition(partial).add(-Math.cos(a)*side*distance+Math.sin(a)*.55,s.value("petHeight")/100,-Math.sin(a)*side*distance-Math.cos(a)*.55);
        int nextType=s.integer("petType");if(nextType!=type){WALKER.reset();FOLLOWER.reset();soundAt=stepAt=0;type=nextType;}boolean live=s.enabled("livePet");if(live!=wasLive){FOLLOWER.reset();WALKER.reset();wasLive=live;}
        if(live){double ahead=distance+1,sideways=Math.sin((now-started)/1e9*.37)*.5;target=c.player.getPosition(partial).add(-Math.sin(a)*ahead+Math.cos(a)*sideways,0,Math.cos(a)*ahead+Math.sin(a)*sideways);position=WALKER.sample(c.level,target,(float)s.value("petSize")/100,PetModels.collisionHeight(type),PetModels.collisionRadius(type),now);}else position=FOLLOWER.sample(target,now);
        color=s.integer("petColor");accent=s.enabled("petAccent")?s.accent():s.integer("petFaceColor");
        if(live&&s.enabled("petSounds")&&!c.isPaused()){
            if(soundAt==0)soundAt=now+4_000_000_000L;
            if(now>=soundAt&&type==2){c.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Призрак: Бу!"),true);c.level.playLocalSound(position.x,position.y,position.z,net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("freevisuals","ghost_boo")),net.minecraft.sounds.SoundSource.NEUTRAL,(float)s.value("petVolume")/100,1,false);soundAt=now+(12+RANDOM.nextInt(20))*1_000_000_000L;}
            if(now>=soundAt&&type!=2){var sound=type==0?(RANDOM.nextBoolean()?net.minecraft.sounds.SoundEvents.CAT_AMBIENT:net.minecraft.sounds.SoundEvents.CAT_PURR):switch(type){case 3->net.minecraft.sounds.SoundEvents.RABBIT_AMBIENT;case 4->net.minecraft.sounds.SoundEvents.FOX_SNIFF;case 5->net.minecraft.sounds.SoundEvents.WOLF_SOUNDS.get(net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC).ambientSound().value();default->net.minecraft.sounds.SoundEvents.COPPER_GOLEM_SPIN;};c.level.playLocalSound(position.x,position.y,position.z,sound,net.minecraft.sounds.SoundSource.NEUTRAL,(float)s.value("petVolume")/100,1,false);soundAt=now+(7+RANDOM.nextInt(8))*1_000_000_000L;}
            if(type==1&&WALKER.speed()>.3&&now>=stepAt){c.level.playLocalSound(position.x,position.y,position.z,net.minecraft.sounds.SoundEvents.COPPER_GOLEM_STEP,net.minecraft.sounds.SoundSource.NEUTRAL,(float)s.value("petVolume")/220,1,false);stepAt=now+420_000_000L;}
        }
        int key=Objects.hash(type,color,accent);if(key!=signature){models.clear();signature=key;}
        return true;
    }
    public static void render(Matrix4fc projection,Matrix4fc view){
        var c=Minecraft.getInstance();if(position==null||c.player==null)return;var s=FreeVisualsClient.CONFIG;long now=System.nanoTime();double seconds=(now-started)/1e9,motion=s.value("petMotion")/100;Vec3 camera=c.gameRenderer.getMainCamera().position();
        double targetYaw=Math.atan2(position.x-camera.x,position.z-camera.z),dt=lastTime==0?1:Math.clamp((now-lastTime)/1e9,0,.1);lastTime=now;double delta=Math.atan2(Math.sin(targetYaw-yaw),Math.cos(targetYaw-yaw));yaw+=delta*(1-Math.exp(-9*dt));
        float size=(float)s.value("petSize")/100;
        boolean live=s.enabled("livePet");double bob=live?(type==2?.13+Math.sin(seconds*2.3)*.025:type==3?Math.abs(Math.sin(WALKER.phase()*.6))*.07*Math.min(1,WALKER.speed())*motion:0):Math.sin(seconds*2.3)*.045*motion;float roll=(float)(live?Math.sin(WALKER.phase())*.09*Math.min(1,WALKER.speed())*motion:Math.sin(seconds*1.7)*.055*motion);
        Matrix4f matrix=new Matrix4f(projection).mul(view).translate((float)(position.x-camera.x),(float)(position.y-camera.y+bob),(float)(position.z-camera.z)).rotateY((float)yaw).rotateZ(roll).scale(size);
        int expression=type!=1?(seconds%5.7>5.53?1:0):s.enabled("petExpressions")?(int)(seconds/4)%5:s.integer("petFace");
        var model=models.computeIfAbsent(expression,i->PetModels.make(type,color,accent,i));
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_CULL_FACE);glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        RENDERER.draw(model,matrix,type,(float)seconds,(float)motion);
        glDepthMask(false);
    }
    public static void close(){RENDERER.close();models.clear();reset();}
    private Pets(){}
}
