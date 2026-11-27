package dev.freevisuals.client.config;

import dev.freevisuals.client.Freelook;
import dev.freevisuals.client.media.MusicTransport;
import dev.freevisuals.client.render.*;
import dev.freevisuals.client.ui.ModuleSearch;
import net.minecraft.client.CameraType;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.endlesssource.mediainterface.api.*;
import org.joml.Vector3f;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.time.Duration;
import java.nio.file.*;

public final class AlphaNineSmoke {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    private static boolean found(String query,String key){return ModuleSearch.results(query).stream().flatMap(g->g.modules().stream()).anyMatch(m->m.key().equals(key));}
    private static ClassNode read(String resource)throws Exception{try(var in=AlphaNineSmoke.class.getResourceAsStream("/"+resource+".class")){var node=new ClassNode();new ClassReader(in).accept(node,0);return node;}}
    public static void main(String[] args)throws Exception{
        check(found("ЗУМ","zoom"),"Russian zoom alias");check(found("Кратность","zoom"),"Hidden zoom parameter searchable");
        check(found("ЧЕРНАЯ ДЫРА","targetEsp"),"Search ignores case/yo");check(found("питомец","cosmeticPet"),"Pet alias");
        check(found("громкость","effectSounds")&&found("громкость","uiSounds"),"Global search crosses tabs");check(ModuleSearch.results("абракадабра998877").isEmpty(),"Empty result");
        for(var page:Catalog.PAGES)for(var section:Modules.forPage(page.id()))for(var module:section.modules())check(found(module.root().title(),module.key()),"Module not discoverable: "+module.key());
        // Real controls interface, deterministic fake adapter: never touches the user's playback.
        class Controls implements MediaTransportControls {
            int previous,next,toggle;boolean allowed=true,playing=true;
            public TransportCapabilities getCapabilities(){return new TransportCapabilities(allowed,allowed,allowed,allowed,allowed,allowed);}
            public PlaybackState getPlaybackState(){return playing?PlaybackState.PLAYING:PlaybackState.PAUSED;}
            public boolean previous(){previous++;return true;}public boolean next(){next++;return true;}public boolean togglePlayPause(){toggle++;playing=!playing;return true;}
            public boolean play(){return true;}public boolean pause(){return true;}public boolean stop(){return true;}public boolean seek(Duration position){return true;}
        }
        var controls=new Controls();for(var command:MusicTransport.Command.values())check(MusicTransport.execute(controls,command),"Supported transport");
        check(controls.previous==1&&controls.next==1&&controls.toggle==1,"Wrong transport routing");controls.allowed=false;
        for(var command:MusicTransport.Command.values())check(!MusicTransport.execute(controls,command),"Unsupported transport sent");
        check(controls.previous==1&&controls.next==1&&controls.toggle==1,"Unsupported command touched playback");
        for(int i=0;i<3;i++)check(MusicHud.actionAt(MusicHud.WIDTH/2-43+i*31+12,97)==i,"HUD arrow hit box");
        check(MusicHud.actionAt(0,0)==-1&&MusicHud.actionAt(MusicHud.WIDTH/2,112)==-1,"Lyrics/body steal transport clicks");
        var active=Freelook.class.getDeclaredField("active");active.setAccessible(true);
        for(var saved:CameraType.values()){
            active.setBoolean(null,true);check(Freelook.perspective(saved)==CameraType.THIRD_PERSON_BACK,"Borrow third person");
            Freelook.stop(null);check(Freelook.perspective(saved)==saved,"Release retains saved perspective");
            active.setBoolean(null,true);Freelook.perspectiveChanged();check(!Freelook.active()&&Freelook.perspective(saved)==saved,"External F5 wins");
        }
        for(var method:read("dev/freevisuals/client/Freelook").methods)for(var insn:method.instructions)if(insn instanceof MethodInsnNode call)check(!(call.owner.equals("net/minecraft/client/Options")&&call.name.equals("setCameraType")),"Freelook mutates saved mode");
        var opts=read("net/minecraft/client/Options");check(opts.methods.stream().anyMatch(m->m.name.equals("getCameraType")&&m.desc.equals("()Lnet/minecraft/client/CameraType;")),"View getter target missing");check(opts.methods.stream().anyMatch(m->m.name.equals("setCameraType")&&m.desc.equals("(Lnet/minecraft/client/CameraType;)V")),"View setter target missing");
        for(int style=0;style<3;style++)for(int small=0;small<2;small++)for(float size:new float[]{.4f,1,2.2f})for(int step=0;step<9;step++){
            var glow=new NativeMesh.Builder();var core=new NativeMesh.Builder();TargetEspGeometry.build(glow,core,new Vector3f(0,0,-4),new Vector3f(1,0,0),new Vector3f(0,1,0),new Vector3f(0,0,-1),.6f,1.8f,step*123.456,new TargetEspGeometry.Parameters(style,small,0xBD86FF,size,.8f,3,32));
            check(glow.vertices()>0&&glow.vertices()<16384,"Unbounded target effect");check(style!=2||core.vertices()>0,"Black hole has no dark core");
            for(var mesh:new NativeMesh.Builder[]{glow,core})for(float v:mesh.data())check(Float.isFinite(v),"Invalid target mesh");
        }
        for(String pack:new String[]{"wood","coin","key","snap"})for(String kind:new String[]{"hit","kill","ui"})try(var in=AlphaNineSmoke.class.getResourceAsStream("/assets/freevisuals/sounds/"+kind+"_"+pack+".ogg");var audio=new JOrbisAudioStream(in)){
            long bytes=0;while(true){var b=audio.read(32768);if(!b.hasRemaining())break;bytes+=b.remaining();}double seconds=bytes/(audio.getFormat().getFrameRate()*audio.getFormat().getFrameSize());check(seconds>.08&&seconds<1.5,"New recorded cue invalid: "+kind+"_"+pack);
        }
        var s=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha9-"));s.set("targetEsp",1);s.set("targetEspStyle",2);s.set("targetEspThreads",28);s.set("targetEspColor",0x12ABEF);s.set("soundPack",7);s.set("uiClickStyle",6);s.set("totemSoundStyle",6);
        var loaded=new Settings(Files.createTempDirectory(Path.of(args[0]),"alpha9-copy-"));loaded.apply(ConfigKey.decode(ConfigKey.encode(s)));check(loaded.snapshot().equals(s.snapshot()),"New options lost in share key");
        System.out.println("ALPHA9_SMOKE_OK assertions="+checks+"; global/hidden search, OS transport capabilities and HUD hitboxes, non-mutating Freelook/F5, bounded animated 3D effects, recorded audio, config roundtrip");
    }
}
