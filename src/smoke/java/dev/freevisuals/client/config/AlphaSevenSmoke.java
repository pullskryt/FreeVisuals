package dev.freevisuals.client.config;
import dev.freevisuals.client.FakeCombat;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import java.nio.file.*;
public final class AlphaSevenSmoke {
 private static void check(boolean pass,String why){if(!pass)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
 var hit=FakeCombat.damage(20,0,4,false);check(hit.health()==16&&!hit.death()&&!hit.totem(),"Ordinary fake hit");var pop=FakeCombat.damage(2,0,4,true);check(pop.totem()&&pop.health()==1&&pop.absorption()==8&&!pop.death(),"Lethal fake hit does not use totem");var protectedHit=FakeCombat.damage(pop.health(),pop.absorption(),4,true);check(protectedHit.health()==1&&protectedHit.absorption()==4&&!protectedHit.totem(),"Absorption ignored");var death=FakeCombat.damage(2,0,4,false);check(death.death()&&death.health()==0,"Fake cannot die without totem");for(int i=0;i<200;i++){var next=FakeCombat.damage(1,0,20,true);check(next.totem()&&!next.death(),"Infinite totem cycle breaks");}
 for(String name:new String[]{"ui_tap","ui_click","ui_close","ui_chime","hit_soft","kill_soft","hit_glass","kill_glass","hit_arcade","kill_arcade"})try(var in=AlphaSevenSmoke.class.getResourceAsStream("/assets/freevisuals/sounds/"+name+".ogg");var stream=new JOrbisAudioStream(in)){long bytes=0;while(true){var buffer=stream.read(32768);if(!buffer.hasRemaining())break;bytes+=buffer.remaining();}double seconds=bytes/(stream.getFormat().getFrameRate()*stream.getFormat().getFrameSize());check(seconds>.1&&seconds<1.6,"Recorded cue duration invalid: "+name);}
 var settings=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha7-"));settings.set("fakeHealth",40);settings.set("fakeDamage",7);settings.set("fakeInfiniteTotems",0);settings.set("uiClickStyle",2);settings.set("uiVolume",42);var copy=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha7copy-"));copy.apply(ConfigKey.decode(ConfigKey.encode(settings)));check(copy.integer("fakeHealth")==40&&copy.integer("fakeDamage")==7&&!copy.enabled("fakeInfiniteTotems")&&copy.integer("uiClickStyle")==2&&copy.integer("uiVolume")==42,"New controls lost in offline key");
 try(var in=AlphaSevenSmoke.class.getResourceAsStream("/dev/freevisuals/client/ui/GlassScreen.class")){var node=new ClassNode();new ClassReader(in).accept(node,0);boolean click=false;for(var m:node.methods)if(m.name.equals("clickAt"))for(var i:m.instructions)if(i instanceof MethodInsnNode call&&call.owner.equals("dev/freevisuals/client/ui/UiSounds")&&call.name.equals("click"))click=true;check(click,"RMB path has no interface cue");}
 System.out.println("ALPHA7_SMOKE_OK fake lethal/totem/absorption cycles; ten decoded recorded cues; persistent controls; click routing");
 }
}
