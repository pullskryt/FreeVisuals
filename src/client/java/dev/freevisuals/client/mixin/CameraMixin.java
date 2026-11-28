package dev.freevisuals.client.mixin;

import dev.freevisuals.client.Freelook;
import dev.freevisuals.client.Freecam;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Entity entity;
    @Shadow protected abstract void setPosition(double x,double y,double z);
    @Inject(method="setup",at=@At("TAIL"))
    private void fv$position(net.minecraft.world.level.Level level,Entity entity,boolean detached,boolean mirrored,float partial,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){if(Freecam.active()&&entity==Minecraft.getInstance().player){var p=Freecam.position(partial);setPosition(p.x,p.y,p.z);}}
    // Set the viewing direction before vanilla offsets the camera and clips it against walls.
    @ModifyArgs(method="setup",at=@At(value="INVOKE",target="Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void freevisuals$freelook(Args args){if(Freecam.active()&&entity==Minecraft.getInstance().player){args.set(0,Freecam.yaw());args.set(1,Freecam.pitch());}else if(Freelook.active()&&entity==Minecraft.getInstance().player){args.set(0,Freelook.yaw());args.set(1,Freelook.pitch());}}
}
