package dev.freevisuals.client.render;

/** Time-based visibility; reversing a transition starts from its current opacity. */
public final class HudVisibility {
    private boolean wanted,initialized;
    private long changed,duration;
    private float from;
    public void update(boolean show,long now,long exitNanos,boolean animate){
        if(!animate){initialized=true;wanted=show;from=show?1:0;duration=0;changed=now;return;}
        if(!initialized){initialized=true;wanted=false;from=0;changed=now;duration=0;}
        if(wanted!=show){float current=alpha(now);wanted=show;from=current;changed=now;duration=show?220_000_000L:Math.max(1,exitNanos);}
    }
    public boolean closing(){return initialized&&!wanted;}
    public float progress(long now){return duration==0?1:Math.clamp((now-changed)/(float)duration,0,1);}
    public float alpha(long now){float t=progress(now);return wanted?from+(1-from)*(1-(float)Math.pow(1-t,3)):from*(1-t)*(1-t);}
    public boolean active(long now){return wanted||alpha(now)>.001f;}
    public float from(){return from;}
}
