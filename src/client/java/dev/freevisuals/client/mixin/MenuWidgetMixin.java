package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class MenuWidgetMixin {
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void freevisuals$button(GuiGraphics graphics,int mx,int my,float delta,CallbackInfo ci){if(MenuSkin.widget((AbstractWidget)(Object)this,graphics,null))ci.cancel();}
    @Inject(method="renderDefaultSprite",at=@At("HEAD"),cancellable=true)
    private void freevisuals$voiceButton(GuiGraphics graphics,CallbackInfo ci){if(dev.freevisuals.client.ui.VoiceChatSkin.buttonBackground((AbstractWidget)(Object)this,graphics))ci.cancel();}
}
