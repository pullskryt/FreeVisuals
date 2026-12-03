package dev.freevisuals.client.cosmetic;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Cosmetic ground navigation. Does not create an entity, send packets or change blocks. */
public final class PetWalker {
    private Vec3 feet;private long last;private float phase,speed;
    public void reset(){feet=null;last=0;phase=speed=0;}
    public float phase(){return phase;}
    public float speed(){return speed;}
    public Vec3 sample(Level level,Vec3 target,float size,long now){return sample(level,target,size,.61f,.21f,now);}
    public Vec3 sample(Level level,Vec3 target,float size,float height,float radius,long now){
        float dt=last==0?.016f:Math.clamp((now-last)/1e9f,0,.05f);last=now;
        if(feet==null||feet.distanceToSqr(target)>144){Vec3 ground=ground(level,target.x,target.z,target.y+2,target.y-5,size,height,radius);feet=ground==null?target:ground;}
        Vec3 delta=target.subtract(feet);double distance=Math.hypot(delta.x,delta.z),step=Math.min(distance,dt*(distance>4?5:2.8));
        Vec3 next=feet;
        if(distance>.14){
            double direction=Math.atan2(delta.z,delta.x);
            for(double offset:new double[]{0,.55,-.55,1.1,-1.1,1.55,-1.55}){
                double x=feet.x+Math.cos(direction+offset)*step,z=feet.z+Math.sin(direction+offset)*step;
                Vec3 candidate=ground(level,x,z,feet.y+1.15,feet.y-1.5,size,height,radius);
                if(candidate!=null&&candidate.y-feet.y<=1.05&&feet.y-candidate.y<1.3){next=candidate;break;}
            }
        }
        double travelled=Math.hypot(next.x-feet.x,next.z-feet.z);speed=dt>.00001?(float)(travelled/dt):0;phase+=travelled*13;feet=next;
        return feet.add(0,.25*size+Math.abs(Math.sin(phase))*.025*Math.min(1,speed),0);
    }
    public static ClipContext groundRay(double x,double z,double top,double bottom){
        // The Entity overload calls CollisionContext.of(entity), which rejects null in 1.21.11.
        return new ClipContext(new Vec3(x,top,z),new Vec3(x,bottom,z),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,CollisionContext.empty());
    }
    private static Vec3 ground(Level level,double x,double z,double top,double bottom,float size,float height,float halfWidth){
        HitResult hit=level.clip(groundRay(x,z,top,bottom));
        if(hit.getType()==HitResult.Type.MISS)return null;double y=hit.getLocation().y+.005;double radius=halfWidth*size;
        AABB box=new AABB(x-radius,y+.015,z-radius,x+radius,y+height*size,z+radius);
        return level.noCollision(box)?new Vec3(x,y,z):null;
    }
}
