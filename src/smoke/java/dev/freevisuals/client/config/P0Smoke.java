package dev.freevisuals.client.config;

import com.google.gson.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;

/** Configuration and HUD placement regression checks; does not launch Minecraft. */
public final class P0Smoke {
    private static int assertions;
    private static void check(boolean value,String message){assertions++;if(!value)throw new AssertionError(message);}
    private static boolean close(double a,double b){return Math.abs(a-b)<.0001;}
    public static void main(String[] args)throws Exception {
        Path dir=Files.createTempDirectory(Path.of(args[0]),"p0-config-");Settings s=new Settings(dir);
        check(s.menuKey==GLFW.GLFW_KEY_RIGHT_SHIFT,"Default menu must be right Shift");
        Set<String> options=new HashSet<>();Catalog.options().forEach(o->check(options.add(o.key()),"Duplicate option "+o.key()));
        for(var page:Catalog.PAGES)check(page.groups().size()<=2,"Page exceeds two-column layout");
        s.set("zoomMode",1);s.set("watermarkMode",1);s.set("glow",83);s.menuKey=GLFW.GLFW_KEY_F8;s.zoomKey=GLFW.GLFW_KEY_UNKNOWN;
        s.place(HudElement.ARMOR,new HudPlacement(.94,.2,1.65,1,0));
        s.place(HudElement.WATERMARK,new HudPlacement(.5,.75,.8,.5,1));
        s.savePreset("Мой стеклянный");var preset=s.presets().getFirst();
        s.resetAll();s.menuKey=GLFW.GLFW_KEY_F6;s.apply(preset.data());
        check(s.menuKey==GLFW.GLFW_KEY_F8,"Preset lost keybind");check(s.zoomKey==-1,"Cleared keybind not retained");
        check(s.integer("zoomMode")==1&&s.integer("watermarkMode")==1,"Hold/Toggle modes lost");
        check(close(s.placement(HudElement.ARMOR).scale(),1.65),"Widget scale lost");
        check(close(s.placement(HudElement.WATERMARK).anchorX(),.5),"Widget anchor lost");
        Settings loaded=new Settings(dir);check(loaded.snapshot().equals(s.snapshot()),"Config changed after restart");
        s.renamePreset(preset,"Новое имя");check(s.presets().size()==1&&s.presets().getFirst().name().equals("Новое имя"),"Preset rename failed");
        s.savePreset("Новое имя");check(s.presets().size()==1,"Overwrite created duplicate preset");
        check(s.conflicts("zoom",s.menuKey),"Menu collision was accepted");check(!s.conflicts("zoom",-1),"Unassigned keys falsely conflict");
        s.deletePreset(s.presets().getFirst());check(s.presets().isEmpty(),"Preset delete/cache invalidation failed");
        JsonObject malformed=s.snapshot();malformed.getAsJsonObject("settings").addProperty("radius",999);malformed.getAsJsonObject("settings").addProperty("glow","NaN");malformed.addProperty("zoomKey",s.menuKey);s.apply(malformed);
        check(s.value("radius")==36,"Out-of-bounds setting not clamped");check(s.value("glow")==65,"NaN accepted");check(s.zoomKey==-1,"Duplicate persisted key not repaired");
        var right=new HudPlacement(.2,.2,1,0,0).moved(790,490,200,100,1000,600,true);check(right.anchorX()==1&&right.anchorY()==1,"Right/bottom snap failed");
        var center=right.moved(401,249,200,100,1000,600,true);check(center.anchorX()==.5&&center.anchorY()==.5,"Center snap failed");
        check(close(center.resolve(2000,1200,200,100).x(),900),"Center anchor moved after resize");
        Random random=new Random(42);for(int i=0;i<6000;i++){float vw=400+random.nextInt(7400),vh=250+random.nextInt(4000),w=20+random.nextInt((int)vw-20),h=20+random.nextInt((int)vh-20);var p=new HudPlacement(random.nextDouble(),random.nextDouble(),.4+random.nextDouble()*2.1,i%3*.5,i%3*.5);var rect=p.resolve(vw,vh,w,h);check(rect.x()>=0&&rect.y()>=0&&rect.x()+rect.w()<=vw+.001&&rect.y()+rect.h()<=vh+.001,"Widget escaped viewport");}
        Files.writeString(dir.resolve("config.json"),"not-json");Settings recovered=new Settings(dir);check(recovered.menuKey==GLFW.GLFW_KEY_RIGHT_SHIFT,"Corrupt config did not recover defaults");
        System.out.println("P0_SMOKE_OK assertions="+assertions+" directory="+dir);
    }
}
