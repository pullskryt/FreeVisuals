package dev.freevisuals.client.render;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
public final class VisualVitals {
 public static boolean enabled(){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("visualVitals");}
 public static void icon(GlassRenderer r,int type,float x,float y,int color){
  if(type==0){r.solid(x,y+1,4.6f,4.6f,2.3f,color);r.solid(x+4,y+1,4.6f,4.6f,2.3f,color);r.line(x+1.8f,y+4.3f,x+4.3f,y+7,3.5f,color);r.line(x+6.8f,y+4.3f,x+4.3f,y+7,3.5f,color);}
  else if(type==1){r.solid(x+1,y,7,5,1.6f,color);r.line(x+2.4f,y+4,x+4.5f,y+7,2.7f,color);r.line(x+6.6f,y+4,x+4.5f,y+7,2.7f,color);}
  else{r.solid(x+2,y+1,6.3f,5.5f,2.7f,color);r.line(x+3,y+5.5f,x+1,y+7.5f,1.6f,color);r.solid(x,y+6.5f,2,2,1,color);}
 }
 private static void fill(GlassRenderer r,int type,float x,float y,int points,int color){icon(r,type,x,y,0x604C405F);if(points<=0)return;if(points==1)r.scissor(x,y,4.5f,10);icon(r,type,x,y,color);if(points==1)r.endScissor();}
 public static boolean armor(GuiGraphics g,Player player,int baseline,int rows,int spacing,int x){if(!enabled())return false;int value=player.getArmorValue(),y=baseline-(rows-1)*spacing-10;if(value==0)return true;return GuiStyles.hudRegion(g,"vitals_armor",x-3,y-3,88,15,0,0,r->{r.glass(x-3,y-2,86,13,6,0);for(int i=0;i<10;i++)fill(r,1,x+i*8,y,Math.clamp(value-i*2,0,2),0xFF000000|FreeVisualsClient.CONFIG.accent());});}
 public static boolean food(GuiGraphics g,Player player,int y,int right){if(!enabled())return false;int value=player.getFoodData().getFoodLevel(),color=player.hasEffect(MobEffects.HUNGER)?0xFF9AB77E:0xFF000000|FreeVisualsClient.CONFIG.accent();return GuiStyles.hudRegion(g,"vitals_food",right-84,y-3,88,15,0,0,r->{r.glass(right-84,y-2,86,13,6,0);for(int i=0;i<10;i++)fill(r,2,right-i*8-9,y,Math.clamp(value-i*2,0,2),color);});}
 public static boolean hearts(GuiGraphics g,Player player,int x,int y,int spacing,int regen,float maximum,int health,int previous,int absorption,boolean blink){if(!enabled())return false;int base=Math.min(1024,(int)Math.ceil(maximum/2)),extra=Math.min(1024,(absorption+1)/2),count=base+extra,rows=Math.max(1,(count+9)/10);int accent=player.hasEffect(MobEffects.POISON)?0xFFA4D777:player.hasEffect(MobEffects.WITHER)?0xFF80718F:player.isFullyFrozen()?0xFFA2DBFF:0xFF000000|FreeVisualsClient.CONFIG.accent();return GuiStyles.hudRegion(g,"vitals_health",x-3,y-(rows-1)*spacing-5,89,(rows-1)*spacing+20,0,0,r->{for(int row=0;row<rows;row++)r.glass(x-3,y-row*spacing-2,86,13,6,0);for(int i=count-1;i>=0;i--){int xx=x+i%10*8,yy=y-i/10*spacing-(i==regen?2:0),value=i>=base?absorption-(i-base)*2:health-i*2,color=i>=base?0xFFFFD388:accent;if(blink&&i<base&&i*2<previous)icon(r,0,xx,yy,0xFFDFCEF0);fill(r,0,xx,yy,Math.clamp(value,0,2),color);if(player.level().getLevelData().isHardcore()&&value>0)r.solid(xx+3.8f,yy+3,1,2,0,0xFF24162F);}});}
 private VisualVitals(){}
}
