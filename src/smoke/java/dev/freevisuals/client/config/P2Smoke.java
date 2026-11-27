package dev.freevisuals.client.config;

import dev.freevisuals.client.ChatMacros;
import dev.freevisuals.client.effects.ModelImpact;
import dev.freevisuals.client.render.*;
import dev.freevisuals.client.ui.GlassScreen;
import java.nio.file.*;
import java.util.*;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

public final class P2Smoke {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Set<String> mapped=new HashSet<>();for(var page:Catalog.PAGES)for(var section:Modules.forPage(page.id()))for(var m:section.modules()){check(mapped.add(m.key()),"Duplicate feature card "+m.key());Catalog.find(m.key());for(String child:m.children()){Catalog.find(child);check(mapped.add(child),"Duplicate child "+child);}}
        Catalog.options().forEach(o->check(mapped.contains(o.key()),"Setting not reachable in RMB panel: "+o.key()));
        Settings s=new Settings(Files.createTempDirectory(Path.of(args[0]),"p2-config-"));s.set("uiStyle",1);s.set("customAccent",1);s.set("accentColor",0x18BC92);s.set("menuScale",63);s.set("modelHitColor",0xF4A22F);s.place(HudElement.MINI_MODEL,new HudPlacement(.9,.8,1.6,1,1));
        var bind=ChatBind.create(GLFW.GLFW_KEY_G,"/home");s.chatBinds.add(bind);s.savePreset("P2 config");s.resetAll();s.apply(s.presets().getFirst().data());
        check(s.accent()==0x18BC92&&s.integer("uiStyle")==1,"Custom color/theme lost");check(s.integer("menuScale")==63,"Menu scale lost");check(s.placement(HudElement.MINI_MODEL).scale()==1.6,"Mini model placement lost");check(s.chatBinds.equals(List.of(bind)),"Macro lost in preset");
        Settings reloaded=new Settings(Path.of(args[0]).resolve("unused"));reloaded.apply(s.snapshot());check(reloaded.chatBinds.equals(s.chatBinds),"Macro JSON round trip");
        check(s.conflicts("zoom",GLFW.GLFW_KEY_G)&&!s.conflicts("macro:"+bind.id(),GLFW.GLFW_KEY_G),"Macro conflict detection");
        check(ChatBind.create(9999,"abc\n/home").key()==-1,"Invalid macro key");check(!ChatBind.create(-1,"a\nb").message().contains("\n"),"Multiline macro accepted");check(ChatBind.create(-1,"x".repeat(600)).message().length()==256,"Macro length bound");
        long t=1_000_000_000L;Set<Integer> down=new HashSet<>();check(ChatMacros.collect(List.of(bind),down::contains,true,t).isEmpty(),"Unpressed macro fired");down.add(GLFW.GLFW_KEY_G);check(ChatMacros.collect(List.of(bind),down::contains,true,t+300_000_000).size()==1,"Press not fired");check(ChatMacros.collect(List.of(bind),down::contains,true,t+1_000_000_000).isEmpty(),"Held macro repeats");down.clear();ChatMacros.collect(List.of(bind),down::contains,false,t+2_000_000_000);down.add(GLFW.GLFW_KEY_G);check(ChatMacros.collect(List.of(bind),down::contains,false,t+3_000_000_000L).isEmpty(),"Macro sends while screen open");check(ChatMacros.collect(List.of(bind),down::contains,true,t+4_000_000_000L).isEmpty(),"Closing chat while holding key fires macro");down.clear();ChatMacros.collect(List.of(bind),down::contains,true,t+5_000_000_000L);down.add(GLFW.GLFW_KEY_G);check(ChatMacros.collect(List.of(bind),down::contains,true,t+6_000_000_000L).size()==1,"Second press failed");
        Locale old=Locale.getDefault();Locale.setDefault(Locale.forLanguageTag("ru-RU"));check(GlassScreen.keyName(GLFW.GLFW_KEY_G).equals("G")&&GlassScreen.keyName(GLFW.GLFW_KEY_W).equals("W"),"Keyboard labels depend on layout");Locale.setDefault(old);
        check(ZoomAnimation.sensitivity(1,4,80)==1,"Sensitivity changed outside zoom");check(Math.abs(ZoomAnimation.sensitivity(4,4,80)-.2)<.00001,"Zoom sensitivity scaling");double previous=1;for(double f=1;f<=4;f+=.01){double current=ZoomAnimation.sensitivity(f,4,80);check(current<=previous+.00001,"Sensitivity jumps up while zooming");previous=current;}
        check(ModelImpact.classify(0,1.6)==ModelImpact.Part.HEAD,"Head hit");check(ModelImpact.classify(.28,1)==ModelImpact.Part.LEFT_ARM,"Arm hit");check(ModelImpact.classify(-.1,.3)==ModelImpact.Part.RIGHT_LEG,"Leg hit");
        NativeMesh.Builder mesh=new NativeMesh.Builder();Vector3f a=new Vector3f(-1,0,0),b=new Vector3f(1,0,0),c=new Vector3f(1,1,0),d=new Vector3f(-1,1,0);for(int i=0;i<50000;i++)mesh.quad(a,b,c,d,0xFFBD86FF);check(mesh.vertices()<=65536&&mesh.vertices()%6==0,"Mesh budget drops partial triangles");for(float value:mesh.data())check(Float.isFinite(value),"Non-finite geometry");
        System.out.println("P2_SMOKE_OK assertions="+checks+"; macro input tested without sending chat");
    }
}
