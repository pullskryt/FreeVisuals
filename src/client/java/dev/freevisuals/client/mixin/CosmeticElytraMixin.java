package dev.freevisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.cosmetic.AvatarAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WingsLayer.class)
public abstract class CosmeticElytraMixin {
    @Inject(method="submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$replaceElytra(PoseStack pose,SubmitNodeCollector collector,int light,HumanoidRenderState state,float yaw,float pitch,CallbackInfo ci){var c=Minecraft.getInstance();if(AvatarAttachments.worldPass()&&state instanceof AvatarRenderState avatar&&c.player!=null&&avatar.id==c.player.getId()&&FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("cosmeticWings"))ci.cancel();}
}
