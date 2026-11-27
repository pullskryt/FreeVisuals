package dev.freevisuals.client.render;

/** A reversible, time-based zoom in logarithmic magnification space. */
public final class ZoomAnimation {
    public static double sensitivity(double factor,double maximum,double percent){double amount=Math.clamp((factor-1)/Math.max(.01,maximum-1),0,1);return (1+(percent/100-1)*amount)/Math.max(1,factor);}
    private double from,target,value;
    private long started=Long.MIN_VALUE;
    public double sample(boolean held,double factor,double milliseconds,long now){
        double desired=held?Math.log(Math.max(1,factor)):0;
        if(started==Long.MIN_VALUE){started=now;from=target=value=0;}
        value=interpolate(now,milliseconds);
        if(desired!=target){from=value;target=desired;started=now;}
        if(milliseconds<=0)value=target;
        return Math.exp(value);
    }
    private double interpolate(long now,double milliseconds){
        if(milliseconds<=0)return target;
        double t=Math.clamp((now-started)/(milliseconds*1_000_000.0),0,1);
        return from+(target-from)*(t*t*(3-2*t));
    }
    public void reset(){from=target=value=0;started=Long.MIN_VALUE;}
}
