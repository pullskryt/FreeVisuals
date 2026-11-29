package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.freevisuals.client.render.GuiStyles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.Identifier;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method="renderItemHotbar",at=@At("HEAD"))
    private void freevisuals$hotbar(GuiGraphics graphics,DeltaTracker delta,CallbackInfo ci){GuiStyles.hotbar(graphics);}
    @WrapOperation(method="renderItemHotbar",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void freevisuals$hotbarSprite(GuiGraphics graphics,RenderPipeline pipeline,Identifier id,int x,int y,int w,int h,Operation<Void> original){String p=id.getPath();if(GuiStyles.replacedHotbar()&&(p.equals("hud/hotbar")||p.equals("hud/hotbar_selection")||p.startsWith("hud/hotbar_offhand_")))return;original.call(graphics,pipeline,id,x,y,w,h);}
    @Inject(method="render",at=@At("TAIL"))
    private void freevisuals$inventoryHud(GuiGraphics graphics,DeltaTracker delta,CallbackInfo ci){GuiStyles.miniInventory(graphics);dev.freevisuals.client.render.TargetHud.renderGui(graphics);dev.freevisuals.client.render.NearHud.renderGui(graphics);}
    @Inject(method="renderCrosshair",at=@At("HEAD"),cancellable=true)
    private void freevisuals$crosshair(CallbackInfo ci){if(FreeVisualsClient.CONFIG!=null&&(FreeVisualsClient.CONFIG.enabled("crosshair")||dev.freevisuals.client.render.HitMarker.visible()))ci.cancel();}
}
