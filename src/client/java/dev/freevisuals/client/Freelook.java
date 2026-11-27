package dev.freevisuals.client;

import dev.freevisuals.client.render.FreelookAngles;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Temporarily borrows third-person view, without steering the player. */
public final class Freelook {
    private static final FreelookAngles ANGLES=new FreelookAngles();
    private static boolean active,heldBefore;
    private static CameraType previous;
    private static LocalPlayer owner;
    private static int boundKey=-1;
    public static boolean active(){return active;}
    public static float yaw(){return ANGLES.yaw();}
    public static float pitch(){return ANGLES.pitch();}
    public static void update(Minecraft c){
        var s=FreeVisualsClient.CONFIG;if(s==null)return;
        boolean held=FreeVisualsClient.down(s.freelookKey);
        boolean allowed=s.enabled("freelook")&&c.level!=null&&c.player!=null&&c.player.isAlive()&&!c.player.isSleeping()
            &&c.screen==null&&c.isWindowActive()&&c.mouseHandler.isMouseGrabbed()&&c.getCameraEntity()==c.player;
        if(active&&(!held||!allowed||owner!=c.player||boundKey!=s.freelookKey||c.options.getCameraType()!=CameraType.THIRD_PERSON_BACK))stop(c);
        if(!active&&held&&!heldBefore&&allowed){
            previous=c.options.getCameraType();owner=c.player;boundKey=s.freelookKey;
            boolean front=previous==CameraType.THIRD_PERSON_FRONT||s.integer("freelookView")==1;
            ANGLES.begin(c.player.getYRot(),c.player.getXRot(),front);
            c.options.setCameraType(CameraType.THIRD_PERSON_BACK);active=true;
        }
        heldBefore=held;
    }
    public static void turn(double dx,double dy){ANGLES.turn(dx,dy,FreeVisualsClient.CONFIG.value("freelookSensitivity"));}
    public static void stop(Minecraft c){
        if(active&&c.options.getCameraType()==CameraType.THIRD_PERSON_BACK&&previous!=null)c.options.setCameraType(previous);
        active=false;owner=null;previous=null;
    }
    private Freelook(){}
}
