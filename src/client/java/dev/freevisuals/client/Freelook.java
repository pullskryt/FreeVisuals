package dev.freevisuals.client;

import dev.freevisuals.client.render.FreelookAngles;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Borrows the rendered perspective without changing the saved camera mode. */
public final class Freelook {
    private static final FreelookAngles ANGLES=new FreelookAngles();
    private static boolean active,heldBefore;
    private static LocalPlayer owner;
    private static int boundKey=-1;
    public static boolean active(){return active;}
    public static float yaw(){return ANGLES.yaw();}
    public static float pitch(){return ANGLES.pitch();}
    public static void update(Minecraft c){
        var s=FreeVisualsClient.CONFIG;if(s==null)return;
        boolean held=FreeVisualsClient.down(s.freelookKey);
        boolean allowed=!Freecam.active()&&s.enabled("freelook")&&c.level!=null&&c.player!=null&&c.player.isAlive()&&!c.player.isSleeping()
            &&c.screen==null&&c.isWindowActive()&&c.mouseHandler.isMouseGrabbed()&&c.getCameraEntity()==c.player;
        if(active&&(!held||!allowed||owner!=c.player||boundKey!=s.freelookKey))stop(c);
        if(!active&&held&&!heldBefore&&allowed){
            CameraType previous=c.options.getCameraType();owner=c.player;boundKey=s.freelookKey;
            boolean front=previous==CameraType.THIRD_PERSON_FRONT||s.integer("freelookView")==1;
            ANGLES.begin(c.player.getYRot(),c.player.getXRot(),front);
            active=true;
        }
        heldBefore=held;
    }
    public static void turn(double dx,double dy){ANGLES.turn(dx,dy,FreeVisualsClient.CONFIG.value("freelookSensitivity"));}
    public static void stop(Minecraft c){
        perspectiveChanged();
    }
    public static CameraType perspective(CameraType saved){return active||Freecam.active()?CameraType.THIRD_PERSON_BACK:saved;}
    public static void perspectiveChanged(){active=false;owner=null;}
    private Freelook(){}
}
