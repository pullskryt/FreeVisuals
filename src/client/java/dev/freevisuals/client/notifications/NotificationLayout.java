package dev.freevisuals.client.notifications;
import dev.freevisuals.client.config.HudPlacement;
/** Shared HUD anchors: a bottom-anchored stack grows upwards without moving the first card. */
public final class NotificationLayout {
 public static final float CARD_W=320,CARD_H=88,GAP=10;
 public record Layout(HudPlacement.Rect bounds,float scale,boolean upwards){}
 public static Layout resolve(HudPlacement placement,float width,float height,float density,int rows){
  rows=Math.clamp(rows,1,3);float w=CARD_W,h=rows*CARD_H+(rows-1)*GAP,scale=density*(float)placement.scale();
  float fit=Math.min(1,Math.min(Math.max(1,width-16)/(w*scale),Math.max(1,height-16)/(h*scale)));if(fit<1)scale*=fit*.99f;
  return new Layout(placement.resolve(width,height,w*scale,h*scale),scale,placement.anchorY()>=.5);
 }
 private NotificationLayout(){}
}
