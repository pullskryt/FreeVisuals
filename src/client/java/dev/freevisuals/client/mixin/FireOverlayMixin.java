package dev.freevisuals.client.mixin;
import dev.freevisuals.client.FreeVisualsClient;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
/** The fire overlay is a world-screen mesh in 1.21.11, rendered separately from Gui sprites. */
@Mixin(ScreenEffectRenderer.class)
public abstract class FireOverlayMixin {
 @WrapOperation(method="renderScreenEffect",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V"))
 private void freevisuals$fireHeight(PoseStack pose,MultiBufferSource buffers,TextureAtlasSprite sprite,Operation<Void> original){
  var config=FreeVisualsClient.CONFIG;float keep=config==null?1:1-(float)config.value("fireReduction")/100;if(keep<=0)return;
  pose.pushPose();try{pose.translate(0,-.8f*(1-keep),0);pose.scale(1,keep,1);original.call(pose,buffers,sprite);}finally{pose.popPose();}
 }
}
