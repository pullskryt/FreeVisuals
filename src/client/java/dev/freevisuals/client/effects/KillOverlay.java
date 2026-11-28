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
 private static dev.freevisuals.client.media.MusicService.Cover emoji;
 private static dev.freevisuals.client.media.MusicService.Cover emoji(){if(emoji!=null)return emoji;try(var in=KillOverlay.class.getResourceAsStream("/assets/freevisuals/textures/skull_emoji.png")){var image=javax.imageio.ImageIO.read(in);int w=image.getWidth(),h=image.getHeight();int[] pixels=image.getRGB(0,0,w,h,null,0,w);return emoji=new dev.freevisuals.client.media.MusicService.Cover("fv-skull-emoji",w,h,pixels);}catch(Exception e){return null;}}
 public static void draw(GlassRenderer r){if(!active())return;var c=Minecraft.getInstance();r.projection(1);float w=c.getWindow().getWidth(),h=c.getWindow().getHeight(),t=(System.nanoTime()-born)/2.7e9f,a=Math.min(1,Math.min(t*12,(1-t)*5));
  r.opacity(a);LocalMedia.drawEdit(r,w*.1f,h*.1f,w*.8f,h*.8f);float size=Math.clamp(h*.08f,40,80);r.itemIcon(emoji(),(w-size)/2,h-size-64,size);r.opacity(1);
 }
 private KillOverlay(){}
}
