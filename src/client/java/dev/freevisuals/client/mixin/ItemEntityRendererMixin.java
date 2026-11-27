package dev.freevisuals.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.ItemPhysicsState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    private static final String SUBMIT="submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",at=@At("RETURN"))
    private void freevisuals$extract(ItemEntity entity,ItemEntityRenderState state,float tick,CallbackInfo ci){((ItemPhysicsState)state).freevisuals$grounded(entity.onGround());}
    @ModifyArgs(method=SUBMIT,at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",ordinal=0))
    private void freevisuals$height(Args args,ItemEntityRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        if(active()&&((ItemPhysicsState)state).freevisuals$grounded())args.set(1,(float)state.item.getModelBoundingBox().maxZ+.02f);
    }
    @ModifyExpressionValue(method=SUBMIT,at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
    private float freevisuals$spin(float original,ItemEntityRenderState state){return !active()?original:((ItemPhysicsState)state).freevisuals$grounded()?state.bobOffset:original*(float)FreeVisualsClient.CONFIG.value("itemSpin")/100;}
    @Inject(method=SUBMIT,at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"))
    private void freevisuals$tilt(ItemEntityRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo ci){
        if(active())pose.mulPose(Axis.XP.rotationDegrees(((ItemPhysicsState)state).freevisuals$grounded()?90:state.ageInTicks*5*(float)FreeVisualsClient.CONFIG.value("itemSpin")/100));
    }
    private static boolean active(){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("itemPhysics");}
}
