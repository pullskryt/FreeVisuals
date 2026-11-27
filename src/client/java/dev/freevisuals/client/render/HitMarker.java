package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;
public final class HitMarker {
 private static long hit;
 public static void pulse(){hit=System.nanoTime();}
 public static boolean visible(){var s=FreeVisualsClient.CONFIG;return s!=null&&s.enabled("hitMarker")&&System.nanoTime()-hit<s.value("hitMarkerDuration")*1_000_000;}
 public static int color(int normal){if(!visible())return normal;var s=FreeVisualsClient.CONFIG;float t=1-(System.nanoTime()-hit)/(float)(s.value("hitMarkerDuration")*1_000_000);int result=0;for(int shift:new int[]{0,8,16})result|=Math.round(((normal>>shift)&255)*(1-t)+((s.integer("hitMarkerColor")>>shift)&255)*t)<<shift;return 0xFF000000|result;}
 private HitMarker(){}
}
