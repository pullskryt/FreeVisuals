package dev.freevisuals.client.online;
import java.util.*;import java.util.function.BooleanSupplier;
public final class RoomSmoke {
 static void waitFor(BooleanSupplier ready)throws Exception{for(int i=0;i<150;i++){if(ready.getAsBoolean())return;Thread.sleep(40);}throw new AssertionError("Room state timed out");}
 public static void main(String[] args)throws Exception{
  UUID x=UUID.randomUUID(),y=UUID.randomUUID();try(var a=new RoomService(args[0]);var b=new RoomService(args[0])){
   a.create(x,"RoomTestA");waitFor(a::connected);b.join(a.code(),y,"RoomTestB");a.world("minecraft:overworld");b.world("minecraft:overworld");
   waitFor(()->a.members().size()==2&&b.members().size()==2&&a.blocks(y));
   a.pvp(true);waitFor(()->b.members().stream().anyMatch(m->m.id().equals(x)&&m.pvp()));if(!a.blocks(y)||!b.blocks(x))throw new AssertionError("One-sided PvP enabled");
   b.pvp(true);waitFor(()->!a.blocks(y)&&!b.blocks(x));b.pvp(false);waitFor(()->a.blocks(y)&&b.blocks(x));
   a.mark(12,64,34);waitFor(()->b.marks().size()==1);if(b.marks().getFirst().x()!=12)throw new AssertionError("Marker changed");
   b.leave();waitFor(()->a.members().size()==1);if(a.blocks(y))throw new AssertionError("Left player remains protected");
  }System.out.println("ROOM_JAVA_OK native Java WebSocket; create/join; both-player PvP consent; markers; disconnect; no microphone/game started");
 }
}
