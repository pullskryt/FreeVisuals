package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.uno.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.*;
import java.nio.file.*;
import java.util.*;
/** Explicit opt-in developer UI journey. It never runs in ordinary launches. */
public final class VisualUiSmoke {
 private static boolean started;private static int stage,frames;private static Path folder,fixture;private static FeatureSettingsScreen media;private static final String[] names={"media-empty","file-picker","media-preview","hud-editor","uno-lobby","uno-table","rooms","audio","online","waypoints","presence","streamer","fake-player","item-picker","module-settings"};
 public static void tick(Minecraft c){if(!Boolean.getBoolean("freevisuals.test.ui"))return;try{if(!started&&(c.screen instanceof TitleScreen||c.screen instanceof FreeTitleScreen)){started=true;folder=Path.of(System.getProperty("freevisuals.test.ui.dir"));Files.createDirectories(folder.resolve("fixtures"));fixture=folder.resolve("fixtures/Media preview.png");var image=new java.awt.image.BufferedImage(640,360,java.awt.image.BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();g.setPaint(new java.awt.GradientPaint(0,0,new java.awt.Color(40,111,134),640,360,new java.awt.Color(233,190,109)));g.fillRect(0,0,640,360);g.setColor(java.awt.Color.WHITE);g.setFont(new java.awt.Font("SansSerif",java.awt.Font.BOLD,44));g.drawString("FreeVisuals / Media",62,180);g.dispose();javax.imageio.ImageIO.write(image,"png",fixture.toFile());FreeVisualsClient.CONFIG=Settings.detached();FreeVisualsClient.CONFIG.set("animations",0);media=new FeatureSettingsScreen(null,"mediaHud");c.setScreen(media);}}catch(Throwable e){FreeVisualsClient.LOG.error("VISUAL_UI_FAIL",e);c.stop();}}
 public static void afterDraw(Minecraft c){if(!Boolean.getBoolean("freevisuals.test.ui")||!started)return;try{frames++;if(c.screen instanceof VisualScreen visual&&frames==25)bounds(visual);if(stage==1&&frames==30)click(c,(VisualScreen)c.screen,"entry0");if(frames==50){System.setProperty("freevisuals.test.capture",folder.resolve(String.format("%02d-%s.png",stage,names[stage])).toString());NativeSmoke.captureAndStop(c);System.clearProperty("freevisuals.test.capture");}if(frames<65)return;
  switch(stage){case 0->{FreeVisualsClient.CONFIG.mediaFile=fixture.toString();click(c,(VisualScreen)c.screen,"browse");if(!(c.screen instanceof FilePickerScreen))throw new AssertionError("Media browse did not open picker");}
   case 1->{click(c,(VisualScreen)c.screen,"choose");if(c.screen!=media||!FreeVisualsClient.CONFIG.mediaFile.equals(fixture.toString())||!FreeVisualsClient.CONFIG.enabled("mediaHud"))throw new AssertionError("Picked media was not applied");}
   case 2->{click(c,(VisualScreen)c.screen,"layout");if(!(c.screen instanceof HudEditorScreen)||!FreeVisualsClient.CONFIG.enabled("mediaHud"))throw new AssertionError("Media layout not selected");}
   case 3->{FreeVisualsClient.CONFIG.set("uno",1);c.setScreen(new UnoScreen(null));}
   case 4->{click(c,(VisualScreen)c.screen,"bots3");click(c,(VisualScreen)c.screen,"solo");if(UnoRoom.game()==null||UnoRoom.game().players()!=4)throw new AssertionError("UNO bot selection failed");}
   case 5->{var control=((VisualScreen)c.screen).controls().stream().filter(h->h.id().startsWith("card")&&h.enabled()).findFirst();if(control.isPresent())click(c,(VisualScreen)c.screen,control.get().id());UnoRoom.finish(false);c.setScreen(new RoomsScreen(null));}
   case 6->c.setScreen(new AudioSettingsScreen(null));case 7->c.setScreen(new OnlineSettingsScreen(null));case 8->c.setScreen(new WaypointsScreen(null));case 9->c.setScreen(new PresenceSettingsScreen(null));case 10->c.setScreen(new StreamerSettingsScreen(null));case 11->c.setScreen(new FakePlayerScreen(null));case 12->c.setScreen(new ItemPickerScreen(null,net.minecraft.world.entity.EquipmentSlot.MAINHAND,s->{}));
   case 13->{var screen=new GlassScreen(null);c.setScreen(screen);var m=GlassScreen.class.getDeclaredMethod("openModule",Modules.Module.class);m.setAccessible(true);m.invoke(screen,new Modules.Module("killEffects",0,List.of("killEffectStyle","killEffectSize","killEffectLife")));}
   default->{FreeVisualsClient.LOG.info("VISUAL_UI_OK 15 real client screens; media browse/select/preview/layout; 3-bot UNO; all settings controls inside panel with no overlaps");c.stop();return;}
  }stage++;frames=0;
 }catch(Throwable e){FreeVisualsClient.LOG.error("VISUAL_UI_FAIL stage="+stage,e);c.stop();}}
 private static void bounds(VisualScreen screen){var controls=screen.controls();for(var a:controls){if(a.x()<0||a.y()<0||a.x()+a.w()>960||a.y()+a.h()>640)throw new AssertionError("Control clipped "+a.id());for(var b:controls){if(a==b)break;if(a.enabled()&&b.enabled()&&a.x()<b.x()+b.w()-.5&&a.x()+a.w()>b.x()+.5&&a.y()<b.y()+b.h()-.5&&a.y()+a.h()>b.y()+.5)throw new AssertionError("Controls overlap: "+a.id()+" / "+b.id());}}}
 private static void click(Minecraft c,VisualScreen screen,String id){var hit=screen.controls().stream().filter(h->h.id().equals(id)&&h.enabled()).findFirst().orElseThrow(()->new AssertionError("Missing control "+id));double x=(screen.ox+hit.x()+hit.w()/2)*screen.scale*c.getWindow().getGuiScaledWidth()/c.getWindow().getWidth(),y=(screen.oy+hit.y()+hit.h()/2)*screen.scale*c.getWindow().getGuiScaledHeight()/c.getWindow().getHeight();screen.mouseClicked(new MouseButtonEvent(x,y,new MouseButtonInfo(0,0)),false);}
 private VisualUiSmoke(){}
}
