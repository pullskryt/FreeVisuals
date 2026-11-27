package dev.freevisuals.client.ui;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.function.Supplier;
public final class ItemSlotButton extends AbstractButton {
 private final Supplier<ItemStack> stack;private final Runnable action;private final String label;private final boolean compact;
 public ItemSlotButton(int x,int y,int w,int h,String label,Supplier<ItemStack> stack,boolean compact,Runnable action){super(x,y,w,h,Component.literal(label));this.label=label;this.stack=stack;this.action=action;this.compact=compact;}
 @Override public void onPress(InputWithModifiers input){action.run();}
 @Override protected void renderContents(GuiGraphics g,int mx,int my,float delta){var item=stack.get();int x=getX(),y=getY(),w=getWidth(),h=getHeight();GuiStyles.menuRegion(g,this,x-1,y-1,w+2,h+2,r->{r.glass(x,y,w,h,9,isHoveredOrFocused()?.45f:0);if(!compact){r.text(r.fit(label+" · "+(item.isEmpty()?"Пусто":item.getHoverName().getString()),w-39,8.5f),x+31,r.centeredTop(label,y,h,8.5f),8.5f,0xFFEEDFFB);r.solid(x+6,y+(h-20)/2f,20,20,5,0x13FFFFFF);}});if(!item.isEmpty()){int xx=compact?x+(w-16)/2:x+8,yy=y+(h-16)/2;g.renderItem(item,xx,yy);g.renderItemDecorations(Minecraft.getInstance().font,item,xx,yy);if(isHovered())g.setTooltipForNextFrame(Minecraft.getInstance().font,item.getHoverName(),mx,my);}}
 @Override protected void updateWidgetNarration(NarrationElementOutput out){defaultButtonNarrationText(out);}
}
