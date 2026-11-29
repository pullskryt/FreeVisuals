package dev.freevisuals.client.uno;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.online.RoomService;
import dev.freevisuals.client.notifications.*;
import net.minecraft.client.Minecraft;
import java.util.*;

/** Minecraft adapter; all lobby and match rules live in the independently testable session. */
public final class UnoRoom {
 private static final UUID OFFLINE=UUID.nameUUIDFromBytes("FreeVisuals/offline".getBytes(java.nio.charset.StandardCharsets.UTF_8));
 private static UnoSession session=create(OFFLINE);
 private static UnoSession create(UUID id){return new UnoSession(id,n->Notifications.post(NotificationFeed.Type.valueOf(n.type().name()),NotificationFeed.Channel.UNO,n.title(),n.body(),NotificationFeed.Action.UNO),new Random());}
 public static UnoSession session(){return session;}
 public static void tick(Minecraft c){UUID self=c.player==null?OFFLINE:c.player.getUUID();if(!session.self().equals(self)){session.finish(true,"Игрок изменился");session=create(self);}var service=FreeVisualsClient.ROOMS;boolean connected=service!=null&&service.connected();var members=new LinkedHashMap<UUID,String>();if(connected)for(var m:service.members())members.put(m.id(),m.name());if(c.player!=null)members.put(self,c.player.getName().getString());session.configure(FreeVisualsClient.CONFIG.enabled("uno"),connected?service.code():"",members,System.nanoTime());if(connected)session.flush(System.nanoTime(),service::sendRoomChat);}
 public static boolean receive(RoomService.ChatMessage chat){if(chat.text().startsWith("!FVUNO1 "))return true;return session.receive(chat.sender(),chat.text(),System.nanoTime());}
 public static UnoGame game(){return session.game();}public static UnoWire.Snapshot snapshot(){return session.view();}
 public static boolean online(){return session.online();}public static boolean host(){return session.host();}public static String status(){return session.status();}public static UUID invitation(){return session.invitation();}
 public static boolean eligible(UUID id){return session.eligible(id,System.nanoTime());}
 public static void solo(int bots){session.solo(bots);}public static void finish(boolean notify){session.finish(notify,"");}public static void invite(UUID id){session.invite(id,System.nanoTime());}public static void accept(){session.accept();}public static void decline(){session.decline();}
 public static List<Integer> hand(){return session.view()==null?List.of():session.view().hand();}public static int top(){return session.view()==null?0:session.view().top();}public static int color(){return session.view()==null?0:session.view().color();}
 public static boolean myTurn(){return session.myTurn();}public static boolean playable(int card){return session.playable(card);}public static void play(int card,int color){session.play(card,color,System.nanoTime());}public static String table(){return session.table();}
 private UnoRoom(){}
}
