package dev.freevisuals.client.render;

/** Retain one selected target, then fade; invalid/occluded targets are revoked. */
public final class TargetLatch<T> {
    private T target;
    private long seen,acquired;private float enterFrom;
    public void update(T picked,boolean retainedValid,long now){update(picked,retainedValid,now,750_000_000L,375_000_000L);}
    public void update(T picked,boolean retainedValid,long now,long hold,long fade){
        float previous=opacity(now,hold,fade);boolean wasHeld=held(now,hold);
        if(picked!=null){if(picked!=target){target=picked;acquired=now;enterFrom=0;}else if(!wasHeld){acquired=now;enterFrom=previous;}seen=now;}
        else if(!retainedValid)clear();
    }
    public boolean held(long now,long hold){return target!=null&&now-seen<=hold;}
    public float opacity(long now,long hold,long fade){
        if(target==null)return 0;float enter=Math.clamp((now-acquired)/220_000_000f,0,1),t=Math.clamp((now-seen-hold)/(float)Math.max(1,fade),0,1);
        return (enterFrom+(1-enterFrom)*(1-(float)Math.pow(1-enter,3)))*(1-t)*(1-t);
    }
    public T target(long now,long hold,long fade){return opacity(now,hold,fade)>0||held(now,hold)?target:null;}
    public T retained(){return target;}
    public void clear(){target=null;}
}
