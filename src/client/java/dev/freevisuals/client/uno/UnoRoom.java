package dev.freevisuals.client.uno;

import com.google.gson.*;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.online.RoomService;
import net.minecraft.client.Minecraft;
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.spec.X509EncodedKeySpec;
import java.nio.charset.StandardCharsets;

/** Opt-in, two-human games over the room relay. Only encrypted guest hands leave the host. */
public final class UnoRoom {
 private static final String PREFIX="!FVUNO1 ";private static final Gson JSON=new Gson();
 private record Out(String text,String room){}
 private static final Deque<Out> out=new ArrayDeque<>();private static final Map<UUID,Long> enabled=new HashMap<>();
 private static String room="",gameId="",status="Выбери ботов или пригласи участника комнаты";private static UUID peer,pending;private static boolean host;private static KeyPair keys;private static SecretKey key;private static String pendingKey="";
 private static long lastPresence,lastSend,lastBot,deadline;private static int guestRevision=-1;private static boolean wasEnabled;
 private static UnoGame game;private static JsonObject guest;private static final Map<Integer,String> chunks=new HashMap<>();private static int chunkVersion=-1,chunkCount;
 public static UnoGame game(){return game;}public static boolean online(){return peer!=null;}public static boolean host(){return host;}public static String status(){return status;}public static UUID invitation(){return pending;}public static JsonObject guest(){return guest;}
 public static boolean eligible(UUID id){return System.nanoTime()-enabled.getOrDefault(id,0L)<35_000_000_000L;}
 private static UUID self(){var c=Minecraft.getInstance();return c.player==null?null:c.player.getUUID();}
 private static RoomService service(){return FreeVisualsClient.ROOMS;}
 public static void solo(int bots){finish(true);game=new UnoGame(Math.clamp(bots+1,2,4),new Random());status="Ты и "+bots+" бот(а) · взятие карты завершает ход";}
 public static void finish(boolean notify){if(!gameId.isEmpty())out.removeIf(item->item.text.contains("\"g\":\""+gameId+"\""));if(notify&&peer!=null)queue(message("end",peer));peer=null;pending=null;game=null;guest=null;key=null;keys=null;gameId="";guestRevision=-1;chunks.clear();status="Игра завершена";}
 public static void tick(Minecraft c){long now=System.nanoTime();boolean on=FreeVisualsClient.CONFIG.enabled("uno");var s=service();String next=s!=null&&s.connected()?s.code():"";
  if(!room.equals(next)){out.clear();enabled.clear();if(peer!=null||pending!=null)finish(false);room=next;lastPresence=0;}
  if(!on){if(wasEnabled){finish(true);presence(false);}wasEnabled=false;}else wasEnabled=true;
  if(on&&!room.isEmpty()&&(lastPresence==0||now-lastPresence>10_000_000_000L)){presence(true);lastPresence=now;}
  if((pending!=null||peer!=null&&game==null&&guest==null)&&now>deadline){finish(true);status="Приглашение истекло";}
  if(peer!=null&&s!=null&&s.members().stream().noneMatch(m->m.id().equals(peer))){finish(false);status="Игрок покинул комнату";}
  if(!out.isEmpty()&&now-lastSend>1_100_000_000L){var item=out.peekFirst();if(!item.room.equals(room)||room.isEmpty())out.removeFirst();else if(s.sendRoomChat(item.text)){out.removeFirst();lastSend=now;}}
  if(on&&game!=null&&game.winner()<0&&peer==null&&game.turn()!=0&&now-lastBot>850_000_000L){game.bot();lastBot=now;}
 }
 private static void presence(boolean on){if(room.isEmpty())return;JsonObject m=new JsonObject();m.addProperty("t","e");m.addProperty("on",on);queue(m);}
 private static JsonObject message(String type,UUID to){var m=new JsonObject();m.addProperty("t",type);m.addProperty("g",gameId);if(to!=null)m.addProperty("to",to.toString());return m;}
 private static void queue(JsonObject m){String text=PREFIX+m;if(text.length()>256)throw new IllegalArgumentException("UNO frame too large");if(out.size()<32&&!room.isEmpty())out.addLast(new Out(text,room));}
 public static void invite(UUID id){if(!FreeVisualsClient.CONFIG.enabled("uno")||!eligible(id)||peer!=null||pending!=null||Objects.equals(self(),id)){status="UNO должен быть включён у обоих · дождись обновления списка";return;}try{game=null;guest=null;host=true;peer=id;gameId=UUID.randomUUID().toString().substring(0,8);keys=KeyPairGenerator.getInstance("X25519").generateKeyPair();var m=message("i",id);m.addProperty("k",Base64.getEncoder().encodeToString(keys.getPublic().getEncoded()));queue(m);deadline=System.nanoTime()+30_000_000_000L;status="Приглашение отправлено · ждём ответ";}catch(Exception e){finish(false);status="Не удалось создать приглашение";}}
 public static void accept(){if(pending==null||!FreeVisualsClient.CONFIG.enabled("uno"))return;try{peer=pending;pending=null;host=false;keys=KeyPairGenerator.getInstance("X25519").generateKeyPair();derive(pendingKey);var m=message("a",peer);m.addProperty("k",Base64.getEncoder().encodeToString(keys.getPublic().getEncoded()));queue(m);deadline=System.nanoTime()+30_000_000_000L;status="Игра принята · ждём раздачу";}catch(Exception e){finish(false);status="Ошибка согласования игры";}}
 public static void decline(){if(pending!=null){queue(message("end",pending));pending=null;status="Приглашение отклонено";}}
 private static void derive(String encoded)throws Exception{var publicKey=KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(encoded)));var agree=KeyAgreement.getInstance("X25519");agree.init(keys.getPrivate());agree.doPhase(publicKey,true);key=new SecretKeySpec(Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(agree.generateSecret()),16),"AES");}
 public static boolean receive(RoomService.ChatMessage chat){if(!chat.text().startsWith(PREFIX))return false;try{var m=JsonParser.parseString(chat.text().substring(PREFIX.length())).getAsJsonObject();var from=chat.sender();if(Objects.equals(from,self()))return true;String type=m.get("t").getAsString();if(type.equals("e")){if(m.get("on").getAsBoolean())enabled.put(from,System.nanoTime());else enabled.remove(from);return true;}if(!FreeVisualsClient.CONFIG.enabled("uno"))return true;
  if(m.has("to")&&!m.get("to").getAsString().equals(String.valueOf(self())))return true;
  if(type.equals("i")){if(peer!=null||pending!=null||!eligible(from))return true;pending=from;gameId=m.get("g").getAsString();pendingKey=m.get("k").getAsString();deadline=System.nanoTime()+30_000_000_000L;status="Приглашение UNO от "+chat.name();Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("[FV UNO] "+chat.name()+" приглашает в игру. Открой UNO в меню."));return true;}
  if(!Objects.equals(peer,from)||!m.get("g").getAsString().equals(gameId))return true;
  switch(type){case "a"->{if(host&&game==null){derive(m.get("k").getAsString());game=new UnoGame(2,new Random());status="Игра с "+chat.name();sync();}}
   case "end"->{finish(false);status="Другой игрок завершил игру";}
   case "m"->{if(host&&game!=null&&m.get("v").getAsInt()==game.revision()&&game.turn()==1){int card=m.get("c").getAsInt(),color=m.get("color").getAsInt();boolean changed=card<0?game.draw(1):game.play(1,card,color);if(changed)sync();}}
   case "s"->{if(!host&&key!=null)stateChunk(m);}
  }
 }catch(Exception ignored){}return true;}
 private static void sync(){try{out.removeIf(item->item.text.contains("\"t\":\"s\"")&&item.text.contains("\"g\":\""+gameId+"\""));JsonObject state=new JsonObject();state.addProperty("top",game.top());state.addProperty("color",game.color());state.addProperty("turn",game.turn());state.addProperty("winner",game.winner());state.addProperty("count",game.hand(0).size());StringBuilder hand=new StringBuilder();for(int card:game.hand(1))hand.append((char)('A'+card));state.addProperty("hand",hand.toString());byte[] iv=new byte[12];new SecureRandom().nextBytes(iv);var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));cipher.updateAAD((gameId+":"+game.revision()).getBytes(StandardCharsets.UTF_8));byte[] encrypted=cipher.doFinal(state.toString().getBytes(StandardCharsets.UTF_8));byte[] data=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,data,0,12);System.arraycopy(encrypted,0,data,12,encrypted.length);String encoded=Base64.getEncoder().encodeToString(data);int n=(encoded.length()+139)/140;for(int i=0;i<n;i++){var m=message("s",null);m.addProperty("v",game.revision());m.addProperty("i",i);m.addProperty("n",n);m.addProperty("d",encoded.substring(i*140,Math.min(encoded.length(),(i+1)*140)));queue(m);}}catch(Exception e){status="Не удалось отправить состояние";}}
 private static void stateChunk(JsonObject m)throws Exception{int v=m.get("v").getAsInt(),i=m.get("i").getAsInt(),n=m.get("n").getAsInt();String d=m.get("d").getAsString();if(v<=guestRevision||n<1||n>8||i<0||i>=n||d.length()>140)return;if(v!=chunkVersion){if(v<chunkVersion)return;chunks.clear();chunkVersion=v;chunkCount=n;}if(n!=chunkCount)return;chunks.put(i,d);if(chunks.size()!=n)return;StringBuilder all=new StringBuilder();for(int k=0;k<n;k++)all.append(chunks.get(k));byte[] data=Base64.getDecoder().decode(all.toString());var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(data,12)));cipher.updateAAD((gameId+":"+v).getBytes(StandardCharsets.UTF_8));var state=JsonParser.parseString(new String(cipher.doFinal(Arrays.copyOfRange(data,12,data.length)),StandardCharsets.UTF_8)).getAsJsonObject();if(state.get("hand").getAsString().length()>108)return;guest=state;guestRevision=v;chunks.clear();status="Игра в комнате · взятие карты завершает ход";}
 public static List<Integer> hand(){if(game!=null)return game.hand(0);if(guest==null)return List.of();return guest.get("hand").getAsString().chars().map(c->c-'A').boxed().toList();}
 public static int top(){return game!=null?game.top():guest==null?0:guest.get("top").getAsInt();}public static int color(){return game!=null?game.color():guest==null?0:guest.get("color").getAsInt();}
 public static boolean myTurn(){return game!=null?game.winner()<0&&game.turn()==0:guest!=null&&guest.get("winner").getAsInt()<0&&guest.get("turn").getAsInt()==1;}
 public static String table(){if(game!=null){StringBuilder t=new StringBuilder(game.winner()>=0?"Победил "+(game.winner()==0?"ты":"игрок "+(game.winner()+1)):"Ход: "+(game.turn()==0?"твой":"игрок "+(game.turn()+1)));for(int i=1;i<game.players();i++)t.append(" · ").append(peer==null?"Бот ":"Игрок ").append(i).append(": ").append(game.hand(i).size());return t.toString();}if(guest!=null)return guest.get("winner").getAsInt()>=0?(guest.get("winner").getAsInt()==1?"Ты победил":"Победил соперник"):(myTurn()?"Твой ход":"Ход соперника")+" · у соперника "+guest.get("count").getAsInt()+" карт";return "Игра не начата";}
 public static boolean playable(int card){return myTurn()&&(game!=null?game.legal(0,card):(card>=52||card/13==color()||top()<52&&card%13==top()%13)&&(card!=53||hand().stream().noneMatch(c->c<52&&c/13==color())));}
 public static void play(int card,int color){if(!myTurn())return;if(game!=null){if((card<0?game.draw(0):game.play(0,card,color))&&peer!=null)sync();}else{var m=message("m",peer);m.addProperty("v",guestRevision);m.addProperty("c",card);m.addProperty("color",color);queue(m);status="Ход отправлен…";}}
 private UnoRoom(){}
}
