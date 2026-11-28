package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.gui.components.*;import net.minecraft.network.chat.Component;import net.minecraft.client.sounds.SoundManager;
import java.util.function.*;
/** Native focus, narration and clicks; all visuals are painted in the parent's single glass pass. */
public final class GlassControl extends Button {
 private final Supplier<String> label;private final BooleanSupplier selected;private float hover,on;private long last;
 public GlassControl(int x,int y,int w,int h,Supplier<String> label,BooleanSupplier selected,Runnable action){super(x,y,w,h,Component.literal(label.get()),b->action.run(),DEFAULT_NARRATION);this.label=label;this.selected=selected;}
 protected void renderContents(GuiGraphics g,int mx,int my,float dt){}
 public void playDownSound(SoundManager manager){UiSounds.click();}
 public void paint(GlassRenderer r,int mx,int my,int offset){if(!visible)return;long now=System.nanoTime();float dt=last==0?0:Math.min(.05f,(now-last)/1e9f);last=now;boolean hot=active&&(isFocused()||mx>=getX()&&mx<getRight()&&my>=getY()&&my<getBottom());boolean enabled=selected!=null&&selected.getAsBoolean();boolean animate=FreeVisualsClient.CONFIG.enabled("animations");hover=animate?Motion.approach(hover,hot?1:0,14,dt):hot?1:0;on=animate?Motion.approach(on,enabled?1:0,18,dt):enabled?1:0;
  float x=getX(),y=getY()-offset,w=getWidth(),h=getHeight();int rgb=FreeVisualsClient.CONFIG.accent();r.glass(x,y,w,h,Math.min(12,h/2),.08f+hover*.25f);r.solid(x,y,w,h,Math.min(12,h/2),((int)(hover*22+on*9)<<24)|rgb);if(isFocused())r.solid(x,y,w,h,12,0xA0000000|rgb,1);
  String text=label.get();setMessage(Component.literal(text));int color=active?0xFFF2E7FC:0x887D7187;
  if(selected==null&&java.util.Set.of("◀","▶","←","→").contains(text)){float cx=x+w/2,cy=y+h/2,side=text.equals("◀")||text.equals("←")?-1:1;r.line(cx-side*3,cy-5,cx+side*3,cy,1.5f,color);r.line(cx+side*3,cy,cx-side*3,cy+5,1.5f,color);}
  else if(selected==null)r.centeredText(r.fit(text,w-18,10),x,y,w,h,10,color);
  else {r.text(r.fit(text,w-56,10),x+12,r.centeredTop(text,y,h,10),10,color);r.solid(x+w-38,y+(h-13)/2,26,13,6.5f,((int)(55+on*100)<<24)|rgb);r.solid(x+w-35+on*13,y+(h-9)/2,9,9,4.5f,0xFFF4EBFF);}
 }
}
