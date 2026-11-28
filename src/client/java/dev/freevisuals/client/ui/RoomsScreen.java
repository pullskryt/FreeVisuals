package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.gui.components.*;import net.minecraft.client.gui.screens.Screen;import net.minecraft.network.chat.Component;
public final class RoomsScreen extends Screen {
 private final java.util.Map<AbstractWidget,Integer> positions=new java.util.IdentityHashMap<>();
 private final Screen parent;private GlassCodeBox code;private int memberPage;private long opened=System.nanoTime();
 public RoomsScreen(Screen parent){super(Component.literal("Комнаты"));this.parent=parent;}
 private int w(){return Math.min(520,width-24);}private int x(){return (width-w())/2;}private int y(){return Math.max(8,(height-400)/2);}
 protected void init(){positions.clear();int x=x(),y=y(),w=w();var rooms=FreeVisualsClient.ROOMS;
  code=addRenderableWidget(new GlassCodeBox(font,x+18,y+66,w-36,24));code.setMaxLength(32);code.setValue(rooms.code());
  button("Создать",x+18,y+100,(w-44)/2,()->{if(minecraft.player!=null){rooms.create(minecraft.player.getUUID(),minecraft.player.getGameProfile().name());code.setValue(rooms.code());}});
  button("Войти по коду",x+26+(w-44)/2,y+100,(w-44)/2,()->{if(minecraft.player!=null)rooms.join(code.getValue(),minecraft.player.getUUID(),minecraft.player.getGameProfile().name());});
  button("Скопировать код",x+18,y+131,(w-44)/2,()->minecraft.keyboardHandler.setClipboard(rooms.code()));
  button("Покинуть",x+26+(w-44)/2,y+131,(w-44)/2,rooms::leave);
  toggle("ПвП в комнате",x+18,y+172,(w-44)/2,rooms::pvp,()->rooms.pvp(!rooms.pvp()));
  button("Микрофон: Hold / Toggle",x+26+(w-44)/2,y+172,(w-44)/2,()->{var s=FreeVisualsClient.CONFIG;s.set("roomTalkMode",1-s.integer("roomTalkMode"));FreeVisualsClient.safeSave();minecraft.setScreen(new RoomsScreen(parent));});
  toggle("Голос · "+(FreeVisualsClient.CONFIG.integer("roomTalkMode")==0?"Hold B":"Toggle B"),x+18,y+203,(w-44)/2,rooms::voice,()->rooms.voice(!rooms.voice()));
  toggle("Микрофон выключен",x+26+(w-44)/2,y+203,(w-44)/2,rooms::muted,()->rooms.mute(!rooms.muted()));
  button("Поставить метку здесь",x+18,y+234,(w-44)/2,()->{if(minecraft.player!=null){var p=minecraft.player.position();rooms.mark(p.x,p.y,p.z);}});
  button("Аудиоустройства",x+26+(w-44)/2,y+234,(w-44)/2,()->minecraft.setScreen(new AudioSettingsScreen(this)));
  button("◀",x+18,y+334,40,()->memberPage=Math.max(0,memberPage-1));
  button("▶",x+w-58,y+334,40,()->memberPage=Math.min(5,memberPage+1));
  for(int i=0;i<3;i++){int row=i;var memberButton=addRenderableWidget(new GlassControl(x+18,y+282+i*17,w-36,16,()->{int index=memberPage*3+row;return index<rooms.members().size()?dev.freevisuals.client.StreamerMode.displayName(rooms.members().get(index).name())+" · "+rooms.devices().volume(rooms.members().get(index).id())+"%":"";},null,()->{int index=memberPage*3+row;if(index<rooms.members().size()){var member=rooms.members().get(index);minecraft.setScreen(new MemberAudioScreen(this,member.id(),member.name()));}}));}
  button("Большие метки",x+66,y+334,w-132,()->minecraft.setScreen(new WaypointsScreen(this)));
  button("UNO",x+18,y+365,(w-44)/2,()->minecraft.setScreen(new dev.freevisuals.client.uno.UnoScreen(this)));
  button("Готово",x+26+(w-44)/2,y+365,(w-44)/2,this::onClose);
  for(var child:children())if(child instanceof AbstractWidget widget)positions.put(widget,widget.getY());
 }
 private void button(String text,int x,int y,int w,Runnable action){addRenderableWidget(new GlassControl(x,y,w,24,()->text,null,action));}
 private void toggle(String text,int x,int y,int w,java.util.function.BooleanSupplier state,Runnable action){addRenderableWidget(new GlassControl(x,y,w,24,()->text,state,action));}
 public void render(GuiGraphics g,int mx,int my,float dt){int x=x(),y=y(),w=w();var rooms=FreeVisualsClient.ROOMS;float a=FreeVisualsClient.CONFIG.enabled("animations")?Math.clamp((System.nanoTime()-opened)/220_000_000f,0,1):1;a=1-(1-a)*(1-a)*(1-a);final float opacity=a;int dy=Math.round((1-a)*18);positions.forEach((widget,base)->{widget.setY(base+dy);widget.setAlpha(opacity);});GuiStyles.render(g,"rooms",0,dy,r->{r.opacity(opacity);r.panel(x,y,w,400,24,.1f);r.heading("Комнаты",x+22,y+18,23,0xFFF4E9FF);r.text("Пригласи друзей по коду · до 16 участников",x+23,y+48,10,0xFFC9B5DC);r.text(r.fit(rooms.status(),w-44,10),x+22,y+159,10,0xFFD6B3FF);r.text("B — "+(FreeVisualsClient.CONFIG.integer("roomTalkMode")==0?"держать":"переключить")+" голос · N — метка · !fvroom — чат",x+22,y+266,9,0xFFC9B5DC);code.paint(r,dy);for(var child:children())if(child instanceof GlassControl button&&positions.getOrDefault(button,0)>=y+282&&positions.getOrDefault(button,0)<=y+316)button.active=memberPage*3+(positions.get(button)-y-282)/17<rooms.members().size();for(var child:children())if(child instanceof GlassControl button)button.paint(r,mx,my,dy);r.opacity(1);});super.render(g,mx,my,dt);}
 public boolean isPauseScreen(){return false;}public void onClose(){ClosingWindows.request(this,parent);}
}
