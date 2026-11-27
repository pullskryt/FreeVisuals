package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
public final class StreamerSettingsScreen extends Screen {
 private final Screen parent;private EditBox nickname;private long opened=System.nanoTime();private String feedback="";
 public StreamerSettingsScreen(Screen parent){super(Component.literal("Streamer Mode"));this.parent=parent;}
 public static void open(Screen parent){Minecraft.getInstance().setScreen(new StreamerSettingsScreen(parent));}
 private int panelWidth(){return Math.min(390,width-28);}private int left(){return (width-panelWidth())/2;}private int top(){return Math.max(34,(height-282)/2);}
 @Override protected void init(){int x=left(),y=top(),w=panelWidth();String old=nickname==null?FreeVisualsClient.CONFIG.streamerNick:nickname.getValue();
 nickname=addRenderableWidget(new EditBox(font,x+23,y+85,w-46,20,Component.literal("Ник для стрима")));nickname.setBordered(false);nickname.setMaxLength(28);nickname.setValue(old);nickname.setTextColor(0xFFEFE3FF);
 String[] keys={"streamerPasswords","streamerNickname","streamerDiscord"},labels={"Скрывать пароли","Заменять только мой ник","Скрывать Discord-активность"};
 for(int i=0;i<keys.length;i++){String key=keys[i],label=labels[i];addRenderableWidget(Button.builder(Component.literal(label+state(key)),b->{FreeVisualsClient.CONFIG.toggle(key);b.setMessage(Component.literal(label+state(key)));FreeVisualsClient.safeSave();}).bounds(x+18,y+121+i*29,w-36,23).build());}
 addRenderableWidget(Button.builder(Component.literal("Сохранить и включить"),b->{FreeVisualsClient.CONFIG.streamerNick=nickname.getValue().strip();FreeVisualsClient.CONFIG.set("streamerMode",1);feedback=FreeVisualsClient.safeSave()?"Защита включена":"Не удалось сохранить";}).bounds(x+18,y+223,w-116,25).build());
 addRenderableWidget(Button.builder(Component.literal("Готово"),b->onClose()).bounds(x+w-90,y+223,72,25).build());setInitialFocus(nickname);}
 private String state(String key){return FreeVisualsClient.CONFIG.enabled(key)?"   ·   Вкл":"   ·   Выкл";}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void render(GuiGraphics g,int mx,int my,float delta){int x=left(),y=top(),w=panelWidth();GuiStyles.render(g,"streamer_settings",0,0,r->{float open=FreeVisualsClient.CONFIG.enabled("animations")?LaunchAnimation.ease((System.nanoTime()-opened)/260_000_000f):1;r.opacity(open);r.panel(x,y+(1-open)*9,w,282,21,.1f);r.heading("Streamer Mode",x+22,y+20,22,0xFFF4E9FF);r.text("Приватность во время трансляции",x+23,y+51,9,0xFFC9B5DC);r.glass(x+17,y+78,w-34,32,11,.1f);r.text(feedback.isEmpty()?"Ник для стрима · пусто — Streamer":feedback,x+23,y+260,8,0xFFD6B3FF);});super.render(g,mx,my,delta);}
 @Override public void tick(){ClosingWindows.tick(this);}
 @Override public void onClose(){FreeVisualsClient.CONFIG.streamerNick=nickname.getValue().strip();FreeVisualsClient.safeSave();ClosingWindows.request(this,parent);}
}
