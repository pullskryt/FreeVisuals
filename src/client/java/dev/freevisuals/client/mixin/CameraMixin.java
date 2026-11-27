package dev.freevisuals.client.mixin;

import dev.freevisuals.client.Freelook;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Entity entity;
    // Set the viewing direction before vanilla offsets the camera and clips it against walls.
    @ModifyArgs(method="setup",at=@At(value="INVOKE",target="Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void freevisuals$freelook(Args args){if(Freelook.active()&&entity==Minecraft.getInstance().player){args.set(0,Freelook.yaw());args.set(1,Freelook.pitch());}}
}
