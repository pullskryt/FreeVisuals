package dev.freevisuals.client.uno;

import com.google.gson.*;
import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.*;

/** Host-authoritative 2–4 seat lobby and game. Pure state machine, independently testable per client. */
public final class UnoSession {
    public static final String PREFIX="!FVUNO2 ";
    public enum Phase { IDLE,INVITED,LOBBY,PLAYING }
    public enum NoticeType { INFO,SUCCESS,WARNING,ERROR,INVITE,TURN }
    public record Notice(NoticeType type,String title,String body){}
    public record Seat(UUID id,String name,boolean bot){}
    public record Invitation(UUID id,String name,long expires){}
    private record Out(String text,String kind,String target,int round,int revision){}
    private final UUID self;private final Consumer<Notice> notices;private final Random random;
    private final LinkedHashMap<UUID,String> members=new LinkedHashMap<>(),knownNames=new LinkedHashMap<>();
    private final Map<UUID,Long> eligible=new HashMap<>();
    private final LinkedHashMap<UUID,Invitation> invitations=new LinkedHashMap<>();
    private final Map<UUID,SecretKey> peerKeys=new HashMap<>();
    private final Deque<Out> out=new ArrayDeque<>();
    private final List<Seat> seats=new ArrayList<>();
    private final Map<Integer,String> chunks=new HashMap<>();
    private String room="",gameId="",status="Выбери ботов или собери лобби комнаты",pendingKey="";
    private Phase phase=Phase.IDLE;private UUID host,pending;private KeyPair keys;private SecretKey hostKey;
    private UnoGame game;private UnoWire.Snapshot view;private boolean enabled,waitingMove;
    private long lastPresence,lastSend,lastBot,invitationDeadline,lastMoveRequest,lastResync;
    private int bots,lobbyRevision,round,chunkRound=-1,chunkRevision=-1,chunkCount,moveRetries;
    public UnoSession(UUID self,Consumer<Notice> notices,Random random){this.self=Objects.requireNonNull(self);this.notices=Objects.requireNonNull(notices);this.random=random;}
    public UUID self(){return self;}public Phase phase(){return phase;}public boolean host(){return self.equals(host);}public boolean online(){return host!=null;}public UUID invitation(){return pending;}public String status(){return status;}public UnoGame game(){return game;}public UnoWire.Snapshot view(){return view;}public int round(){return round;}public int botCount(){return bots;}public boolean waitingMove(){return waitingMove;}public List<Seat> seats(){return List.copyOf(seats);}public List<Invitation> invitations(){return List.copyOf(invitations.values());}
    public boolean eligible(UUID id,long now){return members.containsKey(id)&&now-eligible.getOrDefault(id,Long.MIN_VALUE/2)<35_000_000_000L;}
    private void notice(NoticeType type,String title,String body){notices.accept(new Notice(type,title,body));}
    public void configure(boolean on,String room,Map<UUID,String> members,long now){
        if(!this.room.equals(room)){finish(false,"Комната изменилась");out.clear();eligible.clear();knownNames.clear();this.room=room;lastPresence=0;lastSend=0;}
        this.members.clear();this.members.putAll(members);members.forEach((id,name)->knownNames.put(id,clean(name)));if(knownNames.size()>64){knownNames.keySet().retainAll(members.keySet());}
        if(enabled&&!on){finish(true,"UNO выключен");presence(false);}enabled=on;
        if(on&&!room.isEmpty()&&(lastPresence==0||now-lastPresence>=10_000_000_000L)){presence(true);lastPresence=now;}
        eligible.keySet().removeIf(id->!members.containsKey(id));
        if(!on)return;
        if((phase==Phase.INVITED||phase==Phase.LOBBY&&!host()&&round==0)&&now>=invitationDeadline){finish(true,"Приглашение истекло");status="Приглашение истекло";notice(NoticeType.WARNING,"Приглашение истекло","Попроси отправить его снова");}
        if(online()&&!host()&&!members.containsKey(host)){finish(false,"Хост покинул комнату");notice(NoticeType.WARNING,"UNO завершена","Хост покинул комнату");}
        if(host()){
            var expired=new ArrayList<UUID>();invitations.forEach((id,invite)->{if(now>=invite.expires||!members.containsKey(id)||!eligible(id,now))expired.add(id);});for(UUID id:expired){invitations.remove(id);send("d",id,m->m.addProperty("why","Приглашение истекло"));notice(NoticeType.WARNING,"Нет ответа на приглашение",name(id));}
            for(var seat:new ArrayList<>(seats))if(!seat.id.equals(self)&&!seat.bot&&!members.containsKey(seat.id))departed(seat.id,"Игрок вышел из комнаты");
        }
        if(game!=null&&game.winner()<0&&game.turn()<seats.size()&&seats.get(game.turn()).bot&&now-lastBot>=850_000_000L){game.bot();lastBot=now;changed();}
        if(waitingMove&&now-lastMoveRequest>=6_000_000_000L&&now-lastResync>=6_000_000_000L){lastResync=now;if(moveRetries++<3)send("q",host,m->{});else{waitingMove=false;status="Нет ответа хоста · запроси состояние снова";notice(NoticeType.WARNING,"Ход ещё не подтверждён","Проверь соединение с комнатой");}}
    }
    private void presence(boolean on){if(room.isEmpty())return;var m=new JsonObject();m.addProperty("t","e");m.addProperty("on",on);enqueue(m,"e",null,-1,-1);}
    public void flush(long now,Predicate<String> transport){if(out.isEmpty()||now-lastSend<1_100_000_000L)return;var next=out.peekFirst();if(transport.test(next.text)){out.removeFirst();lastSend=now;}}
    public int queued(){return out.size();}
    private JsonObject message(String type,UUID to){var m=new JsonObject();m.addProperty("t",type);m.addProperty("g",gameId);if(to!=null)m.addProperty("to",UnoWire.compact(to));return m;}
    private void send(String type,UUID to,Consumer<JsonObject> body){var m=message(type,to);body.accept(m);enqueue(m,type,to,-1,-1);}
    private void enqueue(JsonObject m,String type,UUID to,int stateRound,int revision){if(room.isEmpty())return;String text=PREFIX+m;if(text.length()>256)throw new IllegalArgumentException("UNO relay frame exceeds 256 characters");String target=to==null?"":UnoWire.compact(to);if(type.equals("e")||type.equals("l"))out.removeIf(o->o.kind.equals(type));if(out.size()>=64){out.removeIf(o->o.kind.equals("e"));if(out.size()>=64){status="Очередь UNO занята · повтори действие";return;}}out.addLast(new Out(text,type,target,stateRound,revision));}
    public void solo(int bots){finish(true,"");this.bots=Math.clamp(bots,1,3);seats.add(new Seat(self,"Ты",false));for(int i=0;i<this.bots;i++)seats.add(bot(i));game=new UnoGame(seats.size(),random);phase=Phase.PLAYING;round=1;changed();status="Локальная партия · взятие карты завершает ход";notice(NoticeType.SUCCESS,"UNO началась",seats.size()+" участника за столом");}
    public boolean createLobby(){if(!enabled||room.isEmpty()){status="Включи UNO и войди в комнату";return false;}if(online())return host()&&phase==Phase.LOBBY;finish(true,"");host=self;keys=UnoWire.keyPair();gameId=UUID.randomUUID().toString().substring(0,8);seats.add(new Seat(self,name(self),false));bots=0;phase=Phase.LOBBY;status="Пригласи участников и запусти партию";broadcastLobby();return true;}
    public boolean canInvite(UUID id,long now){return enabled&&!room.isEmpty()&&eligible(id,now)&&!id.equals(self)&&pending==null&&(phase==Phase.IDLE||host()&&phase==Phase.LOBBY)&&seats.stream().noneMatch(s->s.id.equals(id))&&!invitations.containsKey(id)&&humans()+bots+invitations.size()<4;}
    public void invite(UUID id,long now){if(!canInvite(id,now)){status="Нет свободного места или UNO у игрока выключен";return;}if(phase==Phase.IDLE&&!createLobby())return;invitations.put(id,new Invitation(id,name(id),now+45_000_000_000L));send("i",id,m->m.addProperty("k",UnoWire.publicKey(keys)));status="Приглашение отправлено: "+name(id);notice(NoticeType.INFO,"Приглашение отправлено",name(id));}
    public void cancelInvite(UUID id){if(!host()||invitations.remove(id)==null)return;send("d",id,m->m.addProperty("why","Хост отменил приглашение"));}
    public void accept(){if(phase!=Phase.INVITED||pending==null||!enabled)return;try{host=pending;pending=null;keys=UnoWire.keyPair();hostKey=UnoWire.derive(keys,pendingKey);phase=Phase.LOBBY;seats.clear();seats.add(new Seat(host,name(host),false));seats.add(new Seat(self,"Ты",false));send("a",host,m->m.addProperty("k",UnoWire.publicKey(keys)));status="Ожидаем список участников от хоста";}catch(Exception e){finish(false,"Не удалось принять приглашение");notice(NoticeType.ERROR,"Ошибка приглашения","Попробуй принять новое приглашение");}}
    public void decline(){if(pending!=null)send("d",pending,m->m.addProperty("why","Приглашение отклонено"));reset();status="Приглашение отклонено";}
    public void setBots(int value){if(!host()||phase!=Phase.LOBBY)return;bots=Math.clamp(value,0,Math.max(0,4-humans()-invitations.size()));broadcastLobby();}
    public boolean canStart(){return host()&&phase==Phase.LOBBY&&invitations.isEmpty()&&humans()+bots>=2&&humans()+bots<=4;}
    public boolean start(){if(!canStart())return false;while(seats.size()<humans()+bots)seats.add(bot(seats.size()));game=new UnoGame(seats.size(),random);phase=Phase.PLAYING;round++;view=null;broadcastLobby();changed();notice(NoticeType.SUCCESS,"UNO началась",seats.size()+" участника за столом");return true;}
    public boolean rematch(){if(!host()||phase!=Phase.PLAYING||game==null||game.winner()<0)return false;game=new UnoGame(seats.size(),random);round++;view=null;broadcastLobby();changed();notice(NoticeType.SUCCESS,"Реванш начался","Карты розданы заново");return true;}
    private int humans(){return (int)seats.stream().filter(s->!s.bot).count();}
    private Seat bot(int i){return new Seat(UUID.nameUUIDFromBytes((gameId+"/bot/"+i).getBytes(StandardCharsets.UTF_8)),"Бот "+(i+1),true);}
    public List<Seat> lobbySeats(){if(phase!=Phase.LOBBY)return seats();var list=new ArrayList<>(seats);for(int i=0;i<bots;i++)list.add(bot(i));return List.copyOf(list);}
    private void broadcastLobby(){if(!host())return;lobbyRevision++;send("l",null,m->{StringBuilder ids=new StringBuilder();int mask=0;for(int i=0;i<seats.size();i++){ids.append(UnoWire.compact(seats.get(i).id));if(seats.get(i).bot)mask|=1<<i;}m.addProperty("p",ids.toString());m.addProperty("b",bots);m.addProperty("m",mask);m.addProperty("r",lobbyRevision);m.addProperty("z",round);m.addProperty("q",phase==Phase.PLAYING?1:0);});}
    private void departed(UUID id,String reason){if(!host()||id.equals(self))return;int index=index(id);if(index<0)return;peerKeys.remove(id);String target=UnoWire.compact(id);out.removeIf(o->o.target.equals(target));if(phase==Phase.PLAYING){var old=seats.get(index);seats.set(index,new Seat(id,old.name+" · бот",true));bots++;status=reason+" · место займёт бот";notice(NoticeType.WARNING,"Игрок вышел из UNO",old.name+" — управление передано боту");broadcastLobby();syncAll();}else{seats.remove(index);status=reason;broadcastLobby();}}
    public void finish(boolean notify,String reason){if(notify&&pending!=null)send("d",pending,m->m.addProperty("why","Приглашение закрыто"));if(notify&&online()){out.removeIf(o->!o.kind.equals("e"));if(host()){for(var s:seats)if(!s.id.equals(self)&&!s.bot)send("end",s.id,m->m.addProperty("why",reason.isBlank()?"Хост завершил партию":reason));for(UUID id:invitations.keySet())send("d",id,m->m.addProperty("why","Лобби закрыто"));}else send("leave",host,m->{});}reset();status=reason.isBlank()?"Игра завершена":reason;}
    private void reset(){out.removeIf(o->!Set.of("e","end","leave","d").contains(o.kind));phase=Phase.IDLE;host=pending=null;game=null;view=null;hostKey=null;keys=null;pendingKey="";seats.clear();invitations.clear();peerKeys.clear();chunks.clear();gameId="";round=0;bots=0;lobbyRevision=0;chunkRound=chunkRevision=-1;waitingMove=false;}
    private String name(UUID id){return knownNames.getOrDefault(id,id.equals(self)?"Ты":"Участник");}
    private static String clean(String name){return name==null?"Участник":name.codePoints().filter(c->!Character.isISOControl(c)).limit(32).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();}
    private int index(UUID id){for(int i=0;i<seats.size();i++)if(seats.get(i).id.equals(id))return i;return -1;}
    public boolean receive(UUID from,String text,long now){if(!text.startsWith(PREFIX))return false;if(text.length()>256||from.equals(self)||!members.containsKey(from))return true;try{
        JsonObject m=JsonParser.parseString(text.substring(PREFIX.length())).getAsJsonObject();String type=m.get("t").getAsString();if(type.equals("e")){if(m.get("on").getAsBoolean())eligible.put(from,now);else{eligible.remove(from);if(host())departed(from,"Игрок выключил UNO");}return true;}
        if(!enabled)return true;if(m.has("to")&&!UnoWire.uuid(m.get("to").getAsString()).equals(self))return true;
        if(type.equals("i")){if(phase!=Phase.IDLE||!eligible(from,now))return true;String id=m.get("g").getAsString();if(!id.matches("[a-f0-9]{8}"))return true;String pub=m.get("k").getAsString();if(pub.length()>64)return true;gameId=id;pending=from;pendingKey=pub;phase=Phase.INVITED;invitationDeadline=now+45_000_000_000L;status="Приглашение от "+name(from);notice(NoticeType.INVITE,"Тебя пригласили в UNO",name(from)+" собирает лобби");return true;}
        if(!m.get("g").getAsString().equals(gameId))return true;
        if(type.equals("d")){if(phase==Phase.INVITED&&from.equals(pending)){reset();status=m.has("why")?m.get("why").getAsString():"Приглашение отменено";notice(NoticeType.INFO,"Приглашение закрыто",status);}else if(host()&&invitations.remove(from)!=null){status=name(from)+" отклонил приглашение";notice(NoticeType.INFO,"Приглашение отклонено",name(from));}return true;}
        if(host())receiveHost(from,type,m,now);else if(from.equals(host))receiveGuest(type,m,now);
    }catch(RuntimeException|java.security.GeneralSecurityException ignored){}return true;}
    private void receiveHost(UUID from,String type,JsonObject m,long now)throws java.security.GeneralSecurityException {
        if(type.equals("a")){var invite=invitations.get(from);if(phase!=Phase.LOBBY||invite==null||now>=invite.expires||humans()+bots>=4)return;SecretKey key=UnoWire.derive(keys,m.get("k").getAsString());invitations.remove(from);peerKeys.put(from,key);seats.add(new Seat(from,name(from),false));status=name(from)+" в лобби";notice(NoticeType.SUCCESS,"Игрок присоединился",name(from));broadcastLobby();return;}
        int seat=index(from);if(seat<1||seats.get(seat).bot||!peerKeys.containsKey(from))return;
        if(type.equals("leave")){departed(from,"Игрок покинул партию");return;}if(type.equals("q")){broadcastLobby();if(game!=null)sync(from);return;}
        if(type.equals("m")&&phase==Phase.PLAYING&&game!=null){int revision=m.get("v").getAsInt(),requestRound=m.get("z").getAsInt();if(requestRound!=round||revision!=game.revision()){sync(from);return;}int card=m.get("c").getAsInt(),color=m.get("color").getAsInt();boolean result=card==-1?game.draw(seat):card>=0&&game.play(seat,card,color);if(result)changed();else sync(from);}
    }
    private void receiveGuest(String type,JsonObject m,long now)throws java.security.GeneralSecurityException {
        if(type.equals("end")){String reason=m.has("why")?m.get("why").getAsString():"Хост завершил игру";reset();status=reason;notice(NoticeType.INFO,"UNO завершена",reason);return;}
        if(type.equals("l")){int revision=m.get("r").getAsInt(),nextRound=m.get("z").getAsInt();if(revision<=lobbyRevision||nextRound<round)return;String ids=m.get("p").getAsString();if(ids.length()<22||ids.length()>88||ids.length()%22!=0)return;int mask=m.get("m").getAsInt(),botCount=m.get("b").getAsInt();if(botCount<0||botCount>3)return;var list=new ArrayList<Seat>();var unique=new HashSet<UUID>();for(int i=0;i<ids.length()/22;i++){UUID id=UnoWire.uuid(ids.substring(i*22,(i+1)*22));if(!unique.add(id))return;boolean bot=(mask&(1<<i))!=0;list.add(new Seat(id,bot?"Бот "+(i+1):name(id),bot));}if(!list.getFirst().id.equals(host)||list.stream().noneMatch(s->s.id.equals(self)&&!s.bot))return;
            seats.clear();seats.addAll(list);bots=botCount;lobbyRevision=revision;boolean playing=m.get("q").getAsInt()==1;if(nextRound>round){view=null;chunks.clear();chunkRound=chunkRevision=-1;waitingMove=false;}round=nextRound;if(!playing){phase=Phase.LOBBY;view=null;status="Лобби готово · ждём запуска от хоста";}else{phase=Phase.PLAYING;status=view==null?"Хост раздаёт карты…":status;}return;}
        if(type.equals("s")&&hostKey!=null&&phase==Phase.PLAYING)stateChunk(m);
    }
    private void changed(){if(game==null)return;var previous=view;view=snapshot(self);waitingMove=false;events(previous,view);if(host())syncAll();}
    private UnoWire.Snapshot snapshot(UUID id){int seat=index(id);if(game==null||seat<0)throw new IllegalStateException("No match seat");var counts=new ArrayList<Integer>();for(int i=0;i<game.players();i++)counts.add(game.hand(i).size());return new UnoWire.Snapshot(round,game.revision(),seat,game.top(),game.color(),game.turn(),game.winner(),game.direction(),counts,game.hand(seat));}
    private void syncAll(){for(var seat:seats)if(!seat.id.equals(self)&&!seat.bot)sync(seat.id);}
    private void sync(UUID id){var key=peerKeys.get(id);if(key==null||game==null)return;try{String target=UnoWire.compact(id);out.removeIf(o->o.kind.equals("s")&&o.target.equals(target));String sealed=UnoWire.seal(key,gameId,id,snapshot(id));int n=(sealed.length()+119)/120;for(int i=0;i<n;i++){var m=message("s",id);m.addProperty("z",round);m.addProperty("v",game.revision());m.addProperty("i",i);m.addProperty("n",n);m.addProperty("d",sealed.substring(i*120,Math.min(sealed.length(),(i+1)*120)));enqueue(m,"s",id,round,game.revision());}}catch(java.security.GeneralSecurityException e){status="Не удалось отправить состояние UNO";notice(NoticeType.ERROR,"Ошибка синхронизации",name(id));}}
    private void stateChunk(JsonObject m)throws java.security.GeneralSecurityException {int z=m.get("z").getAsInt(),v=m.get("v").getAsInt(),i=m.get("i").getAsInt(),n=m.get("n").getAsInt();String text=m.get("d").getAsString();if(z!=round||v<0||view!=null&&(v<view.revision()||v==view.revision()&&!waitingMove)||n<1||n>3||i<0||i>=n||text.length()>120)return;if(z!=chunkRound||v!=chunkRevision){if(z<chunkRound||z==chunkRound&&v<chunkRevision)return;chunks.clear();chunkRound=z;chunkRevision=v;chunkCount=n;}if(n!=chunkCount)return;chunks.put(i,text);if(chunks.size()!=n)return;StringBuilder full=new StringBuilder();for(int at=0;at<n;at++)full.append(chunks.get(at));var next=UnoWire.open(hostKey,gameId,self,z,v,full.toString());if(next.counts().size()!=seats.size()||!seats.get(next.self()).id.equals(self))return;var previous=view;view=next;chunks.clear();waitingMove=false;moveRetries=0;status="Партия в комнате · "+seats.size()+" участника";events(previous,next);}
    private void events(UnoWire.Snapshot previous,UnoWire.Snapshot next){if(next.winner()>=0&&(previous==null||previous.winner()<0)){notice(NoticeType.SUCCESS,next.winner()==next.self()?"Ты победил в UNO":"Партия UNO завершена",nameAt(next.winner()));return;}if(next.winner()<0&&next.turn()==next.self()&&(previous==null||previous.turn()!=next.self()||previous.round()!=next.round()))notice(NoticeType.TURN,"Твой ход в UNO","Выбери карту или возьми из колоды");}
    public boolean myTurn(){return view!=null&&view.winner()<0&&view.turn()==view.self()&&!waitingMove;}
    public boolean playable(int card){return myTurn()&&view.hand().contains(card)&&(card>=52||card/13==view.color()||view.top()<52&&card%13==view.top()%13)&&(card!=53||view.hand().stream().noneMatch(c->c<52&&c/13==view.color()));}
    public boolean play(int card,int color,long now){if(!myTurn()||card< -1||card>53||color<0||color>3)return false;if(!online()||host()){boolean changed=card==-1?game.draw(0):game.play(0,card,color);if(changed)changed();return changed;}if(card>=0&&!playable(card))return false;send("m",host,m->{m.addProperty("z",round);m.addProperty("v",view.revision());m.addProperty("c",card);m.addProperty("color",color);});waitingMove=true;lastMoveRequest=lastResync=now;moveRetries=0;status="Ход отправлен · ждём подтверждение";return true;}
    public String nameAt(int seat){return seat>=0&&seat<seats.size()?seats.get(seat).name:"Участник";}
    public String table(){if(view==null)return phase==Phase.PLAYING?"Получаем раздачу…":status;if(view.winner()>=0)return view.winner()==view.self()?"Ты победил!":"Победил "+nameAt(view.winner());return myTurn()?"Твой ход":waitingMove?"Подтверждение хода…":"Ходит "+nameAt(view.turn());}
}
