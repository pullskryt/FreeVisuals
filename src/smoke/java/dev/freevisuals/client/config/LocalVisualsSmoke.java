package dev.freevisuals.client.config;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.FakePlayers;
import dev.freevisuals.client.render.HitMarker;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Items;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
public final class LocalVisualsSmoke {
 private static void check(boolean x,String why){if(!x)throw new AssertionError(why);}
 private static ClassNode read(String name)throws Exception{try(var in=LocalVisualsSmoke.class.getResourceAsStream("/"+name+".class")){var node=new ClassNode();new ClassReader(in).accept(node,0);return node;}}
 public static void main(String[] args)throws Exception{
 SharedConstants.tryDetectVersion();Bootstrap.bootStrap();var provider=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);check(FakePlayers.parse("minecraft:diamond_helmet",provider).is(Items.DIAMOND_HELMET),"Equipment parser");check(FakePlayers.parse("minecraft:diamond_sword[damage=7]",provider).getDamageValue()==7,"Components dropped");check(FakePlayers.parse("",provider).isEmpty(),"Cannot clear slot");boolean bad=false;try{FakePlayers.parse("minecraft:not_a_real_item",provider);}catch(Exception expected){bad=true;}check(bad,"Invalid equipment accepted");
 var s=new Settings(Files.createTempDirectory(Path.of(args[0]),"local-visuals-"));FreeVisualsClient.CONFIG=s;s.set("hitMarker",1);HitMarker.pulse();check(HitMarker.visible(),"Confirmed hit invisible");check(HitMarker.color(0xFFFFFFFF)!=0xFFFFFFFF,"Crosshair tint unchanged");s.set("hitMarker",0);check(!HitMarker.visible(),"Disabled hit marker still renders");s.fakeName="Local Test";s.fakeGear[4]="minecraft:diamond_sword[damage=7]";s.customTotemSound="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee.ogg";s.customTotemName="Totem fixture";var copy=new Settings(Files.createTempDirectory(Path.of(args[0]),"local-visuals-copy-"));copy.apply(ConfigKey.decode(ConfigKey.encode(s)));check(copy.fakeName.equals(s.fakeName)&&java.util.Arrays.equals(copy.fakeGear,s.fakeGear)&&copy.customTotemSound.equals(s.customTotemSound),"Fake equipment / totem sound lost in key");
 for(String owner:new String[]{"dev/freevisuals/client/FakePlayers","dev/freevisuals/client/mixin/FakePlayerInteractionMixin"})for(var method:read(owner).methods)for(var ins:method.instructions)check(!(ins instanceof MethodInsnNode m&&m.name.equals("send")&&(m.owner.contains("Connection")||m.owner.contains("PacketListener"))),"Fake player sends network traffic");
 String game="net/minecraft/client/multiplayer/MultiPlayerGameMode";check(read(game).methods.stream().anyMatch(m->m.name.equals("interactAt")&&m.desc.equals("(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;")),"Fake interaction interception target");
 var packet=read("net/minecraft/client/multiplayer/ClientPacketListener");boolean sound=false;for(var method:packet.methods)if(method.name.equals("handleEntityEvent"))for(var ins:method.instructions)if(ins instanceof MethodInsnNode m&&m.owner.equals("net/minecraft/client/multiplayer/ClientLevel")&&m.name.equals("playLocalSound")&&m.desc.equals("(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))sound=true;check(sound,"Totem vanilla sound interception misses bytecode");System.out.println("LOCAL_VISUALS_SMOKE_OK real item/component parser; local-only fake interactions; native totem sound target; hit marker and saved equipment/audio");
 }
}
