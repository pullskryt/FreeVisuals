package dev.freevisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.cosmetic.AvatarAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public abstract class CosmeticCapeMixin {
    @Inject(method="submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$replaceCape(PoseStack pose,SubmitNodeCollector collector,int light,AvatarRenderState state,float yaw,float pitch,CallbackInfo ci){var c=Minecraft.getInstance();if(AvatarAttachments.worldPass()&&c.player!=null&&state.id==c.player.getId()&&FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("cosmeticMantle"))ci.cancel();}
}
