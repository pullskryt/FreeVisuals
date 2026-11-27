package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class MenuListMixin {
    @Inject(method={"renderListBackground","renderListSeparators"},at=@At("HEAD"),cancellable=true)
    private void freevisuals$transparentList(CallbackInfo ci){if(MenuSkin.applies(Minecraft.getInstance().screen))ci.cancel();}
    @Inject(method="renderSelection",at=@At("HEAD"),cancellable=true)
    private void freevisuals$selection(GuiGraphics graphics,@Coerce Object entry,int color,CallbackInfo ci){var element=(net.minecraft.client.gui.layouts.LayoutElement)entry;if(MenuSkin.selection(graphics,entry,element.getX(),element.getY(),element.getWidth(),element.getHeight()))ci.cancel();}
}
