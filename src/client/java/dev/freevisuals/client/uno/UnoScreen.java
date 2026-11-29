package dev.freevisuals.client.uno;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import dev.freevisuals.client.ui.VisualScreen;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

public final class UnoScreen extends VisualScreen {
 private int bots=1,page,roomPage;private Integer wild;private final Map<Integer,Float> lift=new HashMap<>();private long last=System.nanoTime();
 public UnoScreen(Screen parent){super(parent,"UNO");}
 private void play(int card){if(card>=52){wild=card;return;}UnoRoom.play(card,card/13);}
 protected void paint(GlassRenderer r){boolean on=FreeVisualsClient.CONFIG.enabled("uno");if(!on&&wild!=null)wild=null;boolean playing=UnoRoom.session().phase()==UnoSession.Phase.PLAYING;
  if(playing)game(r);else lobby(r,on);
  if(wild!=null)colorPicker(r);
 }
 private void lobby(GlassRenderer r,boolean on){
  var session=UnoRoom.session();boolean roomLobby=session.phase()==UnoSession.Phase.LOBBY;
  box(r,28,108,552,466);
  if(roomLobby){heading(r,session.host()?"Твоё лобби":"Лобби комнаты",52,132);text(r,"До четырёх игроков · свободные места можно отдать ботам",52,170,13,MUTED);
   var seats=session.lobbySeats();for(int i=0;i<seats.size();i++){var seat=seats.get(i);float y=210+i*48;text(r,(i+1)+"   "+dev.freevisuals.client.StreamerMode.displayName(seat.name()),52,y,15,TEXT);text(r,seat.bot()?"бот":seat.id().equals(session.self())?"ты":i==0?"хост":"готов",443,y+2,12,MUTED);}
   if(session.host()){text(r,"Ботов: "+session.botCount(),52,429,14,MUTED);button(r,"lessBots","−",52,463,58,40,()->session.setBots(session.botCount()-1),session.botCount()>0);button(r,"moreBots","+",122,463,58,40,()->session.setBots(session.botCount()+1),session.lobbySeats().size()+session.invitations().size()<4);button(r,"startRoom","Начать партию",202,463,354,40,()->{session.start();page=0;},session.canStart());text(r,session.invitations().isEmpty()?"Все за столом? Можно начинать.":"Дождись ответов или отмени приглашения справа",52,532,12,MUTED);}
   else {text(r,"Хост выбирает состав и запускает партию",52,437,14,MUTED);button(r,"leaveLobby","Покинуть лобби",52,482,504,40,()->UnoRoom.finish(true),true);}
  }else{heading(r,"Соберём партию?",52,132);text(r,"Боты или друзья из комнаты · 2–4 участника",52,170,14,MUTED);
   UnoCards.draw(r,7,ox+142,oy+230,90,135,false,false);UnoCards.draw(r,25,ox+238,oy+214,100,150,false,false);UnoCards.draw(r,42,ox+344,oy+230,90,135,false,false);
   text(r,"Сколько ботов за столом",52,408,13,MUTED);for(int i=1;i<=3;i++){int n=i;button(r,"bots"+i,(bots==i?"[ ":"")+i+(bots==i?" ]":""),52+(i-1)*80,440,68,42,()->bots=n,true);}button(r,"solo","Начать с ботами",310,440,246,42,()->{UnoRoom.solo(bots);page=0;},on);text(r,"108 карт · взятие карты завершает ход",52,524,12,MUTED);}
  toggle(r,"uno","Приглашения UNO","Включи на всех клиентах с этой сборкой",602,108,330);box(r,602,194,330,380);heading(r,"За одним столом",622,217);
  if(UnoRoom.invitation()!=null){text(r,"Тебя приглашают в лобби",622,262,14,TEXT);button(r,"accept","Принять",622,312,138,44,UnoRoom::accept,on);button(r,"decline","Отклонить",774,312,138,44,UnoRoom::decline,true);}
  else if(roomLobby&&!session.host()){text(r,"Все участники видны слева",622,264,13,MUTED);text(r,"Раздачу начнёт хост",622,296,13,MUTED);}
  else {var rooms=FreeVisualsClient.ROOMS;if(rooms==null||!rooms.connected()){text(r,"Войдите в одну комнату",622,263,14,TEXT);text(r,"Участники появятся здесь",622,292,13,MUTED);button(r,"rooms","Открыть комнаты",622,358,290,42,()->minecraft.setScreen(new dev.freevisuals.client.ui.RoomsScreen(this)),true);}else{var members=rooms.members().stream().filter(m->!m.id().equals(session.self())).toList();roomPage=Math.min(roomPage,Math.max(0,(members.size()-1)/4));for(int i=0;i<4&&roomPage*4+i<members.size();i++){var m=members.get(roomPage*4+i);boolean pending=session.invitations().stream().anyMatch(inv->inv.id().equals(m.id()));boolean seated=session.seats().stream().anyMatch(seat->seat.id().equals(m.id()));String suffix=pending?" · отменить":seated?" · в лобби":UnoRoom.eligible(m.id())?" · пригласить":" · недоступен";button(r,"invite"+i,dev.freevisuals.client.StreamerMode.displayName(m.name())+suffix,622,260+i*51,290,42,()->{if(pending)session.cancelInvite(m.id());else UnoRoom.invite(m.id());},on&&(pending||session.canInvite(m.id(),System.nanoTime())));}if(members.isEmpty())text(r,"В комнате пока только ты",622,268,13,MUTED);button(r,"roomPrev","Пред.",622,482,138,36,()->roomPage=Math.max(0,roomPage-1),roomPage>0);button(r,"roomNext","След.",774,482,138,36,()->roomPage++, (roomPage+1)*4<members.size());}}
  if(roomLobby&&session.host())button(r,"closeLobby","Закрыть лобби",622,530,290,30,()->UnoRoom.finish(true),true);
  text(r,r.fit(UnoRoom.status(),870,12),28,588,12,MUTED);
 }
 private void game(GlassRenderer r){long now=System.nanoTime();float dt=Math.min(.05f,(now-last)/1e9f);last=now;var session=UnoRoom.session();var state=session.view();
  if(state==null){box(r,28,108,904,466);heading(r,"Раздаём карты…",52,145);text(r,"Зашифрованная раздача приходит через комнату",52,190,14,MUTED);button(r,"end","Покинуть партию",52,270,300,42,()->UnoRoom.finish(true),true);return;}
  int opponents=state.counts().size()-1,slot=0;
  for(int n=0;n<state.counts().size();n++){if(n==state.self())continue;int count=state.counts().get(n);boolean turn=state.turn()==n&&state.winner()<0;float x=480-opponents*130+260*slot++;box(r,x,100,240,79);if(turn)r.solid(ox+x,oy+100,240,79,18,0xC0000000|(accent()&0xFFFFFF),1.2f);text(r,r.fit(dev.freevisuals.client.StreamerMode.displayName(session.nameAt(n)),132,14),x+18,114,14,TEXT);text(r,count+" карт"+(turn?" · ходит":""),x+18,144,12,MUTED);for(int k=0;k<Math.min(4,count);k++)UnoCards.draw(r,0,ox+x+160+k*10,oy+114,26,40,true,false);}
  r.glass(ox+200,oy+194,560,204,100,.04f);text(r,state.winner()>=0?"Партия завершена":UnoRoom.myTurn()?"Твой ход":"Ожидаем ход",28,212,17,TEXT);text(r,UnoGame.colorName(UnoRoom.color()),28,244,13,UnoGame.rgb(UnoRoom.color()));
  UnoCards.draw(r,0,ox+344,oy+221,88,130,true,false);button(r,"draw","Взять карту",292,363,190,36,()->UnoRoom.play(-1,0),UnoRoom.myTurn()&&wild==null);UnoCards.draw(r,UnoRoom.top(),ox+478,oy+211,98,145,false,true);
  button(r,"end","Завершить",782,212,150,36,()->{UnoRoom.finish(true);wild=null;},true);if(state.winner()>=0)button(r,"rematch","Реванш",782,261,150,36,()->{if(session.online())session.rematch();else UnoRoom.solo(bots);page=0;},!session.online()||session.host());text(r,"Твои карты",28,409,15,TEXT);text(r,UnoRoom.hand().size()+" карт"+(UnoRoom.hand().size()==1?" · UNO!":""),790,410,13,MUTED);
  var hand=UnoRoom.hand();int capacity=12;page=Math.min(page,Math.max(0,(hand.size()-1)/capacity));int count=Math.min(capacity,hand.size()-page*capacity),step=68,start=480-count*step/2;
  for(int i=0;i<count;i++){int index=page*capacity+i,card=hand.get(index);float x=start+i*step;boolean hot=mx>=x&&mx<x+62&&my>=446&&my<554,valid=UnoRoom.playable(card);float rise=Motion.approach(lift.getOrDefault(index,0f),hot&&valid?14:0,18,dt);lift.put(index,rise);r.opacity(valid?1:.54f);UnoCards.draw(r,card,ox+x,oy+448-rise,62,96,false,valid);r.opacity(1);cardHit(r,"card"+i,x,448-rise,62,96,()->play(card),valid&&wild==null);}
  button(r,"previousHand","Пред.",28,559,110,32,()->page=Math.max(0,page-1),page>0);text(r,(page+1)+" / "+Math.max(1,(hand.size()+capacity-1)/capacity),158,568,12,MUTED);button(r,"nextHand","След.",222,559,110,32,()->page++, (page+1)*capacity<hand.size());text(r,r.fit(UnoRoom.table(),570,12),362,568,12,MUTED);
 }
 private void cardHit(GlassRenderer r,String id,float x,float y,float w,float h,Runnable action,boolean active){hit(id,x,y,w,h,action,active);}
 private void colorPicker(GlassRenderer r){blockInput();r.solid(ox,oy,W,H,26,0x85080C12);box(r,212,192,536,260);heading(r,"Выбери следующий цвет",240,217);for(int i=0;i<4;i++){int color=i;float x=240+i*118;r.solid(ox+x,oy+270,104,92,14,UnoGame.rgb(i));r.centeredText(UnoGame.colorName(i),ox+x,oy+300,104,32,13,0xFFFFFFFF);hit("color"+i,x,270,104,92,()->{UnoRoom.play(wild,color);wild=null;},true);}button(r,"colorCancel","Отмена",240,391,480,36,()->wild=null,true);}
 @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){if(wild!=null&&event.key()==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){wild=null;return true;}return super.keyPressed(event);}
 @Override public void onClose(){wild=null;super.onClose();}
}
