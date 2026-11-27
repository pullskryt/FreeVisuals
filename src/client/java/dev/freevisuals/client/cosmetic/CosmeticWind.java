package dev.freevisuals.client.cosmetic;

import net.minecraft.world.phys.Vec3;

/** Damped secondary motion from real movement and turning, independent of FPS. */
public final class CosmeticWind {
    public record Frame(float back,float side,float lift){}
    private Vec3 previous;private float previousYaw;private long last;
    private final float[] position=new float[3],velocity=new float[3];
    public Frame sample(Vec3 point,float yaw,long now){
        if(previous==null||point.distanceToSqr(previous)>64||now-last>500_000_000L){reset();previous=point;previousYaw=yaw;last=now;return new Frame(0,0,0);}
        float dt=Math.clamp((now-last)/1e9f,.0001f,.05f);Vec3 movement=point.subtract(previous).scale(1/dt);float turn=(yaw-previousYaw)%360;if(turn>180)turn-=360;if(turn< -180)turn+=360;
        double a=Math.toRadians(yaw);float forward=(float)(-Math.sin(a)*movement.x+Math.cos(a)*movement.z),side=(float)(Math.cos(a)*movement.x+Math.sin(a)*movement.z);
        float[] target={Math.clamp((float)movement.horizontalDistance()*.065f,0,.45f),Math.clamp(side*.025f+turn/dt*.00035f,-.22f,.22f),Math.clamp((float)-movement.y*.025f,-.16f,.2f)};
        int steps=Math.max(1,(int)Math.ceil(dt/.008));float step=dt/steps;
        for(int i=0;i<steps;i++)for(int j=0;j<3;j++){velocity[j]+=(85*(target[j]-position[j])-15*velocity[j])*step;position[j]+=velocity[j]*step;}
        previous=point;previousYaw=yaw;last=now;return new Frame(position[0],position[1],position[2]);
    }
    public void reset(){previous=null;last=0;java.util.Arrays.fill(position,0);java.util.Arrays.fill(velocity,0);}
}
