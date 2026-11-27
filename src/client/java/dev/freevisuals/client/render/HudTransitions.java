package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.HudElement;
import dev.freevisuals.client.ui.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.*;
import java.util.*;
import java.util.function.BiConsumer;

/** Native GUI quads animate directly; GL HUDs allocate a small alpha snapshot only on exit. */
public final class HudTransitions {
    public static final class Track {
        final HudElement element;final HudVisibility motion=new HudVisibility();
        final List<Emission> saved=new ArrayList<>();ScreenRectangle bounds;long seen=-1;
        Track(HudElement element){this.element=element;}
    }
    private record Emission(int kind,Object value){}
    private static final class GlTrack {
        final HudVisibility motion=new HudVisibility();HudSystem.Placed last;BiConsumer<GlassRenderer,HudSystem.Placed> drawing;long seen=-1;boolean snapshot;
    }
    private static final Map<HudElement,Track> gui=new EnumMap<>(HudElement.class);
    private static final Map<HudElement,GlTrack> gl=new EnumMap<>(HudElement.class);
    private static final Map<Object,Track> tags=new IdentityHashMap<>();
    private static Track recording,converting;private static boolean replay;private static int mode;
    private static String privacy="";
    private static Object level;private static int width,height,generation=-1;private static long frame;
    public static void beginFrame(){
        frame++;tags.clear();recording=converting=null;mode=0;
        var c=Minecraft.getInstance();String nextPrivacy=dev.freevisuals.client.StreamerMode.active()+":"+FreeVisualsClient.CONFIG.enabled("streamerNickname")+":"+FreeVisualsClient.CONFIG.streamerNick;if(!privacy.equals(nextPrivacy)){reset();privacy=nextPrivacy;}if(generation!=ItemIcons.generation()||level!=c.level||width!=c.getWindow().getWidth()||height!=c.getWindow().getHeight()||c.player==null||c.screen instanceof HudEditorScreen){reset();generation=ItemIcons.generation();level=c.level;width=c.getWindow().getWidth();height=c.getWindow().getHeight();}
    }
    public static void reset(){for(var e:gl.entrySet())if(e.getValue().snapshot)GlassShards.begin("hud_"+e.getKey().name(),false);gui.clear();gl.clear();tags.clear();recording=converting=null;}
    private static boolean animate(){return FreeVisualsClient.CONFIG.enabled("animations");}
    private static long exit(HudElement element){return element==HudElement.TARGET?(long)(FreeVisualsClient.CONFIG.value("targetFade")*1_000_000):380_000_000L;}
    public static Scope gui(HudElement element,float x,float y,float w,float h,boolean editor){
        Track before=recording;if(editor){recording=null;return new Scope(before);}
        Track track=gui.computeIfAbsent(element,Track::new);track.seen=frame;track.bounds=new ScreenRectangle((int)Math.floor(x),(int)Math.floor(y),(int)Math.ceil(w),(int)Math.ceil(h));track.saved.clear();track.motion.update(true,System.nanoTime(),exit(element),animate());recording=track;return new Scope(before);
    }
    public static final class Scope implements AutoCloseable {private final Track previous;Scope(Track previous){this.previous=previous;}public void close(){recording=previous;}}
    public static void record(int kind,Object state){
        Track track=recording!=null?recording:converting;if(track==null)return;tags.put(state,track);if(recording!=null&&!replay)track.saved.add(new Emission(kind,state));
    }
    public static void conversion(int next){mode=next;converting=null;}
    public static void source(Object state,int expected){if(mode==expected)converting=tags.get(state);}
    public static GuiElementRenderState wrap(GuiElementRenderState state){var track=tags.get(state);return track==null||!animate()||!track.motion.closing()&&track.motion.alpha(System.nanoTime())>=.999f?state:new HudGuiElement(state,track.bounds,track.motion,System.nanoTime());}
    public static void endGuiFrame(GuiRenderState state){
        long now=System.nanoTime();for(var track:gui.values()){
            if(track.seen==frame)continue;track.motion.update(false,now,exit(track.element),animate());
            if(!track.motion.active(now)){track.saved.clear();continue;}
            recording=track;replay=true;try{for(var e:track.saved)switch(e.kind){case 0->state.submitGuiElement((GuiElementRenderState)e.value);case 1->state.submitItem((GuiItemRenderState)e.value);case 2->state.submitText((GuiTextRenderState)e.value);}}finally{recording=null;replay=false;}
        }
    }
    public static void draw(GlassRenderer r,HudSystem.Placed widget,BiConsumer<GlassRenderer,HudSystem.Placed> drawing){
        var element=widget.data().element();if(element==HudElement.TARGET||element==HudElement.NEAR||element==HudElement.MINI_INVENTORY)return;
        var track=gl.computeIfAbsent(element,k->new GlTrack());track.seen=frame;track.last=widget;track.drawing=drawing;
        if(track.snapshot){GlassShards.begin("hud_"+element.name(),false);track.snapshot=false;}
        long now=System.nanoTime();track.motion.update(true,now,exit(element),animate());float alpha=track.motion.alpha(now),pop=.96f+.04f*alpha;
        var b=widget.bounds();var animated=new HudSystem.Placed(widget.data(),new dev.freevisuals.client.config.HudPlacement.Rect(b.x()+b.w()*(1-pop)*.5f,b.y()+b.h()*(1-pop)*.5f+(1-alpha)*8,b.w()*pop,b.h()*pop),widget.scale()*pop);
        r.opacity(alpha);drawing.accept(r,animated);r.opacity(1);
    }
    public static boolean hasGl(){return !gl.isEmpty();}
    public static void endGl(GlassRenderer r){
        long now=System.nanoTime();for(var it=gl.entrySet().iterator();it.hasNext();){var entry=it.next();var track=entry.getValue();if(track.seen==frame)continue;
            track.motion.update(false,now,exit(entry.getKey()),animate());String key="hud_"+entry.getKey().name();
            if(!track.motion.active(now)){if(track.snapshot)GlassShards.begin(key,false);it.remove();continue;}
            var b=track.last.bounds();if(!track.snapshot){int texture=GuiStyles.captureHud(r,b.x()-3,b.y()-3,b.w()+6,b.h()+6,rr->track.drawing.accept(rr,track.last));GlassShards.layer(key,texture,width,height,b.x()-3,b.y()-3,b.w()+6,b.h()+6,track.motion.from());track.snapshot=true;}
            GlassShards.finish(key,b.x()-3,b.y()-3,b.w()+6,b.h()+6,track.motion.progress(now));
        }
    }
    private HudTransitions(){}
}
