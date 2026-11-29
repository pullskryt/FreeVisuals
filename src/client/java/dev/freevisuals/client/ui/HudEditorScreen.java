package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Settings settings=FreeVisualsClient.CONFIG;
    private HudElement selected=HudElement.WATERMARK;
    private List<HudSystem.Placed> widgets=List.of();
    private final List<Button> buttons=new ArrayList<>();
    private float panelAlpha=1;private long panelFrame;private HudPlacement.Rect panelBounds;
    public float panelOpacity(){return panelAlpha;}
    private boolean dragging,dirty,closing;private long closeAt;
    private double offsetX,offsetY;
    private long lastChange;
    private String status="Перетаскивай элементы · колесо — масштаб · Alt — без привязки";
    private record Button(float x,float y,float w,float h,Runnable action){boolean contains(float mx,float my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    public HudEditorScreen(Screen parent){this(parent,HudElement.WATERMARK);}
    public HudEditorScreen(Screen parent,HudElement focus){super(Component.literal("Редактор HUD FreeVisuals"));this.parent=parent;this.selected=focus;settings.set(focus.option,1);if(focus.media()){settings.set("mediaHud",1);if(focus==HudElement.MEDIA){settings.mediaPrimaryEnabled=true;settings.set("mediaPrimaryHud",1);}}}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics graphics,int x,int y,float delta){}
    @Override public void render(GuiGraphics graphics,int x,int y,float delta){if(minecraft.level==null)renderPanorama(graphics,delta);}
    private float uiScale(){return Math.max(.65f,Math.min(1.6f,minecraft.getWindow().getWidth()/1150f));}
    private float physicalX(double x){return(float)(x*minecraft.getWindow().getWidth()/width);}
    private float physicalY(double y){return(float)(y*minecraft.getWindow().getHeight()/height);}
    private void changed(){dirty=true;lastChange=System.nanoTime();}
    @Override public void tick(){if(closing&&System.nanoTime()-closeAt>330_000_000L){FreeVisualsClient.safeSave();minecraft.setScreen(parent);return;}if(dirty&&System.nanoTime()-lastChange>300_000_000L){dirty=false;if(!FreeVisualsClient.safeSave())status="Не удалось сохранить: подробности в логе";}}
    @Override public void onClose(){FreeVisualsClient.safeSave();ClosingWindows.request(this,parent);}
    public void drawNative(GlassRenderer r){
        r.begin(1);r.capture((float)settings.value("glassBlur"));GlassShards.begin("hud_editor",closing);widgets=HudSystem.layout(r,true);for(var widget:widgets)HudSystem.drawPlaced(r,widget);
        float scale=uiScale(),vw=minecraft.getWindow().getWidth()/scale,vh=minecraft.getWindow().getHeight()/scale;r.projection(scale);
        int accent=0xFF000000|settings.accent();
        for(var widget:widgets){var rect=widget.bounds();boolean active=widget.data().element()==selected;if(active){r.solid(rect.x()/scale-3,rect.y()/scale-3,rect.w()/scale+6,rect.h()/scale+6,12,accent,1.2f);float labelY=rect.y()/scale-22;if(labelY<0)labelY=(rect.y()+rect.h())/scale+6;r.text(widget.data().element().title+" · "+Math.round(settings.placement(selected).scale()*100)+"%",rect.x()/scale+2,labelY,10,0xFFF6E8FF);}}
        if(dragging){r.line(vw/2,0,vw/2,vh,1/scale,0x48BD86FF);r.line(0,vh/2,vw,vh/2,1/scale,0x48BD86FF);}
        buttons.clear();float w=Math.min(vw-32,900),x=(vw-w)/2,y=16;
        var elements=Arrays.stream(HudElement.values()).filter(e->dev.freevisuals.client.Edition.allowed(e.option)&&(!e.media()||settings.hasMedia(e))).toList();int columns=Math.max(4,Math.min(7,(int)((w-32)/110))),rows=(elements.size()+columns-1)/columns;float panelHeight=73+rows*34;
        panelBounds=new HudPlacement.Rect(x*scale,y*scale,w*scale,panelHeight*scale);double[] mouseX={0},mouseY={0};GLFW.glfwGetCursorPos(minecraft.getWindow().handle(),mouseX,mouseY);double px=mouseX[0]*minecraft.getWindow().getWidth()/minecraft.getWindow().getScreenWidth(),py=mouseY[0]*minecraft.getWindow().getHeight()/minecraft.getWindow().getScreenHeight();var active=selectedWidget();boolean overlap=dragging&&active!=null&&HudPanelVisibility.overlaps(active.bounds(),panelBounds),hover=panelBounds.contains(px,py)&&widgets.stream().anyMatch(v->v.bounds().contains(px,py));boolean force=!dragging&&(FreeVisualsClient.down(GLFW.GLFW_KEY_LEFT_CONTROL)||FreeVisualsClient.down(GLFW.GLFW_KEY_RIGHT_CONTROL));float target=HudPanelVisibility.target(overlap,hover,force);long now=System.nanoTime();float dt=panelFrame==0?1:Math.min(.1f,(now-panelFrame)/1e9f);panelFrame=now;panelAlpha=settings.enabled("animations")?Motion.approach(panelAlpha,target,22,dt):target;r.opacity(panelAlpha);
        r.glass(x,y,w,panelHeight,23,0);r.text("Редактор HUD",x+19,y+12,17,0xFFF8EEFF);r.text(r.fit(status,w-255,9.5f),x+19,y+41,9.5f,0xFFEADAF5);
        button(r,x+w-228,y+12,112,30,"Сбросить всё",()->{settings.resetHud();changed();});button(r,x+w-106,y+12,88,30,"Готово",this::onClose);
        float chip=(w-32)/columns;for(int index=0;index<elements.size();index++){var element=elements.get(index);
            float xx=x+16+(index%columns)*chip,yy=y+70+(index/columns)*34;boolean enabled=settings.enabled(element.option);
            r.glass(xx,yy,chip-7,28,10,element==selected?.45f:0);
            r.solid(xx+8,yy+12,5,5,2.5f,enabled?accent:0x90CDB9E1,enabled?0:1);
            r.centeredText(r.fit(element.title,chip-30,10),xx+18,yy,chip-28,28,10,enabled?0xFFF0E1FC:0xBDDAC5E9);
            buttons.add(new Button(xx,yy,chip-7,28,()->{selected=element;settings.set(element.option,1);if(element.media()){settings.set("mediaHud",1);if(element==HudElement.MEDIA){settings.mediaPrimaryEnabled=true;settings.set("mediaPrimaryHud",1);}}changed();}));
        }
        r.opacity(1);if(panelAlpha<.35f)buttons.clear();
        String tip="Ctrl — показать панель · Стрелки — 1 px · Shift — 10 px · R — сброс элемента · Esc / R Shift — сохранить и выйти";float tw=r.textWidth(tip,10);r.glass((vw-tw-30)/2,vh-48,tw+30,32,16,0);r.centeredText(tip,(vw-tw-30)/2,vh-48,tw+30,32,10,0xFFEAD9F6);
            if(closing)GlassShards.finish("hud_editor",0,0,minecraft.getWindow().getWidth(),minecraft.getWindow().getHeight(),(System.nanoTime()-closeAt)/330_000_000f);
    }

    private void button(GlassRenderer r,float x,float y,float w,float h,String text,Runnable action){r.glass(x,y,w,h,h/2,0);r.centeredText(text,x,y,w,h,10,0xFFF4E6FF);buttons.add(new Button(x,y,w,h,action));}
    private HudSystem.Placed selectedWidget(){return widgets.stream().filter(w->w.data().element()==selected).findFirst().orElse(null);}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){
        if(event.button()!=0)return false;float px=physicalX(event.x()),py=physicalY(event.y()),scale=uiScale();
        boolean through=panelAlpha<.35f&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)==0;for(int i=through?-1:buttons.size()-1;i>=0;i--){var button=buttons.get(i);if(button.contains(px/scale,py/scale)){UiSounds.click();button.action.run();return true;}}
        for(int i=widgets.size()-1;i>=0;i--){var widget=widgets.get(i);if(widget.bounds().contains(px,py)){selected=widget.data().element();offsetX=px-widget.bounds().x();offsetY=py-widget.bounds().y();dragging=true;return true;}}
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        var widget=selectedWidget();if(!dragging||widget==null)return false;float px=physicalX(event.x()),py=physicalY(event.y());
        settings.place(selected,settings.placement(selected).moved(px-offsetX,py-offsetY,widget.bounds().w(),widget.bounds().h(),minecraft.getWindow().getWidth(),minecraft.getWindow().getHeight(),(event.modifiers()&GLFW.GLFW_MOD_ALT)==0));changed();return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){dragging=false;return true;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){var widget=selectedWidget();if(widget==null)return true;var p=settings.placement(selected);settings.place(selected,p.withScale(Math.round((p.scale()+vertical*.05)*20)/20.0));changed();return true;}
    @Override public boolean keyPressed(KeyEvent event){
        int key=event.key();if(key==GLFW.GLFW_KEY_ESCAPE||key==settings.menuKey){onClose();if(key==settings.menuKey&&parent instanceof GlassScreen screen)screen.onClose();return true;}
        if(key==GLFW.GLFW_KEY_R){if((event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)settings.resetHud();else settings.place(selected,selected.defaults());changed();return true;}
        if(key==GLFW.GLFW_KEY_TAB){var visible=Arrays.stream(HudElement.values()).filter(e->dev.freevisuals.client.Edition.allowed(e.option)&&(!e.media()||settings.hasMedia(e))).toList();selected=visible.get((visible.indexOf(selected)+1)%visible.size());settings.set(selected.option,1);if(selected.media()){settings.set("mediaHud",1);if(selected==HudElement.MEDIA){settings.mediaPrimaryEnabled=true;settings.set("mediaPrimaryHud",1);}}changed();return true;}
        var widget=selectedWidget();if(widget!=null){int step=(event.modifiers()&GLFW.GLFW_MOD_SHIFT)!=0?10:1;float dx=key==GLFW.GLFW_KEY_RIGHT?step:key==GLFW.GLFW_KEY_LEFT?-step:0,dy=key==GLFW.GLFW_KEY_DOWN?step:key==GLFW.GLFW_KEY_UP?-step:0;if(dx!=0||dy!=0){var b=widget.bounds();settings.place(selected,settings.placement(selected).moved(b.x()+dx,b.y()+dy,b.w(),b.h(),minecraft.getWindow().getWidth(),minecraft.getWindow().getHeight(),false));changed();return true;}}
        return super.keyPressed(event);
    }
}
