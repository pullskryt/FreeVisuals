package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
    @WrapOperation(method="renderBg",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private void freevisuals$background(GuiGraphics graphics,RenderPipeline pipeline,Identifier id,int x,int y,float u,float v,int w,int h,int textureW,int textureH,Operation<Void> original){
        var screen=(InventoryScreen)(Object)this;if(!GuiStyles.inventoryBackground(graphics,x,y,w,h,screen.getMenu().slots))original.call(graphics,pipeline,id,x,y,u,v,w,h,textureW,textureH);
    }
}
