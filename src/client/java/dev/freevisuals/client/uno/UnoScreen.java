package dev.freevisuals.client.uno;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class UnoScreen extends Screen {
 private final Screen parent;private int page,chosenColor,bots=1;private long refreshed;
 public UnoScreen(Screen parent){super(Component.literal("UNO"));this.parent=parent;}
 private int left(){return Math.max(10,width/2-260);}private int span(){return Math.min(520,width-20);}
 private void button(String text,int x,int y,int w,Runnable action,boolean enabled){var b=addRenderableWidget(Button.builder(Component.literal(text),v->action.run()).bounds(x,y,w,22).build());b.active=enabled;}
 protected void init(){int x=left(),w=span(),y=45;boolean on=FreeVisualsClient.CONFIG.enabled("uno");button("UNO: "+(on?"включено":"выключено"),x,y,w,()->{FreeVisualsClient.CONFIG.toggle("uno");FreeVisualsClient.safeSave();rebuildWidgets();},true);y+=32;
  if(UnoRoom.invitation()!=null){button("Принять приглашение",x,y,w/2-4,UnoRoom::accept,on);button("Отклонить",x+w/2+4,y,w/2-4,UnoRoom::decline,true);y+=32;}
  boolean playing=UnoRoom.game()!=null||UnoRoom.guest()!=null||UnoRoom.online();
  if(!playing){button("Боты: "+bots,x,y,w/3-4,()->{bots=bots%3+1;rebuildWidgets();},true);button("Играть с ботами",x+w/3+4,y,w-w/3-4,()->{UnoRoom.solo(bots);rebuildWidgets();},on);y+=33;
   var rooms=FreeVisualsClient.ROOMS;if(rooms!=null&&rooms.connected()){for(var member:rooms.members()){if(minecraft.player!=null&&member.id().equals(minecraft.player.getUUID()))continue;boolean eligible=UnoRoom.eligible(member.id());String name=dev.freevisuals.client.StreamerMode.displayName(member.name());button("Пригласить "+name+(eligible?"":" · UNO выключен"),x,y,w,()->UnoRoom.invite(member.id()),on&&eligible);y+=27;if(y>height-90)break;}}
  }else{
   for(int i=0;i<4;i++){int color=i;button((chosenColor==i?"[ ":"")+UnoGame.colorName(i)+(chosenColor==i?" ]":""),x+i*(w/4),y,w/4-4,()->{chosenColor=color;rebuildWidgets();},true);}y+=57;
   List<Integer> hand=UnoRoom.hand();int per=8,start=page*per;if(start>=hand.size())page=0;start=page*per;int cardW=Math.max(24,(w-7*4)/8);for(int i=0;i<per&&start+i<hand.size();i++){int card=hand.get(start+i);String label=(card<52?new String[]{"R ","Y ","G ","B "}[card/13]:"")+UnoGame.label(card);button(label,x+i*(cardW+4),y,cardW,()->UnoRoom.play(card,chosenColor),UnoRoom.playable(card));}y+=32;
   button("Пред.",x,y,w/4-4,()->{page=Math.max(0,page-1);rebuildWidgets();},page>0);button("Взять карту",x+w/4,y,w/2-4,()->UnoRoom.play(-1,chosenColor),UnoRoom.myTurn());button("След.",x+w*3/4,y,w/4,()->{page++;rebuildWidgets();},(page+1)*per<hand.size());y+=32;
   button("Завершить игру",x,y,w,()->{UnoRoom.finish(true);rebuildWidgets();},true);
  }
  button("Назад",x,height-33,w,this::onClose,true);refreshed=System.nanoTime();
 }
 public void tick(){if(System.nanoTime()-refreshed>500_000_000L)rebuildWidgets();}
 public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xED100D1B);int x=left(),w=span();g.drawString(font,"UNO · 2–4 участника",x,12,0xFFF0DFFF);g.drawString(font,font.plainSubstrByWidth(UnoRoom.status(),w),x,29,0xFFCDB9DD);boolean playing=UnoRoom.game()!=null||UnoRoom.guest()!=null;if(playing){int y=UnoRoom.invitation()!=null?153:121;g.drawString(font,font.plainSubstrByWidth(UnoRoom.table(),w),x,y,0xFFE7D4F4);g.drawString(font,"На столе: "+UnoGame.label(UnoRoom.top())+" · "+UnoGame.colorName(UnoRoom.color())+" · твои карты: "+UnoRoom.hand().size()+(UnoRoom.hand().size()==1?" · UNO!":""),x,y+16,UnoGame.rgb(UnoRoom.color()));}else if(FreeVisualsClient.ROOMS==null||!FreeVisualsClient.ROOMS.connected())g.drawString(font,"Для игры с другом войдите в одну комнату.",x,145,0xFFCDB9DD);super.render(g,mx,my,dt);}
 public void onClose(){minecraft.setScreen(parent);}public boolean isPauseScreen(){return false;}
}
