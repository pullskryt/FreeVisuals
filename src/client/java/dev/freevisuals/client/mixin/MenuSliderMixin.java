package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
public abstract class MenuSliderMixin {
    @Shadow protected double value;
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void freevisuals$slider(GuiGraphics graphics,int mx,int my,float delta,CallbackInfo ci){if(MenuSkin.widget((AbstractWidget)(Object)this,graphics,value))ci.cancel();}
}
