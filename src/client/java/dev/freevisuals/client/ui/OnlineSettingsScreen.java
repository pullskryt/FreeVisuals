package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class OnlineSettingsScreen extends Screen {
 private final Screen parent;private EditBox endpoint;private String feedback="";
 public OnlineSettingsScreen(Screen parent){super(Component.literal("Онлайн · FreeVisuals"));this.parent=parent;}
 private int panelWidth(){return Math.min(390,width-28);}private int left(){return (width-panelWidth())/2;}private int top(){return Math.max(20,(height-310)/2);}
 @Override protected void init(){int x=left(),y=top(),w=panelWidth();var service=FreeVisualsClient.ONLINE;String old=endpoint==null?(service==null?"":service.endpoint()):endpoint.getValue();
 endpoint=addRenderableWidget(new EditBox(font,x+22,y+75,w-44,20,Component.literal("HTTPS-адрес сервиса")));endpoint.setBordered(false);endpoint.setMaxLength(256);endpoint.setValue(old);
 String[] keys={"onlineBadge","onlineCosmetics"},labels={"Крылышки возле ника","Показывать чужую косметику"};for(int i=0;i<keys.length;i++){String key=keys[i],label=labels[i];addRenderableWidget(Button.builder(Component.literal(label+state(key)),b->{FreeVisualsClient.CONFIG.toggle(key);b.setMessage(Component.literal(label+state(key)));FreeVisualsClient.safeSave();}).bounds(x+18,y+115+i*29,w-36,23).build());}
 addRenderableWidget(Button.builder(Component.literal("Дальность −"),b->range(-4)).bounds(x+18,y+176,(w-42)/2,23).build());addRenderableWidget(Button.builder(Component.literal("Дальность +"),b->range(4)).bounds(x+24+(w-42)/2,y+176,(w-42)/2,23).build());
 addRenderableWidget(Button.builder(Component.literal("Сохранить и включить"),b->{try{if(service==null)throw new IllegalStateException();service.endpoint(endpoint.getValue());FreeVisualsClient.CONFIG.set("online",1);FreeVisualsClient.safeSave();feedback="Сохранено · подключение в фоне";}catch(Exception error){feedback="Проверь HTTPS-адрес сервиса";}}).bounds(x+18,y+217,w-116,25).build());
 addRenderableWidget(Button.builder(Component.literal("Готово"),b->onClose()).bounds(x+w-90,y+217,72,25).build());addRenderableWidget(Button.builder(Component.literal("Выключить онлайн"),b->{FreeVisualsClient.CONFIG.set("online",0);FreeVisualsClient.safeSave();feedback="Онлайн выключен";}).bounds(x+18,y+250,w-36,23).build());setInitialFocus(endpoint);}
 private String state(String key){return FreeVisualsClient.CONFIG.enabled(key)?" · Вкл":" · Выкл";}
 private void range(int delta){var s=FreeVisualsClient.CONFIG;s.set("onlineRange",s.value("onlineRange")+delta);FreeVisualsClient.safeSave();feedback="Дальность косметики: "+s.integer("onlineRange")+" блоков";}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){int x=left(),y=top(),w=panelWidth();GuiStyles.render(g,"online_settings",0,0,r->{r.panel(x,y,w,310,22,.1f);r.heading("Онлайн",x+22,y+18,22,0xFFF4E9FF);r.text("Надетая косметика и значок FreeVisuals",x+23,y+48,9,0xFFC9B5DC);r.glass(x+17,y+68,w-34,32,11,.1f);String status=feedback.isEmpty()?(FreeVisualsClient.ONLINE==null?"Сервис не готов":FreeVisualsClient.ONLINE.status()):feedback;r.text(r.fit(status,w-44,9),x+22,y+287,9,0xFFD6B3FF);});super.render(g,mx,my,delta);}
 @Override public void onClose(){ClosingWindows.request(this,parent);}
}
