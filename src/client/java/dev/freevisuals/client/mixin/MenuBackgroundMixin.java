package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MenuBackgroundMixin {
    @Inject(method="renderBackground",at=@At("HEAD"),cancellable=true)
    private void freevisuals$background(GuiGraphics graphics,int mx,int my,float delta,CallbackInfo ci){if(MenuSkin.background((Screen)(Object)this,graphics))ci.cancel();}
}
