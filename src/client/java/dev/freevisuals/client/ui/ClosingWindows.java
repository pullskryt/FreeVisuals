package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
/** The destination activates immediately; captured fragments render above its current frame. */
public final class ClosingWindows {
 private record Transition(String key,float x,float y,float width,float height,long since){}
 private static final List<Transition> transitions=new ArrayList<>();private static long sequence;
 public static void shatter(float x,float y,float width,float height){var c=Minecraft.getInstance();if(c.getWindow()==null||width<1||height<1)return;try(var saved=new GlassRenderer.State()){FreeVisualsClient.RENDERER.begin(1);if(transitions.size()>=4){GlassShards.begin(transitions.removeFirst().key,false);}String key="close_"+(++sequence);GlassShards.snapshot(key,x,y,width,height);transitions.add(new Transition(key,x,y,width,height,System.nanoTime()));}UiSounds.close();}
 public static void request(Screen screen,Screen parent){var c=Minecraft.getInstance();shatter(0,0,c.getWindow().getWidth(),c.getWindow().getHeight());c.setScreen(parent);}
 public static void request(Screen screen,Screen parent,float x,float y,float w,float h){shatter(x,y,w,h);Minecraft.getInstance().setScreen(parent);}
 public static void tick(Screen screen){}
 public static void begin(Screen screen){}
 public static void finish(Minecraft c){if(transitions.isEmpty())return;try(var saved=new GlassRenderer.State()){FreeVisualsClient.RENDERER.begin(1);long now=System.nanoTime();for(var iterator=transitions.iterator();iterator.hasNext();){var t=iterator.next();float progress=(now-t.since)/330_000_000f;if(progress>=1){GlassShards.begin(t.key,false);iterator.remove();}else GlassShards.finish(t.key,t.x,t.y,t.width,t.height,progress);}}}
 private ClosingWindows(){}
}
