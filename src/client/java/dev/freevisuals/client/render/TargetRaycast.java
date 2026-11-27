package dev.freevisuals.client.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** A blocking collision always wins over a player at or beyond that distance. */
public final class TargetRaycast {
    public static int nearest(Vec3 origin,Vec3 end,double blockDistance,List<AABB> candidates){
        double nearest=Math.min(origin.distanceTo(end),blockDistance)-.00001;int result=-1;
        for(int i=0;i<candidates.size();i++){
            AABB box=candidates.get(i);var hit=box.clip(origin,end);double distance=box.contains(origin)?0:hit.map(origin::distanceTo).orElse(Double.POSITIVE_INFINITY);
            if(distance<nearest){nearest=distance;result=i;}
        }
        return result;
    }
    private TargetRaycast(){}
}
