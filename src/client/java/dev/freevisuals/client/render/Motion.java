package dev.freevisuals.client.render;

/** Frame-rate-independent damping for the menu and small player model. */
public final class Motion {
    public static float approach(float current,float target,float rate,float seconds){return current+(target-current)*(1-(float)Math.exp(-rate*Math.clamp(seconds,0,.1f)));}
    public static float angle(float current,float target,float rate,float seconds){float delta=(target-current)%360;if(delta>180)delta-=360;if(delta< -180)delta+=360;return approach(current,current+delta,rate,seconds);}
    private Motion(){}
}
