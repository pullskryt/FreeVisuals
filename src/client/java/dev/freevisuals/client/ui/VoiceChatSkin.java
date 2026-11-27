package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.HashMap;
import java.util.WeakHashMap;

/** Optional presentation adapter: no Voice Chat classes, audio state or packets are replaced. */
public final class VoiceChatSkin {
    private static final String PREFIX="de.maxhenkel.voicechat.gui.";
    private static final Map<Object,Float> hovers=new WeakHashMap<>();
    private static final Map<String,Object> iconKeys=new HashMap<>();
    private static boolean rendering;
    private static Screen owner;private static long entered,last;private static float dt=.016f;
    public record Bounds(int x,int y,int width,int height){}
    public static boolean isVoiceScreen(Object screen){return screen!=null&&screen.getClass().getName().startsWith(PREFIX);}
    public static boolean applies(Screen screen){return isVoiceScreen(screen)&&FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("voiceChatStyle");}
    public static boolean active(){return rendering&&applies(Minecraft.getInstance().screen);}
    public static void end(){rendering=false;}
    public static boolean imageButton(AbstractWidget widget){
        for(Class<?> type=widget.getClass();type!=null;type=type.getSuperclass())if(type.getName().equals(PREFIX+"widgets.ImageButton"))return true;
        return false;
    }
    private static Integer field(Object object,String name){
        for(Class<?> type=object.getClass();type!=null&&type.getName().startsWith(PREFIX);type=type.getSuperclass())try{Field f=type.getDeclaredField(name);f.setAccessible(true);return f.getInt(object);}catch(NoSuchFieldException ignored){}catch(ReflectiveOperationException|RuntimeException ignored){return null;}
        return null;
    }
    public static Bounds bounds(Screen screen){
        Integer x=field(screen,"guiLeft"),y=field(screen,"guiTop"),w=field(screen,"xSize"),h=field(screen,"ySize");
        if(w==null)w=field(screen,"contentWidth");if(h==null)h=field(screen,"contentHeight");
        if(x!=null&&y!=null&&w!=null&&h!=null&&w>0&&h>0)return new Bounds(x,y,w,h);
        int left=screen.width,right=0,top=screen.height,bottom=0;
        for(var child:screen.children())if(child instanceof AbstractWidget widget&&widget.visible){left=Math.min(left,widget.getX());top=Math.min(top,widget.getY());right=Math.max(right,widget.getRight());bottom=Math.max(bottom,widget.getBottom());}
        return right>left?new Bounds(left-8,Math.max(8,top-22),right-left+16,bottom-top+30):new Bounds(screen.width/2-130,screen.height/2-70,260,140);
    }
    private static float opacity(){return FreeVisualsClient.CONFIG.enabled("animations")?LaunchAnimation.ease((System.nanoTime()-entered)/240_000_000f):1;}
    public static void background(Screen screen,GuiGraphics graphics){
        rendering=applies(screen);if(!rendering)return;long now=System.nanoTime();if(owner!=screen){owner=screen;entered=now;hovers.clear();iconKeys.clear();}dt=last==0?.016f:Math.min(.05f,(now-last)/1e9f);last=now;MenuSkin.enter(screen);
        Bounds b=bounds(screen);
        GuiStyles.render(graphics,"voice_chat",0,0,r->{
            if(Minecraft.getInstance().level==null){r.backdrop((float)(now/1e9));r.capture((float)FreeVisualsClient.CONFIG.value("glassBlur"));}
            float open=opacity(),inset=(1-open)*4;r.opacity(open);
            r.panel(b.x-4+inset,b.y-4+inset,b.width+8-inset*2,b.height+8-inset*2,13,0);
            if(b.y>23){r.text("VOICE  /  FREEVISUALS",b.x+3,b.y-16,6.5f,0xFF000000|FreeVisualsClient.CONFIG.accent());}
        });
    }
    public static boolean panelTexture(Identifier id,float u,int width){return active()&&id.getNamespace().equals("voicechat")&&id.getPath().startsWith("textures/gui/")&&u==0&&width>32;}
    public static boolean buttonBackground(AbstractWidget widget,GuiGraphics graphics){
        if(!active())return false;int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();
        float hover=Motion.approach(hovers.getOrDefault(widget,0f),widget.active&&widget.isHoveredOrFocused()?1:0,16,dt);hovers.put(widget,hover);
        return GuiStyles.menuRegion(graphics,widget,x-2,y-2,w+4,h+4,r->{r.opacity(opacity()*(widget.active?1:.4f));r.glass(x,y,w,h,Math.min(8,h/2f),hover*.6f);r.solid(x,y,w,h,Math.min(8,h/2f),((int)(hover*90)<<24)|FreeVisualsClient.CONFIG.accent(),.7f);});
    }
    public static int textColor(int color){int red=color>>16&255,green=color>>8&255,blue=color&255;return active()&&red<100&&green<100&&blue<100?(color&0xFF000000)|0xEDE2FA:color;}
    public static boolean icon(GuiGraphics graphics,Identifier id,int x,int y,int w,int h,boolean selected){
        if(!active()||!id.getNamespace().equals("voicechat")||!knownIcon(id.getPath()))return false;
        return GuiStyles.menuRegion(graphics,iconKeys.computeIfAbsent(id.getPath()+"_"+x+"_"+y,key->new Object()),x,y,w,h,r->{r.opacity(opacity());drawIcon(r,id.getPath(),x,y,Math.min(w,h),selected,0xFF000000|FreeVisualsClient.CONFIG.accent());});
    }
    public static boolean knownIcon(String path){return switch(path){case "icons/microphone_button","icons/speaker_button","icons/hide_button","icons/record_button","icons/adjust_volumes"->true;default->false;};}
    public static void drawIcon(GlassRenderer r,String path,float x,float y,float size,boolean selected,int accent){
        float s=size/16;int color=selected?accent:0xFFEADFF8;
        switch(path){
            case "icons/microphone_button"->{r.solid(x+6*s,y+2*s,4*s,8*s,2*s,color,1.1f*s);r.line(x+3*s,y+7*s,x+3*s,y+10*s,s,color);r.line(x+3*s,y+10*s,x+8*s,y+13*s,s,color);r.line(x+8*s,y+13*s,x+13*s,y+10*s,s,color);r.line(x+13*s,y+10*s,x+13*s,y+7*s,s,color);r.line(x+8*s,y+13*s,x+8*s,y+15*s,s,color);}
            case "icons/speaker_button"->{r.solid(x+1*s,y+6*s,4*s,5*s,s,color);r.line(x+5*s,y+6*s,x+9*s,y+3*s,1.2f*s,color);r.line(x+9*s,y+3*s,x+9*s,y+13*s,1.2f*s,color);r.line(x+9*s,y+13*s,x+5*s,y+10*s,1.2f*s,color);r.line(x+12*s,y+5*s,x+14*s,y+8*s,s,color);r.line(x+14*s,y+8*s,x+12*s,y+11*s,s,color);}
            case "icons/hide_button"->{for(int i=0;i<20;i++){double a=i*Math.PI*2/20,b=(i+1)*Math.PI*2/20;r.line(x+(8+(float)Math.cos(a)*7)*s,y+(8+(float)Math.sin(a)*4)*s,x+(8+(float)Math.cos(b)*7)*s,y+(8+(float)Math.sin(b)*4)*s,s,color);}r.solid(x+6*s,y+6*s,4*s,4*s,2*s,color);}
            case "icons/record_button"->r.solid(x+4*s,y+4*s,8*s,8*s,selected?2*s:4*s,selected?0xFFFF769B:color);
            case "icons/adjust_volumes"->{for(int i=0;i<3;i++){float xx=x+(3+i*5)*s;r.line(xx,y+2*s,xx,y+14*s,s,color);r.solid(xx-2*s,y+(4+i%2*5)*s,4*s,3*s,s,color);}}
            default->{}
        }
        if(selected&&!path.equals("icons/record_button"))r.line(x+2*s,y+14*s,x+14*s,y+2*s,1.5f*s,color);
    }
    private VoiceChatSkin(){}
}
