package dev.freevisuals.client.mixin;

import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow protected int leftPos,topPos;
    @Inject(method="renderSlotHighlightBack",at=@At("HEAD"),cancellable=true)
    private void freevisuals$select(GuiGraphics graphics,CallbackInfo ci){if(GuiStyles.inventorySelection(graphics,hoveredSlot,leftPos,topPos))ci.cancel();}
    @Inject(method="renderSlotHighlightFront",at=@At("HEAD"),cancellable=true)
    private void freevisuals$front(GuiGraphics graphics,CallbackInfo ci){if(GuiStyles.enabledInventory())ci.cancel();}
    @ModifyArg(method="renderLabels",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),index=4)
    private int freevisuals$labels(int color){return GuiStyles.enabledInventory()?0xFFEFE3FA:color;}
}
