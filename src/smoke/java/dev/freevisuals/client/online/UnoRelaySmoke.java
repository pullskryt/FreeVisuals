package dev.freevisuals.client.online;
import java.util.*;
import java.util.concurrent.*;
import java.lang.reflect.*;
import com.google.gson.*;
import dev.freevisuals.client.uno.*;
/** Real production-room transport, with generated test IDs and no microphone/game startup. */
public final class UnoRelaySmoke {
 public static void main(String[] args)throws Exception{
  AlphaSeventeenSmoke.main(args);var field=UnoRoom.class.getDeclaredField("out");field.setAccessible(true);var queue=(Deque<?>)field.get(null);var frames=new ArrayList<String>();for(Object item:queue){var method=item.getClass().getDeclaredMethod("text");method.setAccessible(true);frames.add((String)method.invoke(item));}
  UUID x=UUID.randomUUID(),y=UUID.randomUUID();try(var a=new RoomService(OnlineService.DEFAULT_ENDPOINT.replace("https:","wss:"));var b=new RoomService(OnlineService.DEFAULT_ENDPOINT.replace("https:","wss:"));var isolated=new RoomService(OnlineService.DEFAULT_ENDPOINT.replace("https:","wss:"))){
   var received=new CopyOnWriteArrayList<RoomService.ChatMessage>();var other=new CopyOnWriteArrayList<RoomService.ChatMessage>();b.chatListener(received::add);isolated.chatListener(other::add);
   a.create(x,"FVUnoSmokeHost");RoomSmoke.waitFor(a::connected);b.join(a.code(),y,"FVUnoSmokeGuest");isolated.create(UUID.randomUUID(),"FVUnoIsolated");RoomSmoke.waitFor(()->a.members().size()==2&&b.connected()&&isolated.connected());
   for(String text:frames){while(!a.sendRoomChat(text))Thread.sleep(100);Thread.sleep(1100);}
   RoomSmoke.waitFor(()->received.size()==frames.size());for(int i=0;i<frames.size();i++)if(!received.get(i).sender().equals(x)||!received.get(i).text().equals(frames.get(i)))throw new AssertionError("UNO relay payload/identity changed");if(!other.isEmpty())throw new AssertionError("UNO state leaked to another room");
  }
  System.out.println("UNO_RELAY_OK actual production Cloudflare WebSocket; encrypted multi-frame state delivered intact, authenticated sender metadata, other-room isolation");
 }
}
