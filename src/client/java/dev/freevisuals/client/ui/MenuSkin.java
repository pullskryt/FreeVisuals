package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import java.util.*;

/** Glass presentation over real Minecraft widgets, lists and their existing actions. */
public final class MenuSkin {
    private static final Map<Object,Float> hover=new WeakHashMap<>();
    private static Object owner;private static long entered,last;private static float dt=.016f;
    public static boolean enabled(){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("customFrontMenu");}
    public static boolean applies(Screen screen){
        if(screen instanceof VisualScreen)return false;
        if(screen instanceof RoomsScreen||screen instanceof OnlineSettingsScreen||screen instanceof AudioSettingsScreen||screen instanceof MemberAudioScreen||screen instanceof WaypointsScreen)return false;
        if(VoiceChatSkin.isVoiceScreen(screen))return VoiceChatSkin.applies(screen);
        if(screen instanceof PresenceSettingsScreen||screen instanceof StreamerSettingsScreen||screen instanceof FakePlayerScreen||screen instanceof ItemPickerScreen)return FreeVisualsClient.CONFIG!=null;
        if(!enabled()||screen==null||screen instanceof GlassScreen||screen instanceof HudEditorScreen||screen instanceof TitleScreen)return false;
        if(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>||screen instanceof net.minecraft.client.gui.screens.ChatScreen||screen instanceof net.minecraft.client.gui.screens.DeathScreen||screen instanceof net.minecraft.client.gui.screens.PauseScreen)return false;
        // Minecraft class names are remapped in a release JAR; use real types, never package-name strings.
        return Minecraft.getInstance().level==null||screen instanceof FreeTitleScreen||screen instanceof PresenceSettingsScreen||screen instanceof StreamerSettingsScreen||screen instanceof FakePlayerScreen||screen instanceof ItemPickerScreen||screen.getClass().getName().startsWith("ru.vidtu.ias.screen.")||screen instanceof net.minecraft.client.gui.screens.options.OptionsScreen||screen instanceof net.minecraft.client.gui.screens.options.OptionsSubScreen||screen instanceof net.minecraft.client.gui.screens.AlertScreen||screen instanceof net.minecraft.client.gui.screens.ConfirmScreen||screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen||screen instanceof net.minecraft.client.gui.screens.ConnectScreen||screen instanceof net.minecraft.client.gui.screens.ProgressScreen;
    }
    static void enter(Screen screen){long now=System.nanoTime();if(owner!=screen){owner=screen;entered=now;hover.clear();}dt=last==0?.016f:Math.min(.05f,(now-last)/1e9f);last=now;}
    public static float openness(){if(!FreeVisualsClient.CONFIG.enabled("animations"))return 1;float value=LaunchAnimation.ease((System.nanoTime()-entered)/260_000_000f);if(owner instanceof FreeTitleScreen title)value*=title.leaving();return value;}
    public static boolean background(Screen screen,GuiGraphics g){
        if(VoiceChatSkin.applies(screen))return true;
        if(!applies(screen))return false;enter(screen);
        return GuiStyles.render(g,"front_background",0,0,r->{
            float w=g.guiWidth(),h=g.guiHeight(),time=(float)(System.nanoTime()/1e9);
            if(screen instanceof FreeTitleScreen){r.backdrop(time);}else{r.solid(0,0,g.guiWidth(),g.guiHeight(),0,0x550C1118);}r.capture(16);
            if(screen instanceof FreeTitleScreen){LaunchAnimation.title();title(r,w,h,LaunchAnimation.dockTime(),openness(),Minecraft.getInstance().getUser().getName());}
            else{
                r.opacity(openness());r.glass(8,5,w-16,23,10,0);WingLogo.draw(r,22,16,24,1,0,accent());r.text("FREEVISUALS",39,11,7,0xFFE7DCF4);r.text(dev.freevisuals.client.Edition.LEGIT?"LEGIT":"STANDARD",w-41,11,7,accent());
                if(screen instanceof net.minecraft.client.gui.screens.ConnectScreen||screen instanceof net.minecraft.client.gui.screens.ProgressScreen)WingLogo.draw(r,w/2,h*.57f,85,1,(float)Math.sin(time*3)*.2f,accent());
                for(var child:screen.children())if(child instanceof AbstractSelectionList<?> list)r.glass(list.getX()+5,list.getY(),list.getWidth()-10,list.getHeight(),11,0);
                if(Minecraft.getInstance().level==null)r.text("Свобода в деталях.",12,h-11,6,0xFFAFA3C0);
            }
        });
    }
    public static void title(GlassRenderer r,float w,float h,float seconds,float alpha,String user){
        float dock=FreeVisualsClient.CONFIG.enabled("menuIntro")?LaunchAnimation.ease(seconds/1.15f):1;
        float logoY=h*.47f+(h*.245f-h*.47f)*dock,size=150+(69-150)*dock;
        r.opacity(alpha);WingLogo.draw(r,w/2,logoY,size,1,(float)Math.sin(dock*Math.PI)*.85f,accent());
        r.opacity(alpha*dock);r.centeredText("FreeVisuals",0,h*.31f,w,33,26,0xFFF5EDFF);r.centeredText((dev.freevisuals.client.Edition.LEGIT?"LEGIT":"STANDARD")+"  /  MINECRAFT 1.21.11",0,h*.31f+33,w,14,7,0xFFBCA8D6);
        r.glass(w/2-166,h*.5f-12,332,104,18,0);r.centeredText("Свобода в деталях.",0,h*.5f+106,w,15,8,0xFFB7A6CD);r.text("FABRIC  /  FREEVISUALS",13,h-15,6,0xFFB5A5C8);
        r.text(user,w-13-r.textWidth(user,7),h-16,7,0xFFE7DBF6);
    }
    public static boolean widget(AbstractWidget widget,GuiGraphics g,Double slider){
        var screen=Minecraft.getInstance().screen;if(widget instanceof ItemSlotButton)return false;if(!applies(screen))return false;
        if(VoiceChatSkin.applies(screen)&&slider==null)return false;
        int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();boolean focused=widget.isHoveredOrFocused()&&widget.active;
        float value=hover.getOrDefault(widget,0f);value=Motion.approach(value,focused?1:0,15,dt);hover.put(widget,value);float glow=value;
        return GuiStyles.menuRegion(g,widget,x-2,y-2,w+4,h+4,r->{float intro=screen instanceof FreeTitleScreen&&FreeVisualsClient.CONFIG.enabled("menuIntro")?LaunchAnimation.ease((LaunchAnimation.dockTime()-.45f)/.4f):1;r.opacity(openness()*intro*(widget.active?1:.4f));r.glass(x,y,w,h,Math.min(10,h/2f),glow*.6f);r.solid(x,y,w,h,Math.min(10,h/2f),((int)(glow*65)<<24)|(accent()&0xFFFFFF),.6f);
            if(slider!=null){float xx=x+5+(w-10)*slider.floatValue();r.solid(x+5,y+h-4,w-10,1,1,0x30FFFFFF);r.solid(x+5,y+h-4,Math.max(1,xx-x-5),1,1,accent());r.solid(xx-2,y+h-6,4,4,2,accent());}
            String label=r.fit(widget.getMessage().getString(),w-10,Math.min(8,h*.42f));r.centeredText(label,x+4,y,w-8,h,Math.min(8,h*.42f),0xFFF2E8FB);
        });
    }
    public static boolean selection(GuiGraphics g,Object key,int x,int y,int w,int h){
        if(!applies(Minecraft.getInstance().screen))return false;
        return GuiStyles.menuRegion(g,key,x,y,w,h,r->{r.opacity(openness());r.glass(x,y,w,h,7,.15f);r.solid(x,y,w,h,7,0x70000000|(accent()&0xFFFFFF),.8f);});
    }
    public static boolean loading(GuiGraphics g,float progress,String message,float opacity){
        if(!enabled())return false;LaunchAnimation.loading();
        return GuiStyles.render(g,"front_loading",0,0,r->{float w=g.guiWidth(),h=g.guiHeight(),t=LaunchAnimation.loadTime();r.backdrop((float)(System.nanoTime()/1e9));r.capture(16);r.opacity(opacity);float morph=LaunchAnimation.ease((t-.15f)/.9f);WingLogo.draw(r,w/2,h*.44f,150,morph,(float)Math.sin(t*4)*.35f*morph,accent());r.centeredText("FreeVisuals",0,h*.58f,w,26,21,0xFFF4EAFE);r.centeredText(message,0,h*.58f+30,w,15,8,0xFFBEACD5);r.glass(w/2-100,h*.74f,200,7,4,0);r.solid(w/2-97,h*.74f+2,194*Math.clamp(progress,0,1),3,2,accent());});
    }
    private static int accent(){return 0xFF000000|FreeVisualsClient.CONFIG.accent();}
    private MenuSkin(){}
}
