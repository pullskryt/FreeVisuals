package dev.freevisuals.client.config;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.StreamerMode;
import dev.freevisuals.client.cosmetic.PetModels;
import dev.freevisuals.client.render.Clicks;
import java.nio.file.*;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
public final class AlphaFiveSmoke {
 private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 private static ClassNode read(String name)throws Exception{try(var in=AlphaFiveSmoke.class.getResourceAsStream("/"+name+".class")){var n=new ClassNode();new ClassReader(in).accept(n,0);return n;}}
 public static void main(String[] args)throws Exception{
 var s=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha5-"));FreeVisualsClient.CONFIG=s;s.set("streamerMode",1);s.streamerNick="";check(StreamerMode.active(),"Empty nickname disables privacy");
 for(String command:new String[]{"/login secret","/l secret","/REGISTER one two","/changepassword old new"}){String masked=StreamerMode.input(command);check(!masked.contains("secret")&&!masked.contains("old")&&!masked.contains("one"),"Password leaked");check(masked.length()==command.length(),"Cursor offsets changed");}check(StreamerMode.input("/home").equals("/home"),"Unrelated command changed");s.set("streamerPasswords",0);check(StreamerMode.input("/login secret").endsWith("secret"),"Password toggle ignored");
 check(StreamerMode.tab(net.minecraft.network.chat.Component.literal("VIP OtherName"),"OtherName").getString().equals("VIP OtherName"),"Another player or server prefix changed");
 Clicks.press(0);Clicks.press(0);Clicks.press(1);check(Clicks.count(true)==2&&Clicks.count(false)==1,"CPS button counters mixed");
 var ghost=PetModels.make(2,0xFFFFFF,0xBD86FF,0);check(ghost.body().vertices()>0,"Ghost model empty");for(float v:ghost.body().data())check(Float.isFinite(v),"Ghost NaN");Class.forName("dev.freevisuals.client.cosmetic.Rooster");
 var edit=read("net/minecraft/client/gui/components/EditBox");check(edit.fields.stream().anyMatch(f->f.name.equals("value")&&f.desc.equals("Ljava/lang/String;")),"Password field selector");check(edit.methods.stream().filter(m->m.name.equals("renderWidget")).flatMap(m->java.util.stream.StreamSupport.stream(m.instructions.spliterator(),false)).anyMatch(i->i instanceof FieldInsnNode f&&f.name.equals("value")),"Input mask hook misses rendering");
 check(read("net/minecraft/client/renderer/entity/EntityRenderer").methods.stream().anyMatch(m->m.name.equals("shouldRender")&&m.desc.equals("(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z")),"Entity optimization selector");
 for(String name:new String[]{"rooster","ghost_boo"})try(var in=AlphaFiveSmoke.class.getResourceAsStream("/assets/freevisuals/sounds/"+name+".ogg")){check(in!=null&&new String(in.readNBytes(4)).equals("OggS"),"Missing recorded audio");}
 System.out.println("ALPHA5_SMOKE_OK privacy input/cursor/toggles; CPS; finite ghost/rooster geometry; actual render selectors; recorded audio");
 }
}
