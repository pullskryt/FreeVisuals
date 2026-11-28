package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.gui.components.*;import net.minecraft.client.gui.screens.Screen;import net.minecraft.network.chat.Component;
public final class OnlineSettingsScreen extends Screen {
 private final Screen parent;private final long opened=System.nanoTime();private final java.util.Map<AbstractWidget,Integer> positions=new java.util.IdentityHashMap<>();
 public OnlineSettingsScreen(Screen parent){super(Component.literal("Онлайн"));this.parent=parent;}
 private int w(){return Math.min(430,width-24);}private int x(){return(width-w())/2;}private int y(){return Math.max(8,(height-320)/2);}
 protected void init(){positions.clear();int x=x(),y=y(),w=w();
  toggle("Обмен косметикой","online",x+18,y+104,w-36);toggle("Крылышки возле ника","onlineBadge",x+18,y+138,w-36);toggle("Чужая косметика","onlineCosmetics",x+18,y+172,w-36);
  addRenderableWidget(Button.builder(Component.literal("Дальность −"),b->range(-4)).bounds(x+18,y+211,(w-44)/2,25).build());
  addRenderableWidget(Button.builder(Component.literal("Дальность +"),b->range(4)).bounds(x+26+(w-44)/2,y+211,(w-44)/2,25).build());
  addRenderableWidget(Button.builder(Component.literal("Готово"),b->onClose()).bounds(x+18,y+277,w-36,25).build());
  for(var child:children())if(child instanceof AbstractWidget widget)positions.put(widget,widget.getY());
 }
 private void toggle(String title,String key,int x,int y,int w){addRenderableWidget(Button.builder(Component.literal(title+state(key)),b->{FreeVisualsClient.CONFIG.toggle(key);FreeVisualsClient.safeSave();b.setMessage(Component.literal(title+state(key)));}).bounds(x,y,w,26).build());}
 private String state(String key){return FreeVisualsClient.CONFIG.enabled(key)?" · Вкл":" · Выкл";}
 private void range(int d){var s=FreeVisualsClient.CONFIG;s.set("onlineRange",s.value("onlineRange")+d);FreeVisualsClient.safeSave();}
 public void render(GuiGraphics g,int mx,int my,float dt){int x=x(),y=y(),w=w();float a=FreeVisualsClient.CONFIG.enabled("animations")?Math.clamp((System.nanoTime()-opened)/220_000_000f,0,1):1;a=1-(1-a)*(1-a)*(1-a);final float opacity=a;int dy=Math.round((1-a)*18);positions.forEach((widget,base)->{widget.setY(base+dy);widget.setAlpha(opacity);});
  GuiStyles.render(g,"online_settings",0,dy,r->{r.opacity(opacity);r.panel(x,y,w,320,24,.1f);r.heading("Онлайн",x+22,y+18,23,0xFFF4E9FF);r.text("Косметика FreeVisuals · соединение автоматически",x+23,y+49,10,0xFFC9B5DC);r.glass(x+18,y+71,w-36,24,9,.05f);r.text(r.fit(FreeVisualsClient.ONLINE==null?"Подключение…":FreeVisualsClient.ONLINE.status(),w-52,9),x+26,y+78,9,0xFFD6B3FF);r.text("Дальность: "+FreeVisualsClient.CONFIG.integer("onlineRange")+" блоков",x+22,y+249,10,0xFFC9B5DC);r.opacity(1);});super.render(g,mx,my,dt);
 }
 public boolean isPauseScreen(){return false;}public void onClose(){ClosingWindows.request(this,parent);}
}
