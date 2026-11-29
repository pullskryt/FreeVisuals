package dev.freevisuals.client.uno;
import java.util.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.security.*;
import com.google.gson.*;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.media.LocalMedia;
import dev.freevisuals.client.AuctionWatch;
import net.minecraft.world.phys.Vec3;

public final class AlphaSeventeenSmoke {
 private static int checks;
 private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
 private static Field field(String name)throws Exception{var f=UnoRoom.class.getDeclaredField(name);f.setAccessible(true);return f;}
 private static void call(String name,Class<?>[] types,Object... args)throws Exception{var m=UnoRoom.class.getDeclaredMethod(name,types);m.setAccessible(true);m.invoke(null,args);}
 @SuppressWarnings("unchecked")public static void main(String[] args)throws Exception{
  for(int players=2;players<=4;players++)for(int seed=0;seed<300;seed++){var g=new UnoGame(players,new Random(seed));check(g.totalCards()==108,"Initial deck lost cards");check(g.top()<52&&g.top()%13<10,"Action starter");int turns=0;while(g.winner()<0&&turns++<10000){int revision=g.revision();check(!g.draw((g.turn()+1)%players)&&g.revision()==revision,"Wrong-turn draw changed state");check(!g.play(g.turn(),-1,0),"Invalid card accepted");g.bot();check(g.totalCards()==108,"Deck not conserved after play/recycle");check(g.revision()==revision+1,"Turn not advanced");}check(g.winner()>=0,"Bots stuck");check(g.hand(g.winner()).isEmpty(),"Winner still has cards");}
  var s=Settings.detached();s.mediaFile="/private/photo.png";s.skullFolder="/private/edits";s.freecamKey=72;s.pearlKey=-110;s.set("roomTalkMode",1);var decoded=ConfigKey.decode(ConfigKey.encode(s));check(!decoded.has("mediaFile")&&!decoded.has("skullFolder"),"Private paths leaked into FV1");var target=Settings.detached();target.mediaFile="/keep/local.png";target.apply(decoded);check(target.mediaFile.equals("/keep/local.png")&&target.pearlKey==-110&&target.freecamKey==72,"Local settings/bind round trip");check(target.integer("roomTalkMode")==1,"Toggle mic lost");
  var old=Settings.detached();old.chatBinds.add(ChatBind.create(71,"/home"));var migrated=Settings.detached();migrated.apply(old.snapshot());check(migrated.chatBinds.getFirst().key()==71&&migrated.freecamKey==-1,"New default steals existing macro");
  check(AuctionWatch.matches("§aЭЛИТРА Неразрушимость III minecraft:elytra","элитра III"),"Auction tooltip match");check(!AuctionWatch.matches("diamond",""),"Empty query matches everything");check(!AuctionWatch.matches("diamond","diamond sword"),"Auction terms are OR");
  var image=new java.awt.image.BufferedImage(1280,720,java.awt.image.BufferedImage.TYPE_INT_ARGB);image.setRGB(0,0,0x80442211);var f=LocalMedia.frame(image);check(f.width()==640&&f.height()==360&&f.rgba().length==640*360*4,"Unbounded media frame");check((f.rgba()[0]&255)==0x44&&(f.rgba()[3]&255)==0x80,"Media orientation/RGBA changed");
  Vec3 step=dev.freevisuals.client.render.Trajectories.step(new Vec3(2,1,0),.99,.05);check(Math.abs(step.x-1.98)<1e-9&&Math.abs(step.y-.94)<1e-9,"Projectile drag/gravity");
  // Exercise the current recipient-bound production codec.
  var a=UnoWire.keyPair();var b=UnoWire.keyPair();var keyA=UnoWire.derive(a,UnoWire.publicKey(b));var keyB=UnoWire.derive(b,UnoWire.publicKey(a));check(Arrays.equals(keyA.getEncoded(),keyB.getEncoded()),"X25519 shared key differs");
  var g=new UnoGame(2,new Random(17));var recipient=UUID.randomUUID();var state=new UnoWire.Snapshot(1,0,1,g.top(),g.color(),g.turn(),-1,1,List.of(7,7),g.hand(1));String encrypted=UnoWire.seal(keyA,"alpha017",recipient,state);check(UnoWire.open(keyB,"alpha017",recipient,1,0,encrypted).equals(state),"Encrypted snapshot round trip");boolean rejected=false;try{UnoWire.open(keyB,"alpha017",UUID.randomUUID(),1,0,encrypted);}catch(javax.crypto.AEADBadTagException expected){rejected=true;}check(rejected,"Snapshot readable by another recipient");
  method("net/minecraft/client/renderer/ScreenEffectRenderer","renderFire","(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V");
  // Verify all mixin targets and descriptors against the actual mapped Minecraft classes.
  method("net/minecraft/client/Camera","setup","(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V");method("net/minecraft/client/MouseHandler","onScroll","(JDD)V");method("net/minecraft/client/player/KeyboardInput","tick","()V");method("net/minecraft/client/Minecraft","startAttack","()Z");method("net/minecraft/client/Minecraft","startUseItem","()V");method("net/minecraft/client/Minecraft","continueAttack","(Z)V");
  System.out.println("ALPHA17_OK assertions="+checks+"; 900 complete UNO games/conservation; recipient-bound encrypted state; private paths; bindings migration; auction AND matching; media RGBA; projectile math; native mixin targets");
 }
 private static void method(String owner,String name,String descriptor)throws Exception{var node=new org.objectweb.asm.tree.ClassNode();try(var in=AlphaSeventeenSmoke.class.getResourceAsStream("/"+owner+".class")){new org.objectweb.asm.ClassReader(in).accept(node,0);}check(node.methods.stream().anyMatch(m->m.name.equals(name)&&m.desc.equals(descriptor)),"Mixin target missing "+owner+"."+name+descriptor);}
}
