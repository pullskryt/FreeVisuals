package dev.freevisuals.client.cosmetic;

import net.minecraft.world.phys.Vec3;

/** Frame-rate independent following; distant teleports snap instead of crossing the world. */
public final class PetFollower {
    private Vec3 position;private long last;
    public Vec3 sample(Vec3 target,long now){
        if(position==null||position.distanceToSqr(target)>144){position=target;last=now;return position;}
        double dt=Math.clamp((now-last)/1e9,0,.1),a=1-Math.exp(-7*dt);last=now;
        position=position.lerp(target,a);return position;
    }
    public void reset(){position=null;last=0;}
}
