package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;import dev.freevisuals.client.render.GuiStyles;import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.gui.screens.Screen;import net.minecraft.network.chat.Component;
public final class AudioSettingsScreen extends Screen {
 private final Screen parent;private final long opened=System.nanoTime();private final java.util.Map<GlassControl,Integer> controls=new java.util.IdentityHashMap<>();
 public AudioSettingsScreen(Screen parent){super(Component.literal("Звук комнаты"));this.parent=parent;}
 private int w(){return Math.min(490,width-24);}private int x(){return(width-w())/2;}private int y(){return Math.max(8,(height-286)/2);}
 protected void init(){controls.clear();var rooms=FreeVisualsClient.ROOMS;int x=x(),y=y(),w=w();
  button(x+18,y+82,w-36,()->"Микрофон: "+rooms.devices().label(true),()->rooms.changeDevice(true,1));
  button(x+18,y+143,w-36,()->"Динамики: "+rooms.devices().label(false),()->rooms.changeDevice(false,1));
  button(x+18,y+202,(w-44)/2,()->"Обновить устройства",rooms::refreshDevices);
  button(x+26+(w-44)/2,y+202,(w-44)/2,()->"Готово",this::onClose);
 }
 private void button(int x,int y,int w,java.util.function.Supplier<String> label,Runnable action){var button=addRenderableWidget(new GlassControl(x,y,w,28,label,null,action));controls.put(button,y);}
 public void render(GuiGraphics g,int mx,int my,float dt){int x=x(),y=y(),w=w();float a=FreeVisualsClient.CONFIG.enabled("animations")?Math.clamp((System.nanoTime()-opened)/220_000_000f,0,1):1;a=1-(1-a)*(1-a)*(1-a);int dy=Math.round((1-a)*18);final float opacity=a;controls.forEach((button,base)->button.setY(base+dy));
  GuiStyles.render(g,"room_audio",0,dy,r->{r.opacity(opacity);r.panel(x,y,w,286,24,.1f);r.heading("Звук комнаты",x+22,y+18,22,0xFFF4E9FF);r.text("Нажимай на устройство, чтобы выбрать следующее",x+22,y+49,10,0xFFC9B5DC);r.text("ВХОД",x+22,y+68,8,0xFFBD86FF);r.text("ВЫХОД",x+22,y+129,8,0xFFBD86FF);r.text("Выбор сохраняется · голос переподключается автоматически",x+22,y+182,9,0xFFC9B5DC);r.text(r.fit(FreeVisualsClient.ROOMS.status(),w-44,9),x+22,y+249,9,0xFFD6B3FF);for(var b:controls.keySet())b.paint(r,mx,my,dy);r.opacity(1);});super.render(g,mx,my,dt);
 }
 public boolean isPauseScreen(){return false;}public void onClose(){ClosingWindows.request(this,parent);}
}
