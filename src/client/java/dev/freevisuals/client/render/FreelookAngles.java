package dev.freevisuals.client.render;

/** Camera angles only: never writes entity rotation or movement input. */
public final class FreelookAngles {
    private float yaw,pitch;
    public void begin(float yaw,float pitch,boolean front){this.yaw=wrap(yaw+(front?180:0));this.pitch=Math.clamp(front?-pitch:pitch,-90,90);}
    public void turn(double dx,double dy,double sensitivity){yaw=wrap(yaw+(float)(dx*.15*sensitivity/100));pitch=Math.clamp(pitch+(float)(dy*.15*sensitivity/100),-90,90);}
    public float yaw(){return yaw;}
    public float pitch(){return pitch;}
    private static float wrap(float angle){float v=angle%360;return v>=180?v-360:v< -180?v+360:v;}
}
