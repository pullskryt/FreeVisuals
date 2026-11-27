package dev.freevisuals.client.effects;

import dev.freevisuals.client.FreeVisualsClient;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import java.util.*;

public final class ChunkAnimation {
    private static final Map<Long,Long> firstDraw=new LinkedHashMap<>();
    public static void reset(){firstDraw.clear();}
    public static Matrix4fc transform(Matrix4fc view,int x,int z){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("chunkAnimator")){firstDraw.clear();return view;}
        long key=((long)(x>>4)<<32)^((z>>4)&0xFFFFFFFFL),now=System.nanoTime();long born=firstDraw.computeIfAbsent(key,k->now);
        if(firstDraw.size()>8192){var it=firstDraw.keySet().iterator();it.next();it.remove();}
        double t=Math.clamp((now-born)/(s.value("chunkDuration")*1_000_000),0,1);if(t>=1)return view;
        double remaining=Math.pow(1-t,3);return new Matrix4f(view).translate(0,(float)(-s.value("chunkHeight")*remaining),0);
    }
    private ChunkAnimation(){}
}
