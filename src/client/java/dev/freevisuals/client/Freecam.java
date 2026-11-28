package dev.freevisuals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** A render-only camera. The real player stays at the server-authoritative position. */
public final class Freecam {
    private static boolean active,held;
    private static Object level,owner;
    private static Vec3 realPosition=Vec3.ZERO;
    private static Vec3 position=Vec3.ZERO,previous=Vec3.ZERO;
    private static float yaw,pitch;
    public static boolean active(){return active;}
    public static Vec3 position(float partial){return previous.lerp(position,Math.clamp(partial,0,1));}
    public static float yaw(){return yaw;}public static float pitch(){return pitch;}
    public static void stop(){active=false;level=null;owner=null;}
    public static void turn(double dx,double dy){yaw+=(float)dx*.15f;pitch=Math.clamp(pitch+(float)dy*.15f,-90,90);}
    public static void tick(Minecraft c){
        var s=FreeVisualsClient.CONFIG;boolean down=FreeVisualsClient.down(s.freecamKey);
        boolean allowed=s.enabled("freecam")&&c.player!=null&&c.level!=null&&c.player.isAlive()&&!c.player.isPassenger()&&!c.player.isSleeping()&&c.isWindowActive();
        if(active&&(!allowed||level!=c.level||owner!=c.player||c.player.position().distanceToSqr(realPosition)>64))stop();
        if(down&&!held&&c.screen==null&&allowed){if(active)stop();else{active=true;Freelook.stop(c);level=c.level;owner=c.player;position=previous=c.player.getEyePosition();realPosition=c.player.position();yaw=c.player.getYRot();pitch=c.player.getXRot();c.player.setSprinting(false);c.player.input.keyPresses=net.minecraft.world.entity.player.Input.EMPTY;}}
        held=down;if(!active)return;realPosition=c.player.position();previous=position;
        if(c.screen!=null||!c.mouseHandler.isMouseGrabbed())return;
        double forward=(key(c.options.keyUp)?1:0)-(key(c.options.keyDown)?1:0),side=(key(c.options.keyRight)?1:0)-(key(c.options.keyLeft)?1:0),vertical=(key(c.options.keyJump)?1:0)-(key(c.options.keyShift)?1:0);
        double y=Math.toRadians(yaw),p=Math.toRadians(pitch);
        Vec3 v=new Vec3(-Math.sin(y)*Math.cos(p)*forward+Math.cos(y)*side,-Math.sin(p)*forward+vertical,Math.cos(y)*Math.cos(p)*forward+Math.sin(y)*side);
        if(v.lengthSqr()>1)v=v.normalize();double speed=s.value("freecamSpeed")/20*(FreeVisualsClient.down(GLFW.GLFW_KEY_LEFT_CONTROL)?3:1);
        // Stay inside the loaded view; never ask the server to load chunks for this camera.
        Vec3 next=position.add(v.scale(speed));if(next.distanceToSqr(c.player.getEyePosition())<=Math.pow(Math.min(192,c.options.renderDistance().get()*16),2))position=next;
    }
    private static boolean key(net.minecraft.client.KeyMapping mapping){var key=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(mapping);return key.getType()==com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM&&FreeVisualsClient.down(key.getValue());}
    private Freecam(){}
}
