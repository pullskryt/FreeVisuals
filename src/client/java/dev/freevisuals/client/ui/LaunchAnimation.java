package dev.freevisuals.client.ui;

/** Loading is driven by actual reload progress; docking begins when the real title screen opens. */
public final class LaunchAnimation {
    private static long loadingStarted,dockingStarted;
    public static void loading(){if(loadingStarted==0)loadingStarted=System.nanoTime();}
    public static void title(){if(dockingStarted==0)dockingStarted=System.nanoTime();}
    public static float loadTime(){return loadingStarted==0?0:(System.nanoTime()-loadingStarted)/1e9f;}
    public static float dockTime(){return dockingStarted==0?0:(System.nanoTime()-dockingStarted)/1e9f;}
    public static float ease(float x){x=Math.clamp(x,0,1);return x*x*(3-2*x);}
    private LaunchAnimation(){}
}
