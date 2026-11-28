package dev.freevisuals.client.ui;
import dev.freevisuals.client.render.GlassRenderer;import net.minecraft.client.gui.Font;import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.gui.components.EditBox;import net.minecraft.client.input.MouseButtonEvent;import net.minecraft.network.chat.Component;
public final class GlassCodeBox extends EditBox {
 private final String placeholder;private final int cells;private final boolean codeMode;
 private float charWidth=6;private int highlight;
 public void setHighlightPos(int value){super.setHighlightPos(value);highlight=Math.clamp(value,0,getValue().length());}
 public GlassCodeBox(Font font,int x,int y,int w,int h){this(font,x,y,w,h,"Вставь код комнаты",32,s->s.matches("[a-fA-F0-9]*"));}
 public GlassCodeBox(Font font,int x,int y,int w,int h,String placeholder,int cells,java.util.function.Predicate<String> filter){super(font,x,y,w,h,Component.literal(placeholder));this.placeholder=placeholder;this.cells=cells;this.codeMode=placeholder.equals("Вставь код комнаты");setBordered(false);setMaxLength(cells);setFilter(filter);}
 public void renderWidget(GuiGraphics g,int mx,int my,float dt){}
 public void onClick(MouseButtonEvent e,boolean doubleClick){if(doubleClick){moveCursorToEnd(false);setHighlightPos(0);}else moveCursorTo(Math.clamp(Math.round(((float)e.x()-getX()-12)/charWidth),0,getValue().length()),e.hasShiftDown());}
 protected void onDrag(MouseButtonEvent e,double x,double y){moveCursorTo(Math.clamp(Math.round(((float)e.x()-getX()-12)/charWidth),0,getValue().length()),true);}
 public void paint(GlassRenderer r,int offset){float x=getX(),y=getY()-offset,w=getWidth(),h=getHeight();float size=Math.min(11,(w-26)/cells/.7f);charWidth=0;for(char digit:"0123456789ABCDEF".toCharArray())charWidth=Math.max(charWidth,r.textWidth(String.valueOf(digit),size));r.glass(x,y,w,h,10,isFocused()?.2f:.03f);String value=codeMode?getValue().toUpperCase(java.util.Locale.ROOT):dev.freevisuals.client.StreamerMode.replaceNickname(getValue());for(char ch:value.toCharArray())charWidth=Math.max(charWidth,r.textWidth(String.valueOf(ch),size));int cursor=Math.min(getCursorPosition(),value.length()),highlight=Math.min(this.highlight,value.length());float top=r.centeredTop("0123456789",y,h,size);
  if(isFocused()&&cursor!=highlight)r.solid(x+12+Math.min(cursor,highlight)*charWidth,top,Math.abs(cursor-highlight)*charWidth,size+3,2,0x554AAAFF);
  if(value.isEmpty())r.text(placeholder,x+12,top,size,0x8FD9C6EA);else for(int i=0;i<value.length();i++)r.text(String.valueOf(value.charAt(i)),x+12+i*charWidth,top,size,0xFFF2E7FC);
  if(isFocused()&&(System.nanoTime()/500_000_000L)%2==0)r.solid(x+12+cursor*charWidth,top,1,size+3,.5f,0xFFEAD9FF);
 }
}
