package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** HUD and ESP share a single acquisition/retention clock. */
public final class TargetFocus {
    private static final TargetLatch<AbstractClientPlayer> latch=new TargetLatch<>();
    private static long frame=-1,sampledAt;private static boolean aimed;private static Object level;
    public static void sample(Minecraft c){
        if(level!=c.level){level=c.level;frame=-1;latch.clear();}
        if(frame==GuiStyles.frameId())return;frame=GuiStyles.frameId();
        if(c.player==null||c.level==null||c.screen!=null||c.options.hideGui||!FreeVisualsClient.CONFIG.enabled("targetHud")){latch.clear();aimed=false;return;}
        var picked=TargetHud.pick(c);aimed=picked!=null;sampledAt=System.nanoTime();var retained=latch.target(sampledAt,hold(),fade());latch.update(picked,picked!=null||visible(c,retained),sampledAt,hold(),fade());
    }
    public static boolean visible(Minecraft c,AbstractClientPlayer p){
        if(p==null||c.player==null||c.level==null||p.isRemoved()||!p.isAlive()||p.isSpectator()||p.isInvisibleTo(c.player)||c.level.getEntity(p.getId())!=p)return false;
        var origin=c.gameRenderer.getMainCamera().position();double range=FreeVisualsClient.CONFIG.value("targetRange")+.75;
        if(origin.distanceToSqr(p.position().add(0,p.getBbHeight()*.5,0))>range*range)return false;
        if(aimed&&latch.retained()==p)return true;
        for(double fraction:new double[]{.85,.5}){var end=p.position().add(0,p.getBbHeight()*fraction,0);var hit=c.level.clip(new ClipContext(origin,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,c.player));if(hit.getType()==HitResult.Type.MISS||origin.distanceToSqr(hit.getLocation())>=origin.distanceToSqr(end)-.0001)return true;}
        return false;
    }
    private static long hold(){return (long)(FreeVisualsClient.CONFIG.value("targetLinger")*1_000_000);}
    private static long fade(){return (long)(FreeVisualsClient.CONFIG.value("targetFade")*1_000_000);}
    public static AbstractClientPlayer target(Minecraft c){sample(c);return latch.target(aimed?sampledAt:System.nanoTime(),hold(),fade());}
    public static boolean held(Minecraft c){sample(c);return aimed||latch.held(System.nanoTime(),hold());}
    public static float opacity(Minecraft c){sample(c);return latch.opacity(aimed?sampledAt:System.nanoTime(),hold(),fade());}
    private TargetFocus(){}
}
