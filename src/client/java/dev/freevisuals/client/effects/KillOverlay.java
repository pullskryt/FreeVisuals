package dev.freevisuals.client.effects;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.media.LocalMedia;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.Minecraft;
/** A short grayscale pause with an original geometric skull and optional local edit. */
public final class KillOverlay {
 private static long born;public static void trigger(){born=System.nanoTime();LocalMedia.randomEdit();}
 public static boolean active(){return born!=0&&FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("killEffects")&&FreeVisualsClient.CONFIG.integer("killEffectStyle")==4&&System.nanoTime()-born<2_700_000_000L;}
 public static void reset(){born=0;}
 public static void draw(GlassRenderer r){if(!active())return;var c=Minecraft.getInstance();r.projection(1);float w=c.getWindow().getWidth(),h=c.getWindow().getHeight(),t=(System.nanoTime()-born)/2.7e9f,a=Math.min(1,Math.min(t*12,(1-t)*5)),s=Math.min(w,h)*(.17f+.01f*(float)Math.sin(t*24));float x=w/2,y=h/2;
  r.opacity(a);r.solid(0,0,w,h,0,0x29000000);LocalMedia.drawEdit(r,w*.1f,h*.1f,w*.8f,h*.8f);
  // Purpose-drawn skull silhouette, eye sockets, nose and teeth.
  r.solid(x-s*.55f,y-s*.52f,s*1.1f,s*.85f,s*.34f,0xFFF4F1F5);r.solid(x-s*.35f,y+s*.18f,s*.7f,s*.42f,s*.08f,0xFFF4F1F5);
  r.solid(x-s*.4f,y-s*.21f,s*.32f,s*.29f,s*.1f,0xFF18121F);r.solid(x+s*.08f,y-s*.21f,s*.32f,s*.29f,s*.1f,0xFF18121F);r.solid(x-s*.08f,y+s*.04f,s*.16f,s*.2f,s*.04f,0xFF18121F);
  for(int i=0;i<5;i++)r.solid(x-s*.27f+i*s*.13f,y+s*.4f,s*.035f,s*.2f,0,0xFF18121F);r.opacity(1);
 }
 private KillOverlay(){}
}
