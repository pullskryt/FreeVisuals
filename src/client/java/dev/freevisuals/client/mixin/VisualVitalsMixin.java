package dev.freevisuals.client.mixin;
import dev.freevisuals.client.render.VisualVitals;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Gui.class)
public abstract class VisualVitalsMixin {
 @Inject(method="renderArmor",at=@At("HEAD"),cancellable=true)
 private static void freevisuals$armor(GuiGraphics g,Player p,int y,int rows,int spacing,int x,CallbackInfo ci){if(VisualVitals.armor(g,p,y,rows,spacing,x))ci.cancel();}
 @Inject(method="renderFood",at=@At("HEAD"),cancellable=true)
 private void freevisuals$food(GuiGraphics g,Player p,int y,int right,CallbackInfo ci){if(VisualVitals.food(g,p,y,right))ci.cancel();}
 @Inject(method="renderHearts",at=@At("HEAD"),cancellable=true)
 private void freevisuals$hearts(GuiGraphics g,Player p,int x,int y,int spacing,int regen,float maximum,int health,int previous,int absorption,boolean blink,CallbackInfo ci){if(VisualVitals.hearts(g,p,x,y,spacing,regen,maximum,health,previous,absorption,blink))ci.cancel();}
}
