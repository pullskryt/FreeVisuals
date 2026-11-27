package dev.freevisuals.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ModelImpact {
    public enum Part { HEAD("Голова"),BODY("Корпус"),LEFT_ARM("Левая рука"),RIGHT_ARM("Правая рука"),LEFT_LEG("Левая нога"),RIGHT_LEG("Правая нога");public final String title;Part(String title){this.title=title;}}
    public record Impact(Part part,float x,float y,float z,long born){}
    private static Impact current;
    public static Impact current(){return current;}
    public static void reset(){current=null;}
    public static Part classify(double x,double y){if(y>=1.35)return Part.HEAD;if(y>=.675)return Math.abs(x)>.225?(x>=0?Part.LEFT_ARM:Part.RIGHT_ARM):Part.BODY;return x>=0?Part.LEFT_LEG:Part.RIGHT_LEG;}
    public static void receive(ClientboundDamageEventPacket packet){
        var c=Minecraft.getInstance();if(c.player==null||c.level==null)return;
        Entity direct=c.level.getEntity(packet.sourceDirectId()),cause=c.level.getEntity(packet.sourceCauseId()),source=direct!=null?direct:cause;
        Vec3 point=null;
        if(source!=null){Vec3 start=source.getEyePosition(),direction=source==cause?source.getViewVector(1):source.getDeltaMovement();if(direction.lengthSqr()>.0001)point=c.player.getBoundingBox().inflate(.03).clip(start.subtract(direction.normalize().scale(.5)),start.add(direction.normalize().scale(12))).orElse(null);}
        if(point==null){Vec3 origin=packet.sourcePosition().orElse(source==null?null:source.getEyePosition());if(origin==null)return;point=c.player.getBoundingBox().clip(origin,c.player.getBoundingBox().getCenter()).orElse(c.player.getBoundingBox().getCenter());}
        Vec3 relative=point.subtract(c.player.position());double angle=Math.toRadians(c.player.getYRot()),x=relative.x*Math.cos(angle)+relative.z*Math.sin(angle),z=-relative.x*Math.sin(angle)+relative.z*Math.cos(angle);
        current=new Impact(classify(x,relative.y),(float)Math.clamp(x*32/1.8,-8,8),(float)Math.clamp(relative.y*32/1.8,0,32),(float)Math.clamp(z*32/1.8,-4.5,4.5),System.nanoTime());
    }
    private ModelImpact(){}
}
