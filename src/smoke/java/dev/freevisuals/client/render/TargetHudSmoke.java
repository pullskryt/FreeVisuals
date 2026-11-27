package dev.freevisuals.client.render;

import dev.freevisuals.client.config.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.List;

/** Verifies visibility selection without a server, game window or account. */
public final class TargetHudSmoke {
    private static int checks;
    private static void check(boolean pass,String message){checks++;if(!pass)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Vec3 eye=new Vec3(0,1.6,0),end=new Vec3(0,1.6,6);
        AABB near=new AABB(-.3,0,2.7,.3,1.8,3.3),far=new AABB(-.3,0,4.7,.3,1.8,5.3),offAxis=new AABB(1,0,1,1.6,1.8,2);
        check(TargetRaycast.nearest(eye,end,6,List.of(far,near))==1,"Nearest visible player is selected");
        check(TargetRaycast.nearest(eye,end,2.5,List.of(near,far))==-1,"Wall hides every player behind it immediately");
        check(TargetRaycast.nearest(eye,end,4,List.of(far,near))==1,"A player before the wall remains visible");
        check(TargetRaycast.nearest(eye,end,2.7,List.of(near))==-1,"A player touching the blocking plane is not selected through it");
        check(TargetRaycast.nearest(eye,end,6,List.of(offAxis))==-1,"Looking beside a player does not target them");
        check(TargetRaycast.nearest(eye,new Vec3(0,1.6,2),6,List.of(near))==-1,"Interaction ray stays within configured range");
        check(TargetRaycast.nearest(eye,new Vec3(0,1.6,-6),6,List.of(near))==-1,"Turning away removes the target");
        for(double wall=.25;wall<5.5;wall+=.125){int selected=TargetRaycast.nearest(eye,end,wall,List.of(near,far));check(wall>2.70001?selected==0:selected==-1,"Blocking collision wins over a target beyond it at "+wall);}
        var settings=new Settings(Files.createTempDirectory(Path.of(args[0]),"target-hud-config-"));settings.set("targetHud",1);settings.set("targetRange",8.5);settings.place(HudElement.TARGET,new HudPlacement(.7,.4,1.35,.5,0));var snapshot=settings.snapshot();var loaded=new Settings(Path.of(args[0]).resolve("unused-target-hud"));loaded.apply(snapshot);check(loaded.enabled("targetHud")&&loaded.value("targetRange")==8.5,"Target settings survive presets");check(loaded.placement(HudElement.TARGET).equals(settings.placement(HudElement.TARGET)),"Target HUD editor placement survives presets");
        for(float viewportWidth:new float[]{640,1920,3840}){
            float scale=1.35f;var bounds=loaded.placement(HudElement.TARGET).resolve(viewportWidth,1080,TargetHud.WIDTH*scale,TargetHud.HEIGHT*scale);check(bounds.x()>=0&&bounds.y()>=0&&bounds.x()+bounds.w()<=viewportWidth+.001,"Target editor rectangle is inside viewport");check(bounds.contains(bounds.x()+bounds.w()/2,bounds.y()+bounds.h()/2),"Target editor hit box contains the actual card center");
        }
        System.out.println("TARGET_HUD_SMOKE_OK assertions="+checks+"; blocked rays, nearest target, camera direction, range and saved HUD placement");
    }
}
