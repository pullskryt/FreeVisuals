package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import org.joml.Matrix4f;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @ModifyArg(method="getProjectionMatrix",at=@At(value="INVOKE",target="Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"),index=1)
    private float freevisuals$aspect(float original){
        var s=FreeVisualsClient.CONFIG;return s!=null&&s.enabled("aspectRatio")?dev.freevisuals.client.render.AspectRatio.ratio(s.integer("aspectPreset"),s.value("aspectCustom")):original;
    }
    @Inject(method="updateCamera",at=@At("HEAD"))
    private void freevisuals$cameraMode(CallbackInfo ci){dev.freevisuals.client.Freelook.update(net.minecraft.client.Minecraft.getInstance());}
    @Inject(method="render",at=@At("HEAD"))
    private void freevisuals$beginGui(CallbackInfo ci){dev.freevisuals.client.render.GuiStyles.beginFrame();dev.freevisuals.client.render.HudTransitions.beginFrame();dev.freevisuals.client.cosmetic.AvatarAttachments.beginFrame();}
    @Inject(method="renderLevel",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V",shift=At.Shift.AFTER))
    private void freevisuals$effects(DeltaTracker delta,CallbackInfo ci,@Local(ordinal=0) Matrix4f projection,@Local(ordinal=1) Matrix4f view){try{FreeVisualsClient.worldEffects(projection,view);}finally{dev.freevisuals.client.cosmetic.AvatarAttachments.endWorld();}}
    @Inject(method="render",at=@At("TAIL"))
    private void freevisuals$gui(CallbackInfo ci){FreeVisualsClient.render();}
    @Inject(method="renderLevel",at=@At("TAIL"))
    private void freevisuals$world(CallbackInfo ci){FreeVisualsClient.postWorld();}
    @Inject(method="getFov",at=@At("RETURN"),cancellable=true)
    private void freevisuals$zoom(Camera camera,float delta,boolean worldFov,CallbackInfoReturnable<Float> cir){if(worldFov)cir.setReturnValue(cir.getReturnValue()/FreeVisualsClient.zoomFactor());}
}
